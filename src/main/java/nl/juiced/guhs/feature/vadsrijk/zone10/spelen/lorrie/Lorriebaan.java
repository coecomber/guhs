package nl.juiced.guhs.feature.vadsrijk.zone10.spelen.lorrie;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.zone10.spelen.Z10SpelPlek;
import nl.juiced.guhs.feature.vadsrijk.zone8.rijdieren.lijn.Baan;

/**
 * Zone 10, De Lorrierace: the track in Dieptal (data {@code zone10/spelen/lorriebaan.json}, made by tools/vadsrijk/zone10/spelen/lorriebaan.py):
 * the spine (the safe way, from the lorrietoren on terrace 94 round De Put down to its floor) and three switches, each a chord that is shorter
 * but has a gap of three blocks in its middle you must hop over. The whole track follows the anchor {@code zone10_lorrietoren} (a hall slice
 * that moves the tower moves the track). Lines are zone 8's {@link Baan} (smooth, by arc length).
 */
public final class Lorriebaan {
    private static final String BESTAND = "/data/guhs/vadsrijk/zone10/spelen/lorriebaan.json";
    /** The most sideways pull a lorrie takes in a bend (blocks per tick squared): faster than sqrt(A_MAX * radius) = off the rails. */
    public static final double A_MAX = 0.012;
    /** Only a bend tighter than this radius can throw you off (a long gentle curve never does). */
    public static final double BOCHT_R = 60;
    public static final double GAT = 3;
    /** How far apart the lanes of other racers run (cosmetic: one rail, three lorries side by side). */
    public static final double BAAN = 1.3;

    /** A switch: from spine s {@code van} a chord to spine s {@code tot}; {@code rechts}: the chord leaves to the right. */
    public record Wissel(int nr, double van, double tot, Baan kort, double gat0, double gat1, boolean rechts) {
    }

    public final Baan spoor;
    public final List<Wissel> wissels;
    public final Vec3 midden;
    public final double straal;
    @Nullable
    private int[] grenzen;

    @Nullable
    private static Lorriebaan nu;
    @Nullable
    private static Vec3 nuVerschuiving;
    /** (tests) another track. */
    @Nullable
    public static Lorriebaan TEST;

    Lorriebaan(List<Vec3> spine, List<List<Vec3>> korten) {
        spoor = new Baan(spine);
        List<Wissel> l = new ArrayList<>();
        for (List<Vec3> k : korten) {
            double van = spoor.dichtstbij(k.get(0)), tot = spoor.dichtstbij(k.get(k.size() - 1));
            List<Vec3> p = new ArrayList<>();
            p.add(spoor.midden(van));
            p.addAll(k.subList(1, k.size() - 1));
            p.add(spoor.midden(tot));
            Baan b = new Baan(p);
            boolean rechts = b.richting(Math.min(b.lengte, 5)).dot(spoor.rechts(van)) > 0;
            l.add(new Wissel(l.size(), van, tot, b, b.lengte / 2 - GAT / 2, b.lengte / 2 + GAT / 2, rechts));
        }
        wissels = List.copyOf(l);
        double x0 = 1e9, x1 = -1e9, z0 = 1e9, z1 = -1e9, y = 0;
        for (Vec3 v : spine) {
            x0 = Math.min(x0, v.x);
            x1 = Math.max(x1, v.x);
            z0 = Math.min(z0, v.z);
            z1 = Math.max(z1, v.z);
            y += v.y;
        }
        midden = new Vec3((x0 + x1) / 2, y / spine.size(), (z0 + z1) / 2);
        straal = Math.hypot(x1 - x0, z1 - z0) / 2 + 30;
    }

    // ---- reading -------------------------------------------------------------------------------------------------------------------

    /** The track that is raced on (follows the tower's anchor). */
    public static synchronized Lorriebaan nu() {
        if (TEST != null) {
            return TEST;
        }
        JsonObject j = json();
        Vec3 anker = Z10SpelPlek.van(j.get("anker").getAsString());
        Vec3 was = v(j.get("ankerPos")).add(0.5, 0, 0.5);
        Vec3 schuif = anker == null ? Vec3.ZERO : anker.subtract(was);
        if (nu == null || !schuif.equals(nuVerschuiving)) {
            List<Vec3> spine = new ArrayList<>();
            j.getAsJsonArray("spoor").forEach(e -> spine.add(v(e).add(schuif)));
            List<List<Vec3>> korten = new ArrayList<>();
            for (JsonElement e : j.getAsJsonArray("wissels")) {
                JsonObject w = e.getAsJsonObject();
                List<Vec3> k = new ArrayList<>();
                k.add(spine.get(w.get("van").getAsInt()));
                w.getAsJsonArray("kort").forEach(x -> k.add(v(x).add(schuif)));
                k.add(spine.get(w.get("tot").getAsInt()));
                korten.add(k);
            }
            nu = new Lorriebaan(spine, korten);
            nuVerschuiving = schuif;
        }
        return nu;
    }

