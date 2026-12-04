package nl.juiced.guhs.feature.vadsrijk.zone10.wezens;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import nl.juiced.guhs.feature.vadsrijk.kern.Gebieden;
import nl.juiced.guhs.feature.vadsrijk.zone10.wereld.Z10WereldPlekken;

/**
 * Every spot of the zone-10 creatures (SPELEN10 1.1 and 1.3), as places IN the areas of {@link Z10WereldPlekken}: a point of a hall's turned
 * oval (fractions of its half axes, so it follows the hall when the hall slices write the real shape), a point along a gallery's strip, or
 * an anchor; the height comes from an anchor of that hall (the floor the hall slices put it on), and every spawner is a cave spawner
 * ({@code grot(minY, maxY)}: a band round that height, inside the area's own y-range). Nothing in a town, rest area or boss arena (those
 * are first in the area list and are safe: Z10WezensSpawners forbids them), at most 8 of a kind per hall.
 * <ul>
 *   <li>{@code zone10_gal_12}: Grotvleermuizen (on1), Rotsrollen; {@code zone10_glimgrot}: Grotvleermuizen round the island and the
 *       ceiling (hq02, gl5: 8), Kristalkruipers at the Zwammenwoud and the shores (gl2);</li>
 *   <li>{@code zone10_gal_23}: Rotsrollen, Grotvleermuizen; {@code zone10_dieptal}: Boorkevers on the walls, Rotsrollen on the terraces,
 *       Persknechten by the carts (never in De Put: a boss arena);</li>
 *   <li>{@code zone10_gal_35}: Kristalkruipers, Boorkevers; {@code zone10_vergeten_rijk}: Stofmotten (vr4) and Echootjes on the side floors,
 *       never on the Koningslaan;</li>
 *   <li>{@code zone10_kathedraal}: Kristalkruipers, Boorkevers (kk3), the drill crew (Boorknechten, hq06; gone per player after it) and
 *       Lavasalamanders at the edge of the lava; {@code zone10_gal_56}, {@code zone10_pers_buiten} (gp1), {@code zone10_gal_67}: Lavasalamanders
 *       at the moat and the Persknechten of the Pers;</li>
 *   <li>{@code zone10_flank_oost}: the grey old goat (rq_rotsbok), outside, one.</li>
 * </ul>
 */
public final class Z10WezensPlekken {
    private Z10WezensPlekken() {
    }

    /** A spawn spot: id, area id, level band, centre, radius, the cave band, and what lives there (kind -> how many). */
    public record Regio(String id, String gebied, int minLevel, int maxLevel, BlockPos centrum, int straal, int minY, int maxY, boolean grot,
            Map<String, Integer> wezens) {
    }

    public static final List<Regio> REGIOS = new ArrayList<>();
    /** All spots of this slice (dev command, tests). */
    public static final Map<String, BlockPos> POI = new LinkedHashMap<>();
    /** The cave band round a spot's height. */
    public static final int ONDER = 10, BOVEN = 16;

    @Nullable
    private static Z10WereldPlekken.Gebied g(String id) {
        return Z10WereldPlekken.gebied(id);
    }

    /** The height of an anchor (or the area's floor + 8 without it). */
    private static int hoogte(String anker, Z10WereldPlekken.Gebied g) {
        BlockPos b = Z10WereldPlekken.plek(anker);
        if (b != null) {
            return b.getY();
        }
        Gebieden.Laag l = g.kern().laag();
        return l == null ? 70 : l.minY() + 8;
    }

    /** A point of a turned oval: u along its long axis, v across, both -1..1 (the area's middle when it is not an oval). */
    static BlockPos ovaal(Z10WereldPlekken.Gebied g, double u, double v, int y) {
        if (g.vorm() instanceof Z10WereldPlekken.Ovaal o) {
            double r = Math.toRadians(o.richting()), uu = u * o.a(), vv = v * o.b();
            double dx = uu * Math.cos(r) - vv * Math.sin(r), dn = uu * Math.sin(r) + vv * Math.cos(r);
            return new BlockPos((int) Math.floor(o.cx() + 0.5 + dx), y, (int) Math.floor(o.cz() + 0.5 - dn));
        }
        Gebieden.Gebied k = g.kern();
        return new BlockPos((k.minX() + k.maxX()) / 2, y, (k.minZ() + k.maxZ()) / 2);
    }

