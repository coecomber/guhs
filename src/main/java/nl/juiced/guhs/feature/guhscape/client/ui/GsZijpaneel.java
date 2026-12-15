package nl.juiced.guhs.feature.guhscape.client.ui;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import nl.juiced.guhs.feature.guhscape.client.GsContextMenu;
import nl.juiced.guhs.feature.guhscape.client.GsMenuRegel;
import nl.juiced.guhs.feature.guhscape.inv.GsInventaris;
import nl.juiced.guhs.feature.guhscape.inv.GsItemActie;
import nl.juiced.guhs.feature.guhscape.skill.GsSkill;
import nl.juiced.guhs.feature.guhscape.skill.GsSkills;
import nl.juiced.guhs.feature.guhscape.skill.GsXp;
import nl.juiced.guhs.feature.guhscape.ui.GsUiPayloads;

/**
 * Guhscape ui (client): the side panel bottom right. 8 tabs (4 above, 4 below, OSRS layout), one content area: Inventaris (28),
 * Uitrusting (empty slots), Skills (23 tiles + total), Quests (list), Gebeden / Spreuken / Vrienden (placeholders),
 * Instellingen (interface size, XP drops, minimap turning). All in logical pixels (see {@link GsUiTeken}).
 */
final class GsZijpaneel {
    static final int PW = 140, PH = 245;
    static final String[] TABS = {"inventaris", "uitrusting", "skills", "quests", "gebeden", "spreuken", "vrienden", "instellingen", "gevecht"};
    private static final int SLOT_W = 30, SLOT_H = 26, TEGEL_W = 42, TEGEL_H = 23;

    // dragging an inventory item
    private static int sleepVan = -1;
    private static double sleepX, sleepY;

    private GsZijpaneel() {
    }

    static int x() {
        return GsUiTeken.lw() - PW - 2;
    }

    static int y() {
        return GsUiTeken.lh() - PH - 2;
    }

    static boolean raakt(double mx, double my) {
        return GsUiTeken.binnen(mx, my, x(), y(), PW, PH);
    }

    /** The content area: x, y, w, h. */
    private static int[] inhoud() {
        return new int[] {x() + 7, y() + 30, 126, 185};
    }

    private static int[] tabVak(int i) {
        // (gevecht: 9 tabs, 24 wide; top row 0-3 + gevecht (8), bottom row 4-7 in the middle)
        int rij = i < 4 || i == 8 ? 0 : 1, kol = i == 8 ? 4 : i % 4;
        return new int[] {x() + 7 + (rij == 1 ? 12 : 0) + kol * 25, rij == 0 ? y() + 7 : y() + PH - 29, 24, 22};
    }

    private static int tabOnder(double mx, double my) {
        for (int i = 0; i < TABS.length; i++) {
            int[] r = tabVak(i);
            if (GsUiTeken.binnen(mx, my, r[0], r[1], r[2], r[3])) {
                return i;
            }
        }
        return -1;
    }

    private static int vakOnder(double mx, double my) {
        if (GsUiStaat.tab != 0) {
            return -1;
        }
        int[] r = inhoud();
        int gx = (int) Math.floor((mx - r[0] - 3) / SLOT_W), gy = (int) Math.floor((my - r[1] - 1) / SLOT_H);
        if (mx < r[0] + 3 || my < r[1] + 1 || gx < 0 || gx >= 4 || gy < 0 || gy >= 7) {
            return -1;
        }
        return gy * 4 + gx;
    }

    private static int skillOnder(double mx, double my) {
        if (GsUiStaat.tab != 2) {
            return -1;
        }
        int[] r = inhoud();
        int gx = (int) Math.floor((mx - r[0]) / TEGEL_W), gy = (int) Math.floor((my - r[1]) / TEGEL_H);
        if (mx < r[0] || my < r[1] || gx < 0 || gx >= 3 || gy < 0 || gy >= 8) {
            return -1;
        }
        return gy * 3 + gx;     // 0..22 skills, 23 = the total tile
    }

    // ---- drawing --------------------------------------------------------------------------------------------------------------

