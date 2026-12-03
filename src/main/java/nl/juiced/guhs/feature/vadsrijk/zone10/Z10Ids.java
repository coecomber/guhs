package nl.juiced.guhs.feature.vadsrijk.zone10;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * z10-contract: the strings every zone-10 slice shares (De Holle Berg; the full list with owners: guhs_vw_tools/Z10_IDS.md, rules:
 * Z10_CONTRACT.md). FROZEN: only the integrator changes this file. Other slices' code is never called directly: quest actions
 * ({@code QuestMotor.ACTIES}), melds ({@code NpcApi.meld(p, MELD, "...")}) and flags ({@code Questlog.vlag}) by these strings.
 * <p>Every id of zone 10 starts with {@code zone10_} (quests, npcs, places, areas, flags, campfires), NEVER {@code z10_}: ZoneBoeken.zoneVan
 * reads "z1".."z9" as one digit and zone 1 already has the side quests z01_..z20_. Registry ids (entities, blocks, items) are
 * {@code vr_zone10_*} (so ZoneBoeken.zoneVan(path after "vr_") = 10): {@code vr_zone10_mob_<wezen>}, {@code vr_zone10_baas_<baas>},
 * {@code vr_zone10_kerker_*}, {@code vr_zone10_raid_*}. Melds {@code zone10:<x>}, game melds {@code zone10spel:<spel>:<x>}.
 */
public final class Z10Ids {
    public static final int ZONE = 10;
    /** What the first main quest asks for (Hoogvads done: the only lock of the continent). */
    public static final String NA = "z5_hq10_stormrand";
    /** The travel map's place id (ZonePoort.plekZone, Reiskaart.PLEKKEN). */
    public static final String REISPLEK = "holle_berg";

    // ---- quests ---------------------------------------------------------------------------------------------------------------------
    /** The main line, in order (VERHAAL10 4). The raid De Grote Pers sits between hq07 and hq08 (no quest). */
    public static final List<String> HOOFD = List.of("zone10_hq01_onderdak", "zone10_hq02_glimgrot", "zone10_hq03_nepkristal", "zone10_hq04_schacht13",
            "zone10_hq05_wiewil", "zone10_hq06_bergeshart", "zone10_hq07_pers", "zone10_hq08_grenspoort");
    /** The 35 side quests (VERHAAL10 6; the three mounts {@code rq_*} are {@code rijdier}). */
    public static final List<String> ZIJ = List.of(
            "zone10_on1_bed", "zone10_on2_soep", "zone10_on3_flapoor", "zone10_on4_sokken", "zone10_on5_wachtwoord", "zone10_on6_mientje",
            "zone10_gl1_glimvis", "zone10_gl2_zwammen", "zone10_gl3_scharrel", "zone10_gl4_waterval", "zone10_gl5_vleermuizen", "zone10_gl6_meevaren",
            "zone10_di1_lorrie", "zone10_rq_mijnlorre", "zone10_di2_bel", "zone10_di3_mozzarel", "zone10_di4_kanarie", "zone10_di5_boorworm",
            "zone10_di6_spaarschacht",
            "zone10_vr1_scherven", "zone10_vr2_poorten", "zone10_vr3_aflossing", "zone10_vr4_vaandels", "zone10_vr5_echolied",
            "zone10_kk1_stemmen", "zone10_kk2_kristalreus", "zone10_kk3_boorgaten", "zone10_rq_glimrups",
            "zone10_gp1_salamander", "zone10_gp2_koekjespers",
            "zone10_gs1_kattenluik", "zone10_rq_rotsbok", "zone10_ga1_platte_top", "zone10_ga2_brieven", "zone10_ga3_gelukswand");
    /** All 43 quests. */
    public static final List<String> QUESTS = samen(HOOFD, ZIJ);

