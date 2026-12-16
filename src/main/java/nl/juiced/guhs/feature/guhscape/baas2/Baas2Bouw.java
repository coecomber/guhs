package nl.juiced.guhs.feature.guhscape.baas2;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CandleBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;

/**
 * Builds the four practice arenas of bazenB with code (nothing in NBT), see {@link Baas2Arena} for the plans. Medieval and earthy with
 * guh accents (pink candles, guh ears on the entrances). Every walkable tile is level with the fight floor (no full-block steps), and
 * there is no roof: the camera looks from above.
 */
public final class Baas2Bouw {
    /** Raise to have the arenas built again. */
    public static final int VERSIE = 2;

    private Baas2Bouw() {
    }

    private static final class B {
        final ServerLevel level;
        final BlockPos o;

        B(ServerLevel level, BlockPos o) {
            this.level = level;
            this.o = o;
        }

        void zet(int dx, int dy, int dz, BlockState st) {
            level.setBlock(o.offset(dx, dy, dz), st, Block.UPDATE_CLIENTS);
        }

        void zet(int dx, int dy, int dz, Block b) {
            zet(dx, dy, dz, b.defaultBlockState());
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

        void vul(int x0, int x1, int y0, int y1, int z0, int z1, Block b) {
            vul(x0, x1, y0, y1, z0, z1, b.defaultBlockState());
        }

        /** A small hash: the same mix of blocks every build. */
        int h(int x, int z, int n) {
            return Math.floorMod(x * 734287 + z * 912931 + (x * z) * 31, n);
        }

        void kaars(int dx, int dy, int dz, int n) {
            zet(dx, dy, dz, Blocks.PINK_CANDLE.defaultBlockState().setValue(CandleBlock.CANDLES, n).setValue(CandleBlock.LIT, true));
        }

        void lantaarn(int dx, int dy, int dz) {
            zet(dx, dy, dz, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, false));
        }

        /** Two pink guh ears (top slabs) on both sides of an entrance at height y, x = +-dx. */
        void oortjes(int dx, int y, int z) {
            BlockState slab = Blocks.PINK_TERRACOTTA.defaultBlockState();
            zet(-dx, y, z, slab);
            zet(dx, y, z, slab);
            zet(-dx, y + 1, z, Blocks.PINK_WOOL);
            zet(dx, y + 1, z, Blocks.PINK_WOOL);
        }
    }

