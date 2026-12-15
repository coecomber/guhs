package nl.juiced.guhs.feature.guhscape.gevecht;

import net.minecraft.server.level.ServerPlayer;
import nl.juiced.guhs.feature.guhscape.skill.GsSkill;
import nl.juiced.guhs.feature.guhscape.skill.GsSkills;

/**
 * Guhscape combat (contract golf 3): boosted and drained levels (potions, specials, curses). A boost is kept as "current minus base"
 * per skill ({@link GsGevechtData#boost}); every {@link #HERSTEL_TICKS} game ticks (half with the prayer Snel Herstel) each one moves
 * one level back toward the base (MECHANIEK 5.9). Levenspunten and Gebed are not boosted here: those are HP and prayer points.
 */
public final class GsBoosts {
    public static final int HERSTEL_TICKS = 100;

    private GsBoosts() {
    }

    /**
     * Boost (or with a negative {@code plus}: drain) a skill. Boost: the level becomes {@code max(now, base) + plus}, but never more
     * than {@code base + maxBoven} (so drinking the same potion twice does not stack). Drain: {@code now + plus}, never below
     * {@code base - maxBoven} (maxBoven <= 0: never below 0).
     */
    public static void boost(ServerPlayer p, GsSkill s, int plus, int maxBoven) {
        if (s == GsSkill.LEVENSPUNTEN || s == GsSkill.GEBED || plus == 0) {
            return;
        }
        GsGevechtData d = GsGevechtData.van(p);
        int basis = GsSkills.level(p, s);
        int nu = basis + d.boost[s.ordinal()];
        int nieuw;
        if (plus > 0) {
            nieuw = Math.max(nu, Math.min(basis + Math.max(0, maxBoven), Math.max(nu, basis) + plus));
        } else {
            int bodem = maxBoven > 0 ? Math.max(0, basis - maxBoven) : 0;
            nieuw = Math.max(Math.min(nu, bodem), nu + plus);
        }
        d.boost[s.ordinal()] = nieuw - basis;
        d.vuil = true;
    }

    /** The level that counts now (base + boost, never below 0). */
    public static int effectief(ServerPlayer p, GsSkill s) {
        int basis = GsSkills.level(p, s);
        if (s == GsSkill.LEVENSPUNTEN || s == GsSkill.GEBED) {
            return basis;
        }
        return Math.max(0, basis + GsGevechtData.van(p).boost[s.ordinal()]);
    }

    /** A restore potion: a drained level goes up by {@code n}, never above the base (boosts stay as they are). */
    public static void herstel(ServerPlayer p, GsSkill s, int n) {
        GsGevechtData d = GsGevechtData.van(p);
        if (d.boost[s.ordinal()] < 0) {
            d.boost[s.ordinal()] = Math.min(0, d.boost[s.ordinal()] + Math.max(0, n));
            d.vuil = true;
        }
    }

    /** All boosts gone (fainting). */
    public static void wis(ServerPlayer p) {
        GsGevechtData d = GsGevechtData.van(p);
        java.util.Arrays.fill(d.boost, 0);
        d.vuil = true;
    }

    /** Phase 4a: one step back toward the base every 100 (50 with Snel Herstel) ticks. */
    static void tick(ServerPlayer p, GsGevechtData d) {
        int periode = GsGebeden.actief(p, GsGebeden.Gebed.SNEL_HERSTEL) ? HERSTEL_TICKS / 2 : HERSTEL_TICKS;
        if (++d.herstelTeller < periode) {
            return;
        }
        d.herstelTeller = 0;
        for (int i = 0; i < d.boost.length; i++) {
            if (d.boost[i] != 0) {
                d.boost[i] -= Integer.signum(d.boost[i]);
                d.vuil = true;
            }
        }
    }
}
