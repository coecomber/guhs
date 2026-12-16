package nl.juiced.guhs.feature.guhscape.baas;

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
import nl.juiced.guhs.feature.guhscape.gevecht.GsGevechtTick;
import nl.juiced.guhs.feature.guhscape.gevecht.GsSchade;
import nl.juiced.guhs.feature.guhscape.inv.GsInventaris;
import nl.juiced.guhs.feature.guhscape.kern.GsBeweging;
import nl.juiced.guhs.feature.guhscape.kern.GsSpelerData;
import nl.juiced.guhs.feature.guhscape.kern.GsTick;
import nl.juiced.guhs.feature.guhscape.mob.GsGevecht;
import nl.juiced.guhs.feature.guhscape.skill.GsSkill;
import nl.juiced.guhs.feature.guhscape.skill.GsSkills;
import nl.juiced.guhs.feature.guhscape.skill.GsXp;
import nl.juiced.guhs.feature.guhscape.skill.dorp.DorpBezig;
import nl.juiced.guhs.gametest.GuhMockPlayer;
import nl.juiced.guhs.gametest.GuhTest;

/**
 * Game tests of the golf 4 bosses (run with {@code -Pgt=BaasGameTests}), one per boss for its core mechanic. The test server has no
 * Guhscape dimension, so each arena is built next to the test and the tests drive the game ticks themselves in the server's order
 * (prayer clicks, the player's queue, then the boss). Every test has its own batch (the arenas must not overlap).
 * <ul>
 *   <li>{@link #takkenkroonGebed}: the club with Scherm tegen Klappen = 0, without = the rolled damage, the rock with Scherm tegen
 *   Pijlen = 0; next to him always the club, far away a rock (whatever you pray) and then he comes to you; a push moves you 2
 *   tiles and knocks you down.</li>
 *   <li>{@link #spierbalSpecial}: the head butt with Scherm tegen Klappen = 0; the hoof slam and the charge hurt through it; one step
 *   out of the marked tiles = nothing.</li>
 *   <li>{@link #mosmoekeStekjes}: below 75 % three Stekjes; while they live she takes nothing; a sword leaves a Stekje on 1, pruning
 *   finishes it; all pruned: she can be hurt again.</li>
 *   <li>{@link #baronHerstel}: he heals 1 per 5 ticks; garlic: 10 damage and no more healing; at 0 he heals back to full instead of
 *   dying; staked while he lies there: dead, and the loot.</li>
 * </ul>
 */
public class BaasGameTests {
    private static Bazen opzet(GameTestHelper h, String id) {
        BaasArena a = Bazen.arena(id, h.absolutePos(new BlockPos(0, 8, 0)));
        BaasBouw.bouw(h.getLevel(), a);
        GsSchade.rnd = RandomSource.create(5);
        return new Bazen(Bazen.SOORTEN.get(id), a, true);
    }

    private static ServerPlayer speler(GameTestHelper h, Bazen z, BlockPos t) {
        ServerPlayer p = GuhMockPlayer.of(h);
        GsSkills.zetXp(p, GsSkill.LEVENSPUNTEN, GsXp.xpVoor(99));
        GsSkills.zetXp(p, GsSkill.GEBED, GsXp.xpVoor(99));
        GsSkills.zetXp(p, GsSkill.VERDEDIGING, GsXp.xpVoor(1));
        GsSpelerData.van(p).hp = -1;
        GsGevechtData.van(p).gebedPunten = -1;
        zet(p, t);
        return p;
    }

    private static void zet(ServerPlayer p, BlockPos t) {
        GsTick.stop(p);
        var pos = GsBeweging.stand(p.level(), t);
        p.teleportTo(pos.x, pos.y, pos.z);
        GsBeweging.zet(p, t);
    }

    private static void ruim(Bazen z, List<ServerPlayer> ps) {
        if (z.baas != null) {
            z.baas.ruimOp((ServerLevel) z.baas.level());
            z.baas.discard();
        }
        for (ServerPlayer p : ps) {
            GsTick.vergeet(p.getUUID());
            DorpBezig.vrij(p);
            p.discard();
        }
        Takkenkroon.duwTest = null;
        Spierbal.specialTest = null;
        Mosmoeke.roepTest = null;
    }

    /** One game tick for everybody, in the server's order. */
    private static void tik(ServerLevel level, Bazen z, List<ServerPlayer> ps, long t) {
        List<ServerPlayer> binnen = new ArrayList<>();
        for (ServerPlayer p : ps) {
            GsGevechtTick.invoer(p, t);
            GsTick.tickSpeler(p);
            if (z.arena.inArena(GsTick.loper(p).tile)) {
                binnen.add(p);
            }
        }
        z.tick(level, binnen, t);
    }

