package nl.juiced.guhs.feature.guhscape.gevecht;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import nl.juiced.guhs.feature.guhscape.inv.GsInventaris;
import nl.juiced.guhs.feature.guhscape.kern.GsSpelerData;
import nl.juiced.guhs.feature.guhscape.kern.GsTick;
import nl.juiced.guhs.feature.guhscape.mob.GsGevecht;
import nl.juiced.guhs.feature.guhscape.mob.GsMonsterEntity;
import nl.juiced.guhs.feature.guhscape.mob.GsMonsterSoort;
import nl.juiced.guhs.feature.guhscape.mob.GsMonsters;
import nl.juiced.guhs.feature.guhscape.skill.GsSkill;
import nl.juiced.guhs.feature.guhscape.skill.GsSkills;
import nl.juiced.guhs.feature.guhscape.skill.GsXp;
import nl.juiced.guhs.gametest.GuhMockPlayer;
import nl.juiced.guhs.gametest.GuhTest;

/**
 * Game tests of the combat slice (batch gs_gevecht; run with {@code -Pgt=GsGevechtGameTests}): the formulas of MECHANIEK 5 (max hit,
 * hit chance, combat level, hit delays), prayer drain and OSRS flicking tick by tick, eating / combo eating and the attack delay,
 * protection prayers against monster hits, the special attack energy, and a monster's death with its drop after 3 ticks.
 */
public class GsGevechtGameTests {
    private static final String BATCH = "gs_gevecht";

    @GuhTest(template = "empty", batch = BATCH)
    public static void formules(GameTestHelper helper) {
        // max hit (5.4): lv 1 Kracht, Agressief, no gear = 1; lv 99 Agressief, +100 kracht = 28
        helper.assertTrue(GsFormules.maxHit(GsFormules.effectief(1, 1.0, 3), 0) == 1, "lv 1 max hit 1");
        helper.assertTrue(GsFormules.maxHit(GsFormules.effectief(99, 1.0, 3), 100) == 28, "lv 99 +100 max hit 28: "
                + GsFormules.maxHit(GsFormules.effectief(99, 1.0, 3), 100));
        // prayers floor the level first: 70 * 1.23 = 86.1 -> 86, +3 +8 = 97
        helper.assertTrue(GsFormules.effectief(70, 1.23, 3) == 97, "effective level with a prayer: " + GsFormules.effectief(70, 1.23, 3));
        // hit chance (5.3)
        helper.assertTrue(Math.abs(GsFormules.raakKans(1000, 1000) - 1000.0 / 2002) < 1e-9, "AR = DR: AR / (2 (DR + 1))");
        helper.assertTrue(Math.abs(GsFormules.raakKans(3000, 1000) - (1 - 1002.0 / 6002)) < 1e-9, "AR > DR: 1 - (DR + 2) / (2 (AR + 1))");
        // combat level (5.8): start 3, all 99 = 126
        helper.assertTrue(GsFormules.gevechtsLevel(1, 1, 1, 10, 1, 1, 1) == 3, "start combat level 3");
        helper.assertTrue(GsFormules.gevechtsLevel(99, 99, 99, 99, 99, 99, 99) == 126, "max combat level 126");
        // hit delays (5.6)
        helper.assertTrue(GsFormules.vertragingBoog(1) == 1 && GsFormules.vertragingBoog(3) == 2 && GsFormules.vertragingBoog(9) == 3, "bow delays");
        helper.assertTrue(GsFormules.vertragingMagie(1) == 1 && GsFormules.vertragingMagie(2) == 2 && GsFormules.vertragingMagie(5) == 3, "spell delays");
        helper.assertTrue(GsFormules.weerstand(0) == 60 && GsFormules.weerstand(5) == 70, "drain resistance 60 + 2 x bonus");
        // the combat triangle: a staal plate body is strong against stab but weak to magic
        GsItemStats plaat = GsUitrusting.stats(GsGevechtItems.get("gs_staal_borstplaat"));
        helper.assertTrue(plaat != null && plaat.bonus()[GsItemStats.V_STEEK] > 20 && plaat.bonus()[GsItemStats.V_MAGIE] < 0
                && plaat.bonus()[GsItemStats.A_MAGIE] < 0, "metal: high melee defence, negative magic");
        helper.succeed();
    }

