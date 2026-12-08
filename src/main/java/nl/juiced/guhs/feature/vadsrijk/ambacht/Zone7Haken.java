package nl.juiced.guhs.feature.vadsrijk.ambacht;

import java.util.List;
import java.util.Map;

import net.minecraft.server.MinecraftServer;
import nl.juiced.guhs.feature.vadsrijk.zone7.wereld.Z7WereldPlekken;
import nl.juiced.guhs.feature.vadsrijk.zonepoort.ZonePoort;

/**
 * Z7-ambacht: tier T7 of the crafts lives in zone 7, Vadswatt (VASTELAND_REVAMP "Zone 7" + Ronde 18; T7 from ambacht level 56, the
 * cap 80 while zone 7 is open). Everything of the crafts that lives in zone 7, as data + registrations through the public API
 * ({@link AmbachtPlekken#groep}/{@link AmbachtPlekken#korfGroep}), so the zone-7 story/world slices never meet it:
 * <ul>
 *   <li>the T7 materials ({@link #MATERIALEN}: registered in {@link Materialen}, names in tools/features/vadsrijk_ambacht_t7.py), the
 *   honeys {@link #HONING} and the boss core {@link #KERN} (in {@code Materialen.KERNEN}; every zone-7 boss drops it, 5 splinters make
 *   one);</li>
 *   <li>the gathering groups ({@link #PLEKKEN}): green copper veins at the Kopermijn (entrance + the deep hall), on the Weerheuvel and
 *   in the craters by the zeppelin wreck; steam oaks at the Wortelhoeve, the windpark and the north road; roof mint in the Hoogkas, the
 *   Bloemenhof square and the academy's test garden, polishing cotton at the Pluishoeve; fish in the Binnenhaven, at the Sluis, the
 *   Noordhaven quays, the west moat by the Kadepoortje and the Vadsschroef reservoir; bees on the roof gardens round the
 *   Bloementoren and in the flower meadow of the Knabbelhoeve;</li>
 *   <li>the workshops are the zone-7 teachers of the verhaal slice ({@code z7_leermeester_*}; verhaal's Z7VerhaalRegistry hooks
 *   their Werkplaats/Ambachtenboek options, like zone 6) and T7 recipes are made only there ({@link Werkplaats#magHier}).</li>
 * </ul>
 * Live safety: zone 7 is closed on live ({@code openZones 6}); {@link AmbachtXp#zones} keeps T7 shut and the cap at 60 until it opens,
 * and the zone-7 spots/orders only show to players who have been in zone 7. Group names: {@code vadsrijk.ambacht.groep.<id>}.
 */
public final class Zone7Haken {
    /** The level cap with zone 7 open. */
    public static final int CAP = AmbachtXp.CAP_ZONE7;
    public static final int TIER = 7;
    /** The Maatwerk gear level of T7 (zone 7 runs lv 62-70). */
    public static final int GEAR_LEVEL = 68;
    /** The T7 materials (Materialen: ore, wood + resin, herb + fibre, three fish). */
    public static final List<String> MATERIALEN = List.of("vadskoper", "stoomeikhout", "smeerhars", "dakmunt", "poetskatoen", "koperbaars",
            "gloeipaling", "stoommeerval");
    /** The zone's honey kinds: the roof gardens and the windmills of the hoeves. */
    public static final List<String> HONING = List.of("dakhoning", "molenhoning");
    /** The boss core of zone 7 (Meesterwerk T7). */
    public static final String KERN = "raderkern";

    /** One gathering group: id, spot kind, POI of zone 7 (Z7WereldPlekken), spots, radius, its own level (1.11). */
    public record Plek(String id, NodeSoort soort, String poi, int aantal, int straal, int level) {
    }