    static void teken(GuiGraphicsExtractor g, double mx, double my, List<Component> tip) {
        if (nl.juiced.guhs.feature.guhscape.gevecht.client.GsGevechtTabs.vraagTab >= 0) {   // (gevecht: the quick prayer menu opens tab 4)
            GsUiStaat.tab = nl.juiced.guhs.feature.guhscape.gevecht.client.GsGevechtTabs.vraagTab;
            nl.juiced.guhs.feature.guhscape.gevecht.client.GsGevechtTabs.vraagTab = -1;
        }
        int px = x(), py = y();
        GsUiTeken.kader(g, px, py, PW, PH, GsUiTeken.VULLING);
        int[] r = inhoud();
        g.fill(r[0], r[1] - 1, r[0] + r[2], r[1], 0x90000000);
        g.fill(r[0], r[1] + r[3], r[0] + r[2], r[1] + r[3] + 1, 0x90000000);
        int hoverTab = tabOnder(mx, my);
        for (int i = 0; i < TABS.length; i++) {
            int[] t = tabVak(i);
            GsUiTeken.blit(g, i == GsUiStaat.tab ? GsUiTeken.TAB_AAN : GsUiTeken.TAB, t[0], t[1], t[2], t[3]);
            if (i == hoverTab && i != GsUiStaat.tab) {
                g.fill(t[0] + 1, t[1] + 1, t[0] + t[2] - 1, t[1] + 21, 0x20FFFFFF);
            }
            GsUiTeken.blit(g, GsUiTeken.tabIcoon(TABS[i]), t[0] + (t[2] - 16) / 2, t[1] + 3, 16, 16);
        }
        if (hoverTab >= 0) {
            tip.add(Component.translatable("guhscape.tab." + TABS[hoverTab]));
        }
        switch (GsUiStaat.tab) {
            case 0 -> inventaris(g, r, mx, my);
            case 1, 4, 5, 8 -> nl.juiced.guhs.feature.guhscape.gevecht.client.GsGevechtTabs.teken(GsUiStaat.tab, g, r[0], r[1], r[2], r[3], mx, my, tip);   // (gevecht)
            case 2 -> skills(g, r, mx, my, tip);
            case 3 -> nl.juiced.guhs.feature.guhscape.quest.client.GsQuestTab.teken(g, r[0], r[1], r[2], r[3], mx, my, tip);   // (golf 3 quests)
            case 6 -> leeg(g, r, "guhscape.vrienden.titel", "guhscape.vrienden.leeg");
            default -> {
                GsZijpaneelHaak.Paneel sub = GsZijpaneelHaak.geopend();   // (a registered sub-panel, e.g. the music list)
                if (sub != null) {
                    sub.teken(g, r[0], r[1], r[2], r[3], mx, my, tip);
                } else {
                    nl.juiced.guhs.feature.guhscape.client.instellingen.GsInstellingenTab.teken(g, r[0], r[1], r[2], r[3], mx, my, tip);   // (golf 3: instellingen)
                }
            }
        }
    }

    private static void inventaris(GuiGraphicsExtractor g, int[] r, double mx, double my) {
        int hover = vakOnder(mx, my);
        boolean slepen = sleepVan >= 0 && (Math.abs(mx - sleepX) > 3 || Math.abs(my - sleepY) > 3);
        for (int i = 0; i < GsInventaris.VAKKEN; i++) {
            int sx = r[0] + 3 + (i % 4) * SLOT_W, sy = r[1] + 1 + (i / 4) * SLOT_H;
            if (i == hover) {
                g.fill(sx + 1, sy + 1, sx + SLOT_W - 1, sy + SLOT_H - 1, 0x28F48FB1);
            }
            ItemStack st = GsUiStaat.VAKKEN.get(i);
            if (st.isEmpty() || (slepen && i == sleepVan)) {
                continue;
            }
            int ix = sx + 7, iy = sy + 5;
            g.item(st, ix, iy);
            if (GsInventaris.stapelbaar(st) || st.getCount() > 1) {
                GsUiTeken.tekst(g, GsUiTeken.aantal(st.getCount()), sx + 2, sy + 1, GsUiTeken.aantalKleur(st.getCount()));
            }
            if (i == GsUiStaat.gekozenVak) {
                GsUiTeken.rand(g, ix - 2, iy - 2, 20, 20, 0xFFFFFFFF);
            }
        }
        if (slepen) {
            ItemStack st = GsUiStaat.VAKKEN.get(sleepVan);
            if (!st.isEmpty()) {
                g.item(st, (int) mx - 8, (int) my - 8);
            }
        }
    }

