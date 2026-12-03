package nl.juiced.guhs.feature.vadsrijk.zone10.hallen;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import nl.juiced.guhs.feature.vadsrijk.zone10.Z10Deuren;
import nl.juiced.guhs.feature.vadsrijk.zone10.Z10Ids;
import nl.juiced.guhs.feature.vadsrijk.zone10.wereld.Z10WereldPlekken;
import nl.juiced.guhs.gametest.GuhTest;

/**
 * z10 hal4: Het Vergeten Rijk's real places (plekken/hal4.json) lie where the story needs them: every hall-4 anchor in hall 4, the
 * special ones in their own area (the empty seventh plinth by the guard house, the First King on the lane, the kitchen, the stair), the
 * heel door's box holds the anchor and puts a shut-out player back on the stair side, and the drawn door fills the middle of that box.
 * Run: {@code runGameTestServer -Pgt=Z10Hal4}.
 */
public class Z10Hal4GameTests {
    private static void eis(List<String> fout, String wat, boolean ok) {
        if (!ok) {
            fout.add(wat);
        }
    }

    private static String gebied(BlockPos b) {
        Z10WereldPlekken.Gebied g = b == null ? null : Z10WereldPlekken.gebied(b.getX() + 0.5, b.getY() + 0.5, b.getZ() + 0.5);
        return g == null ? "-" : g.id();
    }

    @GuhTest(template = "empty", batch = "z10_hal4")
    public static void plekken(GameTestHelper helper) {
        List<String> fout = new ArrayList<>();
        eis(fout, "the hall sources are read (gebouwd)", Z10WereldPlekken.GEBOUWD);
        for (String id : Z10Hal4.ANKERS) {
            BlockPos b = Z10WereldPlekken.plek(id);
            int hal = b == null ? -1 : Z10WereldPlekken.hal(b.getX() + 0.5, b.getY() + 0.5, b.getZ() + 0.5);
            eis(fout, id + " in hall 4: " + hal, hal == 4);
        }
        for (int n = 10; n <= 12; n++) {
            eis(fout, "steentje " + n + " belongs to hall 4", Z10Ids.halVanSteentje(n) == 4);
        }
        eis(fout, "zone10_lege_sokkel in zone10_wachthuisje: " + gebied(Z10WereldPlekken.plek("zone10_lege_sokkel")),
                gebied(Z10WereldPlekken.plek("zone10_lege_sokkel")).equals("zone10_wachthuisje"));
        eis(fout, "zone10_eerste_koning in zone10_koningslaan: " + gebied(Z10WereldPlekken.plek("zone10_eerste_koning")),
                gebied(Z10WereldPlekken.plek("zone10_eerste_koning")).equals("zone10_koningslaan"));
        eis(fout, "zone10_krijtje in zone10_keukentje: " + gebied(Z10WereldPlekken.plek("zone10_krijtje")),
                gebied(Z10WereldPlekken.plek("zone10_krijtje")).equals("zone10_keukentje"));
        eis(fout, "zone10_trap_onder on the stair: " + gebied(Z10WereldPlekken.plek("zone10_trap_onder")),
                gebied(Z10WereldPlekken.plek("zone10_trap_onder")).equals("zone10_vergeten_trap"));
        eis(fout, "the lookout in the bowl is high up", Z10WereldPlekken.plek("zone10_schaal") != null && Z10WereldPlekken.plek("zone10_schaal").getY() > 150);
        // the heel door
        Z10Deuren.Deur d = Z10Deuren.van("zone10_hiel");
        BlockPos h = Z10WereldPlekken.plek("zone10_hiel");
        BlockPos t = Z10WereldPlekken.plek("zone10_trap_onder");
        eis(fout, "the heel door is registered", d != null && d.perSpeler());
        if (d != null && h != null && t != null) {
            eis(fout, "the door box holds the heel anchor", d.bevat(h.getX() + 0.5, h.getY() + 0.5, h.getZ() + 0.5));
            eis(fout, "a shut-out player goes back to the stair side, outside the box", d.uit().contains(t) && !d.bevat(t.getX() + 0.5, t.getY() + 0.5, t.getZ() + 0.5)
                    && t.distManhattan(h) <= 6);
            for (BlockPos p : Z10Hal4.deur().keySet()) {
                eis(fout, "drawn door cell in the box: " + p.toShortString(), d.bevat(p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5));
            }
            eis(fout, "the drawn door has 9 cells", Z10Hal4.deur().size() == 9);
        }
        helper.assertTrue(fout.isEmpty(), fout.size() + ": " + fout);
        helper.succeed();
    }
}
