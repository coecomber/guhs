package nl.juiced.guhs.feature.vadsrijk.zone8.spelen.steekspel;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.locale.Language;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.npc.NpcApi;
import nl.juiced.guhs.feature.vadsrijk.zone8.Z8Ids;
import nl.juiced.guhs.feature.vadsrijk.zone8.rijdieren.RuiterEntity;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.Deelnemer;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.Potje;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.Spelinvoer;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.Stopreden;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.Z8SpelKern;
import nl.juiced.guhs.gametest.GuhMockPlayer;
import nl.juiced.guhs.gametest.GuhTest;

/**
 * Zone 8, the joust (SPELEN 2 "Testen zonder client"): the sums (both horses in the middle at the same moment, every mix of aim and
 * shield, the beats, the stars), the difficulty bands, a whole match with a robot player, a duel, a knock-out, leaving half-way.
 * Run: {@code runGameTestServer -Pgt=Steekspel}.
 */
public class SteekspelGameTests {
    private static final String BATCH = "z8_steek";

    @GuhTest(template = "empty", batch = BATCH)
    public static void sommen(GameTestHelper helper) {
        helper.assertTrue(Math.abs(SteekRit.afstand(SteekRit.KLAP) - SteekRit.HALF) < 1e-6, "half-way at the clash");
        helper.assertTrue(SteekRit.afstand(0) == 0 && Math.abs(SteekRit.afstand(SteekRit.DUUR) - 2 * SteekRit.HALF) < 1e-6, "from end to end");
        double vorig = -1;
        for (int t = 0; t <= SteekRit.DUUR; t++) {
            double a = SteekRit.afstand(t);
            helper.assertTrue(a > vorig - 1e-9 && (t == 0 || a - vorig <= SteekRit.vMax() + 1e-6), "only forward, never faster than the top");
            vorig = a;
        }
        // the field: from any two lane starts; both riders are beside each other at the clash, on their own side of the tilt
        SteekVeld w = SteekVeld.van(new Vec3(-31.1 + 1.84, 64, -31.1 - 1.84), new Vec3(31.1 - 1.84, 64, 31.1 + 1.84));
        helper.assertTrue(w.richting().distanceTo(new Vec3(Math.sqrt(.5), 0, Math.sqrt(.5))) < 0.01, "the veld slice's diagonal: " + w.richting());
        helper.assertTrue(w.start(false, false).distanceTo(new Vec3(-31.1 + 1.84, 64, -31.1 - 1.84)) < 0.2, "lane A starts at its poi");
        for (boolean om : new boolean[] {false, true}) {
            Vec3 a = w.start(false, om).add(w.heen(false, om).scale(SteekRit.afstand(SteekRit.KLAP)));
            Vec3 b = w.start(true, om).add(w.heen(true, om).scale(SteekRit.afstand(SteekRit.KLAP)));
            helper.assertTrue(Math.abs(a.distanceTo(b) - 2 * SteekRit.ZIJ) < 0.01, "both in the middle at once: " + a.distanceTo(b));
            Vec3 a2 = w.start(false, om).add(w.heen(false, om).scale(2 * SteekRit.HALF));
            helper.assertTrue(a2.distanceTo(w.start(false, !om)) < 0.01, "the next run starts where this one ends");
        }
        // the beats
        helper.assertTrue(SteekRit.slag(0, SteekRit.SLAGEN[0]) == 2 && SteekRit.slag(1, SteekRit.SLAGEN[1] - 3) == 2 && SteekRit.slag(1, SteekRit.SLAGEN[1] + 6) == 1
                && SteekRit.slag(2, SteekRit.SLAGEN[2] + 7) == 0, "perfect, good, missed");
        // every aim x every shield
        int[][] verwacht = {{SteekRit.PLUIM, SteekRit.PLUIM, SteekRit.SCHILD}, {SteekRit.BUIK, SteekRit.SCHILD, SteekRit.BUIK},
                {SteekRit.SCHILD, SteekRit.LUCHT, SteekRit.LUCHT}, {SteekRit.LUCHT, SteekRit.LUCHT, SteekRit.LUCHT}};
        double[][] mik = {{0, SteekRit.H_PLUIM}, {0, SteekRit.H_BUIK}, {0, SteekRit.H_ENKEL}, {2, SteekRit.H_BUIK}};
        for (int m = 0; m < mik.length; m++) {
            for (int s = 0; s < 3; s++) {
                int raak = SteekRit.trefpunt(mik[m][0], mik[m][1], s);
                helper.assertTrue(raak == verwacht[m][s], "aim " + m + " on shield " + s + ": " + raak);
            }
        }
        int max = 0;
        for (int raak = 0; raak < 4; raak++) {
            for (int sl = 0; sl <= 3; sl++) {
                max = Math.max(max, SteekRit.punten(raak, sl, true));
            }
        }
        helper.assertTrue(max == 5 && max * SteekRit.RITTEN == 15, "at most 15: " + max);
        helper.assertTrue(SteekRit.sterren(5, 5) == 0 && SteekRit.sterren(5, 4) == 1 && SteekRit.sterren(9, 8) == 2 && SteekRit.sterren(12, 3) == 3
                && SteekRit.sterren(12, 13) == 0, "stars: won, 9+, 12+");
        // the aim: straight at the belly, at the plume, a bit beside
        Vec3 oog = new Vec3(0, 3, 0), doel = new Vec3(0, 0, 16);
        double[] m = SteekPotje.mikpunt(oog, 0, Math.toDegrees(Math.atan2(3 - SteekRit.H_BUIK, 16)), doel);
        helper.assertTrue(Math.abs(m[0]) < 1e-6 && Math.abs(m[1] - SteekRit.H_BUIK) < 1e-6, "belly: " + m[1]);
        m = SteekPotje.mikpunt(oog, 6, 0, doel);
        helper.assertTrue(Math.abs(Math.abs(m[0]) - 16 * Math.tan(Math.toRadians(6))) < 1e-6, "six degrees beside: " + m[0]);
        helper.assertTrue(SteekPotje.mikpunt(oog, 120, 0, doel)[0] > 5, "looking away = nothing");
        for (int t = 0; t < 60; t++) {
            double[] z0 = SteekRit.zwabber(77, t, 0), z3 = SteekRit.zwabber(77, t, 3);
            helper.assertTrue(Math.abs(z3[0]) <= 1.6 && Math.abs(z3[1]) <= 1.6 && Math.abs(z0[0]) <= Math.abs(z3[0]) + 1e-9, "the wobble stays small, more with speed");
        }
        helper.succeed();
    }

