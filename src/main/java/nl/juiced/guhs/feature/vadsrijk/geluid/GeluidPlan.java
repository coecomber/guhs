package nl.juiced.guhs.feature.vadsrijk.geluid;

import java.util.List;
import java.util.Map;

import javax.annotation.Nullable;

import nl.juiced.guhs.feature.vadsrijk.kern.Gebieden;
import nl.juiced.guhs.feature.vadsrijk.stadsmuziek.StadsMuziek;

/**
 * T-GELUID: which music and which ambience belong where (pure lookups, gametested; the players are in {@code geluid.client}).
 * <ul>
 *   <li><b>Area themes</b> ({@code guhs:vr.geluid.gebied.<thema>}): one soft theme per wilderness area of zones 1-3, two for
 *       De Lampionkust (zone 4: day and evening) and two for Hoogvads (zone 5). Towns keep their own town tunes (stadsmuziek).</li>
 *   <li><b>Boss themes</b> ({@code guhs:vr.geluid.baas.<baas>}): by the boss's entity type (zones 1-3, the Grauwe Zeeslurf and
 *       de Vliegervanger of zone 4); anything else gets "algemeen".</li>
 *   <li><b>Stingers</b> ({@code guhs:vr.geluid.stinger.<soort>}): ontdekking, quest_klaar, level_op, baas_verslagen, geheim.</li>
 *   <li><b>Ambience</b>: a bed loop per area kind ({@code vr.geluid.bed.<bed>}) and now-and-then sounds
 *       ({@code vr.geluid.sfeer.<bed>}), crickets at night, caves underground. No strong wind anywhere (user wish).</li>
 * </ul>
 * Zones 4 and 5 are new: any area id starting with {@code z4_} / {@code z5_} counts, plus the W-3 boxes as a fallback (the
 * world layout of t-wereld: zone 4 x 1728..2559, z -768..-257; zone 5 above it from y 150, x 2432..3199).
 */
public final class GeluidPlan {
    private GeluidPlan() {
    }

    /** Every area theme (sound event name after {@code vr.geluid.gebied.}). */
    public static final List<String> GEBIED_THEMAS = List.of(
            "klodderweide", "sporenwoud", "druipgrotten", "zwamtempel",
            "knuffelmeer", "galmhellingen", "splinterkloof", "spiegelburcht",
            "wortelvelden", "wortelduister", "hart", "schorsstad", "stamspiraal", "takkenbanen", "kruinzee", "zeppelinwerf",
            "lampionkust_dag", "lampionkust_avond", "hoogvads", "hoogvads_markt",
            // U-Z6MUZIEK: zone 6, het Zijdeland (De Zoutvlakte has a night version)
            "roze_duinen", "palmenkloven", "zoutvlakte", "zoutvlakte_nacht", "ruinedal", "moederoase",
            // Z7-ambacht: zone 7, Vadswatt (the town itself plays its town tunes: silent / half / lit, StadsMuziek)
            "vadswatt_oever", "vadswatt_hoeves", "vadswatt_kopermijn", "vadswatt_proefveld", "vadswatt_proefveld_nacht",
            // z8-leven: zone 8, Het Ridderrijk (the castles, the field and De Driesprong play their town tunes)
            "ridder_velden", "ridder_velden_nacht", "ridder_hertenbos", "ridder_kust", "ridder_kroonheuvel", "ridder_jachtbos", "ridder_dassenland",
            // z9-leven: zone 9, Het Opengeslagen Boek (De Boekenlegger plays its town tunes)
            "boek_papier", "boek_papier_nacht", "boek_vouw", "boek_inkt", "boek_dut", "boek_huisjes", "boek_hof", "boek_water", "boek_wonder",
            // z10-leven: zone 10, De Holle Berg (BESLOTEN S7: Onderdak and Dieptal play their town tunes, the rest is ambience, except these:
            // the humming choir of Het Vergeten Rijk (+ the real tune after hq05), the heart of the Kathedraal (+ warm after hq06), the Pers
            // until the raid, and the dungeon De Diepe Mijn)
            "holleberg_vergeten", "holleberg_vergeten_wijs", "holleberg_kathedraal", "holleberg_kathedraal_warm", "holleberg_pers",
            "holleberg_diepe_mijn",
            // z11-leven: zone 11, Het Keizerrijk (SPELEN11 9: grey land has no music, only ambience; freed land per player, zone11.leven.Z11Leven:
            // the fields of land I, birds and a far draisine song in land II, Mo's song in the city, a choir up the stairs, the guh theme at the Schaal)
            "keizerrijk_akkers", "keizerrijk_gordel", "keizerrijk_stad", "keizerrijk_trap", "keizerrijk_schaal");

