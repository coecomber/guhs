package nl.juiced.guhs.feature.guhscape.baas3;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import nl.juiced.guhs.feature.guhscape.gevecht.GsGebeden;
import nl.juiced.guhs.feature.guhscape.gevecht.GsGevechtData;
import nl.juiced.guhs.feature.guhscape.gevecht.GsGevechtTick;
import nl.juiced.guhs.feature.guhscape.gevecht.GsSchade;
import nl.juiced.guhs.feature.guhscape.gevecht.GsVak;
import nl.juiced.guhs.feature.guhscape.kern.GsBeweging;
import nl.juiced.guhs.feature.guhscape.kern.GsSpelerData;
import nl.juiced.guhs.feature.guhscape.kern.GsTick;
import nl.juiced.guhs.feature.guhscape.mob.GsGevecht;
import nl.juiced.guhs.feature.guhscape.skill.GsSkill;
import nl.juiced.guhs.feature.guhscape.skill.GsSkills;
import nl.juiced.guhs.feature.guhscape.skill.GsXp;
import nl.juiced.guhs.feature.guhscape.skill.dorp.DorpBezig;
import nl.juiced.guhs.feature.guhscape.wereld.lader.GsSpawnRegister;
import nl.juiced.guhs.gametest.GuhMockPlayer;
import nl.juiced.guhs.gametest.GuhTest;

/**
 * Game tests of pakket baas3 (run with {@code -Pgt=Baas3GameTests}), one per boss for its core mechanic. The test server has no
 * Guhscape dimension, so each arena is built next to the test and the tests drive the game ticks themselves in the server's order
 * (prayer clicks, the player's queue, then the boss). Every test has its own batch (the arenas must not overlap).
 * <ul>
 *   <li>{@link #mijnwormTril}: the head butt with Scherm tegen Klappen = 0; ore on the line stops his grit; the dive: 3 ticks down,
 *   2 ticks of trembling on a 4 x 4 with your tile on its rim and a free tile just outside; stay = 40 through the prayer and flung 3
 *   tiles; one step out = nothing; the ore rain marks your tile and leaves ore blocks; the register knows his ids.</li>
 *   <li>{@link #roetsnoetStraal}: fire with Scherm tegen Toverij = 0; the fire lane marks your tile, burns 15-25 through the prayer,
 *   keeps burning; two steps sideways = nothing; at 0 he falls ({@code eindval}).</li>
 *   <li>{@link #prutselVerbannen}: the claw with Scherm tegen Klappen = 0; the silver sword counts twice; at 0 he sags (no attacks,
 *   not attackable); "Verbannen" ends him and drops his horn.</li>
 * </ul>
 */
public class Baas3GameTests {
    private static Bazen3 opzet(GameTestHelper h, String id) {
        Baas3Arena a = Bazen3.arena(id, h.absolutePos(new BlockPos(0, 8, 0)));
        Baas3Bouw.bouw(h.getLevel(), a);
        GsSchade.rnd = RandomSource.create(5);
        return new Bazen3(Bazen3.SOORTEN.get(id), a, true);
    }