    /** 2000 matches of an ordinary player (1.5 degrees off, 3 ticks off) per level. */
    @GuhTest(template = "empty", batch = BATCH)
    public static void moeilijkheid(GameTestHelper helper) {
        double a = SteekRit.winkans(SteekRit.Stijl.MAKKELIJK, 2000, 11), b = SteekRit.winkans(SteekRit.Stijl.MIDDEN, 2000, 12),
                c = SteekRit.winkans(SteekRit.Stijl.MOEILIJK, 2000, 13);
        helper.assertTrue(a >= 0.75 && a <= 0.90, "easy: 75-90 %, is " + a);
        helper.assertTrue(b >= 0.45 && b <= 0.60, "middle: 45-60 %, is " + b);
        helper.assertTrue(c >= 0.20 && c <= 0.35, "hard: 20-35 %, is " + c);
        Random r = new Random(4);
        int drie = 0;
        for (int i = 0; i < 2000; i++) {
            int[] u = SteekRit.speel(SteekRit.Stijl.MAKKELIJK, r, 1.0, 2);
            drie += SteekRit.sterren(u[0], u[1]) == 3 ? 1 : 0;
        }
        helper.assertTrue(drie > 150, "three stars can be done by a good player: " + drie + " of 2000");
        Language taal = Language.getInstance();
        helper.assertTrue(SteekLadder.ALLE.size() == 12, "twelve opponents");
        for (String o : List.of("beer", "zwaan", "hert", "das")) {
            helper.assertTrue(SteekLadder.ALLE.stream().filter(x -> x.orde().equals(o)).count() == 3, "three of " + o);
        }
        int vorig = 0;
        for (SteekLadder.Ruiter x : SteekLadder.ALLE) {
            helper.assertTrue(taal.has(SteekLadder.N + x.id()) && taal.has(SteekLadder.N + x.id() + ".zin") && (!x.orde().equals("das") || taal.has(SteekLadder.N + x.id() + ".na")), "texts " + x.id());
            helper.assertTrue(x.niveau() >= vorig, "the ladder only gets harder");
            vorig = x.niveau();
        }
        SteekRit.Npc veder = SteekLadder.ALLE.get(10).rit(1, new Random(1));
        helper.assertTrue(SteekLadder.ALLE.get(10).id().equals("veder") && veder.schild(0) == SteekRit.LAAG, "Jonkvrouw Veder keeps to her rhyme");
        helper.succeed();
    }

    // ---- matches -------------------------------------------------------------------------------------------------------------------