    @GuhTest(template = "empty", batch = BATCH)
    public static void gebedDrainEnFlicken(GameTestHelper helper) {
        ServerPlayer p = GuhMockPlayer.of(helper);
        try {
            GsSkills.zetXp(p, GsSkill.GEBED, GsXp.xpVoor(43));
            GsGevechtData d = GsGevechtData.van(p);
            d.gebedPunten = -1;
            d.gebedTeller = 0;
            GsGebeden.Gebed klap = GsGebeden.Gebed.SCHERM_KLAPPEN;
            // 1. on and left on: the tick it goes on costs nothing, then 12 per tick against 60
            GsGebeden.wissel(p, klap, 100);
            for (long t = 100; t < 130; t++) {
                GsGebeden.drain(p, d, t);
            }
            helper.assertTrue(GsGebeden.punten(p) == 43 - 5 && d.gebedTeller == 48, "29 draining ticks x 12 = 348: 5 points, 48 left over: "
                    + GsGebeden.punten(p) + " / " + d.gebedTeller);
            // 2. OSRS 1-tick flick: off + on in the same tick, every tick: always on at the hit, never a point
            d.gebedPunten = -1;
            d.gebedTeller = 0;
            for (long t = 200; t < 260; t++) {
                GsGebeden.wissel(p, klap, t);   // off
                GsGebeden.wissel(p, klap, t);   // on again (switched on THIS tick)
                GsGebeden.drain(p, d, t);
                helper.assertTrue(GsGebeden.beschermt(p, GsAanvalType.HAK), "flicked: the prayer is on at tick " + t);
            }
            helper.assertTrue(GsGebeden.punten(p) == 43 && d.gebedTeller == 0, "60 flicked ticks cost nothing: " + GsGebeden.punten(p));
            // 3. lazy flick (on just before the hit tick, off after): off ticks don't drain either
            GsGebeden.wissel(p, klap, 300);   // off
            for (long t = 300; t < 320; t++) {
                if (t % 4 == 3) {
                    GsGebeden.wissel(p, klap, t);   // on for the hit tick
                }
                GsGebeden.drain(p, d, t);
                if (t % 4 == 3) {
                    GsGebeden.wissel(p, klap, t + 1);   // off again next tick (processed before that tick's drain)
                }
            }
            helper.assertTrue(GsGebeden.punten(p) == 43, "lazy flicking costs nothing: " + GsGebeden.punten(p));
            // 4. protection: 100 % against a monster of that kind, not against ONWEERBAAR, not the wrong kind
            GsGebeden.zetVoorTest(p, klap, true);
            GsSpelerData.van(p).hp = 10;
            Mob rat = GsMonsters.maak(helper.getLevel(), new GsMonsters.Spawn("test", GsMonsterSoort.RAT, p.blockPosition(), 1, 1), p.blockPosition());
            int a = GsSchade.opSpeler(p, rat, 5, GsAanvalType.STEEK);
            helper.assertTrue(a == 0 && GsGevecht.hp(p) == 10, "melee blocked: " + a);
            int b = GsSchade.opSpeler(p, rat, 2, GsAanvalType.ONWEERBAAR);
            helper.assertTrue(b == 2 && GsGevecht.hp(p) == 8, "typeless goes through: " + b);
            int c = GsSchade.opSpeler(p, rat, 1, GsAanvalType.MAGIE);
            helper.assertTrue(c == 1, "the wrong prayer does not help: " + c);
            rat.discard();
            // 5. a conflicting prayer switches the other off; points 0: everything off
            GsSkills.zetXp(p, GsSkill.GEBED, GsXp.xpVoor(60));
            GsGebeden.wissel(p, GsGebeden.Gebed.DIKKE_VACHT, 400);
            GsGebeden.wissel(p, GsGebeden.Gebed.IJZEREN_VACHT, 400);
            helper.assertTrue(!GsGebeden.actief(p, GsGebeden.Gebed.DIKKE_VACHT) && GsGebeden.actief(p, GsGebeden.Gebed.IJZEREN_VACHT)
                    && GsGebeden.actief(p, klap), "one defence prayer at a time, the overhead stays");
            d.gebedPunten = 1;
            d.gebedTeller = 0;
            for (long t = 401; t < 410; t++) {
                GsGebeden.drain(p, d, t);
            }
            helper.assertTrue(d.actief == 0 && GsGebeden.punten(p) == 0, "out of points: all off");
        } finally {
            GsTick.vergeet(p.getUUID());
            p.discard();
        }
        helper.succeed();
    }

