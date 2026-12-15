package nl.juiced.guhs.feature.guhscape.client.instellingen;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import nl.juiced.guhs.feature.guhscape.client.instellingen.GsInstellingLijst.Categorie;
import nl.juiced.guhs.feature.guhscape.client.instellingen.GsInstellingLijst.Def;
import nl.juiced.guhs.feature.guhscape.client.instellingen.GsInstellingLijst.Soort;
import nl.juiced.guhs.feature.guhscape.client.ui.GsInstellingenUi;
import nl.juiced.guhs.feature.guhscape.skill.GsSkill;

/**
 * Guhscape settings: the full settings screen ("Alle instellingen" in the Instellingen tab), in the same wooden frame as the
 * interface: categories on the left (Bediening, Camera, Chat & XP, Geluid, Weergave, Hulpjes, Linksklik), the rows of the chosen
 * category on the right (switch / stepper / choice / button; hover = the explanation), "Standaard" puts the category back, "Klaar"
 * closes. The game keeps running behind it (not a pause screen). Everything is saved at once ({@link GsInstellingen}).
 */
public class GsInstellingenScherm extends Screen {
    static final int PW = 360, PH = 262, CAT_W = 88, RIJ = 20, CTRL_W = 86;
    private static int categorie = 0;
    private int scroll;
    private final Screen terug;

    public GsInstellingenScherm(Screen terug) {
        super(Component.translatable(GsInstellingLijst.PREFIX + "titel"));
        this.terug = terug;
    }

    public static void open() {
        Minecraft mc = Minecraft.getInstance();
        mc.setScreen(new GsInstellingenScherm(mc.screen));
    }

    /** Opens it on this category (0..6), e.g. from a test script. */
    public static void open(int cat) {
        categorie = Math.max(0, Math.min(GsInstellingLijst.CATEGORIEEN.size() - 1, cat));
        open();
    }

    // ---- values (a few keys live elsewhere: the music volume is the music slice's own) ---------------------------------------

    static int lees(Def d) {
        if (d.sleutel().equals(GsInstellingLijst.VOL_MUZIEK)) {
            return nl.juiced.guhs.feature.guhscape.muziek.client.GsMuziekClient.volume();
        }
        return d.getal();
    }

    static void schrijf(Def d, int v) {
        v = Math.max(d.min(), Math.min(d.max(), v));
        if (d.sleutel().equals(GsInstellingLijst.VOL_MUZIEK)) {
            nl.juiced.guhs.feature.guhscape.muziek.client.GsMuziekClient.zetVolume(v);
        }
        if (d.soort() == Soort.AAN_UIT) {
            GsInstellingen.zetAan(d.sleutel(), v != 0);
        } else {
            GsInstellingen.zetGetal(d.sleutel(), v);
        }
    }

    static Component waarde(Def d) {
        if (d.soort() == Soort.GETAL) {
            int v = lees(d);
            if (d.sleutel().startsWith("volume.") && v <= 0) {
                return Component.translatable(GsInstellingLijst.PREFIX + "uit");
            }
            if (d.sleutel().equals(GsInstellingLijst.UI_GROOTTE)) {
                return Component.literal(v == 0 ? "0" : (v > 0 ? "+" : "") + v);
            }
            return Component.literal(v + d.eenheid());
        }
        return d.waardeTekst();
    }

    // ---- layout ---------------------------------------------------------------------------------------------------------------

    private static int px() {
        return (GsInstellingenUi.lw() - PW) / 2;
    }

    private static int py() {
        return Math.max(14, (GsInstellingenUi.lh() - PH) / 2);
    }

    private static int[] vlak() {   // the rows' area: x, y, w, h
        return new int[] {px() + CAT_W + 16, py() + 40, PW - CAT_W - 28, PH - 74};
    }

    private static int[] catKnop(int i) {
        return new int[] {px() + 10, py() + 40 + i * 22, CAT_W, 18};
    }

    private static int[] klaarKnop() {
        return new int[] {px() + PW - 74, py() + PH - 28, 62, 16};
    }

    private static int[] standaardKnop() {
        return new int[] {px() + 10, py() + PH - 28, CAT_W, 16};
    }

