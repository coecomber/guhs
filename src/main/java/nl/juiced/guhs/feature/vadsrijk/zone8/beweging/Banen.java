package nl.juiced.guhs.feature.vadsrijk.zone8.beweging;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.annotation.Nullable;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.zone8.wereld.Z8WereldPlekken;

/**
 * Z8-BEWEGING: the tracks of zone 8 (both sides know them): the zip line and the two slides of Het Gewei, the Lange Baan to the
 * tournament field, and the lane of the garden swans round the swan castle. Data: {@code data/guhs/vadsrijk/z8/banen.json} (made by
 * tools/vadsrijk/zone8/beweging/modellen8.py from what the castles' builders left). {@link Rit} = one trip a player can take.
 */
public final class Banen {
    public enum Soort { KABEL, GLIJ, ZWAAN }

    /** A track: points in the world, the way (blocks) up to each point, closed or not. */
    public static final class Baan {
        public final String id;
        public final Soort soort;
        public final Vec3[] punten;
        final double[] weg;
        public final boolean rond;
        /** Where you get off (a spot id), and the mast tops (Lange Baan). */
        public final String uit;
        public final Vec3[] masten;

        Baan(String id, Soort soort, List<Vec3> p, String uit, List<Vec3> masten) {
            this.id = id;
            this.soort = soort;
            this.rond = soort == Soort.ZWAAN;
            if (rond) {
                p = new ArrayList<>(p);
                p.add(p.get(0));
            }
            this.punten = p.toArray(new Vec3[0]);
            this.uit = uit;
            this.masten = masten.toArray(new Vec3[0]);
            this.weg = new double[punten.length];
            for (int i = 1; i < punten.length; i++) {
                weg[i] = weg[i - 1] + punten[i].distanceTo(punten[i - 1]);
            }
        }

        public double lengte() {
            return weg[weg.length - 1];
        }

        private int vak(double s) {
            int lo = 0, hi = weg.length - 2;
            while (lo < hi) {
                int m = (lo + hi + 1) >>> 1;
                if (weg[m] <= s) {
                    lo = m;
                } else {
                    hi = m - 1;
                }
            }
            return lo;
        }

        private double klem(double s) {
            return rond ? Mth.positiveModulo(s, lengte()) : Mth.clamp(s, 0, lengte());
        }

        /** The spot at arc length s. */
        public Vec3 op(double s) {
            s = klem(s);
            int i = vak(s);
            double l = weg[i + 1] - weg[i];
            return punten[i].lerp(punten[i + 1], l < 1e-6 ? 0 : (s - weg[i]) / l);
        }

        /** The direction at s, smoothed over a few blocks (length 1). */
        public Vec3 richting(double s) {
            double d = soort == Soort.ZWAAN ? 4 : 1.2;
            Vec3 v = rond ? op(s + d).subtract(op(s - d)) : op(Math.min(lengte(), s + d)).subtract(op(Math.max(0, s - d)));
            return v.lengthSqr() < 1e-8 ? new Vec3(1, 0, 0) : v.normalize();
        }

        /** The arc length of the point of the track nearest to (x, z). */
        public double bij(double x, double z) {
            double best = 0, bd = Double.MAX_VALUE;
            for (int i = 0; i < punten.length; i++) {
                double dx = punten[i].x - x, dz = punten[i].z - z, d = dx * dx + dz * dz;
                if (d < bd) {
                    bd = d;
                    best = weg[i];
                }
            }
            return best;
        }
    }

    /** One trip: which track, how fast (blocks/s), where it starts and how far it goes; the rider hangs {@code hang} under the track. */
    public record Rit(String id, Baan baan, double van, double tot, float snel, double hang) {
        public double lengte() {
            return tot - van;
        }
    }

