package nl.juiced.guhs.feature.vadsrijk.zone11.verhaal;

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
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.indeling.VadsrijkZones;
import nl.juiced.guhs.feature.vadsrijk.zone11.Z11Ids;
import nl.juiced.guhs.feature.vadsrijk.zone11.wereld.Z11WereldPlekken;

/**
 * Zone 11: where the story's people and things are (slice verhaal), as DATA: {@code PL/verhaal.json}, key {@code "verhaal"} (written by
 * tools/features/vadsrijk_zone11_verhaal.py from zone11_verhaal/plekken11.py). Every spot is RELATIVE to an anchor of the world
 * ({@link Z11WereldPlekken#plek}: contract, land, land1..4): {@code [anchor, dx, dy, dz]}. A land slice that puts the very same id (for example
 * {@code zone11_kaarsvet} or {@code zone11_heg}) in its own json wins: then that exact spot is used. The world's reader only takes
 * {@code "plekken"} of our file, which stays empty, so the story never overrides a land slice's id. Places of the world itself:
 * {@link #poi} falls back on {@link Z11WereldPlekken#plek}.
 */
public final class Z11VerhaalPlekken {
    public static final Map<String, BlockPos> NPC = new LinkedHashMap<>(), POI = new LinkedHashMap<>(), BRIEF = new LinkedHashMap<>(),
            VONDST = new LinkedHashMap<>();
    /** The 5 secret treasures (npc.SchatKistjes places their chests): the world's anchors (Z11Ids.SCHATTEN). */
    public static final Map<String, BlockPos> SCHAT = new LinkedHashMap<>();
    /** The 28 Kinderbriefjes: n -> the world's anchor {@code zone11_briefje_<n>}. */
    public static final Map<Integer, BlockPos> BRIEFJE = new LinkedHashMap<>();
    /** Campfire id (Z11Ids.KAMPVUREN) -> its block. */
    public static final Map<String, BlockPos> KAMPVUUR = new LinkedHashMap<>();
    /** Area id -> where the tracker points for a "go to area" objective. */
    public static final Map<String, BlockPos> GEBIED_DOEL = new LinkedHashMap<>();
    /** The melds done at places ("loop", "klik", "npc"), in file order. */
    public static final List<MeldPlek> MELD = new ArrayList<>();
    /** The finds: kind -> (objective, spots, item given, open after, lines). */
    public static final Map<String, Vondst> VONDSTEN = new LinkedHashMap<>();
    public static List<String> UITKIJK_IDS = List.of();
    /** The questions at meld spots (teksten11.KEUZE): id -> the good answer (-1: every answer is good). */
    static final Map<String, Integer> KEUZE_GOED = new LinkedHashMap<>();
    /** The quest items and keepsakes (vr_zone11_npc_<id>; the registry reads them from the same file). */
    public static final List<String> ITEMS = new ArrayList<>();
    /** How near a walked-to spot counts by default, and how far up/down. */
    static final int POI_STRAAL = 5, POI_HOOGTE = 8;

    /** One meld at its places (plekken11.M): see the Python side for the fields. */
    public record MeldPlek(String quest, String meld, String soort, List<String> plekken, int n, List<String> zin, String spreker, List<String> schakelaar,
            String map, String na, String scene, String keuze, String open, int straal, String geef, String liever) {
        public String doel() {
            return Z11Ids.MELD + ":" + meld;
        }

        /** The text key of spot i (the last one repeats). */
        @Nullable
        public String zin(int i) {
            return zin.isEmpty() ? null : zin.get(Math.min(i, zin.size() - 1));
        }

        @Nullable
        public String schakelaar(int i) {
            return i < schakelaar.size() ? schakelaar.get(i) : null;
        }
    }

    /** A find kind: its objective ("guhs:vr_zone11_npc_x" or "teller:zone11_x"), spots, the quest item it gives, its lines. */
    public record Vondst(String soort, String doel, Map<String, BlockPos> plekken, String geef, String open, List<String> zin) {
        @Nullable
        public String zin(int i) {
            return zin.isEmpty() ? null : zin.get(Math.min(i, zin.size() - 1));
        }
    }

