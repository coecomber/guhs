package nl.juiced.guhs.feature.vadsrijk.zone10.raid;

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
import nl.juiced.guhs.feature.vadsrijk.economie.Cosmetica;
import nl.juiced.guhs.feature.vadsrijk.kern.Element;
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.LootTabel;
import nl.juiced.guhs.feature.vadsrijk.npc.QuestMotor;
import nl.juiced.guhs.feature.vadsrijk.zone10.Z10Ids;
import nl.juiced.guhs.feature.vadsrijk.zone10.Z10Stand;
import nl.juiced.guhs.feature.vadsrijk.zone7.raid.Keizersringen;
import nl.juiced.guhs.gametest.GuhMockPlayer;
import nl.juiced.guhs.gametest.GuhTest;

/**
 * Zone 10 raid: De Grote Pers's rules. Run: {@code runGameTestServer -Pgt=Z10RaidGameTests,Z10Contract}. Each test its own batch (the raid is one
 * shared place; {@link Z10RaidPlekken#testAnker} moves it next to the test, without the blocks).
 */
public class Z10RaidGameTests {
    private static final String BATCH = "zone10raid";

    private static ServerPlayer speler(GameTestHelper helper, Vec3 waar) {
        ServerPlayer p = GuhMockPlayer.of(helper);
        p.setGameMode(GameType.SURVIVAL);
        p.snapTo(waar.x, waar.y, waar.z);
        Spelers.data(p).vads = Spelers.maxVads(p);
        return p;
    }

    private static void laad(ServerLevel sl, BlockPos c, int rx, int rz, boolean aan) {
        for (int cx = (c.getX() - rx) >> 4; cx <= (c.getX() + rx) >> 4; cx++) {
            for (int cz = (c.getZ() - rz) >> 4; cz <= (c.getZ() + rz) >> 4; cz++) {
                sl.setChunkForced(cx, cz, aan);
            }
        }
    }

    /** A floor under a spot (the blocks of the Pers are not there in a test). */
    private static void vloer(ServerLevel sl, Vec3 c, int r) {
        BlockPos b = BlockPos.containing(c);
        for (int x = -r; x <= r; x++) {
            for (int z = -r; z <= r; z++) {
                sl.setBlock(b.offset(x, -1, z), Blocks.SMOOTH_STONE.defaultBlockState(), 2);
                for (int y = 0; y < 3; y++) {
                    sl.setBlock(b.offset(x, y, z), Blocks.AIR.defaultBlockState(), 2);
                }
            }
        }
    }

    /** The raid's place next to this test, cleaned up with {@link #weg}. */
    private static BlockPos hier(GameTestHelper helper) {
        BlockPos a = helper.absolutePos(new BlockPos(1, 4, 1)).offset(170, 0, 0);
        Z10RaidPlekken.testAnker = a;
        Z10RaidPlekken.testStart = a.offset(-180, 0, 0);
        Z10Raid.TEST_STRENG = true;
        Z10Raid.wisAlles();
        laad(helper.getLevel(), a, 190, 32, true);
        return a;
    }

    private static void weg(GameTestHelper helper) {
        ServerLevel sl = helper.getLevel();
        Z10Raid.GRACHT.testFilter = null;
        Z10Raid.BUIZENPOST.testFilter = null;
        Z10Raid.stop(sl);
        Z10Raid.wisAlles();
        Z10Raid.TEST_STRENG = false;
        if (Z10RaidPlekken.testAnker != null) {
            laad(sl, Z10RaidPlekken.testAnker, 190, 32, false);
        }
        Z10RaidPlekken.testAnker = null;
        Z10RaidPlekken.testStart = null;
    }

    private static <T extends Z10RaidBaas> T zet(ServerLevel sl, EntityType<T> type, Vec3 c, int n) {
        T b = type.create(sl, EntitySpawnReason.COMMAND);
        b.testN = n;
        b.snapTo(c.x, c.y, c.z, 0, 0);
        b.stelIn(Z10RaidBaas.LEVEL, Element.GEEN, false, Set.of());
        b.zetThuis(c);
        b.schaal(0);
        sl.addFreshEntity(b);
        return b;
    }

    // ---- numbers ---------------------------------------------------------------------------------------------------------------

