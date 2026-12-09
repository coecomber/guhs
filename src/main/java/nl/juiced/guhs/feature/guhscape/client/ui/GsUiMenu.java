package nl.juiced.guhs.feature.guhscape.client.ui;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

/**
 * TEMPORARY right-click menu of the ui slice (CONTRACT_POC.md: the real one is kern's {@code GsContextMenu.open(x, y, regels)}).
 * At the merge: let {@link #open} hand its lines to kern's widget (or keep this one for the interface, it is drawn in the same
 * HUD layer, which keeps the clicks simple). Lines: "Actie Doel" with the target in orange, plus "Annuleer" at the bottom.
 * The menu closes when the mouse moves more than a few pixels away from it, as in the genre.
 */
final class GsUiMenu {
    record Regel(Component actie, @Nullable Component doel, Runnable doe) {
    }

    private static final int H = 12, KOP = 13;
    private static List<Regel> regels = List.of();
    private static int mx, my, mw, mh;
    private static boolean open;

    private GsUiMenu() {
    }

    static void open(int x, int y, List<Regel> l) {
        List<Regel> alle = new ArrayList<>(l);
        alle.add(new Regel(Component.translatable("guhscape.menu.annuleer"), null, () -> {
        }));
        regels = alle;
        int w = GsUiTeken.font().width(Component.translatable("guhscape.menu.kop"));
        for (Regel r : alle) {
            w = Math.max(w, GsUiTeken.font().width(tekst(r)));
        }
        mw = w + 10;
        mh = KOP + alle.size() * H + 2;
        mx = Math.max(1, Math.min(x - mw / 2, GsUiTeken.lw() - mw - 1));
        my = Math.max(1, Math.min(y - 4, GsUiTeken.lh() - mh - 1));
        open = true;
    }

    static boolean isOpen() {
        return open;
    }

    static void sluit() {
        open = false;
    }

    private static Component tekst(Regel r) {
        return r.doel() == null ? r.actie() : r.actie().copy().append(" ").append(r.doel().copy().withColor(0xFFC890));
    }

    static boolean raakt(double x, double y) {
        return open && GsUiTeken.binnen(x, y, mx, my, mw, mh);
    }

    static void teken(GuiGraphicsExtractor g, double x, double y) {
        if (!open) {
            return;
        }
        if (x < mx - 10 || y < my - 10 || x > mx + mw + 10 || y > my + mh + 10) {
            open = false;
            return;
        }
        g.fill(mx, my, mx + mw, my + mh, 0xF22A1A12);
        g.fill(mx + 1, my + 1, mx + mw - 1, my + KOP, 0xFF7A3A58);
        GsUiTeken.rand(g, mx, my, mw, mh, GsUiTeken.ROZE_D);
        GsUiTeken.tekst(g, Component.translatable("guhscape.menu.kop"), mx + 5, my + 3, GsUiTeken.ROZE_L);
        for (int i = 0; i < regels.size(); i++) {
            int ry = my + KOP + i * H;
            boolean h = GsUiTeken.binnen(x, y, mx + 1, ry, mw - 2, H);
            if (h) {
                g.fill(mx + 1, ry, mx + mw - 1, ry + H, 0x50F48FB1);
            }
            GsUiTeken.tekst(g, tekst(regels.get(i)), mx + 5, ry + 2, h ? 0xFFFFFFFF : GsUiTeken.TEKST);
        }
    }

    /** A click while open: an entry runs it; anywhere else just closes. Always consumed. */
    static void klik(double x, double y) {
        if (raakt(x, y) && y >= my + KOP) {
            int i = (int) ((y - my - KOP) / H);
            if (i >= 0 && i < regels.size()) {
                regels.get(i).doe().run();
            }
        }
        open = false;
    }
}