    /** A point along a strip at fraction t (0..1 of its length). */
    static BlockPos strook(Z10WereldPlekken.Gebied g, double t, int y) {
        if (g.vorm() instanceof Z10WereldPlekken.Strook s && s.xs().length > 1) {
            double totaal = 0;
            for (int i = 0; i + 1 < s.xs().length; i++) {
                totaal += Math.hypot(s.xs()[i + 1] - s.xs()[i], s.zs()[i + 1] - s.zs()[i]);
            }
            double rest = t * totaal;
            for (int i = 0; i + 1 < s.xs().length; i++) {
                double l = Math.hypot(s.xs()[i + 1] - s.xs()[i], s.zs()[i + 1] - s.zs()[i]);
                if (rest <= l || i + 2 == s.xs().length) {
                    double f = l == 0 ? 0 : Math.min(1, rest / l);
                    return new BlockPos((int) Math.round(s.xs()[i] + f * (s.xs()[i + 1] - s.xs()[i])), y, (int) Math.round(s.zs()[i] + f * (s.zs()[i + 1] - s.zs()[i])));
                }
                rest -= l;
            }
        }
        Gebieden.Gebied k = g.kern();
        return new BlockPos((k.minX() + k.maxX()) / 2, y, (k.minZ() + k.maxZ()) / 2);
    }

    private static void r(String id, Z10WereldPlekken.Gebied g, BlockPos c, int straal, Object... wezens) {
        Map<String, Integer> m = new LinkedHashMap<>();
        for (int i = 0; i + 1 < wezens.length; i += 2) {
            m.put((String) wezens[i], (Integer) wezens[i + 1]);
        }
        Gebieden.Laag l = g.kern().laag();
        int min = c.getY() - ONDER, max = c.getY() + BOVEN;
        if (l != null) {
            min = Math.max(min, l.minY());
            max = Math.min(max, l.maxY());
        }
        POI.put("zone10w_" + id, c);
        REGIOS.add(new Regio("zone10w_" + id, g.id(), g.kern().minLevel(), g.kern().maxLevel(), c, straal, min, max, true, Map.copyOf(m)));
    }

    /** An open-air spot (outside the mountain). */
    private static void buiten(String id, Z10WereldPlekken.Gebied g, BlockPos c, int straal, String soort, int n) {
        POI.put("zone10w_" + id, c);
        REGIOS.add(new Regio("zone10w_" + id, g.id(), g.kern().minLevel(), g.kern().maxLevel(), c, straal, Integer.MIN_VALUE, Integer.MAX_VALUE, false, Map.of(soort, n)));
    }

    /** The spots placed on the real floors of the built halls (tools/features/zone10_spawnplekken.py); without that file the shapes' points. */
    public static final String DATA = "/data/guhs/vadsrijk/zone10/wezens/spawnplekken.json";
    /** True when the spots come from the tiles (the data file), false = the fallback of the area shapes. */
    public static final boolean OP_DE_VLOER;

    static {
        OP_DE_VLOER = uitData();
        if (!OP_DE_VLOER) {
            vul();
        }
    }