    @GuhTest(template = "empty", batch = BATCH)
    public static void etenOpTicks(GameTestHelper helper) {
        ServerPlayer p = GuhMockPlayer.of(helper);
        try {
            GsInventaris.leeg(p);
            GsSkills.zetXp(p, GsSkill.LEVENSPUNTEN, GsXp.xpVoor(40));
            GsSpelerData.van(p).hp = 10;
            GsGevechtData d = GsGevechtData.van(p);
            d.eetKlaar = 0;
            d.comboKlaar = 0;
            GsInventaris.voegToe(p, new ItemStack(GsGevechtItems.PROEFBROOD.get(), 2));
            GsInventaris.voegToe(p, new ItemStack(GsGevechtItems.PROEFKOEKJE.get(), 1));
            long nu = 1000;
            d.gevechtTot = nu + 5;   // (in combat)
            var l = GsTick.loper(p);
            l.aanvalKlaar = nu + 2;   // (would attack in 2 ticks)
            GsEten.eet(p, 0, nu);
            helper.assertTrue(GsGevecht.hp(p) == 17 && l.aanvalKlaar == nu + 5, "bread heals 7 and pushes the attack 3 ticks: " + GsGevecht.hp(p)
                    + " / " + (l.aanvalKlaar - nu));
            GsEten.eet(p, 1, nu);
            helper.assertTrue(GsGevecht.hp(p) == 17, "a second bread in the same tick: no (cooldown 3)");
            GsEten.eet(p, 2, nu);
            helper.assertTrue(GsGevecht.hp(p) == 21 && l.aanvalKlaar == nu + 7, "but the combo cookie can (karambwan style), +2 attack delay");
            GsEten.eet(p, 1, nu + 2);
            helper.assertTrue(GsGevecht.hp(p) == 21, "two ticks later: still not");
            GsEten.eet(p, 1, nu + 3);
            helper.assertTrue(GsGevecht.hp(p) == 28, "three ticks later: yes");
            // the input buffer: worked off in phase 1 of the next tick, in order
            GsInventaris.leeg(p);
        } finally {
            GsTick.vergeet(p.getUUID());
            p.discard();
        }
        helper.succeed();
    }

    @GuhTest(template = "empty", batch = BATCH)
    public static void specEnMonsterDood(GameTestHelper helper) {
        ServerPlayer p = GuhMockPlayer.of(helper);
        ServerLevel level = helper.getLevel();
        RandomSource oud = GsSchade.rnd;
        try {
            GsSchade.rnd = RandomSource.create(7);
            GsGevechtData d = GsGevechtData.van(p);
            d.zet(GsVak.WAPEN, new ItemStack(GsGevechtItems.get("gs_staal_dolk")));
            d.spec = 1000;
            d.specAan = true;
            GsSkills.zetXp(p, GsSkill.AANVALLEN, GsXp.xpVoor(60));
            GsSkills.zetXp(p, GsSkill.KRACHT, GsXp.xpVoor(60));
            BlockPos t = helper.absolutePos(new BlockPos(2, 1, 2));
            Mob rat = GsMonsters.maak(level, new GsMonsters.Spawn("test_gt", GsMonsterSoort.RAT, t, 1, 1), t);
            helper.assertTrue(rat instanceof GsMonsterEntity, "a rat");
            GsVechter v = (GsVechter) rat;
            long nu = GsTick.nu();
            int s = GsSpec.probeer(p, rat, nu);
            helper.assertTrue(s == 4 && d.spec == 750 && !d.specAan, "Dubbele Prik: 25 % energy, the dagger's speed: " + s + " / " + d.spec);
            helper.assertTrue(GsTreffers.open() >= 2, "two hits on their way");
            GsTreffers.landen(level, nu);
            helper.assertTrue(GsTreffers.open() == 0, "melee lands the same tick");
            v.gsZetHp(1);
            GsTreffers.plan(new GsTreffers.SpelerTreffer(nu, p.getUUID(), rat, 1, true, GsWapenSoort.StijlSoort.AGRESSIEF, null));
            GsTreffers.landen(level, nu);
            helper.assertTrue(v.gsHp() == 0 && ((GsMonsterEntity) rat).gsBrein().levend() == false, "dead at 0");
            helper.runAfterDelay(3 * GsTick.SERVER_TICKS + 4, () -> {
                helper.assertTrue(rat.isRemoved(), "the body is gone after 3 game ticks");
                boolean botten = !level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(t).inflate(1),
                        e -> e.getItem().is(GsGevechtItems.BOTTEN_ITEM.get())).isEmpty();
                helper.assertTrue(botten, "and its bones lie on its tile");
                GsSchade.rnd = oud;
                p.discard();
                helper.succeed();
            });
        } catch (RuntimeException e) {
            GsSchade.rnd = oud;
            p.discard();
            throw e;
        }
    }
}
