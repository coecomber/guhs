package nl.juiced.guhs.feature.guhscape.ritme;

import net.minecraft.util.RandomSource;
import nl.juiced.guhs.feature.guhscape.ritme.RitmeKegel.Kant;

/**
 * The order of the slams: a learnable song with a little variation (in the spirit of the model's own order rechts, links, beide).
 * The Mika slams in bars ("maten") of four. The base song is
 * {@link #LIED}: bar 0, 1, 0, 2 and again from the top; from the third bar on, each bar has a {@link #VARIATIE} chance to be swapped
 * for another bar (always one of the same four-beat bars, so the variation is still something you know). The first beat of a bar
 * gets an accent (a higher drum), so you can hear where the bar starts. Seeded per attempt, so a test can replay it.
 */
public final class RitmePatroon {
    /** The bars: L = links, M = midden, R = rechts, B = beide kanten (stand in the middle). */
    public static final String[] MATEN = {"RLBM", "LRMB", "RMLB", "BMRL"};
    /** The base song (indices into {@link #MATEN}). */
    public static final int[] LIED = {0, 1, 0, 2};
    /** Chance (from the third bar on) that a bar is another one. */
    public static final double VARIATIE = 0.25;

    private final RandomSource random;
    private int maat;
    private int tel;
    private String huidig;

    public RitmePatroon(long seed) {
        this.random = RandomSource.create(seed);
        this.huidig = MATEN[LIED[0]];
    }

    /** The next slam (and moves on one beat). */
    public Kant volgende() {
        if (tel == 4) {
            tel = 0;
            maat++;
            huidig = MATEN[LIED[maat % LIED.length]];
            if (maat >= 2 && random.nextDouble() < VARIATIE) {
                huidig = MATEN[random.nextInt(MATEN.length)];
            }
        }
        char c = huidig.charAt(tel++);
        return switch (c) {
            case 'L' -> Kant.LINKS;
            case 'R' -> Kant.RECHTS;
            case 'B' -> Kant.BEIDE;
            default -> Kant.MIDDEN;
        };
    }

    /** Was the slam last handed out by {@link #volgende} the first of its bar (the accent)? */
    public boolean eersteVanMaat() {
        return tel == 1;
    }
}