    /** How far the rider hangs under a cable; the cable of the Lange Baan ends this much above the landing. */
    public static final double HANG = 4.3;
    /** The last bit of the Lange Baan goes down over at least this many blocks. */
    static final double DALING = 48;
    /** Swans: the speed of the whole ballet (blocks/s); the rider's swan sails in the gaps between them. */
    public static final float ZWAAN_SNEL = 8f;
    /** How many garden swans (the ballet), and which one is Vier (0-based). */
    public static final int ZWANEN = 12, VIER = 3;

    public static final Map<String, Baan> ALLE = new LinkedHashMap<>();
    public static final List<Rit> RITTEN = new ArrayList<>();
    private static final Map<String, int[]> PLEKKEN = new LinkedHashMap<>();

    static {
        laad();
    }

    private Banen() {
    }

    private static Vec3 v(JsonElement e) {
        JsonArray a = e.getAsJsonArray();
        return new Vec3(a.get(0).getAsDouble(), a.get(1).getAsDouble(), a.get(2).getAsDouble());
    }

    private static void laad() {
        JsonObject j;
        try (InputStream in = Banen.class.getResourceAsStream("/data/guhs/vadsrijk/z8/banen.json")) {
            j = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (Exception e) {
            throw new IllegalStateException("z8 banen.json", e);
        }
        for (Map.Entry<String, JsonElement> e : j.getAsJsonObject("plekken").entrySet()) {
            JsonArray a = e.getValue().getAsJsonArray();
            PLEKKEN.put(e.getKey(), new int[]{a.get(0).getAsInt(), a.get(1).getAsInt(), a.get(2).getAsInt(), a.get(3).getAsInt()});
        }
        for (Map.Entry<String, JsonElement> e : j.getAsJsonObject("banen").entrySet()) {
            JsonObject b = e.getValue().getAsJsonObject();
            List<Vec3> p = new ArrayList<>(), m = new ArrayList<>();
            b.getAsJsonArray("punten").forEach(x -> p.add(v(x)));
            if (b.has("masten")) {
                b.getAsJsonArray("masten").forEach(x -> m.add(v(x)));
            }
            if (e.getKey().equals("lange_baan")) {   // the last bit: from the last mast down to the landing on the field's rim
                BlockPos eind = plek("z8_lange_baan_eind");
                Vec3 laatst = p.get(p.size() - 1);
                if (eind != null && Math.hypot(eind.getX() - laatst.x, eind.getZ() - laatst.z) < 90) {
                    Vec3 doel = Vec3.atBottomCenterOf(eind).add(0, HANG + 0.3, 0);
                    while (p.size() > 2 && Math.hypot(doel.x - laatst.x, doel.z - laatst.z) < DALING) {   // (never straight down)
                        p.remove(p.size() - 1);
                        laatst = p.get(p.size() - 1);
                    }
                    for (int i = 1; i <= 10; i++) {
                        p.add(laatst.lerp(doel, i / 10.0));
                    }
                    m.removeIf(x -> Math.hypot(doel.x - x.x, doel.z - x.z) < DALING);
                }
            }
            ALLE.put(e.getKey(), new Baan(e.getKey(), Soort.valueOf(b.get("soort").getAsString().toUpperCase(java.util.Locale.ROOT)), p, b.get("uit").getAsString(), m));
        }
        rit("vliegbaan_1", 12f);
        rit("vliegbaan_2", 15f);
        rit("vliegbaan_3", 15f);
        rit("lange_baan", 22f);
        Baan z = ALLE.get("rondvaart");
        RITTEN.add(new Rit("zwaan_rond", z, 0, z.lengte() - 4, ZWAAN_SNEL, 0));
        for (int i = 1; i <= 4; i++) {   // board at garden-swan stop i, sail on to the jetty
            int[] t = PLEKKEN.get("z8_tuin_" + i);
            double van = z.bij(t[0] + 0.5, t[2] + 0.5);
            if (z.lengte() - van < 80) {   // (stop 1 lies where the lane starts and ends: a whole round from there)
                van = 0;
            }
            RITTEN.add(new Rit("tuin_" + i, z, van, z.lengte() - 4, ZWAAN_SNEL, 0));
        }
    }

    // z10-verhaal VERZOEK: another zone's one-way track (zone 10's smuggler boat through the Smokkelgeul, Z10Boot). Call it from common
    // mod setup (both sides, same order): BaanZitje sends a trip as its index in RITTEN. Only the id must be new.
    public static synchronized Rit voeg(String id, Soort soort, List<Vec3> punten, String uit, float snel, double hang) {
        Rit al = van(id);
        if (al != null) {
            return al;
        }
        Baan b = new Baan(id, soort, punten, uit, List.of());
        ALLE.put(id, b);
        Rit r = new Rit(id, b, 0, b.lengte(), snel, hang);
        RITTEN.add(r);
        return r;
    }

    private static void rit(String id, float snel) {
        Baan b = ALLE.get(id);
        RITTEN.add(new Rit(id, b, 0, b.lengte(), snel, b.soort == Soort.KABEL ? HANG : -0.25));
    }

    @Nullable
    public static Rit van(String id) {
        for (Rit r : RITTEN) {
            if (r.id().equals(id)) {
                return r;
            }
        }
        return null;
    }

    /** A spot of this slice: the builder's own anchor (exact), else the zone's spot list. */
    @Nullable
    public static BlockPos plek(String id) {
        if (Z8WereldPlekken.GEBOUWD && Z8WereldPlekken.plek(id) != null) {
            return Z8WereldPlekken.plek(id);
        }
        int[] p = PLEKKEN.get(id);
        return p != null ? new BlockPos(p[0], p[1], p[2]) : Z8WereldPlekken.plek(id);
    }

    /** Which way a player looks at that spot (0 when unknown). */
    public static float yaw(String id) {
        int[] p = PLEKKEN.get(id);
        return p == null ? 0 : p[3];
    }

    // ---- the trip's clock ----------------------------------------------------------------------------------------------------------

    /** Seconds to speed up and to slow down. */
    static final float AANLOOP = 2f;

    public static float duur(double l, float v) {
        return (float) (l / v + Math.min(AANLOOP, l / v));
    }

    /** The distance after t seconds (speed up, cruise, slow down). */
    public static double afstand(double l, float v, float t) {
        double a = Math.min(AANLOOP, l / v), duur = l / v + a, acc = v / Math.max(0.01, a);
        if (t <= 0) {
            return 0;
        }
        if (t >= duur) {
            return l;
        }
        if (t < a) {
            return 0.5 * acc * t * t;
        }
        if (t > duur - a) {
            double r = duur - t;
            return l - 0.5 * acc * r * r;
        }
        return 0.5 * v * a + v * (t - a);
    }

    // ---- the ballet ----------------------------------------------------------------------------------------------------------------

    /** Where garden swan i is at game time t (ticks), as an arc length on the lane. */
    public static double zwaan(int i, double ticks) {
        Baan b = ALLE.get("rondvaart");
        return Mth.positiveModulo(ticks / 20.0 * ZWAAN_SNEL + b.lengte() * i / ZWANEN, b.lengte());
    }

    /** How far a starting swan stays from the one behind it and the one in front (blocks). */
    static final double RUIMTE_ACHTER = 32, RUIMTE_VOOR = 22;

    /** How many ticks to wait from now so a swan that leaves at arc length s has room behind and in front of it in the ballet. */
    public static int wachttijd(double s, long nu) {
        double gat = ALLE.get("rondvaart").lengte() / ZWANEN;
        double voor = Mth.positiveModulo(s - zwaan(0, nu), gat);   // (the swan that comes next is this far behind the spot)
        double wacht = voor < RUIMTE_ACHTER ? voor + RUIMTE_VOOR : gat - voor < RUIMTE_VOOR ? RUIMTE_VOOR - (gat - voor) : 0;
        return (int) Math.ceil(wacht / ZWAAN_SNEL * 20);
    }
}
