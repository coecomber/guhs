package nl.juiced.guhs.feature.vadsrijk.stadsleven;

import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.gametest.GuhTest;

/** Z9-leven: the reader of De Boekenlegger. Run: {@code runGameTestServer -Pgt=Z9Leven}. */
public class Z9LevenLezersGameTests {
    /** A reader with listeners in De Boekenlegger only; he reads his four lines, then a listener says something; the next story is another one. */
    @GuhTest(template = "empty", batch = "z9_leven_lezers", timeoutTicks = 2000)
    public static void voorlezen(GameTestHelper helper) {
        ServerLevel sl = helper.getLevel();
        BlockPos o = StadslevenGameTests.bouwStad(helper);
        StadslevenGameTests.forceer(helper, o, true);
        StadslevenGameTests.begin(helper, o);
        StadslevenGameTests.wacht(helper, o, 0, () -> {
            try {
                Vec3 bij = Vec3.atBottomCenterOf(o.offset(4, 1, 24));
                helper.assertTrue(Lezers.Voorlees.maak(sl, Steden.testStad, bij, sl.getRandom(), StadsLeven.Niveau.VOL) == null, "only in De Boekenlegger");
                Steden.Stad legger = new Steden.Stad(Lezers.STAD, 9, Set.of(), false);
                Steden.testStad = legger;
                Babbels.testHoort = true;
                Lezers.Voorlees v = null;
                for (int i = 0; i < 20 && v == null; i++) {
                    v = Lezers.Voorlees.maak(sl, legger, bij, sl.getRandom(), StadsLeven.Niveau.VOL);
                }
                helper.assertTrue(v != null && v.luister.size() >= 2 && v.leden.size() == v.luister.size() + 1, "a reader with listeners");
                StadsLeven.GROEPEN.put(v.sleutel, v);
                int eerste = v.verhaal;
                for (int t = 0; t < 60 + 96 * Lezers.ZINNEN - 4; t++) {
                    helper.assertTrue(v.tick(sl), "goes on");
                }
                helper.assertTrue(v.zin == Lezers.ZINNEN && v.verhaal == eerste && v.lezer.getCustomName() != null, "all four lines read: " + v.zin);
                for (int t = 0; t < 12; t++) {
                    v.tick(sl);
                }
                helper.assertTrue(v.zin == 0 && v.verhaal != eerste && v.luister.stream().anyMatch(g -> g.getCustomName() != null), "a listener answers, another story next");
                helper.assertTrue("lezer".equals(v.klikRegel(v.lezer)) && "luister".equals(v.klikRegel(v.luister.get(0))), "click lines");
            } finally {
                StadslevenGameTests.einde(helper, o);
            }
            helper.succeed();
        });
    }
}
