package nl.juiced.guhs.feature.vadsrijk.ambacht;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;

/**
 * Ronde 19 (ambacht): ambacht spots in the no-man's-land between Het Zijdeland (zone 6) and Vadswatt (zone 7): gathering along the
 * roads, fishing in De Vadsstroom (the fisher's jetty, under the big bridge, the river bends), bee meadows (the flower meadow, by the
 * ruined lookout tower). Every group counts for the NEAREST zone's ambacht: its zone and tier are that zone's (T6 near the Zijdeland,
 * T7 near Vadswatt), its honey that zone's honey.
 * <p>Anchors: the land slice publishes the no-man's-land spots ({@code guhs_vw_tools/NIEMANDSLAND.md}); until those are merged the
 * fixed coordinates below are used (checked against the real map tiles: VadsrijkAmbachtTegelGameTests). {@link AmbachtPlekken#plek}
 * resolves every {@code nl_} POI here.
 */
public final class NiemandslandHaken {
    /** POI id -> anchor (stand height at the ground / the water surface). */
    static final Map<String, BlockPos> PLEKKEN = new LinkedHashMap<>();

    static {
        PLEKKEN.put("nl_vissersplek", new BlockPos(4000, 62, -1428));   // the fisher's jetty at De Vadsstroom
        PLEKKEN.put("nl_brugwachter", new BlockPos(3905, 62, -1362));   // the bridge-keeper's cottage, the big bridge
        PLEKKEN.put("nl_bloemenweide", new BlockPos(3760, 65, -1505));   // the flower meadow (beehive, picnic)
        PLEKKEN.put("nl_uitkijktoren", new BlockPos(4150, 65, -1300));   // the ruined lookout tower
        PLEKKEN.put("nl_omgevallen_kar", new BlockPos(4300, 62, -1455));   // the overturned cart by the river
        PLEKKEN.put("nl_amb_rivierbocht", new BlockPos(3648, 62, -1408));   // a wide river bend west of the bridge
        PLEKKEN.put("nl_amb_bosrand", new BlockPos(4096, 66, -1568));   // the first trees before Vadswatt's fields
        PLEKKEN.put("nl_amb_steenheuvel", new BlockPos(4448, 70, -1408));   // a rocky hill east of the river
        PLEKKEN.put("nl_amb_zijdeheuvel", new BlockPos(3904, 66, -1172));   // the rocky edge where the desert ends
    }

    /** One group: id, kind, POI, spots, radius, the zone it counts for (6 or 7). */
    public record Plek(String id, NodeSoort soort, String poi, int aantal, int straal, int zone) {
    }

    public static final List<Plek> GROEPEN = List.of(
            // fishing in De Vadsstroom
            new Plek("nl_vis_vissersplek", NodeSoort.VIS, "nl_vissersplek", 5, 28, 7),
            new Plek("nl_vis_brug", NodeSoort.VIS, "nl_brugwachter", 5, 28, 6),
            new Plek("nl_vis_rivierbocht", NodeSoort.VIS, "nl_amb_rivierbocht", 4, 24, 7),
            new Plek("nl_vis_kar", NodeSoort.VIS, "nl_omgevallen_kar", 4, 28, 7),
            // gathering along the roads
            new Plek("nl_pluk_bloemenweide", NodeSoort.KRUID, "nl_bloemenweide", 5, 28, 7),
            new Plek("nl_pluk_uitkijk", NodeSoort.KRUID, "nl_uitkijktoren", 5, 28, 6),
            new Plek("nl_hout_bosrand", NodeSoort.HOUT, "nl_amb_bosrand", 4, 32, 7),
            new Plek("nl_mijn_steenheuvel", NodeSoort.ERTS, "nl_amb_steenheuvel", 5, 24, 7),
            new Plek("nl_mijn_zijdeheuvel", NodeSoort.ERTS, "nl_amb_zijdeheuvel", 5, 24, 6));
    /** The bee meadows: group id -> {POI, zone}; the honey is the zone's. */
    public static final Map<String, String[]> KORVEN = Map.of(
            "nl_korf_bloemenweide", new String[] {"nl_bloemenweide", "7"},
            "nl_korf_uitkijk", new String[] {"nl_uitkijktoren", "6"});

    private static boolean klaar;

    private NiemandslandHaken() {
    }

    /** Adds the no-man's-land groups (once, at registration). */
    static synchronized void registreer() {
        if (klaar) {
            return;
        }
        klaar = true;
        for (Plek p : GROEPEN) {
            AmbachtPlekken.groep(p.id(), p.zone(), p.poi(), p.soort(), p.zone(), p.aantal(), p.straal(), AmbachtPlekken.LEEG_MIN,
                    AmbachtPlekken.LEEG_MAX);
        }
        KORVEN.entrySet().stream().sorted(Map.Entry.comparingByKey()).forEach(e -> {
            int zone = Integer.parseInt(e.getValue()[1]);
            AmbachtPlekken.korfGroep(e.getKey(), zone, e.getValue()[0], zone, zone == 7 ? "molenhoning" : Zone6Haken.HONING, 4, 32);
        });
    }

    /** A no-man's-land POI (null: unknown). */
    @Nullable
    public static BlockPos plek(String id) {
        return PLEKKEN.get(id);
    }
}
