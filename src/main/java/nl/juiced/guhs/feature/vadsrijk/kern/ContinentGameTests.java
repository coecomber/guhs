package nl.juiced.guhs.feature.vadsrijk.kern;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import nl.juiced.guhs.feature.vadsrijk.economie.EcoSpul;
import nl.juiced.guhs.feature.vadsrijk.economie.RijdierEntity;
import nl.juiced.guhs.feature.vadsrijk.economie.RijdierSoort;
import nl.juiced.guhs.feature.vadsrijk.indeling.Continent;
import nl.juiced.guhs.gametest.GuhMockPlayer;
import nl.juiced.guhs.gametest.GuhTest;

/**
 * Round 3 (Ronde 19): the continent rules. Run: {@code runGameTestServer -Pgt=ContinentGameTests}.
 * <ul>
 *   <li>where the continent is (3D zone lookup: zone 6, zone 7, the no-man's-land yes; camp, zones 1-5 incl. the sky island no);</li>
 *   <li>mounts x2 there, x1 on the islands; the Vadsfiets: fastest on a road, slowest but Slakkie off it;</li>
 *   <li>the C-leap's charges: 2 on the continent, refilling one by one; back on the islands never more than one cooldown;</li>
 *   <li>the 2-charges lesson: two leaps close together finish it, once per character.</li>
 * </ul>
 */
public class ContinentGameTests {
    private static final String BATCH = "vadsrijk_continent";

    @GuhTest(template = "empty", batch = BATCH + "_waar")
    public static void waarEnRijdieren(GameTestHelper helper) {
        helper.assertTrue(Continent.op(3800, 70, -800) && Continent.op(3840, 70, -1920) && Continent.op(3700, 66, -1235),
                "zone 6, zone 7 and the no-man's-land are the continent");
        helper.assertTrue(!Continent.op(0, 64, 0) && !Continent.op(2000, 64, -500) && !Continent.op(2800, 200, -500) && !Continent.op(-370, 64, 990),
                "zone 1, zone 4, the zone-5 sky island and the camp are not");
        double wolf = RijdierSoort.GUHWOLF.snelheid(1);
        helper.assertTrue(RijdierSoort.VADSFIETS.snelheidOp(1, true) > wolf * 1.4, "the Vadsfiets on a road: very fast (540 %)");
        double gras = RijdierSoort.VADSFIETS.snelheidOp(1, false);
        for (RijdierSoort s : RijdierSoort.values()) {
            if (s != RijdierSoort.VADSFIETS && s != RijdierSoort.SLAKKIE && !s.water() && !s.traag()) {   // z8-rijden VERZOEK (+ traag)
                helper.assertTrue(gras < s.snelheidOp(1, false), "off the road slower than " + s.id());
            }
        }
        helper.assertTrue(gras > RijdierSoort.SLAKKIE.snelheid(1) && RijdierSoort.GUHWOLF.snelheidOp(1, false) == wolf, "Slakkie still the slowest; others the same everywhere");
        helper.assertTrue(RijdierSoort.SLAKKIE.snelheidOp(1, false, true) == RijdierSoort.SLAKKIE.snelheidOp(1, false, false), "Slakkie gets no continent bonus (slow on purpose)");
        BlockPos c = helper.absolutePos(new BlockPos(1, 2, 1));
        RijdierEntity e = EcoSpul.type(RijdierSoort.GUHWOLF).create(helper.getLevel(), EntitySpawnReason.COMMAND);
        e.snapTo(c.getX() + 0.5, c.getY(), c.getZ() + 0.5, 0, 0);
        helper.assertTrue(e.continentBonus() == 0.0 && Math.abs(Continent.RIJDIER_BONUS - 0.10) < 1e-9, "the test world is no continent: +0 (+100 points there)");
        // the continent: a FLAT +100 points of the speed %, never x2 (the user: 300 % becomes 400 %, Guhwolf 370 % becomes 470 %)
        helper.assertTrue(Math.round(RijdierSoort.GUHWOLF.snelheidOp(1, false, true) * 1000) == 470 && Math.round(RijdierSoort.PLUIMGUH.snelheidOp(1, false, true) * 1000) == 450,
                "Guhwolf 470 %, Pluimguh 450 % on the continent");
        double fietsWegC = RijdierSoort.VADSFIETS.snelheidOp(1, true, true), fietsGrasC = RijdierSoort.VADSFIETS.snelheidOp(1, false, true);
        for (RijdierSoort s : RijdierSoort.values()) {
            if (s != RijdierSoort.VADSFIETS && !s.water()) {
                helper.assertTrue(fietsWegC > s.snelheidOp(1, false, true), "continent, on a road: the Vadsfiets beats " + s.id());
                if (s != RijdierSoort.SLAKKIE && !s.traag()) {   // z8-rijden VERZOEK (+ traag)
                    helper.assertTrue(fietsGrasC < s.snelheidOp(1, false, true), "continent, off the road: slower than " + s.id());
                }
            }
        }
        helper.succeed();
    }

