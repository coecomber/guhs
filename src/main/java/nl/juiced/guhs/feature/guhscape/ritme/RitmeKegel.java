package nl.juiced.guhs.feature.guhscape.ritme;

import java.util.ArrayList;
import java.util.List;

/**
 * Where the ritme-Mika's slams land, in the Mika's own tile frame: {@code x} sideways (+ = east = his own left: he faces
 * south, toward the player, and in the game his left paw ("slam_links") is the east one: checked in the dev client, so the paw
 * that goes up and the cone that turns red are always on the same side), {@code z} forward
 * (+ = away from the Mika). The Mika's body covers x -2..2, z -4..0 (a 5x5 seated automaton; the arena's back wall is right behind it).
 * <p>
 * Three cones fan out from the point (0, {@link #OZ}) inside the body: {@link Kant#MIDDEN} straight ahead (|angle| up to
 * {@link #GRENS} degrees), {@link Kant#LINKS} / {@link Kant#RECHTS} to the sides ({@link #GRENS}..{@link #ZIJ_MAX} degrees), all up
 * to {@link #BEREIK} tiles from that point. The tiles right next to the body (the melee spots, the flanks included) always belong to
 * the cone on their side, so standing next to the Mika is never safe for long. Together the cones cover everything within reach,
 * without overlap: every tile there is hit by exactly one of the three, so for every slam you either already stand outside it or
 * must step out. The fourth slam, {@link Kant#BEIDE}, hits both sides at once (links + rechts): only the middle cone is safe (the
 * three middle columns in front of him).
 * <p>
 * <b>Always dodgeable:</b> from every tile of every cone there is a tile outside that cone at most {@link #MAX_UITWEG} steps away
 * (8 directions, no corner cutting, the body is a wall; proven by {@code RitmeGameTests.altijdOntwijkbaar} on the real arena, for
 * all four slams).
 * With the warning of {@link RitmeNiveau#waarschuwing} game ticks that means: easy and medium (2 ticks) can always be dodged
 * WALKING (1 tile per tick), hard (1 tick) always RUNNING (2 tiles per tick), or walking from a tile with a 1-step way out.
 */
public final class RitmeKegel {
    /** The body, in the Mika's frame. */
    public static final int LIJF_X = 2, LIJF_Z0 = -4, LIJF_Z1 = 0;
    /** The point the cones fan out from (x 0, z OZ). */
    public static final int OZ = -1;
    /** Reach of the cones (tiles from that point), the edge between middle and sides, and how far round the side cones go. */
    public static final double BEREIK = 6.9, GRENS = 30.0, ZIJ_MAX = 95.0;
    /** The most steps it ever takes to get out of a cone (see the class comment). */
    public static final int MAX_UITWEG = 2;

    /** The slams: three cones, and BEIDE = both side cones at once. */
    public enum Kant {
        LINKS, MIDDEN, RECHTS, BEIDE;

        /** The three single cones (every tile within reach is in exactly one of them). */
        public static final Kant[] ENKEL = {LINKS, MIDDEN, RECHTS};

        public String id() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }

        /** The model's slam animation for this side (geckolib/animations/entity/gs_ritme_mika.animation.json). */
        public String animatie() {
            return "slam_" + id();
        }
    }

    private RitmeKegel() {
    }

    /** Is this tile part of the Mika's body? */
    public static boolean lijf(int x, int z) {
        return Math.abs(x) <= LIJF_X && z >= LIJF_Z0 && z <= LIJF_Z1;
    }

    /** Right next to the body (also diagonally at a corner)? */
    public static boolean naast(int x, int z) {
        if (lijf(x, z)) {
            return false;
        }
        int dx = Math.max(Math.abs(x) - LIJF_X, 0);
        int dz = Math.max(Math.max(LIJF_Z0 - z, z - LIJF_Z1), 0);
        return Math.max(dx, dz) == 1;
    }

    /** A melee spot: next to the body along a side (not at a corner), as in the genre. */
    public static boolean melee(int x, int z) {
        if (lijf(x, z)) {
            return false;
        }
        boolean langsZij = z >= LIJF_Z0 && z <= LIJF_Z1 && Math.abs(x) == LIJF_X + 1;
        boolean voorAchter = Math.abs(x) <= LIJF_X && (z == LIJF_Z1 + 1 || z == LIJF_Z0 - 1);
        return langsZij || voorAchter;
    }

    /** The angle (degrees) of this tile seen from the fan point: 0 = straight ahead, + = east (his left). */
    public static double hoek(int x, int z) {
        return Math.toDegrees(Math.atan2(x, z - OZ));
    }

    /** Does a slam on this side hit this tile? */
    public static boolean in(Kant k, int x, int z) {
        if (lijf(x, z)) {
            return false;
        }
        boolean dichtbij = naast(x, z);
        if (!dichtbij && Math.hypot(x, z - OZ) > BEREIK) {
            return false;
        }
        double a = hoek(x, z);
        return switch (k) {
            case MIDDEN -> Math.abs(a) <= GRENS;
            case LINKS -> a > GRENS && (a <= ZIJ_MAX || dichtbij);
            case RECHTS -> a < -GRENS && (a >= -ZIJ_MAX || dichtbij);
            case BEIDE -> in(Kant.LINKS, x, z) || in(Kant.RECHTS, x, z);
        };
    }

    /** Which side's slam hits this tile (null: none, it is out of reach)? */
    @javax.annotation.Nullable
    public static Kant welke(int x, int z) {
        for (Kant k : Kant.ENKEL) {
            if (in(k, x, z)) {
                return k;
            }
        }
        return null;
    }

    /** All tiles of a cone in the Mika's frame (as {x, z}), the back rows behind the body included (the arena decides what exists). */
    public static List<int[]> tegels(Kant k) {
        List<int[]> uit = new ArrayList<>();
        int r = (int) Math.ceil(BEREIK) + 2;
        for (int x = -r; x <= r; x++) {
            for (int z = LIJF_Z0 - 1; z <= r; z++) {
                if (in(k, x, z)) {
                    uit.add(new int[] {x, z});
                }
            }
        }
        return uit;
    }
}
