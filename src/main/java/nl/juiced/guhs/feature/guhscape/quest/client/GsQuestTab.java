package nl.juiced.guhs.feature.guhscape.quest.client;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;
import nl.juiced.guhs.feature.guhscape.client.ui.GsUiBrug;
import nl.juiced.guhs.feature.guhscape.quest.GsQT;
import nl.juiced.guhs.feature.guhscape.quest.GsQuest;
import nl.juiced.guhs.feature.guhscape.quest.GsQuestPayloads;

/**
 * Tab 3 of the side panel (one line in GsZijpaneel): the quest list ("Questpunten: 1/3", per group the quests in red / yellow /
 * green, the followed one with a pink diamond; hover = status and requirements), and a click opens the quest's journal: back,
 * <b>Volgen</b>, the name, the requirements in red/green, the journal with done lines struck through, the rewards. The journal
 * scrolls with the mouse wheel.
 */
public final class GsQuestTab {
    static final int ROOD = 0xFFE86060, GEEL = 0xFFFFE070, GROEN = 0xFF8FE07A;
    @Nullable
    private static String open;
    private static int scroll;
    private static int inhoudHoogte;

    private GsQuestTab() {
    }

    /** Opens tab 3 on this quest's journal (the tracker's click). */
    static void openDagboek(String id) {
        open = id;
        scroll = 0;
        GsUiBrug.zetTab(3);
    }

    static int kleur(int status) {
        return status == 2 ? GROEN : status == 1 ? GEEL : ROOD;
    }

    @Nullable
    private static GsQuestPayloads.Rij rij(String id) {
        GsQuestPayloads.Staat s = GsQuestClient.staat;
        if (s == null || id == null) {
            return null;
        }
        for (GsQuestPayloads.Rij r : s.rijen()) {
            if (r.id().equals(id)) {
                return r;
            }
        }
        return null;
    }

    // =====================================================================================================================
    // drawing
    // =====================================================================================================================

    public static void teken(GuiGraphicsExtractor g, int x, int y, int w, int h, double mx, double my, List<Component> tip) {
        GsQuestPayloads.Rij r = rij(open);
        if (r != null) {
            dagboek(g, r, x, y, w, h, mx, my, tip);
        } else {
            open = null;
            lijst(g, x, y, w, h, mx, my, tip);
        }
    }

    /** The list rows: id and its y (filled while drawing, used by the click). */
    private static final List<Object[]> RIJEN = new ArrayList<>();

    private static void lijst(GuiGraphicsExtractor g, int x, int y, int w, int h, double mx, double my, List<Component> tip) {
        Font f = GsUiBrug.font();
        GsQuestPayloads.Staat s = GsQuestClient.staat;
        int qp = s == null ? 0 : s.qp(), max = s == null ? 0 : s.qpMax();
        GsUiBrug.tekst(g, GsQT.T("tab.punten", "Questpunten: %s/%s", qp, max), x + 4, y + 4, GsUiBrug.ROZE_L);
        g.fill(x + 4, y + 15, x + w - 4, y + 16, 0x60F48FB1);
        RIJEN.clear();
        if (s == null) {
            return;
        }
        int ty = y + 20;
        String groep = null;
        for (GsQuestPayloads.Rij r : s.rijen()) {
            String gNaam = r.groep().getString();
            if (!gNaam.equals(groep)) {
                groep = gNaam;
                GsUiBrug.tekst(g, r.groep(), x + 4, ty, GsUiBrug.TEKST_DOF);
                ty += 12;
            }
            List<FormattedCharSequence> regels = f.split(r.naam(), w - 18);
            int hoog = regels.size() * 10;
            boolean hv = GsUiBrug.binnen(mx, my, x + 2, ty - 1, w - 4, hoog + 1);
            int kl = kleur(r.status());
            if (hv) {
                g.fill(x + 2, ty - 1, x + w - 2, ty + hoog, 0x20FFFFFF);
            }
            if (r.id().equals(s.gevolgd())) {
                ruit(g, x + 4, ty + 2);
            }
            for (int j = 0; j < regels.size(); j++) {
                g.text(f, regels.get(j), x + (j == 0 ? 12 : 16), ty + j * 10, hv ? lichter(kl) : kl, true);
            }
            RIJEN.add(new Object[] {r.id(), ty - 1, hoog + 1});
            if (hv) {
                tip.add(r.naam());
                tip.add(r.status() == 2 ? GsQT.T("tab.klaar", "Klaar") : r.status() == 1 ? GsQT.T("tab.bezig", "Bezig") : GsQT.T("tab.niet", "Niet begonnen"));
                for (GsQuest.Vink e : r.eisen()) {
                    tip.add(Component.literal(e.klaar() ? "✔ " : "✖ ").append(e.tekst()).withColor(e.klaar() ? GROEN : ROOD));
                }
                tip.add(GsQT.T("tab.klik", "Klik voor het dagboek."));
            }
            ty += hoog + 2;
        }
        List<FormattedCharSequence> uitleg = f.split(GsQT.T("tab.uitleg", "Rood: nog niet begonnen. Geel: bezig. Groen: klaar. De ruit is de quest die je volgt."), w - 8);
        int uy = Math.max(ty + 8, y + h - uitleg.size() * 10 - 2);
        for (FormattedCharSequence u : uitleg) {
            g.text(f, u, x + 4, uy, GsUiBrug.TEKST_DOF, true);
            uy += 10;
        }
    }

