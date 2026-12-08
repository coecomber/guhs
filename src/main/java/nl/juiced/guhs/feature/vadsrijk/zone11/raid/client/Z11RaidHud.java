package nl.juiced.guhs.feature.vadsrijk.zone11.raid.client;

import javax.annotation.Nullable;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import nl.juiced.guhs.feature.vadsrijk.kern.client.RijkHud;
import nl.juiced.guhs.feature.vadsrijk.zone11.raid.Camembert;
import nl.juiced.guhs.feature.vadsrijk.zone11.raid.Z11RaidPayloads;

/**
 * Zone 11 raid: the raid HUD of Het Hof van Nooitgenoeg (only while you are in the raid group and inside): the frames for up to 10 players,
 * the part, the fight timer, wipes, your Geefmandje (cookies, socks, flowers), the bars of the stop (rooms, Grijpers, keys, Brie's army, the
 * crust, the melting, the troondeur), the forms Camembert wants (a coloured square with the shape; grey while a hooter talks) and the one you
 * carry. Drawn through {@code RijkHud.voegToe("zone11raid", ...)} (movable in the HUD editor). And the big notes in the middle: Wijsneus'
 * "Daar." and Piepvel's "Piep!".
 */
public final class Z11RaidHud {
    @Nullable
    private static CompoundTag staat;
    private static long ontvangen;
    @Nullable
    private static String noot;
    private static int nootKleur;
    private static long nootTot;
    static final String[] VORMEN = {"●", "■", "▲", "★"};

    private Z11RaidHud() {
    }

    static void init() {
        Z11RaidPayloads.ontvanger = t -> {
            if (t.contains("noot")) {
                noot = t.getStringOr("noot", "");
                nootKleur = t.getIntOr("kleur", 0xFFD86A);
                nootTot = System.currentTimeMillis() + t.getIntOr("duur", 20) * 50L;
                return;
            }
            staat = t.isEmpty() ? null : t;
            ontvangen = System.currentTimeMillis();
        };
        RijkHud.voegToe("zone11raid", 142, Z11RaidHud::teken);
        RijkHud.voegToe("zone11raid_noot", 143, Z11RaidHud::noot);
    }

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

    static void noot(GuiGraphicsExtractor g, Font f, int w, int h, float pt) {
        String k = noot;
        if (k == null || System.currentTimeMillis() > nootTot || Minecraft.getInstance().options.hideGui) {
            return;
        }
        Component c = Component.translatable(k);
        float s = 2.6f;
        int tw = f.width(c);
        g.pose().pushMatrix();
        g.pose().translate(w / 2f, h * 0.30f);
        g.pose().scale(s, s);
        g.text(f, c, -tw / 2, 0, 0xFF000000 | nootKleur, true);
        g.pose().popMatrix();
    }

    /** A form: a square in its colour (grey when unknown) with the shape in it. */
    private static void formulier(GuiGraphicsExtractor g, Font f, int x, int y, int kleur, int vorm) {
        int k = kleur < 0 ? 0xFF8A8A8A : 0xFF000000 | Camembert.KLEUREN[kleur % 4];
        g.fill(x, y, x + 12, y + 12, 0xFFF4F0E4);
        g.fill(x + 1, y + 1, x + 11, y + 11, k);
        if (vorm >= 0) {
            String v = VORMEN[vorm % 4];
            g.text(f, Component.literal(v), x + 6 - f.width(v) / 2, y + 2, 0xFFFFFFFF, true);
        }
    }

