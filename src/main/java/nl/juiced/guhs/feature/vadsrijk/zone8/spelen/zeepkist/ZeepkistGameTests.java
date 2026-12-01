package nl.juiced.guhs.feature.vadsrijk.zone8.spelen.zeepkist;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.npc.NpcApi;
import nl.juiced.guhs.feature.vadsrijk.zone8.Z8Ids;
import nl.juiced.guhs.feature.vadsrijk.zone8.rijdieren.RuiterEntity;
import nl.juiced.guhs.feature.vadsrijk.zone8.rijdieren.lijn.Baan;
import nl.juiced.guhs.feature.vadsrijk.zone8.rijdieren.lijn.LijnEntity.Invoer;
import nl.juiced.guhs.feature.vadsrijk.zone8.rijdieren.lijn.LijnEntity.Stand;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.Deelnemer;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.Potje;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.SpelSoort;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.Spelinvoer;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.Stopreden;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.Z8SpelKern;
import nl.juiced.guhs.gametest.GuhMockPlayer;
import nl.juiced.guhs.gametest.GuhTest;

/**
 * Zone 8, the soapbox race (SPELEN 5 "Testen zonder client"): the real track's numbers, the ride sums, every bot from start to finish in
 * time, a whole race with a player (pushes, gate, horn, finish, ghost, clean-up), a missed gate, a false report, every stop reason.
 * Run: {@code runGameTestServer -Pgt=Zeepkist}.
 */
public class ZeepkistGameTests {
    private static final String BATCH = "z8_zeepkist";
    private static final Invoer NIKS = Invoer.NIKS;
    private static final double[] GEEN = new double[0];

    private static List<ZeepkistRijden.Bot> bots() {
        return List.of(new ZeepkistRijden.Bot("badkuip", 0.85, 3, 0, false, 0.5), new ZeepkistRijden.Bot("zwaan", 0.65, 2, -0.6, false, 0.3),
                new ZeepkistRijden.Bot("beer", 0.40, 1, 0, false, 0.2), new ZeepkistRijden.Bot("das", 0.55, 2, 1.4, false, 0),
                new ZeepkistRijden.Bot("elf", 0.30, 0, 1.2, true, 0));
    }

    /** The data file: long enough, downhill all the way, bends a soapbox can take, items and gates inside the width. */
    @GuhTest(template = "empty", batch = BATCH)
    public static void baan(GameTestHelper helper) {
        Zeepkistbaan z = Zeepkistbaan.nu();
        Baan b = z.baan;
        helper.assertTrue(Math.abs(b.lengte - 505) < 6, "505 long: " + b.lengte);
        helper.assertTrue(z.breedte == 7 && z.half() > 2.4 && z.start > 3 && z.finish > b.lengte - 30 && z.finish < b.lengte - 5, "width, start, finish " + z.start + " " + z.finish);
        helper.assertTrue(z.poorten.size() == 5 && z.schuimbad != null, "five gates and a foam bath");
        double hoogste = 0, steilst = 0, krap = 0;
        for (double s = 0; s < b.lengte; s += 0.5) {
            hoogste = Math.max(hoogste, b.helling(s));
            steilst = Math.min(steilst, b.helling(s));
            krap = Math.max(krap, Math.abs(b.bocht(s)));
        }
        helper.assertTrue(hoogste < 0.005 && steilst > -0.14, "never up, at most 11 % down: " + hoogste + " / " + steilst);
        helper.assertTrue(1 / krap > 9, "bends of radius 9 and more: " + 1 / krap);
        double vorig = z.start;
        for (Zeepkistbaan.Poort p : z.poorten) {
            helper.assertTrue(p.s() > vorig + 30 && p.s() < z.finish - 20 && Math.abs(p.lat()) + 0.3 < z.half(), "gates in order, wide enough");
            vorig = p.s();
        }
        int bel = 0, modder = 0, kip = 0;
        for (Zeepkistbaan.Ding d : z.dingen) {
            helper.assertTrue(Math.abs(d.lat()) <= z.half() && d.s() > z.start + 20 && d.s() < z.finish, "an item on the track");
            bel += d.soort() == Zeepkistbaan.Soort.BEL ? 1 : 0;
            modder += d.soort() == Zeepkistbaan.Soort.MODDER ? 1 : 0;
            kip += d.soort() == Zeepkistbaan.Soort.KIP ? 1 : 0;
        }
        helper.assertTrue(bel >= 15 && modder >= 5 && kip >= 2, "bubbles, mud, chickens: " + bel + " " + modder + " " + kip);
        Baan terug = Baan.lees(b.tag());
        helper.assertTrue(terug == b, "the synced name finds the same rail");
        helper.succeed();
    }

