package nl.juiced.guhs.feature.guhscape.wereld;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.phys.AABB;
import nl.juiced.guhs.feature.guhscape.mob.GsKip;

/**
 * The hand-built test area of the POC (in {@code guhs:guhscape}, around 0,64,0): grass with a dirt path, four trees on the west side
 * (three normal ones and an oak that needs Houthakken 15), a fenced chicken pen on the east side (4 chickens), a bank booth by the path
 * and a pond. Built once ({@link #zorg}, version {@link #VERSIE} in {@link GsWereldData}); {@code /guhs guhscape reset} builds it anew.
 * Player feet stand at y = 64 (grass top at 63). North (-z) is up on the screen at the start.
 */
public final class GsTestgebied {
    public static final int VERSIE = 1;
    public static final int GROND = 63, HALF = 36;
    public static final BlockPos SPAWN = new BlockPos(0, 64, 3);
    public static final float SPAWN_YAW = 180f;
    /** The bank booth: the counter blocks (polished andesite) x 5..9 at z = 8, y = 64. */
    public static final int LOKET_X0 = 5, LOKET_X1 = 9, LOKET_Z = 8;
    public static final BlockPos HOK = new BlockPos(11, 64, -9);
    public static final int HOK_STRAAL = 4;

    private GsTestgebied() {
    }

    /** Builds the area when it is not there yet (or an older version). */
    public static void zorg(ServerLevel level) {
        if (onderWereld()) {
            return;   // (golf 4 lader: the world package covers it; building it would cut a flat square out of the new world)
        }
        if (GsWereldData.van(level).gebouwd < VERSIE) {
            herbouw(level);
        }
    }

    /** Golf 4 lader: does the world package's frame cover the test area (x/z -38..37)? Then it is never built. */
    public static boolean onderWereld() {
        return nl.juiced.guhs.feature.guhscape.wereld.lader.GsPlekken.bedekt(-HALF - 2, -HALF - 2, HALF + 1, HALF + 1);
    }

