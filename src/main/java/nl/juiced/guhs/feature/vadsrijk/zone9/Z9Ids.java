package nl.juiced.guhs.feature.vadsrijk.zone9;

import java.util.List;
import java.util.Map;

/**
 * z9-contract: the strings every zone-9 slice shares (the full list with owners: guhs_vw_tools/Z9_IDS.md, rules: Z9_CONTRACT.md).
 * FROZEN: only the integrator changes this file. Other slices' code is never called directly: quest actions
 * ({@code QuestMotor.ACTIES}), melds ({@code NpcApi.meld(p, MELD, "...")}) and flags ({@code Questlog.vlag}) by these strings.
 * Zone 9 has no main line, no raid, no dungeon and no craft core of its own.
 */
public final class Z9Ids {
    public static final int ZONE = 9;
    /** What every first quest of a tale asks for (Hoogvads done: the only lock of the continent). */
    public static final String NA = "z5_hq10_stormrand";

    /** The thirteen tales, in book order: index = bit in {@link Z9Stand}; number = index + 1 (anchors {@code z9_<nn>_...}). */
    public static final List<String> SPROOKJES = List.of("toren", "doorn", "bigguhs", "guhbin", "balzaal", "oma", "blubs", "kikker", "lelijk", "guheizer",
            "alice", "laars", "repel");
    public static final int AANTAL = 13, STROOKJES = 32;
    /** The last quest of each tale: finishing it gives its closing line. */
    public static final Map<String, String> LAATSTE = Map.ofEntries(Map.entry("toren", "z9_vl3_vlecht"), Map.entry("doorn", "z9_do2_ontbijt"),
            Map.entry("bigguhs", "z9_bi3_vierde"), Map.entry("guhbin", "z9_gu2_geven"), Map.entry("balzaal", "z9_gc2_twaalf"), Map.entry("oma", "z9_ro2_lepel"),
            Map.entry("blubs", "z9_sn3_spiegel"), Map.entry("kikker", "z9_ki2_kus"), Map.entry("lelijk", "z9_le2_spiegelwater"),
            Map.entry("guheizer", "z9_gh2_optocht"), Map.entry("alice", "z9_sc2_overkant"), Map.entry("laars", "z9_la2_markies"),
            Map.entry("repel", "z9_re2_raad"));
    /** All 32 quests (side quests; the two mounts are {@code rijdier}). */
    public static final List<String> QUESTS = List.of("z9_vl1_gered", "z9_vl2_klit", "z9_vl3_vlecht", "z9_do1_zzz", "z9_do2_ontbijt", "z9_bi1_huizen", "z9_bi2_wolf",
            "z9_bi3_vierde", "z9_gu1_bende", "z9_gu2_geven", "z9_gc1_past", "z9_gc2_twaalf", "z9_rq_koets", "z9_ro1_kruimels", "z9_ro2_lepel", "z9_sn1_handdoek",
            "z9_sn2_taart", "z9_sn3_spiegel", "z9_ki1_bal", "z9_ki2_kus", "z9_le1_koor", "z9_le2_spiegelwater", "z9_gh1_niets", "z9_gh2_optocht", "z9_al1_hol",
            "z9_sc1_pion", "z9_sc2_overkant", "z9_la1_linksom", "z9_la2_markies", "z9_re1_draad", "z9_re2_raad", "z9_rq_voorlees");

    // ---- flags (Questlog.vlag, per player) ----------------------------------------------------------------------------------------
    /** {@code z9_slot_<key>}: the closing line of that tale is back (set through {@link Z9Stand#zetSlot}). */
    public static final String VLAG_SLOT = "z9_slot_";
    /** {@code z9_strook_<1..32>}: that strip was found (set through {@link Z9Stand#zetStrook}). */
    public static final String VLAG_STROOK = "z9_strook_";
    /** The dog-ear is open (after the scene {@code ezelsoor}; set through {@link Z9Stand#zetEzelsoor}). */
    public static final String VLAG_EZELSOOR = "z9_ezelsoor";
    /** Found Doornguhsje's castle: only then is it named anywhere (book, guide). */
    public static final String VLAG_DOORN = "z9_doorn_gevonden";
    /** Been in De Boekenlegger once (opens travel there). */
    public static final String VLAG_BOEKENLEGGER = "z9_boekenlegger";

