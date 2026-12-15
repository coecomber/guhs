package nl.juiced.guhs.feature.guhscape.mob;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import nl.juiced.guhs.feature.guhscape.gevecht.GsFormules;
import nl.juiced.guhs.feature.guhscape.gevecht.GsGevechtTick;
import nl.juiced.guhs.feature.guhscape.kern.GsPayloads;
import nl.juiced.guhs.feature.guhscape.kern.GsSpelerData;
import nl.juiced.guhs.feature.guhscape.skill.GsSkill;
import nl.juiced.guhs.feature.guhscape.skill.GsSkills;

/**
 * The player's Levenspunten (kept in kern's {@link GsSpelerData#hp}) and the hitsplat helper, for kern's callers. The real combat
 * lives in the {@code gevecht} package (formulas, gear, prayers, hits); the monsters in {@link GsMonsters}.
 */
public final class GsGevecht {
    /** Unarmed attack speed (game ticks). */
    public static final int SPELER_AANVAL_TICKS = 4;
    /** One Levenspunt back every this many game ticks (one minute; half with Snelle Genezing). */
    public static final int HERSTEL_TICKS = 100;

    private GsGevecht() {
    }

    public static int maxHp(ServerPlayer p) {
        return Math.max(10, GsSkills.level(p, GsSkill.LEVENSPUNTEN));
    }

    public static int hp(ServerPlayer p) {
        int hp = GsSpelerData.van(p).hp;
        return hp < 0 ? maxHp(p) : Math.min(hp, maxHp(p));
    }

    public static void heel(ServerPlayer p) {
        GsSpelerData.van(p).hp = maxHp(p);
    }

    /** Every game tick (GsTick, after the player's actions): regen, special energy, the state for the interface. */
    public static void tickSpeler(ServerPlayer p, long nu) {
        GsGevechtTick.naSpeler(p, nu);
    }

    /** The hit chance from an attack roll and a defence roll (MECHANIEK.md 5.3). */
    public static double raakKans(double ar, double dr) {
        return GsFormules.raakKans(ar, dr);
    }

    /** A hitsplat (and the HP bar) on this entity, for everyone who sees it. */
    public static void splat(Entity e, int schade, int soort, int hp, int max) {
        GsPayloads.stuurRond(e, new GsPayloads.Splat(e.getId(), schade, soort, hp, max));
    }
}