    /** Every boss theme (after {@code vr.geluid.baas.}). */
    public static final List<String> BAAS_THEMAS = List.of(
            "klodderreus", "koning_klodder", "opperzwam", "mika_spion",
            "boormeester", "galmwolf", "spiegelzucht",
            "baron_bleu", "nestwachter", "wortelwurger", "piepvel", "kruinroofvogel", "vahoegnir", "brokkel", "roquefort", "taleggio",
            "zeeslurf", "vliegervanger",
            // U-AUDIO2: the bosses that borrowed a theme (or got "algemeen") now have their own
            "mika_imker", "grauwe_droom", "donderbuik", "gorgonzola", "zilverstaart",
            // U-Z6MUZIEK: zone 6 - field bosses, the dungeon (De Verzonken Sterrenwacht), the raid (De Sterrendovende Toren)
            "wormelien", "zoutkolos", "sterrenwacht", "glimmertje", "verzonken_sterrenguh",
            "zandwachter", "spiegelvizier", "sterrenbeelden", "ringeling",
            // Z7-ambacht: zone 7 - field bosses, the dungeon (Het Hart van de Centrale), the Kopermijn run, the raid (De Wijstoren)
            "stoomwals", "vonkenkoningin", "ketelsmoor", "opperdemper", "grote_demper", "boorkop", "posterwand", "omroep", "wijsneus",
            // z8-leven: zone 8 - field bosses, the dungeon (De Kroonruine), the raid (De Rijdende Burcht)
            "reus", "draak", "deurwachters", "kruimels", "harnas", "stempel", "streng", "brie",
            "wolf",   // z9-leven: zone 9 - the field boss (phase 2: WOLF_OMA)
            // z10-leven: zone 10 - field bosses + the victim fight, the dungeon (De Diepe Mijn), the raid (De Grote Pers; Drukduim phase 3: DRUKDUIM_ZACHT)
            "boorworm", "kristalreus", "bergeshart", "knipperlicht", "stutreus", "diepste_gat", "knarsbeen", "kwark", "drukduim",
            // z11-leven: zone 11 - field bosses, the raid's quartet (Het Hof van Nooitgenoeg), the finale's first phase (the others: KEIZER_FASEN)
            "kudde", "grote_pomp", "stempelkolos", "vingerwacht", "camembert", "mascarpone", "pecorino", "keizer",
            "algemeen");

    /** The stingers (after {@code vr.geluid.stinger.}). */
    public static final List<String> STINGERS = List.of("ontdekking", "quest_klaar", "level_op", "baas_verslagen", "geheim",
            "baken", "moederoase",   // U-Z6MUZIEK: a star beacon lit, De Moederoase found
            "wijk_licht", "centrale",   // Z7-ambacht: a Vadswatt ward lights up, the Centrale awakens
            "ridderslag",   // z8-leven: knighted by an order
            "slotregel", "ezelsoor");   // z9-leven: a closing line is back, the dog-ear opens

