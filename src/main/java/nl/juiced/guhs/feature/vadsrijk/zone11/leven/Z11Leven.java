package nl.juiced.guhs.feature.vadsrijk.zone11.leven;

import java.util.List;
import java.util.Set;
import java.util.function.IntPredicate;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import nl.juiced.guhs.feature.vadsrijk.beestjes.NlBeestjes;
import nl.juiced.guhs.feature.vadsrijk.beestjes.NlPlekken;
import nl.juiced.guhs.feature.vadsrijk.geluid.GeluidPlan;
import nl.juiced.guhs.feature.vadsrijk.indeling.GrauweNevel;
import nl.juiced.guhs.feature.vadsrijk.indeling.VadsrijkZones;
import nl.juiced.guhs.feature.vadsrijk.zone11.Z11Ids;
import nl.juiced.guhs.feature.vadsrijk.zone11.Z11Stand;
import nl.juiced.guhs.feature.vadsrijk.zone11.wereld.Z11WereldPlekken;

/**
 * Zone 11, slice leven: which music and ambience belong where in Het Keizerrijk, grey or freed PER PLAYER, and where the little animals live.
 * Pure lookups (gametested); the registrations are in {@link Z11LevenRegistry}.
 * <p><b>Sound (SPELEN11 9, BOUWPLAN11 4.1/4.2 E):</b> grey land has no music, only its ambience: land I wind, sighs, the slurp of the pumps
 * and a far grinding ({@code keizer_grauw}), land II the pumps' rhythm ({@code keizer_pompen}), land III the Omroep's slow voice
 * ({@code keizer_omroep}), land IV and the Burcht the purr ({@code keizer_spinnen}). Freed (the player's own {@code zone11_ring<N>_vrij}),
 * the birds come back (bed {@code weide}) with the land's theme: the fields of land I ({@code keizerrijk_akkers}), a far draisine song in
 * land II ({@code keizerrijk_gordel}), Mo's song in the city ({@code keizerrijk_stad}), a choir up the stairs ({@code keizerrijk_trap},
 * where the purr falters: {@code keizer_hapert}); the Schaal after the player's finale ({@code keizerrijk_schaal}, the guh theme). The
 * villages and Grauwhoven play their town tunes once freed (Z11Steden), nothing while grey. A {@code restgrauw} corner stays grey until
 * {@code zone11_restgrauw_<N>_vrij}. The cellars always have their warm bed.
 * <p>How: {@link #STREKEN} (the grey view, also what the server and the tests see) are in {@link GeluidPlan#EXTRA}; {@link #plekStreek}
 * in {@link GeluidPlan#PLEK_STREKEN} reads the viewer's flags on the client ({@link Z11Stand.Client}) and returns the freed variant. A flag
 * that flips crossfades by itself (the players fade the old theme and bed and start the new streek).
 */
public final class Z11Leven {
    public static final String AKKERS = "keizerrijk_akkers", GORDEL = "keizerrijk_gordel", STAD = "keizerrijk_stad", TRAP = "keizerrijk_trap",
            SCHAAL = "keizerrijk_schaal";
    public static final String BED_GRAUW = "keizer_grauw", BED_POMPEN = "keizer_pompen", BED_OMROEP = "keizer_omroep", BED_SPINNEN = "keizer_spinnen",
            BED_HAPERT = "keizer_hapert", BED_KELDER = "keizer_kelder";
    /** The cellars (always warm; no music). */
    static final Set<String> KELDERS = Set.of("zone11_kaarskelder", "zone11_kleurkelder");

    private Z11Leven() {
    }

    // ---- sound ---------------------------------------------------------------------------------------------------------------------

    /** The grey bed of a ring (0 = the empty land and the Kammen: like land I). */
    static String grauwBed(int ring) {
        return switch (ring) {
            case 2 -> BED_POMPEN;
            case 3 -> BED_OMROEP;
            case 4, 5 -> BED_SPINNEN;
            default -> BED_GRAUW;
        };
    }

    /** The freed streek of a ring (5 = after the player's finale). */
    static GeluidPlan.Streek vrij(String id, int ring) {
        return switch (ring) {
            case 2 -> new GeluidPlan.Streek(id + "_vrij", List.of(GORDEL), "weide");
            case 3 -> new GeluidPlan.Streek(id + "_vrij", List.of(STAD), "weide");
            case 4 -> new GeluidPlan.Streek(id + "_vrij", List.of(TRAP), BED_HAPERT);
            case 5 -> new GeluidPlan.Streek(id + "_vrij", List.of(SCHAAL), "weide");
            default -> new GeluidPlan.Streek(id + "_vrij", List.of(AKKERS), "weide");
        };
    }

    /** The grey streek of an area (the server's view; null for a village with town tunes: those are handled by {@link #plekStreek}). */
    @Nullable
    static GeluidPlan.Streek grauw(Z11WereldPlekken.Gebied g) {
        if (Z11Steden.RING.containsKey(g.id())) {
            return null;
        }
        if (KELDERS.contains(g.id())) {
            return new GeluidPlan.Streek(g.id(), List.of(), BED_KELDER);
        }
        if (g.id().equals("zone11_uitmond")) {
            return new GeluidPlan.Streek(g.id(), List.of(), "meer");   // (the smugglers' pier on zone 10's side: water, no grey)
        }
        return new GeluidPlan.Streek(g.id(), List.of(), grauwBed(g.ring()));
    }

