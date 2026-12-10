package nl.juiced.guhs.feature.guhscape.poppetje.client;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import org.joml.Quaternionf;
import org.joml.Vector3f;

import com.mojang.blaze3d.platform.Window;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.entity.GuhEntity;
import nl.juiced.guhs.feature.guhscape.poppetje.GsPoppetjePayloads;
import nl.juiced.guhs.feature.guhscape.poppetje.GsUiterlijk;

/**
 * "Maak je guh!" (mockup guhscape/ui/m04_poppetje.png, variant A: dark wood, grey stone, pink details): a big turning preview,
 * fur colour, ears and starter outfit (each with arrows and clickable tiles that show the choice on a little guh), "Willekeurig"
 * and "Klaar!". Laid out on the STIJL.md grid in UI pixels and drawn at a whole scale {@code k} (real pixels per UI pixel), so the
 * pixel art stays crisp at every GUI scale. Esc leaves without saving (the first time: without logging in).
 */
public class GsPoppetjeScherm extends Screen {
    // the layout (UI pixels), as in the mockup
    private static final int PW = 660, PH = 448;
    private static final int VX = 22, VY = 56, VW = 236, VH = 318;
    private static final int OX = 278, OW = PW - 278 - 22;
    private static final int ZICHTBAAR_VACHT = 8, ZICHTBAAR_TEGEL = 4;

    // colours (STIJL.md, variant A)
    private static final int TITEL = 0xFFFFD35A, TEKST = 0xFFF2E4C4, DOF = 0xFF9C8C7C, ROZE = 0xFFFF6FB5, ROZE_L = 0xFFFFC6E2,
            ROZE_D = 0xFF2A1022, OUTLINE = 0xFF1A1210, STEEN = 0xFF7C7975, STEEN_D = 0xFF5F5C59, STEEN_L = 0xFFA8A39B;

    private static final Identifier KADER = tex("kader"), KNOP = tex("knop"), KNOP_ROZE = tex("knop_roze"), VAKJE = tex("vakje"),
            OORTJE = tex("oortje"), DOBBELSTEEN = tex("dobbelsteen");

    private final boolean inloggen;
    private GsUiterlijk keuze;
    private final RandomSource random = RandomSource.create();

    @Nullable
    private GuhEntity groot;
    private final List<GuhEntity> orenGuhs = new ArrayList<>(), outfitGuhs = new ArrayList<>();
    private int vachtBegin, outfitBegin;
    private float draai = -25, draaiDoel = -25, draaiOud = -25;
    private boolean slepen;
    private double sleepX;
    private int tik;

    /** @param inloggen log into Guhscape after "Klaar!" (the first login) */
    public GsPoppetjeScherm(boolean inloggen) {
        super(Component.translatable("gui.guhs.guhscape.poppetje.titel"));
        this.inloggen = inloggen;
        Minecraft mc = Minecraft.getInstance();
        this.keuze = mc.player == null ? GsUiterlijk.STANDAARD : GsPoppetjeClient.van(mc.player.getUUID()).geldig();
    }

    private static Identifier tex(String naam) {
        return Guhs.id("textures/gui/guhscape/poppetje/" + naam + ".png");
    }

    @Override
    protected void init() {
        if (groot == null && minecraft != null && minecraft.level != null) {
            groot = GsPoppetjeClient.maak(minecraft.level, keuze);
            for (int i = 0; i < GsUiterlijk.OREN.size(); i++) {
                orenGuhs.add(GsPoppetjeClient.maak(minecraft.level, keuze.metOren(i)));
            }
            for (int i = 0; i < GsUiterlijk.OUTFITS.size(); i++) {
                outfitGuhs.add(GsPoppetjeClient.maak(minecraft.level, keuze.metOutfit(i)));
            }
        }
        zichtbaar();
    }

