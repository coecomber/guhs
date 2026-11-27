package nl.juiced.guhs.feature.vadsrijk.contra.schip;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec2;

/**
 * VW-SCHIP: the Vadsschip's trip, computed once from its waypoints and then only looked up, so server and every client put the
 * ship at exactly the same spot for the same world time (no position packets needed, nothing to drift).
 * <ol>
 *   <li>horn at second 0, cast off at {@link #VERTREK};</li>
 *   <li>forward along the waypoints out to the last one at the edge of the sea, a wide U-turn to starboard, and back along the
 *   same line (a bit to the side) to the first waypoint: one smooth spline, speeding up and slowing down at the ends;</li>
 *   <li>turn round on the spot ({@link #DRAAI} s);</li>
 *   <li>back into the berth stern first (slowly), so it lies bow-out again. Horn when it is in.</li>
 * </ol>
 * Offsets are in world axes from the anchor (the middle of the berth); yaw is Minecraft's (0 = +z, 90 = -x).
 */
public final class Vaarroute {
    /** Seconds from the horn to casting off; cruise speed (blocks/s); turning time; going astern (blocks/s); sample step (s). */
    public static final float VERTREK = 4f, VAART = 5f, DRAAI = 12f, ACHTERUIT = 1.5f, STAP = 0.25f;
    private static final float AANLOOP = 6f, KEER_STRAAL = 16f;

    /** Where the ship is: offset from the anchor, yaw, at the berth or not, speed along its heading (negative = astern). */
    public record Stand(double x, double z, float yaw, boolean aanLig, float vaart) {
    }

    private final float[] xs, zs, yaws, vaarten;
    /** Length of the trip (s), from casting off until it lies still again. */
    public final float duur;
    public final float ligYaw;

    public Vaarroute(List<Vec2> punten) {
        Vec2 p0 = punten.get(0), p1 = punten.get(1);
        ligYaw = yaw(p1.x - p0.x, p1.y - p0.y);
        // 1. the forward spline: out, U-turn, back (shifted to starboard, tapering to the first waypoint)
        List<double[]> ctrl = new ArrayList<>();
        int n = punten.size() - 1;
        for (Vec2 p : punten) {
            ctrl.add(new double[]{p.x, p.y});
        }
        Vec2 pn = punten.get(n), pv = punten.get(n - 1);
        double dx = pn.x - pv.x, dz = pn.y - pv.y, dl = Math.sqrt(dx * dx + dz * dz);
        dx /= dl;
        dz /= dl;
        double rx = -dz, rz = dx;   // starboard
        double cx = pn.x + rx * KEER_STRAAL, cz = pn.y + rz * KEER_STRAAL;
        for (int i = 1; i < 8; i++) {
            double f = Math.PI * i / 8;
            ctrl.add(new double[]{cx - rx * KEER_STRAAL * Math.cos(f) + dx * KEER_STRAAL * Math.sin(f),
                    cz - rz * KEER_STRAAL * Math.cos(f) + dz * KEER_STRAAL * Math.sin(f)});
        }
        for (int i = n; i >= 1; i--) {
            double taper = n <= 1 ? 0 : (i - 1) / (double) (n - 1);
            Vec2 p = punten.get(i);
            ctrl.add(new double[]{p.x + rx * 2 * KEER_STRAAL * taper, p.y + rz * 2 * KEER_STRAAL * taper});
        }
        List<double[]> lijn = spline(ctrl);
        double[] cum = new double[lijn.size()];
        for (int i = 1; i < lijn.size(); i++) {
            cum[i] = cum[i - 1] + Math.hypot(lijn.get(i)[0] - lijn.get(i - 1)[0], lijn.get(i)[1] - lijn.get(i - 1)[1]);
        }
        double lengte = cum[cum.length - 1];
        float ta = (float) (lengte / VAART) + AANLOOP;
        // 3. astern from the first waypoint into the berth
        double terug = Math.hypot(p1.x - p0.x, p1.y - p0.y);
        float tc = (float) (terug / ACHTERUIT) + 4f;
        duur = ta + DRAAI + tc;
        int m = (int) Math.ceil(duur / STAP) + 2;
        xs = new float[m];
        zs = new float[m];
        yaws = new float[m];
        vaarten = new float[m];
        float eindYaw = ligYaw + 180;
        for (int k = 0; k < m; k++) {
            float t = k * STAP;
            if (t <= ta) {
                double s = afstand(t, ta, lengte);
                int i = zoek(cum, s);
                double f = i + 1 < cum.length && cum[i + 1] > cum[i] ? (s - cum[i]) / (cum[i + 1] - cum[i]) : 0;
                double[] a = lijn.get(i), b = lijn.get(Math.min(i + 1, lijn.size() - 1));
                xs[k] = (float) (a[0] + (b[0] - a[0]) * f);
                zs[k] = (float) (a[1] + (b[1] - a[1]) * f);
                int j = Math.min(i + 1, lijn.size() - 1), h = Math.max(0, j - 1);
                yaws[k] = j == h ? ligYaw : yaw(lijn.get(j)[0] - lijn.get(h)[0], lijn.get(j)[1] - lijn.get(h)[1]);
                eindYaw = yaws[k];
            } else if (t <= ta + DRAAI) {
                float f = zacht((t - ta) / DRAAI);
                float slag = Mth.wrapDegrees(ligYaw - eindYaw);
                if (Math.abs(slag) > 175) {
                    slag = 180;   // (half a turn: always the same way round)
                }
                xs[k] = p1.x;
                zs[k] = p1.y;
                yaws[k] = eindYaw + slag * f;
            } else {
                float f = zacht(Math.min(1, (t - ta - DRAAI) / tc));
                xs[k] = (float) (p1.x + (p0.x - p1.x) * f);
                zs[k] = (float) (p1.y + (p0.y - p1.y) * f);
                yaws[k] = ligYaw;
            }
        }
        for (int k = 0; k < m; k++) {
            int a = Math.max(0, k - 1), b = Math.min(m - 1, k + 1);
            float vx = (xs[b] - xs[a]) / ((b - a) * STAP), vz = (zs[b] - zs[a]) / ((b - a) * STAP);
            float sp = (float) Math.sqrt(vx * vx + vz * vz);
            double hx = -Math.sin(Math.toRadians(yaws[k])), hz = Math.cos(Math.toRadians(yaws[k]));
            vaarten[k] = (float) (vx * hx + vz * hz) >= 0 ? sp : -sp;
        }
        // (unwrap the yaws so the interpolation never spins the long way round)
        for (int k = 1; k < m; k++) {
            yaws[k] = yaws[k - 1] + Mth.wrapDegrees(yaws[k] - yaws[k - 1]);
        }
    }

