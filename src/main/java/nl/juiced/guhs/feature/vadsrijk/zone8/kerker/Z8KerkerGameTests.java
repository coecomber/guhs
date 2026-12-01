package nl.juiced.guhs.feature.vadsrijk.zone8.kerker;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.locale.Language;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;
import nl.juiced.guhs.feature.vadsrijk.kern.baas.Arenas;
import nl.juiced.guhs.feature.vadsrijk.kern.mob.Spawners;
import nl.juiced.guhs.feature.vadsrijk.npc.QuestMotor;
import nl.juiced.guhs.feature.vadsrijk.npc.Questlog;
import nl.juiced.guhs.feature.vadsrijk.zone3.bazen.Z3Doel;
import nl.juiced.guhs.feature.vadsrijk.zone8.Z8Deuren;
import nl.juiced.guhs.feature.vadsrijk.zone8.Z8Ids;
import nl.juiced.guhs.feature.vadsrijk.zone8.bazen.Z8Baas;
import nl.juiced.guhs.feature.vadsrijk.zone8.kerker.baas.Deurwachters;
import nl.juiced.guhs.feature.vadsrijk.zone8.kerker.baas.Kruimelwacht;
import nl.juiced.guhs.feature.vadsrijk.zone8.kerker.baas.LegeHarnas;
import nl.juiced.guhs.gametest.GuhMockPlayer;
import nl.juiced.guhs.gametest.GuhTest;

import static nl.juiced.guhs.feature.vadsrijk.zone8.kerker.Z8KerkerPlekken.*;

/**
 * Zone 8, De Kroonruine (batch z8_kerker):
 * <ol>
 *   <li>{@link #deurenregister}: the dungeon is placed for real; every closed-off space lies behind exactly one door of Z8Deuren, every
 *       door opens its space, shuts again, never on somebody, and nothing leaks out of the shell (a wall that nothing opened was a real
 *       live bug in zone 6);</li>
 *   <li>{@link #toegang}: the quest action, the gate per player, the way back, put before the gate without access, the lift's hatch;</li>
 *   <li>the three bosses: their mechanic for one player and for a group, that nothing gets stuck, defeat = the doors and the meld.</li>
 * </ol>
 */
public class Z8KerkerGameTests {
    private static final String B = "z8_kerker";

    private static ServerPlayer speler(GameTestHelper helper, Vec3 waar, boolean creatief) {
        ServerPlayer p = GuhMockPlayer.of(helper);
        p.setGameMode(creatief ? GameType.CREATIVE : GameType.SURVIVAL);
        p.snapTo(waar.x, waar.y, waar.z);
        Spelers.data(p).vads = Spelers.maxVads(p);
        return p;
    }

    private static void vloer(GameTestHelper helper, int r) {
        ServerLevel sl = helper.getLevel();
        BlockPos m = helper.absolutePos(new BlockPos(1, 1, 1));
        for (int x = -r; x <= r; x++) {
            for (int z = -r; z <= r; z++) {
                sl.setBlock(m.offset(x, 0, z), Blocks.STONE_BRICKS.defaultBlockState(), 2);
                for (int y = 1; y < 6; y++) {
                    if (!sl.getBlockState(m.offset(x, y, z)).isAir()) {
                        sl.setBlock(m.offset(x, y, z), Blocks.AIR.defaultBlockState(), 2);
                    }
                }
            }
        }
    }