    private static final String[] UITRUSTING = {"hoofd", "cape", "hals", "munitie", "wapen", "lijf", "schild", "benen", "handen", "voeten", "ring"};
    private static final int[][] UIT_POS = {{52, 6}, {24, 32}, {52, 32}, {80, 32}, {14, 58}, {52, 58}, {90, 58}, {52, 84}, {14, 110}, {52, 110}, {90, 110}};

    private static void uitrusting(GuiGraphicsExtractor g, int[] r, double mx, double my, List<Component> tip) {
        for (int i = 0; i < UITRUSTING.length; i++) {
            int bx = r[0] + UIT_POS[i][0], by = r[1] + UIT_POS[i][1];
            boolean h = GsUiTeken.binnen(mx, my, bx, by, 22, 22);
            GsUiTeken.inzet(g, bx, by, 22, 22, h);
            g.fill(bx + 9, by + 9, bx + 13, by + 13, 0x30F3E5C8);
            if (h) {
                tip.add(Component.translatable("guhscape.uitrusting." + UITRUSTING[i]));
                tip.add(Component.translatable("guhscape.uitrusting.leeg"));
            }
        }
        woorden(g, Component.translatable("guhscape.uitrusting.komt_later"), r[0] + 4, r[1] + 142, r[2] - 8, GsUiTeken.TEKST_DOF);
    }

    private static void skills(GuiGraphicsExtractor g, int[] r, double mx, double my, List<Component> tip) {
        int hover = skillOnder(mx, my);
        for (int i = 0; i < 24; i++) {
            int tx = r[0] + (i % 3) * TEGEL_W, ty = r[1] + (i / 3) * TEGEL_H;
            GsUiTeken.inzet(g, tx + 1, ty + 1, TEGEL_W - 2, TEGEL_H - 2, i == hover);
            if (i < GsSkill.AANTAL) {
                GsSkill s = GsSkill.values()[i];
                GsUiTeken.blit(g, s.icoon(), tx + 3, ty + 3, 16, 16);
                if (s.beschikbaar()) {
                    int lv = GsUiStaat.level(s);
                    String t = Integer.toString(lv);
                    GsUiTeken.tekst(g, t, tx + 31 - GsUiTeken.font().width(t) / 2, ty + 8, lv >= GsXp.MAX_LEVEL ? GsUiTeken.GEEL : GsUiTeken.TEKST);
                    // the progress inside the level: a thin pink line at the bottom of the tile
                    int bw = (int) Math.round((TEGEL_W - 6) * GsXp.voortgang(GsUiStaat.XP[i]));
                    g.fill(tx + 3, ty + TEGEL_H - 3, tx + 3 + bw, ty + TEGEL_H - 2, GsUiTeken.ROZE_D);
                } else {
                    GsUiTeken.tekst(g, "-", tx + 29, ty + 8, GsUiTeken.GRIJS);
                }
            } else {
                int totaal = GsSkills.totaalLevel(GsUiStaat.XP);
                GsUiTeken.midden(g, Component.translatable("guhscape.skills.totaal").getString(), tx + TEGEL_W / 2, ty + 2, GsUiTeken.ROZE_L);
                GsUiTeken.midden(g, Integer.toString(totaal), tx + TEGEL_W / 2, ty + 12, GsUiTeken.TEKST);
            }
        }
        if (hover >= 0 && hover < GsSkill.AANTAL) {
            GsSkill s = GsSkill.values()[hover];
            tip.add(s.naam());
            if (!s.beschikbaar()) {
                tip.add(Component.translatable("guhscape.skills.komt_later"));
                tip.add(Component.translatable("guhscape.skills.komt_later2"));
            } else {
                long t = GsUiStaat.XP[hover];
                tip.add(Component.translatable("guhscape.skills.xp", GsUiTeken.getal(t / 10)));
                if (GsXp.levelTienden(t) >= GsXp.MAX_LEVEL) {
                    tip.add(Component.translatable("guhscape.skills.max"));
                } else {
                    tip.add(Component.translatable("guhscape.skills.volgende", GsUiTeken.getal(GsXp.xpVoor(GsXp.levelTienden(t) + 1))));
                    tip.add(Component.translatable("guhscape.skills.nog", GsUiTeken.getal(GsXp.nogNodig(t))));
                    tip.add(Component.translatable("guhscape.skills.voortgang", (int) Math.floor(GsXp.voortgang(t) * 100)));
                }
            }
        } else if (hover == 23) {
            long som = 0;
            for (long v : GsUiStaat.XP) {
                som += v / 10;
            }
            tip.add(Component.translatable("guhscape.skills.totaal_level", GsSkills.totaalLevel(GsUiStaat.XP)));
            tip.add(Component.translatable("guhscape.skills.totaal_xp", GsUiTeken.getal(som)));
            tip.add(Component.translatable("guhscape.skills.gevecht", GsSkills.gevechtsLevel(GsUiStaat.XP)));
        }
    }

