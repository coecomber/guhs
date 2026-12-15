package nl.juiced.guhs.feature.guhscape.client;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.guhscape.client.camera.GsCamera;
import nl.juiced.guhs.feature.guhscape.kern.GsPayloads;

/**
 * What Guhscape draws over the world (2D, projected with the camera's own maths, {@link GsCamera#opScherm}):
 * <ul>
 *   <li>under the interface: hitsplats (red with the damage, blue for a miss) on the body, the HP bar above the head for a few
 *   seconds after a hit, the outline of the tile you are walking to;</li>
 *   <li>on top: the hover text top left ("Hakken Boom / 2 meer opties"), the click cross (yellow = walk, red = an action) and the
 *   right-click menu.</li>
 * </ul>
 */
public final class GsOverlay {
    public static final long SPLAT_MS = 1200, BALK_MS = 6000, KRUIS_MS = 420;
    private static final int ROOD = 0xFFC8201E, BLAUW = 0xFF2A6FD0, GROEN = 0xFF30D040, BALK_ROOD = 0xFFD02020;

    private record Splat(int schade, int soort, long tijd) {
    }

    private static final class Balk {
        int hp, max;
        long tijd;
    }

    private static final Map<Integer, List<Splat>> SPLATS = new HashMap<>();
    private static final Map<Integer, Balk> BALKEN = new HashMap<>();
    private static double kruisX, kruisY;
    private static long kruisTijd;
    private static boolean kruisRood;

    private GsOverlay() {
    }

    static void reset() {
        SPLATS.clear();
        BALKEN.clear();
        kruisTijd = 0;
    }

    static void splat(GsPayloads.Splat s) {
        long nu = System.currentTimeMillis();
        List<Splat> l = SPLATS.computeIfAbsent(s.entity(), k -> new ArrayList<>());
        l.add(new Splat(s.schade(), s.soort(), nu));
        while (l.size() > 4) {
            l.remove(0);
        }
        Balk b = BALKEN.computeIfAbsent(s.entity(), k -> new Balk());
        b.hp = s.hp();
        b.max = Math.max(1, s.max());
        b.tijd = nu;
    }

    /** The click cross at this point of the GUI (red: an action, yellow: walking). */
    static void kruis(double x, double y, boolean rood) {
        kruisX = x;
        kruisY = y;
        kruisRood = rood;
        kruisTijd = System.currentTimeMillis();
    }

    // =====================================================================================================================
    // under the interface: splats, bars, the walk target
    // =====================================================================================================================

    static void tekenWereld(GuiGraphicsExtractor g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (!GsCamera.actief() || mc.level == null || mc.options.hideGui) {
            return;
        }
        float partial = delta.getGameTimeDeltaPartialTick(false);
        long nu = System.currentTimeMillis();
        BlockPos doel = GsLoopClient.doelTile;
        if (doel != null && nl.juiced.guhs.feature.guhscape.client.instellingen.GsInstellingen.aan("hulp.bestemming", true)) {   // (golf 3: hulpje on/off)
            tegel(g, doel, 0xC0FFE040);
        }
        Font font = mc.font;
        for (Iterator<Map.Entry<Integer, Balk>> it = BALKEN.entrySet().iterator(); it.hasNext();) {
            Map.Entry<Integer, Balk> e = it.next();
            Entity en = mc.level.getEntity(e.getKey());
            if (en == null || nu - e.getValue().tijd > BALK_MS) {
                it.remove();
                continue;
            }
            Vec3 p = en.getPosition(partial).add(0, hoogte(en) + 0.45, 0);
            double[] s = GsCamera.opScherm(p);
            if (s == null) {
                continue;
            }
            Balk b = e.getValue();
            int w = 30, x = (int) Math.round(s[0]) - w / 2, y = (int) Math.round(s[1]);
            int groen = Math.round(w * Mth.clamp(b.hp / (float) b.max, 0f, 1f));
            g.fill(x - 1, y - 1, x + w + 1, y + 5, 0xC0000000);
            g.fill(x, y, x + groen, y + 4, GROEN);
            g.fill(x + groen, y, x + w, y + 4, BALK_ROOD);
        }
        for (Iterator<Map.Entry<Integer, List<Splat>>> it = SPLATS.entrySet().iterator(); it.hasNext();) {
            Map.Entry<Integer, List<Splat>> e = it.next();
            e.getValue().removeIf(sp -> nu - sp.tijd > SPLAT_MS);
            Entity en = mc.level.getEntity(e.getKey());
            if (en == null || e.getValue().isEmpty()) {
                it.remove();
                continue;
            }
            Vec3 p = en.getPosition(partial).add(0, hoogte(en) * 0.5, 0);
            double[] s = GsCamera.opScherm(p);
            if (s == null) {
                continue;
            }
            List<Splat> l = e.getValue();
            for (int i = 0; i < l.size(); i++) {
                // (more than one at once: side by side, as in the genre)
                int ox = l.size() == 1 ? 0 : (i % 2 == 0 ? -9 : 9) * (i < 2 ? 1 : 0);
                int oy = i < 2 ? 0 : -14;
                Splat sp = l.get(i);
                float leeftijd = (nu - sp.tijd) / (float) SPLAT_MS;
                int x = (int) Math.round(s[0]) + ox, y = (int) Math.round(s[1]) + oy - (int) (leeftijd * 4);
                splatTeken(g, font, x, y, sp);
            }
        }
    }