    /** The ambience beds (after {@code vr.geluid.bed.}); their now-and-then sounds are {@code vr.geluid.sfeer.<same name>}. */
    public static final List<String> BEDDEN = List.of("weide", "bos", "sporen", "grot", "tempel", "meer", "berg", "kloof", "wortel", "kruin",
            "honing", "kust", "krekels",
            "duinen", "oase", "bazaar", "sterren", "toren",   // U-Z6MUZIEK (soft: the dunes have only a sand hiss, no wind)
            "stoomstil", "stoomstad", "kopermijn", "proefveld",   // Z7-ambacht: Vadswatt silent / lit, the copper mine, the test field
            "toernooi", "burcht",   // z8-leven: the tournament field (a far crowd, banners), inside De Rijdende Burcht
            "papier", "papiernacht", "inkt", "dut",   // z9-leven: the pages by day / by night, the ink, round the thorn hedge (a far snore)
            "paradijs", "feetjes",   // Het Piep Paradijs: birds and leaves by day, crickets and fairy chimes at night (no music there)
            "glimgrot", "mijn", "rijk", "kristal", "pers", "grauw",   // z10-leven: inside De Holle Berg, warm in the west, greyer to the east
            // z11-leven: the grey lands of Het Keizerrijk (wind + sighs + pumps, the pumps' rhythm, the Omroep, the purr), the purr that falters
            // in freed land IV, the cellars
            "keizer_grauw", "keizer_pompen", "keizer_omroep", "keizer_spinnen", "keizer_hapert", "keizer_kelder");   // z10-leven: inside De Holle Berg, warm in the west, greyer to the east

    /** An area "streek": which theme(s) play there and which ambience bed it has. */
    public record Streek(String id, List<String> themas, String bed) {
    }

    private static final Map<String, Streek> STREKEN = Map.ofEntries(
            s("klodderweide", "weide", "klodderweide"), s("ring", "weide", "klodderweide"),
            s("sporenwoud", "sporen", "sporenwoud"), s("druipgrotten", "grot", "druipgrotten"), s("zwamtempel", "tempel", "zwamtempel"),
            s("z2_knuffelmeer", "meer", "knuffelmeer"), s("z2_galmhellingen", "berg", "galmhellingen"), s("z2_ring", "berg", "galmhellingen"),
            s("z2_splinterkloof", "kloof", "splinterkloof"), s("z2_spiegelburcht", "tempel", "spiegelburcht"),
            s("z3_wortelvelden", "bos", "wortelvelden"), s("z3_ring", "bos", "wortelvelden"), s("z3_wortelduister", "wortel", "wortelduister"),
            s("z3_hart", "tempel", "hart"), s("z3_schorsstad", "bos", "schorsstad"), s("z3_stamspiraal", "bos", "stamspiraal"),
            s("z3_takkenbanen", "kruin", "takkenbanen"), s("z3_kruinzee", "kruin", "kruinzee"), s("z3_zeppelinwerf", "kruin", "zeppelinwerf"),
            // the towns: no area theme (their town tunes play), but zone 3's Honingtak gets the honey buzz on top of its town bed
            s("z3_honingtak", "honing"),
            // T-INT: the real zone-4 areas (t-z4wereld plan4.gebieden: z4_<island>, z4_wrak, z4_schildpad, z4_zee) and zone-5 areas
            // (t-z5wereld/t-z5wezens): own beds, the zone themes (day/evening resp. Hoogvads + the market waltz)
            z4("z4_lampionhaven", "kust"), z4("z4_knuffeltij", "kust"), z4("z4_strandfeest", "kust"), z4("z4_bloemeneiland", "weide"),
            z4("z4_koraalbaai", "meer"), z4("z4_vliegereiland", "weide"), z4("z4_vuurtoreneiland", "kust"), z4("z4_pierkop", "kust"),
            z4("z4_mysterie", "grot"), z4("z4_wrak", "grot"), z4("z4_schildpad", "kust"), z4("z4_zee", "kust"),
            z5("z5_staartvlakte", "weide"), z5("z5_wolkrand_noord", "weide"), z5("z5_wolkrand_zuid", "weide"), z5("z5_proefarena", "weide"),
            z5("z5_buikgangen", "grot"), z5("z5_schuilnest", "grot"), z5("z5d_droom", "weide"),   // (+ t-droom's Droomwolk)
            // U-Z6MUZIEK: zone 6, het Zijdeland (the ids of u-z6wereld Z6WereldPlekken.GEBIEDEN; the towns Rozenkloof and
            // Saffraanpoort play their town tunes via stadsmuziek; the grey tower has no music, only its drone)
            s("z6_roze_duinen", "duinen", "roze_duinen"), s("z6_palmenkloven", "oase", "palmenkloven"),
            s("z6_zoutvlakte", "duinen", "zoutvlakte", "zoutvlakte_nacht"), s("z6_ruinedal", "duinen", "ruinedal"),
            s("z6_moederoase", "oase", "moederoase"), s("z6_toren", "toren"), s("z6_zijdeland", "duinen", "roze_duinen"),
            // Z7-ambacht: zone 7, Vadswatt (Z7WereldPlekken.GEBIEDEN; the town z7_vadswatt plays its town tunes via stadsmuziek)
            s("z7_zijdeoever", "weide", "vadswatt_oever"), s("z7_hoeves", "weide", "vadswatt_hoeves"),
            s("z7_kopermijn", "kopermijn", "vadswatt_kopermijn"), s("z7_proefveld", "proefveld", "vadswatt_proefveld", "vadswatt_proefveld_nacht"),
            s("z7_land", "weide", "vadswatt_oever"));

