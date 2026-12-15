package nl.juiced.guhs.feature.guhscape.gevecht.client;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.feature.guhscape.client.GsMenuRegel;
import nl.juiced.guhs.feature.guhscape.client.ui.GsZijpaneelHaak;
import nl.juiced.guhs.feature.guhscape.gevecht.GsGebeden;
import nl.juiced.guhs.feature.guhscape.gevecht.GsItemStats;
import nl.juiced.guhs.feature.guhscape.gevecht.GsMagie;
import nl.juiced.guhs.feature.guhscape.gevecht.GsVak;
import nl.juiced.guhs.feature.guhscape.gevecht.GsWapenSoort;
import nl.juiced.guhs.feature.guhscape.skill.GsSkill;

import static nl.juiced.guhs.feature.guhscape.gevecht.client.GsGevechtClient.UITRUSTING;

/**
 * Guhscape combat: the tabs of the side panel that belong to this slice, drawn in the content area (126 x 185 logical pixels) through
 * one line in GsZijpaneel: Uitrusting (1: the 11 slots + the bonus overview), Gebeden (4: 27 prayers, quick prayer choice), Spreuken
 * (5: Het Mompelboekje, autocast) and Gevecht (8: weapon, 4 styles with their XP, auto retaliate, special attack bar).
 */
public final class GsGevechtTabs {
    /** A tab another part wants opened (the quick prayer menu); GsZijpaneel takes it. */
    public static int vraagTab = -1;

    private static final int[][] UIT_POS = {{52, 6}, {24, 32}, {52, 32}, {80, 32}, {14, 58}, {52, 58}, {90, 58}, {52, 84}, {14, 110}, {52, 110}, {90, 110}};
    private static final String G = "gui.guhs.guhscape.gevecht.";

    private GsGevechtTabs() {
    }

    public static boolean ownTab(int tab) {
        return tab == 1 || tab == 4 || tab == 5 || tab == 8;
    }

    static void openTab(int t) {
        vraagTab = t;
    }

    /** GsZijpaneel: draw the content of tab {@code tab}. */
    public static void teken(int tab, GuiGraphicsExtractor g, int x, int y, int w, int h, double mx, double my, List<Component> tip) {
        switch (tab) {
            case 1 -> uitrusting(g, x, y, w, mx, my, tip);
            case 4 -> gebeden(g, x, y, w, mx, my, tip);
            case 5 -> spreuken(g, x, y, w, mx, my, tip);
            case 8 -> gevecht(g, x, y, w, mx, my, tip);
            default -> {
            }
        }
    }

    /** GsZijpaneel: a mouse press in the content area of tab {@code tab}; true = taken. */
    public static boolean druk(int tab, double mx, double my, int knop, int x, int y, int w, int h) {
        return switch (tab) {
            case 1 -> drukUitrusting(mx, my, knop, x, y, w);
            case 4 -> drukGebeden(mx, my, knop, x, y, w);
            case 5 -> drukSpreuken(mx, my, knop, x, y, w);
            case 8 -> drukGevecht(mx, my, knop, x, y, w);
            default -> false;
        };
    }

    // ---- little helpers -----------------------------------------------------------------------------------------------------

    private static void tekst(GuiGraphicsExtractor g, String s, int x, int y, int kleur) {
        g.text(GsZijpaneelHaak.font(), s, x, y, kleur, true);
    }

    private static void midden(GuiGraphicsExtractor g, Component c, int cx, int y, int kleur) {
        g.text(GsZijpaneelHaak.font(), c, cx - GsZijpaneelHaak.font().width(c) / 2, y, kleur, true);
    }

    private static Component t(String sleutel, Object... a) {
        return Component.translatable(G + sleutel, a);
    }

    private static String plus(int v) {
        return v > 0 ? "+" + v : Integer.toString(v);
    }

    private static int plusKleur(int v) {
        return v > 0 ? GsZijpaneelHaak.GROEN : v < 0 ? GsZijpaneelHaak.ROOD : GsZijpaneelHaak.TEKST;
    }

