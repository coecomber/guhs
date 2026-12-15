package nl.juiced.guhs.feature.guhscape.client.instellingen;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import nl.juiced.guhs.feature.guhscape.client.ui.GsInstellingenUi;

/**
 * Guhscape settings: the small key dialog ("Toetsen"): which F-key (or Esc) opens which tab of the side panel. A click on a key
 * button opens a little picker (Geen, F1..F12, Esc; pressing the key itself works too); a key is on one tab at most. Below: the
 * switches "F-toetsen van Guhscape" and "Esc sluit eerst open menu's", and how to reach Minecraft's own F-keys (Shift).
 */
public class GsToetsenScherm extends Screen {
    static final int PW = 320, PH = 254;
    private static final String P = GsInstellingLijst.PREFIX + "toetsen.";
    private final Screen terug;
    /** The tab whose key is being picked (-1 = none). */
    private int kiezen = -1;

    public GsToetsenScherm(Screen terug) {
        super(Component.translatable(P + "titel"));
        this.terug = terug;
    }

    public static void open() {
        Minecraft mc = Minecraft.getInstance();
        mc.setScreen(new GsToetsenScherm(mc.screen));
    }

    private static int px() {
        return (GsInstellingenUi.lw() - PW) / 2;
    }

    private static int py() {
        return Math.max(14, (GsInstellingenUi.lh() - PH) / 2);
    }

    /** Row of tab t: x, y, w, h (two columns: 0-4 left, 5-8 right). */
    private static int[] rij(int t) {
        int kol = t < 5 ? 0 : 1, r = t < 5 ? t : t - 5;
        return new int[] {px() + 12 + kol * 150, py() + 40 + r * 20, 146, 18};
    }

    private static int[] toetsKnop(int t) {
        int[] r = rij(t);
        return new int[] {r[0] + r[2] - 46, r[1] + 2, 42, 14};
    }

    private static int[] schakel(int i) {   // the two switch rows
        return new int[] {px() + 12, py() + 148 + i * 18, PW - 24, 16};
    }

    private static int[] klaarKnop() {
        return new int[] {px() + PW - 74, py() + PH - 28, 62, 16};
    }

    private static int[] standaardKnop() {
        return new int[] {px() + 12, py() + PH - 28, 78, 16};
    }

    /** The picker: 14 buttons (Geen, F1..F12, Esc) in 2 rows of 7, under the row being picked. */
    private static final int[] KEUZES = {GsFToetsen.GEEN, 290, 291, 292, 293, 294, 295, 296, 297, 298, 299, 300, 301, GsFToetsen.ESC};

    private int[] kiezer() {
        int w = 7 * 30 + 8, h = 2 * 18 + 22;
        int[] r = rij(kiezen);
        int x = Math.max(px() + 6, Math.min(px() + PW - w - 6, r[0] + r[2] - w));
        return new int[] {x, r[1] + 18, w, h};
    }

    private int[] kiesVak(int i) {
        int[] k = kiezer();
        return new int[] {k[0] + 4 + (i % 7) * 30, k[1] + 18 + (i / 7) * 18, 28, 16};
    }

    private static double ui(double gui) {
        return gui / GsInstellingenUi.schaal();
    }

    private static Component tabNaam(int t) {
        return t == 8 ? Component.translatable(P + "tab_gevecht") : Component.translatable("guhscape.tab." + GsInstellingenUi.tabId(t));
    }

