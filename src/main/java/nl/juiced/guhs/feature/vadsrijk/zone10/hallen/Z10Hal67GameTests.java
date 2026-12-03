package nl.juiced.guhs.feature.vadsrijk.zone10.hallen;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.state.BlockState;
import nl.juiced.guhs.feature.vadsrijk.zone10.Z10Deuren;
import nl.juiced.guhs.feature.vadsrijk.zone10.wereld.Z10WereldPlekken;
import nl.juiced.guhs.gametest.GuhTest;

/**
 * Zone 10 halls 6 + 7 (slice hal67): the lava flower block, and the real anchors and areas of hal6.json / hal7.json that other slices
 * build on (the raid cushion on the quay, the Koekjespers spot, the cat flap door box, the lookout, the Gelukssteentjes 16..20).
 * Run: {@code runGameTestServer -Pgt=Z10Hal67,Z10Contract}.
 */
public class Z10Hal67GameTests {
    private static final String B = "z10_hal67";

    private static void eis(List<String> fout, String wat, boolean ok) {
        if (!ok) {
            fout.add(wat);
        }
    }

    private static String gebied(BlockPos b) {
        Z10WereldPlekken.Gebied g = b == null ? null : Z10WereldPlekken.gebied(b.getX() + 0.5, b.getY() + 0.5, b.getZ() + 0.5);
        return g == null ? "-" : g.id();
    }

    /** The lava flower: registered, no collision, never set alight by the lava of the moat, a little light. */
    @GuhTest(template = "empty", batch = B)
    public static void lavabloem(GameTestHelper helper) {
        List<String> fout = new ArrayList<>();
        BlockState s = Z10Hal6Blokken.LAVABLOEM.get().defaultBlockState();
        BlockPos p = helper.absolutePos(new BlockPos(1, 1, 1));
        eis(fout, "registered as guhs:vr_zone10_hal6_lavabloem", Z10Hal6Blokken.LAVABLOEM.getId().getPath().equals("vr_zone10_hal6_lavabloem"));
        eis(fout, "no collision", s.getCollisionShape(helper.getLevel(), p).isEmpty());
        eis(fout, "not ignited by lava", !s.ignitedByLava());
        eis(fout, "glows a little", s.getLightEmission() > 0 && s.getLightEmission() < 10);
        helper.assertTrue(fout.isEmpty(), fout.size() + ": " + fout);
        helper.succeed();
    }

    /** The anchors and areas hal6.json and hal7.json set (other slices read them). */
    @GuhTest(template = "empty", batch = B)
    public static void plekken(GameTestHelper helper) {
        List<String> fout = new ArrayList<>();
        String[][] waar = {{"zone10_raid_ingang", "zone10_pers_kade"}, {"zone10_pers_kade", "zone10_pers_kade"}, {"zone10_koekjespers", "zone10_pers_kade"},
                {"zone10_buizenpost_uit", "zone10_pers_kade"}, {"zone10_meterzaal", "zone10_meterzaal"}, {"zone10_dictaat", "zone10_meterzaal"},
                {"zone10_duimtuintje", "zone10_duimtuintje"}, {"zone10_pers", "zone10_pers_buiten"}, {"zone10_salamander_moeder", "zone10_pers_buiten"},
                {"zone10_schat_vingerhoed", "zone10_pers_buiten"}, {"zone10_grenspoort", "zone10_grenspoort"}, {"zone10_kampvuur_grenspoort", "zone10_grenspoort"},
                {"zone10_kattenluik", "zone10_poort"}, {"zone10_poorttoren", "zone10_poort"}, {"zone10_steentje_20", "zone10_poort"},
                {"zone10_gal_67", "zone10_gal_67"}};
        for (String[] t : waar) {
            BlockPos b = Z10WereldPlekken.plek(t[0]);
            eis(fout, t[0] + " in " + t[1] + ": " + gebied(b), b != null && gebied(b).equals(t[1]));
        }
        // the raid cushion is the exact spot of hal6 (not the contract's estimate), Fluister and Hendel have room 3 to the west
        eis(fout, "raid cushion on the quay", new BlockPos(5321, 78, -3146).equals(Z10WereldPlekken.plek("zone10_raid_ingang")));
        // the cat flap: the contract's per-player door box lies on the anchor of hal7 (the free 3 x 3 in the gate)
        Z10Deuren.Deur d = Z10Deuren.van("zone10_kattenluik");
        BlockPos l = Z10WereldPlekken.plek("zone10_kattenluik");
        eis(fout, "cat flap door box round the anchor " + l, d != null && l != null && d.bevat(l.getX() + 0.5, l.getY() + 0.5, l.getZ() + 0.5)
                && d.bevat(l.getX() - 0.5, l.getY() + 2.5, l.getZ() + 1.5));
        for (int n = 16; n <= 20; n++) {
            BlockPos b = Z10WereldPlekken.plek("zone10_steentje_" + n);
            int hal = b == null ? -1 : Z10WereldPlekken.hal(b.getX() + 0.5, b.getY() + 0.5, b.getZ() + 0.5);
            eis(fout, "steentje " + n + " in hall " + (n <= 18 ? 6 : 7) + ": " + hal, hal == (n <= 18 ? 6 : 7));
        }
        helper.assertTrue(fout.isEmpty(), fout.size() + ": " + fout);
        helper.succeed();
    }
}