    private static int[] sluitKnop() {
        return new int[] {px() + PW - 24, py() + 10, 13, 13};
    }

    private static double ui(double gui) {
        return gui / GsInstellingenUi.schaal();
    }

    /** The rows of the open category (Linksklik is built live from the stored choices). */
    private static List<Rij> rijen() {
        List<Rij> l = new ArrayList<>();
        Categorie c = GsInstellingLijst.CATEGORIEEN.get(categorie);
        if (c.id().equals("linksklik")) {
            for (String s : GsLinksklik.keuzes()) {
                l.add(new Rij(null, s, RIJ));
            }
            l.add(new Rij(null, null, 60));   // (the explanation)
            return l;
        }
        for (Def d : c.rijen()) {
            l.add(new Rij(d, null, d.soort() == Soort.SKILLS ? 74 : RIJ));
        }
        return l;
    }

    private record Rij(Def def, String linksklik, int hoog) {
    }

    // ---- drawing --------------------------------------------------------------------------------------------------------------

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
        g.fill(0, 0, width, height, 0x60100808);   // (no blur: the world and the interface stay visible behind it)
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
        super.extractRenderState(g, mouseX, mouseY, a);
        float s = GsInstellingenUi.schaal();
        double mx = ui(mouseX), my = ui(mouseY);
        g.pose().pushMatrix();
        g.pose().scale(s, s);
        List<Component> tip = new ArrayList<>();
        int x0 = px(), y0 = py();
        GsInstTeken.oortjes(g, x0, y0, PW);
        GsInstellingenUi.kader(g, x0, y0, PW, PH);
        GsInstTeken.titel(g, getTitle(), x0 + 12, y0 + 11);
        g.fill(x0 + 10, y0 + 31, x0 + PW - 10, y0 + 32, 0x60F48FB1);
        int[] sk = sluitKnop();
        GsInstTeken.knop(g, sk[0], sk[1], sk[2], sk[3], Component.literal("x"), GsInstTeken.binnen(mx, my, sk[0], sk[1], sk[2], sk[3]), false);
        // categories
        for (int i = 0; i < GsInstellingLijst.CATEGORIEEN.size(); i++) {
            int[] b = catKnop(i);
            GsInstTeken.knop(g, b[0], b[1], b[2], b[3], GsInstellingLijst.CATEGORIEEN.get(i).naam(),
                    GsInstTeken.binnen(mx, my, b[0], b[1], b[2], b[3]), i == categorie);
        }
        g.fill(x0 + CAT_W + 12, y0 + 40, x0 + CAT_W + 13, y0 + PH - 12, 0x60F48FB1);
        // the rows (clipped to the area, scrolled)
        int[] v = vlak();
        g.enableScissor(v[0], v[1] - 2, v[0] + v[2], v[1] + v[3]);
        int y = v[1] - scroll;
        for (Rij r : rijen()) {
            if (y + r.hoog() > v[1] - 2 && y < v[1] + v[3]) {
                tekenRij(g, r, v[0], y, v[2], mx, my, tip, GsInstTeken.binnen(mx, my, v[0], v[1], v[2], v[3]));
            }
            y += r.hoog();
        }
        g.disableScissor();
        int totaal = y + scroll - v[1];
        if (totaal > v[3]) {
            // a thin scroll bar on the right
            int bh = Math.max(12, v[3] * v[3] / totaal), by = v[1] + (v[3] - bh) * scroll / Math.max(1, totaal - v[3]);
            g.fill(v[0] + v[2] + 2, v[1], v[0] + v[2] + 4, v[1] + v[3], 0x40000000);
            g.fill(v[0] + v[2] + 2, by, v[0] + v[2] + 4, by + bh, GsInstTeken.ROZE_D);
        }
        // bottom buttons
        int[] st = standaardKnop();
        boolean linksklik = GsInstellingLijst.CATEGORIEEN.get(categorie).id().equals("linksklik");
        GsInstTeken.knop(g, st[0], st[1], st[2], st[3], Component.translatable(GsInstellingLijst.PREFIX + (linksklik ? "alles_wissen" : "standaard")),
                GsInstTeken.binnen(mx, my, st[0], st[1], st[2], st[3]), false);
        if (GsInstTeken.binnen(mx, my, st[0], st[1], st[2], st[3])) {
            tip.add(Component.translatable(GsInstellingLijst.PREFIX + (linksklik ? "alles_wissen" : "standaard")));
            tip.add(Component.translatable(GsInstellingLijst.PREFIX + (linksklik ? "alles_wissen.uitleg" : "standaard.uitleg"),
                    GsInstellingLijst.CATEGORIEEN.get(categorie).naam()));
        }
        int[] kl = klaarKnop();
        GsInstTeken.roodKnop(g, kl[0], kl[1], kl[2], kl[3], Component.translatable(GsInstellingLijst.PREFIX + "klaar"),
                GsInstTeken.binnen(mx, my, kl[0], kl[1], kl[2], kl[3]));
        GsInstTeken.tekst(g, Component.translatable(GsInstellingLijst.PREFIX + "bewaard"), x0 + CAT_W + 18, y0 + PH - 24, GsInstTeken.DOF);
        if (!tip.isEmpty()) {
            g.nextStratum();
            GsInstellingenUi.tooltip(g, tip, (int) mx, (int) my);
        }
        g.pose().popMatrix();
    }

    private void tekenRij(GuiGraphicsExtractor g, Rij r, int x, int y, int w, double mx, double my, List<Component> tip, boolean inVlak) {
        boolean hover = inVlak && GsInstTeken.binnen(mx, my, x, y, w, r.hoog() - 1);
        if (hover) {
            g.fill(x, y, x + w, y + r.hoog() - 1, 0x18F48FB1);
        }
        int cx = x + w - CTRL_W - 2;
        if (r.def() == null) {
            if (r.linksklik() == null) {
                Component uitleg = Component.translatable(GsInstellingLijst.PREFIX + (GsLinksklik.keuzes().isEmpty() ? "linksklik.leeg" : "linksklik.hoe"));
                GsInstTeken.woorden(g, uitleg, x + 4, y + 6, w - 8, GsInstTeken.DOF);
                return;
            }
            // a stored left-click choice: "Kip" ... "Aanvallen" [wis]
            GsInstTeken.tekst(g, GsInstTeken.kort(GsLinksklik.doelNaam(r.linksklik()), w - CTRL_W - 60), x + 4, y + 6, GsInstTeken.GEEL);
            Component actie = GsLinksklik.actieNaam(r.linksklik());
            GsInstTeken.tekst(g, GsInstTeken.kort(actie, 72), cx - 46, y + 6, GsInstTeken.TEKST);
            int bx = cx + CTRL_W - 40;
            boolean h = GsInstTeken.binnen(mx, my, bx, y + 4, 40, 12) && inVlak;
            GsInstTeken.knop(g, bx, y + 4, 40, 12, Component.translatable(GsInstellingLijst.PREFIX + "wis"), h, false);
            if (hover) {
                tip.add(GsLinksklik.doelNaam(r.linksklik()));
                tip.add(Component.translatable(GsInstellingLijst.PREFIX + "linksklik.rij", actie));
            }
            return;
        }
        Def d = r.def();
        boolean volume = d.sleutel().startsWith("volume.");
        GsInstTeken.tekst(g, GsInstTeken.kort(d.naam(), w - CTRL_W - 10 - (volume ? 32 : 0)), x + 4, y + 6, hover ? GsInstTeken.ROZE_L : GsInstTeken.TEKST);
        switch (d.soort()) {
            case AAN_UIT -> {
                boolean aan = d.aan();
                GsInstTeken.tekst(g, d.waardeTekst(), cx + CTRL_W - 52, y + 6, aan ? GsInstTeken.GROEN : GsInstTeken.DOF);
                GsInstTeken.schakelaar(g, cx + CTRL_W - 26, y + 4, aan, hover);
            }
            case GETAL -> {
                if (volume) {
                    // a bar with - and + (click on the bar = set)
                    GsInstTeken.stapper(g, cx, y + 4, CTRL_W, Component.empty(), inVlak ? mx : -1, my);
                    GsInstTeken.balk(g, cx + 14, y + 6, CTRL_W - 28, lees(d) / 100.0, hover);
                    Component t = waarde(d);
                    GsInstTeken.tekst(g, t, cx - 4 - GsInstTeken.font().width(t), y + 6, GsInstTeken.GEEL);
                } else {
                    GsInstTeken.stapper(g, cx, y + 4, CTRL_W, waarde(d), inVlak ? mx : -1, my);
                }
            }
            case KEUZE -> {
                boolean h = inVlak && GsInstTeken.binnen(mx, my, cx, y + 3, CTRL_W, 14);
                GsInstTeken.knop(g, cx, y + 3, CTRL_W, 14, Component.literal("‹ ").append(d.waardeTekst()).append(" ›"), h, false);
            }
            case KNOP -> {
                boolean h = inVlak && GsInstTeken.binnen(mx, my, cx, y + 3, CTRL_W, 14);
                GsInstTeken.knop(g, cx, y + 3, CTRL_W, 14, Component.translatable(GsInstellingLijst.PREFIX + d.sleutel() + ".knop"), h, false);
            }
            case SKILLS -> skillRaster(g, d, x, y, w, mx, my, tip, inVlak);
        }
        if (hover && d.soort() != Soort.SKILLS) {
            tip.add(d.naam());
            tip.addAll(splits(d.uitleg()));
        }
    }

    /** The explanation in lines of at most ~200 pixels (our tooltip does not wrap by itself). */
    static List<Component> splits(Component c) {
        List<Component> l = new ArrayList<>();
        String rest = c.getString();
        while (!rest.isEmpty()) {
            int n = GsInstTeken.font().plainSubstrByWidth(rest, 200).length();
            if (n < rest.length()) {
                int spatie = rest.lastIndexOf(' ', n);
                if (spatie > 0) {
                    n = spatie;
                }
            }
            l.add(Component.literal(rest.substring(0, n).trim()));
            rest = rest.substring(Math.min(rest.length(), n)).trim();
        }
        return l;
    }

    private static final int SK = 25;

    private static int[] skillVak(int i, int x, int y) {
        return new int[] {x + 6 + (i % 8) * SK, y + 16 + (i / 8) * 19, 20, 18};
    }

    private void skillRaster(GuiGraphicsExtractor g, Def d, int x, int y, int w, double mx, double my, List<Component> tip, boolean inVlak) {
        for (int i = 0; i < GsSkill.AANTAL; i++) {
            GsSkill s = GsSkill.values()[i];
            int[] b = skillVak(i, x, y);
            boolean aan = GsXpOpties.skillAan(s);
            boolean h = inVlak && GsInstTeken.binnen(mx, my, b[0], b[1], b[2], b[3]);
            g.fill(b[0], b[1], b[0] + b[2], b[1] + b[3], aan ? 0x50F48FB1 : 0x40000000);
            GsInstTeken.rand(g, b[0], b[1], b[2], b[3], h ? GsInstTeken.ROZE_L : aan ? GsInstTeken.ROZE_D : GsInstTeken.RAND);
            GsInstellingenUi.blit(g, s.icoon(), b[0] + 2, b[1] + 1, 16, 16);
            if (!aan) {
                g.fill(b[0] + 1, b[1] + 1, b[0] + b[2] - 1, b[1] + b[3] - 1, 0xA0201410);
            }
            if (h) {
                tip.add(s.naam());
                tip.add(Component.translatable(GsInstellingLijst.PREFIX + (aan ? "xp.skill.aan" : "xp.skill.uit")));
            }
        }
    }

    // ---- input ----------------------------------------------------------------------------------------------------------------

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mx = ui(event.x()), my = ui(event.y());
        int knop = event.button();
        int[] sk = sluitKnop(), kl = klaarKnop(), st = standaardKnop();
        if (knop == 0 && (GsInstTeken.binnen(mx, my, sk[0], sk[1], sk[2], sk[3]) || GsInstTeken.binnen(mx, my, kl[0], kl[1], kl[2], kl[3]))) {
            GsInstellingenUi.klikGeluid();
            onClose();
            return true;
        }
        if (knop == 0 && GsInstTeken.binnen(mx, my, st[0], st[1], st[2], st[3])) {
            GsInstellingenUi.klikGeluid();
            Categorie c = GsInstellingLijst.CATEGORIEEN.get(categorie);
            if (c.id().equals("linksklik")) {
                GsLinksklik.wisAlles();
            } else {
                for (Def d : c.rijen()) {
                    d.standaardTerug();
                    if (d.sleutel().equals(GsInstellingLijst.VOL_MUZIEK)) {
                        schrijf(d, d.standaard());
                    }
                }
            }
            return true;
        }
        for (int i = 0; i < GsInstellingLijst.CATEGORIEEN.size(); i++) {
            int[] b = catKnop(i);
            if (GsInstTeken.binnen(mx, my, b[0], b[1], b[2], b[3])) {
                if (categorie != i) {
                    categorie = i;
                    scroll = 0;
                    GsInstellingenUi.klikGeluid();
                }
                return true;
            }
        }
        int[] v = vlak();
        if (!GsInstTeken.binnen(mx, my, v[0], v[1], v[2], v[3])) {
            return super.mouseClicked(event, doubleClick);
        }
        int y = v[1] - scroll;
        for (Rij r : rijen()) {
            if (my >= y && my < y + r.hoog()) {
                if (klikRij(r, v[0], y, v[2], mx, my, knop)) {
                    GsInstellingenUi.klikGeluid();
                }
                return true;
            }
            y += r.hoog();
        }
        return true;
    }

    private boolean klikRij(Rij r, int x, int y, int w, double mx, double my, int knop) {
        int cx = x + w - CTRL_W - 2;
        if (r.def() == null) {
            if (r.linksklik() != null && GsInstTeken.binnen(mx, my, cx + CTRL_W - 40, y + 4, 40, 12)) {
                GsInstellingen.wis(r.linksklik());
                return true;
            }
            return false;
        }
        Def d = r.def();
        switch (d.soort()) {
            case AAN_UIT -> {
                // the whole row toggles (a big target, as in the genre)
                schrijf(d, d.aan() ? 0 : 1);
                return true;
            }
            case GETAL -> {
                int kant = GsInstTeken.stapperKant(mx, my, cx, y + 4, CTRL_W);
                if (kant == 0 && d.sleutel().startsWith("volume.") && GsInstTeken.binnen(mx, my, cx + 14, y + 3, CTRL_W - 28, 10)) {
                    double deel = (mx - cx - 15) / (CTRL_W - 30.0);
                    schrijf(d, (int) Math.round(Math.max(0, Math.min(1, deel)) * 100 / 5.0) * 5);
                    return true;
                }
                if (kant == 0 && knop == 0) {
                    return false;
                }
                if (kant == 0) {
                    kant = -1;   // (a right click anywhere on the row: one step down)
                }
                schrijf(d, lees(d) + kant * d.stap());
                return true;
            }
            case KEUZE -> {
                if (!GsInstTeken.binnen(mx, my, cx, y + 3, CTRL_W, 14)) {
                    return false;
                }
                int stap = knop == 1 || mx < cx + CTRL_W / 3.0 ? -1 : 1;
                schrijf(d, Math.floorMod(d.getal() + stap, d.keuzes()));
                return true;
            }
            case KNOP -> {
                if (GsInstTeken.binnen(mx, my, cx, y + 3, CTRL_W, 14) && d.doe() != null) {
                    d.doe().run();
                    return true;
                }
                return false;
            }
            case SKILLS -> {
                for (int i = 0; i < GsSkill.AANTAL; i++) {
                    int[] b = skillVak(i, x, y);
                    if (GsInstTeken.binnen(mx, my, b[0], b[1], b[2], b[3])) {
                        GsSkill s = GsSkill.values()[i];
                        GsXpOpties.zetSkill(s, !GsXpOpties.skillAan(s));
                        return true;
                    }
                }
                return false;
            }
        }
        return false;
    }

    @Override
    public boolean mouseScrolled(double x, double y, double sx, double sy) {
        int totaal = 0;
        for (Rij r : rijen()) {
            totaal += r.hoog();
        }
        int max = Math.max(0, totaal - vlak()[3]);
        scroll = Math.max(0, Math.min(max, scroll - (int) Math.signum(sy) * RIJ));
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.key() >= 49 && event.key() < 49 + GsInstellingLijst.CATEGORIEEN.size()) {   // 1..7: a category
            categorie = event.key() - 49;
            scroll = 0;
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
