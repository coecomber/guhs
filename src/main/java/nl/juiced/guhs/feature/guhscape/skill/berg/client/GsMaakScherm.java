package nl.juiced.guhs.feature.guhscape.skill.berg.client;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.feature.guhscape.skill.berg.GsBergPayloads;

/**
 * The make screen of a station (oven, anvil, potter's wheel, kiln): OSRS-like, a grid of everything the station can make. Each cell
 * shows the item, its name and "Lv 11 · 2x" (level and material count; green when you have it, red when not); the name is light when
 * you can make it now, dim when not. Hover = all requirements (red / green). Tabs on top (the anvil: one per metal; the oven: Staven /
 * Sieraden), the amount at the bottom (1 / 5 / 10 / Alles; remembered). A click on a cell makes it and closes the screen. Own guh
 * frame (wood + stone + pink, the Guhscape ui textures).
 */
public class GsMaakScherm extends Screen {
    private static final int KOLOMMEN = 6, CEL_W = 64, CEL_H = 54, RAND = 12, KOP = 24, TABS = 18, ONDER = 30;
    private static final int TITEL = 0xFFFFD35A, TEKST = 0xFFF3E5C8, DOF = 0xFF8C7C6C, GROEN = 0xFF8FE07A, ROOD = 0xFFE86060,
            ROZE = 0xFFF48FB1;
    private static final Identifier HOEK = tex("hoek"), RAND_H = tex("rand_h"), RAND_V = tex("rand_v"), VULLING = tex("vulling");
    private static final int[] AANTALLEN = {1, 5, 10, Integer.MAX_VALUE};
    /** The amount chosen last (kept between screens, like the old game). */
    private static int aantalKeuze = 3;

    private final GsBergPayloads.Scherm s;
    private String groep;

    public GsMaakScherm(GsBergPayloads.Scherm s) {
        super(s.titel());
        this.s = s;
        this.groep = s.eerste();
    }

    private static Identifier tex(String naam) {
        return Guhs.id("textures/gui/guhscape/" + naam + ".png");
    }

    private List<GsBergPayloads.Optie> zichtbaar() {
        List<GsBergPayloads.Optie> l = new ArrayList<>();
        for (GsBergPayloads.Optie o : s.opties()) {
            if (o.groep().equals(groep)) {
                l.add(o);
            }
        }
        return l;
    }

    private int rijen() {
        int max = 1;
        for (String g : s.groepen()) {
            int n = 0;
            for (GsBergPayloads.Optie o : s.opties()) {
                if (o.groep().equals(g)) {
                    n++;
                }
            }
            max = Math.max(max, (n + KOLOMMEN - 1) / KOLOMMEN);
        }
        return max;
    }

    private int pw() {
        return KOLOMMEN * CEL_W + 2 * RAND;
    }

    private int ph() {
        return KOP + (s.groepen().size() > 1 ? TABS : 0) + rijen() * CEL_H + ONDER + RAND;
    }

    private int px() {
        return (width - pw()) / 2;
    }

    private int py() {
        return Math.max(4, (height - ph()) / 2);
    }

    private int rasterY() {
        return py() + KOP + (s.groepen().size() > 1 ? TABS : 0);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    // =====================================================================================================================
    // input
    // =====================================================================================================================

    @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean dubbel) {
        double mx = e.x(), my = e.y();
        int px = px(), py = py();
        // tabs
        if (s.groepen().size() > 1) {
            int tw = tabBreedte();
            for (int i = 0; i < s.groepen().size(); i++) {
                int tx = px + RAND + i * tw;
                if (mx >= tx && mx < tx + tw - 2 && my >= py + KOP - 2 && my < py + KOP + TABS - 2) {
                    groep = s.groepen().get(i);
                    return klik();
                }
            }
        }
        // the amount buttons
        int by = py + ph() - RAND - ONDER + 8;
        for (int i = 0; i < AANTALLEN.length; i++) {
            int bx = knopX(i);
            if (mx >= bx && mx < bx + 40 && my >= by && my < by + 16) {
                aantalKeuze = i;
                return klik();
            }
        }
        // a cell
        List<GsBergPayloads.Optie> l = zichtbaar();
        for (int i = 0; i < l.size(); i++) {
            int cx = px + RAND + (i % KOLOMMEN) * CEL_W, cy = rasterY() + (i / KOLOMMEN) * CEL_H;
            if (mx >= cx && mx < cx + CEL_W - 2 && my >= cy && my < cy + CEL_H - 2) {
                GsBergPayloads.Optie o = l.get(i);
                if (!o.bestaat()) {
                    return nee();
                }
                ClientPacketDistributor.sendToServer(new GsBergPayloads.Maak(o.recept(), AANTALLEN[aantalKeuze]));
                klik();
                onClose();
                return true;
            }
        }
        return super.mouseClicked(e, dubbel);
    }

