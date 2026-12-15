package nl.juiced.guhs.feature.guhscape.client.ui;

import java.util.List;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import nl.juiced.guhs.feature.guhscape.skill.GsSkill;
import nl.juiced.guhs.feature.guhscape.skill.GsSkills;

/**
 * Guhscape golf 3 (wereldbeeld): read-only access to a few things of the interface for the zone name under the minimap, the
 * region title and the tooltip (they draw in the same logical pixels and colours). A new file, nothing of the ui changed.
 */
public final class GsWereldbeeldUi {
    public static final int TEKST = GsUiTeken.TEKST, TEKST_DOF = GsUiTeken.TEKST_DOF, ROZE = GsUiTeken.ROZE, ROZE_L = GsUiTeken.ROZE_L,
            ROZE_D = GsUiTeken.ROZE_D, GEEL = GsUiTeken.GEEL, GROEN = GsUiTeken.GROEN, ROOD = GsUiTeken.ROOD;

    private GsWereldbeeldUi() {
    }

    /** Is the interface showing (in Guhscape or its dev test mode)? */
    public static boolean actief() {
        return GsUiStaat.actief();
    }

    /** The pose scale from GUI coordinates to the interface's logical pixels, and the logical screen size. */
    public static float schaal() {
        return GsUiTeken.schaal();
    }

    public static int lw() {
        return GsUiTeken.lw();
    }

    public static int lh() {
        return GsUiTeken.lh();
    }

    /** The minimap's box (logical pixels): left, top, width = height. */
    public static int minimapX() {
        return GsMinimap.x();
    }

    public static int minimapY() {
        return GsMinimap.y();
    }

    public static int minimapW() {
        return GsMinimap.W;
    }

    /** Your level in a skill as the interface knows it (1 before the first sync). */
    public static int level(GsSkill s) {
        return GsUiStaat.level(s);
    }

    /** Your combat level (MECHANIEK 5.8). */
    public static int gevechtsLevel() {
        return GsSkills.gevechtsLevel(GsUiStaat.XP);
    }

    /** The interface's own tooltip box (logical pixels). */
    public static void tooltip(GuiGraphicsExtractor g, List<Component> regels, int mx, int my) {
        GsUiTeken.tooltip(g, regels, mx, my);
    }

    public static void rand(GuiGraphicsExtractor g, int x, int y, int w, int h, int kleur) {
        GsUiTeken.rand(g, x, y, w, h, kleur);
    }
}