    /** Every area of zone 11 into GeluidPlan.EXTRA (grey) + the per-player variants. Once, at registration (the areas are data). */
    static void streken() {
        for (Z11WereldPlekken.Gebied g : Z11WereldPlekken.GEBIEDEN) {
            GeluidPlan.Streek s = grauw(g);
            if (s != null) {
                GeluidPlan.EXTRA.put(g.id(), s);
            }
        }
        GeluidPlan.PLEK_STREKEN.add(Z11Leven::plekStreek);
    }

    /** The viewer's own variant at x/y/z (client flags; null = the area's own streek or, in a freed village, its town tunes). */
    @Nullable
    static GeluidPlan.Streek plekStreek(double x, double y, double z) {
        if (GrauweNevel.OPEN.getAsInt() < Z11Ids.ZONE || VadsrijkZones.zoneVan(x, y, z) != VadsrijkZones.Zone.Z11) {
            return null;
        }
        Z11WereldPlekken.Gebied g = Z11WereldPlekken.gebied(x, y, z);
        return g == null ? null : variant(g.id(), g.ring(), Z11Stand.Client::vrij, Z11Stand.Client.keizerVerslagen(),
                n -> Z11Stand.Client.vlag("zone11_restgrauw_" + n + "_vrij"));
    }

    /**
     * The streek of area {@code id} (ring {@code ring}) for a player whose freed rings are {@code vrij}, who did or did not beat the Keizer,
     * and whose rest-grey corners are {@code rest}; null = no change (the area's grey streek, or a freed village's town tunes).
     */
    @Nullable
    static GeluidPlan.Streek variant(String id, int ring, IntPredicate vrij, boolean keizer, IntPredicate rest) {
        if (KELDERS.contains(id) || id.equals("zone11_uitmond")) {
            return null;
        }
        Integer dorp = Z11Steden.RING.get(id);
        if (dorp != null) {
            return vrij.test(dorp) ? null : new GeluidPlan.Streek(id + "_grauw", List.of(), grauwBed(dorp));
        }
        if (id.startsWith("zone11_restgrauw_")) {
            int n = id.charAt(id.length() - 1) - '0';
            return n >= 1 && n <= 4 && vrij.test(n) && rest.test(n) ? vrij(id, n) : null;
        }
        if (ring == 5) {
            return keizer ? vrij(id, 5) : null;
        }
        return ring >= 1 && ring <= 4 && vrij.test(ring) ? vrij(id, ring) : null;
    }

    // ---- the little animals -------------------------------------------------------------------------------------------------------

    /** Do the little animals live here: zone 11 open, in lands I-IV, not in a boss arena, a wall, the Kammen or a grey corner? */
    public static boolean beestjes(double x, double y, double z) {
        return ring(x, y, z) > 0;
    }

    /** The land (1..4) where animals may live at x/y/z, else 0. */
    public static int ring(double x, double y, double z) {
        if (GrauweNevel.OPEN.getAsInt() < Z11Ids.ZONE || VadsrijkZones.zoneVan(x, y, z) != VadsrijkZones.Zone.Z11) {
            return 0;
        }
        Z11WereldPlekken.Gebied g = Z11WereldPlekken.gebied(x, y, z);
        if (g == null || g.soort() == Z11WereldPlekken.Soort.BAAS || g.soort() == Z11WereldPlekken.Soort.LEEG || g.id().startsWith("zone11_restgrauw_")) {
            return 0;
        }
        return g.ring() >= 1 && g.ring() <= 4 ? g.ring() : 0;
    }

    /** Has this player freed the land at x/y/z (only then animals come for him, and only he and the other freed see them)? */
    public static boolean vrijVoor(ServerPlayer p, double x, double y, double z) {
        int r = ring(x, y, z);
        return r > 0 && Z11Stand.vrij(p, r);
    }

    /** The npc-set tag for an animal at x/y/z (kleur's mixin shows it only to who freed that land), or null outside zone 11. */
    @Nullable
    public static String setTag(double x, double y, double z) {
        int r = ring(x, y, z);
        return r > 0 ? "zone11_set:" + r + ":na" : null;
    }

    /** The fixed spots (spot id, what lives there): butterflies in the orchard of Kruimelkuil and by the mill, rabbits on the fields, ducks on the ditch. */
    record Vast(String sleutel, String plek, NlBeestjes.Soort soort, int dx, int dz) {
    }

    static final List<Vast> VAST = List.of(
            new Vast("boomgaard_vlinders", "zone11_imkerplek", NlBeestjes.Soort.VLINDERS, -6, 4),
            new Vast("akker_konijntjes", "zone11_pluk_wortels", NlBeestjes.Soort.KONIJNTJES, 8, -6),
            new Vast("sloot_eendjes", "zone11_vis_sloot", NlBeestjes.Soort.EENDJES, 3, 3),
            new Vast("molen_vlinders", "zone11_amb_pluis", NlBeestjes.Soort.VLINDERS, 5, 5));

    static void beestjesPlekken() {
        for (Vast v : VAST) {
            BlockPos b = Z11WereldPlekken.plek(v.plek());
            if (b != null) {
                NlPlekken.ALLE.add(new NlPlekken.Plek("zone11_" + v.sleutel(), v.plek(), v.soort(), b.offset(v.dx(), 0, v.dz())));
            }
        }
    }

    // ---- what the client knows of this player beyond Z11Stand --------------------------------------------------------------------

    /** The viewing player's leven state (client side; plain fields, so it loads anywhere): Stilleveen sings (r1_8), Radio Guh (r3_8). */
    public static final class Client {
        static volatile int bits;

        private Client() {
        }

        /** Stilleveen has its own song back (r1_8 done). */
        public static boolean zingt() {
            return (bits & Z11LevenPayload.ZINGT) != 0;
        }

        public static boolean radio() {
            return (bits & Z11LevenPayload.RADIO) != 0;
        }
    }
}
