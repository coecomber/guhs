package nl.juiced.guhs.feature.vadsrijk.zone7.verhaal;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.zone7.wereld.Z7WereldPlekken;

/**
 * EVERY coordinate of the zone-7 story slice (112-z7-verhaal): Vadswatt (Het Vadswattse Land), tiles x 3520..4479, z -2496..-1601.
 * <p>The story spots are planned relative to the world slice's generated spots ({@link Z7WereldPlekken}) and snapped onto real
 * stand blocks by {@code tools/vadsrijk/zone7/verhaalplek7.py} (it reads the world cache and rewrites the GENERATED block below):
 * {@code npc:<id>} where an NPC stands, {@code poi:<id>} quest targets, {@code vondst:<kind>:<n>} side-quest finds,
 * {@code knuffel:<id>} and {@code schat:<id>} secrets. NPCs snap to the nearest floor at runtime too (Npcs.zet).
 * <p>Ids are checked by tools/features/vadsrijk_u_z7verhaal.py (every NPC/POI needs a name/"where" text there).
 */
public final class Z7VerhaalPlekken {
    private Z7VerhaalPlekken() {
    }

    /** Every story spot, generated (see the class comment). */
    static final Map<String, BlockPos> ALLE = Map.ofEntries(
            // GENERATED-BEGIN by tools/vadsrijk/zone7/verhaalplek7.py (do not edit by hand)
            Map.entry("npc:z7_klinkhamer", new BlockPos(3843, 64, -1645)),
            Map.entry("npc:z7_tandje", new BlockPos(3835, 64, -1865)),
            Map.entry("npc:z7_rap", new BlockPos(3836, 67, -1874)),
            Map.entry("npc:z7_ren", new BlockPos(3844, 67, -1874)),
            Map.entry("npc:z7_hoogehoed", new BlockPos(3893, 64, -2000)),
            Map.entry("npc:z7_fluisterpoot", new BlockPos(3883, 64, -1996)),
            Map.entry("npc:z7_mo", new BlockPos(3774, 64, -1818)),
            Map.entry("npc:z7_gietmeester", new BlockPos(3701, 64, -2081)),
            Map.entry("npc:z7_peddel", new BlockPos(3690, 64, -1776)),
            Map.entry("npc:z7_sluiswachter", new BlockPos(3743, 64, -1706)),
            Map.entry("npc:z7_kraanmeester", new BlockPos(3692, 64, -1789)),
            Map.entry("npc:z7_piepklep", new BlockPos(3979, 64, -2065)),
            Map.entry("npc:z7_spoeltje", new BlockPos(3993, 64, -2081)),
            Map.entry("npc:z7_buisje", new BlockPos(3917, 64, -1740)),
            Map.entry("npc:z7_bougie", new BlockPos(3993, 64, -2132)),
            Map.entry("npc:z7_veertje", new BlockPos(4143, 64, -2115)),
            Map.entry("npc:z7_wiekje", new BlockPos(4264, 74, -2120)),
            Map.entry("npc:z7_moer", new BlockPos(3819, 64, -2133)),
            Map.entry("npc:z7_bout", new BlockPos(3816, 64, -2135)),
            Map.entry("npc:z7_bankier", new BlockPos(3888, 64, -2000)),
            Map.entry("npc:z7_schroefje", new BlockPos(3882, 64, -1814)),
            Map.entry("npc:z7_veerkracht", new BlockPos(3874, 64, -1814)),
            Map.entry("npc:z7_tandsteen", new BlockPos(3878, 64, -1810)),
            Map.entry("npc:z7_klinknagel", new BlockPos(3754, 64, -2034)),
            Map.entry("npc:z7_zuiger", new BlockPos(3847, 64, -1710)),
            Map.entry("npc:z7_kruimelwiel", new BlockPos(3770, 64, -1757)),
            Map.entry("npc:z7_hoge_pet", new BlockPos(3876, 64, -1994)),
            Map.entry("npc:z7_roetje", new BlockPos(3872, 64, -1738)),
            Map.entry("npc:z7_kopergraaf", new BlockPos(3693, 65, -2384)),
            Map.entry("npc:z7_bliksem", new BlockPos(4018, 81, -2324)),
            Map.entry("npc:z7_propeller", new BlockPos(4026, 64, -1813)),
            Map.entry("npc:z7_boegbeeld", new BlockPos(3950, 68, -2443)),
            Map.entry("npc:z7_mastwachter", new BlockPos(4154, 67, -2106)),
            Map.entry("npc:z7_leermeester_smeden", new BlockPos(3746, 64, -2034)),
            Map.entry("npc:z7_leermeester_naaien", new BlockPos(3880, 64, -2000)),
            Map.entry("npc:z7_leermeester_koken", new BlockPos(3765, 64, -1757)),
            Map.entry("npc:z7_leermeester_brouwen", new BlockPos(3976, 64, -2067)),
            Map.entry("npc:z7_leermeester_imkeren", new BlockPos(3887, 64, -2087)),
            Map.entry("npc:kk_poort_vadswatt", new BlockPos(3847, 64, -1863)),
            Map.entry("npc:bond_bord_vadswatt", new BlockPos(3835, 64, -1712)),
            Map.entry("npc:z7_burger_1", new BlockPos(3813, 64, -1839)),
            Map.entry("npc:z7_burger_2", new BlockPos(4000, 64, -1948)),
            Map.entry("npc:z7_burger_3", new BlockPos(3678, 64, -1898)),
            Map.entry("npc:z7_burger_4", new BlockPos(4022, 64, -1830)),
            Map.entry("npc:z7_burger_5", new BlockPos(3927, 64, -2044)),
            Map.entry("npc:z7_burger_6", new BlockPos(3921, 64, -1766)),
            Map.entry("npc:z7_burger_7", new BlockPos(3840, 64, -1982)),
            Map.entry("npc:z7_burger_8", new BlockPos(3881, 64, -2087)),
            Map.entry("npc:z7_burger_9", new BlockPos(3686, 64, -1786)),
            Map.entry("npc:z7_burger_10", new BlockPos(3779, 64, -2078)),
            Map.entry("npc:z7_wacht_1", new BlockPos(3827, 64, -1719)),
            Map.entry("npc:z7_wacht_2", new BlockPos(3781, 64, -1619)),
            Map.entry("npc:z7_wacht_3", new BlockPos(4103, 65, -2105)),
            Map.entry("npc:z7_wacht_4", new BlockPos(4321, 64, -1859)),
            Map.entry("npc:z7_wacht_5", new BlockPos(3911, 79, -2419)),
            Map.entry("poi:z7_brughoofd", new BlockPos(3840, 64, -1648)),
            Map.entry("poi:z7_zuidpoort", new BlockPos(3840, 64, -1694)),
            Map.entry("poi:z7_poortplein", new BlockPos(3840, 64, -1714)),
            Map.entry("poi:z7_centrale_plein", new BlockPos(3840, 64, -1866)),
            Map.entry("poi:z7_bevelposter", new BlockPos(3748, 64, -1966)),
            Map.entry("poi:z7_stadhuis", new BlockPos(3893, 64, -2003)),
            Map.entry("poi:z7_raderstation", new BlockPos(3958, 64, -1829)),
            Map.entry("poi:z7_kerker", new BlockPos(3840, 67, -1921)),
            Map.entry("poi:z7_wijstoren", new BlockPos(3748, 64, -1971)),
            Map.entry("poi:z7_klokspits", new BlockPos(3770, 64, -1814)),
            Map.entry("poi:z7_luchtschiphaven", new BlockPos(4025, 64, -1816)),
            Map.entry("poi:z7_oven", new BlockPos(3704, 64, -2084)),
            Map.entry("poi:z7_gieterij", new BlockPos(3699, 64, -2083)),
            Map.entry("poi:z7_gietersplein", new BlockPos(3750, 64, -2034)),
            Map.entry("poi:z7_sluis", new BlockPos(3743, 64, -1706)),
            Map.entry("poi:z7_kraan_1", new BlockPos(3700, 64, -1766)),
            Map.entry("poi:z7_kraan_2", new BlockPos(3718, 64, -1743)),
            Map.entry("poi:z7_kraan_3", new BlockPos(3647, 64, -1771)),
            Map.entry("poi:z7_binnenhaven", new BlockPos(3689, 64, -1774)),
            Map.entry("poi:z7_proeftuin", new BlockPos(3992, 64, -2082)),
            Map.entry("poi:z7_zeppelinwrak", new BlockPos(4270, 65, -2330)),
            Map.entry("poi:z7_wrak_brief", new BlockPos(4275, 65, -2326)),
            Map.entry("poi:z7_prototype", new BlockPos(3975, 64, -2068)),
            Map.entry("poi:z7_academie", new BlockPos(3977, 64, -2066)),
            Map.entry("poi:z7_buispostkantoor", new BlockPos(3918, 64, -1742)),
            Map.entry("poi:z7_stationswijk", new BlockPos(3918, 64, -1768)),
            Map.entry("poi:z7_molen_1", new BlockPos(4228, 72, -2156)),
            Map.entry("poi:z7_molen_2", new BlockPos(4279, 75, -2129)),
            Map.entry("poi:z7_molen_3", new BlockPos(4332, 86, -2101)),
            Map.entry("poi:z7_schuur", new BlockPos(3990, 64, -2132)),
            Map.entry("poi:z7_hoeves", new BlockPos(4140, 64, -2115)),
            Map.entry("poi:z7_windpark", new BlockPos(4264, 74, -2120)),
            Map.entry("poi:z7_bakkerij", new BlockPos(3768, 64, -1759)),
            Map.entry("poi:z7_koek_1", new BlockPos(3773, 64, -1810)),
            Map.entry("poi:z7_koek_2", new BlockPos(3953, 64, -1825)),
            Map.entry("poi:z7_koek_3", new BlockPos(3980, 64, -2064)),
            Map.entry("poi:z7_hoedenplein", new BlockPos(3880, 64, -1996)),
            Map.entry("poi:z7_dak_1", new BlockPos(3882, 64, -1741)),
            Map.entry("poi:z7_dak_2", new BlockPos(3911, 78, -1809)),
            Map.entry("poi:z7_dak_3", new BlockPos(3950, 78, -1851)),
            Map.entry("poi:z7_kopermijn", new BlockPos(3690, 65, -2386)),
            Map.entry("poi:z7_eerste_guhrad", new BlockPos(3690, 52, -2422)),
            Map.entry("poi:z7_stoomwals", new BlockPos(4120, 67, -2040)),
            Map.entry("poi:z7_teslatoren", new BlockPos(4170, 64, -2345)),
            Map.entry("poi:z7_noordhaven", new BlockPos(3900, 64, -2458)),
            Map.entry("poi:z7_vadsschip", new BlockPos(3904, 64, -2452)),
            Map.entry("poi:z7_vuurtoren", new BlockPos(3845, 64, -2481)),
            Map.entry("poi:z7_markt", new BlockPos(3878, 64, -1814)),
            Map.entry("poi:z7_uitkijk_centrale", new BlockPos(3925, 108, -1828)),
            Map.entry("poi:z7_uitkijk_zuidoever", new BlockPos(3770, 64, -1620)),
            Map.entry("poi:z7_uitkijk_weerheuvel", new BlockPos(4032, 83, -2333)),   // (was 4043 108 -2307, on the dome: unreachable)
            Map.entry("poi:z7_uitkijk_vuurtoren", new BlockPos(3868, 81, -2432)),   // (was 3845 108 -2487, the lantern: unreachable)
            Map.entry("vondst:z7_schroot:1", new BlockPos(3756, 64, -2029)),
            Map.entry("vondst:z7_schroot:2", new BlockPos(3694, 64, -2077)),
            Map.entry("vondst:z7_schroot:3", new BlockPos(3631, 64, -2037)),
            Map.entry("vondst:z7_schroot:4", new BlockPos(3743, 64, -2038)),
            Map.entry("vondst:z7_schroot:5", new BlockPos(3695, 64, -2007)),
            Map.entry("vondst:z7_schroot:6", new BlockPos(3772, 64, -2074)),
            Map.entry("vondst:z7_brieven:1", new BlockPos(3925, 64, -1771)),
            Map.entry("vondst:z7_brieven:2", new BlockPos(3964, 64, -1824)),
            Map.entry("vondst:z7_brieven:3", new BlockPos(3872, 64, -1732)),
            Map.entry("vondst:z7_brieven:4", new BlockPos(4020, 64, -1812)),
            Map.entry("vondst:z7_brieven:5", new BlockPos(3994, 64, -1759)),
            Map.entry("vondst:z7_brieven:6", new BlockPos(4052, 64, -1795)),
            Map.entry("vondst:z7_wrakdelen:1", new BlockPos(4278, 65, -2334)),
            Map.entry("vondst:z7_wrakdelen:2", new BlockPos(4263, 65, -2325)),
            Map.entry("vondst:z7_wrakdelen:3", new BlockPos(4272, 65, -2321)),
            Map.entry("vondst:z7_wrakdelen:4", new BlockPos(4266, 65, -2339)),
            Map.entry("vondst:z7_hoeden:1", new BlockPos(3887, 64, -1991)),
            Map.entry("vondst:z7_hoeden:2", new BlockPos(3835, 64, -1980)),
            Map.entry("vondst:z7_hoeden:3", new BlockPos(3900, 64, -2006)),
            Map.entry("vondst:z7_hoeden:4", new BlockPos(3994, 64, -1947)),
            Map.entry("vondst:z7_hoeden:5", new BlockPos(3890, 64, -2075)),
            Map.entry("vondst:z7_posters:1", new BlockPos(3846, 64, -1716)),
            Map.entry("vondst:z7_posters:2", new BlockPos(3885, 64, -1808)),
            Map.entry("vondst:z7_posters:3", new BlockPos(3763, 64, -1824)),
            Map.entry("vondst:z7_posters:4", new BlockPos(3804, 64, -1840)),
            Map.entry("vondst:z7_posters:5", new BlockPos(3694, 64, -1794)),
            Map.entry("vondst:z7_posters:6", new BlockPos(3823, 64, -2135)),
            Map.entry("vondst:z7_posters:7", new BlockPos(3935, 64, -2050)),
            Map.entry("vondst:z7_posters:8", new BlockPos(3669, 64, -1894)),
            Map.entry("vondst:z7_noten:1", new BlockPos(3766, 64, -1810)),
            Map.entry("vondst:z7_noten:2", new BlockPos(3871, 64, -1819)),
            Map.entry("vondst:z7_noten:3", new BlockPos(3810, 64, -1847)),
            Map.entry("vondst:z7_noten:4", new BlockPos(3874, 64, -2001)),
            Map.entry("knuffel:knuffel_1", new BlockPos(3869, 64, -1746)),
            Map.entry("knuffel:knuffel_2", new BlockPos(3739, 64, -1698)),
            Map.entry("knuffel:knuffel_3", new BlockPos(3984, 64, -2078)),
            Map.entry("knuffel:knuffel_4", new BlockPos(4134, 66, -2109)),
            Map.entry("knuffel:knuffel_5", new BlockPos(4280, 64, -2322)),
            Map.entry("knuffel:knuffel_6", new BlockPos(3685, 64, -2382)),
            Map.entry("knuffel:knuffel_7", new BlockPos(3865, 64, -2453)),
            Map.entry("knuffel:knuffel_8", new BlockPos(3681, 64, -1903)),
            Map.entry("schat:tweelingtorens", new BlockPos(3690, 64, -1899)),
            Map.entry("schat:taarttoren", new BlockPos(3938, 64, -1972)),
            Map.entry("schat:vuurtoren", new BlockPos(3841, 64, -2478))
            // GENERATED-END
    );

