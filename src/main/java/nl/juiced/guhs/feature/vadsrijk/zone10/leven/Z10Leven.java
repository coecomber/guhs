package nl.juiced.guhs.feature.vadsrijk.zone10.leven;

import java.util.List;
import java.util.Set;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import nl.juiced.guhs.feature.vadsrijk.beestjes.NlBeestjes;
import nl.juiced.guhs.feature.vadsrijk.beestjes.NlPlekken;
import nl.juiced.guhs.feature.vadsrijk.geluid.GeluidPlan;
import nl.juiced.guhs.feature.vadsrijk.indeling.GrauweNevel;
import nl.juiced.guhs.feature.vadsrijk.indeling.VadsrijkZones;
import nl.juiced.guhs.feature.vadsrijk.zone10.Z10Ids;
import nl.juiced.guhs.feature.vadsrijk.zone10.Z10Stand;
import nl.juiced.guhs.feature.vadsrijk.zone10.kerker.Z10KerkerPlekken;
import nl.juiced.guhs.feature.vadsrijk.zone10.raid.Z10RaidPlekken;
import nl.juiced.guhs.feature.vadsrijk.zone10.wereld.Z10WereldPlekken;

/**
 * Zone 10, slice leven: which music and ambience belong where in De Holle Berg and where the little animals live. Pure lookups
 * (gametested); the registrations are in {@link Z10LevenRegistry}.
 * <p><b>Music (BESLOTEN S7, SPELEN10 9):</b> Onderdak and Dieptal play their town tunes ({@link Z10Steden#MUZIEK}: accordion and knitting
 * needles; the miners' choir); everywhere else only ambience, warm in the west and greyer to the east ({@link #STREKEN}), except: the humming
 * choir of Het Vergeten Rijk (the real tune once the Koningsvuur burns), the heart of De Kristalkathedraal (warm once the heart is cheered
 * up), the BOEM of De Grote Pers (silent once the Duim sat down) and the dungeon De Diepe Mijn (also in its copy far outside the map). The
 * per-player variants are a {@link GeluidPlan#PLEK_STREKEN position streek} that reads the player's own flags on the client
 * ({@link Z10Stand.Client}); the server (tests) sees the plain variant.
 */
public final class Z10Leven {
    public static final String VERGETEN = "holleberg_vergeten", VERGETEN_WIJS = "holleberg_vergeten_wijs", KATHEDRAAL = "holleberg_kathedraal",
            KATHEDRAAL_WARM = "holleberg_kathedraal_warm", PERS = "holleberg_pers", DIEPE_MIJN = "holleberg_diepe_mijn";

    /** Area id -> music + ambience (GeluidPlan.EXTRA). Onderdak and the village of Dieptal have their town tunes (not here). */
    static final List<GeluidPlan.Streek> STREKEN = List.of(
            // outside and the mouth: daylight
            streek("zone10_voet", List.of(), "berg"), streek("zone10_poortmond", List.of(), "mijn"), streek("zone10_flank_oost", List.of(), "berg"),
            streek("zone10_uitmond", List.of(), "meer"),
            // hall 2 De Glimgrot: no music, drips and glass bells (the smugglers' pier is a town without tunes)
            streek("zone10_steiger", List.of(), "glimgrot"), streek("zone10_smokkelgeul", List.of(), "glimgrot"), streek("zone10_glimgrot", List.of(), "glimgrot"),
            streek("zone10_gal_12", List.of(), "mijn"), streek("zone10_gal_23", List.of(), "mijn"),
            // hall 3 Dieptal: the choir is the village's town music; the rest of the hall is a working mine far away
            streek("zone10_dieptal", List.of(), "mijn"), streek("zone10_put", List.of(), "mijn"), streek("zone10_gal_35", List.of(), "mijn"),
            streek("zone10_diepe_mijn", List.of(DIEPE_MIJN), "rijk"),
            // hall 4 Het Vergeten Rijk: the humming choir
            streek("zone10_vergeten_trap", List.of(VERGETEN), "rijk"), streek("zone10_keukentje", List.of(VERGETEN), "rijk"),
            streek("zone10_wachthuisje", List.of(VERGETEN), "rijk"), streek("zone10_koningslaan", List.of(VERGETEN), "rijk"),
            streek("zone10_vergeten_rijk", List.of(VERGETEN), "rijk"),
            // hall 5 De Kristalkathedraal: the heart's hum
            streek("zone10_hartbrug", List.of(KATHEDRAAL), "kristal"), streek("zone10_reuzenbed", List.of(KATHEDRAAL), "kristal"),
            streek("zone10_kathedraal", List.of(KATHEDRAAL), "kristal"),
            // gallery 5-6 and hall 6 De Grote Pers: the machine
            streek("zone10_laatste_vuur", List.of(), "mijn"), streek("zone10_gal_56", List.of(), "pers"),
            streek("zone10_meterzaal", List.of(PERS), "pers"), streek("zone10_duimtuintje", List.of(PERS), "pers"), streek("zone10_pers_kade", List.of(PERS), "pers"),
            streek("zone10_pers_buiten", List.of(PERS), "pers"),
            // gallery 6-7 and hall 7 De Grenspoort: grey stillness
            streek("zone10_gal_67", List.of(), "grauw"), streek("zone10_grenspoort", List.of(), "grauw"), streek("zone10_poort", List.of(), "grauw"),
            streek("zone10_berg", List.of(), "mijn"));

