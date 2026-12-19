package nl.juiced.guhs.feature.guhscape.kern;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.guhscape.actie.GsActies;
import nl.juiced.guhs.gametest.GuhMockPlayer;
import nl.juiced.guhs.gametest.GuhTest;

/**
 * Game tests of golf 5 "tp" (run with {@code -Pgt=GsTpGameTests}): after a teleport that goes round our own code (vanilla
 * {@code /tp @s x y z}) the guh must walk again at once. Layout: a stone floor at relative y 0 (feet at y 1), x 0..15, z 0..7,
 * with a wall three high across at x 7: side A (x 0..6) and side B (x 8..15) are not connected, so a walk planned from the old
 * tile (the bug: the logical tile stayed behind on A) can never reach a goal on B.
 */
public class GsTpGameTests {
    private static final String BATCH = "gs_tp";

    private static void veld(GameTestHelper h) {
        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 8; z++) {
                h.setBlock(new BlockPos(x, 0, z), Blocks.STONE.defaultBlockState());
                for (int y = 1; y < 9; y++) {
                    h.setBlock(new BlockPos(x, y, z), x == 7 && y < 4 ? Blocks.STONE_BRICKS.defaultBlockState() : Blocks.AIR.defaultBlockState());
                }
            }
        }
    }

    /** The vanilla command, as the player types it (op source, executed as the player). */
    private static void tp(GameTestHelper h, ServerPlayer p, double x, double y, double z) {
        var bron = h.getLevel().getServer().createCommandSourceStack().withSuppressedOutput().withEntity(p).withPosition(p.position()).withLevel(h.getLevel());
        h.getLevel().getServer().getCommands().performPrefixedCommand(bron, String.format(java.util.Locale.ROOT, "tp @s %.3f %.3f %.3f", x, y, z));
    }

    /** Is this (absolute) tile on side B (relative x 8..15; the test may be placed rotated)? */
    private static boolean kantB(GameTestHelper h, BlockPos tile) {
        for (int x = 8; x < 16; x++) {
            for (int z = 0; z < 8; z++) {
                BlockPos b = h.absolutePos(new BlockPos(x, 1, z));
                if (b.getX() == tile.getX() && b.getZ() == tile.getZ()) {
                    return true;
                }
            }
        }
        return false;
    }

    /** Walk game ticks (the real queue code) until the guh is on {@code doel}; returns the ticks used, or -1. */
    private static int loopTot(GameTestHelper h, ServerPlayer p, BlockPos doel, int max) {
        GsTick.vervang(p, new GsActies.Loop(doel));
        for (int t = 1; t <= max; t++) {
            GsTick.sprong(p);   // (the server tick's check; nothing moved the mock outside the walk here)
            GsTick.tickSpeler(p);
            h.assertTrue(kantB(h, GsTick.loper(p).tile), "walks on side B only, never from the old tile on side A: " + GsTick.loper(p).tile);
            if (GsTick.loper(p).tile.equals(doel)) {
                return t;
            }
        }
        return -1;
    }

    /**
     * The complaint of test client 4: walking on side A, then {@code /tp @s} to side B (unreachable from A): the jump is seen, the
     * walk on A stops, the logical tile is the new spot, and a click on B walks there in a few game ticks.
     */
    @GuhTest(template = "empty", batch = BATCH)
    public static void vanillaTpDanLopen(GameTestHelper h) {
        veld(h);
        ServerPlayer p = GuhMockPlayer.of(h);
        try {
            BlockPos a = h.absolutePos(new BlockPos(1, 1, 1)), b = h.absolutePos(new BlockPos(10, 1, 3)), doel = h.absolutePos(new BlockPos(14, 1, 6));
            GsBeweging.zet(p, a);
            h.assertTrue(!GsTick.sprong(p), "our own jump (zet) is no stray teleport");
            // walking on side A
            GsTick.vervang(p, new GsActies.Loop(h.absolutePos(new BlockPos(5, 1, 6))));
            GsTick.tickSpeler(p);
            GsTick.tickSpeler(p);
            h.assertTrue(GsTick.loper(p).loopt(), "still walking on A");
            // /tp @s to side B (centre of the tile, on the floor)
            tp(h, p, b.getX() + 0.5, b.getY(), b.getZ() + 0.5);
            h.assertTrue(p.position().distanceToSqr(new Vec3(b.getX() + 0.5, b.getY(), b.getZ() + 0.5)) < 1e-4, "the command moved the player: " + p.position());
            h.assertTrue(GsTick.sprong(p), "the server tick sees the /tp");
            GsLoper l = GsTick.loper(p);
            h.assertTrue(l.tile.equals(b), "the logical tile is the new spot: " + l.tile + " (want " + b + ")");
            h.assertTrue(!l.loopt() && GsTick.rij(p).isEmpty(), "the old walk stopped: " + GsTick.rij(p));
            h.assertTrue(!GsTick.sprong(p), "only once");
            int t = loopTot(h, p, doel, 12);
            h.assertTrue(t > 0 && t <= 6, "walks to the clicked tile on B right away (4 tiles: 4 game ticks): " + t + ", on " + GsTick.loper(p).tile);
        } finally {
            GsTick.vergeet(p.getUUID());
            p.discard();
        }
        h.succeed();
    }

    /** {@code /tp} into the air above B (a rough height, as in the tp table): the floor under it becomes the tile, and walking works. */
    @GuhTest(template = "empty", batch = BATCH)
    public static void tpInDeLucht(GameTestHelper h) {
        veld(h);
        ServerPlayer p = GuhMockPlayer.of(h);
        try {
            BlockPos a = h.absolutePos(new BlockPos(2, 1, 2)), b = h.absolutePos(new BlockPos(11, 1, 2)), doel = h.absolutePos(new BlockPos(9, 1, 5));
            GsBeweging.zet(p, a);
            tp(h, p, b.getX() + 0.5, b.getY() + 6, b.getZ() + 0.5);
            h.assertTrue(GsTick.sprong(p), "the server tick sees the /tp");
            GsLoper l = GsTick.loper(p);
            h.assertTrue(l.tile.equals(b), "the floor under the spot in the air is the tile: " + l.tile + " (want " + b + ")");
            h.assertTrue(Math.abs(p.getY() - b.getY()) < 1e-3, "the server's player stands on that floor too: " + p.position());
            int t = loopTot(h, p, doel, 12);
            h.assertTrue(t > 0 && t <= 5, "and walks from there: " + t + ", on " + GsTick.loper(p).tile);
        } finally {
            GsTick.vergeet(p.getUUID());
            p.discard();
        }
        h.succeed();
    }

    /**
     * A logical tile that is no floor (state made before the world there stood, e.g. a /tp into a cell not put down yet): the walk
     * takes the floor under the player and goes; and {@link GsBeweging#zet} on its own moves the server's player too.
     */
    @GuhTest(template = "empty", batch = BATCH)
    public static void geenVloerOnderTile(GameTestHelper h) {
        veld(h);
        ServerPlayer p = GuhMockPlayer.of(h);
        try {
            BlockPos b = h.absolutePos(new BlockPos(9, 1, 1)), doel = h.absolutePos(new BlockPos(12, 1, 4));
            GsBeweging.zet(p, b);
            h.assertTrue(p.position().distanceToSqr(GsBeweging.stand(h.getLevel(), b)) < 1e-4, "zet puts the server's player on the tile: " + p.position());
            GsTick.loper(p).tile = b.above(5);   // (the stale state: a tile in the air)
            int t = loopTot(h, p, doel, 12);
            h.assertTrue(t > 0 && t <= 5, "the walk starts from the real floor: " + t + ", on " + GsTick.loper(p).tile);
        } finally {
            GsTick.vergeet(p.getUUID());
            p.discard();
        }
        h.succeed();
    }

    /** The way in for survival players (1.14.0): the Guhpixel shop sells the retro guh-pc, and {@code /guhs guhscape in} is for operators only. */
    @GuhTest(template = "empty", batch = BATCH)
    public static void pcInDeWinkel(GameTestHelper h) {
        ServerPlayer p = GuhMockPlayer.of(h);
        var a = nl.juiced.guhs.feature.guhpixel.Winkel.van(nl.juiced.guhs.feature.guhscape.GuhscapeFeature.WINKEL_ID);
        h.assertTrue(a != null && nl.juiced.guhs.feature.guhpixel.Winkel.prijs(p, a) == nl.juiced.guhs.feature.guhscape.GuhscapeFeature.PRIJS_PC, "the pc is for sale");
        h.assertTrue(a.lever().test(p, a) && p.getInventory().countItem(nl.juiced.guhs.feature.guhscape.GuhscapeFeature.RETRO_GUHPC_ITEM.get()) == 1, "buying gives one pc");
        p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        var guhscape = h.getLevel().getServer().getCommands().getDispatcher().getRoot().getChild("guhs").getChild("guhscape");
        var gewoon = p.createCommandSourceStack().withPermission(net.minecraft.server.permissions.PermissionSet.NO_PERMISSIONS);
        java.util.List<String> open = new java.util.ArrayList<>();
        uitvoerbaar(guhscape, gewoon, "", open);
        java.util.Collections.sort(open);
        h.assertTrue(open.equals(java.util.List.of(" pad zien", " poppetje", " uit")), "a survival player can run: " + open);
        h.succeed();
    }

    /** Every command below this node that this source can really run (the whole path allowed). */
    private static void uitvoerbaar(com.mojang.brigadier.tree.CommandNode<net.minecraft.commands.CommandSourceStack> knoop,
                                    net.minecraft.commands.CommandSourceStack bron, String pad, java.util.List<String> uit) {
        for (var kind : knoop.getChildren()) {
            if (kind.canUse(bron)) {
                if (kind.getCommand() != null) {
                    uit.add(pad + " " + kind.getName());
                }
                uitvoerbaar(kind, bron, pad + " " + kind.getName(), uit);
            }
        }
    }
}
