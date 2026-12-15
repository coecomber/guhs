package nl.juiced.guhs.feature.guhscape.client.instellingen;

import java.util.HashMap;
import java.util.Map;

import javax.annotation.Nullable;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.guhscape.client.camera.GsCamera;
import nl.juiced.guhs.feature.guhscape.client.ui.GsInstellingenUi;
import nl.juiced.guhs.feature.guhscape.instellingen.GsInstellingenFeature;
import nl.juiced.guhs.feature.guhscape.kern.GsPad;

/**
 * Guhscape settings: the hulpjes (RuneLite-like, on by default, each can be switched off):
 * <ul>
 *   <li><b>echte tegel</b>: the outline of the tile the SERVER has you on (your guh walks a little behind it);</li>
 *   <li><b>bestemmingstegel</b>: kern's yellow "Lopen hier" tile (only switched here, see {@code GsOverlay});</li>
 *   <li><b>tick-metronoom</b>: a little lantern under the minimap that flashes on every game tick (pink / yellow in turn), and
 *   optionally a soft tick-tock;</li>
 *   <li><b>grotere hitsplats</b>: kern's splats at 1.5x ({@link #groteSplats});</li>
 *   <li>(gebeds-flick-hulp and baasteller are drawn by their own slices; their switches are in the screen)</li>
 * </ul>
 * Also the item names on the ground (Weergave). Drawn in two gui layers: the world part under the interface, the lantern above.
 */
public final class GsHulpjes {
    private static final int ECHT = 0xE0FFC8DC, NAAM = 0xFFFF9F40;
    @Nullable
    private static BlockPos echt;
    private static long tikTijd, tikNr;
    private static boolean geschaald;

    private GsHulpjes() {
    }

