package nl.juiced.guhs.feature.guhscape.client.ui;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

/**
 * Guhscape ui (client): a registration hook for extra sub-panels of the side panel. The 8 tab slots are full, so another slice
 * (e.g. muziek: the music list) registers a {@link Paneel}; the Instellingen tab then shows one button per registered panel under
 * its own rows, and a click opens that panel in the content area (the Instellingen tab stays lit; any tab click closes it).
 * Also a few of the interface's drawing helpers, so a sub-panel has exactly the same look.
 */
public final class GsZijpaneelHaak {
    /** A sub-panel. Coordinates are the interface's logical pixels; x, y, w, h = the content area (126 x 185). */
    public interface Paneel {
        /** The button text in Instellingen. */
        Component knop();

        void teken(GuiGraphicsExtractor g, int x, int y, int w, int h, double mx, double my, List<Component> tip);

        /** A mouse press inside the content area while this panel is open (knop: 0 = left, 1 = right). */
        void druk(double mx, double my, int knop, int x, int y, int w, int h);
    }

    // the palette of the interface (ARGB)
    public static final int TEKST = GsUiTeken.TEKST, TEKST_DOF = GsUiTeken.TEKST_DOF, ROZE = GsUiTeken.ROZE, ROZE_L = GsUiTeken.ROZE_L,
            ROZE_D = GsUiTeken.ROZE_D, GEEL = GsUiTeken.GEEL, GROEN = GsUiTeken.GROEN, ROOD = GsUiTeken.ROOD, GRIJS = GsUiTeken.GRIJS;

    static final List<Paneel> PANELEN = new ArrayList<>();
    /** The open sub-panel (index in {@link #PANELEN}), -1 = none. */
    static int open = -1;

    private GsZijpaneelHaak() {
    }

    public static void registreer(Paneel p) {
        if (!PANELEN.contains(p)) {
            PANELEN.add(p);
        }
    }

    /** Opens this panel (and the Instellingen tab), e.g. from a command or a test script. */
    public static void open(Paneel p) {
        int i = PANELEN.indexOf(p);
        if (i >= 0) {
            GsUiStaat.tab = 7;
            open = i;
        }
    }

    /** Back to the Instellingen rows. */
    public static void sluit() {
        open = -1;
    }

    public static boolean isOpen(Paneel p) {
        return open >= 0 && open < PANELEN.size() && PANELEN.get(open) == p && GsUiStaat.tab == 7;
    }

    static Paneel geopend() {
        return open >= 0 && open < PANELEN.size() ? PANELEN.get(open) : null;
    }

    // ---- the look ---------------------------------------------------------------------------------------------------------

    public static Font font() {
        return GsUiTeken.font();
    }

    public static void tekst(GuiGraphicsExtractor g, Component c, int x, int y, int kleur) {
        GsUiTeken.tekst(g, c, x, y, kleur);
    }

    public static void inzet(GuiGraphicsExtractor g, int x, int y, int w, int h, boolean licht) {
        GsUiTeken.inzet(g, x, y, w, h, licht);
    }

    public static void rand(GuiGraphicsExtractor g, int x, int y, int w, int h, int kleur) {
        GsUiTeken.rand(g, x, y, w, h, kleur);
    }

    /** A button as in the Instellingen tab (dark wood, pink edge on hover). */
    public static void knop(GuiGraphicsExtractor g, int x, int y, int w, int h, boolean hover) {
        g.fill(x, y, x + w, y + h, hover ? 0xFF5A3248 : 0xFF3E2C22);
        GsUiTeken.rand(g, x, y, w, h, hover ? GsUiTeken.ROZE : 0xFF6E5444);
    }

    /** The panel title with the thin pink line under it (as every tab). */
    public static void titel(GuiGraphicsExtractor g, Component c, int x, int y, int w) {
        GsUiTeken.tekst(g, c, x + 4, y + 4, GsUiTeken.ROZE_L);
        g.fill(x + 4, y + 15, x + w - 4, y + 16, 0x60F48FB1);
    }

    public static boolean binnen(double mx, double my, int x, int y, int w, int h) {
        return GsUiTeken.binnen(mx, my, x, y, w, h);
    }

    public static void klikGeluid() {
        GsUiClient.klikGeluid();
    }
}