    static void teken(GuiGraphicsExtractor g, Font f, int w, int h, float pt) {
        CompoundTag t = staat;
        boolean bewerken = Minecraft.getInstance().screen instanceof nl.juiced.guhs.feature.vadsrijk.hud.client.HudBewerker;
        int[] plek = RijkHud.plek("zone11raid", w, h);
        if (t == null || !actief() || Minecraft.getInstance().options.hideGui) {
            if (bewerken) {
                g.fill(plek[0] - 3, plek[1] - 3, plek[0] + plek[2] + 3, plek[1] + 40, 0xA0201A18);
                g.fill(plek[0] - 3, plek[1] - 3, plek[0] + plek[2] + 3, plek[1] - 2, 0xFFC8C0D0);
                g.text(f, Component.translatable("vadsrijk.zone11raid.hud.voorbeeld"), plek[0], plek[1], 0xFFFFD8EC, true);
            }
            return;
        }
        int breed = 118, x = plek[0], y = plek[1];
        int deel = t.getIntOr("deel", 1);
        ListTag leden = t.getListOrEmpty("leden"), balken = t.getListOrEmpty("extra"), vraag = t.getListOrEmpty("vraag");
        boolean form = !vraag.isEmpty() || t.contains("draagt") || t.contains("warm");
        int hoog = 54 + leden.size() * 11 + balken.size() * 13 + (form ? 16 : 0) + (t.getBooleanOr("hangt", false) ? 10 : 0);
        g.fill(x - 3, y - 3, x + breed + 3, y + hoog, 0xA0201A18);
        g.fill(x - 3, y - 3, x + breed + 3, y - 2, 0xFFC8C0D0);
        Component kop = deel > 4 ? Component.translatable("vadsrijk.zone11raid.hud.klaar")
                : Component.translatable("vadsrijk.zone11raid.hud.deel", deel, Component.translatable("vadsrijk.zone11raid.deel." + deel));
        g.text(f, kop, x, y, 0xFFFFD8EC, true);
        int gevecht = t.getIntOr("gevecht", -1), enrage = t.getIntOr("enrage", 0);
        String klok = gevecht < 0 ? Component.translatable("vadsrijk.zone11raid.hud.rust").getString() : tijd(gevecht) + (enrage > 0 ? " / " + tijd(enrage) : "");
        int kleurKlok = gevecht >= 0 && enrage > 0 && gevecht >= enrage ? 0xFFFF5A5A : gevecht >= 0 && enrage > 0 && enrage - gevecht < 60 ? 0xFFFFB04A : 0xFFE0E0E0;
        g.text(f, Component.translatable("vadsrijk.zone11raid.hud.klok", klok), x, y + 10, kleurKlok, true);
        g.text(f, Component.translatable("vadsrijk.zone11raid.hud.wipes", t.getIntOr("wipes", 0), tijd(t.getIntOr("totaal", 0)), t.getIntOr("n", 1)), x, y + 20,
                0xFFC8C8D8, true);
        int[] gaven = t.getIntArray("gaven").orElse(new int[3]);
        if (gaven.length >= 3) {
            g.text(f, Component.translatable("vadsrijk.zone11raid.hud.gaven", gaven[0], gaven[1], gaven[2]), x, y + 30, 0xFFFFC8E0, true);
        }
        int ry = y + 42;
        if (t.getBooleanOr("hangt", false)) {
            g.text(f, Component.translatable("vadsrijk.zone11raid.hud.hangt"), x, ry, 0xFFFF8A8A, true);
            ry += 10;
        }
        if (form) {
            g.text(f, Component.translatable("vadsrijk.zone11raid.hud.wil"), x, ry + 2, 0xFFFFFFFF, true);
            int fx = x + 32;
            for (Tag tag : vraag) {
                if (tag instanceof CompoundTag q) {
                    formulier(g, f, fx, ry, q.getIntOr("k", -1), q.getIntOr("v", -1));
                    fx += 15;
                }
            }
            int[] dr = t.getIntArray("draagt").orElse(null);
            if (dr != null && dr.length >= 2) {
                g.text(f, Component.translatable("vadsrijk.zone11raid.hud.draagt"), x + 66, ry + 2, 0xFFC8C8D8, true);
                formulier(g, f, x + breed - 12, ry, dr[0], dr[1]);
            } else if (t.getIntOr("warm", 0) > 0) {
                g.text(f, Component.translatable("vadsrijk.zone11raid.hud.warm", t.getIntOr("warm", 0)), x + 66, ry + 2, 0xFFFFB04A, true);
            }
            ry += 16;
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
            boolean weg = l.getBooleanOr("weg", false), flauw = l.getBooleanOr("flauw", false), binnen = l.getBooleanOr("binnen", true),
                    hangt = l.getBooleanOr("hangt", false);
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
            String rechts = weg ? Component.translatable("vadsrijk.zone11raid.hud.weg").getString()
                    : hangt ? Component.translatable("vadsrijk.zone11raid.hud.aan_haak").getString()
                            : flauw ? Component.translatable("vadsrijk.zone11raid.hud.flauw").getString()
                                    : !binnen ? Component.translatable("vadsrijk.zone11raid.hud.buiten").getString()
                                            : (int) (100 * vads / max) + "%";
            g.text(f, Component.literal(rechts), x + breed - 2 - f.width(rechts), ry + 1, flauw || hangt ? 0xFFFF8A8A : 0xFFE0E0E0, true);
            ry += 11;
        }
    }
}