    @GuhTest(template = "empty", batch = BATCH + "_schaal")
    public static void schaalPerGroep(GameTestHelper helper) {
        helper.assertTrue(Z10Schaal.factor(1) == 0.8 && Math.abs(Z10Schaal.factor(4) - 2.35) < 1e-9 && Math.abs(Z10Schaal.factor(10) - 5.05) < 1e-9, "HP factor");
        helper.assertTrue(Z10Schaal.persTicks(1) == 240 && Z10Schaal.persTicks(2) == 160, "solo: the press waits 12 instead of 8 s");
        helper.assertTrue(Z10Schaal.zacht(1) == 6 && Z10Schaal.zacht(5) == 10, "Zacht at 6 layers solo, else 10");
        helper.assertTrue(Z10Schaal.doelen(1) == 1 && Z10Schaal.doelen(2) == 1 && Z10Schaal.doelen(3) == 2, "Ik. Plet. Jou.: two players from groups of 3");
        helper.assertTrue(Z10Schaal.kussenTicks(1, 4) == 240 && Z10Schaal.kussenTicks(1, 1) == 400 && Z10Schaal.kussenTicks(5, 4) == 400,
                "a new cushion after 20 s, solo in the last fight 12 s");
        int vorig = 0;
        for (int n = 1; n <= 10; n++) {
            helper.assertTrue(Z10Schaal.kandij(n) >= vorig && Z10Schaal.kandij(n) <= 10 && Z10Schaal.adds(n) >= 1, "kandij grows with the group (" + n + ")");
            vorig = Z10Schaal.kandij(n);
        }
        helper.assertTrue(Z10Schaal.kandij(10) == 10, "10 kandij for a full group");
        helper.assertTrue(Z10Ids.RAID_DELEN.size() == Z10RaidPlekken.HALTES && Z10Ids.RAID_BAZEN.equals(List.of(Z10Raid.BAZEN[2], Z10Raid.BAZEN[3], Z10Raid.BAZEN[4])),
                "four parts, the three bosses of the contract");
        helper.assertTrue(Z10RaidPlekken.in(Z10RaidPlekken.X, 100, Z10RaidPlekken.Z) && !Z10RaidPlekken.in(5304, 78, -3166), "the pocket is far off the map");
        helper.assertTrue(Buizen.seg(Buizen.START) != null && Buizen.seg(Buizen.VAL) != null && Buizen.seg(Buizen.START).wissel() && !Buizen.STEMPELS.isEmpty()
                && !Buizen.ZEGELS.isEmpty(), "buizen.json is read: a start with a switch, the drop tube, stamps and postage stamps");
        boolean uit = false, in = false;
        for (long t = 0; t < 50; t++) {
            uit |= Buizen.stempelUit(0, t);
            in |= !Buizen.stempelUit(0, t);
        }
        helper.assertTrue(uit && in, "a stamp comes out in turns");
        helper.assertTrue(Buizen.kiestLinks(new Vec3(1, 0, 0), new Vec3(0, 0, -1)) && !Buizen.kiestLinks(new Vec3(1, 0, 0), new Vec3(0, 0, 1)),
                "going east: looking north = the left tube");
        helper.succeed();
    }

    // ---- the way in --------------------------------------------------------------------------------------------------------------

    @GuhTest(template = "empty", batch = BATCH + "_in", timeoutTicks = 200)
    public static void binnenKomen(GameTestHelper helper) {
        ServerLevel sl = helper.getLevel();
        hier(helper);
        helper.runAfterDelay(20, () -> {
            Vec3 k = Vec3.atBottomCenterOf(Z10RaidPlekken.start());
            vloer(sl, k, 3);
            ServerPlayer p = speler(helper, k);
            helper.assertTrue(!Z10Raid.open(p), "closed before Onder de duim (no level asked)");
            Spelers.data(p).generiekXp = 0;
            Z10Raid.cirkel(sl, 1000);
            Z10Raid.cirkel(sl, 1100);
            helper.assertTrue(Z10Raid.groep() == null, "closed: the cushion does nothing");
            Z10Raid.actie(p, "open");
            helper.assertTrue(Z10Raid.open(p), "open with the quest action zone10_raid:open (lv 1!)");
            Z10Raid.cirkel(sl, 2000);
            Z10Raid.cirkel(sl, 2040);
            helper.assertTrue(Z10Raid.groep() == null, "2 s on the cushion: not yet");
            Z10Raid.cirkel(sl, 2070);
            Z10Raid.Groep g = Z10Raid.groep();
            helper.assertTrue(g != null && g.halte == 1 && g.n == 1 && Z10Raid.inGroep(p), "3 s on the cushion: in, alone");
            helper.assertTrue(p.blockPosition().closerThan(Z10RaidPlekken.landing(1), 2), "on the quay inside the Pers");
            helper.assertTrue(Kussens.heeft(p), "everybody carries one cushion of Knus");
            helper.assertTrue(Spelers.data(p).extra(Z10Ids.RAID_DATA).getIntOr("fase", 0) == 1, "fase 1");
            helper.assertTrue(Z10RaidBouw.poortOpen(sl, 1) == false && Z10RaidBouw.poortOpen(sl, 2) == false, "both portcullises down at the start");
            // a second group queues
            ServerPlayer q = speler(helper, k.add(0.5, 0, 0));
            Z10Raid.actie(q, "open");
            helper.assertTrue(Z10Raid.partyInRij(List.of(q)) == null && Z10Raid.RIJ.size() == 1, "one group at a time: the next one is in the queue");
            helper.assertTrue(Z10Raid.partyInRij(List.of(p)) != null, "who is in the raid can't queue again");
            // a stranger inside is put out; the exit button
            q.snapTo(Z10RaidPlekken.landing(1).getX() + 0.5, Z10RaidPlekken.landing(1).getY(), Z10RaidPlekken.landing(1).getZ() + 0.5);
            helper.assertTrue(Z10Raid.bewaak(sl, q) == 1, "not a member: out");
            helper.assertTrue(Z10Raid.verlaat(p) && !Kussens.heeft(p) && p.blockPosition().closerThan(Z10RaidPlekken.buiten(), 2), "the exit button: out, the cushion stays inside");
            weg(helper);
            helper.succeed();
        });
    }

