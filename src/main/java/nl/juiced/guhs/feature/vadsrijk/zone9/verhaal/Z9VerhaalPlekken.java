package nl.juiced.guhs.feature.vadsrijk.zone9.verhaal;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.indeling.VadsrijkZones;
import nl.juiced.guhs.feature.vadsrijk.zone9.wereld.Z9WereldPlekken;

/**
 * Zone 9: where the story's people and things are. The GENERATED part (NPCs, finds, strips, letters, treasures, quest places) comes from
 * tools/vadsrijk/zone9/verhaalplek9.py (relative to the builders' anchors; run again once the real map is there). Places of the world
 * itself are always looked up live, by id, in {@link Z9WereldPlekken#plek}.
 */
public final class Z9VerhaalPlekken {
    private Z9VerhaalPlekken() {
    }

    /** Every story spot, generated (keys npc:, poi:, vondst:kind:n, strook:n, schat:, brief:). */
    static final Map<String, BlockPos> ALLE = Map.ofEntries(
            // GENERATED-BEGIN by tools/vadsrijk/zone9/verhaalplek9.py (do not edit by hand)
            Map.entry("npc:z9_kantlijn", new BlockPos(5983, 69, -991)),
            Map.entry("npc:z9_voetnoot", new BlockPos(6017, 69, -987)),
            Map.entry("npc:z9_zetfout", new BlockPos(5988, 69, -970)),
            Map.entry("npc:z9_garen", new BlockPos(5999, 69, -967)),
            Map.entry("npc:z9_leeslamp", new BlockPos(5996, 69, -1004)),
            Map.entry("npc:z9_kolom", new BlockPos(6007, 69, -975)),
            Map.entry("npc:z9_hoofdletter", new BlockPos(6008, 69, -1003)),
            Map.entry("npc:z9_vlechtje", new BlockPos(5781, 135, -1353)),
            Map.entry("npc:z9_optijd", new BlockPos(5779, 101, -1347)),
            Map.entry("npc:z9_huurder", new BlockPos(5777, 109, -1365)),
            Map.entry("npc:z9_wekker", new BlockPos(5716, 117, -1097)),
            Map.entry("npc:z9_doornguhsje", new BlockPos(5713, 118, -1100)),
            Map.entry("npc:z9_wafel", new BlockPos(5763, 102, -1253)),
            Map.entry("npc:z9_peperkoek", new BlockPos(5785, 102, -1261)),
            Map.entry("npc:z9_kaas", new BlockPos(5810, 102, -1257)),
            Map.entry("npc:z9_wolf", new BlockPos(5820, 102, -1248)),
            Map.entry("npc:z9_kleinejan", new BlockPos(5801, 103, -1127)),
            Map.entry("npc:z9_tukje", new BlockPos(5791, 103, -1122)),
            Map.entry("npc:z9_guhcinderella", new BlockPos(6167, 100, -1387)),
            Map.entry("npc:z9_schoenlepel", new BlockPos(6165, 100, -1370)),
            Map.entry("npc:z9_poef", new BlockPos(6188, 92, -1365)),
            Map.entry("npc:z9_truffel", new BlockPos(6160, 100, -1383)),
            Map.entry("npc:z9_roodguhpje", new BlockPos(5712, 95, -1199)),
            Map.entry("npc:z9_wolfbed", new BlockPos(5711, 95, -1223)),
            Map.entry("npc:z9_stamppot", new BlockPos(5700, 95, -1205)),
            Map.entry("npc:z9_kiek", new BlockPos(5715, 95, -1202)),
            Map.entry("npc:z9_sneeuwguhtje", new BlockPos(5706, 92, -1296)),
            Map.entry("npc:z9_nat", new BlockPos(5693, 92, -1318)),
            Map.entry("npc:z9_natter", new BlockPos(5700, 92, -1321)),
            Map.entry("npc:z9_natst", new BlockPos(5707, 92, -1323)),
            Map.entry("npc:z9_plons", new BlockPos(5714, 92, -1324)),
            Map.entry("npc:z9_spetter", new BlockPos(5720, 92, -1323)),
            Map.entry("npc:z9_drup", new BlockPos(5725, 92, -1321)),
            Map.entry("npc:z9_handdoek", new BlockPos(5730, 92, -1318)),
            Map.entry("npc:z9_spiegel", new BlockPos(5711, 92, -1312)),
            Map.entry("npc:z9_kijkmij", new BlockPos(5713, 92, -1293)),
            Map.entry("npc:z9_kikkerblub", new BlockPos(6183, 93, -1127)),
            Map.entry("npc:z9_stuiter", new BlockPos(6175, 92, -1110)),
            Map.entry("npc:z9_hein", new BlockPos(6172, 92, -1141)),
            Map.entry("npc:z9_lelijk", new BlockPos(5897, 63, -1151)),
            Map.entry("npc:z9_kwaak", new BlockPos(5898, 63, -1135)),
            Map.entry("npc:z9_reiger", new BlockPos(5901, 63, -1143)),
            Map.entry("npc:z9_guheizer", new BlockPos(6074, 112, -1277)),
            Map.entry("npc:z9_sleep", new BlockPos(6071, 102, -1239)),
            Map.entry("npc:z9_slip", new BlockPos(6069, 102, -1239)),
            Map.entry("npc:z9_niks", new BlockPos(6095, 102, -1252)),
            Map.entry("npc:z9_noppes", new BlockPos(6091, 102, -1249)),
            Map.entry("npc:z9_zegthet", new BlockPos(6078, 102, -1239)),
            Map.entry("npc:z9_alice", new BlockPos(6158, 68, -1252)),
            Map.entry("npc:z9_haas", new BlockPos(6149, 95, -1227)),
            Map.entry("npc:z9_hoedenguh", new BlockPos(6132, 95, -1223)),
            Map.entry("npc:z9_grijnsguh", new BlockPos(6142, 98, -1249)),
            Map.entry("npc:z9_hartenguhgin", new BlockPos(6172, 95, -1263)),
            Map.entry("npc:z9_remise", new BlockPos(6205, 100, -1224)),
            Map.entry("npc:z9_pietje", new BlockPos(6162, 95, -1242)),
            Map.entry("npc:z9_gelaarsd", new BlockPos(6089, 99, -1353)),
            Map.entry("npc:z9_markies", new BlockPos(6094, 101, -1377)),
            Map.entry("npc:z9_grootspraak", new BlockPos(6097, 99, -1357)),
            Map.entry("npc:z9_repelguhtje", new BlockPos(6093, 100, -1176)),
            Map.entry("npc:z9_vlasje", new BlockPos(6094, 100, -1192)),
            Map.entry("npc:z9_nogmeer", new BlockPos(6097, 100, -1193)),
            Map.entry("npc:z9_nogmeer_tuin", new BlockPos(6086, 100, -1169)),
            Map.entry("npc:z9_geeuw", new BlockPos(5699, 91, -1052)),
            Map.entry("npc:z9_guhbin", new BlockPos(5811, 103, -1122)),
            Map.entry("npc:z9_koor", new BlockPos(5892, 63, -1145)),
            Map.entry("npc:z9_links", new BlockPos(6084, 101, -1375)),
            Map.entry("npc:z9_nogmeer_bezoek", new BlockPos(6092, 99, -1351)),
            Map.entry("poi:z9_toren_kamer", new BlockPos(5782, 135, -1358)),
            Map.entry("poi:z9_klit", new BlockPos(5775, 107, -1358)),
            Map.entry("poi:z9_vlecht_spel", new BlockPos(5789, 133, -1356)),
            Map.entry("poi:z9_roetsj_op", new BlockPos(5787, 134, -1354)),
            Map.entry("poi:z9_roetsj_af", new BlockPos(5793, 101, -1346)),
            Map.entry("poi:z9_heg_1", new BlockPos(5702, 91, -1052)),
            Map.entry("poi:z9_heg_2", new BlockPos(5702, 91, -1063)),
            Map.entry("poi:z9_heg_3", new BlockPos(5702, 91, -1070)),
            Map.entry("poi:z9_heg_1_binnen", new BlockPos(5702, 91, -1057)),
            Map.entry("poi:z9_heg_2_binnen", new BlockPos(5702, 91, -1067)),
            Map.entry("poi:z9_heg_3_binnen", new BlockPos(5702, 91, -1074)),
            Map.entry("poi:z9_doorn_uitgang", new BlockPos(5704, 91, -1079)),
            Map.entry("poi:z9_doorn_kamer", new BlockPos(5715, 117, -1094)),
            Map.entry("poi:z9_nachtkastje", new BlockPos(5716, 117, -1097)),
            Map.entry("poi:z9_voeteneind", new BlockPos(5712, 117, -1096)),
            Map.entry("poi:z9_doorn_keuken", new BlockPos(5695, 91, -1092)),
            Map.entry("poi:z9_melkflessen", new BlockPos(5667, 91, -1074)),
            Map.entry("poi:z9_bouwkoek", new BlockPos(5735, 102, -1255)),
            Map.entry("poi:z9_wolfveld", new BlockPos(5792, 102, -1240)),
            Map.entry("poi:z9_wolf_soep", new BlockPos(5811, 102, -1248)),
            Map.entry("poi:z9_bouw_1", new BlockPos(5815, 102, -1243)),
            Map.entry("poi:z9_bouw_2", new BlockPos(5816, 102, -1239)),
            Map.entry("poi:z9_bouw_3", new BlockPos(5813, 102, -1253)),
            Map.entry("poi:z9_guhbin_plateau", new BlockPos(5808, 116, -1139)),
            Map.entry("poi:z9_appelschot", new BlockPos(5791, 103, -1113)),
            Map.entry("poi:z9_mandje_1", new BlockPos(6092, 102, -1245)),
            Map.entry("poi:z9_mandje_2", new BlockPos(6095, 102, -1244)),
            Map.entry("poi:z9_mandje_3", new BlockPos(6089, 102, -1244)),
            Map.entry("poi:z9_muiltje", new BlockPos(6163, 100, -1369)),
            Map.entry("poi:z9_pompoen", new BlockPos(6181, 92, -1356)),
            Map.entry("poi:z9_klok", new BlockPos(6167, 119, -1374)),
            Map.entry("poi:z9_wijzer", new BlockPos(6165, 119, -1375)),
            Map.entry("poi:z9_kruimel", new BlockPos(5663, 92, -1220)),
            Map.entry("poi:z9_soep", new BlockPos(5703, 96, -1218)),
            Map.entry("poi:z9_bedjes", new BlockPos(5715, 92, -1327)),
            Map.entry("poi:z9_appelboom", new BlockPos(5692, 92, -1293)),
            Map.entry("poi:z9_oven", new BlockPos(5730, 92, -1324)),
            Map.entry("poi:z9_spiegelvraag", new BlockPos(5711, 92, -1310)),
            Map.entry("poi:z9_ballenkelder", new BlockPos(6178, 72, -1146)),
            Map.entry("poi:z9_vangplek", new BlockPos(6165, 71, -1148)),
            Map.entry("poi:z9_kus", new BlockPos(6183, 92, -1124)),
            Map.entry("poi:z9_koor_spel", new BlockPos(5921, 63, -1143)),
            Map.entry("poi:z9_oversteken", new BlockPos(5925, 63, -1132)),
            Map.entry("poi:z9_spiegelwater", new BlockPos(5901, 63, -1117)),
            Map.entry("poi:z9_winkel", new BlockPos(6092, 102, -1249)),
            Map.entry("poi:z9_pakje_1", new BlockPos(6089, 102, -1252)),
            Map.entry("poi:z9_pakje_2", new BlockPos(6095, 102, -1252)),
            Map.entry("poi:z9_pakje_3", new BlockPos(6090, 102, -1249)),
            Map.entry("poi:z9_pakje_af", new BlockPos(6076, 112, -1275)),
            Map.entry("poi:z9_sleep_start", new BlockPos(6074, 102, -1240)),
            Map.entry("poi:z9_sleep_eind", new BlockPos(6054, 102, -1237)),
            Map.entry("poi:z9_hol_landing", new BlockPos(6152, 68, -1247)),
            Map.entry("poi:z9_flesje", new BlockPos(6170, 81, -1258)),
            Map.entry("poi:z9_theetafel", new BlockPos(6147, 95, -1218)),
            Map.entry("poi:z9_pion_spoor", new BlockPos(6162, 95, -1220)),
            Map.entry("poi:z9_schaak", new BlockPos(6163, 95, -1233)),
            Map.entry("poi:z9_testrondje", new BlockPos(6102, 99, -1340)),
            Map.entry("poi:z9_bordje", new BlockPos(6010, 102, -1250)),
            Map.entry("poi:z9_touw_1", new BlockPos(6064, 99, -1340)),
            Map.entry("poi:z9_touw_2", new BlockPos(6070, 99, -1337)),
            Map.entry("poi:z9_touw_3", new BlockPos(6076, 99, -1340)),
            Map.entry("poi:z9_spin", new BlockPos(6075, 100, -1177)),
            Map.entry("poi:z9_vuur", new BlockPos(6103, 100, -1163)),
            Map.entry("poi:z9_raad", new BlockPos(6093, 100, -1176)),
            Map.entry("poi:z9_toren_top", new BlockPos(5779, 135, -1352)),
            Map.entry("poi:z9_laars_hoed", new BlockPos(6084, 135, -1377)),
            Map.entry("poi:z9_cam_1", new BlockPos(6058, 106, -1231)),
            Map.entry("poi:z9_cam_2", new BlockPos(6083, 105, -1234)),
            Map.entry("poi:z9_vuurblok", new BlockPos(6103, 100, -1165)),
            Map.entry("poi:z9_noordvuur", new BlockPos(5952, 69, -1480)),
            Map.entry("poi:z9_jacht_haag", new BlockPos(5702, 91, -1034)),
            Map.entry("poi:z9_jacht_inkt", new BlockPos(6040, 96, -1108)),
            Map.entry("poi:z9_jacht_vouw", new BlockPos(5960, 66, -1250)),
            Map.entry("poi:z9_jacht_links", new BlockPos(5850, 103, -1200)),
            Map.entry("poi:z9_jacht_rechts", new BlockPos(6020, 102, -1310)),
            Map.entry("poi:z9_jacht_linkerrand", new BlockPos(5655, 84, -1350)),
            Map.entry("poi:z9_jacht_rechterrand", new BlockPos(6225, 85, -1310)),
            Map.entry("vondst:z9_klit:1", new BlockPos(5775, 107, -1358)),
            Map.entry("vondst:z9_klit:2", new BlockPos(5785, 117, -1354)),
            Map.entry("vondst:z9_klit:3", new BlockPos(5776, 109, -1365)),
            Map.entry("vondst:z9_pannenkoek:1", new BlockPos(5691, 91, -1099)),
            Map.entry("vondst:z9_pannenkoek:2", new BlockPos(5696, 91, -1099)),
            Map.entry("vondst:z9_pannenkoek:3", new BlockPos(5690, 91, -1091)),
            Map.entry("vondst:z9_bouwkoek:1", new BlockPos(5735, 102, -1255)),
            Map.entry("vondst:z9_bouwkoek:2", new BlockPos(5840, 102, -1300)),
            Map.entry("vondst:z9_bouwkoek:3", new BlockPos(5860, 102, -1250)),
            Map.entry("vondst:z9_bouwkoek:4", new BlockPos(5795, 102, -1200)),
            Map.entry("vondst:z9_pompoen:1", new BlockPos(6181, 92, -1356)),
            Map.entry("vondst:z9_pompoen:2", new BlockPos(6152, 92, -1357)),
            Map.entry("vondst:z9_pompoen:3", new BlockPos(6194, 92, -1403)),
            Map.entry("vondst:z9_pompoen:4", new BlockPos(6146, 92, -1399)),
            Map.entry("vondst:z9_kruimel:1", new BlockPos(5663, 92, -1280)),
            Map.entry("vondst:z9_kruimel:2", new BlockPos(5666, 92, -1262)),
            Map.entry("vondst:z9_kruimel:3", new BlockPos(5661, 92, -1244)),
            Map.entry("vondst:z9_kruimel:4", new BlockPos(5665, 92, -1226)),
            Map.entry("vondst:z9_kruimel:5", new BlockPos(5662, 92, -1208)),
            Map.entry("vondst:z9_kruimel:6", new BlockPos(5666, 92, -1190)),
            Map.entry("vondst:z9_appel:1", new BlockPos(5692, 92, -1293)),
            Map.entry("vondst:z9_appel:2", new BlockPos(5686, 92, -1302)),
            Map.entry("vondst:z9_appel:3", new BlockPos(5729, 92, -1293)),
            Map.entry("vondst:z9_appel:4", new BlockPos(5736, 92, -1301)),
            Map.entry("vondst:z9_pion_spoor:1", new BlockPos(6162, 95, -1220)),
            Map.entry("vondst:z9_pion_spoor:2", new BlockPos(6162, 95, -1226)),
            Map.entry("vondst:z9_pion_spoor:3", new BlockPos(6162, 95, -1232)),
            Map.entry("vondst:z9_bordje:1", new BlockPos(6010, 102, -1250)),
            Map.entry("vondst:z9_bordje:2", new BlockPos(6120, 98, -1310)),
            Map.entry("vondst:z9_bordje:3", new BlockPos(6130, 98, -1200)),
            Map.entry("vondst:z9_bordje:4", new BlockPos(6030, 102, -1180)),
            Map.entry("vondst:z9_bordje:5", new BlockPos(6130, 98, -1350)),
            Map.entry("strook:14", new BlockPos(5792, 101, -1359)),
            Map.entry("strook:3", new BlockPos(5780, 135, -1361)),
            Map.entry("strook:27", new BlockPos(5666, 91, -1078)),
            Map.entry("strook:9", new BlockPos(5708, 117, -1097)),
            Map.entry("strook:6", new BlockPos(5802, 102, -1258)),
            Map.entry("strook:21", new BlockPos(5749, 102, -1242)),
            Map.entry("strook:1", new BlockPos(5823, 115, -1122)),
            Map.entry("strook:30", new BlockPos(5813, 103, -1111)),
            Map.entry("strook:18", new BlockPos(6178, 92, -1371)),
            Map.entry("strook:11", new BlockPos(6168, 119, -1379)),
            Map.entry("strook:25", new BlockPos(5698, 95, -1205)),
            Map.entry("strook:5", new BlockPos(5711, 95, -1225)),
            Map.entry("strook:16", new BlockPos(5710, 92, -1303)),
            Map.entry("strook:32", new BlockPos(5711, 92, -1314)),
            Map.entry("strook:8", new BlockPos(6176, 91, -1128)),
            Map.entry("strook:23", new BlockPos(6160, 72, -1146)),
            Map.entry("strook:12", new BlockPos(5922, 63, -1160)),
            Map.entry("strook:29", new BlockPos(5899, 67, -1167)),
            Map.entry("strook:2", new BlockPos(6086, 102, -1252)),
            Map.entry("strook:19", new BlockPos(6064, 123, -1276)),
            Map.entry("strook:26", new BlockPos(6140, 95, -1235)),
            Map.entry("strook:7", new BlockPos(6149, 68, -1250)),
            Map.entry("strook:31", new BlockPos(6059, 101, -1370)),
            Map.entry("strook:15", new BlockPos(6110, 99, -1348)),
            Map.entry("strook:4", new BlockPos(6108, 123, -1187)),
            Map.entry("strook:22", new BlockPos(6090, 100, -1189)),
            Map.entry("strook:10", new BlockPos(6080, 158, -1108)),
            Map.entry("strook:28", new BlockPos(6192, 84, -1072)),
            Map.entry("strook:17", new BlockPos(5704, 100, -1416)),
            Map.entry("strook:24", new BlockPos(5939, 63, -1192)),
            Map.entry("strook:13", new BlockPos(6237, 71, -1474)),
            Map.entry("strook:20", new BlockPos(5974, 69, -999)),
            Map.entry("schat:ezelsoor", new BlockPos(6190, 84, -1070)),
            Map.entry("schat:lint", new BlockPos(5918, 68, -936)),
            Map.entry("schat:rug", new BlockPos(5936, 64, -1192)),
            Map.entry("brief:knip", new BlockPos(6094, 102, -1247)),
            Map.entry("brief:strook", new BlockPos(6187, 84, -1068))
            // GENERATED-END
    );

