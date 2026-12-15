package nl.juiced.guhs.feature.guhscape.skill.dorp;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import nl.juiced.guhs.feature.guhscape.actie.GsActie;
import nl.juiced.guhs.feature.guhscape.gevecht.GsBoosts;
import nl.juiced.guhs.feature.guhscape.inv.GsInventaris;
import nl.juiced.guhs.feature.guhscape.kern.GsBeweging;
import nl.juiced.guhs.feature.guhscape.kern.GsSpelerData;
import nl.juiced.guhs.feature.guhscape.kern.GsTick;
import nl.juiced.guhs.feature.guhscape.mob.GsGevecht;
import nl.juiced.guhs.feature.guhscape.skill.GsSkill;
import nl.juiced.guhs.feature.guhscape.skill.GsSkills;
import nl.juiced.guhs.feature.guhscape.skill.GsXp;
import nl.juiced.guhs.gametest.GuhMockPlayer;
import nl.juiced.guhs.gametest.GuhTest;

/**
 * skills-dorp game tests (batch gs_dorp; run with {@code -Pgt=DorpGameTests}): one whole cycle per skill, on the logic (the walking is
 * the kern's): rake, plant, grow on the world clock, harvest; clean, mix, drink (boost); steal / be chased off / pickpocket / get caught;
 * a whole lap of the Hooibalenbaan with the lap bonus.
 */
public class DorpGameTests {
    private static final String BATCH = "gs_dorp";

    private static void schoon(ServerPlayer p) {
        GsInventaris.leeg(p);
        GsSkills.reset(p);
        GsSpelerData.van(p).hp = -1;
        DorpSpelerData d = DorpSpelerData.van(p);
        d.vakken.clear();
        d.bakken.clear();
        d.extraSlots = 0;
        DorpBezig.vrij(p);
    }

    @GuhTest(template = "empty", batch = BATCH)
    public static void landbouwCyclus(GameTestHelper helper) {
        ServerPlayer p = GuhMockPlayer.of(helper);
        try {
            schoon(p);
            DorpPlekken.Plek pl = DorpPlekken.van("test_moestuin_1");
            helper.assertTrue(pl != null && pl.skill == GsSkill.LANDBOUW && pl.level == 1, "the patch and its requirement for the tooltip");
            for (String t : new String[] {"gs_hark", "gs_plantschepje", "gs_snoeischaar"}) {
                GsInventaris.voegToe(p, DorpItems.stapel(t, 1));
            }
            GsInventaris.voegToe(p, DorpItems.stapel("gs_zaad_aardappel", 3));
            Landbouw.bij(p);
            Landbouw.Vak v = DorpSpelerData.van(p).vak(pl.id);
            helper.assertTrue(v.onkruid == 3, "a new patch is overgrown");
            helper.assertTrue(!Landbouw.plant(p, pl, null), "no planting in weeds");
            int n = 0;
            while (Landbouw.harkStap(p, pl)) {
                n++;
            }
            helper.assertTrue(v.onkruid == 0 && n == 2 && GsInventaris.aantal(p, DorpItems.eigen("gs_onkruid")) == 3, "three strokes, three weeds");
            helper.assertTrue(Landbouw.plant(p, pl, null) && "aardappel".equals(v.gewas), "the potato goes in (3 seeds)");
            helper.assertTrue(GsInventaris.aantal(p, DorpItems.eigen("gs_zaad_aardappel")) == 0, "3 seeds used");
            // protected by a grown goudsbloem in the flower patch: no disease, it just grows on the world clock
            Landbouw.Vak bloem = DorpSpelerData.van(p).vak("test_bloem");
            bloem.gewas = "goudsbloem";
            bloem.onkruid = 0;
            bloem.stap = Landbouw.Gewas.GOUDSBLOEM.stappen;
            bloem.levens = 1;
            DorpSpelerData.van(p).extraSlots += 4;
            Landbouw.bij(p);
            helper.assertTrue(v.stap == 4 && !v.klaar(), "half grown after 4 steps: " + v.stap);
            v.ziek = true;
            helper.assertTrue(Landbouw.snoei(p, pl) && !v.ziek, "pruned healthy");
            DorpSpelerData.van(p).extraSlots += 10;
            Landbouw.bij(p);
            helper.assertTrue(v.klaar() && v.levens == 3, "fully grown, 3 harvest lives: " + v.stap + "/" + v.levens);
            DorpKans.vast = 0;   // (every pick costs a life)
            int oogst = 0;
            while (Landbouw.oogstStap(p, pl)) {
                oogst++;
            }
            helper.assertTrue(GsInventaris.aantal(p, DorpItems.eigen("gs_aardappel")) == 3 && v.leeg(), "3 potatoes and the patch is empty: " + oogst);
            helper.assertTrue(GsSkills.level(p, GsSkill.LANDBOUW) > 1, "Landbouw XP");
        } finally {
            DorpKans.vast = -1;
            schoon(p);
            p.discard();
        }
        helper.succeed();
    }

