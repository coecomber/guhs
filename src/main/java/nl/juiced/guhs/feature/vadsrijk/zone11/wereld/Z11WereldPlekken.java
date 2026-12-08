package nl.juiced.guhs.feature.vadsrijk.zone11.wereld;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.annotation.Nullable;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.core.BlockPos;
import nl.juiced.guhs.feature.vadsrijk.indeling.VadsrijkZones;
import nl.juiced.guhs.feature.vadsrijk.kern.Gebieden;
import nl.juiced.guhs.feature.vadsrijk.zone11.Z11Ids;

/**
 * Every position, area and wall of zone 11 "Het Keizerrijk" (tiles tx 85..106, tz -63..-40; local = world; in the columns it shares with
 * zone 10 only the Keizerrijk itself, {@code VastelandVorm.inKeizer}), as DATA: {@code data/guhs/vadsrijk/zone11/plekken/<bron>.json} for
 * every source of {@link #BRONNEN}, in that order; a later source overrides a place, an area or a wall with the same id (an area keeps its
 * place in the list; a new area goes in front of the last one, {@code zone11_keizerrijk}). The contract's file
 * ({@code tools/features/vadsrijk_zone11_contract.py}) is PROVISIONAL (RENDERS_KEIZERRIJK + BOUWPLAN11 + VERHAAL11 2, spots guessed); the
 * land slices write their own file with the real spots. The ids are FINAL (guhs_vw_tools/Z11_IDS.md). Look spots up by id ({@link #plek}),
 * never copy a number. The zone's border is only {@code VadsrijkZones.zoneVan(x, y, z) == Zone.Z11}. FROZEN code (the data is not).
 * <p>Format: {@code {"gebouwd": bool, "plekken": {id: [x, y, z]}, "gebieden": [{id, vorm: ovaal|rond|strook|doos|ring, ..., minY, maxY,
 * soort: stad|rust|wild|baas|leeg, lv: [a, b], ring: 0..5, biome, keizer: bool}], "muren": [{id, n, straal, dik, wiebel, bodem, top, poort,
 * breed, hoog, koppen: [[x, z], ...]}], "kammen": {punten: [[x, z], ...], vanafY}}}; ovaal: cx, cz, richting (0 = east, 90 = north), lengte, breedte; rond: cx,
 * cz, straal; strook: punten [[x, z], ...], half; doos: x1, z1, x2, z2; ring: cx, cz, binnen, buiten (a band round the Schaal; its box is
 * cut to the zone's tiles). {@code keizer: true}: the area only counts where VadsrijkZones says zone 11 (the big rings and the whole zone,
 * which would otherwise reach into zone 10's columns). Ring 5 = the Burcht and the Schaal.
 */
public final class Z11WereldPlekken {
    /** The sources in reading order (a missing file is skipped; later wins per id). */
    public static final List<String> BRONNEN = List.of("contract", "land", "land1", "land2", "land3", "land4", "verhaal", "raid", "finale");
    public static final int MIN_LEVEL = 92, MAX_LEVEL = 100;

    /** What an area is for (BOUWPLAN11 1.3): in a town, a rest area, the empty land and a boss arena nothing spawns by itself. */
    public enum Soort {
        STAD, RUST, WILD, BAAS, LEEG
    }

    /** An area: its kern area (box + y-range; the extra shape is its {@link Gebieden#VORMEN} entry), what it is, its ring, biome. */
    public record Gebied(Gebieden.Gebied kern, Soort soort, int ring, String biome, @Nullable Gebieden.Vorm vorm, boolean keizer) {
        public String id() {
            return kern.id();
        }

        public boolean stad() {
            return soort == Soort.STAD;
        }

        /** No open-world creatures here (town, rest, empty land, boss arena). */
        public boolean veilig() {
            return soort != Soort.WILD;
        }

        public String naamKey() {
            return kern.naamKey();
        }

