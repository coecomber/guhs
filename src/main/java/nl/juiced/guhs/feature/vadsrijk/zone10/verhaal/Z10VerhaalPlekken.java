package nl.juiced.guhs.feature.vadsrijk.zone10.verhaal;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.indeling.VadsrijkZones;
import nl.juiced.guhs.feature.vadsrijk.zone10.Z10Ids;
import nl.juiced.guhs.feature.vadsrijk.zone10.wereld.Z10WereldPlekken;

/**
 * Zone 10: where the story's people and things are (slice verhaal). Every spot is RELATIVE to an anchor of the world
 * ({@link Z10WereldPlekken#plek}, data: contract, land, hal1..hal7): {@code {kind:id, anchor, dx, dy, dz}}. A hall slice that puts the very
 * same id (for example {@code zone10_knus} or {@code zone10_kar_1}) in its own json wins: then that exact spot is used. So a moved hall
 * moves its people along, and nothing here holds a hard-coded coordinate. Kinds: {@code npc}, {@code poi}, {@code vondst:<kind>:<n>}
 * (finds while their quest runs), {@code brief:<id>}. The Gelukssteentjes and the treasures are the world's anchors themselves
 * ({@code zone10_steentje_<n>}, {@code zone10_schat_*}). tools/features/vadsrijk_zone10_verhaal.py reads this table (ids, where texts).
 */
