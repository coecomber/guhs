package nl.juiced.guhs.feature.vadsrijk.zone11;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * z11-contract: the strings every zone-11 slice shares (Het Keizerrijk; the full list with owners: guhs_vw_tools/Z11_IDS.md, rules:
 * Z11_CONTRACT.md). FROZEN: only the integrator changes this file. Other slices' code is never called directly: quest actions
 * ({@code QuestMotor.ACTIES}), melds ({@code NpcApi.meld(p, MELD, "...")}), flags ({@code Questlog.vlag} / {@link Z11Stand}) and places
 * ({@code Z11WereldPlekken.plek(id)}) by these strings.
 * <p>Every id of zone 11 starts with {@code zone11_} (quests, npcs, places, areas, flags, campfires), NEVER {@code z11_}: ZoneBoeken.zoneVan
 * reads "z1".."z9" as one digit and zone 1 already has the side quests z01_..z20_. Registry ids (entities, blocks, items) are
 * {@code vr_zone11_*} (so ZoneBoeken.zoneVan(path after "vr_") = 11). Melds {@code zone11:<x>}, game melds {@code zone11spel:<spel>:<x>}.
 * The only flag without the prefix is {@link #VLAG_KEIZER} ({@code keizer_verslagen}: it already exists as {@code Vahoegje.VLAG_KEIZER}).
 * Ids are VERBATIM from VERHAAL11 / SPELEN11 / BOUWPLAN11 (the slices read those docs); what the docs left open is named here.
 */
public final class Z11Ids {
    public static final int ZONE = 11;
    /** What the first main quest asks for: EITHER of these two (VERHAAL11 4: the smuggler boat of zone 10, or the cat flap). */
    public static final String NA_BOOT = "zone10_gl6_meevaren", NA_LUIK = "zone10_hq08_grenspoort";
    /** The travel map's place id (ZonePoort.plekZone, Reiskaart.PLEKKEN). */
    public static final String REISPLEK = "keizerrijk";
    /** The middle of De Lege Schaal (BOUWPLAN11 1.1): the rings and walls are circles round it. */
    public static final int MIDDEN_X = 6380, MIDDEN_Z = -3640;

    // ---- quests ---------------------------------------------------------------------------------------------------------------------
    /** The main line, in order (VERHAAL11 4). The raid Het Hof van Nooitgenoeg sits between hq16 and hq17 (no quest of its own). */
    public static final List<String> HOOFD = List.of("zone11_hq01_lampje", "zone11_hq02_zuchtdorp", "zone11_hq03_afgifteboek", "zone11_hq04_deelfeest",
            "zone11_hq05_ringvingerpoort", "zone11_hq06_pluismolen", "zone11_hq07_kaasgas", "zone11_hq08_kranen",
            "zone11_hq09_wijsvingerpoort", "zone11_hq10_formulier", "zone11_hq11_krabbel", "zone11_hq12_omroep",
            "zone11_hq13_lange_vingerpoort", "zone11_hq14_hongertrappen", "zone11_hq15_grijpkazerne", "zone11_hq16_duimpoort",
            "zone11_hq17_lege_schaal", "zone11_hq18_thuis");
    /** The 41 side quests (VERHAAL11 6; the three mounts {@code rq_*}, four field bosses, two collector endings, one secret). */
    public static final List<String> ZIJ = List.of(
            // ring I (10)
            "zone11_r1_1_kelders", "zone11_r1_2_muisjes", "zone11_r1_3_zuchten", "zone11_r1_4_kudde", "zone11_rq_ploegos", "zone11_r1_5_oma_plooi",
            "zone11_r1_6_blubs", "zone11_r1_7_steentje", "zone11_r1_8_kraaien", "zone11_r1_9_vogelverschrikker",
            // ring II (10)
            "zone11_r2_1_lekke_buis", "zone11_r2_2_grote_pomp", "zone11_rq_draisine", "zone11_r2_3_pluisspoken", "zone11_r2_4_leidingen",
            "zone11_r2_5_raclette", "zone11_r2_6_pompmuisjes", "zone11_r2_7_slangen", "zone11_r2_8_stempel", "zone11_r2_9_schoorsteen",
            // ring III (11)
            "zone11_r3_1_wachtrij", "zone11_r3_2_posters", "zone11_r3_3_stempelkolos", "zone11_rq_vlieger", "zone11_r3_4_stempelpootje",
            "zone11_r3_5_kleurvlekje", "zone11_r3_6_holhonden", "zone11_r3_7_archief", "zone11_r3_8_omroep", "zone11_r3_9_kleuren",
            "zone11_r3_10_brievenbus",
            // ring IV (6)
            "zone11_r4_1_vingerwacht", "zone11_r4_2_schalen", "zone11_r4_3_blubs", "zone11_r4_4_piepvel", "zone11_r4_5_grijpers",
            "zone11_r4_6_eerste_kom",
            // everywhere and after the finale (4)
            "zone11_na_1_briefjes", "zone11_na_2_welgenoeg", "zone11_na_3_hand", "zone11_na_4_brieven");
    /** All 59 quests. */
    public static final List<String> QUESTS = samen(HOOFD, ZIJ);
    /** The ring (1..4) of a side quest by its id ({@code r<n>_}); 0 = a mount quest or one of the four after-quests. */
    public static int ringVanZij(String quest) {
        return quest.startsWith("zone11_r") && quest.length() > 9 && Character.isDigit(quest.charAt(8)) ? quest.charAt(8) - '0' : 0;
    }

    // ---- people (NPC ids; VERHAAL11 13) --------------------------------------------------------------------------------------------
    /**
     * Every NPC. {@code zone11_vlot} is "Vrouw Vlot" (VERHAAL11 13.1; hq03 goal 3 writes {@code zone11_vrouw_vlot}: the same figure, this
     * id wins). {@code zone11_pompknecht} and {@code zone11_grijper} are the cast rows of two creature kinds (the wezens slice; as figures
     * only in scenes). {@code zone11_keizer} is the Keizer (finale), {@code zone11_katje} the kitten he becomes (on Knuffelkamp).
     */
    public static final List<String> NPCS = List.of(
            // ring I De Bezette Dorpen
            "zone11_kaarsvet", "zone11_ploeter", "zone11_opa_zucht", "zone11_edammer", "zone11_tuitje", "zone11_oma_plooi", "zone11_vlot",
            "zone11_strijk", "zone11_bel", "zone11_voor", "zone11_bertrand2", "zone11_moos", "zone11_pikkie", "zone11_kramer",
            // ring II De Pompgordel
            "zone11_pikhouweel", "zone11_lekje", "zone11_spaak", "zone11_wiekje", "zone11_gruyere", "zone11_raclette", "zone11_comte",
            "zone11_pompknecht",
            // ring III Grauwhoven
            "zone11_kwast", "zone11_stoffer", "zone11_leerdammer", "zone11_stilton", "zone11_halloumi", "zone11_volgende", "zone11_kluif",
            "zone11_knipsel", "zone11_krabbel", "zone11_wisselpost",
            // ring IV, the Burcht and the court
            "zone11_nogsteeds", "zone11_bolle", "zone11_manchego", "zone11_grijper", "zone11_camembert", "zone11_pecorino", "zone11_piepvel",
            "zone11_drukduim", "zone11_ringeling", "zone11_wijsneus", "zone11_brie", "zone11_fluister", "zone11_hendel", "zone11_keizer",
            "zone11_katje",
            // craft teachers (leven; Zone7Haken.werkplaats reads the prefix): cook = Kaarsvet's face, smith = Monteur Spaak's (BOUWPLAN11 3.3)
            "zone11_leermeester_koken", "zone11_leermeester_smeden");

    // ---- lands, walls, gates -------------------------------------------------------------------------------------------------------
    /** The four rings (lands) 1..4 (index + 1), each also an area id; ring 5 = the Burcht and the Schaal ({@link #BURCHT}, {@link #SCHAAL}). */
    public static final List<String> LANDEN = List.of("zone11_land1", "zone11_land2", "zone11_stad", "zone11_trappen");
    public static final String BURCHT = "zone11_burcht", SCHAAL = "zone11_schaal";
    /** The walls 1..4 (places; Muur 4 = the burchtring) and their gates (places + areas + flags, see {@link #poortVlag}). */
    public static final List<String> MUREN = List.of("zone11_muur1", "zone11_muur2", "zone11_muur3", "zone11_muur4");
    public static final List<String> POORTEN = List.of("zone11_poort1", "zone11_poort2", "zone11_poort3", "zone11_poort4");
    /** The Keizersring that opens gate n (VERHAAL11 V1; {@code Keizersringen.heeft(p, ring)}): Ringvinger, Wijsvinger, Lange Vinger, Duim. */
    public static final List<String> RINGEN = List.of("ringvinger", "wijsvinger", "langevinger", "duim");
    /** Radius of wall n (1..4) round {@link #MIDDEN_X}/{@link #MIDDEN_Z} (BOUWPLAN11 1.2); the real wall line is data (Z11WereldPlekken.MUREN). */
    public static final int[] MUUR_STRAAL = {0, 620, 440, 290, 150};
    /** The six villages of ring I (each a town area; BOUWPLAN11 1.3 "zone11_dorpen" = these six). */
    public static final List<String> DORPEN = List.of("zone11_zuchtdorp", "zone11_grauwbroek", "zone11_stilleveen", "zone11_mageroord", "zone11_holle_hoeve",
            "zone11_kruimelkuil");
    /** The four resistance camps, ring 1..4 (index + 1): logging in again goes to the camp of the furthest open land (Terugkeer). */
    public static final List<String> KAMPEN = List.of("zone11_kaarskelder", "zone11_lekke_buis", "zone11_kleurkelder", "zone11_laatste_tree");
    /** The corner of each freed land where the creatures quests still ask for keep spawning (BOUWPLAN11 2.7), ring 1..4. */
    public static final List<String> RESTGRAUW = List.of("zone11_restgrauw_1", "zone11_restgrauw_2", "zone11_restgrauw_3", "zone11_restgrauw_4");

    /** @param n 1..4 */
    public static String ringVrij(int n) {
        return "zone11_ring" + n + "_vrij";
    }

    /** @param n 1..4: the gate of wall n is open for this player (Z11Barrieres). */
    public static String poortVlag(int n) {
        return "zone11_poort" + n;
    }

    /** @param n 1..4: the restgrauw corner of land n is coloured too (after all quests of that ring). */
    public static String restgrauwVrij(int n) {
        return "zone11_restgrauw_" + n + "_vrij";
    }

    // ---- campfires, lookouts, treasures, secrets, letters (BOUWPLAN11 3, VERHAAL11 7, 9, 10) ---------------------------------------
    /** The nine campfires (anchor of the block: {@code zone11_kampvuur_<naam>}). */
    public static final List<String> KAMPVUREN = List.of("zone11_kaarskelder", "zone11_poortvuur", "zone11_zuchtdorp", "zone11_stilleveen",
            "zone11_lekke_buis", "zone11_pomp_oost", "zone11_kleurkelder", "zone11_laatste_tree", "zone11_schaalrand");
    /** The four camps' back portals (WereldPatch.PORTALEN / terugportalen.py: the land slice). */
    public static final List<String> TERUGPORTALEN = List.of("zone11_terugportaal_kaarskelder", "zone11_terugportaal_lekke_buis",
            "zone11_terugportaal_kleurkelder", "zone11_terugportaal_laatste_tree");
    /** The eight lookouts (anchors). */
    public static final List<String> UITKIJK = List.of("zone11_rietkop", "zone11_watertoren", "zone11_schoorsteen", "zone11_omroeptop", "zone11_paleisdak",
            "zone11_trede900", "zone11_duimtoren", "zone11_troonbalkon");
    /** The five treasures (VERHAAL11 9.4), each a per-player chest (npc.SchatKistjes). */
    public static final List<String> SCHATTEN = List.of("zone11_schat_pomp", "zone11_schat_schoorsteen", "zone11_schat_dossier", "zone11_schat_grijphaak",
            "zone11_schat_troonkussen");
    /** The four secrets of the book (VERHAAL11 11; the last is "???: Wie vroeg het eerst?" until hq10). */
    public static final List<String> GEHEIMEN = List.of("zone11_geheim_eerste_kom", "zone11_geheim_spinhol", "zone11_geheim_kam_ademt",
            "zone11_geheim_aanvraag_een");
    /** The five letters "Uit Nooitgenoeg", the last ones (VERHAAL11 10; ids verbatim, like zone 10's). */
    public static final List<String> BRIEVEN = List.of("dubbel", "ketel", "loket", "grijp", "verlanglijstje");

    // ---- Kinderbriefjes (VERHAAL11 7, BESLOTEN V6) ----------------------------------------------------------------------------------
    public static final int BRIEFJES = 28;

    /** The ring (1..4) of briefje n (1..28): seven per ring, in order. */
    public static int ringVanBriefje(int n) {
        return (n - 1) / 7 + 1;
    }

    /** {@code zone11_briefje_<n>}: found (in the Briefjestas); also its anchor id. Visible only after hq11 ({@link Z11Stand#BIT_BRIEFJES}). */
    public static String briefjeVlag(int n) {
        return "zone11_briefje_" + n;
    }

    // ---- flags (Questlog.vlag, per player; the bits of Z11Stand) ----------------------------------------------------------------------
    /** hq01: inside (the Keizerrijk known; travel there). */
    public static final String VLAG_BINNEN = "zone11_binnen";
    /** The first clear of the raid (hq17 opens). */
    public static final String VLAG_RAID = "zone11_raid";
    /** hq17: the Keizer satisfied (the existing Vahoegje.VLAG_KEIZER: set it HERE, never at the raid). The Oog turns pink for this player. */
    public static final String VLAG_KEIZER = "keizer_verslagen";
    /** hq17: the real Schaal is full for this player (decor), the balcony open. */
    public static final String VLAG_SCHAAL_VOL = "zone11_schaal_vol";
    /** hq18 done. */
    public static final String VLAG_KLAAR = "zone11_klaar";
    /** na_2: the sign of the Burcht says BURCHT WELGENOEG for this player. */
    public static final String VLAG_WELGENOEG = "zone11_welgenoeg";
    /** Vahoegje's wing rule (BOUWPLAN11 6.1): the rijden slice recomputes these two on every book change (Z11Stand.zet). */
    public static final String VLAG_VLEUGELS_EILANDEN = "vleugels_eilanden", VLAG_VLEUGELS_VASTELAND = "vleugels_vasteland";

    // ---- melds ----------------------------------------------------------------------------------------------------------------------
    /** Story melds: {@code NpcApi.meld(p, "zone11", "<waarde>")}; game melds: {@code meld(p, "zone11spel", "<spel>:gespeeld")} etc. */
    public static final String MELD = "zone11", MELD_SPEL = "zone11spel";
    /**
     * Every story meld a zone-11 quest may wait for. Main line first (VERHAAL11 15, verbatim), then the side quests' (named here from
     * VERHAAL11 6), then the shared ones: {@code voer_<soort>} (wezens: one non-enemy fed or filled, SPELEN11 1.2/1.4; the new goal "voer"
     * is a meld goal with a count), the field bosses and fights. New ones: a request to the integrator.
     */
    public static final List<String> MELDINGEN = List.of(
            // main line (VERHAAL11 15)
            "kelderlampje", "holle_guh", "poster_moos", "boekwissel", "afgiftedag", "geefronde", "pomp_leeg", "ring1", "ring2", "ring3", "ring4",
            "pluiszak", "leiding_volgen", "leidingpuzzel", "stempel_lenen", "order", "order_geven", "ketels_uit", "ploeg", "op_drie", "stilte",
            "kelderluik", "loket", "koekje_klerk", "aanvraag_een", "besluit", "achtervolging", "tas", "posters", "liedje", "kleur_open", "overloop",
            "offerschaal", "herinnering", "volle_haak", "kazerne_open", "koek", "wie_wil_er_nog", "vahoegje", "vleugels", "rit", "bloeiwegen",
            // ring I side quests
            "muizenkoning", "zuchtje", "zuchten_vrij", "hooi", "juk", "voor", "brief_mientje", "voorlezen", "antwoord", "badkuip", "steentje",
            "liedje_vangen", "vogelverschrikker",
            // ring II side quests
            "hangmat", "soepketel", "lampje_buis", "sokken_pakje", "wiel", "hendel", "draisine_rit", "pluiszak_onderdak", "brood", "kaas", "vork",
            "fondue", "tredmolen", "windmolentje", "rubber", "poster_stuk", "roze_inkt", "goed_zo", "schoorsteen_top",
            // ring III side quests
            "wachtrij_hulp", "posters_wijk", "afgewezen_aanvraag", "goedgekeurd", "vliegersprong", "hartje", "stempelpootje", "kleur_stad",
            "stokje", "dossier", "verzoekje", "uitzending", "hoekje", "brievenbus",
            // ring IV side quests
            "bloembak", "badje", "cape", "groeten", "aangever", "eerste_kom",
            // after the finale
            "briefjes_bezorgd", "plank", "welgenoeg", "vingers_samen", "plaatje",
            // shared: feeding/filling non-enemies (wezens), fights (wezens, raid, finale), the scenes' own
            "voer_holle_guh", "voer_muisje", "voer_blub", "voer_gegrepen_guh", "kudde_vol", "pomp_vol", "kolos_vol", "vingerwacht_vol",
            "raid_klaar", "finale_klaar", "grauw_weg_1", "grauw_weg_2", "grauw_weg_3", "grauw_weg_4");
    /** The four games (SPELEN11 8): {@code zone11spel:<spel>:gespeeld} and {@code :ster} (one star at least: the book's row). */
    public static final List<String> SPELEN = List.of("geefronde", "leidingpuzzel", "stempelspel", "posterplakken");
    public static final List<String> SPELMELDINGEN = List.of("geefronde:gespeeld", "geefronde:ster", "leidingpuzzel:gespeeld", "leidingpuzzel:ster",
            "stempelspel:gespeeld", "stempelspel:ster", "posterplakken:gespeeld", "posterplakken:ster");
    /** Secrets / finds counted with {@code teller:<id>} and how many there are. */
    public static final Map<String, Integer> TELLERS = Map.of("zone11_roze_krijt", 5, "zone11_briefje", BRIEFJES, "zone11_offerschaal", 10);
    /** Collect goals ({@code verzamel}) named in VERHAAL11 4 (hq04, hq11). */
    public static final Map<String, Integer> VERZAMEL = Map.of("zone11_feestgoed", 4, "zone11_rapportblad", 5);
    /** Small areas quest goals ask for (besides the places): the third house with the dent (hq02), the last step before De Duimpoort (hq14). */
    public static final List<String> DOEL_GEBIEDEN = List.of("zone11_huisje_moos", "zone11_laatste_trede");

    // ---- quest actions (QuestMotor.ACTIES: "name" or "name:arg"; the owner slice registers it, everyone else calls it null-safe) ---
    /** {@code zone11_reis[:kaarskelder|lekke_buis|kleurkelder|laatste_tree]} (verhaal). */
    public static final String ACTIE_REIS = "zone11_reis";
    /** {@code zone11_scene:<id>} (verhaal; finale plays its own): a tableau with the text panel of zone 7 and a text fallback. */
    public static final String ACTIE_SCENE = "zone11_scene";
    /** {@code zone11_golf:<1..4>} (verhaal starts it; sets {@link #ringVrij} FIRST, then the scene; kleur draws the wave on the flag flip). */
    public static final String ACTIE_GOLF = "zone11_golf";
    /** {@code zone11_spel:<spel>} (spelen), {@code zone11_rijdier:<id>} (rijden), {@code zone11_huisdier:<id>} (wezens). */
    public static final String ACTIE_SPEL = "zone11_spel", ACTIE_RIJDIER = "zone11_rijdier", ACTIE_HUISDIER = "zone11_huisdier";
    /** {@code zone11_veldbaas:<id>} (wezens: call the field boss now), {@code zone11_raid:open} (raid), {@code zone11_finale:start} (finale). */
    public static final String ACTIE_VELDBAAS = "zone11_veldbaas", ACTIE_RAID = "zone11_raid", ACTIE_FINALE = "zone11_finale";
    /** {@code zone11_geefmand:vul} (wezens: fill the Geefmandje to 5 of each gift), {@code zone11_draisine:<buis>} (rijden). */
    public static final String ACTIE_GEEFMAND = "zone11_geefmand", ACTIE_DRAISINE = "zone11_draisine";
    /** {@code zone11_decor:<id>} (kleur / land1..4, null-safe): play a per-player decor change at once (else it follows Z11Stand). */
    public static final String ACTIE_DECOR = "zone11_decor";
    /** {@code zone11_aftiteling} (finale): the credits after hq18, then {@code na_de_aftiteling}. */
    public static final String ACTIE_AFTITELING = "zone11_aftiteling";
    /**
     * The scenes (VERHAAL11 3.3, 4, 5, 15). Camera: ringpoort1..4, grauw_weg_1..4 (+ the wave), troonzaal11_1..4, vleugels, bloeiwegen;
     * de_eerste_kom = a playable memory with a fallback; aftiteling = the credits (finale).
     */
    public static final List<String> SCENES = List.of("deelfeest", "op_drie", "besluit", "liedje_mo", "de_eerste_kom",
            "ringpoort1", "ringpoort2", "ringpoort3", "ringpoort4", "grauw_weg_1", "grauw_weg_2", "grauw_weg_3", "grauw_weg_4",
            "troonzaal11_1", "troonzaal11_2", "troonzaal11_3", "troonzaal11_4", "piepvel_vrij", "vijf_vingers", "troondeur",
            "hapje", "wie_wil_er_nog", "het_oog", "klein_katje", "vahoegje_groot", "vleugels", "bloeiwegen", "aftiteling", "na_de_aftiteling");

    // ---- raid and finale --------------------------------------------------------------------------------------------------------
    /** The raid Het Hof van Nooitgenoeg (SPELEN11 5; a copy far outside the map: Z11RaidPlekken). Data {@code extra(RAID_DATA)}: clear, clears, fase. */
    public static final String RAID = "zone11_hof", RAID_DATA = "zone11raid", RAID_WACHTRIJ = "zone11";
    public static final List<String> RAID_DELEN = List.of("wachtrij", "loketzaal", "kale_kerker", "troondeur");
    /** Raid bosses ({@code vr_zone11_raid_baas_<id>}): Kamerheer Camembert, Sleutelmeester Mascarpone (mini), Opper-Grijper Pecorino. */
    public static final List<String> RAID_BAZEN = List.of("camembert", "mascarpone", "pecorino");
    /** The solo finale (SPELEN11 6; a copy per player: Z11FinalePlekken). Data {@code extra(FINALE_DATA)}: fase, klaar, plat. */
    public static final String FINALE = "zone11_finale", FINALE_DATA = "zone11finale";
    public static final List<String> FINALE_FASEN = List.of("greep", "oog", "lege_maag", "laatste_pootje");
    /** The end boss ({@code vr_zone11_finale_keizer}; the head is a client model, the back is building / per-viewer decor). */
    public static final String KEIZER = "keizer";

    // ---- creatures, bosses, pets, mounts, gear ---------------------------------------------------------------------------------------
    /** The Uitgeholden, graad 5 (SPELEN11 1.1): entity {@code guhs:vr_zone11_mob_<id>}. */
    public static final List<String> WEZENS = List.of("holschaap", "leegkraai", "pijpslang", "pluisspook", "posterschim", "holhond", "holle_wachter");
    /** The Mika's (SPELEN11 1.3; flee in a puff): {@code guhs:vr_zone11_mob_<id>}. Stempelaar = a kind of Klerk. */
    public static final List<String> MIKAS = List.of("dorpsteller", "pompknecht", "klerk", "stempelaar", "grijper");
    /** Not enemies (SPELEN11 1.2, 1.4; light Vadsrijk figures, never the real Blub / tame mouse): {@code guhs:vr_zone11_figuur_<id>}. */
    public static final List<String> MAGER = List.of("holle_guh", "gegrepen_guh", "magere_blub", "mager_muisje");
    /** Field bosses ({@code guhs:vr_zone11_baas_<id>}; parts as {@code vr_zone11_baas_<id>_<deel>}, e.g. the ram Leegwol). */
    public static final List<String> VELDBAZEN = List.of("kudde", "grote_pomp", "stempelkolos", "vingerwacht");
    /** Pets (SPELEN11 3). */
    public static final List<String> HUISDIEREN = List.of("bloeilammetje", "pompmuisje", "stempelpootje", "kleurvlekje", "roze_maantje");
    /** Mounts A from the quest, B earned (SPELEN11 4), and Vahoegje's earned form (the existing RijdierSoort.VAHOEGJE is the A form). */
    public static final List<String> RIJDIEREN = List.of("ploegos", "pompdraisine", "formulierenvlieger"),
            RIJDIEREN_B = List.of("bloesemos", "bloeidraisine", "kindertekeningvlieger");
    public static final String VAHOEGJE_B = "avondroze_vahoegje";
    /** Gear sets lv 92-100 (SPELEN11 7): items {@code vr_zone11_<set>_<stuk>} (raid: {@code vr_zone11_raid_welgenoeg_<stuk>}). */
    public static final List<String> SETS = List.of("verzetsset", "bevrijdersset", "veldbazenset", "welgenoeg");
    /** The Geefmandje (wezens owns the item; quests, raid and finale only use it by id) and its three gifts. */
    public static final String GEEFMANDJE = "vr_zone11_geefmandje";
    public static final List<String> GAVEN = List.of("koekje", "sok", "bloem");
    /** The pluiskoek of Kok Knapperkorst (verhaal: a silent quest thing in every bag, also retroactively; the finale's last gift). */
    public static final String PLUISKOEK = "vr_zone11_pluiskoek";

    // ---- titles (book page, quests) --------------------------------------------------------------------------------------------------
    public static final String BOEK = "zone11", BOEK_TITEL = "vr_bevrijder_van_het_keizerrijk";
    public static final List<String> TITELS = List.of("vr_kruimeldief", "vr_liedjesvanger", "vr_gelukbrenger", "vr_smeltend", "vr_volgende", "vr_hondenvriend",
            "vr_archivaris", "vr_omroeper", "vr_hoekjesverver", "vr_schalenvuller", "vr_pinkvriend", "vr_omgekeerd", "vr_kruimelgever", "vr_welgenoeg",
            "vr_hand_in_hand", "vr_postbode_van_het_keizerrijk", "vr_postgeheim_van_het_keizerrijk", "vr_wie_wil_er_nog", "vr_deurenopener", BOEK_TITEL);

    /**
     * Places of zone 11 that lie on zone 10's side of the line (VastelandVorm.inKeizer leaves them out: De Uitmond, Kaarsvet's cellar, the
     * square outside De Grenspoort): reached before zone 11 opens, by the boat or the cat flap. Everything else of zone 11 is in its box.
     */
    public static final List<String> RAND = List.of("zone11_uitmond", "zone11_kaarskelder", "zone11_kampvuur_kaarskelder", "zone11_terugportaal_kaarskelder",
            "zone11_grenspoort_buiten", "zone11_poortvuur", "zone11_kampvuur_poortvuur", "zone11_rietkop");

    private Z11Ids() {
    }

    private static List<String> samen(List<String> a, List<String> b) {
        List<String> l = new ArrayList<>(a);
        l.addAll(b);
        return List.copyOf(l);
    }

    /** Every {@code zone11_} string of this class (the contract test runs them all through ZoneBoeken.zoneVan). */
    public static List<String> alleIds() {
        List<String> l = new ArrayList<>(QUESTS);
        l.addAll(NPCS);
        l.addAll(LANDEN);
        l.addAll(MUREN);
        l.addAll(POORTEN);
        l.addAll(DORPEN);
        l.addAll(KAMPEN);
        l.addAll(RESTGRAUW);
        l.addAll(KAMPVUREN);
        l.addAll(TERUGPORTALEN);
        l.addAll(UITKIJK);
        l.addAll(SCHATTEN);
        l.addAll(GEHEIMEN);
        l.addAll(TELLERS.keySet());
        l.addAll(VERZAMEL.keySet());
        l.addAll(DOEL_GEBIEDEN);
        l.addAll(RAND);
        l.addAll(List.of(BURCHT, SCHAAL, VLAG_BINNEN, VLAG_RAID, VLAG_SCHAAL_VOL, VLAG_KLAAR, VLAG_WELGENOEG, RAID, FINALE, ACTIE_REIS, ACTIE_SCENE,
                ACTIE_GOLF, ACTIE_SPEL, ACTIE_RIJDIER, ACTIE_HUISDIER, ACTIE_VELDBAAS, ACTIE_RAID, ACTIE_FINALE, ACTIE_GEEFMAND, ACTIE_DRAISINE,
                ACTIE_DECOR, ACTIE_AFTITELING));
        for (int n = 1; n <= 4; n++) {
            l.add(ringVrij(n));
            l.add(poortVlag(n));
            l.add(restgrauwVrij(n));
        }
        for (int n = 1; n <= BRIEFJES; n++) {
            l.add(briefjeVlag(n));
        }
        return l;
    }
}
