package nl.juiced.guhs.feature.vadsrijk.zone8.spelen.zeepkist;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import javax.annotation.Nullable;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.zone8.rijdieren.lijn.Baan;

/**
 * Zone 8, the soapbox track "De Glibberberg": the rail (the same numbers the world builds its wood from: data file zeepkistbaan.json of
 * slice veld, in the jar, so server and client both have it), where the start, the five gates and the finish are, and what lies on it:
 * soap bubbles, mud and chickens, always in the same spots (a record is a record). Straw bales along both sides: {@link #half} is how far
 * the middle of a soapbox can go aside.
 */
public final class Zeepkistbaan {
    public static final String NAAM = "zeepkist";
    private static final String BESTAND = "/data/guhs/vadsrijk/zone8/zeepkistbaan.json";
    /** Half a soapbox. */
    public static final double KIST = 0.8;
    /** A gate's half width. */
    public static final double POORT = 2.0;

    public enum Soort {
        BEL, MODDER, KIP
    }

    /** Something on the track. */
    public record Ding(Soort soort, double s, double lat) {
    }

    /** A gate: pass within {@link #POORT} of lat. */
    public record Poort(double s, double lat) {
    }

    public final Baan baan;
    public final double breedte, start, finish;
    public final List<Poort> poorten;
    public final List<Ding> dingen;
    @Nullable
    public final Vec3 schuimbad;

    @Nullable
    private static Zeepkistbaan nu;
    /** (tests) another track. */
    @Nullable
    public static Zeepkistbaan TEST;

    public Zeepkistbaan(Baan baan, double breedte, double start, double finish, double[] poortS, @Nullable Vec3 schuimbad) {
        this.baan = baan;
        this.breedte = breedte;
        this.start = start;
        this.finish = finish;
        this.schuimbad = schuimbad;
        double[] kant = {-1.1, 1.1, 0.6, -1.2, 0.9};
        List<Poort> p = new ArrayList<>();
        for (int i = 0; i < poortS.length; i++) {
            p.add(new Poort(poortS[i], kant[i % kant.length]));
        }
        poorten = List.copyOf(p);
        dingen = List.copyOf(strooi());
    }

    /** How far the middle of a soapbox goes aside before it bumps into the straw. */
    public double half() {
        return breedte / 2 - KIST;
    }

    /** The items: one group every ~13 blocks, never on a gate, never three times the same, mud never over the whole width. */
    private List<Ding> strooi() {
        List<Ding> l = new ArrayList<>();
        Random r = new Random(8008);
        Soort vorig = Soort.BEL;
        int zelfde = 0;
        for (double s = start + 34; s < finish - 16; s += 12 + r.nextInt(4)) {
            double q = s;
            if (poorten.stream().anyMatch(p -> Math.abs(p.s() - q) < 6)) {
                continue;
            }
            double k = r.nextDouble();
            Soort n = k < 0.45 ? Soort.BEL : k < 0.80 ? Soort.MODDER : Soort.KIP;
            zelfde = n == vorig ? zelfde + 1 : 0;
            if (zelfde >= 2) {
                n = n == Soort.BEL ? Soort.MODDER : Soort.BEL;
                zelfde = 0;
            }
            vorig = n;
            double lat = Math.round((r.nextDouble() * 2 - 1) * (half() - 0.3) * 10) / 10.0;
            l.add(new Ding(n, s, lat));
            if (n == Soort.BEL) {   // (a little string of three)
                l.add(new Ding(Soort.BEL, s + 2.4, lat * 0.8));
                l.add(new Ding(Soort.BEL, s + 4.8, lat * 0.55));
            }
        }
        l.sort(java.util.Comparator.comparingDouble(Ding::s));
        return l;
    }

    // ---- the real one --------------------------------------------------------------------------------------------------------------

    /** (both sides, from the registry) the rail by name, for the synced tag. */
    public static void register() {
        Baan.naam(NAAM, () -> punten(json()));
    }

    /** The track that is raced on. */
    public static synchronized Zeepkistbaan nu() {
        if (TEST != null) {
            return TEST;
        }
        if (nu == null) {
            JsonObject j = json();
            JsonArray pt = j.getAsJsonArray("punten");
            Baan b = Baan.vanNaam(NAAM);
            if (b == null) {
                register();
                b = Baan.vanNaam(NAAM);
            }
            List<Vec3> p = punten(j);
            List<Double> poort = new ArrayList<>();
            for (var e : j.getAsJsonArray("poorten")) {
                poort.add(b.dichtstbij(p.get(e.getAsInt())));
            }
            JsonArray bad = j.getAsJsonArray("schuimbad");
            nu = new Zeepkistbaan(b, j.get("breedte").getAsDouble(), b.dichtstbij(p.get(j.get("start").getAsInt())),
                    b.dichtstbij(p.get(Math.min(pt.size() - 1, j.get("finish").getAsInt()))), poort.stream().mapToDouble(Double::doubleValue).toArray(),
                    new Vec3(bad.get(0).getAsDouble(), bad.get(1).getAsDouble(), bad.get(2).getAsDouble()));
        }
        return nu;
    }

    private static List<Vec3> punten(JsonObject j) {
        List<Vec3> l = new ArrayList<>();
        for (var e : j.getAsJsonArray("punten")) {
            JsonArray a = e.getAsJsonArray();
            l.add(new Vec3(a.get(0).getAsDouble(), a.get(1).getAsDouble(), a.get(2).getAsDouble()));
        }
        return l;
    }

    private static JsonObject json() {
        try (InputStream in = Zeepkistbaan.class.getResourceAsStream(BESTAND)) {
            if (in == null) {
                throw new IOException("missing " + BESTAND);
            }
            return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (IOException ex) {
            throw new IllegalStateException(ex);
        }
    }
}
