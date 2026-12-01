package nl.juiced.guhs.feature.vadsrijk.zone8.rijdieren.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.steekspel.SteekRit;
import nl.juiced.guhs.taal.Tekst;

/**
 * Zone 8, the joust's HUD: the names and the score, the three hoof beats (a ring that closes: press W when it is shut), the lance point
 * (your crosshair with the wobble on it) while aiming, and your shield. Drawn only while the server says you are in a duel.
 */
final class SteekHud {
    private static CompoundTag staat = new CompoundTag();
    private static Component naam = Component.empty();
    private static final String K = "vadsrijk.z8spelen.steek.";

    private SteekHud() {
    }

    static void ontvang(CompoundTag t) {
        staat = t;
        naam = t.isEmpty() ? Component.empty() : Tekst.get(t, "naam");
    }

    static void wis() {
        staat = new CompoundTag();
    }

    static void teken(GuiGraphicsExtractor g, Font f, int w, int h, float pt) {
        Minecraft mc = Minecraft.getInstance();
        if (staat.isEmpty() || mc.level == null || mc.player == null) {
            return;
        }
        // the panel: rit, names, score
        int b = 170, x = (w - b) / 2, y = 6 + nl.juiced.guhs.feature.vadsrijk.kern.client.RijkHud.bovenVrij();
        g.fill(x - 1, y - 1, x + b + 1, y + 27, 0xFFE8C860);
        g.fill(x, y, x + b, y + 26, 0xC0301828);
        g.centeredText(f, Component.translatable(K + "rit", staat.getIntOr("rit", 1), SteekRit.RITTEN), w / 2, y + 3, 0xFFFFE8B0);
        g.text(f, Component.translatable(K + "jij"), x + 6, y + 14, 0xFFFFFFFF, false);
        int nb = Math.min(f.width(naam), 96);
        g.enableScissor(x + b - 6 - nb, y + 12, x + b - 4, y + 25);
        g.text(f, naam, x + b - 6 - nb, y + 14, 0xFFFFD0E0, false);
        g.disableScissor();
        g.centeredText(f, staat.getIntOr("ik", 0) + " - " + staat.getIntOr("hij", 0), w / 2, y + 14, 0xFFFFE060);

        long start = staat.getLongOr("start", -1);
        double t = start < 0 ? -1 : mc.level.getGameTime() - start + pt;
        int cx = w / 2, cy = h / 2;
        schild(g, f, w, h);
        if (t < 0 || t > SteekRit.KLAP) {
            if (t < 0) {
                g.centeredText(f, Component.translatable(K + "uitleg"), cx, h - 62, 0xFFE0E0E0);
            }
            return;
        }
        int[] slag = staat.getIntArray("slag").orElse(new int[0]);
        if (t < SteekRit.SLAGEN[2] + SteekRit.GOED + 2) {
            for (int i = 0; i < SteekRit.SLAGEN.length; i++) {
                int px = cx + (i - 1) * 30, py = cy + 34;
                int q = i < slag.length ? slag[i] : -1;
                int kleur = q == 2 ? 0xFFFFD84A : q == 1 ? 0xFF8CE08C : q == 0 ? 0xFF806060 : 0xFFFFFFFF;
                blok(g, px, py, 6, kleur);
                double over = SteekRit.SLAGEN[i] - t;
                if (q < 0 && over > -2 && over < 14) {
                    int r = 6 + (int) Math.max(0, over * 1.5);
                    rand(g, px, py, r, Math.abs(over) <= SteekRit.PERFECT ? 0xFFFFE060 : 0xB0FFFFFF);
                }
            }
            g.centeredText(f, Component.translatable(K + "hoefslag"), cx, cy + 48, 0xFFFFF0A0);
        }
        // the lance point: the crosshair plus the wobble (the same numbers as the server's)
        if (t > SteekRit.SLAGEN[1]) {
            double[] z = SteekRit.zwabber(staat.getLongOr("seed", 0), Math.min(t, SteekRit.SLOT), staat.getIntOr("slagen", 0));
            double pp = h / 2.0 / Math.tan(Math.toRadians(mc.options.fov().get() / 2.0));
            int px = cx + (int) Math.round(Math.tan(Math.toRadians(z[0])) * pp), py = cy + (int) Math.round(Math.tan(Math.toRadians(z[1])) * pp);
            boolean vast = t >= SteekRit.SLOT;
            int kleur = vast ? 0xFFFF5050 : 0xFFFFE060;
            rand(g, px, py, 7, kleur);
            g.fill(px - 1, py - 1, px + 1, py + 1, kleur);
            g.fill(px - 10, py, px - 6, py + 1, kleur);
            g.fill(px + 6, py, px + 10, py + 1, kleur);
            if (t < SteekRit.SLOT) {
                int bw = (int) (60 * Mth.clamp((SteekRit.SLOT - t) / (SteekRit.SLOT - SteekRit.SLAGEN[2]), 0, 1));
                g.fill(cx - 30, cy + 64, cx + 30, cy + 66, 0x80000000);
                g.fill(cx - 30, cy + 64, cx - 30 + bw, cy + 66, 0xFF60D0FF);
            }
        }
    }

    /** Your shield: three places on the left of the hotbar, the chosen one lit, with its key. */
    private static void schild(GuiGraphicsExtractor g, Font f, int w, int h) {
        int nu = staat.getIntOr("schild", 1), x = w / 2 - 120, y = h - 60;
        String[] toets = {"D", "S", "A"};
        for (int i = 2; i >= 0; i--) {
            int yy = y + (2 - i) * 14;
            boolean aan = i == nu;
            g.fill(x, yy, x + 12, yy + 12, aan ? 0xFFFFD84A : 0x80303030);
            g.centeredText(f, toets[i], x + 6, yy + 2, aan ? 0xFF402000 : 0xFFC0C0C0);
            if (aan) {
                g.text(f, Component.translatable(K + "schild", Component.translatable(K + "hoogte." + i)), x + 16, yy + 2, 0xFFFFE8B0, true);
            }
        }
    }

    private static void blok(GuiGraphicsExtractor g, int x, int y, int r, int kleur) {
        g.fill(x - r + 2, y - r + 2, x + r - 2, y + r - 2, kleur);
        rand(g, x, y, r, 0xFF402040);
    }

    private static void rand(GuiGraphicsExtractor g, int x, int y, int r, int kleur) {
        g.fill(x - r, y - r, x + r, y - r + 1, kleur);
        g.fill(x - r, y + r - 1, x + r, y + r, kleur);
        g.fill(x - r, y - r, x - r + 1, y + r, kleur);
        g.fill(x + r - 1, y - r, x + r, y + r, kleur);
    }
}
