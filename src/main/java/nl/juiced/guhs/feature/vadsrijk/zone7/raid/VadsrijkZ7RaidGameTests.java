package nl.juiced.guhs.feature.vadsrijk.zone7.raid;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.kern.Element;
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.LootTabel;
import nl.juiced.guhs.feature.vadsrijk.npc.QuestMotor;
import nl.juiced.guhs.feature.vadsrijk.zone3.bazen.Z3Doel;
import nl.juiced.guhs.gametest.GuhMockPlayer;
import nl.juiced.guhs.gametest.GuhTest;

/**
 * Z7-RAID: De Wijstoren's rules. Run: {@code runGameTestServer -Pgt=VadsrijkZ7RaidGameTests}. Each test its own batch.
 * <ul>
 *   <li>schaal: solo allowed (x0.8), the zone-6 formula from 2 players, mechanics ceil(n/2) min 1, slower valves solo;</li>
 *   <li>deur: the tower door is sealed until the quest action {@code z7_raid:open}, then it takes you in;</li>
 *   <li>verdiepingEnWipe: a cheered-up boss opens its stiltezegel and moves the group up; wipes count; a start closes the gates;</li>
 *   <li>klaarMidden (1.12.1): after the clear the middle does not throw you out before the chests landed and you stepped away; going
 *   out hands over the chests you left (Luc lost both chests that way);</li>
 *   <li>oudeKistBijDeur (1.12.1): old chests left in the tower are handed over on the way in through the door, yours only, exactly once;</li>
 *   <li>clear: the chest + the Keizersring on the first clear, titles, the meld/mount hook asks {@code z7_rijdier:rol_tandwielspin};</li>
 *   <li>omroep: a horn mutes a player, another switches it off; solo the muted player switches it off himself in 3 s;</li>
 *   <li>wijsneus: pointing makes dead terrain that mutes; all noise horns blown together = he jumps out of his skin.</li>
 * </ul>
 */
public class VadsrijkZ7RaidGameTests {
    private static final String BATCH = "vadsrijk_z7raid";

    private static ServerPlayer speler(GameTestHelper helper, Vec3 waar) {
        ServerPlayer p = GuhMockPlayer.of(helper);
        p.setGameMode(GameType.CREATIVE);
        p.snapTo(waar.x, waar.y, waar.z);
        Spelers.data(p).vads = Spelers.maxVads(p);
        return p;
    }

    private static void vloer(ServerLevel sl, BlockPos c, int r) {
        for (int cx = (c.getX() - r - 8) >> 4; cx <= (c.getX() + r + 8) >> 4; cx++) {
            for (int cz = (c.getZ() - r - 8) >> 4; cz <= (c.getZ() + r + 8) >> 4; cz++) {
                sl.setChunkForced(cx, cz, true);
            }
        }
        for (int x = -r; x <= r; x++) {
            for (int z = -r; z <= r; z++) {
                sl.setBlock(c.offset(x, -1, z), Blocks.SMOOTH_STONE.defaultBlockState(), 2);
                for (int y = 0; y < 4; y++) {
                    sl.setBlock(c.offset(x, y, z), Blocks.AIR.defaultBlockState(), 2);
                }
            }
        }
    }

    private static <T extends Z7RaidBaas> T zet(ServerLevel sl, EntityType<T> type, Vec3 c, int n) {
        T b = type.create(sl, EntitySpawnReason.COMMAND);
        b.testN = n;
        b.snapTo(c.x, c.y, c.z, 0, 0);
        b.stelIn(Z7RaidBaas.LEVEL, Element.ROZE, false, Set.of());
        b.zetThuis(c);
        b.schaal(0);
        sl.addFreshEntity(b);
        return b;
    }

