package nl.juiced.guhs.feature.guhscape.baas3;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Builds a practice arena with code ({@link Baas3Arena} for the plan), each in the style of its boss's place:
 * <ul>
 *   <li><b>mijnworm</b>, De wormkamer: a mine cave of stone and tuff, timber props and lanterns on the walls, a mine cart by the
 *   entrance, the four corners propped up;</li>
 *   <li><b>roetsnoet</b>, Het uitgebrande eilandje: black basalt and blackstone, magma cracks in the walls, burnt stumps;</li>
 *   <li><b>prutsel</b>, De steencirkel: grass and a ring of standing stones, a wizard's lectern and a cauldron behind the stones.</li>
 * </ul>
 * Pink guh ears on the opening. No roof (the camera looks from above). Flat everywhere: no step up anywhere.
 */
public final class Baas3Bouw {
    /** Raise to have the arenas built again. */
    public static final int VERSIE = 1;

    private Baas3Bouw() {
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

    /** The floor of the room (never gravel in the wormkamer: gravel is the Mijnworm's trembling ground). */
    private static BlockState vloer(String id, int x, int z) {
        int h = h(x, z, 13);
        return switch (id) {
            case "mijnworm" -> h < 3 ? Blocks.COBBLESTONE.defaultBlockState() : h < 5 ? Blocks.TUFF.defaultBlockState()
                    : h < 7 ? Blocks.ANDESITE.defaultBlockState() : Blocks.STONE.defaultBlockState();
            case "roetsnoet" -> h < 3 ? Blocks.BLACKSTONE.defaultBlockState() : h < 5 ? Blocks.SMOOTH_BASALT.defaultBlockState()
                    : h < 6 ? Blocks.COARSE_DIRT.defaultBlockState() : Blocks.BASALT.defaultBlockState();
            default -> h < 2 ? Blocks.MOSS_BLOCK.defaultBlockState() : Blocks.GRASS_BLOCK.defaultBlockState();
        };
    }

    private static BlockState muur(String id, int x, int y, int z) {
        int h = h(x + y * 7, z, 11);
        return switch (id) {
            case "mijnworm" -> h < 3 ? Blocks.COBBLESTONE.defaultBlockState() : h < 5 ? Blocks.TUFF.defaultBlockState() : Blocks.STONE.defaultBlockState();
            case "roetsnoet" -> h < 1 ? Blocks.MAGMA_BLOCK.defaultBlockState() : h < 5 ? Blocks.BLACKSTONE.defaultBlockState() : Blocks.BASALT.defaultBlockState();
            default -> y == 1 ? (h < 4 ? Blocks.MOSSY_COBBLESTONE.defaultBlockState() : Blocks.COBBLESTONE.defaultBlockState())
                    : Blocks.AIR.defaultBlockState();
        };
    }

    private static int hoogte(String id) {
        return switch (id) {
            case "mijnworm" -> 5;
            case "roetsnoet" -> 2;
            default -> 1;
        };
    }

    /** The whole arena (cleared first). */
    public static void bouw(ServerLevel level, Baas3Arena a) {
        B b = new B(level, a.o());
        String id = a.id();
        int w = a.halfB(), zMax = a.zMax();
        b.vul(-w - 3, w + 3, -2, 10, -3, zMax + 3, Blocks.AIR.defaultBlockState());
        for (int x = -w - 1; x <= w + 1; x++) {
            for (int z = -1; z <= zMax + 1; z++) {
                b.zet(x, -1, z, Blocks.STONE.defaultBlockState());
                boolean ingang = Math.abs(x) <= 2 && z >= 0 && z <= 5, kamer = Math.abs(x) <= w && z >= Baas3Arena.KAMER_Z && z <= zMax;
                b.zet(x, 0, z, ingang || kamer ? vloer(id, x, z) : "prutsel".equals(id) ? Blocks.DIRT.defaultBlockState() : Blocks.STONE.defaultBlockState());
            }
        }
        int hg = hoogte(id);
        for (int y = 1; y <= hg; y++) {
            for (int z = -1; z <= 5; z++) {
                b.zet(-3, y, z, muur(id, -3, y, z));
                b.zet(3, y, z, muur(id, 3, y, z));
            }
            for (int x = -3; x <= 3; x++) {
                b.zet(x, y, -1, muur(id, x, y, -1));
            }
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
        for (int[] o : a.obstakels()) {
            switch (id) {
                case "mijnworm" -> {   // (a timber prop holding up the corner)
                    b.zet(o[0], 1, o[1], Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState());
                    b.zet(o[0], 2, o[1], Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState());
                    b.zet(o[0], 3, o[1], Blocks.SPRUCE_PLANKS.defaultBlockState());
                    b.zet(o[0], 4, o[1], Blocks.LANTERN.defaultBlockState());
                }
                case "roetsnoet" -> {   // (a burnt stump, still smoking)
                    b.zet(o[0], 1, o[1], Blocks.BLACKSTONE.defaultBlockState());
                    b.zet(o[0], 2, o[1], Blocks.CAMPFIRE.defaultBlockState());
                }
                default -> {   // (a standing stone)
                    b.zet(o[0], 1, o[1], Blocks.STONE_BRICKS.defaultBlockState());
                    b.zet(o[0], 2, o[1], Blocks.MOSSY_STONE_BRICKS.defaultBlockState());
                    b.zet(o[0], 3, o[1], Blocks.CHISELED_STONE_BRICKS.defaultBlockState());
                }
            }
        }
        versier(b, id, w, zMax, hg);
    }

    /** The boss's own touches (only on walls and outside the walkable floor). */
    private static void versier(B b, String id, int w, int zMax, int hg) {
        switch (id) {
            case "mijnworm" -> {
                for (int z = 8; z <= zMax; z += 4) {
                    b.zet(-w - 1, 3, z, Blocks.LANTERN.defaultBlockState());
                    b.zet(w + 1, 3, z, Blocks.LANTERN.defaultBlockState());
                }
                for (int x = -w - 1; x <= w + 1; x += 3) {   // (gold in the back wall: "MIJN!")
                    b.zet(x, 2, zMax + 1, Blocks.GOLD_ORE.defaultBlockState());
                    b.zet(x + 1, 4, zMax + 1, Blocks.IRON_ORE.defaultBlockState());
                }
                b.zet(-3, hg + 1, 2, Blocks.LANTERN.defaultBlockState());
                b.zet(3, hg + 1, 2, Blocks.LANTERN.defaultBlockState());
            }
            case "roetsnoet" -> {
                for (int z = 7; z <= zMax; z += 3) {
                    b.zet(-w - 1, hg + 1, z, Blocks.SOUL_FIRE.defaultBlockState());
                    b.zet(w + 1, hg + 1, z, Blocks.SOUL_FIRE.defaultBlockState());
                    b.zet(-w - 1, hg, z, Blocks.SOUL_SOIL.defaultBlockState());
                    b.zet(w + 1, hg, z, Blocks.SOUL_SOIL.defaultBlockState());
                }
                b.zet(0, hg + 1, zMax + 1, Blocks.GOLD_BLOCK.defaultBlockState());   // (his tiny hoard)
                b.zet(-1, hg + 1, zMax + 1, Blocks.RAW_GOLD_BLOCK.defaultBlockState());
                b.zet(1, hg + 1, zMax + 1, Blocks.RAW_GOLD_BLOCK.defaultBlockState());
            }
            default -> {
                b.vul(-3, 3, -1, -1, zMax + 2, zMax + 3, Blocks.STONE.defaultBlockState());   // (a patch behind the stones)
                b.vul(-3, 3, 0, 0, zMax + 2, zMax + 3, Blocks.GRASS_BLOCK.defaultBlockState());
                b.zet(0, 1, zMax + 2, Blocks.LECTERN.defaultBlockState());   // (the wizard who misspoke left his book)
                b.zet(-2, 1, zMax + 2, Blocks.CAULDRON.defaultBlockState());
                b.zet(2, 1, zMax + 2, Blocks.PURPLE_CANDLE.defaultBlockState()
                        .setValue(net.minecraft.world.level.block.CandleBlock.CANDLES, 3).setValue(net.minecraft.world.level.block.CandleBlock.LIT, true));
                for (int x = -w; x <= w; x += 2) {
                    b.zet(x, 2, zMax + 1, Blocks.POTTED_PINK_TULIP.defaultBlockState());
                }
                b.zet(-3, 2, 2, Blocks.LANTERN.defaultBlockState());
                b.zet(3, 2, 2, Blocks.LANTERN.defaultBlockState());
            }
        }
    }
}
