package nl.juiced.guhs.feature.guhscape.client.instellingen;

import java.util.List;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import nl.juiced.guhs.feature.guhscape.client.instellingen.GsInstellingLijst.Def;
import nl.juiced.guhs.feature.guhscape.client.ui.GsInstellingenUi;
import nl.juiced.guhs.feature.guhscape.client.ui.GsZijpaneelHaak;

/**
 * Guhscape settings: tab 7 of the side panel (content area 126 x 185): the quick ones (interface size, the three volumes), then
 * "Alle instellingen »" (the full screen), "Toetsen »" (the F-key dialog) and one button per registered sub-panel (the music
 * list). Called from {@code GsZijpaneel} (one line in teken, one in druk).
 */
public final class GsInstellingenTab {
    private static final String P = GsInstellingLijst.PREFIX;
    private static final String[] VOLUMES = {GsInstellingLijst.VOL_MUZIEK, GsInstellingLijst.VOL_EFFECTEN, GsInstellingLijst.VOL_OMGEVING};
    private static final int KNOP_Y = 92;

    private GsInstellingenTab() {
    }

    private static int[] knop(int x, int y, int w, int i) {
        return new int[] {x + 4, y + KNOP_Y + i * 21, w - 8, 18};
    }

    public static void teken(GuiGraphicsExtractor g, int x, int y, int w, int h, double mx, double my, List<Component> tip) {
        GsInstTeken.tekst(g, Component.translatable("guhscape.tab.instellingen"), x + 4, y + 4, GsInstTeken.ROZE_L);
        g.fill(x + 4, y + 15, x + w - 4, y + 16, 0x60F48FB1);
        // interface size
        Def grootte = GsInstellingLijst.def(GsInstellingLijst.UI_GROOTTE);
        GsInstTeken.tekst(g, Component.translatable(P + "tab.grootte"), x + 4, y + 23, GsInstTeken.TEKST);
        GsInstTeken.stapper(g, x + w - 52, y + 21, 48, GsInstellingenScherm.waarde(grootte), mx, my);
        if (GsInstTeken.binnen(mx, my, x + 2, y + 19, w - 4, 16)) {
            tip.add(grootte.naam());
            tip.addAll(GsInstellingenScherm.splits(grootte.uitleg()));
        }
        // the volumes
        for (int i = 0; i < VOLUMES.length; i++) {
            Def d = GsInstellingLijst.def(VOLUMES[i]);
            int ry = y + 41 + i * 17;
            boolean hv = GsInstTeken.binnen(mx, my, x + 2, ry - 2, w - 4, 15);
            GsInstTeken.tekst(g, Component.translatable(P + "tab." + VOLUMES[i]), x + 4, ry + 1, hv ? GsInstTeken.ROZE_L : GsInstTeken.TEKST);
            GsInstTeken.balk(g, x + w - 62, ry + 1, 58, GsInstellingenScherm.lees(d) / 100.0, hv);
            if (hv) {
                tip.add(d.naam());
                tip.add(GsInstellingenScherm.waarde(d));
                tip.add(Component.translatable(P + "tab.volume_tip"));
            }
        }
        // the buttons
        Component[] teksten = {Component.translatable(P + "tab.alles"), Component.translatable(P + "tab.toetsen")};
        List<GsZijpaneelHaak.Paneel> panelen = GsInstellingenUi.panelen();
        for (int i = 0; i < teksten.length + panelen.size(); i++) {
            int[] b = knop(x, y, w, i);
            boolean hb = GsInstTeken.binnen(mx, my, b[0], b[1], b[2], b[3]);
            Component t = i < teksten.length ? teksten[i] : panelen.get(i - teksten.length).knop();
            GsZijpaneelHaak.knop(g, b[0], b[1], b[2], b[3], hb);
            GsInstTeken.tekst(g, GsInstTeken.kort(t, b[2] - 8), b[0] + 4, b[1] + 5, GsInstTeken.TEKST);
            if (hb && i == 1) {
                tip.add(Component.translatable(P + "tab.toetsen"));
                tip.add(Component.translatable(P + "tab.toetsen_tip", GsFToetsen.naam(GsFToetsen.toets(0)), GsFToetsen.naam(GsFToetsen.toets(4)),
                        GsFToetsen.naam(GsFToetsen.toets(5)), GsFToetsen.naam(GsFToetsen.toets(1))));
            }
        }
        int ty = y + KNOP_Y + (teksten.length + panelen.size()) * 21 + 3;
        if (ty + 20 < y + h) {
            GsInstTeken.woorden(g, Component.translatable(P + "tab.hint"), x + 4, ty, w - 8, GsInstTeken.DOF);
        }
    }

    public static void druk(double mx, double my, int knop, int x, int y, int w, int h) {
        // size
        int kant = GsInstTeken.stapperKant(mx, my, x + w - 52, y + 21, 48);
        if (kant != 0 && knop == 0) {
            Def d = GsInstellingLijst.def(GsInstellingLijst.UI_GROOTTE);
            GsInstellingenScherm.schrijf(d, GsInstellingenScherm.lees(d) + kant);
            GsInstellingenUi.klikGeluid();
            return;
        }
        // volumes: a click on the bar sets it
        for (int i = 0; i < VOLUMES.length; i++) {
            int ry = y + 41 + i * 17;
            if (GsInstTeken.binnen(mx, my, x + w - 64, ry - 2, 62, 13)) {
                Def d = GsInstellingLijst.def(VOLUMES[i]);
                double deel = (mx - (x + w - 61)) / 56.0;
                GsInstellingenScherm.schrijf(d, (int) Math.round(Math.max(0, Math.min(1, deel)) * 20) * 5);
                GsInstellingenUi.klikGeluid();
                return;
            }
        }
        if (knop != 0) {
            return;
        }
        List<GsZijpaneelHaak.Paneel> panelen = GsInstellingenUi.panelen();
        for (int i = 0; i < 2 + panelen.size(); i++) {
            int[] b = knop(x, y, w, i);
            if (GsInstTeken.binnen(mx, my, b[0], b[1], b[2], b[3])) {
                GsInstellingenUi.klikGeluid();
                switch (i) {
                    case 0 -> GsInstellingenScherm.open();
                    case 1 -> GsToetsenScherm.open();
                    default -> GsInstellingenUi.openPaneel(i - 2);
                }
                return;
            }
        }
    }
}