    private static final String[] QUESTS = {"guhscape.quests.q_kok", "guhscape.quests.q_wol"};

    private static void quests(GuiGraphicsExtractor g, int[] r, double mx, double my, List<Component> tip) {
        GsUiTeken.tekst(g, Component.translatable("guhscape.quests.punten", 0), r[0] + 4, r[1] + 4, GsUiTeken.ROZE_L);
        g.fill(r[0] + 4, r[1] + 15, r[0] + r[2] - 4, r[1] + 16, 0x60F48FB1);
        GsUiTeken.tekst(g, Component.translatable("guhscape.quests.knabbelstede"), r[0] + 4, r[1] + 20, GsUiTeken.TEKST_DOF);
        int ty = r[1] + 33;
        for (String q : QUESTS) {
            // (a long quest name wraps onto a second, indented line)
            List<FormattedCharSequence> regels = GsUiTeken.font().split(Component.translatable(q), r[2] - 14);
            int hoog = regels.size() * 10;
            boolean h = GsUiTeken.binnen(mx, my, r[0] + 2, ty - 1, r[2] - 4, hoog + 1);
            for (int j = 0; j < regels.size(); j++) {
                g.text(GsUiTeken.font(), regels.get(j), r[0] + (j == 0 ? 8 : 12), ty + j * 10, h ? 0xFFFF9090 : GsUiTeken.ROOD, true);
            }
            if (h) {
                tip.add(Component.translatable(q));
                tip.add(Component.translatable("guhscape.quests.niet_gestart"));
            }
            ty += hoog + 2;
        }
        woorden(g, Component.translatable("guhscape.quests.meer"), r[0] + 4, ty + 8, r[2] - 8, GsUiTeken.TEKST_DOF);
    }

    private static void leeg(GuiGraphicsExtractor g, int[] r, String titel, String uitleg) {
        GsUiTeken.tekst(g, Component.translatable(titel), r[0] + 4, r[1] + 4, GsUiTeken.ROZE_L);
        g.fill(r[0] + 4, r[1] + 15, r[0] + r[2] - 4, r[1] + 16, 0x60F48FB1);
        woorden(g, Component.translatable(uitleg), r[0] + 4, r[1] + 22, r[2] - 8, GsUiTeken.TEKST);
    }

    // Instellingen: three rows with a button each
    private static int[] knop(int[] r, int rij) {
        return new int[] {r[0] + 4, r[1] + 22 + rij * 26, r[2] - 8, 20};
    }

    private static void instellingen(GuiGraphicsExtractor g, int[] r, double mx, double my) {
        GsUiTeken.tekst(g, Component.translatable("guhscape.tab.instellingen"), r[0] + 4, r[1] + 4, GsUiTeken.ROZE_L);
        g.fill(r[0] + 4, r[1] + 15, r[0] + r[2] - 4, r[1] + 16, 0x60F48FB1);
        Component[] teksten = {
            Component.translatable("guhscape.instellingen.grootte", GsUiTeken.k()),
            Component.translatable("guhscape.instellingen.xpdruppels", aanUit(GsUiStaat.xpDruppels)),
            Component.translatable("guhscape.instellingen.minimap", aanUit(GsUiStaat.minimapDraait)),
        };
        for (int i = 0; i < teksten.length; i++) {
            int[] b = knop(r, i);
            boolean h = GsUiTeken.binnen(mx, my, b[0], b[1], b[2], b[3]);
            g.fill(b[0], b[1], b[0] + b[2], b[1] + b[3], h ? 0xFF5A3248 : 0xFF3E2C22);
            GsUiTeken.rand(g, b[0], b[1], b[2], b[3], h ? GsUiTeken.ROZE : 0xFF6E5444);
            if (i == 0) {
                GsUiTeken.tekst(g, teksten[i], b[0] + 4, b[1] + 6, GsUiTeken.TEKST);
                GsUiTeken.tekst(g, "-", b[0] + b[2] - 22, b[1] + 6, GsUiTeken.ROZE_L);
                GsUiTeken.tekst(g, "+", b[0] + b[2] - 10, b[1] + 6, GsUiTeken.ROZE_L);
            } else {
                GsUiTeken.tekst(g, teksten[i], b[0] + 4, b[1] + 6, GsUiTeken.TEKST);
            }
        }
        // one button per registered sub-panel (GsZijpaneelHaak) under the own rows
        for (int i = 0; i < GsZijpaneelHaak.PANELEN.size(); i++) {
            int[] b = knop(r, teksten.length + i);
            boolean h = GsUiTeken.binnen(mx, my, b[0], b[1], b[2], b[3]);
            GsZijpaneelHaak.knop(g, b[0], b[1], b[2], b[3], h);
            GsUiTeken.tekst(g, GsZijpaneelHaak.PANELEN.get(i).knop(), b[0] + 4, b[1] + 6, GsUiTeken.TEKST);
        }
        woorden(g, Component.translatable("guhscape.instellingen.uitleg"), r[0] + 4, r[1] + 104 + 26 * GsZijpaneelHaak.PANELEN.size(), r[2] - 8, GsUiTeken.TEKST_DOF);
    }

