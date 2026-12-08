package nl.juiced.guhs.feature.vadsrijk.zone11.kleur;

/**
 * Zone 11 Het Keizerrijk, slice kleur: the ring geometry (pure math, server and client), the same formulas as the land slice's
 * {@code tools/vadsrijk/zone11/vorm11.py} ({@code polair}, {@code wiebel}, {@code muur_r}, {@code poort}): rings round the middle of De Lege
 * Schaal (6380, -3640), walls at 620 / 440 / 290 / 150 with a wobble (the fourth is round), angle 0 = east, 90 = north.
 * <p>Ring of a spot: 1 outside wall 1, 2 between wall 1 and 2, 3 between 2 and 3, 4 between 3 and the burchtring, 5 = the burchtring and De
 * Lege Schaal ({@link #R_BURCHT}). Used by the client for fog / filter / the Oog, by the tools (tint11.py, the same function) to give every tint
 * block its {@code ring}; the blocks themselves carry the ring as a property (the wobble makes a position test near a wall unreliable).
 */
public final class Z11Ring {
    public static final double CX = 6380, CZ = -3640;
    public static final double[] R_MUUR = {620, 440, 290, 150};
    /** Inside this: ring 5 (the burchtring 118-156 + the bowl). */
    public static final double R_BURCHT = 158;
    /** The gates' angles (vorm11.RINGEN): Ringvinger, Wijsvinger, Lange Vinger, Duim. */
    public static final double[] POORT_HOEK = {222, 246, 204, 228};
    /** The outer radius of each ring (for the wave's reach): land I runs to the coast / the mountain (~1050). */
    public static final double[] R_BUITEN = {1060, 640, 460, 310, 160};
    /** The zone box (BOUWPLAN11 1.1) and the outer edge of land I (r); outside these the Keizerrijk's sky and fog fade out. */
    public static final double MIN_X = 5440, MAX_X = 6848, MIN_Z = -4032, MAX_Z = -2497, R_LAND = 1060;

    private Z11Ring() {
    }

    public static double r(double x, double z) {
        return Math.hypot(x - CX, z - CZ);
    }

    /** Degrees 0..360, 0 = east, 90 = north (-z). */
    public static double hoek(double x, double z) {
        double a = Math.toDegrees(Math.atan2(-(z - CZ), x - CX)) % 360;
        return a < 0 ? a + 360 : a;
    }

    public static double wiebel(double th, int n) {
        if (n >= 4) {
            return 0;
        }
        double t = Math.toRadians(th);
        return 9 * Math.sin(3 * t + n) + 6 * Math.sin(5 * t + 2 * n) + 4 * Math.sin(9 * t + .5 * n);
    }

    /** The radius of wall n (1..4) at angle th. */
    public static double muur(double th, int n) {
        return R_MUUR[n - 1] + wiebel(th, n);
    }

    /** The ring (1..5) at x/z (see the class comment). */
    public static int ring(double x, double z) {
        double r = r(x, z), th = hoek(x, z);
        if (r > muur(th, 1)) {
            return 1;
        }
        if (r > muur(th, 2)) {
            return 2;
        }
        if (r > muur(th, 3)) {
            return 3;
        }
        return r > R_BURCHT ? 4 : 5;
    }

    /** A point at radius r and angle th: {x, z}. */
    public static double[] punt(double r, double th) {
        double t = Math.toRadians(th);
        return new double[] {CX + r * Math.cos(t), CZ - r * Math.sin(t)};
    }

    /** The middle of gate n (1..4) on its wall: {x, z} (vorm11.poort). */
    public static double[] poort(int n) {
        double th = POORT_HOEK[n - 1];
        return punt(muur(th, n), th);
    }

    /** In the Keizerrijk (box and within land I's outer edge)? */
    public static boolean inZone(double x, double z) {
        return x >= MIN_X && x <= MAX_X && z >= MIN_Z && z <= MAX_Z && r(x, z) < R_LAND;
    }

    /** 1 well inside the Keizerrijk, fading to 0 over {@code fade} blocks outside its edge (r and box). */
    public static float nabij(double x, double z, double fade) {
        double buiten = Math.max(r(x, z) - R_LAND, 0);
        double bx = Math.max(Math.max(MIN_X - x, x - MAX_X), 0), bz = Math.max(Math.max(MIN_Z - z, z - MAX_Z), 0);
        double d = Math.max(buiten, Math.hypot(bx, bz));
        return (float) Math.max(0, Math.min(1, 1 - d / fade));
    }

    /**
     * How much of each ring's look holds at x/z, as weights over the four walls: the look of ring n blends into ring n+1 over {@code band}
     * blocks across wall n (centred on the wall). Returns w[1..5] (w[0] unused) summing to 1.
     */
    public static float[] mengsel(double x, double z, double band) {
        double r = r(x, z), th = hoek(x, z);
        float[] w = new float[6];
        w[1] = 1;
        for (int n = 1; n <= 4; n++) {
            double wand = n == 4 ? R_BURCHT : muur(th, n);
            float t = glad((float) ((wand + band / 2 - r) / band));
            if (t <= 0) {
                break;
            }
            for (int k = 1; k <= n; k++) {
                w[n + 1] += w[k] * t;
                w[k] *= 1 - t;
            }
        }
        return w;
    }

    private static float glad(float f) {
        f = Math.max(0, Math.min(1, f));
        return f * f * (3 - 2 * f);
    }
}
