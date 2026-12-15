package nl.juiced.guhs.feature.guhscape.wereld.lader;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import javax.annotation.Nullable;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * A world package as the world builder delivers it (Guhscape map/AANLEVERSPEC.md), after {@code tools/guhscape/wereld_import.py} put
 * it in the mod: {@code data/guhs/structure/guhscape/<naam>/} with {@code manifest.json}, {@code plekken.csv}, {@code gebieden.csv}
 * and the pieces {@code stuk_<i>_<j>[_<k>].nbt} (50 x 44 x 50; i = (x - X_START) / 50, j = (z - Z_START) / 50; layer k at
 * {@code y_basis[k]}, k 0 = y 57, k -1 = y 13, k 1 = y 101). Pure data (both sides): the server reads it from the resource manager,
 * the client from the jar.
 * <p>
 * The <b>raam</b> (frame) is the box of all cells from the lowest to the highest i and j that have a piece (or the manifest's
 * {@code "raam": [i0, j0, i1, j1]}). Inside it, a cell without a piece is sea; outside it the dimension stays as it is.
 */
public final class GsWereldPakket {
    public static final int STANDAARD_MAAT = 50, STANDAARD_HOOG = 44, STANDAARD_Y = 57;
    private static final Pattern STUK = Pattern.compile("stuk_(-?\\d+)_(-?\\d+)(?:_(-?\\d+))?(?:\\.nbt)?");

    public final String naam;
    public final int xStart, zStart, maatX, maatY, maatZ, versie;
    /** y of layer k (k 0 = 57 unless the manifest says otherwise; other layers: 57 + k * maatY). */
    private final Map<Integer, Integer> yBasis;
    /** Per cell (key {@link #cel}): its layers k, sorted low to high. */
    public final Map<Long, TreeSet<Integer>> stukken;
    public final List<GsPlek> plekken;
    public final List<Gebied> gebieden;
    /** What did not read well (bad lines, unknown kinds); for the status command and the import report. */
    public final List<String> waarschuwingen;
    /** The frame in cells: i0, j0, i1, j1 (inclusive); null = no pieces. */
    @Nullable
    public final int[] raam;

    /** A line of gebieden.csv: name, the rectangle (min/max, inclusive), the parent (empty = a region). */
    public record Gebied(String naam, int x0, int z0, int x1, int z1, String ouder) {
    }

    private GsWereldPakket(String naam, int xStart, int zStart, int maatX, int maatY, int maatZ, int versie, Map<Integer, Integer> yBasis,
                           Map<Long, TreeSet<Integer>> stukken, List<GsPlek> plekken, List<Gebied> gebieden, List<String> waarschuwingen,
                           @Nullable int[] raamManifest) {
        this.naam = naam;
        this.xStart = xStart;
        this.zStart = zStart;
        this.maatX = maatX;
        this.maatY = maatY;
        this.maatZ = maatZ;
        this.versie = versie;
        this.yBasis = yBasis;
        this.stukken = stukken;
        this.plekken = Collections.unmodifiableList(plekken);
        this.gebieden = Collections.unmodifiableList(gebieden);
        this.waarschuwingen = waarschuwingen;
        if (raamManifest != null) {
            this.raam = raamManifest;
        } else if (stukken.isEmpty()) {
            this.raam = null;
        } else {
            int i0 = Integer.MAX_VALUE, j0 = Integer.MAX_VALUE, i1 = Integer.MIN_VALUE, j1 = Integer.MIN_VALUE;
            for (long c : stukken.keySet()) {
                i0 = Math.min(i0, celI(c));
                i1 = Math.max(i1, celI(c));
                j0 = Math.min(j0, celJ(c));
                j1 = Math.max(j1, celJ(c));
            }
            this.raam = new int[] {i0, j0, i1, j1};
        }
    }

    // =====================================================================================================================
    // cells
    // =====================================================================================================================

    public static long cel(int i, int j) {
        return ((long) i << 32) ^ (j & 0xffffffffL);
    }

    public static int celI(long c) {
        return (int) (c >> 32);
    }

    public static int celJ(long c) {
        return (int) c;
    }

    public int celVanX(int x) {
        return Math.floorDiv(x - xStart, maatX);
    }

    public int celVanZ(int z) {
        return Math.floorDiv(z - zStart, maatZ);
    }

