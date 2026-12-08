package nl.juiced.guhs.feature.vadsrijk.zone11.kleur.client;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.Mth;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ViewportEvent;
import nl.juiced.guhs.feature.vadsrijk.kern.Vadsrijk;
import nl.juiced.guhs.feature.vadsrijk.zone11.kleur.Z11Golf;
import nl.juiced.guhs.feature.vadsrijk.zone11.kleur.Z11Kleur;
import nl.juiced.guhs.feature.vadsrijk.zone11.kleur.Z11Ring;

/**
 * Zone 11 kleur, layer E (BOUWPLAN11 4.2 E, 5, 9.1): per land a grey fog (closer, colour drained) and a light grey filter over the screen
 * (option {@code keizerrijkFilter}), easing to warm and clear when the viewer stands in land he freed. The border between a freed and a grey
 * land blends over {@link #RAND} blocks (across the wall); the Keizerrijk's edge fades over 60 blocks. The wave makes it warm behind the front.
 * The proof village counts as land I within {@link #PROEF} blocks. Twice a second the target is computed; it eases every frame.
 */
final class Z11Sfeer {
    static final double RAND = 24, PROEF = 70;
    /** Grey per land (0..1): how strongly the fog closes in and drains (land I a little less, IV + Burcht the most). */
    private static final float[] GRAUW = {0.8f, 0.9f, 0.9f, 1f, 1f};
    private static float doelGrauw, doelWarm, grauw, warm;
    private static int klok;

    private Z11Sfeer() {
    }

    /** {grey, warm} at x/z for this viewer: the land's weights across the walls, grey where not freed (or not yet behind the front). */
    static float[] stand(double x, double z) {
        double[] pr = Z11Kleur.Client.proef();
        if (pr != null) {
            double d = Math.hypot(x - pr[0], z - pr[1]);
            if (d < PROEF + 40) {
                float in = (float) Mth.clamp((PROEF + 40 - d) / 40, 0, 1);
                boolean v = Z11Kleur.Client.vrijOp(1, x, z);
                return new float[] {in * (v ? 0 : GRAUW[0]), in * (v ? 1 : 0)};
            }
        }
        float buiten = Z11Ring.nabij(x, z, 60);
        if (buiten <= 0) {
            return new float[] {0, 0};
        }
        float[] w = Z11Ring.mengsel(x, z, RAND);
        float g = 0, v = 0;
        for (int n = 1; n <= 5; n++) {
            if (w[n] <= 0) {
                continue;
            }
            if (Z11Kleur.Client.vrijOp(n, x, z)) {
                v += w[n];
            } else {
                g += w[n] * GRAUW[n - 1];
            }
        }
        return new float[] {g * buiten, v * buiten};
    }

    static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            doelGrauw = 0;
            doelWarm = 0;
        } else if (++klok % 10 == 0 || Z11Kleur.Client.golf() != null) {
            if (Vadsrijk.in(mc.level) || Z11Kleur.Client.proef() != null) {
                Vec3 c = mc.gameRenderer.getMainCamera().isInitialized() ? mc.gameRenderer.getMainCamera().position() : mc.player.position();
                float[] s = stand(c.x, c.z);
                doelGrauw = s[0];
                doelWarm = s[1];
            } else {
                doelGrauw = 0;
                doelWarm = 0;
            }
        }
        // the wave: ~2 s from grey to warm; walking across a border: the 24-block blend does the rest
        grauw = Mth.approach(grauw, doelGrauw, Z11Kleur.Client.golf() != null ? 0.03f : 0.02f);
        warm = Mth.approach(warm, doelWarm, 0.02f);
    }

    /** The fog comes closer in grey land (and a little in freed land: it is there, only lighter). */
    static void mist(ViewportEvent.RenderFog e) {
        if (e.getType() != FogType.ATMOSPHERIC || grauw <= 0.001f && warm <= 0.001f) {
            return;
        }
        float far = e.getFarPlaneDistance();
        float grijsVer = Math.max(72f, far * 0.42f), warmVer = Math.max(120f, far * 0.82f);
        float doel = far;
        doel = Mth.lerp(warm, doel, Math.min(doel, warmVer));
        doel = Mth.lerp(grauw, doel, Math.min(doel, grijsVer));
        if (doel < far) {
            e.setFarPlaneDistance(doel);
            e.setNearPlaneDistance(Math.min(e.getNearPlaneDistance(), doel * 0.25f));
        }
    }

    /** The fog colour: drained to a cool grey; warm and a little pink-gold once freed. */
    static void kleur(ViewportEvent.ComputeFogColor e) {
        if (grauw <= 0.001f && warm <= 0.001f) {
            return;
        }
        float r = e.getRed(), g = e.getGreen(), b = e.getBlue();
        if (grauw > 0.001f) {
            float lum = 0.3f * r + 0.59f * g + 0.11f * b;
            float m = grauw * 0.85f;
            r = Mth.lerp(m, r, lum * 0.98f);
            g = Mth.lerp(m, g, lum * 0.98f);
            b = Mth.lerp(m, b, lum * 1.02f);
        }
        if (warm > 0.001f) {
            r = Math.min(1f, r + warm * 0.06f);
            g = Math.min(1f, g + warm * 0.025f);
            b = Math.max(0f, b - warm * 0.015f);
        }
        e.setRed(r);
        e.setGreen(g);
        e.setBlue(b);
    }

    /** The light desaturation: a thin grey veil over the world (under the HUD), only in grey land, only with the option on. */
    static void filter(GuiGraphicsExtractor gr, DeltaTracker delta) {
        if (grauw <= 0.01f || !Z11KleurConfig.filter()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.options.hideGui && mc.screen != null) {
            return;
        }
        int a = Mth.clamp((int) (grauw * 46), 0, 60);
        gr.fill(0, 0, gr.guiWidth(), gr.guiHeight(), (a << 24) | 0x8E8C8A);
    }

    static float grauw() {
        return grauw;
    }

    /** (used by the decor: how far the wave is, as 0..1 of its run) */
    static float golfDeel() {
        Z11Golf g = Z11Kleur.Client.golf();
        return g == null ? 1f : (float) Math.min(1, Z11Kleur.Client.golfT() / Z11Golf.DUUR);
    }
}