    /** Visible height for the bar/splat anchor: in Guhscape every player is drawn as a guh avatar (slice poppetje),
     *  which is only 0.8 high while the player hitbox stays 1.8, so use the guh's height for players. */
    private static double hoogte(Entity en) {
        return en instanceof Player ? GUH_HOOGTE : en.getBbHeight();
    }

    private static final double GUH_HOOGTE = 0.8;   // ModEntities.GUH .sized(0.9f, 0.8f)

    private static void splatTeken(GuiGraphicsExtractor g, Font font, int cx, int cy, Splat sp) {
        int kleur = sp.soort == GsPayloads.SPLAT_MIS ? BLAUW : sp.soort == GsPayloads.SPLAT_HEEL ? 0xFF30A040 : ROOD;
        if (nl.juiced.guhs.feature.guhscape.client.instellingen.GsHulpjes.groteSplats(g, cx, cy)) {   // (golf 3: bigger hitsplats, drawn around 0,0 at 1.5x)
            cx = 0;
            cy = 0;
        }
        rondje(g, cx, cy, 7, 0xFF1A0A08);
        rondje(g, cx, cy, 6, kleur);
        rondje(g, cx - 2, cy - 2, 2, licht(kleur));
        String t = Integer.toString(sp.schade);
        g.text(font, t, cx - font.width(t) / 2, cy - 3, 0xFFFFFFFF, true);
        nl.juiced.guhs.feature.guhscape.client.instellingen.GsHulpjes.splatKlaar(g);   // (golf 3)
    }

    /** The colour a third of the way to white (the shine on a splat). */
    private static int licht(int kleur) {
        int r = (kleur >> 16) & 0xFF, gr = (kleur >> 8) & 0xFF, b = kleur & 0xFF;
        r += (255 - r) / 3;
        gr += (255 - gr) / 3;
        b += (255 - b) / 3;
        return 0xFF000000 | r << 16 | gr << 8 | b;
    }

    /** A filled disc of radius r (in GUI pixels), one row at a time. */
    private static void rondje(GuiGraphicsExtractor g, int cx, int cy, int r, int kleur) {
        for (int dy = -r; dy <= r; dy++) {
            int half = (int) Math.round(Math.sqrt(r * r - dy * dy + 0.25));
            g.fill(cx - half, cy + dy, cx + half + 1, cy + dy + 1, kleur);
        }
    }

    /** The outline of a tile on the ground. */
    private static void tegel(GuiGraphicsExtractor g, BlockPos t, int kleur) {
        Minecraft mc = Minecraft.getInstance();
        double y = t.getY() + 0.02;
        if (mc.level != null) {
            y = nl.juiced.guhs.feature.guhscape.kern.GsPad.standY(mc.level, t) + 0.02;
        }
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

    /** A thin line between two GUI points. */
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
        g.fill(0, -1, Math.round(len * 2), 1, kleur);
        g.pose().popMatrix();
    }

    // =====================================================================================================================
    // on top: hover text, the click cross, the menu
    // =====================================================================================================================

    static void tekenBoven(GuiGraphicsExtractor g) {
        Minecraft mc = Minecraft.getInstance();
        if (!GsCamera.actief() || mc.options.hideGui || mc.screen != null) {
            return;
        }
        double mx = mc.mouseHandler.getScaledXPos(mc.getWindow()), my = mc.mouseHandler.getScaledYPos(mc.getWindow());
        Font font = mc.font;
        // the hover text, top left
        if (!GsContextMenu.isOpen()) {
            List<GsMenuRegel> r = GsInvoer.hover();
            if (!r.isEmpty()) {
                net.minecraft.network.chat.MutableComponent t = r.get(0).tekst().copy();
                if (r.size() > 1) {
                    t.append(net.minecraft.network.chat.Component.translatable("gui.guhs.guhscape.meer_opties", r.size() - 1).withColor(0xFFFFFFFF));
                }
                g.text(font, t, 4, 4, 0xFFFFFFFF, true);
            }
        }
        // the click cross: 4 frames, getting smaller
        long leeftijd = System.currentTimeMillis() - kruisTijd;
        if (leeftijd < KRUIS_MS) {
            int frame = (int) (leeftijd * 4 / KRUIS_MS);
            int r = 5 - frame;
            int kleur = kruisRood ? 0xFFFF2020 : 0xFFFFE020;
            int x = (int) Math.round(kruisX), y = (int) Math.round(kruisY);
            for (int i = -r; i <= r; i++) {
                g.fill(x + i, y + i, x + i + 1, y + i + 1, kleur);
                g.fill(x + i, y - i, x + i + 1, y - i + 1, kleur);
                g.fill(x + i + 1, y + i, x + i + 2, y + i + 1, 0x80000000);
                g.fill(x + i + 1, y - i, x + i + 2, y - i + 1, 0x80000000);
            }
        }
        GsContextMenu.teken(g, mx, my);
    }
}