    public int x0(int i) {
        return xStart + i * maatX;
    }

    public int z0(int j) {
        return zStart + j * maatZ;
    }

    public int yVan(int k) {
        Integer y = yBasis.get(k);
        return y != null ? y : yBasis.getOrDefault(0, STANDAARD_Y) + k * maatY;
    }

    /** The template name of a piece (without .nbt): stuk_i_j for layer 0, stuk_i_j_k otherwise. */
    public static String stukNaam(int i, int j, int k) {
        return k == 0 ? "stuk_" + i + "_" + j : "stuk_" + i + "_" + j + "_" + k;
    }

    public boolean heeftStuk(int i, int j) {
        return stukken.containsKey(cel(i, j));
    }

    /** Is this cell inside the frame (a piece or sea)? */
    public boolean inRaam(int i, int j) {
        return raam != null && i >= raam[0] && i <= raam[2] && j >= raam[1] && j <= raam[3];
    }

    /** Is this block column inside the frame? */
    public boolean inRaamXZ(int x, int z) {
        return inRaam(celVanX(x), celVanZ(z));
    }

    /** Does the frame overlap this rectangle (x/z inclusive)? */
    public boolean raakt(int xa, int za, int xb, int zb) {
        if (raam == null) {
            return false;
        }
        int rx0 = x0(raam[0]), rz0 = z0(raam[1]), rx1 = x0(raam[2] + 1) - 1, rz1 = z0(raam[3] + 1) - 1;
        return Math.max(xa, rx0) <= Math.min(xb, rx1) && Math.max(za, rz0) <= Math.min(zb, rz1);
    }

    /** Every cell of the frame (pieces and sea), i then j. */
    public List<Long> cellen() {
        List<Long> l = new ArrayList<>();
        if (raam != null) {
            for (int i = raam[0]; i <= raam[2]; i++) {
                for (int j = raam[1]; j <= raam[3]; j++) {
                    l.add(cel(i, j));
                }
            }
        }
        return l;
    }

    // =====================================================================================================================
    // reading
    // =====================================================================================================================

