package nl.juiced.guhs.feature.vadsrijk.zone8.leven;

import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import nl.juiced.guhs.feature.vadsrijk.beestjes.NlBeestjes;
import nl.juiced.guhs.feature.vadsrijk.beestjes.NlPlekken;
import nl.juiced.guhs.feature.vadsrijk.geluid.GeluidPlan;
import nl.juiced.guhs.feature.vadsrijk.indeling.VadsrijkZones;
import nl.juiced.guhs.feature.vadsrijk.npc.Questlog;
import nl.juiced.guhs.feature.vadsrijk.zone8.Z8Ids;
import nl.juiced.guhs.feature.vadsrijk.zone8.beweging.Z8Films;
import nl.juiced.guhs.feature.vadsrijk.zone8.kerker.Z8KerkerPlekken;
import nl.juiced.guhs.feature.vadsrijk.zone8.wereld.Z8WereldPlekken;

/**
 * Zone 8, slice leven: which music and ambience belong where, where the little animals live, who is a knight of which castle. Pure
 * lookups (gametested); the registrations are in {@link Z8LevenRegistry}.
 */
public final class Z8Leven {
    /** No animals (and nothing else of this slice) this close to a field boss. */
    public static final double BAAS_STRAAL = 36;
    private static final String RIDDER = "ridder_velden", NACHT = "ridder_velden_nacht";
    /** Area id -> music + ambience (GeluidPlan.EXTRA); the towns have none of their own except the field's far crowd. */
    static final List<GeluidPlan.Streek> STREKEN = List.of(
            new GeluidPlan.Streek("z8_kroonheuvel", List.of("ridder_kroonheuvel"), "berg"),
            new GeluidPlan.Streek("z8_jachtbos", List.of("ridder_jachtbos"), "bos"),
            new GeluidPlan.Streek("z8_hertenbos", List.of("ridder_hertenbos"), "bos"),
            new GeluidPlan.Streek("z8_dassenland", List.of("ridder_dassenland"), "weide"),
            new GeluidPlan.Streek("z8_kust", List.of("ridder_kust"), "kust"),
            new GeluidPlan.Streek("z8_velden", List.of(RIDDER, NACHT), "weide"),
            new GeluidPlan.Streek("z8_rijk", List.of(RIDDER, NACHT), "weide"),
            new GeluidPlan.Streek("z8_toernooiveld", List.of(), "toernooi"));
    /** De Kroonruine (under the hill and the tournament field): no tunes, only the vault; its bosses bring their own music. */
    static final GeluidPlan.Streek KERKER = new GeluidPlan.Streek("z8_kerker", List.of(), "tempel");
    /** De Vergeten Vijfde Burcht: the Ridderlied on a music box, a drip somewhere. */
    static final GeluidPlan.Streek MOL = new GeluidPlan.Streek("z8_mol", List.of("ridder_kroonheuvel"), "grot");

    private Z8Leven() {
    }

    static void streken() {
        for (GeluidPlan.Streek s : STREKEN) {
            GeluidPlan.EXTRA.put(s.id(), s);
        }
        GeluidPlan.PLEK_STREKEN.add((x, y, z) -> Z8KerkerPlekken.in(x, y, z) ? KERKER : inMol(x, y, z) ? MOL : null);
    }

    /** Inside the halls of the Vergeten Vijfde Burcht (under the ground round z8_mol_zaal; z8_mol_gang leads to it)? */
    public static boolean inMol(double x, double y, double z) {
        return x >= 5008 && x < 5066 && z >= -590 && z < -484 && y >= 46 && y < 66 && Z8WereldPlekken.plek("z8_mol_zaal") != null;
    }

    static void beestjesPlekken() {
        vast("akkers_konijntjes", "z8_akkers", NlBeestjes.Soort.KONIJNTJES);
        vast("honing_vlinders", "z8_post_honing_bewoner", NlBeestjes.Soort.VLINDERS);
        vast("kapel_vlinders", "z8_post_kapel", NlBeestjes.Soort.VLINDERS);
        vast("thee_eendjes", "z8_post_thee_steiger", NlBeestjes.Soort.EENDJES);
        vast("boot_otter", "z8_post_boot", NlBeestjes.Soort.OTTER);
        vast("tol_kikkers", "z8_post_tol", NlBeestjes.Soort.KIKKERS);
        vast("mond_visjes", "z8_riviermond", NlBeestjes.Soort.VISJES);
        vast("jacht_konijntjes", "z8_jachtbos", NlBeestjes.Soort.KONIJNTJES);
    }

    private static void vast(String sleutel, String plek, NlBeestjes.Soort s) {
        BlockPos b = Z8WereldPlekken.plek(plek);
        if (b != null) {
            NlPlekken.ALLE.add(new NlPlekken.Plek("z8_" + sleutel, plek, s, b));
        }
    }

    /** May the little animals live here: zone 8, outside the towns, away from the field bosses, not in the dungeon or the raid? */
    public static boolean beestjes(double x, double y, double z) {
        if (VadsrijkZones.zoneVan(x, y, z) != VadsrijkZones.Zone.Z8 || Z8KerkerPlekken.in(x, y, z) || inMol(x, y, z)) {
            return false;
        }
        Z8WereldPlekken.Gebied g = Z8WereldPlekken.gebied(x, z);
        if (g == null || g.stad()) {
            return false;
        }
        for (String b : new String[] {"z8_reus", "z8_draak"}) {
            BlockPos p = Z8WereldPlekken.plek(b);
            if (p != null && (p.getX() - x) * (p.getX() - x) + (p.getZ() - z) * (p.getZ() - z) < BAAS_STRAAL * BAAS_STRAAL) {
                return false;
            }
        }
        return true;
    }

    /** Do the guards of this town's castle bow for this player (knighted by its order; the Das: a knight of the Ronde Tafel)? */
    public static boolean buigt(ServerPlayer p, String stad) {
        return switch (stad) {
            case "z8_hert" -> Questlog.vlag(p, Z8Ids.VLAG_HERT);
            case "z8_zwaan" -> Questlog.vlag(p, Z8Ids.VLAG_ZWAAN);
            case "z8_beer" -> Questlog.vlag(p, Z8Ids.VLAG_BEER);
            case "z8_das" -> Questlog.vlag(p, Z8Ids.VLAG_KLAAR);
            default -> false;
        };
    }

    /** The music of a camera film (sound event without "guhs:"), or null. */
    @Nullable
    public static String filmMuziek(@Nullable String film) {
        return film == null ? null : film.equals(Z8Films.FINALE) ? "vr.z8leven.film.finale" : film.equals(Z8Films.SCHUIFT) ? "vr.stad.muziek.z8_das_1"
                : film.equals(Z8Films.TROON) ? GeluidPlan.gebiedId("ridder_dassenland") : null;
    }
}
