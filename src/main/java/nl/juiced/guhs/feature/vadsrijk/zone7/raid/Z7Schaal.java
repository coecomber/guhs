package nl.juiced.guhs.feature.vadsrijk.zone7.raid;

/**
 * Z7-RAID: the scaling math of De Wijstoren (pure numbers, the gametests check them). Like zone 6's {@code Z6Schaal}, but the
 * Wijstoren also opens for ONE player (VASTELAND_REVAMP ronde 14-15: "klep-mechanieken schalen mee: solo te doen, trager dicht,
 * minder Dempers; in groep verdelen").
 * <ul>
 *   <li>{@link #factor}: boss HP = base x (0.55 + 0.45 n) for n = 2..10 players at the START; solo x {@link #SOLO_FACTOR} (a lone
 *       player has no one to split the mechanics with, so the boss is a bit lighter than the formula's 1.0);</li>
 *   <li>{@link #schadeFactor}: a boss HIT grows only a little: x (0.9 + 0.02 n);</li>
 *   <li>{@link #mech}: mechanic counts (horns, valves, noise horns, dead zones at once): ceil(n / 2), at least 1;</li>
 *   <li>{@link #adds}: adds per wave (posters, Dempers): 1 + floor(n / 3);</li>
 *   <li>{@link #klepTicks}: how long one valve takes to turn shut with one player at it: solo slower (8 s), in a group 5 s; two
 *       players at one valve make it go twice as fast.</li>
 * </ul>
 */
public final class Z7Schaal {
    public static final int MIN = 1, MAX = 10;
    public static final double SOLO_FACTOR = 0.8;

    private Z7Schaal() {
    }

    public static int n(int spelers) {
        return Math.max(MIN, Math.min(MAX, spelers));
    }

    public static double factor(int spelers) {
        int n = n(spelers);
        return n == 1 ? SOLO_FACTOR : 0.55 + 0.45 * n;
    }

    public static double schadeFactor(int spelers) {
        return 0.9 + 0.02 * n(spelers);
    }

    public static int mech(int spelers) {
        return Math.max(1, (n(spelers) + 1) / 2);
    }

    public static int adds(int spelers) {
        return 1 + n(spelers) / 3;
    }

    public static int klepTicks(int spelers) {
        return n(spelers) == 1 ? 20 * 8 : 20 * 5;
    }

    /** The enrage time factor: solo gets 25 % longer (it is slower, not different). */
    public static double enrageFactor(int spelers) {
        return n(spelers) == 1 ? 1.25 : 1.0;
    }
}
