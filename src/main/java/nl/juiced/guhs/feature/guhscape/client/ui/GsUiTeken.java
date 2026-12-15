package nl.juiced.guhs.feature.guhscape.client.ui;

import java.util.List;

import com.mojang.blaze3d.platform.Window;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import nl.juiced.guhs.Guhs;

/**
 * Guhscape ui (client): the shared drawing bits (own guh look: wood + stone frame with pink details) and the scale.
 * <p><b>Scale.</b> The interface is laid out in LOGICAL pixels and drawn in a pose scaled by {@code k / guiScale}, with {@code k}
 * a whole number: one logical pixel is exactly k real pixels, so frames, icons and the pixel font stay crisp at every GUI scale
 * (the same idea as the Vadsrijk menu's {@code MenuIndeling.opschaal}). k follows the GUI scale (plus the Instellingen
 * bigger/smaller), but never so big that the layout ({@link #MIN_W} x {@link #MIN_H} logical) no longer fits the window.
 */
final class GsUiTeken {
    static final int MIN_W = 450, MIN_H = 356;

    // palette (ARGB)
    static final int TEKST = 0xFFF3E5C8, TEKST_DOF = 0xFFB8A888, ROZE = 0xFFF48FB1, ROZE_L = 0xFFFFC8DC, ROZE_D = 0xFFCE5888,
            GEEL = 0xFFFFE070, GROEN = 0xFF8FE07A, ROOD = 0xFFE86060, ZWART = 0xFF281912, BRUIN_D = 0xFF2A1A10, GRIJS = 0xFF8C8C96;

    static final Identifier HOEK = tex("hoek"), RAND_H = tex("rand_h"), RAND_V = tex("rand_v"), VULLING = tex("vulling"),
            PERKAMENT = tex("perkament"), TAB = tex("tab"), TAB_AAN = tex("tab_aan"), ORB = tex("orb"), ORB_HP = tex("orb_hp"),
            ORB_GEBED = tex("orb_gebed"), ORB_REN = tex("orb_ren"), ORB_REN_AAN = tex("orb_ren_aan"), ORB_LEEG = tex("orb_leeg"),
            MINIMAP_RAND = tex("minimap_rand"), KOMPAS = tex("kompas");

    private GsUiTeken() {
    }

    static Identifier tex(String naam) {
        return Guhs.id("textures/gui/guhscape/" + naam + ".png");
    }

    static Identifier tabIcoon(String id) {
        return tex("tab/" + id);
    }

    // ---- scale ----------------------------------------------------------------------------------------------------------------

    /** Real pixels per logical pixel. */
    static int k() {
        Window w = Minecraft.getInstance().getWindow();
        int gs = Math.max(1, w.getGuiScale());
        int maxFit = Math.max(1, Math.min(w.getWidth() / MIN_W, w.getHeight() / MIN_H));
        return Math.max(1, Math.min(maxFit, gs + nl.juiced.guhs.feature.guhscape.client.instellingen.GsInstellingen.getal("ui.grootte", 0)));   // (golf 3: saved setting)
    }

    /** The pose scale from gui coordinates to logical ones. */
    static float schaal() {
        return k() / (float) Math.max(1, Minecraft.getInstance().getWindow().getGuiScale());
    }

    static int lw() {
        return Minecraft.getInstance().getWindow().getWidth() / k();
    }

    static int lh() {
        return Minecraft.getInstance().getWindow().getHeight() / k();
    }

    /** The mouse in logical pixels. */
    static double muisX() {
        Minecraft mc = Minecraft.getInstance();
        Window w = mc.getWindow();
        return mc.mouseHandler.xpos() * w.getWidth() / Math.max(1, w.getScreenWidth()) / k();
    }

    static double muisY() {
        Minecraft mc = Minecraft.getInstance();
        Window w = mc.getWindow();
        return mc.mouseHandler.ypos() * w.getHeight() / Math.max(1, w.getScreenHeight()) / k();
    }

    // ---- drawing --------------------------------------------------------------------------------------------------------------

    static void blit(GuiGraphicsExtractor g, Identifier t, int x, int y, int w, int h) {
        g.blit(RenderPipelines.GUI_TEXTURED, t, x, y, 0f, 0f, w, h, w, h);
    }

    static void blit(GuiGraphicsExtractor g, Identifier t, int x, int y, int u, int v, int w, int h, int tw, int th) {
        g.blit(RenderPipelines.GUI_TEXTURED, t, x, y, u, v, w, h, tw, th);
    }

    /** A texture of tw x th repeated over a rectangle (the last tiles cut off). */
    static void tegel(GuiGraphicsExtractor g, Identifier t, int x, int y, int w, int h, int tw, int th) {
        for (int yy = 0; yy < h; yy += th) {
            for (int xx = 0; xx < w; xx += tw) {
                blit(g, t, x + xx, y + yy, 0, 0, Math.min(tw, w - xx), Math.min(th, h - yy), tw, th);
            }
        }
    }

