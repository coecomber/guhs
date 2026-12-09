package nl.juiced.guhs.feature.guhscape.kern;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import nl.juiced.guhs.feature.guhscape.actie.GsActie;
import nl.juiced.guhs.feature.guhscape.wereld.GsBomen;
import nl.juiced.guhs.feature.guhscape.wereld.GsBoom;
import nl.juiced.guhs.feature.guhscape.wereld.GsWereldData;
import nl.juiced.guhs.gametest.GuhMockPlayer;
import nl.juiced.guhs.gametest.GuhTest;

/**
 * Game tests of the Guhscape kern (batch gs_kern; run with {@code -Pgt=GsKernGameTests}): the action queue works its actions off in
 * order, one game tick at a time (KLAAR_DOOR hands the same tick on, a new click empties the queue), and a felled tree is a stump
 * for everybody until its time comes, then it is whole again.
 */
public class GsKernGameTests {
    private static final String BATCH = "gs_kern";

    /** A test action: busy for {@code ticks} ticks, then done (or done-and-on), writing every tick into the log. */
    private record Proef(String naam, int ticks, GsActie.Stand eind, List<String> log, int[] teller) implements GsActie {
        Proef(String naam, int ticks, GsActie.Stand eind, List<String> log) {
            this(naam, ticks, eind, log, new int[1]);
        }

        @Override
        public Stand tick(ServerPlayer p, long tick) {
            teller[0]++;
            log.add(naam + teller[0]);
            return teller[0] >= ticks ? eind : Stand.BEZIG;
        }

        @Override
        public void gestopt(ServerPlayer p) {
            log.add(naam + "-gestopt");
        }
    }

    @GuhTest(template = "empty", batch = BATCH)
    public static void wachtrijVolgorde(GameTestHelper helper) {
        ServerPlayer p = GuhMockPlayer.of(helper);
        try {
            List<String> log = new ArrayList<>();
            GsTick.plan(p, new Proef("A", 1, GsActie.Stand.KLAAR_DOOR, log));
            GsTick.plan(p, new Proef("B", 3, GsActie.Stand.KLAAR, log));
            GsTick.plan(p, new Proef("C", 1, GsActie.Stand.KLAAR, log));
            helper.assertTrue(GsTick.rij(p).size() == 3, "three actions queued: " + GsTick.rij(p));
            GsTick.tickSpeler(p);   // A (done, on) + B1
            helper.assertTrue(log.equals(List.of("A1", "B1")), "tick 1 = A then B in the same tick: " + log);
            GsTick.tickSpeler(p);   // B2
            GsTick.tickSpeler(p);   // B3 (done)
            helper.assertTrue(log.equals(List.of("A1", "B1", "B2", "B3")), "B takes its three ticks, C waits: " + log);
            GsTick.tickSpeler(p);   // C1
            helper.assertTrue(log.equals(List.of("A1", "B1", "B2", "B3", "C1")), "then C: " + log);
            helper.assertTrue(GsTick.rij(p).isEmpty(), "queue empty at the end: " + GsTick.rij(p));
            // a new click: the busy action stops, the rest of the queue is gone
            log.clear();
            GsTick.plan(p, new Proef("D", 5, GsActie.Stand.KLAAR, log));
            GsTick.plan(p, new Proef("E", 1, GsActie.Stand.KLAAR, log));
            GsTick.tickSpeler(p);
            GsTick.vervang(p, new Proef("F", 1, GsActie.Stand.KLAAR, log));
            GsTick.tickSpeler(p);
            GsTick.tickSpeler(p);
            helper.assertTrue(log.equals(List.of("D1", "D-gestopt", "F1")), "a click replaces the queue: " + log);
        } finally {
            GsTick.vergeet(p.getUUID());
            p.discard();
        }
        helper.succeed();
    }

    @GuhTest(template = "empty", batch = BATCH)
    public static void boomOmEnTerug(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos stam = helper.absolutePos(new BlockPos(1, 1, 1));
        GsWereldData d = new GsWereldData();
        GsBoom b = new GsBoom(stam, GsBoom.Soort.BOOM);
        d.bomen.add(b);
        try {
            b.bouw(level);
            helper.assertTrue(level.getBlockState(stam.above(2)).is(Blocks.OAK_LOG), "a standing tree has its trunk");
            helper.assertTrue(level.getBlockState(stam.above(3).east()).is(Blocks.OAK_LEAVES), "and its crown");
            helper.assertTrue(d.boomBij(stam.above(3).east()) == b && d.boomBij(stam) == b, "trunk and crown belong to the tree");
            GsBomen.kap(level, d, b);
            long terug = b.terugOp;
            helper.assertTrue(!b.staat() && terug == level.getGameTime() + GsBoom.Soort.BOOM.terugTicks, "felled: a stump until " + terug);
            helper.assertTrue(level.getBlockState(stam).is(Blocks.OAK_LOG), "the stump (lowest log) stays");
            helper.assertTrue(level.getBlockState(stam.above(2)).isAir() && level.getBlockState(stam.above(3).east()).isAir(),
                    "trunk and crown are gone (for everybody: it is the world itself)");
            GsBomen.tick(level, d, terug - 1);
            helper.assertTrue(!b.staat() && level.getBlockState(stam.above(2)).isAir(), "one tick early: still a stump");
            GsBomen.tick(level, d, terug);
            helper.assertTrue(b.staat() && level.getBlockState(stam.above(2)).is(Blocks.OAK_LOG)
                    && level.getBlockState(stam.above(3).east()).is(Blocks.OAK_LEAVES), "on time: the whole tree is back");
        } finally {
            b.kap(level);
            level.setBlock(stam, Blocks.AIR.defaultBlockState(), 2);
        }
        helper.succeed();
    }
}