    static void tik(GsInstellingenFeature.Tik t) {
        echt = t.tegel();
        tikNr = t.nu();
        tikTijd = System.currentTimeMillis();
        Minecraft mc = Minecraft.getInstance();
        if (inGuhscape() && GsInstellingLijst.aan(GsInstellingLijst.METRONOOM) && GsInstellingLijst.aan(GsInstellingLijst.METRONOOM_GELUID)) {
            mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_HAT.value(), tikNr % 2 == 0 ? 1.0f : 0.8f, 0.3f));
        }
    }

    static void reset() {
        echt = null;
        tikTijd = 0;
    }

    private static boolean inGuhscape() {
        Minecraft mc = Minecraft.getInstance();
        return GsCamera.actief() && !mc.options.hideGui;
    }

    // ---- under the interface: true tile, item names ---------------------------------------------------------------------------

    static void tekenWereld(GuiGraphicsExtractor g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (!inGuhscape() || mc.level == null) {
            return;
        }
        if (echt != null && GsInstellingLijst.aan(GsInstellingLijst.ECHTE_TEGEL) && System.currentTimeMillis() - tikTijd < 3000) {
            tegel(g, echt, ECHT);
        }
        if (GsInstellingLijst.aan(GsInstellingLijst.NAMEN_GROND) && mc.player != null) {
            grondNamen(g, mc, delta.getGameTimeDeltaPartialTick(false));
        }
    }

    /** The names of the items on the ground (up to 14 blocks away), stacked when several lie on one tile. */
    private static void grondNamen(GuiGraphicsExtractor g, Minecraft mc, float partial) {
        Font font = mc.font;
        Map<Long, Integer> perTegel = new HashMap<>();
        int n = 0;
        for (Entity e : mc.level.entitiesForRendering()) {
            if (!(e instanceof ItemEntity it) || e.distanceToSqr(mc.player) > 14 * 14 || n >= 40) {
                continue;
            }
            n++;
            long tegel = e.blockPosition().asLong();
            int rij = perTegel.merge(tegel, 1, Integer::sum) - 1;
            double[] s = GsCamera.opScherm(e.getPosition(partial).add(0, 0.55, 0));
            if (s == null) {
                continue;
            }
            MutableComponent t = it.getItem().getHoverName().copy();
            if (it.getItem().getCount() > 1) {
                t.append(Component.literal(" (" + it.getItem().getCount() + ")"));
            }
            int x = (int) Math.round(s[0]) - font.width(t) / 2, y = (int) Math.round(s[1]) - 10 - rij * 10;
            g.text(font, t, x, y, NAAM, true);
        }
    }

    /** The outline of a tile on the ground (as kern's walk target, own colour, a bit thicker). */
    private static void tegel(GuiGraphicsExtractor g, BlockPos t, int kleur) {
        Minecraft mc = Minecraft.getInstance();
        double y = (mc.level != null ? GsPad.standY(mc.level, t) : t.getY()) + 0.03;
        Vec3[] hoek = {new Vec3(t.getX(), y, t.getZ()), new Vec3(t.getX() + 1, y, t.getZ()), new Vec3(t.getX() + 1, y, t.getZ() + 1),
                new Vec3(t.getX(), y, t.getZ() + 1)};
        double[][] s = new double[4][];
        for (int i = 0; i < 4; i++) {
            s[i] = GsCamera.opScherm(hoek[i]);
            if (s[i] == null) {
                return;
            }
        }
        for (int i = 0; i < 4; i++) {
            lijn(g, s[i][0], s[i][1], s[(i + 1) % 4][0], s[(i + 1) % 4][1], kleur);
        }
    }

    private static void lijn(GuiGraphicsExtractor g, double x0, double y0, double x1, double y1, int kleur) {
        double dx = x1 - x0, dy = y1 - y0;
        float len = (float) Math.sqrt(dx * dx + dy * dy);
        if (len < 0.5f) {
            return;
        }
        g.pose().pushMatrix();
        g.pose().translate((float) x0, (float) y0);
        g.pose().rotate((float) Math.atan2(dy, dx));
        g.pose().scale(0.5f, 0.5f);
        g.fill(0, -1, Math.round(len * 2), 2, kleur);
        g.pose().popMatrix();
    }

    // ---- above the interface: the metronome lantern ---------------------------------------------------------------------------

    static void tekenBoven(GuiGraphicsExtractor g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (!GsInstellingenUi.actief() || mc.options.hideGui || !GsInstellingLijst.aan(GsInstellingLijst.METRONOOM)) {
            return;
        }
        float s = GsInstellingenUi.schaal();
        g.pose().pushMatrix();
        g.pose().scale(s, s);
        int x = GsInstellingenUi.minimapX() + 88, y = GsInstellingenUi.minimapY() + 86;
        long sinds = System.currentTimeMillis() - tikTijd;
        double gloed = tikTijd == 0 ? 0 : Math.max(0, 1 - sinds / 450.0);
        int kleur = tikNr % 2 == 0 ? 0xFF6FB5 : 0xFFE060;
        // the lantern: a little roof, a dark frame, the light inside (bright on the tick, dim after)
        g.fill(x + 1, y, x + 8, y + 1, 0xFF2A1A10);
        g.fill(x, y + 1, x + 9, y + 2, 0xFF4C301D);
        g.fill(x, y + 2, x + 9, y + 12, 0xFF1A1210);
        int a = 60 + (int) Math.round(195 * gloed);
        g.fill(x + 1, y + 3, x + 8, y + 11, (a << 24) | kleur);
        if (gloed > 0.3) {
            g.fill(x + 2, y + 4, x + 4, y + 6, 0xC0FFFFFF);
        }
        g.fill(x + 4, y + 2, x + 5, y + 12, 0x80000000);   // (the bars of the lantern)
        g.fill(x + 1, y + 7, x + 8, y + 8, 0x80000000);
        g.pose().popMatrix();
    }

    // ---- kern's hitsplats -----------------------------------------------------------------------------------------------------

    /**
     * Called by {@code GsOverlay.splatTeken} before it draws a splat at (cx, cy): bigger hitsplats on -> the pose moves there and
     * scales 1.5x, the splat is drawn around 0,0 (returns true); {@link #splatKlaar} restores the pose.
     */
    public static boolean groteSplats(GuiGraphicsExtractor g, int cx, int cy) {
        geschaald = GsInstellingLijst.aan(GsInstellingLijst.GROTE_SPLATS);
        if (!geschaald) {
            return false;
        }
        g.pose().pushMatrix();
        g.pose().translate(cx, cy);
        g.pose().scale(1.5f, 1.5f);
        return true;
    }

    public static void splatKlaar(GuiGraphicsExtractor g) {
        if (geschaald) {
            g.pose().popMatrix();
            geschaald = false;
        }
    }
}
