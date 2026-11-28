package nl.juiced.guhs.feature.vadsrijk.ambacht;

import java.util.List;
import java.util.Map;

import net.minecraft.server.MinecraftServer;
import nl.juiced.guhs.feature.vadsrijk.npc.QuestMotor;
import nl.juiced.guhs.feature.vadsrijk.zone7.wereld.Z7WereldPlekken;
import nl.juiced.guhs.feature.vadsrijk.zonepoort.ZonePoort;

/**
 * Z7-ambacht: tier T7 of the crafts lives in zone 7, Vadswatt (VASTELAND_REVAMP "Zone 7" + Ronde 18; T7 from ambacht level 56, the
 * cap 70 while zone 7 is open). Everything of the crafts that lives in zone 7, as data + registrations through the public API
 * ({@link AmbachtPlekken#groep}/{@link AmbachtPlekken#korfGroep}), so the zone-7 story/world slices never meet it:
 * <ul>
 *   <li>the T7 materials ({@link #MATERIALEN}: registered in {@link Materialen}, names in tools/features/vadsrijk_ambacht_t7.py), the
 *   honeys {@link #HONING} and the boss core {@link #KERN} (in {@code Materialen.KERNEN}; every zone-7 boss drops it, 5 splinters make
 *   one);</li>
 *   <li>the gathering groups ({@link #PLEKKEN}): green copper veins at the Kopermijn (entrance + the first hall), on the Weerheuvel and
 *   in the craters by the zeppelin wreck; steam oaks at the Wortelhoeve, the windpark and the north road; roof mint in the Hoogkas, the
 *   Bloemenhof square and the academy's test garden, polishing cotton at the Pluishoeve; fish in the Binnenhaven, at the Sluis, the
 *   Noordhaven quays, the west moat by the Kadepoortje and the Vadsschroef reservoir; bees on the roof gardens round the
 *   Bloementoren and in the flower meadow of the Knabbelhoeve;</li>
 *   <li>the workshops are the zone-7 teachers of the verhaal slice ({@code z7_leermeester_*}, by string): this class hooks their talk
 *   options ({@link #koppel}) and T7 recipes are made only there ({@link Werkplaats#magHier}).</li>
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

    /** One gathering group: id, spot kind, POI of zone 7 (Z7WereldPlekken), spots, radius. */
    public record Plek(String id, NodeSoort soort, String poi, int aantal, int straal) {
    }

    /** The gathering groups of zone 7 (T7, the default 60-120 s respawn). */
    public static final List<Plek> PLEKKEN = List.of(
            // ore: green copper veins (vadskoper) at the Kopermijn, the Weerheuvel and the test field's craters
            // (the first hall of the mine has the rock; by the entrance the veins sit in the hillside)
            new Plek("z7_mijn_kopermijn", NodeSoort.ERTS, "kopermijn_kamer", 8, 30),
            new Plek("z7_mijn_mijnkamer", NodeSoort.ERTS, "kopermijn_ingang", 6, 30),
            new Plek("z7_mijn_weerheuvel", NodeSoort.ERTS, "weerheuvel", 6, 30),
            new Plek("z7_mijn_proefveld", NodeSoort.ERTS, "zeppelinwrak", 6, 36),
            // wood: steam oaks (and their grease resin) on the platteland
            new Plek("z7_hout_wortelhoeve", NodeSoort.HOUT, "wortelhoeve", 8, 44),
            new Plek("z7_hout_windpark", NodeSoort.HOUT, "knabbelhoeve", 8, 44),   // (the windpark itself is bare hillside)
            new Plek("z7_hout_noordweg", NodeSoort.HOUT, "kampvuur_noordweg", 6, 40),
            // herbs: roof mint in the greenhouses and gardens, polishing cotton at the hoeves
            new Plek("z7_pluk_hoogkas", NodeSoort.KRUID, "hoogkas", 6, 24),
            new Plek("z7_pluk_bloemenhof", NodeSoort.KRUID, "plein_bloemenhof", 6, 28),
            new Plek("z7_pluk_pluishoeve", NodeSoort.KRUID, "pluishoeve", 8, 36),
            new Plek("z7_pluk_proeftuin", NodeSoort.KRUID, "academie_proeftuin", 5, 20),
            // fish: the harbours, the lock, the moat
            new Plek("z7_vis_binnenhaven", NodeSoort.VIS, "binnenhaven", 6, 28),
            new Plek("z7_vis_sluis", NodeSoort.VIS, "sluis", 5, 28),
            new Plek("z7_vis_noordhaven", NodeSoort.VIS, "noordhaven", 6, 40),
            new Plek("z7_vis_gracht", NodeSoort.VIS, "kadepoortje", 6, 36),   // (the west moat by the quay gate)
            new Plek("z7_vis_reservoir", NodeSoort.VIS, "vadsschroef_reservoir", 4, 24));
    /** The bee meadows of zone 7: group id -> {POI, honey}. */
    public static final Map<String, String[]> KORVEN = Map.of(
            "z7_korf_daktuinen", new String[] {"bloementoren", "dakhoning"},
            "z7_korf_molens", new String[] {"knabbelhoeve", "molenhoning"});

    /** The zone-7 teachers (verhaal's NPC ids) -> the workshop they open (naaien = Smeden, brouwen = Koken, like zones 5/6). */
    static final Map<String, Ambacht> LEERMEESTERS = Map.of("z7_leermeester_smeden", Ambacht.SMEDEN, "z7_leermeester_naaien", Ambacht.SMEDEN,
            "z7_leermeester_koken", Ambacht.KOKEN, "z7_leermeester_brouwen", Ambacht.KOKEN);
    static final String IMKER = "z7_leermeester_imkeren";

    private static boolean klaar;

    private Zone7Haken() {
    }

    /** Adds the zone-7 gathering groups and the teacher options (once, at registration, before players join). */
    static synchronized void registreer() {
        if (klaar) {
            return;
        }
        klaar = true;
        for (Plek p : PLEKKEN) {
            AmbachtPlekken.groep(p.id(), 7, p.poi(), p.soort(), TIER, p.aantal(), p.straal(), AmbachtPlekken.LEEG_MIN, AmbachtPlekken.LEEG_MAX);
        }
        KORVEN.entrySet().stream().sorted(Map.Entry.comparingByKey())
                .forEach(e -> AmbachtPlekken.korfGroep(e.getKey(), 7, e.getValue()[0], TIER, e.getValue()[1], 4, 36));
        koppel();
        nl.juiced.guhs.world.TikWacht.post("Zone7Haken.zones", e -> tik(e.getServer()));
    }

    /** The teachers' talk options (by string: the NPCs are the verhaal slice's; nothing happens while they do not exist). */
    static void koppel() {
        LEERMEESTERS.forEach((npc, a) -> optie(npc, new QuestMotor.ExtraOptie("vadsrijk.ambacht.optie.werk", p -> true,
                p -> AmbachtSchermen.werkplaats(p, a, npc))));
        optie(IMKER, new QuestMotor.ExtraOptie("vadsrijk.ambacht.optie.boek", p -> true, p -> AmbachtSchermen.boek(p, "recepten", Ambacht.VERZAMELEN)));
    }

    private static void optie(String npc, QuestMotor.ExtraOptie o) {
        QuestMotor.EXTRA.computeIfAbsent(npc, k -> new java.util.concurrent.CopyOnWriteArrayList<>()).add(o);
    }

    /** Every 5 s: the open tier and the cap follow the zone gate ({@code /guhs vadsrijk zones open <n>} works at once). */
    static void tik(MinecraftServer server) {
        if (server.getTickCount() % 100 == 17) {
            AmbachtXp.zones(ZonePoort.open());
        }
    }

    /** Is this one of the zone-7 workshops (the teachers in Vadswatt)? */
    public static boolean werkplaats(String npc) {
        return npc.startsWith("z7_leermeester");
    }

    /** Is this point in zone 7 (its tile box)? */
    public static boolean inZone7(double x, double z) {
        return Z7WereldPlekken.inTegels(x, z);
    }

    /** Is this a zone-7 boss by its entity type path ({@code vr_z7_baas_*}, {@code vr_z7kerker_*}, {@code vr_z7raid_*}, ...)? */
    public static boolean zone7Baas(String typePad) {
        return typePad.startsWith("vr_z7");
    }
}