    /** Every bot gets from the start to the finish, in a believable time, the good one before the clumsy one; a still rider too. */
    @GuhTest(template = "empty", batch = BATCH)
    public static void botsKomenAan(GameTestHelper helper) {
        Zeepkistbaan z = Zeepkistbaan.nu();
        StringBuilder tijden = new StringBuilder();
        double goed = 0, traag = 0;
        for (ZeepkistRijden.Bot b : bots()) {
            double som = 0;
            for (int i = 0; i < 6; i++) {
                int t = ZeepkistRijden.rijUit(z, b, 100 + i, 20 * 150);
                helper.assertTrue(t > 0, b.id() + " arrives");
                helper.assertTrue(t >= 48 * 20 && t <= 85 * 20, b.id() + ": 48-85 s, is " + t / 20.0);
                som += t;
            }
            tijden.append(b.id()).append(' ').append(Math.round(som / 6) / 20.0).append("  ");
            goed = b.id().equals("badkuip") ? som / 6 : goed;
            traag = b.id().equals("elf") ? som / 6 : traag;
        }
        com.mojang.logging.LogUtils.getLogger().info("z8 zeepkist bots: {}", tijden);
        helper.assertTrue(goed + 60 < traag, "the bathtub beats Nummer Elf by 3 s: " + tijden);
        // a rider who never touches a key still comes down (the straw keeps him on the track)
        Stand st = new Stand();
        st.s = z.start;
        st.v = ZeepkistRijden.START_V;
        int t = 0;
        while (st.s < z.finish && t++ < 20 * 150) {
            ZeepkistRijden.stap(z, st, NIKS, GEEN, -1, -1);
        }
        helper.assertTrue(st.s >= z.finish && t > 20 * 55, "even without keys, but slowly: " + t / 20.0);
        com.mojang.logging.LogUtils.getLogger().info("z8 zeepkist no keys: {} s; stars {} {} {}", t / 20.0, Zeepkist.STERREN[0] / 20, Zeepkist.STERREN[1] / 20, Zeepkist.STERREN[2] / 20);
        helper.succeed();
    }

    private static Zeepkistbaan los(double dy, double lengte, double... poort) {
        List<Vec3> l = new ArrayList<>();
        for (int i = 0; i <= 20; i++) {
            l.add(new Vec3(0, 100 + dy * lengte * i / 20, lengte * i / 20));
        }
        return new Zeepkistbaan(new Baan(l), 7, 2, lengte - 6, poort, null);
    }

