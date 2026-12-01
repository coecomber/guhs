package nl.juiced.guhs.feature.vadsrijk.stadsleven;

import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.tags.BlockTags;
import nl.juiced.guhs.feature.vadsrijk.kern.wereld.TegelBlokken;
import nl.juiced.guhs.gametest.GuhTest;

/** Z8-leven: the crowd and the guards of Het Ridderrijk. Run: {@code runGameTestServer -Pgt=Z8Leven}. */
public class Z8LevenRiddersGameTests {
    private static final String B = "z8_leven";

    /** The seat formula of the crowd hits real wool seats with room above on every stand (real tiles). */
    @GuhTest(template = "empty", batch = B)
    public static void zitplaatsen(GameTestHelper helper) {
        TegelBlokken tegels = new TegelBlokken(helper.getLevel());
        for (Ridders.Tribune t : Ridders.TRIBUNES) {
            int goed = 0, n = 0;
            for (int rij = 0; rij < Ridders.Tribune.RIJEN; rij++) {
                for (double h = t.van() + 0.05; h < t.tot() - 0.05; h += 3 * t.stap(rij)) {
                    BlockPos p = t.zitje(h, rij);
                    n++;
                    if (tegels.staat(p.below()).is(BlockTags.WOOL) && tegels.staat(p).isAir() && tegels.staat(p.above()).isAir()) {
                        goed++;
                    }
                }
            }
            helper.assertTrue(goed > n / 2, "the stand of the " + t.orde() + ": " + goed + " of " + n + " seats");
        }
        helper.succeed();
    }

    /** Nobody walks through the joust, the cake or the shooting lanes; the stands themselves are town. */
    @GuhTest(template = "empty", batch = B)
    public static void nietOpHetSpeelveld(GameTestHelper helper) {
        for (String s : new String[] {"z8_lijst", "z8_lijstbaan_w", "z8_lijstbaan_o", "z8_schietbaan_1", "z8_bavarois", "z8_parade", "z8_das_arena"}) {
            BlockPos p = nl.juiced.guhs.feature.vadsrijk.zone8.wereld.Z8WereldPlekken.plek(s);
            helper.assertTrue(p != null && Ridders.speelveld(net.minecraft.world.phys.Vec3.atBottomCenterOf(p)), s + " is a playing field");
        }
        for (Ridders.Tribune t : Ridders.TRIBUNES) {
            BlockPos z = t.zitje((t.van() + t.tot()) / 2, 4);
            var v = net.minecraft.world.phys.Vec3.atBottomCenterOf(z);
            helper.assertTrue(!Ridders.speelveld(v), "the stand of the " + t.orde() + " is not a playing field");
            helper.assertTrue(Steden.op(v) != null && Steden.op(v).id().equals("z8_veld"), "the stand of the " + t.orde() + " lies in the town: " + Steden.op(v));
        }
        helper.succeed();
    }

    /** A guard bows once a minute for the same knight, per castle. */
    @GuhTest(template = "empty", batch = B)
    public static void buigenMetMate(GameTestHelper helper) {
        UUID u = UUID.randomUUID();
        helper.assertTrue(Ridders.Wacht.mag(u, "z8_hert", 1000) && !Ridders.Wacht.mag(u, "z8_hert", 1500) && Ridders.Wacht.mag(u, "z8_beer", 1500)
                && Ridders.Wacht.mag(u, "z8_hert", 1000 + Ridders.Wacht.PAUZE), "once a minute, per castle");
        helper.assertTrue(Ridders.Wacht.poort("z8_hert") != null && Ridders.Wacht.poort("z8_veld") == null && Ridders.Wacht.poort("z8_driesprong") == null, "only castles have a gate");
        helper.succeed();
    }
}
