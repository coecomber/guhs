package nl.juiced.guhs.feature.guhscape.baas;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CandleBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * Builds a practice arena with code ({@link BaasArena} for the plan), each in the style of its boss's place:
 * <ul>
 *   <li><b>takkenkroon</b>, Het Keienhol: a pit of gravel and stone in a cave, boulders in the corners;</li>
 *   <li><b>spierbal</b>, De Stierenwei: a fenced meadow with troughs (two nooks between troughs where he cannot reach you);</li>
 *   <li><b>mosmoeke</b>, De Overwoekerde Kas: moss, glass walls on mossy bricks, four flowering plant tubs;</li>
 *   <li><b>baron_bloedworst</b>, De crypte: deepslate, a red carpet, pillars with candles.</li>
 * </ul>
 * Pink guh ears on the opening. No roof (the camera looks from above). Flat everywhere: no step up anywhere.
 */
public final class BaasBouw {
    /** Raise to have the arenas built again. */
    public static final int VERSIE = 1;

    private BaasBouw() {
    }

    private record B(ServerLevel level, BlockPos o) {
        void zet(int dx, int dy, int dz, BlockState st) {
            level.setBlock(o.offset(dx, dy, dz), st, Block.UPDATE_CLIENTS);
        }

        void vul(int x0, int x1, int y0, int y1, int z0, int z1, BlockState st) {
            for (int x = x0; x <= x1; x++) {
                for (int y = y0; y <= y1; y++) {
                    for (int z = z0; z <= z1; z++) {
                        zet(x, y, z, st);
                    }
                }
            }
        }
    }

    private static int h(int x, int z, int mod) {
        return Math.floorMod(x * 734287 + z * 912931 + (x * z) * 31, mod);
    }

    private static BlockState vloer(String id, int x, int z) {
        int h = h(x, z, 13);
        return switch (id) {
            case "takkenkroon" -> h < 3 ? Blocks.GRAVEL.defaultBlockState() : h < 5 ? Blocks.COBBLESTONE.defaultBlockState()
                    : h < 7 ? Blocks.ANDESITE.defaultBlockState() : h < 8 ? Blocks.TUFF.defaultBlockState() : Blocks.STONE.defaultBlockState();
            case "spierbal" -> h < 2 ? Blocks.COARSE_DIRT.defaultBlockState() : h < 3 ? Blocks.PODZOL.defaultBlockState() : Blocks.GRASS_BLOCK.defaultBlockState();
            case "mosmoeke" -> h < 3 ? Blocks.MOSSY_COBBLESTONE.defaultBlockState() : h < 4 ? Blocks.ROOTED_DIRT.defaultBlockState() : Blocks.MOSS_BLOCK.defaultBlockState();
            default -> x == 0 || Math.abs(x) == 1 && z > 5 ? Blocks.RED_WOOL.defaultBlockState()
                    : h < 3 ? Blocks.CRACKED_DEEPSLATE_TILES.defaultBlockState() : Blocks.DEEPSLATE_TILES.defaultBlockState();
        };
    }

    private static BlockState muur(String id, int x, int y, int z) {
        int h = h(x + y * 7, z, 11);
        return switch (id) {
            case "takkenkroon" -> h < 3 ? Blocks.COBBLESTONE.defaultBlockState() : h < 4 ? Blocks.MOSSY_COBBLESTONE.defaultBlockState() : Blocks.STONE.defaultBlockState();
            case "spierbal" -> y == 1 ? Blocks.OAK_FENCE.defaultBlockState() : Blocks.AIR.defaultBlockState();
            case "mosmoeke" -> y <= 1 ? (h < 4 ? Blocks.MOSSY_STONE_BRICKS.defaultBlockState() : Blocks.STONE_BRICKS.defaultBlockState()) : Blocks.GLASS.defaultBlockState();
            default -> h < 2 ? Blocks.CRACKED_DEEPSLATE_BRICKS.defaultBlockState() : Blocks.DEEPSLATE_BRICKS.defaultBlockState();
        };
    }

    private static int hoogte(String id) {
        return switch (id) {
            case "takkenkroon" -> 5;
            case "spierbal" -> 1;
            case "mosmoeke" -> 4;
            default -> 4;
        };
    }

