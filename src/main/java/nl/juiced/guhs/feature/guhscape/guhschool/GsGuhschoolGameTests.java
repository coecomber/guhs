package nl.juiced.guhs.feature.guhscape.guhschool;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import nl.juiced.guhs.feature.guhscape.kern.GsPad;
import nl.juiced.guhs.gametest.GuhMockPlayer;
import nl.juiced.guhs.gametest.GuhTest;

/**
 * Game test of the Guhschool (batch gs_guhschool; run with {@code -Pgt=GsGuhschoolGameTests}): the island is placed in one go (far away
 * in the test level: the test server has no guhscape dimension) and {@link GsGuhschool#controleer} finds the palettes sound, the key
 * blocks, every guide spawned and reachable on foot from the start tile, the jetty, every anchor and the trees; and a new player starts
 * there: a fresh player's school state says "start on the island" (and after skipping or the boat: not any more), it survives saving,
 * and the start tile is a standable tile of the island.
 */
public class GsGuhschoolGameTests {
    private static final String BATCH = "gs_guhschool";

    @GuhTest(template = "empty", batch = BATCH, timeoutTicks = 400)
    public static void eilandStaatEnNieuweSpelerBegintDaar(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos o = helper.absolutePos(BlockPos.ZERO).offset(-4000, 0, 4000).atY(150);
        GsGuhschool.Uitkomst u = GsGuhschool.bouw(level, o);
        GsGuhschool.Check k = GsGuhschool.controleer(level, o);
        for (String r : k.regels()) {
            level.getServer().sendSystemMessage(Component.literal("[gs_guhschool] " + r));
        }
        helper.assertTrue(u.gidsen() == GsGuhschoolData.GIDS_ID.length, "every guide spawned: " + u);
        helper.assertTrue(k.ok(), "Guhschool check: " + String.join(" | ", k.regels()));

        // a new player starts on the island
        ServerPlayer p = GuhMockPlayer.of(helper);
        GsGuhschoolStaat s = GsGuhschoolStaat.van(p);
        helper.assertTrue(s.staat == GsGuhschoolStaat.NIEUW && GsGuhschool.magStarten(s), "a new player starts on the island");
        BlockPos start = o.offset(GsGuhschoolData.START[0], GsGuhschoolData.START[1], GsGuhschoolData.START[2]);
        helper.assertTrue(GsPad.staanbaar(level, start), "the start tile is standable: " + start.toShortString());
        p.teleportTo(start.getX() + 0.5, start.getY(), start.getZ() + 0.5);
        helper.assertTrue(p.blockPosition().equals(start), "the new player stands on the schoolplein");
        s.staat = GsGuhschoolStaat.BEZIG;
        s.afgevinkt.add("praten.juf_wijsvinger");
        helper.assertTrue(GsGuhschool.magStarten(s), "still on the island while busy");
        GsGuhschoolStaat terug = rondje(helper, s);
        helper.assertTrue(terug.staat == GsGuhschoolStaat.BEZIG && terug.afgevinkt.contains("praten.juf_wijsvinger"), "saved and read back");
        s.staat = GsGuhschoolStaat.OVERGESLAGEN;
        helper.assertTrue(!GsGuhschool.magStarten(s), "skipped: no island any more");
        s.staat = GsGuhschoolStaat.KLAAR;
        helper.assertTrue(!GsGuhschool.magStarten(rondje(helper, s)), "after the boat: no island any more");
        helper.succeed();
    }

    private static GsGuhschoolStaat rondje(GameTestHelper helper, GsGuhschoolStaat s) {
        TagValueOutput out = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, helper.getLevel().registryAccess());
        s.serialize(out);
        CompoundTag t = out.buildResult();
        GsGuhschoolStaat d = new GsGuhschoolStaat();
        d.deserialize(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), t));
        return d;
    }
}
