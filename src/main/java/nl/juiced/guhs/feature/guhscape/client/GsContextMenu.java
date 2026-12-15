package nl.juiced.guhs.feature.guhscape.client;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

/**
 * The right-click menu of Guhscape (contract API, client): a small wooden box with "Kies een optie" and one line per choice, the
 * first line on top. {@link #open} always adds "Annuleren" at the bottom. A click on a line runs it; a click elsewhere, or moving the
 * mouse well away from the box, closes it (as in the genre). Coordinates are GUI-scaled (the same as {@code GuiGraphics}).
 * Drawn on top of everything ({@code RenderGuiEvent.Post}); clicks go to it before anything else.
 */
public final class GsContextMenu {
    public static final int DOEL_KLEUR = 0xFFFF9F40;
    static final int RIJ = 13, KOP = 15, MARGE = 5, WEG = 14;
    private static final int HOUT = 0xF0332417, RAND = 0xFF6B4A2B, ROZE = 0xFFE58FB5, KOP_TEKST = 0xFFF2D7A0, LICHT = 0x55FFD0E6;
    private static List<GsMenuRegel> regels = List.of();
    private static int mx, my, mw, mh;
    private static boolean open;

    private GsContextMenu() {
    }

    /** Opens the menu with these lines at this point of the GUI (it is kept on screen; "Annuleren" is added at the bottom). */
    public static void open(int schermX, int schermY, List<GsMenuRegel> l) {
        Minecraft mc = Minecraft.getInstance();
        Font font = mc.font;
        l = nl.juiced.guhs.feature.guhscape.client.instellingen.GsLinksklik.kiesMenu(l);   // (golf 3: Shift + right click = choose the left click)
        List<GsMenuRegel> alle = new ArrayList<>(l);
        alle.add(new GsMenuRegel(Component.translatable("gui.guhs.guhscape.menu.annuleren"), null, () -> {
        }));
        regels = alle;
        int w = font.width(Component.translatable("gui.guhs.guhscape.menu.kop"));
        for (GsMenuRegel r : alle) {
            w = Math.max(w, font.width(r.tekst()));
        }
        mw = w + MARGE * 2;
        mh = KOP + alle.size() * RIJ + 3;
        int gw = mc.getWindow().getGuiScaledWidth(), gh = mc.getWindow().getGuiScaledHeight();
        mx = Math.max(1, Math.min(schermX - mw / 2, gw - mw - 1));
        my = Math.max(1, Math.min(schermY - 3, gh - mh - 1));
        open = true;
    }

    public static boolean isOpen() {
        return open;
    }

    public static void sluit() {
        open = false;
    }

    /** Is this point (GUI) on the open menu? */
    public static boolean raakt(double x, double y) {
        return open && x >= mx && x < mx + mw && y >= my && y < my + mh;
    }

    /** A left or right click (GUI coordinates) while the menu is open: runs a line or closes. Always eats the click. */
    public static boolean klik(double x, double y) {
        if (!open) {
            return false;
        }
        int i = regel(x, y);
        open = false;
        if (i >= 0) {
            regels.get(i).doe().run();
        }
        return true;
    }

    /** The mouse moved: far from the box = closed. */
    public static void muis(double x, double y) {
        if (open && (x < mx - WEG || x > mx + mw + WEG || y < my - WEG || y > my + mh + WEG)) {
            open = false;
        }
    }

    private static int regel(double x, double y) {
        if (!raakt(x, y)) {
            return -1;
        }
        int i = (int) Math.floor((y - my - KOP) / RIJ);
        return i >= 0 && i < regels.size() ? i : -1;
    }

    public static void teken(GuiGraphicsExtractor g, double muisX, double muisY) {
        if (!open) {
            return;
        }
        Font font = Minecraft.getInstance().font;
        g.fill(mx - 1, my - 1, mx + mw + 1, my + mh + 1, RAND);
        g.fill(mx, my, mx + mw, my + mh, HOUT);
        g.fill(mx, my + KOP - 2, mx + mw, my + KOP - 1, ROZE);
        g.text(font, Component.translatable("gui.guhs.guhscape.menu.kop"), mx + MARGE, my + 3, KOP_TEKST, true);
        int onder = regel(muisX, muisY);
        for (int i = 0; i < regels.size(); i++) {
            int y = my + KOP + i * RIJ;
            if (i == onder) {
                g.fill(mx + 1, y, mx + mw - 1, y + RIJ, LICHT);
            }
            g.text(font, regels.get(i).tekst(), mx + MARGE, y + 2, 0xFFFFFFFF, true);
        }
    }
}