    // ---- people (NPC ids; VERHAAL10 13) --------------------------------------------------------------------------------------------
    public static final List<String> NPCS = List.of(
            // hal 1 Onderdak
            "zone10_knus", "zone10_dichtbij", "zone10_kolenpan", "zone10_wolsok", "zone10_moos", "zone10_dunnetje", "zone10_pikkie", "zone10_wisselpost",
            "zone10_bertrand", "zone10_kwartiermeester", "zone10_bank", "zone10_kramer",
            // hal 2 De Glimgrot (Kaarsvet lives at De Uitmond)
            "zone10_duister", "zone10_ploeter", "zone10_glimoog", "zone10_dauwtje", "zone10_scharrel", "zone10_kaarsvet", "zone10_vlerk",
            // hal 3 Dieptal (Kiezelbaard: De Diepe Mijn, after its first clear in the ploughhouse)
            "zone10_pikhouweel", "zone10_bikkel", "zone10_hamerteen", "zone10_mozzarel", "zone10_emmentaler", "zone10_kiezelbaard", "zone10_remmeloos",
            "zone10_piekeltje", "zone10_koor",
            // hal 4 Het Vergeten Rijk
            "zone10_nogsteeds", "zone10_stoffer", "zone10_galmvijf", "zone10_poortbeeld_1", "zone10_poortbeeld_2", "zone10_poortbeeld_3",
            // hal 5 De Kristalkathedraal (the Kristalreus as an NPC only after kk2)
            "zone10_zoemtoon", "zone10_parmezaan", "zone10_ricotta", "zone10_feta", "zone10_kristalreus",
            // hal 6 De Grote Pers
            "zone10_drukduim", "zone10_knarsbeen", "zone10_kwark", "zone10_persknecht", "zone10_fluister", "zone10_hendel",
            // hal 7 De Grenspoort and outside
            "zone10_klepje", "zone10_steil",
            // craft teachers (leven; Zone7Haken.werkplaats reads the prefix): smith and cook, the same faces as Hamerteen and Kolenpan
            "zone10_leermeester_smeden", "zone10_leermeester_koken");

    // ---- halls and places ------------------------------------------------------------------------------------------------------------
    /** The seven halls in route order 1..7 (index + 1 = hall number; the area id of each is the same string). */
    public static final List<String> HALLEN = List.of("zone10_onderdak", "zone10_glimgrot", "zone10_dieptal", "zone10_vergeten_rijk", "zone10_kathedraal",
            "zone10_pers_buiten", "zone10_grenspoort");
    /** Grauw per hall before it is coloured back (BOUWPLAN10 4.1; index = hall number, 0 = the gate mouth outside). Degree 5 only in zone 11. */
    public static final int[] GRAUW = {0, 0, 1, 2, 2, 2, 3, 4};
    /** The eight campfires (BOUWPLAN10 3.1; {@code zone10_koningsvuur} only after hq05, {@code zone10_grenspoort} grauw until hq08). */
    public static final List<String> KAMPVUREN = List.of("zone10_voet", "zone10_onderdak", "zone10_steiger", "zone10_dieptal", "zone10_koningsvuur",
            "zone10_kathedraal", "zone10_laatste_vuur", "zone10_grenspoort");
    /** An extra travel spot (gs1), not a campfire. */
    public static final String REIS_KATTENLUIK = "zone10_kattenluik";
    /** The seven lookouts (BOUWPLAN10 3.2). */
    public static final List<String> UITKIJK = List.of("zone10_kraaiennest", "zone10_druppelrand", "zone10_bovenste_trede", "zone10_schaal", "zone10_hartbalkon",
            "zone10_poorttoren", "zone10_platte_top");
    /** The four treasures (VERHAAL10 9.4), each a per-player chest (npc.SchatKistjes). */
    public static final List<String> SCHATTEN = List.of("zone10_schat_waterval", "zone10_schat_voorraadkamer", "zone10_schat_vingerhoed", "zone10_schat_platte_top");
    /** The four secrets of the book (VERHAAL10 11). */
    public static final List<String> GEHEIMEN = List.of("zone10_geheim_platte_top", "zone10_geheim_duimtuintje", "zone10_geheim_kaartje", "zone10_geheim_zevende_sokkel");
    /** The five letters "Uit Nooitgenoeg" (VERHAAL10 10). */
    public static final List<String> BRIEVEN = List.of("meetlat", "vingerhoed", "kladje", "krabbel", "brie_liegt");

