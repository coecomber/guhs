package nl.juiced.guhs.feature.vadsrijk.zone10.wereld;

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
import net.minecraft.core.BlockPos;
import nl.juiced.guhs.feature.vadsrijk.kern.Gebieden;

/**
 * Every position and area of zone 10 "De Holle Berg" (tiles tx 73..90, tz -58..-34; local = world), as DATA:
 * {@code data/guhs/vadsrijk/zone10/plekken/<bron>.json} for every source of {@link #BRONNEN}, in that order; a later source overrides a place or
 * an area with the same id (an area keeps its place in the list; a new area goes in front of the last one, {@code zone10_berg}). The
 * contract's file ({@code tools/features/vadsrijk_zone10_contract.py}) is PROVISIONAL (RENDERS_HOLLEBERG + BOUWPLAN10, spots inside a hall
 * guessed); the land and hall slices write their own file with the real spots. The ids are FINAL (guhs_vw_tools/Z10_IDS.md). Look spots
 * up by id ({@link #plek}), never copy a number. The zone's border is only {@code VadsrijkZones.zoneVan(x, y, z) == Zone.Z10}.
 * <p>Format: {@code {"gebouwd": bool, "plekken": {id: [x, y, z]}, "gebieden": [{id, vorm: ovaal|rond|strook|doos, ..., minY, maxY,
 * soort: stad|rust|wild|baas|kerker|leeg, lv: [a, b], hal: 0..7, biome}]}}; ovaal: cx, cz, richting (0 = east, 90 = north), lengte,
 * breedte; rond: cx, cz, straal; strook: punten [[x, z], ...], half; doos: x1, z1, x2, z2.
 */
public final class Z10WereldPlekken {
    /** The sources in reading order (a missing file is skipped). */
    public static final List<String> BRONNEN = List.of("contract", "land", "hal1", "hal2", "hal3", "hal4", "hal5", "hal6", "hal7", "verhaal", "kerker", "raid");
    public static final int MIN_LEVEL = 84, MAX_LEVEL = 92;

    /** What an area is for (BOUWPLAN10 1.4): in a town, a rest area, the empty mountain and a boss arena nothing spawns by itself. */
    public enum Soort {
        STAD, RUST, WILD, BAAS, KERKER, LEEG
    }

    /** An area: its kern area (box + y-range; the turned oval or strip is its {@link Gebieden#VORMEN} entry), what it is, its hall, biome. */
    public record Gebied(Gebieden.Gebied kern, Soort soort, int hal, String biome, @Nullable Gebieden.Vorm vorm) {
        public String id() {
            return kern.id();
        }

        public boolean stad() {
            return soort == Soort.STAD;
        }

        /** No open-world creatures here (town, rest, empty mountain, boss arena). */
        public boolean veilig() {
            return soort != Soort.WILD && soort != Soort.KERKER;
        }

        public String naamKey() {
            return kern.naamKey();
        }

        public boolean bevat(double x, double y, double z) {
            return kern.bevat(x, z) && (vorm == null || vorm.bevat(x, z)) && (kern.laag() == null || kern.laag().bevatY(y));
        }

        public boolean bevat(double x, double z) {
            return kern.bevat(x, z) && (vorm == null || vorm.bevat(x, z));
        }
    }

    /** True once a source after the contract says it holds the real map ("gebouwd": true). */
    public static final boolean GEBOUWD;
    public static final Map<String, BlockPos> ALLE;
    /** First match wins; the last one is the whole zone ({@code zone10_berg}). */
    public static final List<Gebied> GEBIEDEN;

    static {
        Map<String, BlockPos> plekken = new LinkedHashMap<>();
        List<Gebied> gebieden = new ArrayList<>();
        boolean gebouwd = false;
        for (String bron : BRONNEN) {
            JsonObject o = lees(bron);
            if (o == null) {
                continue;
            }
            gebouwd |= o.has("gebouwd") && o.get("gebouwd").getAsBoolean();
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
                    } else if (!gebieden.isEmpty() && gebieden.get(gebieden.size() - 1).id().equals("zone10_berg")) {
                        gebieden.add(gebieden.size() - 1, g);
                    } else {
                        gebieden.add(g);
                    }
                }
            }
        }
        GEBOUWD = gebouwd;
        ALLE = Collections.unmodifiableMap(plekken);
        GEBIEDEN = List.copyOf(gebieden);
    }

    /** The arrival spot (travel map, logging in again, /tp): Onderdak's square. */
    public static final BlockPos ONDERDAK = ALLE.getOrDefault("zone10_onderdak", new BlockPos(5246, 76, -2371));

    private Z10WereldPlekken() {
    }

    @Nullable
    private static JsonObject lees(String bron) {
        try (InputStream in = Z10WereldPlekken.class.getResourceAsStream("/data/guhs/vadsrijk/zone10/plekken/" + bron + ".json")) {
            return in == null ? null : JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (Exception e) {
            com.mojang.logging.LogUtils.getLogger().error("zone10 plekken: {}.json", bron, e);
            return null;
        }
    }

    private static Gebied gebied(JsonObject o) {
        String id = o.get("id").getAsString();
        int minY = i(o, "minY", Gebieden.Laag.GEEN_MIN), maxY = i(o, "maxY", Gebieden.Laag.GEEN_MAX);
        JsonArray lv = o.getAsJsonArray("lv");
        int lv1 = lv.get(0).getAsInt(), lv2 = lv.get(1).getAsInt();
        Soort soort = Soort.valueOf(o.get("soort").getAsString().toUpperCase(java.util.Locale.ROOT));
        boolean stad = soort == Soort.STAD;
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
                return new Gebied(k, soort, i(o, "hal", 0), s(o, "biome"), null);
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
            default -> doos = new int[] {i(o, "x1", 0), i(o, "z1", 0), i(o, "x2", 0), i(o, "z2", 0)};
        }
        Gebieden.Gebied k = new Gebieden.Gebied(id, doos[0], doos[1], doos[2], doos[3], lv1, lv2, stad,
                minY > Gebieden.Laag.GEEN_MIN || maxY < Gebieden.Laag.GEEN_MAX ? Gebieden.Laag.y(minY, maxY) : null);
        return new Gebied(k, soort, i(o, "hal", 0), s(o, "biome"), vorm);
    }

    private static int i(JsonObject o, String k, int anders) {
        return o.has(k) ? o.get(k).getAsInt() : anders;
    }

    private static String s(JsonObject o, String k) {
        return o.has(k) ? o.get(k).getAsString() : "holleberg";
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

    /** The area at x/z without a height (the halls and galleries, all with a y-range, are skipped: outside, flanks, the mountain). */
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

    /** The hall (1..7) at x/y/z, 0 = none (outside, a gallery, the rock). Sub-areas count for their hall (the steiger is hall 2). */
    public static int hal(double x, double y, double z) {
        Gebied g = gebied(x, y, z);
        return g == null ? 0 : g.hal();
    }

    /** Safe ground: no open-world creatures (the wezens slice uses this in Spawners.VERBODEN). */
    public static boolean veilig(double x, double y, double z) {
        Gebied g = gebied(x, y, z);
        return g == null || g.veilig();
    }
}