    /**
     * The gathering groups of zone 7 (T7, the default 60-120 s respawn). 1.11: every group has its own level: 46-60 round the city (the
     * story's copper and grease resin at 48), 64-76 further out, 77-80 at the zeppelin craters and deep in the Kopermijn.
     */
    public static final List<Plek> PLEKKEN = List.of(
            // ore: green copper veins (vadskoper) at the Kopermijn, the Weerheuvel and the test field's craters
            // (the hall of the mine has the rock; by the entrance the veins sit in the hillside)
            new Plek("z7_mijn_kopermijn", NodeSoort.ERTS, "kopermijn_kamer", 8, 30, 80),
            new Plek("z7_mijn_mijnkamer", NodeSoort.ERTS, "kopermijn_ingang", 6, 30, 48),
            new Plek("z7_mijn_weerheuvel", NodeSoort.ERTS, "weerheuvel", 6, 30, 58),
            new Plek("z7_mijn_proefveld", NodeSoort.ERTS, "zeppelinwrak", 6, 36, 77),
            // wood: steam oaks (and their grease resin) on the platteland
            new Plek("z7_hout_wortelhoeve", NodeSoort.HOUT, "wortelhoeve", 8, 44, 48),
            new Plek("z7_hout_windpark", NodeSoort.HOUT, "knabbelhoeve", 8, 44, 60),   // (the windpark itself is bare hillside)
            new Plek("z7_hout_noordweg", NodeSoort.HOUT, "kampvuur_noordweg", 6, 40, 72),
            // herbs: roof mint in the greenhouses and gardens, polishing cotton at the hoeves
            // (Ronde 19 audit: the Hoogkas and the Bloemenhof are paved/indoors on the real tiles: their herbs grow at the hoeves now)
            new Plek("z7_pluk_hoogkas", NodeSoort.KRUID, "knabbelhoeve", 6, 24, 54),
            new Plek("z7_pluk_bloemenhof", NodeSoort.KRUID, "wortelhoeve", 6, 28, 50),
            new Plek("z7_pluk_pluishoeve", NodeSoort.KRUID, "pluishoeve", 8, 36, 64),
            new Plek("z7_pluk_proeftuin", NodeSoort.KRUID, "academie_proeftuin", 5, 20, 74),
            // fish: the harbours, the lock, the moat
            new Plek("z7_vis_binnenhaven", NodeSoort.VIS, "binnenhaven", 6, 28, 46),
            new Plek("z7_vis_sluis", NodeSoort.VIS, "sluis", 5, 28, 52),
            new Plek("z7_vis_noordhaven", NodeSoort.VIS, "noordhaven", 6, 40, 76),
            new Plek("z7_vis_gracht", NodeSoort.VIS, "kadepoortje", 6, 36, 58),   // (the west moat by the quay gate)
            new Plek("z7_vis_reservoir", NodeSoort.VIS, "vadsschroef_reservoir", 4, 24, 67));
    /** The bee meadows of zone 7: group id -> {POI, honey, own level (1.11)}. */
    public static final Map<String, String[]> KORVEN = Map.of(
            "z7_korf_daktuinen", new String[] {"bloementoren", "dakhoning", "54"},
            "z7_korf_molens", new String[] {"knabbelhoeve", "molenhoning", "66"});


    private static boolean klaar;

    private Zone7Haken() {
    }

    /** Adds the zone-7 gathering groups and the teacher options (once, at registration, before players join). */
    static synchronized void registreer() {
        if (klaar) {
            return;
        }
        klaar = true;
        for (Plek p : PLEKKEN) {   // (Ronde 19: copper veins with Zoek.KOPER, see there)
            AmbachtPlekken.groep(p.id(), 7, p.poi(), p.soort(), TIER, p.aantal(), p.straal(),
                    p.soort() == NodeSoort.ERTS ? AmbachtPlekken.Zoek.KOPER : p.soort().zoek, AmbachtPlekken.LEEG_MIN, AmbachtPlekken.LEEG_MAX);
            AmbachtPlekken.zetLevel(p.id(), p.level());
        }
        KORVEN.entrySet().stream().sorted(Map.Entry.comparingByKey()).forEach(e -> {
            AmbachtPlekken.korfGroep(e.getKey(), 7, e.getValue()[0], TIER, e.getValue()[1], 4, 36);
            AmbachtPlekken.zetLevel(e.getKey(), Integer.parseInt(e.getValue()[2]));
        });
        nl.juiced.guhs.world.TikWacht.post("Zone7Haken.zones", e -> tik(e.getServer()));
        // (1.11: also at once when the server has started: nobody logs in under the other cap)
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.server.ServerStartedEvent e) -> AmbachtXp.zones(ZonePoort.open()));
    }

    /** Every 5 s: the open tier and the cap follow the zone gate ({@code /guhs vadsrijk zones open <n>} works at once). */
    static void tik(MinecraftServer server) {
        if (server.getTickCount() % 100 == 17) {
            AmbachtXp.zones(ZonePoort.open());
        }
    }

    /** Is this one of the zone-7 workshops (the teachers in Vadswatt)? */
    public static boolean werkplaats(String npc) {
        return npc.startsWith("z7_leermeester") || npc.startsWith("z8_leermeester")   // z8: the teachers of De Driesprong work T7 too
                || npc.startsWith("z9_leermeester")   // z9: and those of De Boekenlegger
                || npc.startsWith("zone10_leermeester")   // z10: and those of Onderdak
                || npc.startsWith("zone11_leermeester");   // z11: and those of De Kaarskelder / Kamp Lekke Buis
    }

    /** Is this point in zone 7 (its tile box)? */
    public static boolean inZone7(double x, double z) {
        return Z7WereldPlekken.inTegels(x, z);
    }

    /** Is this a zone-7 boss by its entity type path ({@code vr_z7_baas_*}, {@code vr_z7kerker_*}, {@code vr_z7raid_*}, ...)? */
    public static boolean zone7Baas(String typePad) {
        return typePad.startsWith("vr_z7") || typePad.startsWith("vr_z8") || typePad.startsWith("vr_z9")
                || typePad.startsWith("vr_zone10") || typePad.startsWith("vr_zone11");   // z8, z9, z10, z11: also zones 8-11 (the Raderkern)
    }
}
