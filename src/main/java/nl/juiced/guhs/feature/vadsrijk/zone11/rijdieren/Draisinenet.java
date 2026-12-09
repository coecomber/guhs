package nl.juiced.guhs.feature.vadsrijk.zone11.rijdieren;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.annotation.Nullable;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.zone11.Z11Ids;

/**
 * Zone 11, slice rijden: the draisine net over the Vadsleidingen (BOUWPLAN11 2.2, BESLOTEN B8; De Bloeiwegen). Both sides know it (pure data).
 * <ul>
 *   <li>the DATA is the land slices': {@code data/guhs/vadsrijk/zone11/plekken/land.json} (+ land1..4: {@link #samen}), key {@code leidingen} (per pipe the rail polyline
 *       {@code spoor} [x, y, z] at rail level, the rail ends {@code stops}, the crossing stairs {@code trappen} and the slab ramps
 *       {@code hellingen}); while that file has no pipes (before the merge of 126-z11-land) the provisional snapshot
 *       {@code data/guhs/vadsrijk/zone11/rijdieren/draisinenet.json} (tools/features/z11rijdieren/maak_net.py);</li>
 *   <li>a pipe goes through the walls with a closed grille (BOUWPLAN11 2.6): its rails stop on both sides of every wall, so each pipe is cut
 *       into one {@link Baan} per ring (a gap in the polyline = a wall), and a draisine never gets past a wall: at an end it stops on a
 *       turntable;</li>
 *   <li>{@link Halte}: where you get on and off (the ramps at the camps and the stations, and the crossing stairs);</li>
 *   <li>{@link Wissel}: where two tracks meet or cross (a pipe that ends on another at a pump station): A/D picks the branch.</li>
 * </ul>
 */
public final class Draisinenet {
    /** A gap this long in a pipe's polyline is a wall (the rails stop a few cells before each wall face). */
    static final double MUUR_GAT = 8;
    /** A halte belongs to the track that passes within this many blocks; a wissel is where two tracks come this close. */
    static final double HALTE_BIJ = 3.5, WISSEL_BIJ = 3.0;

    /** One track: a pipe within one ring (between two walls, or between the pipe's start and a wall). */
    public static final class Baan {
        public final String id, buis;
        public final int ring, nr;
        public final Vec3[] punten;
        final double[] weg;

        Baan(String id, String buis, int ring, int nr, List<Vec3> p) {
            this.id = id;
            this.buis = buis;
            this.ring = ring;
            this.nr = nr;
            this.punten = p.toArray(new Vec3[0]);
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
            return Math.max(0, lo);
        }

        /** The spot on the rails at arc length s (clamped to the track). */
        public Vec3 op(double s) {
            s = Mth.clamp(s, 0, lengte());
            int i = vak(s);
            double l = weg[i + 1] - weg[i];
            return punten[i].lerp(punten[i + 1], l < 1e-6 ? 0 : (s - weg[i]) / l);
        }

        /** The direction toward growing s at s, flat and smoothed over a few blocks (length 1). */
        public Vec3 richting(double s) {
            Vec3 v = op(Math.min(lengte(), s + 2.5)).subtract(op(Math.max(0, s - 2.5)));
            v = new Vec3(v.x, 0, v.z);
            return v.lengthSqr() < 1e-8 ? new Vec3(1, 0, 0) : v.normalize();
        }

        /** The arc length of the point of the track nearest to x/y/z (projected on every piece). */
        public double bij(double x, double y, double z) {
            double best = 0, bd = Double.MAX_VALUE;
            for (int i = 0; i + 1 < punten.length; i++) {
                Vec3 a = punten[i], b = punten[i + 1];
                double dx = b.x - a.x, dz = b.z - a.z, l2 = dx * dx + dz * dz;
                double t = l2 < 1e-9 ? 0 : Mth.clamp(((x - a.x) * dx + (z - a.z) * dz) / l2, 0, 1);
                double px = a.x + dx * t, pz = a.z + dz * t, py = a.y + (b.y - a.y) * t;
                double d = (px - x) * (px - x) + (pz - z) * (pz - z) + 0.25 * (py - y) * (py - y);
                if (d < bd) {
                    bd = d;
                    best = weg[i] + (weg[i + 1] - weg[i]) * t;   // (arc length is 3D: a ramp counts its climb)
                }
            }
            return best;
        }

