package nl.juiced.guhs.feature.guhscape.muziek;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import nl.juiced.guhs.gametest.GuhMockPlayer;
import nl.juiced.guhs.gametest.GuhTest;
import nl.juiced.guhs.storage.Nbt;

/**
 * Guhscape music: areas -> unlock -> saved. Run: {@code runGameTestServer -Pgt=GsMuziekGameTests}.
 */
public class GsMuziekGameTests {
    @GuhTest(template = "empty", batch = "guhscape_muziek")
    public static void ontgrendelEnBewaar(GameTestHelper helper) {
        ServerPlayer p = GuhMockPlayer.of(helper);
        // free from the start, the rest locked
        helper.assertTrue(GsMuziekServer.isVrij(p, GsMuziekNummer.INLOGGEN) && GsMuziekServer.isVrij(p, GsMuziekNummer.GUHSCHOOL), "login + Guhschool free");
        helper.assertTrue(!GsMuziekServer.isVrij(p, GsMuziekNummer.KNABBELSTEDE), "Knabbelstede locked at first");
        // the POC test area is Knabbelstede; far away: no area
        helper.assertTrue(GsMuziekGebieden.op(new BlockPos(0, 64, 3)).nummer() == GsMuziekNummer.KNABBELSTEDE, "spawn tile = Knabbelstede");
        helper.assertTrue(GsMuziekGebieden.op(new BlockPos(5000, 64, 5000)) == null, "no area far away");
        helper.assertTrue(GsMuziekServer.controleer(p, new BlockPos(5000, 64, 5000)) == null && !GsMuziekServer.isVrij(p, GsMuziekNummer.KNABBELSTEDE),
                "outside every area: nothing unlocks");
        // walking in unlocks once
        helper.assertTrue(GsMuziekServer.controleer(p, new BlockPos(0, 64, 3)) == GsMuziekNummer.KNABBELSTEDE, "the area's track");
        helper.assertTrue(GsMuziekServer.isVrij(p, GsMuziekNummer.KNABBELSTEDE), "Knabbelstede unlocked");
        helper.assertTrue(!GsMuziekServer.ontgrendel(p, GsMuziekNummer.KNABBELSTEDE), "a second time: already unlocked");
        // an added area with a higher priority wins inside the test area, and unlocks its own track
        GsMuziekGebieden.voegToe(new GsMuziekGebied("gt_kust", GsMuziekNummer.DE_KUST, 10, 10, 12, 12, -64, 320, 5));
        try {
            helper.assertTrue(GsMuziekGebieden.op(new BlockPos(11, 64, 11)).nummer() == GsMuziekNummer.DE_KUST, "higher priority wins");
            helper.assertTrue(GsMuziekGebieden.op(new BlockPos(9, 64, 11)).nummer() == GsMuziekNummer.KNABBELSTEDE, "next to it: the town");
            GsMuziekServer.controleer(p, new BlockPos(11, 64, 11));
            helper.assertTrue(GsMuziekServer.isVrij(p, GsMuziekNummer.DE_KUST), "De Zilte Kust unlocked");
        } finally {
            GsMuziekGebieden.verwijder("gt_kust");
        }
        // saved with the player (attachment in player.dat) and loaded into another
        CompoundTag tag = Nbt.saveWithoutId(p);
        ServerPlayer q = GuhMockPlayer.of(helper);
        helper.assertTrue(!GsMuziekServer.isVrij(q, GsMuziekNummer.KNABBELSTEDE), "a fresh player has it locked");
        Nbt.load(q, tag);
        helper.assertTrue(GsMuziekServer.isVrij(q, GsMuziekNummer.KNABBELSTEDE) && GsMuziekServer.isVrij(q, GsMuziekNummer.DE_KUST),
                "unlocks are saved and loaded");
        helper.assertTrue(!GsMuziekServer.isVrij(q, GsMuziekNummer.DE_HOOFDSTAD), "the others stay locked");
        helper.succeed();
    }
}
