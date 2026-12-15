package nl.juiced.guhs.feature.guhscape.riool;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import nl.juiced.guhs.feature.guhscape.actie.GsActies;
import nl.juiced.guhs.feature.guhscape.gevecht.GsAanvalType;
import nl.juiced.guhs.feature.guhscape.gevecht.GsGebeden;
import nl.juiced.guhs.feature.guhscape.gevecht.GsGevechtData;
import nl.juiced.guhs.feature.guhscape.gevecht.GsGevechtTick;
import nl.juiced.guhs.feature.guhscape.gevecht.GsSchade;
import nl.juiced.guhs.feature.guhscape.kern.GsBeweging;
import nl.juiced.guhs.feature.guhscape.kern.GsPad;
import nl.juiced.guhs.feature.guhscape.kern.GsSpelerData;
import nl.juiced.guhs.feature.guhscape.kern.GsTick;
import nl.juiced.guhs.feature.guhscape.mob.GsGevecht;
import nl.juiced.guhs.feature.guhscape.riool.KoningLied.Soort;
import nl.juiced.guhs.feature.guhscape.skill.GsSkill;
import nl.juiced.guhs.feature.guhscape.skill.GsSkills;
import nl.juiced.guhs.feature.guhscape.skill.GsXp;
import nl.juiced.guhs.gametest.GuhMockPlayer;
import nl.juiced.guhs.gametest.GuhTest;

/**
 * Game tests of the riool (run with {@code -Pgt=RioolGameTests}). The test server has no Guhscape dimension, so the throne room is
 * built next to the test ({@link RioolBouw#bouwKamer}) and the tests drive the game ticks themselves in the server's order: phase 1
 * (prayer clicks, drain: {@link GsGevechtTick#invoer}), the player's queue ({@link GsTick#tickSpeler}), then the riool. Every test has
 * its own batch (the rooms are big; they must not overlap).
 * <ul>
 *   <li>{@link #aanvalPatroon}: the song of phase 1 and 2, 4 ticks apart; melee hits 1 tick after the start, the balls 3.</li>
 *   <li>{@link #gebedNulSchade}: the right protection prayer = 0 from bites, magic and ranged; the wrong one does not help.</li>
 *   <li>{@link #flicken}: the prayer on only in the hit tick: 0 damage and not one prayer point; a tick late: hit.</li>
 *   <li>{@link #puinOntwijkbaar}: a shadow on your tile, none next to you, falling 3 ticks later; one step away = no stone.</li>
 *   <li>{@link #fasesKaasZwerm}: 80 % cheese kicked away (no heal), 55 % cheese eaten (5 x 4 %), below 30 % stamping, to the
 *   middle, a swarm of 6, every 3 ticks; 15 % a second swarm.</li>
 *   <li>{@link #samen}: a second guh: +125 Levenspunten and a swarm of 8.</li>
 *   <li>{@link #routeHalveStapjes}: the whole riool built: from the entrance to the throne room on foot, never more than half a
 *   block up or down per step.</li>
 * </ul>
 */
public class RioolGameTests {
    private static Riool opzet(GameTestHelper h) {
        RioolKamer k = new RioolKamer(h.absolutePos(new BlockPos(0, 8, -46)));
        RioolBouw.bouwKamer(h.getLevel(), k);
        Rattenkoning.zaad = 77;
        GsSchade.rnd = RandomSource.create(5);
        return new Riool(k, true);
    }

    private static ServerPlayer speler(GameTestHelper h, Riool r, int dx, int dz) {
        ServerPlayer p = GuhMockPlayer.of(h);
        GsSkills.zetXp(p, GsSkill.LEVENSPUNTEN, GsXp.xpVoor(99));
        GsSkills.zetXp(p, GsSkill.GEBED, GsXp.xpVoor(70));
        GsSpelerData.van(p).hp = -1;
        GsGevechtData.van(p).gebedPunten = -1;
        zet(p, r.kamer.tegel(dx, dz));
        return p;
    }

    private static void zet(ServerPlayer p, BlockPos t) {
        GsTick.stop(p);
        var pos = GsBeweging.stand(p.level(), t);
        p.teleportTo(pos.x, pos.y, pos.z);
        GsBeweging.zet(p, t);
    }

