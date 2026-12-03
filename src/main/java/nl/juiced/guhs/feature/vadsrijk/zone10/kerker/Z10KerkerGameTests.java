package nl.juiced.guhs.feature.vadsrijk.zone10.kerker;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.locale.Language;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import nl.juiced.guhs.feature.vadsrijk.dungeon.DungeonDeur;
import nl.juiced.guhs.feature.vadsrijk.dungeon.DungeonDeurData;
import nl.juiced.guhs.feature.vadsrijk.dungeon.Dungeons;
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;
import nl.juiced.guhs.feature.vadsrijk.npc.QuestMotor;
import nl.juiced.guhs.feature.vadsrijk.npc.Questlog;
import nl.juiced.guhs.feature.vadsrijk.zone10.Z10Ids;
import nl.juiced.guhs.feature.vadsrijk.zone10.Z10Stand;
import nl.juiced.guhs.feature.vadsrijk.zone10.kerker.baas.DiepsteGat;
import nl.juiced.guhs.feature.vadsrijk.zone10.kerker.baas.Knipperlicht;
import nl.juiced.guhs.feature.vadsrijk.zone10.kerker.baas.Stutreus;
import nl.juiced.guhs.feature.vadsrijk.zone10.kerker.baas.Z10KerkerBaas;
import nl.juiced.guhs.feature.vadsrijk.zone10.wereld.Z10WereldPlekken;
import nl.juiced.guhs.feature.vadsrijk.zone3.bazen.Z3Doel;
import nl.juiced.guhs.gametest.GuhMockPlayer;
import nl.juiced.guhs.gametest.GuhTest;

import static nl.juiced.guhs.feature.vadsrijk.zone10.kerker.Z10KerkerPlekken.*;

/**
 * Zone 10, De Diepe Mijn (batch zone10_kerker_*; every test its own batch: the run is one instance):
 * <ol>
 *   <li>{@link #bouw}: the mine is placed for real; the door is a zone-10 dungeon door outside / inside; from the door you walk without a jump
 *       to De Lampenkamer and its station, from the bottom of the funnel through every part to the emmerlift, from its foot round Het
 *       Diepste Gat to the liftkooi; the gates and the water hold it shut; nothing leaks out of the box; anchors = PL/kerker.json; texts;</li>
 *   <li>{@link #toegang}: the quest action and the state flag (Schacht Nul per player);</li>
 *   <li>{@link #solo}: one player from the door through every part (lamp, lorrie, both gates, three pumps, the bucket, the clear, soup,
 *       the little map, the liftkooi to the ploughhouse) and the reset;</li>
 *   <li>{@link #wipe}: nobody left in a started fight for 3 s: the part starts over (lamps on, a fresh boss);</li>
 *   <li>the three bosses: {@link #knipperlicht}, {@link #stutreus}, {@link #diepsteGat}.</li>
 * </ol>
 */
public class Z10KerkerGameTests {
    private static final String B = "zone10_kerker";

    private static ServerPlayer speler(GameTestHelper helper, BlockPos waar) {
        ServerPlayer p = GuhMockPlayer.of(helper);
        p.setGameMode(GameType.SURVIVAL);
        p.snapTo(waar.getX() + 0.5, waar.getY() + 0.05, waar.getZ() + 0.5);
        Spelers.data(p).vads = Spelers.maxVads(p);
        return p;
    }

    private static void naar(ServerPlayer p, BlockPos b) {
        p.snapTo(b.getX() + 0.5, b.getY() + 0.05, b.getZ() + 0.5);
    }

    private static boolean staan(ServerLevel sl, BlockPos p) {
        BlockState s = sl.getBlockState(p);
        VoxelShape v = s.getCollisionShape(sl, p);
        if (!v.isEmpty() && v.max(Direction.Axis.Y) > 0.51 && !(s.getBlock() instanceof StairBlock)) {
            return false;
        }
        if (!sl.getBlockState(p.above()).getCollisionShape(sl, p.above()).isEmpty()) {
            return false;
        }
        return !v.isEmpty() || !sl.getBlockState(p.below()).getCollisionShape(sl, p.below()).isEmpty() || sl.getBlockState(p).is(Blocks.WATER);
    }

    /** The height your feet are at in this cell (a slab or stair lifts you half a block). */
    private static double vlak(ServerLevel sl, BlockPos c) {
        BlockState s = sl.getBlockState(c);
        VoxelShape v = s.getCollisionShape(sl, c);
        if (v.isEmpty()) {
            return c.getY();
        }
        return c.getY() + (s.getBlock() instanceof StairBlock ? 0.5 : v.max(Direction.Axis.Y));
    }