    private static void knop(GuiGraphicsExtractor g, int x, int y, int w, int h, Component c, double mx, double my, boolean aan) {
        boolean hover = GsZijpaneelHaak.binnen(mx, my, x, y, w, h);
        GsZijpaneelHaak.knop(g, x, y, w, h, hover || aan);
        if (aan) {
            g.fill(x + 1, y + 1, x + w - 1, y + h - 1, 0x40FFE070);
        }
        midden(g, c, x + w / 2, y + (h - 8) / 2, aan ? GsZijpaneelHaak.GEEL : GsZijpaneelHaak.TEKST);
    }

    // =====================================================================================================================
    // 1 Uitrusting
    // =====================================================================================================================

    private static void uitrusting(GuiGraphicsExtractor g, int x, int y, int w, double mx, double my, List<Component> tip) {
        if (GsGevechtClient.bonussenTonen) {
            bonussen(g, x, y, w, mx, my);
            return;
        }
        for (int i = 0; i < GsVak.AANTAL; i++) {
            int bx = x + UIT_POS[i][0], by = y + UIT_POS[i][1];
            boolean h = GsZijpaneelHaak.binnen(mx, my, bx, by, 22, 22);
            GsZijpaneelHaak.inzet(g, bx, by, 22, 22, h);
            ItemStack st = UITRUSTING.get(i);
            GsVak v = GsVak.values()[i];
            if (st.isEmpty()) {
                g.pose().pushMatrix();
                GsGevechtClient.blit(g, Guhs.id("textures/gui/guhscape/gevecht/vak/" + v.id + ".png"), bx + 3, by + 3, 16, 16);
                g.pose().popMatrix();
                if (h) {
                    tip.add(Component.translatable("guhscape.uitrusting." + v.id));
                    tip.add(Component.translatable("guhscape.uitrusting.leeg"));
                }
            } else {
                g.item(st, bx + 3, by + 3);
                if (st.getCount() > 1) {
                    tekst(g, Integer.toString(st.getCount()), bx + 1, by, GsZijpaneelHaak.GEEL);
                }
                if (h) {
                    tip.add(st.getHoverName());
                    tip.add(t("uittrekken_tip"));
                }
            }
        }
        tekst(g, t("snelheid", GsGevechtClient.snelheid, String.format("%.1f", GsGevechtClient.snelheid * 0.6).replace('.', ',')).getString(), x + 4, y + 138,
                GsZijpaneelHaak.TEKST_DOF);
        knop(g, x + 4, y + 152, w - 8, 18, t("bonussen_knop"), mx, my, false);
    }

    private static final String[] BONUS_NAMEN = {"steek", "hak", "plet", "magie", "afstand"};

