package nl.juiced.guhs.feature.vadsrijk.zone8;

import java.util.List;

/**
 * z8-contract: the strings every zone-8 slice shares (the full list with owners: guhs_vw_tools/Z8_IDS.md, rules: Z8_CONTRACT.md).
 * FROZEN: only the integrator changes this file. Other slices' code is never called directly: quest actions
 * ({@code QuestMotor.ACTIES}), melds ({@code NpcApi.meld(p, MELD, "...")}) and flags ({@code Questlog.vlag}) by these strings.
 */
public final class Z8Ids {
    public static final int ZONE = 8;
    /** The first main quest and what it asks for (Hoogvads done: the only lock of the continent). */
    public static final String HQ01 = "z8_hq01_inschrijving", NA = "z5_hq10_stormrand";
    public static final String HQ02A = "z8_hq02a_hert", HQ02B = "z8_hq02b_zwaan", HQ02C = "z8_hq02c_beer", HQ03 = "z8_hq03_toernooi", HQ04 = "z8_hq04_finale",
            HQ05 = "z8_hq05_ronde_tafel";
    /** Main line in order (a, b, c in any order; the horse quest and the two craft quests are side quests). */
    public static final List<String> HOOFD = List.of(HQ01, HQ02A, HQ02B, HQ02C, HQ03, HQ04, HQ05);

    // ---- flags (Questlog.vlag, per player) ----------------------------------------------------------------------------------------
    /** Knighted by Hert / Zwaan / Beer (hq02a/b/c): greeting + banner spot. */
    public static final String VLAG_HERT = "z8_hert", VLAG_ZWAAN = "z8_zwaan", VLAG_BEER = "z8_beer";
    /** Been in De Driesprong once (opens travel there). */
    public static final String VLAG_DRIESPRONG = "z8_driesprong";
    /** After hq04: the helmet is off. NO text before this may name the Das's secret (Z8_CONTRACT "spoiler"). */
    public static final String VLAG_ONTHULD = "z8_onthuld";
    /** After hq05: the zone's story is done, the raid is open. */
    public static final String VLAG_KLAAR = "zone8_klaar";
    /** After the first raid clear: Brie and friends stand on their after-spots. */
    public static final String VLAG_BRIE_OM = "z8_brie_om";
    /** Found the Vergeten Vijfde Burcht (was inside) / brought the moles up (mol3). */
    public static final String VLAG_MOL = "z8_mol", VLAG_MOL_BOVEN = "z8_mol_boven";
    /** Gave Nummer Elf soup (z8_s08_elf): he helps in the raid. */
    public static final String VLAG_ELF = "z8_elf";

    // ---- melds ----------------------------------------------------------------------------------------------------------------------
    /** Story melds: {@code NpcApi.meld(p, "z8", "<waarde>")}; game melds: {@code meld(p, "z8spel", "<spel>:gespeeld")} etc. */
    public static final String MELD = "z8", MELD_SPEL = "z8spel";
    public static final List<String> MELDINGEN = List.of("vadskeuring", "vier_tenten", "stille_boom", "rijm", "kettingbrug", "omhelzing", "paard_gerust",
            "knabbeltest", "burcht_schuift", "finale", "kerker_klaar", "tafel", "zwaard_trek", "brood_proef", "thee_schenk", "zwaard_los", "voer_knecht", "reus",
            "draak", "modder", "mol_bel", "mol_stamp", "mol_boven", "katrol", "zwaan_groet", "puzzel_hert", "puzzel_zwaan", "puzzel_beer", "puzzel_das",
            "raid_klaar");
    public static final List<String> SPELMELDINGEN = List.of("steek:gespeeld", "steek:ster1", "steek:ster3", "taart:gespeeld", "taart:ster1", "taart:ster3",
            "boog:gespeeld", "boog:ster1", "boog:ster3", "valk:gespeeld", "valk:ster1", "valk:ster3", "zeepkist:gespeeld", "zeepkist:ster1", "zeepkist:ster3",
            "pension:gast", "wapen:gemaakt", "wapen:vaandel", "vierkamp:klaar");

    // ---- quest actions (QuestMotor.ACTIES: "name" or "name:arg"; the owner slice registers it, everyone else calls it null-safe) ---
    /** {@code z8_reis[:<plek>]} (verhaal): travel to De Driesprong / the Karavaanhof. */
    public static final String ACTIE_REIS = "z8_reis";
    /** {@code z8_scene:<id>} (beweging): plays a scene/film, text fallback always, its meld exactly once at the end. */
    public static final String ACTIE_SCENE = "z8_scene";
    /** {@code z8_kerker:open|dicht} (kerker), {@code z8_raid:open} (raid), {@code z8_rijdier:<id>} (rijden), {@code z8_spel:<spel>} (spelen/rijden). */
    public static final String ACTIE_KERKER = "z8_kerker", ACTIE_RAID = "z8_raid", ACTIE_RIJDIER = "z8_rijdier", ACTIE_SPEL = "z8_spel";
    /** {@code z8_wapen:teken} (wapen): opens the drawing screen; {@code z8_baan:<id>} (beweging): gets on a zip line / slide / swan. */
    public static final String ACTIE_WAPEN = "z8_wapen", ACTIE_BAAN = "z8_baan";
    public static final List<String> SCENES = List.of("poort", "vier_tenten", "burcht_schuift", "finale", "tafel", "broodmes", "mol_boven", "medaille", "brief",
            "knabbel", "troonzaal8");
    public static final List<String> SPELEN = List.of("steek", "taart", "boog", "valk", "zeepkist", "pension", "vierkamp");

    private Z8Ids() {
    }
}
