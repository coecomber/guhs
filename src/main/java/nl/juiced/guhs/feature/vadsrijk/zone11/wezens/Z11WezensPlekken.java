package nl.juiced.guhs.feature.vadsrijk.zone11.wezens;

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
import nl.juiced.guhs.feature.vadsrijk.zone11.wereld.Z11WereldPlekken;

/**
 * Every spot of the zone-11 creatures and non-enemies, as DATA: {@code data/guhs/vadsrijk/zone11/wezens/spawnplekken.json}, written by
 * {@code tools/features/zone11_spawnplekken.py} (it reads the areas of {@code zone11/plekken/*.json} in Z11WereldPlekken's order and, where
 * the tiles are built, puts every spot on a real floor; rerun it when land1..4 change their floors). What lives where (SPELEN11 1.5,
 * BOUWPLAN11 1.3): Holschapen, Leegkraaien and Dorpstellers in land I; Pijpslangen, Pluisspoken and Pompknechten in land II (the Pluismolen,
 * round Pompstation Zuid); Posterschimmen, Holhonden, Klerken and Stempelaars in Grauwhoven (a band per terrace so nothing spawns on a roof)
 * and the Stempelpaleis; Holle Wachters and Grijpers on De Hongertrappen and in De Grijpkazerne; the asked kinds again in each
 * {@code zone11_restgrauw_<n>} corner. Never in a town, rest area, the empty land or a boss arena (Z11WezensSpawners forbids it too).
 * <p>{@code figuren}: where the holle guhs, the skinny Blubs and mice and the caged guhs stand (Z11Beestjes).
 */
public final class Z11WezensPlekken {
    /** A spawn spot: id, area, land (1..4, 11..14 = restgrauw corner of land n), level band, centre, radius, the cave band, what lives there. */
    public record Regio(String id, String gebied, int ring, int minLevel, int maxLevel, BlockPos centrum, int straal, int minY, int maxY, boolean grot,
            Map<String, Integer> wezens) {
    }

    /** Where a non-enemy figure stands: id (stable: the player's fed state keys on it), kind, spot, land. */
    public record Figuur(String id, String soort, BlockPos plek, int ring) {
    }

    public static final String DATA = "/data/guhs/vadsrijk/zone11/wezens/spawnplekken.json";
    public static final List<Regio> REGIOS = new ArrayList<>();
    public static final List<Figuur> FIGUREN = new ArrayList<>();
    private static final Map<String, Regio> PER_ID = new LinkedHashMap<>();
    /** The level band of each kind (SPELEN11 1.1, 1.3), cut to its area's band. */
    public static final Map<String, int[]> LV = Map.ofEntries(Map.entry("holschaap", new int[] {92, 93}), Map.entry("leegkraai", new int[] {92, 94}),
            Map.entry("dorpsteller", new int[] {92, 94}), Map.entry("pijpslang", new int[] {94, 96}), Map.entry("pluisspook", new int[] {94, 96}),
            Map.entry("pompknecht", new int[] {94, 96}), Map.entry("posterschim", new int[] {96, 98}), Map.entry("holhond", new int[] {96, 98}),
            Map.entry("klerk", new int[] {96, 98}), Map.entry("stempelaar", new int[] {96, 98}), Map.entry("holle_wachter", new int[] {98, 99}),
            Map.entry("grijper", new int[] {98, 99}));
    public static final boolean GELADEN;

    static {
        GELADEN = lees();
    }

    private Z11WezensPlekken() {
    }

