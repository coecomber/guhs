package nl.juiced.guhs.feature.vadsrijk.zone10.raid;

/**
 * Zone 10 raid: the scaling math of De Grote Pers (pure numbers, the gametests check them); the formula of zones 7 and 8 (1-10 players, solo
 * allowed and a bit softer) with this raid's own counts (SPELEN10 5: solo the press waits 12 s, one circle at a time, cushions every 12 s, Zacht
 * at 6 layers).
 */
public final class Z10Schaal {
    public static final int MIN = 1, MAX = 10;
    public static final double SOLO_FACTOR = 0.8;

    private Z10Schaal() {
    }

    public static int n(int spelers) {
        return Math.max(MIN, Math.min(MAX, spelers));
    }

    /** Boss HP: x (0.55 + 0.45 n), solo x 0.8 (zones 7 and 8). */
    public static double factor(int spelers) {
        int n = n(spelers);
        return n == 1 ? SOLO_FACTOR : 0.55 + 0.45 * n;
    }

    public static double schadeFactor(int spelers) {
        return 0.9 + 0.02 * n(spelers);
    }

    /** Mechanic counts: ceil(n / 2), at least 1. */
    public static int mech(int spelers) {
        return Math.max(1, (n(spelers) + 1) / 2);
    }

    /** Persknechten per wave. */
    public static int adds(int spelers) {
        return 1 + n(spelers) / 3;
    }

    public static boolean solo(int spelers) {
        return n(spelers) == 1;
    }

    // ---- stop 1, De Gracht ----------------------------------------------------------------------------------------------------

    /** Ticks between two blows of the bridge's press (solo 12 s, else 8 s). */
    public static int persTicks(int spelers) {
        return solo(spelers) ? 240 : 160;
    }

    /** A cushion under the press: it hangs this long (ticks). */
    public static final int PERS_HANGT = 240;
    /** Holding a valve: this many ticks of holding close it. */
    public static final int VENTIEL_TICKS = 60;
    /** Ticks between two waves of Persknechten (stop 1 and 3). */
    public static int golfTicks(int spelers) {
        return solo(spelers) ? 20 * 24 : 20 * 18;
    }

    // ---- stop 2, De Persvloer -------------------------------------------------------------------------------------------------

    /** Kandij swapped onto the belts until the second Duim sticks (solo 6, 2-3: 8, else 10). */
    public static int kandij(int spelers) {
        int n = n(spelers);
        return n == 1 ? 6 : n <= 3 ? 8 : 10;
    }

    /** How long Knarsbeen stays down at the stuck Duim (ticks). */
    public static int benedenTicks(int spelers) {
        return solo(spelers) ? 20 * 24 : 20 * 20;
    }

    // ---- stop 3, De Buizenpost ------------------------------------------------------------------------------------------------

    /** Seconds the third Duim needs to come down on De Postkamer. */
    public static int postkamerSeconden(int spelers) {
        return solo(spelers) ? 120 : 90;
    }

    /** Ticks of holding one emergency brake. */
    public static final int REM_TICKS = 60;

    // ---- stop 4, Drukduim ------------------------------------------------------------------------------------------------------

    /** Zacht layers until he sits (solo 6, else 10). */
    public static int zacht(int spelers) {
        return solo(spelers) ? 6 : 10;
    }

    /** Players targeted by "Ik. Plet. Jou." (groups of 3+: two). */
    public static int doelen(int spelers) {
        return n(spelers) >= 3 ? 2 : 1;
    }

    /** Ticks until a player may take a new cushion from a basket (solo 12 s in the last fight, else 20 s). */
    public static int kussenTicks(int spelers, int halte) {
        return solo(spelers) && halte == 4 ? 240 : 400;
    }

    /** Phase 3: ticks per block the ceiling comes down; ticks a cushion under it holds it. */
    public static final int PLAFOND_STAP = 200, PLAFOND_KUSSEN = 100;
    /** Phase 3: blocks of room under the plate at the start; at 0 it touches the floor (the enrage: a wipe). */
    public static final int PLAFOND_HOOG = 12;
}
