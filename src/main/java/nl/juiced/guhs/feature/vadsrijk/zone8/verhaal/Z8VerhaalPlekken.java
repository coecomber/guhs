package nl.juiced.guhs.feature.vadsrijk.zone8.verhaal;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.indeling.VadsrijkZones;
import nl.juiced.guhs.feature.vadsrijk.zone8.wereld.Z8WereldPlekken;

/**
 * Zone 8: where the story's people and things are. The GENERATED part (NPCs, finds, letters, knuffels, treasures, own pois) comes from
 * tools/vadsrijk/zone8/verhaalplek8.py (relative to the builders' anchors; run again once the real map is there). Places of the world
 * itself are always looked up live, by id, in {@link Z8WereldPlekken#plek}.
 */
public final class Z8VerhaalPlekken {
    private Z8VerhaalPlekken() {
    }

    /** Every story spot, generated (keys npc:, poi:, vondst:kind:n, knuffel:, schat:, brief:). */
    static final Map<String, BlockPos> ALLE = Map.ofEntries(
            // GENERATED-BEGIN by tools/vadsrijk/zone8/verhaalplek8.py (do not edit by hand)
            Map.entry("npc:z8_trompetje", new BlockPos(5120, 64, -357)),
            Map.entry("npc:z8_trompetje_poort", new BlockPos(4578, 70, -640)),
            Map.entry("npc:z8_dubbelkin", new BlockPos(4565, 69, -646)),
            Map.entry("npc:z8_uilke", new BlockPos(5172, 64, -430)),
            Map.entry("npc:z8_minnestreel", new BlockPos(5059, 67, -333)),
            Map.entry("npc:z8_verfje", new BlockPos(5214, 68, -252)),
            Map.entry("npc:z8_haverbuik", new BlockPos(5166, 68, -232)),
            Map.entry("npc:z8_dapper", new BlockPos(5163, 68, -232)),
            Map.entry("npc:z8_deukje", new BlockPos(5186, 68, -224)),
            Map.entry("npc:z8_schuimkraag", new BlockPos(5191, 68, -278)),
            Map.entry("npc:z8_hinkepoot", new BlockPos(5211, 68, -234)),
            Map.entry("npc:z8_babbel", new BlockPos(5167, 68, -269)),
            Map.entry("npc:z8_meetlint", new BlockPos(5433, 72, -341)),
            Map.entry("npc:z8_juich", new BlockPos(5074, 75, -648)),
            Map.entry("npc:z8_juich_veld", new BlockPos(5119, 68, -481)),
            Map.entry("npc:z8_bavarois", new BlockPos(5183, 64, -428)),
            Map.entry("npc:z8_mispoes", new BlockPos(5122, 64, -418)),
            Map.entry("npc:z8_handschoen", new BlockPos(5416, 89, -785)),
            Map.entry("npc:z8_badkuip", new BlockPos(5184, 68, -525)),
            Map.entry("npc:z8_schubje", new BlockPos(5330, 74, -785)),
            Map.entry("npc:z8_stokbrood", new BlockPos(5208, 68, -275)),
            Map.entry("npc:z8_kantelaar", new BlockPos(5198, 68, -260)),
            Map.entry("npc:z8_schatkist", new BlockPos(5158, 68, -250)),
            Map.entry("npc:z8_vaandelkramer", new BlockPos(5188, 68, -255)),
            Map.entry("npc:z8_lint", new BlockPos(5154, 64, -419)),
            Map.entry("npc:z8_loof", new BlockPos(4771, 172, -637)),
            Map.entry("npc:z8_twijg", new BlockPos(4747, 88, -587)),
            Map.entry("npc:z8_mikpunt", new BlockPos(4764, 146, -624)),
            Map.entry("npc:z8_suizebol", new BlockPos(4706, 172, -576)),
            Map.entry("npc:z8_nootje", new BlockPos(4781, 80, -561)),
            Map.entry("npc:z8_hertwacht", new BlockPos(4804, 80, -559)),
            Map.entry("npc:z8_hertwacht_2", new BlockPos(4801, 80, -555)),
            Map.entry("npc:z8_hertwacht_3", new BlockPos(4791, 80, -560)),
            Map.entry("npc:z8_odette", new BlockPos(5581, 70, -666)),
            Map.entry("npc:z8_satijn", new BlockPos(5535, 69, -629)),
            Map.entry("npc:z8_pirouet", new BlockPos(5504, 66, -530)),
            Map.entry("npc:z8_komma", new BlockPos(5556, 68, -683)),
            Map.entry("npc:z8_veerman", new BlockPos(5490, 64, -581)),
            Map.entry("npc:z8_waterlelie", new BlockPos(5495, 64, -579)),
            Map.entry("npc:z8_bram", new BlockPos(4850, 104, -114)),
            Map.entry("npc:z8_omhelm", new BlockPos(4855, 104, -150)),
            Map.entry("npc:z8_bouillon", new BlockPos(4852, 80, -76)),
            Map.entry("npc:z8_ketting", new BlockPos(4799, 92, 36)),
            Map.entry("npc:z8_zoutbaard", new BlockPos(4830, 66, -48)),
            Map.entry("npc:z8_branding", new BlockPos(4850, 72, -5)),
            Map.entry("npc:z8_bertus", new BlockPos(4853, 104, -102)),
            Map.entry("npc:z8_brie", new BlockPos(5229, 64, -369)),
            Map.entry("npc:z8_brie_na", new BlockPos(5168, 64, -430)),
            Map.entry("npc:z8_streng", new BlockPos(5591, 76, -273)),
            Map.entry("npc:z8_streng_na", new BlockPos(5254, 68, -338)),
            Map.entry("npc:z8_keurig", new BlockPos(5591, 76, -268)),
            Map.entry("npc:z8_keurig_veld", new BlockPos(5218, 64, -365)),
            Map.entry("npc:z8_recht", new BlockPos(5631, 85, -291)),
            Map.entry("npc:z8_recht_veld", new BlockPos(5218, 64, -373)),
            Map.entry("npc:z8_stijf", new BlockPos(5221, 64, -361)),
            Map.entry("npc:z8_grasmat", new BlockPos(5596, 76, -298)),
            Map.entry("npc:z8_elf", new BlockPos(5691, 76, -276)),
            Map.entry("npc:z8_elf_na", new BlockPos(5230, 64, -365)),
            Map.entry("npc:z8_knecht_1", new BlockPos(5294, 73, -399)),
            Map.entry("npc:z8_knecht_2", new BlockPos(5441, 72, -338)),
            Map.entry("npc:z8_knecht_3", new BlockPos(5695, 76, -255)),
            Map.entry("npc:z8_korstje", new BlockPos(5069, 75, -641)),
            Map.entry("npc:z8_gloei", new BlockPos(5332, 74, -791)),
            Map.entry("npc:z8_plakpoot", new BlockPos(4955, 78, -255)),
            Map.entry("npc:z8_nietsaandehand", new BlockPos(5050, 90, -52)),
            Map.entry("npc:z8_porselein", new BlockPos(5379, 65, -681)),
            Map.entry("npc:z8_plonsveer", new BlockPos(5753, 65, -667)),
            Map.entry("npc:z8_blaadje", new BlockPos(4775, 108, -399)),
            Map.entry("npc:z8_vonkstil", new BlockPos(4899, 72, -667)),
            Map.entry("npc:z8_gepast", new BlockPos(5474, 68, -330)),
            Map.entry("npc:z8_stram", new BlockPos(5601, 70, -461)),
            Map.entry("npc:z8_zoek", new BlockPos(4490, 71, -672)),
            Map.entry("npc:z8_snurkema", new BlockPos(4490, 70, -669)),
            Map.entry("npc:z8_ruiltje", new BlockPos(4418, 72, -709)),
            Map.entry("npc:z8_spoorzoek", new BlockPos(5327, 72, -126)),
            Map.entry("npc:z8_nergens", new BlockPos(5724, 92, -556)),
            Map.entry("npc:z8_harnas", new BlockPos(5333, 30, -292)),
            Map.entry("npc:z8_graafgraaf", new BlockPos(5037, 59, -547)),
            Map.entry("npc:z8_kluit", new BlockPos(5029, 59, -543)),
            Map.entry("npc:z8_rechtdoor", new BlockPos(5035, 52, -487)),
            Map.entry("npc:z8_donker", new BlockPos(5040, 59, -544)),
            Map.entry("npc:z8_graafgraaf_na", new BlockPos(5112, 64, -347)),
            Map.entry("npc:z8_leermeester_smeden", new BlockPos(5188, 68, -223)),
            Map.entry("npc:z8_leermeester_naaien", new BlockPos(5166, 68, -220)),
            Map.entry("npc:z8_leermeester_brouwen", new BlockPos(5160, 68, -220)),
            Map.entry("npc:z8_leermeester_imkeren", new BlockPos(5169, 68, -218)),
            Map.entry("npc:z8_knuffelbeer_1", new BlockPos(4811, 66, -25)),
            Map.entry("npc:z8_knuffelbeer_2", new BlockPos(4837, 66, -51)),
            Map.entry("npc:z8_knuffelbeer_3", new BlockPos(4806, 80, -39)),
            Map.entry("npc:z8_knuffelbeer_4", new BlockPos(4846, 80, -63)),
            Map.entry("npc:z8_knuffelbeer_5", new BlockPos(4800, 92, -47)),
            Map.entry("npc:z8_knuffelbeer_6", new BlockPos(4848, 92, -73)),
            Map.entry("poi:z8_paard_gerust", new BlockPos(5163, 68, -232)),
            Map.entry("poi:z8_brood_proef", new BlockPos(5059, 75, -642)),
            Map.entry("poi:z8_zwaard_trek", new BlockPos(5060, 83, -648)),
            Map.entry("poi:z8_thee_schenk", new BlockPos(5055, 75, -639)),
            Map.entry("poi:z8_kom_1", new BlockPos(5294, 73, -399)),
            Map.entry("poi:z8_kom_2", new BlockPos(5441, 72, -338)),
            Map.entry("poi:z8_kom_3", new BlockPos(5694, 76, -254)),
            Map.entry("poi:z8_tak_1", new BlockPos(5405, 88, -780)),
            Map.entry("poi:z8_tak_2", new BlockPos(5399, 87, -780)),
            Map.entry("poi:z8_tak_3", new BlockPos(5413, 88, -775)),
            Map.entry("poi:z8_streep", new BlockPos(5606, 70, -461)),
            Map.entry("poi:z8_nl_vuur", new BlockPos(4420, 72, -715)),
            Map.entry("poi:z8_draak", new BlockPos(5236, 72, -726)),
            Map.entry("poi:z8_lepel", new BlockPos(4968, 78, -262)),
            Map.entry("poi:z8_jacht_bos", new BlockPos(4863, 76, -554)),
            Map.entry("poi:z8_jacht_helling", new BlockPos(4852, 103, -200)),
            Map.entry("poi:z8_jacht_das", new BlockPos(5485, 70, -302)),
            Map.entry("vondst:z8_dichtregels:1", new BlockPos(5485, 63, -595)),
            Map.entry("vondst:z8_dichtregels:2", new BlockPos(5439, 63, -708)),
            Map.entry("vondst:z8_dichtregels:3", new BlockPos(5616, 63, -760)),
            Map.entry("vondst:z8_dichtregels:4", new BlockPos(5704, 63, -632)),
            Map.entry("vondst:z8_theebloem:1", new BlockPos(5041, 75, -648)),
            Map.entry("vondst:z8_theebloem:2", new BlockPos(5064, 75, -668)),
            Map.entry("vondst:z8_theebloem:3", new BlockPos(5078, 75, -639)),
            Map.entry("vondst:z8_theebloem:4", new BlockPos(5050, 75, -630)),
            Map.entry("vondst:z8_eikelknabbel:1", new BlockPos(4706, 146, -594)),
            Map.entry("vondst:z8_eikelknabbel:2", new BlockPos(4755, 146, -630)),
            Map.entry("vondst:z8_eikelknabbel:3", new BlockPos(4697, 158, -582)),
            Map.entry("vondst:z8_eikelknabbel:4", new BlockPos(4761, 158, -638)),
            Map.entry("vondst:z8_eikelknabbel:5", new BlockPos(4710, 172, -583)),
            Map.entry("vondst:z8_zwanenveer:1", new BlockPos(5502, 66, -529)),
            Map.entry("vondst:z8_zwanenveer:2", new BlockPos(5518, 66, -528)),
            Map.entry("vondst:z8_zwanenveer:3", new BlockPos(5490, 66, -524)),
            Map.entry("vondst:z8_zwanenveer:4", new BlockPos(5519, 66, -533)),
            Map.entry("vondst:z8_zwanenveer:5", new BlockPos(5510, 67, -538)),
            Map.entry("vondst:z8_das_raar:1", new BlockPos(5594, 76, -293)),
            Map.entry("vondst:z8_das_raar:2", new BlockPos(5650, 76, -239)),
            Map.entry("vondst:z8_das_raar:3", new BlockPos(5625, 76, -237)),
            Map.entry("vondst:z8_das_raar:4", new BlockPos(5690, 76, -269)),
            Map.entry("vondst:z8_das_raar:5", new BlockPos(5707, 76, -239)),
            Map.entry("vondst:z8_molvlag:1", new BlockPos(4902, 78, -354)),
            Map.entry("vondst:z8_molvlag:2", new BlockPos(5252, 64, -333)),
            Map.entry("vondst:z8_molvlag:3", new BlockPos(5573, 86, -666)),
            Map.entry("vondst:z8_haver:1", new BlockPos(5013, 74, -257)),
            Map.entry("vondst:z8_haver:2", new BlockPos(5031, 74, -268)),
            Map.entry("vondst:z8_haver:3", new BlockPos(4945, 78, -302)),
            Map.entry("vondst:z8_haver:4", new BlockPos(4961, 78, -312)),
            Map.entry("vondst:z8_sporen:1", new BlockPos(4477, 71, -665)),
            Map.entry("vondst:z8_sporen:2", new BlockPos(4467, 71, -680)),
            Map.entry("vondst:z8_sporen:3", new BlockPos(4458, 71, -669)),
            Map.entry("vondst:z8_onderdelen:1", new BlockPos(5172, 68, -520)),
            Map.entry("vondst:z8_onderdelen:2", new BlockPos(5192, 70, -517)),
            Map.entry("vondst:z8_onderdelen:3", new BlockPos(5177, 68, -534)),
            Map.entry("vondst:z8_onderdelen:4", new BlockPos(5316, 71, -413)),
            Map.entry("vondst:z8_gasten:1", new BlockPos(5319, 74, -790)),
            Map.entry("vondst:z8_gasten:2", new BlockPos(5314, 74, -764)),
            Map.entry("vondst:z8_gasten:3", new BlockPos(5341, 74, -770)),
            Map.entry("vondst:z8_schaapjes:1", new BlockPos(5306, 74, -756)),
            Map.entry("vondst:z8_schaapjes:2", new BlockPos(5350, 74, -750)),
            Map.entry("vondst:z8_schaapjes:3", new BlockPos(5322, 74, -740)),
            Map.entry("vondst:z8_schaapjes:4", new BlockPos(5364, 77, -764)),
            Map.entry("vondst:z8_schaapjes:5", new BlockPos(5334, 74, -726)),
            Map.entry("knuffel:knuffel_1", new BlockPos(5103, 64, -364)),
            Map.entry("knuffel:knuffel_2", new BlockPos(5051, 75, -628)),
            Map.entry("knuffel:knuffel_3", new BlockPos(5150, 84, -762)),
            Map.entry("knuffel:knuffel_4", new BlockPos(5549, 68, -648)),
            Map.entry("knuffel:knuffel_5", new BlockPos(5112, 68, -477)),
            Map.entry("knuffel:knuffel_6", new BlockPos(5698, 76, -258)),
            Map.entry("knuffel:knuffel_7", new BlockPos(5316, 74, -762)),
            Map.entry("knuffel:knuffel_8", new BlockPos(5638, 98, -284)),
            Map.entry("schat:vuurtoren", new BlockPos(4852, 96, -13)),
            Map.entry("schat:tribune", new BlockPos(5070, 64, -306)),
            Map.entry("schat:zwaan", new BlockPos(5625, 96, -629)),
            Map.entry("brief:hobby", new BlockPos(5604, 76, -258)),
            Map.entry("brief:verslag", new BlockPos(5313, 75, -119)),
            Map.entry("brief:bestelling", new BlockPos(5438, 72, -339)),
            Map.entry("brief:duim", new BlockPos(5714, 92, -550)),
            Map.entry("brief:bluf", new BlockPos(5169, 64, -428))
            // GENERATED-END
    );