    private static Vec3 midden(GameTestHelper helper) {
        return Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(1, 2, 1)));
    }

    private static <T extends Z8Baas> T zet(ServerLevel sl, EntityType<T> type, Vec3 c, int lv, ServerPlayer... wie) {
        T b = type.create(sl, EntitySpawnReason.COMMAND);
        b.snapTo(c.x, c.y, c.z, 0, 0);
        b.stelIn(lv, null, false, Set.of());
        b.zetThuis(c);
        List<ServerPlayer> l = List.of(wie);
        b.testFilter = l::contains;
        sl.addFreshEntity(b);
        return b;
    }

    // ==================================================================================================== the doors
    /** Can you stand with your feet in this cell (slabs, carpets and stairs count as standable)? */
    private static boolean staan(ServerLevel sl, BlockPos p) {
        BlockState s = sl.getBlockState(p);
        VoxelShape v = s.getCollisionShape(sl, p);
        if (!v.isEmpty() && v.max(Direction.Axis.Y) > 0.51 && !(s.getBlock() instanceof StairBlock)) {
            return false;
        }
        if (!sl.getBlockState(p.above()).getCollisionShape(sl, p.above()).isEmpty()) {
            return false;
        }
        return !v.isEmpty() || !sl.getBlockState(p.below()).getCollisionShape(sl, p.below()).isEmpty();
    }

    /** Everywhere you can walk to inside the dungeon (the opening to the ruin's shaft is left alone). */
    private static Set<BlockPos> loop(ServerLevel sl, BlockPos van) {
        Set<BlockPos> uit = new HashSet<>();
        ArrayDeque<BlockPos> q = new ArrayDeque<>(List.of(van));
        uit.add(van);
        while (!q.isEmpty()) {
            BlockPos p = q.poll();
            for (Direction d : Direction.Plane.HORIZONTAL) {
                for (int dy = 1; dy >= -2; dy--) {
                    BlockPos n = p.relative(d).above(dy);
                    if (n.getZ() >= -306 && n.getY() >= 58 && n.getX() > 5326) {
                        continue;   // (towards the shaft of the ruin, slice veld)
                    }
                    if (!uit.contains(n) && staan(sl, n)) {
                        uit.add(n);
                        q.add(n);
                    }
                }
            }
        }
        return uit;
    }

    @GuhTest(template = "empty", batch = B + "_deuren", timeoutTicks = 200)
    public static void deurenregister(GameTestHelper helper) {
        ServerLevel sl = helper.getLevel();
        helper.assertTrue(KroonBouw.bouw(sl, true) && KroonBouw.gebouwd(sl), "the template is there and placed");
        Language t = Language.getInstance();
        for (Kroonruine.Deur d : Kroonruine.DEUREN) {
            var rij = Z8Deuren.ALLE.stream().filter(x -> x.id().equals(d.id())).toList();
            helper.assertTrue(rij.size() == 1 && rij.get(0).van().equals(d.van()) && rij.get(0).tot().equals(d.tot()) && !rij.get(0).opent().isBlank(), d.id() + ": one row");
            helper.assertTrue(t.has("vadsrijk.z8kerker.deur.dicht." + d.id().substring("z8_kerker_".length())), d.id() + ": the line why not");
            helper.assertTrue(d.arena() == null || Arenas.van(d.arena()) != null, d.id() + ": its boss arena exists");
            helper.assertTrue(d.vooraan(Vec3.atBottomCenterOf(d.voor())) && !d.vooraan(Vec3.atBottomCenterOf(d.achter())), d.id() + ": front and back");
            for (BlockPos p : BlockPos.betweenClosed(d.van(), d.tot())) {
                helper.assertTrue(!sl.getBlockState(p).isAir(), d.id() + " is shut in the build: " + p.toShortString());
            }
            helper.assertTrue(staan(sl, d.voor()) && staan(sl, d.achter()), d.id() + ": room to stand on both sides");
        }
        BlockPos tafel = new BlockPos(5330, 30, -290);
        // everything shut: four separate spaces
        BlockPos[] plek = {POORT_VOOR, WAKKER_A, WAKKER_B, WAKKER_HAL};
        for (int i = 0; i < 4; i++) {
            Set<BlockPos> l = loop(sl, plek[i]);
            for (int j = 0; j < 4; j++) {
                helper.assertTrue(l.contains(plek[j]) == (i == j), "all shut: from " + plek[i].toShortString() + " to " + plek[j].toShortString());
            }
            // the two sides of the doors round this space are in it, so nobody is ever without a door to click
            if (i > 0) {
                helper.assertTrue(l.contains(Kroonruine.DEUREN.get(i - 1).achter()), "space " + i + ": its door back is in reach");
            }
            if (i < 3) {
                helper.assertTrue(l.contains(Kroonruine.DEUREN.get(i).voor()), "space " + i + ": its door on is in reach");
            }
        }
        // each door alone opens exactly the next space, and shuts it again
        for (int i = 0; i < 3; i++) {
            Kroonruine.Deur d = Kroonruine.DEUREN.get(i);
            helper.assertTrue(Kroonruine.zet(sl, d, true) && Kroonruine.open(d, sl), d.id() + " opens");
            Set<BlockPos> l = loop(sl, plek[i]);
            helper.assertTrue(l.contains(plek[i + 1]) && (i == 2 || !l.contains(plek[i + 2])), d.id() + " opens the space behind it and no more");
            helper.assertTrue(Kroonruine.zet(sl, d, false) && !Kroonruine.open(d, sl), d.id() + " shuts again");
            helper.assertTrue(!loop(sl, plek[i]).contains(plek[i + 1]), d.id() + " is shut");
        }
        // all open: from the waiting room to the table and the lift; nothing outside the box
        for (Kroonruine.Deur d : Kroonruine.DEUREN) {
            Kroonruine.zet(sl, d, true);
        }
        Set<BlockPos> alles = loop(sl, POORT_VOOR);
        helper.assertTrue(alles.contains(tafel) && alles.contains(LIFT) && alles.contains(WAKKER_B), "all open: the table and the lift");
        for (BlockPos p : alles) {
            helper.assertTrue(p.getX() >= MIN_X && p.getX() <= MAX_X && p.getZ() >= MIN_Z && p.getZ() <= MAX_Z && p.getY() >= 20 && p.getY() <= 64, "leaks out at " + p.toShortString());
        }
        helper.assertTrue(alles.size() > 1500, "a real dungeon: " + alles.size());
        // a door never shuts on somebody
        ServerPlayer p = speler(helper, Vec3.atBottomCenterOf(new BlockPos(5285, 49, -299)), false);
        helper.assertTrue(!Kroonruine.zet(sl, Kroonruine.NA_U, false) && Kroonruine.open(Kroonruine.NA_U, sl), "somebody stands in it: it waits");
        p.snapTo(5285.5, 49, -305);
        for (Kroonruine.Deur d : Kroonruine.DEUREN) {
            helper.assertTrue(Kroonruine.zet(sl, d, false), d.id() + " shut");
        }
        // the spots
        helper.assertTrue(in(WAKKER_A.getX(), WAKKER_A.getY(), WAKKER_A.getZ()) && in(POORT_ACHTER.getX() + .5, 60, POORT_ACHTER.getZ() + .5) && in(LIFT.getX(), LIFT.getY(), LIFT.getZ())
                && !in(POORT_VOOR.getX() + .5, 60, POORT_VOOR.getZ() + .5) && !in(5331.5, 60, -302.5) && !in(BOVEN.getX(), BOVEN.getY(), BOVEN.getZ()), "inside / outside");
        for (int i = 0; i < STOELEN.size(); i++) {
            BlockPos s = BlockPos.containing(stoel(i));
            helper.assertTrue(sl.getBlockState(s).getBlock() instanceof StairBlock, "chair " + i + " at " + s.toShortString());
        }
        helper.assertTrue(Spawners.alle().stream().filter(s -> s.id().startsWith("z8kerker:")).count() >= 4, "the little armours");
        helper.assertTrue(nl.juiced.guhs.feature.vadsrijk.stadsleven.StadsLeven.geenLeven(Vec3.atBottomCenterOf(HAL)), "no town life down there");
        helper.succeed();
    }

    /** The boss's state drives its door; whoever beat it passes by a click, others do not; back out always. */
    @GuhTest(template = "empty", batch = B + "_door", timeoutTicks = 80)
    public static void toegang(GameTestHelper helper) {
        ServerLevel sl = helper.getLevel();
        sl.getChunk(POORT_VOOR);
        sl.getChunk(POORT_ACHTER);
        ServerPlayer p = speler(helper, Vec3.atBottomCenterOf(POORT_VOOR), false), q = speler(helper, Vec3.atBottomCenterOf(POORT_VOOR), false);
        Questlog.wisAlles(p);
        Questlog.wisAlles(q);
        Spelers.data(p).gezien.remove(Z8KerkerToegang.OPEN);
        Spelers.data(p).gezien.remove(Z8KerkerToegang.KLAAR);
        Spelers.data(q).gezien.remove(Z8KerkerToegang.OPEN);
        Spelers.data(q).gezien.remove(Z8KerkerToegang.KLAAR);
        helper.assertTrue(QuestMotor.ACTIES.containsKey(Z8Ids.ACTIE_KERKER) && !Z8KerkerToegang.open(p), "closed before hq05");
        helper.assertTrue(!Kroonruine.doorDeur(sl, p, Kroonruine.POORT) || Z8KerkerToegang.beheerder(p), "the gate stays shut");
        p.snapTo(POORT_VOOR.getX() + .5, 60, POORT_VOOR.getZ() + .5);
        QuestMotor.ACTIES.get(Z8Ids.ACTIE_KERKER).accept(p, "open");
        helper.assertTrue(Z8KerkerToegang.open(p) && !Z8KerkerToegang.open(q), "z8_kerker:open, per player (and kept: it is in his data)");
        helper.assertTrue(Kroonruine.doorDeur(sl, p, Kroonruine.POORT) && in(p.getX(), p.getY(), p.getZ()), "through the gate: " + p.position());
        helper.assertTrue(Kroonruine.doorDeur(sl, p, Kroonruine.POORT) && !in(p.getX(), p.getY(), p.getZ()), "and back: " + p.position());
        QuestMotor.ACTIES.get(Z8Ids.ACTIE_KERKER).accept(p, "dicht");
        p.snapTo(POORT_ACHTER.getX() + .5, 60, POORT_ACHTER.getZ() + .5);
        helper.assertTrue(Kroonruine.doorDeur(sl, p, Kroonruine.POORT), "nobody is ever locked in");
        // the flags of the quest itself do it too
        Questlog.zetVlag(q, Z8Ids.VLAG_KLAAR, true);
        helper.assertTrue(Z8KerkerToegang.open(q) && Z8KerkerToegang.geweest(q), "after hq05 it stays open");
        Questlog.zetVlag(q, Z8Ids.VLAG_KLAAR, false);
        // the NA U door: who beat the guards
        Kroonruine.VERSLAGEN.remove(p.getUUID());
        Kroonruine.VERSLAGEN.remove(q.getUUID());
        Kroonruine.verslagen(sl, Z8KerkerRegistry.ARENA_DEURWACHTERS, List.of(p));
        helper.assertTrue(Kroonruine.magDoor(p, Kroonruine.NA_U) && !Kroonruine.magDoor(q, Kroonruine.NA_U) && !Kroonruine.magDoor(p, Kroonruine.KRUIMELS), "per player, per boss");
        p.snapTo(5285.5, 49, -301.5);
        helper.assertTrue(Kroonruine.doorDeur(sl, p, Kroonruine.NA_U) && p.getZ() > -299, "a click takes him through: " + p.position());
        q.snapTo(5285.5, 49, -296.5);
        helper.assertTrue(Kroonruine.doorDeur(sl, q, Kroonruine.NA_U) && q.getZ() < -299, "from the far side always back: " + q.position());
        Questlog.wisAlles(p);
        Questlog.wisAlles(q);
        helper.succeed();
    }

    // ==================================================================================================== the bosses
    @GuhTest(template = "empty", batch = B + "_deurwachters", timeoutTicks = 200)
    public static void deurwachters(GameTestHelper helper) {
        ServerLevel sl = helper.getLevel();
        vloer(helper, 14);
        Vec3 c = midden(helper);
        ServerPlayer p = speler(helper, c.add(0, 0, -6), true);
        Deurwachters d = zet(sl, Z8KerkerRegistry.DEURWACHTERS.get(), c, 79, p);
        helper.assertTrue(Deurwachters.venster(1) > Deurwachters.venster(2) && Deurwachters.venster(2) > Deurwachters.venster(4), "solo has the longest time");
        helper.runAfterDelay(10, () -> {
            d.hak(sl, true);
            d.buig(sl);
            d.dans(sl, p);
            d.krijgSchade(d.maxVads() * 0.51, p);
            helper.assertTrue(d.fase() == 2 && d.aanDeDeur() && d.doelen(Z8KerkerRegistry.DUWPLEK.get()).size() == 2, "at half: before the door, two backs to push");
            double voor = d.vads();
            d.krijgSchade(5000, p);
            helper.assertTrue(d.vads() == voor, "untouchable");
            List<Z3Doel> l = d.doelen(Z8KerkerRegistry.DUWPLEK.get());
            d.doelGebruikt(l.get(0), p);
            d.doelGebruikt(l.get(0), p);
            helper.assertTrue(d.aanDeDeur(), "the same one twice is not enough");
            d.doelGebruikt(l.get(1), p);
            helper.assertTrue(!d.aanDeDeur() && d.samen == 1 && d.doelen(Z8KerkerRegistry.DUWPLEK.get()).isEmpty(), "both: together through the door");
            Kroonruine.VERSLAGEN.remove(p.getUUID());
        });
        helper.runAfterDelay(150, () -> {
            helper.assertTrue(d.hakken >= 1 && d.buigingen >= 1 && d.dansen >= 1, "moves");
            d.krijgSchade(d.maxVads(), p);
            helper.assertTrue(d.geplofd(), "cheered up (a big hit passes the 20 % too)");
            helper.assertTrue(Kroonruine.VERSLAGEN.containsKey(p.getUUID()) && Kroonruine.VERSLAGEN.get(p.getUUID()).containsKey(Z8KerkerRegistry.ARENA_DEURWACHTERS),
                    "the door knows him");
            d.discard();
            helper.succeed();
        });
    }

    /** Nobody pushes: they give up (never stuck). */
    @GuhTest(template = "empty", batch = B + "_deurwachters_vast", timeoutTicks = 800)
    public static void deurwachtersNooitVast(GameTestHelper helper) {
        ServerLevel sl = helper.getLevel();
        vloer(helper, 14);
        Vec3 c = midden(helper);
        ServerPlayer p = speler(helper, c.add(0, 0, -6), true);
        Deurwachters d = zet(sl, Z8KerkerRegistry.DEURWACHTERS.get(), c, 79, p);
        d.zetThuis(c.add(0, 0, -8));   // (they stand 8 blocks south of the middle: in the test's own, ticking chunk)
        d.samenDoor(sl);
        helper.runAfterDelay(Deurwachters.OPGEVEN + 60, () -> {
            helper.assertTrue(!d.aanDeDeur(), "they gave up by themselves");
            d.discard();
            helper.succeed();
        });
    }

    @GuhTest(template = "empty", batch = B + "_kruimels", timeoutTicks = 200)
    public static void kruimelwacht(GameTestHelper helper) {
        ServerLevel sl = helper.getLevel();
        vloer(helper, 14);
        Vec3 c = midden(helper);
        ServerPlayer p = speler(helper, c.add(0, 0, 4), true);
        Kruimelwacht k = zet(sl, Z8KerkerRegistry.KRUIMELS.get(), c, 79, p);
        helper.assertTrue(Kruimelwacht.hopenVoor(1) == 3 && Kruimelwacht.hopenVoor(5) == 5, "heaps by group size");
        helper.runAfterDelay(10, () -> {
            k.veeg(sl, p);
            k.wolk(sl);
            k.mors(sl, p);
            k.krijgSchade(k.maxVads() * 0.41, p);
            helper.assertTrue(k.fase() == 2 && k.hopen() == 3, "three heaps solo: " + k.hopen());
            double voor = k.vads();
            k.krijgSchade(1000, p);
            helper.assertTrue(Math.abs(voor - k.vads() - 350) < 5, "hardly touched behind the heaps: " + (voor - k.vads()));
            List<Z3Doel> l = k.doelen(Z8KerkerRegistry.KRUIMELHOOP.get());
            for (int i = 0; i < Kruimelwacht.VEEG_KLIKKEN; i++) {
                k.doelGebruikt(l.get(0), p);
            }
            helper.assertTrue(k.hopen() == 2, "three clicks sweep one away");
            l.get(1).krijgSchade(1e9, p);
            l.get(2).krijgSchade(1e9, p);
            helper.assertTrue(k.hopen() == 0 && k.hopenWeg == 3, "the others hit apart");
            voor = k.vads();
            k.krijgSchade(1000, p);
            helper.assertTrue(voor - k.vads() > 1400, "upset: +50 %: " + (voor - k.vads()));
        });
        helper.runAfterDelay(120, () -> {
            helper.assertTrue(k.vegen >= 1 && k.wolken >= 1 && k.morsen >= 1, "moves");
            k.krijgSchade(k.maxVads() * 3, p);
            helper.assertTrue(k.geplofd(), "cheered up");
            helper.assertTrue(sl.getEntitiesOfClass(nl.juiced.guhs.feature.vadsrijk.kern.mob.VadsrijkMob.class, k.getBoundingBox().inflate(24),
                    m -> "z8kerker:kruimels#hulp".equals(m.spawner) && !m.isRemoved()).isEmpty(), "his helpers are gone");
            k.discard();
            helper.succeed();
        });
    }

    /** Asleep until somebody taps it; sit together (one chair each); three misses and it finds itself; the meld and the key at the end. */
    @GuhTest(template = "empty", batch = B + "_harnas", timeoutTicks = 400)
    public static void legeHarnas(GameTestHelper helper) {
        ServerLevel sl = helper.getLevel();
        vloer(helper, 18);
        Vec3 c = midden(helper);
        ServerPlayer p = speler(helper, c.add(0, 0, -9), true);
        LegeHarnas h = zet(sl, Z8KerkerRegistry.HARNAS.get(), c, 80, p);
        Spelers.data(p).gezien.remove(Z8KerkerToegang.KLAAR);
        helper.runAfterDelay(130, () -> {
            helper.assertTrue(!h.wakker() && h.wacht() && !h.magIntro(p), "it waits: coming to sit is safe");
            helper.assertTrue(h.messen + h.handen + h.laarzen + h.helmen + h.knabbels + h.aanvallenGedaan == 0 && h.position().distanceTo(c) < 0.5,
                    "asleep it does nothing and goes nowhere: " + h.position());
            double voor = h.vads();
            h.krijgSchade(5000, p);
            helper.assertTrue(h.vads() == voor, "no hits before it is tapped");
            h.maakWakker(p);
            helper.assertTrue(h.wakker() && !h.wacht(), "awake");
            h.krijgSchade(h.maxVads() * 0.35, p);
            helper.assertTrue(h.fase() == 2 && h.uiteen() && h.stoelenNu().size() == 1, "66 %: in pieces, one chair for one player");
            voor = h.vads();
            h.krijgSchade(5000, p);
            helper.assertTrue(h.vads() == voor, "untouchable in pieces");
            helper.assertTrue(!h.iedereenZit(), "not sitting yet");
            h.bel(sl);
            helper.assertTrue(h.mis == 1 && h.uiteen(), "missed: again");
            Vec3 s = h.stoel(h.stoelenNu().get(0));
            p.snapTo(s.x, s.y, s.z);
            helper.assertTrue(h.iedereenZit(), "on the chair");
            h.bel(sl);
            helper.assertTrue(!h.uiteen() && h.samen == 1 && h.doelen(Z8KerkerRegistry.KUSSEN.get()).isEmpty(), "klik, klak, klok");
            p.snapTo(c.x, c.y, c.z - 9);
            h.uitElkaar(sl);
            h.bel(sl);
            h.bel(sl);
            helper.assertTrue(!h.uiteen(), "after three misses in this phase it finds itself: " + h.mis);
            helper.assertTrue(LegeHarnas.stoelenVoor(3) == 3 && LegeHarnas.stoelenVoor(20) == STOELEN.size(), "a chair for everybody");
            h.mes(sl, p);
            h.handschoenen(sl, List.of(p));
            h.laarzen(sl, p);
            h.helm(sl, p);
            h.knabbel(sl, p);
        });
        helper.runAfterDelay(280, () -> {
            // (awake it also picks moves of its own in these ticks, when its spot lies in a ticking chunk: at least one of each)
            helper.assertTrue(h.messen >= 1 && h.handen >= 1 && h.laarzen >= 1 && h.helmen >= 1 && h.knabbels >= 1, "moves: " + h.messen + "/" + h.handen + "/"
                    + h.laarzen + "/" + h.helmen + "/" + h.knabbels);
            h.krijgSchade(h.vads() - h.maxVads() * 0.32, p);
            helper.assertTrue(h.fase() == 3 && h.uiteen(), "33 %: again: " + h.fase());
            Vec3 s = h.stoel(h.stoelenNu().get(0));
            p.snapTo(s.x, s.y, s.z);
            h.bel(sl);
            h.krijgSchade(h.maxVads(), p);
            helper.assertTrue(h.geplofd() && !h.uiteen() && Z8KerkerToegang.geweest(p), "cheered up: the lift knows him");
            h.discard();
            helper.succeed();
        });
    }

    /** Two players: both on a chair of their own; both on the same one is not enough. */
    @GuhTest(template = "empty", batch = B + "_harnas_samen", timeoutTicks = 60)
    public static void harnasMetTwee(GameTestHelper helper) {
        ServerLevel sl = helper.getLevel();
        vloer(helper, 18);
        Vec3 c = midden(helper);
        ServerPlayer p = speler(helper, c.add(0, 0, -9), false), q = speler(helper, c.add(1, 0, -9), false);
        LegeHarnas h = zet(sl, Z8KerkerRegistry.HARNAS.get(), c, 80, p, q);
        helper.runAfterDelay(5, () -> {
            h.maakWakker(p);
            h.uitElkaar(sl);
            helper.assertTrue(h.strijders().size() == 2 && h.stoelenNu().size() == 2, "two chairs for two: " + h.strijders().size() + "/" + h.stoelenNu().size());
            Vec3 a = h.stoel(h.stoelenNu().get(0)), b = h.stoel(h.stoelenNu().get(1));
            p.snapTo(a.x, a.y, a.z);
            q.snapTo(a.x, a.y, a.z);
            helper.assertTrue(!h.iedereenZit(), "both on one chair: no");
            q.snapTo(b.x, b.y, b.z);
            helper.assertTrue(h.iedereenZit(), "each his own: yes");
            h.discard();
            helper.succeed();
        });
    }
}