    @GuhTest(template = "empty", batch = BATCH + "_pluim")
    public static void pluimTraining(GameTestHelper helper) {
        ServerPlayer p = GuhMockPlayer.of(helper);
        var pt = nl.juiced.guhs.feature.vadsrijk.rijdier.PluimTraining.class;
        helper.assertTrue(nl.juiced.guhs.feature.vadsrijk.rijdier.PluimTraining.bonus(p, RijdierSoort.PLUIMGUH) == 0, "untrained: no bonus");
        var actie = nl.juiced.guhs.feature.vadsrijk.npc.QuestMotor.ACTIES.get("nl_pluimguh");
        helper.assertTrue(actie != null && pt != null, "quest action nl_pluimguh registered");
        actie.accept(p, "training");
        double b = nl.juiced.guhs.feature.vadsrijk.rijdier.PluimTraining.bonus(p, RijdierSoort.PLUIMGUH);
        helper.assertTrue(b == nl.juiced.guhs.feature.vadsrijk.rijdier.PluimTraining.BONUS
                && nl.juiced.guhs.feature.vadsrijk.rijdier.PluimTraining.bonus(p, RijdierSoort.GUHWOLF) == 0, "trained: only the Pluimguh");
        helper.assertTrue(Math.round((RijdierSoort.PLUIMGUH.snelheid(1) + b) * 1000) == 400
                && Math.round((RijdierSoort.PLUIMGUH.snelheidOp(1, false, true) + b) * 1000) == 500, "350 % becomes 400 % everywhere, 500 % on the continent");
        BlockPos c = helper.absolutePos(new BlockPos(1, 2, 1));
        RijdierEntity e = EcoSpul.type(RijdierSoort.PLUIMGUH).create(helper.getLevel(), EntitySpawnReason.COMMAND);
        e.snapTo(c.getX() + 0.5, c.getY(), c.getZ() + 0.5, 0, 0);
        e.zetExtraSnelheid(b);
        helper.assertTrue(Math.round(e.rijSnelheid() * 1000) == 400, "the summoned trained Pluimguh rides at 400 % on the islands, got " + e.rijSnelheid());
        nl.juiced.guhs.feature.vadsrijk.rijdier.PluimTraining.zet(p, false);
        helper.assertTrue(nl.juiced.guhs.feature.vadsrijk.rijdier.PluimTraining.bonus(p, RijdierSoort.PLUIMGUH) == 0, "dev: off again");
        helper.succeed();
    }

