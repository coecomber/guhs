package nl.juiced.guhs.feature.vadsrijk.zone8.spelen.schieten;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * How Duikje flies (pure): always forward, turning at most {@link #BOCHT} degrees a tick towards where his falconer looks; a dive is
 * short and fast; he stays in his box. Balloons: {@link #ballon} says where number i of wave n floats.
 */
public final class ValkVlucht {
    public static final double SNEL = 0.5, DUIK = 1.0, BOCHT = 6, BOX = 24, LAAG = 3, HOOG = 17, VANG = 1.2, KIJK = 28;
    public static final int DUIK_TICKS = 18, DUIK_WACHT = 60, EET = 60, BALLONNEN = 7;

    public Vec3 pos;
    public Vec3 richting = new Vec3(0, 0, -1);
    private int duik, wacht, eet;

    public ValkVlucht(Vec3 start) {
        this.pos = start;
    }

    public boolean eet() {
        return eet > 0;
    }

    public boolean duikt() {
        return duik > 0;
    }

    public boolean startDuik() {
        if (wacht > 0 || eet > 0) {
            return false;
        }
        duik = DUIK_TICKS;
        wacht = DUIK_WACHT;
        return true;
    }

    /** Duikje sees a snack: he sits down and eats. */
    public void smul() {
        eet = EET;
        duik = 0;
    }

    /** One tick towards a point; m = the middle of the box (the platform). */
    public void stap(Vec3 doel, Vec3 m) {
        wacht = Math.max(0, wacht - 1);
        if (eet > 0) {
            eet--;
            return;
        }
        Vec3 naar = doel.subtract(pos);
        double scherp = 0;
        if (naar.lengthSqr() > 0.01) {
            naar = naar.normalize();
            double hoek = Math.toDegrees(Math.acos(Mth.clamp(richting.dot(naar), -1, 1)));
            scherp = hoek;
            Vec3 r = naar;
            if (hoek > BOCHT) {
                Vec3 dwars = naar.subtract(richting.scale(richting.dot(naar)));
                if (dwars.lengthSqr() < 1e-6) {   // (exactly the other way: over the right)
                    dwars = new Vec3(-richting.z, 0, richting.x).add(0, 1e-4, 0);
                }
                double b = Math.toRadians(BOCHT);
                r = richting.scale(Math.cos(b)).add(dwars.normalize().scale(Math.sin(b)));
            }
            richting = r.normalize();
        }
        double v = SNEL * (1 - 0.6 * Mth.clamp((scherp - 20) / 70, 0, 1));   // (he brakes in a sharp bend, so he never keeps circling round a point)
        if (duik > 0) {
            duik--;
            v = DUIK;
        }
        Vec3 n = pos.add(richting.scale(v));
        double dx = n.x - m.x, dz = n.z - m.z, h = Math.sqrt(dx * dx + dz * dz);
        if (h > BOX) {
            n = new Vec3(m.x + dx / h * BOX, n.y, m.z + dz / h * BOX);
        }
        pos = new Vec3(n.x, Mth.clamp(n.y, m.y + LAAG - 1, m.y + HOOG + 2), n.z);
    }

    private static double ruis(long seed, int i, int n, int k) {
        long h = seed * 31 + i * 7919L + n * 104729L + k * 1299709L;
        h ^= h >>> 29;
        h *= 0x5851F42D4C957F2DL;
        h ^= h >>> 32;
        return (h >>> 12 & 0xFFFFF) / (double) 0x100000;
    }

    public static boolean goud(long seed, int i, int n) {
        return ruis(seed, i, n, 9) < 0.14;
    }

    /** Where balloon i (its n-th appearance) floats, {@code t} ticks after it came up. */
    public static Vec3 ballon(long seed, int i, int n, double t, Vec3 m) {
        double a = ruis(seed, i, n, 1) * Math.PI * 2, r = 6 + ruis(seed, i, n, 2) * (BOX - 8), y = LAAG + 1 + ruis(seed, i, n, 3) * (HOOG - LAAG - 4);
        double f = ruis(seed, i, n, 4) * 6;
        return m.add(r * Math.cos(a + t * 0.0015), y + Math.sin(t / 26 + f) * 1.2, r * Math.sin(a + t * 0.0015));
    }

    /** The two snack stalls Duikje can't pass. */
    public static Vec3 kraam(int k, Vec3 m) {
        return m.add(k == 0 ? 14 : -13, LAAG - 0.5, k == 0 ? -9 : 10);
    }
}