    private static ServerPlayer speler(GameTestHelper h, BlockPos t) {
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

    private static void ruim(Bazen3 z, List<ServerPlayer> ps) {
        if (z.baas != null) {
            z.baas.ruimOp((ServerLevel) z.baas.level());
            z.baas.discard();
        }
        for (ServerPlayer p : ps) {
            GsTick.vergeet(p.getUUID());
            DorpBezig.vrij(p);
            p.discard();
        }
        Mijnworm.echtTest = -1;
    }

    /** One game tick for everybody, in the server's order. */
    private static void tik(ServerLevel level, Bazen3 z, List<ServerPlayer> ps, long t) {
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
    private static String totAanval(ServerLevel level, Bazen3 z, List<ServerPlayer> ps, long[] t, int max) {
        for (int i = 0; i < max; i++) {
            tik(level, z, ps, ++t[0]);
            GsBaas3 b = z.baas;
            if (b != null && b.aanloop != null && b.aanloopStart == t[0]) {
                return b.aanloop;
            }
        }
        return null;
    }

    private static GsBaas3 wakker(GameTestHelper h, ServerLevel level, Bazen3 z, List<ServerPlayer> ps, long[] t) {
        tik(level, z, ps, t[0]);
        GsBaas3 b = z.baas;
        h.assertTrue(b != null && b.wakker, "the boss wakes when a guh comes in");
        while (t[0] < b.introTot) {
            tik(level, z, ps, ++t[0]);
        }
        return b;
    }

    private static void tot(ServerLevel level, Bazen3 z, List<ServerPlayer> ps, long[] t, long tick) {
        while (t[0] < tick) {
            tik(level, z, ps, ++t[0]);
        }
    }

    private static boolean zelfde(BlockPos a, BlockPos b) {
        return a.getX() == b.getX() && a.getZ() == b.getZ();
    }

    // =====================================================================================================================

    @GuhTest(template = "empty", batch = "gs_baas3_mijnworm", timeoutTicks = 200)
    public static void mijnwormTril(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        Bazen3 z = opzet(h, "mijnworm");
        BlockPos m = z.arena.midden();
        // his 4 x 4 is (m.x-2 .. m.x+1, m.z-2 .. m.z+1): straight south of it is a melee spot
        ServerPlayer p = speler(h, m.offset(0, 0, 2));
        List<ServerPlayer> ps = List.of(p);
        try {
            long[] t = {100};
            Mijnworm k = (Mijnworm) wakker(h, level, z, ps, t);
            h.assertTrue(k.naast(GsTick.loper(p).tile), "the guh stands next to his 4x4");
            // the head butt: blocked by Scherm tegen Klappen
            GsGebeden.zetVoorTest(p, GsGebeden.Gebed.SCHERM_KLAPPEN, true);
            k.dwing = "kop";
            h.assertTrue("kop".equals(totAanval(level, z, ps, t, 10)), "a head butt starts");
            h.assertTrue(k.aanloopRaak == t[0] + 2, "it hits at +2");
            int voor = GsGevecht.hp(p);
            tot(level, z, ps, t, k.aanloopRaak);
            h.assertTrue(GsGevecht.hp(p) == voor, "Scherm tegen Klappen against the head butt: 0");
            // ore on the line stops his grit
            zet(p, m.offset(0, 0, 5));
            BlockPos erts = new BlockPos(m.getX(), z.arena.voetY(), m.getZ() + 3);
            level.setBlock(erts, Blocks.GOLD_ORE.defaultBlockState(), Block.UPDATE_CLIENTS);
            k.ertsblokken.put(erts, t[0] + 100);
            h.assertTrue(erts.equals(k.ertsOpLijn(GsTick.loper(p).tile)), "the ore lies on the line");
            k.dwing = "spuug";
            h.assertTrue("spuug".equals(totAanval(level, z, ps, t, 10)), "grit starts");
            h.assertTrue(k.botZichtbaar(Mijnworm.BOT_GRUIS), "grit shows in his mouth");
            voor = GsGevecht.hp(p);
            tot(level, z, ps, t, k.aanloopRaak);
            h.assertTrue(k.laatsteGeblokt && GsGevecht.hp(p) == voor && !k.botZichtbaar(Mijnworm.BOT_GRUIS), "the ore stopped the grit");
            k.ertsblokken.put(erts, t[0]);   // (crumbles next tick)
            tik(level, z, ps, ++t[0]);
            h.assertTrue(level.getBlockState(erts).isAir() && k.ertsblokken.isEmpty(), "the ore crumbled");
            // the dive: stay on the trembling spot = 40 and flung
            GsGebeden.zetVoorTest(p, GsGebeden.Gebed.SCHERM_PIJLEN, true);
            zet(p, m.offset(0, 0, 4));
            for (int i = 0; i < 12 && k.aanloop != null; i++) {
                tik(level, z, ps, ++t[0]);
            }
            k.dwing = "duik";
            for (int i = 0; i < 10 && k.duik == 0; i++) {
                tik(level, z, ps, ++t[0]);
            }
            h.assertTrue(k.duik == 1 && k.verborgen() && !k.gsAanvalbaar(p) && !k.gsEvenWachten(p), "he dives: not attackable (an attack stops, you are not led off the spot)");
            long onder = t[0];
            tot(level, z, ps, t, onder + Mijnworm.DUIK_TICKS);
            h.assertTrue(k.duik == 2 && k.houding() == Mijnworm.ONDER && k.trilPlekken.size() == 1, "after 3 ticks the ground trembles on one spot");
            BlockPos pt = GsTick.loper(p).tile;
            BlockPos plek = k.echtePlek;
            h.assertTrue(plek != null && k.tile.equals(plek), "he moved under the spot");
            boolean inX = pt.getX() >= k.laag(plek.getX()) && pt.getX() <= k.hoog(plek.getX()), inZ = pt.getZ() >= k.laag(plek.getZ()) && pt.getZ() <= k.hoog(plek.getZ());
            boolean rand = pt.getX() == k.laag(plek.getX()) || pt.getX() == k.hoog(plek.getX()) || pt.getZ() == k.laag(plek.getZ()) || pt.getZ() == k.hoog(plek.getZ());
            h.assertTrue(inX && inZ && rand, "your tile is on the rim of the spot " + plek + " (you: " + pt + ")");
            h.assertTrue(k.uitstap(pt, plek) != null, "one step takes you out");
            h.assertTrue(k.klapTick == t[0] + Mijnworm.TRIL_TICKS && k.vlakken.stream().anyMatch(v -> zelfde(v.tile(), pt) && v.valt() == k.klapTick),
                    "your tile is hit when he comes up, at +2");
            voor = GsGevecht.hp(p);
            tot(level, z, ps, t, k.klapTick);
            BlockPos na = GsTick.loper(p).tile;
            int afstand = Math.abs(na.getX() - pt.getX()) + Math.abs(na.getZ() - pt.getZ());
            h.assertTrue(voor - GsGevecht.hp(p) == Mijnworm.OPDUIK, "40 through Scherm tegen Pijlen: took " + (voor - GsGevecht.hp(p)));
            h.assertTrue(afstand >= 1 && afstand <= Mijnworm.SLINGER, "flung away: " + pt + " -> " + na);
            h.assertTrue(k.duik == 0 && k.houding() == GsBaas3.NORMAAL && k.gsAanvalbaar(p), "he is up again");
            GsGevecht.heel(p);
            // the next dive: one step out of the spot = nothing (below 33 %: two spots, he comes out of the first)
            k.hp = k.max * 30 / 100;
            Mijnworm.echtTest = 0;
            for (int i = 0; i < 12 && k.aanloop != null; i++) {
                tik(level, z, ps, ++t[0]);
            }
            zet(p, m.offset(0, 0, 4));
            k.dwing = "duik";
            for (int i = 0; i < 10 && k.duik != 2; i++) {
                tik(level, z, ps, ++t[0]);
            }
            h.assertTrue(k.duik == 2 && k.trilPlekken.size() == 2, "below 33 %: two spots tremble, got " + k.trilPlekken.size());
            BlockPos pt2 = GsTick.loper(p).tile;
            BlockPos uit = k.uitstap(pt2, k.echtePlek);
            h.assertTrue(uit != null, "a free tile next to you");
            zet(p, uit);
            voor = GsGevecht.hp(p);
            tot(level, z, ps, t, k.klapTick);
            h.assertTrue(GsGevecht.hp(p) == voor && GsTick.loper(p).tile.equals(uit), "stepped out: nothing");
            // the ore rain (below 66 %): your tile is shaded, the stones go through the prayer, ore stays on the empty ones
            for (int i = 0; i < 12 && k.aanloop != null; i++) {
                tik(level, z, ps, ++t[0]);
            }
            k.dwing = "erts";
            h.assertTrue("erts".equals(totAanval(level, z, ps, t, 10)), "ore rain starts");
            long start = t[0];
            tik(level, z, ps, ++t[0]);
            BlockPos hier = GsTick.loper(p).tile;
            int schaduw = k.vlakken.size();
            h.assertTrue(schaduw >= 6 && schaduw <= 8 && k.vlakken.stream().anyMatch(v -> zelfde(v.tile(), hier) && v.valt() == start + 3),
                    "6-8 shadows at +1, one on your tile, falling at +3: " + schaduw);
            voor = GsGevecht.hp(p);
            tot(level, z, ps, t, start + 3);
            int weg = voor - GsGevecht.hp(p);
            h.assertTrue(weg >= Mijnworm.MIN_ERTS && weg <= Mijnworm.MAX_ERTS, "a stone on your head through the prayer: " + weg);
            h.assertTrue(k.ertsblokken.size() >= schaduw - 1 && !k.ertsblokken.containsKey(new BlockPos(hier.getX(), z.arena.voetY(), hier.getZ())),
                    "ore on the empty tiles, not on yours: " + k.ertsblokken.size());
            // the register of plekken.csv knows his ids
            h.assertTrue(GsSpawnRegister.maak("mijnworm", level, m.offset(0, 0, -50)) instanceof Mijnworm, "GsSpawnRegister: mijnworm");
        } finally {
            ruim(z, ps);
        }
        h.succeed();
    }

    @GuhTest(template = "empty", batch = "gs_baas3_roetsnoet", timeoutTicks = 200)
    public static void roetsnoetStraal(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        Bazen3 z = opzet(h, "roetsnoet");
        BlockPos m = z.arena.midden();
        ServerPlayer p = speler(h, m.offset(0, 0, 4));
        List<ServerPlayer> ps = List.of(p);
        try {
            long[] t = {100};
            Roetsnoet k = (Roetsnoet) wakker(h, level, z, ps, t);
            h.assertTrue(k.tile.equals(m), "he does not walk while you are in fire range");
            // fire: blocked by Scherm tegen Toverij
            GsGebeden.zetVoorTest(p, GsGebeden.Gebed.SCHERM_TOVERIJ, true);
            int geblokt = 0;
            for (int i = 0; i < 3; i++) {
                k.dwing = "vuur";
                h.assertTrue("vuur".equals(totAanval(level, z, ps, t, 10)), "fire starts");
                h.assertTrue(k.aanloopRaak == t[0] + 2, "fire hits at +2");
                int voor = GsGevecht.hp(p);
                tot(level, z, ps, t, k.aanloopRaak);
                h.assertTrue(GsGevecht.hp(p) == voor, "Scherm tegen Toverij against the fire: 0");
                geblokt++;
            }
            // the fire lane: through the prayer, then it keeps burning
            k.dwing = "straal";
            h.assertTrue("straal".equals(totAanval(level, z, ps, t, 10)), "the fire lane starts");
            BlockPos hier = GsTick.loper(p).tile;
            long val = k.aanloopRaak;
            h.assertTrue(val == t[0] + 2 && k.vlakken.stream().anyMatch(v -> zelfde(v.tile(), hier) && v.valt() == val), "your tile is in the lane, it burns at +2");
            h.assertTrue(k.vlakken.stream().anyMatch(v -> zelfde(v.tile(), hier.offset(1, 0, 0))) && k.vlakken.stream().anyMatch(v -> zelfde(v.tile(), hier.offset(-1, 0, 0)))
                    && k.vlakken.stream().noneMatch(v -> zelfde(v.tile(), hier.offset(2, 0, 0))), "3 wide");
            int voor = GsGevecht.hp(p);
            tot(level, z, ps, t, val);
            int weg = voor - GsGevecht.hp(p);
            h.assertTrue(weg >= Roetsnoet.STRAAL_MIN && weg <= Roetsnoet.STRAAL_MAX, "the lane burns through the prayer: " + weg);
            h.assertTrue(k.brand.size() >= 3, "the lane keeps burning");
            voor = GsGevecht.hp(p);
            k.pauze = false;
            tik(level, z, ps, ++t[0]);
            weg = voor - GsGevecht.hp(p);
            h.assertTrue(weg >= Roetsnoet.BRAND_MIN && weg <= Roetsnoet.BRAND_MAX, "standing in the fire: " + weg);
            for (int i = 0; i < 4; i++) {
                tik(level, z, ps, ++t[0]);
            }
            h.assertTrue(k.brand.isEmpty(), "the fire went out");
            GsGevecht.heel(p);
            // the next lane: two steps sideways = nothing
            for (int i = 0; i < 12 && k.aanloop != null; i++) {
                tik(level, z, ps, ++t[0]);
            }
            zet(p, m.offset(0, 0, 4));
            k.dwing = "straal";
            h.assertTrue("straal".equals(totAanval(level, z, ps, t, 10)), "a second lane");
            long val2 = k.aanloopRaak;
            zet(p, m.offset(2, 0, 4));
            voor = GsGevecht.hp(p);
            tot(level, z, ps, t, val2 + 1);
            h.assertTrue(GsGevecht.hp(p) == voor, "two steps sideways: nothing");
            // at 0: eindval
            k.gsZetHp(0);
            k.gsDood(p);
            h.assertTrue(k.dood && k.houding() == GsBaas3.DOOD && "eindval".equals(k.doodAnim()), "at 0 he falls on his side");
            h.assertTrue(GsSpawnRegister.maak("draak/roetsnoet", level, m.offset(0, 0, -50)) instanceof Roetsnoet
                    && GsSpawnRegister.maak("roetsnoet", level, m.offset(0, 0, -50)) instanceof Roetsnoet, "GsSpawnRegister: draak/roetsnoet, roetsnoet");
        } finally {
            ruim(z, ps);
        }
        h.succeed();
    }

    @GuhTest(template = "empty", batch = "gs_baas3_prutsel", timeoutTicks = 200)
    public static void prutselVerbannen(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        Bazen3 z = opzet(h, "prutsel");
        BlockPos m = z.arena.midden();
        // his 2 x 2 is (m.x-1 .. m.x, m.z-1 .. m.z): straight south of it is a melee spot
        ServerPlayer p = speler(h, m.offset(0, 0, 1));
        List<ServerPlayer> ps = List.of(p);
        try {
            long[] t = {100};
            Prutsel k = (Prutsel) wakker(h, level, z, ps, t);
            GsGebeden.zetVoorTest(p, GsGebeden.Gebed.SCHERM_KLAPPEN, true);
            h.assertTrue("klauw".equals(totAanval(level, z, ps, t, 10)), "a claw starts");
            int voor = GsGevecht.hp(p);
            tot(level, z, ps, t, k.aanloopRaak);
            h.assertTrue(GsGevecht.hp(p) == voor, "Scherm tegen Klappen against the claw: 0");
            // a normal hit counts once, a silver one twice (as GsTreffers lands it: hp down, then gsGeraakt)
            int hp = k.hp;
            k.gsZetHp(k.hp - 5);
            k.gsGeraakt(p, 5);
            h.assertTrue(k.hp == hp - 5, "without silver: 5");
            GsGevechtData.van(p).zet(GsVak.WAPEN, new ItemStack(Bazen3.item(Prutsel.ZWAARD)));
            h.assertTrue(Prutsel.zilverInHand(p), "the silver sword in the hand");
            hp = k.hp;
            k.gsZetHp(k.hp - 5);
            k.gsGeraakt(p, 5);
            h.assertTrue(k.hp == hp - 10, "with silver: twice, " + (hp - k.hp));
            // at 0 he sags: no attacks, not attackable
            k.gsZetHp(0);
            k.gsDood(p);
            h.assertTrue(k.verzwakt && !k.dood && !k.gsAanvalbaar(p) && k.houding() == Prutsel.VERZWAKT, "at 0 he sags instead of dying");
            for (int i = 0; i < 14; i++) {
                tik(level, z, ps, ++t[0]);
                h.assertTrue(k.aanloop == null && k.treffers.isEmpty(), "sagging: no attacks");
            }
            h.assertTrue(k.verzwakt && !k.isRemoved(), "he waits");
            // "Verbannen": he spins into the ground, the horn drops
            new Baas3Actie(k).doe(p);
            h.assertTrue(k.dood, "banished");
            for (int i = 0; i < 8 && !k.isRemoved(); i++) {
                tik(level, z, ps, ++t[0]);
            }
            h.assertTrue(k.isRemoved(), "after the banishing he is gone");
            int hoorn = level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(m).inflate(4),
                    e -> e.getItem().is(Bazen3.item("guhs:gs_prutsels_hoorntje"))).size();
            h.assertTrue(hoorn >= 1, "always Prutsels hoorntje");
            h.assertTrue(GsSpawnRegister.maak("demon/prutsel", level, m.offset(0, 0, -50)) instanceof Prutsel
                    && GsSpawnRegister.maak("prutsel", level, m.offset(0, 0, -50)) instanceof Prutsel, "GsSpawnRegister: demon/prutsel, prutsel");
        } finally {
            ruim(z, ps);
        }
        h.succeed();
    }
}