    // ---- the zone box ------------------------------------------------------------------------------------------------------------
    /** Is this point in zone 7? (Round 3: the 3D zone lookup, VadsrijkZones.zoneVan(x, y, z), never x/z alone.) */
    public static boolean zone7(double x, double y, double z) {
        return nl.juiced.guhs.feature.vadsrijk.indeling.VadsrijkZones.zoneVan(x, y, z) == nl.juiced.guhs.feature.vadsrijk.indeling.VadsrijkZones.Zone.Z7;
    }

    /** Is this point inside the town wall (the safe town area)? */
    public static boolean inStad(double x, double z) {
        Z7WereldPlekken.Gebied g = Z7WereldPlekken.gebied(x, z);
        return g != null && g.stad();
    }

    static BlockPos wereld(String id, int x, int y, int z) {
        BlockPos b = Z7WereldPlekken.plek(id);
        return b != null ? b : new BlockPos(x, y, z);
    }

    // ---- key places ----------------------------------------------------------------------------------------------------------------
    public static final BlockPos BRUGHOOFD = wereld("brughoofd", 3840, 64, -1648);
    public static final BlockPos OPHAALBRUG = wereld("ophaalbrug", 3840, 66, -1670);
    public static final BlockPos ZUIDPOORT = wereld("zuidpoort", 3840, 64, -1694);
    public static final BlockPos POORTPLEIN = wereld("poortplein", 3840, 64, -1714);
    public static final BlockPos CENTRALE_PLEIN = wereld("centrale_plein", 3840, 64, -1866);
    public static final BlockPos GUHRAD = wereld("centrale_guhrad", 3840, 96, -1890);
    public static final BlockPos KOEPEL = wereld("centrale_koepel", 3840, 130, -1924);
    public static final BlockPos KERKER = wereld("kerker_ingang", 3840, 67, -1921);
    public static final BlockPos WIJSTOREN = wereld("wijstoren", 3748, 64, -1971);
    public static final BlockPos WIJSPLATFORM = wereld("wijstoren_wijsplatform", 3758, 141, -1990);
    public static final BlockPos RADERSTATION = wereld("raderstation", 3958, 64, -1829);
    public static final BlockPos PERRON = wereld("raderstation_perron", 3935, 108, -1828);
    public static final BlockPos LUCHTSCHIPHAVEN = wereld("luchtschiphaven", 4025, 64, -1816);
    public static final BlockPos HOEVES = wereld("knabbelhoeve", 4140, 64, -2115);
    public static final BlockPos KOPERMIJN = wereld("kopermijn_ingang", 3690, 65, -2386);
    public static final BlockPos TESLATOREN = wereld("teslatoren", 4170, 64, -2345);