    static {
        JsonObject v = lees();
        if (v != null) {
            JsonObject npc = v.getAsJsonObject("npc"), poi = v.getAsJsonObject("poi");
            for (Map.Entry<String, JsonElement> e : poi.entrySet()) {
                BlockPos b = spot(e.getKey(), e.getValue().getAsJsonArray(), poi);
                if (b != null) {
                    POI.put(e.getKey(), b);
                }
            }
            for (Map.Entry<String, JsonElement> e : npc.entrySet()) {
                BlockPos b = spot(e.getKey(), e.getValue().getAsJsonArray(), poi);
                if (b != null) {
                    NPC.put(e.getKey(), b);
                } else {
                    com.mojang.logging.LogUtils.getLogger().warn("zone11 verhaal: no anchor for npc {}", e.getKey());
                }
            }
            for (JsonElement e : v.getAsJsonArray("meld")) {
                JsonObject m = e.getAsJsonObject();
                MELD.add(new MeldPlek(s(m, "quest"), s(m, "meld"), s(m, "soort"), lijst(m, "plekken"), m.get("n").getAsInt(), lijst(m, "zin"), s(m, "spreker"),
                        lijst(m, "schakelaar"), s(m, "map"), s(m, "na"), s(m, "scene"), s(m, "keuze"), s(m, "open"), m.get("straal").getAsInt(), s(m, "geef"), s(m, "liever")));
            }
            for (Map.Entry<String, JsonElement> e : v.getAsJsonObject("vondst").entrySet()) {
                JsonObject o = e.getValue().getAsJsonObject();
                Map<String, BlockPos> plekken = new LinkedHashMap<>();
                for (Map.Entry<String, JsonElement> p : o.getAsJsonObject("plekken").entrySet()) {
                    BlockPos b = spot(p.getKey(), p.getValue().getAsJsonArray(), poi);
                    if (b != null) {
                        plekken.put(p.getKey(), b);
                        POI.putIfAbsent(p.getKey(), b);   // (a find spot is a place the tracker can point at too)
                    }
                }
                VONDSTEN.put(e.getKey(), new Vondst(e.getKey(), s(o, "doel"), plekken, s(o, "geef"), s(o, "open"), lijst(o, "zin")));
                VONDST.putAll(plekken);
            }
            UITKIJK_IDS = lijst(v, "uitkijk");
            if (v.has("keuze")) {
                v.getAsJsonObject("keuze").entrySet().forEach(e -> KEUZE_GOED.put(e.getKey(), e.getValue().getAsInt()));
            }
            ITEMS.addAll(lijst(v, "items"));
        }
        for (String id : Z11Ids.SCHATTEN) {
            BlockPos b = Z11WereldPlekken.plek(id);
            if (b != null) {
                SCHAT.put(id, b);
            }
        }
        for (int n = 1; n <= Z11Ids.BRIEFJES; n++) {
            BlockPos b = Z11WereldPlekken.plek(Z11Ids.briefjeVlag(n));
            if (b != null) {
                BRIEFJE.put(n, b);
            }
        }
        for (String k : Z11Ids.KAMPVUREN) {
            BlockPos b = Z11WereldPlekken.plek("zone11_kampvuur_" + k.substring(7));
            if (b != null) {
                KAMPVUUR.put(k, b);
            }
        }
        for (Z11WereldPlekken.Gebied g : Z11WereldPlekken.GEBIEDEN) {
            BlockPos b = Z11WereldPlekken.plek(g.id());
            GEBIED_DOEL.put(g.id(), b != null ? b : new BlockPos((g.kern().minX() + g.kern().maxX()) / 2, 100, (g.kern().minZ() + g.kern().maxZ()) / 2));
        }
        for (String b : Z11Ids.BRIEVEN) {   // the five letters: a spot near what they lie on
            BlockPos p = switch (b) {
                case "dubbel" -> poi("zone11_dorpspomp_zuchtdorp");
                case "ketel" -> poi("zone11_kaasgasketels");
                case "loket" -> poi("zone11_loket");
                case "grijp" -> poi("zone11_kazerne");
                default -> poi("zone11_troonbalkon");
            };
            if (p != null) {
                BRIEF.put(b, p.offset(b.equals("dubbel") ? -4 : 2, 0, b.equals("verlanglijstje") ? -2 : 2));
            }
        }
    }

