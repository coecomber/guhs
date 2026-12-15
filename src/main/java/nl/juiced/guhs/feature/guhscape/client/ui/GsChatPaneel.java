package nl.juiced.guhs.feature.guhscape.client.ui;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import nl.juiced.guhs.feature.guhscape.bericht.GsBericht;
import nl.juiced.guhs.feature.guhscape.skill.GsSkill;

/**
 * Guhscape ui (client): the chat panel bottom left: a parchment in a wooden frame with the game messages ({@link GsBericht}) and
 * the players' chat, a filter row (Alles / Spel / Openbaar), mouse wheel to scroll back. A level up shows as a banner over it
 * for a few seconds (click to dismiss).
 */
final class GsChatPaneel {
    static final int CW = 300, CH = 112, REGEL = 10;
    private static final String[] FILTERS = {"alles", "spel", "openbaar"};
    // the level-up banner
    private static GsSkill bannerSkill;
    private static int bannerLevel;
    private static long bannerTot;

    private GsChatPaneel() {
    }

    static int x() {
        return 2;
    }

    static int y() {
        return GsUiTeken.lh() - CH - 2;
    }

    static boolean raakt(double mx, double my) {
        return GsUiTeken.binnen(mx, my, x(), y(), CW, CH);
    }

    static void banner(GsSkill s, int level) {
        bannerSkill = s;
        bannerLevel = level;
        bannerTot = System.currentTimeMillis() + 6000;
    }

    private static int kleur(int soort) {
        return switch (soort) {
            case GsBericht.LEVEL -> 0xFFB0306A;
            case GsBericht.LET_OP -> 0xFFA02020;
            case GsBericht.OPENBAAR -> 0xFF1F3F8F;
            default -> 0xFF2A1A10;
        };
    }

    private static boolean toon(int soort) {
        return switch (GsUiStaat.chatFilter) {
            case 1 -> soort != GsBericht.OPENBAAR;
            case 2 -> soort == GsBericht.OPENBAAR;
            default -> true;
        };
    }

    private static int zichtbaar() {
        return (CH - 7 - 22) / REGEL;
    }

    static void teken(GuiGraphicsExtractor g, double mx, double my) {
        int x0 = x(), y0 = y();
        GsUiTeken.kader(g, x0, y0, CW, CH, GsUiTeken.PERKAMENT);
        int tw = CW - 16;
        // every message wrapped, newest last
        List<FormattedCharSequence> regels = new ArrayList<>();
        List<Integer> kleuren = new ArrayList<>();
        for (GsUiStaat.Regel r : GsUiStaat.BERICHTEN) {
            if (!nl.juiced.guhs.feature.guhscape.client.instellingen.GsChatFilters.toon(r, GsUiStaat.BERICHTEN) || !toon(r.soort())) {   // (golf 3: chat filters)
                continue;
            }
            for (FormattedCharSequence s : GsUiTeken.font().split(r.tekst(), tw)) {
                regels.add(s);
                kleuren.add(kleur(r.soort()));
            }
        }
        int n = zichtbaar();
        GsUiStaat.chatScroll = Math.max(0, Math.min(GsUiStaat.chatScroll, Math.max(0, regels.size() - n)));
        int eind = regels.size() - GsUiStaat.chatScroll, begin = Math.max(0, eind - n);
        int ly = y0 + 8 + (n - (eind - begin)) * REGEL;
        for (int i = begin; i < eind; i++, ly += REGEL) {
            g.text(GsUiTeken.font(), regels.get(i), x0 + 8, ly, kleuren.get(i), false);
        }
        if (GsUiStaat.chatScroll > 0) {
            GsUiTeken.tekst(g, "▼", x0 + CW - 16, y0 + CH - 32, GsUiTeken.ROZE_D);
        }
        // the filter row
        int fy = y0 + CH - 20;
        g.fill(x0 + 6, fy - 2, x0 + CW - 6, fy - 1, 0x60402818);
        for (int i = 0; i < FILTERS.length; i++) {
            int bx = x0 + 8 + i * 58;
            boolean h = GsUiTeken.binnen(mx, my, bx, fy, 54, 12);
            g.fill(bx, fy, bx + 54, fy + 12, i == GsUiStaat.chatFilter ? 0xFF7A3A58 : h ? 0xFF5A4030 : 0xFF3E2C22);
            GsUiTeken.rand(g, bx, fy, 54, 12, i == GsUiStaat.chatFilter ? GsUiTeken.ROZE : 0xFF6E5444);
            GsUiTeken.midden(g, Component.translatable("guhscape.chat." + FILTERS[i]).getString(), bx + 27, fy + 2,
                    i == GsUiStaat.chatFilter ? GsUiTeken.ROZE_L : GsUiTeken.TEKST);
        }
    }

    /** The level-up banner (drawn above the rest, after a new stratum). */
    static void tekenBanner(GuiGraphicsExtractor g) {
        if (bannerSkill == null || System.currentTimeMillis() > bannerTot) {
            bannerSkill = null;
            return;
        }
        int x0 = x() + 6, y0 = y() + 6, w = CW - 12, h = CH - 30;
        g.fill(x0, y0, x0 + w, y0 + h, 0xFFE6D2A4);
        GsUiTeken.rand(g, x0, y0, w, h, GsUiTeken.ROZE_D);
        GsUiTeken.rand(g, x0 + 1, y0 + 1, w - 2, h - 2, 0x80F48FB1);
        // the icon at double size
        g.pose().pushMatrix();
        g.pose().translate(x0 + 10, y0 + h / 2f - 16);
        g.pose().scale(2f, 2f);
        GsUiTeken.blit(g, bannerSkill.icoon(), 0, 0, 16, 16);
        g.pose().popMatrix();
        Component kop = Component.translatable("guhscape.levelup.kop");
        Component regel = Component.translatable("guhscape.levelup.tekst", bannerSkill.naam(), bannerLevel);
        int tx = x0 + 50;
        g.text(GsUiTeken.font(), kop, tx, y0 + 14, 0xFFB0306A, false);
        List<FormattedCharSequence> r = GsUiTeken.font().split(regel, w - 58);
        for (int i = 0; i < r.size(); i++) {
            g.text(GsUiTeken.font(), r.get(i), tx, y0 + 30 + i * 10, 0xFF2A1A10, false);
        }
        g.text(GsUiTeken.font(), Component.translatable("guhscape.levelup.klik"), tx, y0 + h - 13, 0xFF7A6448, false);
    }

    static void druk(double mx, double my, int knop) {
        if (bannerSkill != null) {
            bannerSkill = null;
            return;
        }
        int fy = y() + CH - 20;
        for (int i = 0; i < FILTERS.length; i++) {
            if (GsUiTeken.binnen(mx, my, x() + 8 + i * 58, fy, 54, 12)) {
                GsUiStaat.chatFilter = i;
                GsUiStaat.chatScroll = 0;
                GsUiClient.klikGeluid();
            }
        }
    }

    static void scroll(double delta) {
        GsUiStaat.chatScroll = Math.max(0, GsUiStaat.chatScroll + (delta > 0 ? 1 : -1));
    }
}
