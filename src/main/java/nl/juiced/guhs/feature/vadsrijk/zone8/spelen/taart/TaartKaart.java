package nl.juiced.guhs.feature.vadsrijk.zone8.spelen.taart;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.PriorityQueue;

import net.minecraft.world.phys.Vec3;

/**
 * The giant cake as the knights walk it (pure): polar, relative to the middle of the dish floor. Four rings (the dish and three layers)
 * and the waffle stairs between them, with exactly the numbers of tools/vadsrijk/zone8/veld.py ({@code reuzentaart}: layers of radius
 * 17 / 11.9 / 6.8, tops 5 / 9 / 13 up, 4 + 4 + 2 spiral stairs of half steps). Bots walk along the edges, so they can't get stuck.
 */
public final class TaartKaart {
    /** Ring radius and height per floor: the dish, layer 1, layer 2, the top. */
    public static final double[] RING = {21.3, 15.15, 10.15, 4.9};
    public static final double[] HOOGTE = {0, 5, 9, 13};
    /** The layers' own radius (the edge you fall off). */
    public static final double[] RAND = {17, 11.9, 6.8};
    /** How far up a staircase they go before they step onto the layer. */
    private static final double OP = 0.97;
    private static final int[] PUNTEN = {6, 10, 8, 4};
    private static final double[] FASE = {.3, .25, .2, .75};
    public static final double SCHOTEL_MIN = 19.8, SCHOTEL_MAX = 24.5;

    /** A spot: radius, angle (atan2(dz, dx)), height above the dish, the floor (0..3; a stair foot counts as the floor below). */
    public record Punt(int id, double r, double a, double y, int laag, boolean trap) {
        public Vec3 bij(Vec3 midden) {
            return midden.add(r * Math.cos(a), y, r * Math.sin(a));
        }
    }

    /** A piece of path: over {@code da} radians (signed) and from one radius/height to the other. */
    public record Kant(int van, int naar, double da, double lengte) {
    }

    /** A staircase: outside layer i, start angle, arc, from / to height. */
    public record Trap(double r, double a0, double boog, double y0, double y1, int laag) {
    }

    public static final List<Trap> TRAPPEN = trappen();
    public static final List<Punt> PUNT = new ArrayList<>();
    private static final List<List<Kant>> KANTEN = new ArrayList<>();
    /** The plain ring spots per floor (where bots like to be). */
    public static final List<List<Integer>> RINGPUNTEN = new ArrayList<>();

    static {
        bouw();
    }

    private TaartKaart() {
    }

    private static List<Trap> trappen() {
        List<Trap> l = new ArrayList<>();
        for (int i = 0; i < 3; i++) {
            double h = HOOGTE[i + 1] - HOOGTE[i];
            int n = i < 2 ? 4 : 2;
            double boog = (h * 2 + 2) * 1.35 / (RAND[i] + 1.5);
            for (int k = 0; k < n; k++) {
                l.add(new Trap(RAND[i] + 1.25, norm(.9 + i * .9 + k * 2 * Math.PI / n), boog, HOOGTE[i], HOOGTE[i + 1], i));
            }
        }
        return Collections.unmodifiableList(l);
    }

    static double norm(double a) {
        a %= 2 * Math.PI;
        return a < 0 ? a + 2 * Math.PI : a;
    }

    /** The signed shortest way round from a to b. */
    static double draai(double a, double b) {
        double d = norm(b - a);
        return d > Math.PI ? d - 2 * Math.PI : d;
    }

    private static int punt(double r, double a, double y, int laag, boolean trap) {
        PUNT.add(new Punt(PUNT.size(), r, norm(a), y, laag, trap));
        KANTEN.add(new ArrayList<>());
        return PUNT.size() - 1;
    }

    private static void kant(int a, int b, double da) {
        Punt p = PUNT.get(a), q = PUNT.get(b);
        double l = Math.sqrt(Math.pow(da * (p.r + q.r) / 2, 2) + Math.pow(q.r - p.r, 2) + Math.pow(q.y - p.y, 2));
        KANTEN.get(a).add(new Kant(a, b, da, l));
        KANTEN.get(b).add(new Kant(b, a, -da, l));
    }

