package nl.juiced.guhs.feature.vadsrijk.ambacht;

import java.util.List;
import java.util.Map;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import nl.juiced.guhs.feature.vadsrijk.zone9.wereld.Z9Blokken;
import nl.juiced.guhs.feature.vadsrijk.zone9.wereld.Z9WereldPlekken;
import nl.juiced.guhs.feature.vadsrijk.zonepoort.ZonePoort;

/**
 * Zone 9 Het Opengeslagen Boek: its gathering spots (VERHAAL9 6.4), as data + registrations through the public API (example:
 * {@link Zone8Haken}). Level 60-80, the materials of T6 and T7 (no T8, no boss core of its own, cap 80), zone number 9.
 * <p>The spots never lie inside a tale's circle, in De Boekenlegger, on a letter, the ribbon or a path: {@link #mag} is the
 * {@link PlekWereld#REGELS rule} of every group here. The teachers are Boekbinder Garen (Smeden) and Waardin Leeslamp (Koken) in De
 * Boekenlegger (verhaal's Z9VerhaalRegistry; {@link Zone7Haken#werkplaats} lets them work T7). The zone's recipes:
 * {@link Recepten} {@code post_z9_*} and the three of {@link #RECEPTEN}. Group names:
 * {@code vadsrijk.ambacht.groep.<id>} (tools/features/vadsrijk_z9leven.py).
 */
public final class Zone9Haken {
    public static final int ZONE = 9;
    /** No spot this close to a tale's circle, or inside De Boekenlegger + this. */
    public static final int MARGE = 2;
    /** A spot lies at most this much higher or lower than its anchor (not down a cliff, not on a roof). */
    static final int HOOGTE = 14;

    /** One gathering group: id, spot kind, spot of zone 9 ({@link #plek}), tier of its materials, spots, radius, its own level. */
    public record Plek(String id, NodeSoort soort, String poi, int tier, int aantal, int straal, int level) {
    }

    /** Anchors of the groups that have no spot of their own in Z9WereldPlekken. */
    private static final Map<String, BlockPos> EIGEN = Map.of(
            "z9_amb_kruin", new BlockPos(5838, 94, -1290),
            "z9_amb_haag", new BlockPos(5752, 96, -1072),
            "z9_amb_bijenbomen", new BlockPos(5806, 104, -1190));

    public static final List<Plek> PLEKKEN = List.of(
            // herbs: paper grass on the crest of the left page, water mint in the fold, ink flowers by the pot, rose hips by the thorn hedge
            new Plek("z9_pluk_kruin", NodeSoort.KRUID, "z9_amb_kruin", 6, 8, 34, 60),
            new Plek("z9_pluk_vouw", NodeSoort.KRUID, "z9_brug_1", 7, 6, 36, 64),
            new Plek("z9_pluk_inkt", NodeSoort.KRUID, "z9_inktpot", 7, 7, 38, 70),
            new Plek("z9_pluk_haag", NodeSoort.KRUID, "z9_amb_haag", 7, 6, 26, 76),
            // gold leaf: scraped off the golden corners of the cover
            new Plek("z9_goud_noordwest", NodeSoort.ERTS, "z9_bladgoud_1", 7, 3, 10, 80),
            new Plek("z9_goud_zuidwest", NodeSoort.ERTS, "z9_bladgoud_2", 7, 3, 10, 80),
            new Plek("z9_goud_zuidoost", NodeSoort.ERTS, "z9_bladgoud_3", 7, 3, 10, 80),
            // fish: the Zijdebeek at bridge 3, the channel of the ugly guh's bay (outside the bay), bridge 2, the ink stream
            new Plek("z9_vis_brug", NodeSoort.VIS, "z9_vis_brug3", 6, 5, 24, 60),
            new Plek("z9_vis_lelijk", NodeSoort.VIS, "z9_anker_09_kanaal", 7, 5, 20, 68),
            new Plek("z9_vis_beek", NodeSoort.VIS, "z9_vis_beek", 7, 5, 28, 72),
            new Plek("z9_vis_inkt", NodeSoort.VIS, "z9_vis_inkt", 7, 5, 30, 76));

