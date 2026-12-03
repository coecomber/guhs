package nl.juiced.guhs.feature.vadsrijk.zone7.kerker;

import java.util.List;
import java.util.Map;
import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.locale.Language;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.dungeon.DungeonDeur;
import nl.juiced.guhs.feature.vadsrijk.dungeon.DungeonDeurData;
import nl.juiced.guhs.feature.vadsrijk.dungeon.Dungeons;
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;
import nl.juiced.guhs.feature.vadsrijk.kern.baas.Arenas;
import nl.juiced.guhs.feature.vadsrijk.npc.QuestMotor;
import nl.juiced.guhs.feature.vadsrijk.zone7.kerker.baas.Boorkop;
import nl.juiced.guhs.feature.vadsrijk.zone7.kerker.baas.GroteDemper;
import nl.juiced.guhs.feature.vadsrijk.zone7.kerker.baas.Ketelsmoor;
import nl.juiced.guhs.gametest.GuhMockPlayer;
import nl.juiced.guhs.gametest.GuhTest;

/**
 * Zone 7 kerker slice (batch vadsrijk_z7kerker), three focused tests:
 * <ol>
 *   <li>the string contract and the data: the actions {@code z7_kerker} / {@code z7_grot} open/close, the arenas, the Kopermijn as
 *       a dungeon with its copper door, the mine's rooms (shaft, stops, Boorput, the secret), the group scaling rules, the texts;</li>
 *   <li>the lift cage: built at the Liftstation, open to the south with its gangway, shut, one block down (new floor first);</li>
 *   <li>the bosses: Ketelsmoor's boilers scale with the fighters, De Grote Demper's blanket comes off quarter by quarter, the
 *       Boorkop is immune under the floor and its HP follows the run's group.</li>
 * </ol>
 */
public class Z7KerkerGameTests {
    private static final String B = "vadsrijk_z7kerker";

    private static ServerPlayer speler(GameTestHelper helper, Vec3 waar, boolean creatief) {
        ServerPlayer p = GuhMockPlayer.of(helper);
        p.setGameMode(creatief ? GameType.CREATIVE : GameType.SURVIVAL);
        p.snapTo(waar.x, waar.y, waar.z);
        Spelers.data(p).vads = Spelers.maxVads(p);
        return p;
    }