    /** Everywhere you can walk to with half steps only (both ways: never more than half a block up or down; water at the feet counts). */
    private static Set<BlockPos> loop(ServerLevel sl, BlockPos van) {
        Set<BlockPos> uit = new HashSet<>();
        ArrayDeque<BlockPos> q = new ArrayDeque<>(List.of(van));
        uit.add(van);
        while (!q.isEmpty() && uit.size() < 40000) {
            BlockPos p = q.poll();
            double h = vlak(sl, p);
            for (Direction d : Direction.Plane.HORIZONTAL) {
                for (int dy = 1; dy >= -1; dy--) {
                    BlockPos n = p.relative(d).above(dy);
                    if (uit.contains(n) || !staan(sl, n) || Math.abs(vlak(sl, n) - h) > 0.51) {
                        continue;
                    }
                    uit.add(n);
                    q.add(n);
                }
            }
        }
        return uit;
    }

    private static <T extends Z10KerkerBaas> T zet(ServerLevel sl, EntityType<T> type, BlockPos kamer, int straal, int lv, ServerPlayer... wie) {
        T b = type.create(sl, EntitySpawnReason.COMMAND);
        Vec3 m = Vec3.atBottomCenterOf(kamer);
        b.snapTo(m.x, m.y, m.z, 0, 0);
        b.stelIn(lv, null, false, Set.of());
        b.kamer(m, straal);
        b.vasteSpelers = 1;
        List<ServerPlayer> l = List.of(wie);
        b.testFilter = l::contains;
        sl.addFreshEntity(b);
        return b;
    }

    private static void klik(Z3Doel d, ServerPlayer p, int n) {
        for (int i = 0; i < n; i++) {
            d.baas().doelGebruikt(d, p);
        }
    }

    // ==================================================================================================== all of the copy, one after the other
    /** The copy is one instance (and the batches run side by side): everything that touches it runs here, in order, with its chunks forced. */
    @GuhTest(template = "empty", batch = B, timeoutTicks = 900)
    public static void deDiepeMijn(GameTestHelper helper) {
        ServerLevel sl = helper.getLevel();
        laad(sl, true);
        helper.runAfterDelay(20, () -> {
            try {
                bouw(helper);
                solo(helper);
                wipe(helper);
                knipperlicht(helper);
                stutreus(helper);
                diepsteGat(helper);
            } finally {
                DiepeMijn.TEST = false;
                DiepeMijn.resetRun(sl, null);
                laad(sl, false);
            }
            helper.succeed();
        });
    }

    private static void laad(ServerLevel sl, boolean aan) {
        for (int cx = K_MIN_X >> 4; cx <= K_MAX_X >> 4; cx++) {
            for (int cz = K_MIN_Z >> 4; cz <= K_MAX_Z >> 4; cz++) {
                sl.setChunkForced(cx, cz, aan);
            }
        }
        for (int cx = (MIN_X - 8) >> 4; cx <= (MAX_X + 8) >> 4; cx++) {
            for (int cz = (MIN_Z - 8) >> 4; cz <= (MAX_Z + 16) >> 4; cz++) {
                sl.setChunkForced(cx, cz, aan);
            }
        }
    }