    @GuhTest(template = "empty", batch = BATCH + "_ladingen")
    public static void ladingen(GameTestHelper helper) {
        int c = Knuffelsprong.COOLDOWN;
        helper.assertTrue(Knuffelsprong.ladingen(0, 2) == 2 && Knuffelsprong.ladingen(-50, 2) == 2, "full: 2");
        helper.assertTrue(Knuffelsprong.ladingen(c, 2) == 1 && Knuffelsprong.volgende(c, 2) == c, "one leap: 1 left, the next back in one cooldown");
        helper.assertTrue(Knuffelsprong.ladingen(2L * c, 2) == 0, "two leaps: empty");
        helper.assertTrue(Knuffelsprong.ladingen(c + c / 2, 2) == 0 && Knuffelsprong.volgende(c + c / 2, 2) == c / 2, "refilling one by one");
        helper.assertTrue(Knuffelsprong.ladingen(0, 1) == 1 && Knuffelsprong.ladingen(c, 1) == 0, "islands: one charge as before");
        helper.assertTrue(Knuffelsprong.rest(2L * c, 1) == c && Knuffelsprong.volgende(2L * c, 1) == c, "back on the islands: never more than one cooldown");
        ServerPlayer p = GuhMockPlayer.of(helper);
        helper.assertTrue(Knuffelsprong.maxLadingen(p) == 1, "the test world: 1 charge");
        helper.succeed();
    }

    @GuhTest(template = "empty", batch = BATCH + "_les")
    public static void les(GameTestHelper helper) {
        ServerPlayer p = GuhMockPlayer.of(helper);
        long nu = helper.getLevel().getGameTime();
        SprongLes.tick(p, nu);
        helper.assertTrue(!SprongLes.bezig(p) && !Spelers.data(p).gezien.contains(SprongLes.UITLEG), "not on the continent: no lesson");
        SprongLes.start(p, nu);
        helper.assertTrue(SprongLes.bezig(p) && Spelers.data(p).gezien.contains(SprongLes.UITLEG), "the lesson runs");
        SprongLes.gesprongen(p, nu + 5);
        helper.assertTrue(SprongLes.bezig(p), "one leap: not yet");
        SprongLes.gesprongen(p, nu + 5 + SprongLes.SAMEN);
        helper.assertTrue(!SprongLes.bezig(p) && Spelers.data(p).gezien.contains(SprongLes.GEDAAN), "two leaps close together: done");
        SprongLes.vergeet(p.getUUID());
        helper.succeed();
    }

    /** 2026-11-29: one press of the Knuffelsprong key spends one charge, however the key repeats; a long hold or a second tap gives the second. */
    @GuhTest(template = "empty", batch = BATCH + "_waar")
    public static void sprongToetsEenDruk(GameTestHelper helper) {
        SprongToets t = new SprongToets();
        int n = 0;
        for (int i = 0; i < 12; i++) {   // held 12 ticks, the keyboard repeats every tick from tick 5 on
            n += t.tik(true, i == 0 || i >= 5 ? 1 : 0, i) ? 1 : 0;
        }
        helper.assertTrue(n == 1, "a held press with key repeats: one jump, got " + n);
        n += t.tik(false, 0, 12) ? 1 : 0;
        n += t.tik(true, 1, 16) ? 1 : 0;
        helper.assertTrue(n == 2, "a second tap: the second jump");
        t.tik(false, 0, 17);
        helper.assertTrue(!t.tik(true, 1, 18), "chatter 2 ticks later does not jump");
        SprongToets u = new SprongToets();
        n = 0;
        for (int i = 0; i < 60; i++) {
            n += u.tik(true, 1, i) ? 1 : 0;
        }
        helper.assertTrue(n == 2, "a really long hold: the second jump, and only that: " + n);
        SprongToets w = new SprongToets();
        helper.assertTrue(w.tik(false, 1, 5) && w.tik(false, 0, 6) == false, "a tap within one tick counts");
        w.los(true);
        helper.assertTrue(!w.tik(true, 1, 20), "a key held over a screen is not a press");
        helper.succeed();
    }