    // ---- part 1 De Gracht ----------------------------------------------------------------------------------------------------------

    @GuhTest(template = "empty", batch = BATCH + "_gracht", timeoutTicks = 200)
    public static void gracht(GameTestHelper helper) {
        ServerLevel sl = helper.getLevel();
        hier(helper);
        helper.runAfterDelay(20, () -> {
            Vec3 m = Gracht.persMidden();
            vloer(sl, m, 4);
            ServerPlayer p = speler(helper, m);
            Z10Raid.Groep g = Z10Raid.start(sl, List.of(p.getUUID()));
            Gracht gr = Z10Raid.GRACHT;
            p.snapTo(m.x, m.y, m.z);
            gr.tick(sl);
            helper.assertTrue(gr.begonnen() && gr.pers(sl) != null, "the first member inside: it runs, the Duim hangs over the bridge");
            // BOEM: under the press = hit and pushed back
            Spelers.data(p).vads = Spelers.maxVads(p);
            gr.slag(sl, List.of(p));
            helper.assertTrue(gr.slagen == 1 && Spelers.data(p).vads < Spelers.maxVads(p), "under the press: hit");
            // a half-turned valve springs back at a blow
            for (int i = 0; i < 5; i++) {
                gr.draai(sl, 0, p);
            }
            helper.assertTrue(gr.voortgang(0) == 20, "holding the valve turns it (4 ticks per click)");
            gr.slag(sl, List.of());
            helper.assertTrue(gr.voortgang(0) == 0 && gr.teruggesprongen == 1, "a blow: the valve springs back");
            // PFOEF: a cushion under the press, it hangs
            Kussen k = Kussens.leg(sl, m, p.getUUID(), 1);
            Spelers.data(p).vads = Spelers.maxVads(p);
            gr.slag(sl, List.of(p));
            helper.assertTrue(gr.hangt() && gr.gehangen == 1 && Spelers.data(p).vads >= Spelers.maxVads(p) - 0.01, "PFOEF: it hangs on the cushion, nobody hit");
            for (int i = 0; i < 3; i++) {
                for (int c = 0; c < 15; c++) {
                    gr.draai(sl, i, p);
                }
            }
            helper.assertTrue(gr.dicht() == 3 && g.halte == 2 && Z10RaidBouw.poortOpen(sl, 1), "three valves closed: part 2, the portcullis open");
            helper.assertTrue(k != null, "the cushion lay");
            weg(helper);
            helper.succeed();
        });
    }

    // ---- part 2 De Persvloer, Knarsbeen ----------------------------------------------------------------------------------------------

    @GuhTest(template = "empty", batch = BATCH + "_knarsbeen", timeoutTicks = 200)
    public static void knarsbeen(GameTestHelper helper) {
        ServerLevel sl = helper.getLevel();
        hier(helper);
        helper.runAfterDelay(20, () -> {
            Vec3 m = Vec3.atBottomCenterOf(Z10RaidPlekken.midden(2));
            vloer(sl, m, 12);
            Knarsbeen kb = zet(sl, Z10RaidRegistry.KNARSBEEN.get(), m, 1);
            Z10Raid.testKnarsbeen = kb;
            Vec3 links = m.add(0, 0, -8);
            ServerPlayer p = speler(helper, links);
            helper.assertTrue(kb.boven(), "he starts up on his catwalk");
            double v0 = kb.vads();
            kb.krijgSchade(kb.maxVads() * 0.2, p);
            helper.assertTrue(kb.vads() == v0, "up there: out of reach");
            // KNARS = the left press
            Spelers.data(p).vads = Spelers.maxVads(p);
            kb.slag(sl, 1);
            helper.assertTrue(Spelers.data(p).vads < Spelers.maxVads(p), "one KNARS: the left half is hit");
            Spelers.data(p).vads = Spelers.maxVads(p);
            kb.slag(sl, 2);
            helper.assertTrue(Spelers.data(p).vads >= Spelers.maxVads(p) - 0.01, "two KNARS: the right half, not you");
            Kussen k = Kussens.leg(sl, links.add(1, 0, 0), p.getUUID(), 2);
            kb.slag(sl, 3);
            helper.assertTrue(Spelers.data(p).vads >= Spelers.maxVads(p) - 0.01 && k != null && k.plat(), "three KNARS: a cushion takes it (then it is flat)");
            p.snapTo(Z10RaidPlekken.punt(Z10RaidPlekken.VEILIG[0]).x, m.y, Z10RaidPlekken.punt(Z10RaidPlekken.VEILIG[0]).z);
            kb.slag(sl, 3);
            helper.assertTrue(Spelers.data(p).vads >= Spelers.maxVads(p) - 0.01, "three KNARS: a pink tile is safe");
            // kandij: three rounds
            int nodig = kb.nodig();
            for (int r = 0; r < 3 && !kb.geplofd(); r++) {
                kb.pakKandij(sl, p);
                int gewisseld = 0;
                while (gewisseld < nodig) {
                    if (kb.draagt.getOrDefault(p.getUUID(), 0) == 0) {
                        kb.pakKandij(sl, p);
                    }
                    RaidDing d = RaidDing.zet(sl, RaidDing.KRISTAL, 0, m.add(2, 0, 9), 0);
                    helper.assertTrue(kb.wissel(sl, d, p), "a crystal swapped for kandij");
                    d.discard();
                    gewisseld++;
                }
                kb.vast(sl);
                helper.assertTrue(!kb.boven(), "the second Duim sticks: he comes down (round " + (r + 1) + ")");
                for (int i = 0; i < 20 && !kb.geplofd(); i++) {
                    kb.krijgSchade(kb.maxVads() * 0.1, p);
                }
                if (!kb.geplofd()) {
                    helper.assertTrue(kb.vads() >= kb.maxVads() * (1 - (r + 1) / 3.0) - 1, "at most a third per look");
                    kb.omhoog(sl, true);
                }
            }
            helper.assertTrue(kb.geplofd() && kb.rondes == 2 && kb.meesteKandij() != null, "three rounds: he sits, the oil can goes to who swapped most");
            kb.discard();
            weg(helper);
            helper.succeed();
        });
    }