    private static void bouw() {
        List<List<Integer>> ring = new ArrayList<>();
        for (int l = 0; l < 4; l++) {
            List<Integer> eigen = new ArrayList<>();
            for (int k = 0; k < PUNTEN[l]; k++) {
                eigen.add(punt(RING[l], FASE[l] + k * 2 * Math.PI / PUNTEN[l], HOOGTE[l], l, false));
            }
            RINGPUNTEN.add(List.copyOf(eigen));
            ring.add(new ArrayList<>(eigen));
        }
        for (Trap t : TRAPPEN) {
            int voet = punt(t.r, t.a0, t.y0, t.laag, true), top = punt(t.r, t.a0 + t.boog * OP, t.y1 - 0.5, t.laag + 1, true);
            kant(voet, top, t.boog * OP);
            int rv = punt(RING[t.laag], t.a0, t.y0, t.laag, false), rt = punt(RING[t.laag + 1], t.a0 + t.boog * OP, t.y1, t.laag + 1, false);
            ring.get(t.laag).add(rv);
            ring.get(t.laag + 1).add(rt);
            kant(rv, voet, 0);
            kant(top, rt, 0);
        }
        for (List<Integer> r : ring) {
            r.sort((x, y) -> Double.compare(PUNT.get(x).a, PUNT.get(y).a));
            for (int i = 0; i < r.size(); i++) {
                int x = r.get(i), y = r.get((i + 1) % r.size());
                kant(x, y, norm(PUNT.get(y).a - PUNT.get(x).a));
            }
        }
    }

    public static List<Kant> kanten(int punt) {
        return KANTEN.get(punt);
    }

    /** The shortest way between two spots (the edges in order; empty = already there). Every pair is connected. */
    public static List<Kant> weg(int van, int naar) {
        double[] d = new double[PUNT.size()];
        Kant[] via = new Kant[PUNT.size()];
        Arrays.fill(d, 1e9);
        d[van] = 0;
        PriorityQueue<double[]> q = new PriorityQueue<>((x, y) -> Double.compare(x[0], y[0]));
        q.add(new double[] {0, van});
        while (!q.isEmpty()) {
            double[] t = q.poll();
            int n = (int) t[1];
            if (t[0] > d[n]) {
                continue;
            }
            for (Kant k : KANTEN.get(n)) {
                double nd = d[n] + k.lengte;
                if (nd < d[k.naar]) {
                    d[k.naar] = nd;
                    via[k.naar] = k;
                    q.add(new double[] {nd, k.naar});
                }
            }
        }
        List<Kant> l = new ArrayList<>();
        for (int n = naar; n != van && via[n] != null; n = via[n].van) {
            l.add(via[n]);
        }
        Collections.reverse(l);
        return l;
    }

    /** The place a fraction f (0..1) along an edge. */
    public static Vec3 op(Kant k, double f, Vec3 midden) {
        Punt p = PUNT.get(k.van), q = PUNT.get(k.naar);
        double a = p.a + k.da * f, r = p.r + (q.r - p.r) * f, y = p.y + (q.y - p.y) * f;
        if (p.trap && q.trap) {
            double laag = Math.min(p.y, q.y), hoog = Math.max(p.y, q.y) + 0.5, deel = p.y < q.y ? f : 1 - f;
            y = Math.floor((laag + (hoog - laag) * deel * OP) * 2 + 1e-6) / 2;   // (half steps, exactly as the stairs are built)
        }
        return midden.add(r * Math.cos(a), y, r * Math.sin(a));
    }

    /** Which floor someone stands on (0 dish/outside .. 3 top), by place relative to the middle. */
    public static int laag(double dx, double dy, double dz) {
        double r = Math.sqrt(dx * dx + dz * dz);
        for (int l = 3; l >= 1; l--) {
            if (dy > HOOGTE[l] - 0.6 && r <= RAND[l - 1] + 0.4) {
                return l;
            }
        }
        return 0;
    }

    /** On the rim of the dish where the fresh pies are? */
    public static boolean schotel(double dx, double dy, double dz) {
        double r = Math.sqrt(dx * dx + dz * dz);
        return Math.abs(dy) < 2 && r >= SCHOTEL_MIN && r <= SCHOTEL_MAX;
    }

    /** The team's start (0..3) beside the dish. */
    public static Vec3 start(int team, int k, Vec3 midden) {
        double a = Math.PI / 4 + team * Math.PI / 2 + (k - 1) * 0.09;
        return midden.add(23.6 * Math.cos(a), 0, 23.6 * Math.sin(a));
    }

    /** The ring spot of a floor nearest to an angle. */
    public static int dichtst(int laag, double a) {
        int beste = RINGPUNTEN.get(laag).get(0);
        for (int p : RINGPUNTEN.get(laag)) {
            if (Math.abs(draai(PUNT.get(p).a, a)) < Math.abs(draai(PUNT.get(beste).a, a))) {
                beste = p;
            }
        }
        return beste;
    }
}
