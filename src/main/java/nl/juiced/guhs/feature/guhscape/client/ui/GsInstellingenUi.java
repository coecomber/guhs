package nl.juiced.guhs.feature.guhscape.client.ui;

import java.util.List;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import nl.juiced.guhs.feature.guhscape.skill.GsSkills;

/**
 * Golf 3, slice instellingen: the few package-private bits of the interface the settings slice needs (the look, the scale, the
 * open tab, the sub-panels, the XP list). An own file, so the interface's own classes stay untouched apart from one-line hooks.
 */
public final class GsInstellingenUi {
    public static final int TEKST = GsUiTeken.TEKST, TEKST_DOF = GsUiTeken.TEKST_DOF, ROZE = GsUiTeken.ROZE, ROZE_L = GsUiTeken.ROZE_L,
            ROZE_D = GsUiTeken.ROZE_D, GEEL = GsUiTeken.GEEL, GROEN = GsUiTeken.GROEN, ROOD = GsUiTeken.ROOD, GRIJS = GsUiTeken.GRIJS;
    public static final Identifier VULLING = GsUiTeken.VULLING, PERKAMENT = GsUiTeken.PERKAMENT;

    private GsInstellingenUi() {
    }

    // ---- the look + scale -----------------------------------------------------------------------------------------------------

    public static void kader(GuiGraphicsExtractor g, int x, int y, int w, int h) {
        GsUiTeken.kader(g, x, y, w, h, GsUiTeken.VULLING);
    }

    public static void blit(GuiGraphicsExtractor g, Identifier t, int x, int y, int w, int h) {
        GsUiTeken.blit(g, t, x, y, w, h);
    }

    public static Identifier tabIcoon(String id) {
        return GsUiTeken.tabIcoon(id);
    }

    public static void tooltip(GuiGraphicsExtractor g, List<Component> regels, int mx, int my) {
        GsUiTeken.tooltip(g, regels, mx, my);
    }

    public static void midden(GuiGraphicsExtractor g, String s, int cx, int y, int kleur) {
        GsUiTeken.midden(g, s, cx, y, kleur);
    }

    public static String getal(long n) {
        return GsUiTeken.getal(n);
    }

    /** The pose scale from gui coordinates to the interface's logical pixels. */
    public static float schaal() {
        return GsUiTeken.schaal();
    }

    public static int lw() {
        return GsUiTeken.lw();
    }

    public static int lh() {
        return GsUiTeken.lh();
    }

    public static double muisX() {
        return GsUiTeken.muisX();
    }

    public static double muisY() {
        return GsUiTeken.muisY();
    }

    // ---- state ----------------------------------------------------------------------------------------------------------------

    /** Is the interface shown (in Guhscape, or the dev test mode)? */
    public static boolean actief() {
        return GsUiStaat.actief();
    }

    public static int tab() {
        return GsUiStaat.tab;
    }

    /** The number of tabs the side panel knows (8 now; 9 once the gevecht tab is in). */
    public static int tabs() {
        return GsZijpaneel.TABS.length;
    }

    public static String tabId(int i) {
        return i >= 0 && i < GsZijpaneel.TABS.length ? GsZijpaneel.TABS[i] : "gevecht";
    }

    /** Opens this tab (as a click on it does). */
    public static void zetTab(int t) {
        if (t >= 0 && t < GsZijpaneel.TABS.length) {
            GsUiStaat.tab = t;
            GsUiStaat.gekozenVak = -1;
            GsZijpaneelHaak.sluit();
            GsUiClient.klikGeluid();
        }
    }

    /** The open sub-panel of the Instellingen tab (e.g. the music list), or -1. */
    public static int subPaneel() {
        return GsZijpaneelHaak.geopend() == null ? -1 : GsZijpaneelHaak.open;
    }

    public static List<GsZijpaneelHaak.Paneel> panelen() {
        return GsZijpaneelHaak.PANELEN;
    }

    public static void openPaneel(int i) {
        GsZijpaneelHaak.open = i;
    }

    /** A game message in the chat panel (only this client; not saved). */
    public static void bericht(Component c) {
        if (GsUiStaat.actief()) {
            GsUiStaat.bericht(c, nl.juiced.guhs.feature.guhscape.bericht.GsBericht.SPEL);
        } else {
            net.minecraft.client.Minecraft.getInstance().gui.getChat().addClientSystemMessage(c);
        }
    }

    public static void klikGeluid() {
        GsUiClient.klikGeluid();
    }

    /** Your combat level (from the synced XP). */
    public static int gevechtsLevel() {
        return GsSkills.gevechtsLevel(GsUiStaat.XP);
    }

    /** The XP of all skills together (whole XP). */
    public static long totaalXp() {
        long som = 0;
        for (long v : GsUiStaat.XP) {
            som += v / 10;
        }
        return som;
    }

    /** Minimap position (logical pixels; the ring is 100 wide). */
    public static int minimapX() {
        return GsMinimap.x();
    }

    public static int minimapY() {
        return GsMinimap.y();
    }

    public static int zijpaneelY() {
        return GsZijpaneel.y();
    }
}