    // ---- part 3 De Buizenpost, Kwark ---------------------------------------------------------------------------------------------------

    @GuhTest(template = "empty", batch = BATCH + "_buis", timeoutTicks = 300)
    public static void buizenpostEnKwark(GameTestHelper helper) {
        ServerLevel sl = helper.getLevel();
        hier(helper);
        helper.runAfterDelay(20, () -> {
            ServerPlayer p = speler(helper, Vec3.atBottomCenterOf(Z10RaidPlekken.landing(3)));
            Z10Raid.Groep g = Z10Raid.start(sl, List.of(p.getUUID()));
            Z10Raid.naarHalte(sl, g, 3);
            p.snapTo(Buizenpost.mond().x, Buizenpost.mond().y, Buizenpost.mond().z);
            Z10Raid.BUIZENPOST.tick(sl);
            helper.assertTrue(p.getVehicle() instanceof Buiskoker, "into the big tube's mouth: a capsule");
            Buiskoker k = (Buiskoker) p.getVehicle();
            helper.assertTrue(Z10Raid.doetMee(p, 3), "in a capsule you count for stop 3");
            p.setYRot(180);   // facing north while going east = the left tube
            int stappen = 0;
            while (k.seg.equals(Buizen.START) && stappen++ < 200) {
                k.rij(sl, p, 0.55, 20);
            }
            helper.assertTrue(k.seg.equals("w1_l"), "the switch takes the side you look at (" + k.seg + ")");
            // a stamp out of the wall: back to the last switch
            Buizen.Plek st = Buizen.STEMPELS.get(0);
            k.s = st.s() - 0.7;
            k.rij(sl, p, 0.55, 5);
            helper.assertTrue(k.afgekeurd == 1 && k.s == 0 && k.seg.equals("w1_l"), "AFGEKEURD: back to the start of this tube");
            p.setYRot(0);   // facing south = the right tube at the second switch
            stappen = 0;
            while (p.getVehicle() == k && stappen++ < 600) {
                k.rij(sl, p, 0.55, 20);
            }
            helper.assertTrue(!p.isPassenger() && k.isRemoved() && Z10RaidPlekken.inArena(3, p.getX(), p.getY(), p.getZ())
                    && Math.abs(p.getY() - Z10RaidPlekken.anker().getY() - Z10RaidPlekken.POST_Y) < 1.5, "arrived in De Postkamer");
            helper.assertTrue(Z10Raid.BUIZENPOST.zegels(p) > 0, "postage stamps picked up on the way");
            // De Postkamer: Kwark can't be hit; three brakes
            Vec3 m = Vec3.atBottomCenterOf(Z10RaidPlekken.midden(3));
            Kwark kw = zet(sl, Z10RaidRegistry.KWARK.get(), m, 1);
            Z10Raid.testKwark = kw;
            p.snapTo(m.x + 2, m.y, m.z);
            double v0 = kw.vads();
            kw.krijgSchade(kw.maxVads() * 0.3, p);
            helper.assertTrue(kw.vads() == v0, "Ik ben klerk! Niet slaan");
            for (int i = 0; i < 3; i++) {
                for (int c = 0; c < 14; c++) {
                    kw.trek(sl, i, p);
                }
                helper.assertTrue(kw.getrokken() == i || i == 2 && kw.geplofd(), "a brake needs 3 s of holding");
                kw.trek(sl, i, p);
                helper.assertTrue(kw.getrokken() == i + 1 || kw.geplofd(), "brake " + (i + 1) + " pulled");
            }
            helper.assertTrue(kw.geplofd(), "three brakes: he gives up (schriftelijk)");
            kw.discard();
            // the third Duim on the floor = plat
            Kwark kw2 = zet(sl, Z10RaidRegistry.KWARK.get(), m, 1);
            kw2.klok = kw2.klokTicks() - 1;
            kw2.vecht(sl, List.of(p));
            kw2.vecht(sl, List.of(p));
            helper.assertTrue(kw2.plat, "the Duim reached the floor in time: plat");
            kw2.discard();
            // the drop tube to the last hall
            p.snapTo(Buizenpost.valbuis().x, Buizenpost.valbuis().y, Buizenpost.valbuis().z);
            Buiskoker val = Z10Raid.BUIZENPOST.rij(sl, p, Buizen.VAL);
            stappen = 0;
            while (val != null && p.getVehicle() == val && stappen++ < 400) {
                val.rij(sl, p, 0.55, 20);
            }
            helper.assertTrue(Z10RaidPlekken.inArena(4, p.getX(), p.getY(), p.getZ()), "the drop tube ends in the last hall's corridor");
            weg(helper);
            helper.succeed();
        });
    }