    // ---- Gelukssteentjes (VERHAAL10 7) -----------------------------------------------------------------------------------------------
    public static final int STEENTJES = 21;
    /** The hall (1..7) of steentje n (1..21): three per hall, in order. */
    public static int halVanSteentje(int n) {
        return (n - 1) / 3 + 1;
    }

    /** {@code zone10_steentje_<n>}: found (picked up); also its anchor id in Z10WereldPlekken. */
    public static String steentjeVlag(int n) {
        return "zone10_steentje_" + n;
    }

    /** {@code zone10_wand_<n>}: laid back in its niche of De Gelukswand. */
    public static String wandVlag(int n) {
        return "zone10_wand_" + n;
    }

    // ---- flags (Questlog.vlag, per player; the bits of Z10Stand) ----------------------------------------------------------------------
    /** Been in Onderdak once, on foot (opens travel there). */
    public static final String VLAG_ONDERDAK = "zone10_onderdak_bezocht";
    /** hq02: the smuggler's hatch open, the boat to De Uitmond (zone 11's outer ring) and back. */
    public static final String VLAG_SMOKKELROUTE = "zone10_smokkelroute";
    /** hq04 goal 2: the rubble in front of Schacht 13 gone (a crack you can crawl through). */
    public static final String VLAG_PUIN = "zone10_puin_weg";
    /** hq04 goal 4: the little door in the heel opened. */
    public static final String VLAG_HIEL = "zone10_hiel_open";
    /** hq04: Het Vergeten Rijk on the map and in the guide. */
    public static final String VLAG_RIJK = "zone10_rijk_gevonden";
    /** hq05: the Koningsvuur burns (a campfire to travel back from). */
    public static final String VLAG_KONINGSVUUR = "zone10_koningsvuur";
    /** after hq05: Bikkel hummed, the carved face of Schacht Nul opened its eyes (De Diepe Mijn open for this player). */
    public static final String VLAG_SCHACHT_NUL = "zone10_schacht_nul";
    /** first clear of De Diepe Mijn (Kiezelbaard in the ploughhouse, the lift cage, the extra verse). */
    public static final String VLAG_KERKER_KLAAR = "zone10_kerker_klaar";
    /** hq06: the Bergeshart pink again, the drills still, hall 5 coloured back. */
    public static final String VLAG_HART = "zone10_hart";
    /** raid first clear: Drukduim on his N spot, the Pers still, smoke from the tops, hall 6 coloured back. */
    public static final String VLAG_DUIM_OM = "zone10_duim_om";
    /** hq08 meld ringsloten with the Duim ring: the cat flap of De Grenspoort open (Z10Barrieres). */
    public static final String VLAG_LUIK = "zone10_luik_open";
    /** all four rings in the locks: the great doors open (scene poort_open). */
    public static final String VLAG_POORT = "zone10_poort_open";
    /** hq08 done (hall 7 coloured back, the campfire warm). */
    public static final String VLAG_KLAAR = "zone10_klaar";