    /** Clears the area and builds it from scratch (trees standing, the chickens new). */
    public static void herbouw(ServerLevel level) {
        if (onderWereld()) {
            return;   // (golf 4 lader)
        }
        GsWereldData d = GsWereldData.van(level);
        AABB doos = new AABB(-HALF - 2, GROND - 8, -HALF - 2, HALF + 2, GROND + 30, HALF + 2);
        for (var e : level.getEntitiesOfClass(GsKip.class, doos)) {
            e.discard();
        }
        for (var e : level.getEntitiesOfClass(ItemEntity.class, doos)) {
            e.discard();
        }
        BlockState lucht = Blocks.AIR.defaultBlockState();
        BlockState gras = Blocks.GRASS_BLOCK.defaultBlockState(), aarde = Blocks.DIRT.defaultBlockState(), steen = Blocks.STONE.defaultBlockState();
        int vlag = Block.UPDATE_CLIENTS;
        for (int x = -HALF; x < HALF; x++) {
            for (int z = -HALF; z < HALF; z++) {
                for (int y = GROND + 1; y <= GROND + 14; y++) {
                    zet(level, x, y, z, lucht, vlag);
                }
                zet(level, x, GROND, z, gras, vlag);
                zet(level, x, GROND - 1, z, aarde, vlag);
                zet(level, x, GROND - 2, z, aarde, vlag);
                zet(level, x, GROND - 3, z, steen, vlag);
            }
        }
        // the pond (south-west): water with a sandy rim
        for (int x = -16; x <= -4; x++) {
            for (int z = 4; z <= 15; z++) {
                double r = Math.sqrt((x + 10) * (x + 10) + (z - 9.5) * (z - 9.5) * 1.3);
                if (r <= 3.6) {
                    zet(level, x, GROND, z, Blocks.WATER.defaultBlockState(), vlag);
                    zet(level, x, GROND - 1, z, Blocks.WATER.defaultBlockState(), vlag);
                    zet(level, x, GROND - 2, z, Blocks.SAND.defaultBlockState(), vlag);
                } else if (r <= 4.7) {
                    zet(level, x, GROND, z, Blocks.SAND.defaultBlockState(), vlag);
                }
            }
        }
        // the path: east-west through the middle, a branch north to the pen's gate, a branch south to the bank
        BlockState pad = Blocks.DIRT_PATH.defaultBlockState();
        for (int x = -30; x <= 30; x++) {
            for (int z = 0; z <= 1; z++) {
                zet(level, x, GROND, z, pad, vlag);
            }
        }
        for (int z = -3; z <= -1; z++) {
            zet(level, 10, GROND, z, pad, vlag);
            zet(level, 11, GROND, z, pad, vlag);
        }
        for (int z = 2; z <= 6; z++) {
            zet(level, 6, GROND, z, pad, vlag);
            zet(level, 7, GROND, z, pad, vlag);
        }
        // a little grass and flowers (fixed pattern), never on the path, the pen or near the trees
        RandomSource r = RandomSource.create(1114L);
        for (int x = -HALF; x < HALF; x++) {
            for (int z = -HALF; z < HALF; z++) {
                float f = r.nextFloat();
                BlockPos onder = new BlockPos(x, GROND, z);
                if (!level.getBlockState(onder).is(Blocks.GRASS_BLOCK) || bij(x, z, 5, 16, -15, -3) || bij(x, z, 3, 10, 6, 9)) {
                    continue;
                }
                if (f < 0.05f) {
                    zet(level, x, GROND + 1, z, Blocks.SHORT_GRASS.defaultBlockState(), vlag);
                } else if (f < 0.058f) {
                    zet(level, x, GROND + 1, z, (r.nextBoolean() ? Blocks.DANDELION : Blocks.POPPY).defaultBlockState(), vlag);
                }
            }
        }
        // the trees (west): three normal ones and an oak
        d.bomen.clear();
        boom(level, d, new BlockPos(-10, 64, -6), GsBoom.Soort.BOOM);
        boom(level, d, new BlockPos(-17, 64, -3), GsBoom.Soort.BOOM);
        boom(level, d, new BlockPos(-11, 64, -14), GsBoom.Soort.BOOM);
        boom(level, d, new BlockPos(-21, 64, -13), GsBoom.Soort.EIK);
        // the chicken pen (east): a fence with a gap of 2 in the south side, by the path
        BlockState hek = Blocks.OAK_FENCE.defaultBlockState();
        int x0 = HOK.getX() - HOK_STRAAL - 1, x1 = HOK.getX() + HOK_STRAAL + 1, z0 = HOK.getZ() - HOK_STRAAL - 1, z1 = HOK.getZ() + HOK_STRAAL + 1;
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                boolean rand = x == x0 || x == x1 || z == z0 || z == z1;
                boolean poort = z == z1 && (x == 10 || x == 11);
                if (rand && !poort) {
                    zet(level, x, GROND + 1, z, hek, vlag);
                } else if (!rand) {
                    zet(level, x, GROND + 1, z, lucht, vlag);
                    if (r.nextFloat() < 0.15f) {
                        zet(level, x, GROND, z, Blocks.COARSE_DIRT.defaultBlockState(), vlag);
                    }
                }
            }
        }
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                BlockPos p = new BlockPos(x, GROND + 1, z);
                BlockState s = level.getBlockState(p);
                if (s.is(Blocks.OAK_FENCE)) {
                    level.setBlock(p, Block.updateFromNeighbourShapes(s, level, p), vlag);
                }
            }
        }
        d.hokken.clear();
        d.hokken.add(new GsWereldData.Hok(HOK, HOK_STRAAL, 4));
        // the bank booth (south of the path): a counter, a window, a roof and a back wall
        BlockState toonbank = Blocks.POLISHED_ANDESITE.defaultBlockState();
        BlockState muur = Blocks.STONE_BRICKS.defaultBlockState();
        BlockState dak = Blocks.SPRUCE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM);
        for (int x = LOKET_X0 - 1; x <= LOKET_X1 + 1; x++) {
            boolean kant = x == LOKET_X0 - 1 || x == LOKET_X1 + 1;
            zet(level, x, GROND + 1, LOKET_Z, kant ? muur : toonbank, vlag);
            zet(level, x, GROND + 2, LOKET_Z, kant ? muur : Blocks.AIR.defaultBlockState(), vlag);
            zet(level, x, GROND + 1, LOKET_Z + 1, muur, vlag);
            zet(level, x, GROND + 2, LOKET_Z + 1, muur, vlag);
            zet(level, x, GROND + 3, LOKET_Z + 1, muur, vlag);
            zet(level, x, GROND + 3, LOKET_Z, Blocks.SPRUCE_PLANKS.defaultBlockState(), vlag);
            for (int z = LOKET_Z - 1; z <= LOKET_Z + 1; z++) {
                zet(level, x, GROND + 4, z, dak, vlag);
            }
        }
        zet(level, (LOKET_X0 + LOKET_X1) / 2, GROND + 2, LOKET_Z + 1, Blocks.PINK_WOOL.defaultBlockState(), vlag);   // (a pink guh banner-ish)
        d.gebouwd = VERSIE;
        d.vuil();
    }

    private static boolean bij(int x, int z, int x0, int x1, int z0, int z1) {
        return x >= x0 && x <= x1 && z >= z0 && z <= z1;
    }

    private static void boom(Level level, GsWereldData d, BlockPos stam, GsBoom.Soort soort) {
        GsBoom b = new GsBoom(stam, soort);
        b.bouw(level);
        d.bomen.add(b);
    }

    private static void zet(Level level, int x, int y, int z, BlockState s, int vlag) {
        level.setBlock(new BlockPos(x, y, z), s, vlag);
    }

    /** Is this block part of the bank booth? */
    public static boolean isLoket(Level level, BlockPos p) {
        return p.getX() >= LOKET_X0 - 1 && p.getX() <= LOKET_X1 + 1 && p.getZ() >= LOKET_Z && p.getZ() <= LOKET_Z + 1
                && p.getY() >= GROND + 1 && p.getY() <= GROND + 4;
    }
}