    static final GeluidPlan.Streek MIJN_KOPIE = new GeluidPlan.Streek("zone10_diepe_mijn_kopie", List.of(DIEPE_MIJN), "rijk");
    private static final Set<String> HAL4 = Set.of("zone10_vergeten_trap", "zone10_keukentje", "zone10_wachthuisje", "zone10_koningslaan", "zone10_vergeten_rijk");
    private static final Set<String> HAL5 = Set.of("zone10_hartbrug", "zone10_reuzenbed", "zone10_kathedraal");
    private static final Set<String> HAL6 = Set.of("zone10_meterzaal", "zone10_duimtuintje", "zone10_pers_kade", "zone10_pers_buiten");

    private Z10Leven() {
    }

    private static GeluidPlan.Streek streek(String id, List<String> themas, String bed) {
        return new GeluidPlan.Streek(id, themas, bed);
    }

    static void streken() {
        for (GeluidPlan.Streek s : STREKEN) {
            GeluidPlan.EXTRA.put(s.id(), s);
        }
        GeluidPlan.PLEK_STREKEN.add(Z10Leven::plekStreek);
    }

    @Nullable
    static GeluidPlan.Streek extra(String id) {
        for (GeluidPlan.Streek s : STREKEN) {
            if (s.id().equals(id)) {
                return s;
            }
        }
        return null;
    }

    /** The dungeon's copy far outside the map, and the per-player variants of halls 4, 5 and 6 (client flags; null = the area's own streek). */
    @Nullable
    static GeluidPlan.Streek plekStreek(double x, double y, double z) {
        if (GrauweNevel.OPEN.getAsInt() < Z10Ids.ZONE) {
            return null;
        }
        if (Z10KerkerPlekken.inMijn(x, y, z)) {
            return MIJN_KOPIE;
        }
        if (!VadsrijkZones.inZone10(x, z)) {
            return null;
        }
        Z10WereldPlekken.Gebied g = Z10WereldPlekken.gebied(x, y, z);
        return g == null ? null : variant(g.id(), Z10Stand.Client.vlag(Z10Ids.VLAG_KONINGSVUUR), Z10Stand.Client.vlag(Z10Ids.VLAG_HART),
                Z10Stand.Client.vlag(Z10Ids.VLAG_DUIM_OM));
    }

    /** The streek of an area of halls 4-6 for a player with these flags (null: no change, the area's own). */
    @Nullable
    static GeluidPlan.Streek variant(String gebied, boolean koningsvuur, boolean hart, boolean duimOm) {
        GeluidPlan.Streek s = extra(gebied);
        if (s == null) {
            return null;
        }
        if (koningsvuur && HAL4.contains(gebied)) {
            return streek(gebied + "_wijs", List.of(VERGETEN_WIJS), s.bed());
        }
        if (hart && HAL5.contains(gebied)) {
            return streek(gebied + "_warm", List.of(KATHEDRAAL_WARM), s.bed());
        }
        if (duimOm && HAL6.contains(gebied)) {
            return streek(gebied + "_stil", List.of(), s.bed());   // the Pers stands still: only its ambience
        }
        return null;
    }

    // ---- the little animals ---------------------------------------------------------------------------------------------------------

    /** The fixed spots (spot id of Z10WereldPlekken, what lives there): bats, glow worms, crystal snails, canaries, salamanders, glowing fish. */
    record Vast(String sleutel, String plek, NlBeestjes.Soort soort, int dx, int dz) {
    }