    @GuhTest(template = "empty", batch = BATCH + "_schaal")
    public static void schaal(GameTestHelper helper) {
        helper.assertTrue(Z7Schaal.factor(1) == Z7Schaal.SOLO_FACTOR && Math.abs(Z7Schaal.factor(2) - 1.45) < 1e-9 && Math.abs(Z7Schaal.factor(10) - 5.05) < 1e-9,
                "HP factor solo 0.8, 2 -> 1.45, 10 -> 5.05");
        int[] verwacht = {1, 1, 2, 2, 3, 3, 4, 4, 5, 5};
        for (int n = 1; n <= 10; n++) {
            helper.assertTrue(Z7Schaal.mech(n) == verwacht[n - 1], "mechanics for " + n + " = " + verwacht[n - 1] + ", got " + Z7Schaal.mech(n));
        }
        helper.assertTrue(Z7Schaal.adds(1) == 1 && Z7Schaal.adds(10) == 4, "adds 1 solo, 4 with 10");
        helper.assertTrue(Z7Schaal.klepTicks(1) > Z7Schaal.klepTicks(2), "a valve turns slower solo");
        ServerLevel sl = helper.getLevel();
        BlockPos c = helper.absolutePos(new BlockPos(1, 2, 1));
        vloer(sl, c, 4);
        Posterwand een = zet(sl, Z7RaidRegistry.POSTERWAND.get(), Vec3.atBottomCenterOf(c), 1);
        Posterwand tien = zet(sl, Z7RaidRegistry.POSTERWAND.get(), Vec3.atBottomCenterOf(c).add(3, 0, 0), 10);
        double ratio = tien.maxVads() / een.maxVads();
        helper.assertTrue(Math.abs(ratio - 5.05 / 0.8) < 0.01, "10 players vs solo: x" + (5.05 / 0.8) + ", got x" + ratio);
        helper.assertTrue(een.baasZone() == 7 && een.mobLevel() == 70, "a zone-7 boss at lv 70");
        een.discard();
        tien.discard();
        helper.succeed();
    }

    @GuhTest(template = "empty", batch = BATCH + "_deur")
    public static void deur(GameTestHelper helper) {
        ServerLevel sl = helper.getLevel();
        BlockPos poort = helper.absolutePos(new BlockPos(2, 2, 12));
        BlockPos oudP = Z7RaidPlekken.testPoort, oudA = Z7RaidPlekken.testAnker;
        Z7RaidPlekken.testPoort = poort;
        Z7RaidPlekken.testAnker = helper.absolutePos(new BlockPos(30, 30, 1));
        Z7Raid.TEST_STRENG = true;
        try {
            Z7Raid.wisAlles();
            ServerPlayer p = GuhMockPlayer.of(helper);
            p.setGameMode(GameType.SURVIVAL);
            Vec3 inDeur = Vec3.atBottomCenterOf(poort).add(0, 1, -4);
            helper.assertTrue(Z7RaidPlekken.bijPoort(inDeur.x, inDeur.y, inDeur.z), "the doorway box");
            p.snapTo(inDeur.x, inDeur.y, inDeur.z);
            helper.assertTrue(!Z7Raid.open(p) && Z7Raid.deur(sl, p) == 2, "not opened yet: sealed, pushed back");
            var actie = QuestMotor.ACTIES.get("z7_raid");
            helper.assertTrue(actie != null, "quest action z7_raid registered");
            actie.accept(p, "open");
            helper.assertTrue(Z7Raid.open(p), "z7_raid:open opens it");
            p.snapTo(poort.getX() + 0.5, poort.getY(), poort.getZ() + 0.5);   // (walked away and back: the "just out" mark is gone)
            Z7Raid.deur(sl, p);
            p.snapTo(inDeur.x, inDeur.y, inDeur.z);
            helper.assertTrue(Z7Raid.deur(sl, p) == 1, "opened: the door takes you in");
            helper.assertTrue(Z7RaidPlekken.verdieping(p.getX(), p.getY(), p.getZ()) == 0, "in: De Stille Wachtzaal, got floor "
                    + Z7RaidPlekken.verdieping(p.getX(), p.getY(), p.getZ()));
            actie.accept(p, "dicht");
            helper.assertTrue(!Z7Raid.open(p), "z7_raid:dicht closes it again (dev/tests)");
        } finally {
            Z7Raid.TEST_STRENG = false;
            Z7Raid.wisAlles();
            Z7RaidPlekken.testPoort = oudP;
            Z7RaidPlekken.testAnker = oudA;
        }
        helper.succeed();
    }