    // ---- drawing --------------------------------------------------------------------------------------------------------------

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
        g.fill(0, 0, width, height, 0x60100808);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
        super.extractRenderState(g, mouseX, mouseY, a);
        float s = GsInstellingenUi.schaal();
        double mx = ui(mouseX), my = ui(mouseY);
        double hx = kiezen >= 0 ? -1000 : mx, hy = kiezen >= 0 ? -1000 : my;   // (an open picker: only it reacts)
        g.pose().pushMatrix();
        g.pose().scale(s, s);
        List<Component> tip = new ArrayList<>();
        int x0 = px(), y0 = py();
        GsInstTeken.oortjes(g, x0, y0, PW);
        GsInstellingenUi.kader(g, x0, y0, PW, PH);
        GsInstTeken.titel(g, getTitle(), x0 + 12, y0 + 11);
        g.fill(x0 + 10, y0 + 31, x0 + PW - 10, y0 + 32, 0x60F48FB1);
        boolean aan = GsInstellingLijst.aan(GsInstellingLijst.TOETSEN_AAN);
        for (int t = 0; t < GsFToetsen.TABS; t++) {
            int[] r = rij(t);
            boolean bestaat = t < GsInstellingenUi.tabs();
            g.fill(r[0], r[1], r[0] + r[2], r[1] + r[3], 0x30000000);
            if (bestaat) {
                GsInstellingenUi.blit(g, GsInstellingenUi.tabIcoon(GsInstellingenUi.tabId(t)), r[0] + 2, r[1] + 1, 16, 16);
            } else {
                GsInstTeken.tekst(g, Component.literal("⚔"), r[0] + 5, r[1] + 5, GsInstTeken.DOF);
            }
            GsInstTeken.tekst(g, GsInstTeken.kort(tabNaam(t), r[2] - 70), r[0] + 21, r[1] + 5, bestaat ? GsInstTeken.TEKST : GsInstTeken.DOF);
            int[] k = toetsKnop(t);
            int key = GsFToetsen.toets(t);
            boolean h = GsInstTeken.binnen(hx, hy, k[0], k[1], k[2], k[3]);
            GsInstTeken.knop(g, k[0], k[1], k[2], k[3], GsFToetsen.naam(key), h, t == kiezen);
            if (!aan && key != GsFToetsen.GEEN) {
                g.fill(k[0] + 1, k[1] + 1, k[0] + k[2] - 1, k[1] + k[3] - 1, 0x90201410);   // (switched off: greyed)
            }
            if (h) {
                tip.add(tabNaam(t));
                tip.add(Component.translatable(P + "knop_tip"));
                if (!bestaat) {
                    tip.add(Component.translatable(P + "komt_nog"));
                }
            }
        }
        // the two switches
        String[] sl = {GsInstellingLijst.TOETSEN_AAN, GsInstellingLijst.ESC_SLUIT};
        for (int i = 0; i < 2; i++) {
            int[] b = schakel(i);
            boolean h = GsInstTeken.binnen(hx, hy, b[0], b[1], b[2], b[3]);
            GsInstellingLijst.Def d = GsInstellingLijst.def(sl[i]);
            if (h) {
                g.fill(b[0], b[1], b[0] + b[2], b[1] + b[3], 0x18F48FB1);
                tip.add(d.naam());
                tip.addAll(GsInstellingenScherm.splits(d.uitleg()));
            }
            GsInstTeken.tekst(g, d.naam(), b[0] + 4, b[1] + 4, h ? GsInstTeken.ROZE_L : GsInstTeken.TEKST);
            GsInstTeken.schakelaar(g, b[0] + b[2] - 28, b[1] + 2, d.aan(), h);
        }
        // how to reach Minecraft's own keys
        GsInstTeken.woorden(g, Component.translatable(aan ? P + "shift" : P + "uit"), x0 + 14, y0 + 188, PW - 28, GsInstTeken.DOF);
        int[] st = standaardKnop(), kl = klaarKnop();
        GsInstTeken.knop(g, st[0], st[1], st[2], st[3], Component.translatable(GsInstellingLijst.PREFIX + "standaard"),
                GsInstTeken.binnen(hx, hy, st[0], st[1], st[2], st[3]), false);
        GsInstTeken.roodKnop(g, kl[0], kl[1], kl[2], kl[3], Component.translatable(GsInstellingLijst.PREFIX + "klaar"),
                GsInstTeken.binnen(hx, hy, kl[0], kl[1], kl[2], kl[3]));
        // the picker on top
        if (kiezen >= 0) {
            g.nextStratum();
            int[] k = kiezer();
            g.fill(k[0], k[1], k[0] + k[2], k[1] + k[3], 0xF0241610);
            GsInstTeken.rand(g, k[0], k[1], k[2], k[3], GsInstTeken.ROZE_D);
            GsInstTeken.tekst(g, Component.translatable(P + "kies", tabNaam(kiezen)), k[0] + 5, k[1] + 5, GsInstTeken.GEEL);
            for (int i = 0; i < KEUZES.length; i++) {
                int[] b = kiesVak(i);
                boolean nu = GsFToetsen.toets(kiezen) == KEUZES[i];
                GsInstTeken.knop(g, b[0], b[1], b[2], b[3], GsFToetsen.naam(KEUZES[i]), GsInstTeken.binnen(mx, my, b[0], b[1], b[2], b[3]), nu);
            }
        }
        if (!tip.isEmpty()) {
            g.nextStratum();
            GsInstellingenUi.tooltip(g, tip, (int) mx, (int) my);
        }
        g.pose().popMatrix();
    }

    // ---- input ----------------------------------------------------------------------------------------------------------------

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mx = ui(event.x()), my = ui(event.y());
        if (kiezen >= 0) {
            for (int i = 0; i < KEUZES.length; i++) {
                int[] b = kiesVak(i);
                if (GsInstTeken.binnen(mx, my, b[0], b[1], b[2], b[3])) {
                    GsFToetsen.zet(kiezen, KEUZES[i]);
                    GsInstellingenUi.klikGeluid();
                    break;
                }
            }
            kiezen = -1;
            return true;
        }
        if (event.button() != 0) {
            return true;
        }
        for (int t = 0; t < GsFToetsen.TABS; t++) {
            int[] k = toetsKnop(t);
            if (GsInstTeken.binnen(mx, my, k[0], k[1], k[2], k[3])) {
                kiezen = t;
                GsInstellingenUi.klikGeluid();
                return true;
            }
        }
        String[] sl = {GsInstellingLijst.TOETSEN_AAN, GsInstellingLijst.ESC_SLUIT};
        for (int i = 0; i < 2; i++) {
            int[] b = schakel(i);
            if (GsInstTeken.binnen(mx, my, b[0], b[1], b[2], b[3])) {
                GsInstellingLijst.Def d = GsInstellingLijst.def(sl[i]);
                GsInstellingen.zetAan(d.sleutel(), !d.aan());
                GsInstellingenUi.klikGeluid();
                return true;
            }
        }
        int[] st = standaardKnop(), kl = klaarKnop();
        if (GsInstTeken.binnen(mx, my, st[0], st[1], st[2], st[3])) {
            GsFToetsen.standaard();
            GsInstellingenUi.klikGeluid();
            return true;
        }
        if (GsInstTeken.binnen(mx, my, kl[0], kl[1], kl[2], kl[3])) {
            GsInstellingenUi.klikGeluid();
            onClose();
            return true;
        }
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (kiezen >= 0) {
            // the picker is open: pressing F1..F12 / Esc puts that key on the tab; anything else closes it
            if (GsFToetsen.kiesbaar(event.key())) {
                GsFToetsen.zet(kiezen, event.key());
                GsInstellingenUi.klikGeluid();
            }
            kiezen = -1;
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public void onClose() {
        Minecraft.getInstance().setScreen(terug);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
