package nl.juiced.guhs.feature.guhscape.stad;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import nl.juiced.guhs.gametest.GuhTest;

/**
 * Game test of slice stad (batch gs_stad; run with {@code -Pgt=GsStadGameTests}): Knabbelstede is placed in one go (far away in the
 * test level: the test server has no guhscape dimension) without throwing, and {@link GsStad#controleer} finds every cell as the
 * pieces say (no air holes, no unknown blocks or properties), the key blocks, the NPCs and both roads reachable on foot from the
 * respawn tile by the kern's walking rules, and the trees standing.
 */
public class GsStadGameTests {
    private static final String BATCH = "gs_stad";

    @GuhTest(template = "empty", batch = BATCH, timeoutTicks = 400)
    public static void knabbelstedeStaat(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos o = helper.absolutePos(BlockPos.ZERO).offset(4000, 0, 4000).atY(150);
        GsStad.Uitkomst u = GsStad.bouw(level, o);
        GsStad.Check k = GsStad.controleer(level, o);
        for (String r : k.regels()) {
            helper.getLevel().getServer().sendSystemMessage(net.minecraft.network.chat.Component.literal("[gs_stad] " + r));
        }
        helper.assertTrue(u.npcs() == GsKnabbelstedeData.NPC_ID.length, "every NPC spawned: " + u);
        helper.assertTrue(k.ok(), "Knabbelstede check: " + String.join(" | ", k.regels()));
        helper.succeed();
    }
}