    // ---- the NPCs, POIs, finds and secrets (from ALLE) ------------------------------------------------------------------------------
    public static final Map<String, BlockPos> NPC = new LinkedHashMap<>();
    public static final Map<String, BlockPos> POI = new LinkedHashMap<>();
    /** 8 knuffels hidden in Vadswatt. */
    public static final Map<String, BlockPos> KNUFFEL = new LinkedHashMap<>();
    /** 3 treasures. */
    public static final Map<String, BlockPos> SCHAT = new LinkedHashMap<>();
    /** Side-quest finds per kind ("z7_schroot" -> "schroot_1" -> spot; only while their quest runs: {@link #VONDST_QUEST}). */
    public static final Map<String, Map<String, BlockPos>> VONDST = new LinkedHashMap<>();
    /** Find kind -> the quest it belongs to. */
    public static final Map<String, String> VONDST_QUEST = Map.of("z7_schroot", "z7_amb2_messing", "z7_brieven", "z7_sta1_brieven",
            "z7_wrakdelen", "z7_uit2_zeppelinwrak", "z7_hoeden", "z7_s02_hoeden", "z7_posters", "z7_s03_posters", "z7_noten", "z7_s05_mo");
    public static final int POI_STRAAL = 5, POI_HOOGTE = 6, VIND_STRAAL = 4, VIND_HOOGTE = 4;