    // ==================================================================================================== the build
    private static void bouw(GameTestHelper helper) {
        ServerLevel sl = helper.getLevel();
        helper.assertTrue(MijnBouw.bouw(sl, true) && MijnBouw.gebouwd(sl), "the copy's template is there and placed (far off the map)");
        helper.assertTrue(MijnBouw.bouwPoort(sl, true) && MijnBouw.poortGebouwd(sl), "Schacht Nul's template is there and placed");
        helper.assertTrue(!inMijn(DEUR_VOOR.getX(), DEUR_VOOR.getY(), DEUR_VOOR.getZ()) && inMijn(AANKOMST.getX() + .5, AANKOMST.getY(), AANKOMST.getZ() + .5)
                && AANKOMST.getX() > 11000 && Math.abs(AANKOMST.getZ() + 12000) > 1000, "the copy lies off the map, away from the raid pocket");
        MijnBouw.rust(sl);
        // the door: a zone-10 dungeon, in front outside, behind it inside
        helper.assertTrue(Dungeons.van(DiepeMijn.ID) != null && Dungeons.van(DiepeMijn.ID).zone() == 10, "De Diepe Mijn is a zone-10 dungeon");
        DungeonDeurData.Deur d = DungeonDeur.hoofd(DiepeMijn.ID);
        helper.assertTrue(d != null && d.cellen().size() == 9, "its door in Schacht Nul");
        helper.assertTrue(!in(d.voor().getX() + .5, d.voor().getY(), d.voor().getZ() + .5) && in(d.binnen().getX() + .5, d.binnen().getY(), d.binnen().getZ() + .5),
                "outside / inside of the door");
        for (int[] c : d.cellen()) {
            BlockState s = sl.getBlockState(new BlockPos(c[0], c[1], c[2]));
            helper.assertTrue(s.isAir() || s.is(DungeonDeur.BLOK.get()), "the door's cells are open for the door block: " + c[0] + "," + c[1] + "," + c[2]);
        }
        helper.assertTrue(staan(sl, d.voor()) && staan(sl, d.binnen()), "room to stand on both sides of the door");
        // Schacht Nul: from the door to the cage over the dark shaft
        helper.assertTrue(loop(sl, d.binnen()).contains(KOOI_BOVEN) && sl.getBlockState(KOOI_BOVEN.below()).is(Blocks.WAXED_COPPER_GRATE)
                && sl.getBlockState(KOOI_BOVEN.below(4)).isAir(), "behind the door the cage, over a shaft");
        // part 1 (the copy): from the arrival down the stair to the lamp rack and the station
        Set<BlockPos> een = loop(sl, AANKOMST);
        helper.assertTrue(een.contains(LAMPENKAMER) && een.contains(STATION) && een.contains(BRIEF.south()), "the stair to De Lampenkamer and the station: " + een.size());
        helper.assertTrue(!een.contains(TRECHTER_ONDER), "the funnel is a ride, not a walk");
        // part 2: from the funnel's foot, through the open gates, to the emmerlift
        helper.assertTrue(!loop(sl, TRECHTER_ONDER).contains(CHECKPOINTS.get(2)), "the gate of De Donkere Zaal holds");
        MijnBouw.hek(sl, DZ_HEK_VAN, DZ_HEK_TOT, true);
        helper.assertTrue(!loop(sl, TRECHTER_ONDER).contains(CHECKPOINTS.get(3)), "the gate of De Steunzaal holds");
        MijnBouw.hek(sl, S_HEK_VAN, S_HEK_TOT, true);
        Set<BlockPos> twee = loop(sl, TRECHTER_ONDER);
        for (BlockPos b : List.of(DZ, CHECKPOINTS.get(2), STUTTENGANG, S, STAPEL.north(2), CHECKPOINTS.get(3), EMMERLIFT, POMPEN.get(0), POMPEN.get(2))) {
            helper.assertTrue(twee.contains(b), "walkable from the funnel's foot: " + b.toShortString());
        }
        helper.assertTrue(!twee.contains(CHECKPOINTS.get(4)), "the shaft is full: the emmerlift is the way down");
        // part 3: from the shaft's foot round Het Diepste Gat to the liftkooi
        MijnBouw.schacht(sl, 0);
        Set<BlockPos> drie = loop(sl, CHECKPOINTS.get(4));
        helper.assertTrue(drie.contains(KIEZELBAARD) && drie.contains(KOOI) && drie.contains(BlockPos.containing(gat(TROON_HOEK + 20, 9.5))), "round Het Diepste Gat to the liftkooi: " + drie.size());
        for (Set<BlockPos> l : List.of(een, twee, drie)) {
            for (BlockPos p : l) {
                helper.assertTrue(inMijn(p.getX() + .5, p.getY() + .1, p.getZ() + .5), "leaks out of the copy at " + p.toShortString());
            }
        }
        // the blocks the run changes
        MijnBouw.rust(sl);
        helper.assertTrue(!MijnBouw.hekOpen(sl, DZ_HEK_VAN) && !MijnBouw.hekOpen(sl, S_HEK_VAN), "the gates shut again");
        helper.assertTrue(MijnBouw.waterLagen(sl) == SCHACHT_Y2 - SCHACHT_Y1 + 1 && sl.getBlockState(SCHOT_VAN).is(Blocks.SPRUCE_PLANKS), "the shaft full, its bulkhead in");
        for (int i = 0; i < DZ_LAMPEN.size(); i++) {
            helper.assertTrue(MijnBouw.lampAan(sl, i), "lamp " + i + " burns");
        }
        helper.assertTrue(sl.getBlockState(ARCHIEF).is(Blocks.DECORATED_POT) && sl.getBlockState(SOEP).is(Blocks.CAULDRON), "the tin in the archive niche, the soup pot");
        helper.assertTrue(sl.getBlockState(BRIEF).is(Blocks.LECTERN), "the note");
        // anchors = PL/kerker.json, the area
        for (var e : List.of(new Object[] {"zone10_kerker_binnen", DEUR_BINNEN}, new Object[] {"zone10_kerker_mijnpoort", DEUR_VOOR},
                new Object[] {"zone10_kerker_kooi_boven", KOOI_BOVEN}, new Object[] {"zone10_kerker_sjabloon_poort", POORT_SJABLOON})) {
            helper.assertTrue(e[1].equals(Z10WereldPlekken.plek((String) e[0])), "anchor " + e[0] + " = " + ((BlockPos) e[1]).toShortString());
        }
        var g = Z10WereldPlekken.gebied(DEUR_BINNEN.getX() + .5, DEUR_BINNEN.getY() + .5, DEUR_BINNEN.getZ() + .5);
        helper.assertTrue(g != null && g.id().equals(Z10Ids.KERKER) && !g.veilig(), "behind the door lies the area zone10_diepe_mijn");
        helper.assertTrue(nl.juiced.guhs.feature.vadsrijk.indeling.Continent.op(G.getX(), G.getY(), G.getZ()), "the copy counts as the continent (mounts, leaps)");
        helper.assertTrue(nl.juiced.guhs.feature.vadsrijk.stadsleven.StadsLeven.geenLeven(Vec3.atBottomCenterOf(G)), "no town life down there");
        Language t = Language.getInstance();
        for (String k : List.of("vadsrijk.zone10kerker.naam", "vadsrijk.zone10kerker.baas.knipperlicht", "vadsrijk.zone10kerker.baas.stutreus.onder",
                "vadsrijk.zone10kerker.wipe.diepste_gat", "vadsrijk.zone10kerker.kiezelbaard.dank.4", "vadsrijk.zone10kerker.kaartje.4",
                "entity.guhs.vr_zone10_kerker_baas_diepste_gat", "item.guhs.vr_zone10_kerker_lamp", "vadsrijk.zone10kerker.tip.baas_stutreus",
                "vadsrijk.zone10kerker.open.3", "vadsrijk.zone10kerker.brief.3")) {
            helper.assertTrue(t.has(k), "text " + k);
        }
    }