    // ---- part 4 Drukduim -------------------------------------------------------------------------------------------------------------

    @GuhTest(template = "empty", batch = BATCH + "_drukduim", timeoutTicks = 200)
    public static void drukduim(GameTestHelper helper) {
        ServerLevel sl = helper.getLevel();
        hier(helper);
        helper.runAfterDelay(20, () -> {
            Vec3 m = Vec3.atBottomCenterOf(Z10RaidPlekken.midden(4));
            vloer(sl, m, 10);
            Drukduim d = zet(sl, Z10RaidRegistry.DRUKDUIM.get(), m, 1);
            Z10Raid.testDrukduim = d;
            ServerPlayer p = speler(helper, m.add(6, 0, 0));
            // "Ik. Plet. Jou.": a circle on you, lands on the full stop
            Drukduim.Lopend l = d.nu(sl, Drukduim.Zin.PLET_JOU);
            helper.assertTrue(l.doelen.size() == 1 && l.doelen.get(0).equals(p.getUUID()), "solo: one circle, on you");
            d.doe(sl, l);
            helper.assertTrue(Spelers.data(p).vads < Spelers.maxVads(p), "you stayed in the circle: plat");
            // ...with a cushion where you stand
            Spelers.data(p).vads = Spelers.maxVads(p);
            l = d.nu(sl, Drukduim.Zin.PLET_JOU);
            Kussens.leg(sl, p.position().add(1, 0, 0), p.getUUID(), 4);
            d.doe(sl, l);
            helper.assertTrue(Spelers.data(p).vads >= Spelers.maxVads(p) - 0.01 && d.zacht == 1, "a cushion took it: he gets a layer of Zacht");
            // "Ik. Plet. Alles.": only next to a cushion
            Spelers.data(p).vads = Spelers.maxVads(p);
            Kussens.leg(sl, p.position().add(0.8, 0, 0), p.getUUID(), 4);
            d.doe(sl, d.nu(sl, Drukduim.Zin.PLET_ALLES));
            helper.assertTrue(Spelers.data(p).vads >= Spelers.maxVads(p) - 0.01 && d.zacht == 2, "Plet. Alles.: the cushion saves you");
            d.doe(sl, d.nu(sl, Drukduim.Zin.PLET_ALLES));
            helper.assertTrue(Spelers.data(p).vads < Spelers.maxVads(p), "no cushion left: plat");
            // Zacht at 6 (solo): he sits, double damage
            d.erbij(sl, Z10Schaal.zacht(1) - d.zacht);
            helper.assertTrue(d.zit() && d.zachtGezeten == 1, "6 layers solo: he sits (...Zacht.)");
            double v0 = d.vads();
            d.krijgSchade(1000, p);
            double dubbel = v0 - d.vads();
            helper.assertTrue(dubbel > 1900, "sitting: double damage (" + dubbel + ")");
            // the words come one per beat, the sentence ends with the deed
            d.zitT = 0;
            int voor = d.gezegd.size();
            d.zeg(sl, Drukduim.Zin.DRUK_DOOR, 0, 0);
            for (int t = 0; t <= Drukduim.TEL * 2 + 1; t++) {
                d.vecht(sl, List.of(p));
            }
            helper.assertTrue(d.gezegd.size() - voor >= 3 && d.gezegd.get(d.gezegd.size() - 1).endsWith("druk_door.2"), "Ik. Druk. Door.: three words, one per beat");
            // phase 3: the ceiling; a cushion holds it 5 s; at 10 % he stops
            d.krijgSchade(d.vads() - d.maxVads() * 0.24, p);
            helper.assertTrue(d.fase() == 3, "below 25 %: phase 3 (" + d.fase() + ")");
            int t0 = d.plafondT;
            Kussens.leg(sl, m.add(3, 0, 3), p.getUUID(), 4);
            helper.assertTrue(d.plafondT == t0 - Z10Schaal.PLAFOND_KUSSEN, "a cushion under the plate: 5 s more (" + (t0 - d.plafondT) + ")");
            d.plafondT = Z10Schaal.PLAFOND_STAP - 1;
            int h0 = d.plafond;
            d.plafondTick(sl, List.of(p));
            helper.assertTrue(d.plafond == h0 - 1, "one block per 10 s");
            d.krijgSchade(d.maxVads() * 0.15, p);
            helper.assertTrue(d.geplofd(), "at 10 %: Ik. Kan. Niet. ...Meer.");
            d.discard();
            weg(helper);
            helper.succeed();
        });
    }

