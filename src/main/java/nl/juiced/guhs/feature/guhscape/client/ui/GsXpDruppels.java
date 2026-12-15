package nl.juiced.guhs.feature.guhscape.client.ui;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import nl.juiced.guhs.feature.guhscape.client.instellingen.GsXpOpties;
import nl.juiced.guhs.feature.guhscape.skill.GsSkill;

/**
 * Guhscape ui (client): XP drops. A skill icon with "+125" rises from below the orbs to the top right and fades out; drops that
 * come close together stack (each starts a line lower, so they never overlap). Golf 3 (instellingen): the options of
 * {@link GsXpOpties}: per skill, speed, position (right / middle / left) and the total-XP counter on top.
 */
final class GsXpDruppels {
    private record Druppel(GsSkill skill, long xp, long start) {
    }

    private static final List<Druppel> DRUPPELS = new ArrayList<>();

    private GsXpDruppels() {
    }

    static void voegToe(GsSkill s, long tienden) {
        if (!GsXpOpties.toon(s)) {
            return;
        }
        long nu = System.currentTimeMillis();
        long start = nu;
        // a drop right after another starts a little later, so they rise as a column
        for (Druppel d : DRUPPELS) {
            start = Math.max(start, d.start() + 220);
        }
        long xp = Math.max(1, Math.round(tienden / 10.0));
        DRUPPELS.add(new Druppel(s, xp, start));
    }

    /** The x where a line of this width starts, for the chosen position. */
    private static int x(int w) {
        return switch (GsXpOpties.positie()) {
            case GsXpOpties.MIDDEN -> GsUiTeken.lw() / 2 - w / 2;
            case GsXpOpties.LINKS -> 8;
            default -> GsMinimap.x() - 58 - w;
        };
    }

    static void teken(GuiGraphicsExtractor g) {
        long nu = System.currentTimeMillis();
        long duur = GsXpOpties.duur();
        int boven = GsMinimap.y() + 4;
        if (GsXpOpties.positie() == GsXpOpties.LINKS) {
            boven = 18;   // (under the mouse-over line top left)
        }
        if (GsXpOpties.teller()) {
            // the counter: "Totaal-XP 1.234.567" in a small dark box, the drops rise into it
            Component t = Component.translatable("gui.guhs.guhscape.instellingen.xp.teller_tekst", GsUiTeken.getal(GsInstellingenUi.totaalXp()));
            int w = GsUiTeken.font().width(t) + 22;
            int bx = x(w), by = boven;
            g.fill(bx, by, bx + w, by + 14, 0xC0241610);
            GsUiTeken.rand(g, bx, by, w, 14, GsUiTeken.ROZE_D);
            g.pose().pushMatrix();
            g.pose().translate(bx + 3, by + 3);
            g.pose().scale(0.5f, 0.5f);
            GsUiTeken.blit(g, GsUiTeken.tabIcoon("skills"), 0, 0, 16, 16);
            g.pose().popMatrix();
            GsUiTeken.tekst(g, t, bx + 14, by + 3, GsUiTeken.TEKST);
            boven += 18;
        }
        int onder = boven + 96;
        Iterator<Druppel> it = DRUPPELS.iterator();
        while (it.hasNext()) {
            Druppel d = it.next();
            double t = (nu - d.start()) / (double) duur;
            if (t >= 1) {
                it.remove();
                continue;
            }
            if (t < 0 || !GsXpOpties.aan()) {
                continue;
            }
            int y = (int) Math.round(onder - (onder - boven) * t);
            int alfa = t < 0.75 ? 255 : (int) (255 * (1 - (t - 0.75) / 0.25));
            if (alfa < 8) {
                continue;
            }
            String s = "+" + GsUiTeken.getal(d.xp());
            int w = GsUiTeken.font().width(s);
            int x = x(w + 18) + 18;
            GsUiTeken.blit(g, d.skill().icoon(), x - 18, y - 4, 16, 16);
            g.text(GsUiTeken.font(), s, x, y, (alfa << 24) | 0xFFFFFF, true);
        }
    }
}
