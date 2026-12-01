package nl.juiced.guhs.feature.vadsrijk.ambacht;

import java.util.List;
import java.util.Map;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import nl.juiced.guhs.feature.vadsrijk.zone8.wereld.Z8WereldPlekken;

/**
 * Zone 8 Het Ridderrijk: its gathering spots, as data + registrations through the public API (example: {@link Zone7Haken}). Level 60-80,
 * the materials of T6 and T7 (no T8, no boss core of its own: zone 8's bosses drop the Raderkern; the cap stays 80), zone number 8
 * (Het Piep Paradijs is {@link PiepHaken#ZONE}: nothing is shared). Never inside a town (the four castles, the tournament field, De
 * Driesprong) and never near the round trip of the moving swans (VadsrijkAmbachtTegelGameTests.zone8PlekkenOpEchteTegels checks all of it on the
 * real tiles). The teachers ({@code z8_leermeester_*}) stand in De Driesprong: verhaal's Z8VerhaalRegistry hooks their workshops and
 * {@link Zone7Haken#werkplaats} lets them work T7. Group names: {@code vadsrijk.ambacht.groep.<id>} (tools/features/vadsrijk_z8leven.py).
 */
public final class Zone8Haken {
    public static final int ZONE = 8;

    /** One gathering group: id, spot kind, spot of zone 8 ({@link #plek}), tier of its materials, spots, radius, its own level. */
    public record Plek(String id, NodeSoort soort, String poi, int tier, int aantal, int straal, int level) {
    }

    /** Anchors of the groups that have no spot of their own in Z8WereldPlekken (natural cliffs, the middle of the wood). */
    private static final Map<String, BlockPos> EIGEN = Map.of(
            "z8_amb_valkenklif", new BlockPos(5419, 88, -786),
            "z8_amb_westklif", new BlockPos(4690, 90, -63),
            "z8_amb_oostklif", new BlockPos(4996, 72, -26),
            "z8_amb_hertenbos", new BlockPos(4877, 75, -553));

    public static final List<Plek> PLEKKEN = List.of(
            // ore: the sea cliffs on both sides of De Berenburcht, the Valkenklif, the Grensheuvel's hillside
            new Plek("z8_mijn_westklif", NodeSoort.ERTS, "z8_amb_westklif", 6, 6, 36, 62),
            new Plek("z8_mijn_oostklif", NodeSoort.ERTS, "z8_amb_oostklif", 7, 6, 34, 68),
            new Plek("z8_mijn_valkenklif", NodeSoort.ERTS, "z8_amb_valkenklif", 7, 6, 36, 74),
            new Plek("z8_mijn_grensheuvel", NodeSoort.ERTS, "z8_grensheuvel", 7, 6, 30, 79),
            // wood: the Hertenbos (the edge, the thick middle, round the lantern chapel) and the Jachtbos
            new Plek("z8_hout_boomhut", NodeSoort.HOUT, "z8_post_boomhut_landing", 7, 6, 40, 61),
            new Plek("z8_hout_hertenbos", NodeSoort.HOUT, "z8_amb_hertenbos", 7, 8, 40, 66),
            new Plek("z8_hout_kapel", NodeSoort.HOUT, "z8_post_kapel", 7, 6, 36, 71),
            new Plek("z8_hout_jachtbos", NodeSoort.HOUT, "z8_jachtbos", 7, 8, 44, 77),
            // herbs: the edges of the fields, the tea garden, the hunting wood, the (much too neat) Dassenland
            new Plek("z8_pluk_akkers", NodeSoort.KRUID, "z8_akkers", 6, 8, 36, 60),
            new Plek("z8_pluk_thee", NodeSoort.KRUID, "z8_post_thee_bewoner", 7, 6, 28, 67),
            new Plek("z8_pluk_jachtbos", NodeSoort.KRUID, "z8_jachtbos", 7, 6, 30, 73),
            new Plek("z8_pluk_dassenland", NodeSoort.KRUID, "z8_post_schildwacht", 7, 6, 36, 80),
            // fish: the beach, the Zijdebeek (toll bridge, mouth), the Zwanenmeer away from the swans' round trip
            new Plek("z8_vis_strand", NodeSoort.VIS, "z8_strand", 6, 6, 40, 60),
            new Plek("z8_vis_tolbrug", NodeSoort.VIS, "z8_post_tol", 7, 5, 40, 65),
            new Plek("z8_vis_thee", NodeSoort.VIS, "z8_post_thee_kopje", 7, 6, 28, 70),
            new Plek("z8_vis_riviermond", NodeSoort.VIS, "z8_riviermond", 7, 6, 36, 75),
            new Plek("z8_vis_botenhuis", NodeSoort.VIS, "z8_post_boot", 7, 5, 32, 78));

    /** The two bee meadows: group id -> {spot, honey (an existing T7 kind), own level}. */
    public static final Map<String, String[]> KORVEN = Map.of(
            "z8_korf_honingschuur", new String[] {"z8_post_honing_bewoner", "molenhoning", "63"},
            "z8_korf_wachttoren", new String[] {"z8_post_wacht", "dakhoning", "72"});

    private static boolean klaar;

    private Zone8Haken() {
    }

    /** A spot of zone 8's crafts: an own anchor, else Z8WereldPlekken (AmbachtPlekken.plek, zone 8). */
    @Nullable
    public static BlockPos plek(String id) {
        BlockPos b = EIGEN.get(id);
        return b != null ? b : Z8WereldPlekken.plek(id);
    }

    /** Once, at registration (AmbachtVerhaal). */
    static synchronized void registreer() {
        if (klaar) {
            return;
        }
        klaar = true;
        for (Plek p : PLEKKEN) {
            AmbachtPlekken.groep(p.id(), ZONE, p.poi(), p.soort(), p.tier(), p.aantal(), p.straal(),
                    p.id().equals("z8_mijn_grensheuvel") ? AmbachtPlekken.Zoek.KOPER : p.soort().zoek, AmbachtPlekken.LEEG_MIN, AmbachtPlekken.LEEG_MAX);
            AmbachtPlekken.zetLevel(p.id(), p.level());
        }
        KORVEN.entrySet().stream().sorted(Map.Entry.comparingByKey()).forEach(e -> {
            AmbachtPlekken.korfGroep(e.getKey(), ZONE, e.getValue()[0], 7, e.getValue()[1], 4, 32);
            AmbachtPlekken.zetLevel(e.getKey(), Integer.parseInt(e.getValue()[2]));
        });
    }
}
