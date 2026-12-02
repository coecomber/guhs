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
 * land slice's: the spots below are its FINAL ids from guhs_vw_tools/NIEMANDSLAND.md (nl_karavaanrust_guh, nl_brugwachter,
 * nl_vissersplek, nl_bloemenweide_slaper, nl_uitkijktoren(_top), nl_omgevallen_kar_knuffel, nl_kampvuur_oostweg/_saffraanweg). NPCs snap to the nearest floor at runtime (Npcs.zet).
 * Keys: {@code npc:<id>}, {@code poi:<id>}, {@code vondst:<kind>:<n>}, {@code knuffel:<id>} (checked by tools/features/vadsrijk_nl_leven.py).
 */
public final class NlPlekken {
    private NlPlekken() {
    }

    static final Map<String, BlockPos> ALLE = Map.ofEntries(
            // caravan rest where the desert turns green (nl_karavaanrust 3700, -1235)
            Map.entry("npc:nl_karavaanguh", new BlockPos(3693, 65, -1231)),
            Map.entry("npc:nl_karavaanwacht", new BlockPos(3700, 65, -1236)),
            Map.entry("poi:z7_nl_karavaanrust", new BlockPos(3698, 65, -1236)),
            // the bridge keeper (nl_brugwachter 3905, -1362; the bridge 3880, -1390)
            Map.entry("npc:nl_brugwachter", new BlockPos(3890, 66, -1361)),
            Map.entry("poi:z7_nl_kist", new BlockPos(3872, 65, -1365)),   // (1.11.6: was -1374, in the river beside the bridge; now the sand of the south bank)
            // the jetty at De Vadsstroom (nl_vissersplek 4000, -1428)
            Map.entry("npc:nl_visser", new BlockPos(4008, 65, -1434)),
            Map.entry("poi:z7_nl_steiger", new BlockPos(4008, 65, -1440)),
            Map.entry("vondst:z7_nl_dobber:1", new BlockPos(4019, 64, -1435)),   // (1.11.6: was (4014, -1446), up on the grass; now washed ashore east of the jetty)
            // the flower meadow with the picnic blanket (nl_bloemenweide 3760, -1505)
            Map.entry("npc:nl_slaper", new BlockPos(3759, 66, -1504)),
            Map.entry("poi:z7_nl_weide", new BlockPos(3760, 66, -1505)),
            Map.entry("vondst:z7_nl_bloemen:1", new BlockPos(3770, 66, -1498)),
            Map.entry("vondst:z7_nl_bloemen:2", new BlockPos(3750, 66, -1512)),
            Map.entry("vondst:z7_nl_bloemen:3", new BlockPos(3766, 66, -1516)),
            // the ruined lookout tower (nl_uitkijktoren 4150, -1300)
            Map.entry("npc:nl_kampvuurguh", new BlockPos(4146, 67, -1304)),
            Map.entry("poi:z7_nl_uitkijktoren", new BlockPos(4150, 81, -1300)),
            // the overturned cart with a knuffel (nl_omgevallen_kar 4300, -1455)
            Map.entry("knuffel:knuffel_kar", new BlockPos(4297, 69, -1426)),
            // travellers on their way to the Piep Paradijs, along the roads
            Map.entry("npc:nl_reiziger_1", new BlockPos(3852, 65, -1245)),
            Map.entry("npc:nl_reiziger_2", new BlockPos(3885, 66, -1470)),
            Map.entry("npc:nl_reiziger_3", new BlockPos(3860, 66, -1580)),
            Map.entry("npc:nl_reiziger_4", new BlockPos(4292, 69, -1424)),
            Map.entry("npc:nl_reiziger_5", new BlockPos(4155, 67, -1295)),
            // the Pluimguh stable (request 2026-11-28; land's finals nl_pluimguhstal(_meester), nl_pluimguhstal_baan_1..3, baan = start/finish)
            Map.entry("npc:nl_pluimmeester", new BlockPos(3649, 66, -1305)),
            Map.entry("poi:z7_nl_pluimguhstal", new BlockPos(3651, 66, -1300)),
            Map.entry("vondst:z7_nl_veren:1", new BlockPos(3655, 66, -1296)),
            Map.entry("vondst:z7_nl_veren:2", new BlockPos(3657, 66, -1306)),
            Map.entry("vondst:z7_nl_veren:3", new BlockPos(3650, 66, -1310)),
            Map.entry("poi:z7_nl_baan_1", new BlockPos(3622, 66, -1313)),
            Map.entry("poi:z7_nl_baan_2", new BlockPos(3598, 66, -1300)),
            Map.entry("poi:z7_nl_baan_3", new BlockPos(3622, 66, -1287)),
            Map.entry("poi:z7_nl_baan_4", new BlockPos(3646, 66, -1300)),
            // travellers resting at campfires along the other mainland roads (land's nl_kampvuur_*: stand spot 2 east of the fire)
            Map.entry("npc:nl_reiziger_6", new BlockPos(4731, 78, -2020)),
            Map.entry("npc:nl_reiziger_7", new BlockPos(4568, 69, -622)));

