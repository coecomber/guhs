package nl.juiced.guhs.feature.guhscape.quest;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.cow.Cow;
import net.minecraft.world.entity.animal.sheep.Sheep;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import nl.juiced.guhs.feature.guhscape.inv.GsInventaris;
import nl.juiced.guhs.feature.guhscape.skill.GsSkill;
import nl.juiced.guhs.feature.guhscape.skill.GsSkills;
import nl.juiced.guhs.feature.guhscape.skill.GsXp;
import nl.juiced.guhs.gametest.GuhMockPlayer;
import nl.juiced.guhs.gametest.GuhTest;

/**
 * The two starter quests, step by step, the way a player does them (batch gs_quests; {@code -Pgt=GsQuestGameTests}): every line of
 * the conversations is clicked through and the choices are picked (including "back to this menu" and a clue from the miller), the
 * farm is worked (Gerda on the nest first, an egg, milking, grain -> hopper -> lever -> scooping flour, the shears from the nail,
 * shearing until 12 tufts, spinning 12 balls), things are handed in, and the rewards arrive (quest points, XP x RATE, items).
 */
public class GsQuestGameTests {
    private static final String BATCH = "gs_quests";

    /** Clicks "verder" until the conversation waits on a choice (or ends); returns what it waits on. */
    private static String door(ServerPlayer p) {
        for (int i = 0; i < 80 && "zeg".equals(GsGesprek.wacht(p)); i++) {
            GsGesprek.antwoord(p, -1);
        }
        return GsGesprek.wacht(p);
    }

    private static void kies(GameTestHelper helper, ServerPlayer p, int k, String moetBevatten) {
        helper.assertTrue("kies".equals(door(p)), "a choice comes; now: " + GsGesprek.wacht(p) + " " + GsGesprek.tekstNu(p));
        helper.assertTrue(GsGesprek.tekstNu(p).contains(moetBevatten), "the choice has '" + moetBevatten + "': " + GsGesprek.tekstNu(p));
        GsGesprek.antwoord(p, k);
    }

    private static void praat(ServerPlayer p, String npc) {
        GsGesprek.begin(p, npc, null, b -> GsGesprekken.inhoud(b, npc));
    }

