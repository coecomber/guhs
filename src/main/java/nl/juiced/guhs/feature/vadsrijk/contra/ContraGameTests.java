package nl.juiced.guhs.feature.vadsrijk.contra;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CopperBulbBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import nl.juiced.guhs.feature.vadsrijk.contra.schip.SchipData;
import nl.juiced.guhs.feature.vadsrijk.contra.schip.Schepen;
import nl.juiced.guhs.feature.vadsrijk.contra.schip.Vaarroute;
import nl.juiced.guhs.feature.vadsrijk.contra.schip.Vadsschip;
import nl.juiced.guhs.gametest.GuhTest;

/**
 * VW-CONTRA: the machines' anchor: registered, every kind has a frame (never on the anchor's own spot), placing builds the frame
 * once (turned with the facing), the battery fill level is saved and switches the gauge lamps, removing takes the frame along.
 * Run: {@code runGameTestServer -Pgt=ContraGameTests}.
 */
public class ContraGameTests {
    private static final String BATCH = "vw_contra";

    @GuhTest(template = "empty", batch = BATCH, timeoutTicks = 200)
    public static void ankerBouwtEnBreekt(GameTestHelper helper) {
        ServerLevel sl = helper.getLevel();
        helper.assertTrue(Contrapties.BLOK.get() != null && Contrapties.BE.get().isValid(Contrapties.anker(ContraSoort.ZONNEKROON, Direction.NORTH)),
                "anchor block + block entity registered for every state");
        for (ContraSoort s : ContraSoort.values()) {
            Voxels v = Bouwwerken.frame(s, null);
            helper.assertTrue(!v.leeg() || s == ContraSoort.VADSSCHIP || s == ContraSoort.KLOKSPITS || s == ContraSoort.TRAMRING, "a frame for " + s);
            helper.assertTrue(v.get(0, 0, 0) == null, "the frame never overwrites the anchor: " + s);
        }
        // the batteries, turned to the east, far enough from the test plot's neighbours
        BlockPos anker = helper.absolutePos(new BlockPos(1, 2, 1)).offset(0, 0, 0);
        ContraBlokEntity be = Contrapties.plaats(sl, anker, ContraSoort.BUBBELBATTERIJEN, Direction.EAST);
        helper.assertTrue(be != null && be.gebouwd(), "placing builds the frame at once");
        helper.assertTrue(sl.getBlockState(anker).is(Contrapties.BLOK.get()), "the anchor stands");
        Rotation r = Bouwwerken.draai(Direction.EAST);
        int[] d = Bouwwerken.TORENS[0];
        BlockPos sokkel = anker.offset(new BlockPos(d[0], 0, d[1]).rotate(r));
        helper.assertTrue(sl.getBlockState(sokkel).is(Blocks.WAXED_CUT_COPPER), "tower 1's base, turned with the facing: " + sl.getBlockState(sokkel));
        BlockPos lamp0 = anker.offset(new BlockPos(d[0], Bouwwerken.meterY(0, 0), Bouwwerken.meterZ(0)).rotate(r));
        BlockPos lamp3 = anker.offset(new BlockPos(d[0], Bouwwerken.meterY(0, 3), Bouwwerken.meterZ(0)).rotate(r));
        helper.assertTrue(lit(sl.getBlockState(lamp3)), "full by default: the top gauge lamp is lit");
        helper.assertTrue(Contrapties.zetVulling(sl, anker, 0, 1), "fill level can be set");
        helper.assertTrue(be.vulling(0) == 1 && be.vulling(1) == ContraBlokEntity.VOL, "only that tower changed");
        helper.assertTrue(lit(sl.getBlockState(lamp0)) && !lit(sl.getBlockState(lamp3)), "the gauge follows the fill level");
        Contrapties.weg(sl, be);
        helper.assertTrue(sl.getBlockState(anker).isAir() && sl.getBlockState(sokkel).isAir(), "removing takes the anchor and its frame");
        helper.succeed();
    }

    /**
     * VW-SCHIP: the route starts and ends at the berth and goes far out; a berth anchor brings its ship, which lies still with a
     * walkable deck.
     */
    @GuhTest(template = "empty", batch = BATCH, timeoutTicks = 200)
    public static void vadsschipLigtAan(GameTestHelper helper) {
        ServerLevel sl = helper.getLevel();
        Vaarroute r = Schepen.route(Schepen.ligplaats(), Direction.NORTH);
        helper.assertTrue(r.stand(0).aanLig() && r.stand(Vaarroute.VERTREK + r.duur + 1).aanLig(), "at the berth before and after the trip");
        Vaarroute.Stand ver = r.stand(Vaarroute.VERTREK + r.duur * 0.4f);
        helper.assertTrue(!ver.aanLig() && Math.hypot(ver.x(), ver.z()) > 150, "out at sea halfway: " + ver);
        helper.assertTrue(r.duur > 60 && r.duur < 400, "a trip of a few minutes: " + r.duur);
        SchipData d = SchipData.get(sl.getServer());
        long oud = d.start;
        d.start = sl.getGameTime() - (long) ((Vaarroute.VERTREK + r.duur + 10) * 20);   // (lying at the berth now)
        BlockPos anker = helper.absolutePos(new BlockPos(1, 2, 1));
        Contrapties.plaats(sl, anker, ContraSoort.VADSSCHIP, Direction.NORTH);
        helper.succeedWhen(() -> {
            java.util.List<Vadsschip> l = sl.getEntitiesOfClass(Vadsschip.class, new net.minecraft.world.phys.AABB(anker).inflate(24));
            helper.assertTrue(l.size() == 1, "one ship at its anchor: " + l.size());
            Vadsschip s = l.get(0);
            helper.assertTrue(s.aanLig(), "it lies still");
            helper.assertTrue(s.getParts()[0].canBeCollidedWith(null), "the deck is walkable while it lies still");
            s.discard();
            sl.removeBlock(anker, false);
            d.start = oud;
        });
    }

    private static boolean lit(BlockState s) {
        return s.getBlock() instanceof CopperBulbBlock && s.getValue(CopperBulbBlock.LIT);
    }
}
