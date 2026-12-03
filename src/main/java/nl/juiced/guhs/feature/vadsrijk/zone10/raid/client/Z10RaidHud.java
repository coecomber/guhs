package nl.juiced.guhs.feature.vadsrijk.zone10.raid.client;

import javax.annotation.Nullable;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import nl.juiced.guhs.feature.vadsrijk.kern.client.RijkHud;
import nl.juiced.guhs.feature.vadsrijk.zone10.raid.Z10RaidPayloads;

/**
 * Zone 10 raid: the raid HUD of De Grote Pers (only while you are in the raid group and inside): the frames for up to 10 players, the part,
 * the fight timer, wipes, your cushion, the bars of the stop (valves, the press, kandij, brakes, the third Duim, Zacht, the ceiling). Drawn
 * through {@code RijkHud.voegToe("zone10raid", ...)} (movable in the HUD editor). And Drukduim's words: one big word in the middle of the
 * screen per beat (gold = his left thumb, blue = his right thumb).
 */
public final class Z10RaidHud {
    @Nullable
    private static CompoundTag staat;
    private static long ontvangen;
    @Nullable
    private static String woord;
    private static int woordKleur;
    private static long woordTot;

    private Z10RaidHud() {
    }

    static void init() {
        Z10RaidPayloads.ontvanger = t -> {
            if (t.contains("woord")) {
                woord = t.getStringOr("woord", "");
                woordKleur = t.getIntOr("kleur", 0xF2C25A);
                woordTot = System.currentTimeMillis() + t.getIntOr("duur", 20) * 50L;
                return;
            }
            staat = t.isEmpty() ? null : t;
            ontvangen = System.currentTimeMillis();
        };
        RijkHud.voegToe("zone10raid", 142, Z10RaidHud::teken);
        RijkHud.voegToe("zone10raid_woord", 143, Z10RaidHud::woord);
    }