    static final List<Vast> VAST = List.of(
            // hall 1 and gallery 1-2 (the bats' nest of gl5 is in the gallery), outside at the foot
            new Vast("nest_vleermuisjes", "zone10_vleermuisnest", NlBeestjes.Soort.VLEERMUISJES, 0, 0),
            new Vast("voet_vlinders", "zone10_imkerplek", NlBeestjes.Soort.VLINDERS, 4, 3),
            new Vast("voet_konijntjes", "zone10_voet", NlBeestjes.Soort.KONIJNTJES, -12, 8),
            // hall 2 De Glimgrot
            new Vast("eiland_vleermuisjes", "zone10_vleermuiseiland", NlBeestjes.Soort.VLEERMUISJES, 0, 0),
            new Vast("woud_lichtpitjes", "zone10_zwammenwoud", NlBeestjes.Soort.LICHTPITJES, 0, 0),
            new Vast("woud_lichtpitjes_2", "zone10_glimzwam_5", NlBeestjes.Soort.LICHTPITJES, 0, 3),
            new Vast("meer_glimvisjes", "zone10_vis_woud", NlBeestjes.Soort.GLIMVISJES, 2, 2),
            new Vast("waterval_glimvisjes", "zone10_vis_waterval", NlBeestjes.Soort.GLIMVISJES, 2, -2),
            // hall 3 Dieptal (outside the village circle)
            new Vast("terras_kanaries", "zone10_lunch_2", NlBeestjes.Soort.KANARIES, 2, 2),
            new Vast("terras_slakjes", "zone10_steenwortel_1", NlBeestjes.Soort.KRISTALSLAKJES, 3, 0),
            // hall 4 Het Vergeten Rijk
            new Vast("laan_lichtpitjes", "zone10_koningslaan", NlBeestjes.Soort.LICHTPITJES, 6, 0),
            new Vast("wacht_slakjes", "zone10_wachthuisje", NlBeestjes.Soort.KRISTALSLAKJES, 4, 4),
            // hall 5 De Kristalkathedraal
            new Vast("stemmen_slakjes", "zone10_kristalstemmen", NlBeestjes.Soort.KRISTALSLAKJES, 3, 3),
            new Vast("zuil_lichtpitjes", "zone10_zuiltrap", NlBeestjes.Soort.LICHTPITJES, 4, 0),
            new Vast("brug_salamandertjes", "zone10_hartbrug", NlBeestjes.Soort.SALAMANDERTJES, 4, 2),
            // hall 6: the lava flowers of Het Duimtuintje
            new Vast("tuin_salamandertjes", "zone10_duimtuintje", NlBeestjes.Soort.SALAMANDERTJES, 2, 2));

    static void beestjesPlekken() {
        for (Vast v : VAST) {
            BlockPos b = Z10WereldPlekken.plek(v.plek());
            if (b != null) {
                NlPlekken.ALLE.add(new NlPlekken.Plek("zone10_" + v.sleutel(), v.plek(), v.soort(), b.offset(v.dx(), 0, v.dz())));
            }
        }
    }

    /** Do the little animals live here: zone 10 open, not in the dungeon, the raid or a boss arena (the fixed spots only)? */
    public static boolean beestjes(double x, double y, double z) {
        if (GrauweNevel.OPEN.getAsInt() < Z10Ids.ZONE || VadsrijkZones.zoneVan(x, y, z) != VadsrijkZones.Zone.Z10 || Z10KerkerPlekken.in(x, y, z)
                || Z10RaidPlekken.in(x, y, z)) {
            return false;
        }
        Z10WereldPlekken.Gebied g = Z10WereldPlekken.gebied(x, y, z);
        return g == null || g.soort() != Z10WereldPlekken.Soort.BAAS && g.soort() != Z10WereldPlekken.Soort.KERKER;
    }

    /**
     * In the mountain (its halls and galleries, and its rock and slopes: area {@code zone10_berg}), where only the fixed spots live and the
     * ground is searched near their own height; only the foot, the east flank and De Uitmond count as the open land outside.
     */
    public static boolean binnen(double x, double y, double z) {
        if (!VadsrijkZones.inZone10(x, z)) {
            return false;
        }
        Z10WereldPlekken.Gebied g = Z10WereldPlekken.gebied(x, y, z);
        return g == null || !BUITEN.contains(g.id());
    }

    private static final Set<String> BUITEN = Set.of("zone10_voet", "zone10_flank_oost", "zone10_uitmond");
}
