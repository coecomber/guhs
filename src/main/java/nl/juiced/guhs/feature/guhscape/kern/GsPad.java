package nl.juiced.guhs.feature.guhscape.kern;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.function.Predicate;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The tile grid of Guhscape: one block = one tile. A tile is its FEET block position ({@code x, y, z}: the block the player
 * stands in). Walking goes in 8 directions; a diagonal step needs both straight neighbours free (no cutting corners, as in the
 * old game). Heights may differ by at most one block (a slab or a stair is fine; you never climb a fence).
 * <p>{@link #zoek} is A* with the Chebyshev distance (a diagonal step costs the same as a straight one). When no tile of the goal
 * can be reached it returns the way to the reachable tile closest to the goal (click on water = walk to the shore).
 */
public final class GsPad {
    /** How far a search may stray from the start (tiles) and how many tiles it may look at. */
    public static final int STRAAL = 48, MAX_KNOPEN = 8000;

    private GsPad() {
    }

    /** Can a player stand in this feet block? */
    public static boolean staanbaar(BlockGetter level, BlockPos voet) {
        if (!vrij(level, voet) || !vrij(level, voet.above())) {
            return false;
        }
        BlockPos onder = voet.below();
        if (!level.getFluidState(onder).isEmpty() && level.getBlockState(onder).getCollisionShape(level, onder).isEmpty()) {
            return false;   // (water: no floor)
        }
        VoxelShape s = level.getBlockState(onder).getCollisionShape(level, onder);
        if (s.isEmpty()) {
            return false;
        }
        double top = s.max(Direction.Axis.Y);
        return top >= 0.4 && top <= 1.0;
    }

    private static boolean vrij(BlockGetter level, BlockPos p) {
        return level.getBlockState(p).getCollisionShape(level, p).isEmpty() && level.getFluidState(p).isEmpty();
    }

    /** The height the feet are at on this tile (the top of the floor under it). */
    public static double standY(BlockGetter level, BlockPos voet) {
        BlockPos onder = voet.below();
        VoxelShape s = level.getBlockState(onder).getCollisionShape(level, onder);
        return s.isEmpty() ? voet.getY() : onder.getY() + s.max(Direction.Axis.Y);
    }

    /** The standable tile in column (x, z) nearest to height y (y+1 .. y-2), or null. */
    @Nullable
    public static BlockPos grond(BlockGetter level, int x, int y, int z) {
        for (int dy : new int[] {0, 1, -1, 2, -2, 3, -3}) {
            BlockPos p = new BlockPos(x, y + dy, z);
            if (staanbaar(level, p)) {
                return p;
            }
        }
        return null;
    }

    /** The tile one step from {@code van} in direction (dx, dz), or null when that step is not allowed. */
    @Nullable
    public static BlockPos stap(BlockGetter level, BlockPos van, int dx, int dz) {
        if (dx != 0 && dz != 0) {
            if (stap(level, van, dx, 0) == null || stap(level, van, 0, dz) == null) {
                return null;
            }
        }
        double hier = standY(level, van);
        for (int dy : new int[] {0, 1, -1}) {
            BlockPos p = van.offset(dx, dy, dz);
            if (staanbaar(level, p) && Math.abs(standY(level, p) - hier) <= 1.01) {
                if (dy == 1 && !vrij(level, van.above(2))) {
                    continue;   // (no headroom to step up)
                }
                return p;
            }
        }
        return null;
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
     * The way from {@code van} (not included) to the first tile that is a goal; when no goal can be reached, to the reachable tile
     * closest to {@code richting}. Empty: already there (or nowhere better to go). Null: van itself is not a tile.
     */
    @Nullable
    public static List<BlockPos> zoek(BlockGetter level, BlockPos van, Predicate<BlockPos> doel, BlockPos richting) {
        if (doel.test(van)) {
            return List.of();
        }
        record Knoop(BlockPos pos, int g, int f, @Nullable Knoop vorige) {
        }
        PriorityQueue<Knoop> open = new PriorityQueue<>((a, b) -> a.f != b.f ? Integer.compare(a.f, b.f) : Integer.compare(b.g, a.g));
        Map<Long, Integer> gezien = new HashMap<>();
        Knoop start = new Knoop(van, 0, afstand(van, richting), null);
        open.add(start);
        gezien.put(van.asLong(), 0);
        Knoop best = start;
        double bestH = afstand(van, richting) + Math.abs(van.getY() - richting.getY()) * 0.01;
        int n = 0;
        while (!open.isEmpty() && n++ < MAX_KNOPEN) {
            Knoop k = open.poll();
            if (doel.test(k.pos)) {
                return terug(k, Knoop::vorige, Knoop::pos);
            }
            double h = afstand(k.pos, richting) + Math.abs(k.pos.getY() - richting.getY()) * 0.01;
            if (h < bestH || (h == bestH && k.g < best.g)) {
                bestH = h;
                best = k;
            }
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    if (dx == 0 && dz == 0) {
                        continue;
                    }
                    BlockPos q = stap(level, k.pos, dx, dz);
                    if (q == null || afstand(q, van) > STRAAL) {
                        continue;
                    }
                    int g = k.g + 1;
                    Integer oud = gezien.get(q.asLong());
                    if (oud != null && oud <= g) {
                        continue;
                    }
                    gezien.put(q.asLong(), g);
                    // (a straight step is a hair cheaper in the tie-break, so paths don't zig-zag)
                    int f = g + afstand(q, richting);
                    open.add(new Knoop(q, g, f, k));
                }
            }
        }
        return terug(best, Knoop::vorige, Knoop::pos);
    }

    /** The path that ends at this node, from the start (not included). */
    private static <K> List<BlockPos> terug(K eind, java.util.function.Function<K, K> vorige, java.util.function.Function<K, BlockPos> pos) {
        List<BlockPos> uit = new ArrayList<>();
        for (K k = eind; k != null && vorige.apply(k) != null; k = vorige.apply(k)) {
            uit.add(pos.apply(k));
        }
        Collections.reverse(uit);
        return uit;
    }
}