    @GuhTest(template = "empty", batch = BATCH)
    public static void kruidenkundeCyclus(GameTestHelper helper) {
        ServerPlayer p = GuhMockPlayer.of(helper);
        try {
            schoon(p);
            GsInventaris.voegToe(p, DorpItems.stapel("gs_vuil_bermkruid", 1));
            Kruidenkunde.schoonmaken(p, 0);
            helper.assertTrue(DorpItems.is(GsInventaris.vak(p, 0), "gs_vuil_bermkruid"), "level 1 can't clean bermkruid (3)");
            helper.assertTrue(Kruidenkunde.tafel(p, "boekje") || DorpSpelerData.van(p).kruidenboekje, "the booklet");
            helper.assertTrue(GsSkills.level(p, GsSkill.KRUIDENKUNDE) == 3, "the booklet brings you to 3: " + GsSkills.level(p, GsSkill.KRUIDENKUNDE));
            Kruidenkunde.schoonmaken(p, 0);
            helper.assertTrue(GsInventaris.aantal(p, DorpItems.eigen("gs_bermkruid")) == 1, "clean bermkruid");
            GsInventaris.voegToe(p, DorpItems.stapel("gs_flesje_water", 1));
            GsInventaris.voegToe(p, DorpItems.stapel("gs_kikkerdril", 1));
            Kruidenkunde.Recept r1 = Kruidenkunde.recept(GsInventaris.vak(p, 1), GsInventaris.vak(p, 0));
            helper.assertTrue(r1 != null && r1.uit().equals("gs_ongemengd_bermkruid") && Kruidenkunde.mengEen(p, r1), "herb in water");
            int a = -1, b = -1;
            for (int i = 0; i < GsInventaris.VAKKEN; i++) {
                if (DorpItems.is(GsInventaris.vak(p, i), "gs_ongemengd_bermkruid")) {
                    a = i;
                } else if (DorpItems.is(GsInventaris.vak(p, i), "gs_kikkerdril")) {
                    b = i;
                }
            }
            long xp = GsSkills.tienden(p, GsSkill.KRUIDENKUNDE);
            helper.assertTrue(GsInventaris.gebruikOpHaak.probeer(p, a, b) && GsTick.rij(p).contains("Meng"),
                    "the hook chain: our recipe starts the make-all action");
            GsTick.stop(p);
            helper.assertTrue(Kruidenkunde.mengEen(p, Kruidenkunde.recept(GsInventaris.vak(p, a), GsInventaris.vak(p, b))), "mixed");
            helper.assertTrue(GsInventaris.aantal(p, DorpItems.eigen("gs_aanval_drankje_4")) == 1, "an attack potion of 4 sips");
            helper.assertTrue(GsSkills.tienden(p, GsSkill.KRUIDENKUNDE) - xp == Math.round(25 * GsXp.RATE * 10), "25 base XP");
            Kruidenkunde.Drank.AANVAL.drink(p);
            helper.assertTrue(GsBoosts.effectief(p, GsSkill.AANVALLEN) == 1 + 3, "+3 +10% Aanvallen: " + GsBoosts.effectief(p, GsSkill.AANVALLEN));
        } finally {
            GsTick.stop(p);
            schoon(p);
            p.discard();
        }
        helper.succeed();
    }