public final class Z10VerhaalPlekken {
    /** {kind:id, anchor, dx, dy, dz} */
    static final String[][] EIGEN = {
            // ---- hal 1 Onderdak
            {"npc:zone10_knus", "zone10_breihuis", "2", "0", "2"},
            {"npc:zone10_dichtbij", "zone10_verzetsmuur", "2", "0", "0"},
            {"npc:zone10_kolenpan", "zone10_soepkeuken", "1", "0", "1"},
            {"npc:zone10_wolsok", "zone10_herberg", "1", "0", "1"},
            {"npc:zone10_moos", "zone10_vluchthoek", "2", "0", "1"},
            {"npc:zone10_dunnetje", "zone10_poortmond", "3", "0", "4"},
            {"npc:zone10_pikkie", "zone10_vluchthoek", "-2", "0", "2"},
            {"npc:zone10_wisselpost", "zone10_post", "1", "0", "0"},
            {"npc:zone10_bertrand", "zone10_deurmat", "-3", "0", "3"},
            {"npc:zone10_kwartiermeester", "zone10_onderdak", "-6", "0", "6"},
            {"npc:zone10_bank", "zone10_bank", "1", "0", "0"},
            {"npc:zone10_kramer", "zone10_marktkraam", "1", "0", "0"},
            {"npc:zone10_leermeester_smeden", "zone10_marktkraam", "5", "0", "-3"},
            {"npc:zone10_leermeester_koken", "zone10_soepkeuken", "-3", "0", "2"},
            {"poi:zone10_bed_1", "zone10_vluchthoek", "4", "0", "-2"},
            {"poi:zone10_bed_2", "zone10_vluchthoek", "-1", "0", "-4"},
            {"poi:zone10_bed_3", "zone10_vluchthoek", "-5", "0", "-1"},
            {"poi:zone10_ketel", "zone10_soepkeuken", "3", "0", "-1"},
            {"poi:zone10_lorrie_start", "zone10_onderdak", "12", "0", "-14"},
            // ---- galerij 1-2 (Flapoor)
            {"vondst:spoor:1", "zone10_gal_12", "-6", "0", "30"},
            {"vondst:spoor:2", "zone10_gal_12", "-2", "0", "12"},
            {"vondst:spoor:3", "zone10_gal_12", "3", "0", "-8"},
            {"vondst:spoor:4", "zone10_gal_12", "6", "0", "-24"},
            {"poi:zone10_vleermuisnest", "zone10_gal_12", "4", "0", "-30"},
            // ---- hal 2 De Glimgrot
            {"npc:zone10_duister", "zone10_steiger", "3", "0", "1"},
            {"npc:zone10_ploeter", "zone10_vleermuiseiland", "2", "1", "1"},
            {"npc:zone10_glimoog", "zone10_steiger", "-3", "0", "2"},
            {"npc:zone10_dauwtje", "zone10_zwammenwoud", "2", "0", "1"},
            {"npc:zone10_scharrel", "zone10_steiger", "6", "-1", "4"},
            {"npc:zone10_kaarsvet", "zone10_kaarsvet_kelder", "1", "0", "0"},
            {"npc:zone10_vlerk", "zone10_vleermuiseiland", "-2", "3", "0"},
            {"poi:zone10_lichtspoor", "zone10_vleermuiseiland", "12", "-3", "22"},
            {"poi:zone10_waterval_holte", "zone10_waterval", "-4", "0", "0"},
            {"poi:zone10_sporenpot_1", "zone10_zwammenwoud", "6", "0", "4"},
            {"poi:zone10_sporenpot_2", "zone10_zwammenwoud", "-5", "0", "6"},
            {"poi:zone10_sporenpot_3", "zone10_zwammenwoud", "-7", "0", "-5"},
            {"poi:zone10_sporenpot_4", "zone10_zwammenwoud", "5", "0", "-7"},
            {"poi:zone10_kiezel_1", "zone10_steiger", "-14", "-1", "-10"},
            {"poi:zone10_kiezel_2", "zone10_zwammenwoud", "12", "0", "10"},
            {"poi:zone10_kiezel_3", "zone10_waterval", "8", "0", "6"},
            {"vondst:glimzwam:1", "zone10_zwammenwoud", "3", "0", "-3"},
            {"vondst:glimzwam:2", "zone10_zwammenwoud", "-3", "0", "3"},
            {"vondst:glimzwam:3", "zone10_zwammenwoud", "8", "0", "-1"},
            {"vondst:glimzwam:4", "zone10_zwammenwoud", "-8", "0", "-2"},
            {"vondst:glimzwam:5", "zone10_zwammenwoud", "0", "0", "9"},
            {"vondst:glimvis:1", "zone10_steiger", "-8", "-1", "-6"},
            {"vondst:glimvis:2", "zone10_steiger", "10", "-1", "-8"},
            {"vondst:glimvis:3", "zone10_zwammenwoud", "14", "-1", "18"},
            {"vondst:glimvis:4", "zone10_waterval", "10", "-1", "-6"},
            {"vondst:glimvis:5", "zone10_vleermuiseiland", "-10", "-3", "8"},
            // ---- hal 3 Dieptal
            {"npc:zone10_pikhouweel", "zone10_ploeghuis", "2", "0", "2"},
            {"npc:zone10_bikkel", "zone10_ploeghuis", "4", "0", "-2"},
            {"npc:zone10_hamerteen", "zone10_smidse", "2", "0", "0"},
            {"npc:zone10_mozzarel", "zone10_smidse", "-4", "0", "3"},
            {"npc:zone10_emmentaler", "zone10_ploeghuis", "-8", "0", "-4"},
            {"npc:zone10_kiezelbaard", "zone10_ploeghuis", "6", "0", "-2"},
            {"npc:zone10_remmeloos", "zone10_lorrietoren", "2", "0", "0"},
            {"npc:zone10_piekeltje", "zone10_schacht13", "6", "0", "3"},
            {"npc:zone10_koor", "zone10_ploeghuis", "6", "0", "4"},
            {"poi:zone10_kar_1", "zone10_smidse", "6", "0", "5"},
            {"poi:zone10_kar_2", "zone10_schacht13", "8", "0", "-4"},
            {"poi:zone10_kar_3", "zone10_ploeghuis", "-10", "0", "6"},
            {"poi:zone10_staking", "zone10_ploeghuis", "0", "0", "8"},
            {"poi:zone10_koor_plek", "zone10_ploeghuis", "6", "0", "6"},
            {"poi:zone10_lunch_1", "zone10_smidse", "8", "0", "-6"},
            {"poi:zone10_lunch_2", "zone10_schacht13", "10", "0", "6"},
            {"poi:zone10_lunch_3", "zone10_spaarschacht", "8", "0", "4"},
            {"poi:zone10_kist_1", "zone10_spaarschacht", "-3", "0", "0"},
            {"poi:zone10_kist_2", "zone10_spaarschacht", "-6", "0", "1"},
            {"poi:zone10_kist_3", "zone10_spaarschacht", "-9", "0", "-1"},
            {"poi:zone10_kist_4", "zone10_spaarschacht", "-12", "0", "0"},
            {"poi:zone10_inspectie", "zone10_spaarschacht", "2", "0", "5"},
            {"poi:zone10_knarretje", "zone10_spaarschacht", "-10", "0", "-6"},
            {"vondst:opateken:1", "zone10_spaarschacht", "2", "1", "-3"},
            {"vondst:opateken:2", "zone10_schacht13", "3", "1", "4"},
            {"vondst:opateken:3", "zone10_smidse", "-3", "1", "-3"},
            {"vondst:steenwortel:1", "zone10_spaarschacht", "5", "0", "-2"},
            {"vondst:steenwortel:2", "zone10_spaarschacht", "6", "0", "3"},
            {"vondst:erts:1", "zone10_smidse", "-8", "2", "-6"},
            {"vondst:erts:2", "zone10_ploeghuis", "-6", "2", "-8"},
            {"vondst:erts:3", "zone10_mijnbel", "4", "0", "4"},
            {"vondst:erts:4", "zone10_lorrietoren", "-4", "1", "3"},
            {"vondst:erts:5", "zone10_bovenste_trede", "3", "1", "-2"},
            // ---- hal 4 Het Vergeten Rijk
            {"npc:zone10_bikkel_rijk", "zone10_hiel", "3", "-15", "3"},
            {"npc:zone10_nogsteeds", "zone10_eerste_koning", "8", "0", "10"},
            {"npc:zone10_stoffer", "zone10_lessenaar", "2", "0", "0"},
            {"npc:zone10_galmvijf", "zone10_eerste_koning", "12", "2", "4"},
            {"npc:zone10_poortbeeld_1", "zone10_oude_poort_1", "0", "4", "0"},
            {"npc:zone10_poortbeeld_2", "zone10_oude_poort_2", "0", "4", "0"},
            {"npc:zone10_poortbeeld_3", "zone10_oude_poort_3", "0", "4", "0"},
            {"poi:zone10_krijtje", "zone10_keukentje", "0", "0", "-2"},
            {"poi:zone10_wachtpost", "zone10_eerste_koning", "8", "0", "12"},
            {"poi:zone10_vaandel", "zone10_eerste_koning", "4", "0", "4"},
            {"vondst:tablet:1", "zone10_oude_poort_1", "6", "0", "4"},
            {"vondst:tablet:2", "zone10_oude_poort_2", "-6", "0", "4"},
            {"vondst:tablet:3", "zone10_koningsvoet_2", "6", "0", "6"},
            {"vondst:tablet:4", "zone10_koningsvoet_4", "-6", "0", "6"},
            {"vondst:tablet:5", "zone10_wachthuisje", "-4", "0", "4"},
            {"vondst:tablet:6", "zone10_keukentje", "4", "0", "4"},
            {"vondst:tablet:7", "zone10_oude_poort_3", "6", "0", "-4"},
            // ---- hal 5 De Kristalkathedraal
            {"npc:zone10_zoemtoon", "zone10_kampvuur_kathedraal", "-4", "0", "-6"},
            {"npc:zone10_parmezaan", "zone10_boortoren_1", "2", "0", "2"},
            {"npc:zone10_ricotta", "zone10_boortoren_2", "2", "0", "2"},
            {"npc:zone10_feta", "zone10_boortoren_3", "2", "0", "2"},
            {"npc:zone10_kristalreus", "zone10_reuzenbed", "0", "0", "4"},
            {"npc:zone10_emmentaler_na", "zone10_kampvuur_kathedraal", "5", "0", "-3"},
            {"poi:zone10_rups", "zone10_zuiltrap", "0", "40", "0"},
            {"vondst:boorgat:1", "zone10_kristal_1", "3", "2", "0"},
            {"vondst:boorgat:2", "zone10_kristal_2", "3", "2", "0"},
            {"vondst:boorgat:3", "zone10_kristal_3", "3", "2", "0"},
            {"vondst:boorgat:4", "zone10_kristal_4", "3", "2", "0"},
            {"vondst:boorgat:5", "zone10_kristal_5", "3", "2", "0"},
            {"vondst:boorgat:6", "zone10_kristal_6", "3", "2", "0"},
            {"vondst:boorgat:7", "zone10_kristal_7", "3", "2", "0"},
            {"vondst:boorgat:8", "zone10_boortoren_2", "-4", "1", "3"},
            // ---- hal 6 De Grote Pers
            {"npc:zone10_drukduim", "zone10_koekjespers", "4", "0", "0"},
            {"npc:zone10_knarsbeen", "zone10_pers_kade", "6", "0", "3"},
            {"npc:zone10_kwark", "zone10_pers_kade", "4", "0", "-3"},
            {"npc:zone10_persknecht", "zone10_pers_kade", "8", "0", "6"},
            {"npc:zone10_fluister", "zone10_raid_ingang", "2", "0", "0"},
            {"npc:zone10_hendel", "zone10_raid_ingang", "-3", "0", "2"},
            {"npc:zone10_salamandertje", "zone10_pers_kade", "-3", "0", "4"},
            {"poi:zone10_sluip", "zone10_pers", "0", "0", "14"},
            {"poi:zone10_dictaat", "zone10_meterzaal", "4", "0", "3"},
            {"poi:zone10_buizenpost", "zone10_meterzaal", "-4", "0", "2"},
            {"poi:zone10_salamander_moeder", "zone10_pers_kade", "-8", "-4", "8"},
            // ---- hal 7 De Grenspoort, de flank
            {"npc:zone10_klepje", "zone10_kattenluik", "-3", "0", "2"},
            {"npc:zone10_steil", "zone10_flank_oost", "0", "0", "0"},
            {"npc:zone10_drukduim_poort", "zone10_poort", "-6", "0", "6"},
            {"poi:zone10_ringslot", "zone10_poort", "-4", "0", "0"},
            {"poi:zone10_afscheid", "zone10_poort", "-16", "0", "-4"},
            {"poi:zone10_mand", "zone10_kattenluik", "-2", "0", "-2"},
            {"poi:zone10_bok_1", "zone10_flank_oost", "12", "8", "-10"},
            {"poi:zone10_bok_2", "zone10_flank_oost", "-10", "12", "-14"},
            {"poi:zone10_bok_3", "zone10_flank_oost", "18", "16", "8"},
            {"poi:zone10_bok_4", "zone10_flank_oost", "-16", "6", "12"},
            // ---- the letters "Uit Nooitgenoeg" (VERHAAL10 10)
            {"brief:meetlat", "zone10_ploeghuis", "-9", "0", "-5"},
            {"brief:vingerhoed", "zone10_rooster", "-6", "0", "4"},
            {"brief:kladje", "zone10_meterzaal", "5", "0", "4"},
            {"brief:krabbel", "zone10_kattenluik", "1", "0", "1"},
            {"brief:brie_liegt", "zone10_koekjespers", "5", "0", "2"},
    };

