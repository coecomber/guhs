package nl.juiced.guhs.feature.guhscape.riool;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CandleBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;

/**
 * Builds Het Riool onder Tikkerdam with code (nothing in any NBT), see {@link RioolKamer} for the plan: brick vaults over the long
 * corridor, a green-glowing sewer stream with slab bridges, iron grates, pink candles and guh ears on the gate, a pink guh face on
 * the throne room floor and a bottle-cap throne. Every route is walkable with half steps only (slabs), never a full block up.
 */
public final class RioolBouw {
    /** Raise to have the riool built again. */
    public static final int VERSIE = 1;

    private RioolBouw() {
    }

    private static final class Bouwer {
        final ServerLevel level;
        final BlockPos o;

        Bouwer(ServerLevel level, BlockPos o) {
            this.level = level;
            this.o = o;
        }

        void zet(int dx, int dy, int dz, BlockState st) {
            level.setBlock(o.offset(dx, dy, dz), st, Block.UPDATE_CLIENTS);
        }

        BlockState at(int dx, int dy, int dz) {
            return level.getBlockState(o.offset(dx, dy, dz));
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

        /** A floor stone: mostly stone bricks, some mossy or cracked (the same every build). */
        BlockState steen(int x, int z) {
            int h = Math.floorMod(x * 734287 + z * 912931 + (x * z) * 31, 23);
            return h < 3 ? Blocks.MOSSY_STONE_BRICKS.defaultBlockState() : h < 5 ? Blocks.CRACKED_STONE_BRICKS.defaultBlockState()
                    : Blocks.STONE_BRICKS.defaultBlockState();
        }

        /** A wall brick: red bricks with a few mud bricks and mossy stone. */
        BlockState muur(int x, int y, int z) {
            int h = Math.floorMod(x * 31 + y * 17 + z * 13 + x * z, 11);
            return h == 0 ? Blocks.MUD_BRICKS.defaultBlockState() : h == 1 ? Blocks.MOSSY_STONE_BRICKS.defaultBlockState() : Blocks.BRICKS.defaultBlockState();
        }

        void kaars(int dx, int dy, int dz, int n, boolean roze) {
            zet(dx, dy, dz, (roze ? Blocks.PINK_CANDLE : Blocks.CANDLE).defaultBlockState().setValue(CandleBlock.CANDLES, n).setValue(CandleBlock.LIT, true));
        }

        /** Walls around a box of floor (x0..x1, z0..z1), from y0 up to y1, leaving the openings to the caller. */
        void muren(int x0, int x1, int z0, int z1, int y0, int y1) {
            for (int y = y0; y <= y1; y++) {
                for (int x = x0 - 1; x <= x1 + 1; x++) {
                    zet(x, y, z0 - 1, muur(x, y, z0 - 1));
                    zet(x, y, z1 + 1, muur(x, y, z1 + 1));
                }
                for (int z = z0; z <= z1; z++) {
                    zet(x0 - 1, y, z, muur(x0 - 1, y, z));
                    zet(x1 + 1, y, z, muur(x1 + 1, y, z));
                }
            }
        }

        /** A brick vault rib across the corridor at z (x -3..3), its top at y. */
        void boog(int z, int y) {
            for (int x = -3; x <= 3; x++) {
                zet(x, y, z, Blocks.BRICKS.defaultBlockState());
            }
            zet(-2, y - 1, z, Blocks.BRICK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.WEST).setValue(StairBlock.HALF, Half.TOP));
            zet(2, y - 1, z, Blocks.BRICK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.EAST).setValue(StairBlock.HALF, Half.TOP));
        }