    private static BlockState obstakel(String id, int x, int z) {
        return switch (id) {
            case "takkenkroon" -> Blocks.COBBLESTONE.defaultBlockState();
            case "spierbal" -> Blocks.COMPOSTER.defaultBlockState().setValue(BlockStateProperties.LEVEL_COMPOSTER, 3 + h(x, z, 4));
            case "mosmoeke" -> Blocks.FLOWERING_AZALEA.defaultBlockState();
            default -> Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState();
        };
    }

    /** The whole arena (cleared first). */
    public static void bouw(ServerLevel level, BaasArena a) {
        B b = new B(level, a.o());
        String id = a.id();
        int w = a.halfB(), zMax = a.zMax();
        b.vul(-w - 3, w + 3, -2, 10, -3, zMax + 3, Blocks.AIR.defaultBlockState());
        // floor: entrance (x -2..2, z 0..4), the opening (z 5), the room
        for (int x = -w - 1; x <= w + 1; x++) {
            for (int z = -1; z <= zMax + 1; z++) {
                b.zet(x, -1, z, Blocks.STONE.defaultBlockState());
                boolean ingang = Math.abs(x) <= 2 && z >= 0 && z <= 5, kamer = Math.abs(x) <= w && z >= BaasArena.KAMER_Z && z <= zMax;
                b.zet(x, 0, z, ingang || kamer ? vloer(id, x, z) : "spierbal".equals(id) ? Blocks.DIRT.defaultBlockState() : Blocks.STONE.defaultBlockState());
            }
        }
        int hg = hoogte(id);
        // walls of the entrance
        for (int y = 1; y <= hg; y++) {
            for (int z = -1; z <= 5; z++) {
                b.zet(-3, y, z, muur(id, -3, y, z));
                b.zet(3, y, z, muur(id, 3, y, z));
            }
            for (int x = -3; x <= 3; x++) {
                b.zet(x, y, -1, muur(id, x, y, -1));
            }
            // walls of the room
            for (int x = -w - 1; x <= w + 1; x++) {
                if (Math.abs(x) > 1) {
                    b.zet(x, y, 5, muur(id, x, y, 5));
                }
                b.zet(x, y, zMax + 1, muur(id, x, y, zMax + 1));
            }
            for (int z = 5; z <= zMax + 1; z++) {
                b.zet(-w - 1, y, z, muur(id, -w - 1, y, z));
                b.zet(w + 1, y, z, muur(id, w + 1, y, z));
            }
        }
        // pink guh ears on the opening
        b.zet(-2, hg + 1, 5, Blocks.PINK_CONCRETE.defaultBlockState());
        b.zet(2, hg + 1, 5, Blocks.PINK_CONCRETE.defaultBlockState());
        b.zet(-2, hg, 5, Blocks.PINK_TERRACOTTA.defaultBlockState());
        b.zet(2, hg, 5, Blocks.PINK_TERRACOTTA.defaultBlockState());
        // obstacles (troughs, tubs, pillars, boulders)
        for (int[] o : a.obstakels()) {
            b.zet(o[0], 1, o[1], obstakel(id, o[0], o[1]));
            if ("takkenkroon".equals(id) || "baron_bloedworst".equals(id)) {
                b.zet(o[0], 2, o[1], obstakel(id, o[0], o[1]));
            }
            if ("baron_bloedworst".equals(id)) {
                b.zet(o[0], 3, o[1], Blocks.RED_CANDLE.defaultBlockState().setValue(CandleBlock.CANDLES, 3).setValue(CandleBlock.LIT, true));
            }
        }
        versier(b, id, w, zMax, hg);
        fence(level, a, w, zMax);
    }

