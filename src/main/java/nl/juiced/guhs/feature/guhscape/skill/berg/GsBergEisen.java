package nl.juiced.guhs.feature.guhscape.skill.berg;

import javax.annotation.Nullable;

import net.minecraft.world.level.block.state.BlockState;
import nl.juiced.guhs.feature.guhscape.skill.GsSkill;

/**
 * Public requirement data of skills-berg for the tooltip at the mouse ("Vereist: 15 Mijnbouw", agent wereldbeeld). Works on both
 * sides (only block states and static tables). Recipes: {@link GsRecepten#ALLE} (level + skill per recipe); rocks: {@link GsRots};
 * runes: {@link GsRune}.
 */
public final class GsBergEisen {
    /** One requirement: this skill at this level. */
    public record Eis(GsSkill skill, int level) {
    }

    private GsBergEisen() {
    }

    /** The requirement to use this block: a full rock (Mijnbouw), an altar (Runenmaken); stations have none of their own (null). */
    @Nullable
    public static Eis voorBlok(BlockState st) {
        if (st.getBlock() instanceof GsBergBlokken.Rots) {
            return st.getValue(GsBergBlokken.Rots.VOL) ? new Eis(GsSkill.MIJNBOUW, st.getValue(GsBergBlokken.Rots.SOORT).level) : null;
        }
        if (st.getBlock() instanceof GsBergBlokken.Altaar) {
            return new Eis(GsSkill.RUNENMAKEN, st.getValue(GsBergBlokken.Altaar.RUNE).level);
        }
        return null;
    }

    /** The requirement of a recipe (null: no such recipe). */
    @Nullable
    public static Eis voorRecept(String receptId) {
        GsRecept r = GsRecepten.van(receptId);
        return r == null ? null : new Eis(r.skill(), r.level());
    }

    /** The Mijnbouw level to use a pickaxe (null: not a pickaxe). */
    @Nullable
    public static Eis voorHouweel(String itemId) {
        GsRots.Houweel h = GsRots.Houweel.van(itemId);
        return h == null ? null : new Eis(GsSkill.MIJNBOUW, h.level);
    }
}