    @GuhTest(template = "empty", batch = B + "_toegang", timeoutTicks = 60)
    public static void toegang(GameTestHelper helper) {
        ServerPlayer p = speler(helper, helper.absolutePos(new BlockPos(1, 2, 1)));
        Z10Stand.zet(p, Z10Ids.VLAG_SCHACHT_NUL, false);
        helper.assertTrue(!Z10KerkerToegang.open(p), "shut before Bikkel hums");
        helper.assertTrue(QuestMotor.ACTIES.containsKey(Z10Ids.ACTIE_KERKER), "the action zone10_kerker is registered");
        QuestMotor.ACTIES.get(Z10Ids.ACTIE_KERKER).accept(p, "open");
        helper.assertTrue(Z10KerkerToegang.open(p) && Z10Stand.vlag(p, Z10Ids.VLAG_SCHACHT_NUL) && Questlog.vlag(p, Z10Ids.VLAG_SCHACHT_NUL),
                "zone10_kerker:open sets the state flag (and so the per-player gate of Schacht Nul)");
        QuestMotor.ACTIES.get(Z10Ids.ACTIE_KERKER).accept(p, "dicht");
        helper.assertTrue(!Z10KerkerToegang.open(p), "zone10_kerker:dicht takes it away");
        helper.succeed();
    }