    @GuhTest(template = "empty", batch = BATCH + "_reset")
    public static void verdiepingEnWipe(GameTestHelper helper) {
        ServerLevel sl = helper.getLevel();
        BlockPos a = helper.absolutePos(new BlockPos(1, 30, 1));
        BlockPos oud = Z7RaidPlekken.testAnker;
        Z7RaidPlekken.testAnker = a;
        try {
            for (int k = 0; k < Z7RaidPlekken.VERDIEPINGEN; k++) {
                for (BlockPos b : Z7RaidPlekken.poortBlokken(k)) {
                    sl.getChunk(b);
                    sl.setBlock(b, Blocks.AIR.defaultBlockState(), 2);
                }
            }
            Z7Raid.wisAlles();
            Z7Raid.Groep g = Z7Raid.testGroep(1);
            helper.assertTrue(g.n == 1 && Z7Raid.n() == 1 && Z7Raid.magSpawnen(1) && !Z7Raid.magSpawnen(2), "solo group on floor 1: only boss 1 may spawn");
            Z7Raid.resetVerdiepingen(sl);
            for (int k = 0; k < Z7RaidPlekken.VERDIEPINGEN; k++) {
                helper.assertTrue(!Z7RaidBouw.poortOpen(sl, k), "reset: gate " + k + " closed");
            }
            Posterwand z = zet(sl, Z7RaidRegistry.POSTERWAND.get(), Vec3.atBottomCenterOf(a), 1);
            Z7Raid.baasVerslagen(sl, z);
            helper.assertTrue(g.verdieping == 2 && Z7RaidBouw.poortOpen(sl, 1) && !Z7RaidBouw.poortOpen(sl, 2), "boss 1 cheered up: gate 1 open, floor 2");
            g.gevechtStart = 100;
            Z7Raid.wipe(sl, g);
            helper.assertTrue(g.wipes == 1 && g.verdieping == 2 && g.gevechtStart == -1, "a wipe counted, still floor 2");
            Z7Raid.resetVerdiepingen(sl);
            helper.assertTrue(!Z7RaidBouw.poortOpen(sl, 1), "a new start closes gate 1 again");
            z.discard();
        } finally {
            Z7Raid.wisAlles();
            Z7RaidPlekken.testAnker = oud;
        }
        helper.succeed();
    }