    // ---- melds ----------------------------------------------------------------------------------------------------------------------
    /** Story melds: {@code NpcApi.meld(p, "zone10", "<waarde>")}; game melds: {@code meld(p, "zone10spel", "<spel>:gespeeld")} etc. */
    public static final String MELD = "zone10", MELD_SPEL = "zone10spel";
    /** Every story meld a zone-10 quest may wait for (main line first; VERHAAL10 15). New ones: a request to the integrator. */
    public static final List<String> MELDINGEN = List.of(
            // main line
            "wachtwoord", "dekens", "lichtspoor", "wissel", "staking", "puin", "hiel", "sokkel", "wachtersoep", "krijtje", "lege_sokkel", "boor", "nagel",
            "hartslag", "sluip", "meter", "dictaat", "buizenpost", "ringsloten", "afscheid",
            // side quests
            "roer", "raadsel", "sokken", "spoor", "flapoor", "pakje", "loslaten", "sporenpotje", "kiezels", "holte", "vleermuissok", "meevaren", "kaarsvet",
            "terugvaren", "smeer", "lorrielijn", "lunch", "koor", "inspectie", "kisten", "tablet", "poort", "rooster", "aflossing", "vaandel", "boorgat",
            "zing", "salamander", "deeg", "koekjes", "luik", "bordje", "mand", "bok", "nesten", "brief", "gelukswand", "steentje", "kerf",
            // dungeon, raid, fight
            "kerker_open", "kerker_klaar", "raid_klaar", "hart_klaar", "zevende_sokkel");
    /** The four games (SPELEN10 8): {@code zone10spel:<spel>:gespeeld} and {@code :ster} (one star at least: the book's row). */
    public static final List<String> SPELEN = List.of("lorrierace", "echospel", "kristalstemmen", "koekjespers");
    public static final List<String> SPELMELDINGEN = List.of("lorrierace:gespeeld", "lorrierace:ster", "echospel:gespeeld", "echospel:ster",
            "kristalstemmen:gespeeld", "kristalstemmen:ster", "koekjespers:gespeeld", "koekjespers:ster");
    /** Secrets counted with {@code teller:<id>} and how many there are. */
    public static final Map<String, Integer> TELLERS = Map.of("zone10_opateken", 3, "zone10_tablet", 7, "zone10_steentje", STEENTJES, "zone10_nest", 3,
            "zone10_spoor", 4, "zone10_boorgat", 8);

    // ---- quest actions (QuestMotor.ACTIES: "name" or "name:arg"; the owner slice registers it, everyone else calls it null-safe) ---
    /** {@code zone10_reis[:onderdak|uitmond|kattenluik]} (verhaal). */
    public static final String ACTIE_REIS = "zone10_reis";
    /** {@code zone10_scene:<id>} (verhaal): a tableau with the text panel of zone 7 and a text fallback; its meld exactly once at the end. */
    public static final String ACTIE_SCENE = "zone10_scene";
    /** {@code zone10_boot:<rooster|uitmond>} (verhaal): the smuggler boat (a ride, Banen + BaanZitje). */
    public static final String ACTIE_BOOT = "zone10_boot";
    /** {@code zone10_spel:<spel>} (spelen), {@code zone10_rijdier:<id>} (rijden), {@code zone10_huisdier:<id>} (wezens). */
    public static final String ACTIE_SPEL = "zone10_spel", ACTIE_RIJDIER = "zone10_rijdier", ACTIE_HUISDIER = "zone10_huisdier";
    /** {@code zone10_kerker:open} (kerker), {@code zone10_raid:open} (raid), {@code zone10_hart:start} (bazen: the Bergeshart fight). */
    public static final String ACTIE_KERKER = "zone10_kerker", ACTIE_RAID = "zone10_raid", ACTIE_HART = "zone10_hart";
    /** {@code zone10_decor:<id>} (hallen/decor, null-safe): play a per-player decor change at once (else it follows Z10Stand by itself). */
    public static final String ACTIE_DECOR = "zone10_decor";
    /** The scenes (VERHAAL10 15). Camera: hartslag, poort_open, troonzaal10. keukenkatje = a playable memory with a fallback. */
    public static final List<String> SCENES = List.of("poortmond", "staking", "koningslaan", "keukenkatje", "hartslag", "meterzaal", "poort_open", "afscheid",
            "ring", "brief_zit", "eerste_ding", "troonzaal10");

    // ---- dungeon and raid --------------------------------------------------------------------------------------------------------
    /** The dungeon De Diepe Mijn (SPELEN10 4; 1-5 players, under Dieptal in the real world: Z10KerkerPlekken). */
    public static final String KERKER = "zone10_diepe_mijn";
    public static final List<String> KERKER_BAZEN = List.of("knipperlicht", "stutreus", "diepste_gat");
    /** The raid De Grote Pers (SPELEN10 5; a copy far outside the map: Z10RaidPlekken). Player data {@code extra(RAID_DATA)}: clear, clears, fase. */
    public static final String RAID = "zone10_grote_pers", RAID_DATA = "zone10raid", RAID_WACHTRIJ = "zone10";
    public static final List<String> RAID_DELEN = List.of("gracht", "persvloer", "buizenpost", "drukduim");
    public static final List<String> RAID_BAZEN = List.of("knarsbeen", "kwark", "drukduim");
    /** The Keizersring of this zone ({@code Keizersringen.geef(p, RING)}). */
    public static final String RING = "duim";