    private static void bonussen(GuiGraphicsExtractor g, int x, int y, int w, double mx, double my) {
        GsZijpaneelHaak.titel(g, t("bonussen"), x, y, w);
        int[] b = GsGevechtClient.bonus;
        int kol2 = x + 66;
        GsZijpaneelHaak.tekst(g, t("bonus.aanval"), x + 4, y + 20, GsZijpaneelHaak.ROZE_L);
        GsZijpaneelHaak.tekst(g, t("bonus.verdediging"), kol2, y + 20, GsZijpaneelHaak.ROZE_L);
        for (int i = 0; i < 5; i++) {
            int ry = y + 31 + i * 10;
            String naam = t("bonus." + BONUS_NAMEN[i]).getString();
            tekst(g, naam, x + 4, ry, GsZijpaneelHaak.TEKST_DOF);
            tekst(g, plus(b[i]), x + 62 - GsZijpaneelHaak.font().width(plus(b[i])), ry, plusKleur(b[i]));
            tekst(g, naam, kol2, ry, GsZijpaneelHaak.TEKST_DOF);
            tekst(g, plus(b[5 + i]), x + w - 4 - GsZijpaneelHaak.font().width(plus(b[5 + i])), ry, plusKleur(b[5 + i]));
        }
        GsZijpaneelHaak.tekst(g, t("bonus.overig"), x + 4, y + 86, GsZijpaneelHaak.ROZE_L);
        String[] overig = {"kracht", "afstandskracht", "magieschade", "gebed"};
        int[] idx = {GsItemStats.KRACHT, GsItemStats.AFSTANDSKRACHT, GsItemStats.MAGIESCHADE, GsItemStats.GEBED};
        for (int i = 0; i < 4; i++) {
            int ry = y + 97 + i * 10;
            tekst(g, t("bonus." + overig[i]).getString(), x + 4, ry, GsZijpaneelHaak.TEKST_DOF);
            String v = plus(b[idx[i]]) + (i == 2 ? "%" : "");
            tekst(g, v, x + w - 4 - GsZijpaneelHaak.font().width(v), ry, plusKleur(b[idx[i]]));
        }
        tekst(g, t("snelheid", GsGevechtClient.snelheid, String.format("%.1f", GsGevechtClient.snelheid * 0.6).replace('.', ',')).getString(), x + 4, y + 140,
                GsZijpaneelHaak.TEKST_DOF);
        knop(g, x + 4, y + 152, w - 8, 18, t("terug"), mx, my, false);
    }

    private static boolean drukUitrusting(double mx, double my, int knop, int x, int y, int w) {
        if (GsZijpaneelHaak.binnen(mx, my, x + 4, y + 152, w - 8, 18)) {
            if (knop == 0) {
                GsGevechtClient.bonussenTonen = !GsGevechtClient.bonussenTonen;
                GsZijpaneelHaak.klikGeluid();
            }
            return true;
        }
        if (GsGevechtClient.bonussenTonen) {
            return true;
        }
        for (int i = 0; i < GsVak.AANTAL; i++) {
            int bx = x + UIT_POS[i][0], by = y + UIT_POS[i][1];
            if (GsZijpaneelHaak.binnen(mx, my, bx, by, 22, 22)) {
                ItemStack st = UITRUSTING.get(i);
                if (st.isEmpty()) {
                    return true;
                }
                int vak = i;
                if (knop == 0) {
                    GsGevechtClient.stuur("uit", vak, 0);
                } else if (knop == 1) {
                    List<GsMenuRegel> r = new ArrayList<>();
                    r.add(new GsMenuRegel(t("uittrekken"), st.getHoverName(), () -> GsGevechtClient.stuur("uit", vak, 0)));
                    GsGevechtClient.menu(r);
                }
                return true;
            }
        }
        return true;
    }

    // =====================================================================================================================
    // 8 Gevecht
    // =====================================================================================================================

    private static GsWapenSoort wapen() {
        GsWapenSoort[] v = GsWapenSoort.values();
        return GsGevechtClient.wapen >= 0 && GsGevechtClient.wapen < v.length ? v[GsGevechtClient.wapen] : GsWapenSoort.ONBEWAPEND;
    }

    private static int[] stijlVak(int x, int y, int j) {
        return new int[] {x + 4 + (j % 2) * 60, y + 32 + (j / 2) * 32, 58, 29};
    }