    /** U-GROTTEN: streken other slices add (area id -> streek), looked up before the fixed table (the caves: drip/echo bed). */
    public static final Map<String, Streek> EXTRA = new java.util.concurrent.ConcurrentHashMap<>();
    /** V-INT: a streek by position, asked before the area id (add-only; e.g. u-z6raid's tower pocket = the tower drone, no area music). */
    public interface Plekstreek {
        @Nullable
        Streek streek(double x, double y, double z);
    }

    public static final List<Plekstreek> PLEK_STREKEN = new java.util.concurrent.CopyOnWriteArrayList<>();

    private static Map.Entry<String, Streek> z4(String id, String bed) {
        return Map.entry(id, new Streek(id, List.of("lampionkust_dag", "lampionkust_avond"), bed));
    }

    private static Map.Entry<String, Streek> z5(String id, String bed) {
        return Map.entry(id, new Streek(id, List.of("hoogvads", "hoogvads_markt"), bed));
    }

    private static final Streek ZONE4 = new Streek("z4", List.of("lampionkust_dag", "lampionkust_avond"), "kust");
    private static final Streek ZONE5 = new Streek("z5", List.of("hoogvads", "hoogvads_markt"), "weide");
    /** U-Z6MUZIEK: any other zone-6 id (a dungeon, a cave, a map regen) and the zone-6 box. */
    private static final Streek ZONE6 = new Streek("z6", List.of("roze_duinen"), "duinen");
    /** Z7-ambacht: any other zone-7 id (the kerker rooms, the Kopermijn run, a map regen) and the zone-7 box. */
    private static final Streek ZONE7 = new Streek("z7", List.of("vadswatt_oever"), "weide");

    /** z8: any zone-8 id without a streek of its own ({@link #EXTRA}: the leven slice puts them there) and the zone-8 box. */
    private static final Streek ZONE8 = new Streek("z8", List.of("ridder_velden", "ridder_velden_nacht"), "weide");
    /** z9: any zone-9 id without a streek of its own ({@link #EXTRA}: the leven slice) and the zone-9 box. */
    private static final Streek ZONE9 = new Streek("z9", List.of("boek_papier", "boek_papier_nacht"), "papier");
    /** z10: any zone-10 id without a streek of its own ({@link #EXTRA}: the leven slice) and the zone-10 box: no music (BESLOTEN S7), the warm mine bed. */
    private static final Streek ZONE10 = new Streek("zone10", List.of(), "mijn");
    /** z11: any zone-11 id without a streek of its own ({@link #EXTRA}: the leven slice, grauw / freed per player) and the zone-11 box: wind over the grauw land. */
    private static final Streek ZONE11 = new Streek("zone11", List.of(), "weide");

    private static Map.Entry<String, Streek> s(String id, String bed, String... themas) {
        return Map.entry(id, new Streek(id, List.of(themas), bed));
    }

    /** z8-leven: the streek of a place without an area of its own (a raid pocket, a dungeon under a town), or null. */
    @Nullable
    public static Streek plekStreek(double x, double y, double z) {
        for (Plekstreek ps : PLEK_STREKEN) {
            Streek s = ps.streek(x, y, z);
            if (s != null) {
                return s;
            }
        }
        return null;
    }