    @GuhTest(template = "empty", batch = B, timeoutTicks = 100)
    public static void contractEnData(GameTestHelper helper) {
        ServerPlayer p = speler(helper, Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(1, 2, 1))), false);
        Spelers.data(p).gezien.remove(Z7Toegang.KERKER);
        helper.assertTrue(QuestMotor.ACTIES.containsKey("z7_kerker") && QuestMotor.ACTIES.containsKey("z7_grot"), "both actions registered");
        helper.assertTrue(!Z7Toegang.kerker(p), "no access before step 4");
        QuestMotor.ACTIES.get("z7_kerker").accept(p, "open");
        helper.assertTrue(Z7Toegang.kerker(p), "z7_kerker:open opens the hatch");
        QuestMotor.ACTIES.get("z7_kerker").accept(p, "dicht");
        helper.assertTrue(!Z7Toegang.kerker(p), "z7_kerker:dicht closes it");
        QuestMotor.ACTIES.get("z7_grot").accept(p, "open");
        helper.assertTrue(Z7Toegang.grot(p) && Spelers.data(p).gezien.contains(Z7Toegang.GROT), "z7_grot:open marks the mine");
        Spelers.data(p).gezien.remove(Z7Toegang.GROT);
        for (String a : List.of(Z7KerkerRegistry.ARENA_KETEL, Z7KerkerRegistry.ARENA_RADER, Z7KerkerRegistry.ARENA_KERN)) {
            helper.assertTrue(Arenas.van(a) != null, "arena " + a);
        }
        helper.assertTrue(!Arenas.van(Z7KerkerRegistry.ARENA_KETEL).overlapt(Arenas.van(Z7KerkerRegistry.ARENA_KERN)), "arenas apart");
        // the mine as a dungeon behind its copper door
        helper.assertTrue(Dungeons.van(Z7KerkerPlekken.MIJN) != null && Dungeons.van(Z7KerkerPlekken.MIJN).zone() == 7, "De Kopermijn is a zone-7 dungeon");
        DungeonDeurData.Deur d = DungeonDeur.hoofd(Z7KerkerPlekken.MIJN);
        helper.assertTrue(d != null && d.thema().equals("koper"), "its copper door");
        helper.assertTrue(!Z7KerkerPlekken.inMijn(d.voor().getX(), d.voor().getY(), d.voor().getZ()) && Z7KerkerPlekken.inMijn(d.binnen().getX(),
                d.binnen().getY(), d.binnen().getZ()), "outside / inside of the door");
        Set<Long> r = MijnBouw.ruimte();
        for (int s = 0; s < Z7KerkerPlekken.STOP_Y.length; s++) {
            BlockPos c = new BlockPos(Z7KerkerPlekken.SCHACHT_X, Z7KerkerPlekken.STOP_Y[s] + 1, Z7KerkerPlekken.SCHACHT_Z);
            helper.assertTrue(r.contains(c.asLong()) && r.contains(c.above(2).asLong()), "shaft air at stop " + s);
            BlockPos g = Z7KerkerPlekken.galerij(s);
            if (g != null) {
                helper.assertTrue(r.contains(g.asLong()) && !r.contains(g.below().asLong()), "gallery " + s + " with a floor");
            }
        }
        helper.assertTrue(!r.contains(new BlockPos(Z7KerkerPlekken.SCHACHT_X, Z7KerkerPlekken.STOP_Y[4], Z7KerkerPlekken.SCHACHT_Z).asLong()), "the Boorput has a floor");
        helper.assertTrue(r.contains(Z7KerkerPlekken.SCHEUR.asLong()) && r.contains(Z7KerkerPlekken.GUHRAD_KAMER.asLong()), "the secret crack and room");
        for (long l : r) {
            BlockPos b = BlockPos.of(l);
            helper.assertTrue(Z7KerkerPlekken.inMijn(b.getX(), b.getY(), b.getZ()), "every room cell inside the mine's box: " + b.toShortString());
            helper.assertTrue(!MijnBouw.tunnel(b.getX(), b.getY(), b.getZ()), "never in the tiles' entrance tunnel: " + b.toShortString());
        }
        // the group scaling (Ronde 14-15: solo doable, slower to close and fewer Dempers; in a group you split up)
        helper.assertTrue(Kopermijn.golfVoor(1, 1).size() < Kopermijn.golfVoor(1, 4).size(), "bigger waves for a bigger group");
        helper.assertTrue(Kopermijn.golfVoor(3, 1).stream().anyMatch(Kopermijn.Golflid::elite), "the elite at stop 3");
        // the texts
        Language t = Language.getInstance();
        for (String k : List.of("vadsrijk.z7kerker.baas.grote_demper", "vadsrijk.z7kerker.baas.grote_demper.onder", "vadsrijk.z7grot.naam",
                "vadsrijk.z7grot.stop.3", "vadsrijk.z7grot.geheim.titel", "entity.guhs.vr_z7_baas_boorkop", "effect.guhs.vr_z7_gedempt",
                "vadsrijk.z7kerker.tip.ketelsmoor", "entity.guhs.vr_z7kerker_dekenhaak")) {
            helper.assertTrue(t.has(k), "text " + k);
        }
        helper.succeed();
    }

    @GuhTest(template = "empty", batch = B + "_lift", timeoutTicks = 100)
    public static void liftkooi(GameTestHelper helper) {
        ServerLevel sl = helper.getLevel();
        int f = Z7KerkerPlekken.STOP_Y[0];
        int x = Z7KerkerPlekken.SCHACHT_X, z = Z7KerkerPlekken.SCHACHT_Z, h = Z7KerkerPlekken.KOOI_HALF;
        Liftkooi.wisAlles(sl);
        Liftkooi.bouwOp(sl, 0, true);
        helper.assertTrue(sl.getBlockState(new BlockPos(x, f, z)).is(Blocks.WAXED_CUT_COPPER), "the cage floor");
        BlockState zuid = sl.getBlockState(new BlockPos(x, f + 2, z + h));
        BlockState noord = sl.getBlockState(new BlockPos(x, f + 2, z - h));
        helper.assertTrue(zuid.isAir() && !noord.isAir(), "open to the south (the Liftstation), bars on the north");
        helper.assertTrue(!sl.getBlockState(new BlockPos(x, f, z + Z7KerkerPlekken.SCHACHT_HALF)).isAir(), "the gangway over the gap");
        int g = Z7KerkerPlekken.SCHACHT_HALF;
        helper.assertTrue(!sl.getBlockState(new BlockPos(x + h, f, z + g)).isAir() && !sl.getBlockState(new BlockPos(x - h, f, z + g)).isAir(),
                "113: the gangway spans the cage's whole side");
        helper.assertTrue(!sl.getBlockState(new BlockPos(x + g, f + 1, z + g)).isAir() && !sl.getBlockState(new BlockPos(x - g, f + 2, z + g)).isAir(),
                "113: a railing closes the gap at both ends of the gangway");
        Map<BlockPos, BlockState> dicht = Liftkooi.blokken(f, -2);
        helper.assertTrue(dicht.containsKey(new BlockPos(x, f + 2, z + h)), "shut: bars all round");
        Liftkooi.deur(sl, f, 0, -2);
        helper.assertTrue(!sl.getBlockState(new BlockPos(x, f + 2, z + h)).isAir(), "the door shuts");
        helper.assertTrue(sl.getBlockState(new BlockPos(x, f, z + Z7KerkerPlekken.SCHACHT_HALF)).isAir(), "the gangway goes");
        helper.assertTrue(sl.getBlockState(new BlockPos(x + Z7KerkerPlekken.SCHACHT_HALF, f + 1, z + Z7KerkerPlekken.SCHACHT_HALF)).isAir(), "and its railing");
        Liftkooi.stap(sl, f, -1, List.of());
        helper.assertTrue(sl.getBlockState(new BlockPos(x, f - 1, z)).is(Blocks.WAXED_CUT_COPPER) && sl.getBlockState(new BlockPos(x, f, z)).isAir(),
                "one block down: the new floor, the old one gone");
        helper.assertTrue(sl.getBlockState(new BlockPos(x + 1, f + 4, z)).isAir() && !sl.getBlockState(new BlockPos(x + 1, f + 3, z)).isAir(), "the roof came along (the chain hangs above the middle)");
        Liftkooi.wisAlles(sl);
        helper.assertTrue(sl.getBlockState(new BlockPos(x, f - 1, z)).isAir(), "a reset clears the cage");
        helper.succeed();
    }

    @GuhTest(template = "empty", batch = B + "_bazen", timeoutTicks = 200)
    public static void bazen(GameTestHelper helper) {
        ServerLevel sl = helper.getLevel();
        Vec3 c = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(1, 2, 1)));
        for (int dx = -6; dx <= 6; dx++) {
            for (int dz = -6; dz <= 6; dz++) {
                sl.setBlock(BlockPos.containing(c).offset(dx, -1, dz), Blocks.TUFF_BRICKS.defaultBlockState(), 2);
            }
        }
        ServerPlayer p = speler(helper, c.add(4, 0, 0), true);
        Ketelsmoor k = Z7KerkerRegistry.KETELSMOOR.get().create(sl, EntitySpawnReason.COMMAND);
        k.snapTo(c.x, c.y, c.z, 0, 0);
        k.stelIn(66, null, false, Set.of());
        k.zetThuis(c);
        k.testFilter = q -> q == p;
        sl.addFreshEntity(k);
        Boorkop b1 = Z7KerkerRegistry.BOORKOP.get().create(sl, EntitySpawnReason.COMMAND), b3 = Z7KerkerRegistry.BOORKOP.get().create(sl, EntitySpawnReason.COMMAND);
        for (Boorkop b : List.of(b1, b3)) {
            b.snapTo(c.x - 3, c.y, c.z - 3, 0, 0);
            b.stelIn(68, null, false, Set.of());
        }
        b1.vasteSpelers = 1;
        b3.vasteSpelers = 3;
        b1.schaal(1);
        b3.schaal(3);
        helper.assertTrue(b3.maxVads() > b1.maxVads() * 2, "the Boorkop's HP follows the run's group (" + b1.maxVads() + " / " + b3.maxVads() + ")");
        // the blanket over the core, at its real spot (the chunk is loaded for the test)
        sl.getChunk(Z7KerkerPlekken.KERN);
        GroteDemper.dekenOp(sl);
        int vol = GroteDemper.dekenOver(sl);
        helper.assertTrue(vol > 20, "the blanket lies on the core (" + vol + ")");
        GroteDemper.dekenEraf(sl, 0);
        int na = GroteDemper.dekenOver(sl);
        helper.assertTrue(na < vol && na > vol / 2, "a quarter off (" + vol + " -> " + na + ")");
        GroteDemper.dekenEraf(sl, -1);
        helper.assertTrue(GroteDemper.dekenOver(sl) == 0, "all off when beaten");
        helper.runAfterDelay(10, () -> {
            helper.assertTrue(k.tegelijk() == 1 && k.drukTijd() >= 200, "solo: one boiler at a time with a long time (" + k.drukTijd() + ")");
            k.discard();
            helper.succeed();
        });
    }

    /** 113-kerkerfix: no town life (guhs, Blubs, town animals, ijscoguh) in the dungeons and raid pockets that lie under a town. */
    @GuhTest(template = "empty", batch = B + "_leven", timeoutTicks = 100)
    public static void geenStadslevenInKerkers(GameTestHelper helper) {
        Vec3 ketel = Vec3.atBottomCenterOf(Z7KerkerPlekken.KETELZAAL), kern = Vec3.atBottomCenterOf(Z7KerkerPlekken.KERNHAL);
        helper.assertTrue(nl.juiced.guhs.feature.vadsrijk.stadsleven.Steden.op(ketel) != null, "(the cause: the Hart lies in Vadswatt's town area)");
        for (Vec3 v : List.of(ketel, kern, Vec3.atBottomCenterOf(Z7KerkerPlekken.AANKOMST), Vec3.atBottomCenterOf(Z7KerkerPlekken.MIJN_BINNEN),
                Vec3.atBottomCenterOf(Z7KerkerPlekken.boorput()), Vec3.atBottomCenterOf(Z7KerkerPlekken.GUHRAD_KAMER),
                Vec3.atBottomCenterOf(nl.juiced.guhs.feature.vadsrijk.zone7.raid.Z7RaidPlekken.anker()).add(0, 2, 0),
                Vec3.atBottomCenterOf(nl.juiced.guhs.feature.vadsrijk.zone6.raid.Z6RaidPlekken.anker()).add(0, 2, 0),
                Vec3.atBottomCenterOf(nl.juiced.guhs.feature.vadsrijk.zone6.wezens.Z6WezensPlekken.KERKER_AANKOMST))) {
            helper.assertTrue(nl.juiced.guhs.feature.vadsrijk.stadsleven.StadsLeven.geenLeven(v), "no town life at " + v);
        }
        BlockPos plein = Z7KerkerPlekken.BOVEN_PLEIN;
        helper.assertTrue(!nl.juiced.guhs.feature.vadsrijk.stadsleven.StadsLeven.geenLeven(Vec3.atBottomCenterOf(plein)), "town life on the Centrale plein above");
        helper.succeed();
    }

    /**
     * 1.12.1: the Tandwielgang's spokes stay on their wheel. Their turn is a partial tag merged into the display (a bare load reset
     * them to 0,0,0 without tags, showing air: 33k orphans on live). Also: such an orphan is recognised ({@link Hart#wees}), and a
     * wheel whose spoke wandered off is rebuilt.
     */
    @GuhTest(template = "empty", batch = B + "_rad", timeoutTicks = 400)
    public static void tandwielSpakenBlijven(GameTestHelper helper) {
        ServerLevel sl = helper.getLevel();
        Vec3 hub = Hart.rad(0)[0];
        sl.getChunk(BlockPos.containing(hub));
        sl.getChunk(BlockPos.ZERO);
        speler(helper, hub.add(0, -3, 0), true);
        wachtOpEntiteiten(helper, hub, 0);
    }

    /** (1.12.1: in a busy run the entity sections of the wheel and of 0,0 load a little later: wait for them, then test) */
    private static void wachtOpEntiteiten(GameTestHelper helper, Vec3 hub, int poging) {
        ServerLevel sl = helper.getLevel();
        boolean klaar = sl.areEntitiesLoaded(net.minecraft.world.level.ChunkPos.containing(BlockPos.containing(hub)).pack())
                && sl.areEntitiesLoaded(net.minecraft.world.level.ChunkPos.containing(BlockPos.ZERO).pack());
        if (!klaar && poging < 30) {
            helper.runAfterDelay(10, () -> wachtOpEntiteiten(helper, hub, poging + 1));
            return;
        }
        helper.assertTrue(klaar, "the entity sections of the wheel and of 0,0 did not load");
        spakenKern(helper, hub);
    }

    private static void spakenKern(GameTestHelper helper, Vec3 hub) {
        ServerLevel sl = helper.getLevel();
        Hart.radenWeg(sl);
        try {
            long nu = sl.getGameTime();
            nu -= Math.floorMod(nu, 4L);
            Hart.raden(sl, nu);
            List<java.util.UUID> eerst = List.copyOf(Hart.RADEN.get(0));
            helper.assertTrue(eerst.size() == Hart.SPAKEN + 1, "wheel 0: " + Hart.SPAKEN + " spokes + hub: " + eerst.size());
            net.minecraft.nbt.CompoundTag tf0 = nl.juiced.guhs.storage.Nbt.saveWithoutId(sl.getEntity(eerst.get(0))).getCompoundOrEmpty("transformation");
            for (long k = 1; k <= 12; k++) {   // (three spoke updates: nu % 4 == 0)
                Hart.raden(sl, nu + k);
            }
            helper.assertTrue(eerst.equals(Hart.RADEN.get(0)), "the same spokes after the updates (no rebuild, no leak)");
            for (Map.Entry<Integer, List<java.util.UUID>> e : Hart.RADEN.entrySet()) {
                Vec3 h = Hart.rad(e.getKey())[0];
                for (java.util.UUID u : e.getValue()) {
                    helper.assertTrue(sl.getEntity(u) instanceof net.minecraft.world.entity.Display.BlockDisplay, "wheel " + e.getKey() + ": a block display");
                    net.minecraft.world.entity.Display.BlockDisplay d = (net.minecraft.world.entity.Display.BlockDisplay) sl.getEntity(u);
                    helper.assertTrue(d.position().distanceToSqr(h) < 1, "wheel " + e.getKey() + ": the spoke stays at its hub, is at " + d.position());
                    helper.assertTrue(d.entityTags().contains(Hart.RAD_TAG), "wheel " + e.getKey() + ": the spoke keeps its tag");
                    String blok = nl.juiced.guhs.storage.Nbt.saveWithoutId(d).getCompoundOrEmpty("block_state").getStringOr("Name", "minecraft:air");
                    helper.assertTrue(!blok.equals("minecraft:air"), "wheel " + e.getKey() + ": the spoke keeps its block: " + blok);
                    helper.assertTrue(!Hart.wees(d), "a living spoke is no orphan");
                }
            }
            net.minecraft.nbt.CompoundTag tf1 = nl.juiced.guhs.storage.Nbt.saveWithoutId(sl.getEntity(eerst.get(0))).getCompoundOrEmpty("transformation");
            helper.assertTrue(!tf0.equals(tf1), "the spoke did turn (its transformation changed)");
            helper.assertTrue(geenSpaakBijNul(sl), "no spoke display near 0,0,0");
            // the old bare load makes exactly the orphan that is recognised; the wheel notices its spoke left and is rebuilt
            net.minecraft.world.entity.Display.BlockDisplay oud = (net.minecraft.world.entity.Display.BlockDisplay) sl.getEntity(eerst.get(0));
            nl.juiced.guhs.storage.Nbt.load(oud, Hart.spaakTag(Hart.draai(Hart.rad(0)[1], 0), (float) Hart.RAD_STRAAL, 0.6f, 4));
            helper.assertTrue(Hart.wees(oud), "the old bare load: at 0,0,0, no tags, air = an orphan (" + oud.position() + ")");
            Hart.raden(sl, nu + 13);
            List<java.util.UUID> nieuw = Hart.RADEN.get(0);
            helper.assertTrue(nieuw != null && nieuw.size() == Hart.SPAKEN + 1 && nieuw.stream().noneMatch(eerst::contains), "a wheel with a wandered spoke is rebuilt");
            for (java.util.UUID u : nieuw) {
                helper.assertTrue(sl.getEntity(u) != null && sl.getEntity(u).position().distanceToSqr(hub) < 1, "the rebuilt spokes are at the hub");
            }
            helper.assertTrue(oud.isRemoved() && geenSpaakBijNul(sl), "the wandered spoke is gone");
        } finally {
            Hart.radenWeg(sl);
        }
        // Hart.wees: only a tagless air block display at 0,0,0
        net.minecraft.world.entity.Display.BlockDisplay wees = net.minecraft.world.entity.EntityType.BLOCK_DISPLAY.create(sl, EntitySpawnReason.TRIGGERED);
        helper.assertTrue(Hart.wees(wees), "a tagless air block display at 0,0,0 is an orphan");
        net.minecraft.world.entity.Display.BlockDisplay steen = net.minecraft.world.entity.EntityType.BLOCK_DISPLAY.create(sl, EntitySpawnReason.TRIGGERED);
        net.minecraft.nbt.CompoundTag st = new net.minecraft.nbt.CompoundTag();
        net.minecraft.nbt.CompoundTag naam = new net.minecraft.nbt.CompoundTag();
        naam.putString("Name", "minecraft:stone");
        st.put("block_state", naam);
        nl.juiced.guhs.storage.Nbt.load(steen, st);
        helper.assertTrue(!Hart.wees(steen), "a block display showing a block is no orphan");
        net.minecraft.world.entity.Display.BlockDisplay getagd = net.minecraft.world.entity.EntityType.BLOCK_DISPLAY.create(sl, EntitySpawnReason.TRIGGERED);
        getagd.addTag(Hart.RAD_TAG);
        helper.assertTrue(!Hart.wees(getagd), "a tagged block display is no orphan");
        net.minecraft.world.entity.Display.BlockDisplay elders = net.minecraft.world.entity.EntityType.BLOCK_DISPLAY.create(sl, EntitySpawnReason.TRIGGERED);
        elders.snapTo(hub.x, hub.y, hub.z, 0, 0);
        helper.assertTrue(!Hart.wees(elders), "away from 0,0,0 no orphan");
        helper.assertTrue(!Hart.wees(net.minecraft.world.entity.EntityType.ITEM_DISPLAY.create(sl, EntitySpawnReason.TRIGGERED)), "only block displays");
        helper.succeed();
    }

    /** No spoke (tagged) or tagless block display within 1.5 blocks of 0,0,0. */
    private static boolean geenSpaakBijNul(ServerLevel sl) {
        return sl.getEntitiesOfClass(net.minecraft.world.entity.Display.BlockDisplay.class, new net.minecraft.world.phys.AABB(-1.5, -1.5, -1.5, 1.5, 1.5, 1.5),
                d -> d.entityTags().isEmpty() || d.entityTags().contains(Hart.RAD_TAG)).isEmpty();
    }

    /** 113-kerkerfix: who falls down the shaft gets the message and is put out of the cave after 10 s. */
    @GuhTest(template = "empty", batch = B + "_val", timeoutTicks = 100)
    public static void gevallenUitDeMijn(GameTestHelper helper) {
        ServerLevel sl = helper.getLevel();
        ServerPlayer p = speler(helper, new Vec3(Z7KerkerPlekken.SCHACHT_X + 1.5, 20, Z7KerkerPlekken.SCHACHT_Z + 0.5), false);
        int oud = Kopermijn.vloer;
        boolean test = Kopermijn.TEST;
        try {
            Kopermijn.TEST = true;
            Kopermijn.vloer = Z7KerkerPlekken.STOP_Y[1];
            sl.getChunk(p.blockPosition());
            helper.assertTrue(Kopermijn.valt(p), "below the cage in the shaft = fell");
            long nu = sl.getGameTime();
            Kopermijn.gevallen(sl, List.of(p), nu);
            helper.assertTrue(Kopermijn.GEVALLEN.containsKey(p.getUUID()), "the message + 10 s countdown");
            helper.assertTrue(Language.getInstance().getOrDefault("vadsrijk.z7grot.gevallen").startsWith("Oh.. Das nie slim he..."), "the user's text");
            Kopermijn.gevallen(sl, List.of(p), nu + 20);
            helper.assertTrue(Z7KerkerPlekken.inMijn(p.getX(), p.getY(), p.getZ()), "not yet after 1 s");
            Kopermijn.gevallen(sl, List.of(p), nu + Kopermijn.VAL_TICKS);
            helper.assertTrue(!Z7KerkerPlekken.inMijn(p.getX(), p.getY(), p.getZ()) && !Kopermijn.GEVALLEN.containsKey(p.getUUID()), "out of the cave after 10 s");
            p.snapTo(Z7KerkerPlekken.SCHACHT_X + 0.5, Z7KerkerPlekken.STOP_Y[1] + 1, Z7KerkerPlekken.SCHACHT_Z + 0.5);
            helper.assertTrue(!Kopermijn.valt(p), "standing in the cage is not falling");
        } finally {
            Kopermijn.vloer = oud;
            Kopermijn.TEST = test;
            Kopermijn.GEVALLEN.clear();
        }
        helper.succeed();
    }
}