    /** A frame: wooden planks around, stone corners with a pink gem, the inside filled with {@code vul} (32x32 tile). */
    static void kader(GuiGraphicsExtractor g, int x, int y, int w, int h, Identifier vul) {
        tegel(g, vul, x + 5, y + 5, w - 10, h - 10, 32, 32);
        tegel(g, RAND_H, x + 3, y, w - 6, 7, 32, 7);
        tegel(g, RAND_H, x + 3, y + h - 7, w - 6, 7, 32, 7);
        tegel(g, RAND_V, x, y + 3, 7, h - 6, 7, 32);
        tegel(g, RAND_V, x + w - 7, y + 3, 7, h - 6, 7, 32);
        blit(g, HOEK, x - 1, y - 1, 10, 10);
        blit(g, HOEK, x + w - 9, y - 1, 10, 10);
        blit(g, HOEK, x - 1, y + h - 9, 10, 10);
        blit(g, HOEK, x + w - 9, y + h - 9, 10, 10);
    }

    /** A thin inset (a slot, a tile): dark inside, a lighter bottom/right edge. */
    static void inzet(GuiGraphicsExtractor g, int x, int y, int w, int h, boolean licht) {
        g.fill(x, y, x + w, y + h, licht ? 0x50F48FB1 : 0x40000000);
        g.fill(x, y, x + w, y + 1, 0x80000000);
        g.fill(x, y, x + 1, y + h, 0x80000000);
        g.fill(x, y + h - 1, x + w, y + h, 0x30FFFFFF);
        g.fill(x + w - 1, y, x + w, y + h, 0x30FFFFFF);
    }

    static void rand(GuiGraphicsExtractor g, int x, int y, int w, int h, int kleur) {
        g.fill(x, y, x + w, y + 1, kleur);
        g.fill(x, y + h - 1, x + w, y + h, kleur);
        g.fill(x, y, x + 1, y + h, kleur);
        g.fill(x + w - 1, y, x + w, y + h, kleur);
    }

    static Font font() {
        return Minecraft.getInstance().font;
    }

    static void tekst(GuiGraphicsExtractor g, Component c, int x, int y, int kleur) {
        g.text(font(), c, x, y, kleur, true);
    }

    static void tekst(GuiGraphicsExtractor g, String s, int x, int y, int kleur) {
        g.text(font(), s, x, y, kleur, true);
    }

    static void midden(GuiGraphicsExtractor g, String s, int cx, int y, int kleur) {
        g.text(font(), s, cx - font().width(s) / 2, y, kleur, true);
    }

    /** Our own tooltip box (dark wood, pink edge), kept inside the logical screen. */
    static void tooltip(GuiGraphicsExtractor g, List<Component> regels, int mx, int my) {
        if (regels.isEmpty()) {
            return;
        }
        Font f = font();
        int w = 0;
        for (Component c : regels) {
            w = Math.max(w, f.width(c));
        }
        int h = regels.size() * 10 + 4;
        w += 8;
        int x = mx + 10, y = my - 4;
        if (x + w > lw() - 2) {
            x = mx - w - 6;
        }
        y = Math.max(2, Math.min(y, lh() - h - 2));
        g.fill(x, y, x + w, y + h, 0xF0241610);
        rand(g, x, y, w, h, ROZE_D);
        g.fill(x + 1, y + 1, x + w - 1, y + 2, 0x40FFC8DC);
        for (int i = 0; i < regels.size(); i++) {
            tekst(g, regels.get(i), x + 4, y + 3 + i * 10, i == 0 ? ROZE_L : TEKST);
        }
    }

    /** 1234567 -> "1.234.567" (Dutch). */
    static String getal(long n) {
        String s = Long.toString(Math.abs(n));
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            if (i > 0 && (s.length() - i) % 3 == 0) {
                b.append('.');
            }
            b.append(s.charAt(i));
        }
        return (n < 0 ? "-" : "") + b;
    }

    /** A stack count as in the slot: up to 99 999 as is, then K, from 10 million M (the colour: {@link #aantalKleur}). */
    static String aantal(int n) {
        if (n < 100_000) {
            return Integer.toString(n);
        }
        if (n < 10_000_000) {
            return (n / 1000) + "K";
        }
        return (n / 1_000_000) + "M";
    }

    static int aantalKleur(int n) {
        return n < 100_000 ? GEEL : n < 10_000_000 ? 0xFFFFFFFF : GROEN;
    }

    static boolean binnen(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && my >= y && mx < x + w && my < y + h;
    }
}