    /** Ticks until the boss starts an attack (its key), or null within {@code max}. */
    private static String totAanval(ServerLevel level, Bazen z, List<ServerPlayer> ps, long[] t, int max) {
        for (int i = 0; i < max; i++) {
            tik(level, z, ps, ++t[0]);
            GsBaas b = z.baas;
            if (b != null && b.aanloop != null && b.aanloopStart == t[0]) {
                return b.aanloop;
            }
        }
        return null;
    }

    /** Wakes the boss and waits for the end of its intro. */
    private static GsBaas wakker(GameTestHelper h, ServerLevel level, Bazen z, List<ServerPlayer> ps, long[] t) {
        tik(level, z, ps, t[0]);
        GsBaas b = z.baas;
        h.assertTrue(b != null && b.wakker, "the boss wakes when a guh comes in");
        while (t[0] < b.introTot) {
            tik(level, z, ps, ++t[0]);
        }
        return b;
    }

    // =====================================================================================================================

    @GuhTest(template = "empty", batch = "gs_baas_takkenkroon", timeoutTicks = 200)
    public static void takkenkroonGebed(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        Bazen z = opzet(h, "takkenkroon");
        BlockPos m = z.arena.midden();
        // his 2 x 2 is (m.x-1 .. m.x, m.z-1 .. m.z): straight south of it is a melee spot
        ServerPlayer p = speler(h, z, m.offset(0, 0, 1));
        List<ServerPlayer> ps = List.of(p);
        try {
            Takkenkroon.duwTest = false;
            long[] t = {100};
            Takkenkroon k = (Takkenkroon) wakker(h, level, z, ps, t);
            h.assertTrue(k.naast(GsTick.loper(p).tile), "the guh stands next to his 2x2");
            int[] tel = new int[3];   // club blocked, club through, rock blocked
            for (int ronde = 0; ronde < 12 && (tel[0] < 2 || tel[1] < 1 || tel[2] < 1); ronde++) {
                boolean kei = ronde % 3 == 2;
                boolean gebed = ronde % 3 != 1;
                GsGebeden.zetVoorTest(p, GsGebeden.Gebed.SCHERM_KLAPPEN, !kei && gebed);
                GsGebeden.zetVoorTest(p, GsGebeden.Gebed.SCHERM_PIJLEN, kei);
                k.dwing = kei ? "kei" : "knots";
                String s = totAanval(level, z, ps, t, 10);
                h.assertTrue((kei ? "kei" : "knots").equals(s), "forced attack " + s);
                long raak = k.aanloopRaak;
                h.assertTrue(raak == t[0] + (kei ? 3 : 2), "the club hits at +2, the rock at +3");
                while (t[0] < raak - 1) {
                    tik(level, z, ps, ++t[0]);
                }
                GsBaas.Treffer tr = k.treffers.stream().filter(x -> x.tick() == raak).findFirst().orElse(null);
                h.assertTrue(tr != null && tr.type() == (kei ? GsAanvalType.BOOG : GsAanvalType.PLET), "the hit is on its way");
                int voor = GsGevecht.hp(p);
                tik(level, z, ps, ++t[0]);
                int weg = voor - GsGevecht.hp(p);
                if (kei) {
                    h.assertTrue(weg == 0, "Scherm tegen Pijlen against the rock: 0, took " + weg);
                    tel[2]++;
                } else if (gebed) {
                    h.assertTrue(weg == 0, "Scherm tegen Klappen against the club: 0, took " + weg);
                    tel[0]++;
                } else if (tr.schade() > 0) {
                    h.assertTrue(weg == tr.schade(), "without a prayer the rolled " + tr.schade() + " comes through, took " + weg);
                    tel[1]++;
                }
                GsGevecht.heel(p);
            }
            h.assertTrue(tel[0] >= 2 && tel[1] >= 1 && tel[2] >= 1, "blocked clubs " + tel[0] + ", clubs through " + tel[1] + ", rocks blocked " + tel[2]);
            // his choice: next to him the club, further away a rock, whatever you pray
            boolean[][] gebeden = {{false, false}, {true, false}, {false, true}, {true, true}};
            for (boolean[] g : gebeden) {
                GsGebeden.zetVoorTest(p, GsGebeden.Gebed.SCHERM_KLAPPEN, g[0]);
                GsGebeden.zetVoorTest(p, GsGebeden.Gebed.SCHERM_PIJLEN, g[1]);
                for (int i = 0; i < 50; i++) {
                    h.assertTrue("knots".equals(k.kies(p, true)), "next to him always the club (prayer " + g[0] + "/" + g[1] + ")");
                    h.assertTrue("kei".equals(k.kies(p, false)), "far away always a rock (prayer " + g[0] + "/" + g[1] + ")");
                }
            }
            GsGebeden.zetVoorTest(p, GsGebeden.Gebed.SCHERM_KLAPPEN, false);
            GsGebeden.zetVoorTest(p, GsGebeden.Gebed.SCHERM_PIJLEN, false);
            // a push: 2 tiles straight away, knocked down
            BlockPos van = GsTick.loper(p).tile;
            Takkenkroon.duwTest = true;
            k.duw(level, p);
            BlockPos na = GsTick.loper(p).tile;
            h.assertTrue(na.getZ() - van.getZ() == 2 && na.getX() == van.getX() && DorpBezig.bezig(p), "pushed 2 tiles back and knocked down: " + van + " -> " + na);
            Takkenkroon.duwTest = false;
            DorpBezig.vrij(p);
            GsGevecht.heel(p);
            // further away he throws rocks and after a few ticks he walks to you
            zet(p, m.offset(0, 0, 4));
            h.assertTrue(!k.naast(GsTick.loper(p).tile), "the guh stands away from him");
            String eerst = totAanval(level, z, ps, t, 12);
            h.assertTrue("kei".equals(eerst), "from a distance: a rock, got " + eerst);
            for (int i = 0; i < 24 && !k.naast(GsTick.loper(p).tile); i++) {
                tik(level, z, ps, ++t[0]);
            }
            h.assertTrue(k.naast(GsTick.loper(p).tile), "after a few ticks he came to the guh");
            String dichtbij = totAanval(level, z, ps, t, 12);
            h.assertTrue("knots".equals(dichtbij), "next to him: the club, got " + dichtbij);
        } finally {
            ruim(z, ps);
        }
        h.succeed();
    }

