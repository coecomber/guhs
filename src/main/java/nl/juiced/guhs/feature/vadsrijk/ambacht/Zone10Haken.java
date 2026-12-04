package nl.juiced.guhs.feature.vadsrijk.ambacht;

import java.util.List;
import java.util.Map;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import nl.juiced.guhs.feature.vadsrijk.zone10.wereld.Z10WereldPlekken;
import nl.juiced.guhs.feature.vadsrijk.zonepoort.ZonePoort;

/**
 * Zone 10 De Holle Berg: its gathering spots (slice leven, BOUWPLAN10 3.3, BESLOTEN B1), as data + registrations through the public API
 * (example: {@link Zone9Haken}). Cap 80: level 60-80, the materials of T6 and T7 (no T8, no boss core of its own: the bosses give the
 * Raderkern), zone number 10 ({@code AmbachtPlekken.plek(10, id)} = {@link #plek}).
 * <ul>
 *   <li><b>Mijnen:</b> kristalerts on the 21 crystal veins of the Dieptal terraces (70, 82, 94; lv 64), glimerts round the amethyst buds of
 *   gallery 2-3 (lv 70), zingend erts in the old shafts by Schacht 13 (under a low rock roof, lv 78).</li>
 *   <li><b>Plukken:</b> steenwortels on terrace 46 of Dieptal (lv 60), glimzwammen in Het Zwammenwoud (lv 68), gloeimos on the four moss
 *   ledges of the Kathedraal (lv 74-78). <b>Houthakken:</b> zwamhout, the fallen stems in Het Zwammenwoud (lv 66).</li>
 *   <li><b>Vissen:</b> Het Vleermuizeneiland (lv 64; the smugglers' pier is a town, so not there), the lake by the woud (lv 72), under the
 *   waterfall (lv 80). <b>Imkeren:</b> the only spot outside: the hives at the foot (lv 62).</li>
 * </ul>
 * Rules ({@link #mag}, {@link PlekWereld#REGELS} for every group): never in a town, a boss arena or the dungeon; never on or beside a rail;
 * never on a terrace above or below the group's own ({@link #HOOGTE}); never on a story find, a Gelukssteentje or a npc's spot ({@link #VRIJ});
 * ore always on REAL rock ({@link PlekWereld#steen}), the crystal ores beside the amethyst they are cut from. Teachers: npc ids
 * {@code zone10_leermeester_*} (Zone7Haken.werkplaats). Group names: {@code vadsrijk.ambacht.groep.<id>} (tools/features/vadsrijk_zone10_leven.py).
 */
public final class Zone10Haken {
    public static final int ZONE = 10;
    /** A spot lies at most this much higher or lower than its anchor (on the anchor's own terrace or ledge). */
    static final int HOOGTE = 4;
    /** No spot this close (blocks) to a story find, a Gelukssteentje or another named spot of the hall. */
    static final int VRIJ = 2;

    /** How a group checks its spots, beyond the kind's own terrain search. */
    public enum Eis {
        /** natural floor, rock or soil (the herbs on bare rock: steenwortels). */
        GROND,
        /** real rock under it and amethyst beside it (the veins in the terrace walls, the buds of the gallery). */
        KRISTAL,
        /** real rock under it and a rock roof at most 4 above (the old shafts). */
        GANG,
        /** a moss ledge. */
        MOS,
        /** the kind's own search only (fishing, wood, hives). */
        EIGEN
    }

    /** One gathering group: id, spot kind, spot ({@link #plek}), tier, spots, radius, own level, extra rule, whole terrace (any height). */
    public record Plek(String id, NodeSoort soort, String poi, int tier, int aantal, int straal, int level, Eis eis, boolean terrassen) {
    }

    /** Anchors of the groups that have no spot of their own in Z10WereldPlekken (the middle of Dieptal, the moss ledges of hal5's notes). */
    static final Map<String, BlockPos> EIGEN = Map.of(
            "zone10_amb_kristal", new BlockPos(5145, 82, -2925),
            "zone10_amb_gloeimos_1", new BlockPos(5135, 70, -3400),
            "zone10_amb_gloeimos_2", new BlockPos(5232, 70, -3290),
            "zone10_amb_gloeimos_3", new BlockPos(4930, 70, -3300),
            "zone10_amb_gloeimos_4", new BlockPos(5000, 70, -3125));

