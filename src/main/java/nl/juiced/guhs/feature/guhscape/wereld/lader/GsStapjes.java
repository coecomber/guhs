package nl.juiced.guhs.feature.guhscape.wereld.lader;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DirtPathBlock;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.StairsShape;
import nl.juiced.guhs.feature.guhscape.kern.GsPad;

/**
 * Guhscape golf 5: the stapjes pass of the world lader. The rule (MECHANIEK 2.5, user decision): a guh never walks a full block up
 * or down, only half steps (slabs, stairs); a bare one-block step is a wall ({@link GsPad.Raster#hardeRand}). A world builder that
 * forgets it (v4: half the Koeienwei, whole hillsides of the Grommarken one block higher) leaves fields unreachable, so the lader
 * fixes what it can after placing a cell, generically (also for a next version of the world):
 * <ul>
 *   <li>a <b>hard edge</b> is a straight step between two standable tiles that GsPad refuses only for the full block (everything else
 *   free: the edge, the headroom). A fence, a closed gate, a house wall, water: no hard edge, so those stay shut;</li>
 *   <li>it is fixed with a <b>trede</b>: the top block of the HIGH tile becomes a bottom stair of a matching material, its low front
 *   toward the low tile (GsPad's stair rule: up and down over the low front). Heights stay as they are, so a trede only ADDS a way and
 *   never shuts or worsens another step; it also works on a hillside of one-tile terraces (a slab in front of the ledge cannot:
 *   slab after slab still climbs only half a block per tile). Material: grass mossy cobblestone, path/dirt mud bricks, sand smooth
 *   sandstone, planks / bricks / stone their own stairs;</li>
 *   <li>only where it looks like ground: both floors full blocks, the high side goes on beyond the ledge at its height or higher (so
 *   the top of a one-block wall or a bench gets nothing), the top block is a plain full block (no leaves, no block entity), no roof,
 *   no plek of the csv on either tile (trees, NPCs, rocks), not in a boss arena;</li>
 *   <li><b>how many</b>: along a ledge one trede per few tiles: a tile of the ledge gets one when its (hashed) priority is the highest
 *   of all suitable tiles of the same height within {@link #AFSTAND} (so every ledge gets at least one, and they lie at least
 *   AFSTAND + 1 apart); {@link #ELKE_TEGEL} = every suitable tile instead (a rim of stairs).</li>
 * </ul>
 * Computed on the raw package ({@link GsPakketBlik}) with a halo around the cell, so the outcome only depends on the package (not on
 * which cells are placed already, nor their order), and two cells always agree on their border. {@link #REVISIE} is part of the
 * lader's version: a new revision of this pass places the cells again.
 */
public final class GsStapjes {
    /** Revision of the pass (part of the version cells are placed with; raise it when the pass changes). */
    public static final int REVISIE = 1;
    /** On (default) / off: {@code /guhs guhscape wereld stapjes aan|uit} (for a before/after look; cells placed while off stay so). */
    public static volatile boolean aan = true;
    /** Every suitable tile of a ledge (a rim of stairs) instead of one per few tiles ({@code stapjes rand}, to compare). */
    public static volatile boolean ELKE_TEGEL = false;
    /** One trede per ledge within this distance (Chebyshev, same height). */
    public static final int AFSTAND = 3;
    private static final int[][] VIER = {{-1, 0}, {1, 0}, {0, 1}, {0, -1}};

    /** One change: this block becomes this state. */
    public record Stapje(BlockPos pos, BlockState state) {
    }

    /** A suitable hard edge: low tile l, high tile h (one block higher), direction (dx, dz) from l to h, its priority. */
    private record Rand(BlockPos l, BlockPos h, int dx, int dz, long prio) {
    }

    private GsStapjes() {
    }

    // =====================================================================================================================
    // the pass
    // =====================================================================================================================