    @GuhTest(template = "empty", batch = BATCH + "_klaarmidden")
    public static void klaarMidden(GameTestHelper helper) {
        ServerLevel sl = helper.getLevel();
        BlockPos oudP = Z7RaidPlekken.testPoort, oudA = Z7RaidPlekken.testAnker;
        var oudC = nl.juiced.guhs.feature.vadsrijk.kern.baas.BaasKist.CEREMONIE;
        Z7RaidPlekken.testPoort = helper.absolutePos(new BlockPos(2, 2, 12));
        Z7RaidPlekken.testAnker = helper.absolutePos(new BlockPos(30, 2, 1)).offset(0, -2 * Z7RaidPlekken.VERDIEPING, 0);
        try {
            Z7Raid.wisAlles();
            BlockPos m = Z7RaidPlekken.midden(Z7RaidPlekken.VERDIEPINGEN);
            vloer(sl, m, 8);
            ServerPlayer p = GuhMockPlayer.of(helper);
            p.setGameMode(GameType.SURVIVAL);
            Z7Raid.Groep g = Z7Raid.testGroep(1);
            g.verdieping = Z7RaidPlekken.VERDIEPINGEN + 1;
            g.klaarOp = sl.getGameTime();
            nl.juiced.guhs.feature.vadsrijk.kern.baas.BaasKist.CEREMONIE = null;
            BlockPos kist = m.offset(5, 0, 0);
            nl.juiced.guhs.feature.vadsrijk.kern.baas.BaasKist.plaats(sl, p, kist,
                    new LootTabel.Resultaat(List.of(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND)), 0));
            helper.assertTrue(sl.getBlockState(kist).is(nl.juiced.guhs.feature.vadsrijk.kern.KernRegistry.BAASKIST.get()), "the chest stands");
            Vec3 midden = Vec3.atBottomCenterOf(m);
            p.snapTo(midden.x, midden.y, midden.z);
            helper.assertTrue(Z7Raid.deur(sl, p) == 0, "standing in the middle at the clear: NOT thrown out");
            g.klaarOp = sl.getGameTime() - Z7Raid.KIST_WACHT;
            helper.assertTrue(Z7Raid.deur(sl, p) == 0, "still in the middle (never stepped away): stays");
            p.snapTo(midden.x + 3, midden.y, midden.z);
            helper.assertTrue(Z7Raid.deur(sl, p) == 0, "stepped away");
            p.snapTo(midden.x, midden.y, midden.z);
            helper.assertTrue(Z7Raid.deur(sl, p) == -1, "back into the middle: now it is the way out");
            helper.assertTrue(!sl.getBlockState(kist).is(nl.juiced.guhs.feature.vadsrijk.kern.KernRegistry.BAASKIST.get())
                    && p.getInventory().countItem(net.minecraft.world.item.Items.DIAMOND) == 1, "the chest left behind was handed over on the way out");
        } finally {
            nl.juiced.guhs.feature.vadsrijk.kern.baas.BaasKist.CEREMONIE = oudC;
            Z7Raid.wisAlles();
            Z7RaidPlekken.testPoort = oudP;
            Z7RaidPlekken.testAnker = oudA;
        }
        helper.succeed();
    }

    /**
     * 1.12.1 (Luc): chests left in the tower in an earlier run are handed over when you walk in through the tower door: yours only,
     * each exactly once (the next time in there is nothing left), also with every bit of raid memory gone (= after a restart).
     */
    @GuhTest(template = "empty", batch = BATCH + "_oudekist")
    public static void oudeKistBijDeur(GameTestHelper helper) {
        ServerLevel sl = helper.getLevel();
        BlockPos poort = helper.absolutePos(new BlockPos(2, 2, 12));
        BlockPos oudP = Z7RaidPlekken.testPoort, oudA = Z7RaidPlekken.testAnker;
        var oudC = nl.juiced.guhs.feature.vadsrijk.kern.baas.BaasKist.CEREMONIE;
        var kistBlok = nl.juiced.guhs.feature.vadsrijk.kern.KernRegistry.BAASKIST.get();
        Z7RaidPlekken.testPoort = poort;
        Z7RaidPlekken.testAnker = helper.absolutePos(new BlockPos(30, 14, 1));   // (waiting room at y 2, top floor at y 38)
        Z7Raid.TEST_STRENG = true;
        try {
            Z7Raid.wisAlles();
            nl.juiced.guhs.feature.vadsrijk.kern.baas.BaasKist.CEREMONIE = null;
            BlockPos m = Z7RaidPlekken.midden(Z7RaidPlekken.VERDIEPINGEN);
            vloer(sl, m, 8);
            vloer(sl, Z7RaidPlekken.midden(0).offset(8, 0, 0), 2);
            ServerPlayer p = GuhMockPlayer.of(helper), q = GuhMockPlayer.of(helper);
            p.setGameMode(GameType.SURVIVAL);
            q.setGameMode(GameType.SURVIVAL);
            p.getInventory().clearContent();
            q.getInventory().clearContent();
            BlockPos k1 = m.offset(3, 0, 0), k2 = m.offset(5, 0, 0), kq = m.offset(-5, 0, 0);
            nl.juiced.guhs.feature.vadsrijk.kern.baas.BaasKist.plaats(sl, p, k1,
                    new LootTabel.Resultaat(List.of(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND, 2)), 0));
            nl.juiced.guhs.feature.vadsrijk.kern.baas.BaasKist.plaats(sl, p, k2,
                    new LootTabel.Resultaat(List.of(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.GOLD_INGOT)), 0));
            nl.juiced.guhs.feature.vadsrijk.kern.baas.BaasKist.plaats(sl, q, kq,
                    new LootTabel.Resultaat(List.of(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.EMERALD)), 0));
            helper.assertTrue(sl.getBlockState(k1).is(kistBlok) && sl.getBlockState(k2).is(kistBlok) && sl.getBlockState(kq).is(kistBlok),
                    "two chests of hers and one of somebody else stand on the top floor");
            Z7Raid.wisAlles();   // (no group, no memory: like the server after a restart)
            var actie = QuestMotor.ACTIES.get("z7_raid");
            actie.accept(p, "open");
            Vec3 inDeur = Vec3.atBottomCenterOf(poort).add(0, 1, -4);
            helper.assertTrue(!Z7RaidPlekken.inToren(inDeur.x, inDeur.y, inDeur.z), "the doorway is outside the tower");
            p.snapTo(poort.getX() + 0.5, poort.getY(), poort.getZ() + 0.5);
            Z7Raid.deur(sl, p);
            p.snapTo(inDeur.x, inDeur.y, inDeur.z);
            helper.assertTrue(Z7Raid.deur(sl, p) == 1, "the door takes her in");
            helper.assertTrue(Z7RaidPlekken.verdieping(p.getX(), p.getY(), p.getZ()) == 0, "in the waiting room");
            var inv = p.getInventory();
            helper.assertTrue(inv.countItem(net.minecraft.world.item.Items.DIAMOND) == 2 && inv.countItem(net.minecraft.world.item.Items.GOLD_INGOT) == 1,
                    "both her old chests handed over on the way in: " + inv.countItem(net.minecraft.world.item.Items.DIAMOND) + " diamonds, "
                    + inv.countItem(net.minecraft.world.item.Items.GOLD_INGOT) + " gold");
            helper.assertTrue(inv.countItem(net.minecraft.world.item.Items.EMERALD) == 0 && sl.getBlockState(kq).is(kistBlok),
                    "somebody else's chest: not hers, still standing");
            helper.assertTrue(!sl.getBlockState(k1).is(kistBlok) && !sl.getBlockState(k2).is(kistBlok), "her chests are gone");
            // out through the exit and in again (and a restart in between): nothing more
            BlockPos uit = Z7RaidPlekken.uitgang();
            p.snapTo(uit.getX() + 0.5, uit.getY(), uit.getZ() + 0.5);
            helper.assertTrue(Z7Raid.deur(sl, p) == -1, "the exit takes her out");
            Z7Raid.wisAlles();
            p.snapTo(poort.getX() + 0.5, poort.getY(), poort.getZ() + 0.5);
            Z7Raid.deur(sl, p);
            p.snapTo(inDeur.x, inDeur.y, inDeur.z);
            helper.assertTrue(Z7Raid.deur(sl, p) == 1, "in again");
            helper.assertTrue(inv.countItem(net.minecraft.world.item.Items.DIAMOND) == 2 && inv.countItem(net.minecraft.world.item.Items.GOLD_INGOT) == 1
                    && inv.countItem(net.minecraft.world.item.Items.EMERALD) == 0, "exactly once: nothing doubled the second time");
            helper.assertTrue(Z7Raid.leverKisten(sl, p) == 0, "nothing of hers left in the tower");
            // the other player's chest is still there for them (and only once)
            helper.assertTrue(Z7Raid.leverKisten(sl, q) == 1 && q.getInventory().countItem(net.minecraft.world.item.Items.EMERALD) == 1
                    && !sl.getBlockState(kq).is(kistBlok) && Z7Raid.leverKisten(sl, q) == 0, "the other chest goes to its owner, once");
            helper.assertTrue(inv.countItem(net.minecraft.world.item.Items.EMERALD) == 0, "and not to her");
        } finally {
            nl.juiced.guhs.feature.vadsrijk.kern.baas.BaasKist.CEREMONIE = oudC;
            Z7Raid.TEST_STRENG = false;
            Z7Raid.wisAlles();
            Z7RaidPlekken.testPoort = oudP;
            Z7RaidPlekken.testAnker = oudA;
        }
        helper.succeed();
    }

    @GuhTest(template = "empty", batch = BATCH + "_clear")
    public static void clear(GameTestHelper helper) {
        ServerPlayer p = GuhMockPlayer.of(helper);
        Z7Raid.Groep g = Z7Raid.testGroep(1);
        var oud = QuestMotor.ACTIES.get(Z7RaidHaken.RIJDIER_ACTIE);
        List<String> gevraagd = new ArrayList<>();
        try {
            LootTabel.Resultaat eerste = Z7RaidLoot.clearKist(p, g, p.getRandom());
            helper.assertTrue(eerste.munten() >= 2800 && eerste.items().stream().anyMatch(s -> s.is(Z7RaidLoot.KEIZERSRING.get()))
                    && eerste.items().stream().anyMatch(s -> s.is(Z7RaidLoot.REPLICA.get())), "first clear: coins, the Keizersring, the replica");
            helper.assertTrue(Keizersringen.heeft(p, "wijsvinger") && Keizersringen.aantal(p) >= 1, "the Wijsvinger ring flag");
            LootTabel.Resultaat tweede = Z7RaidLoot.clearKist(p, g, p.getRandom());
            helper.assertTrue(tweede.items().stream().anyMatch(s -> s.is(Z7RaidLoot.KEIZERSRING.get())), "not in the bag: the ring again");
            helper.assertTrue(Spelers.data(p).extra("z7raid").getIntOr("clears", 0) == 2, "2 clears counted, no week limit");
            Z7RaidLoot.titels(p, g);
            helper.assertTrue(Z7RaidLoot.heeftTitel(p, "stiltebreker") && Z7RaidLoot.heeftTitel(p, "luidspreker"), "titles");
            QuestMotor.ACTIES.put(Z7RaidHaken.RIJDIER_ACTIE, (q, arg) -> gevraagd.add(arg));
            int voor = Z7RaidHaken.geroepen;
            Z7RaidHaken.klaar(p);
            helper.assertTrue(Z7RaidHaken.geroepen == voor + 1 && gevraagd.equals(List.of("rol_tandwielspin")), "the clear asks z7_rijdier:rol_tandwielspin, got "
                    + gevraagd);
            helper.assertTrue(Z7RaidLoot.baasKist("posterwand", p, p.getRandom()).munten() >= 800, "bosses 1-2 give a small chest");
        } finally {
            if (oud != null) {
                QuestMotor.ACTIES.put(Z7RaidHaken.RIJDIER_ACTIE, oud);
            } else {
                QuestMotor.ACTIES.remove(Z7RaidHaken.RIJDIER_ACTIE);
            }
            Z7Raid.wisAlles();
        }
        helper.succeed();
    }

    @GuhTest(template = "empty", batch = BATCH + "_omroep", timeoutTicks = 300)
    public static void omroep(GameTestHelper helper) {
        ServerLevel sl = helper.getLevel();
        BlockPos c = helper.absolutePos(new BlockPos(1, 2, 1));
        vloer(sl, c, 16);
        Omroep o = zet(sl, Z7RaidRegistry.OMROEP.get(), Vec3.atBottomCenterOf(c), 2);
        ServerPlayer a = speler(helper, Vec3.atBottomCenterOf(c).add(4, 0, 0)), b = speler(helper, Vec3.atBottomCenterOf(c).add(-4, 0, 0));
        o.testFilter = q -> q == a || q == b;
        o.uitzending(sl, List.of(a, b));
        helper.assertTrue(o.toeters().size() == 8 && o.gedempt == 1, "8 horns, m(2) = 1 player muted, got " + o.gedempt);
        ServerPlayer stil = Z7Raid.gedempt(a) ? a : b, ander = stil == a ? b : a;
        Z3Doel aan = o.toeters().stream().filter(d -> d.stand() == 1).findFirst().orElseThrow();
        o.doelGebruikt(aan, ander);
        helper.assertTrue(!Z7Raid.gedempt(stil) && aan.stand() == 0 && o.uitgezet == 1, "another player switched the horn off: hears again");
        // solo: the muted player switches it off himself by staying next to it
        o.testN = 1;
        o.testFilter = q -> q == a;
        o.uitzending(sl, List.of(a));
        Z3Doel zelf = o.toeters().stream().filter(d -> d.stand() == 1).findFirst().orElseThrow();
        helper.assertTrue(Z7Raid.gedempt(a), "solo: muted");
        o.doelGebruikt(zelf, a);
        a.snapTo(zelf.getX() + 1, zelf.getY(), zelf.getZ());
        double[] ver = {0};
        helper.onEachTick(() -> {   // (his hits push the mock player around: hold it next to the horn, "stay next to it" is what we test)
            ver[0] = Math.max(ver[0], Math.sqrt(a.distanceToSqr(zelf)));
            a.snapTo(zelf.getX() + 1, zelf.getY(), zelf.getZ());
        });
        helper.runAfterDelay(Omroep.ZELF_TICKS + 60, () -> {
            // (not "!gedempt": his Volume Nul may mute everybody again by then, a normal attack)
            helper.assertTrue(zelf.stand() == 0 && o.uitgezet == 2, "solo: switched off himself after 3 s next to it (stand " + zelf.stand()
                    + ", muted " + Z7Raid.gedempt(a) + ", off " + o.uitgezet + ", moved to " + ver[0] + ", alive " + a.isAlive() + "/" + zelf.isAlive() + "/" + o.isAlive() + ")");
            Z7Raid.wisAlles();
            o.discard();
            helper.succeed();
        });
    }

    @GuhTest(template = "empty", batch = BATCH + "_wijsneus", timeoutTicks = 200)
    public static void wijsneus(GameTestHelper helper) {
        ServerLevel sl = helper.getLevel();
        BlockPos c = helper.absolutePos(new BlockPos(1, 2, 1));
        vloer(sl, c, 16);
        Wijsneus w = zet(sl, Z7RaidRegistry.WIJSNEUS.get(), Vec3.atBottomCenterOf(c), 1);
        ServerPlayer p = speler(helper, Vec3.atBottomCenterOf(c).add(6, 0, 0));
        w.testFilter = q -> q == p;
        Vec3 plek = p.position();
        w.wijs(sl, plek);
        helper.runAfterDelay(60, () -> {
            p.snapTo(plek.x, plek.y, plek.z);
            helper.assertTrue(w.gewezen == 1 && w.stillePlekken().size() == 1 && w.inStilte(p.position()), "he pointed: dead terrain where the player stood");
            helper.runAfterDelay(45, () -> {
                helper.assertTrue(w.doodGeraakt >= 1 && Z7Raid.gedempt(p), "standing in dead terrain mutes you");
                w.zetLawaai(sl);
                List<Z3Doel> toeters = w.lawaaitoeters();
                helper.assertTrue(toeters.size() == 1, "solo: one noise horn");
                Z3Doel t = toeters.get(0);
                t.snapTo(plek.x + 1, plek.y, plek.z);
                w.blaas(sl, t, p);
                helper.assertTrue(w.schrikken == 1 && w.geschrokken() && w.stillePlekken().isEmpty(), "all horns blown: he jumps, the noise cleared the dead terrain");
                Z7Raid.wisAlles();
                w.discard();
                helper.succeed();
            });
        });
    }
}