    /** The pois of quests, travel and the book that are the world's own anchors (Z10_IDS 11), by id. */
    static final List<String> WERELD_POI = List.of("zone10_poortmond", "zone10_vluchthoek", "zone10_steiger", "zone10_vleermuiseiland", "zone10_zwammenwoud",
            "zone10_waterval", "zone10_rooster", "zone10_uitmond", "zone10_ploeghuis", "zone10_smidse", "zone10_lorrietoren", "zone10_put", "zone10_schacht13",
            "zone10_spaarschacht", "zone10_gelukswand", "zone10_vergeten_trap", "zone10_hiel", "zone10_koningslaan", "zone10_lege_sokkel", "zone10_lessenaar",
            "zone10_keukentje", "zone10_eerste_koning", "zone10_schaal", "zone10_wachthuisje", "zone10_voorraadkamer", "zone10_koningsvoet_1",
            "zone10_koningsvoet_2", "zone10_koningsvoet_3", "zone10_koningsvoet_4", "zone10_koningsvoet_5", "zone10_koningsvoet_6", "zone10_hartbrug",
            "zone10_hartplatform", "zone10_boortoren_1", "zone10_boortoren_2", "zone10_boortoren_3", "zone10_reuzenbed", "zone10_zuiltrap", "zone10_kristal_1",
            "zone10_pers", "zone10_meterzaal", "zone10_duimtuintje", "zone10_pers_kade", "zone10_koekjespers", "zone10_buizenpost_uit", "zone10_gal_56",
            "zone10_grenspoort", "zone10_poort", "zone10_kattenluik", "zone10_poorttoren", "zone10_luik_buiten", "zone10_flank_oost", "zone10_platte_top",
            "zone10_drakennest_1", "zone10_drakennest_2", "zone10_drakennest_3", "zone10_kraaiennest", "zone10_druppelrand", "zone10_bovenste_trede",
            "zone10_hartbalkon", "zone10_lichtschacht", "zone10_echokamer", "zone10_smokkelboot_rooster", "zone10_smokkelboot_uitmond", "zone10_kaarsvet_kelder",
            "zone10_kampvuur_onderdak", "zone10_kampvuur_kathedraal", "zone10_kampvuur_grenspoort", "zone10_onderdak", "zone10_mijnbel", "zone10_raid_ingang");