    private static void ruim(Riool r, List<ServerPlayer> ps) {
        if (r.koning != null) {
            r.koning.ruimOp((ServerLevel) r.koning.level());
            r.koning.discard();
        }
        for (ServerPlayer p : ps) {
            GsTick.vergeet(p.getUUID());
            p.discard();
        }
        Rattenkoning.zaad = -1;
    }

    /** One game tick for everybody, in the server's order. */
    private static void tik(ServerLevel level, Riool r, List<ServerPlayer> ps, long t) {
        List<ServerPlayer> binnen = new ArrayList<>();
        for (ServerPlayer p : ps) {
            GsGevechtTick.invoer(p, t);
            GsTick.tickSpeler(p);
            if (r.kamer.inRiool(GsTick.loper(p).tile)) {
                binnen.add(p);
            }
        }
        r.tick(level, binnen, t);
    }

    /** Ticks until the king starts an attack (or the limit): its start tick, -1 = none. */
    private static long totAanval(ServerLevel level, Riool r, List<ServerPlayer> ps, long[] t, int max) {
        for (int i = 0; i < max; i++) {
            tik(level, r, ps, ++t[0]);
            Rattenkoning k = r.koning;
            if (k != null && k.aanloop != null && k.aanloopStart == t[0]) {
                return t[0];
            }
        }
        return -1;
    }

    /** Sets his Levenspunten to this percentage, then lets the phase change happen. */
    private static void procent(Rattenkoning k, int pct) {
        k.hp = k.max * pct / 100;
    }

    private static void wachtVrij(ServerLevel level, Riool r, List<ServerPlayer> ps, long[] t) {
        for (int i = 0; i < 8 && r.koning.aanloop != null; i++) {
            tik(level, r, ps, ++t[0]);
        }
    }

    @GuhTest(template = "empty", batch = "gs_riool_patroon", timeoutTicks = 200)
    public static void aanvalPatroon(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        Riool r = opzet(h);
        ServerPlayer p = speler(h, r, 0, 49);
        List<ServerPlayer> ps = List.of(p);
        try {
            GsGebeden.zetVoorTest(p, GsGebeden.Gebed.SCHERM_KLAPPEN, true);
            long[] t = {100};
            tik(level, r, ps, t[0]);
            Rattenkoning k = r.koning;
            h.assertTrue(k != null && k.doen == Rattenkoning.Doen.VECHT, "the king wakes when a guh comes in");
            h.assertTrue(k.naast(GsTick.loper(p).tile), "the guh stands next to his 3x3");
            List<Soort> lied = new ArrayList<>();
            long vorige = -1;
            for (int i = 0; i < 5; i++) {
                long s = totAanval(level, r, ps, t, 12);
                h.assertTrue(s > 0, "attack " + i + " starts");
                if (vorige > 0) {
                    h.assertTrue(s - vorige == 4, "phase 1: 4 ticks between attacks, not " + (s - vorige));
                }
                vorige = s;
                lied.add(k.aanloop);
                if (k.aanloop.melee()) {
                    h.assertTrue(k.treffers.stream().anyMatch(tr -> tr.tick() == s + 1 && tr.type().melee()), "a bite hits 1 tick after its start");
                }
            }
            h.assertTrue(lied.equals(List.of(Soort.BIJT, Soort.BIJT, Soort.STAART, Soort.BIJT, Soort.STENEN)), "phase 1 bar: " + lied);
            // phase 2: below 80 %, cheese (taken away at once), then magic / ranged
            wachtVrij(level, r, ps, t);
            procent(k, 79);
            tik(level, r, ps, ++t[0]);
            h.assertTrue(k.fase == 2 && k.doen == Rattenkoning.Doen.REN && k.kaas != null, "80 %: phase 2, cheese thrown, he goes for it");
            k.kaas.discard();
            lied.clear();
            vorige = -1;
            for (int i = 0; i < 5; i++) {
                long s = totAanval(level, r, ps, t, 14);
                h.assertTrue(s > 0, "phase 2 attack " + i + " starts");
                if (vorige > 0) {
                    h.assertTrue(s - vorige == 4, "phase 2: 4 ticks apart, not " + (s - vorige));
                }
                vorige = s;
                Soort a = k.aanloop;
                lied.add(a);
                if (a == Soort.MAGIE || a == Soort.BOOG) {
                    h.assertTrue(k.treffers.stream().noneMatch(tr -> tr.tick() <= s + 2 && !tr.type().melee()), "the ball is not out yet at the start");
                    tik(level, r, ps, ++t[0]);
                    tik(level, r, ps, ++t[0]);
                    h.assertTrue(k.treffers.stream().anyMatch(tr -> tr.tick() == s + 3 && tr.type() == a.type), a + " flies at +2 and hits at +3");
                }
            }
            h.assertTrue(lied.equals(List.of(Soort.MAGIE, Soort.BOOG, Soort.MAGIE, Soort.BOOG, Soort.STENEN)), "phase 2 bar: " + lied);
        } finally {
            ruim(r, ps);
        }
        h.succeed();
    }