    @GuhTest(template = "empty", batch = BATCH + "_groep", timeoutTicks = 100)
    public static void groepGrootte(GameTestHelper helper) {
        ServerLevel sl = helper.getLevel();
        hier(helper);
        helper.runAfterDelay(10, () -> {
            Vec3 m = Vec3.atBottomCenterOf(Z10RaidPlekken.midden(4));
            vloer(sl, m, 10);
            List<ServerPlayer> l = new ArrayList<>();
            for (int i = 0; i < 4; i++) {
                l.add(speler(helper, m.add(4 + i * 2, 0, i)));
            }
            Drukduim solo = zet(sl, Z10RaidRegistry.DRUKDUIM.get(), m, 1), vier = zet(sl, Z10RaidRegistry.DRUKDUIM.get(), m, 4);
            helper.assertTrue(Math.abs(vier.maxVads() / solo.maxVads() - Z10Schaal.factor(4) / Z10Schaal.factor(1)) < 0.01, "HP grows with the group");
            Drukduim.Lopend jou = vier.nu(sl, Drukduim.Zin.PLET_JOU);
            helper.assertTrue(jou.doelen.size() == 2, "4 players: two circles");
            helper.assertTrue(vier.zachtNodig() == 10 && solo.zachtNodig() == 6, "Zacht 10 for a group");
            // a cushion protects two players, not three
            for (ServerPlayer p : l) {
                p.snapTo(m.x + 4, m.y, m.z);
                Spelers.data(p).vads = Spelers.maxVads(p);
            }
            Kussens.leg(sl, m.add(4.5, 0, 0), null, 4);
            int[] plat = {0};
            List<ServerPlayer> over = Kussens.vang(sl, l, 1.8, plat);
            helper.assertTrue(over.size() == 2 && plat[0] == 1, "a cushion protects two players, then it is flat");
            Z10Raid.testGroep(7);
            helper.assertTrue(Z10Raid.n() == 7, "the raid's group size");
            solo.discard();
            vier.discard();
            weg(helper);
            helper.succeed();
        });
    }

    // ---- wipe + checkpoint --------------------------------------------------------------------------------------------------------------

    @GuhTest(template = "empty", batch = BATCH + "_wipe", timeoutTicks = 200)
    public static void wipeEnCheckpoint(GameTestHelper helper) {
        ServerLevel sl = helper.getLevel();
        hier(helper);
        helper.runAfterDelay(20, () -> {
            Vec3 m = Gracht.persMidden().add(20, 0, 0);
            vloer(sl, m, 3);
            ServerPlayer p = speler(helper, m);
            Z10Raid.Groep g = Z10Raid.start(sl, List.of(p.getUUID()));
            p.snapTo(m.x, m.y, m.z);
            Z10Raid.GRACHT.tick(sl);
            for (int c = 0; c < 15; c++) {
                Z10Raid.GRACHT.draai(sl, 0, p);
            }
            Kussens.leg(sl, m, p.getUUID(), 1);
            long nu = sl.getGameTime();
            Z10Raid.wipeTick(sl, g, List.of(p), nu);
            helper.assertTrue(g.gevechtStart >= 0 && g.leegInArena == 0, "the fight runs, somebody stands");
            helper.assertTrue(Z10RaidPlekken.landing(1).equals(Z10Raid.checkpoint(p)), "fainting wakes you at the start of this part");
            p.snapTo(m.x, m.y + 60, m.z);   // (out of the room)
            for (int i = 0; i < 5; i++) {
                Z10Raid.wipeTick(sl, g, List.of(p), nu);
            }
            helper.assertTrue(g.wipes == 0, "two and a half seconds: not yet");
            Z10Raid.wipeTick(sl, g, List.of(p), nu);
            helper.assertTrue(g.wipes == 1 && g.halte == 1 && !Z10Raid.GRACHT.begonnen() && Z10Raid.GRACHT.dicht() == 0 && Kussens.alle(sl).isEmpty(),
                    "three seconds nobody: wipe, the same part from the start (valves open, cushions gone)");
            Z10Raid.halteKlaar(sl, 1);
            helper.assertTrue(g.halte == 2 && Z10RaidPlekken.landing(2).equals(Z10Raid.checkpoint(p)) || !Z10Raid.inPers(p), "a part done: the checkpoint moves on");
            Z10Raid.halteKlaar(sl, 4);
            helper.assertTrue(g.halte == 2, "only the group's own part counts");
            Z10Raid.plat(sl, 3);
            helper.assertTrue(g.wipes == 1, "plat elsewhere: nothing");
            Z10Raid.plat(sl, 2);
            helper.assertTrue(g.wipes == 2 && g.halte == 2, "plat in your part: that part again");
            Z10Raid.flauw(p);
            weg(helper);
            helper.succeed();
        });
    }

