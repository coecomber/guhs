package nl.juiced.guhs.feature.guhscape.client.instellingen;

import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.feature.guhscape.client.ui.GsInstellingenUi;

/**
 * Guhscape settings: the small controls, in the look of the interface (dark wood, pink edges; STIJL.md variant A), all in the
 * interface's logical pixels: a button, a switch, a "- 75% +" stepper, a choice "‹ Normaal ›", a volume bar, the ears.
 */
final class GsInstTeken {
    static final int TEKST = GsInstellingenUi.TEKST, DOF = GsInstellingenUi.TEKST_DOF, ROZE = GsInstellingenUi.ROZE,
            ROZE_L = GsInstellingenUi.ROZE_L, ROZE_D = GsInstellingenUi.ROZE_D, GEEL = GsInstellingenUi.GEEL, GROEN = GsInstellingenUi.GROEN,
            ROOD = GsInstellingenUi.ROOD;
    static final int HOUT = 0xFF3E2C22, HOUT_H = 0xFF5A3248, RAND = 0xFF6E5444, AAN = 0xFF7A3A58;
    static final Identifier OORTJE = Guhs.id("textures/gui/guhscape/poppetje/oortje.png");

    private GsInstTeken() {
    }

    static Font font() {
        return Minecraft.getInstance().font;
    }

    static boolean binnen(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && my >= y && mx < x + w && my < y + h;
    }

    static void rand(GuiGraphicsExtractor g, int x, int y, int w, int h, int kleur) {
        g.fill(x, y, x + w, y + 1, kleur);
        g.fill(x, y + h - 1, x + w, y + h, kleur);
        g.fill(x, y, x + 1, y + h, kleur);
        g.fill(x + w - 1, y, x + w, y + h, kleur);
    }

    static void tekst(GuiGraphicsExtractor g, Component c, int x, int y, int kleur) {
        g.text(font(), c, x, y, kleur, true);
    }

    static void midden(GuiGraphicsExtractor g, Component c, int cx, int y, int kleur) {
        g.text(font(), c, cx - font().width(c) / 2, y, kleur, true);
    }

    /** Text cut to a width (with "..." when it does not fit). */
    static Component kort(Component c, int w) {
        Font f = font();
        if (f.width(c) <= w) {
            return c;
        }
        String s = c.getString();
        while (!s.isEmpty() && f.width(s + "...") > w) {
            s = s.substring(0, s.length() - 1);
        }
        return Component.literal(s + "...").withStyle(c.getStyle());
    }

    /** Wrapped text; returns the height used. */
    static int woorden(GuiGraphicsExtractor g, Component c, int x, int y, int w, int kleur) {
        List<FormattedCharSequence> regels = font().split(c, w);
        for (int i = 0; i < regels.size(); i++) {
            g.text(font(), regels.get(i), x, y + i * 10, kleur, true);
        }
        return regels.size() * 10;
    }

    /** A plain button (dark wood, pink edge on hover); {@code aan} = lit (a chosen category / key). */
    static void knop(GuiGraphicsExtractor g, int x, int y, int w, int h, Component c, boolean hover, boolean aan) {
        g.fill(x, y, x + w, y + h, aan ? AAN : hover ? HOUT_H : HOUT);
        rand(g, x, y, w, h, aan || hover ? ROZE : RAND);
        if (aan) {
            g.fill(x + 1, y + 1, x + w - 1, y + 2, 0x80FFC8DC);
        }
        midden(g, kort(c, w - 4), x + w / 2, y + (h - 8) / 2, aan ? ROZE_L : TEKST);
    }

    /** The main button ("Klaar"): pink with a light line on top. */
    static void roodKnop(GuiGraphicsExtractor g, int x, int y, int w, int h, Component c, boolean hover) {
        g.fill(x, y, x + w, y + h, hover ? 0xFFD0609A : 0xFFB0407A);
        rand(g, x, y, w, h, 0xFF2A1022);
        g.fill(x + 1, y + 1, x + w - 1, y + 2, 0xFFFFD0E6);
        midden(g, c, x + w / 2, y + (h - 8) / 2, 0xFFFFFFFF);
    }

    /** An on/off switch of 24 x 11. */
    static void schakelaar(GuiGraphicsExtractor g, int x, int y, boolean aan, boolean hover) {
        g.fill(x, y, x + 24, y + 11, aan ? ROZE_D : 0xFF2A1E18);
        rand(g, x, y, 24, 11, hover ? ROZE_L : aan ? ROZE : RAND);
        int kx = aan ? x + 14 : x + 2;
        g.fill(kx, y + 2, kx + 8, y + 9, aan ? 0xFFFFE6F2 : 0xFF8C7A6A);
        g.fill(kx, y + 8, kx + 8, y + 9, 0x50000000);
    }

    /** "- waarde +" (w wide, 12 high); returns nothing, see {@link #stapperKant}. */
    static void stapper(GuiGraphicsExtractor g, int x, int y, int w, Component waarde, double mx, double my) {
        boolean hMin = binnen(mx, my, x, y, 12, 12), hPlus = binnen(mx, my, x + w - 12, y, 12, 12);
        knop(g, x, y, 12, 12, Component.literal("-"), hMin, false);
        knop(g, x + w - 12, y, 12, 12, Component.literal("+"), hPlus, false);
        g.fill(x + 13, y, x + w - 13, y + 12, 0x60000000);
        midden(g, waarde, x + w / 2, y + 2, GEEL);
    }

    /** -1 = the minus, +1 = the plus, 0 = neither. */
    static int stapperKant(double mx, double my, int x, int y, int w) {
        if (binnen(mx, my, x, y, 12, 12)) {
            return -1;
        }
        return binnen(mx, my, x + w - 12, y, 12, 12) ? 1 : 0;
    }

    /** A volume-like bar: fill 0..1, w x 8. */
    static void balk(GuiGraphicsExtractor g, int x, int y, int w, double deel, boolean hover) {
        g.fill(x, y, x + w, y + 8, 0xFF1D1714);
        rand(g, x, y, w, 8, hover ? ROZE_L : RAND);
        int v = (int) Math.round((w - 2) * Math.max(0, Math.min(1, deel)));
        if (v > 0) {
            g.fill(x + 1, y + 1, x + 1 + v, y + 7, ROZE_D);
            g.fill(x + 1, y + 1, x + 1 + v, y + 2, 0x80FFC8DC);
        }
    }

    /** Two guh ears sticking out above a frame (STIJL 4: 16 px from both corners). */
    static void oortjes(GuiGraphicsExtractor g, int x, int y, int w) {
        GsInstellingenUi.blit(g, OORTJE, x + 16, y - 11, 20, 15);
        GsInstellingenUi.blit(g, OORTJE, x + w - 36, y - 11, 20, 15);
    }

    /** A title at double size. */
    static void titel(GuiGraphicsExtractor g, Component c, int x, int y) {
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(2f, 2f);
        g.text(font(), c, 0, 0, GEEL, true);
        g.pose().popMatrix();
    }
}
