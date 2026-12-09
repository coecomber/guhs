package nl.juiced.guhs.feature.guhscape.ui;

import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import nl.juiced.guhs.feature.guhscape.inv.GsInventaris;
import nl.juiced.guhs.feature.guhscape.skill.GsSkill;
import nl.juiced.guhs.feature.guhscape.skill.GsSkills;
import nl.juiced.guhs.feature.guhscape.skill.GsXp;
import nl.juiced.guhs.gametest.GuhMockPlayer;
import nl.juiced.guhs.gametest.GuhTest;

/**
 * Guhscape ui: the XP curve (MECHANIEK 12) and the 28-slot inventory. Run: {@code runGameTestServer -Pgt=GsUiGameTests}.
 */
public class GsUiGameTests {
    private static final String BATCH = "guhscape_ui";

    @GuhTest(template = "empty", batch = BATCH)
    public static void xpCurve(GameTestHelper helper) {
        helper.assertTrue(GsXp.xpVoor(1) == 0, "lv 1 = 0 XP");
        long[][] vast = {{2, 83}, {10, 1_057}, {20, 3_773}, {50, 78_450}, {85, 2_499_630}, {92, 4_998_330}, {99, 9_995_590}};
        for (long[] v : vast) {
            helper.assertTrue(GsXp.xpVoor((int) v[0]) == v[1], "lv " + v[0] + " needs " + v[1] + ", got " + GsXp.xpVoor((int) v[0]));
        }
        double half = GsXp.xpVoor(92) / (double) GsXp.xpVoor(99);
        helper.assertTrue(Math.abs(half - 0.5) < 0.001, "92 is half of 99: " + half);
        for (int l = 2; l <= GsXp.MAX_LEVEL; l++) {
            helper.assertTrue(GsXp.xpVoor(l) > GsXp.xpVoor(l - 1), "strictly increasing at " + l);
            helper.assertTrue(GsXp.level(GsXp.xpVoor(l)) == l && GsXp.level(GsXp.xpVoor(l) - 1) == l - 1, "level() edges at " + l);
        }
        helper.assertTrue(GsXp.level(GsXp.MAX_XP) == 99 && GsXp.nogNodig(GsXp.MAX_TIENDEN) == 0, "max 99");
        // on a player: RATE, tenths, start levels, Bouwen, the cap
        ServerPlayer p = GuhMockPlayer.of(helper);
        helper.assertTrue(GsSkills.level(p, GsSkill.LEVENSPUNTEN) == 10 && GsSkills.level(p, GsSkill.HOUTHAKKEN) == 1, "start: HP 10, rest 1");
        GsSkills.geefXp(p, GsSkill.HOUTHAKKEN, 62.5 / GsXp.RATE);   // = 62.5 XP at any RATE
        helper.assertTrue(GsSkills.tienden(p, GsSkill.HOUTHAKKEN) == 625 && GsSkills.level(p, GsSkill.HOUTHAKKEN) == 1, "62.5 XP, still lv 1");
        GsSkills.geefXp(p, GsSkill.HOUTHAKKEN, 22.5 / GsXp.RATE);   // +22.5 = 85 -> lv 2
        helper.assertTrue(GsSkills.xp(p, GsSkill.HOUTHAKKEN) == 85 && GsSkills.level(p, GsSkill.HOUTHAKKEN) == 2, "85 XP = lv 2");
        GsSkills.geefXp(p, GsSkill.BOUWEN, 1000);
        helper.assertTrue(GsSkills.xp(p, GsSkill.BOUWEN) == 0 && GsSkills.level(p, GsSkill.BOUWEN) == 1, "Bouwen gains nothing yet");
        GsSkills.zetXp(p, GsSkill.VISSEN, GsXp.MAX_XP - 1);
        GsSkills.geefXp(p, GsSkill.VISSEN, 1000);
        helper.assertTrue(GsSkills.xp(p, GsSkill.VISSEN) == GsXp.MAX_XP && GsSkills.level(p, GsSkill.VISSEN) == 99, "capped at max XP, lv 99");
        helper.assertTrue(GsSkills.totaalLevel(GsSkills.alle(p)) == 20 + 2 + 99 + 10, "total level: 20 skills at 1, 2 + 99 + 10");
        helper.assertTrue(GsSkills.gevechtsLevel(GsSkills.alle(GuhMockPlayer.of(helper))) == 3, "a fresh player is combat level 3");
        helper.succeed();
    }

    @GuhTest(template = "empty", batch = BATCH)
    public static void inventarisVol(GameTestHelper helper) {
        ServerPlayer p = GuhMockPlayer.of(helper);
        GsInventaris.leeg(p);
        helper.assertTrue(GsInventaris.vrijeVakken(p) == 28 && GsInventaris.heeftRuimte(p), "starts empty");
        helper.assertTrue(GsInventaris.voegToe(p, new ItemStack(Items.FEATHER, 150)), "150 feathers: one slot");
        helper.assertTrue(GsInventaris.vrijeVakken(p) == 27 && GsInventaris.aantal(p, Items.FEATHER) == 150, "feathers stack above 99");
        helper.assertTrue(GsInventaris.voegToe(p, new ItemStack(Items.OAK_LOG, 3)), "3 logs");
        helper.assertTrue(GsInventaris.vrijeVakken(p) == 24, "logs do not stack: 3 slots");
        helper.assertTrue(!GsInventaris.voegToe(p, new ItemStack(Items.OAK_LOG, 25)), "25 more logs do not fit: all or nothing");
        helper.assertTrue(GsInventaris.vrijeVakken(p) == 24, "nothing was added");
        for (int i = 0; i < 24; i++) {
            helper.assertTrue(GsInventaris.voegToe(p, new ItemStack(Items.OAK_LOG)), "log " + i + " fits");
        }
        helper.assertTrue(!GsInventaris.heeftRuimte(p) && GsInventaris.vrijeVakken(p) == 0, "28 slots full");
        helper.assertTrue(!GsInventaris.voegToe(p, new ItemStack(Items.OAK_LOG)), "full: the 29th does not fit (Je inventaris is vol.)");
        helper.assertTrue(GsInventaris.voegToe(p, new ItemStack(Items.FEATHER, 5)), "full, but feathers join their stack");
        helper.assertTrue(!GsInventaris.voegToe(p, new ItemStack(Items.ARROW, 5)), "full: a new stackable needs a free slot");
        helper.assertTrue(GsInventaris.aantal(p, Items.FEATHER) == 155 && GsInventaris.aantal(p, Items.OAK_LOG) == 27, "counts kept after re-reading");
        GsInventaris.wissel(p, 0, 27);
        helper.assertTrue(GsInventaris.vak(p, 27).is(Items.FEATHER) && GsInventaris.vak(p, 0).is(Items.OAK_LOG), "swap");
        ItemStack uit = GsInventaris.neemUit(p, 5, 1);
        helper.assertTrue(uit.is(Items.OAK_LOG) && GsInventaris.heeftRuimte(p), "taking one out frees a slot");
        helper.assertTrue(GsInventaris.verwijder(p, Items.OAK_LOG, 26) && GsInventaris.aantal(p, Items.OAK_LOG) == 0, "remove all logs");
        helper.assertTrue(!GsInventaris.verwijder(p, Items.FEATHER, 1000), "cannot remove more than there is");
        helper.assertTrue(p.getInventory().isEmpty(), "the vanilla inventory was never touched");
        helper.succeed();
    }
}
