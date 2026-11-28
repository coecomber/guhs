package nl.juiced.guhs.feature.vadsrijk.zone7.raid.client;

import javax.annotation.Nullable;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import nl.juiced.guhs.feature.vadsrijk.kern.client.RijkHud;
import nl.juiced.guhs.feature.vadsrijk.zone7.raid.Z7RaidPayloads;

/**
 * Z7-RAID: the raid HUD of De Wijstoren (only while you are in the raid group): the raid frames for up to 10 players (a muted
 * member shows "stil"), the floor + boss, the fight timer, wipes. In the silence some hints fall away: the corner tip box is hidden
 * ({@link RijkHud#STIL_VERBORGEN}), the boss casts have no name; instead a big grey "GEDEMPT" line while YOU are muted.
 * Drawn through {@code RijkHud.voegToe("z7raid", ...)} (movable in the HUD editor).
 */
public final class Z7RaidHud {
    @Nullable
    private static CompoundTag staat;
    private static long ontvangen;

    private Z7RaidHud() {
    }

    static void init() {
        Z7RaidPayloads.ontvanger = t -> {
            staat = t.isEmpty() ? null : t;
            ontvangen = System.currentTimeMillis();
        };
        RijkHud.voegToe("z7raid", 141, Z7RaidHud::teken);
        RijkHud.STIL_VERBORGEN.add(id -> "tip".equals(id) && stil());
    }

    /** A fresh raid state is there. */
    static boolean actief() {
        return staat != null && System.currentTimeMillis() - ontvangen < 2500;
    }

    static boolean stil() {
        return actief() && staat.getBooleanOr("stil", false);
    }

    static boolean gedempt() {
        return actief() && staat.getIntOr("gedempt", 0) > 0;
    }

    private static int kleur(String klasse) {
        return switch (klasse) {
            case "knuffelridder" -> 0xFFFF8AC8;
            case "pluisjager" -> 0xFF8AE07A;
            case "vadsmagier" -> 0xFF8AC8FF;
            case "nep" -> 0xFF9A9AA6;
            default -> 0xFFE0D0FF;
        };
    }

    private static String tijd(int s) {
        return s < 0 ? "-" : String.format("%d:%02d", s / 60, s % 60);
    }

    static void teken(GuiGraphicsExtractor g, Font f, int w, int h, float pt) {
        CompoundTag t = staat;
        boolean bewerken = Minecraft.getInstance().screen instanceof nl.juiced.guhs.feature.vadsrijk.hud.client.HudBewerker;
        int[] plek = RijkHud.plek("z7raid", w, h);
        if (t == null || !actief() || Minecraft.getInstance().options.hideGui) {
            if (bewerken) {
                g.fill(plek[0] - 3, plek[1] - 3, plek[0] + plek[2] + 3, plek[1] + 40, 0xA0181820);
                g.fill(plek[0] - 3, plek[1] - 3, plek[0] + plek[2] + 3, plek[1] - 2, 0xFFB0B0C8);
                g.text(f, Component.translatable("vadsrijk.z7raid.hud.voorbeeld"), plek[0], plek[1], 0xFFFFE27A, true);
            }
            return;
        }
        int gedempt = t.getIntOr("gedempt", 0);
        if (gedempt > 0) {
            String s = Component.translatable("vadsrijk.z7raid.hud.gedempt", (gedempt + 19) / 20).getString();
            g.pose().pushMatrix();
            g.pose().translate(w / 2f, h / 2f - 40);
            g.pose().scale(1.6f, 1.6f);
            g.text(f, Component.literal(s), -f.width(s) / 2, 0, 0xFFB8B8C8, true);
            g.pose().popMatrix();
        }
        int breed = 118, x = plek[0], y = plek[1];
        int verd = t.getIntOr("verdieping", 1);
        ListTag leden = t.getListOrEmpty("leden");
        int hoog = 34 + leden.size() * 11;
        g.fill(x - 3, y - 3, x + breed + 3, y + hoog, 0xA0181820);
        g.fill(x - 3, y - 3, x + breed + 3, y - 2, 0xFFB0B0C8);
        Component kop = verd > 3 ? Component.translatable("vadsrijk.z7raid.hud.klaar")
                : Component.translatable("vadsrijk.z7raid.hud.verdieping", verd, Component.translatable(t.getStringOr("baas", "")));
        g.text(f, kop, x, y, 0xFFFFE27A, true);
        int gevecht = t.getIntOr("gevecht", -1), enrage = t.getIntOr("enrage", 0);
        String klok = gevecht < 0 ? Component.translatable("vadsrijk.z7raid.hud.rust").getString() : tijd(gevecht) + (enrage > 0 ? " / " + tijd(enrage) : "");
        int kleurKlok = gevecht >= 0 && enrage > 0 && gevecht >= enrage ? 0xFFFF5A5A : gevecht >= 0 && enrage > 0 && enrage - gevecht < 60 ? 0xFFFFB04A : 0xFFE0E0E0;
        g.text(f, Component.translatable("vadsrijk.z7raid.hud.klok", klok).append(t.getBooleanOr("stil", false) ? "  " + Component.translatable("vadsrijk.z7raid.hud.stilte").getString() : ""),
                x, y + 10, kleurKlok, true);
        g.text(f, Component.translatable("vadsrijk.z7raid.hud.wipes", t.getIntOr("wipes", 0), tijd(t.getIntOr("totaal", 0)), t.getIntOr("n", 1)), x, y + 20,
                0xFFC8C8D8, true);
        int ry = y + 32;
        for (Tag tag : leden) {
            if (!(tag instanceof CompoundTag l)) {
                continue;
            }
            boolean weg = l.getBooleanOr("weg", false), flauw = l.getBooleanOr("flauw", false), binnen = l.getBooleanOr("binnen", true), stil = l.getBooleanOr("stil", false);
            float vads = l.getFloatOr("vads", 0), max = Math.max(1, l.getFloatOr("max", 1));
            int k = kleur(l.getStringOr("klasse", ""));
            g.fill(x, ry, x + breed, ry + 10, 0xFF222230);
            if (!weg) {
                int vol = (int) ((breed - 2) * Math.max(0, Math.min(1, vads / max)));
                g.fill(x + 1, ry + 1, x + 1 + vol, ry + 9, flauw ? 0xFF5A4A5A : stil ? 0xC08A8A9A : (k & 0x00FFFFFF) | 0xC0000000);
            }
            g.fill(x, ry, x + 2, ry + 10, k);
            String naam = l.getStringOr("naam", "?");
            if (f.width(naam) > breed - 40) {
                naam = f.plainSubstrByWidth(naam, breed - 44) + "..";
            }
            g.text(f, Component.literal(naam), x + 4, ry + 1, weg || !binnen ? 0xFF8A8A8A : 0xFFFFFFFF, true);
            String rechts = weg ? Component.translatable("vadsrijk.z7raid.hud.weg").getString()
                    : flauw ? Component.translatable("vadsrijk.z7raid.hud.flauw").getString()
                            : !binnen ? Component.translatable("vadsrijk.z7raid.hud.buiten").getString()
                                    : stil ? Component.translatable("vadsrijk.z7raid.hud.stil").getString() : (int) (100 * vads / max) + "%";
            g.text(f, Component.literal(rechts), x + breed - 2 - f.width(rechts), ry + 1, flauw ? 0xFFFF8A8A : stil ? 0xFFB8B8C8 : 0xFFE0E0E0, true);
            ry += 11;
        }
    }
}