    // ---- melds ----------------------------------------------------------------------------------------------------------------------
    /** Story melds: {@code NpcApi.meld(p, "z9", "<waarde>")}; game melds: {@code meld(p, "z9spel", "<spel>:gespeeld")} etc. */
    public static final String MELD = "z9", MELD_SPEL = "z9spel";
    public static final List<String> MELDINGEN = List.of("vlecht", "roetsj", "heg", "wekker", "kus", "pannenkoek", "wolf", "wolf_soep", "huis_wolf", "appelschot",
            "mandje", "muiltje", "wijzer", "soep", "handdoek", "appeltaart", "complimenten", "ballen", "kikkerkus", "koor", "oversteken", "pakje", "sleep",
            "klein", "opschuiven", "linksom", "muur", "spin", "nietluisteren", "raad", "voorlezen");
    /** The thirteen things you can always do (BOUWPLAN9 7), keyed by tale: {@code z9spel:<key>:gespeeld}; and the chess puzzle. */
    public static final List<String> SPELEN = List.of("glijbaan", "dutje", "niesbaan", "appelschieten", "bal", "soep", "bedjes", "vangdebal", "koor", "passpiegel",
            "schaak", "linksom", "raad");
    public static final List<String> SPELMELDINGEN = List.of("glijbaan:gespeeld", "dutje:gespeeld", "niesbaan:gespeeld", "appelschieten:gespeeld", "bal:gespeeld",
            "soep:gespeeld", "bedjes:gespeeld", "vangdebal:gespeeld", "koor:gespeeld", "passpiegel:gespeeld", "schaak:gespeeld", "linksom:gespeeld", "raad:gespeeld",
            "schaak:opgelost");
    /** Secrets counted with {@code teller:<id>} and how many there are. */
    public static final Map<String, Integer> TELLERS = Map.of("z9_klit", 3, "z9_pannenkoek", 3, "z9_bouwkoek", 4, "z9_pompoen", 4, "z9_kruimel", 6,
            "z9_pion_spoor", 3, "z9_bordje", 5, "z9_strook", 32);
    /** The three letters "Uit Nooitgenoeg". */
    public static final List<String> BRIEVEN = List.of("knip", "strook", "lezer");

    // ---- quest actions (QuestMotor.ACTIES: "name" or "name:arg"; the owner slice registers it, everyone else calls it null-safe) ---
    /** {@code z9_reis[:boekenlegger|noordlint]} (verhaal). */
    public static final String ACTIE_REIS = "z9_reis";
    /** {@code z9_scene:<id>} (verhaal): a tableau with a text panel (a camera only for ezelsoor and optocht); its meld exactly once at the end. */
    public static final String ACTIE_SCENE = "z9_scene";
    /** {@code z9_spel:<spel>} (spelen), {@code z9_rijdier:<pompoenkoets|voorleesboek>} (rijden), {@code z9_huisdier:<id>} (wezens). */
    public static final String ACTIE_SPEL = "z9_spel", ACTIE_RIJDIER = "z9_rijdier", ACTIE_HUISDIER = "z9_huisdier";
    /** The scenes; {@code slot_<key>} = the decor claps open (decor plays it, thirteen times the same tableau). */
    public static final List<String> SCENES = List.of("ezelsoor", "doornguhsje", "spiegel", "kikkerblub", "lelijk", "optocht", "slot_toren", "slot_doorn", "slot_bigguhs",
            "slot_guhbin", "slot_balzaal", "slot_oma", "slot_blubs", "slot_kikker", "slot_lelijk", "slot_guheizer", "slot_alice", "slot_laars", "slot_repel");
    public static final List<String> RIJDIEREN = List.of("pompoenkoets", "voorleesboek"), HUISDIEREN = List.of("boekenwurmpje", "schaakpionnetje");
    /** The creatures: entity {@code guhs:vr_z9_mob_<id>}; the field boss is {@code guhs:vr_z9_baas_wolf}. */
    public static final List<String> WEZENS = List.of("doornrank", "kabouter", "slaapmutswolf", "inktvlek", "ezelsoor", "zetfoutje", "vouwvogel");

    private Z9Ids() {
    }

    public static String slotVlag(String sleutel) {
        return VLAG_SLOT + sleutel;
    }

    /** @param k 1..32 */
    public static String strookVlag(int k) {
        return VLAG_STROOK + k;
    }
}