    @Override
    public boolean keyPressed(KeyEvent e) {
        int k = e.key();
        if (k >= 49 && k <= 52) {   // 1..4: the amount
            aantalKeuze = k - 49;
            return klik();
        }
        return super.keyPressed(e);
    }

    private boolean klik() {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1f));
        return true;
    }

    private boolean nee() {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.VILLAGER_NO, 1f));
        return true;
    }

    private int tabBreedte() {
        return Math.max(40, (pw() - 2 * RAND) / Math.max(1, s.groepen().size()));
    }

    private int knopX(int i) {
        return px() + pw() - RAND - (AANTALLEN.length - i) * 44;
    }

    // =====================================================================================================================
    // drawing
    // =====================================================================================================================

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
        g.fill(0, 0, width, height, 0x60100808);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
        super.extractRenderState(g, mouseX, mouseY, a);
        Font f = font;
        int px = px(), py = py(), pw = pw(), ph = ph();
        kader(g, px, py, pw, ph);
        g.centeredText(f, s.titel(), px + pw / 2, py + 9, TITEL);
        // tabs
        if (s.groepen().size() > 1) {
            int tw = tabBreedte();
            for (int i = 0; i < s.groepen().size(); i++) {
                String gr = s.groepen().get(i);
                int tx = px + RAND + i * tw, ty = py + KOP - 2;
                boolean aan = gr.equals(groep);
                boolean over = mouseX >= tx && mouseX < tx + tw - 2 && mouseY >= ty && mouseY < ty + TABS - 2;
                g.fill(tx, ty, tx + tw - 2, ty + TABS - 2, aan ? 0xC0F48FB1 : over ? 0x60FFFFFF : 0x50000000);
                rand(g, tx, ty, tw - 2, TABS - 2, aan ? 0xFFFFC8DC : 0x80000000);
                g.centeredText(f, Component.translatable("gui.guhs.guhscape.berg.groep." + gr), tx + (tw - 2) / 2, ty + 4, aan ? 0xFF2A1022 : TEKST);
            }
        }
        // the cells
        List<GsBergPayloads.Optie> l = zichtbaar();
        GsBergPayloads.Optie hover = null;
        for (int i = 0; i < l.size(); i++) {
            GsBergPayloads.Optie o = l.get(i);
            int cx = px + RAND + (i % KOLOMMEN) * CEL_W, cy = rasterY() + (i / KOLOMMEN) * CEL_H;
            boolean over = mouseX >= cx && mouseX < cx + CEL_W - 2 && mouseY >= cy && mouseY < cy + CEL_H - 2;
            if (over) {
                hover = o;
            }
            boolean kan = o.kan() > 0;
            g.fill(cx, cy, cx + CEL_W - 2, cy + CEL_H - 2, over ? 0x40FFFFFF : kan ? 0x38F48FB1 : 0x40000000);
            rand(g, cx, cy, CEL_W - 2, CEL_H - 2, over ? 0xFFFFC8DC : 0x70000000);
            int ix = cx + (CEL_W - 2) / 2 - 8, iy = cy + 4;
            if (!o.icoon().isEmpty()) {
                g.item(o.icoon(), ix, iy);
                if (o.uitAantal() > 1) {
                    g.text(f, String.valueOf(o.uitAantal()), ix + 17 - f.width(String.valueOf(o.uitAantal())), iy + 9, 0xFFFFFF60, true);
                }
            } else {
                g.fill(ix, iy, ix + 16, iy + 16, 0x50000000);
                g.centeredText(f, "?", ix + 8, iy + 4, DOF);
            }
            // the name (shortened to the cell), light when you can make it now
            String naam = o.naam().getString();
            int maxW = CEL_W - 6;
            if (f.width(naam) > maxW) {
                naam = f.plainSubstrByWidth(naam, maxW - f.width("..")) + "..";
            }
            g.centeredText(f, naam, cx + (CEL_W - 2) / 2, cy + 23, !o.bestaat() ? DOF : kan ? TEKST : 0xFFB8A888);
            // level and materials
            String lv = "Lv " + o.level();
            boolean spullen = true;
            int staven = 0;
            for (GsBergPayloads.Eis e : o.eisen()) {
                spullen &= e.ok();
            }
            if (!o.eisen().isEmpty()) {
                staven = o.eisen().get(0).nodig();
            }
            String st = staven + "x";
            int breed = f.width(lv) + 6 + f.width(st);
            int lx = cx + (CEL_W - 2) / 2 - breed / 2;
            g.text(f, lv, lx, cy + 36, o.levelOk() ? GROEN : ROOD, true);
            g.text(f, st, lx + f.width(lv) + 6, cy + 36, spullen ? GROEN : ROOD, true);
            if (!o.bestaat()) {
                g.fill(cx, cy, cx + CEL_W - 2, cy + CEL_H - 2, 0x60000000);
            }
        }
        // the amount buttons
        int by = py + ph - RAND - ONDER + 8;
        g.text(f, Component.translatable("gui.guhs.guhscape.berg.aantal"), px + RAND, by + 4, TEKST, true);
        for (int i = 0; i < AANTALLEN.length; i++) {
            int bx = knopX(i);
            boolean aan = i == aantalKeuze;
            boolean over = mouseX >= bx && mouseX < bx + 40 && mouseY >= by && mouseY < by + 16;
            g.fill(bx, by, bx + 40, by + 16, aan ? 0xD0F48FB1 : over ? 0x60FFFFFF : 0x50000000);
            rand(g, bx, by, 40, 16, aan ? 0xFFFFC8DC : 0x80000000);
            Component t = AANTALLEN[i] == Integer.MAX_VALUE ? Component.translatable("gui.guhs.guhscape.berg.alles") : Component.literal(String.valueOf(AANTALLEN[i]));
            g.centeredText(f, t, bx + 20, by + 4, aan ? 0xFF2A1022 : TEKST);
        }
        // hover: every requirement, red / green
        if (hover != null) {
            List<Component> regels = new ArrayList<>();
            regels.add(hover.naam().copy().withColor(TITEL));
            if (!hover.bestaat()) {
                regels.add(Component.translatable("gui.guhs.guhscape.berg.komt_nog").withColor(DOF));
            }
            regels.add(Component.translatable("gui.guhs.guhscape.berg.vereist", hover.level(), skillNaam()).withColor(hover.levelOk() ? GROEN : ROOD));
            for (GsBergPayloads.Eis e : hover.eisen()) {
                regels.add(Component.literal(e.nodig() + "x ").append(e.naam()).append(Component.literal(" (" + e.heb() + ")"))
                        .withColor(e.ok() ? GROEN : ROOD));
            }
            if (hover.uitAantal() > 1) {
                regels.add(Component.translatable("gui.guhs.guhscape.berg.geeft", hover.uitAantal()).withColor(TEKST));
            }
            g.setComponentTooltipForNextFrame(f, regels, mouseX, mouseY);
        }
    }

    /** The skill of this screen's recipes (the oven's jewellery tab is Ambacht). */
    private Component skillNaam() {
        String skill = switch (s.station()) {
            case "aambeeld" -> "smeden";
            case "oven" -> groep.equals("sieraden") ? "ambacht" : "smeden";
            default -> "ambacht";
        };
        return Component.translatable("guhscape.skill." + skill);
    }

    private static void rand(GuiGraphicsExtractor g, int x, int y, int w, int h, int kleur) {
        g.fill(x, y, x + w, y + 1, kleur);
        g.fill(x, y + h - 1, x + w, y + h, kleur);
        g.fill(x, y, x + 1, y + h, kleur);
        g.fill(x + w - 1, y, x + w, y + h, kleur);
    }

    private static void blit(GuiGraphicsExtractor g, Identifier t, int x, int y, int u, int v, int w, int h, int tw, int th) {
        g.blit(RenderPipelines.GUI_TEXTURED, t, x, y, u, v, w, h, tw, th);
    }

    private static void tegel(GuiGraphicsExtractor g, Identifier t, int x, int y, int w, int h, int tw, int th) {
        for (int yy = 0; yy < h; yy += th) {
            for (int xx = 0; xx < w; xx += tw) {
                blit(g, t, x + xx, y + yy, 0, 0, Math.min(tw, w - xx), Math.min(th, h - yy), tw, th);
            }
        }
    }

    /** The Guhscape frame: wooden planks around, stone corners with a pink gem, a dark wood inside (as GsUiTeken.kader). */
    private static void kader(GuiGraphicsExtractor g, int x, int y, int w, int h) {
        tegel(g, VULLING, x + 5, y + 5, w - 10, h - 10, 32, 32);
        tegel(g, RAND_H, x + 3, y, w - 6, 7, 32, 7);
        tegel(g, RAND_H, x + 3, y + h - 7, w - 6, 7, 32, 7);
        tegel(g, RAND_V, x, y + 3, 7, h - 6, 7, 32);
        tegel(g, RAND_V, x + w - 7, y + 3, 7, h - 6, 7, 32);
        blit(g, HOEK, x - 1, y - 1, 0, 0, 10, 10, 10, 10);
        blit(g, HOEK, x + w - 9, y - 1, 0, 0, 10, 10, 10, 10);
        blit(g, HOEK, x - 1, y + h - 9, 0, 0, 10, 10, 10, 10);
        blit(g, HOEK, x + w - 9, y + h - 9, 0, 0, 10, 10, 10, 10);
        g.fill(x + 7, y + 20, x + w - 7, y + 21, 0x60F48FB1);
    }
}