    private static void gevecht(GuiGraphicsExtractor g, int x, int y, int w, double mx, double my, List<Component> tip) {
        ItemStack st = UITRUSTING.get(GsVak.WAPEN.ordinal());
        Component naam = st.isEmpty() ? t("onbewapend") : st.getHoverName();
        GsZijpaneelHaak.titel(g, naam, x, y, w);
        GsWapenSoort ws = wapen();
        tekst(g, t("soort." + ws.id).getString() + " · " + t("ticks", GsGevechtClient.snelheid).getString(), x + 4, y + 19, GsZijpaneelHaak.TEKST_DOF);
        String cb = t("cb", GsGevechtClient.cb).getString();
        tekst(g, cb, x + w - 4 - GsZijpaneelHaak.font().width(cb), y + 19, GsZijpaneelHaak.GEEL);
        for (int j = 0; j < ws.stijlen.size(); j++) {
            GsWapenSoort.Stijl s = ws.stijlen.get(j);
            int[] r = stijlVak(x, y, j);
            boolean aan = j == GsGevechtClient.stijl;
            boolean h = GsZijpaneelHaak.binnen(mx, my, r[0], r[1], r[2], r[3]);
            GsZijpaneelHaak.knop(g, r[0], r[1], r[2], r[3], h || aan);
            if (aan) {
                g.fill(r[0] + 1, r[1] + 1, r[0] + r[2] - 1, r[1] + r[3] - 1, 0x40FFE070);
            }
            midden(g, t("stijl." + s.id()), r[0] + r[2] / 2, r[1] + 5, aan ? GsZijpaneelHaak.GEEL : GsZijpaneelHaak.TEKST);
            Component soort = t("stijlsoort." + s.soort().id);   // (small, so "Verdedigend" fits the button)
            g.pose().pushMatrix();
            g.pose().translate(r[0] + r[2] / 2f, r[1] + 17);
            g.pose().scale(0.75f, 0.75f);
            g.text(GsZijpaneelHaak.font(), soort, -GsZijpaneelHaak.font().width(soort) / 2, 0, GsZijpaneelHaak.TEKST_DOF, true);
            g.pose().popMatrix();
            if (h) {
                tip.add(t("stijl." + s.id()).copy().append(" (").append(t("stijlsoort." + s.soort().id)).append(")"));
                tip.add(t("type." + s.type().name().toLowerCase(java.util.Locale.ROOT)));
                tip.add(t("xp." + (ws.afstand() && s.soort() == GsWapenSoort.StijlSoort.PRECIES ? "precies_boog" : s.soort().id)));
            }
        }
        int ty = y + 32 + ((ws.stijlen.size() + 1) / 2) * 32 + 2;
        if (ws == GsWapenSoort.STAF) {
            GsMagie.Spreuk a = GsGevechtClient.autocast.isEmpty() ? null : GsMagie.spreuk(GsGevechtClient.autocast);
            tekst(g, t("autocast", a == null ? t("autocast_geen") : a.naam()).getString(), x + 4, ty, GsZijpaneelHaak.TEKST_DOF);
        }
        knop(g, x + 4, y + 142, w - 8, 16, t(GsGevechtClient.terugslaan ? "terugslaan_aan" : "terugslaan_uit"), mx, my, GsGevechtClient.terugslaan);
        // the special attack bar
        int bx = x + 4, by = y + 163, bw = w - 8, bh = 16;
        boolean heeft = !GsGevechtClient.specId.isEmpty();
        g.fill(bx, by, bx + bw, by + bh, 0xFF241610);
        int vol = (int) Math.round((bw - 2) * GsGevechtClient.spec / 1000.0);
        g.fill(bx + 1, by + 1, bx + 1 + vol, by + bh - 1, !heeft ? 0xFF5A5A60 : GsGevechtClient.specAan ? 0xFFE8C040 : 0xFFCE5888);
        GsZijpaneelHaak.rand(g, bx, by, bw, bh, GsGevechtClient.specAan ? GsZijpaneelHaak.GEEL : 0xFF6E5444);
        midden(g, heeft ? t("specbalk", GsGevechtClient.spec / 10) : t("specbalk_geen"), bx + bw / 2, by + 4, GsZijpaneelHaak.TEKST);
        if (GsZijpaneelHaak.binnen(mx, my, bx, by, bw, bh)) {
            tip.add(t("spec"));
            tip.add(heeft ? t("spec." + GsGevechtClient.specId + ".uitleg") : t("spec_geen_wapen"));
        }
    }