    /** The pois of quests, travel and the book that are the world's (Z9_IDS 3), by id. */
    static final List<String> WERELD_POI = List.of("z9_aankomst", "z9_boekenlegger", "z9_noordlint", "z9_inktpot_top", "z9_ezelsoor_onder", "z9_duim", "z9_letter_e",
            "z9_rug", "z9_lezenaar", "z9_herberg", "z9_bank", "z9_post", "z9_drukker", "z9_kwartiermeester", "z9_kampvuur_boekenlegger", "z9_kampvuur_inktpot");

    public static final Map<String, BlockPos> NPC = new LinkedHashMap<>(), POI = new LinkedHashMap<>(), STROOK = new LinkedHashMap<>(), BRIEF = new LinkedHashMap<>();
    /** The 3 secret treasures (npc.SchatKistjes places their chests). */
    public static final Map<String, BlockPos> SCHAT = new LinkedHashMap<>();
    /** Find kind ("z9_klit") -> its spots ("klit_1" -> pos), only while their quest runs. */
    public static final Map<String, Map<String, BlockPos>> VONDST = new LinkedHashMap<>();
    public static final Map<String, String> VONDST_QUEST = Map.of("z9_klit", "z9_vl2_klit", "z9_pannenkoek", "z9_do2_ontbijt", "z9_bouwkoek", "z9_bi1_huizen",
            "z9_pompoen", "z9_gc1_past", "z9_kruimel", "z9_ro1_kruimels", "z9_appel", "z9_sn2_taart", "z9_pion_spoor", "z9_sc1_pion", "z9_bordje", "z9_la2_markies");
    public static final List<String> UITKIJK_IDS = List.of("z9_inktpot_top", "z9_toren_top", "z9_klok", "z9_laars_hoed");
    public static final int POI_STRAAL = 5, POI_HOOGTE = 5, VIND_STRAAL = 3, VIND_HOOGTE = 4;

