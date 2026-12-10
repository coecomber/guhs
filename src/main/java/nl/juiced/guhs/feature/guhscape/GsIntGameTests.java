package nl.juiced.guhs.feature.guhscape;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import nl.juiced.guhs.feature.guhscape.actie.GsActie;
import nl.juiced.guhs.feature.guhscape.actie.GsActies;
import nl.juiced.guhs.feature.guhscape.inv.GsInventaris;
import nl.juiced.guhs.feature.guhscape.kern.GsKern;
import nl.juiced.guhs.feature.guhscape.kern.GsSpelerData;
import nl.juiced.guhs.feature.guhscape.mob.GsGevecht;
import nl.juiced.guhs.feature.guhscape.skill.GsSkill;
import nl.juiced.guhs.feature.guhscape.skill.GsSkills;
import nl.juiced.guhs.feature.guhscape.skill.GsXp;
import nl.juiced.guhs.feature.guhscape.ui.GsOrbs;
import nl.juiced.guhs.feature.guhscape.wereld.GsBomen;
import nl.juiced.guhs.feature.guhscape.wereld.GsBoom;
import nl.juiced.guhs.feature.guhscape.wereld.GsWereldData;
import nl.juiced.guhs.gametest.GuhMockPlayer;
import nl.juiced.guhs.gametest.GuhTest;

/**
 * Game tests of the kern + ui integration (batch gs_int; run with {@code -Pgt=GsIntGameTests}): the hooks of {@link GsKoppeling}
 * (run orb = R key, eating heals, dropping puts ground items down, base XP x RATE) and a felled tree being a stump for a second
 * player too (their chopping stops at once, no logs).
 */
public class GsIntGameTests {
    private static final String BATCH = "gs_int";

    @GuhTest(template = "empty", batch = BATCH)
    public static void koppelingen(GameTestHelper helper) {
        ServerPlayer p = GuhMockPlayer.of(helper);
        ServerLevel level = helper.getLevel();
        // the run orb and the R key / command are one switch
        GsOrbs.zetRennen(p, true);
        helper.assertTrue(GsSpelerData.van(p).rennen, "the run orb switches kern's running on");
        GsKern.zetRennen(p, false);
        helper.assertTrue(!GsOrbs.rennen(p), "kern's switch (R key) shows on the orb");
        // eating heals, not above the max
        GsInventaris.leeg(p);
        GsSpelerData.van(p).hp = 5;
        GsInventaris.voegToe(p, new ItemStack(Items.COOKED_CHICKEN, 2));
        GsInventaris.klik(p, 0, "eet");
        helper.assertTrue(GsGevecht.hp(p) == 8, "a cooked chicken heals 3: " + GsGevecht.hp(p));
        helper.assertTrue(GsInventaris.vak(p, 0).isEmpty() && GsInventaris.aantal(p, Items.COOKED_CHICKEN) == 1, "one chicken eaten");
        GsInventaris.klik(p, 1, "eet");
        GsInventaris.voegToe(p, new ItemStack(Items.COOKED_CHICKEN));
        GsInventaris.klik(p, 0, "eet");
        helper.assertTrue(GsGevecht.hp(p) == GsGevecht.maxHp(p), "never above the max: " + GsGevecht.hp(p));
        // dropping in Guhscape: ground items on the player's tile (one per log, a stackable in one)
        AABB doos = new AABB(p.blockPosition()).inflate(2);
        GsKoppeling.laatVallen(level, p, new ItemStack(Items.OAK_LOG, 3));
        GsKoppeling.laatVallen(level, p, new ItemStack(Items.FEATHER, 40));
        List<ItemEntity> grond = level.getEntitiesOfClass(ItemEntity.class, doos);
        long logs = grond.stream().filter(e -> e.getItem().is(Items.OAK_LOG) && e.getItem().getCount() == 1).count();
        long veren = grond.stream().filter(e -> e.getItem().is(Items.FEATHER) && e.getItem().getCount() == 40).count();
        helper.assertTrue(logs == 3 && veren == 1, "3 single logs and one pile of 40 feathers on the ground: " + grond);
        grond.forEach(ItemEntity::discard);
        // kern gives BASE XP, the ui multiplies by RATE
        GsSkills.geefXp(p, GsSkill.HOUTHAKKEN, 25.0);
        helper.assertTrue(GsSkills.tienden(p, GsSkill.HOUTHAKKEN) == Math.round(25.0 * GsXp.RATE * 10), "25 base XP = " + 25.0 * GsXp.RATE);
        GsInventaris.leeg(p);
        p.discard();
        helper.succeed();
    }

    @GuhTest(template = "empty", batch = BATCH)
    public static void gedeeldeStronk(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer a = GuhMockPlayer.of(helper), b = GuhMockPlayer.of(helper);
        BlockPos stam = helper.absolutePos(new BlockPos(1, 1, 1));
        GsBoom boom = new GsBoom(stam, GsBoom.Soort.BOOM);
        GsWereldData d = new GsWereldData();
        d.bomen.add(boom);
        try {
            boom.bouw(level);
            GsInventaris.leeg(b);
            GsBomen.kap(level, d, boom);   // (player a fells it)
            helper.assertTrue(level.getBlockState(stam).is(Blocks.OAK_LOG) && level.getBlockState(stam.above(2)).isAir(),
                    "a stump in the world itself, so every player sees it");
            GsActie.Stand s = new GsActies.Hak(boom).tick(b, level.getGameTime());
            helper.assertTrue(s == GsActie.Stand.KLAAR, "player b's chopping stops at once on the stump: " + s);
            helper.assertTrue(GsInventaris.vrijeVakken(b) == GsInventaris.VAKKEN && GsSkills.xp(b, GsSkill.HOUTHAKKEN) == 0,
                    "and b gets no logs or XP from it");
        } finally {
            boom.kap(level);
            level.setBlock(stam, Blocks.AIR.defaultBlockState(), 2);
            a.discard();
            b.discard();
        }
        helper.succeed();
    }
}