    private static boolean drukGevecht(double mx, double my, int knop, int x, int y, int w) {
        if (knop != 0) {
            return true;
        }
        GsWapenSoort ws = wapen();
        for (int j = 0; j < ws.stijlen.size(); j++) {
            int[] r = stijlVak(x, y, j);
            if (GsZijpaneelHaak.binnen(mx, my, r[0], r[1], r[2], r[3])) {
                GsGevechtClient.stuur("stijl", j, 0);
                GsZijpaneelHaak.klikGeluid();
                return true;
            }
        }
        if (GsZijpaneelHaak.binnen(mx, my, x + 4, y + 142, w - 8, 16)) {
            GsGevechtClient.stuur("terugslaan", 0, 0);
            GsZijpaneelHaak.klikGeluid();
            return true;
        }
        if (GsZijpaneelHaak.binnen(mx, my, x + 4, y + 163, w - 8, 16)) {
            GsGevechtClient.stuur("spec", 0, 0);
            GsZijpaneelHaak.klikGeluid();
        }
        return true;
    }

    // =====================================================================================================================
    // 4 Gebeden
    // =====================================================================================================================

    private static int[] gebedVak(int x, int y, int i) {
        return new int[] {x + 3 + (i % 5) * 24, y + 19 + (i / 5) * 25, 24, 24};
    }

    private static boolean kan(GsGebeden.Gebed gb) {
        if (GsGevechtClient.level(GsSkill.GEBED) < gb.level) {
            return false;
        }
        if (gb == GsGebeden.Gebed.SCHERPSCHUTTERSHART) {
            return GsGevechtClient.boekS;
        }
        if (gb == GsGebeden.Gebed.WIJSHEID_HERTOG) {
            return GsGevechtClient.boekH;
        }
        return true;
    }

    private static void gebeden(GuiGraphicsExtractor g, int x, int y, int w, double mx, double my, List<Component> tip) {
        GsZijpaneelHaak.titel(g, t(GsGevechtClient.snelKiezen ? "snel_titel" : "gebeden"), x, y, w);
        int max = GsGevechtClient.level(GsSkill.GEBED);
        int punten = GsGevechtClient.punten < 0 ? max : GsGevechtClient.punten;
        String p = punten + "/" + max;
        tekst(g, p, x + w - 4 - GsZijpaneelHaak.font().width(p), y + 4, punten > 0 ? GsZijpaneelHaak.GROEN : GsZijpaneelHaak.ROOD);
        for (GsGebeden.Gebed gb : GsGebeden.Gebed.values()) {
            int[] r = gebedVak(x, y, gb.ordinal());
            boolean h = GsZijpaneelHaak.binnen(mx, my, r[0], r[1], r[2], r[3]);
            boolean aan = (GsGevechtClient.actief & gb.bit()) != 0;
            boolean gekozen = (GsGevechtClient.snel & gb.bit()) != 0;
            if (GsGevechtClient.snelKiezen ? gekozen : aan) {
                g.fill(r[0] + 1, r[1] + 1, r[0] + r[2] - 1, r[1] + r[3] - 1, GsGevechtClient.snelKiezen ? 0x5060E060 : 0x60FFE070);
                GsZijpaneelHaak.rand(g, r[0], r[1], r[2], r[3], GsGevechtClient.snelKiezen ? 0xFF70E070 : 0xFFFFE070);
            } else if (h) {
                g.fill(r[0] + 1, r[1] + 1, r[0] + r[2] - 1, r[1] + r[3] - 1, 0x28F48FB1);
            }
            GsGevechtClient.blit(g, Guhs.id("textures/gui/guhscape/gevecht/gebed/" + gb.id + ".png"), r[0] + 4, r[1] + 4, 16, 16);
            if (!kan(gb)) {
                g.fill(r[0] + 3, r[1] + 3, r[0] + 21, r[1] + 21, 0xB0120A06);
            }
            if (h) {
                tip.add(gb.naam());
                tip.add(t("gebed_level", gb.level));
                tip.add(Component.translatable(G + "gebed." + gb.id + ".uitleg"));
                tip.add(t("gebed_drain", gb.drain));
                if (gb == GsGebeden.Gebed.RIDDERHART || gb == GsGebeden.Gebed.VADSHEILIGHEID) {
                    tip.add(t("gebed_verd", gb == GsGebeden.Gebed.RIDDERHART ? 65 : 70));
                }
                if ((gb == GsGebeden.Gebed.SCHERPSCHUTTERSHART && !GsGevechtClient.boekS) || (gb == GsGebeden.Gebed.WIJSHEID_HERTOG && !GsGevechtClient.boekH)) {
                    tip.add(t("gebed_boek_tip"));
                }
            }
        }
        knop(g, x + 4, y + 170, w - 8, 13, t(GsGevechtClient.snelKiezen ? "snel_klaar" : "snel_kiezen"), mx, my, GsGevechtClient.snelKiezen);
    }

