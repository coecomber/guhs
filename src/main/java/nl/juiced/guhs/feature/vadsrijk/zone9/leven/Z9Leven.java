package nl.juiced.guhs.feature.vadsrijk.zone9.leven;

import java.util.List;

import net.minecraft.core.BlockPos;
import nl.juiced.guhs.feature.vadsrijk.beestjes.NlBeestjes;
import nl.juiced.guhs.feature.vadsrijk.beestjes.NlPlekken;
import nl.juiced.guhs.feature.vadsrijk.geluid.GeluidPlan;
import nl.juiced.guhs.feature.vadsrijk.indeling.VadsrijkZones;
import nl.juiced.guhs.feature.vadsrijk.zone9.wereld.Z9WereldPlekken;

/**
 * Zone 9, slice leven: which music and ambience belong where and where the little animals live. Pure lookups (gametested); the
 * registrations are in {@link Z9LevenRegistry}.
 */
public final class Z9Leven {
    /** Random animals stay this far out of a tale's circle and of De Boekenlegger. */
    public static final double MARGE = 3;
    private static final List<String> PAPIER = List.of("boek_papier", "boek_papier_nacht");
    /** The bed of a room inside the book (GeluidPlan.binnenBed: the same day and night). */
    private static final String BINNEN = "papiernacht";

    /** Area id -> music + ambience (GeluidPlan.EXTRA): the pages, the fold, the ink, the hedge, and per group of tales. De Boekenlegger has its town tunes. */
    static final List<GeluidPlan.Streek> STREKEN = List.of(
            streek("z9_links", PAPIER, "papier"), streek("z9_rechts", PAPIER, "papier"), streek("z9_linkerrand", PAPIER, "papier"),
            streek("z9_rechterrand", PAPIER, "papier"), streek("z9_boek", PAPIER, "papier"),
            streek("z9_vouw", "boek_vouw", "meer"), streek("z9_inkt", "boek_inkt", "inkt"),
            streek("z9_haag", "boek_dut", "dut"), streek("z9_doorn", "boek_dut", "dut"), streek("z9_doorn_kamer", "boek_dut", "dut"),
            // the little houses and the wood
            streek("z9_toren", "boek_huisjes", "papier"), streek("z9_toren_kamer", "boek_huisjes", "papier"), streek("z9_bigguhs", "boek_huisjes", "papier"),
            streek("z9_guhbin", "boek_huisjes", "bos"), streek("z9_oma", "boek_huisjes", "papier"), streek("z9_blubs", "boek_huisjes", "papier"),
            // the courtly ones
            streek("z9_balzaal", "boek_hof", "papier"), streek("z9_klok", "boek_hof", "papier"), streek("z9_kast", "boek_hof", "papier"),
            streek("z9_winkel", "boek_hof", BINNEN), streek("z9_laars", "boek_hof", "papier"),
            // the water
            streek("z9_kikker", "boek_water", "meer"), streek("z9_ballenkelder", "boek_water", "grot"), streek("z9_lelijk", "boek_water", "meer"),
            streek("z9_spiegelwater", "boek_water", "meer"),
            // the odd ones
            streek("z9_alice", "boek_wonder", "papier"), streek("z9_hol", "boek_wonder", BINNEN), streek("z9_schaak", "boek_wonder", "papier"),
            streek("z9_klos", "boek_wonder", "papier"), streek("z9_vuur", "boek_wonder", "papier"));

    private Z9Leven() {
    }

    private static GeluidPlan.Streek streek(String id, List<String> themas, String bed) {
        return new GeluidPlan.Streek(id, themas, bed);
    }

    private static GeluidPlan.Streek streek(String id, String thema, String bed) {
        return streek(id, List.of(thema), bed);
    }

    static void streken() {
        for (GeluidPlan.Streek s : STREKEN) {
            GeluidPlan.EXTRA.put(s.id(), s);
        }
    }

    /** The animals that always live somewhere: by the tales (never a mob: nothing to fight, nothing to click) and along the brook. */
    static void beestjesPlekken() {
        vast("schelp_eendjes", "z9_anker_09_kanaal", NlBeestjes.Soort.EENDJES);
        vast("brug1_vouwvogeltjes", "z9_brug_1", NlBeestjes.Soort.VOUWVOGELTJES);
        vast("brug2_visjes", "z9_vis_beek", NlBeestjes.Soort.VISJES);
        vast("brug3_otter", "z9_vis_brug3", NlBeestjes.Soort.OTTER);
        vast("noord_eendjes", "z9_brug_noord", NlBeestjes.Soort.EENDJES);
        vast("kikker_kikkers", "z9_kikker", NlBeestjes.Soort.KIKKERS);
        vast("bos_kaasmeesjes", "z9_06_kaasmeesje_2", NlBeestjes.Soort.KAASMEESJES);
        vast("oma_vlinders", "z9_06_soeptuin", NlBeestjes.Soort.VLINDERS);
        vast("toren_vouwvogeltjes", "z9_01_pad", NlBeestjes.Soort.VOUWVOGELTJES);
        vast("guhbin_konijntjes", "z9_04_pad", NlBeestjes.Soort.KONIJNTJES);
        vast("bigguhs_kaasmeesjes", "z9_03_pad", NlBeestjes.Soort.KAASMEESJES);
        vast("blubs_vlinders", "z9_07_pad", NlBeestjes.Soort.VLINDERS);
        vast("alice_konijntjes", "z9_11_pad", NlBeestjes.Soort.KONIJNTJES);
        vast("laars_kaasmeesjes", "z9_12_pad", NlBeestjes.Soort.KAASMEESJES);
        vast("pompoen_vlinders", "z9_05_pad", NlBeestjes.Soort.VLINDERS);
        vast("klos_wurmpjes", "z9_13_pad", NlBeestjes.Soort.WURMPJES);
        vast("inkt_wurmpjes", "z9_kampvuur_inktpot", NlBeestjes.Soort.WURMPJES);
        vast("veer_vouwvogeltjes", "z9_inktpot", NlBeestjes.Soort.VOUWVOGELTJES);
    }

    private static void vast(String sleutel, String plek, NlBeestjes.Soort s) {
        BlockPos b = Z9WereldPlekken.plek(plek);
        if (b != null) {
            NlPlekken.ALLE.add(new NlPlekken.Plek("z9_" + sleutel, plek, s, b));
        }
    }

    /** Do the little animals live here: zone 9, not in De Boekenlegger and not at the hidden tale (no hint)? */
    public static boolean beestjes(double x, double y, double z) {
        if (VadsrijkZones.zoneVan(x, y, z) != VadsrijkZones.Zone.Z9) {
            return false;
        }
        Z9WereldPlekken.Gebied g = Z9WereldPlekken.gebied(x, z);
        return g != null && !g.stad() && !g.id().equals("z9_doorn");
    }

    /** May a random group come to live at this spot of zone 9 (only the fixed ones live inside a tale's circle)? */
    public static boolean wild(double x, double y, double z) {
        return beestjes(x, y, z) && Z9WereldPlekken.sprookje(x, z, MARGE) == null && Math.hypot(x - 5994.5, z + 983.5) > 26 + MARGE;
    }

    /** Paper birds, cheese tits and butterflies are day animals here, the bookworms come out at night. */
    public static boolean wakker(NlBeestjes.Soort s, boolean nacht) {
        return switch (s) {
            case VOUWVOGELTJES, KAASMEESJES, VLINDERS, KONIJNTJES -> !nacht;
            case WURMPJES -> nacht;
            default -> true;
        };
    }
}
