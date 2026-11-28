package nl.juiced.guhs.feature.vadsrijk.zone7.wezens;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmlandBlock;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.huisdieren.Huisdieren;
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;
import nl.juiced.guhs.feature.vadsrijk.kern.Status;
import nl.juiced.guhs.feature.vadsrijk.kern.Statussen;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.BasisTypes;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.LootTabellen;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.ZonePools;
import nl.juiced.guhs.feature.vadsrijk.kern.mob.Affix;
import nl.juiced.guhs.feature.vadsrijk.npc.QuestMotor;
import nl.juiced.guhs.feature.vadsrijk.zone3.bazen.Z3Doel;
import nl.juiced.guhs.feature.vadsrijk.zone7.wezens.baas.Stoomwals;
import nl.juiced.guhs.feature.vadsrijk.zone7.wezens.baas.Vonkenkoningin;
import nl.juiced.guhs.feature.vadsrijk.zone7.wezens.baas.Z7Baas;
import nl.juiced.guhs.feature.vadsrijk.zone7.wezens.baas.Z7BazenLoot;
import nl.juiced.guhs.feature.vadsrijk.zone7.wezens.loot.Z7Loot;
import nl.juiced.guhs.feature.vadsrijk.zone7.wezens.loot.Z7Sets;
import nl.juiced.guhs.feature.vadsrijk.zone7.wezens.mob.Z7Wezen;
import nl.juiced.guhs.feature.vadsrijk.zone7.wezens.thuis.Tandwielslakje;
import nl.juiced.guhs.gametest.GuhMockPlayer;
import nl.juiced.guhs.gametest.GuhTest;

/**
 * Zone-7 wezens (Z7-wezens): every creature ends right (automatons set right and stay, Dempers flee, sparks burst), the loot (sets,
 * the kerker's Centralewacht table, the zone-7 pool), De Ontspoorde Stoomwals (caught = fight here, the valves, the stall), De
 * Vonkenkoningin (coils, the crown charge, grounding pulls her down), the pets + the quest action, and the Tandwielslakje's crop help.
 * Run: {@code runGameTestServer -Pgt=VadsrijkZ7WezensGameTests}.
 */
public class VadsrijkZ7WezensGameTests {
    private static final String BATCH = "vadsrijk_z7wezens";

    private static void vloer(GameTestHelper helper, int r) {
        ServerLevel sl = helper.getLevel();
        BlockPos c = helper.absolutePos(new BlockPos(1, 1, 1));
        for (int x = -r; x <= r; x++) {
            for (int z = -r; z <= r; z++) {
                sl.setBlock(c.offset(x, 0, z), Blocks.CUT_COPPER.defaultBlockState(), 2);
            }
        }
    }

    private static ServerPlayer speler(GameTestHelper helper, Vec3 waar, boolean creatief) {
        ServerPlayer p = GuhMockPlayer.of(helper);
        p.setGameMode(creatief ? GameType.CREATIVE : GameType.SURVIVAL);
        p.snapTo(waar.x, waar.y, waar.z);
        Spelers.data(p).vads = Spelers.maxVads(p);
        return p;
    }

    private static <T extends Z7Baas> T zet(ServerLevel sl, EntityType<T> type, Vec3 c, int lv) {
        T b = type.create(sl, EntitySpawnReason.COMMAND);
        b.snapTo(c.x, c.y, c.z, 0, 0);
        b.stelIn(lv, null, false, Set.of());
        b.zetThuis(c);
        sl.addFreshEntity(b);
        return b;
    }