        /** Flat distance from x/z to the track. */
        public double afstand(double x, double y, double z) {
            Vec3 p = op(bij(x, y, z));
            return Math.hypot(p.x - x, p.z - z);
        }

        public Vec3 begin() {
            return punten[0];
        }

        public Vec3 eind() {
            return punten[punten.length - 1];
        }

        @Override
        public String toString() {
            return id;
        }
    }

    /** A place to get on and off: {@code helling} (a slab ramp at a camp or station) or {@code trap} (a crossing stair), on track {@code baan}. */
    public record Halte(String id, String soort, Baan baan, double s) {
        public Vec3 plek() {
            return baan.op(s);
        }
    }

    /** Two tracks meet: point {@code sa} of track a is point {@code sb} of track b. */
    public record Wissel(Baan a, double sa, Baan b, double sb) {
    }

    public static final List<Baan> BANEN;
    public static final List<Halte> HALTES;
    public static final List<Wissel> WISSELS;
    /** Where the net came from: "land" (land.json) or "voorlopig" (the snapshot). */
    public static final String BRON;

    static {
        List<Baan> banen = new ArrayList<>();
        List<Halte> haltes = new ArrayList<>();
        String bron = "voorlopig";
        JsonObject lei = samen();
        if (lei != null) {
            bron = "land";
        } else {
            lei = leidingen("/data/guhs/vadsrijk/zone11/rijdieren/draisinenet.json");
        }
        if (lei != null) {
            for (Map.Entry<String, JsonElement> e : lei.entrySet()) {
                JsonObject o = e.getValue().getAsJsonObject();
                List<Baan> eigen = knip(e.getKey(), o.getAsJsonArray("spoor"));
                banen.addAll(eigen);
                for (String sleutel : new String[] {"hellingen", "trappen"}) {
                    if (o.has(sleutel)) {
                        for (JsonElement h : o.getAsJsonArray(sleutel)) {
                            JsonArray a = h.getAsJsonArray();
                            String naam = a.get(0).getAsString();
                            double x = a.get(1).getAsDouble() + 0.5, y = a.get(2).getAsDouble(), z = a.get(3).getAsDouble() + 0.5;
                            Baan best = null;
                            double bd = HALTE_BIJ;
                            for (Baan b : eigen) {
                                double d = b.afstand(x, y, z);
                                if (d <= bd) {
                                    bd = d;
                                    best = b;
                                }
                            }
                            if (best != null) {
                                haltes.add(new Halte(naam + "@" + best.id, naam.startsWith("helling") ? "helling" : "trap", best, best.bij(x, y, z)));
                            }
                        }
                    }
                }
            }
        }
        BANEN = List.copyOf(banen);
        HALTES = List.copyOf(haltes);
        WISSELS = List.copyOf(wissels(banen));
        BRON = bron;
    }

    private Draisinenet() {
    }

    /**
     * The pipes of every land source together: the first source with a {@code spoor} for a pipe gives its rails (a later one with a
     * non-empty {@code spoor} replaces them), {@code hellingen} and {@code trappen} of every source add up (land3's ramp at De Kleurkelder,
     * land4's stop at Kamp Laatste Tree). Null when no source has any rails (then the provisional snapshot).
     */
    @Nullable
    static JsonObject samen() {
        JsonObject uit = new JsonObject();
        for (String b : List.of("land", "land1", "land2", "land3", "land4")) {   // (Z11WereldPlekken's reading order)
            JsonObject l = leidingen("/data/guhs/vadsrijk/zone11/plekken/" + b + ".json");
            if (l == null) {
                continue;
            }
            for (Map.Entry<String, JsonElement> e : l.entrySet()) {
                if (!e.getValue().isJsonObject()) {
                    continue;
                }
                JsonObject o = e.getValue().getAsJsonObject();
                JsonObject doel = uit.has(e.getKey()) ? uit.getAsJsonObject(e.getKey()) : new JsonObject();
                if (o.has("spoor") && o.get("spoor").isJsonArray() && !o.getAsJsonArray("spoor").isEmpty()) {
                    doel.add("spoor", o.getAsJsonArray("spoor"));
                }
                for (String k : new String[] {"hellingen", "trappen"}) {
                    if (o.has(k) && o.get(k).isJsonArray()) {
                        JsonArray a = doel.has(k) ? doel.getAsJsonArray(k) : new JsonArray();
                        a.addAll(o.getAsJsonArray(k));
                        doel.add(k, a);
                    }
                }
                uit.add(e.getKey(), doel);
            }
        }
        JsonObject echt = new JsonObject();
        for (Map.Entry<String, JsonElement> e : uit.entrySet()) {
            if (e.getValue().getAsJsonObject().has("spoor")) {
                echt.add(e.getKey(), e.getValue());
            }
        }
        return echt.isEmpty() ? null : echt;
    }