    private static boolean uitData() {
        try (java.io.InputStream in = Z10WezensPlekken.class.getResourceAsStream(DATA)) {
            if (in == null) {
                return false;
            }
            com.google.gson.JsonObject o = com.google.gson.JsonParser.parseReader(new java.io.InputStreamReader(in, java.nio.charset.StandardCharsets.UTF_8))
                    .getAsJsonObject();
            for (com.google.gson.JsonElement e : o.getAsJsonArray("plekken")) {
                com.google.gson.JsonObject r = e.getAsJsonObject();
                Z10WereldPlekken.Gebied g = g(r.get("gebied").getAsString());
                if (g == null) {
                    continue;   // (an area that no longer exists: that spot goes)
                }
                com.google.gson.JsonArray c = r.getAsJsonArray("centrum");
                BlockPos b = new BlockPos(c.get(0).getAsInt(), c.get(1).getAsInt(), c.get(2).getAsInt());
                Map<String, Integer> m = new LinkedHashMap<>();
                r.getAsJsonObject("wezens").entrySet().forEach(w -> m.put(w.getKey(), w.getValue().getAsInt()));
                boolean grot = r.get("grot").getAsBoolean();
                String id = "zone10w_" + r.get("id").getAsString();
                POI.put(id, b);
                REGIOS.add(new Regio(id, g.id(), g.kern().minLevel(), g.kern().maxLevel(), b, r.get("straal").getAsInt(),
                        grot ? r.get("minY").getAsInt() : Integer.MIN_VALUE, grot ? r.get("maxY").getAsInt() : Integer.MAX_VALUE, grot, Map.copyOf(m)));
            }
            return !REGIOS.isEmpty();
        } catch (Exception ex) {
            com.mojang.logging.LogUtils.getLogger().error("zone10 wezens: {}", DATA, ex);
            REGIOS.clear();
            POI.clear();
            return false;
        }
    }

