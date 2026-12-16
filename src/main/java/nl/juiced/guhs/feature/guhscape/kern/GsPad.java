package nl.juiced.guhs.feature.guhscape.kern;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The tile grid of Guhscape: one block = one tile. A tile is its FEET block position ({@code x, y, z}: the block the player
 * stands in, the floor is the block under it). The rules (MECHANIEK.md 2.4/2.5, OSRS-like):
 * <ul>
 *   <li>a tile is standable when the floor under it is 0.4..1.0 high and the guh's column (0.6 wide, two blocks high) is free
 *   in the middle of the tile: an open gate or an open door at the side of a tile is fine, a fence post or a closed gate is not;
 *   carpets and pressure plates are ignored;</li>
 *   <li>a straight step also needs the EDGE between the two tiles free (a closed door is a thin panel on an edge); height may
 *   differ by at most half a block, or one block over the low front of a stair: its tall back and sides are a wall, and so is
 *   every plain one-block step (the "halve stapjes", ontwerp ronde 11: routes go up and down by slabs and stairs only);</li>
 *   <li>a diagonal step needs both straight neighbours free and reachable both ways round (no cutting corners), and all four
 *   tiles within half a block of each other;</li>
 *   <li>{@link #zoek} is a breadth-first search (every step costs 1, also a diagonal one) in a fixed neighbour order, so the same
 *   click always gives the same, shortest path; of all shortest paths it takes the one that goes diagonal first and straight
 *   at the end, like the old game. An unreachable goal: the reachable tile nearest to it (straight-line distance) in the 21x21
 *   square around it; none there = don't move.</li>
 * </ul>
 */
public final class GsPad {
    /** How far a search may stray from the start (tiles) and how many tiles it may look at. */
    public static final int STRAAL = 64, MAX_KNOPEN = 16384;
    /** The square around an unreachable goal in which the nearest reachable tile is looked for (MECHANIEK 2.4: 21x21). */
    public static final int UITWIJK = 10;
    /** Half the width of the guh's column (the player is 0.6 wide). */
    private static final double HALF = 0.3;
    /** Neighbour order of the search (W, E, S, N, SW, SE, NW, NE) and of the path's tie-break (straight before diagonal). */
    private static final int[][] RICHTINGEN = {{-1, 0}, {1, 0}, {0, 1}, {0, -1}, {-1, 1}, {1, 1}, {-1, -1}, {1, -1}};

    private GsPad() {
    }

    // =====================================================================================================================
    // tiles and steps
    // =====================================================================================================================

    /** Can a player stand in this feet block? */
    public static boolean staanbaar(BlockGetter level, BlockPos voet) {
        return new Raster(level).staanbaar(voet);
    }

    /** The height the feet are at on this tile (the top of the floor under it). */
    public static double standY(BlockGetter level, BlockPos voet) {
        BlockPos onder = voet.below();
        VoxelShape s = level.getBlockState(onder).getCollisionShape(level, onder);
        return s.isEmpty() ? voet.getY() : onder.getY() + Math.min(1.0, s.max(Direction.Axis.Y));
    }

    /** The standable tile in column (x, z) nearest to height y (y+1 .. y-2), or null. */
    @Nullable
    public static BlockPos grond(BlockGetter level, int x, int y, int z) {
        Raster r = new Raster(level);
        for (int dy : new int[] {0, 1, -1, 2, -2, 3, -3}) {
            BlockPos p = new BlockPos(x, y + dy, z);
            if (r.staanbaar(p)) {
                return p;
            }
        }
        return null;
    }

    /** How far up and down {@link #grondRuim} looks for a floor (a {@code /tp} to a rough height, a spot in the air). */
    public static final int ZOEK_HOOGTE = 48;

    /**
     * (golf 5, tp) Like {@link #grond}, but when there is nothing within 3 blocks it looks further: down first, then up, up to
     * {@link #ZOEK_HOOGTE} blocks (nearest first). For a player put somewhere by hand ({@code /tp @s x 64 z} on a hill or in a cave).
     */
    @Nullable
    public static BlockPos grondRuim(BlockGetter level, int x, int y, int z) {
        BlockPos g = grond(level, x, y, z);
        if (g != null) {
            return g;
        }
        Raster r = new Raster(level);
        for (int d = 4; d <= ZOEK_HOOGTE; d++) {
            for (int dy : new int[] {-d, d}) {
                BlockPos p = new BlockPos(x, y + dy, z);
                if (r.staanbaar(p)) {
                    return p;
                }
            }
        }
        return null;
    }

    /** The tile one step from {@code van} in direction (dx, dz), or null when that step is not allowed. */
    @Nullable
    public static BlockPos stap(BlockGetter level, BlockPos van, int dx, int dz) {
        return new Raster(level).stap(van, dx, dz);
    }

    /** Chebyshev distance on the grid (x, z). */
    public static int afstand(BlockPos a, BlockPos b) {
        return Math.max(Math.abs(a.getX() - b.getX()), Math.abs(a.getZ() - b.getZ()));
    }

    /** Is {@code a} straight next to {@code b} (not diagonal, same column distance 1)? */
    public static boolean naast(BlockPos a, BlockPos b) {
        int dx = Math.abs(a.getX() - b.getX()), dz = Math.abs(a.getZ() - b.getZ());
        return dx + dz == 1 && Math.abs(a.getY() - b.getY()) <= 1;
    }

    /**
     * The tile rules for one search, with everything it looked at remembered (a search asks the same tiles many times).
     * Public for the reachability scan and the stapjes pass of the world lader (same rules, wereld/lader/GsBereik, GsStapjes).
     */
    public static final class Raster {
        private final BlockGetter level;
        private final Map<Long, Boolean> staan = new HashMap<>();
        private final Map<Long, Double> hoogte = new HashMap<>();
        private final Map<Long, BlockPos> stappen = new HashMap<>();
        private static final BlockPos GEEN = new BlockPos(0, Integer.MIN_VALUE / 2, 0);

        public Raster(BlockGetter level) {
            this.level = level;
        }

        public boolean staanbaar(BlockPos voet) {
            return staan.computeIfAbsent(voet.asLong(), k -> {
                // the guh's column in the middle of the tile: feet (above carpets / plates) and head
                if (!vrij(voet, 0.5 - HALF, 0.5 + HALF, 0.5 - HALF, 0.5 + HALF, 0.1) || !vrij(voet.above(), 0.5 - HALF, 0.5 + HALF, 0.5 - HALF, 0.5 + HALF, 0)) {
                    return false;
                }
                BlockPos onder = voet.below();
                BlockState b = level.getBlockState(onder);
                VoxelShape s = b.getCollisionShape(level, onder);
                if (s.isEmpty()) {
                    return false;   // (nothing to stand on: air, water)
                }
                double top = s.max(Direction.Axis.Y);
                return top >= 0.4 && top <= 1.0;
            });
        }

        public double h(BlockPos voet) {
            return hoogte.computeIfAbsent(voet.asLong(), k -> standY(level, voet));
        }

        /** Is the box [x0,x1] x [y0,1] x [z0,z1] (block-local) of this block free of collision and fluid? */
        public boolean vrij(BlockPos p, double x0, double x1, double z0, double z1, double y0) {
            if (!level.getFluidState(p).isEmpty()) {
                return false;
            }
            VoxelShape s = level.getBlockState(p).getCollisionShape(level, p);
            if (s.isEmpty()) {
                return true;
            }
            for (AABB a : s.toAabbs()) {
                if (a.maxX > x0 + 1e-6 && a.minX < x1 - 1e-6 && a.maxZ > z0 + 1e-6 && a.minZ < z1 - 1e-6 && a.maxY > y0 + 1e-6 && a.minY < 1 - 1e-6) {
                    return false;
                }
            }
            return true;
        }

        @Nullable
        public BlockPos stap(BlockPos van, int dx, int dz) {
            long sleutel = van.asLong() * 9 + (dx + 1) * 3 + (dz + 1);
            BlockPos q = stappen.get(sleutel);
            if (q == null) {
                q = dx != 0 && dz != 0 ? schuin(van, dx, dz) : recht(van, dx, dz);
                stappen.put(sleutel, q == null ? GEEN : q);
            }
            return q == GEEN ? null : q;
        }

        @Nullable
        private BlockPos schuin(BlockPos van, int dx, int dz) {
            BlockPos a = stap(van, dx, 0), b = stap(van, 0, dz);
            if (a == null || b == null) {
                return null;   // (no cutting corners)
            }
            BlockPos q = stap(a, 0, dz);
            if (q == null || !q.equals(stap(b, dx, 0))) {
                return null;   // (the corner tile must be the same one, reachable both ways round)
            }
            double h = h(van);
            if (Math.abs(h(a) - h) > 0.51 || Math.abs(h(b) - h) > 0.51 || Math.abs(h(q) - h) > 0.51) {
                return null;   // (diagonal only over at most half a block)
            }
            return q;
        }

        @Nullable
        private BlockPos recht(BlockPos van, int dx, int dz) {
            return recht(van, dx, dz, false);
        }

        /**
         * A "hard edge": the straight step (dx, dz) from {@code van} that is refused ONLY because it is a plain full block up or
         * down (everything else, both tiles, the edge and the headroom, is fine). Null when the step is allowed or refused for
         * another reason. What the reachability scan counts and what the stapjes pass of the world lader fixes.
         */
        @Nullable
        public BlockPos hardeRand(BlockPos van, int dx, int dz) {
            return dx * dz != 0 || stap(van, dx, dz) != null ? null : recht(van, dx, dz, true);
        }

        @Nullable
        private BlockPos recht(BlockPos van, int dx, int dz, boolean hard) {
            double hier = h(van);
            for (int dy : new int[] {0, 1, -1}) {
                BlockPos q = van.offset(dx, dy, dz);
                if (!staanbaar(q)) {
                    continue;
                }
                double daar = h(q);
                if (Math.abs(daar - hier) > 1.07) {
                    continue;   // (1.07: a dirt path or farmland (15/16 high) in front of a stair is still one step)
                }
                if (dy == 1 && !vrij(van.above(2), 0.5 - HALF, 0.5 + HALF, 0.5 - HALF, 0.5 + HALF, 0)) {
                    continue;   // (no headroom to step up)
                }
                if (dy == -1 && !vrij(q.above(2), 0.5 - HALF, 0.5 + HALF, 0.5 - HALF, 0.5 + HALF, 0)) {
                    continue;   // (no headroom to step down into)
                }
                if (!rand(van, dx, dz, true) || !rand(q, dx, dz, false)) {
                    continue;   // (a door panel or a wall on the edge between the tiles)
                }
                boolean hoog = Math.abs(daar - hier) > 0.75 && !trapOk(daar > hier ? q : van, daar > hier ? dx : -dx, daar > hier ? dz : -dz);
                if (hoog != hard) {
                    continue;   // (a full block up or down that is not the front of a stair; hard: only those)
                }
                return q;
            }
            return null;
        }

        /** The half of the tile between its middle and the edge it is left by ({@code uit}) or entered through. */
        private boolean rand(BlockPos t, int dx, int dz, boolean uit) {
            double x0 = 0.5 - HALF, x1 = 0.5 + HALF, z0 = 0.5 - HALF, z1 = 0.5 + HALF;
            int sx = uit ? dx : -dx, sz = uit ? dz : -dz;
            if (sx > 0) {
                x1 = 1;
            } else if (sx < 0) {
                x0 = 0;
            }
            if (sz > 0) {
                z1 = 1;
            } else if (sz < 0) {
                z0 = 0;
            }
            return vrij(t, x0, x1, z0, z1, 0.1) && vrij(t.above(), x0, x1, z0, z1, 0);
        }

        /**
         * A full block up onto {@code hoog} going (dx, dz) (or down from it the other way): only over the low front of a (bottom)
         * stair. "Halve stapjes" (ontwerp ronde 11): a plain one-block step (block, upside-down stair, the tall back or side of a
         * stair) is a wall; routes go up and down by slabs and stairs only.
         */
        private boolean trapOk(BlockPos hoog, int dx, int dz) {
            BlockState s = level.getBlockState(hoog.below());
            if (!(s.getBlock() instanceof StairBlock) || s.getValue(StairBlock.HALF) != Half.BOTTOM) {
                return false;   // (a plain one-block step: never, only half steps)
            }
            Direction f = s.getValue(StairBlock.FACING);
            return f.getStepX() == dx && f.getStepZ() == dz;
        }
    }

    // =====================================================================================================================
    // the search
    // =====================================================================================================================

    /**
     * The way from {@code van} (not included) to the nearest tile that is a goal; when no goal can be reached, to the reachable
     * tile closest to {@code richting} within {@link #UITWIJK} of it. Empty: already there (or nowhere better to go). Null: van
     * itself is not a tile.
     */
    @Nullable
    public static List<BlockPos> zoek(BlockGetter level, BlockPos van, Predicate<BlockPos> doel, BlockPos richting) {
        return zoek(new Raster(level), van, doel, richting);
    }

    @Nullable
    static List<BlockPos> zoek(Raster r, BlockPos van, Predicate<BlockPos> doel, BlockPos richting) {
        if (doel.test(van)) {
            return List.of();
        }
        Map<Long, Integer> afstand = new HashMap<>();
        List<BlockPos> volgorde = new ArrayList<>();
        ArrayDeque<BlockPos> rij = new ArrayDeque<>();
        afstand.put(van.asLong(), 0);
        rij.add(van);
        BlockPos gevonden = null;
        int gevondenD = -1;
        while (!rij.isEmpty()) {
            BlockPos k = rij.poll();
            int d = afstand.get(k.asLong());
            if (gevonden != null && d > gevondenD) {
                break;
            }
            volgorde.add(k);
            if (k != van && doel.test(k)) {
                // (of the goal tiles at the same distance: the one nearest to the goal's middle, then the first found)
                if (gevonden == null || ver(k, richting) < ver(gevonden, richting)) {
                    gevonden = k;
                    gevondenD = d;
                }
                continue;
            }
            if (gevonden != null || afstand.size() >= MAX_KNOPEN) {
                continue;
            }
            for (int[] rt : RICHTINGEN) {
                BlockPos q = r.stap(k, rt[0], rt[1]);
                if (q == null || afstand(q, van) > STRAAL || afstand.containsKey(q.asLong())) {
                    continue;
                }
                afstand.put(q.asLong(), d + 1);
                rij.add(q);
            }
        }
        if (gevonden == null) {
            // unreachable: the nearest reachable tile in the square around the goal (straight-line distance; ties: shortest way)
            long best = Long.MAX_VALUE;
            for (BlockPos t : volgorde) {
                if (Math.abs(t.getX() - richting.getX()) > UITWIJK || Math.abs(t.getZ() - richting.getZ()) > UITWIJK) {
                    continue;
                }
                long v = ver(t, richting) * 100000L + afstand.get(t.asLong());
                if (v < best) {
                    best = v;
                    gevonden = t;
                }
            }
            if (gevonden == null || gevonden.equals(van)) {
                return List.of();
            }
        }
        return terug(r, afstand, van, gevonden);
    }

    /** Squared straight-line distance in tiles (x, z), with a height difference as a tiny extra. */
    private static long ver(BlockPos a, BlockPos b) {
        long dx = a.getX() - b.getX(), dz = a.getZ() - b.getZ(), dy = a.getY() - b.getY();
        return (dx * dx + dz * dz) * 16 + Math.min(15, dy * dy);
    }

    /**
     * The path to {@code eind}, traced back: every step back takes a straight step when one stays on a shortest way (in the
     * fixed order), else a diagonal one. Seen from the start that is "diagonal first, then straight", like the old game.
     */
    private static List<BlockPos> terug(Raster r, Map<Long, Integer> afstand, BlockPos van, BlockPos eind) {
        List<BlockPos> uit = new ArrayList<>();
        BlockPos k = eind;
        int d = afstand.get(eind.asLong());
        while (d > 0) {
            uit.add(k);
            BlockPos vorige = null;
            zoekVorige:
            for (int[] rt : RICHTINGEN) {
                for (int dy : new int[] {0, -1, 1}) {
                    BlockPos p = k.offset(-rt[0], dy, -rt[1]);
                    Integer dp = afstand.get(p.asLong());
                    if (dp != null && dp == d - 1 && k.equals(r.stap(p, rt[0], rt[1]))) {
                        vorige = p;
                        break zoekVorige;
                    }
                }
            }
            if (vorige == null) {
                break;   // (cannot happen: every tile in the map was reached by a step from one a step closer)
            }
            k = vorige;
            d--;
        }
        Collections.reverse(uit);
        return uit;
    }
}