    @Nullable
    private static JsonObject leidingen(String pad) {
        try (InputStream in = Draisinenet.class.getResourceAsStream(pad)) {
            if (in == null) {
                return null;
            }
            JsonObject j = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            return j.has("leidingen") && j.get("leidingen").isJsonObject() && !j.getAsJsonObject("leidingen").isEmpty() ? j.getAsJsonObject("leidingen") : null;
        } catch (Exception ex) {
            com.mojang.logging.LogUtils.getLogger().error("zone11 draisinenet: {}", pad, ex);
            return null;
        }
    }

    /** A pipe's polyline cut at every wall gap into tracks (one per ring; tiny pieces dropped). */
    static List<Baan> knip(String buis, JsonArray spoor) {
        List<List<Vec3>> stukken = new ArrayList<>();
        List<Vec3> nu = new ArrayList<>();
        Vec3 vorig = null;
        for (JsonElement e : spoor) {
            JsonArray a = e.getAsJsonArray();
            Vec3 p = new Vec3(a.get(0).getAsDouble() + 0.5, a.get(1).getAsDouble(), a.get(2).getAsDouble() + 0.5);
            if (dicht(p)) {
                vorig = null;   // (over De Grauwe Kammen: shut for everyone, so no track there either)
                if (!nu.isEmpty()) {
                    stukken.add(nu);
                    nu = new ArrayList<>();
                }
                continue;
            }
            if (vorig != null && Math.hypot(p.x - vorig.x, p.z - vorig.z) > MUUR_GAT) {
                stukken.add(nu);
                nu = new ArrayList<>();
            }
            nu.add(p);
            vorig = p;
        }
        stukken.add(nu);
        List<Baan> uit = new ArrayList<>();
        Map<Integer, Integer> perRing = new LinkedHashMap<>();
        for (List<Vec3> st : stukken) {
            if (st.size() < 3) {
                continue;
            }
            Baan proef = new Baan("", buis, 0, 0, st);
            if (proef.lengte() < 12) {
                continue;
            }
            Vec3 m = proef.op(proef.lengte() / 2);
            int ring = ringVan(m.x, m.z);
            int n = perRing.merge(ring, 1, Integer::sum);
            uit.add(new Baan(buis + "_" + ring + (n > 1 ? "_" + n : ""), buis, ring, uit.size(), st));
        }
        return uit;
    }

    /**
     * A rail spot nobody may ride: above De Grauwe Kammen (the barrier {@code zone11_kammen} is shut for everyone from
     * {@code KAMMEN_VANAF_Y}; the pipe from the north-west runs over them for ~170 blocks).
     */
    static boolean dicht(Vec3 p) {
        return p.y >= nl.juiced.guhs.feature.vadsrijk.zone11.wereld.Z11WereldPlekken.KAMMEN_VANAF_Y
                && nl.juiced.guhs.feature.vadsrijk.zone11.wereld.Z11WereldPlekken.inKammen(p.x, p.z);
    }

    /** The ring (1..5) by the nominal wall radii (the tracks stop short of every wall, so the middle of a track is well inside its ring). */
    public static int ringVan(double x, double z) {
        double r = Math.hypot(x - Z11Ids.MIDDEN_X, z - Z11Ids.MIDDEN_Z);
        for (int n = 1; n <= 4; n++) {
            if (r >= Z11Ids.MUUR_STRAAL[n]) {
                return n;
            }
        }
        return 5;
    }