    private static void vul() {
        Z10WereldPlekken.Gebied a;
        if ((a = g("zone10_gal_12")) != null) {
            int y = hoogte("zone10_gal_12", a);
            r("gal12_a", a, strook(a, 0.3, y), 9, "grotvleermuis", 3);
            r("gal12_b", a, strook(a, 0.75, y), 9, "grotvleermuis", 3, "rotsrol", 2);
        }
        if ((a = g("zone10_glimgrot")) != null) {
            int y = hoogte("zone10_glimgrot", a);
            BlockPos eiland = Z10WereldPlekken.plek("zone10_vleermuiseiland"), woud = Z10WereldPlekken.plek("zone10_zwammenwoud");
            r("glim_eiland", a, eiland != null ? eiland : ovaal(a, 0.1, -0.1, y), 10, "grotvleermuis", 3);
            r("glim_noord", a, ovaal(a, 0.45, 0.3, y), 11, "grotvleermuis", 3);
            r("glim_west", a, ovaal(a, -0.35, -0.45, y), 11, "grotvleermuis", 2, "kristalkruiper", 3);
            r("glim_woud", a, woud != null ? woud : ovaal(a, -0.6, 0.2, y), 10, "kristalkruiper", 4);
        }
        if ((a = g("zone10_gal_23")) != null) {
            int y = hoogte("zone10_gal_23", a);
            r("gal23_a", a, strook(a, 0.25, y), 8, "rotsrol", 3);
            r("gal23_b", a, strook(a, 0.8, y), 8, "grotvleermuis", 2);
        }
        if ((a = g("zone10_dieptal")) != null) {
            r("dieptal_west", a, ovaal(a, -0.75, 0, hoogte("zone10_schacht13", a)), 10, "boorkever", 3);
            r("dieptal_oost", a, ovaal(a, 0.75, 0, hoogte("zone10_smidse", a)), 10, "boorkever", 3, "persknecht", 2);
            r("dieptal_noord", a, ovaal(a, 0, 0.75, hoogte("zone10_lorrietoren", a)), 10, "rotsrol", 3, "persknecht", 2);
            r("dieptal_zuid", a, ovaal(a, -0.35, -0.75, hoogte("zone10_mijnbel", a)), 10, "rotsrol", 3);
        }
        if ((a = g("zone10_gal_35")) != null) {
            int y = hoogte("zone10_gal_35", a);
            r("gal35_a", a, strook(a, 0.3, y), 9, "kristalkruiper", 3);
            r("gal35_b", a, strook(a, 0.75, y), 9, "boorkever", 3);
        }
        if ((a = g("zone10_vergeten_rijk")) != null) {
            int y = hoogte("zone10_vergeten_rijk", a);
            r("rijk_1", a, ovaal(a, -0.5, 0.6, y), 11, "stofmot", 2, "echootje", 1);
            r("rijk_2", a, ovaal(a, 0.3, 0.6, y), 11, "stofmot", 2, "echootje", 1);
            r("rijk_3", a, ovaal(a, -0.3, -0.6, y), 11, "stofmot", 2, "echootje", 1);
            r("rijk_4", a, ovaal(a, 0.5, -0.6, y), 11, "stofmot", 2, "echootje", 1);
        }
        if ((a = g("zone10_kathedraal")) != null) {
            int y = hoogte("zone10_kathedraal", a);
            r("kath_a", a, ovaal(a, 0.6, 0.45, y), 11, "kristalkruiper", 2, "boorknecht", 3);
            r("kath_b", a, ovaal(a, 0.6, -0.45, y), 11, "kristalkruiper", 2, "lavasalamander", 2);
            r("kath_c", a, ovaal(a, 0, 0.7, y), 11, "kristalkruiper", 2, "boorkever", 2);
            r("kath_d", a, ovaal(a, 0, -0.7, y), 11, "boorkever", 2, "boorknecht", 3);
            r("kath_e", a, ovaal(a, -0.45, -0.6, y), 11, "boorkever", 2, "boorknecht", 2, "lavasalamander", 2);
        }
        if ((a = g("zone10_gal_56")) != null) {
            int y = hoogte("zone10_gal_56", a);
            r("gal56_a", a, strook(a, 0.12, y), 8, "lavasalamander", 2, "persknecht", 2);   // (the rest of the strip is De Laatste Vuur and the kade)
        }
        if ((a = g("zone10_pers_buiten")) != null) {
            int y = hoogte("zone10_pers", a);
            r("pers_1", a, ovaal(a, 0.6, 0.5, y), 11, "lavasalamander", 3, "persknecht", 2);
            r("pers_2", a, ovaal(a, -0.6, 0.5, y), 11, "persknecht_stoker", 2, "persknecht_stempelaar", 2);
            r("pers_3", a, ovaal(a, 0.6, -0.5, y), 11, "lavasalamander", 3, "persknecht_stoker", 2);
            r("pers_4", a, ovaal(a, -0.6, -0.5, y), 11, "persknecht", 2, "persknecht_stempelaar", 2);
        }
        if ((a = g("zone10_gal_67")) != null) {
            int y = hoogte("zone10_gal_67", a);
            r("gal67_a", a, strook(a, 0.25, y), 9, "persknecht", 2, "persknecht_stempelaar", 2);
            r("gal67_b", a, strook(a, 0.8, y), 9, "persknecht_stoker", 2);
        }
        if ((a = g("zone10_flank_oost")) != null) {
            BlockPos f = Z10WereldPlekken.plek("zone10_flank_oost");
            buiten("bok", a, f != null ? f : ovaal(a, 0, 0, 100), 6, "oude_bok", 1);
        }
    }

    /** The spots a creature kind is hunted at (in an area, or anywhere with null). */
    public static List<Regio> regios(String soort, @Nullable String gebied) {
        return REGIOS.stream().filter(r -> r.wezens().containsKey(soort) && (gebied == null || r.gebied().equals(gebied))).toList();
    }

    /** How many of a kind live in an area at once. */
    public static int tegelijk(String soort, String gebied) {
        return regios(soort, gebied).stream().mapToInt(r -> r.wezens().get(soort)).sum();
    }

    /** A tp spot per region (dev command). */
    public static Map<String, BlockPos> tpPlekken() {
        Map<String, BlockPos> m = new LinkedHashMap<>();
        POI.forEach((id, b) -> m.put(id.substring(8), b));
        return m;
    }
}