    /** A fresh raid state is there. */
    static boolean actief() {
        return staat != null && System.currentTimeMillis() - ontvangen < 2500;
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

    /** Drukduim's word of this beat, big in the middle. */
    static void woord(GuiGraphicsExtractor g, Font f, int w, int h, float pt) {
        String k = woord;
        if (k == null || System.currentTimeMillis() > woordTot || Minecraft.getInstance().options.hideGui) {
            return;
        }
        Component c = Component.translatable(k);
        float s = 3f;
        int tw = f.width(c);
        g.pose().pushMatrix();
        g.pose().translate(w / 2f, h * 0.30f);
        g.pose().scale(s, s);
        g.text(f, c, -tw / 2, 0, 0xFF000000 | woordKleur, true);
        g.pose().popMatrix();
    }

    static void teken(GuiGraphicsExtractor g, Font f, int w, int h, float pt) {
        CompoundTag t = staat;
        boolean bewerken = Minecraft.getInstance().screen instanceof nl.juiced.guhs.feature.vadsrijk.hud.client.HudBewerker;
        int[] plek = RijkHud.plek("zone10raid", w, h);
        if (t == null || !actief() || Minecraft.getInstance().options.hideGui) {
            if (bewerken) {
                g.fill(plek[0] - 3, plek[1] - 3, plek[0] + plek[2] + 3, plek[1] + 40, 0xA0201A18);
                g.fill(plek[0] - 3, plek[1] - 3, plek[0] + plek[2] + 3, plek[1] - 2, 0xFF9AA0AC);
                g.text(f, Component.translatable("vadsrijk.zone10raid.hud.voorbeeld"), plek[0], plek[1], 0xFFFFD8EC, true);
            }
            return;
        }
        int breed = 118, x = plek[0], y = plek[1];
        int deel = t.getIntOr("deel", 1);
        ListTag leden = t.getListOrEmpty("leden"), balken = t.getListOrEmpty("extra");
        boolean kandij = t.contains("kandij");
        int hoog = 44 + leden.size() * 11 + balken.size() * 13 + (kandij ? 10 : 0);
        g.fill(x - 3, y - 3, x + breed + 3, y + hoog, 0xA0201A18);
        g.fill(x - 3, y - 3, x + breed + 3, y - 2, 0xFF9AA0AC);
        Component kop = deel > 4 ? Component.translatable("vadsrijk.zone10raid.hud.klaar")
                : Component.translatable("vadsrijk.zone10raid.hud.deel", deel, Component.translatable("vadsrijk.zone10raid.deel." + deel));
        g.text(f, kop, x, y, 0xFFFFD8EC, true);
        int gevecht = t.getIntOr("gevecht", -1), enrage = t.getIntOr("enrage", 0);
        String klok = gevecht < 0 ? Component.translatable("vadsrijk.zone10raid.hud.rust").getString() : tijd(gevecht) + (enrage > 0 ? " / " + tijd(enrage) : "");
        int kleurKlok = gevecht >= 0 && enrage > 0 && gevecht >= enrage ? 0xFFFF5A5A : gevecht >= 0 && enrage > 0 && enrage - gevecht < 60 ? 0xFFFFB04A : 0xFFE0E0E0;
        g.text(f, Component.translatable("vadsrijk.zone10raid.hud.klok", klok), x, y + 10, kleurKlok, true);
        g.text(f, Component.translatable("vadsrijk.zone10raid.hud.wipes", t.getIntOr("wipes", 0), tijd(t.getIntOr("totaal", 0)), t.getIntOr("n", 1)), x, y + 20,
                0xFFC8C8D8, true);
        g.text(f, Component.translatable(t.getBooleanOr("kussen", false) ? "vadsrijk.zone10raid.hud.kussen.ja" : "vadsrijk.zone10raid.hud.kussen.nee"), x, y + 30,
                t.getBooleanOr("kussen", false) ? 0xFFFFB8D8 : 0xFF9A9AA6, true);
        int ry = y + 42;
        if (kandij) {
            g.text(f, Component.translatable("vadsrijk.zone10raid.hud.draagt", t.getIntOr("kandij", 0)), x, ry, 0xFFFFC8F0, true);
            ry += 10;
        }
        for (Tag tag : balken) {
            if (!(tag instanceof CompoundTag b)) {
                continue;
            }
            float f0 = Math.max(0, Math.min(1, b.getFloatOr("f", 0)));
            g.fill(x, ry, x + breed, ry + 11, 0xFF2A2230);
            g.fill(x + 1, ry + 1, x + 1 + (int) ((breed - 2) * f0), ry + 10, b.getBooleanOr("u", false) ? 0xFF5AC070 : 0xFFD8A23A);
            g.text(f, Component.translatable(b.getStringOr("k", ""), Math.round(f0 * 100)), x + 4, ry + 2, 0xFFFFFFFF, true);
            ry += 13;
        }
        for (Tag tag : leden) {
            if (!(tag instanceof CompoundTag l)) {
                continue;
            }
            boolean weg = l.getBooleanOr("weg", false), flauw = l.getBooleanOr("flauw", false), binnen = l.getBooleanOr("binnen", true);
            float vads = l.getFloatOr("vads", 0), max = Math.max(1, l.getFloatOr("max", 1));
            int k = kleur(l.getStringOr("klasse", ""));
            g.fill(x, ry, x + breed, ry + 10, 0xFF222230);
            if (!weg) {
                int vol = (int) ((breed - 2) * Math.max(0, Math.min(1, vads / max)));
                g.fill(x + 1, ry + 1, x + 1 + vol, ry + 9, flauw ? 0xFF5A4A5A : (k & 0x00FFFFFF) | 0xC0000000);
            }
            g.fill(x, ry, x + 2, ry + 10, k);
            String naam = l.getStringOr("naam", "?");
            if (f.width(naam) > breed - 40) {
                naam = f.plainSubstrByWidth(naam, breed - 44) + "..";
            }
            g.text(f, Component.literal(naam), x + 4, ry + 1, weg || !binnen ? 0xFF8A8A8A : 0xFFFFFFFF, true);
            String rechts = weg ? Component.translatable("vadsrijk.zone10raid.hud.weg").getString()
                    : flauw ? Component.translatable("vadsrijk.zone10raid.hud.flauw").getString()
                            : !binnen ? Component.translatable("vadsrijk.zone10raid.hud.buiten").getString()
                                    : (int) (100 * vads / max) + "%";
            g.text(f, Component.literal(rechts), x + breed - 2 - f.width(rechts), ry + 1, flauw ? 0xFFFF8A8A : 0xFFE0E0E0, true);
            ry += 11;
        }
    }
}
