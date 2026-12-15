package nl.juiced.guhs.feature.guhscape.client.ui;

import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import nl.juiced.guhs.feature.guhscape.skill.GsSkill;

/**
 * Guhscape ui (client): a read-only door into the interface's package-private drawing bits, for slices that draw their own
 * panels inside the ui layer (golf 3: the quests' tab, tracker and conversation box, {@code quest.client}). Nothing here changes the
 * interface; it only forwards to {@link GsUiTeken}, {@link GsUiStaat}, {@link GsMinimap} and {@link GsChatPaneel}.
 */
public final class GsUiBrug {
    public static final int TEKST = GsUiTeken.TEKST, TEKST_DOF = GsUiTeken.TEKST_DOF, ROZE = GsUiTeken.ROZE, ROZE_L = GsUiTeken.ROZE_L,
            ROZE_D = GsUiTeken.ROZE_D, GEEL = GsUiTeken.GEEL, GROEN = GsUiTeken.GROEN, ROOD = GsUiTeken.ROOD, ZWART = GsUiTeken.ZWART,
            BRUIN_D = GsUiTeken.BRUIN_D, GRIJS = GsUiTeken.GRIJS;
    public static final Identifier VULLING = GsUiTeken.VULLING, PERKAMENT = GsUiTeken.PERKAMENT;

    private GsUiBrug() {
    }

    // ---- scale and mouse (logical pixels) -------------------------------------------------------------------------------------

    public static boolean actief() {
        return GsUiStaat.actief();
    }

    /** gui -> logical pose scale (the ui layer draws in a pose scaled by this). */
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

    // ---- drawing --------------------------------------------------------------------------------------------------------------

    public static Font font() {
        return GsUiTeken.font();
    }

    public static Identifier tex(String naam) {
        return GsUiTeken.tex(naam);
    }

    public static void kader(GuiGraphicsExtractor g, int x, int y, int w, int h, Identifier vul) {
        GsUiTeken.kader(g, x, y, w, h, vul);
    }

    public static void tegel(GuiGraphicsExtractor g, Identifier t, int x, int y, int w, int h, int tw, int th) {
        GsUiTeken.tegel(g, t, x, y, w, h, tw, th);
    }

    public static void blit(GuiGraphicsExtractor g, Identifier t, int x, int y, int w, int h) {
        GsUiTeken.blit(g, t, x, y, w, h);
    }

    public static void inzet(GuiGraphicsExtractor g, int x, int y, int w, int h, boolean licht) {
        GsUiTeken.inzet(g, x, y, w, h, licht);
    }

    public static void rand(GuiGraphicsExtractor g, int x, int y, int w, int h, int kleur) {
        GsUiTeken.rand(g, x, y, w, h, kleur);
    }

    public static void tekst(GuiGraphicsExtractor g, Component c, int x, int y, int kleur) {
        GsUiTeken.tekst(g, c, x, y, kleur);
    }

    public static void midden(GuiGraphicsExtractor g, String s, int cx, int y, int kleur) {
        GsUiTeken.midden(g, s, cx, y, kleur);
    }

    public static void tooltip(GuiGraphicsExtractor g, List<Component> regels, int mx, int my) {
        GsUiTeken.tooltip(g, regels, mx, my);
    }

    public static boolean binnen(double mx, double my, int x, int y, int w, int h) {
        return GsUiTeken.binnen(mx, my, x, y, w, h);
    }

    public static void klikGeluid() {
        GsUiClient.klikGeluid();
    }

    // ---- what the interface knows ---------------------------------------------------------------------------------------------

    public static int level(GsSkill s) {
        return GsUiStaat.level(s);
    }

    /** One of the 28 slots as the client last heard it. */
    public static ItemStack vak(int i) {
        return i >= 0 && i < GsUiStaat.VAKKEN.size() ? GsUiStaat.VAKKEN.get(i) : ItemStack.EMPTY;
    }

    /** The open side-panel tab (0..7; 3 = quests) and switching to it. */
    public static int tab() {
        return GsUiStaat.tab;
    }

    public static void zetTab(int t) {
        GsUiStaat.tab = t;
        GsUiStaat.gekozenVak = -1;
        GsZijpaneelHaak.sluit();
    }

    // ---- where the panels are (logical) ---------------------------------------------------------------------------------------

    /** The side panel's content area: x, y, w, h. */
    public static int[] zijInhoud() {
        return new int[] {GsZijpaneel.x() + 7, GsZijpaneel.y() + 30, 126, 185};
    }

    /** The chat panel: x, y, w, h. */
    public static int[] chat() {
        return new int[] {GsChatPaneel.x(), GsChatPaneel.y(), GsChatPaneel.CW, GsChatPaneel.CH};
    }

    /** The minimap: centre x, y, the radius in logical pixels, pixels per block, and its turn (radians; 0 = north up). */
    public static float[] minimap() {
        float draai = GsUiStaat.minimapDraait ? (float) Math.toRadians(180.0 - Minecraft.getInstance().gameRenderer.getMainCamera().yRot()) : 0f;
        return new float[] {GsMinimap.x() + GsMinimap.MID, GsMinimap.y() + GsMinimap.MID, (GsMinimap.R_BLOKKEN - 1) * 2f, 2f, draai};
    }
}