    /** The pois of quests that are the world's (Z8_IDS 2), by id. */
    static final List<String> WERELD_POI = List.of("z8_poortboog", "z8_weegschaal", "z8_driesprong", "z8_scorebord", "z8_taart_midden", "z8_das_arena", "z8_lijst",
            "z8_schietbaan", "z8_zeephelling", "z8_zeepkist_start", "z8_finish", "z8_veld", "z8_tolbrug", "z8_kroonruine", "z8_ronde_tafel", "z8_stilleboom",
            "z8_hert_poort", "z8_hert_schietvloer", "z8_hert_zaal", "z8_hert_top", "z8_vliegbaan_1", "z8_vliegbaan_2", "z8_vliegbaan_3", "z8_lange_baan",
            "z8_lange_baan_eind", "z8_steiger", "z8_puzzel_zwaan", "z8_schrijftafel", "z8_zwaan_zaal", "z8_zwaan_oever", "z8_zwaan_brug", "z8_hals", "z8_tuin_1", "z8_tuin_4",
            "z8_zwaan_rond", "z8_riviermond", "z8_kettingbrug", "z8_keuken", "z8_beer_poort", "z8_beer_zaal", "z8_katrol_1", "z8_katrol_2", "z8_katrol_3",
            "z8_haven", "z8_vuurtoren", "z8_bastion_o", "z8_strand", "z8_akkers", "z8_akker_2", "z8_stal", "z8_smidse", "z8_atelier", "z8_zwaard", "z8_pension",
            "z8_das_poort", "z8_das_tuin", "z8_das_thee", "z8_das_achter", "z8_modder_1", "z8_modder_2", "z8_modder_3", "z8_valkenklif", "z8_jachtbos",
            "z8_jachtbos_mand", "z8_reus", "z8_grensheuvel", "z8_mol_deur", "z8_mol_zaal", "z8_mol_boven", "z8_mol_stamp_1", "z8_mol_stamp_2", "z8_mol_stamp_3",
            "z8_post_boomhut_top", "z8_opstelplaats", "z8_brie_tafel", "z8_nl_tapijtrust", "z8_nl_schildknaap", "z8_kampvuur_driesprong",
            "z8_vaandel_hert_1", "z8_vaandel_zwaan_1", "z8_vaandel_beer_1", "z8_vaandel_hert_3", "z8_vaandel_zwaan_3", "z8_vaandel_beer_3");