    private static Vec3 v(JsonElement e) {
        JsonArray a = e.getAsJsonArray();
        return new Vec3(a.get(0).getAsDouble(), a.get(1).getAsDouble(), a.get(2).getAsDouble());
    }

    private static JsonObject json() {
        try (InputStream in = Lorriebaan.class.getResourceAsStream(BESTAND)) {
            if (in == null) {
                throw new IOException("missing " + BESTAND);
            }
            return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (IOException ex) {
            throw new IllegalStateException(ex);
        }
    }

    /** (tests) a track of your own: a spine and chords (each from a spine point to a spine point). */
    public static Lorriebaan test(List<Vec3> spine, List<List<Vec3>> korten) {
        return new Lorriebaan(spine, korten);
    }

    /** (tests) the same track moved so that its start is here. */
    public static Lorriebaan verschoven(Vec3 start) {
        JsonObject j = json();
        List<Vec3> spine = new ArrayList<>();
        j.getAsJsonArray("spoor").forEach(e -> spine.add(v(e)));
        Vec3 schuif = start.subtract(spine.get(0));
        spine.replaceAll(x -> x.add(schuif));
        List<List<Vec3>> korten = new ArrayList<>();
        for (JsonElement e : j.getAsJsonArray("wissels")) {
            JsonObject w = e.getAsJsonObject();
            List<Vec3> k = new ArrayList<>();
            k.add(spine.get(w.get("van").getAsInt()));
            w.getAsJsonArray("kort").forEach(x -> k.add(v(x).add(schuif)));
            k.add(spine.get(w.get("tot").getAsInt()));
            korten.add(k);
        }
        return new Lorriebaan(spine, korten);
    }

    // ---- stars -----------------------------------------------------------------------------------------------------------------------

    /** Every plan (2^switches) a robot can ride: true = that chord. */
    public List<boolean[]> plannen() {
        List<boolean[]> l = new ArrayList<>();
        int n = wissels.size();
        for (int m = 0; m < 1 << n; m++) {
            boolean[] k = new boolean[n];
            for (int i = 0; i < n; i++) {
                k[i] = (m >> i & 1) == 1;
            }
            l.add(k);
        }
        return l;
    }

    /** Ticks for 1, 2 and 3 stars, from the robot: 3 = every short way with a hop and a good brake, 2 = the safe way well, 1 = safe with a slip. */
    public synchronized int[] grenzen() {
        if (grenzen == null) {
            int veilig = LorrieRit.rijUit(this, new boolean[wissels.size()], 20 * 600, null);
            boolean[] alle = new boolean[wissels.size()];
            java.util.Arrays.fill(alle, true);
            int kort = LorrieRit.rijUit(this, alle, 20 * 600, null);
            if (veilig <= 0 || kort <= 0) {
                org.slf4j.LoggerFactory.getLogger("guhs").error("zone10 lorrierace: the robot did not get down ({} / {})", veilig, kort);
                veilig = veilig <= 0 ? 1600 : veilig;
                kort = kort <= 0 ? veilig * 9 / 10 : kort;
            }
            // (three stars is always the robot's best plan with a little room; two the safe way well, one safe with a slip)
            int drie = (int) Math.round(Math.min(kort, veilig) * 1.06);
            int twee = Math.max((int) Math.round(veilig * 1.05), drie + 10);
            int een = Math.max((int) Math.round(veilig * 1.6) + LorrieRit.STOF, twee + 20);
            grenzen = new int[] {een, twee, drie};
        }
        return grenzen.clone();
    }

    // ---- the line a lorrie is on -----------------------------------------------------------------------------------------------------

    /** The line of a piece: -1 = the spine, else the chord of switch n. */
    public Baan lijn(int stuk) {
        return stuk < 0 ? spoor : wissels.get(stuk).kort();
    }

    /** The finish (the end of the spine). */
    public double finish() {
        return spoor.lengte - 1;
    }

    /** The highest safe speed at s of a piece (blocks per tick; a gentle line: no limit). */
    public double vmax(int stuk, double s) {
        double k = Math.abs(lijn(stuk).bocht(s));
        if (k < 1 / BOCHT_R) {
            return 99;
        }
        return Math.sqrt(A_MAX / k);
    }

    /** The next switch ahead of spine s (or null). */
    @Nullable
    public Wissel volgende(double s) {
        for (Wissel w : wissels) {
            if (w.van() > s) {
                return w;
            }
        }
        return null;
    }

    /** Spine s of a spot on a piece (a chord counts along the spine in proportion; for the progress and the ghost). */
    public double voortgang(int stuk, double s) {
        if (stuk < 0) {
            return s;
        }
        Wissel w = wissels.get(stuk);
        return w.van() + (w.tot() - w.van()) * Mth.clamp(s / w.kort().lengte, 0, 1);
    }

    /** A spot on a piece, lat blocks to the right, h above the rail. */
    public Vec3 op(int stuk, double s, double lat, double h) {
        Baan b = lijn(stuk);
        return b.op(s, lat).add(0, h, 0);
    }
}