    static {
        List<String> volgorde = new java.util.ArrayList<>(ALLE.keySet());
        java.util.Collections.sort(volgorde);   // (Map.ofEntries has no order: keep a stable one)
        for (String k : volgorde) {
            BlockPos b = ALLE.get(k);
            String[] d = k.split(":");
            switch (d[0]) {
                case "npc" -> NPC.put(d[1], b);
                case "poi" -> POI.put(d[1], b);
                case "knuffel" -> KNUFFEL.put(d[1], b);
                case "schat" -> SCHAT.put(d[1], b);
                case "vondst" -> VONDST.computeIfAbsent(d[1], x -> new LinkedHashMap<>()).put(d[1].substring(3) + "_" + d[2], b);
                default -> {
                }
            }
        }
    }

    @Nullable
    public static BlockPos poi(String id) {
        return POI.get(id);
    }

    /** The Grauwe brieven: id -> where they are found (the Verkenningsboek's secret rows). */
    public static final Map<String, BlockPos> BRIEF = new LinkedHashMap<>();

    // ---- areas + campfires (the areas themselves are the world slice's: Z7WereldPlekken.GEBIEDEN) -----------------------------------
    public static final List<String> GEBIEDEN = List.of("z7_vadswatt", "z7_zijdeoever", "z7_hoeves", "z7_kopermijn", "z7_proefveld", "z7_land");
    /** Areas that are a safe town (the "veilig" tip). */
    public static final List<String> STEDEN = List.of("z7_vadswatt");
    /** Area id -> where the tracker points for "in area x". */
    public static final Map<String, BlockPos> GEBIED_DOEL = new LinkedHashMap<>();
    /** 1.11.4: a target that is several streets ("gebied:z7_automaten"): the tracker shows the street nearest to you. */
    public static final Map<String, List<String>> GEBIED_KEUZE = new LinkedHashMap<>();
    /** Area id -> its main campfire (the tracker). */
    public static final Map<String, BlockPos> KAMPVUUR = new LinkedHashMap<>();
    /** The five campfires (the world slice places the blocks; the Verkenningsboek lists them). */
    public static final List<BlockPos> KAMPVUREN;
    /** The lookouts (kern Uitkijken.panorama; seen = gezien "vr_w_uitkijk_<id>"). */
    public static final List<String> UITKIJK_IDS = List.of("z7_uitkijk_centrale", "z7_uitkijk_zuidoever", "z7_uitkijk_weerheuvel", "z7_uitkijk_vuurtoren");
    /** The puzzle of each ward chain: wijk -> poi where it is (the stad slice's puzzle; our fallback counts it there). */
    public static final Map<String, String> PUZZEL_POI = Map.of("ambacht", "z7_gieterij", "haven", "z7_sluis", "uitvinder", "z7_proeftuin",
            "station", "z7_buispostkantoor", "platteland", "z7_windpark");