    /** Hunting areas (the tracker, the "where" texts); De Boekenlegger. */
    public static final List<String> GEBIEDEN = List.of("z9_boekenlegger", "z9_haag", "z9_inkt", "z9_vouw", "z9_links", "z9_rechts", "z9_linkerrand", "z9_rechterrand");
    /** Area id -> where the tracker points for "in area x" (hunting ground: outside the tales' circles). */
    public static final Map<String, BlockPos> GEBIED_DOEL = new LinkedHashMap<>();
    /** Campfire id -> its block. */
    public static final Map<String, BlockPos> KAMPVUUR = new LinkedHashMap<>();
    public static final List<BlockPos> KAMPVUREN;

    static {
        List<String> volgorde = new ArrayList<>(ALLE.keySet());
        Collections.sort(volgorde);   // (Map.ofEntries has no order: keep a stable one)
        for (String id : WERELD_POI) {
            BlockPos b = Z9WereldPlekken.plek(id);
            if (b != null) {
                POI.put(id, b);
            }
        }
        for (String k : volgorde) {
            BlockPos b = ALLE.get(k);
            String[] d = k.split(":");
            switch (d[0]) {
                case "npc" -> NPC.put(d[1], b);
                case "poi" -> POI.put(d[1], b);
                case "strook" -> STROOK.put(d[1], b);
                case "schat" -> SCHAT.put(d[1], b);
                case "brief" -> BRIEF.put(d[1], b);
                case "vondst" -> VONDST.computeIfAbsent(d[1], x -> new LinkedHashMap<>()).put(d[1].substring(3) + "_" + d[2], b);
                default -> {
                }
            }
        }
        for (String g : GEBIEDEN) {
            GEBIED_DOEL.put(g, poiOf(g.equals("z9_boekenlegger") ? g : "z9_jacht_" + g.substring(3), Z9WereldPlekken.BOEKENLEGGER));
        }
        List<BlockPos> l = new ArrayList<>();
        for (String[] v : new String[][] {{"z9_boekenlegger", "z9_kampvuur_boekenlegger"}, {"z9_inkt", "z9_kampvuur_inktpot"}, {"z9_vuur", "z9_vuurblok"},
                {"z9_linkerrand", "z9_noordvuur"}}) {
            BlockPos b = poi(v[1]);
            if (b != null) {
                KAMPVUUR.put(v[0], b);
                l.add(b);
            }
        }
        KAMPVUREN = List.copyOf(l);
    }