    /** The two bee meadows: group id -> {spot, honey (an existing T7 kind), own level}. */
    public static final Map<String, String[]> KORVEN = Map.of(
            "z9_korf_bijenbomen", new String[] {"z9_amb_bijenbomen", "molenhoning", "64"},
            "z9_korf_kaft", new String[] {"z9_korf_kaft", "dakhoning", "74"});

    /** The zone's dishes and drink (the deco recipes are {@code post_z9_<Z9Sier id>}). */
    public static final List<String> RECEPTEN = List.of("honderdjaarpannenkoek", "neuzensoep", "zesuurthee");

    private static boolean klaar;

    private Zone9Haken() {
    }

    /** A spot of zone 9's crafts: an own anchor, else Z9WereldPlekken (AmbachtPlekken.plek, zone 9). */
    @Nullable
    public static BlockPos plek(String id) {
        BlockPos b = EIGEN.get(id);
        return b != null ? b : Z9WereldPlekken.plek(id);
    }

    /** May a spot be at x/z: outside every tale's circle and De Boekenlegger? */
    public static boolean mag(double x, double z) {
        if (Z9WereldPlekken.sprookje(x, z, MARGE) != null) {
            return false;
        }
        Z9WereldPlekken.Gebied g = Z9WereldPlekken.gebied(x, z);
        return g != null && !g.stad();
    }

    /** May this kind of spot have this floor (the block under it; fishing: any shore)? Never a letter, the ribbon, a path, a page edge or a roof. */
    static boolean vloer(NodeSoort s, BlockState onder) {
        return switch (s) {
            case VIS, DUIK -> true;
            case ERTS -> onder.is(Blocks.GOLD_BLOCK);
            default -> onder.is(Z9Blokken.PAPIERGRAS.get()) || onder.is(Blocks.GRASS_BLOCK) || onder.is(Blocks.MOSS_BLOCK);
        };
    }

    private static void regel(String id, NodeSoort soort, String poi) {
        PlekWereld.REGELS.put(id, (l, p, naast) -> {
            BlockPos a = plek(poi);
            return a != null && Math.abs(naast.getY()) <= HOOGTE && mag(a.getX() + naast.getX() + 0.5, a.getZ() + naast.getZ() + 0.5)
                    && vloer(soort, l.getBlockState(p.below()));
        });
    }

    /** Is this zone's row of the Plekken tab hidden now (zone 9 is closed on this server: the book is not there)? */
    static boolean verborgen(int zone) {
        return zone == ZONE && ZonePoort.open() < ZONE;
    }

    /** Once, at registration (AmbachtVerhaal). */
    static synchronized void registreer() {
        if (klaar) {
            return;
        }
        klaar = true;
        for (Plek p : PLEKKEN) {
            AmbachtPlekken.groep(p.id(), ZONE, p.poi(), p.soort(), p.tier(), p.aantal(), p.straal(), p.soort().zoek, AmbachtPlekken.LEEG_MIN, AmbachtPlekken.LEEG_MAX);
            AmbachtPlekken.zetLevel(p.id(), p.level());
            regel(p.id(), p.soort(), p.poi());
        }
        KORVEN.entrySet().stream().sorted(Map.Entry.comparingByKey()).forEach(e -> {
            AmbachtPlekken.korfGroep(e.getKey(), ZONE, e.getValue()[0], 7, e.getValue()[1], 4, e.getKey().equals("z9_korf_kaft") ? 30 : 24);
            AmbachtPlekken.zetLevel(e.getKey(), Integer.parseInt(e.getValue()[2]));
            regel(e.getKey(), NodeSoort.KORF, e.getValue()[0]);
        });
    }
}