    /** The boss's own touches (only on walls and outside the walkable floor). */
    private static void versier(B b, String id, int w, int zMax, int hg) {
        switch (id) {
            case "takkenkroon" -> {
                // the bird's nest throne against the back wall, boulders on the rim of the pit
                b.zet(0, hg + 1, zMax + 1, Blocks.HAY_BLOCK.defaultBlockState());
                b.zet(-1, hg + 1, zMax + 1, Blocks.DEAD_BUSH.defaultBlockState());
                b.zet(1, hg + 1, zMax + 1, Blocks.DEAD_BUSH.defaultBlockState());
                for (int x = -w - 1; x <= w + 1; x += 3) {
                    b.zet(x, hg + 1, zMax + 1, Blocks.MOSSY_COBBLESTONE.defaultBlockState());
                }
                b.zet(-3, hg + 1, 2, Blocks.LANTERN.defaultBlockState());
                b.zet(3, hg + 1, 2, Blocks.LANTERN.defaultBlockState());
            }
            case "spierbal" -> {
                for (int z = 6; z <= zMax; z += 4) {
                    b.zet(-w - 1, 1, z, Blocks.OAK_LOG.defaultBlockState());
                    b.zet(w + 1, 1, z, Blocks.OAK_LOG.defaultBlockState());
                    b.zet(-w - 1, 2, z, Blocks.PINK_WOOL.defaultBlockState());
                    b.zet(w + 1, 2, z, Blocks.PINK_WOOL.defaultBlockState());
                }
                b.zet(0, 2, zMax + 1, Blocks.GOLD_BLOCK.defaultBlockState());   // (the champion's podium)
                b.zet(-1, 1, zMax + 1, Blocks.HAY_BLOCK.defaultBlockState());
                b.zet(1, 1, zMax + 1, Blocks.HAY_BLOCK.defaultBlockState());
                b.zet(0, 1, zMax + 1, Blocks.HAY_BLOCK.defaultBlockState());
            }
            case "mosmoeke" -> {
                for (int z = 6; z <= zMax; z += 3) {
                    b.zet(-w - 1, hg + 1, z, Blocks.MOSS_CARPET.defaultBlockState());
                    b.zet(w + 1, hg + 1, z, Blocks.MOSS_CARPET.defaultBlockState());
                }
                for (int x = -w; x <= w; x += 2) {
                    b.zet(x, hg + 1, zMax + 1, Blocks.POTTED_PINK_TULIP.defaultBlockState());
                }
                b.zet(-3, hg + 1, 2, Blocks.POTTED_AZALEA.defaultBlockState());
                b.zet(3, hg + 1, 2, Blocks.POTTED_FLOWERING_AZALEA.defaultBlockState());
            }
            default -> {
                for (int z = 7; z <= zMax; z += 3) {
                    b.zet(-w - 1, hg + 1, z, Blocks.CANDLE.defaultBlockState().setValue(CandleBlock.CANDLES, 2).setValue(CandleBlock.LIT, true));
                    b.zet(w + 1, hg + 1, z, Blocks.CANDLE.defaultBlockState().setValue(CandleBlock.CANDLES, 2).setValue(CandleBlock.LIT, true));
                }
                b.zet(0, hg + 1, zMax + 1, Blocks.GOLD_BLOCK.defaultBlockState());   // (the golden cross he hates)
                b.zet(-1, hg + 1, zMax + 1, Blocks.PINK_CANDLE.defaultBlockState().setValue(CandleBlock.CANDLES, 1).setValue(CandleBlock.LIT, true));
                b.zet(1, hg + 1, zMax + 1, Blocks.PINK_CANDLE.defaultBlockState().setValue(CandleBlock.CANDLES, 1).setValue(CandleBlock.LIT, true));
                b.zet(-3, hg + 1, 2, Blocks.SOUL_LANTERN.defaultBlockState());
                b.zet(3, hg + 1, 2, Blocks.SOUL_LANTERN.defaultBlockState());
            }
        }
    }

    /** Fences and walls connect to their neighbours. */
    private static void fence(ServerLevel level, BaasArena a, int w, int zMax) {
        for (int x = -w - 3; x <= w + 3; x++) {
            for (int z = -2; z <= zMax + 2; z++) {
                for (int y = 1; y <= 2; y++) {
                    BlockPos p = a.o().offset(x, y, z);
                    BlockState st = level.getBlockState(p);
                    if (st.is(Blocks.OAK_FENCE) || st.is(Blocks.GLASS_PANE)) {
                        level.setBlock(p, Block.updateFromNeighbourShapes(st, level, p), Block.UPDATE_CLIENTS);
                    }
                }
            }
        }
    }
}
