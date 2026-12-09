package nl.juiced.guhs.feature.guhscape.skill;

/**
 * Guhscape: the XP curve (MECHANIEK.md chapter 12, VAST). An own formula with the OSRS shape: the exponential term doubles
 * every 7 levels, so level 92 needs half the XP of level 99.
 * <pre>
 *   xpVoor(L) = floor( 610 * (2^((L - 1) / 7) - 1) + 20 * (L - 1) )      L = 1..99
 * </pre>
 * lv 2 = 83, lv 10 = 1 057, lv 50 = 78 450, lv 92 = 4 998 330, lv 99 = 9 995 590 (92/99 = 0.50005).
 * <p>XP is stored in TENTHS ({@code long}); the interface shows whole numbers. Every gain through
 * {@link GsSkills#geefXp} is multiplied by {@link #RATE} (content tables are written at RATE 1).
 */
public final class GsXp {
    public static final int MAX_LEVEL = 99;
    /** The "higher rates" multiplier on every XP gain (MECHANIEK 12.2: 5). */
    public static final double RATE = 10.0;   // user 2026-12-09: x10
    /** Max XP per skill (whole XP); XP keeps counting after 99 up to this. */
    public static final long MAX_XP = 50_000_000L;
    public static final long MAX_TIENDEN = MAX_XP * 10;

    private static final long[] TABEL = new long[MAX_LEVEL + 1];

    static {
        for (int l = 1; l <= MAX_LEVEL; l++) {
            TABEL[l] = formule(l);
        }
    }

    private GsXp() {
    }

    /** The formula itself (whole XP to reach level {@code l}). */
    static long formule(int l) {
        if (l <= 1) {
            return 0;
        }
        return (long) Math.floor(610.0 * (Math.pow(2.0, (l - 1) / 7.0) - 1.0) + 20.0 * (l - 1));
    }

    /** Whole XP needed to reach level {@code l} (1..99, clamped). */
    public static long xpVoor(int l) {
        return TABEL[Math.max(1, Math.min(MAX_LEVEL, l))];
    }

    /** The level for an XP total in whole XP. */
    public static int level(long xp) {
        int lo = 1, hi = MAX_LEVEL;
        while (lo < hi) {
            int mid = (lo + hi + 1) >>> 1;
            if (TABEL[mid] <= xp) {
                lo = mid;
            } else {
                hi = mid - 1;
            }
        }
        return lo;
    }

    /** The level for an XP total in tenths. */
    public static int levelTienden(long tienden) {
        return level(tienden / 10);
    }

    /** Whole XP still needed for the next level (0 at 99). */
    public static long nogNodig(long tienden) {
        int l = levelTienden(tienden);
        return l >= MAX_LEVEL ? 0 : Math.max(0, TABEL[l + 1] - tienden / 10);
    }

    /** Progress inside the current level, 0..1 (1 at 99). */
    public static double voortgang(long tienden) {
        int l = levelTienden(tienden);
        if (l >= MAX_LEVEL) {
            return 1.0;
        }
        double van = TABEL[l] * 10.0, tot = TABEL[l + 1] * 10.0;
        return Math.max(0, Math.min(1, (tienden - van) / (tot - van)));
    }
}