    /** 1.11.5: up to 3 levels under a creature is free, every level below that is x 0.9 of the level above it (never zero). */
    @GuhTest(template = "empty", batch = BATCH + "_waar")
    public static void levelKloofSchade(GameTestHelper helper) {
        helper.assertTrue(LevelKloof.factor(70, 60) == 1 && LevelKloof.factor(70, 70) == 1 && LevelKloof.factor(67, 70) == 1, "3 levels under it: normal damage");
        helper.assertTrue(Math.abs(LevelKloof.factor(66, 70) - 0.9) < 1e-9 && Math.abs(LevelKloof.factor(65, 70) - 0.81) < 1e-9, "4 and 5 levels under it");
        helper.assertTrue(Math.abs(LevelKloof.factor(60, 70) - Math.pow(0.9, 7)) < 1e-9 && LevelKloof.factor(1, 100) > 0, "10 under it 48 %, never zero");
        helper.assertTrue(LevelKloof.kleur(70, 73) == net.minecraft.ChatFormatting.YELLOW && LevelKloof.kleur(70, 74) == net.minecraft.ChatFormatting.GOLD
                && LevelKloof.kleur(70, 78) == net.minecraft.ChatFormatting.RED, "yellow, orange from 4, red from 8");
        helper.succeed();
    }

    /** 1.11.5: no quest of the continent asks for a level, and none of its zones waits for another one. */
    @GuhTest(template = "empty", batch = BATCH + "_waar")
    public static void continentVrijVoorIedereen(GameTestHelper helper) {
        java.util.List<String> fout = new java.util.ArrayList<>();
        int n = 0;
        for (nl.juiced.guhs.feature.vadsrijk.npc.Quest q : nl.juiced.guhs.feature.vadsrijk.npc.Quests.alle().values()) {
            int zone = nl.juiced.guhs.feature.vadsrijk.voltooiing.ZoneBoeken.zoneVan(q.id());
            if (zone < 6) {
                helper.assertTrue(!nl.juiced.guhs.feature.vadsrijk.npc.Questlog.levelVrij(q), q.id() + ": the islands keep their levels");
                continue;
            }
            n++;
            if (!nl.juiced.guhs.feature.vadsrijk.npc.Questlog.levelVrij(q)) {
                fout.add(q.id() + " asks for a level");
            }
            for (String na : q.na()) {
                int z = nl.juiced.guhs.feature.vadsrijk.npc.Quests.van(na) == null ? zone : nl.juiced.guhs.feature.vadsrijk.voltooiing.ZoneBoeken.zoneVan(na);
                if (z >= 6 && z != zone) {
                    fout.add(q.id() + " waits for " + na + " of another continent zone");
                }
            }
        }
        helper.assertTrue(n > 60 && fout.isEmpty(), n + " continent quests: " + fout);
        net.minecraft.server.level.ServerPlayer p = nl.juiced.guhs.gametest.GuhMockPlayer.of(helper);
        boolean was = nl.juiced.guhs.feature.vadsrijk.zonepoort.ZonePoort.TEST_STRENG;
        nl.juiced.guhs.feature.vadsrijk.zonepoort.ZonePoort.TEST_STRENG = true;
        try {
            nl.juiced.guhs.feature.vadsrijk.zonepoort.ZonePoort.zetHoogste(p, 5);
            helper.assertTrue(!nl.juiced.guhs.feature.vadsrijk.zonepoort.ZonePoort.toegang(p, 7), "Hoogvads not done: the continent is closed");
            nl.juiced.guhs.feature.vadsrijk.zonepoort.ZonePoort.zetHoogste(p, 6);
            helper.assertTrue(nl.juiced.guhs.feature.vadsrijk.zonepoort.ZonePoort.toegang(p, 6) && nl.juiced.guhs.feature.vadsrijk.zonepoort.ZonePoort.toegang(p, 7),
                    "on the continent: Vadswatt is open without the Zijdeland's story");
        } finally {
            nl.juiced.guhs.feature.vadsrijk.zonepoort.ZonePoort.TEST_STRENG = was;
            nl.juiced.guhs.feature.vadsrijk.zonepoort.ZonePoort.zetHoogste(p, 1);
        }
        helper.succeed();
    }
}