    private static Component aanUit(boolean b) {
        return Component.translatable(b ? "guhscape.aan" : "guhscape.uit");
    }

    private static void woorden(GuiGraphicsExtractor g, Component c, int x, int y, int w, int kleur) {
        List<FormattedCharSequence> regels = GsUiTeken.font().split(c, w);
        for (int i = 0; i < regels.size(); i++) {
            g.text(GsUiTeken.font(), regels.get(i), x, y + i * 10, kleur, true);
        }
    }

    /** The mouse-over line for the top left corner ("Gebruik Eikenblok / 2 meer opties"), or null. */
    static Component muisTekst(double mx, double my) {
        int v = vakOnder(mx, my);
        if (v < 0) {
            return null;
        }
        ItemStack st = GsUiStaat.VAKKEN.get(v);
        if (GsUiStaat.gekozenVak >= 0) {
            ItemStack gekozen = GsUiStaat.VAKKEN.get(GsUiStaat.gekozenVak);
            MutableComponent c = Component.translatable("guhscape.muis.gebruik_op", gekozen.getHoverName().copy().withColor(0xFFC890));
            if (!st.isEmpty() && v != GsUiStaat.gekozenVak) {
                c.append(" ").append(st.getHoverName().copy().withColor(0xFFC890));
            }
            return c;
        }
        if (st.isEmpty()) {
            return null;
        }
        List<GsItemActie> acties = nl.juiced.guhs.feature.guhscape.client.instellingen.GsLinksklik.items(st);   // (golf 3: own order)
        MutableComponent c = acties.get(0).naam().copy().append(" ").append(st.getHoverName().copy().withColor(0xFFC890));
        if (acties.size() > 1) {
            c.append(Component.translatable("guhscape.muis.meer", acties.size() - 1).withColor(0xC8B898));
        }
        return c;
    }

    // ---- input ----------------------------------------------------------------------------------------------------------------

