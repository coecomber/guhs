package nl.juiced.guhs.feature.guhscape.baas2;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;

/**
 * The practice arena of one golf-4 boss (bazenB), built by code far away in {@code guhs:guhscape} until the real world exists. All
 * shapes are relative to the origin {@code o} (feet height of the fight floor = o.y, its floor block o.y - 1), so the game tests
 * build the same arena next to their test. The positions are in ONE list, {@link #PLEKKEN}; later they come from {@code plekken.csv}
 * ({@code baas,<id>,x,y,z,...}).
 * <pre>
 *   reuzenmol      Molshoopgrot: 17 x 17 earth floor (x, z -8..8), 4 root pillars, a tunnel south to the entrance (0, 12) under a molehill
 *   zeevads        Meeuwenrotsen: rock platform (x -9..9, z 4..9) and a pier (x -1..1, z -5..3) in the sea (x -15..15, z -15..3)
 *   reuzendutkrab  Dutkrabbenstrand: 17 x 17 beach (x, z -8..8) with 4 rocks, the sea north, a cove south (x -4..4, z 9..13) with two dutkrabs
 *   hatsjoerak     IJseilandje: 23 x 23 ice (x, z -11..11), the ice cave wall north, a jetty south to the entrance (0, 14)
 * </pre>
 */
public final class Baas2Arena {
    /** One practice arena: which boss and where (the origin). Change the place here only. */
    public record Plek(String id, BlockPos o) {
    }

    public static final List<Plek> PLEKKEN = List.of(
            new Plek(Baas2.MOL, new BlockPos(28000, 64, -28000)),
            new Plek(Baas2.ZEEVADS, new BlockPos(28200, 64, -28000)),
            new Plek(Baas2.DUTKRAB, new BlockPos(28400, 64, -28000)),
            new Plek(Baas2.HATSJOERAK, new BlockPos(28600, 64, -28000)));

    /** Surfacing spots of the Zeevads: the middle tile of his head and the way he looks (dx, dz toward the land). */
    public record ZeePlek(int dx, int dz, int kijkX, int kijkZ) {
    }

    public static final List<ZeePlek> ZEE_PLEKKEN = List.of(
            new ZeePlek(0, -7, 0, 1),     // at the tip of the pier (melee from the tip)
            new ZeePlek(-3, -2, 1, 0),    // west of the pier
            new ZeePlek(3, -2, -1, 0),    // east of the pier
            new ZeePlek(-6, 2, 0, 1),     // before the platform, west
            new ZeePlek(6, 2, 0, 1),      // before the platform, east
            new ZeePlek(-7, -7, 1, 0),    // far out: only bow and magic reach him
            new ZeePlek(7, -7, -1, 0));

    /** The rocks on the beach / the root pillars in the mole cave (relative x, z). */
    static final int[][] KRAB_ROTSEN = {{-6, -6}, {6, -5}, {-6, 4}, {5, 5}};
    static final int[][] MOL_WORTELS = {{-5, -5}, {5, -5}, {-5, 5}, {5, 5}};
    /** The two ordinary dutkrabs in the cove (relative x, z). */
    static final int[][] KRABJES = {{-3, 10}, {3, 10}};

    public final String id;
    public final BlockPos o;
    /** A game test's arena: spawns without waiting for entity ticking. */
    public final boolean proef;
    @Nullable
    public Baas2Baas baas;
    long baasTerug;
    final List<Dutkrab> krabjes = new ArrayList<>();
    long krabTerug;

    public Baas2Arena(String id, BlockPos o, boolean proef) {
        this.id = id;
        this.o = o.immutable();
        this.proef = proef;
    }

    /** A tile (feet) of the arena. */
    public BlockPos tegel(int dx, int dz) {
        return new BlockPos(o.getX() + dx, o.getY(), o.getZ() + dz);
    }