    static {
        BRIEF.put("piepklep", POI.get("z7_wrak_brief"));
        BRIEF.put("buispost", POI.get("z7_dak_1"));
        GEBIED_DOEL.put("z7_land", CENTRALE_PLEIN);
        GEBIED_DOEL.put("z7_vadswatt", CENTRALE_PLEIN);
        GEBIED_DOEL.put("z7_zijdeoever", BRUGHOOFD);
        // 1.11.4: the silent streets (the only places in town with creatures) and the groups of them the quests point at
        Map<String, String> straat = new LinkedHashMap<>();
        straat.put("pijpensteeg", "pijpensteeg");
        straat.put("glazen_passage", "glazen_passage");
        for (String p : new String[] {"tweelinghof", "spoelplein", "ertsplein", "spiraalplein", "kraanplein"}) {
            straat.put(p, "plein_" + p);
        }
        straat.forEach((n, w) -> GEBIED_DOEL.put("z7_stil_" + n, wereld(w, CENTRALE_PLEIN.getX(), CENTRALE_PLEIN.getY(), CENTRALE_PLEIN.getZ())));
        List<String> alle = List.of("z7_stil_pijpensteeg", "z7_stil_glazen_passage", "z7_stil_tweelinghof", "z7_stil_spoelplein",
                "z7_stil_ertsplein", "z7_stil_kraanplein", "z7_stil_spiraalplein");
        GEBIED_KEUZE.put("z7_dempers", alle);
        GEBIED_KEUZE.put("z7_automaten", alle);
        GEBIED_KEUZE.put("z7_poetsers", List.of("z7_stil_pijpensteeg", "z7_stil_glazen_passage", "z7_stil_ertsplein", "z7_stil_spiraalplein"));
        GEBIED_KEUZE.put("z7_bezorgers", List.of("z7_stil_tweelinghof", "z7_stil_spoelplein", "z7_stil_kraanplein", "z7_stil_glazen_passage"));
        GEBIED_KEUZE.forEach((g, l) -> GEBIED_DOEL.put(g, GEBIED_DOEL.get(l.get(0))));
        GEBIED_DOEL.put("z7_hoeves", HOEVES);
        GEBIED_DOEL.put("z7_kopermijn", KOPERMIJN);
        GEBIED_DOEL.put("z7_proefveld", TESLATOREN);
        String[] ids = {"z7_vadswatt", "z7_zijdeoever", "z7_hoeves", "z7_land", "z7_kopermijn"};
        String[] vuur = {"kampvuur_poortplein", "kampvuur_zuidoever", "kampvuur_hoevepoort", "kampvuur_oostweg", "kampvuur_noordweg"};
        int[][] kv = {{3825, 64, -1720}, {3779, 64, -1620}, {4101, 65, -2106}, {4319, 64, -1860}, {3909, 79, -2420}};
        BlockPos[] l = new BlockPos[ids.length];
        for (int i = 0; i < ids.length; i++) {
            l[i] = wereld(vuur[i], kv[i][0], kv[i][1], kv[i][2]);
            KAMPVUUR.put(ids[i], l[i]);
        }
        KAMPVUREN = List.of(l);
    }

