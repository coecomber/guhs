package nl.juiced.guhs.feature.vadsrijk.zone8.spelen.schieten;

import javax.annotation.Nullable;

import net.minecraft.world.phys.Vec3;

/**
 * The targets of the bow game (pure): 3 rounds of 5 arrows, one target per arrow. Coordinates are relative to the shooter's spot: x to
 * the right (east), y up from the floor, z = blocks to the north (towards the targets). Where a target is depends only on the arrow and
 * the time, so nothing is stored.
 */
public final class Schijf {
    public enum Vorm {
        SCHIJF, DRAAIBORD, GUH, APPEL
    }

    /** One target: what, how far, how wide. */
    public record Doel(Vorm vorm, double ver, double straal) {
    }

    public static final int PIJLEN = 15, RONDE = 5;
    public static final double HOOG = 1.8;
    private static final double[][] VER = {{20, 30, 40, 30, 40}, {20, 25, 30, 25, 30}, {22, 22, 20, 20, 24}};
    /** The wooden guh: its body (points off) and the knabbel on its head. */
    public static final double GUH_BREED = 0.7, GUH_HOOG = 1.35, KNABBEL_Y = 1.65, KNABBEL_R = 0.3;

    private Schijf() {
    }

    public static Doel doel(int pijl) {
        int ronde = pijl / RONDE, i = pijl % RONDE;
        Vorm v = ronde < 2 ? Vorm.SCHIJF : i < 2 ? Vorm.DRAAIBORD : i < 4 ? Vorm.GUH : Vorm.APPEL;
        return new Doel(v, VER[ronde][i], v == Vorm.GUH ? KNABBEL_R : v == Vorm.APPEL ? 0.8 : 1.2);
    }

    /** The middle of the target of this arrow at a time (ticks): the bull's eye (the knabbel, the apple). */
    public static Vec3 midden(int pijl, double t, long seed) {
        Doel d = doel(pijl);
        int ronde = pijl / RONDE;
        double fase = ((seed >> (pijl * 3)) & 63) / 10.0;
        return switch (d.vorm) {
            case SCHIJF -> ronde == 0 ? new Vec3(0, HOOG, d.ver) : new Vec3(1.25 * Math.sin(t / 16.0 + fase), HOOG, d.ver);
            case DRAAIBORD -> new Vec3(0.9 * Math.cos(t / 14.0 + fase), HOOG + 0.35 + 0.9 * Math.sin(t / 14.0 + fase), d.ver);
            case GUH -> new Vec3(0, KNABBEL_Y, d.ver);
            case APPEL -> {
                double f = ((t / 34.0 + fase) % 1 + 1) % 1;
                yield new Vec3(0.8 * Math.sin(fase), 0.6 + 3.2 * 4 * f * (1 - f) * 0.5, d.ver);
            }
        };
    }

    /** The wind of a round (sideways speed per tick per tick, + = to the right): only in round 2 and 3. */
    public static double wind(int pijl, long seed) {
        int ronde = pijl / RONDE;
        if (ronde == 0) {
            return 0;
        }
        int w = (int) Math.floorMod(seed >> (7 + ronde * 5), 5L) - 2;   // -2..2
        return (w == 0 ? 1 : w) * 0.0035;
    }

    /**
     * An arrow flew from a to b (relative coordinates) during tick t: the points, or null when it did not reach the target's plane yet.
     * A miss at the plane is 0; the wooden guh itself -2.
     */
    @Nullable
    public static Integer raak(int pijl, Vec3 a, Vec3 b, double t, long seed) {
        Doel d = doel(pijl);
        if (a.z >= d.ver || b.z < d.ver) {
            return null;
        }
        double f = (d.ver - a.z) / (b.z - a.z);
        Vec3 p = a.add(b.subtract(a).scale(f)), m = midden(pijl, t - 1 + f, seed);
        double af = Math.hypot(p.x - m.x, p.y - m.y);
        if (af <= d.straal) {
            return d.vorm == Vorm.GUH ? 10 : Math.max(1, 10 - (int) Math.floor(af / d.straal * 10));
        }
        if (d.vorm == Vorm.GUH && Math.abs(p.x) <= GUH_BREED && p.y >= 0 && p.y <= GUH_HOOG) {
            return -2;
        }
        return 0;
    }
}