    /** The streek of an area id (+ position, for the zone-4/5 fallback boxes); null = no music, no extra ambience. */
    @Nullable
    public static Streek streek(@Nullable String gebied, double x, double y, double z) {
        Streek plek = plekStreek(x, y, z);   // V-INT: places without an area of their own (the raid tower's pocket)
        if (plek != null) {
            return plek;
        }
        if (gebied != null) {
            if (gebied.startsWith("zone10") && nl.juiced.guhs.feature.vadsrijk.indeling.GrauweNevel.OPEN.getAsInt() < 10) {
                return null;   // z10-leven: nothing of the mountain plays while the server keeps it closed (before EXTRA: leven's streken are there)
            }
            if (gebied.startsWith("zone11") && nl.juiced.guhs.feature.vadsrijk.indeling.GrauweNevel.OPEN.getAsInt() < 11) {
                return null;   // z11: nothing of the Keizerrijk plays while the server keeps it closed
            }
            Streek ex = EXTRA.get(gebied);   // U-GROTTEN
            if (ex != null) {
                return ex;
            }
            Streek s = STREKEN.get(gebied);
            if (s != null) {
                return s;
            }
            if (gebied.startsWith("z4_")) {
                return ZONE4;
            }
            if (gebied.startsWith("z5_")) {
                return ZONE5;
            }
            if (gebied.startsWith("z6") && StadsMuziek.stadVan(gebied) == null) {   // U-Z6MUZIEK (z6_, z6raid_, ...)
                return ZONE6;
            }
            if (gebied.startsWith("z7") && StadsMuziek.stadVan(gebied) == null) {   // Z7-ambacht (z7_, z7kerker_, ...)
                return ZONE7;
            }
            if (gebied.startsWith("z8") && StadsMuziek.stadVan(gebied) == null) {   // z8 (z8_, z8kerker_, ...)
                return ZONE8;
            }
            if (gebied.startsWith("z9") && StadsMuziek.stadVan(gebied) == null) {   // z9
                return ZONE9;
            }
            if (gebied.startsWith("zone10") && nl.juiced.guhs.feature.vadsrijk.indeling.GrauweNevel.OPEN.getAsInt() < 10) {
                return null;   // z10: nothing of the mountain plays while the server keeps it closed
            }
            if (gebied.startsWith("zone10") && StadsMuziek.stadVan(gebied) == null) {   // z10
                return ZONE10;
            }
            if (gebied.startsWith("zone11") && StadsMuziek.stadVan(gebied) == null) {   // z11
                return ZONE11;
            }
            if (StadsMuziek.stadVan(gebied) != null) {
                return null;
            }
            // a new area of zone 1-3 (a map regen, a dungeon): the zone's general streek
            String zone = gebied.startsWith("z3_") ? "z3_ring" : gebied.startsWith("z2_") ? "z2_ring" : null;
            if (zone != null) {
                return STREKEN.get(zone);
            }
        }
        if (inZone5(x, y, z)) {
            return ZONE5;
        }
        if (inZone4(x, z)) {
            return ZONE4;
        }
        if (inZone6(x, z)) {
            return ZONE6;
        }
        if (inZone7(x, z) && StadsMuziek.stadOp(x, y, z) == null) {
            return ZONE7;
        }
        if (nl.juiced.guhs.feature.vadsrijk.indeling.VadsrijkZones.inZone8(x, z) && nl.juiced.guhs.feature.vadsrijk.indeling.GrauweNevel.OPEN.getAsInt() >= 8
                && StadsMuziek.stadOp(x, y, z) == null) {
            return ZONE8;
        }
        if (nl.juiced.guhs.feature.vadsrijk.indeling.VadsrijkZones.inZone9(x, z) && nl.juiced.guhs.feature.vadsrijk.indeling.GrauweNevel.OPEN.getAsInt() >= 9
                && StadsMuziek.stadOp(x, y, z) == null) {
            return ZONE9;
        }
        if (nl.juiced.guhs.feature.vadsrijk.indeling.VadsrijkZones.inZone11(x, z)) {   // z11 (before zone 10: their tiles overlap)
            return nl.juiced.guhs.feature.vadsrijk.indeling.GrauweNevel.OPEN.getAsInt() >= 11 && StadsMuziek.stadOp(x, y, z) == null ? ZONE11 : null;
        }
        if (nl.juiced.guhs.feature.vadsrijk.indeling.VadsrijkZones.inZone10(x, z) && nl.juiced.guhs.feature.vadsrijk.indeling.GrauweNevel.OPEN.getAsInt() >= 10
                && StadsMuziek.stadOp(x, y, z) == null) {
            return ZONE10;
        }
        return null;
    }