    private static void ruit(GuiGraphicsExtractor g, int x, int y) {
        g.fill(x + 2, y, x + 3, y + 5, GsUiBrug.ROZE);
        g.fill(x + 1, y + 1, x + 4, y + 4, GsUiBrug.ROZE);
        g.fill(x, y + 2, x + 5, y + 3, GsUiBrug.ROZE);
    }

    private static int lichter(int k) {
        int r = Math.min(255, ((k >> 16) & 0xFF) + 40), gg = Math.min(255, ((k >> 8) & 0xFF) + 40), b = Math.min(255, (k & 0xFF) + 40);
        return 0xFF000000 | r << 16 | gg << 8 | b;
    }

    // ---- the journal ----------------------------------------------------------------------------------------------------------

    private static int[] terugKnop(int x, int y) {
        return new int[] {x + 2, y + 2, 34, 13};
    }

    private static int[] volgKnop(int x, int y, int w) {
        return new int[] {x + w - 52, y + 2, 50, 13};
    }

    private static boolean kanVolgen(GsQuestPayloads.Rij r) {
        return r.status() != 2 && (r.eisenOk() || r.status() == 1);
    }

    private static void knop(GuiGraphicsExtractor g, int[] b, Component c, boolean hv, boolean aan) {
        g.fill(b[0], b[1], b[0] + b[2], b[1] + b[3], !aan ? 0xFF2E2620 : hv ? 0xFF5A3248 : 0xFF3E2C22);
        GsUiBrug.rand(g, b[0], b[1], b[2], b[3], !aan ? 0xFF4A4038 : hv ? GsUiBrug.ROZE : 0xFF6E5444);
        g.centeredText(GsUiBrug.font(), c, b[0] + b[2] / 2, b[1] + 3, aan ? GsUiBrug.TEKST : GsUiBrug.GRIJS);
    }