    // ==================================================================================================== the run
    private static void solo(GameTestHelper helper) {
        ServerLevel sl = helper.getLevel();
        DiepeMijn.TEST = true;
        try {
            DiepeMijn.resetRun(sl, null);
            MijnBouw.bouw(sl, true);
            MijnBouw.bouwPoort(sl, true);
            ServerPlayer p = speler(helper, DEUR_BINNEN);
            DiepeMijn.stap(sl);
            helper.assertTrue(DiepeMijn.deel == DiepeMijn.Deel.LAMPENKAMER && DiepeMijn.cp == 0 && DiepeMijn.spelers == 1, "the run starts behind the door, solo");
            // 0 the cage in Schacht Nul: the ride deep down, then the copy
            naar(p, KOOI_BOVEN);
            DiepeMijn.stap(sl);
            helper.assertTrue(p.getVehicle() instanceof MijnRit r0 && r0.baan() == MijnBanen.AFDAAL, "on the grate: the cage goes down");
            DiepeMijn.aangekomen(p, (MijnRit) p.getVehicle());
            helper.assertTrue(p.getVehicle() == null && p.blockPosition().closerThan(AANKOMST, 2), "arrived in the copy, at the top of the stair");
            // 1 the lamp, the note, the big lorrie
            helper.assertTrue(DiepeMijn.blok(sl, p, m(5099, 29, -3055)) && MijnLeen.heeft(p, Z10KerkerRegistry.LAMP.get()), "a lamp from the rack");
            helper.assertTrue(DiepeMijn.blok(sl, p, BRIEF), "the note");
            naar(p, STATION);
            for (int i = 0; i < 13 && !(p.getVehicle() instanceof MijnRit); i++) {
                DiepeMijn.stap(sl);
            }
            helper.assertTrue(p.getVehicle() instanceof MijnRit r && r.baan() == MijnBanen.TRECHTER && r.toon(), "in the big lorrie");
            helper.assertTrue(DiepeMijn.deel == DiepeMijn.Deel.TRECHTER, "the funnel");
            helper.assertTrue(MijnBanen.baan(MijnBanen.TRECHTER).lengte() > 60 && MijnBanen.baan(MijnBanen.TRECHTER).eind().y == TR_ONDER, "the track goes round and down");
            DiepeMijn.aangekomen(p, (MijnRit) p.getVehicle());
            helper.assertTrue(DiepeMijn.deel == DiepeMijn.Deel.DONKER && DiepeMijn.cp == 1 && p.getVehicle() == null && p.blockPosition().closerThan(TRECHTER_ONDER, 2),
                    "down at the funnel's foot, checkpoint 1");
            // 2 Knipperlicht
            DiepeMijn.stap(sl);
            helper.assertTrue(DiepeMijn.baas(sl) instanceof Knipperlicht, "Knipperlicht waits in De Donkere Zaal");
            helper.assertTrue(MijnLeen.heeft(p, Z10KerkerRegistry.LAMP.get()) && DiepeMijn.magHouden(p, "lamp"), "the lamp is still yours");
            DiepeMijn.baas(sl).verslagen(p);
            helper.assertTrue(DiepeMijn.deel == DiepeMijn.Deel.STUTTEN && DiepeMijn.cp == 2 && MijnBouw.hekOpen(sl, DZ_HEK_VAN), "cheered up: the gate west opens");
            helper.assertTrue(!DiepeMijn.magHouden(p, "lamp"), "the lamp goes after the first boss");
            // 3 De Stutreus
            naar(p, S);
            DiepeMijn.stap(sl);
            helper.assertTrue(DiepeMijn.deel == DiepeMijn.Deel.STEUN && DiepeMijn.baas(sl) instanceof Stutreus, "De Stutreus in De Steunzaal");
            helper.assertTrue(DiepeMijn.blok(sl, p, STAPEL) && MijnLeen.heeft(p, Z10KerkerRegistry.STUT.get()), "a prop from the pile");
            DiepeMijn.baas(sl).verslagen(p);
            helper.assertTrue(DiepeMijn.deel == DiepeMijn.Deel.NAT && DiepeMijn.cp == 3 && MijnBouw.hekOpen(sl, S_HEK_VAN), "cheered up: the gate north opens");
            // 4 the pumps, the bucket
            naar(p, CHECKPOINTS.get(3));
            DiepeMijn.stap(sl);
            helper.assertTrue(DiepeMijn.POMP_ID[0] != null && DiepeMijn.POMP_ID[2] != null, "three pumps");
            naar(p, POMPEN.get(0));
            for (int i = 0; i < 3; i++) {
                for (int k = 0; k < DiepeMijn.POMP_KLIKKEN; k++) {
                    DiepeMijn.pomp(sl, p, i);
                }
                helper.assertTrue(DiepeMijn.GEPOMPT[i], "pump " + i + " after 4 s of holding");
            }
            helper.assertTrue(MijnBouw.waterLagen(sl) == 0 && sl.getBlockState(SCHOT_VAN).isAir(), "the shaft is empty, the bulkhead gone");
            naar(p, EMMERLIFT);
            for (int i = 0; i < 13 && !(p.getVehicle() instanceof MijnRit); i++) {
                DiepeMijn.stap(sl);
            }
            helper.assertTrue(p.getVehicle() instanceof MijnRit r2 && r2.baan() == MijnBanen.EMMER, "in the bucket");
            DiepeMijn.aangekomen(p, (MijnRit) p.getVehicle());
            helper.assertTrue(DiepeMijn.deel == DiepeMijn.Deel.GAT && DiepeMijn.cp == 4, "at the foot of the shaft, checkpoint 4");
            // 5 Het Diepste Gat, the clear
            DiepeMijn.stap(sl);
            helper.assertTrue(DiepeMijn.baas(sl) instanceof DiepsteGat && DiepeMijn.kiezelbaard(sl) != null, "the hole and Kiezelbaard");
            Z10Stand.zet(p, Z10Ids.VLAG_KERKER_KLAAR, false);
            Questlog.zetVlag(p, Z10Ids.GEHEIMEN.get(2), false);
            int clears = INSTANTIE().clears(p);
            DiepeMijn.baas(sl).verslagen(p);
            helper.assertTrue(DiepeMijn.deel == DiepeMijn.Deel.KLAAR && Z10Stand.vlag(p, Z10Ids.VLAG_KERKER_KLAAR) && INSTANTIE().clears(p) == clears + 1,
                    "the clear: the state flag (Kiezelbaard in the ploughhouse) and the count");
            helper.assertTrue(DiepeMijn.blok(sl, p, SOEP) && MijnLeen.heeft(p, Z10KerkerRegistry.SOEP.get()), "a bowl from the pot");
            Z3Doel k = DiepeMijn.kiezelbaard(sl);
            DiepeMijn.gebruikt(k, p);
            helper.assertTrue(DiepeMijn.kiezelWarm && k.stand() == 2 && !MijnLeen.heeft(p, Z10KerkerRegistry.SOEP.get()), "the soup: Kiezelbaard warm brown");
            helper.assertTrue(DiepeMijn.blok(sl, p, ARCHIEF) && Questlog.vlag(p, Z10Ids.GEHEIMEN.get(2)), "the little map from the oldest books");
            // the liftkooi up
            naar(p, KOOI);
            DiepeMijn.stap(sl);
            helper.assertTrue(p.getVehicle() instanceof MijnRit r3 && r3.baan() == MijnBanen.KOOI, "in the liftkooi");
            DiepeMijn.aangekomen(p, (MijnRit) p.getVehicle());
            helper.assertTrue(p.blockPosition().closerThan(DEUR_VOOR, 2) && !MijnLeen.heeft(p, Z10KerkerRegistry.SOEP.get()), "out at Schacht Nul, in front of the door");
            // the reset
            DiepeMijn.resetRun(sl, null);
            helper.assertTrue(DiepeMijn.deel == DiepeMijn.Deel.SLAAPT && !MijnBouw.hekOpen(sl, DZ_HEK_VAN) && MijnBouw.waterLagen(sl) > 0, "the reset: gates shut, water back");
        } finally {
            DiepeMijn.TEST = false;
        }
    }

