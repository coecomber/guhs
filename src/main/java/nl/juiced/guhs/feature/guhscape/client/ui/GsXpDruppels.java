package nl.juiced.guhs.feature.guhscape.client.ui;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import nl.juiced.guhs.feature.guhscape.skill.GsSkill;

/**
 * Guhscape ui (client): XP drops. A skill icon with "+125" rises from below the orbs to the top right and fades out; drops that
 * come close together stack (each starts a line lower, so they never overlap).
 */
final class GsXpDruppels {
    private record Druppel(GsSkill skill, long xp, long start) {
    }

    private static final long DUUR = 1800;
    private static final List<Druppel> DRUPPELS = new ArrayList<>();

    private GsXpDruppels() {
    }

    static void voegToe(GsSkill s, long tienden) {
        long nu = System.currentTimeMillis();
        long start = nu;
        // a drop right after another starts a little later, so they rise as a column
        for (Druppel d : DRUPPELS) {
            start = Math.max(start, d.start() + 220);
        }
        long xp = Math.max(1, Math.round(tienden / 10.0));
        DRUPPELS.add(new Druppel(s, xp, start));
    }

    static void teken(GuiGraphicsExtractor g) {
        long nu = System.currentTimeMillis();
        int rechts = GsMinimap.x() - 52, onder = GsMinimap.y() + 100, boven = GsMinimap.y() + 4;
        Iterator<Druppel> it = DRUPPELS.iterator();
        while (it.hasNext()) {
            Druppel d = it.next();
            double t = (nu - d.start()) / (double) DUUR;
            if (t >= 1) {
                it.remove();
                continue;
            }
            if (t < 0 || !GsUiStaat.xpDruppels) {
                continue;
            }
            int y = (int) Math.round(onder - (onder - boven) * t);
            int alfa = t < 0.75 ? 255 : (int) (255 * (1 - (t - 0.75) / 0.25));
            if (alfa < 8) {
                continue;
            }
            String s = "+" + GsUiTeken.getal(d.xp());
            int w = GsUiTeken.font().width(s);
            int x = rechts - w;
            GsUiTeken.blit(g, d.skill().icoon(), x - 18, y - 4, 16, 16);
            g.text(GsUiTeken.font(), s, x, y, (alfa << 24) | 0xFFFFFF, true);
        }
    }
}