    public static final Map<String, BlockPos> NPC = new LinkedHashMap<>(), POI = new LinkedHashMap<>(), BRIEF = new LinkedHashMap<>();
    /** Find kind ("opateken", "tablet", ...) -> its spots ("opateken_1" -> pos). */
    public static final Map<String, Map<String, BlockPos>> VONDST = new LinkedHashMap<>();
    /** The 4 secret treasures (npc.SchatKistjes places their chests; ids Z10Ids.SCHATTEN). */
    public static final Map<String, BlockPos> SCHAT = new LinkedHashMap<>();
    /** The 21 Gelukssteentjes (1..21 -> anchor zone10_steentje_n). */
    public static final Map<Integer, BlockPos> STEENTJE = new LinkedHashMap<>();
    public static final List<String> UITKIJK_IDS = Z10Ids.UITKIJK;
    public static final int POI_STRAAL = 5, POI_HOOGTE = 5, VIND_STRAAL = 3, VIND_HOOGTE = 4;
    /** Hunting areas (the tracker for "in area x") and every hall: area id -> where the tracker points. */
    public static final Map<String, BlockPos> GEBIED_DOEL = new LinkedHashMap<>();
    /** The areas of the book (halls and galleries, in route order). */
    public static final List<String> GEBIEDEN = List.of("zone10_onderdak", "zone10_gal_12", "zone10_glimgrot", "zone10_gal_23", "zone10_dieptal", "zone10_vergeten_rijk",
            "zone10_gal_35", "zone10_kathedraal", "zone10_gal_56", "zone10_pers_buiten", "zone10_gal_67", "zone10_grenspoort");
    /** Campfire id (= its area) -> its block (Z10Ids.KAMPVUREN; anchor zone10_kampvuur_<naam>). */
    public static final Map<String, BlockPos> KAMPVUUR = new LinkedHashMap<>();
    public static final List<BlockPos> KAMPVUREN;