    public static final List<Plek> PLEKKEN = List.of(
            // herbs: steenwortels on terrace 46 (west, by the Spaarschacht), glimzwammen in the woud, gloeimos on the Kathedraal's four ledges
            new Plek("zone10_pluk_steenwortel", NodeSoort.KRUID, "zone10_steenwortel_1", 6, 5, 18, 60, Eis.GROND, false),
            new Plek("zone10_pluk_glimzwam", NodeSoort.KRUID, "zone10_zwammenwoud", 7, 6, 26, 68, Eis.GROND, false),
            new Plek("zone10_pluk_gloeimos_1", NodeSoort.KRUID, "zone10_amb_gloeimos_1", 7, 2, 10, 74, Eis.MOS, false),
            new Plek("zone10_pluk_gloeimos_2", NodeSoort.KRUID, "zone10_amb_gloeimos_2", 7, 2, 10, 76, Eis.MOS, false),
            new Plek("zone10_pluk_gloeimos_3", NodeSoort.KRUID, "zone10_amb_gloeimos_3", 7, 2, 10, 76, Eis.MOS, false),
            new Plek("zone10_pluk_gloeimos_4", NodeSoort.KRUID, "zone10_amb_gloeimos_4", 7, 2, 10, 78, Eis.MOS, false),
            // ore: the crystal veins of the terraces (all three levels), the glimerts of gallery 2-3, the singing ore in the old shafts
            new Plek("zone10_mijn_kristal", NodeSoort.ERTS, "zone10_amb_kristal", 6, 4, 76, 64, Eis.KRISTAL, true),
            new Plek("zone10_mijn_glimerts", NodeSoort.ERTS, "zone10_mijn_glimerts", 7, 2, 22, 70, Eis.KRISTAL, false),
            new Plek("zone10_mijn_zingend", NodeSoort.ERTS, "zone10_schacht13", 7, 2, 40, 78, Eis.GANG, true),
            // wood: the fallen stems of the giant mushrooms
            new Plek("zone10_hout_zwamhout", NodeSoort.HOUT, "zone10_hout_zwamhout", 6, 5, 18, 66, Eis.EIGEN, false),
            // fish: the bats' island, the lake by the woud, under the waterfall
            new Plek("zone10_vis_eiland", NodeSoort.VIS, "zone10_vis_eiland", 6, 5, 16, 64, Eis.EIGEN, false),
            new Plek("zone10_vis_woud", NodeSoort.VIS, "zone10_vis_woud", 7, 5, 16, 72, Eis.EIGEN, false),
            new Plek("zone10_vis_waterval", NodeSoort.VIS, "zone10_vis_waterval", 7, 5, 14, 80, Eis.EIGEN, false));

    /** The bee meadow at the foot (the only spot outside): group id -> {spot, honey (an existing T7 kind), own level}. */
    public static final Map<String, String[]> KORVEN = Map.of("zone10_korf_voet", new String[] {"zone10_imkerplek", "molenhoning", "62"});

    /** Named spots no gathering spot may cover (story finds, Gelukssteentjes, npc's, the kristalstemmen): prefix + count. */
    private static final Map<String, Integer> NIET_OP = Map.ofEntries(Map.entry("zone10_erts_", 5), Map.entry("zone10_glimzwam_", 5),
            Map.entry("zone10_steenwortel_", 2), Map.entry("zone10_glimvis_", 5), Map.entry("zone10_steentje_", 21), Map.entry("zone10_kiezel_", 3),
            Map.entry("zone10_sporenpot_", 4), Map.entry("zone10_opateken_", 3), Map.entry("zone10_lunch_", 3), Map.entry("zone10_kar_", 3),
            Map.entry("zone10_kristal_", 7));

    private static boolean klaar;

    private Zone10Haken() {
    }

    /** A spot of zone 10: leven's own anchors first, else the world's (Z10WereldPlekken). */
    @Nullable
    public static BlockPos plek(String id) {
        BlockPos b = EIGEN.get(id);
        return b != null ? b : Z10WereldPlekken.plek(id);
    }