    @GuhTest(template = "empty", batch = BATCH)
    public static void rijsommen(GameTestHelper helper) {
        Zeepkistbaan af = los(-0.09, 30), vlak = los(0, 30);
        Stand a = new Stand(), b = new Stand(), c = new Stand();
        a.v = b.v = c.v = 0.2;
        for (int i = 0; i < 20; i++) {
            ZeepkistRijden.stap(af, a, NIKS, GEEN, -1, -1);
            ZeepkistRijden.stap(vlak, b, NIKS, GEEN, -1, -1);
            ZeepkistRijden.stap(af, c, new Invoer(-1, 0, false), GEEN, -1, -1);
        }
        helper.assertTrue(a.v > b.v && c.v < b.v && c.v >= 0.05, "downhill faster, the brake brakes: " + a.v + " " + b.v + " " + c.v);
        // steering: free inside the width, the straw bumps
        Stand d = new Stand();
        d.v = 0.35;
        boolean bonk = false;
        for (int i = 0; i < 40; i++) {
            ZeepkistRijden.stap(af, d, new Invoer(0, 1, false), GEEN, -1, -1);
            bonk |= (d.gebeurd & ZeepkistRijden.BONK) != 0;
            helper.assertTrue(Math.abs(d.lat) <= af.half() + 1e-9, "never through the straw");
        }
        helper.assertTrue(bonk && d.lat > 1.5, "to the right, and bump");
        // the hop goes over mud; a straight landing pushes
        Zeepkistbaan echt = Zeepkistbaan.nu();
        Zeepkistbaan.Ding m = echt.dingen.stream().filter(x -> x.soort() == Zeepkistbaan.Soort.MODDER).findFirst().orElseThrow();
        Stand door = new Stand(), over = new Stand();
        for (Stand s : new Stand[] {door, over}) {
            s.s = m.s() - 2.6;
            s.lat = m.lat();
            s.v = 0.42;
        }
        boolean nat = false, droog = true, land = false;
        for (int i = 0; i < 14; i++) {
            ZeepkistRijden.stap(echt, door, NIKS, GEEN, -1, -1);
            ZeepkistRijden.stap(echt, over, new Invoer(0, 0, i == 0), GEEN, -1, -1);
            nat |= (door.gebeurd & ZeepkistRijden.MODDER) != 0;
            droog &= (over.gebeurd & ZeepkistRijden.MODDER) == 0;
            land |= (over.gebeurd & ZeepkistRijden.LANDING) != 0;
        }
        helper.assertTrue(nat && droog && land && over.v > door.v, "through the mud slow, over it not: " + door.v + " / " + over.v);
        // a bubble pushes once, a chicken slows unless it ran off
        Zeepkistbaan.Ding bel = echt.dingen.stream().filter(x -> x.soort() == Zeepkistbaan.Soort.BEL).findFirst().orElseThrow();
        helper.assertTrue(raak(echt, bel, -1) == 1, "one bubble, one push");
        Zeepkistbaan.Ding kip = echt.dingen.stream().filter(x -> x.soort() == Zeepkistbaan.Soort.KIP).findFirst().orElseThrow();
        helper.assertTrue(raak(echt, kip, -1) == 1 && raak(echt, kip, kip.s() + 1) == 0, "a chicken, and after the horn none");
        // somebody else's slippery spot spins you, your own does not
        for (int ik : new int[] {5, 9}) {
            Stand s = new Stand();
            s.s = 8;
            s.v = 0.3;
            boolean tol = false;
            for (int i = 0; i < 12; i++) {
                ZeepkistRijden.stap(vlak, s, NIKS, new double[] {10, 0, 9}, ik, -1);
                tol |= (s.gebeurd & ZeepkistRijden.TOL) != 0;
            }
            helper.assertTrue(tol == (ik == 5), "slippery for others only: " + ik);
        }
        helper.assertTrue(ZeepkistRijden.duw(10, 0.4, 10.5, 0) > 0 && ZeepkistRijden.duw(10, -0.4, 10.5, 0) < 0 && ZeepkistRijden.duw(10, 0, 14, 0) == 0
                && Math.abs(ZeepkistRijden.duw(10, 0.1, 10, 0)) <= 0.05, "side by side: a soft push apart");
        helper.succeed();
    }

    /** How often this item counts when driven over. */
    private static int raak(Zeepkistbaan z, Zeepkistbaan.Ding d, double vrij) {
        Stand s = new Stand();
        s.s = d.s() - 1.6;
        s.lat = d.lat();
        s.v = 0.4;
        int n = 0, bit = d.soort() == Zeepkistbaan.Soort.BEL ? ZeepkistRijden.BEL : ZeepkistRijden.KIP;
        for (int i = 0; i < 5; i++) {
            ZeepkistRijden.stap(z, s, NIKS, GEEN, -1, vrij);
            n += (s.gebeurd & bit) != 0 ? 1 : 0;
        }
        return n;
    }

    // ---- races ---------------------------------------------------------------------------------------------------------------------