    @GuhTest(template = "empty", batch = BATCH, timeoutTicks = 200)
    public static void beginnersquests(GameTestHelper helper) {
        ServerPlayer p = GuhMockPlayer.of(helper);
        ServerLevel level = helper.getLevel();
        GsQuestFeature.testBuiten = true;
        try {
            GsQuests.reset(p, null);
            GsInventaris.leeg(p);
            GsSkills.reset(p);

            // ================================================= De Vlaaibelasting =================================================
            helper.assertTrue(GsQuests.status(p, KokQuest.ID) == GsQuestStatus.NIET_BEGONNEN, "kok: not started");
            praat(p, KokQuest.KOK);
            kies(helper, p, 0, "Gaat het wel?");
            kies(helper, p, 1, "Wie heeft het gepakt?");          // "who took it?" ...
            kies(helper, p, 0, "Ik haal het wel voor je.");       // ... and back in the same menu
            helper.assertTrue("".equals(door(p)), "the start ends the conversation");
            helper.assertTrue(GsQuests.status(p, KokQuest.ID) == GsQuestStatus.BEZIG && GsQuests.stap(p, KokQuest.ID) == 1, "kok: started");
            helper.assertTrue(GsBoerderij.heeft(p, GsQuestItems.EMMER.get()) && GsBoerderij.heeft(p, GsQuestItems.POT.get()), "an empty bucket and pot");
            helper.assertTrue(GsQuests.gevolgd(p) != null && KokQuest.ID.equals(GsQuests.gevolgd(p).id), "the new quest is followed");
            helper.assertTrue(GsQuests.quest(KokQuest.ID).tracker(p).stap().getString().contains("ei"), "tracker: pick an egg first");

            // the egg: Gerda sits on it the first time
            BlockPos nest = helper.absolutePos(new BlockPos(1, 1, 1));
            GsQuestBouw.nest(level, nest, false);
            GsBoerderij.raapEi(p, level, nest);
            helper.assertTrue(!GsBoerderij.heeft(p, GsQuestItems.EI.get()) && GsBoerderij.heeftEi(level, nest), "Gerda sits on it: no egg yet");
            GsQuestData.van(p).boer().putLong("gerda", -1000L);   // (some ticks later: she went scratching)
            GsBoerderij.onderzoekNest(p, level, nest);
            GsBoerderij.raapEi(p, level, nest);
            helper.assertTrue(GsBoerderij.heeft(p, GsQuestItems.EI.get()) && !GsBoerderij.heeftEi(level, nest), "an egg, the nest is empty for everyone");
            helper.assertTrue(GsQuests.vlag(p, KokQuest.ID, "klomp"), "the clog clue from the nest");

            // the milk
            Cow koe = EntityType.COW.create(level, EntitySpawnReason.EVENT);
            koe.snapTo(helper.absoluteVec(new net.minecraft.world.phys.Vec3(3.5, 1, 3.5)));
            level.addFreshEntity(koe);
            GsBoerderij.melk(p, koe);
            helper.assertTrue(GsBoerderij.heeft(p, GsQuestItems.EMMER_MELK.get()) && !GsBoerderij.heeft(p, GsQuestItems.EMMER.get()), "a bucket of milk");

            // the flour: grain -> hopper -> lever -> bin
            BlockPos graan = helper.absolutePos(new BlockPos(5, 1, 1));
            level.setBlock(graan.below(), Blocks.FARMLAND.defaultBlockState(), 2);
            level.setBlock(graan, Blocks.WHEAT.defaultBlockState().setValue(CropBlock.AGE, 7), 2);
            GsBoerderij.oogst(p, level, graan);
            helper.assertTrue(GsBoerderij.heeft(p, GsQuestItems.GRAAN.get()) && level.getBlockState(graan).getValue(CropBlock.AGE) == 0, "grain picked, the ear is young again");
            GsBoerderij.schep(p);
            helper.assertTrue(!GsBoerderij.heeft(p, GsQuestItems.POT_MEEL.get()), "nothing to scoop yet");
            GsBoerderij.doeInTrechter(p);
            helper.assertTrue(GsBoerderij.trechterVol(p) && !GsBoerderij.heeft(p, GsQuestItems.GRAAN.get()), "grain in the hopper");
            GsBoerderij.hendel(p, level, helper.absolutePos(new BlockPos(6, 1, 1)));
            helper.assertTrue(!GsBoerderij.trechterVol(p) && GsBoerderij.meelInBak(p) == 1, "the lever grinds it into the bin");
            GsBoerderij.schep(p);
            helper.assertTrue(GsBoerderij.heeft(p, GsQuestItems.POT_MEEL.get()) && GsBoerderij.meelInBak(p) == 0, "a pot of flour");
            helper.assertTrue(GsQuests.quest(KokQuest.ID).tracker(p).stap().getString().contains("Kok Puddingbeen"), "tracker: bring it to the cook");

            // a clue from the miller (and "back to this menu")
            praat(p, "molenaar_wiekewaai");
            kies(helper, p, 0, "vannacht");
            kies(helper, p, 2, "Dank je");
            door(p);
            helper.assertTrue(GsQuests.vlag(p, KokQuest.ID, "nacht"), "the miller saw the cook at night");

            // hand in: one line per thing, then the twist with the clue options
            praat(p, KokQuest.KOK);
            kies(helper, p, 0, "nachthemd");
            helper.assertTrue("".equals(door(p)), "the twist runs to its end");
            helper.assertTrue(GsQuests.status(p, KokQuest.ID) == GsQuestStatus.KLAAR, "De Vlaaibelasting done");
            helper.assertTrue(GsQuests.questPunten(p) == 1, "1 quest point: " + GsQuests.questPunten(p));
            helper.assertTrue(GsSkills.tienden(p, GsSkill.KOKEN) == Math.round(500 * GsXp.RATE * 10), "500 base Koken XP x RATE");
            helper.assertTrue(GsBoerderij.heeft(p, GsQuestItems.KOKSMUTS.get()) && GsInventaris.aantal(p, GsQuestItems.OEFENVLAAI.get()) == 3, "koksmuts + 3 oefenvlaaien");
            helper.assertTrue(!GsBoerderij.heeft(p, GsQuestItems.EI.get()) && !GsBoerderij.heeft(p, GsQuestItems.EMMER_MELK.get())
                    && !GsBoerderij.heeft(p, GsQuestItems.POT_MEEL.get()), "egg, milk and flour handed in");

            // ================================================= Een Trui voor Stro-Sjaak =================================================
            GsInventaris.leeg(p);
            praat(p, WolQuest.BOERIN);
            kies(helper, p, 2, "Wat is er aan de hand?");
            kies(helper, p, 1, "koud hebben");
            kies(helper, p, 1, "Waarom twaalf?");
            kies(helper, p, 0, "Ik haal de wol wel.");
            door(p);
            helper.assertTrue(GsQuests.status(p, WolQuest.ID) == GsQuestStatus.BEZIG, "wol: started");
            helper.assertTrue(WolQuest.ID.equals(GsQuests.gevolgd(p).id), "the wool quest is followed now");
            helper.assertTrue(GsQuests.quest(WolQuest.ID).tracker(p).stap().getString().contains("schapenschaar"), "tracker: get the shears");
            Sheep schaap = EntityType.SHEEP.create(level, EntitySpawnReason.EVENT);
            schaap.snapTo(helper.absoluteVec(new net.minecraft.world.phys.Vec3(1.5, 1, 4.5)));
            level.addFreshEntity(schaap);
            GsBoerderij.scheer(p, schaap);
            helper.assertTrue(!schaap.isSheared() && !GsBoerderij.heeft(p, GsQuestItems.WOLPLUK.get()), "no shears, no wool");
            GsBoerderij.pakSchaar(p);
            helper.assertTrue(GsBoerderij.heeft(p, GsQuestItems.SCHAAR.get()), "the shears from the nail");
            for (int i = 0; i < 300 && GsInventaris.aantal(p, GsQuestItems.WOLPLUK.get()) < WolQuest.NODIG; i++) {
                schaap.setSheared(false);
                GsBoerderij.scheer(p, schaap);
            }
            helper.assertTrue(GsInventaris.aantal(p, GsQuestItems.WOLPLUK.get()) == WolQuest.NODIG && schaap.isSheared(), "12 tufts of wool");
            // tufts are no good to her
            praat(p, WolQuest.BOERIN);
            door(p);
            helper.assertTrue(WolQuest.ingeleverd(p) == 0, "tufts are not handed in");
            int spin = 0;
            while (GsBoerderij.spinEen(p)) {
                spin++;
            }
            helper.assertTrue(spin == WolQuest.NODIG && GsInventaris.aantal(p, GsQuestItems.BOL_WOL.get()) == WolQuest.NODIG, "12 balls of wool: " + spin);
            helper.assertTrue(GsSkills.tienden(p, GsSkill.AMBACHT) == Math.round(WolQuest.NODIG * GsBoerderij.SPIN_XP * GsXp.RATE * 10), "spinning gives Ambacht XP");
            praat(p, WolQuest.BOERIN);
            kies(helper, p, 0, "roze");
            helper.assertTrue("".equals(door(p)), "the twist runs to its end");
            helper.assertTrue(GsQuests.status(p, WolQuest.ID) == GsQuestStatus.KLAAR, "Een Trui voor Stro-Sjaak done");
            helper.assertTrue(GsQuests.questPunten(p) == 2, "2 quest points");
            helper.assertTrue(GsInventaris.aantal(p, GsQuestBeloning.munt()) == 60, "60 guhlden");
            helper.assertTrue(GsBoerderij.heeft(p, GsQuestItems.OORTJESMUTS.get()) && GsBoerderij.heeft(p, GsQuestItems.KRAAIENKNOOPJE.get()), "muts + knoopje");
            helper.assertTrue(!GsBoerderij.heeft(p, GsQuestItems.BOL_WOL.get()), "the balls are knitted into the jumper");

            // the Pijlenpikker needs Boogschieten 10, and now it is the only one left to follow
            helper.assertTrue(!GsQuests.eisenVoldaan(p, PijlenpikkerQuest.ID), "Boogschieten 1 is not enough");
            GsSkills.zetXp(p, GsSkill.BOOGSCHIETEN, GsXp.xpVoor(10));
            helper.assertTrue(GsQuests.eisenVoldaan(p, PijlenpikkerQuest.ID), "Boogschieten 10 is");
            helper.assertTrue(GsQuests.gevolgd(p) != null && PijlenpikkerQuest.ID.equals(GsQuests.gevolgd(p).id), "followed: the Pijlenpikker");
            koe.discard();
            schaap.discard();
        } finally {
            GsQuestFeature.testBuiten = false;
            GsInventaris.leeg(p);
            p.discard();
        }
        helper.succeed();
    }
}