    public static final Map<String, BlockPos> NPC = new LinkedHashMap<>();
    public static final Map<String, BlockPos> POI = new LinkedHashMap<>();
    public static final Map<String, BlockPos> KNUFFEL = new LinkedHashMap<>();
    /** Finds per kind ("z7_nl_dobber" -> "dobber_1" -> spot), only while their quest runs ({@link #VONDST_QUEST}). */
    public static final Map<String, Map<String, BlockPos>> VONDST = new LinkedHashMap<>();
    public static final Map<String, String> VONDST_QUEST = Map.of("z7_nl_dobber", "z7_nl_dobber", "z7_nl_bloemen", "z7_nl_picknick", "z7_nl_veren", "z7_nl_pluim1");
    public static final List<String> UITKIJK_IDS = List.of("z7_nl_uitkijktoren");
    /** The travel campfire at the caravan rest (the land slice places the block). */
    public static final BlockPos KAMPVUUR = new BlockPos(3698, 65, -1236);
    /** Every campfire of no-man's-land by id (the caravan rest, land's {@code nl_kampvuur_*}): the Verkenningsboek's names and spots. */
    public static final Map<String, BlockPos> KAMPVUREN = new LinkedHashMap<>();
    /** Land's old Imperial boundary posts: found by walking up to them (Verkenningsboek). */
    public static final Map<String, BlockPos> GRENSPALEN = new LinkedHashMap<>();
    /** Land's sights: found by walking up to them (Verkenningsboek). */
    public static final Map<String, BlockPos> PLEKJES = new LinkedHashMap<>();
    public static final int POI_STRAAL = 5, POI_HOOGTE = 8, VIND_STRAAL = 4, VIND_HOOGTE = 5;

    static {
        // NIEMANDSLAND.md, the finals. What lies in the Grauwe nevel (kieszones, keizerzone) is only in the book once the nevel opens.
        KAMPVUREN.put("nl_karavaanrust", KAMPVUUR);
        KAMPVUREN.put("nl_kampvuur_saffraanweg", new BlockPos(4566, 69, -622));
        KAMPVUREN.put("nl_kampvuur_lange_vinger", new BlockPos(5568, 68, -816));
        KAMPVUREN.put("nl_kampvuur_oostweg", new BlockPos(4729, 78, -2020));
        KAMPVUREN.put("nl_kampvuur_noordweg", new BlockPos(4572, 70, -2706));
        KAMPVUREN.put("nl_kampvuur_keizerweg", new BlockPos(5980, 92, -2484));
        KAMPVUREN.put("nl_kampvuur_grauwe_weg", new BlockPos(5538, 85, -3190));
        KAMPVUREN.put("nl_kampvuur_kleinweg", new BlockPos(5788, 77, -1786));
        GRENSPALEN.put("nl_grenspaal_saffraanweg", new BlockPos(4415, 73, -683));
        GRENSPALEN.put("nl_grenspaal_oostweg", new BlockPos(4916, 74, -2152));
        GRENSPALEN.put("nl_grenspaal_kleinweg", new BlockPos(5859, 74, -1665));
        GRENSPALEN.put("nl_grenspaal_keizerweg", new BlockPos(6058, 95, -2623));
        GRENSPALEN.put("nl_grenspaal_noordweg", new BlockPos(4696, 71, -2892));
        PLEKJES.put("nl_karavaanrust", new BlockPos(3693, 65, -1231));
        PLEKJES.put("nl_pluimguhstal", new BlockPos(3651, 66, -1300));
        PLEKJES.put("nl_brugwachter", new BlockPos(3890, 66, -1361));
        PLEKJES.put("nl_wegwijzer_kruispunt", new BlockPos(3862, 65, -1314));
        PLEKJES.put("nl_wegwijzer_saffraan", new BlockPos(4322, 73, -725));
        PLEKJES.put("nl_uitzichtbank", new BlockPos(3819, 65, -1400));
        PLEKJES.put("nl_vissersplek", new BlockPos(4008, 65, -1434));
        PLEKJES.put("nl_bloemenweide", new BlockPos(3760, 66, -1505));
        PLEKJES.put("nl_omgevallen_kar", new BlockPos(4294, 69, -1428));
        PLEKJES.put("nl_picknickplek", new BlockPos(4597, 71, -1920));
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