    /** Where you arrive and where a fainted guh wakes up. */
    public BlockPos ingang() {
        return switch (id) {
            case Baas2.HATSJOERAK -> tegel(0, 14);
            default -> tegel(0, 12);
        };
    }

    /** The boss's middle tile at the start. */
    public BlockPos start() {
        return switch (id) {
            case Baas2.MOL -> tegel(0, -2);
            case Baas2.ZEEVADS -> tegel(ZEE_PLEKKEN.get(0).dx(), ZEE_PLEKKEN.get(0).dz());
            case Baas2.DUTKRAB -> tegel(0, -1);
            default -> tegel(0, -6);
        };
    }

    static boolean in(int[][] l, int dx, int dz) {
        for (int[] p : l) {
            if (p[0] == dx && p[1] == dz) {
                return true;
            }
        }
        return false;
    }

    /** Is (dx, dz) on the fight floor (walkable, not a rock / pillar)? */
    public boolean vloerRel(int dx, int dz) {
        return switch (id) {
            case Baas2.MOL -> Math.abs(dx) <= 8 && Math.abs(dz) <= 8 && !in(MOL_WORTELS, dx, dz);
            case Baas2.ZEEVADS -> Math.abs(dx) <= 9 && dz >= 4 && dz <= 9 || Math.abs(dx) <= 1 && dz >= -5 && dz <= 3;
            case Baas2.DUTKRAB -> Math.abs(dx) <= 8 && Math.abs(dz) <= 8 && !in(KRAB_ROTSEN, dx, dz);
            default -> Math.abs(dx) <= 11 && Math.abs(dz) <= 11;
        };
    }

    /** Is the Zeevads's sea here (x, z relative)? */
    public static boolean zee(int dx, int dz) {
        return Math.abs(dx) <= 15 && dz >= -15 && dz <= 3 && !(Math.abs(dx) <= 1 && dz >= -5);
    }

    public boolean vloer(BlockPos t) {
        return Math.abs(t.getY() - o.getY()) <= 1 && vloerRel(t.getX() - o.getX(), t.getZ() - o.getZ());
    }

    /** Is this tile in the fight (the boss fights while somebody is)? */
    public boolean binnen(BlockPos t) {
        int dx = t.getX() - o.getX(), dz = t.getZ() - o.getZ();
        if (Math.abs(t.getY() - o.getY()) > 2) {
            return false;
        }
        return switch (id) {
            case Baas2.ZEEVADS -> vloerRel(dx, dz);
            case Baas2.HATSJOERAK -> Math.abs(dx) <= 11 && Math.abs(dz) <= 11;
            default -> Math.abs(dx) <= 8 && Math.abs(dz) <= 8;
        };
    }

    /** Is this position anywhere in the arena (with its entrance)? */
    public boolean inArena(BlockPos p) {
        int dx = p.getX() - o.getX(), dz = p.getZ() - o.getZ();
        int r = id.equals(Baas2.HATSJOERAK) || id.equals(Baas2.ZEEVADS) ? 17 : 12;
        return Math.abs(dx) <= r && dz >= -r && dz <= 17 && p.getY() >= o.getY() - 8 && p.getY() <= o.getY() + 12;
    }

    /** Every fight floor tile. */
    public List<BlockPos> vloerTegels() {
        List<BlockPos> l = new ArrayList<>();
        for (int dx = -12; dx <= 12; dx++) {
            for (int dz = -12; dz <= 12; dz++) {
                if (vloerRel(dx, dz)) {
                    l.add(tegel(dx, dz));
                }
            }
        }
        return l;
    }

    /** Can a body of size {@code 2 * half + 1} stand with its middle here (all of it on the floor)? */
    public boolean past(BlockPos m, int half) {
        for (int x = -half; x <= half; x++) {
            for (int z = -half; z <= half; z++) {
                if (!vloer(m.offset(x, 0, z))) {
                    return false;
                }
            }
        }
        return true;
    }
}