        /** The shape the kern area gets in {@link Gebieden#VORMEN} (its own shape, and only in zone 11 when {@link #keizer}). */
        public Gebieden.Vorm kernVorm() {
            Gebieden.Vorm v = vorm;
            boolean k = keizer;
            return (x, z) -> (v == null || v.bevat(x, z)) && (!k || VadsrijkZones.zoneVan(x, z) == VadsrijkZones.Zone.Z11);
        }

        public boolean bevat(double x, double y, double z) {
            return bevat(x, z) && (kern.laag() == null || kern.laag().bevatY(y));
        }

        public boolean bevat(double x, double z) {
            return x >= kern.minX() && x <= kern.maxX() + 0.999 && z >= kern.minZ() && z <= kern.maxZ() + 0.999
                    && (kern.laag() == null || kern.laag().bevatRond(x, z)) && kernVorm().bevat(x, z);
        }
    }

    /**
     * A wall round the Schaal (BOUWPLAN11 1.2): radius {@code straal} with a wobble of up to {@code wiebel} either way, {@code dik} thick,
     * ground {@code bodem}, top {@code top}; its gate {@code poort} (a place: the middle of the passage at ground level) {@code breed} wide and
     * {@code hoog} high; {@code koppen} = its ends where it runs into the sea ([x, z] each: Z11Barrieres closes the water round them). Muur 4 is
     * the burchtring (its outer curtain {@code straal}, the ring inside down to 118). Z11Barrieres reads these.
     */
    public record Muur(String id, int n, int straal, int dik, int wiebel, int bodem, int top, String poort, int breed, int hoog, List<int[]> koppen) {
    }

    /** True once a source after the contract says it holds the real map ("gebouwd": true). */
    public static final boolean GEBOUWD;
    public static final Map<String, BlockPos> ALLE;
    /** First match wins; the last one is the whole zone ({@code zone11_keizerrijk}). */
    public static final List<Gebied> GEBIEDEN;
    /** The four walls by number (index 0 = Muur 1). */
    public static final List<Muur> MUREN;
    /** De Grauwe Kammen (unclimbable, BOUWPLAN11 2.1): the outline (x, z pairs) and the height from which nobody may be there. */
    public static final int[] KAMMEN_X, KAMMEN_Z;
    public static final int KAMMEN_VANAF_Y;

    static {
        Map<String, BlockPos> plekken = new LinkedHashMap<>();
        List<Gebied> gebieden = new ArrayList<>();
        Map<String, Muur> muren = new LinkedHashMap<>();
        int[] kx = new int[0], kz = new int[0];
        int ky = 320;
        boolean gebouwd = false;
        for (String bron : BRONNEN) {
            JsonObject o = lees(bron);
            if (o == null) {
                continue;
            }
            gebouwd |= !bron.equals("contract") && o.has("gebouwd") && o.get("gebouwd").getAsBoolean();
            if (o.has("plekken")) {
                for (Map.Entry<String, JsonElement> e : o.getAsJsonObject("plekken").entrySet()) {
                    JsonArray a = e.getValue().getAsJsonArray();
                    plekken.put(e.getKey(), new BlockPos(a.get(0).getAsInt(), a.get(1).getAsInt(), a.get(2).getAsInt()));
                }
            }
            if (o.has("gebieden")) {
                for (JsonElement e : o.getAsJsonArray("gebieden")) {
                    Gebied g = gebied(e.getAsJsonObject());
                    int oud = -1;
                    for (int i = 0; i < gebieden.size(); i++) {
                        if (gebieden.get(i).id().equals(g.id())) {
                            oud = i;
                        }
                    }
                    if (oud >= 0) {
                        gebieden.set(oud, g);
                    } else if (!gebieden.isEmpty() && gebieden.get(gebieden.size() - 1).id().equals("zone11_keizerrijk")) {
                        gebieden.add(gebieden.size() - 1, g);
                    } else {
                        gebieden.add(g);
                    }
                }
            }
            if (o.has("muren")) {
                for (JsonElement e : o.getAsJsonArray("muren")) {
                    JsonObject m = e.getAsJsonObject();
                    List<int[]> koppen = new ArrayList<>();
                    if (m.has("koppen")) {
                        for (JsonElement k : m.getAsJsonArray("koppen")) {
                            koppen.add(new int[] {k.getAsJsonArray().get(0).getAsInt(), k.getAsJsonArray().get(1).getAsInt()});
                        }
                    }
                    muren.put(m.get("id").getAsString(), new Muur(m.get("id").getAsString(), i(m, "n", 1), i(m, "straal", 620), i(m, "dik", 8), i(m, "wiebel", 0),
                            i(m, "bodem", 96), i(m, "top", 120), m.get("poort").getAsString(), i(m, "breed", 17), i(m, "hoog", 15), List.copyOf(koppen)));
                }
            }
            if (o.has("kammen")) {
                JsonObject k = o.getAsJsonObject("kammen");
                JsonArray pt = k.getAsJsonArray("punten");
                kx = new int[pt.size()];
                kz = new int[pt.size()];
                for (int j = 0; j < pt.size(); j++) {
                    kx[j] = pt.get(j).getAsJsonArray().get(0).getAsInt();
                    kz[j] = pt.get(j).getAsJsonArray().get(1).getAsInt();
                }
                ky = i(k, "vanafY", 112);
            }
        }
        GEBOUWD = gebouwd;
        ALLE = Collections.unmodifiableMap(plekken);
        GEBIEDEN = List.copyOf(gebieden);
        List<Muur> m = new ArrayList<>(muren.values());
        m.sort(Comparator.comparingInt(Muur::n));
        MUREN = List.copyOf(m);
        KAMMEN_X = kx;
        KAMMEN_Z = kz;
        KAMMEN_VANAF_Y = ky;
    }