        /** Iron bars and walls connect to their neighbours. */
        void verbind(int x0, int x1, int y0, int y1, int z0, int z1) {
            for (int x = x0; x <= x1; x++) {
                for (int y = y0; y <= y1; y++) {
                    for (int z = z0; z <= z1; z++) {
                        BlockState st = at(x, y, z);
                        if (st.is(Blocks.IRON_BARS) || st.is(Blocks.STONE_BRICK_WALL)) {
                            BlockPos p = o.offset(x, y, z);
                            level.setBlock(p, Block.updateFromNeighbourShapes(st, level, p), Block.UPDATE_CLIENTS);
                        }
                    }
                }
            }
        }
    }

    /** The whole riool (cleared first). */
    public static void bouw(ServerLevel level, BlockPos o) {
        Bouwer b = new Bouwer(level, o);
        BlockState lucht = Blocks.AIR.defaultBlockState();
        b.vul(-11, 11, -4, 9, -3, 59, lucht);
        int y = 0;   // (the upper floor's block)
        // ---- De Putkamer (entrance) -------------------------------------------------------------------------------------------
        for (int x = -3; x <= 3; x++) {
            for (int z = 0; z <= 6; z++) {
                b.zet(x, y - 1, z, Blocks.STONE.defaultBlockState());
                b.zet(x, y, z, b.steen(x, z));
            }
        }
        b.muren(-3, 3, 0, 6, y + 1, y + 4);
        b.vul(-2, 2, y + 1, y + 3, 7, 7, lucht);   // (opening to the corridor)
        for (int h = 1; h <= 4; h++) {
            b.zet(0, y + h, 0, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.SOUTH));
        }
        b.zet(0, y + 5, 0, Blocks.IRON_TRAPDOOR.defaultBlockState().setValue(TrapDoorBlock.HALF, Half.BOTTOM));   // (the manhole lid)
        b.zet(-1, y + 5, 0, Blocks.STONE_BRICK_SLAB.defaultBlockState());
        b.zet(1, y + 5, 0, Blocks.STONE_BRICK_SLAB.defaultBlockState());
        b.kaars(-3, y + 1, 0, 3, true);
        b.kaars(3, y + 1, 0, 2, false);
        b.kaars(-3, y + 1, 6, 1, false);
        b.zet(3, y + 1, 6, Blocks.BARREL.defaultBlockState());
        b.zet(3, y + 2, 6, Blocks.PINK_CANDLE.defaultBlockState().setValue(CandleBlock.CANDLES, 2).setValue(CandleBlock.LIT, true));
        b.zet(-4, y + 5, 3, Blocks.LANTERN.defaultBlockState());
        b.zet(4, y + 5, 3, Blocks.LANTERN.defaultBlockState());
        // ---- Lange Gang (z 7..26): walkways x -2..-1 and 1..2, the stream at x 0 -------------------------------------------------
        for (int z = 7; z <= 26; z++) {
            for (int x = -2; x <= 2; x++) {
                b.zet(x, y - 2, z, Blocks.STONE.defaultBlockState());
                b.zet(x, y - 1, z, Blocks.STONE.defaultBlockState());
                b.zet(x, y, z, b.steen(x, z));
            }
            b.zet(-3, y - 1, z, Blocks.STONE.defaultBlockState());
            b.zet(3, y - 1, z, Blocks.STONE.defaultBlockState());
            for (int h = 0; h <= 4; h++) {
                b.zet(-3, y + h, z, b.muur(-3, y + h, z));
                b.zet(3, y + h, z, b.muur(3, y + h, z));
            }
        }
        for (int z = 8; z <= 25; z++) {
            boolean brug = z == 11 || z == 17 || z == 23;
            b.zet(0, y - 1, z, z % 4 == 0 ? Blocks.VERDANT_FROGLIGHT.defaultBlockState() : Blocks.MUD.defaultBlockState());   // (the green glow)
            b.zet(0, y, z, brug ? Blocks.STONE_BRICK_SLAB.defaultBlockState() : Blocks.WATER.defaultBlockState());
        }
        for (int z : new int[] {10, 16, 22}) {
            b.boog(z, y + 4);
        }
        for (int z : new int[] {9, 15, 21, 25}) {   // (grates in the walls where the side drains come in)
            b.zet(-3, y + 1, z, Blocks.IRON_BARS.defaultBlockState());
            b.zet(3, y + 1, z, Blocks.IRON_BARS.defaultBlockState());
            b.zet(-4, y + 1, z, Blocks.WATER.defaultBlockState());
            b.zet(4, y + 1, z, Blocks.WATER.defaultBlockState());
            b.zet(-5, y + 1, z, b.muur(-5, y + 1, z));
            b.zet(5, y + 1, z, b.muur(5, y + 1, z));
            b.zet(-4, y, z, Blocks.STONE.defaultBlockState());
            b.zet(4, y, z, Blocks.STONE.defaultBlockState());
            b.zet(-4, y + 2, z, b.muur(-4, y + 2, z));
            b.zet(4, y + 2, z, b.muur(4, y + 2, z));
        }
        for (int z : new int[] {13, 19}) {
            b.zet(-3, y + 5, z, Blocks.LANTERN.defaultBlockState());
            b.zet(3, y + 5, z, Blocks.LANTERN.defaultBlockState());
        }
        b.kaars(-2, y + 1, 26, 2, true);
        b.zet(-2, y + 1, 14, Blocks.COBWEB.defaultBlockState());
        // ---- the half step down (z 27: a slab; z 28.. one block lower) ----------------------------------------------------------
        for (int x = -2; x <= 2; x++) {
            b.zet(x, y - 1, 27, Blocks.STONE.defaultBlockState());
            b.zet(x, y, 27, Blocks.STONE_BRICK_SLAB.defaultBlockState());
        }
        for (int h = -1; h <= 4; h++) {
            b.zet(-3, y + h, 27, b.muur(-3, y + h, 27));
            b.zet(3, y + h, 27, b.muur(3, y + h, 27));
        }
        // ---- Lage Gang (z 28..36), floor y - 1 ------------------------------------------------------------------------------------
        for (int z = 28; z <= 36; z++) {
            for (int x = -2; x <= 2; x++) {
                b.zet(x, y - 2, z, Blocks.STONE.defaultBlockState());
                b.zet(x, y - 1, z, b.steen(x, z));
            }
            for (int h = -1; h <= 4; h++) {
                b.zet(-3, y + h, z, b.muur(-3, y + h, z));
                b.zet(3, y + h, z, b.muur(3, y + h, z));
            }
        }
        b.boog(31, y + 4);
        b.zet(2, y, 33, Blocks.BARREL.defaultBlockState());
        b.kaars(2, y + 1, 33, 3, false);
        b.zet(-2, y, 29, Blocks.COBWEB.defaultBlockState());
        // ---- Het Bezinkbassin (z 38..54, x -7..7), floor y - 1 ------------------------------------------------------------------
        RioolKamer k = new RioolKamer(o);
        bouwKamer(level, k);
        b.verbind(-11, 11, -2, 7, -3, 58);
    }

    /** Only the throne room (also for the game tests): floor, gutters, walls, the gate, pillars, throne. */
    public static void bouwKamer(ServerLevel level, RioolKamer k) {
        Bouwer b = new Bouwer(level, k.o());
        int y = 0;
        int f = y - 1;   // (the throne room's floor block)
        for (int x = -9; x <= 9; x++) {
            for (int z = 37; z <= 56; z++) {
                b.zet(x, f - 1, z, Blocks.STONE.defaultBlockState());
                for (int h = f; h <= y + 6; h++) {
                    b.zet(x, h, z, Blocks.AIR.defaultBlockState());
                }
            }
        }
        for (int x = RioolKamer.X_MIN; x <= RioolKamer.X_MAX; x++) {
            for (int z = RioolKamer.Z_MIN; z <= RioolKamer.Z_MAX; z++) {
                b.zet(x, f, z, b.steen(x, z));
            }
        }
        // the pink guh face where the king sleeps (ears, eyes, smile)
        BlockState roze = Blocks.PINK_TERRACOTTA.defaultBlockState(), donker = Blocks.MAGENTA_TERRACOTTA.defaultBlockState();
        for (int x = -2; x <= 2; x++) {
            for (int z = 45; z <= 49; z++) {
                if (Math.abs(x) + Math.abs(z - 47) <= 3) {
                    b.zet(x, f, z, roze);
                }
            }
        }
        b.zet(-2, f, 44, roze);
        b.zet(2, f, 44, roze);
        b.zet(-1, f, 46, donker);
        b.zet(1, f, 46, donker);
        b.zet(-1, f, 48, donker);
        b.zet(0, f, 48, donker);
        b.zet(1, f, 48, donker);
        // gutters along the side walls (green glow under the water) and the walls
        for (int z = RioolKamer.Z_MIN; z <= RioolKamer.Z_MAX; z++) {
            for (int s : new int[] {-8, 8}) {
                b.zet(s, f - 1, z, z % 4 == 2 ? Blocks.VERDANT_FROGLIGHT.defaultBlockState() : Blocks.MUD.defaultBlockState());
                b.zet(s, f, z, Blocks.WATER.defaultBlockState());
            }
        }
        for (int h = f; h <= y + 4; h++) {
            for (int z = 37; z <= 55; z++) {
                b.zet(-9, h, z, b.muur(-9, h, z));
                b.zet(9, h, z, b.muur(9, h, z));
            }
            for (int x = -9; x <= 9; x++) {
                b.zet(x, h, 37, b.muur(x, h, 37));
                b.zet(x, h, 55, b.muur(x, h, 55));
            }
        }
        for (int z = 38; z <= 54; z += 4) {   // (lanterns on the wall tops)
            b.zet(-9, y + 5, z, Blocks.LANTERN.defaultBlockState());
            b.zet(9, y + 5, z, Blocks.LANTERN.defaultBlockState());
        }
        // the gate (x -2..2) with the grate hanging over it and two guh ears on top
        for (int x = -2; x <= 2; x++) {
            b.zet(x, f, 37, b.steen(x, 37));
            b.zet(x, y, 37, Blocks.AIR.defaultBlockState());
            b.zet(x, y + 1, 37, Blocks.AIR.defaultBlockState());
            b.zet(x, y + 2, 37, Blocks.IRON_BARS.defaultBlockState());
        }
        for (int s : new int[] {-1, 1}) {
            b.zet(s * 3, y + 5, 37, Blocks.PINK_CONCRETE.defaultBlockState());
            b.zet(s * 3, y + 6, 37, Blocks.PINK_CONCRETE.defaultBlockState());
            b.zet(s * 2, y + 5, 37, Blocks.PINK_CONCRETE.defaultBlockState());
        }
        // grates where the swarm comes in
        for (int[] r : RioolKamer.ROOSTERS) {
            int wx = r[0] <= -7 ? -9 : r[0] >= 7 ? 9 : r[0];
            int wz = r[1] >= 54 ? 55 : r[1] <= 38 ? 37 : r[1];
            if (wx != r[0] || wz != r[1]) {
                b.zet(wx, y, wz, Blocks.IRON_BARS.defaultBlockState());
            }
        }
        // pillars with pink candles
        for (int[] p : RioolKamer.PILAREN) {
            for (int h = y; h <= y + 2; h++) {
                b.zet(p[0], h, p[1], Blocks.STONE_BRICK_WALL.defaultBlockState());
            }
            b.zet(p[0], y + 3, p[1], Blocks.CHISELED_STONE_BRICKS.defaultBlockState());
            b.kaars(p[0], y + 4, p[1], 3, true);
        }
        // the bottle-cap throne in the back wall (gold, the caps in colours)
        for (int x = -2; x <= 2; x++) {
            b.zet(x, y, 55, Blocks.GOLD_BLOCK.defaultBlockState());
            b.zet(x, y + 1, 55, Blocks.YELLOW_CONCRETE.defaultBlockState());
        }
        BlockState[] kurken = {Blocks.RED_CONCRETE.defaultBlockState(), Blocks.BLUE_CONCRETE.defaultBlockState(), Blocks.LIME_CONCRETE.defaultBlockState(),
                Blocks.RED_CONCRETE.defaultBlockState(), Blocks.BLUE_CONCRETE.defaultBlockState()};
        for (int x = -2; x <= 2; x++) {
            b.zet(x, y + 2 + (Math.abs(x) % 2), 55, kurken[x + 2]);
        }
        b.kaars(-3, y + 5, 55, 4, true);
        b.kaars(3, y + 5, 55, 4, true);
        b.zet(-7, y, 54, Blocks.COBWEB.defaultBlockState());
        b.zet(7, y, 38, Blocks.COBWEB.defaultBlockState());
        b.verbind(-10, 10, -2, 7, 36, 57);
    }

    /** The real block under a tile (to show a shadow there and put the real one back). */
    public static BlockPos vloerBlok(BlockPos tile) {
        return tile.below();
    }
}