    /** Is this point in zone 9? (the only zone test; never an own box) */
    public static boolean zone9(double x, double y, double z) {
        return VadsrijkZones.zoneVan(x, y, z) == VadsrijkZones.Zone.Z9;
    }

    /** A story place by id: the story's own, else the world's. */
    @Nullable
    public static BlockPos poi(String id) {
        BlockPos b = POI.get(id);
        return b != null ? b : Z9WereldPlekken.plek(id);
    }

    static BlockPos poiOf(String id, BlockPos anders) {
        BlockPos b = poi(id);
        return b != null ? b : anders;
    }

    /** How near (blocks) a poi counts: rooms and squares are wider, a spot you must stand on is narrow. */
    static int straal(String poi) {
        return switch (poi) {
            case "z9_boekenlegger", "z9_wolfveld" -> 16;
            case "z9_ballenkelder", "z9_toren_kamer", "z9_klok", "z9_hol_landing" -> 8;
            case "z9_doorn_kamer", "z9_vuur", "z9_schaak", "z9_theetafel", "z9_guhbin_plateau" -> 7;
            case "z9_muiltje", "z9_oven", "z9_nachtkastje", "z9_voeteneind" -> 3;
            default -> POI_STRAAL;
        };
    }

    static int hoogte(String poi) {
        return poi.equals("z9_boekenlegger") ? 14 : POI_HOOGTE;
    }

    /** A camera at a spot (pos, look-at, pos, look-at). */
    static Vec3[] camera(BlockPos b) {
        Vec3 c = Vec3.atCenterOf(b);
        return new Vec3[] {c.add(7, 6, 9), c.add(0, 2, 0), c.add(-9, 14, 12), c.add(0, 2, 0)};
    }
}
