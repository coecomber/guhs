package nl.juiced.guhs.feature.guhscape.baas2;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import nl.juiced.guhs.feature.guhscape.gevecht.GsAanvalType;
import nl.juiced.guhs.feature.guhscape.gevecht.GsGebeden;
import nl.juiced.guhs.feature.guhscape.gevecht.GsGevechtData;
import nl.juiced.guhs.feature.guhscape.gevecht.GsGevechtItems;
import nl.juiced.guhs.feature.guhscape.gevecht.GsGevechtTick;
import nl.juiced.guhs.feature.guhscape.gevecht.GsSchade;
import nl.juiced.guhs.feature.guhscape.gevecht.GsUitrusting;
import nl.juiced.guhs.feature.guhscape.gevecht.GsVak;
import nl.juiced.guhs.feature.guhscape.gevecht.GsWapenSoort;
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
 * Game tests of the bosses of bazenB (run with {@code -Pgt=Baas2GameTests}), one per boss for its core mechanic. The test server has no
 * Guhscape dimension, so each arena is built next to its test ({@link Baas2Bouw}, removed again afterwards) and the tests drive the game
 * ticks themselves in the server's order: phase 1 ({@link GsGevechtTick#invoer}), the player's queue ({@link GsTick#tickSpeler}), then
 * the arena ({@link Baas2#tick}). Every test has its own batch (the arenas are big).
 * <ul>
 *   <li>{@link #molOnderduiken}: a clod (ranged) lands at +3 and the right prayer makes it 0; at 75 % he digs in, can't be attacked, the
 *   trembling tiles show his new spot 6-8 ticks ahead, he heals under, comes up there and hits + throws aside a guh standing on it.</li>
 *   <li>{@link #zeevadsGolfEnGebed}: he waits under water and surfaces; the water jet with Scherm tegen Toverij = 0; a head-butt misses a guh
 *   who stepped out of reach; the tail wave hits the whole row 3 ticks after the start, through the prayers, and misses one step aside;
 *   66 %: down and up at another spot, phase 2.</li>
 *   <li>{@link #dutkrabSchuilen}: asleep he does nothing until poked; at 75 % he hides: a sword can't attack him and a hit glances off
 *   while he heals, a crush hit knocks him out of his shell.</li>
 *   <li>{@link #hatsjoerakSpecials}: poked awake; 6 ordinary attacks, then the cough syrup (pools never around the guh, half damage, a
 *   fire ball on your tile every tick); 6 more, then the sneeze: frozen, a Snotje lands far away, the dragon can't be hurt, one spell
 *   destroys it and you thaw; at 0 he sleeps again, full.</li>
 * </ul>
 */
public class Baas2GameTests {
    private static Baas2Arena opzet(GameTestHelper h, String id) {
        Baas2Arena a = new Baas2Arena(id, h.absolutePos(new BlockPos(0, 10, 0)), true);
        Baas2Bouw.bouw(h.getLevel(), a);
        GsSchade.rnd = RandomSource.create(11);
        return a;
    }

    private static ServerPlayer speler(GameTestHelper h, Baas2Arena a, int dx, int dz) {
        ServerPlayer p = GuhMockPlayer.of(h);
        GsSkills.zetXp(p, GsSkill.LEVENSPUNTEN, GsXp.xpVoor(99));
        GsSkills.zetXp(p, GsSkill.GEBED, GsXp.xpVoor(70));
        GsSkills.zetXp(p, GsSkill.VERDEDIGING, GsXp.xpVoor(1));
        GsSpelerData.van(p).hp = -1;
        GsGevechtData.van(p).gebedPunten = -1;
        zet(p, a.tegel(dx, dz));
        return p;
    }

    private static void zet(ServerPlayer p, BlockPos t) {
        GsTick.stop(p);
        var pos = GsBeweging.stand(p.level(), t);
        p.teleportTo(pos.x, pos.y, pos.z);
        GsBeweging.zet(p, t);
    }

    private static void ruim(GameTestHelper h, Baas2Arena a, List<ServerPlayer> ps) {
        if (a.baas != null) {
            a.baas.ruimOp(h.getLevel());
            a.baas.discard();
        }
        for (Dutkrab k : a.krabjes) {
            k.discard();
        }
        for (ServerPlayer p : ps) {
            GsTick.vergeet(p.getUUID());
            p.discard();
        }
        Baas2Bouw.sloop(h.getLevel(), a);
    }

    /** One game tick for everybody, in the server's order. */
    private static void tik(ServerLevel level, Baas2Arena a, List<ServerPlayer> ps, long t) {
        List<ServerPlayer> binnen = new ArrayList<>();
        for (ServerPlayer p : ps) {
            GsGevechtTick.invoer(p, t);
            GsTick.tickSpeler(p);
            if (a.inArena(GsTick.loper(p).tile)) {
                binnen.add(p);
            }
        }
        Baas2.tick(level, a, binnen, t);
    }

    private static void tikN(ServerLevel level, Baas2Arena a, List<ServerPlayer> ps, long[] t, int n) {
        for (int i = 0; i < n; i++) {
            tik(level, a, ps, ++t[0]);
        }
    }

    // =====================================================================================================================

    @GuhTest(template = "empty", batch = "gs_baas2_mol", timeoutTicks = 400)
    public static void molOnderduiken(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        Baas2Arena a = opzet(h, Baas2.MOL);
        ServerPlayer p = speler(h, a, 0, 4);
        List<ServerPlayer> ps = List.of(p);
        try {
            long[] t = {100};
            tik(level, a, ps, t[0]);
            Reuzenmol m = (Reuzenmol) a.baas;
            h.assertTrue(m != null && m.doen == Reuzenmol.Doen.VECHT, "the mole wakes when a guh comes in");
            // a clod: not next to him -> ranged; the right prayer at landing = 0
            GsGebeden.zetVoorTest(p, GsGebeden.Gebed.SCHERM_PIJLEN, true);
            m.dwing = "kluit";
            int voor = GsGevecht.hp(p);
            long start = -1;
            for (int i = 0; i < 8 && start < 0; i++) {
                tik(level, a, ps, ++t[0]);
                if (m.aanloop == Reuzenmol.Aanval.KLUIT && m.aanloopStart == t[0]) {
                    start = t[0];
                }
            }
            h.assertTrue(start > 0 && (m.toon() & Reuzenmol.KLUIT) != 0, "he scoops a clod (the bone shown)");
            tikN(level, a, ps, t, 2);
            final long s0 = start;
            h.assertTrue(m.treffers.stream().anyMatch(tr -> tr.tick() == s0 + 3 && tr.type() == GsAanvalType.BOOG), "the clod flies at +2, lands at +3");
            tikN(level, a, ps, t, 1);
            h.assertTrue(GsGevecht.hp(p) == voor, "Scherm tegen Pijlen: the clod does nothing (" + voor + " -> " + GsGevecht.hp(p) + ")");
            GsGebeden.zetVoorTest(p, GsGebeden.Gebed.SCHERM_PIJLEN, false);
            // 75 %: he digs in
            tikN(level, a, ps, t, 2);
            m.hp = m.max * 74 / 100;
            int laag = m.hp;
            for (int i = 0; i < 4 && m.doen != Reuzenmol.Doen.DUIK; i++) {   // (a wind-up still running finishes first)
                tik(level, a, ps, ++t[0]);
            }
            h.assertTrue(m.doen == Reuzenmol.Doen.DUIK && m.duik75 && !m.gsAanvalbaar(p), "74 %: he digs in and can't be attacked");
            BlockPos op = m.opPlek;
            h.assertTrue(op != null && !op.equals(m.tile), "a new spot");
            long ticksVooraf = m.opTick - t[0];
            h.assertTrue(ticksVooraf >= 6 && ticksVooraf <= 8, "the trembling shows 6-8 ticks ahead: " + ticksVooraf);
            h.assertTrue(m.tegels.containsKey(op) && m.tegels.get(op).tot() == m.opTick, "his new 3x3 trembles until he comes up");
            zet(p, op);   // (the guh walks right onto it)
            int hpSpeler = GsGevecht.hp(p);
            while (m.doen != Reuzenmol.Doen.OP && t[0] < 140) {
                tik(level, a, ps, ++t[0]);
            }
            h.assertTrue(m.tile.equals(op), "up on the trembling spot");
            h.assertTrue(m.hp > laag, "he healed under the floor: " + laag + " -> " + m.hp);
            int geraakt = hpSpeler - GsGevecht.hp(p);
            h.assertTrue(geraakt >= Reuzenmol.OP_MIN && geraakt <= Reuzenmol.OP_MAX, "standing on it: hit " + geraakt);
            h.assertTrue(!m.onder(GsTick.loper(p).tile), "and thrown off his 3x3");
            // two marks at once: one dive
            tikN(level, a, ps, t, 4);
            m.hp = m.max * 20 / 100;
            for (int i = 0; i < 4 && m.doen != Reuzenmol.Doen.DUIK; i++) {
                tik(level, a, ps, ++t[0]);
            }
            h.assertTrue(m.doen == Reuzenmol.Doen.DUIK && m.duik50 && m.duik25, "50 and 25 passed at once: one dive, both marks done");
        } finally {
            ruim(h, a, ps);
        }
        h.succeed();
    }

    @GuhTest(template = "empty", batch = "gs_baas2_zeevads", timeoutTicks = 400)
    public static void zeevadsGolfEnGebed(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        Baas2Arena a = opzet(h, Baas2.ZEEVADS);
        ServerPlayer p = speler(h, a, 0, -5);   // (the tip of the pier, next to his first spot)
        List<ServerPlayer> ps = List.of(p);
        try {
            long[] t = {100};
            tik(level, a, ps, t[0]);
            Zeevads z = (Zeevads) a.baas;
            h.assertTrue(z != null && z.doen == Zeevads.Doen.OP && z.plek == 0, "he surfaces when a guh steps onto the rocks");
            tikN(level, a, ps, t, 3);
            h.assertTrue(z.doen == Zeevads.Doen.VECHT && z.naast(GsTick.loper(p).tile), "fighting; the pier's tip is next to his head");
            // water jet with Scherm tegen Toverij: 0
            GsGebeden.zetVoorTest(p, GsGebeden.Gebed.SCHERM_TOVERIJ, true);
            z.dwing = "straal";
            while (z.aanloop != Zeevads.Aanval.STRAAL && t[0] < 140) {   // (a head-butt already winding up may still land first)
                tik(level, a, ps, ++t[0]);
            }
            int voor = GsGevecht.hp(p);
            StringBuilder log = new StringBuilder();
            for (int i = 0; i < 8 && (z.aanloop == null || z.aanloop == Zeevads.Aanval.STRAAL); i++) {   // (until his next attack starts)
                tik(level, a, ps, ++t[0]);
                log.append(' ').append(z.aanloop).append('/').append(GsGevecht.hp(p));
            }
            h.assertTrue(GsGevecht.hp(p) == voor, "Scherm tegen Toverij: the water jet does nothing (" + voor + ":" + log + ")");
            GsGebeden.zetVoorTest(p, GsGebeden.Gebed.SCHERM_TOVERIJ, false);
            // a head-butt: step out of reach during the wind-up = no hit
            tikN(level, a, ps, t, 6);
            z.dwing = "kopstoot";
            while (z.aanloop != Zeevads.Aanval.KOPSTOOT && t[0] < 160) {
                tik(level, a, ps, ++t[0]);
            }
            zet(p, a.tegel(0, 0));   // (4 tiles from his head: out of reach)
            voor = GsGevecht.hp(p);
            tikN(level, a, ps, t, 3);
            h.assertTrue(GsGevecht.hp(p) == voor, "stepped away during the wind-up: the head-butt misses");
            // the tail wave: the whole row, 3 ticks after the start, through the prayers
            GsGebeden.zetVoorTest(p, GsGebeden.Gebed.SCHERM_KLAPPEN, true);
            z.dwing = "golf";
            while (z.aanloop != Zeevads.Aanval.GOLF && t[0] < 200) {
                tik(level, a, ps, ++t[0]);
            }
            long s = z.aanloopStart;
            BlockPos pt = GsTick.loper(p).tile;
            h.assertTrue(z.tegels.containsKey(pt) && z.inslagen.stream().anyMatch(i -> i.tick() == s + 3), "his row is light blue, the wave comes at +3");
            voor = GsGevecht.hp(p);
            tikN(level, a, ps, t, 3);
            int d = voor - GsGevecht.hp(p);
            h.assertTrue(d >= Zeevads.GOLF_MIN && d <= Zeevads.GOLF_MAX, "standing in the row: hit through the prayer: " + d);
            GsGebeden.zetVoorTest(p, GsGebeden.Gebed.SCHERM_KLAPPEN, false);
            GsGevecht.heel(p);
            tikN(level, a, ps, t, 3);
            z.dwing = "golf";
            while (z.aanloop != Zeevads.Aanval.GOLF && t[0] < 240) {
                tik(level, a, ps, ++t[0]);
            }
            zet(p, a.tegel(0, 1));   // (one step out of the row)
            voor = GsGevecht.hp(p);
            tikN(level, a, ps, t, 3);
            h.assertTrue(GsGevecht.hp(p) == voor, "one step aside: the wave misses");
            // 66 %: down, up at another spot, phase 2
            tikN(level, a, ps, t, 2);
            z.hp = z.max * 65 / 100;
            for (int i = 0; i < 4 && z.doen != Zeevads.Doen.DUIK; i++) {
                tik(level, a, ps, ++t[0]);
            }
            h.assertTrue(z.doen == Zeevads.Doen.DUIK && !z.gsAanvalbaar(p) && z.fase == 2, "66 %: he dives, phase 2");
            tikN(level, a, ps, t, 3);
            h.assertTrue(z.doen == Zeevads.Doen.ONDER && z.plek != 0, "under water, at another spot: " + z.plek);
            tikN(level, a, ps, t, 3);
            h.assertTrue(z.doen == Zeevads.Doen.OP, "up again");
        } finally {
            ruim(h, a, ps);
        }
        h.succeed();
    }

    @GuhTest(template = "empty", batch = "gs_baas2_dutkrab", timeoutTicks = 400)
    public static void dutkrabSchuilen(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        Baas2Arena a = opzet(h, Baas2.DUTKRAB);
        ServerPlayer p = speler(h, a, 0, 1);   // (straight next to his 3x3)
        List<ServerPlayer> ps = List.of(p);
        try {
            long[] t = {100};
            tikN(level, a, ps, t, 6);
            Reuzendutkrab k = (Reuzendutkrab) a.baas;
            h.assertTrue(k != null && k.doen == Reuzendutkrab.Doen.SLAAP && k.treffers.isEmpty() && !k.gsAanvalbaar(p), "asleep: a rock that does nothing");
            GsTick.vervang(p, new Baas2.Por(k));
            tik(level, a, ps, ++t[0]);
            h.assertTrue(k.doen == Reuzendutkrab.Doen.ONTWAAK, "poked: he wakes up");
            tikN(level, a, ps, t, 6);
            h.assertTrue(k.doen == Reuzendutkrab.Doen.VECHT && k.treffers.size() + (k.aanloop != null ? 1 : 0) > 0 || k.volgende > t[0],
                    "awake and fighting");
            // a sword: stab / slash
            GsGevechtData d = GsGevechtData.van(p);
            d.zet(GsVak.WAPEN, new ItemStack(GsGevechtItems.get("gs_staal_zwaard")));
            d.stijl = stijl(p, false);
            // 75 %: into his shell
            while (k.aanloop != null && t[0] < 160) {
                tik(level, a, ps, ++t[0]);
            }
            k.hp = k.max * 74 / 100;
            for (int i = 0; i < 4 && k.doen != Reuzendutkrab.Doen.SCHUIL; i++) {
                tik(level, a, ps, ++t[0]);
            }
            h.assertTrue(k.doen == Reuzendutkrab.Doen.SCHUIL && k.schuil75, "74 %: he hides in his shell");
            h.assertTrue(!k.gsAanvalbaar(p) && k.gsEvenWachten(p), "a sword can't attack him now (you wait)");
            int hp = k.hp;
            tik(level, a, ps, ++t[0]);
            h.assertTrue(k.hp > hp, "he heals in his shell: " + hp + " -> " + k.hp);
            hp = k.hp;
            k.gsZetHp(k.hp - 12);   // (a sword hit still on its way when he hid)
            k.gsGeraakt(p, 12, GsUitrusting.stijl(p).soort());
            h.assertTrue(k.hp == hp && k.doen == Reuzendutkrab.Doen.SCHUIL, "it glances off his shell");
            // a mace in a crush style: knocks him out
            d.zet(GsVak.WAPEN, new ItemStack(GsGevechtItems.get("gs_staal_knots")));
            d.stijl = stijl(p, true);
            h.assertTrue(Reuzendutkrab.stomp(p) && k.gsAanvalbaar(p), "a crush weapon may attack him");
            k.gsZetHp(k.hp - 9);
            k.gsGeraakt(p, 9, GsUitrusting.stijl(p).soort());
            h.assertTrue(k.hp == hp - 9 && k.doen == Reuzendutkrab.Doen.VECHT, "tok! knocked out of his shell, the hit counts: " + k.hp);
        } finally {
            ruim(h, a, ps);
        }
        h.succeed();
    }

    /** The index of a style of the weapon in hand that is (not) crush. */
    private static int stijl(ServerPlayer p, boolean plet) {
        GsWapenSoort w = GsUitrusting.wapen(p);
        for (int i = 0; i < 4; i++) {
            if ((w.stijl(i).type() == GsAanvalType.PLET) == plet) {
                return i;
            }
        }
        return 0;
    }

    @GuhTest(template = "empty", batch = "gs_baas2_hatsjoerak", timeoutTicks = 600)
    public static void hatsjoerakSpecials(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        Baas2Arena a = opzet(h, Baas2.HATSJOERAK);
        ServerPlayer p = speler(h, a, 0, 2);
        List<ServerPlayer> ps = List.of(p);
        try {
            long[] t = {100};
            tikN(level, a, ps, t, 4);
            Hatsjoerak d = (Hatsjoerak) a.baas;
            h.assertTrue(d != null && d.doen == Hatsjoerak.Doen.SLAAP && !d.gsAanvalbaar(p), "asleep on his island");
            GsTick.vervang(p, new Baas2.Por(d));
            for (int i = 0; i < 8 && d.doen == Hatsjoerak.Doen.SLAAP; i++) {
                tik(level, a, ps, ++t[0]);
            }
            h.assertTrue(d.doen == Hatsjoerak.Doen.ONTWAAK, "poked awake");
            zet(p, a.tegel(0, 2));
            // 6 ordinary attacks, then the cough syrup
            int gewoon = 0;
            long laatste = -1;
            while (d.doen != Hatsjoerak.Doen.ZUUR && t[0] < 200) {
                tik(level, a, ps, ++t[0]);
                GsGevecht.heel(p);
                if (d.aanloop != null && d.aanloopStart == t[0] && laatste != t[0]) {
                    gewoon++;
                    laatste = t[0];
                }
            }
            h.assertTrue(d.doen == Hatsjoerak.Doen.ZUUR && gewoon == Hatsjoerak.GEWOON, "the cough syrup after " + gewoon + " ordinary attacks");
            BlockPos pt = GsTick.loper(p).tile;
            tikN(level, a, ps, t, 3);
            h.assertTrue(!d.plassen.isEmpty(), "pools of syrup");
            h.assertTrue(d.plassen.stream().noneMatch(q -> Math.max(Math.abs(q.getX() - pt.getX()), Math.abs(q.getZ() - pt.getZ())) <= 1),
                    "never on or right around the guh");
            int hp = d.hp;
            d.gsZetHp(d.hp - 40);
            h.assertTrue(d.hp == hp - 20, "half damage during the syrup: " + (hp - d.hp));
            tikN(level, a, ps, t, 2);
            h.assertTrue(d.houding() == Baas2Baas.SALVO && d.inslagen.stream().anyMatch(i -> i.vol().contains(GsTick.loper(p).tile)),
                    "the salvo: a fire ball on your tile every tick");
            int voor = GsGevecht.hp(p);
            tikN(level, a, ps, t, 2);
            h.assertTrue(GsGevecht.hp(p) < voor, "standing still in the salvo hurts");
            while (d.doen == Hatsjoerak.Doen.ZUUR && t[0] < 300) {
                tik(level, a, ps, ++t[0]);
                GsGevecht.heel(p);
            }
            h.assertTrue(d.plassen.isEmpty() && d.doen == Hatsjoerak.Doen.VECHT, "the syrup is gone after the salvo");
            // 6 more, then the sneeze
            while (d.doen != Hatsjoerak.Doen.NIES && t[0] < 420) {
                tik(level, a, ps, ++t[0]);
                GsGevecht.heel(p);
            }
            h.assertTrue(d.doen == Hatsjoerak.Doen.NIES, "then the sneeze");
            tikN(level, a, ps, t, 2);
            Snotje s = d.snotje;
            h.assertTrue(d.bevroren(p) && s != null, "HATSJOE: frozen, a Snotje");
            BlockPos st = s.tile, pt2 = GsTick.loper(p).tile;
            h.assertTrue(Math.max(Math.abs(st.getX() - pt2.getX()), Math.abs(st.getZ() - pt2.getZ())) >= 5, "it lands far away");
            hp = d.hp;
            d.gsZetHp(d.hp - 30);
            h.assertTrue(d.hp == hp && !d.gsAanvalbaar(p), "the dragon can't be hurt while it is out");
            tik(level, a, ps, ++t[0]);
            h.assertTrue(!s.tile.equals(st), "it hops toward the guh");
            s.gsZetHp(s.hp - 3);   // (one spell that lands)
            s.gsGeraakt(p, 3, GsWapenSoort.StijlSoort.SPREUK);
            if (s.gsHp() <= 0) {
                s.gsDood(p);
            }
            h.assertTrue(s.houding() == Snotje.DOOD, "one spell destroys it");
            tikN(level, a, ps, t, 3);
            h.assertTrue(d.doen == Hatsjoerak.Doen.VECHT && !d.bevroren(p), "the Snotje is gone: you thaw, the fight goes on");
            // at 0 he falls asleep again, full
            d.hp = 1;
            d.gsZetHp(0);
            d.gsDood(p);
            h.assertTrue(d.dood && d.houding() == Baas2Baas.DOOD, "dead: his sinking pose");
            tikN(level, a, ps, t, 6);
            h.assertTrue(!d.isRemoved() && d.doen == Hatsjoerak.Doen.SLAAP && d.hp == d.max && !d.dood, "asleep again, full: once more at once");
        } finally {
            ruim(h, a, ps);
        }
        h.succeed();
    }
}