    // ---- rewards ---------------------------------------------------------------------------------------------------------------------

    @GuhTest(template = "empty", batch = BATCH + "_clear")
    public static void beloningEenKeer(GameTestHelper helper) {
        ServerPlayer p = GuhMockPlayer.of(helper);
        Z10Raid.Groep g = Z10Raid.testGroep(1);
        var oud = QuestMotor.ACTIES.get(Z10Ids.ACTIE_SCENE);
        List<String> scenes = new ArrayList<>();
        try {
            LootTabel.Resultaat eerste = Z10RaidLoot.clearKist(p, g, p.getRandom());
            helper.assertTrue(eerste.munten() >= 4200 && eerste.items().stream().anyMatch(s -> s.is(Z10RaidLoot.KEIZERSRING.get()))
                    && eerste.items().size() >= 2, "first clear: coins, a Persvilt piece, the Keizersring van de Duim");
            helper.assertTrue(Keizersringen.heeft(p, "duim"), "Keizersringen.geef(p, \"duim\")");
            p.getInventory().add(eerste.items().stream().filter(s -> s.is(Z10RaidLoot.KEIZERSRING.get())).findFirst().get().copy());
            LootTabel.Resultaat tweede = Z10RaidLoot.clearKist(p, g, p.getRandom());
            helper.assertTrue(tweede.items().stream().noneMatch(s -> s.is(Z10RaidLoot.KEIZERSRING.get())), "the ring once (while it is in your bag)");
            helper.assertTrue(Spelers.data(p).extra(Z10Ids.RAID_DATA).getIntOr("clears", 0) == 2 && Spelers.data(p).extra(Z10Ids.RAID_DATA).getBooleanOr("clear", false),
                    "2 clears, the flag");
            Z10RaidLoot.titels(p, g);
            helper.assertTrue(Cosmetica.heeftTitel(p, Z10RaidLoot.TITEL), "title Duimbreed");
            int voor = Z10RaidHaken.geroepen;
            Z10RaidHaken.klaar(p);
            helper.assertTrue(Z10RaidHaken.geroepen == voor + 1 && Z10Stand.vlag(p, Z10Ids.VLAG_DUIM_OM), "hook + flag zone10_duim_om");
            QuestMotor.ACTIES.put(Z10Ids.ACTIE_SCENE, (q, arg) -> scenes.add(arg));
            Z10RaidNa.begin(p);
            helper.assertTrue(scenes.isEmpty() && Z10RaidNa.wacht(p), "a few seconds later");
            Z10RaidNa.vergeet();   // (logged out before they started)
            Z10Raid.in(p);
            helper.assertTrue(Z10RaidNa.speel(p) && !Z10RaidNa.speel(p), "played once");
            helper.assertTrue(!Z10RaidNa.wacht(p) && scenes.equals(List.of("ring+brief_zit+eerste_ding")), "the three scenes in a row, exactly once: " + scenes);
            helper.assertTrue(Z10Ids.SCENES.containsAll(Z10RaidNa.SCENES), "the scenes of the contract");
            helper.assertTrue(Z10RaidLoot.baasKist("knarsbeen", p, p.getRandom()).munten() >= 1150, "Knarsbeen and Kwark give a small chest");
        } finally {
            if (oud != null) {
                QuestMotor.ACTIES.put(Z10Ids.ACTIE_SCENE, oud);
            } else {
                QuestMotor.ACTIES.remove(Z10Ids.ACTIE_SCENE);
            }
            Z10Raid.wisAlles();
        }
        helper.succeed();
    }

