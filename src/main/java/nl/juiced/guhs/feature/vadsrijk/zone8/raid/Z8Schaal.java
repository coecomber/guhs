package nl.juiced.guhs.feature.vadsrijk.zone8.raid;

/**
 * Z8-RAID: the scaling math of De Rijdende Burcht (pure numbers, the gametests check them); the zone-7 formula ({@code Z7Schaal}) with
 * this raid's own counts. Solo is allowed and a bit softer: "dan rijdt de burcht wat langzamer, uit beleefdheid".
 */
public final class Z8Schaal {
    public static final int MIN = 1, MAX = 10;
    public static final double SOLO_FACTOR = 0.8;
    /**
     * The unit of a wheel's Vads (the engine's own boss factor makes it about x3.7). Measured ({@code Z8RaidGameTests#schade}): a lv-80 kit of
     * legendary zone-7 raid gear does about 2800 per second with basic attacks; on a horse about half of that reaches the wheel.
     */
    public static final double DPS = 1000;

    private Z8Schaal() {
    }

    public static int n(int spelers) {
        return Math.max(MIN, Math.min(MAX, spelers));
    }

    /** Boss HP: x (0.55 + 0.45 n), solo x 0.8. */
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

    public static int adds(int spelers) {
        return 1 + n(spelers) / 3;
    }

    public static double enrageFactor(int spelers) {
        return n(spelers) == 1 ? 1.25 : 1.0;
    }

    /** Stop 1: how many of the eight wheels must come off. */
    public static int wielen(int spelers) {
        int n = n(spelers);
        return n == 1 ? 4 : n <= 3 ? 6 : 8;
    }

    /** How many wheels show yellow paint at once. */
    public static int geel(int spelers) {
        int n = n(spelers);
        return n <= 2 ? 1 : n <= 6 ? 2 : 4;
    }

    /** The Vads of one wheel (before the engine's own boss factor): solo about 30 s of a geared player, more players on one wheel = more Vads. */
    public static double wielVads(int spelers) {
        int n = n(spelers);
        return DPS * 14 * (n == 1 ? 0.85 : Math.max(1, (double) n / geel(n) * 0.75));
    }

    /** Seconds until the castle reaches the field (stop 1): solo slower. */
    public static int tijd(int spelers) {
        return n(spelers) == 1 ? 330 : 240;
    }

    /** The longest the chase can last (seconds). */
    public static final int TIJD_MAX = 2700;

    /**
     * ... for a group of these levels: no minimum level, so who is far below the raid's level gets more time instead of softer wheels. The
     * limit grows with what LevelKloof takes off (the mean of the group), and 4 % per level for the weaker gear below 77.
     */
    public static int tijd(int spelers, java.util.Collection<Integer> levels) {
        if (levels.isEmpty()) {
            return tijd(spelers);
        }
        double deel = 0;
        for (int l : levels) {
            int tekort = Math.max(0, Z8RaidBaas.LEVEL - nl.juiced.guhs.feature.vadsrijk.kern.LevelKloof.VRIJ - l);
            deel += nl.juiced.guhs.feature.vadsrijk.kern.LevelKloof.factor(l, Z8RaidBaas.LEVEL) * Math.pow(0.96, tekort);
        }
        return (int) Math.round(Math.min(TIJD_MAX, tijd(spelers) / Math.max(0.05, deel / levels.size())));
    }

    /** Stop 2: treadmills that run at once. */
    public static int banden(int spelers) {
        int n = n(spelers);
        return n == 1 ? 2 : n <= 3 ? 3 : n <= 5 ? 4 : n <= 7 ? 5 : 6;
    }

    /** Stop 3: guns to turn round. */
    public static int kanonnen(int spelers) {
        int n = n(spelers);
        return n == 1 ? 3 : n <= 3 ? 4 : n <= 6 ? 5 : 6;
    }

    /** Stop 3: how long turning one gun takes (ticks, one player). */
    public static int draaiTicks(int spelers) {
        return n(spelers) == 1 ? 100 : 120;
    }

    /** Stop 5: knights in the row, and how many of them are Mika's. */
    public static int ridders(int spelers) {
        return n(spelers) <= 4 ? 4 : 6;
    }

    public static int nep(int spelers) {
        int n = n(spelers);
        return n == 1 ? 1 : n <= 4 ? 2 : 3;
    }

    /** Stop 6: Brie's medals at the start. */
    public static int medailles(int spelers) {
        return n(spelers) <= 2 ? 4 : 6;
    }
}