    @GuhTest(template = "empty", batch = "gs_baas_spierbal", timeoutTicks = 200)
    public static void spierbalSpecial(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        Bazen z = opzet(h, "spierbal");
        BlockPos m = z.arena.midden();
        ServerPlayer p = speler(h, z, m.offset(0, 0, 2));
        List<ServerPlayer> ps = List.of(p);
        try {
            long[] t = {100};
            Spierbal k = (Spierbal) wakker(h, level, z, ps, t);
            GsGebeden.zetVoorTest(p, GsGebeden.Gebed.SCHERM_KLAPPEN, true);
            h.assertTrue(k.naast(GsTick.loper(p).tile), "the guh stands next to his 3x3");
            // head butts: blocked by the prayer
            int kop = 0;
            for (int i = 0; i < 3; i++) {
                k.dwing = "kop";
                String s = totAanval(level, z, ps, t, 10);
                h.assertTrue("kop".equals(s), "a head butt starts: " + s);
                int voor = GsGevecht.hp(p);
                while (t[0] < k.aanloopRaak) {
                    tik(level, z, ps, ++t[0]);
                }
                h.assertTrue(GsGevecht.hp(p) == voor, "Scherm tegen Klappen against the head butt: 0");
                kop++;
            }
            // the hoof slam: on your tile, through the prayer
            zet(p, m.offset(0, 0, 3));
            k.dwing = "slam";
            String s = totAanval(level, z, ps, t, 10);
            h.assertTrue("slam".equals(s), "the slam starts: " + s);
            BlockPos hier = GsTick.loper(p).tile;
            h.assertTrue(k.vlakken.stream().anyMatch(v -> v.tile().getX() == hier.getX() && v.tile().getZ() == hier.getZ() && v.valt() == t[0] + 4),
                    "your tile is marked, it falls at +4");
            int voor = GsGevecht.hp(p);
            long val = k.aanloopRaak;   // (fixed: a next slam may start in the landing tick)
            while (t[0] < val) {
                tik(level, z, ps, ++t[0]);
            }
            int weg = voor - GsGevecht.hp(p);
            h.assertTrue(weg > 0 && weg <= Spierbal.specialMax(p), "the slam goes through Scherm tegen Klappen: " + weg);
            GsGevecht.heel(p);
            // the next slam: one step out of the marked tiles = nothing
            k.dwing = "slam";
            for (int i = 0; i < 12 && !(k.aanloop != null && "slam".equals(k.aanloop) && k.aanloopStart == t[0]); i++) {
                tik(level, z, ps, ++t[0]);
            }
            h.assertTrue("slam".equals(k.aanloop), "a second slam");
            BlockPos veilig = null;
            for (int[] d : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {1, 1}, {-1, 1}}) {
                BlockPos q = GsTick.loper(p).tile.offset(d[0], 0, d[1]);
                if (z.arena.vloer(q) && !k.onder(q) && k.vlakken.stream().noneMatch(v -> v.tile().getX() == q.getX() && v.tile().getZ() == q.getZ())) {
                    veilig = q;
                    break;
                }
            }
            h.assertTrue(veilig != null, "there is a free tile next to you");
            zet(p, veilig);
            voor = GsGevecht.hp(p);
            long val2 = k.aanloopRaak;
            while (t[0] < val2) {
                tik(level, z, ps, ++t[0]);
            }
            h.assertTrue(GsGevecht.hp(p) == voor, "stepped out of the slam: nothing");
            // the charge: the lane in front of him, through the prayer
            for (int i = 0; i < 20 && (k.aanloop != null || !k.vlakken.isEmpty()); i++) {
                tik(level, z, ps, ++t[0]);
            }
            k.zetOp(m);   // (from the middle: a full lane of 4 to the south)
            BlockPos mm = k.tile;
            zet(p, mm.offset(0, 0, 3));
            GsGevecht.heel(p);
            k.dwing = "charge";
            s = totAanval(level, z, ps, t, 12);
            h.assertTrue("charge".equals(s), "the charge starts: " + s);
            BlockPos daar = GsTick.loper(p).tile;
            h.assertTrue(k.vlakken.stream().anyMatch(v -> v.tile().getX() == daar.getX() && v.tile().getZ() == daar.getZ()), "you stand in the marked lane");
            voor = GsGevecht.hp(p);
            while (t[0] < k.aanloopStart + 3) {
                tik(level, z, ps, ++t[0]);
            }
            weg = voor - GsGevecht.hp(p);
            h.assertTrue(weg > 0, "the charge goes through the prayer: " + weg);
            h.assertTrue(!k.tile.equals(mm), "he stormed forward");
        } finally {
            ruim(z, ps);
        }
        h.succeed();
    }

    @GuhTest(template = "empty", batch = "gs_baas_mosmoeke", timeoutTicks = 200)
    public static void mosmoekeStekjes(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        Bazen z = opzet(h, "mosmoeke");
        BlockPos m = z.arena.midden();
        ServerPlayer p = speler(h, z, m.offset(0, 0, 4));
        List<ServerPlayer> ps = List.of(p);
        try {
            long[] t = {100};
            Mosmoeke k = (Mosmoeke) wakker(h, level, z, ps, t);
            Mosmoeke.roepTest = false;
            h.assertTrue(k.gsDemp(20) == 20 && !k.beschermd(), "at full health: no Stekjes, hits come through");
            k.hp = k.max * 70 / 100;
            Mosmoeke.roepTest = true;
            for (int i = 0; i < 12 && k.stekjes.isEmpty(); i++) {
                tik(level, z, ps, ++t[0]);
            }
            h.assertTrue(k.stekjes.size() == Mosmoeke.STEKJES, "below 75 %: three Stekjes, got " + k.stekjes.size());
            Mosmoeke.roepTest = false;
            h.assertTrue(k.beschermd() && k.gsDemp(20) == 0, "protected while they live");
            int voor = k.hp;
            k.gsZetHp(k.hp - 20);
            h.assertTrue(k.hp == voor, "nothing comes through");
            // a sword does not prune a Stekje: it stays on 1
            Stekje een = k.stekjes.get(0);
            een.gsZetHp(0);
            een.gsGeraakt(p, 12);
            h.assertTrue(een.gsHp() == 1 && een.gsBrein().levend(), "a sword leaves it on 1: " + een.gsHp());
            // pruning (a shear in the bag) finishes them
            GsInventaris.voegToe(p, new ItemStack(Bazen.item("guhs:gs_snoeischaar")));
            h.assertTrue(Stekje.kanSnoeien(p), "with a shear you can prune");
            for (Stekje st : new ArrayList<>(k.stekjes)) {
                new BaasActie(st, "baas_snoei").doe(p);
                h.assertTrue(!st.gsBrein().levend(), "pruned");
            }
            for (int i = 0; i < 2; i++) {
                tik(level, z, ps, ++t[0]);
            }
            h.assertTrue(!k.beschermd() && k.gsDemp(20) == 20, "all pruned: she can be hurt again");
            voor = k.hp;
            k.gsZetHp(k.hp - 20);
            h.assertTrue(k.hp == voor - 20, "the hit comes through");
            // and a real attack by the guh lands again after the pruning
            GsSkills.zetXp(p, GsSkill.AANVALLEN, GsXp.xpVoor(99));
            GsSkills.zetXp(p, GsSkill.KRACHT, GsXp.xpVoor(99));
            zet(p, m.offset(0, 0, 2));
            voor = k.hp;
            nl.juiced.guhs.feature.guhscape.gevecht.GsSpelerAanval.klik(p, k);
            for (int i = 0; i < 80 && k.hp == voor; i++) {
                GsGevecht.heel(p);
                tik(level, z, ps, ++t[0]);
                // (the server clock stands still inside a test: land the guh's swing now and let it swing again)
                nl.juiced.guhs.feature.guhscape.gevecht.GsTreffers.landen(level, GsTick.nu() + 100);
                GsTick.loper(p).aanvalKlaar = 0;
            }
            h.assertTrue(k.hp < voor, "after the pruning the guh's own attacks hurt her again: " + voor + " -> " + k.hp);
        } finally {
            ruim(z, ps);
        }
        h.succeed();
    }

    @GuhTest(template = "empty", batch = "gs_baas_baron", timeoutTicks = 200)
    public static void baronHerstel(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        Bazen z = opzet(h, "baron_bloedworst");
        BlockPos m = z.arena.midden();
        ServerPlayer p = speler(h, z, m.offset(0, 0, 1));
        List<ServerPlayer> ps = List.of(p);
        try {
            long[] t = {100};
            BaronBloedworst k = (BaronBloedworst) wakker(h, level, z, ps, t);
            GsGebeden.zetVoorTest(p, GsGebeden.Gebed.SCHERM_KLAPPEN, true);
            // he heals 1 per 5 ticks
            k.hp = 20;
            for (int i = 0; i < 10; i++) {
                tik(level, z, ps, ++t[0]);
            }
            h.assertTrue(k.hp == 22, "20 x faster than normal: +2 in 10 ticks, now " + k.hp);
            // garlic: 10 damage, weakened, no more healing
            GsInventaris.voegToe(p, new ItemStack(Bazen.item("guhs:gs_knoflookteen")));
            new BaasActie(k, "baas_knoflook").doe(p);
            h.assertTrue(k.verzwakt && k.hp == 12 && Bazen.aantal(p, "guhs:gs_knoflookteen") == 0, "garlic: 10 damage, weakened, used up; hp " + k.hp);
            for (int i = 0; i < 10; i++) {
                tik(level, z, ps, ++t[0]);
            }
            h.assertTrue(k.hp == 12, "weakened: no healing, now " + k.hp);
            // at 0 he does not die: he heals back to full
            k.gsZetHp(0);
            k.gsDood(p);
            h.assertTrue(k.herstelt && !k.dood && !k.gsAanvalbaar(p), "at 0 he sinks down to heal");
            for (int i = 0; i < 30 && k.herstelt; i++) {
                tik(level, z, ps, ++t[0]);
            }
            h.assertTrue(!k.herstelt && k.hp == k.max && !k.dood, "without a stake: back to full (" + k.hp + ")");
            // again to 0, now staked
            k.gsZetHp(0);
            k.gsDood(p);
            GsInventaris.voegToe(p, new ItemStack(Bazen.item("guhs:gs_houten_staak")));
            GsInventaris.voegToe(p, new ItemStack(Bazen.item("guhs:gs_hamer")));
            tik(level, z, ps, ++t[0]);
            new BaasActie(k, "baas_staak").doe(p);
            h.assertTrue(k.dood, "staked while he lies there: dead");
            h.assertTrue(Bazen.aantal(p, "guhs:gs_houten_staak") == 0 && Bazen.aantal(p, "guhs:gs_hamer") == 1, "the stake is used up, the hammer stays");
            for (int i = 0; i < 8 && !k.isRemoved(); i++) {
                tik(level, z, ps, ++t[0]);
            }
            h.assertTrue(k.isRemoved(), "after the death animation he is gone (the loot dropped)");
            int worst = level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(m).inflate(4),
                    e -> e.getItem().is(Bazen.item("guhs:gs_bloedworst"))).size();
            h.assertTrue(worst >= 1, "always a bloedworst");
        } finally {
            ruim(z, ps);
        }
        h.succeed();
    }
}