    @GuhTest(template = "empty", batch = "gs_riool_gebed", timeoutTicks = 200)
    public static void gebedNulSchade(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        Riool r = opzet(h);
        ServerPlayer p = speler(h, r, 0, 49);
        List<ServerPlayer> ps = List.of(p);
        try {
            long[] t = {100};
            tik(level, r, ps, t[0]);
            Rattenkoning k = r.koning;
            int[] tellers = new int[4];   // blocked melee, unblocked melee with damage, blocked magic, wrong prayer with damage
            GsGebeden.zetVoorTest(p, GsGebeden.Gebed.SCHERM_KLAPPEN, true);
            for (int i = 0; i < 40; i++) {
                long nu = ++t[0];
                List<Rattenkoning.Treffer> nuRaak = k.treffers.stream().filter(tr -> tr.tick() == nu).toList();
                boolean steen = k.stenen.stream().anyMatch(s -> s.valt() == nu && s.tile().getX() == GsTick.loper(p).tile.getX()
                        && s.tile().getZ() == GsTick.loper(p).tile.getZ());
                int voor = GsGevecht.hp(p);
                if (i == 20) {
                    GsGebeden.zetVoorTest(p, GsGebeden.Gebed.SCHERM_KLAPPEN, false);
                }
                tik(level, r, ps, nu);
                int weg = voor - GsGevecht.hp(p);
                if (steen) {
                    weg -= Math.min(weg, Rattenkoning.STEEN_MAX);
                    continue;
                }
                for (Rattenkoning.Treffer tr : nuRaak) {
                    if (GsGebeden.beschermt(p, tr.type())) {
                        h.assertTrue(weg == 0, "protected from " + tr.type() + ": 0 damage, took " + weg);
                        tellers[0]++;
                    } else if (tr.schade() > 0) {
                        h.assertTrue(weg == tr.schade(), "unprotected: the rolled " + tr.schade() + ", took " + weg);
                        tellers[1]++;
                    }
                }
                GsGevecht.heel(p);
            }
            h.assertTrue(tellers[0] >= 3 && tellers[1] >= 1, "bites blocked " + tellers[0] + ", bites through " + tellers[1]);
            // phase 2: Scherm tegen Toverij blocks the green ball, not the fur ball
            wachtVrij(level, r, ps, t);
            procent(k, 79);
            tik(level, r, ps, ++t[0]);
            if (k.kaas != null) {
                k.kaas.discard();
            }
            GsGebeden.zetVoorTest(p, GsGebeden.Gebed.SCHERM_TOVERIJ, true);
            for (int i = 0; i < 40; i++) {
                long nu = ++t[0];
                List<Rattenkoning.Treffer> nuRaak = k.treffers.stream().filter(tr -> tr.tick() == nu).toList();
                boolean steen = k.stenen.stream().anyMatch(s -> s.valt() == nu);
                int voor = GsGevecht.hp(p);
                tik(level, r, ps, nu);
                int weg = voor - GsGevecht.hp(p);
                if (!steen) {
                    for (Rattenkoning.Treffer tr : nuRaak) {
                        if (tr.type() == GsAanvalType.MAGIE) {
                            h.assertTrue(weg == 0, "the green ball is blocked: took " + weg);
                            tellers[2]++;
                        } else if (tr.type() == GsAanvalType.BOOG && tr.schade() > 0) {
                            h.assertTrue(weg == tr.schade(), "the wrong prayer does not help against the fur ball: " + weg);
                            tellers[3]++;
                        }
                    }
                }
                GsGevecht.heel(p);
            }
            h.assertTrue(tellers[2] >= 2 && tellers[3] >= 1, "balls blocked " + tellers[2] + ", fur balls through " + tellers[3]);
        } finally {
            ruim(r, ps);
        }
        h.succeed();
    }