    /** The streek at a position (kern areas, layers included). */
    @Nullable
    public static Streek streekOp(double x, double y, double z) {
        Gebieden.Gebied g = Gebieden.op(x, y, z);
        return streek(g == null ? null : g.id(), x, y, z);
    }

    /** The area themes of a streek that is not a town (empty in towns and outside the Vadsrijk areas). */
    public static List<String> themas(@Nullable Streek s) {
        return s == null ? List.of() : s.themas();
    }

    public static boolean inZone4(double x, double z) {
        return x >= 1728 && x < 2560 && z >= -768 && z < -256;
    }

    public static boolean inZone5(double x, double y, double z) {
        return y >= 150 && x >= 2432 && x < 3200 && z >= -768 && z < -256;
    }

    /** U-Z6MUZIEK: the Zijdeland box (u-z6wereld z6_zijdeland: x 3264..4287, z -1152..-385, widened to the coast at x 3236). */
    public static boolean inZone6(double x, double z) {
        return x >= 3236 && x < 4288 && z >= -1152 && z < -384;
    }

    /** Z7-ambacht: the Vadswatt tile box (zone 7, Z7WereldPlekken). */
    public static boolean inZone7(double x, double z) {
        return nl.juiced.guhs.feature.vadsrijk.zone7.wereld.Z7WereldPlekken.inTegels(x, z);
    }

    /** The boss theme for a boss entity type path ("vr_z3_baas_bleu" -> "baron_bleu"); "algemeen" for unknown bosses. */
    public static String baasThema(@Nullable String typePad) {
        if (typePad == null || typePad.isEmpty()) {
            return "algemeen";
        }
        String p = typePad;
        if (p.contains("zeeslurf")) {
            return "zeeslurf";
        }
        if (p.contains("vliegervanger")) {
            return "vliegervanger";
        }
        if (p.contains("imker_mika") || p.equals("vr_z3_imker")) {   // U-AUDIO2: vr_z3_imker_mika
            return "mika_imker";
        }
        if (p.startsWith("vr_z6raid_baas_ster_")) {   // U-Z6MUZIEK: the three constellations share one theme
            return "sterrenbeelden";
        }
        for (String pre : new String[] {"vr_zone11_finale_", "vr_zone11_raid_baas_", "vr_zone11_baas_", "vr_zone10_raid_baas_", "vr_zone10_kerker_baas_", "vr_zone10_baas_", "vr_z9_baas_", "vr_z8raid_baas_", "vr_z8kerker_baas_", "vr_z8_baas_", "vr_z7raid_baas_", "vr_z7kerker_baas_", "vr_z7_baas_", "vr_z6raid_baas_", "vr_z6_baas_", "vr_z5_baas_", "vr_z4_baas_", "vr_z3_baas_", "vr_z2_baas_", "vr_baas_", "vr_"}) {
            if (p.startsWith(pre)) {
                p = p.substring(pre.length());
                break;
            }
        }
        return switch (p) {
            case "bleu" -> "baron_bleu";
            case "spiegelbeeld" -> "spiegelzucht";
            case "kk_klodder" -> "koning_klodder";
            case "astrolabiumwachter" -> "sterrenwacht";   // U-Z6MUZIEK (u-z6wezens Z6Muziek uses the same names)
            case "sterrenguh" -> "verzonken_sterrenguh";
            default -> BAAS_THEMAS.contains(p) ? p : "algemeen";
        };
    }

    /** Is this bed one with birds (at night it gives way to the crickets)? */
    public static boolean vogelBed(String bed) {
        return switch (bed) {
            case "weide", "bos", "sporen", "kruin", "berg", "honing", "duinen", "paradijs", "papier" -> true;   // (U-Z6MUZIEK: the dunes' day bed too)
            default -> false;
        };
    }