    static void druk(double mx, double my, int knop) {
        int t = tabOnder(mx, my);
        if (t >= 0) {
            GsUiStaat.tab = t;
            GsUiStaat.gekozenVak = -1;
            GsZijpaneelHaak.sluit();
            GsUiClient.klikGeluid();
            return;
        }
        if (GsUiStaat.tab == 0) {
            int v = vakOnder(mx, my);
            if (v < 0) {
                GsUiStaat.gekozenVak = -1;
                return;
            }
            ItemStack st = GsUiStaat.VAKKEN.get(v);
            if (knop == 1) {
                if (!st.isEmpty()) {
                    menu(v, st, mx, my);
                }
                return;
            }
            if (knop == 0) {
                sleepVan = st.isEmpty() && GsUiStaat.gekozenVak < 0 ? -1 : v;
                sleepX = mx;
                sleepY = my;
            }
            return;
        }
        if (GsUiStaat.tab == 3) {
            int[] r = inhoud();
            nl.juiced.guhs.feature.guhscape.quest.client.GsQuestTab.druk(mx, my, knop, r[0], r[1], r[2], r[3]);   // (golf 3 quests)
            return;
        }
        if (nl.juiced.guhs.feature.guhscape.gevecht.client.GsGevechtTabs.ownTab(GsUiStaat.tab)) {   // (gevecht: tabs 1, 4, 5, 8)
            int[] r = inhoud();
            nl.juiced.guhs.feature.guhscape.gevecht.client.GsGevechtTabs.druk(GsUiStaat.tab, mx, my, knop, r[0], r[1], r[2], r[3]);
            return;
        }
        if (GsUiStaat.tab == 7 && GsZijpaneelHaak.geopend() != null) {
            int[] r = inhoud();
            GsZijpaneelHaak.geopend().druk(mx, my, knop, r[0], r[1], r[2], r[3]);
            return;
        }
        if (GsUiStaat.tab == 7) {
            int[] r = inhoud();
            nl.juiced.guhs.feature.guhscape.client.instellingen.GsInstellingenTab.druk(mx, my, knop, r[0], r[1], r[2], r[3]);   // (golf 3: instellingen)
            return;
        }
        if (GsUiStaat.tab == 7 && knop == 0) {
            int[] r = inhoud();
            for (int i = 0; i < GsZijpaneelHaak.PANELEN.size(); i++) {
                int[] b = knop(r, 3 + i);
                if (GsUiTeken.binnen(mx, my, b[0], b[1], b[2], b[3])) {
                    GsUiClient.klikGeluid();
                    GsZijpaneelHaak.open = i;
                    return;
                }
            }
            for (int i = 0; i < 3; i++) {
                int[] b = knop(r, i);
                if (GsUiTeken.binnen(mx, my, b[0], b[1], b[2], b[3])) {
                    GsUiClient.klikGeluid();
                    switch (i) {
                        case 0 -> GsUiStaat.grootteExtra = Math.max(-3, Math.min(3, GsUiStaat.grootteExtra + (mx >= b[0] + b[2] / 2.0 ? 1 : -1)));
                        case 1 -> GsUiStaat.xpDruppels = !GsUiStaat.xpDruppels;
                        default -> GsUiStaat.minimapDraait = !GsUiStaat.minimapDraait;
                    }
                }
            }
        }
    }

    static void los(double mx, double my, int knop) {
        if (knop != 0 || sleepVan < 0) {
            sleepVan = -1;
            return;
        }
        int van = sleepVan;
        sleepVan = -1;
        int naar = vakOnder(mx, my);
        if (naar < 0) {
            return;
        }
        if (naar != van && (Math.abs(mx - sleepX) > 3 || Math.abs(my - sleepY) > 3)) {
            if (!GsUiStaat.VAKKEN.get(van).isEmpty()) {
                GsUiClient.stuur(new GsUiPayloads.InvTwee(van, naar, false));
                // show it at once (the server's sync confirms)
                ItemStack a = GsUiStaat.VAKKEN.get(van);
                GsUiStaat.VAKKEN.set(van, GsUiStaat.VAKKEN.get(naar));
                GsUiStaat.VAKKEN.set(naar, a);
            }
            return;
        }
        standaard(naar);
    }

    /** Left click on a slot: use-with if an item is chosen, else the item's first action. */
    private static void standaard(int v) {
        if (GsUiStaat.gekozenVak >= 0) {
            if (v != GsUiStaat.gekozenVak && !GsUiStaat.VAKKEN.get(v).isEmpty()) {
                GsUiClient.stuur(new GsUiPayloads.InvTwee(GsUiStaat.gekozenVak, v, true));
            }
            GsUiStaat.gekozenVak = -1;
            return;
        }
        ItemStack st = GsUiStaat.VAKKEN.get(v);
        if (!st.isEmpty()) {
            voerUit(v, nl.juiced.guhs.feature.guhscape.client.instellingen.GsLinksklik.items(st).get(0));   // (golf 3: own order, shift = drop)
        }
    }

    private static void voerUit(int v, GsItemActie a) {
        if (a == GsItemActie.GEBRUIK) {
            GsUiStaat.gekozenVak = v;
            return;
        }
        GsUiClient.stuur(new GsUiPayloads.InvKlik(v, a.id));
    }

    private static void menu(int v, ItemStack st, double mx, double my) {
        List<GsMenuRegel> regels = new ArrayList<>();
        for (GsItemActie a : nl.juiced.guhs.feature.guhscape.client.instellingen.GsLinksklik.items(st)) {   // (golf 3: own order)
            regels.add(new GsMenuRegel(a.naam(), st.getHoverName(), () -> voerUit(v, a)));
        }
        float s = GsUiTeken.schaal();   // (kern's menu works in GUI-scaled coordinates, the interface in its own logical pixels)
        GsContextMenu.open((int) Math.round(mx * s), (int) Math.round(my * s), regels);
    }
}