    @GuhTest(template = "empty", batch = "gs_riool_flick", timeoutTicks = 200)
    public static void flicken(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        Riool r = opzet(h);
        ServerPlayer p = speler(h, r, 0, 49);
        List<ServerPlayer> ps = List.of(p);
        try {
            long[] t = {100};
            tik(level, r, ps, t[0]);
            Rattenkoning k = r.koning;
            wachtVrij(level, r, ps, t);
            procent(k, 79);
            tik(level, r, ps, ++t[0]);
            if (k.kaas != null) {
                k.kaas.discard();
            }
            int punten = GsGebeden.punten(p);
            int gevlickt = 0, telaat = 0;
            int idx = GsGebeden.Gebed.SCHERM_TOVERIJ.ordinal();
            for (int ronde = 0; ronde < 6 && (gevlickt < 2 || telaat < 1); ronde++) {
                long s = totAanval(level, r, ps, t, 14);
                h.assertTrue(s > 0, "an attack starts");
                if (k.aanloop != Soort.MAGIE) {
                    continue;
                }
                long raak = s + 3;
                boolean laat = gevlickt >= 2;
                while (t[0] < raak - 1) {
                    tik(level, r, ps, ++t[0]);
                }
                Rattenkoning.Treffer tr = k.treffers.stream().filter(x -> x.tick() == raak).findFirst().orElse(null);
                h.assertTrue(tr != null, "the ball is on its way");
                if (!laat) {
                    GsGevechtTick.voegToe(p, "gebed", idx, 0);   // (clicked during the tick before: worked off in the hit tick's phase 1)
                }
                int voor = GsGevecht.hp(p);
                tik(level, r, ps, ++t[0]);   // the hit tick
                int weg = voor - GsGevecht.hp(p);
                GsGevechtTick.voegToe(p, "gebed", idx, 0);   // (off again / late: on)
                tik(level, r, ps, ++t[0]);
                if (laat) {
                    GsGevechtTick.voegToe(p, "gebed", idx, 0);   // (off)
                }
                if (!laat) {
                    h.assertTrue(weg == 0, "flicked: 0 damage, took " + weg);
                    gevlickt++;
                } else if (tr.schade() > 0) {
                    h.assertTrue(weg == tr.schade(), "a tick late: the full " + tr.schade() + ", took " + weg);
                    telaat++;
                } else {
                    gevlickt = 2;   // (a miss: try the late flick again)
                }
                GsGevecht.heel(p);
            }
            tik(level, r, ps, ++t[0]);
            h.assertTrue(gevlickt >= 2 && telaat >= 1, "flicked " + gevlickt + ", late " + telaat);
            h.assertTrue(GsGebeden.punten(p) == punten, "flicking cost no prayer points: " + GsGebeden.punten(p) + " / " + punten);
        } finally {
            ruim(r, ps);
        }
        h.succeed();
    }