    static {
        for (String id : WERELD_POI) {
            BlockPos b = Z10WereldPlekken.plek(id);
            if (b != null) {
                POI.put(id, b);
            }
        }
        for (String[] r : EIGEN) {
            String[] d = r[0].split(":");
            String id = d[d.length - 1];
            BlockPos b = spot(d[0].equals("vondst") ? "zone10_" + d[1] + "_" + d[2] : d[0].equals("brief") ? "zone10_brief_" + id : id, r);
            if (b == null) {
                continue;   // (an anchor that is not there: that spot is missing, the tests say which)
            }
            switch (d[0]) {
                case "npc" -> NPC.put(id, b);
                case "poi" -> POI.put(id, b);
                case "brief" -> BRIEF.put(id, b);
                case "vondst" -> {
                    VONDST.computeIfAbsent(d[1], x -> new LinkedHashMap<>()).put(d[1] + "_" + d[2], b);
                    POI.put("zone10_" + d[1] + "_" + d[2], b);   // (the tracker points at them too)
                }
                default -> {
                }
            }
        }
        for (int i = 1; i <= 3; i++) {   // (the dragons' nests are anchors of the world: counted as finds of ga1)
            BlockPos b = Z10WereldPlekken.plek("zone10_drakennest_" + i);
            if (b != null) {
                VONDST.computeIfAbsent("nest", x -> new LinkedHashMap<>()).put("nest_" + i, b);
            }
        }
        for (String id : Z10Ids.SCHATTEN) {
            BlockPos b = Z10WereldPlekken.plek(id);
            if (b != null) {
                SCHAT.put(id, b);
            }
        }
        for (int n = 1; n <= Z10Ids.STEENTJES; n++) {
            BlockPos b = Z10WereldPlekken.plek(Z10Ids.steentjeVlag(n));
            if (b != null) {
                STEENTJE.put(n, b);
            }
        }
        for (String g : GEBIEDEN) {
            GEBIED_DOEL.put(g, poiOf(g, Z10WereldPlekken.ONDERDAK));
        }
        for (String g : List.of("zone10_put", "zone10_reuzenbed", "zone10_flank_oost", "zone10_pers_buiten", "zone10_keukentje", "zone10_wachthuisje", "zone10_hartbrug",
                "zone10_meterzaal")) {
            GEBIED_DOEL.put(g, poiOf(g, Z10WereldPlekken.ONDERDAK));
        }
        List<BlockPos> l = new ArrayList<>();
        for (String k : Z10Ids.KAMPVUREN) {
            BlockPos b = Z10WereldPlekken.plek("zone10_kampvuur_" + k.substring(7));
            if (b != null) {
                KAMPVUUR.put(k, b);
                l.add(b);
            }
        }
        KAMPVUREN = List.copyOf(l);
    }