    /** Where tracks meet: an end of one near another, or two tracks crossing (each pair once per spot). */
    static List<Wissel> wissels(List<Baan> banen) {
        List<Wissel> uit = new ArrayList<>();
        for (int i = 0; i < banen.size(); i++) {
            for (int j = i + 1; j < banen.size(); j++) {
                Baan a = banen.get(i), b = banen.get(j);
                if (a.ring != b.ring) {
                    continue;
                }
                double vorigS = -999;
                for (double s = 0; s <= a.lengte(); s += 1.5) {
                    Vec3 p = a.op(s);
                    double sb = b.bij(p.x, p.y, p.z);
                    Vec3 q = b.op(sb);
                    if (Math.hypot(p.x - q.x, p.z - q.z) <= WISSEL_BIJ && Math.abs(p.y - q.y) <= 3 && s - vorigS > 16) {
                        // (the closest point of this meeting: walk on while it gets closer)
                        double bestS = s, bestD = Math.hypot(p.x - q.x, p.z - q.z);
                        for (double t = s; t <= Math.min(a.lengte(), s + 8); t += 0.5) {
                            Vec3 pt = a.op(t);
                            Vec3 qt = b.op(b.bij(pt.x, pt.y, pt.z));
                            double d = Math.hypot(pt.x - qt.x, pt.z - qt.z);
                            if (d < bestD) {
                                bestD = d;
                                bestS = t;
                            }
                        }
                        Vec3 pb = a.op(bestS);
                        uit.add(new Wissel(a, bestS, b, b.bij(pb.x, pb.y, pb.z)));
                        vorigS = bestS;
                    }
                }
            }
        }
        return Collections.unmodifiableList(uit);
    }

    @Nullable
    public static Baan baan(String id) {
        for (Baan b : BANEN) {
            if (b.id.equals(id)) {
                return b;
            }
        }
        return null;
    }

    public static int index(Baan b) {
        return BANEN.indexOf(b);
    }

    @Nullable
    public static Baan baan(int i) {
        return i >= 0 && i < BANEN.size() ? BANEN.get(i) : null;
    }

    /** The tracks of one ring. */
    public static List<Baan> inRing(int ring) {
        return BANEN.stream().filter(b -> b.ring == ring).toList();
    }

    /** The halte nearest to x/y/z within {@code max} blocks (flat; height within 2.5), or null. */
    @Nullable
    public static Halte halteBij(double x, double y, double z, double max) {
        Halte best = null;
        double bd = max;
        for (Halte h : HALTES) {
            Vec3 p = h.plek();
            double d = Math.hypot(p.x - x, p.z - z);
            if (d <= bd && Math.abs(p.y - y) <= 2.5) {
                bd = d;
                best = h;
            }
        }
        return best;
    }

    /** The halte nearest to x/z (flat), optionally only in one ring (0 = any), or null when there are none. */
    @Nullable
    public static Halte dichtsteHalte(double x, double z, int ring) {
        Halte best = null;
        double bd = Double.MAX_VALUE;
        for (Halte h : HALTES) {
            if (ring != 0 && h.baan().ring != ring) {
                continue;
            }
            Vec3 p = h.plek();
            double d = Math.hypot(p.x - x, p.z - z);
            if (d < bd) {
                bd = d;
                best = h;
            }
        }
        return best;
    }

    /** The halte on track b nearest (along the track) to arc length s, or null when b has none. */
    @Nullable
    public static Halte halteOp(Baan b, double s) {
        Halte best = null;
        double bd = Double.MAX_VALUE;
        for (Halte h : HALTES) {
            if (h.baan() == b && Math.abs(h.s() - s) < bd) {
                bd = Math.abs(h.s() - s);
                best = h;
            }
        }
        return best;
    }

    /** The wissels on track b (as seen from b: {@code sa} on b, the other track and its point). */
    public static List<Wissel> wisselsOp(Baan b) {
        List<Wissel> l = new ArrayList<>();
        for (Wissel w : WISSELS) {
            if (w.a() == b) {
                l.add(w);
            } else if (w.b() == b) {
                l.add(new Wissel(w.b(), w.sb(), w.a(), w.sa()));
            }
        }
        return l;
    }
}