    private Z11VerhaalPlekken() {
    }

    @Nullable
    private static JsonObject lees() {
        try (InputStream in = Z11VerhaalPlekken.class.getResourceAsStream("/data/guhs/vadsrijk/zone11/plekken/verhaal.json")) {
            if (in == null) {
                return null;
            }
            JsonObject o = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            return o.has("verhaal") ? o.getAsJsonObject("verhaal") : null;
        } catch (Exception e) {
            com.mojang.logging.LogUtils.getLogger().error("zone11 verhaal: verhaal.json", e);
            return null;
        }
    }

    private static String s(JsonObject o, String k) {
        return o.has(k) && !o.get(k).isJsonNull() ? o.get(k).getAsString() : "";
    }

    private static List<String> lijst(JsonObject o, String k) {
        List<String> l = new ArrayList<>();
        if (o.has(k) && o.get(k).isJsonArray()) {
            for (JsonElement e : o.getAsJsonArray(k)) {
                l.add(e.isJsonNull() ? "" : e.getAsString());
            }
        }
        return List.copyOf(l);
    }

    /** A land slice's exact spot of this id, else its anchor (the world's, or one of our own pois) plus the offset. */
    @Nullable
    private static BlockPos spot(String id, JsonArray a, JsonObject poi) {
        BlockPos exact = Z11WereldPlekken.plek(id);
        if (exact != null) {
            return exact;
        }
        String anker = a.get(0).getAsString();
        BlockPos b = Z11WereldPlekken.plek(anker);
        if (b == null && POI.containsKey(anker)) {
            b = POI.get(anker);
        }
        if (b == null && poi.has(anker) && !anker.equals(id)) {
            b = spot(anker, poi.getAsJsonArray(anker), poi);
        }
        return b == null ? null : b.offset(a.get(1).getAsInt(), a.get(2).getAsInt(), a.get(3).getAsInt());
    }

    /** Is this point in zone 11? (the only zone test; never an own box) */
    public static boolean zone11(double x, double y, double z) {
        return VadsrijkZones.zoneVan(x, y, z) == VadsrijkZones.Zone.Z11;
    }

    /** Is this point part of the Keizerrijk's story (zone 11 itself, or one of its places on zone 10's side: De Kaarskelder, De Uitmond, the Grenspoort square)? */
    public static boolean keizerrijk(double x, double y, double z) {
        if (zone11(x, y, z)) {
            return true;
        }
        for (String id : Z11Ids.RAND) {
            BlockPos b = Z11WereldPlekken.plek(id);
            if (b != null && Math.abs(b.getX() + 0.5 - x) < 40 && Math.abs(b.getZ() + 0.5 - z) < 40 && Math.abs(b.getY() - y) < 24) {
                return true;
            }
        }
        return false;
    }

    /** A story place by id: the story's own, else the world's. */
    @Nullable
    public static BlockPos poi(String id) {
        BlockPos b = POI.get(id);
        return b != null ? b : Z11WereldPlekken.plek(id);
    }

    static BlockPos poiOf(String id, BlockPos anders) {
        BlockPos b = poi(id);
        return b != null ? b : anders;
    }

    /** The good answer of a question (-1: all good). */
    static int goed(String keuze) {
        return KEUZE_GOED.getOrDefault(keuze, -1);
    }

    /** The meld at places of this quest and meld (null: none). */
    @Nullable
    public static MeldPlek meldPlek(String quest, String meld) {
        for (MeldPlek m : MELD) {
            if (m.quest().equals(quest) && m.meld().equals(meld)) {
                return m;
            }
        }
        return null;
    }

    /** A camera at a spot (pos, look-at, pos, look-at). */
    static Vec3[] camera(BlockPos b) {
        Vec3 c = Vec3.atCenterOf(b);
        return new Vec3[] {c.add(14, 10, 18), c.add(0, 4, 0), c.add(-20, 28, 24), c.add(0, 6, 0)};
    }
}
