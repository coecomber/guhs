package nl.juiced.guhs.feature.vadsrijk.zone8.rijdieren.lijn;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

import javax.annotation.Nullable;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * Zone 8: a smooth line through points (Catmull-Rom, resampled by arc length every {@link #STAP}): {@code s} = blocks along it,
 * {@code lat} = blocks to the right (+) or left (-). Server and client build it from the same numbers (a synced tag: a fixed line by
 * name or the points themselves), so the rider's own game can drive without delay. (The same idea as baltoslee's SleeBaan, smaller.)
 */
public final class Baan {
    public static final double STAP = 0.25;
    /** Fixed lines known on both sides ("zeepkist": the soapbox track in the jar). */
    private static final Map<String, Supplier<Baan>> NAMEN = new ConcurrentHashMap<>();
    private static final Map<String, Baan> GEBOUWD = new ConcurrentHashMap<>();

    private final double[] xs, ys, zs;
    public final double lengte;
    private final CompoundTag tag;

    public Baan(List<Vec3> punten) {
        this(punten, null);
    }

    private Baan(List<Vec3> punten, @Nullable String naam) {
        List<Vec3> p = new ArrayList<>();
        // (the points as floats from a whole-block origin, like the synced tag, so both sides compute exactly the same, also far out)
        int[] o = punten.isEmpty() ? new int[3] : new int[] {Mth.floor(punten.get(0).x), Mth.floor(punten.get(0).y), Mth.floor(punten.get(0).z)};
        for (Vec3 v : punten) {
            Vec3 f = new Vec3(o[0] + (double) (float) (v.x - o[0]), o[1] + (double) (float) (v.y - o[1]), o[2] + (double) (float) (v.z - o[2]));
            if (p.isEmpty() || p.get(p.size() - 1).distanceToSqr(f) > 1e-4) {
                p.add(f);
            }
        }
        if (p.size() < 2) {
            throw new IllegalArgumentException("a line needs two points");
        }
        int n = p.size(), sub = 12;
        List<double[]> dicht = new ArrayList<>();
        double len = 0;
        Vec3 vorig = null;
        for (int i = 0; i < n - 1; i++) {
            Vec3 p0 = p.get(Math.max(0, i - 1)), p1 = p.get(i), p2 = p.get(i + 1), p3 = p.get(Math.min(n - 1, i + 2));
            double lo = Math.min(p1.y, p2.y), hi = Math.max(p1.y, p2.y);
            for (int k = 0; k < sub; k++) {
                double t = (double) k / sub;
                Vec3 q = new Vec3(cm(p0.x, p1.x, p2.x, p3.x, t), Mth.clamp(cm(p0.y, p1.y, p2.y, p3.y, t), lo, hi), cm(p0.z, p1.z, p2.z, p3.z, t));
                if (vorig != null) {
                    len += q.distanceTo(vorig);
                }
                dicht.add(new double[] {q.x, q.y, q.z, len});
                vorig = q;
            }
        }
        len += p.get(n - 1).distanceTo(vorig);
        dicht.add(new double[] {p.get(n - 1).x, p.get(n - 1).y, p.get(n - 1).z, len});
        lengte = len;
        int m = (int) Math.ceil(len / STAP) + 1;
        xs = new double[m];
        ys = new double[m];
        zs = new double[m];
        int j = 0;
        for (int i = 0; i < m; i++) {
            double s = Math.min(len, i * STAP);
            while (j < dicht.size() - 2 && dicht.get(j + 1)[3] < s) {
                j++;
            }
            double[] a = dicht.get(j), c = dicht.get(j + 1);
            double f = c[3] - a[3] < 1e-9 ? 0 : Mth.clamp((s - a[3]) / (c[3] - a[3]), 0, 1);
            xs[i] = Mth.lerp(f, a[0], c[0]);
            ys[i] = Mth.lerp(f, a[1], c[1]);
            zs[i] = Mth.lerp(f, a[2], c[2]);
        }
        tag = new CompoundTag();
        if (naam != null) {
            tag.putString("naam", naam);
        } else {
            int[] d = new int[n * 3];
            for (int i = 0; i < n; i++) {
                d[i * 3] = Float.floatToIntBits((float) (p.get(i).x - o[0]));
                d[i * 3 + 1] = Float.floatToIntBits((float) (p.get(i).y - o[1]));
                d[i * 3 + 2] = Float.floatToIntBits((float) (p.get(i).z - o[2]));
            }
            tag.putIntArray("o", o);
            tag.putIntArray("p", d);
        }
    }

    private static double cm(double a, double b, double c, double d, double t) {
        return 0.5 * (2 * b + (c - a) * t + (2 * a - 5 * b + 4 * c - d) * t * t + (3 * b - a - 3 * c + d) * t * t * t);
    }

    // ---- both sides ----------------------------------------------------------------------------------------------------------------

    /** A fixed line both sides know. */
    public static void naam(String naam, Supplier<List<Vec3>> punten) {
        NAMEN.put(naam, () -> new Baan(punten.get(), naam));
    }

    @Nullable
    public static Baan vanNaam(String naam) {
        Supplier<Baan> s = NAMEN.get(naam);
        return s == null ? null : GEBOUWD.computeIfAbsent(naam, k -> s.get());
    }

    /** What to sync. */
    public CompoundTag tag() {
        return tag.copy();
    }

    @Nullable
    public static Baan lees(CompoundTag t) {
        String naam = t.getStringOr("naam", "");
        if (!naam.isEmpty()) {
            return vanNaam(naam);
        }
        int[] d = t.getIntArray("p").orElse(new int[0]), o = t.getIntArray("o").orElse(new int[0]);
        if (d.length < 6 || o.length != 3) {
            return null;
        }
        List<Vec3> l = new ArrayList<>();
        for (int i = 0; i + 2 < d.length; i += 3) {
            l.add(new Vec3(o[0] + (double) Float.intBitsToFloat(d[i]), o[1] + (double) Float.intBitsToFloat(d[i + 1]), o[2] + (double) Float.intBitsToFloat(d[i + 2])));
        }
        return new Baan(l);
    }

    // ---- reading it ----------------------------------------------------------------------------------------------------------------

    private double lees(double[] a, double s) {
        double f = Mth.clamp(s, 0, lengte) / STAP;
        int i = Math.min(a.length - 2, (int) f);
        return Mth.lerp(Math.min(1, f - i), a[i], a[i + 1]);
    }

    public Vec3 midden(double s) {
        return new Vec3(lees(xs, s), lees(ys, s), lees(zs, s));
    }

    /** The direction at s (a unit vector, with its slope). */
    public Vec3 richting(double s) {
        double a = Mth.clamp(s - 0.6, 0, lengte), b = Mth.clamp(s + 0.6, 0, lengte);
        if (b - a < 0.1) {
            a = Math.max(0, b - 1.2);
        }
        Vec3 d = midden(b).subtract(midden(a));
        return d.lengthSqr() < 1e-8 ? new Vec3(0, 0, 1) : d.normalize();
    }

    /** "To the right" at s (a horizontal unit vector). */
    public Vec3 rechts(double s) {
        Vec3 t = richting(s);
        Vec3 h = new Vec3(t.x, 0, t.z);
        if (h.lengthSqr() < 1e-8) {
            return new Vec3(1, 0, 0);
        }
        h = h.normalize();
        return new Vec3(-h.z, 0, h.x);
    }

    /** Up (+) or down (-) per block along the line at s. */
    public double helling(double s) {
        double a = Mth.clamp(s - 1, 0, lengte), b = Mth.clamp(s + 1, 0, lengte);
        return b - a < 0.1 ? 0 : (lees(ys, b) - lees(ys, a)) / (b - a);
    }

    /** How much it turns at s (radians per block; + = to the right). */
    public double bocht(double s) {
        Vec3 a = richting(Mth.clamp(s - 1.5, 0, lengte)), b = richting(Mth.clamp(s + 1.5, 0, lengte));
        return Math.asin(Mth.clamp(a.x * b.z - a.z * b.x, -1, 1)) / 3;   // (facing south (+z), a turn to the right goes to west (-x): a.z * -b.x > 0)
    }

    public Vec3 op(double s, double lat) {
        return midden(s).add(rechts(s).scale(lat));
    }

    /** Yaw (Minecraft degrees) of the line at s. */
    public float yaw(double s) {
        Vec3 t = richting(s);
        return (float) Math.toDegrees(Math.atan2(-t.x, t.z));
    }

    /** The s whose middle is nearest to p. */
    public double dichtstbij(Vec3 p) {
        double best = 0, bestD = Double.MAX_VALUE;
        for (int i = 0; i < xs.length; i++) {
            double dx = xs[i] - p.x, dz = zs[i] - p.z, dy = (ys[i] - p.y) * 0.5, d = dx * dx + dz * dz + dy * dy;
            if (d < bestD) {
                bestD = d;
                best = i * STAP;
            }
        }
        return Math.min(best, lengte);
    }
}