    private static ServerPlayer speler(GameTestHelper helper) {
        ServerPlayer p = GuhMockPlayer.of(helper);
        p.setGameMode(GameType.SURVIVAL);
        return p;
    }

    /** A short track over the test plot: 40 long, 8 % down, two gates. */
    private static void testbaan(GameTestHelper helper, double... poort) {
        Vec3 v = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(2, 8, 1)));
        List<Vec3> l = new ArrayList<>();
        for (int i = 0; i <= 20; i++) {
            l.add(v.add(0, -0.16 * i, 2 * i));
        }
        Zeepkistbaan.TEST = new Zeepkistbaan(new Baan(l), 7, 5, 34, poort, v.add(0, -3, 44));
    }

    private static int over(ServerLevel sl) {
        Vec3 m = Zeepkistbaan.TEST.baan.midden(20);
        AABB b = new AABB(m, m).inflate(60);
        return sl.getEntitiesOfClass(KistEntity.class, b).size() + sl.getEntitiesOfClass(RuiterEntity.class, b).size() + Baandingen.aantal(sl);
    }

    /** A race with three bots: the pushes, the gate, the finish, the score, the ghost, and nothing left. */
    @GuhTest(template = "empty", batch = BATCH + "_race", timeoutTicks = 700)
    public static void race(GameTestHelper helper) {
        testbaan(helper, 20);
        ServerPlayer p = speler(helper);
        Geesten.get(helper.getLevel().getServer()).vergeet(p.getUUID());
        List<String> meld = new ArrayList<>();
        NpcApi.MeldHaak haak = (q, soort, waarde) -> {
            if (q == p && soort.equals(Z8Ids.MELD_SPEL)) {
                meld.add(waarde);
            }
        };
        NpcApi.MELD.add(haak);
        SpelSoort o = Zeepkist.SOORT;   // (the same game, but a ride of a few seconds is believed)
        Z8SpelKern.registreer(new SpelSoort(o.id(), o.maak(), o.max(), o.midden(), o.straal(), o.veilig(), o.grenzen(), true, 1, 1, 0));
        Z8SpelKern.snel = true;
        helper.assertTrue(Zeepkist.start(p, ZeepkistPotje.Modus.BOTS), "starts");
        Z8SpelKern.snel = false;
        Z8SpelKern.registreer(o);
        ZeepkistPotje w = (ZeepkistPotje) Z8SpelKern.potje(p);
        Deelnemer d = w.deelnemer(p);
        helper.assertTrue(p.getVehicle() == w.kist(d) && w.bots().size() == 3, "in a soapbox, three bots next to him");
        helper.assertTrue(w.bots().stream().anyMatch(b -> b.soort.id().equals("badkuip")) && w.bots().stream().anyMatch(b -> b.soort.id().equals("das")), "the bathtub and the tidy Das");
        p.setShiftKeyDown(true);
        p.stopRiding();
        helper.assertTrue(p.getVehicle() != null, "no sneaking off");
        p.setShiftKeyDown(false);
        double[] gezien = new double[3];
        helper.onEachTick(() -> {
            if (Z8SpelKern.potje(p) != w || w.kist(d) == null) {
                return;
            }
            KistEntity k = w.kist(d);
            boolean duw = false;
            if (w.fase() == Potje.Fase.AFTELLEN) {
                for (int t : ZeepkistPotje.DUWEN) {
                    duw |= w.tikken() + 1 == t;
                }
            }
            double naar = w.poort(d) == 0 ? Zeepkistbaan.TEST.poorten.get(0).lat() : 0;
            boolean rechts = naar - k.st.lat > 0.3, links = naar - k.st.lat < -0.3;
            Spelinvoer.test(p, new Input(duw, false, links, rechts, false, false, false));
            gezien[0] = Math.max(gezien[0], w.duwen(d));
            gezien[1] = Math.max(gezien[1], k.st.s);
            gezien[2] = Math.max(gezien[2], p.position().distanceTo(k.position()));
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(w.fase() == Potje.Fase.KLAAR && !Z8SpelKern.bezig(p), "over");
            helper.assertTrue(gezien[0] == 3, "three good pushes: " + gezien[0]);
            helper.assertTrue(gezien[1] > 30 && gezien[2] < 3, "he rode along: " + gezien[1] + ", " + gezien[2]);
            helper.assertTrue(d.score > 40 && d.score < 400, "a time: " + d.score);
            helper.assertTrue(meld.contains("zeepkist:gespeeld"), "played: " + meld);
            Geesten.Geest g = Geesten.get(helper.getLevel().getServer()).eigen(p.getUUID());
            helper.assertTrue(g != null && g.ticks() == d.score && g.s(d.score) > 28 && g.s(0) < 6, "a ghost of this ride: " + (g == null ? "none" : g.s(d.score)));
            helper.assertTrue(Geesten.laad(Geesten.get(helper.getLevel().getServer()).bewaar()).eigen(p.getUUID()).ticks() == d.score, "the ghost survives a restart");
            helper.assertTrue(p.getVehicle() == null && over(helper.getLevel()) == 0, "nothing left: " + over(helper.getLevel()));
            NpcApi.MELD.remove(haak);
            Geesten.get(helper.getLevel().getServer()).vergeet(p.getUUID());
            Zeepkistbaan.TEST = null;
        });
    }

    /** A missed gate: a second, a bit back; a report about the old spot does nothing; far too fast = no record. */
    @GuhTest(template = "empty", batch = BATCH + "_poort", timeoutTicks = 400)
    public static void gemistePoort(GameTestHelper helper) {
        testbaan(helper, 12);
        ServerPlayer p = speler(helper);
        ZeepkistPotje w = (ZeepkistPotje) Z8SpelKern.nieuw(Zeepkist.SOORT, helper.getLevel(), List.of(p), false);
        w.meteen();
        Deelnemer d = w.deelnemer(p);
        KistEntity k = w.kist(d);
        double poort = Zeepkistbaan.TEST.poorten.get(0).lat();
        k.zetTerug(9, poort > 0 ? -2.6 : 2.6, 0.3);   // (on the wrong side of it)
        int[] fase = new int[2];
        helper.onEachTick(() -> {
            if (Z8SpelKern.potje(p) == w && w.kist(d) != null && w.poort(d) == 0) {
                boolean fout = fase[0] == 0;
                double naar = fout ? (poort > 0 ? -2.6 : 2.6) : poort;
                Spelinvoer.test(p, new Input(false, false, naar - k.st.lat < -0.2, naar - k.st.lat > 0.2, false, false, false));
                if (fout && k.fase() == KistEntity.WACHT) {
                    fase[0] = 1;
                    fase[1] = k.gen();
                    helper.assertTrue(k.st.s < 6 && k.st.v == 0, "put back: " + k.st.s);
                    helper.assertTrue(!k.meld(p, k.gen() - 1, 14, 0, 0.4, 0) && k.st.s < 6, "the old spot is gone");
                }
            }
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(fase[0] == 1, "the gate was missed first");
            helper.assertTrue(w.poort(d) == 1 || d.klaar || w.fase() == Potje.Fase.KLAAR, "then taken");
            if (w.fase() != Potje.Fase.KLAAR) {
                k.meld(p, k.gen(), k.st.s + 200, 0, 9, 0);
                helper.assertTrue(k.gecorrigeerd && k.st.s < 40, "far too fast is held back");
                Z8SpelKern.stop(p, Stopreden.ZELF);
            }
            Zeepkistbaan.TEST = null;
        });
    }

    /** The horn and the bubble; every stop reason cleans up. */
    @GuhTest(template = "empty", batch = BATCH + "_stop")
    public static void knoppenEnStoppen(GameTestHelper helper) {
        testbaan(helper, 20);
        try {
            for (Stopreden r : Stopreden.values()) {
                if (r == Stopreden.KLAAR) {
                    continue;
                }
                ServerPlayer p = speler(helper);
                ZeepkistPotje w = (ZeepkistPotje) Z8SpelKern.nieuw(Zeepkist.SOORT, helper.getLevel(), List.of(p), false);
                w.meteen();
                Deelnemer d = w.deelnemer(p);
                KistEntity k = w.kist(d);
                helper.assertTrue(p.getVehicle() == k, "riding before " + r);
                w.knop(p, 0);
                helper.assertTrue(k.vrij >= k.st.s + ZeepkistRijden.TOETER - 1 && d.invoer, "the horn clears the way");
                w.knop(p, 1);
                helper.assertTrue(k.glad().length == 0, "no bubble, no slippery spot");
                k.zetBel(true);
                w.knop(p, 1);
                helper.assertTrue(!k.bel() && k.glad().length == 3 && (int) k.glad()[2] == k.getId(), "the bubble lies behind him");
                Z8SpelKern.stop(p, r);
                helper.assertTrue(p.getVehicle() == null && !Z8SpelKern.bezig(p), "free after " + r);
                w.stapVoorTest();
                helper.assertTrue(w.dingen() == 0 && over(helper.getLevel()) == 0, "nothing left after " + r);
                p.discard();
            }
            CompoundTag leeg = new Geesten().bewaar();
            helper.assertTrue(Geesten.laad(leeg).week() == null, "no ghosts, no week record");
        } finally {
            Zeepkistbaan.TEST = null;
        }
        helper.succeed();
    }

    /** The basket lift: up, off at the top, gone. */
    @GuhTest(template = "empty", batch = BATCH + "_lift", timeoutTicks = 200)
    public static void mandjeslift(GameTestHelper helper) {
        ServerPlayer p = speler(helper);
        Vec3 o = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(2, 2, 2))), uit = o.add(0, 8, 2);
        Mandjeslift.Mandje m = Mandjeslift.stap(p, o, uit);
        helper.assertTrue(m != null && p.getVehicle() == m, "in the basket");
        helper.assertTrue(Mandjeslift.Mandje.hoogte(0, 45) == 0 && Mandjeslift.Mandje.hoogte(999, 45) == 45 && Math.abs(Mandjeslift.Mandje.hoogte((45 / Mandjeslift.SNEL + 20) / 2, 45) - 22.5) < 1e-6, "a soft trip");
        double[] hoogste = new double[1];
        helper.onEachTick(() -> hoogste[0] = Math.max(hoogste[0], m.isRemoved() ? 0 : m.getY() - o.y));
        helper.succeedWhen(() -> {
            helper.assertTrue(m.isRemoved() && p.getVehicle() == null, "the basket is gone");
            helper.assertTrue(hoogste[0] > 7.9 && p.position().distanceTo(uit) < 2, "at the top: " + hoogste[0] + ", " + p.position().distanceTo(uit));
        });
    }

    /** Against your own ghost: alone with it, only you see it. */
    @GuhTest(template = "empty", batch = BATCH + "_geest")
    public static void geest(GameTestHelper helper) {
        testbaan(helper, 20);
        ServerPlayer p = speler(helper), q = speler(helper);
        Geesten g = Geesten.get(helper.getLevel().getServer());
        try {
            g.zet(p.getUUID(), new Geesten.Geest("ik", 200, "", new int[] {100, 0, 200, 10, 300, 20}));
            helper.assertTrue(Zeepkist.start(p, ZeepkistPotje.Modus.GEEST), "starts");
            ZeepkistPotje w = (ZeepkistPotje) Z8SpelKern.potje(p);
            helper.assertTrue(w.bots().isEmpty() && w.fase() != Potje.Fase.INSCHRIJVEN, "no bots, no waiting");
            Vec3 m = Zeepkistbaan.TEST.baan.midden(5);
            List<KistEntity> l = helper.getLevel().getEntitiesOfClass(KistEntity.class, new AABB(m, m).inflate(40), KistEntity::geest);
            helper.assertTrue(l.size() == 1 && l.get(0).broadcastToPlayer(p) && !l.get(0).broadcastToPlayer(q), "one ghost, only for him");
            Z8SpelKern.stop(p, Stopreden.ZELF);
            w.stapVoorTest();
            helper.assertTrue(over(helper.getLevel()) == 0, "gone with the race");
        } finally {
            g.vergeet(p.getUUID());
            Zeepkistbaan.TEST = null;
        }
        helper.succeed();
    }
}