    // ---- scenes (camera keyframes: pos, look-at, pos, look-at; world coordinates) ------------------------------------------------
    public static final Map<String, Vec3[]> CAMERA = new LinkedHashMap<>();

    static {
        Vec3 brug = Vec3.atCenterOf(BRUGHOOFD), plein = Vec3.atCenterOf(CENTRALE_PLEIN), guhrad = Vec3.atCenterOf(GUHRAD),
                toren = Vec3.atCenterOf(WIJSTOREN), top = Vec3.atCenterOf(WIJSPLATFORM), koepel = Vec3.atCenterOf(KOEPEL);
        // the drawbridge (fallback when the stad slice is absent): low over the canal, then up to the silent skyline
        CAMERA.put("brug", new Vec3[] {brug.add(-14, 4, 10), Vec3.atCenterOf(OPHAALBRUG), brug.add(0, 30, 24), koepel});
        CAMERA.put("bevel", new Vec3[] {toren.add(10, 4, 14), toren.add(0, 6, 0), toren.add(4, 2, 8), toren.add(0, 3, 0)});
        CAMERA.put("tram", new Vec3[] {Vec3.atCenterOf(PERRON).add(6, 4, 6), plein, plein.add(60, 50, 40), koepel});
        CAMERA.put("kerker", new Vec3[] {Vec3.atCenterOf(KERKER).add(8, 10, 8), Vec3.atCenterOf(KERKER), Vec3.atCenterOf(KERKER).add(0, 2, 4),
                Vec3.atCenterOf(KERKER).add(0, -20, 0)});
        CAMERA.put("leiding", new Vec3[] {plein.add(-8, 4, 8), plein.add(0, 2, 0), plein.add(-30, 40, 30), top});
        CAMERA.put("ontwaken", new Vec3[] {plein.add(0, 8, 30), guhrad, plein.add(80, 90, 120), koepel});
        CAMERA.put("verzegeld", new Vec3[] {toren.add(18, 6, 22), top, toren.add(6, 30, 18), top});
        CAMERA.put("omroep", new Vec3[] {top.add(20, 10, 20), top, top.add(60, 40, 0), top.add(600, 60, -600)});
        CAMERA.put("wijsneus", new Vec3[] {top.add(8, 3, 8), top, top.add(-6, 2, 7), top});
        CAMERA.put("zeppelin", new Vec3[] {Vec3.atCenterOf(LUCHTSCHIPHAVEN).add(0, 40, 10), plein, Vec3.atCenterOf(HOEVES).add(-20, 40, 30),
                Vec3.atCenterOf(HOEVES)});
    }

    /** A camera at a spot (for scenes without their own keyframes). */
    public static Vec3[] bij(BlockPos b) {
        Vec3 c = Vec3.atCenterOf(b);
        return new Vec3[] {c.add(4, 4, 4), c.add(0, 2, 0), c.add(-6, 12, 6), c.add(0, 2, 0)};
    }
}