    private static ServerPlayer speler(GameTestHelper helper) {
        ServerPlayer p = GuhMockPlayer.of(helper);
        p.setGameMode(GameType.SURVIVAL);
        Vec3 v = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(2, 2, 2)));
        p.snapTo(v.x, v.y, v.z);
        return p;
    }

    private static void veld(GameTestHelper helper) {
        SteekVeld.TEST = new SteekVeld(Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(2, 2, 2))), new Vec3(1, 0, 0));
    }

    private static int paarden(ServerLevel sl) {
        AABB b = new AABB(SteekVeld.TEST.midden(), SteekVeld.TEST.midden()).inflate(60);
        return sl.getEntitiesOfClass(SteekpaardEntity.class, b).size() + sl.getEntitiesOfClass(RuiterEntity.class, b).size();
    }

    /** W on the beats, the shield high, the look on the opponent's belly. */
    private static void robot(SteekPotje w, ServerPlayer p) {
        Deelnemer d = w.deelnemer(p);
        if (d == null) {
            return;
        }
        for (SteekpaardEntity e : new SteekpaardEntity[] {w.paard(d), w.paardVanAnder(d)}) {
            if (e != null) {
                e.tick();
                e.getPassengers().forEach(e::positionRider);   // (far from the plot: those chunks don't tick in a gametest)
            }
        }
        int t = w.ritTik();
        boolean klop = false;
        for (int s : SteekRit.SLAGEN) {
            klop |= t + 1 == s;   // (his key is down one tick early)
        }
        Spelinvoer.test(p, new Input(klop, false, true, false, false, false, false));
        SteekpaardEntity o = w.paardVanAnder(d);
        if (o != null && t >= 0) {
            Vec3 naar = o.position().add(0, SteekRit.H_BUIK, 0).subtract(p.getEyePosition());
            p.setYRot((float) Math.toDegrees(Math.atan2(-naar.x, naar.z)));
            p.setXRot((float) -Math.toDegrees(Math.atan2(naar.y, naar.horizontalDistance())));
        }
    }

    /** A whole match against the first of the ladder: three runs, a result, the melds, nothing left behind, no sneaking off. */
    @GuhTest(template = "empty", batch = BATCH + "_heel", timeoutTicks = 900)
    public static void heelPotje(GameTestHelper helper) {
        veld(helper);
        ServerPlayer p = speler(helper);
        SteekLadder.vergeet(p);
        List<String> meld = new ArrayList<>();
        NpcApi.MeldHaak haak = (q, soort, waarde) -> {
            if (q == p && soort.equals(Z8Ids.MELD_SPEL)) {
                meld.add(waarde);
            }
        };
        NpcApi.MELD.add(haak);
        Z8SpelKern.snel = true;
        helper.assertTrue(Z8SpelKern.start(p, "steek", false), "starts");
        Z8SpelKern.snel = false;
        SteekPotje w = (SteekPotje) Z8SpelKern.potje(p);
        Deelnemer d = w.deelnemer(p);
        helper.assertTrue(w.b.npc == SteekLadder.ALLE.get(0) && p.getVehicle() == w.paard(d) && Z8SpelKern.bezig(p), "on a horse against the first of the ladder");
        helper.assertTrue(w.paardVanAnder(d).getFirstPassenger() instanceof RuiterEntity, "his opponent rides too");
        p.setShiftKeyDown(true);
        p.stopRiding();
        helper.assertTrue(p.getVehicle() != null, "no sneaking off");
        p.setShiftKeyDown(false);
        int[] gezien = new int[2];
        helper.onEachTick(() -> {
            if (Z8SpelKern.potje(p) == w) {
                robot(w, p);
                if (w.ritTik() == SteekRit.KLAP) {
                    SteekpaardEntity a = w.paard(d), b = w.paardVanAnder(d);
                    gezien[0]++;
                    gezien[1] += Math.abs(a.position().distanceTo(b.position()) - 2 * SteekRit.ZIJ) < 0.6 ? 1 : 0;
                }
            }
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(Z8SpelKern.potje(p) == null && !Z8SpelKern.bezig(p), "over");
            helper.assertTrue(w.fase() == Potje.Fase.KLAAR && meld.contains("steek:gespeeld"), "played: " + meld);
            helper.assertTrue(gezien[0] == 3 && gezien[1] == 3, "three clashes, both in the middle: " + gezien[0] + "/" + gezien[1]);
            helper.assertTrue(d.score > 3 && d.score <= 15 && d.invoer, "a robot that aims at the belly scores: " + d.score);
            helper.assertTrue(p.getVehicle() == null && paarden(helper.getLevel()) == 0, "no horse, no rider left");
            SteekPotje.Staat s = (SteekPotje.Staat) d.staat;
            helper.assertTrue(SteekLadder.aantal(p) == (s.gewonnen ? 1 : 0) && meld.contains("steek:ster1") == s.gewonnen, "won = up the ladder + a star (" + s.ik + "-" + s.hij + ")");
            NpcApi.MELD.remove(haak);
            SteekVeld.TEST = null;
        });
    }

    /** Two players: a duel, both judged; one leaves half-way: the other gets the runs so far, nothing stays behind. */
    @GuhTest(template = "empty", batch = BATCH + "_duel", timeoutTicks = 500)
    public static void duelEnWeg(GameTestHelper helper) {
        veld(helper);
        ServerPlayer p = speler(helper), q = speler(helper);
        SteekPotje w = (SteekPotje) Z8SpelKern.nieuw(Steekspel.SOORT, helper.getLevel(), List.of(p, q), false);
        w.begin();
        Deelnemer dp = w.deelnemer(p), dq = w.deelnemer(q);
        helper.assertTrue(p.getVehicle() == w.paard(dp) && q.getVehicle() == w.paard(dq) && w.paard(dp) != w.paard(dq) && w.paardVanAnder(dp) == w.paard(dq), "each his own lane");
        boolean[] weg = new boolean[1];
        int[] stand = new int[1];
        helper.onEachTick(() -> {
            if (Z8SpelKern.potje(p) == w) {
                robot(w, p);
                if (!weg[0]) {
                    robot(w, q);
                }
                if (!weg[0] && w.rit() == 1 && w.ritTik() == 20) {
                    stand[0] = w.punten(dp)[0];
                    weg[0] = true;
                    Z8SpelKern.stop(q, Stopreden.UITGELOGD);
                    helper.assertTrue(q.getVehicle() == null && !Z8SpelKern.bezig(q), "the one who left is free at once");
                }
            }
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(weg[0] && w.fase() == Potje.Fase.KLAAR, "over after he left");
            helper.assertTrue(dp.score == stand[0] && p.getVehicle() == null && !Z8SpelKern.bezig(p), "the ridden runs count: " + dp.score + " / " + stand[0]);
            helper.assertTrue(paarden(helper.getLevel()) == 0, "nothing left");
            SteekVeld.TEST = null;
        });
    }

    /** Three players: a knock-out to the end (everybody sits still: the draw decides). */
    @GuhTest(template = "empty", batch = BATCH + "_drie", timeoutTicks = 1400)
    public static void knockout(GameTestHelper helper) {
        veld(helper);
        List<ServerPlayer> l = List.of(speler(helper), speler(helper), speler(helper));
        SteekPotje w = (SteekPotje) Z8SpelKern.nieuw(Steekspel.SOORT, helper.getLevel(), l, false);
        w.begin();
        int[] rijden = new int[1];
        for (ServerPlayer p : l) {
            rijden[0] += p.getVehicle() instanceof SteekpaardEntity ? 1 : 0;
        }
        helper.assertTrue(rijden[0] == 2, "two ride, one waits: " + rijden[0]);
        helper.onEachTick(() -> {
            for (ServerPlayer p : l) {
                if (Z8SpelKern.potje(p) == w) {
                    robot(w, p);
                }
            }
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(w.fase() == Potje.Fase.KLAAR, "the tournament ends");
            int duels = 0;
            for (Deelnemer d : w.deelnemers()) {
                duels += d.staat instanceof SteekPotje.Staat s ? s.duels : 0;
            }
            helper.assertTrue(duels == 4, "two duels of two: " + duels);
            for (ServerPlayer p : l) {
                helper.assertTrue(p.getVehicle() == null && !Z8SpelKern.bezig(p), "everyone is free");
            }
            helper.assertTrue(paarden(helper.getLevel()) == 0, "nothing left");
            SteekVeld.TEST = null;
        });
    }

    /** Every stop reason cleans up the same way. */
    @GuhTest(template = "empty", batch = BATCH + "_stop")
    public static void stopredenen(GameTestHelper helper) {
        veld(helper);
        try {
            for (Stopreden r : Stopreden.values()) {
                if (r == Stopreden.KLAAR) {
                    continue;
                }
                ServerPlayer p = speler(helper);
                SteekPotje w = (SteekPotje) Z8SpelKern.nieuw(Steekspel.SOORT, helper.getLevel(), List.of(p), false);
                w.meteen();
                helper.assertTrue(p.getVehicle() instanceof SteekpaardEntity, "riding before " + r);
                Z8SpelKern.stop(p, r);
                helper.assertTrue(p.getVehicle() == null && !Z8SpelKern.bezig(p) && Z8SpelKern.potje(p) == null, "free after " + r);
                w.stapVoorTest();
                helper.assertTrue(paarden(helper.getLevel()) == 0 && w.dingen() == 0, "nothing left after " + r);
                p.discard();
            }
        } finally {
            SteekVeld.TEST = null;
        }
        helper.succeed();
    }
}