    /** May a spot be at x/y/z: inside an area of the mountain that is not a town, a boss arena or the dungeon, and not on a named spot? */
    public static boolean mag(double x, double y, double z) {
        Z10WereldPlekken.Gebied g = Z10WereldPlekken.gebied(x, y, z);
        if (g == null || g.stad() || g.soort() == Z10WereldPlekken.Soort.BAAS || g.soort() == Z10WereldPlekken.Soort.KERKER) {
            return false;
        }
        for (Map.Entry<String, Integer> e : NIET_OP.entrySet()) {
            for (int i = 1; i <= e.getValue(); i++) {
                BlockPos b = Z10WereldPlekken.plek(e.getKey() + i);
                if (b != null && Math.abs(b.getX() + 0.5 - x) <= VRIJ + 0.5 && Math.abs(b.getZ() + 0.5 - z) <= VRIJ + 0.5 && Math.abs(b.getY() - y) <= 3) {
                    return false;
                }
            }
        }
        return true;
    }

    /** The floor and surroundings of a spot at {@code p} (the free cell; its floor is below it) for this rule. */
    public static boolean vloer(Level l, BlockPos p, Eis eis) {
        BlockState onder = l.getBlockState(p.below());
        if (rail(l, p)) {
            return false;
        }
        return switch (eis) {
            case GROND -> PlekWereld.grond(onder) || PlekWereld.steen(onder);
            case KRISTAL -> PlekWereld.steen(onder) && kristalBij(l, p);
            case GANG -> PlekWereld.steen(onder) && dak(l, p);
            case MOS -> onder.is(Blocks.MOSS_BLOCK) || onder.is(Blocks.PALE_MOSS_BLOCK);
            case EIGEN -> true;
        };
    }

    /** A rail on or beside the cell (the terraces have a rail along the back; a node there would block the carts and the race). */
    static boolean rail(Level l, BlockPos p) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                for (int dy = -1; dy <= 0; dy++) {
                    if (l.getBlockState(p.offset(dx, dy, dz)).is(BlockTags.RAILS)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    /** Amethyst (block, bud or cluster) within 2 blocks round the cell, from the floor up to 2 above it. */
    static boolean kristalBij(Level l, BlockPos p) {
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                for (int dy = 0; dy <= 2; dy++) {
                    BlockState s = l.getBlockState(p.offset(dx, dy, dz));
                    if (s.is(Blocks.AMETHYST_BLOCK) || s.is(Blocks.BUDDING_AMETHYST) || s.is(Blocks.AMETHYST_CLUSTER) || s.is(Blocks.LARGE_AMETHYST_BUD)
                            || s.is(Blocks.MEDIUM_AMETHYST_BUD) || s.is(Blocks.SMALL_AMETHYST_BUD)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    /** A rock roof at most 4 above the cell (inside an old shaft, not under the open hall). */
    static boolean dak(Level l, BlockPos p) {
        for (int dy = 2; dy <= 4; dy++) {
            BlockState s = l.getBlockState(p.above(dy));
            if (!s.isAir()) {
                return PlekWereld.steen(s) || s.is(BlockTags.LOGS) || s.is(BlockTags.PLANKS);
            }
        }
        return false;
    }

    private static void regel(Plek g) {
        PlekWereld.REGELS.put(g.id(), (l, p, naast) -> {
            BlockPos a = plek(g.poi());
            if (a == null || !g.terrassen() && Math.abs(naast.getY()) > HOOGTE) {
                return false;
            }
            BlockPos echt = a.offset(naast);   // (the real map's position, also when the group is scanned on copied tiles)
            return mag(echt.getX() + 0.5, echt.getY() + 0.5, echt.getZ() + 0.5) && vloer(l, p, g.eis());
        });
    }

    /** The craft screens do not show zone 10 while the server keeps it closed. */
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
            regel(p);
        }
        KORVEN.forEach((id, v) -> {
            AmbachtPlekken.korfGroep(id, ZONE, v[0], 7, v[1], 4, 26);
            AmbachtPlekken.zetLevel(id, Integer.parseInt(v[2]));
            PlekWereld.REGELS.put(id, (l, p, naast) -> {
                BlockPos a = plek(v[0]);
                BlockPos echt = a == null ? null : a.offset(naast);
                return echt != null && Math.abs(naast.getY()) <= 8 && Z10WereldPlekken.gebied(echt.getX() + 0.5, echt.getY() + 0.5, echt.getZ() + 0.5) != null
                        && !rail(l, p);
            });
        });
    }
}