    // ---- creatures, bosses, pets, mounts ---------------------------------------------------------------------------------------------
    /** The creatures (SPELEN10 1): entity {@code guhs:vr_zone10_mob_<id>}; the Persknecht has three more kinds on one model. */
    public static final List<String> WEZENS = List.of("grotvleermuis", "kristalkruiper", "stofmot", "boorkever", "echootje", "rotsrol", "lavasalamander",
            "persknecht", "persknecht_stoker", "persknecht_stempelaar", "boorknecht", "lichtmotje", "grauwe_druppel", "grauw_gruisje", "oude_bok");
    /** Field bosses ({@code guhs:vr_zone10_baas_<id>}) and the victim fight of hq06 (the same prefix). */
    public static final List<String> VELDBAZEN = List.of("boorworm", "kristalreus"), SLACHTOFFER = List.of("bergeshart");
    /** Pets (SPELEN10 6; "glimwormpje" became "lichtpitje": the name collides with two existing creatures). */
    public static final List<String> HUISDIEREN = List.of("mijnkanarie", "lichtpitje", "kristalslakje", "grotvleermuisje", "salamandertje");
    /** Mounts, A from the quest; B earned (ZONE10_11 round 10: stoomlorre, kristalbok, lila kristalrups). */
    public static final List<String> RIJDIEREN = List.of("mijnlorre", "rotsbok", "glimrups"), RIJDIEREN_B = List.of("stoomlorre", "kristalbok", "lila_glimrups");

    // ---- titles (book page, quests) --------------------------------------------------------------------------------------------------
    public static final String BOEK = "zone10", BOEK_TITEL = "vr_kenner_van_de_holle_berg";
    public static final List<String> TITELS = List.of("vr_sokkenbrigade", "vr_kaasvriend", "vr_afgelost", "vr_oudheidkundige", "vr_gatenvuller", "vr_zacht_gedrukt",
            "vr_bovenop", "vr_postgeheim_van_de_berg", "vr_stromer", "vr_geluksvinder", "vr_door_de_laatste_deur", "vr_duimbreed", BOEK_TITEL);

    private Z10Ids() {
    }

    private static List<String> samen(List<String> a, List<String> b) {
        List<String> l = new ArrayList<>(a);
        l.addAll(b);
        return List.copyOf(l);
    }

    /** Every {@code zone10_} string of this class (the contract test runs them all through ZoneBoeken.zoneVan). */
    public static List<String> alleIds() {
        List<String> l = new ArrayList<>(QUESTS);
        l.addAll(NPCS);
        l.addAll(HALLEN);
        l.addAll(KAMPVUREN);
        l.addAll(UITKIJK);
        l.addAll(SCHATTEN);
        l.addAll(GEHEIMEN);
        l.addAll(TELLERS.keySet());
        l.addAll(List.of(REIS_KATTENLUIK, VLAG_ONDERDAK, VLAG_SMOKKELROUTE, VLAG_PUIN, VLAG_HIEL, VLAG_RIJK, VLAG_KONINGSVUUR, VLAG_SCHACHT_NUL, VLAG_KERKER_KLAAR,
                VLAG_HART, VLAG_DUIM_OM, VLAG_LUIK, VLAG_POORT, VLAG_KLAAR, KERKER, RAID, ACTIE_REIS, ACTIE_SCENE, ACTIE_BOOT, ACTIE_SPEL, ACTIE_RIJDIER,
                ACTIE_HUISDIER, ACTIE_KERKER, ACTIE_RAID, ACTIE_HART, ACTIE_DECOR));
        for (int n = 1; n <= STEENTJES; n++) {
            l.add(steentjeVlag(n));
            l.add(wandVlag(n));
        }
        return l;
    }
}
