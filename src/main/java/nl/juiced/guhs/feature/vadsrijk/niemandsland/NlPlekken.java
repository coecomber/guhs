package nl.juiced.guhs.feature.vadsrijk.niemandsland;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import nl.juiced.guhs.feature.vadsrijk.indeling.VadsrijkZones;

/**
 * Round 3, slice leven: every spot of the life in no-man's-land between Het Zijdeland (zone 6) and Vadswatt (zone 7). The terrain
 * and the little buildings (caravan rest, bridge-keeper's cottage, jetty, flower meadow, lookout tower, overturned cart) are the
 * land slice's: its spot ids are published in guhs_vw_tools/NIEMANDSLAND.md; until they exist these are the round-3 target
 * coordinates (ground height read from the placeholder tiles). NPCs snap to the nearest floor at runtime (Npcs.zet).
 * Keys: {@code npc:<id>}, {@code poi:<id>}, {@code vondst:<kind>:<n>}, {@code knuffel:<id>} (checked by tools/features/vadsrijk_nl_leven.py).
 */
public final class NlPlekken {
    private NlPlekken() {
    }

    static final Map<String, BlockPos> ALLE = Map.ofEntries(
            // caravan rest where the desert turns green (nl_karavaanrust 3700, -1235)
            Map.entry("npc:nl_karavaanguh", new BlockPos(3703, 65, -1238)),
            Map.entry("npc:nl_karavaanwacht", new BlockPos(3697, 65, -1232)),
            Map.entry("poi:z7_nl_karavaanrust", new BlockPos(3700, 65, -1235)),
            // the bridge keeper (nl_brugwachter 3905, -1362; the bridge 3880, -1390)
            Map.entry("npc:nl_brugwachter", new BlockPos(3905, 65, -1362)),
            Map.entry("poi:z7_nl_kist", new BlockPos(3872, 65, -1372)),
            // the jetty at De Vadsstroom (nl_vissersplek 4000, -1428)
            Map.entry("npc:nl_visser", new BlockPos(4000, 64, -1424)),
            Map.entry("poi:z7_nl_steiger", new BlockPos(4000, 64, -1420)),
            Map.entry("vondst:z7_nl_dobber:1", new BlockPos(4012, 64, -1416)),
            // the flower meadow with the picnic blanket (nl_bloemenweide 3760, -1505)
            Map.entry("npc:nl_slaper", new BlockPos(3760, 66, -1505)),
            Map.entry("poi:z7_nl_weide", new BlockPos(3760, 66, -1505)),
            Map.entry("vondst:z7_nl_bloemen:1", new BlockPos(3770, 64, -1498)),
            Map.entry("vondst:z7_nl_bloemen:2", new BlockPos(3750, 65, -1512)),
            Map.entry("vondst:z7_nl_bloemen:3", new BlockPos(3766, 67, -1514)),
            // the ruined lookout tower (nl_uitkijktoren 4150, -1300)
            Map.entry("npc:nl_kampvuurguh", new BlockPos(4142, 68, -1306)),
            Map.entry("poi:z7_nl_uitkijktoren", new BlockPos(4150, 67, -1300)),
            // the overturned cart with a knuffel (nl_omgevallen_kar 4300, -1455)
            Map.entry("knuffel:knuffel_kar", new BlockPos(4300, 65, -1455)),
            // travellers on their way to the Piep Paradijs, along the roads
            Map.entry("npc:nl_reiziger_1", new BlockPos(3870, 66, -1250)),
            Map.entry("npc:nl_reiziger_2", new BlockPos(3885, 66, -1470)),
            Map.entry("npc:nl_reiziger_3", new BlockPos(3860, 66, -1580)),
            Map.entry("npc:nl_reiziger_4", new BlockPos(4295, 65, -1448)),
            Map.entry("npc:nl_reiziger_5", new BlockPos(4155, 68, -1295)));

    public static final Map<String, BlockPos> NPC = new LinkedHashMap<>();
    public static final Map<String, BlockPos> POI = new LinkedHashMap<>();
    public static final Map<String, BlockPos> KNUFFEL = new LinkedHashMap<>();
    /** Finds per kind ("z7_nl_dobber" -> "dobber_1" -> spot), only while their quest runs ({@link #VONDST_QUEST}). */
    public static final Map<String, Map<String, BlockPos>> VONDST = new LinkedHashMap<>();
    public static final Map<String, String> VONDST_QUEST = Map.of("z7_nl_dobber", "z7_nl_dobber", "z7_nl_bloemen", "z7_nl_picknick");
    public static final List<String> UITKIJK_IDS = List.of("z7_nl_uitkijktoren");
    /** The travel campfire at the caravan rest (the land slice places the block). */
    public static final BlockPos KAMPVUUR = new BlockPos(3699, 65, -1236);
    public static final int POI_STRAAL = 5, POI_HOOGTE = 8, VIND_STRAAL = 4, VIND_HOOGTE = 5;

    static {
        List<String> k = new java.util.ArrayList<>(ALLE.keySet());
        java.util.Collections.sort(k);
        for (String s : k) {
            String[] d = s.split(":");
            BlockPos b = ALLE.get(s);
            switch (d[0]) {
                case "npc" -> NPC.put(d[1], b);
                case "poi" -> POI.put(d[1], b);
                case "knuffel" -> KNUFFEL.put(d[1], b);
                case "vondst" -> VONDST.computeIfAbsent(d[1], x -> new LinkedHashMap<>()).put(d[1].substring(6) + "_" + d[2], b);
                default -> {
                }
            }
        }
    }

    @Nullable
    public static BlockPos poi(String id) {
        return POI.get(id);
    }

    /**
     * The stretch of no-man's-land between the Zijdeland and Vadswatt where this life is (any height; never inside a zone's box:
     * 3D zone lookup).
     */
    public static boolean tussen67(double x, double y, double z) {
        return x >= 3480 && x < 4480 && z >= -1640 && z < -1040 && VadsrijkZones.zoneVan(x, y, z) == null;
    }
}