    /** All 14 kinds at lv 66 with real Vads and loot tables; automatons are set right and stay, the rest is gone. */
    @GuhTest(template = "empty", batch = BATCH + "_wezens", timeoutTicks = 200)
    public static void alleWezens(GameTestHelper helper) {
        ServerLevel sl = helper.getLevel();
        vloer(helper, 6);
        ServerPlayer p = speler(helper, Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(1, 2, 6))), false);
        Vec3 pos = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(1, 2, 1)));
        helper.assertTrue(Z7WezensRegistry.SOORTEN.size() == 14, "14 creatures, got " + Z7WezensRegistry.SOORTEN.size());
        List<Z7Wezen> alle = new ArrayList<>();
        for (String soort : Z7WezensRegistry.SOORTEN.keySet()) {
            Entity e = Z7WezensCommando.maak(sl, soort, pos, 0, 66, false, EnumSet.noneOf(Affix.class));
            helper.assertTrue(e instanceof Z7Wezen, "made " + soort);
            Z7Wezen w = (Z7Wezen) e;
            helper.assertTrue(w.mobLevel() == 66 && w.maxVads() > 200, soort + ": level 66 with real Vads, got " + w.maxVads());
            helper.assertTrue(LootTabellen.van(w.lootTabel()) != null && LootTabellen.van(w.lootTabel() + "_elite") != null, soort + ": loot tables");
            w.zetHouding(0);
            w.krijgSchade(w.vads() + 1, p);
            helper.assertTrue(w.geplofd(), soort + ": beaten / set right");
            alle.add(w);
        }
        long afgesteld = alle.stream().filter(w -> w.afloop() == Z7Wezen.Afloop.AFSTELLEN).count();
        long dempers = alle.stream().filter(Z7Wezen::demper).count();
        helper.assertTrue(afgesteld == 6 && dempers == 4, "6 automatons, 4 Dempers: " + afgesteld + "/" + dempers);
        helper.runAfterDelay(20, () -> {
            for (Z7Wezen w : alle) {
                boolean blijft = w.afloop() == Z7Wezen.Afloop.AFSTELLEN;
                helper.assertTrue(w.isRemoved() != blijft, w.naam() + (blijft ? ": set right, still hopping" : ": gone (smoke / sparks)"));
            }
            alle.forEach(Entity::discard);
            helper.succeed();
        });
    }

    /** Every gear id has a base type and an item; the kerker's set table; the zone-7 pool has the open-world sets, not the dungeon set. */
    @GuhTest(template = "empty", batch = BATCH + "_loot", timeoutTicks = 40)
    public static void buit(GameTestHelper helper) {
        for (String id : Z7Loot.STUKKEN.keySet()) {
            helper.assertTrue(BasisTypes.van(id) != null, "base type " + id);
            helper.assertTrue(Z7WezensRegistry.ITEMS_PER_TYPE.containsKey(id), "item " + id);
        }
        for (String w : Z7Loot.WAPENS) {
            helper.assertTrue(BasisTypes.van(w) != null && Z7WezensRegistry.WAPEN_ITEMS.containsKey(w), "weapon " + w);
        }
        for (Z7BazenLoot.Benoemd b : Z7BazenLoot.BENOEMD) {
            helper.assertTrue(BasisTypes.van(b.type()) != null, "named " + b.type());
        }
        helper.assertTrue(LootTabellen.van("z7wezens:centralewacht") != null, "the Centralewacht table for the kerker slice");
        helper.assertTrue(ZonePools.ZONES >= 7, "zone 7 in the pools");
        var pool = ZonePools.ids(7);
        helper.assertTrue(pool.containsAll(Z7Loot.MONTEUR) && pool.containsAll(Z7Loot.UITVINDER), "zone-7 pool has Monteur + Uitvinder: " + pool);
        helper.assertFalse(pool.contains("centralehelm"), "the dungeon set is not open-world loot");
        helper.assertFalse(ZonePools.ids(6).contains("monteurspet"), "zone 6's pool is unchanged");
        helper.assertTrue(Z7Sets.setVan("raderwachtcape").equals(Z7Sets.RADERWACHT), "set lookup");
        helper.succeed();
    }

    /** The Stoomwals: a player near = the fight starts where it stands; the valves shield it; set all three = it stalls. */
    @GuhTest(template = "empty", batch = BATCH + "_stoomwals", timeoutTicks = 200)
    public static void stoomwals(GameTestHelper helper) {
        ServerLevel sl = helper.getLevel();
        vloer(helper, 14);
        Vec3 c = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(1, 2, 1)));
        Stoomwals s = zet(sl, Z7WezensRegistry.STOOMWALS.get(), c, 66);
        ServerPlayer p = speler(helper, c.add(6, 0, 0), true);
        s.testFilter = q -> q == p;
        helper.runAfterDelay(20, () -> {
            helper.assertTrue(s.inGevecht(), "caught: the fight is here");
            Statussen.geef(s, Status.VERDOOFD, 2000, 1, null);
            s.kleppenEruit(sl);
            helper.assertTrue(s.open() == 3 && s.stoomschild(), "three valves, steam shield up");
            double voor = s.vads();
            s.krijgSchade(1000, p);
            helper.assertTrue(voor - s.vads() < 400, "the steam shields it: " + (voor - s.vads()));
            List<Z3Doel> kleppen = sl.getEntitiesOfClass(Z3Doel.class, s.getBoundingBox().inflate(16), d -> d.getType() == Z7WezensRegistry.STELKLEP.get());
            helper.assertTrue(kleppen.size() == 3, "the valves exist: " + kleppen.size());
            for (Z3Doel d : kleppen) {
                for (int i = 0; i < Stoomwals.KLEP_KLIKKEN; i++) {
                    s.doelGebruikt(d, p);
                }
            }
            helper.assertTrue(s.open() == 0 && s.afgesteld == 3 && !s.stoomschild(), "all valves set right");
            s.walsrit(sl, p);
            s.stoomfluit(sl);
        });
        helper.runAfterDelay(120, () -> {
            helper.assertTrue(s.ritten >= 1 && s.fluiten >= 1, "roll + whistle");
            s.krijgSchade(s.vads() + 10, p);
            helper.assertTrue(s.geplofd(), "set right");
            helper.succeed();
        });
    }

    /** The Vonkenkoningin: 4 coils; crown charge = untouchable; grounding three pulls her down. */
    @GuhTest(template = "empty", batch = BATCH + "_vonkenkoningin", timeoutTicks = 160)
    public static void vonkenkoningin(GameTestHelper helper) {
        ServerLevel sl = helper.getLevel();
        vloer(helper, 14);
        Vec3 c = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(1, 2, 1)));
        Vonkenkoningin k = zet(sl, Z7WezensRegistry.VONKENKONINGIN.get(), c, 69);
        ServerPlayer p = speler(helper, c.add(6, 0, 0), true);
        k.testFilter = q -> q == p;
        helper.runAfterDelay(20, () -> {
            k.zetSpoelen(sl);
            helper.assertTrue(k.spoelen(sl).size() == Vonkenkoningin.SPOELEN, "four coils: " + k.spoelen(sl).size());
            k.bogen(sl);
            k.kroonOp(sl);
            helper.assertTrue(k.kroon(), "crown charge");
            double voor = k.vads();
            k.krijgSchade(1000, p);
            helper.assertTrue(k.vads() == voor, "untouchable in the crown charge");
            List<Z3Doel> s = k.spoelen(sl);
            for (int i = 0; i < 3; i++) {
                k.doelGebruikt(s.get(i), p);
            }
            helper.assertTrue(!k.kroon() && k.keerGevallen == 1 && k.geladen(sl) == 1, "grounded three: she falls");
            k.ketting(sl, p);
        });
        helper.runAfterDelay(100, () -> {
            helper.assertTrue(k.bogen >= 1 && k.kettingen >= 1, "arcs + chain lightning");
            k.krijgSchade(k.vads() + 10, p);
            helper.assertTrue(k.geplofd(), "calmed down");
            helper.succeed();
        });
    }

    /** The 8 pets exist, the quest action gives one; the Tandwielslakje at home helps a wheat patch grow. */
    @GuhTest(template = "empty", batch = BATCH + "_huisdieren", timeoutTicks = 80)
    public static void huisdierenEnSlakje(GameTestHelper helper) {
        ServerLevel sl = helper.getLevel();
        ServerPlayer p = speler(helper, Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(1, 2, 6))), false);
        helper.assertTrue(Z7WezensRegistry.HUISDIEREN.size() == 8, "8 pets");
        for (var h : Z7WezensRegistry.HUISDIEREN) {
            helper.assertTrue(Huisdieren.van(h.id()) != null, "pet registered: " + h.id());
        }
        var actie = QuestMotor.ACTIES.get("z7_huisdier");
        helper.assertTrue(actie != null && QuestMotor.ACTIES.get("z7_veldbaas") != null, "the quest actions exist");
        actie.accept(p, "dakduif");
        helper.assertTrue(Huisdieren.heeft(p, "dakduif"), "z7_huisdier:dakduif gives the pet");
        actie.accept(p, "bestaatniet");   // (unknown: nothing, no crash)
        // a 5x5 wheat patch round the snail
        BlockPos c = helper.absolutePos(new BlockPos(2, 1, 2));
        for (int x = -2; x <= 2; x++) {
            for (int z = -2; z <= 2; z++) {
                if (x == 0 && z == 0) {
                    continue;
                }
                sl.setBlock(c.offset(x, 0, z), Blocks.FARMLAND.defaultBlockState().setValue(FarmlandBlock.MOISTURE, 7), 2);
                sl.setBlock(c.offset(x, 1, z), Blocks.WHEAT.defaultBlockState(), 2);
            }
        }
        sl.setBlock(c, Blocks.CUT_COPPER.defaultBlockState(), 2);
        Tandwielslakje s = Z7WezensRegistry.SLAKJE_THUIS.get().create(sl, EntitySpawnReason.COMMAND);
        s.snapTo(c.getX() + 0.5, c.getY() + 1, c.getZ() + 0.5, 0, 0);
        sl.addFreshEntity(s);
        for (int i = 0; i < 400; i++) {
            s.help(sl);
        }
        int rijper = 0;
        for (int x = -2; x <= 2; x++) {
            for (int z = -2; z <= 2; z++) {
                var st = sl.getBlockState(c.offset(x, 1, z));
                if (st.getBlock() instanceof CropBlock cb && cb.getAge(st) > 0) {
                    rijper++;
                }
            }
        }
        helper.assertTrue(s.tikken > 0 && rijper > 0, "the snail helped the wheat grow: " + s.tikken + " ticks, " + rijper + " crops older");
        helper.assertTrue(Tandwielslakje.gewas(Blocks.WHEAT.defaultBlockState()) && !Tandwielslakje.gewas(Blocks.STONE.defaultBlockState()), "crop test");
        s.discard();
        helper.succeed();
    }
}
