package nl.juiced.guhs.feature.guhscape.kern;

import java.util.List;
import java.util.function.Predicate;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import nl.juiced.guhs.gametest.GuhMockPlayer;
import nl.juiced.guhs.gametest.GuhTest;

/**
 * Game tests of the Guhscape walking (batch gs_loop; run with {@code -Pgt=GsLoopGameTests}): small block layouts for the path
 * rules of {@link GsPad} (OSRS-like: shortest, deterministic, diagonal first, no cutting corners) with the Knabbelstede cases:
 * a fence corner, a stair (only over its front), a gate (closed / open), a door panel on a tile edge, a target behind a fence
 * (stand on a reachable tile next to it), and a target that moves (the chicken: plan again, end next to it).
 * Layout: a stone floor at relative y 0 (feet at y 1), x and z 0..11.
 */
public class GsLoopGameTests {
    private static final String BATCH = "gs_loop";

    private static void vloer(GameTestHelper h) {
        for (int x = 0; x < 12; x++) {
            for (int z = 0; z < 12; z++) {
                h.setBlock(new BlockPos(x, 0, z), Blocks.STONE.defaultBlockState());
                for (int y = 1; y < 5; y++) {
                    h.setBlock(new BlockPos(x, y, z), Blocks.AIR.defaultBlockState());
                }
            }
        }
    }

    private static List<BlockPos> zoek(GameTestHelper h, BlockPos van, BlockPos naar) {
        BlockPos a = h.absolutePos(van), b = h.absolutePos(naar);
        return GsPad.zoek(h.getLevel(), a, t -> t.equals(b), b);
    }

    private static String rel(GameTestHelper h, List<BlockPos> pad) {
        StringBuilder s = new StringBuilder();
        for (BlockPos p : pad) {
            BlockPos r = p;   // (absolute: the test may be placed rotated)
            s.append(" (").append(r.getX()).append(',').append(r.getY()).append(',').append(r.getZ()).append(')');
        }
        return s.toString();
    }

    /** The expected path: these relative tiles as absolute positions (the test may be placed rotated). */
    private static List<BlockPos> verwacht(GameTestHelper h, int... xyz) {
        List<BlockPos> l = new java.util.ArrayList<>();
        for (int i = 0; i < xyz.length; i += 3) {
            l.add(h.absolutePos(new BlockPos(xyz[i], xyz[i + 1], xyz[i + 2])));
        }
        return l;
    }

    /** Every step of the path is one allowed step (no jumps, no cut corners). */
    private static void geldig(GameTestHelper h, BlockPos van, List<BlockPos> pad) {
        BlockPos k = h.absolutePos(van);
        for (BlockPos q : pad) {
            int dx = q.getX() - k.getX(), dz = q.getZ() - k.getZ();
            h.assertTrue(Math.max(Math.abs(dx), Math.abs(dz)) == 1 && q.equals(GsPad.stap(h.getLevel(), k, dx, dz)), "an allowed step " + rel(h, List.of(k, q)) + " in" + rel(h, pad));
            if (dx != 0 && dz != 0) {
                h.assertTrue(GsPad.staanbaar(h.getLevel(), k.offset(dx, 0, 0)) && GsPad.staanbaar(h.getLevel(), k.offset(0, 0, dz)), "no corner cut at" + rel(h, List.of(k, q)));
            }
            k = q;
        }
    }

    /** Open field: shortest, and of all shortest paths the one that goes diagonal first, then straight (the same every time). */
    @GuhTest(template = "empty", batch = BATCH)
    public static void diagonaalEerst(GameTestHelper h) {
        vloer(h);
        List<BlockPos> pad = zoek(h, new BlockPos(1, 1, 1), new BlockPos(6, 1, 3));
        String s = rel(h, pad);
        h.assertTrue(pad.equals(verwacht(h, 2, 1, 2, 3, 1, 3, 4, 1, 3, 5, 1, 3, 6, 1, 3)), "diagonal first, then straight:" + s);
        h.assertTrue(pad.equals(zoek(h, new BlockPos(1, 1, 1), new BlockPos(6, 1, 3))), "deterministic");
        h.succeed();
    }

