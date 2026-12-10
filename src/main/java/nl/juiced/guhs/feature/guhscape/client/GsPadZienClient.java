package nl.juiced.guhs.feature.guhscape.client;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.util.List;
import java.util.Locale;

import javax.annotation.Nullable;

import com.mojang.logging.LogUtils;

import org.slf4j.Logger;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.common.NeoForge;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.feature.guhscape.client.camera.GsCamera;
import nl.juiced.guhs.feature.guhscape.kern.GsPad;
import nl.juiced.guhs.feature.guhscape.kern.GsPadZien;

/**
 * Dev help for the walking (1.14 loop fix), client side:
 * <ul>
 *   <li>{@code /guhs guhscape pad zien}: the planned path drawn on the ground (green dots from your guh to the goal, a red last
 *   tile when the goal itself can't be reached), so a bad route can be shown in a screenshot;</li>
 *   <li>{@code /guhs guhscape pad meet <label> [fps]}: every frame the camera, your guh (as drawn) and the game time go to
 *   {@code run/gs_loopmeting.csv} until {@code pad meet stop} (the smoothness numbers in RAPPORT_loop.md).</li>
 * </ul>
 */
public final class GsPadZienClient {
    private static final Logger LOG = LogUtils.getLogger();
    private static List<BlockPos> pad = List.of();
    private static boolean vast;
    @Nullable
    private static BufferedWriter meting;
    private static String label = "";
    private static int vorigeFps = -1;
    @Nullable
    private static net.minecraft.client.InactivityFpsLimit vorigeRust;

    private GsPadZienClient() {
    }

    public static void init(IEventBus modBus) {
        GsPadZien.tegelsOntvanger = t -> {
            pad = t.pad();
            vast = t.vast();
        };
        GsPadZien.meetOntvanger = GsPadZienClient::meet;
        modBus.addListener((RegisterGuiLayersEvent e) -> e.registerBelowAll(Guhs.id("guhscape_pad"), GsPadZienClient::teken));
        NeoForge.EVENT_BUS.addListener((RenderFrameEvent.Post e) -> frame(Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false)));
    }

    // =====================================================================================================================
    // the path on the ground
    // =====================================================================================================================

    private static void teken(GuiGraphicsExtractor g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (pad.isEmpty() || !GsCamera.actief() || mc.level == null || mc.options.hideGui) {
            return;
        }
        double[] vorige = null;
        for (int i = 0; i < pad.size(); i++) {
            BlockPos t = pad.get(i);
            double[] s = GsCamera.opScherm(new Vec3(t.getX() + 0.5, GsPad.standY(mc.level, t) + 0.05, t.getZ() + 0.5));
            if (s == null) {
                vorige = null;
                continue;
            }
            boolean laatste = i == pad.size() - 1;
            int kleur = laatste ? (vast ? 0xE0FF3030 : 0xE0FFE040) : 0xD040FF60;
            if (vorige != null) {
                int n = (int) Math.max(2, Math.hypot(s[0] - vorige[0], s[1] - vorige[1]) / 3);
                for (int k = 1; k < n; k++) {
                    double x = vorige[0] + (s[0] - vorige[0]) * k / n, y = vorige[1] + (s[1] - vorige[1]) * k / n;
                    g.fill((int) x, (int) y, (int) x + 1, (int) y + 1, 0xA040FF60);
                }
            }
            int r = laatste ? 3 : 2;
            g.fill((int) s[0] - r, (int) s[1] - r, (int) s[0] + r + 1, (int) s[1] + r + 1, 0xFF000000);
            g.fill((int) s[0] - r + 1, (int) s[1] - r + 1, (int) s[0] + r, (int) s[1] + r, kleur);
            vorige = s;
        }
    }

    // =====================================================================================================================
    // the frame log
    // =====================================================================================================================

    private static void meet(GsPadZien.Meet m) {
        Minecraft mc = Minecraft.getInstance();
        try {
            if (meting != null) {
                meting.close();
                meting = null;
            }
            if (vorigeFps > 0) {
                mc.options.framerateLimit().set(vorigeFps);
                vorigeFps = -1;
            }
            if (vorigeRust != null) {
                mc.options.inactivityFpsLimit().set(vorigeRust);
                vorigeRust = null;
            }
            if (m.label().isEmpty()) {
                return;
            }
            File f = new File(mc.gameDirectory, "gs_loopmeting.csv");
            boolean nieuw = !f.exists();
            meting = new BufferedWriter(new FileWriter(f, true));
            if (nieuw) {
                meting.write("label,nano,spel,camx,camy,camz,px,py,pz,terug,fps\n");
            }
            label = m.label();
            // (no idle throttling while measuring: AutoCheck gives no input, the game would drop to 30 fps as if you were away)
            vorigeRust = mc.options.inactivityFpsLimit().get();
            mc.options.inactivityFpsLimit().set(net.minecraft.client.InactivityFpsLimit.MINIMIZED);
            if (m.fps() > 0) {
                vorigeFps = mc.options.framerateLimit().get();
                mc.options.framerateLimit().set(m.fps());
            }
        } catch (IOException e) {
            LOG.warn("Guhscape: frame log failed", e);
            meting = null;
        }
    }

    private static void frame(float partial) {
        BufferedWriter w = meting;
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (w == null || p == null || !GsCamera.actief()) {
            return;
        }
        Vec3 c = mc.gameRenderer.getMainCamera().position();
        Vec3 pos = p.getPosition(partial);
        try {
            w.write(String.format(Locale.ROOT, "%s,%d,%.5f,%.5f,%.5f,%.5f,%.5f,%.5f,%.5f,%d,%d%n", label, System.nanoTime(), p.tickCount + partial, c.x, c.y, c.z,
                    pos.x, pos.y, pos.z, GsLoopClient.terugGezet, mc.getFps()));
        } catch (IOException e) {
            meting = null;
        }
    }
}