    public static final Map<String, BlockPos> NPC = new LinkedHashMap<>(), POI = new LinkedHashMap<>(), KNUFFEL = new LinkedHashMap<>(), BRIEF = new LinkedHashMap<>();
    /** The 3 secret treasures (npc.SchatKistjes places their chests). */
    public static final Map<String, BlockPos> SCHAT = new LinkedHashMap<>();
    /** Find kind ("z8_theebloem") -> its spots ("theebloem_1" -> pos), only while their quest runs. */
    public static final Map<String, Map<String, BlockPos>> VONDST = new LinkedHashMap<>();
    public static final Map<String, String> VONDST_QUEST = Map.ofEntries(Map.entry("z8_dichtregels", "z8_hq02b_zwaan"), Map.entry("z8_theebloem", "z8_zw2_thee"),
            Map.entry("z8_eikelknabbel", "z8_he1_wielen"), Map.entry("z8_zwanenveer", "z8_zn1_nummer_vier"), Map.entry("z8_das_raar", "z8_da2_tuin"),
            Map.entry("z8_molvlag", "z8_mol2_streep"), Map.entry("z8_haver", "z8_rq_ridderpaard"), Map.entry("z8_sporen", "z8_nl_schild1"),
            Map.entry("z8_onderdelen", "z8_rq_zeepkist"), Map.entry("z8_gasten", "z8_s02_kamer_drie"), Map.entry("z8_schaapjes", "z8_s03_heimwee"));
    public static final List<String> UITKIJK_IDS = List.of("z8_valkenklif", "z8_post_boomhut_top", "z8_hert_top", "z8_hals", "z8_bastion_o");
    public static final int POI_STRAAL = 5, POI_HOOGTE = 6, VIND_STRAAL = 4, VIND_HOOGTE = 4;