    /** Is this a bed under the ground / indoors (no crickets, no birds)? */
    public static boolean binnenBed(String bed) {
        return switch (bed) {
            case "grot", "wortel", "tempel", "toren", "burcht", "papiernacht",   // (z9: "papiernacht" = a room inside the book)   // (U-Z6MUZIEK: the grey tower: only its drone, day and night)
                    "glimgrot", "mijn", "rijk", "kristal", "pers", "grauw" -> true;   // (z10-leven: inside De Holle Berg there is no day or night)
            // z11-leven: grey land has no day birds and no crickets either (the grey is the same day and night); the cellars are inside
            case "keizer_grauw", "keizer_pompen", "keizer_omroep", "keizer_spinnen", "keizer_kelder" -> true;
            default -> false;
        };
    }

    /** U-Z6MUZIEK: the night bed for this bed: the Zijdeland gets crickets + star twinkles + singing salt, the rest crickets. */
    public static String nachtBed(@Nullable String bed) {
        if ("paradijs".equals(bed)) {
            return "feetjes";   // Het Piep Paradijs
        }
        if ("papier".equals(bed)) {
            return "papiernacht";   // z9-leven: Het Opengeslagen Boek
        }
        return bed != null && switch (bed) {
            case "duinen", "oase", "sterren" -> true;
            default -> false;
        } ? "sterren" : "krekels";
    }

    /**
     * U-Z6MUZIEK: area themes with a night version ("x" + "x_nacht", De Zoutvlakte): which one plays at this time of day.
     * Returns null when the list has no night pair.
     */
    @Nullable
    public static String dagNacht(List<String> themas, boolean nacht) {
        for (String t : themas) {
            if (t.endsWith("_nacht") && themas.contains(t.substring(0, t.length() - 6))) {
                return nacht ? t : t.substring(0, t.length() - 6);
            }
        }
        return null;
    }

    // ---- U-Z6MUZIEK: boss music ids of other slices that map onto our themes ---------------------------------------------

    /** z8-leven: Ridder Brie's second phase: the loop {@code vr.geluid.baas.brie_vals} (no last-phase loop, no fanfare of its own). */
    public static final String BRIE_VALS = "brie_vals";
    /** z9-leven: the Grote Boze Wolf dressed up as granny (phase 2): the loop {@code vr.geluid.baas.wolf_oma} (likewise). */
    public static final String WOLF_OMA = "wolf_oma";
    /** z10-leven: Maarschalk Drukduim's third phase: slow, then soft (the loop {@code vr.geluid.baas.drukduim_zacht}; his second phase is his fase loop). */
    public static final String DRUKDUIM_ZACHT = "drukduim_zacht";
    /** z11-leven: Kamerheer Camembert's third phase: the minuet melts (the loop {@code vr.geluid.baas.camembert_gesmolten}). */
    public static final String CAMEMBERT_GESMOLTEN = "camembert_gesmolten";
    /**
     * z11-leven: the finale's phases 2-4 (the Keizer names them himself per phase, {@code guhs:vr.geluid.baas.<id>}): Het Oog (glass), De Lege
     * Maag (the instruments fall away), Het Laatste Pootje (a music box, slower and slower). Phase 1 is the boss theme {@code keizer}.
     */
    public static final List<String> KEIZER_FASEN = List.of("keizer_oog", "keizer_maag", "keizer_pootje");

    /** A foreign boss music id read as one of our themes + whether it names the boss's last (intense) phase. */
    public record Alias(String thema, boolean laatsteFase) {
    }