    private static DiepeMijn INSTANTIE() {
        return DiepeMijn.INSTANTIE;
    }

    private static void wipe(GameTestHelper helper) {
        ServerLevel sl = helper.getLevel();
        DiepeMijn.TEST = true;
        try {
            DiepeMijn.resetRun(sl, null);
            MijnBouw.bouw(sl, true);
            ServerPlayer p = speler(helper, DEUR_BINNEN);
            DiepeMijn.stap(sl);
            Z10KerkerCommando.springNaar(sl, DiepeMijn.Deel.DONKER);
            naar(p, DZ.east(3));
            DiepeMijn.stap(sl);
            Z10KerkerBaas b = DiepeMijn.baas(sl);
            helper.assertTrue(b instanceof Knipperlicht, "Knipperlicht");
            b.testFilter = q -> q == p;
            DiepeMijn.stap(sl);
            helper.assertTrue(DiepeMijn.gevecht, "the fight started (somebody in the room)");
            ((Knipperlicht) b).blaasUit(sl, 0);
            helper.assertTrue(!MijnBouw.lampAan(sl, 0), "a lamp went out");
            naar(p, CHECKPOINTS.get(1));
            for (int i = 0; i < 11; i++) {
                DiepeMijn.stap(sl);
            }
            helper.assertTrue(DiepeMijn.wipes == 0, "not yet after 2.75 s");
            DiepeMijn.stap(sl);
            helper.assertTrue(DiepeMijn.wipes == 1 && b.isRemoved() && MijnBouw.lampAan(sl, 0), "3 s empty: a wipe, the boss gone, the lamps on");
            helper.assertTrue(DiepeMijn.deel == DiepeMijn.Deel.DONKER && DiepeMijn.cp == 1, "the same part, the same checkpoint");
            DiepeMijn.stap(sl);
            helper.assertTrue(DiepeMijn.baas(sl) instanceof Knipperlicht k2 && k2 != b && k2.vads() >= k2.maxVads() - 1, "a fresh Knipperlicht");
            helper.assertTrue(CHECKPOINTS.get(DiepeMijn.cp).equals(nl.juiced.guhs.feature.vadsrijk.kern.Flauwvallen.CHECKPOINT_KIEZER.stream().map(f -> f.apply(p))
                    .filter(java.util.Objects::nonNull).findFirst().orElse(null)), "fainting wakes you at the checkpoint");
            DiepeMijn.resetRun(sl, null);
        } finally {
            DiepeMijn.TEST = false;
        }
    }