    /** Everything follows the choice (the previews, the scroll of the rows). */
    private void kies(GsUiterlijk u) {
        keuze = u.geldig();
        if (groot != null) {
            GsPoppetjeClient.kleed(groot, keuze);
        }
        for (int i = 0; i < orenGuhs.size(); i++) {
            if (orenGuhs.get(i) != null) {
                GsPoppetjeClient.kleed(orenGuhs.get(i), keuze.metOren(i));
            }
        }
        for (int i = 0; i < outfitGuhs.size(); i++) {
            if (outfitGuhs.get(i) != null) {
                GsPoppetjeClient.kleed(outfitGuhs.get(i), keuze.metOutfit(i));
            }
        }
        zichtbaar();
    }

    private void zichtbaar() {
        vachtBegin = venster(keuze.vacht(), vachtBegin, GsUiterlijk.VACHTEN.size(), ZICHTBAAR_VACHT);
        outfitBegin = venster(keuze.outfit(), outfitBegin, GsUiterlijk.OUTFITS.size(), ZICHTBAAR_TEGEL);
    }

    private static int venster(int gekozen, int begin, int aantal, int zichtbaar) {
        if (aantal <= zichtbaar) {
            return 0;
        }
        if (gekozen < begin) {
            begin = gekozen;
        } else if (gekozen >= begin + zichtbaar) {
            begin = gekozen - zichtbaar + 1;
        }
        return Math.max(0, Math.min(begin, aantal - zichtbaar));
    }

    @Override
    public void tick() {
        tik++;
        draaiOud = draai;
        draai += (draaiDoel - draai) * 0.35f;
        for (GuhEntity g : alle()) {
            g.tickCount = tik;
        }
    }

    private List<GuhEntity> alle() {
        List<GuhEntity> l = new ArrayList<>();
        if (groot != null) {
            l.add(groot);
        }
        for (GuhEntity g : orenGuhs) {
            if (g != null) {
                l.add(g);
            }
        }
        for (GuhEntity g : outfitGuhs) {
            if (g != null) {
                l.add(g);
            }
        }
        return l;
    }

    // =====================================================================================================================
    // scale and places
    // =====================================================================================================================

    /** Real pixels per UI pixel: as big as fits (whole steps), never below 1. */
    private static int k() {
        Window w = Minecraft.getInstance().getWindow();
        return Math.max(1, Math.min(w.getWidth() / (PW + 20), w.getHeight() / (PH + 30)));
    }

    private static int gs() {
        return Math.max(1, Minecraft.getInstance().getWindow().getGuiScale());
    }

    private static int lw() {
        return Minecraft.getInstance().getWindow().getWidth() / k();
    }

    private static int lh() {
        return Minecraft.getInstance().getWindow().getHeight() / k();
    }

    private static int px() {
        return (lw() - PW) / 2;
    }

    private static int py() {
        return Math.max(14, (lh() - PH) / 2 + 6);
    }

    /** GUI coordinates -> UI pixels. */
    private static double ui(double gui) {
        return gui * gs() / k();
    }

    /** UI pixels -> GUI coordinates. */
    private static int gui(double ui) {
        return (int) Math.round(ui * k() / gs());
    }

    private static boolean binnen(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && my >= y && mx < x + w && my < y + h;
    }

    // the clickable parts (UI pixels)
    private int vachtY() {
        return py() + 58 + 14;
    }

    private int orenY() {
        return py() + 58 + 46 + 14;
    }

    private int outfitY() {
        return py() + 58 + 46 + 78 + 14;
    }

    private int knopY() {
        return py() + PH - 52;
    }

    private int willekeurigW() {
        return font.width(Component.translatable("gui.guhs.guhscape.poppetje.willekeurig")) + 36;
    }