    /** The trapezoid speed profile: distance covered after t seconds of a trip of {@code totaal} seconds and length L. */
    private static double afstand(float t, float totaal, double l) {
        double v = l / (totaal - AANLOOP), a = v / AANLOOP;
        if (t < AANLOOP) {
            return a * t * t / 2;
        }
        if (t > totaal - AANLOOP) {
            double r = totaal - t;
            return l - a * r * r / 2;
        }
        return v * AANLOOP / 2 + v * (t - AANLOOP);
    }

    private static int zoek(double[] cum, double s) {
        int lo = 0, hi = cum.length - 1;
        while (lo < hi - 1) {
            int mid = (lo + hi) >>> 1;
            if (cum[mid] <= s) {
                lo = mid;
            } else {
                hi = mid;
            }
        }
        return lo;
    }

    /** Catmull-Rom through the points, 12 samples per segment. */
    private static List<double[]> spline(List<double[]> p) {
        List<double[]> uit = new ArrayList<>();
        int n = p.size();
        for (int i = 0; i < n - 1; i++) {
            double[] a = p.get(Math.max(0, i - 1)), b = p.get(i), c = p.get(i + 1), d = p.get(Math.min(n - 1, i + 2));
            for (int s = 0; s < 12; s++) {
                double t = s / 12.0, t2 = t * t, t3 = t2 * t;
                double[] q = new double[2];
                for (int k = 0; k < 2; k++) {
                    q[k] = 0.5 * (2 * b[k] + (-a[k] + c[k]) * t + (2 * a[k] - 5 * b[k] + 4 * c[k] - d[k]) * t2 + (-a[k] + 3 * b[k] - 3 * c[k] + d[k]) * t3);
                }
                uit.add(q);
            }
        }
        uit.add(p.get(n - 1));
        return uit;
    }

    static float yaw(double dx, double dz) {
        return (float) Math.toDegrees(Math.atan2(-dx, dz));
    }

    private static float zacht(float x) {
        x = Math.max(0, Math.min(1, x));
        return x * x * (3 - 2 * x);
    }

    /** The ship at {@code t} seconds after the horn (outside the trip: at the berth). */
    public Stand stand(float t) {
        float r = t - VERTREK;
        if (r <= 0 || r >= duur) {
            return new Stand(0, 0, ligYaw, true, 0);
        }
        float k = r / STAP;
        int i = Math.min((int) k, xs.length - 2);
        float f = k - i;
        return new Stand(xs[i] + (xs[i + 1] - xs[i]) * f, zs[i] + (zs[i + 1] - zs[i]) * f, yaws[i] + (yaws[i + 1] - yaws[i]) * f, false,
                vaarten[i] + (vaarten[i + 1] - vaarten[i]) * f);
    }
}
