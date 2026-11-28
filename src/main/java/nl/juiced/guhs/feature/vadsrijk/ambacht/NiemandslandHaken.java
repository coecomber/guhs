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
 * <p>Anchors: the land slice publishes the no-man's-land spots ({@code guhs_vw_tools/NIEMANDSLAND.md}); the coordinates below are its
 * final ones (plus a few anchors of our own) (checked against the real map tiles: VadsrijkAmbachtTegelGameTests). {@link AmbachtPlekken#plek}
 * resolves every {@code nl_} POI here.
 */
public final class NiemandslandHaken {
    /** POI id -> anchor (stand height at the ground / the water surface). */
    static final Map<String, BlockPos> PLEKKEN = new LinkedHashMap<>();

    static {
        // the land slice's final spots (guhs_vw_tools/NIEMANDSLAND.md, 2026-11-28; y = stand y / the water surface)
        PLEKKEN.put("nl_vissersplek_stek", new BlockPos(4008, 62, -1428));   // the water in front of the fisher's jetty
        PLEKKEN.put("nl_brugwachter", new BlockPos(3890, 66, -1361));   // the bridge-keeper's porch, De Vadsstroombrug
        PLEKKEN.put("nl_bloemenweide", new BlockPos(3760, 66, -1505));   // the picnic blanket in the flower meadow
        PLEKKEN.put("nl_bloemenweide_bijenkorf", new BlockPos(3767, 66, -1511));   // the beehive post
        PLEKKEN.put("nl_uitkijktoren", new BlockPos(4150, 67, -1300));   // the door of the ruined lookout tower
        // our own anchors (no building there)
        PLEKKEN.put("nl_amb_karoever", new BlockPos(4300, 62, -1455));   // the river bank below the overturned cart
        PLEKKEN.put("nl_amb_rivierbocht", new BlockPos(3660, 62, -1448));   // the south bank of a wide river bend west of the bridge
        PLEKKEN.put("nl_amb_bosrand", new BlockPos(4096, 66, -1568));   // the first trees before Vadswatt's fields
    }

    /** One group: id, kind, POI, spots, radius, the zone it counts for (6 or 7), its own level (1.11). */
    public record Plek(String id, NodeSoort soort, String poi, int aantal, int straal, int zone, int level) {
    }

    public static final List<Plek> GROEPEN = List.of(
            // fishing in De Vadsstroom
            new Plek("nl_vis_vissersplek", NodeSoort.VIS, "nl_vissersplek_stek", 5, 28, 7, 61),
            new Plek("nl_vis_brug", NodeSoort.VIS, "nl_brugwachter", 5, 28, 6, 55),
            new Plek("nl_vis_rivierbocht", NodeSoort.VIS, "nl_amb_rivierbocht", 4, 24, 7, 70),
            new Plek("nl_vis_kar", NodeSoort.VIS, "nl_amb_karoever", 4, 28, 7, 73),
            // gathering along the roads
            new Plek("nl_pluk_bloemenweide", NodeSoort.KRUID, "nl_bloemenweide", 5, 28, 7, 68),
            new Plek("nl_pluk_uitkijk", NodeSoort.KRUID, "nl_uitkijktoren", 5, 28, 6, 58),
            new Plek("nl_hout_bosrand", NodeSoort.HOUT, "nl_amb_bosrand", 4, 32, 7, 70),
            // (copper/star-gold veins in the hill round the lookout tower; NOT near the hidden paradise tunnel at ~4447, -1399)
            new Plek("nl_mijn_steenheuvel", NodeSoort.ERTS, "nl_uitkijktoren", 5, 24, 6, 66));
    /** The bee meadows: group id -> {POI, zone, own level (1.11)}; the honey is the zone's. */
    public static final Map<String, String[]> KORVEN = Map.of(
            "nl_korf_bloemenweide", new String[] {"nl_bloemenweide_bijenkorf", "7", "60"},
            "nl_korf_uitkijk", new String[] {"nl_uitkijktoren", "6", "48"});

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
            AmbachtPlekken.groep(p.id(), p.zone(), p.poi(), p.soort(), p.zone(), p.aantal(), p.straal(),
                    p.soort() == NodeSoort.ERTS ? AmbachtPlekken.Zoek.KOPER : p.soort().zoek, AmbachtPlekken.LEEG_MIN, AmbachtPlekken.LEEG_MAX);
            AmbachtPlekken.zetLevel(p.id(), p.level());
        }
        KORVEN.entrySet().stream().sorted(Map.Entry.comparingByKey()).forEach(e -> {
            int zone = Integer.parseInt(e.getValue()[1]);
            AmbachtPlekken.korfGroep(e.getKey(), zone, e.getValue()[0], zone, zone == 7 ? "molenhoning" : Zone6Haken.HONING, 4, 32);
            AmbachtPlekken.zetLevel(e.getKey(), Integer.parseInt(e.getValue()[2]));
        });
    }

    /** A no-man's-land POI (null: unknown). */
    @Nullable
    public static BlockPos plek(String id) {
        return PLEKKEN.get(id);
    }
}