    @GuhTest(template = "empty", batch = BATCH)
    public static void dieverijCyclus(GameTestHelper helper) {
        ServerPlayer p = GuhMockPlayer.of(helper);
        ServerLevel level = helper.getLevel();
        DorpMika m = null;
        DorpKraamGuh g = null;
        try {
            schoon(p);
            GsSkills.zetXp(p, GsSkill.DIEVERIJ, GsXp.xpVoor(10));
            DorpPlekken.Plek koek = DorpPlekken.van("test_kraam_koekkraam");
            helper.assertTrue(koek != null && koek.level == 2, "the cake stall needs Dieverij 2 (tooltip data)");
            DorpWereldData.van(level).terug.remove(koek.id);
            // nobody watching: a theft, then the stall is empty for everybody
            helper.assertTrue(!Dieverij.steel(p, koek) && GsInventaris.vrijeVakken(p) == GsInventaris.VAKKEN - 1, "stolen something");
            helper.assertTrue(DorpWereldData.van(level).leeg(level, koek.id), "the stall is empty now");
            Dieverij.steel(p, koek);
            helper.assertTrue(GsInventaris.vrijeVakken(p) == GsInventaris.VAKKEN - 1, "nothing more from an empty stall");
            // the owner looks: chased off, no loot, busy for a moment (a stall of the same kind inside the test structure)
            BlockPos c = helper.absolutePos(new BlockPos(2, 1, 2));
            DorpPlekken.Plek hier = new DorpPlekken.Plek("gt_koekkraam", DorpPlekken.Plaats.TEST, DorpPlekken.Soort.KRAAM, "koekkraam", c.offset(-1, 0, -1),
                    c.offset(0, 3, 1), c, GsSkill.DIEVERIJ, 2, net.minecraft.core.Direction.EAST, java.util.Set.of(), c.getY());
            DorpWereldData.van(level).terug.remove(hier.id);
            g = DorpFeature.KRAAM_GUH.get().create(level, EntitySpawnReason.EVENT);
            g.plek = hier.id;
            g.kant = hier.kant;
            BlockPos achter = c.west();
            g.snapTo(achter.getX() + 0.5, achter.getY(), achter.getZ() + 0.5);
            level.addFreshEntity(g);
            g.zetKijkt(true, 100);
            GsBeweging.zet(p, c.east());
            Dieverij.steel(p, hier);
            helper.assertTrue(GsInventaris.vrijeVakken(p) == GsInventaris.VAKKEN - 1 && DorpBezig.bezig(p), "caught: no loot, chased off");
            DorpBezig.vrij(p);
            // pickpocketing a louche Mika: caught = a slap and a stun; then a clean try
            m = DorpFeature.MIKA.get().create(level, EntitySpawnReason.EVENT);
            m.zetSoort(Dieverij.MikaSoort.KWAJONGEN);
            BlockPos mp = helper.absolutePos(new BlockPos(4, 1, 4));
            m.snapTo(mp.getX() + 0.5, mp.getY(), mp.getZ() + 0.5);
            level.addFreshEntity(m);
            int hp = GsGevecht.hp(p);
            DorpKans.vast = 0;
            Dieverij.zakkenrol(p, m);
            helper.assertTrue(GsGevecht.hp(p) == hp - 1 && DorpBezig.bezig(p), "caught by the Mika: 1 damage and stunned");
            DorpBezig.vrij(p);
            DorpKans.vast = 1;
            long xp = GsSkills.tienden(p, GsSkill.DIEVERIJ);
            Dieverij.zakkenrol(p, m);
            helper.assertTrue(GsSkills.tienden(p, GsSkill.DIEVERIJ) - xp == Math.round(8 * GsXp.RATE * 10), "8 base XP for the kwajongen");
        } finally {
            DorpKans.vast = -1;
            if (m != null) {
                m.discard();
            }
            if (g != null) {
                g.discard();
            }
            schoon(p);
            p.discard();
        }
        helper.succeed();
    }

    @GuhTest(template = "empty", batch = BATCH)
    public static void behendigheidRonde(GameTestHelper helper) {
        ServerPlayer p = GuhMockPlayer.of(helper);
        try {
            schoon(p);
            DorpKans.vast = 1;   // (no falls)
            double totaal = 0;
            for (Behendigheid.Obstakel o : Behendigheid.OBSTAKELS) {
                DorpPlekken.Plek pl = DorpPlekken.van("test_obstakel_" + o.id);
                helper.assertTrue(pl != null && pl.level == o.level, "obstacle " + o.id + " has its requirement");
                GsBeweging.zet(p, pl.anker);
                Behendigheid.Over a = new Behendigheid.Over(pl, o);
                int ticks = 0;
                GsActie.Stand s;
                do {
                    s = a.tick(p, ticks);
                    ticks++;
                } while (s == GsActie.Stand.BEZIG && ticks < 40);
                helper.assertTrue(ticks == o.ticks(), o.id + " takes " + o.ticks() + " game ticks: " + ticks);
                BlockPos eind = pl.anker.offset(o.eind[0] - o.start[0], o.eind[1] - o.start[1], o.eind[2] - o.start[2]);
                helper.assertTrue(GsTick.loper(p).tile.equals(eind), o.id + " ends on its end tile");
                helper.assertTrue(!DorpBezig.bezig(p), "free again after " + o.id);
                totaal += o.xp;
            }
            totaal += Behendigheid.RONDE_XP;
            helper.assertTrue(totaal == 70, "70 base XP a lap (SKILLS 17): " + totaal);
            helper.assertTrue(GsSkills.tienden(p, GsSkill.BEHENDIGHEID) == Math.round(totaal * GsXp.RATE * 10), "all obstacles + the lap bonus");
        } finally {
            DorpKans.vast = -1;
            GsTick.vergeet(p.getUUID());
            schoon(p);
            p.discard();
        }
        helper.succeed();
    }
}