    /**
     * Reads a package. {@code open} gives a file of the package by name ("manifest.json", "plekken.csv", "gebieden.csv"; null =
     * missing); {@code stukNamen} the names of the .nbt files found (may be empty: then the manifest's "stukken" list counts). Returns
     * null when there is no manifest.
     */
    @Nullable
    public static GsWereldPakket lees(String naam, Function<String, InputStream> open, Iterable<String> stukNamen) {
        List<String> w = new ArrayList<>();
        JsonObject m;
        try (InputStream in = open.apply("manifest.json")) {
            if (in == null) {
                return null;
            }
            m = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (IOException | RuntimeException e) {
            return null;
        }
        int xStart = getal(m, 0, "X_START", "x_start"), zStart = getal(m, 0, "Z_START", "z_start");
        int mx = STANDAARD_MAAT, my = STANDAARD_HOOG, mz = STANDAARD_MAAT;
        JsonElement maat = veld(m, "stukmaat");
        if (maat != null && maat.isJsonArray() && maat.getAsJsonArray().size() >= 3) {
            JsonArray a = maat.getAsJsonArray();
            mx = a.get(0).getAsInt();
            my = a.get(1).getAsInt();
            mz = a.get(2).getAsInt();
        } else if (maat != null && maat.isJsonPrimitive()) {
            mx = mz = maat.getAsInt();
        }
        Map<Integer, Integer> yBasis = new TreeMap<>();
        JsonElement yb = veld(m, "y_basis", "Y_BASIS", "ybasis");
        if (yb != null && yb.isJsonObject()) {
            for (Map.Entry<String, JsonElement> e : yb.getAsJsonObject().entrySet()) {
                try {
                    yBasis.put(Integer.parseInt(e.getKey().trim()), e.getValue().getAsInt());
                } catch (RuntimeException ex) {
                    w.add("manifest: y_basis " + e.getKey() + " onleesbaar");
                }
            }
        } else if (yb != null && yb.isJsonPrimitive()) {
            yBasis.put(0, yb.getAsInt());
        }
        int versie = getal(m, 1, "wereldversie", "WERELDVERSIE", "versie");
        Map<Long, TreeSet<Integer>> stukken = new TreeMap<>();
        boolean gevonden = false;
        for (String s : stukNamen) {
            gevonden |= voegStukToe(stukken, s);
        }
        if (!gevonden) {
            JsonElement lijst = veld(m, "stukken");
            if (lijst != null && lijst.isJsonArray()) {
                for (JsonElement e : lijst.getAsJsonArray()) {
                    if (e.isJsonObject() && e.getAsJsonObject().has("i") && e.getAsJsonObject().has("j")) {
                        JsonObject o = e.getAsJsonObject();
                        stukken.computeIfAbsent(cel(o.get("i").getAsInt(), o.get("j").getAsInt()), c -> new TreeSet<>())
                                .add(o.has("k") ? o.get("k").getAsInt() : 0);
                    } else if (e.isJsonPrimitive()) {
                        voegStukToe(stukken, e.getAsString());
                    }
                }
            }
        }
        int[] raam = null;
        JsonElement r = veld(m, "raam");
        if (r != null && r.isJsonArray() && r.getAsJsonArray().size() == 4) {
            JsonArray a = r.getAsJsonArray();
            raam = new int[] {a.get(0).getAsInt(), a.get(1).getAsInt(), a.get(2).getAsInt(), a.get(3).getAsInt()};
        }
        List<GsPlek> plekken = new ArrayList<>();
        try (InputStream in = open.apply("plekken.csv")) {
            if (in != null) {
                plekken.addAll(leesPlekken(new InputStreamReader(in, StandardCharsets.UTF_8), w));
            }
        } catch (IOException e) {
            w.add("plekken.csv: " + e.getMessage());
        }
        List<Gebied> gebieden = new ArrayList<>();
        try (InputStream in = open.apply("gebieden.csv")) {
            if (in != null) {
                gebieden.addAll(leesGebieden(new InputStreamReader(in, StandardCharsets.UTF_8), w));
            }
        } catch (IOException e) {
            w.add("gebieden.csv: " + e.getMessage());
        }
        return new GsWereldPakket(naam, xStart, zStart, mx, my, mz, versie, yBasis, stukken, plekken, gebieden, w, raam);
    }

    /** A package made in code (game tests): the given pieces, plekken and gebieden, frame from the pieces. */
    public static GsWereldPakket maak(String naam, int xStart, int zStart, int versie, Map<Long, TreeSet<Integer>> stukken, List<GsPlek> plekken,
                                      List<Gebied> gebieden) {
        Map<Integer, Integer> y = new TreeMap<>();
        y.put(0, STANDAARD_Y);
        return new GsWereldPakket(naam, xStart, zStart, STANDAARD_MAAT, STANDAARD_HOOG, STANDAARD_MAAT, versie, y, stukken, new ArrayList<>(plekken),
                new ArrayList<>(gebieden), new ArrayList<>(), null);
    }

    private static boolean voegStukToe(Map<Long, TreeSet<Integer>> stukken, String naam) {
        String n = naam.replace('\\', '/');
        n = n.substring(n.lastIndexOf('/') + 1);
        Matcher mt = STUK.matcher(n);
        if (!mt.matches()) {
            return false;
        }
        int k = mt.group(3) == null ? 0 : Integer.parseInt(mt.group(3));
        stukken.computeIfAbsent(cel(Integer.parseInt(mt.group(1)), Integer.parseInt(mt.group(2))), c -> new TreeSet<>()).add(k);
        return true;
    }

    /** The lines of plekken.csv ({@code soort,id,x,y,z,extra}; a header line, empty lines and # comments are skipped). */
    public static List<GsPlek> leesPlekken(Reader r, List<String> waarschuwingen) throws IOException {
        List<GsPlek> uit = new ArrayList<>();
        int nr = 0;
        for (String regel : regels(r)) {
            nr++;
            String[] d = regel.split(",", 6);
            if (d.length < 5) {
                waarschuwingen.add("plekken.csv regel " + nr + ": te weinig kolommen");
                continue;
            }
            String soort = d[0].trim().toLowerCase();
            if (soort.equals("soort")) {
                continue;   // (header)
            }
            try {
                uit.add(new GsPlek(soort, d[1].trim(), Integer.parseInt(d[2].trim()), Integer.parseInt(d[3].trim()), Integer.parseInt(d[4].trim()),
                        d.length > 5 ? d[5].trim() : ""));
            } catch (NumberFormatException e) {
                waarschuwingen.add("plekken.csv regel " + nr + ": geen getal in x/y/z");
            }
        }
        return uit;
    }

    /** The lines of gebieden.csv ({@code naam,x1,z1,x2,z2,ouder}). */
    public static List<Gebied> leesGebieden(Reader r, List<String> waarschuwingen) throws IOException {
        List<Gebied> uit = new ArrayList<>();
        int nr = 0;
        for (String regel : regels(r)) {
            nr++;
            String[] d = regel.split(",", 6);
            if (d.length < 5) {
                waarschuwingen.add("gebieden.csv regel " + nr + ": te weinig kolommen");
                continue;
            }
            if (d[0].trim().equalsIgnoreCase("naam")) {
                continue;
            }
            try {
                int x1 = Integer.parseInt(d[1].trim()), z1 = Integer.parseInt(d[2].trim()), x2 = Integer.parseInt(d[3].trim()), z2 = Integer.parseInt(d[4].trim());
                uit.add(new Gebied(d[0].trim(), Math.min(x1, x2), Math.min(z1, z2), Math.max(x1, x2), Math.max(z1, z2), d.length > 5 ? d[5].trim() : ""));
            } catch (NumberFormatException e) {
                waarschuwingen.add("gebieden.csv regel " + nr + ": geen getal");
            }
        }
        return uit;
    }

    private static List<String> regels(Reader r) throws IOException {
        List<String> uit = new ArrayList<>();
        try (BufferedReader b = new BufferedReader(r)) {
            String s;
            while ((s = b.readLine()) != null) {
                s = s.replace("﻿", "").strip();
                if (!s.isEmpty() && !s.startsWith("#")) {
                    uit.add(s);
                }
            }
        }
        return uit;
    }

    @Nullable
    private static JsonElement veld(JsonObject m, String... namen) {
        for (String n : namen) {
            for (Map.Entry<String, JsonElement> e : m.entrySet()) {
                if (e.getKey().equalsIgnoreCase(n)) {
                    return e.getValue();
                }
            }
        }
        return null;
    }

    private static int getal(JsonObject m, int anders, String... namen) {
        JsonElement e = veld(m, namen);
        try {
            return e != null && e.isJsonPrimitive() ? e.getAsInt() : anders;
        } catch (RuntimeException ex) {
            return anders;
        }
    }

    @Nullable
    private Map<Long, List<GsPlek>> perCel;

    /** The plekken whose feet tile lies in cell i, j (an index built once). */
    public List<GsPlek> plekkenIn(int i, int j) {
        Map<Long, List<GsPlek>> m = perCel;
        if (m == null) {
            m = new java.util.HashMap<>();
            for (GsPlek p : plekken) {
                m.computeIfAbsent(cel(celVanX(p.x()), celVanZ(p.z())), c -> new ArrayList<>()).add(p);
            }
            perCel = m;
        }
        return m.getOrDefault(cel(i, j), List.of());
    }

    /** The gebied with this name (as in gebieden.csv), or null. */
    @Nullable
    public Gebied gebied(String naam) {
        for (Gebied g : gebieden) {
            if (g.naam().equalsIgnoreCase(naam)) {
                return g;
            }
        }
        return null;
    }

    /** Short description for the status command. */
    public List<String> beschrijving() {
        List<String> l = new ArrayList<>();
        int lagen = stukken.values().stream().mapToInt(Set::size).sum();
        l.add("pakket " + naam + ": X_START " + xStart + ", Z_START " + zStart + ", stuk " + maatX + "x" + maatY + "x" + maatZ + ", y-basis " + yBasis
                + ", wereldversie " + versie);
        l.add(stukken.size() + " cellen met stukken (" + lagen + " lagen), raam "
                + (raam == null ? "-" : "i " + raam[0] + ".." + raam[2] + ", j " + raam[1] + ".." + raam[3] + " = x " + x0(raam[0]) + ".." + (x0(raam[2] + 1) - 1)
                + ", z " + z0(raam[1]) + ".." + (z0(raam[3] + 1) - 1)));
        Map<String, Integer> soorten = new TreeMap<>();
        for (GsPlek p : plekken) {
            soorten.merge(p.soort(), 1, Integer::sum);
        }
        l.add(plekken.size() + " plekken " + soorten + ", " + gebieden.size() + " gebieden");
        return l;
    }
}