    private static boolean drukGebeden(double mx, double my, int knop, int x, int y, int w) {
        if (GsZijpaneelHaak.binnen(mx, my, x + 4, y + 170, w - 8, 13)) {
            if (knop == 0) {
                GsGevechtClient.snelKiezen = !GsGevechtClient.snelKiezen;
                GsZijpaneelHaak.klikGeluid();
            }
            return true;
        }
        for (GsGebeden.Gebed gb : GsGebeden.Gebed.values()) {
            int[] r = gebedVak(x, y, gb.ordinal());
            if (!GsZijpaneelHaak.binnen(mx, my, r[0], r[1], r[2], r[3])) {
                continue;
            }
            if (knop != 0) {
                return true;
            }
            if (GsGevechtClient.snelKiezen) {
                GsGevechtClient.stuur("snel_kies", gb.ordinal(), 0);
            } else {
                GsGevechtClient.stuur("gebed", gb.ordinal(), 0);
                GsGevechtClient.laatsteGebedKlik = System.currentTimeMillis();
                // (shown at once; the server's tick beat confirms it)
                if ((GsGevechtClient.actief & gb.bit()) != 0) {
                    GsGevechtClient.actief &= ~gb.bit();
                } else if (kan(gb)) {
                    for (GsGebeden.Gebed o : GsGebeden.Gebed.values()) {
                        if (GsGebeden.botst(gb, o)) {
                            GsGevechtClient.actief &= ~o.bit();
                        }
                    }
                    GsGevechtClient.actief |= gb.bit();
                }
            }
            GsZijpaneelHaak.klikGeluid();
            return true;
        }
        return true;
    }

    // =====================================================================================================================
    // 5 Spreuken
    // =====================================================================================================================

    private static int[] spreukVak(int x, int y, int i) {
        return new int[] {x + 3 + (i % 5) * 24, y + 19 + (i / 5) * 25, 24, 24};
    }

    static Identifier icoon(GsMagie.Spreuk s) {
        return Guhs.id("textures/gui/guhscape/gevecht/spreuk/" + s.id() + ".png");
    }

