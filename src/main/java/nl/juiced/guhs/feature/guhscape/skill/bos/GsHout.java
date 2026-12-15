package nl.juiced.guhs.feature.guhscape.skill.bos;

import javax.annotation.Nullable;

import net.minecraft.world.item.Item;
import nl.juiced.guhs.feature.guhscape.wereld.GsBoom;

/**
 * The kinds of log skills-bos works with (Vuurmaken, Pijlmaken), tied to kern's tree kinds ({@link GsBoom.Soort}: their log item).
 * A later {@code guhs:gs_blok_<hout>} item (SKILLS.md bijlage A) counts too, when someone registers it.
 */
public enum GsHout {
    GEWOON("gewoon", GsBoom.Soort.BOOM),
    EIKEN("eiken", GsBoom.Soort.EIK),
    WILGEN("wilgen", GsBoom.Soort.WILG);

    public final String id;
    public final GsBoom.Soort boom;

    GsHout(String id, GsBoom.Soort boom) {
        this.id = id;
        this.boom = boom;
    }

    /** Is this item a log of this kind? */
    public boolean is(Item i) {
        if (i == boom.hout) {
            return true;
        }
        Item eigen = GsBosItems.item("guhs:gs_blok_" + id);
        return eigen != null && i == eigen;
    }

    /** The kind of log this item is, or null. */
    @Nullable
    public static GsHout van(Item i) {
        for (GsHout h : values()) {
            if (h.is(i)) {
                return h;
            }
        }
        return null;
    }
}