    /** The arrival spot (the travel map, logging in again when nothing better is known, /tp): the square of Zuchtdorp, in zone 11 itself. */
    public static final BlockPos AANKOMST = ALLE.getOrDefault("zone11_zuchtdorp", new BlockPos(5935, 92, -3010));
    /** De Kaarskelder (hq01's camp; on zone 10's side of the line, see Z11Ids.RAND). */
    public static final BlockPos KAARSKELDER = ALLE.getOrDefault("zone11_kaarskelder", new BlockPos(5752, 72, -2706));
    /** Kamp Laatste Tree: where whoever logs out in the raid or finale copies comes back (BOUWPLAN11 6). */
    public static final BlockPos LAATSTE_TREE = ALLE.getOrDefault("zone11_laatste_tree", new BlockPos(6235, 140, -3765));

    private Z11WereldPlekken() {
    }

    @Nullable
    private static JsonObject lees(String bron) {
        try (InputStream in = Z11WereldPlekken.class.getResourceAsStream("/data/guhs/vadsrijk/zone11/plekken/" + bron + ".json")) {
            return in == null ? null : JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (Exception e) {
            com.mojang.logging.LogUtils.getLogger().error("zone11 plekken: {}.json", bron, e);
            return null;
        }
    }

    private static Gebied gebied(JsonObject o) {
        String id = o.get("id").getAsString();
        int minY = i(o, "minY", Gebieden.Laag.GEEN_MIN), maxY = i(o, "maxY", Gebieden.Laag.GEEN_MAX);
        JsonArray lv = o.getAsJsonArray("lv");
        int lv1 = lv.get(0).getAsInt(), lv2 = lv.get(1).getAsInt();
        Soort soort = Soort.valueOf(o.get("soort").getAsString().toUpperCase(java.util.Locale.ROOT));
        boolean stad = soort == Soort.STAD, keizer = o.has("keizer") && o.get("keizer").getAsBoolean();
        Gebieden.Vorm vorm = null;
        int[] doos;
        switch (o.get("vorm").getAsString()) {
            case "ovaal" -> {
                Ovaal v = new Ovaal(i(o, "cx", 0), i(o, "cz", 0), o.get("richting").getAsDouble(), o.get("lengte").getAsDouble() / 2, o.get("breedte").getAsDouble() / 2);
                vorm = v;
                doos = v.doos();
            }
            case "rond" -> {
                int cx = i(o, "cx", 0), cz = i(o, "cz", 0), r = i(o, "straal", 1);
                Gebieden.Gebied k = Gebieden.Gebied.cilinder(id, cx, cz, 0, r, minY, maxY, lv1, lv2, stad);
                return new Gebied(k, soort, i(o, "ring", 0), s(o, "biome"), null, keizer);
            }
            case "strook" -> {
                JsonArray pt = o.getAsJsonArray("punten");
                double[] xs = new double[pt.size()], zs = new double[pt.size()];
                for (int j = 0; j < pt.size(); j++) {
                    xs[j] = pt.get(j).getAsJsonArray().get(0).getAsDouble();
                    zs[j] = pt.get(j).getAsJsonArray().get(1).getAsDouble();
                }
                Strook v = new Strook(xs, zs, o.get("half").getAsDouble());
                vorm = v;
                doos = v.doos();
            }
            case "ring" -> {
                Ring v = new Ring(i(o, "cx", Z11Ids.MIDDEN_X), i(o, "cz", Z11Ids.MIDDEN_Z), o.get("binnen").getAsDouble(), o.get("buiten").getAsDouble());
                vorm = v;
                doos = v.doos();
            }
            default -> doos = new int[] {i(o, "x1", 0), i(o, "z1", 0), i(o, "x2", 0), i(o, "z2", 0)};
        }
        Gebieden.Gebied k = new Gebieden.Gebied(id, doos[0], doos[1], doos[2], doos[3], lv1, lv2, stad,
                minY > Gebieden.Laag.GEEN_MIN || maxY < Gebieden.Laag.GEEN_MAX ? Gebieden.Laag.y(minY, maxY) : null);
        return new Gebied(k, soort, i(o, "ring", 0), s(o, "biome"), vorm, keizer);
    }

    private static int i(JsonObject o, String k, int anders) {
        return o.has(k) ? o.get(k).getAsInt() : anders;
    }

    private static String s(JsonObject o, String k) {
        return o.has(k) ? o.get(k).getAsString() : "keizerrijk";
    }

    /** A turned oval: the middle of the block (cx, cz), the half axes, the direction of the long axis (0 = east, 90 = north). */
    public record Ovaal(int cx, int cz, double richting, double a, double b) implements Gebieden.Vorm {
        @Override
        public boolean bevat(double x, double z) {
            double r = Math.toRadians(richting), dx = x - (cx + 0.5), dn = (cz + 0.5) - z;
            double u = dx * Math.cos(r) + dn * Math.sin(r), v = -dx * Math.sin(r) + dn * Math.cos(r);
            return (u / a) * (u / a) + (v / b) * (v / b) <= 1;
        }

        int[] doos() {
            double r = Math.toRadians(richting);
            int hx = (int) Math.ceil(Math.hypot(a * Math.cos(r), b * Math.sin(r))), hz = (int) Math.ceil(Math.hypot(a * Math.sin(r), b * Math.cos(r)));
            return new int[] {cx - hx, cz - hz, cx + hx, cz + hz};
        }
    }

    /** A strip along a line of points, {@code half} blocks to each side (round ends). */
    public record Strook(double[] xs, double[] zs, double half) implements Gebieden.Vorm {
        @Override
        public boolean bevat(double x, double z) {
            for (int i = 0; i + 1 < xs.length; i++) {
                double ax = xs[i] + 0.5, az = zs[i] + 0.5, vx = xs[i + 1] - xs[i], vz = zs[i + 1] - zs[i];
                double l2 = vx * vx + vz * vz, t = l2 == 0 ? 0 : Math.max(0, Math.min(1, ((x - ax) * vx + (z - az) * vz) / l2));
                double px = ax + t * vx - x, pz = az + t * vz - z;
                if (px * px + pz * pz <= half * half) {
                    return true;
                }
            }
            return xs.length == 1 && Math.hypot(xs[0] + 0.5 - x, zs[0] + 0.5 - z) <= half;
        }

        int[] doos() {
            double x1 = Double.MAX_VALUE, z1 = Double.MAX_VALUE, x2 = -Double.MAX_VALUE, z2 = -Double.MAX_VALUE;
            for (int i = 0; i < xs.length; i++) {
                x1 = Math.min(x1, xs[i]);
                z1 = Math.min(z1, zs[i]);
                x2 = Math.max(x2, xs[i]);
                z2 = Math.max(z2, zs[i]);
            }
            int h = (int) Math.ceil(half);
            return new int[] {(int) Math.floor(x1) - h, (int) Math.floor(z1) - h, (int) Math.ceil(x2) + h, (int) Math.ceil(z2) + h};
        }
    }

    /** A band round (cx, cz): binnen <= distance < buiten (a ring of the Keizerrijk). Its box is cut to zone 11's tiles. */
    public record Ring(int cx, int cz, double binnen, double buiten) implements Gebieden.Vorm {
        @Override
        public boolean bevat(double x, double z) {
            double d = Math.hypot(x - cx, z - cz);
            return d >= binnen && d < buiten;
        }

        int[] doos() {
            VadsrijkZones.Zone z = VadsrijkZones.Zone.Z11;
            int r = (int) Math.ceil(buiten);
            return new int[] {Math.max(z.minX, cx - r), Math.max(z.minZ, cz - r), Math.min(z.maxX, cx + r), Math.min(z.maxZ, cz + r)};
        }
    }

    // ---- lookups ------------------------------------------------------------------------------------------------------------------
    @Nullable
    public static BlockPos plek(@Nullable String id) {
        return id == null ? null : ALLE.get(id);
    }

    /** The area at x/y/z (first match), or null outside them. */
    @Nullable
    public static Gebied gebied(double x, double y, double z) {
        for (Gebied g : GEBIEDEN) {
            if (g.bevat(x, y, z)) {
                return g;
            }
        }
        return null;
    }

    /** The area at x/z ignoring height (areas with a y-range are skipped). */
    @Nullable
    public static Gebied gebied(double x, double z) {
        for (Gebied g : GEBIEDEN) {
            if (!g.kern().gelaagd() && g.bevat(x, z)) {
                return g;
            }
        }
        return null;
    }

    @Nullable
    public static Gebied gebied(String id) {
        for (Gebied g : GEBIEDEN) {
            if (g.id().equals(id)) {
                return g;
            }
        }
        return null;
    }

    /** Distance (blocks, flat) from the middle of the Schaal. */
    public static double straal(double x, double z) {
        return Math.hypot(x - Z11Ids.MIDDEN_X, z - Z11Ids.MIDDEN_Z);
    }

    /**
     * The ring at x/z by the walls' radii (1 = land I outside Muur 1 .. 4 = De Hongertrappen, 5 = the Burcht and the Schaal; 0 = not zone
     * 11). By the nominal radius: the real wall line wobbles, so near a wall ask the area ({@link #gebied}) or the per-player barrier.
     */
    public static int ring(double x, double z) {
        if (VadsrijkZones.zoneVan(x, z) != VadsrijkZones.Zone.Z11) {
            return 0;
        }
        double r = straal(x, z);
        for (int n = 1; n <= 4; n++) {
            if (r >= Z11Ids.MUUR_STRAAL[n]) {
                return n;
            }
        }
        return 5;
    }

    @Nullable
    public static Muur muur(int n) {
        for (Muur m : MUREN) {
            if (m.n() == n) {
                return m;
            }
        }
        return null;
    }

    /** Inside De Grauwe Kammen's outline (any height)? */
    public static boolean inKammen(double x, double z) {
        boolean in = false;
        for (int i = 0, j = KAMMEN_X.length - 1; i < KAMMEN_X.length; j = i++) {
            if ((KAMMEN_Z[i] > z) != (KAMMEN_Z[j] > z) && x < (double) (KAMMEN_X[j] - KAMMEN_X[i]) * (z - KAMMEN_Z[i]) / (KAMMEN_Z[j] - KAMMEN_Z[i]) + KAMMEN_X[i]) {
                in = !in;
            }
        }
        return in;
    }

    /** Safe ground: no open-world creatures (the wezens slice uses this in its spawners). */
    public static boolean veilig(double x, double y, double z) {
        Gebied g = gebied(x, y, z);
        return g == null || g.veilig();
    }
}
