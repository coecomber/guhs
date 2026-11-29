package nl.juiced.guhs.feature.vadsrijk.ambacht;

import net.minecraft.server.level.ServerPlayer;
import nl.juiced.guhs.feature.vadsrijk.kern.Levels;
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;

/**
 * The Ambachten xp curve and pacing (VOORSTEL_PROFESSIONS §5.1, A1/A2; 1.10.4 "Getallen", akkoord 2026-11-15):
 * <ul>
 *   <li>same shape as combat ({@code 40 + 25 lv^1.6}), own scale {@link #SCHAAL} 0.33 (3x faster than 1.10.3); cap {@link #CAP} 60;</li>
 *   <li>a gathering action gives a fixed amount per resource tier ({@link #VERZAMEL}): 1 -> 10 is ~40 harvests, 1 -> 20 ~250
 *   (30-40 min). Far above the tier ({@link #TE_HOOG} levels over its top) it gives half: you rise fastest on your own tier;</li>
 *   <li>tiers by level ({@link #TIER_MIN}): T1 1, T2 12, T3 22, T4 32, T5 40, T6 48 (zone 6), T7 56 (zone 7);</li>
 *   <li>1.11: on the continent (zones 6, 7 and their no-man's-land) every spot group has its OWN level ({@link AmbachtPlekken#level}),
 *   40-80, and its xp follows that level ({@link #plekXp}); zones 1-5 stay on the tier amounts;</li>
 *   <li>generic (main-level) xp: a little, ~20 % of what fighting gives in the same time ({@link #generiek});</li>
 *   <li>Uitgerust (rested): offline you build up to 2 h of double ambacht-xp (1 s per 6 s offline); every action uses 7 s.</li>
 * </ul>
 */
public final class AmbachtXp {
    /** The level cap: 60 while zone 7 is closed (1.10.4: T6 does not raise it), 80 while zone 7 is open ({@link #zones}). */
    public static volatile int CAP = 60;
    /** The cap while zone 7 is closed (also with zone 6's tier on). */
    public static final int CAP_ZONE6 = 60;
    /** 1.11: the cap while zone 7 (Vadswatt) is open ({@code openZones >= 7}; was 70). */
    public static final int CAP_ZONE7 = 80;
    /** The highest tier that exists (Z7-ambacht: T7 = zone 7, Vadswatt: {@link Zone7Haken}; it only counts while zone 7 is open). */
    public static final int MAX_TIER = 7;
    /**
     * Z7-ambacht: the highest tier that is OPEN now: 6 while zone 7 is closed (then every level, xp and tier rule is exactly the
     * one of 1.10.4: T6 runs to the cap 60), 7 once {@code openZones >= 7} ({@link #zones}, kept up to date by {@link Zone7Haken}).
     */
    public static volatile int OPEN_TIER = 6;
    /** 1.10.4: 0.33 (3x faster; was 1). */
    public static volatile double SCHAAL = 0.33;
    /** Xp of one gathering action per tier (index = tier 1..7). */
    // (Ronde 19 audit: T7 140, so a T7 level takes about as many actions as a T6 level: mid-T6 lv 52 ~44, mid-T7 lv 63 ~45)
    public static final int[] VERZAMEL = {0, 30, 52, 62, 75, 90, 105, 140};
    /**
     * The first level of each tier (index = tier): T1 1 (zone 1/2), T2 12, T3 22, T4 32 (zone 4, Lampionkust), T5 40 (zone 5,
     * Hoogvads), T6 48 (zone 6, Het Zijdeland; 1.10.4), T7 56 (zone 7, Vadswatt). Was 1 / 20 / 35 / 50 / 55 (1.10.3).
     */
    public static final int[] TIER_MIN = {0, 1, 12, 22, 32, 40, 48, 56};
    /**
     * 1.11: the xp of one harvest by the level of the SPOT ({@link #plekXp}): straight lines between these points, the tier amounts
     * ({@link #VERZAMEL}) at the tier starts; above 56 it rises on so a level keeps taking ~40-45 harvests up to the cap 80.
     */
    public static final int[] PLEK_LEVEL = {1, 12, 22, 32, 40, 48, 56, 64, 72, 80};
    public static final int[] PLEK_XP = {30, 52, 62, 75, 90, 105, 140, 158, 178, 200};
    /** 1.11: a spot with its own level gives half xp this many levels above it (a tier band, ~9 levels, + {@link #TE_HOOG}). */
    public static final int PLEK_TE_HOOG = 14;
    /** 1.11: from this spot level on a harvest gives one more, and one more per this many levels ({@link #plekExtra}). */
    public static final int PLEK_EXTRA_VANAF = 56, PLEK_EXTRA_PER = 12;
    /** 1.10.4: half xp this many levels above a tier's top (tiers are ~10 levels wide now; was 8 on 15-level tiers). */
    public static final int TE_HOOG = 5;
    /** Generic xp per action: this part of a generic level (fighting: ~1/22 of a level a minute; 20 % of that over ~8 actions). */
    public static final double GENERIEK_DEEL = 1.0 / 900;
    public static final long UITGERUST_MAX = 7200, UITGERUST_PER_ACTIE = 7;
    public static final int OFFLINE_FACTOR = 6;

    /**
     * User 2026-11-29: players had to linger in a zone to get their crafts up; every gathering / crafting action of zones 1-5 gives
     * 20 % more (a gain factor, not a cheaper curve, so nobody's stored level moves). The bands of zones 1-5 end at {@link #TIER_MIN}[6].
     */
    public static final double BOOST_Z15 = 1.2;