    /** Areas: the Verkenningsboek, the tracker. */
    public static final List<String> GEBIEDEN = List.of("z8_driesprong", "z8_toernooiveld", "z8_hertenburcht", "z8_zwanenburcht", "z8_berenburcht",
            "z8_dassenburcht", "z8_hertenbos", "z8_velden", "z8_kust", "z8_jachtbos", "z8_kroonheuvel", "z8_dassenland", "z8_rijk");
    /** Area id -> where the tracker points for "in area x" (hunting ground: outside the safe towns). */
    public static final Map<String, BlockPos> GEBIED_DOEL = new LinkedHashMap<>();
    /** Area id -> its campfire. */
    public static final Map<String, BlockPos> KAMPVUUR = new LinkedHashMap<>();
    public static final List<BlockPos> KAMPVUREN;
    /** The eight outposts: id -> resident (VERHAAL 9). */
    public static final Map<String, String> POSTEN = new LinkedHashMap<>();

    static {
        List<String> volgorde = new ArrayList<>(ALLE.keySet());
        Collections.sort(volgorde);   // (Map.ofEntries has no order: keep a stable one)
        for (String id : WERELD_POI) {
            BlockPos b = Z8WereldPlekken.plek(id);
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
                case "knuffel" -> KNUFFEL.put(d[1], b);
                case "schat" -> SCHAT.put(d[1], b);
                case "brief" -> BRIEF.put(d[1], b);
                case "vondst" -> VONDST.computeIfAbsent(d[1], x -> new LinkedHashMap<>()).put(d[1].substring(3) + "_" + d[2], b);
                default -> {
                }
            }
        }
        String[] post = {"honing", "plakpoot", "wacht", "nietsaandehand", "thee", "porselein", "boot", "plonsveer", "boomhut", "blaadje", "kapel", "vonkstil", "tol",
                "gepast", "schildwacht", "stram"};
        for (int i = 0; i < post.length; i += 2) {
            POSTEN.put("z8_post_" + post[i], "z8_" + post[i + 1]);
        }
        for (String g : GEBIEDEN) {
            String p = switch (g) {
                case "z8_driesprong" -> "z8_driesprong";
                case "z8_toernooiveld", "z8_rijk" -> "z8_veld";
                case "z8_hertenburcht" -> "z8_hert_poort";
                case "z8_zwanenburcht" -> "z8_zwaan_brug";
                case "z8_berenburcht" -> "z8_beer_poort";
                case "z8_dassenburcht" -> "z8_das_poort";
                case "z8_hertenbos" -> "z8_jacht_bos";
                case "z8_velden" -> "z8_jacht_helling";
                case "z8_kust" -> "z8_strand";
                case "z8_kroonheuvel" -> "z8_kroonruine";
                case "z8_dassenland" -> "z8_jacht_das";
                default -> g;
            };
            GEBIED_DOEL.put(g, poiOf(p, Z8WereldPlekken.DRIESPRONG));
        }
        String[][] vuur = {{"z8_driesprong", "z8_kampvuur_driesprong"}, {"z8_hertenburcht", "z8_kampvuur_hert"}, {"z8_zwanenburcht", "z8_kampvuur_zwaan"},
                {"z8_berenburcht", "z8_kampvuur_beer"}, {"z8_dassenland", "z8_kampvuur_grensheuvel"}};
        List<BlockPos> l = new ArrayList<>();
        for (String[] v : vuur) {
            BlockPos b = Z8WereldPlekken.plek(v[1]);
            if (b != null) {
                KAMPVUUR.put(v[0], b);
                l.add(b);
            }
        }
        KAMPVUREN = List.copyOf(l);
    }

    /** Is this point in zone 8? (the only zone test; never an own box) */
    public static boolean zone8(double x, double y, double z) {
        return VadsrijkZones.zoneVan(x, y, z) == VadsrijkZones.Zone.Z8;
    }

    /** The strip in front of it (no zone's box): near the Karavaanhof or the Zwervende Schildknaap. */
    public static boolean strook(double x, double y, double z) {
        return VadsrijkZones.zoneVan(x, y, z) == null && (bij(x, z, "z8_nl_tapijtrust") || bij(x, z, "z8_nl_schildknaap"));
    }

    private static boolean bij(double x, double z, String id) {
        BlockPos b = Z8WereldPlekken.plek(id);
        return b != null && Math.hypot(x - b.getX(), z - b.getZ()) < 140;
    }

    /** Where the story's ticker runs: the zone and the strip. */
    public static boolean hier(double x, double y, double z) {
        return zone8(x, y, z) || strook(x, y, z);
    }

    /** A story place by id: the story's own, else the world's. */
    @Nullable
    public static BlockPos poi(String id) {
        BlockPos b = POI.get(id);
        return b != null ? b : Z8WereldPlekken.plek(id);
    }

    static BlockPos poiOf(String id, BlockPos anders) {
        BlockPos b = poi(id);
        return b != null ? b : anders;
    }

    /** How near (blocks, height) a poi counts: the water stops and the big round places are wider. */
    static int straal(String poi) {
        return poi.startsWith("z8_tuin_") || poi.equals("z8_zwaan_rond") || poi.equals("z8_riviermond") ? 22
                : poi.equals("z8_veld") || poi.equals("z8_lijst") || poi.equals("z8_akkers") ? 18 : poi.equals("z8_jachtbos_mand") ? 4
                        : poi.startsWith("z8_vliegbaan_") || poi.startsWith("z8_das_poort") || poi.equals("z8_steiger") ? 7 : POI_STRAAL;
    }

    static int hoogte(String poi) {
        return straal(poi) > 10 ? 14 : POI_HOOGTE;
    }

    /** A camera at a spot (pos, look-at, pos, look-at). */
    static Vec3[] camera(BlockPos b) {
        Vec3 c = Vec3.atCenterOf(b);
        return new Vec3[] {c.add(6, 5, 7), c.add(0, 2, 0), c.add(-8, 12, 9), c.add(0, 2, 0)};
    }
}