    /** The changes of cell (i, j) of the raw package (positions inside the cell only). */
    public static List<Stapje> voorCel(GsPakketBlik rauw, int i, int j) {
        GsWereldPakket p = rauw.p;
        List<Stapje> uit = new ArrayList<>();
        if (!p.heeftStuk(i, j)) {
            return uit;
        }
        Info info = info(p);
        GsPad.Raster r = new GsPad.Raster(rauw);
        int x0 = p.x0(i), z0 = p.z0(j), x1 = x0 + p.maatX - 1, z1 = z0 + p.maatZ - 1, halo = AFSTAND + 1;
        // 1. the suitable hard edges of the cell and its halo, per low tile (its first suitable direction)
        Map<Long, Rand> randen = new HashMap<>();
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int x = x0 - halo; x <= x1 + halo; x++) {
            for (int z = z0 - halo; z <= z1 + halo; z++) {
                int ci = p.celVanX(x), cj = p.celVanZ(z);
                if (!p.heeftStuk(ci, cj)) {
                    continue;
                }
                int[] yy = yBereik(p, ci, cj);
                for (int y : tegels(r, rauw, x, z, yy[0], yy[1], m)) {
                    BlockPos l = new BlockPos(x, y, z);
                    for (int[] d : VIER) {
                        BlockPos h = r.hardeRand(l, d[0], d[1]);
                        if (h != null && h.getY() == y + 1 && geschikt(r, rauw, info, l, h, d[0], d[1])) {
                            randen.put(l.asLong(), new Rand(l, h, d[0], d[1], prio(l)));
                            break;
                        }
                    }
                }
            }
        }
        // 2. the chosen ones (highest priority within AFSTAND at the same height), their trede: the high tile's top block; two on one
        // block: the higher priority
        Map<Long, Rand> treden = new HashMap<>();
        for (Rand k : randen.values()) {
            if (!ELKE_TEGEL && !hoogste(k, randen)) {
                continue;
            }
            BlockPos b = k.h.below();
            if (b.getX() < x0 || b.getX() > x1 || b.getZ() < z0 || b.getZ() > z1) {
                continue;
            }
            Rand oud = treden.get(b.asLong());
            if (oud == null || oud.prio < k.prio) {
                treden.put(b.asLong(), k);
            }
        }
        for (Rand k : treden.values()) {
            BlockPos b = k.h.below();
            uit.add(new Stapje(b, trede(rauw.getBlockState(b), Direction.getNearest(k.dx, 0, k.dz, Direction.NORTH))));
            BlockState voet = rauw.getBlockState(k.h);
            if (!voet.isAir() && voet.canBeReplaced() && voet.getFluidState().isEmpty()) {
                uit.add(new Stapje(k.h, Blocks.AIR.defaultBlockState()));   // (a tuft of grass or a flower on the step: gone)
                if (voet.getBlock() instanceof net.minecraft.world.level.block.DoublePlantBlock) {
                    uit.add(new Stapje(k.h.above(), Blocks.AIR.defaultBlockState()));
                }
            }
        }
        uit.sort((a, c) -> Long.compare(a.pos.asLong(), c.pos.asLong()));
        return uit;
    }

    private static boolean hoogste(Rand k, Map<Long, Rand> randen) {
        for (int dx = -AFSTAND; dx <= AFSTAND; dx++) {
            for (int dz = -AFSTAND; dz <= AFSTAND; dz++) {
                if (dx == 0 && dz == 0) {
                    continue;
                }
                Rand o = randen.get(BlockPos.asLong(k.l.getX() + dx, k.l.getY(), k.l.getZ() + dz));
                if (o != null && o.prio > k.prio) {
                    return false;
                }
            }
        }
        return true;
    }

    /** A fixed pseudo-random priority per tile (the same in every cell's run). */
    private static long prio(BlockPos l) {
        long v = l.asLong() * 0x9E3779B97F4A7C15L;
        v ^= v >>> 31;
        v *= 0xBF58476D1CE4E5B9L;
        return v ^ (v >>> 29);
    }

    /** The y range (feet) of a cell's pieces. */
    static int[] yBereik(GsWereldPakket p, int i, int j) {
        TreeSet<Integer> lagen = p.stukken.get(GsWereldPakket.cel(i, j));
        if (lagen == null) {
            return new int[] {GsWereldLader.ZEE_BODEM + 1, GsWereldLader.ZEE_TOP + 1};
        }
        return new int[] {p.yVan(lagen.first()) + 1, p.yVan(lagen.last()) + p.maatY};
    }

    /** The standable tiles (feet y) in a column, high to low. */
    static List<Integer> tegels(GsPad.Raster r, BlockGetter b, int x, int z, int yLaag, int yHoog, BlockPos.MutableBlockPos m) {
        List<Integer> l = new ArrayList<>(2);
        BlockState boven = b.getBlockState(m.set(x, yHoog, z));
        for (int y = yHoog - 1; y >= yLaag; y--) {
            BlockState hier = b.getBlockState(m.set(x, y, z));
            BlockState onder = b.getBlockState(m.set(x, y - 1, z));
            if (!onder.isAir() && (hier.isAir() || !hier.isCollisionShapeFullBlock(b, m.set(x, y, z))) && (boven.isAir() || !boven.isCollisionShapeFullBlock(b,
                    m.set(x, y + 1, z))) && r.staanbaar(new BlockPos(x, y, z))) {
                l.add(y);
            }
            boven = hier;
        }
        return l;
    }

    /** Is the hard edge from the low tile l up to the high tile h (direction (dx, dz)) a place for a trede? */
    static boolean geschikt(GsPad.Raster r, BlockGetter b, Info info, BlockPos l, BlockPos h, int dx, int dz) {
        if (h.getY() != l.getY() + 1 || r.h(h) < h.getY() - 0.07) {
            return false;   // (the high floor a full block (or a dirt path), exactly one above the low tile's block)
        }
        if (info.inArena(l) || info.inArena(h) || info.plek(l) || info.plek(h)) {
            return false;
        }
        BlockPos top = h.below();
        BlockState s = b.getBlockState(top);
        if (!(s.isCollisionShapeFullBlock(b, top) || s.getBlock() instanceof DirtPathBlock) || s.getBlock() instanceof EntityBlock || s.getBlock() instanceof LeavesBlock || !s.getFluidState().isEmpty()) {
            return false;   // (a plain full block only)
        }
        if (dak(b, l) || dak(b, h)) {
            return false;
        }
        // the high side is ground: beyond the ledge it goes on at its height, or up again (a terrace); not down (a wall top, a bench)
        BlockPos verder = r.stap(h, dx, dz);
        if (verder != null) {
            return Math.abs(r.h(verder) - r.h(h)) <= 0.51 || r.h(verder) > r.h(h);
        }
        BlockPos hoger = r.hardeRand(h, dx, dz);
        return hoger != null && hoger.getY() == h.getY() + 1;
    }

    /** A roof (or a wall top): air somewhere in the 6 blocks under the floor and open sky above (no stairs on roofs). */
    static boolean dak(BlockGetter b, BlockPos t) {
        boolean hol = false;
        for (int y = t.getY() - 2; y >= t.getY() - 7 && !hol; y--) {
            hol = b.getBlockState(new BlockPos(t.getX(), y, t.getZ())).isAir();
        }
        if (!hol) {
            return false;
        }
        for (int y = t.getY() + 2; y <= t.getY() + 12; y++) {
            if (!b.getBlockState(new BlockPos(t.getX(), y, t.getZ())).isAir()) {
                return false;
            }
        }
        return true;
    }

    // =====================================================================================================================
    // the stair
    // =====================================================================================================================

    private static final Map<Block, BlockState> TRAPPEN = new HashMap<>();

    /** The bottom stair facing f (its low front away from f: you go up it going f) that matches this top block. */
    public static BlockState trede(BlockState top, Direction f) {
        BlockState s;
        synchronized (TRAPPEN) {
            s = TRAPPEN.computeIfAbsent(top.getBlock(), GsStapjes::zoekTrap);
        }
        s = s.setValue(StairBlock.FACING, f).setValue(StairBlock.HALF, Half.BOTTOM).setValue(StairBlock.SHAPE, StairsShape.STRAIGHT);
        return s.hasProperty(BlockStateProperties.WATERLOGGED) ? s.setValue(BlockStateProperties.WATERLOGGED, false) : s;
    }

    private static BlockState zoekTrap(Block blok) {
        Identifier id = BuiltInRegistries.BLOCK.getKey(blok);
        String n = id.getPath(), ns = id.getNamespace();
        String vast = switch (n) {
            case "grass_block", "moss_block", "podzol", "mycelium", "pale_moss_block" -> "mossy_cobblestone_stairs";
            case "dirt", "coarse_dirt", "rooted_dirt", "dirt_path", "farmland", "mud", "packed_mud" -> "mud_brick_stairs";
            case "sand", "suspicious_sand" -> "smooth_sandstone_stairs";
            case "red_sand" -> "smooth_red_sandstone_stairs";
            case "gravel", "suspicious_gravel" -> "cobblestone_stairs";
            case "snow_block", "powder_snow", "ice", "packed_ice", "blue_ice" -> "polished_diorite_stairs";
            case "clay" -> "stone_stairs";
            case "netherrack" -> "nether_brick_stairs";
            case "smooth_stone" -> "stone_stairs";
            case "calcite" -> "polished_diorite_stairs";
            default -> null;
        };
        List<String> namen = new ArrayList<>();
        if (vast != null) {
            namen.add("minecraft:" + vast);
        }
        namen.add(ns + ":" + n + "_stairs");
        namen.add(ns + ":" + n + "_trap");
        for (String[] r : new String[][] {{"_planks", "_stairs"}, {"_bricks", "_brick_stairs"}, {"_tiles", "_tile_stairs"}, {"_block", "_stairs"},
                {"s", "_stairs"}, {"_blok", "_trap"}}) {
            if (n.endsWith(r[0])) {
                namen.add(ns + ":" + n.substring(0, n.length() - r[0].length()) + r[1]);
            }
        }
        for (String naam : namen) {
            Identifier k = Identifier.tryParse(naam);
            if (k == null) {
                continue;
            }
            var b = BuiltInRegistries.BLOCK.getOptional(k);
            if (b.isPresent() && b.get() instanceof StairBlock) {
                return b.get().defaultBlockState();
            }
        }
        return Blocks.COBBLESTONE_STAIRS.defaultBlockState();
    }

    // =====================================================================================================================
    // the world: arenas and plekken (per package)
    // =====================================================================================================================

    /** The boss arenas and the plek columns of a package. */
    static final class Info {
        final List<int[]> arenas = new ArrayList<>();
        final Map<Long, List<Integer>> plekken = new HashMap<>();

        /** In a boss arena: its rectangle, within 8 blocks of the boss's height (the Molshoop above the Molshopengangen is not). */
        boolean inArena(BlockPos b) {
            for (int[] a : arenas) {
                if (b.getX() >= a[0] && b.getX() <= a[2] && b.getZ() >= a[1] && b.getZ() <= a[3] && Math.abs(b.getY() - a[4]) <= 8) {
                    return true;
                }
            }
            return false;
        }

        /** Does a plek of the csv stand on this tile (its feet within 2 of t, same column)? */
        boolean plek(BlockPos t) {
            List<Integer> l = plekken.get(kolom(t.getX(), t.getZ()));
            if (l != null) {
                for (int y : l) {
                    if (Math.abs(y + 1 - t.getY()) <= 2) {
                        return true;
                    }
                }
            }
            return false;
        }
    }

    static long kolom(int x, int z) {
        return ((long) x << 32) ^ (z & 0xffffffffL);
    }

    @Nullable
    private static GsWereldPakket infoVan;
    @Nullable
    private static Info info;

    static synchronized Info info(GsWereldPakket p) {
        if (infoVan != p || info == null) {
            Info n = new Info();
            for (GsPlek pl : p.plekken) {
                if (pl.soort().equals("baas")) {
                    int[] a = pl.arena();
                    if (a != null) {
                        n.arenas.add(new int[] {a[0], a[1], a[2], a[3], pl.y() + 1});
                    }
                }
                n.plekken.computeIfAbsent(kolom(pl.x(), pl.z()), k -> new ArrayList<>()).add(pl.y());
            }
            info = n;
            infoVan = p;
        }
        return info;
    }

    // =====================================================================================================================
    // in the world (the lader)
    // =====================================================================================================================

    @Nullable
    private static GsPakketBlik blik;

    /** The raw package of the server (one, kept: its LRU of pieces), for the lader. */
    static synchronized GsPakketBlik blik(ServerLevel level, GsWereldPakket p) {
        if (blik == null || blik.p != p) {
            blik = new GsPakketBlik(level.getServer(), p);
        }
        return blik;
    }

    static synchronized void vergeet() {
        blik = null;
        info = null;
        infoVan = null;
    }

    /** After a cell is placed: its tredes in the world (moved by schuif in game tests). Returns how many blocks changed. */
    public static int zet(ServerLevel level, GsWereldPakket p, int i, int j, BlockPos schuif) {
        if (!aan) {
            return 0;
        }
        List<Stapje> l = voorCel(blik(level, p), i, j);
        for (Stapje s : l) {
            level.setBlock(s.pos().offset(schuif), s.state(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
        return l.size();
    }
}
