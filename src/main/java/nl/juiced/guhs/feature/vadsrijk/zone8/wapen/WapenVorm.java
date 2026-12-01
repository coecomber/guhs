package nl.juiced.guhs.feature.vadsrijk.zone8.wapen;

import java.util.Locale;

/** The five cut-outs of a coat of arms ({@link Wapen#N} x {@link Wapen#N}): only what falls inside is shown. The drawing itself stays whole. */
public enum WapenVorm {
    SCHILD, ROND, HART, KAAS, SPITS;

    private final boolean[] binnen = new boolean[Wapen.N * Wapen.N];

    static {
        for (WapenVorm v : values()) {
            for (int y = 0; y < Wapen.N; y++) {
                for (int x = 0; x < Wapen.N; x++) {
                    v.binnen[y * Wapen.N + x] = v.bevat(x + 0.5 - Wapen.N / 2.0, y + 0.5);
                }
            }
        }
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public boolean binnen(int x, int y) {
        return binnen[y * Wapen.N + x];
    }

    /** x: -16..16 from the middle, y: 0..32 from the top. */
    private boolean bevat(double x, double y) {
        double a = Math.abs(x);
        return switch (this) {
            case SCHILD -> y < 14 ? a < 15 && y > 0.6 : a < 15 * Math.sqrt(Math.max(0, 1 - Math.pow((y - 14) / 17.2, 2)));
            case ROND -> x * x + (y - 16) * (y - 16) < 15.5 * 15.5;
            case HART -> y < 12 ? (a - 7.7) * (a - 7.7) + (y - 9.6) * (y - 9.6) < 8.3 * 8.3 || (a < 7.7 && y > 6) : a < 15.8 * (1 - Math.max(0, y - 11) / 20.6);
            // a wedge of cheese: the point on the left, the thick rind on the right, a bite out of the top
            case KAAS -> y > 30.6 || x > 15 ? false : y > 4 + (15 - x) * 0.34 && !((x - 2) * (x - 2) + (y - 8) * (y - 8) < 9.5) && y > (x < -13 ? 16 : 0);
            case SPITS -> y < 1 ? false : y < 18 ? a < 14.2 : a < 14.2 * (1 - (y - 18) / 13.6);
        };
    }

    public static WapenVorm van(String id) {
        for (WapenVorm v : values()) {
            if (v.id().equals(id)) {
                return v;
            }
        }
        return SCHILD;
    }

    public static WapenVorm van(int i) {
        return values()[Math.floorMod(i, values().length)];
    }
}