    private static void dagboek(GuiGraphicsExtractor g, GsQuestPayloads.Rij r, int x, int y, int w, int h, double mx, double my, List<Component> tip) {
        Font f = GsUiBrug.font();
        GsQuestPayloads.Staat s = GsQuestClient.staat;
        int[] tk = terugKnop(x, y), vk = volgKnop(x, y, w);
        boolean gevolgd = s != null && r.id().equals(s.gevolgd());
        knop(g, tk, GsQT.T("tab.terug", "◀ Terug"), GsUiBrug.binnen(mx, my, tk[0], tk[1], tk[2], tk[3]), true);
        knop(g, vk, gevolgd ? GsQT.T("tab.gevolgd", "Gevolgd") : GsQT.T("tab.volgen", "Volgen"), GsUiBrug.binnen(mx, my, vk[0], vk[1], vk[2], vk[3]),
                kanVolgen(r) && !gevolgd);
        if (GsUiBrug.binnen(mx, my, vk[0], vk[1], vk[2], vk[3])) {
            tip.add(gevolgd ? GsQT.T("tab.tip_gevolgd", "Deze quest volg je al.") : r.status() == 2 ? GsQT.T("tab.tip_klaar", "Deze quest is klaar.")
                    : kanVolgen(r) ? GsQT.T("tab.tip_volg", "Toon deze quest in beeld, op de minimap en in de wereld.")
                    : GsQT.T("tab.tip_eisen", "Je voldoet nog niet aan de eisen."));
        }
        // the scrolling part
        int top = y + 18, bodem = y + h - 2;
        g.enableScissor(x, top, x + w, bodem);
        int ty = top + 2 - scroll;
        for (FormattedCharSequence n : f.split(r.naam(), w - 8)) {
            g.text(f, n, x + 4, ty, kleur(r.status()), true);
            ty += 10;
        }
        ty += 3;
        if (!r.eisen().isEmpty()) {
            GsUiBrug.tekst(g, GsQT.T("tab.eisen", "Eisen:"), x + 4, ty, GsUiBrug.ROZE_L);
            ty += 10;
            for (GsQuest.Vink e : r.eisen()) {
                for (FormattedCharSequence l : f.split(Component.literal(e.klaar() ? "✔ " : "✖ ").append(e.tekst()), w - 12)) {
                    g.text(f, l, x + 8, ty, e.klaar() ? GROEN : ROOD, true);
                    ty += 10;
                }
            }
            ty += 3;
        }
        for (GsQuest.Regel regel : r.dagboek()) {
            Component c = regel.klaar() ? regel.tekst().copy().withStyle(Style.EMPTY.withStrikethrough(true)) : regel.tekst();
            for (FormattedCharSequence l : f.split(c, w - 8)) {
                g.text(f, l, x + 4, ty, regel.klaar() ? GsUiBrug.TEKST_DOF : GsUiBrug.TEKST, true);
                ty += 10;
            }
            ty += 3;
        }
        if (!r.beloningen().isEmpty()) {
            GsUiBrug.tekst(g, GsQT.T("tab.beloning", "Beloning:"), x + 4, ty, GsUiBrug.ROZE_L);
            ty += 10;
            for (Component b : r.beloningen()) {
                for (FormattedCharSequence l : f.split(Component.literal("• ").append(b), w - 12)) {
                    g.text(f, l, x + 8, ty, GsUiBrug.TEKST, true);
                    ty += 10;
                }
            }
        }
        g.disableScissor();
        inhoudHoogte = ty + scroll - top;
        int zicht = bodem - top;
        if (inhoudHoogte > zicht) {
            int balk = Math.max(10, zicht * zicht / inhoudHoogte);
            int by = top + (zicht - balk) * scroll / Math.max(1, inhoudHoogte - zicht);
            g.fill(x + w - 3, top, x + w - 1, bodem, 0x30000000);
            g.fill(x + w - 3, by, x + w - 1, by + balk, GsUiBrug.ROZE_D);
        }
    }

    // =====================================================================================================================
    // input
    // =====================================================================================================================

    public static void druk(double mx, double my, int knop, int x, int y, int w, int h) {
        if (knop != 0) {
            return;
        }
        GsQuestPayloads.Rij r = rij(open);
        if (r != null) {
            int[] tk = terugKnop(x, y), vk = volgKnop(x, y, w);
            if (GsUiBrug.binnen(mx, my, tk[0], tk[1], tk[2], tk[3])) {
                open = null;
                GsUiBrug.klikGeluid();
            } else if (GsUiBrug.binnen(mx, my, vk[0], vk[1], vk[2], vk[3]) && kanVolgen(r)) {
                GsQuestClient.stuur(new GsQuestPayloads.Volg(r.id()));
                GsUiBrug.klikGeluid();
            }
            return;
        }
        for (Object[] rij : RIJEN) {
            int ry = (int) rij[1], rh = (int) rij[2];
            if (my >= ry && my < ry + rh && mx >= x + 2 && mx < x + w - 2) {
                open = (String) rij[0];
                scroll = 0;
                GsUiBrug.klikGeluid();
                return;
            }
        }
    }

    /** The mouse wheel over the side panel while tab 3 shows a journal; true = used. */
    public static boolean scroll(double delta) {
        if (GsUiBrug.tab() != 3 || open == null) {
            return false;
        }
        int[] r = GsUiBrug.zijInhoud();
        int zicht = r[3] - 20;
        scroll = (int) Math.max(0, Math.min(Math.max(0, inhoudHoogte - zicht), scroll - delta * 12));
        return true;
    }
}