    private static void spreuken(GuiGraphicsExtractor g, int x, int y, int w, double mx, double my, List<Component> tip) {
        GsZijpaneelHaak.titel(g, t("spreukenboek"), x, y, w);
        List<GsMagie.Spreuk> l = GsMagie.lijst();
        int magie = GsGevechtClient.level(GsSkill.MAGIE);
        for (int i = 0; i < l.size(); i++) {
            GsMagie.Spreuk s = l.get(i);
            int[] r = spreukVak(x, y, i);
            boolean h = GsZijpaneelHaak.binnen(mx, my, r[0], r[1], r[2], r[3]);
            if (i == GsGevechtClient.gekozenSpreuk) {
                g.fill(r[0] + 1, r[1] + 1, r[0] + r[2] - 1, r[1] + r[3] - 1, 0x60FFE070);
                GsZijpaneelHaak.rand(g, r[0], r[1], r[2], r[3], GsZijpaneelHaak.GEEL);
            } else if (h) {
                g.fill(r[0] + 1, r[1] + 1, r[0] + r[2] - 1, r[1] + r[3] - 1, 0x28F48FB1);
            }
            if (s.id().equals(GsGevechtClient.autocast)) {
                GsZijpaneelHaak.rand(g, r[0] + 1, r[1] + 1, r[2] - 2, r[3] - 2, 0xFFFF9F40);
            }
            GsGevechtClient.blit(g, icoon(s), r[0] + 4, r[1] + 4, 16, 16);
            if (magie < s.level()) {
                g.fill(r[0] + 3, r[1] + 3, r[0] + 21, r[1] + 21, 0xB0120A06);
            }
            if (h) {
                tip.add(s.naam());
                tip.add(t("spreuk_level", s.level()));
                if (!s.runen().isEmpty()) {
                    MutableComponent rn = t("runen").copy();
                    boolean eerste = true;
                    for (Map.Entry<String, Integer> e : s.runen().entrySet()) {
                        rn.append(eerste ? " " : ", ").append(e.getValue() + " ").append(t("rune." + e.getKey()));
                        eerste = false;
                    }
                    tip.add(rn);
                }
                tip.add(switch (s.soort()) {
                    case AANVAL -> t("spreuk_max", s.max(), String.valueOf(s.xp()).replace('.', ','));
                    case BINDEN -> t("spreuk_binden", Math.round(s.extra() * 0.6));
                    case VLOEK -> t("spreuk_vloek");
                    case TELEPORT -> t("spreuk_teleport." + s.id());
                });
                tip.add(t(s.soort() == GsMagie.Soort.TELEPORT ? "spreuk_tip_teleport" : "spreuk_tip"));
            }
        }
        GsMagie.Spreuk a = GsGevechtClient.autocast.isEmpty() ? null : GsMagie.spreuk(GsGevechtClient.autocast);
        if (a != null) {
            tekst(g, t("autocast", a.naam()).getString(), x + 4, y + 150, 0xFFFF9F40);
        }
        if (GsGevechtClient.gekozenSpreuk >= 0 && GsGevechtClient.gekozenSpreuk < l.size()) {
            tekst(g, t("gekozen").getString(), x + 4, y + 162, GsZijpaneelHaak.GEEL);
        }
    }

    private static boolean drukSpreuken(double mx, double my, int knop, int x, int y, int w) {
        List<GsMagie.Spreuk> l = GsMagie.lijst();
        for (int i = 0; i < l.size(); i++) {
            int[] r = spreukVak(x, y, i);
            if (!GsZijpaneelHaak.binnen(mx, my, r[0], r[1], r[2], r[3])) {
                continue;
            }
            GsMagie.Spreuk s = l.get(i);
            int index = i;
            if (knop == 0) {
                kies(s, index);
            } else if (knop == 1) {
                List<GsMenuRegel> m = new ArrayList<>();
                Component naam = s.naam().copy().withColor(0xFF40FF40);
                m.add(new GsMenuRegel(t(s.soort() == GsMagie.Soort.TELEPORT ? "werp_teleport" : "kies"), naam, () -> kies(s, index)));
                if (s.soort() != GsMagie.Soort.TELEPORT && wapen() == GsWapenSoort.STAF) {
                    boolean is = s.id().equals(GsGevechtClient.autocast);
                    m.add(new GsMenuRegel(t(is ? "autocast_uit" : "autocast_kies"), naam, () -> GsGevechtClient.stuur("autocast", is ? -1 : index, 0)));
                }
                GsGevechtClient.menu(m);
            }
            GsZijpaneelHaak.klikGeluid();
            return true;
        }
        return true;
    }

    private static void kies(GsMagie.Spreuk s, int index) {
        if (s.soort() == GsMagie.Soort.TELEPORT) {
            GsGevechtClient.stuur("spreuk", index, 0);
            GsGevechtClient.gekozenSpreuk = -1;
        } else {
            GsGevechtClient.gekozenSpreuk = GsGevechtClient.gekozenSpreuk == index ? -1 : index;
        }
    }
}
