package nl.juiced.guhs.feature.vadsrijk.zone10.kerker;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import static nl.juiced.guhs.feature.vadsrijk.zone10.kerker.Z10KerkerPlekken.*;

/**
 * The three rides of De Diepe Mijn (BOUWPLAN10 8.3: like zone 8's Banen, but the mine's own: both sides compute the same spot from the
 * start time, so a seat glides): {@link #TRECHTER} the big lorrie round the pillar of De Lorrietrechter (from the station, y 26, to the
 * bottom, y 17; it hops over the hole in the shelf), {@link #EMMER} the bucket down the shaft of the emmerlift and through the tunnel to
 * the foot of Het Diepste Gat, {@link #KOOI} the liftkooi up its shaft (then to the ploughhouse). The same numbers as diepemijn.py spoor().
 */
public final class MijnBanen {
    public static final int TRECHTER = 0, EMMER = 1, KOOI = 2, AFDAAL = 3;
    public static final String[] NAMEN = {"trechter", "emmer", "kooi", "afdaal"};
    /** Blocks per second, and the run-up (s) to full speed (the descent from Schacht Nul is slow: it goes "very deep", then the copy). */
    public static final float[] SNEL = {7f, 3f, 4.5f, 2.2f};
    static final float AANLOOP = 1.2f;
    private static final Baan[] BANEN = {trechter(), emmer(), kooi(), afdaal()};

    /** A track: its points and the way up to each. */
    public static final class Baan {
        final Vec3[] punten;
        final double[] weg;

        Baan(List<Vec3> p) {
            punten = p.toArray(new Vec3[0]);
            weg = new double[punten.length];
            for (int i = 1; i < punten.length; i++) {
                weg[i] = weg[i - 1] + punten[i].distanceTo(punten[i - 1]);
            }
        }

        public double lengte() {
            return weg[weg.length - 1];
        }

        public Vec3 op(double s) {
            s = Mth.clamp(s, 0, lengte());
            int lo = 0, hi = weg.length - 2;
            while (lo < hi) {
                int m = (lo + hi + 1) >>> 1;
                if (weg[m] <= s) {
                    lo = m;
                } else {
                    hi = m - 1;
                }
            }
            double l = weg[lo + 1] - weg[lo];
            return punten[lo].lerp(punten[lo + 1], l < 1e-6 ? 0 : (s - weg[lo]) / l);
        }

        /** The direction at s (length 1). */
        public Vec3 richting(double s) {
            Vec3 v = op(Math.min(lengte(), s + 1)).subtract(op(Math.max(0, s - 1)));
            return v.lengthSqr() < 1e-8 ? new Vec3(1, 0, 0) : v.normalize();
        }

        public Vec3 eind() {
            return punten[punten.length - 1];
        }

        public Vec3 begin() {
            return punten[0];
        }
    }

    private MijnBanen() {
    }

    public static Baan baan(int i) {
        return BANEN[Math.floorMod(i, BANEN.length)];
    }

    /** How long (s) a trip of this length takes. */
    public static float duur(int i) {
        float v = SNEL[Math.floorMod(i, SNEL.length)];
        return (float) (baan(i).lengte() / v + AANLOOP / 2);
    }

    /** The way after t seconds (a soft start). */
    public static double afstand(int i, float t) {
        float v = SNEL[Math.floorMod(i, SNEL.length)];
        if (t <= 0) {
            return 0;
        }
        double s = t < AANLOOP ? v * t * t / (2 * AANLOOP) : v * (t - AANLOOP / 2);
        return Math.min(baan(i).lengte(), s);
    }

    private static Baan trechter() {
        List<Vec3> p = new ArrayList<>();
        double x0 = STATION.getX() + .5;
        for (int i = 0; i < 7; i++) {
            p.add(new Vec3(x0 + i * (TR_X - TR_SPOOR - x0) / 6, TR_BOVEN, TR_Z));
        }
        int n = 160;
        double tot = TR_DRAAI * 2 * Math.PI;
        for (int i = 1; i <= n; i++) {
            double f = (double) i / n, a = Math.PI - f * tot, y = TR_BOVEN - (TR_BOVEN - TR_ONDER) * f;
            if (f > 0.55 && f < 0.62) {
                double g = (f - 0.55) / 0.07;
                y += 1.6 * 4 * g * (1 - g);
            }
            p.add(new Vec3(TR_X + TR_SPOOR * Math.cos(a), y, TR_Z + TR_SPOOR * Math.sin(a)));
        }
        Vec3 e = p.get(p.size() - 1);
        for (int i = 1; i <= 4; i++) {
            p.add(new Vec3(e.x + (TR_X - e.x) * i / 4, TR_ONDER, e.z + (TR_Z - 9 + 1.5 - e.z) * i / 4));
        }
        return new Baan(p);
    }

    private static Baan emmer() {
        double x = SCHACHT_X + .5, z = SCHACHT_Z + .5;
        return new Baan(List.of(new Vec3(x, SCHACHT_Y2 + 1.2, z), new Vec3(x, SCHACHT_Y2, z), new Vec3(x, SCHACHT_Y1 + 0.05, z), new Vec3(x + 1.5, SCHACHT_Y1, z),
                new Vec3(CHECKPOINTS.get(4).getX() + .5, SCHACHT_Y1, z)));
    }

    /** Schacht Nul: from the cage's grate down the dark shaft (y 34 > 21); at the end the rider is put in the copy. */
    private static Baan afdaal() {
        double x = KOOI_BOVEN.getX() + .5, z = KOOI_BOVEN.getZ() + .5;
        return new Baan(List.of(new Vec3(x, KOOI_BOVEN.getY() + 0.05, z), new Vec3(x, KOOI_BOVEN.getY() - 1, z), new Vec3(x, MIN_Y + 1.2, z)));
    }

    private static Baan kooi() {
        double x = Z10KerkerPlekken.KOOI.getX() + .5, z = Z10KerkerPlekken.KOOI.getZ() + .5;
        return new Baan(List.of(new Vec3(x, 2.05, z), new Vec3(x, 3, z), new Vec3(x, KOOI_TOP - 1, z), new Vec3(x, KOOI_TOP, z)));
    }
}