    private static boolean lees() {
        try (InputStream in = Z11WezensPlekken.class.getResourceAsStream(DATA)) {
            if (in == null) {
                return false;
            }
            JsonObject o = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            for (JsonElement e : o.getAsJsonArray("plekken")) {
                JsonObject r = e.getAsJsonObject();
                Z11WereldPlekken.Gebied g = Z11WereldPlekken.gebied(r.get("gebied").getAsString());
                if (g == null) {
                    continue;   // (an area that no longer exists: that spot goes)
                }
                JsonArray c = r.getAsJsonArray("centrum");
                BlockPos b = new BlockPos(c.get(0).getAsInt(), c.get(1).getAsInt(), c.get(2).getAsInt());
                Map<String, Integer> m = new LinkedHashMap<>();
                r.getAsJsonObject("wezens").entrySet().forEach(w -> m.put(w.getKey(), w.getValue().getAsInt()));
                boolean grot = r.get("grot").getAsBoolean();
                int ring = ring(g);
                String id = "zone11w_" + r.get("id").getAsString();
                Regio regio = new Regio(id, g.id(), ring, g.kern().minLevel(), g.kern().maxLevel(), b, r.get("straal").getAsInt(),
                        grot ? r.get("minY").getAsInt() : Integer.MIN_VALUE, grot ? r.get("maxY").getAsInt() : Integer.MAX_VALUE, grot, Map.copyOf(m));
                REGIOS.add(regio);
                PER_ID.put(id, regio);
            }
            if (o.has("figuren")) {
                for (JsonElement e : o.getAsJsonArray("figuren")) {
                    JsonObject f = e.getAsJsonObject();
                    JsonArray c = f.getAsJsonArray("plek");
                    BlockPos b = new BlockPos(c.get(0).getAsInt(), c.get(1).getAsInt(), c.get(2).getAsInt());
                    FIGUREN.add(new Figuur(f.get("id").getAsString(), f.get("soort").getAsString(), b, f.has("ring") ? f.get("ring").getAsInt()
                            : Math.max(1, Z11WereldPlekken.ring(b.getX() + 0.5, b.getZ() + 0.5))));
                }
            }
            return !REGIOS.isEmpty();
        } catch (Exception ex) {
            com.mojang.logging.LogUtils.getLogger().error("zone11 wezens: {}", DATA, ex);
            REGIOS.clear();
            FIGUREN.clear();
            PER_ID.clear();
            return false;
        }
    }

    /** The land of an area: its ring, or 10 + n for the restgrauw corner of land n. */
    public static int ring(Z11WereldPlekken.Gebied g) {
        if (g.id().startsWith("zone11_restgrauw_")) {
            try {
                return 10 + Integer.parseInt(g.id().substring("zone11_restgrauw_".length()));
            } catch (NumberFormatException ignored) {
                return g.ring();
            }
        }
        return g.ring();
    }

    @Nullable
    public static Regio regio(String id) {
        return PER_ID.get(id);
    }

    /** The land of a spawner id {@code z11wezens:<spot>#<kind>} (0 = not ours). */
    public static int ringVanSpawner(String spawner) {
        if (!spawner.startsWith("z11wezens:")) {
            return 0;
        }
        int h = spawner.indexOf('#');
        Regio r = PER_ID.get(spawner.substring("z11wezens:".length(), h < 0 ? spawner.length() : h));
        return r == null ? 0 : r.ring();
    }

    /** The level band of a kind in a spot (the kind's own band cut to the area's; the kind's band when they do not meet). */
    public static int[] levels(String soort, Regio r) {
        int[] s = LV.getOrDefault(soort, new int[] {r.minLevel(), r.maxLevel()});
        int a = Math.max(s[0], r.minLevel()), b = Math.min(s[1], r.maxLevel());
        return a <= b ? new int[] {a, b} : s;
    }

    /** The spots a kind is hunted at (in an area, or anywhere with null). */
    public static List<Regio> regios(String soort, @Nullable String gebied) {
        return REGIOS.stream().filter(r -> r.wezens().containsKey(soort) && (gebied == null || r.gebied().equals(gebied))).toList();
    }

    /** How many of a kind live in an area at once. */
    public static int tegelijk(String soort, String gebied) {
        return regios(soort, gebied).stream().mapToInt(r -> r.wezens().get(soort)).sum();
    }

    public static List<Figuur> figuren(String soort) {
        return FIGUREN.stream().filter(f -> f.soort().equals(soort)).toList();
    }

    /** A tp spot per spot (dev command). */
    public static Map<String, BlockPos> tpPlekken() {
        Map<String, BlockPos> m = new LinkedHashMap<>();
        for (Regio r : REGIOS) {
            m.put(r.id().substring("zone11w_".length()), r.centrum());
        }
        return m;
    }
}