    public static void bouw(ServerLevel level, Baas2Arena a) {
        B b = new B(level, a.o);
        int r = a.id.equals(Baas2.HATSJOERAK) || a.id.equals(Baas2.ZEEVADS) ? 19 : 14;
        // clear the whole box, a solid foot under it
        b.vul(-r, r, -7, 14, -r, 19, Blocks.AIR);
        b.vul(-r, r, -8, -7, -r, 19, Blocks.STONE);
        switch (a.id) {
            case Baas2.MOL -> mol(b);
            case Baas2.ZEEVADS -> zee(b);
            case Baas2.DUTKRAB -> strand(b);
            default -> ijs(b);
        }
        // nothing that popped off during the build stays lying around
        level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,
                new net.minecraft.world.phys.AABB(a.o).inflate(r + 2, 24, r + 2)).forEach(net.minecraft.world.entity.Entity::discard);
    }

    /** Everything of the arena gone again (the game tests: no stone over other tests). */
    public static void sloop(ServerLevel level, Baas2Arena a) {
        B b = new B(level, a.o);
        int r = a.id.equals(Baas2.HATSJOERAK) || a.id.equals(Baas2.ZEEVADS) ? 19 : 14;
        b.vul(-r, r, -8, 14, -r, 19, Blocks.AIR);
    }

    // ---- Molshoopgrot: under the fields of the Hooilanden -----------------------------------------------------------------------

    private static void mol(B b) {
        b.vul(-13, 13, -6, -2, -13, 17, Blocks.DIRT);
        for (int x = -8; x <= 8; x++) {
            for (int z = -8; z <= 8; z++) {
                int h = b.h(x, z, 13);
                b.zet(x, -1, z, h < 3 ? Blocks.COARSE_DIRT : h < 4 ? Blocks.ROOTED_DIRT : h < 5 ? Blocks.PACKED_MUD : Blocks.DIRT);
            }
        }
        // the cave wall: earth, stone and tuff, 4 high, roots hanging in
        for (int x = -10; x <= 10; x++) {
            for (int z = -10; z <= 10; z++) {
                if (Math.abs(x) <= 8 && Math.abs(z) <= 8) {
                    continue;
                }
                if (z >= 9 && Math.abs(x) <= 1) {
                    continue;   // (the tunnel)
                }
                for (int y = -1; y <= 3; y++) {
                    int h = b.h(x + y, z, 7);
                    b.zet(x, y, z, h == 0 ? Blocks.TUFF : h == 1 ? Blocks.STONE : h == 2 ? Blocks.COARSE_DIRT : Blocks.DIRT);
                }
                if (Math.abs(x) == 9 || Math.abs(z) == 9) {
                    if (b.h(x, z, 3) == 0) {
                        b.zet(x, 4, z, Blocks.FARMLAND);   // (wheat on grass pops off at the next shape update: loose items)
                        b.zet(x, 5, z, Blocks.WHEAT.defaultBlockState().setValue(net.minecraft.world.level.block.CropBlock.AGE, 7));
                    } else {
                        b.zet(x, 4, z, Blocks.GRASS_BLOCK);
                    }
                }
            }
        }
        // root pillars (obstacles for him and you)
        for (int[] w : Baas2Arena.MOL_WORTELS) {
            b.vul(w[0], w[0], 0, 2, w[1], w[1], Blocks.MANGROVE_ROOTS);
            b.zet(w[0], 3, w[1], Blocks.ROOTED_DIRT);
            b.lantaarn(w[0], 4, w[1]);
        }
        // the tunnel south and the big molehill over the entrance
        for (int z = 9; z <= 13; z++) {
            for (int x = -1; x <= 1; x++) {
                b.zet(x, -1, z, b.h(x, z, 3) == 0 ? Blocks.COARSE_DIRT : Blocks.DIRT);
            }
            for (int y = -1; y <= 3; y++) {
                b.zet(-2, y, z, Blocks.DIRT);
                b.zet(2, y, z, Blocks.DIRT);
            }
        }
        b.vul(-2, 2, -1, 3, 14, 14, Blocks.DIRT);
        for (int dx = -4; dx <= 4; dx++) {   // (the hill: a round mound of coarse dirt behind the tunnel's end)
            for (int dz = 14; dz <= 18; dz++) {
                int hoog = 4 - (Math.abs(dx) + Math.abs(dz - 16)) / 2;
                if (hoog > 0) {
                    b.vul(dx, dx, -1, 2 + hoog, dz, dz, Blocks.COARSE_DIRT);
                }
            }
        }
        b.oortjes(2, 4, 13);
        b.zet(0, 4, 14, Blocks.HAY_BLOCK);
        // little things: mushrooms, potatoes along the wall, a pink candle on a stump
        b.zet(-8, 0, -8, Blocks.BROWN_MUSHROOM);
        b.zet(8, 0, 7, Blocks.RED_MUSHROOM);
        b.zet(-7, 4, 9, Blocks.HAY_BLOCK);
        b.kaars(-2, 4, 12, 3);
        b.kaars(2, 4, 12, 2);
        for (int x = -6; x <= 6; x += 3) {
            b.zet(x, 4, -10, Blocks.FARMLAND);
            b.zet(x, 5, -10, Blocks.POTATOES.defaultBlockState().setValue(net.minecraft.world.level.block.PotatoBlock.AGE, 7));
        }
        b.zet(0, 0, -9, Blocks.SHROOMLIGHT);
        b.zet(-9, 1, 0, Blocks.SHROOMLIGHT);
        b.zet(9, 1, 0, Blocks.SHROOMLIGHT);
    }

    // ---- Meeuwenrotsen: the sea, a rock platform and a pier ----------------------------------------------------------------------

    private static void zee(B b) {
        b.vul(-18, 18, -6, -2, -18, 17, Blocks.SAND);
        // the sea: 5 deep, gravel and sand on the bottom, some kelp
        for (int x = -17; x <= 17; x++) {
            for (int z = -17; z <= 3; z++) {
                if (Math.abs(x) <= 1 && z >= -5) {
                    continue;
                }
                b.zet(x, -6, z, b.h(x, z, 4) == 0 ? Blocks.GRAVEL : Blocks.SAND);
                b.vul(x, x, -5, -1, z, z, Blocks.WATER);
                if (b.h(x, z, 23) == 0 && (Math.abs(x) > 9 || z < -10)) {
                    b.zet(x, -5, z, Blocks.KELP_PLANT);
                    b.zet(x, -4, z, Blocks.KELP);
                }
            }
        }
        // the rock platform (the Meeuwenrotsen) and the cliffs around it
        for (int x = -12; x <= 12; x++) {
            for (int z = 4; z <= 13; z++) {
                boolean vloer = Math.abs(x) <= 9 && z <= 9 || Math.abs(x) <= 1 && z <= 13;
                int h = b.h(x, z, 9);
                b.vul(x, x, -5, -2, z, z, Blocks.STONE);
                if (vloer) {
                    b.zet(x, -1, z, h < 3 ? Blocks.ANDESITE : h < 5 ? Blocks.STONE : h < 6 ? Blocks.DIORITE : Blocks.POLISHED_ANDESITE);
                } else {
                    for (int y = -1; y <= 2; y++) {
                        b.zet(x, y, z, b.h(x + y, z, 5) == 0 ? Blocks.CALCITE : b.h(x, z + y, 3) == 0 ? Blocks.ANDESITE : Blocks.STONE);
                    }
                }
            }
        }
        b.vul(-2, 2, -1, 2, 14, 14, Blocks.STONE);
        // gull droppings and nests on the cliffs (calcite and hay), pink candles at the steps
        b.zet(-11, 3, 6, Blocks.HAY_BLOCK);
        b.zet(11, 3, 8, Blocks.HAY_BLOCK);
        b.zet(-11, 3, 11, Blocks.CALCITE);
        b.kaars(-2, 3, 12, 3);
        b.kaars(2, 3, 12, 2);
        b.oortjes(2, 3, 13);
        // the pier: planks over posts
        for (int z = -5; z <= 3; z++) {
            for (int x = -1; x <= 1; x++) {
                b.zet(x, -1, z, Blocks.SPRUCE_PLANKS);
                b.vul(x, x, -5, -2, z, z, Math.abs(x) == 1 && Math.floorMod(z, 3) == 0 ? Blocks.SPRUCE_LOG : Blocks.WATER);
                b.zet(x, -6, z, Blocks.SAND);
            }
        }
        b.lantaarn(-1, 0, -5);
        b.lantaarn(1, 0, -5);
        // far rocks in the sea (a gull stone, out of his way)
        b.vul(-15, -14, -5, 1, -14, -13, Blocks.STONE);
        b.zet(-15, 2, -14, Blocks.CALCITE);
        b.vul(14, 15, -5, 0, -12, -11, Blocks.ANDESITE);
        // the sea walls far out, so the water stays in
        for (int x = -18; x <= 18; x++) {
            b.vul(x, x, -6, -1, -18, -18, Blocks.STONE);
        }
        for (int z = -18; z <= 3; z++) {
            b.vul(-18, -18, -6, -1, z, z, Blocks.STONE);
            b.vul(18, 18, -6, -1, z, z, Blocks.STONE);
        }
    }

    // ---- Dutkrabbenstrand: sand, rocks, the sea north, a cove south -------------------------------------------------------------

    private static void strand(B b) {
        b.vul(-13, 13, -6, -2, -13, 17, Blocks.SANDSTONE);
        for (int x = -8; x <= 8; x++) {
            for (int z = -8; z <= 8; z++) {
                b.zet(x, -1, z, b.h(x, z, 11) == 0 ? Blocks.SUSPICIOUS_SAND : Blocks.SAND);
            }
        }
        for (int x = -4; x <= 4; x++) {
            for (int z = 9; z <= 13; z++) {
                b.zet(x, -1, z, Blocks.SAND);
            }
        }
        // the sea north (shallow, sea pickles), walls of sandstone around the rest
        for (int x = -12; x <= 12; x++) {
            for (int z = -13; z <= -9; z++) {
                b.vul(x, x, -4, -1, z, z, Blocks.WATER);
                b.zet(x, -5, z, Blocks.SAND);
                if (b.h(x, z, 9) == 0) {
                    b.zet(x, -4, z, Blocks.SEA_PICKLE);
                }
            }
        }
        for (int x = -12; x <= 12; x++) {
            b.vul(x, x, -5, -1, -14, -14, Blocks.SANDSTONE);
        }
        for (int z = -13; z <= 15; z++) {
            for (int x : new int[] {-12, -11, -10, -9, 9, 10, 11, 12}) {
                if (z <= -9 || z >= 9 && Math.abs(x) <= 4) {
                    continue;
                }
                for (int y = -1; y <= 1; y++) {
                    b.zet(x, y, z, b.h(x + y, z, 4) == 0 ? Blocks.SMOOTH_SANDSTONE : Blocks.SANDSTONE);
                }
            }
        }
        for (int z = 9; z <= 14; z++) {
            for (int x : new int[] {-6, -5, 5, 6}) {
                b.vul(x, x, -1, 1, z, z, Blocks.SANDSTONE);
            }
        }
        b.vul(-4, 4, -1, 1, 14, 14, Blocks.SANDSTONE);
        // rocks on the beach (obstacles)
        for (int[] r : Baas2Arena.KRAB_ROTSEN) {
            b.zet(r[0], 0, r[1], Blocks.MOSSY_COBBLESTONE);
            b.zet(r[0], 1, r[1], Blocks.COBBLESTONE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM));
        }
        // a striped beach towel and a parasol on the walls, pink candles at the cove
        for (int x = -11; x <= -10; x++) {
            for (int z = 2; z <= 4; z++) {
                b.zet(x, 2, z, (z & 1) == 0 ? Blocks.PINK_CARPET : Blocks.WHITE_CARPET);
            }
        }
        b.vul(11, 11, 2, 4, -3, -3, Blocks.OAK_FENCE);
        b.vul(10, 12, 5, 5, -4, -2, Blocks.PINK_WOOL);
        b.kaars(-4, 2, 14, 3);
        b.kaars(4, 2, 14, 2);
        b.oortjes(1, 2, 14);
    }

    // ---- IJseilandje: ice, the cave wall north, water around, a jetty south -----------------------------------------------------

    private static void ijs(B b) {
        b.vul(-18, 18, -6, -2, -18, 18, Blocks.STONE);
        for (int x = -17; x <= 17; x++) {
            for (int z = -17; z <= 17; z++) {
                boolean eiland = Math.abs(x) <= 11 && Math.abs(z) <= 11;
                boolean steiger = Math.abs(x) <= 1 && z >= 12 && z <= 16;
                if (eiland) {
                    int h = b.h(x, z, 7);
                    b.zet(x, -1, z, h < 2 ? Blocks.SNOW_BLOCK : h < 3 ? Blocks.BLUE_ICE : Blocks.PACKED_ICE);
                    b.vul(x, x, -5, -2, z, z, Blocks.PACKED_ICE);
                } else if (!steiger) {
                    b.vul(x, x, -4, -1, z, z, Blocks.WATER);
                    b.zet(x, -5, z, Blocks.GRAVEL);
                    if (b.h(x, z, 13) == 0) {
                        b.zet(x, -1, z, Blocks.ICE);   // (ice floes)
                    }
                }
            }
        }
        // the jetty to the boat
        for (int z = 12; z <= 16; z++) {
            for (int x = -1; x <= 1; x++) {
                b.zet(x, -1, z, Blocks.SPRUCE_PLANKS);
                b.vul(x, x, -4, -2, z, z, Math.abs(x) == 1 && (z & 1) == 0 ? Blocks.SPRUCE_LOG : Blocks.WATER);
            }
        }
        b.zet(-1, 0, 16, Blocks.SPRUCE_FENCE);
        b.zet(1, 0, 16, Blocks.SPRUCE_FENCE);
        b.lantaarn(-1, 1, 16);
        b.lantaarn(1, 1, 16);
        b.vul(-3, 3, -1, -1, 17, 18, Blocks.SPRUCE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP));   // (the little boat)
        b.zet(0, 0, 18, Blocks.WHITE_WOOL);
        // the ice cave wall north, with a dark mouth behind him
        for (int x = -13; x <= 13; x++) {
            for (int z = -15; z <= -12; z++) {
                int hoog = 6 - Math.abs(x) / 3 + (z == -12 ? -1 : 0);
                for (int y = -1; y <= hoog; y++) {
                    boolean mond = Math.abs(x) <= 3 && y <= 3 && z >= -13;
                    b.zet(x, y, z, mond ? (z == -13 ? Blocks.BLACK_CONCRETE.defaultBlockState() : Blocks.AIR.defaultBlockState())
                            : (b.h(x + y, z, 5) == 0 ? Blocks.BLUE_ICE : Blocks.PACKED_ICE).defaultBlockState());
                }
            }
        }
        b.zet(-4, 4, -12, Blocks.PINK_WOOL);   // (the cave wears guh ears too)
        b.zet(4, 4, -12, Blocks.PINK_WOOL);
        b.kaars(-6, 5, -13, 3);
        b.kaars(6, 5, -13, 3);
    }
}