    /**
     * u-z6raid's {@code Z6RaidMuziek} ids: {@code guhs:vr.z6raid.muziek.<baas>} (phase 1) and {@code <baas>_2} / Ringeling's
     * {@code _3}: they all play our {@code vr.geluid.baas.<baas>} theme; the last numbered phase (Ringeling 3, the others 2;
     * for the constellations "_2" = their re-light window) crossfades into its {@code _fase} loop, a lower one back out.
     * Null for anything else.
     */
    @Nullable
    public static Alias alias(@Nullable String id) {
        if (id == null) {
            return null;
        }
        String pre = "vr.z6raid.muziek.";
        int i = id.indexOf(pre);
        if (i < 0) {
            pre = "vr.z7raid.muziek.";   // Z7-ambacht: the Wijstoren raid's ids, the same scheme (Wijsneus has 3 phases)
            i = id.indexOf(pre);
        }
        if (i < 0) {
            pre = "vr.z8raid.muziek.";   // z8-leven: De Rijdende Burcht (Streng and Brie have 3 phases)
            i = id.indexOf(pre);
        }
        if (i < 0) {
            pre = "vr.z9baas.muziek.";   // z9-leven: the Grote Boze Wolf (3 phases)
            i = id.indexOf(pre);
        }
        if (i < 0) {
            pre = "vr.zone10raid.muziek.";   // z10-leven: De Grote Pers (Drukduim has 3 phases)
            i = id.indexOf(pre);
        }
        if (i < 0) {
            pre = "vr.zone11raid.muziek.";   // z11-leven: Het Hof van Nooitgenoeg (Camembert and Pecorino have 3 phases, Mascarpone 2)
            i = id.indexOf(pre);
        }
        if (i < 0) {
            return null;
        }
        String r = id.substring(i + pre.length());
        int fase = 1;
        int u = r.lastIndexOf('_');
        if (u > 0 && r.substring(u + 1).chars().allMatch(Character::isDigit) && u + 1 < r.length()) {
            fase = Integer.parseInt(r.substring(u + 1));
            r = r.substring(0, u);
        }
        if (!BAAS_THEMAS.contains(r) || r.equals("algemeen")) {
            return null;
        }
        if (r.equals("brie") && fase == 2) {   // z8-leven: his fanfare out of tune (a loop of its own; phase 3 = the violin)
            return new Alias(BRIE_VALS, false);
        }
        if (r.equals("wolf") && fase == 2) {   // z9-leven: granny
            return new Alias(WOLF_OMA, false);
        }
        if (r.equals("drukduim") && fase >= 3) {   // z10-leven: slow, then soft
            return new Alias(DRUKDUIM_ZACHT, false);
        }
        if (r.equals("camembert") && fase >= 3) {   // z11-leven: the minuet melts
            return new Alias(CAMEMBERT_GESMOLTEN, false);
        }
        int laatste = r.equals("wolf") || r.equals("ringeling") || r.equals("wijsneus") || r.equals("streng") || r.equals("brie")
                || r.equals("pecorino") ? 3 : 2;
        return new Alias(r, fase >= laatste);
    }

    // ---- sound ids
    public static String gebiedId(String thema) {
        return "vr.geluid.gebied." + thema;
    }

    public static String baasId(String thema) {
        return "vr.geluid.baas." + thema;
    }

    /** U-AUDIO2: the last-phase loop of a boss theme (same notes + the intensified layers, same length: crossfaded in). */
    public static String faseId(String thema) {
        return "vr.geluid.baas." + thema + "_fase";
    }

    /** U-AUDIO2: the boss's own short victory fanfare. */
    public static String fanfareId(String thema) {
        return "vr.geluid.fanfare." + thema;
    }

    /** U-AUDIO2: the theme name inside a boss sound id ("guhs:vr.geluid.baas.zeeslurf" -> "zeeslurf"), or null for a foreign id. */
    @Nullable
    public static String themaVanId(@Nullable String id) {
        if (id == null) {
            return null;
        }
        int i = id.indexOf("vr.geluid.baas.");
        if (i < 0) {
            Alias a = alias(id);   // U-Z6MUZIEK: the raid's own ids
            return a == null ? null : a.thema().equals(BRIE_VALS) ? "brie" : a.thema().equals(WOLF_OMA) ? "wolf"
                    : a.thema().equals(DRUKDUIM_ZACHT) ? "drukduim" : a.thema().equals(CAMEMBERT_GESMOLTEN) ? "camembert" : a.thema();
        }
        String t = id.substring(i + "vr.geluid.baas.".length());
        return BAAS_THEMAS.contains(t) ? t : null;
    }

    public static String stingerId(String soort) {
        return "vr.geluid.stinger." + soort;
    }

    public static String bedId(String bed) {
        return "vr.geluid.bed." + bed;
    }

    public static String sfeerId(String bed) {
        return "vr.geluid.sfeer." + bed;
    }
}