    private Z10VerhaalPlekken() {
    }

    /** A hall slice's exact spot of this id, else its anchor plus the offset. */
    @Nullable
    private static BlockPos spot(String eigenId, String[] r) {
        BlockPos exact = Z10WereldPlekken.plek(eigenId);
        if (exact != null && !eigenId.equals(r[1])) {
            return exact;
        }
        BlockPos a = Z10WereldPlekken.plek(r[1]);
        return a == null ? null : a.offset(Integer.parseInt(r[2]), Integer.parseInt(r[3]), Integer.parseInt(r[4]));
    }

    /** Is this point in zone 10? (the only zone test; never an own box) */
    public static boolean zone10(double x, double y, double z) {
        return VadsrijkZones.zoneVan(x, y, z) == VadsrijkZones.Zone.Z10;
    }

    /** A story place by id: the story's own, else the world's. */
    @Nullable
    public static BlockPos poi(String id) {
        BlockPos b = POI.get(id);
        return b != null ? b : Z10WereldPlekken.plek(id);
    }

    static BlockPos poiOf(String id, BlockPos anders) {
        BlockPos b = poi(id);
        return b != null ? b : anders;
    }

    /** How near (blocks) a poi counts: halls and squares are wider, a spot you must stand on is narrow. */
    static int straal(String poi) {
        return switch (poi) {
            case "zone10_poortmond", "zone10_ploeghuis", "zone10_steiger" -> 12;
            case "zone10_lichtspoor", "zone10_sluip", "zone10_platte_top", "zone10_vergeten_trap", "zone10_gal_56", "zone10_vluchthoek" -> 10;
            case "zone10_voorraadkamer", "zone10_schaal", "zone10_poorttoren", "zone10_afscheid", "zone10_rups", "zone10_knarretje", "zone10_waterval_holte" -> 6;
            case "zone10_wachtpost", "zone10_ringslot", "zone10_krijtje" -> 3;
            default -> POI_STRAAL;
        };
    }

    static int hoogte(String poi) {
        return switch (poi) {
            case "zone10_ploeghuis", "zone10_poortmond", "zone10_vergeten_trap", "zone10_platte_top" -> 14;
            case "zone10_schaal", "zone10_poorttoren", "zone10_rups" -> 8;
            default -> POI_HOOGTE;
        };
    }

    /** A camera at a spot (pos, look-at, pos, look-at). */
    static Vec3[] camera(BlockPos b) {
        Vec3 c = Vec3.atCenterOf(b);
        return new Vec3[] {c.add(14, 10, 18), c.add(0, 4, 0), c.add(-20, 28, 24), c.add(0, 6, 0)};
    }
}