    /** The gain factor for an action by someone of this craft level. */
    public static double boost(int level) {
        return level < TIER_MIN[6] ? BOOST_Z15 : 1.0;
    }

    private AmbachtXp() {
    }

    /**
     * Z7-ambacht: follow the zone gate: zone 7 open ({@code openZones >= 7}) = T7 open + cap 80, else T6 + cap 60 (live today).
     * Returns true when something changed.
     */
    public static boolean zones(int openZones) {
        boolean z7 = openZones >= 7;
        int tier = z7 ? 7 : 6, cap = z7 ? CAP_ZONE7 : CAP_ZONE6;
        if (OPEN_TIER == tier && CAP == cap) {
            return false;
        }
        OPEN_TIER = tier;
        CAP = cap;
        return true;
    }

    public static int xpVoor(int level) {
        return (int) Math.max(1, Math.round((40 + 25 * Math.pow(Math.max(1, level), 1.6)) * SCHAAL));
    }

    public static long totaalVoor(int level) {
        long t = 0;
        for (int l = 1; l < level; l++) {
            t += xpVoor(l);
        }
        return t;
    }

    /** The level this much total xp gives (1..CAP). */
    public static int levelVan(long xp) {
        int l = 1;
        while (l < CAP && xp >= xpVoor(l)) {
            xp -= xpVoor(l);
            l++;
        }
        return l;
    }

    /** Xp into the current level (for the bar). */
    public static long inLevel(long xp) {
        int l = levelVan(xp);
        return xp - totaalVoor(l);
    }

    /** Which tier a level works on (1..{@link #OPEN_TIER}). */
    public static int tierVoor(int level) {
        for (int t = Math.min(MAX_TIER, OPEN_TIER); t >= 1; t--) {
            if (level >= TIER_MIN[t]) {
                return t;
            }
        }
        return 1;
    }

    /** The level a tier needs. */
    public static int tierLevel(int tier) {
        return TIER_MIN[Math.max(1, Math.min(TIER_MIN.length - 1, tier))];
    }

    /** The last level of a tier's band: the next tier's start - 1; the highest OPEN tier runs to the cap. */
    public static int tierTop(int tier) {
        int t = Math.max(1, Math.min(TIER_MIN.length - 1, tier));
        return t >= Math.min(MAX_TIER, OPEN_TIER) || t + 1 >= TIER_MIN.length ? CAP : TIER_MIN[t + 1] - 1;
    }

    /** Is this level "far above" the tier (half xp)? */
    public static boolean teHoog(int tier, int level) {
        return level > tierTop(tier) + TE_HOOG;
    }

    /** Xp of one gathering action on a tier for a player of this ambacht level. */
    public static int verzamel(int tier, int level) {
        int t = Math.max(1, Math.min(VERZAMEL.length - 1, tier));
        int xp = VERZAMEL[t];
        return teHoog(t, level) ? xp / 2 : xp;
    }

    /** 1.11: the full xp of one harvest at a spot of this level (see {@link #PLEK_LEVEL}). */
    public static int plekXp(int plekLevel) {
        int n = PLEK_LEVEL.length;
        if (plekLevel <= PLEK_LEVEL[0]) {
            return PLEK_XP[0];
        }
        for (int i = 1; i < n; i++) {
            if (plekLevel <= PLEK_LEVEL[i]) {
                double f = (plekLevel - PLEK_LEVEL[i - 1]) / (double) (PLEK_LEVEL[i] - PLEK_LEVEL[i - 1]);
                return (int) Math.round(PLEK_XP[i - 1] + f * (PLEK_XP[i] - PLEK_XP[i - 1]));
            }
        }
        return PLEK_XP[n - 1];
    }

    /** 1.11: xp of one harvest at a spot with its own level, for a player of this ambacht level (half far above the spot). */
    public static int verzamelPlek(int plekLevel, int level) {
        int xp = plekXp(plekLevel);
        return level > plekLevel + PLEK_TE_HOOG ? xp / 2 : xp;
    }

    /** 1.11: the extra yield of a hard spot: 0 below {@link #PLEK_EXTRA_VANAF} + {@link #PLEK_EXTRA_PER} (68), 1 to 79, 2 at 80. */
    public static int plekExtra(int plekLevel) {
        return Math.max(0, plekLevel - PLEK_EXTRA_VANAF) / PLEK_EXTRA_PER;
    }

    /**
     * 1.10.4: an old (1.10.3) ambacht level on the new tier scale, piecewise along the tier starts (1/20/35/50/55/60 ->
     * 1/12/22/32/40/48). Used to rescale the level gates (recipes, hives, story steps), never for saved xp.
     */
    public static int oudNaarNieuw(int oud) {
        int[] van = {1, 20, 35, 50, 55, 60}, naar = {1, 12, 22, 32, 40, 48};
        if (oud <= van[0]) {
            return naar[0];
        }
        for (int i = 1; i < van.length; i++) {
            if (oud <= van[i]) {
                double f = (oud - van[i - 1]) / (double) (van[i] - van[i - 1]);
                return (int) Math.round(naar[i - 1] + f * (naar[i] - naar[i - 1]));
            }
        }
        return Math.min(CAP, naar[naar.length - 1] + (oud - van[van.length - 1]));
    }

    /** Generic xp of one action for this player (only the generic level, never the class). */
    public static long generiek(ServerPlayer p) {
        int lv = Math.max(1, Math.min(Levels.MAX_GENERIEK - 1, Spelers.level(p)));
        return Math.max(1, Math.round(Levels.beloningXpGeneriek(lv) * GENERIEK_DEEL));
    }
}