    @GuhTest(template = "empty", batch = "gs_riool_puin", timeoutTicks = 200)
    public static void puinOntwijkbaar(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        Riool r = opzet(h);
        ServerPlayer p = speler(h, r, 0, 49);
        List<ServerPlayer> ps = List.of(p);
        try {
            GsGebeden.zetVoorTest(p, GsGebeden.Gebed.SCHERM_KLAPPEN, true);
            long[] t = {100};
            tik(level, r, ps, t[0]);
            Rattenkoning k = r.koning;
            for (int ronde = 0; ronde < 2; ronde++) {
                long s;
                do {
                    s = totAanval(level, r, ps, t, 14);
                    h.assertTrue(s > 0, "attacks go on");
                } while (k.aanloop != Soort.STENEN);
                tik(level, r, ps, ++t[0]);
                h.assertTrue(k.stenen.isEmpty(), "no shadows before he lands");
                tik(level, r, ps, ++t[0]);
                BlockPos hier = GsTick.loper(p).tile;
                h.assertTrue(!k.stenen.isEmpty(), "he lands at +2: shadows");
                long valt = k.stenen.get(0).valt();
                h.assertTrue(valt - t[0] == 3, "phase 1: the stones fall 3 ticks after the shadows, not " + (valt - t[0]));
                h.assertTrue(k.stenen.stream().anyMatch(st -> st.tile().getX() == hier.getX() && st.tile().getZ() == hier.getZ()), "a shadow on your tile");
                BlockPos weg = null;
                for (int dx = -1; dx <= 1; dx++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        BlockPos q = hier.offset(dx, 0, dz);
                        boolean schaduw = k.stenen.stream().anyMatch(st -> st.tile().getX() == q.getX() && st.tile().getZ() == q.getZ());
                        h.assertTrue((dx == 0 && dz == 0) || !schaduw, "no shadow next to you");
                        if ((dx != 0 || dz != 0) && dx * dz == 0 && GsPad.stap(level, hier, dx, dz) != null && weg == null) {
                            weg = q;
                        }
                    }
                }
                h.assertTrue(weg != null, "a free step away");
                int voor = GsGevecht.hp(p);
                if (ronde == 0) {
                    GsTick.vervang(p, new GsActies.Loop(weg));   // (clicked on the shadow tick)
                }
                while (t[0] < valt) {
                    tik(level, r, ps, ++t[0]);
                }
                int verloren = voor - GsGevecht.hp(p);
                if (ronde == 0) {
                    h.assertTrue(verloren == 0, "stepped away: no stone, lost " + verloren);
                } else {
                    h.assertTrue(verloren >= Rattenkoning.STEEN_MIN && verloren <= Rattenkoning.STEEN_MAX, "stood still: a stone (typeless, through the prayer): " + verloren);
                }
                GsGevecht.heel(p);
                zet(p, r.kamer.tegel(0, 49));
            }
        } finally {
            ruim(r, ps);
        }
        h.succeed();
    }

    @GuhTest(template = "empty", batch = "gs_riool_fases", timeoutTicks = 400)
    public static void fasesKaasZwerm(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        Riool r = opzet(h);
        ServerPlayer p = speler(h, r, 0, 51);
        List<ServerPlayer> ps = List.of(p);
        try {
            GsSpelerData.van(p).rennen = true;
            GsGebeden.zetVoorTest(p, GsGebeden.Gebed.SCHERM_KLAPPEN, true);
            long[] t = {100};
            tik(level, r, ps, t[0]);
            Rattenkoning k = r.koning;
            // 80 %: the cheese, kicked away before he gets there
            wachtVrij(level, r, ps, t);
            procent(k, 79);
            int hp80 = k.hp;
            tik(level, r, ps, ++t[0]);
            h.assertTrue(k.fase == 2 && k.kaas != null && k.doen == Rattenkoning.Doen.REN, "80 %: cheese, he runs");
            Kaasbrok kaas = k.kaas;
            GsTick.vervang(p, new KaasActie(kaas, true));
            for (int i = 0; i < 10 && !kaas.isRemoved(); i++) {
                tik(level, r, ps, ++t[0]);
            }
            tik(level, r, ps, ++t[0]);
            h.assertTrue(kaas.isRemoved() && k.hp <= hp80 && k.doen != Rattenkoning.Doen.EET, "kicked away in time: no heal (" + k.hp + " / " + hp80 + ", "
                    + k.doen + ")");
            // 55 %: the cheese, left alone: 5 bites of 4 %
            zet(p, r.kamer.tegel(0, 51));
            wachtVrij(level, r, ps, t);
            procent(k, 54);
            int hp55 = k.hp;
            tik(level, r, ps, ++t[0]);
            h.assertTrue(k.kaas != null && k.doen == Rattenkoning.Doen.REN, "55 %: cheese again");
            Kaasbrok kaas2 = k.kaas;
            for (int i = 0; i < 30 && k.kaas != null; i++) {
                tik(level, r, ps, ++t[0]);
                if (k.doen == Rattenkoning.Doen.EET) {
                    h.assertTrue(kaas2.wordtGegeten, "while he eats nobody may take it");
                }
            }
            int heel = Kaasbrok.HAPPEN * (k.max * Rattenkoning.HEEL_PROCENT / 100);
            h.assertTrue(k.hp == hp55 + heel, "eaten: +" + heel + " (5 bites of 4 %): " + k.hp + " was " + hp55);
            // below 30 %: stamping, to the middle, the swarm
            wachtVrij(level, r, ps, t);
            procent(k, 29);
            tik(level, r, ps, ++t[0]);
            h.assertTrue(k.fase == 3 && k.doen == Rattenkoning.Doen.STAMP, "below 30 %: phase 3, stamping");
            for (int i = 0; i < 20 && (k.zwerm.isEmpty() || k.doen != Rattenkoning.Doen.VECHT); i++) {
                tik(level, r, ps, ++t[0]);
            }
            h.assertTrue(k.tile.equals(r.kamer.midden()), "he went to the middle");
            h.assertTrue(k.zwerm.size() == Rattenkoning.ZWERM, "a swarm of " + Rattenkoning.ZWERM + ": " + k.zwerm.size());
            long a = totAanval(level, r, ps, t, 10), b = totAanval(level, r, ps, t, 10);
            h.assertTrue(a > 0 && b - a == 3, "phase 3: every 3 ticks, not " + (b - a));
            // 15 %: a second swarm
            wachtVrij(level, r, ps, t);
            int voor = k.zwerm.size();
            procent(k, 14);
            for (int i = 0; i < 12 && k.zwerm.size() <= voor; i++) {
                tik(level, r, ps, ++t[0]);
            }
            h.assertTrue(k.zwerm.size() == voor + Rattenkoning.ZWERM, "15 %: a second swarm: " + k.zwerm.size());
        } finally {
            ruim(r, ps);
        }
        h.succeed();
    }

    @GuhTest(template = "empty", batch = "gs_riool_samen", timeoutTicks = 300)
    public static void samen(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        Riool r = opzet(h);
        ServerPlayer p = speler(h, r, 0, 51), q = speler(h, r, -4, 44);
        List<ServerPlayer> ps = List.of(p, q);
        try {
            long[] t = {100};
            tik(level, r, ps, t[0]);
            Rattenkoning k = r.koning;
            h.assertTrue(k.max == Rattenkoning.BASIS_HP + Rattenkoning.EXTRA_HP && k.hp == k.max, "two guhs: " + k.hp + "/" + k.max);
            wachtVrij(level, r, ps, t);
            k.kaas80 = k.kaas55 = true;
            procent(k, 29);
            for (int i = 0; i < 20 && k.zwerm.isEmpty(); i++) {
                tik(level, r, ps, ++t[0]);
            }
            h.assertTrue(k.zwerm.size() == Rattenkoning.ZWERM + Rattenkoning.ZWERM_EXTRA, "two guhs: a swarm of 8: " + k.zwerm.size());
        } finally {
            ruim(r, ps);
        }
        h.succeed();
    }

    @GuhTest(template = "empty", batch = "gs_riool_route", timeoutTicks = 200)
    public static void routeHalveStapjes(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos o = h.absolutePos(new BlockPos(0, 12, 0));
        RioolBouw.bouw(level, o);
        RioolKamer k = new RioolKamer(o);
        h.assertTrue(GsPad.staanbaar(level, k.ingang()), "the entrance tile is walkable");
        List<BlockPos> pad = GsPad.zoek(level, k.ingang(), k::vloer, k.midden());
        h.assertTrue(pad != null && !pad.isEmpty() && k.vloer(pad.get(pad.size() - 1)), "on foot from the entrance into the throne room");
        BlockPos vorige = k.ingang();
        double laagste = 9, hoogste = -9;
        for (BlockPos stap : pad) {
            double d = GsPad.standY(level, stap) - GsPad.standY(level, vorige);
            h.assertTrue(Math.abs(d) <= 0.5 + 1e-6, "half steps only: " + vorige.toShortString() + " -> " + stap.toShortString() + " = " + d);
            laagste = Math.min(laagste, d);
            hoogste = Math.max(hoogste, d);
            vorige = stap;
        }
        h.assertTrue(laagste < -0.4, "the route does go down (by half steps): " + laagste);
        for (int dz = 8; dz <= 25; dz++) {
            h.assertTrue(!GsPad.staanbaar(level, o.offset(0, 1, dz)) || dz == 11 || dz == 17 || dz == 23, "the stream is not walkable at " + dz);
        }
        h.succeed();
    }
}