    // ==================================================================================================== the bosses
    private static void knipperlicht(GameTestHelper helper) {
        ServerLevel sl = helper.getLevel();
        MijnBouw.bouw(sl, false);
        MijnBouw.rust(sl);
        ServerPlayer p = speler(helper, DZ.east(4));
        p.getInventory().setItem(0, new ItemStack(Z10KerkerRegistry.LAMP.get()));
        Knipperlicht k = zet(sl, Z10KerkerRegistry.KNIPPERLICHT.get(), DZ, DZ_R, 88, p);
        // the lamps: out, and lit again by holding (8 clicks)
        k.blaasUit(sl, 0);
        helper.assertTrue(!MijnBouw.lampAan(sl, 0) && k.geblazen == 1, "blown out");
        for (int i = 0; i < Knipperlicht.AANSTEEK_KLIKKEN - 1; i++) {
            k.steekAan(sl, p, 0);
        }
        helper.assertTrue(!MijnBouw.lampAan(sl, 0), "not yet: hold 2 s");
        helper.assertTrue(k.steekAan(sl, p, 0) && MijnBouw.lampAan(sl, 0), "lit again");
        // in the light: double damage
        BlockPos l = DZ_LAMPEN.get(0);
        k.snapTo(l.getX() - 3.5, DZ.getY(), l.getZ() + .5, 0, 0);
        helper.assertTrue(k.inLicht(), "by a burning lamp he stands in the light");
        double v0 = k.vads();
        k.krijgSchade(500, null);
        double inLicht = v0 - k.vads();
        for (int i = 0; i < DZ_LAMPEN.size(); i++) {
            k.blaasUit(sl, i);
        }
        helper.assertTrue(!k.inLicht() && k.lampenAan(sl) == 0, "all dark");
        v0 = k.vads();
        k.krijgSchade(500, null);
        double donker = v0 - k.vads();
        helper.assertTrue(inLicht > donker * 1.8, "double damage in the light: " + inLicht + " vs " + donker);
        // fase 2: three little lights, the real one blinks the work song
        k.snapTo(DZ.getX() + .5, DZ.getY(), DZ.getZ() + .5, 0, 0);
        k.splits(sl);
        helper.assertTrue(k.lichtjes() == 3, "three little lights");
        List<Z3Doel> lichtjes = k.doelen(Z10KerkerRegistry.DWAALLICHT.get());
        Z3Doel echt = lichtjes.stream().filter(d -> d.nummer == k.echteLicht()).findFirst().orElseThrow();
        Z3Doel nep = lichtjes.stream().filter(d -> d.nummer != k.echteLicht()).findFirst().orElseThrow();
        double v1 = k.vads();
        k.krijgSchade(500, p);
        helper.assertTrue(k.vads() == v1, "the boss himself can't be hit while he is lights");
        k.doelGeraakt(nep, 100, p);
        helper.assertTrue(p.hasEffect(MobEffects.BLINDNESS) && k.flitsen == 1, "a wrong one flashes");
        k.doelGeraakt(echt, 100, p);
        helper.assertTrue(k.vads() < v1, "the real one hurts him");
        // fase 3: empty, everyone hangs a lamp
        k.leegFase(sl);
        helper.assertTrue(k.leeg() || k.nodig() == 1, "empty: one lamp for one player");
        v1 = k.vads();
        k.krijgSchade(500, p);
        helper.assertTrue(k.vads() == v1, "empty: nothing hurts him");
        Z3Doel haak = k.doelen(Z10KerkerRegistry.LAMPHAAK.get()).get(0);
        haak.baas().doelGebruikt(haak, p);
        helper.assertTrue(k.geplofd() && !MijnLeen.heeft(p, Z10KerkerRegistry.LAMP.get()), "the lamp on his hook cheers him up");
        k.discard();
        MijnBouw.rust(sl);
    }