    // =====================================================================================================================
    // input
    // =====================================================================================================================

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() != 0) {
            return super.mouseClicked(event, doubleClick);
        }
        double mx = ui(event.x()), my = ui(event.y());
        int px = px(), py = py(), ox = px + OX;
        // turning
        int vx = px + VX, vy = py + VY;
        if (binnen(mx, my, vx + 40, vy + VH + 8, 18, 24)) {
            draaiDoel -= 45;
            return klik();
        }
        if (binnen(mx, my, vx + VW - 58, vy + VH + 8, 18, 24)) {
            draaiDoel += 45;
            return klik();
        }
        if (binnen(mx, my, vx, vy, VW, VH)) {
            slepen = true;
            sleepX = mx;
            return true;
        }
        // fur
        int y = vachtY();
        if (binnen(mx, my, ox, y, 18, 30)) {
            kies(keuze.metVacht(keuze.vacht() - 1));
            return klik();
        }
        if (binnen(mx, my, ox + OW - 18, y, 18, 30)) {
            kies(keuze.metVacht(keuze.vacht() + 1));
            return klik();
        }
        int swW = (OW - 48) / ZICHTBAAR_VACHT;
        for (int i = 0; i < Math.min(ZICHTBAAR_VACHT, GsUiterlijk.VACHTEN.size()); i++) {
            if (binnen(mx, my, ox + 24 + i * swW, y, swW, 30)) {
                kies(keuze.metVacht(vachtBegin + i));
                return klik();
            }
        }
        // ears
        y = orenY();
        int cw = (OW - 48) / ZICHTBAAR_TEGEL;
        if (binnen(mx, my, ox, y + 14, 18, 34)) {
            kies(keuze.metOren(keuze.oren() - 1));
            return klik();
        }
        if (binnen(mx, my, ox + OW - 18, y + 14, 18, 34)) {
            kies(keuze.metOren(keuze.oren() + 1));
            return klik();
        }
        for (int i = 0; i < GsUiterlijk.OREN.size(); i++) {
            if (binnen(mx, my, ox + 24 + i * cw, y, cw, 62)) {
                kies(keuze.metOren(i));
                return klik();
            }
        }
        // outfit
        y = outfitY();
        if (binnen(mx, my, ox, y + 20, 18, 34)) {
            kies(keuze.metOutfit(keuze.outfit() - 1));
            return klik();
        }
        if (binnen(mx, my, ox + OW - 18, y + 20, 18, 34)) {
            kies(keuze.metOutfit(keuze.outfit() + 1));
            return klik();
        }
        for (int i = 0; i < Math.min(ZICHTBAAR_TEGEL, GsUiterlijk.OUTFITS.size()); i++) {
            if (binnen(mx, my, ox + 24 + i * cw, y, cw, 76)) {
                kies(keuze.metOutfit(outfitBegin + i));
                return klik();
            }
        }
        // buttons
        int by = knopY();
        if (binnen(mx, my, ox, by, willekeurigW(), 30)) {
            kies(GsUiterlijk.willekeurig(random));
            draaiDoel += 360;
            return klik();
        }
        if (binnen(mx, my, ox + OW - 150, by - 2, 150, 34)) {
            klaar();
            return klik();
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (slepen) {
            double mx = ui(event.x());
            draaiDoel += (float) (mx - sleepX) * 1.6f;
            draai = draaiDoel;
            draaiOud = draai;
            sleepX = mx;
            return true;
        }
        return super.mouseDragged(event, dx, dy);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        slepen = false;
        return super.mouseReleased(event);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        int key = event.key();
        if (key == 262) {   // right arrow: turn
            draaiDoel += 45;
            return true;
        }
        if (key == 263) {   // left arrow
            draaiDoel -= 45;
            return true;
        }
        if (key == 257 || key == 335) {   // enter: Klaar!
            klaar();
            return true;
        }
        return super.keyPressed(event);
    }

    private boolean klik() {
        if (minecraft != null) {
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1f));
        }
        return true;
    }

    /** Save (and, the first time, log in). */
    private void klaar() {
        ClientPacketDistributor.sendToServer(new GsPoppetjePayloads.Kies(keuze, inloggen));
        onClose();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    // =====================================================================================================================
    // drawing
    // =====================================================================================================================

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
        super.extractBackground(g, mouseX, mouseY, a);
        g.fill(0, 0, width, height, 0x700C0614);   // (a purple night over the world)
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
        super.extractRenderState(g, mouseX, mouseY, a);
        double mx = ui(mouseX), my = ui(mouseY);
        int k = k(), gs = gs();
        int px = px(), py = py(), ox = px + OX;
        g.pose().pushMatrix();
        g.pose().scale(k / (float) gs, k / (float) gs);

        // the frame with its ears
        blit(g, OORTJE, px + 24, py - 11, 20, 15);
        blit(g, OORTJE, px + PW - 44, py - 11, 20, 15);
        negen(g, KADER, 48, 12, px, py, PW, PH);
        Component titel = Component.translatable("gui.guhs.guhscape.poppetje.titel");
        g.pose().pushMatrix();
        g.pose().translate(px + PW / 2f - font.width(titel), py + 16);
        g.pose().scale(2f, 2f);
        g.text(font, titel, 0, 0, TITEL, true);
        g.pose().popMatrix();
        midden(g, Component.translatable("gui.guhs.guhscape.poppetje.onder"), px + PW / 2, py + 38, DOF);

        // the preview
        int vx = px + VX, vy = py + VY;
        negen(g, VAKJE, 12, 3, vx, vy, VW, VH);
        int pcx = vx + VW / 2, pcy = vy + VH - 50;
        for (int i = 0; i < 8; i++) {
            int r = 104 - i * 12;
            ovaal(g, pcx, vy + VH / 2 - 10, r, r, (8 + i * 3) << 24 | 0xFFB6D8);
        }
        ovaal(g, pcx, pcy + 1, 80, 15, OUTLINE);
        ovaal(g, pcx, pcy - 1, 79, 13, STEEN_D);
        ovaal(g, pcx, pcy - 3, 76, 10, STEEN);
        ovaal(g, pcx, pcy - 4, 60, 7, STEEN_L);
        pijl(g, vx + 40, vy + VH + 8, 18, 24, true, binnen(mx, my, vx + 40, vy + VH + 8, 18, 24));
        pijl(g, vx + VW - 58, vy + VH + 8, 18, 24, false, binnen(mx, my, vx + VW - 58, vy + VH + 8, 18, 24));
        midden(g, Component.translatable("gui.guhs.guhscape.poppetje.draaien"), pcx, vy + VH + 16, DOF);

        // fur
        int y = py + 58;
        label(g, ox, y, "vachtkleur", Component.translatable("gui.guhs.guhscape.poppetje.vacht." + keuze.vachtSoort().id()));
        y = vachtY();
        pijl(g, ox, y, 18, 30, true, binnen(mx, my, ox, y, 18, 30));
        pijl(g, ox + OW - 18, y, 18, 30, false, binnen(mx, my, ox + OW - 18, y, 18, 30));
        int swW = (OW - 48) / ZICHTBAAR_VACHT;
        for (int i = 0; i < Math.min(ZICHTBAAR_VACHT, GsUiterlijk.VACHTEN.size()); i++) {
            int idx = vachtBegin + i;
            int c = GsUiterlijk.VACHTEN.get(idx).kleur();
            int x = ox + 24 + i * swW;
            negen(g, VAKJE, 12, 3, x + 1, y, swW - 2, 30);
            g.fill(x + 5, y + 4, x + swW - 5, y + 26, 0xFF000000 | c);
            g.fill(x + 5, y + 4, x + swW - 5, y + 5, 0xFF000000 | tint(c, 1.12f));
            g.fill(x + 5, y + 25, x + swW - 5, y + 26, 0xFF000000 | tint(c, 0.75f));
            if (idx == keuze.vacht()) {
                rand(g, x, y - 1, swW, 32, 2, ROZE);
                g.fill(x + swW / 2 - 2, y - 4, x + swW / 2 + 2, y, ROZE);
                g.fill(x + swW / 2 - 1, y - 3, x + swW / 2 + 1, y - 2, ROZE_L);
            } else if (binnen(mx, my, x, y, swW, 30)) {
                rand(g, x, y - 1, swW, 32, 1, 0x80FFC6E2);
            }
        }

        // ears
        y = py + 58 + 46;
        label(g, ox, y, "oortjes", Component.translatable("gui.guhs.guhscape.poppetje.oren." + keuze.orenId()));
        y = orenY();
        int cw = (OW - 48) / ZICHTBAAR_TEGEL;
        pijl(g, ox, y + 14, 18, 34, true, binnen(mx, my, ox, y + 14, 18, 34));
        pijl(g, ox + OW - 18, y + 14, 18, 34, false, binnen(mx, my, ox + OW - 18, y + 14, 18, 34));
        for (int i = 0; i < GsUiterlijk.OREN.size(); i++) {
            int x = ox + 24 + i * cw;
            tegel(g, x, y, cw, 62, i == keuze.oren(), binnen(mx, my, x, y, cw, 62),
                    Component.translatable("gui.guhs.guhscape.poppetje.oren." + GsUiterlijk.OREN.get(i)), 50);
        }

        // outfit
        y = py + 58 + 46 + 78;
        label(g, ox, y, "outfit", Component.translatable("gui.guhs.guhscape.poppetje.outfit." + keuze.outfitSoort().id()));
        y = outfitY();
        pijl(g, ox, y + 20, 18, 34, true, binnen(mx, my, ox, y + 20, 18, 34));
        pijl(g, ox + OW - 18, y + 20, 18, 34, false, binnen(mx, my, ox + OW - 18, y + 20, 18, 34));
        for (int i = 0; i < Math.min(ZICHTBAAR_TEGEL, GsUiterlijk.OUTFITS.size()); i++) {
            int idx = outfitBegin + i;
            int x = ox + 24 + i * cw;
            tegel(g, x, y, cw, 76, idx == keuze.outfit(), binnen(mx, my, x, y, cw, 76),
                    Component.translatable("gui.guhs.guhscape.poppetje.outfit." + GsUiterlijk.OUTFITS.get(idx).id()), 64);
        }

        // the tip and the buttons
        y = py + 58 + 46 + 78 + 92;
        g.text(font, Component.translatable("gui.guhs.guhscape.poppetje.tip1"), ox, y, DOF, true);
        g.text(font, Component.translatable("gui.guhs.guhscape.poppetje.tip2"), ox, y + 11, DOF, true);
        int by = knopY();
        int bw1 = willekeurigW();
        negen(g, KNOP, 16, 4, ox, by, bw1, 30);
        if (binnen(mx, my, ox, by, bw1, 30)) {
            g.fill(ox + 3, by + 3, ox + bw1 - 3, by + 27, 0x30FFC6E2);
        }
        blit(g, DOBBELSTEEN, ox + 8, by + 8, 14, 14, 7, 7);
        g.text(font, Component.translatable("gui.guhs.guhscape.poppetje.willekeurig"), ox + 26, by + 11, TEKST, true);
        int bx = ox + OW - 150;
        negen(g, KNOP_ROZE, 16, 4, bx, by - 2, 150, 34);
        g.fill(bx + 4, by + 1, bx + 146, by + 2, 0xFFFFD0E6);
        if (binnen(mx, my, bx, by - 2, 150, 34)) {
            g.fill(bx + 3, by + 2, bx + 147, by + 29, 0x30FFFFFF);
        }
        Component klaar = Component.translatable("gui.guhs.guhscape.poppetje.klaar");
        g.pose().pushMatrix();
        g.pose().translate(bx + 75f - font.width(klaar), by + 8);
        g.pose().scale(2f, 2f);
        g.text(font, klaar, 0, 0, 0xFFFFFFFF, true);
        g.pose().popMatrix();
        g.pose().popMatrix();

        // the guhs (picture-in-picture: GUI coordinates, outside the pose)
        float d = draaiOud + (draai - draaiOud) * a;
        int maat = 104;
        if (groot != null) {
            guh(g, groot, pcx, pcy, maat, VW / 2 - 6, 190, d, a);
        }
        y = orenY();
        for (int i = 0; i < orenGuhs.size(); i++) {
            if (orenGuhs.get(i) != null) {
                guh(g, orenGuhs.get(i), ox + 24 + i * cw + cw / 2, y + 47, 34, cw / 2 - 4, 60, -28, a);
            }
        }
        y = outfitY();
        for (int i = 0; i < Math.min(ZICHTBAAR_TEGEL, outfitGuhs.size()); i++) {
            GuhEntity e = outfitGuhs.get(outfitBegin + i);
            if (e != null) {
                guh(g, e, ox + 24 + i * cw + cw / 2, y + 58, 44, cw / 2 - 4, 70, -28, a);
            }
        }
    }

    /**
     * A guh in the GUI with its feet at (fx, fy) (UI pixels), {@code maat} UI pixels per block, inside a box of half-width
     * {@code hw} and height {@code h} above the feet; turned {@code draai} degrees (0 = looking at you).
     */
    private void guh(GuiGraphicsExtractor g, GuhEntity e, int fx, int fy, int maat, int hw, int h, float draai, float a) {
        var renderer = Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(e);
        EntityRenderState state = renderer.createRenderState(e, a);
        state.shadowPieces.clear();
        state.outlineColor = 0;
        state.nameTag = null;
        state.distanceToCameraSq = 0;   // (the guh renderer skips clothes beyond 64 blocks; a loose GUI guh stands at 0,0,0)
        if (state instanceof LivingEntityRenderState l) {
            l.bodyRot = 180f + draai;
            l.yRot = 0;
            l.xRot = 0;
            l.boundingBoxWidth /= l.scale;
            l.boundingBoxHeight /= l.scale;
            l.scale = 1f;
        }
        // the box is centred on the guh's middle (bounding box), so put that middle half a guh above the feet
        float midden = fy - state.boundingBoxHeight / 2f * maat;
        int halfH = (int) Math.ceil(Math.max(midden - (fy - h), fy + 6 - midden));
        Quaternionf kantel = new Quaternionf().rotateX((float) Math.toRadians(-14));
        Quaternionf rot = new Quaternionf().rotateZ((float) Math.PI).mul(kantel);
        Vector3f naar = new Vector3f(0, state.boundingBoxHeight / 2f, 0);
        int x0 = gui(fx - hw), x1 = gui(fx + hw);
        int y0 = gui(midden - halfH), y1 = gui(midden + halfH);
        g.entity(state, maat * k() / (float) gs(), naar, rot, kantel, x0, y0, x1, y1);
    }

    private void label(GuiGraphicsExtractor g, int x, int y, String wat, Component waarde) {
        g.text(font, Component.translatable("gui.guhs.guhscape.poppetje." + wat), x, y, TITEL, true);
        g.text(font, waarde, x + OW - font.width(waarde), y, TEKST, true);
    }

    private void midden(GuiGraphicsExtractor g, Component c, int cx, int y, int kleur) {
        g.text(font, c, cx - font.width(c) / 2, y, kleur, true);
    }

    /** A choice tile (sunk in, pink frame when chosen), its name at {@code tekstY}. */
    private void tegel(GuiGraphicsExtractor g, int x, int y, int w, int h, boolean gekozen, boolean muis, Component naam, int tekstY) {
        negen(g, VAKJE, 12, 3, x + 2, y, w - 4, h);
        if (gekozen) {
            rand(g, x + 1, y - 1, w - 2, h + 2, 2, ROZE);
        } else if (muis) {
            rand(g, x + 1, y - 1, w - 2, h + 2, 1, 0x80FFC6E2);
        }
        String s = naam.getString();
        if (font.width(s) > w - 8) {
            while (s.length() > 1 && font.width(s + ".") > w - 8) {
                s = s.substring(0, s.length() - 1);
            }
            s += ".";
        }
        g.text(font, s, x + (w - font.width(s)) / 2, y + tekstY, gekozen ? TEKST : DOF, true);
    }

    /** An arrow button (wooden, a pink triangle). */
    private void pijl(GuiGraphicsExtractor g, int x, int y, int w, int h, boolean links, boolean muis) {
        negen(g, KNOP, 16, 4, x, y, w, h);
        if (muis) {
            g.fill(x + 3, y + 3, x + w - 3, y + h - 3, 0x30FFC6E2);
        }
        int cx = x + w / 2, cy = y + h / 2;
        for (int r = -6; r <= 6; r++) {
            int len = 7 - Math.abs(r) * 7 / 6;   // (a triangle 7 wide, 13 high)
            if (len <= 0) {
                continue;
            }
            int x0 = links ? cx - 4 + (7 - len) : cx - 3, x1 = x0 + len;
            g.fill(x0 + 1, cy + r + 1, x1 + 1, cy + r + 2, ROZE_D);
            g.fill(x0, cy + r, x1, cy + r + 1, r < 0 ? ROZE_L : ROZE);
        }
    }

    private static void rand(GuiGraphicsExtractor g, int x, int y, int w, int h, int dik, int kleur) {
        g.fill(x, y, x + w, y + dik, kleur);
        g.fill(x, y + h - dik, x + w, y + h, kleur);
        g.fill(x, y + dik, x + dik, y + h - dik, kleur);
        g.fill(x + w - dik, y + dik, x + w, y + h - dik, kleur);
    }

    /** A filled ellipse, row by row. */
    private static void ovaal(GuiGraphicsExtractor g, int cx, int cy, int rx, int ry, int kleur) {
        for (int dy = -ry; dy <= ry; dy++) {
            int half = (int) Math.round(rx * Math.sqrt(1 - (dy / (double) Math.max(1, ry)) * (dy / (double) Math.max(1, ry))));
            g.fill(cx - half, cy + dy, cx + half, cy + dy + 1, kleur);
        }
    }

    private static int tint(int rgb, float f) {
        int r = Math.min(255, (int) (((rgb >> 16) & 0xFF) * f)), gg = Math.min(255, (int) (((rgb >> 8) & 0xFF) * f)),
                b = Math.min(255, (int) ((rgb & 0xFF) * f));
        return r << 16 | gg << 8 | b;
    }

    private static void blit(GuiGraphicsExtractor g, Identifier t, int x, int y, int w, int h) {
        g.blit(RenderPipelines.GUI_TEXTURED, t, x, y, 0f, 0f, w, h, w, h);
    }

    /** A texture of tw x th drawn w x h (nearest neighbour). */
    private static void blit(GuiGraphicsExtractor g, Identifier t, int x, int y, int w, int h, int tw, int th) {
        g.blit(RenderPipelines.GUI_TEXTURED, t, x, y, 0f, 0f, w, h, tw, th, tw, th);
    }

    /** 9-slice (STIJL 4): corners fixed, edges and middle TILED (never stretched, the wood grain would smear). */
    private static void negen(GuiGraphicsExtractor g, Identifier t, int ts, int r, int x, int y, int w, int h) {
        int m = ts - 2 * r;
        // middle
        for (int yy = y + r; yy < y + h - r; yy += m) {
            int hh = Math.min(m, y + h - r - yy);
            for (int xx = x + r; xx < x + w - r; xx += m) {
                int ww = Math.min(m, x + w - r - xx);
                g.blit(RenderPipelines.GUI_TEXTURED, t, xx, yy, r, r, ww, hh, ts, ts);
            }
        }
        // edges
        for (int xx = x + r; xx < x + w - r; xx += m) {
            int ww = Math.min(m, x + w - r - xx);
            g.blit(RenderPipelines.GUI_TEXTURED, t, xx, y, r, 0, ww, r, ts, ts);
            g.blit(RenderPipelines.GUI_TEXTURED, t, xx, y + h - r, r, ts - r, ww, r, ts, ts);
        }
        for (int yy = y + r; yy < y + h - r; yy += m) {
            int hh = Math.min(m, y + h - r - yy);
            g.blit(RenderPipelines.GUI_TEXTURED, t, x, yy, 0, r, r, hh, ts, ts);
            g.blit(RenderPipelines.GUI_TEXTURED, t, x + w - r, yy, ts - r, r, r, hh, ts, ts);
        }
        // corners
        g.blit(RenderPipelines.GUI_TEXTURED, t, x, y, 0, 0, r, r, ts, ts);
        g.blit(RenderPipelines.GUI_TEXTURED, t, x + w - r, y, ts - r, 0, r, r, ts, ts);
        g.blit(RenderPipelines.GUI_TEXTURED, t, x, y + h - r, 0, ts - r, r, r, ts, ts);
        g.blit(RenderPipelines.GUI_TEXTURED, t, x + w - r, y + h - r, ts - r, ts - r, r, r, ts, ts);
    }
}