    /** The robot: one player from the cushion on the quay to the clear, through every part, with the real triggers. */
    @GuhTest(template = "empty", batch = BATCH + "_robot", timeoutTicks = 400)
    public static void soloClear(GameTestHelper helper) {
        ServerLevel sl = helper.getLevel();
        hier(helper);
        helper.runAfterDelay(30, () -> {
            Vec3 k = Vec3.atBottomCenterOf(Z10RaidPlekken.start());
            vloer(sl, k, 3);
            ServerPlayer p = speler(helper, k);
            Z10Raid.actie(p, "open");
            Z10Raid.cirkel(sl, 3000);
            Z10Raid.cirkel(sl, 3070);
            Z10Raid.Groep g = Z10Raid.groep();
            helper.assertTrue(g != null && g.halte == 1 && g.n == 1, "started alone");
            // part 1
            Vec3 v = Z10RaidPlekken.ventiel(0);
            vloer(sl, v, 2);
            p.snapTo(v.x + 1, v.y, v.z);
            Z10Raid.GRACHT.tick(sl);
            for (int i = 0; i < 3; i++) {
                for (int c = 0; c < 15; c++) {
                    Z10Raid.GRACHT.draai(sl, i, p);
                }
            }
            helper.assertTrue(g.halte == 2, "De Gracht (" + g.halte + ")");
            // part 2
            Vec3 m2 = Vec3.atBottomCenterOf(Z10RaidPlekken.midden(2));
            vloer(sl, m2, 8);
            Knarsbeen kb = (Knarsbeen) Z10RaidRegistry.maak(sl, 2);
            kb.snapTo(m2.x, m2.y, m2.z, 0, 0);
            kb.zetThuis(m2);
            sl.addFreshEntity(kb);
            p.snapTo(m2.x + 2, m2.y, m2.z);
            helper.assertTrue(kb.zDoetMee(p), "Knarsbeen fights the member");
            int ronde = 0;
            while (!kb.geplofd() && ronde++ < 6) {
                kb.vast(sl);
                p.snapTo(kb.getX() + 2, kb.getY(), kb.getZ());
                for (int i = 0; i < 20 && !kb.geplofd() && !kb.boven(); i++) {
                    kb.krijgSchade(kb.maxVads() * 0.08, p);
                    if (kb.vads() <= kb.maxVads() * Math.max(0, 1 - (kb.rondes + 1) / 3.0) + 0.5 && !kb.geplofd()) {
                        kb.omhoog(sl, true);
                    }
                }
            }
            helper.assertTrue(kb.geplofd() && g.halte == 3, "Knarsbeen sits (" + g.halte + ")");
            kb.discard();
            // part 3
            Vec3 mond = Buizenpost.mond();
            p.snapTo(mond.x, mond.y, mond.z);
            Buiskoker koker = Z10Raid.BUIZENPOST.rij(sl, p, Buizen.START);
            int stappen = 0;
            while (koker != null && p.getVehicle() == koker && stappen++ < 600) {
                koker.rij(sl, p, 0.55, 20);
            }
            helper.assertTrue(Z10RaidPlekken.inArena(3, p.getX(), p.getY(), p.getZ()) && !p.isPassenger(), "in De Postkamer");
            Vec3 m3 = Vec3.atBottomCenterOf(Z10RaidPlekken.midden(3));
            Kwark kw = (Kwark) Z10RaidRegistry.maak(sl, 3);
            kw.snapTo(m3.x, m3.y, m3.z, 0, 0);
            kw.zetThuis(m3);
            sl.addFreshEntity(kw);
            for (int i = 0; i < 3; i++) {
                for (int c = 0; c < 15; c++) {
                    kw.trek(sl, i, p);
                }
            }
            helper.assertTrue(kw.geplofd() && g.halte == 4, "Kwark gives up (" + g.halte + ")");
            kw.discard();
            // part 4
            p.snapTo(Buizenpost.valbuis().x, Buizenpost.valbuis().y, Buizenpost.valbuis().z);
            Z10Raid.valbuis(sl);
            helper.assertTrue(p.getVehicle() instanceof Buiskoker, "the drop tube");
            Buiskoker val = (Buiskoker) p.getVehicle();
            stappen = 0;
            while (p.getVehicle() == val && stappen++ < 400) {
                val.rij(sl, p, 0.55, 20);
            }
            Vec3 m4 = Vec3.atBottomCenterOf(Z10RaidPlekken.midden(4));
            vloer(sl, m4, 8);
            Drukduim d = (Drukduim) Z10RaidRegistry.maak(sl, 4);
            d.snapTo(m4.x, m4.y, m4.z, 0, 0);
            d.zetThuis(m4);
            sl.addFreshEntity(d);
            p.snapTo(m4.x + 4, m4.y, m4.z);
            helper.assertTrue(d.zDoetMee(p), "Drukduim fights the member");
            int slagen = 0;
            while (!d.geplofd() && slagen++ < 100) {
                d.krijgSchade(d.maxVads() * 0.05, p);
            }
            helper.assertTrue(d.geplofd() && g.klaar(), "Drukduim sits: the clear (" + slagen + " hits)");
            helper.assertTrue(Spelers.data(p).extra(Z10Ids.RAID_DATA).getBooleanOr("clear", false) && Spelers.data(p).extra(Z10Ids.RAID_DATA).getIntOr("clears", 0) == 1,
                    "one clear");
            helper.assertTrue(Keizersringen.heeft(p, "duim") && Z10Stand.vlag(p, Z10Ids.VLAG_DUIM_OM) && Z10RaidNa.wacht(p) && Z10RaidLoot.heeftTitel(p),
                    "ring, flag zone10_duim_om, the scenes wait, Duimbreed");
            helper.assertTrue(!Kussens.heeft(p), "the cushion went back to Knus");
            p.snapTo(m4.x, m4.y, m4.z);
            helper.assertTrue(Z10Raid.bewaak(sl, p) == 3 && p.blockPosition().closerThan(Z10RaidPlekken.buiten(), 2), "the light column takes you out");
            d.discard();
            weg(helper);
            helper.succeed();
        });
    }
}