    private static void stutreus(GameTestHelper helper) {
        ServerLevel sl = helper.getLevel();
        MijnBouw.bouw(sl, false);
        MijnBouw.rust(sl);
        ServerPlayer p = speler(helper, S.east(5));
        Stutreus s = zet(sl, Z10KerkerRegistry.STUTREUS.get(), S, S_R, 88, p);
        helper.assertTrue(s.scheur(sl, 3) == 3 && s.scheuren().size() == 3, "an arm lets go: three cracks");
        Z3Doel d = s.scheuren().get(0);
        klik(d, p, Stutreus.STUT_KLIKKEN);
        helper.assertTrue(s.gestut.isEmpty(), "no prop without one in the bag");
        p.getInventory().setItem(0, new ItemStack(Z10KerkerRegistry.STUT.get()));
        klik(d, p, Stutreus.STUT_KLIKKEN - 1);
        helper.assertTrue(s.gestut.isEmpty(), "hold 2 s");
        klik(d, p, 1);
        BlockPos voet = s.gestut.isEmpty() ? null : s.gestut.get(0);
        helper.assertTrue(voet != null && sl.getBlockState(voet).is(Blocks.STRIPPED_SPRUCE_LOG) && sl.getBlockState(voet.above(6)).is(Blocks.STRIPPED_SPRUCE_LOG)
                && s.scheuren().size() == 2, "a prop from floor to ceiling, the crack gone");
        // fase 3: on his knees, four in the middle
        s.moeFase(sl);
        helper.assertTrue(s.moe() || s.scheuren().size() == Stutreus.MIDDEN, "four cracks round the middle");
        double v = s.vads();
        s.krijgSchade(500, p);
        helper.assertTrue(s.vads() == v, "on his knees nothing hurts him");
        for (Z3Doel m : List.copyOf(s.scheuren())) {
            p.getInventory().setItem(0, new ItemStack(Z10KerkerRegistry.STUT.get()));
            klik(m, p, Stutreus.STUT_KLIKKEN);
        }
        helper.assertTrue(s.geplofd(), "four props in the middle: the ceiling holds by itself");
        s.discard();
        MijnBouw.rust(sl);
        helper.assertTrue(!sl.getBlockState(voet).is(Blocks.STRIPPED_SPRUCE_LOG), "the reset takes the props away");
    }

    private static void diepsteGat(GameTestHelper helper) {
        ServerLevel sl = helper.getLevel();
        MijnBouw.bouw(sl, false);
        BlockPos hier = BlockPos.containing(gat(0, 7));
        ServerPlayer p = speler(helper, hier);
        ServerPlayer q = speler(helper, BlockPos.containing(gat(90, 7)));
        DiepsteGat g = zet(sl, Z10KerkerRegistry.DIEPSTE_GAT.get(), G, G_R, 89, p, q);
        // fase 1: the veins
        g.aderen(sl);
        helper.assertTrue(g.aders().size() == 12, "four veins, three weak spots each");
        double v0 = g.vads();
        g.krijgSchade(g.maxVads() * 0.9, p);
        helper.assertTrue(g.vads() >= g.maxVads() * 0.6 - 1 && g.fase() == 1, "while a vein feeds it: not under 60 %");
        for (Z3Doel d : List.copyOf(g.aders())) {
            d.krijgSchade(d.maxVads() + 1, p);
        }
        helper.assertTrue(g.adersWeg == 4 && g.grootte() == 4 && g.aders().isEmpty(), "every vein cut: the hole shrinks");
        // fase 2: the carts
        g.krijgSchade(g.maxVads() * 0.2, p);
        helper.assertTrue(g.fase() == 2 && g.karren().size() == 4, "hunger: four carts on the rails (" + g.fase() + ")");
        Z3Doel kar = g.karren().stream().filter(d -> d.nummer == 0).findFirst().orElseThrow();
        naar(p, BlockPos.containing(gat(RAIL_HOEK[0], RAIL_LENGTE[0] - 1.5 + 1.4)));
        helper.assertTrue(g.duwers(kar) == 1, "one player behind the cart pushes it");
        g.duw(sl, kar, 30);
        helper.assertTrue(g.karrenErin == 1 && g.dicht(), "the cart in: the hole is shut and defenceless");
        // fase 3: small, it grabs, a hug frees
        naar(p, hier);
        for (int i = 0; i < 40 && g.fase() < 3; i++) {
            g.krijgSchade(g.maxVads() * 0.04, p);
        }
        g.krijgSchade(g.maxVads(), p);
        helper.assertTrue(g.fase() == 3 && g.vads() >= g.maxVads() * 0.039, "small, and not under 4 % before the last cart (" + g.fase() + ")");
        g.grijp(sl, p);
        helper.assertTrue(g.gegrepen() == p, "it grabs one player");
        naar(q, hier.north());
        q.setShiftKeyDown(true);
        g.grijpTik(sl);
        helper.assertTrue(g.gegrepen() == null, "a hug (sneak next to him) pulls him back");
        q.setShiftKeyDown(false);
        Z3Doel laatste = g.kar(sl, 1);
        helper.assertTrue(laatste != null, "a cart on rail 1");
        g.duw(sl, laatste, 40);
        helper.assertTrue(g.geplofd(), "the last cart: \"...nog... eentje?\" \"Nee. Genoeg.\"");
        g.discard();
    }
}