    /** A fence post in the way: round it in 4 steps, never diagonally past the post. */
    @GuhTest(template = "empty", batch = BATCH)
    public static void hekHoek(GameTestHelper h) {
        vloer(h);
        h.setBlock(new BlockPos(3, 1, 3), Blocks.OAK_FENCE.defaultBlockState());
        h.setBlock(new BlockPos(3, 1, 4), Blocks.OAK_FENCE.defaultBlockState());
        h.setBlock(new BlockPos(4, 1, 3), Blocks.OAK_FENCE.defaultBlockState());
        BlockPos van = new BlockPos(2, 1, 2), naar = new BlockPos(4, 1, 4);
        List<BlockPos> pad = zoek(h, van, naar);
        geldig(h, van, pad);
        h.assertTrue(!pad.isEmpty() && pad.get(pad.size() - 1).equals(h.absolutePos(naar)), "reaches the inside of the corner:" + rel(h, pad));
        h.assertTrue(pad.size() == 6, "round the L of fences in 6 steps (no cutting the corner):" + rel(h, pad));
        h.succeed();
    }

    /** A one-block rise: only over the front of the stair (a wall left and right of it); a stair the wrong way round is a wall. */
    @GuhTest(template = "empty", batch = BATCH)
    public static void trapAlleenVoorkant(GameTestHelper h) {
        vloer(h);
        for (int z = 0; z < 12; z++) {
            for (int x = 6; x < 12; x++) {
                h.setBlock(new BlockPos(x, 1, z), Blocks.STONE_BRICKS.defaultBlockState());   // (the plateau, one block up)
            }
            if (z != 5) {
                h.setBlock(new BlockPos(5, 1, z), Blocks.STONE_BRICKS.defaultBlockState());
                h.setBlock(new BlockPos(5, 2, z), Blocks.STONE_BRICKS.defaultBlockState());   // (a wall, two high)
            }
        }
        BlockState trap = Blocks.OAK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.EAST);
        h.setBlock(new BlockPos(5, 1, 5), trap);
        BlockPos van = new BlockPos(1, 1, 2), naar = new BlockPos(8, 2, 5);
        List<BlockPos> pad = zoek(h, van, naar);
        geldig(h, van, pad);
        h.assertTrue(!pad.isEmpty() && pad.get(pad.size() - 1).equals(h.absolutePos(naar)), "up the stair onto the plateau:" + rel(h, pad));
        int i = pad.indexOf(h.absolutePos(new BlockPos(5, 2, 5)));
        h.assertTrue(i > 0 && pad.get(i - 1).equals(h.absolutePos(new BlockPos(4, 1, 5))), "onto the stair straight from its front:" + rel(h, pad));
        // the same stair turned round (tall side toward you): no way up, so to the nearest tile below
        h.setBlock(new BlockPos(5, 1, 5), trap.setValue(StairBlock.FACING, Direction.WEST));
        List<BlockPos> terug = zoek(h, van, naar);
        h.assertTrue(terug.isEmpty() || !terug.get(terug.size() - 1).equals(h.absolutePos(naar)), "never up a stair's tall back:" + rel(h, terug));
        h.succeed();
    }

    /**
     * Halve stapjes (ontwerp ronde 11): a plateau one block up with a plain block edge is a wall (also an upside-down stair); a
     * slab in front of it (two half steps) makes the way up, and the same way leads down again.
     */
    @GuhTest(template = "empty", batch = BATCH)
    public static void halveStapjes(GameTestHelper h) {
        vloer(h);
        for (int z = 0; z < 12; z++) {
            for (int x = 6; x < 12; x++) {
                h.setBlock(new BlockPos(x, 1, z), Blocks.STONE_BRICKS.defaultBlockState());   // (the plateau, one block up)
            }
        }
        h.setBlock(new BlockPos(5, 1, 5), Blocks.OAK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.EAST)
                .setValue(StairBlock.HALF, net.minecraft.world.level.block.state.properties.Half.TOP));
        BlockPos van = new BlockPos(1, 1, 5), naar = new BlockPos(8, 2, 5);
        List<BlockPos> pad = zoek(h, van, naar);
        h.assertTrue(pad.isEmpty() || !pad.get(pad.size() - 1).equals(h.absolutePos(naar)), "no plain one-block step up:" + rel(h, pad));
        h.assertTrue(GsPad.stap(h.getLevel(), h.absolutePos(new BlockPos(5, 2, 5)), -1, 0) == null, "and none down either (off the flat top of the stair)");
        // a bottom slab in front of the edge: up by two half steps
        h.setBlock(new BlockPos(5, 1, 5), Blocks.OAK_SLAB.defaultBlockState());
        pad = zoek(h, van, naar);
        geldig(h, van, pad);
        h.assertTrue(!pad.isEmpty() && pad.get(pad.size() - 1).equals(h.absolutePos(naar)), "up over the slab:" + rel(h, pad));
        h.assertTrue(pad.contains(h.absolutePos(new BlockPos(5, 2, 5))), "by way of the slab:" + rel(h, pad));
        List<BlockPos> terug = GsPad.zoek(h.getLevel(), h.absolutePos(naar), t -> t.equals(h.absolutePos(van)), h.absolutePos(van));
        h.assertTrue(terug != null && !terug.isEmpty() && terug.get(terug.size() - 1).equals(h.absolutePos(van)), "and down again:" + rel(h, terug));
        h.succeed();
    }

    /** A pen with a gate: closed = a wall (walk to the nearest tile outside), open = straight through it. */
    @GuhTest(template = "empty", batch = BATCH)
    public static void poort(GameTestHelper h) {
        vloer(h);
        for (int i = 3; i <= 8; i++) {
            for (BlockPos p : new BlockPos[] {new BlockPos(i, 1, 3), new BlockPos(i, 1, 8), new BlockPos(3, 1, i), new BlockPos(8, 1, i)}) {
                h.setBlock(p, Blocks.OAK_FENCE.defaultBlockState());
            }
        }
        BlockState dicht = Blocks.OAK_FENCE_GATE.defaultBlockState().setValue(FenceGateBlock.FACING, Direction.SOUTH);
        h.setBlock(new BlockPos(5, 1, 8), dicht);
        BlockPos van = new BlockPos(5, 1, 10), naar = new BlockPos(5, 1, 5);
        List<BlockPos> pad = zoek(h, van, naar);
        h.assertTrue(!pad.contains(h.absolutePos(new BlockPos(5, 1, 8))), "a closed gate is a wall:" + rel(h, pad));
        // (the nearest reachable tiles are 3 away, west (2,5) and north (5,2) of the pen; the west one is the shorter walk)
        h.assertTrue(!pad.isEmpty() && pad.get(pad.size() - 1).equals(h.absolutePos(new BlockPos(2, 1, 5))), "to the nearest tile outside the pen:" + rel(h, pad));
        h.setBlock(new BlockPos(5, 1, 8), dicht.setValue(FenceGateBlock.OPEN, true));
        pad = zoek(h, van, naar);
        geldig(h, van, pad);
        h.assertTrue(pad.equals(verwacht(h, 5, 1, 9, 5, 1, 8, 5, 1, 7, 5, 1, 6, 5, 1, 5)), "straight through the open gate:" + rel(h, pad));
        h.succeed();
    }

    /** A door is a panel on a tile EDGE: closed = no way through; open = you walk through its tile. */
    @GuhTest(template = "empty", batch = BATCH)
    public static void deurRand(GameTestHelper h) {
        vloer(h);
        for (int z = 0; z < 12; z++) {
            if (z != 5) {
                h.setBlock(new BlockPos(5, 1, z), Blocks.STONE_BRICKS.defaultBlockState());
                h.setBlock(new BlockPos(5, 2, z), Blocks.STONE_BRICKS.defaultBlockState());
            }
        }
        BlockState deur = Blocks.OAK_DOOR.defaultBlockState().setValue(DoorBlock.FACING, Direction.EAST);
        h.setBlock(new BlockPos(5, 1, 5), deur.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER));
        h.setBlock(new BlockPos(5, 2, 5), deur.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
        BlockPos van = new BlockPos(2, 1, 5), naar = new BlockPos(8, 1, 5);
        List<BlockPos> pad = zoek(h, van, naar);
        h.assertTrue(pad.isEmpty() || !pad.get(pad.size() - 1).equals(h.absolutePos(naar)), "a closed door blocks:" + rel(h, pad));
        h.setBlock(new BlockPos(5, 1, 5), deur.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER).setValue(DoorBlock.OPEN, true));
        h.setBlock(new BlockPos(5, 2, 5), deur.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER).setValue(DoorBlock.OPEN, true));
        pad = zoek(h, van, naar);
        geldig(h, van, pad);
        h.assertTrue(pad.equals(verwacht(h, 3, 1, 5, 4, 1, 5, 5, 1, 5, 6, 1, 5, 7, 1, 5, 8, 1, 5)), "through the open door:" + rel(h, pad));
        h.succeed();
    }

    /**
     * A target (an NPC, a chicken) just behind a fence: you end on a reachable tile straight next to it, walking round through the
     * opening, never on the tile across the fence. Then it moves (the chicken): the next game ticks plan again and you end next
     * to its new tile.
     */
    @GuhTest(template = "empty", batch = BATCH)
    public static void doelAchterHek(GameTestHelper h) {
        vloer(h);
        for (int x = -8; x < 20; x++) {
            if (x != 9) {
                h.setBlock(new BlockPos(x, 1, 6), Blocks.OAK_FENCE.defaultBlockState());   // (a long fence across, opening at x 9)
            }
        }
        BlockPos doel = h.absolutePos(new BlockPos(3, 1, 7));
        BlockPos van = new BlockPos(3, 1, 4);
        Predicate<BlockPos> naast = t -> GsPad.naast(t, doel);
        List<BlockPos> pad = GsPad.zoek(h.getLevel(), h.absolutePos(van), naast, doel);
        geldig(h, van, pad);
        BlockPos eindHek = pad.isEmpty() ? null : pad.get(pad.size() - 1);
        h.assertTrue(eindHek != null && naast.test(eindHek) && !eindHek.equals(h.absolutePos(new BlockPos(3, 1, 6))),
                "next to the target on its own side of the fence:" + rel(h, pad));
        h.assertTrue(pad.contains(h.absolutePos(new BlockPos(9, 1, 6))), "through the opening " + rel(h, List.of(h.absolutePos(new BlockPos(9, 1, 6))))
                + " from" + rel(h, List.of(h.absolutePos(van))) + ":" + rel(h, pad));
        // walking it with the real tick code, the target moving on the way
        ServerPlayer p = GuhMockPlayer.of(h);
        try {
            GsBeweging.zet(p, h.absolutePos(van));
            BlockPos[] waar = {doel};
            int ticks = 0;
            GsBeweging.Uitkomst u = GsBeweging.Uitkomst.ONDERWEG;
            while (u == GsBeweging.Uitkomst.ONDERWEG && ticks++ < 40) {
                if (ticks == 4) {
                    waar[0] = h.absolutePos(new BlockPos(5, 1, 9));   // (the chicken walked off)
                }
                BlockPos w = waar[0];
                u = GsBeweging.naar(p, t -> GsPad.naast(t, w), w, w);
            }
            BlockPos eind = GsTick.loper(p).tile;
            h.assertTrue(u == GsBeweging.Uitkomst.AANGEKOMEN && GsPad.naast(eind, waar[0]), "follows the moved target and ends next to it: " + u + " at"
                    + rel(h, List.of(eind)) + " after " + ticks + " ticks");
        } finally {
            GsTick.vergeet(p.getUUID());
            p.discard();
        }
        h.succeed();
    }
}
