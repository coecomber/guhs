package nl.juiced.guhs.feature.vadsrijk.zone11.raid;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.economie.Cosmetica;
import nl.juiced.guhs.feature.vadsrijk.kern.Element;
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.LootTabel;
import nl.juiced.guhs.feature.vadsrijk.npc.QuestMotor;
import nl.juiced.guhs.feature.vadsrijk.party.Wachtrijen;
import nl.juiced.guhs.feature.vadsrijk.rijdier.Vahoegje;
import nl.juiced.guhs.feature.vadsrijk.zone11.Z11Ids;
import nl.juiced.guhs.feature.vadsrijk.zone11.Z11Stand;
import nl.juiced.guhs.gametest.GuhMockPlayer;
import nl.juiced.guhs.gametest.GuhTest;

/**
 * Zone 11 raid: the rules of Het Hof van Nooitgenoeg. Run: {@code runGameTestServer -Pgt=Z11RaidGameTests,Z11Contract}. Each test its own batch
 * (the raid is one shared place; {@link Z11RaidPlekken#testAnker} moves it next to the test, without the court's blocks; the gates are set as
 * bars there).
 */
public class Z11RaidGameTests {
    private static final String BATCH = "zone11raid";

    private static ServerPlayer speler(GameTestHelper helper, Vec3 waar) {
        ServerPlayer p = GuhMockPlayer.of(helper);
        p.setGameMode(GameType.SURVIVAL);
        p.snapTo(waar.x, waar.y, waar.z);
        Spelers.data(p).vads = Spelers.maxVads(p);
        return p;
    }

    private static void laad(ServerLevel sl, BlockPos c, int x1, int x2, int rz, boolean aan) {
        for (int cx = (c.getX() + x1) >> 4; cx <= (c.getX() + x2) >> 4; cx++) {
            for (int cz = (c.getZ() - rz) >> 4; cz <= (c.getZ() + rz) >> 4; cz++) {
                sl.setChunkForced(cx, cz, aan);
            }
        }
    }

    /** A floor under a spot (the blocks of the court are not there in a test). */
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
        BlockPos a = helper.absolutePos(new BlockPos(1, 4, 1)).offset(260, 0, 0);
        Z11RaidPlekken.testAnker = a;
        Z11RaidPlekken.testStart = a.offset(-262, 0, 0);
        Z11Raid.TEST_STRENG = true;
        Z11Raid.wisAlles();
        laad(helper.getLevel(), a, -270, 280, 32, true);
        return a;
    }

    private static void weg(GameTestHelper helper) {
        ServerLevel sl = helper.getLevel();
        Z11Raid.WACHTRIJ.testFilter = null;
        Z11Raid.KERKER.testFilter = null;
        Z11Raid.stop(sl);
        Z11Raid.wisAlles();
        Z11Raid.TEST_STRENG = false;
        if (Z11RaidPlekken.testAnker != null) {
            laad(sl, Z11RaidPlekken.testAnker, -270, 280, 32, false);
        }
        Z11RaidPlekken.testAnker = null;
        Z11RaidPlekken.testStart = null;
    }

    private static <T extends Z11RaidBaas> T zet(ServerLevel sl, EntityType<T> type, Vec3 c, int n) {
        T b = type.create(sl, EntitySpawnReason.COMMAND);
        b.testN = n;
        b.snapTo(c.x, c.y, c.z, 0, 0);
        b.stelIn(Z11RaidBaas.LEVEL, Element.GEEN, false, Set.of());
        b.zetThuis(c);
        b.schaal(0);
        sl.addFreshEntity(b);
        return b;
    }

    private static void hand(ServerPlayer p, int soort) {
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Gaven.item(soort), Gaven.aantal(p, soort) > 0 ? 1 : 1));
    }

    // ---- numbers ---------------------------------------------------------------------------------------------------------------

    @GuhTest(template = "empty", batch = BATCH + "_schaal")
    public static void schaalPerGroep(GameTestHelper helper) {
        helper.assertTrue(Z11Schaal.factor(1) == 0.8 && Math.abs(Z11Schaal.factor(4) - 2.35) < 1e-9 && Math.abs(Z11Schaal.factor(10) - 5.05) < 1e-9, "HP factor");
        helper.assertTrue(Z11Schaal.sterTicks(1) == 60 && Z11Schaal.sterTicks(2) == 40, "solo: Ringeling's star 3 s, else 2 s");
        helper.assertTrue(Z11Schaal.formulieren(1, 2) == 1 && Z11Schaal.formulieren(3, 2) == 1 && Z11Schaal.formulieren(4, 2) == 2 && Z11Schaal.formulieren(10, 1) == 1,
                "two forms in phase 2 for groups of 4+, solo one");
        helper.assertTrue(Z11Schaal.toeterVoor(1) == 120 && Z11Schaal.toeterVoor(5) == 80, "solo: the hooter talks only after 6 s");
        helper.assertTrue(Z11Schaal.grijpTicks(1) == 240 && Z11Schaal.grijpTicks(3) < 240 && Z11Schaal.deurTicks(1) > Z11Schaal.deurTicks(2), "solo: a grab every 12 s, a slower door");
        helper.assertTrue(Z11Schaal.piepVoor(1) > Z11Schaal.piepVoor(2), "solo: Piepvel warns earlier");
        int vorig = 0;
        for (int n = 1; n <= 10; n++) {
            helper.assertTrue(Z11Schaal.grijpers(n) >= vorig && Z11Schaal.grijpers(n) <= 7, "Grijpers per room grow with the group (" + n + ")");
            vorig = Z11Schaal.grijpers(n);
        }
        helper.assertTrue(Z11Ids.RAID_DELEN.size() == Z11RaidPlekken.HALTES && Z11Ids.RAID_BAZEN.equals(List.of(Z11Raid.BAZEN[2], Z11Raid.BAZEN[3], Z11Raid.BAZEN[4])),
                "four parts, the three bosses of the contract");
        helper.assertTrue(Z11RaidPlekken.in(Z11RaidPlekken.X, 100, Z11RaidPlekken.Z) && !Z11RaidPlekken.in(6291, 150, -3541), "the pocket is far off the map");
        helper.assertTrue(Z11RaidPlekken.POORTEN.length == Z11RaidPlekken.POORT_NAMEN.length, "every gate has a name");
        int[][] b = Z11RaidPlekken.ARENA;
        for (int h = 1; h <= 4; h++) {
            helper.assertTrue(b[h][1] - b[h][0] < 2 * Z11RaidPlekken.RX && b[h][0] > -Z11RaidPlekken.RX && b[h][1] < Z11RaidPlekken.RX, "stop " + h + " fits the pocket");
        }
        helper.assertTrue(Vahoegje.RAIDS.stream().noneMatch(r -> r.sleutel().equals(Z11Ids.RAID_DATA)), "NOT one of Vahoegje's raids");
        helper.assertTrue(Wachtrijen.RAIDS.contains(Z11Ids.RAID_WACHTRIJ), "the party queue knows \"zone11\"");
        helper.succeed();
    }

    // ---- the way in --------------------------------------------------------------------------------------------------------------

    @GuhTest(template = "empty", batch = BATCH + "_in", timeoutTicks = 200)
    public static void binnenKomen(GameTestHelper helper) {
        ServerLevel sl = helper.getLevel();
        hier(helper);
        helper.runAfterDelay(20, () -> {
            Vec3 k = Vec3.atBottomCenterOf(Z11RaidPlekken.start());
            vloer(sl, k, 3);
            ServerPlayer p = speler(helper, k);
            helper.assertTrue(!Z11Raid.open(p), "closed before De laatste duim (no level asked)");
            Spelers.data(p).generiekXp = 0;
            Z11Raid.cirkel(sl, 1000);
            Z11Raid.cirkel(sl, 1100);
            helper.assertTrue(Z11Raid.groep() == null, "closed: the cushion does nothing");
            helper.assertTrue(Z11Raid.partyInRij(List.of(p)) != null, "closed: no party queue either");
            Z11Raid.actie(p, "open");
            helper.assertTrue(Z11Raid.open(p), "open with the quest action zone11_raid:open (lv 1!)");
            Z11Raid.cirkel(sl, 2000);
            Z11Raid.cirkel(sl, 2040);
            helper.assertTrue(Z11Raid.groep() == null, "2 s on the cushion: not yet");
            Z11Raid.cirkel(sl, 2070);
            Z11Raid.Groep g = Z11Raid.groep();
            helper.assertTrue(g != null && g.halte == 1 && g.n == 1 && Z11Raid.inGroep(p), "3 s on the cushion: in, alone");
            helper.assertTrue(p.blockPosition().closerThan(Z11RaidPlekken.landing(1), 2), "at the back of the queue inside the court");
            helper.assertTrue(Gaven.aantal(p, Gaven.KOEKJE) == 5 && Gaven.aantal(p, Gaven.SOK) == 5 && Gaven.aantal(p, Gaven.BLOEM) == 5,
                    "the Geefmandje: five cookies, socks, flowers");
            helper.assertTrue(Spelers.data(p).extra(Z11Ids.RAID_DATA).getIntOr("fase", 0) == 1, "fase 1");
            for (int i = 0; i < Z11RaidPlekken.POORTEN.length; i++) {
                helper.assertTrue(!Z11RaidBouw.poortOpen(sl, i), "every gate shut at the start: " + Z11RaidPlekken.POORT_NAMEN[i]);
            }
            helper.assertTrue(Z11Raid.vinger(sl, Vinger.RINGELING) != null, "Hertogin Ringeling helps in De Wachtrij");
            // a second group queues
            ServerPlayer q = speler(helper, k.add(0.5, 0, 0));
            Z11Raid.actie(q, "open");
            helper.assertTrue(Z11Raid.partyInRij(List.of(q)) == null && Z11Raid.RIJ.size() == 1, "one group at a time: the next one is in the queue");
            helper.assertTrue(Z11Raid.partyInRij(List.of(p)) != null, "who is in the raid can't queue again");
            // a stranger inside is put out; the exit button
            q.snapTo(Z11RaidPlekken.landing(1).getX() + 0.5, Z11RaidPlekken.landing(1).getY(), Z11RaidPlekken.landing(1).getZ() + 0.5);
            helper.assertTrue(Z11Raid.bewaak(sl, q) == 1, "not a member: out");
            helper.assertTrue(Z11Raid.verlaat(p) && Gaven.aantal(p, Gaven.KOEKJE) == 0 && p.blockPosition().closerThan(Z11RaidPlekken.buiten(), 2),
                    "the exit button: out, the gifts stay inside");
            weg(helper);
            helper.succeed();
        });
    }

    // ---- part 1 De Wachtrij ---------------------------------------------------------------------------------------------------------

    @GuhTest(template = "empty", batch = BATCH + "_wachtrij", timeoutTicks = 300)
    public static void wachtrij(GameTestHelper helper) {
        ServerLevel sl = helper.getLevel();
        hier(helper);
        helper.runAfterDelay(20, () -> {
            Vec3 s = Vec3.atBottomCenterOf(Z11RaidPlekken.landing(1));
            vloer(sl, s, 3);
            ServerPlayer p = speler(helper, s);
            Z11Raid.Groep g = Z11Raid.start(sl, List.of(p.getUUID()));
            Wachtrij w = Z11Raid.WACHTRIJ;
            p.snapTo(s.x, s.y, s.z);
            w.tick(sl);
            helper.assertTrue(w.begonnen() && w.grijpers(sl).size() == Z11Schaal.grijpers(1), "the first member inside: it runs, Grijpers on the rails");
            // a hook: Ringeling's star, then it lands on you
            w.ster(sl, p.position());
            w.land(sl, new Vec3(p.getX(), s.y, p.getZ()), List.of(p));
            helper.assertTrue(w.hangt(p) && w.gegrepen == 1, "on the star when the hook lands: you hang");
            Z11Raid.geefLos(sl, p, Gaven.SOK);
            helper.assertTrue(w.hangt(p) && Gaven.aantal(p, Gaven.SOK) == 5, "solo: your own sock does not work in the first 2 s");
            w.hangt.get(p.getUUID())[1] -= Z11Schaal.ZELF_LOS;
            Z11Raid.geefLos(sl, p, Gaven.SOK);
            helper.assertTrue(!w.hangt(p) && Gaven.aantal(p, Gaven.SOK) == 4 && w.losgemaakt == 1, "after 2 s: a sock and you are free, on your spot");
            // hung too long: at the back of the queue
            p.snapTo(s.x + 30, s.y, s.z);
            w.grijp(sl, p);
            w.hangt.get(p.getUUID())[0] = sl.getGameTime();
            w.tick(sl);
            helper.assertTrue(!w.hangt(p) && w.achteraan == 1 && p.blockPosition().closerThan(Z11RaidPlekken.zaalStart(0), 2), "too long on the hook: back to the start of the room");
            // a teammate gives a sock (a second player who is in the group)
            ServerPlayer q = speler(helper, s.add(1, 0, 0));
            g.leden.add(q.getUUID());
            Gaven.vul(q);
            w.grijp(sl, p);
            helper.assertTrue(Z11Raid.geefAan(sl, q, Gaven.SOK, p) && !w.hangt(p) && Gaven.aantal(q, Gaven.SOK) == 4, "a teammate hands you down with a sock");
            g.leden.remove(q.getUUID());
            // a Grijper: no hit without a gift; a gift in his hook = 6 s surprised and he can be cheered up
            Grijper a = w.grijpers(sl).get(0), b = w.grijpers(sl).get(1);
            p.snapTo(a.getX() + 1, s.y, a.getZ());
            double va = b.vads();
            b.krijgSchade(b.maxVads() * 0.2, p);
            helper.assertTrue(b.vads() == va, "an empty hook: he can't be hit");
            helper.assertTrue(Z11Raid.geefAan(sl, p, Gaven.KOEKJE, a) && a.verbaasd() && Gaven.aantal(p, Gaven.KOEKJE) == 4, "a cookie in his hook: ...He?");
            double v0 = a.vads();
            a.krijgSchade(a.maxVads() * 0.2, p);
            helper.assertTrue(a.vads() < v0, "surprised: he can be hit");
            // every room: cheer all its Grijpers up, the gate opens, the next room
            for (int zaal = 0; zaal < 3; zaal++) {
                for (Grijper gr : w.grijpers(sl)) {
                    p.snapTo(gr.getX() + 1, s.y, gr.getZ());
                    Gaven.klaarNu(p);
                    Gaven.vul(p);
                    Z11Raid.geefAan(sl, p, Gaven.BLOEM, gr);
                    gr.krijgSchade(gr.vads() + 1, null);
                }
                p.snapTo(s.x, s.y, s.z);
                w.tick(sl);
                helper.assertTrue(w.zaal == zaal + 1, "room " + (zaal + 1) + " done (" + w.zaal + ")");
            }
            helper.assertTrue(Z11RaidBouw.poortOpen(sl, Z11RaidPlekken.P_ZAAL2) && Z11RaidBouw.poortOpen(sl, Z11RaidPlekken.P_ZAAL3)
                    && Z11RaidBouw.poortOpen(sl, Z11RaidPlekken.P_LOKET) && !Z11RaidBouw.poortOpen(sl, Z11RaidPlekken.P_LOKETDEUR), "three gates open, the loket door not yet");
            // the loket: no number, but a cookie
            w.loket(sl, p, -1);
            helper.assertTrue(!w.loketOpen, "no cookie: \"Nummer? U heeft geen nummer.\"");
            Gaven.klaarNu(p);
            Gaven.vul(p);
            w.loket(sl, p, Gaven.KOEKJE);
            helper.assertTrue(w.loketOpen && Gaven.aantal(p, Gaven.KOEKJE) == 4, "a cookie through the hatch, a stamp");
            for (int i = 0; i < 40 && g.halte == 1; i++) {
                w.tick(sl);
            }
            helper.assertTrue(g.halte == 2 && Z11RaidBouw.poortOpen(sl, Z11RaidPlekken.P_LOKETDEUR) && Z11Raid.vinger(sl, Vinger.WIJSNEUS) != null,
                    "\"Volgende.\": De Loketzaal, Wijsneus is there");
            weg(helper);
            helper.succeed();
        });
    }

    // ---- part 2 De Loketzaal, Camembert -------------------------------------------------------------------------------------------

    @GuhTest(template = "empty", batch = BATCH + "_camembert", timeoutTicks = 300)
    public static void camembert(GameTestHelper helper) {
        ServerLevel sl = helper.getLevel();
        hier(helper);
        helper.runAfterDelay(20, () -> {
            Vec3 m = Vec3.atBottomCenterOf(Z11RaidPlekken.midden(2));
            vloer(sl, m, 14);
            Z11Raid.zetHalte(sl, 2);
            Camembert c = zet(sl, Z11RaidRegistry.CAMEMBERT.get(), m, 1);
            Z11Raid.testCamembert = c;
            ServerPlayer p = speler(helper, m.add(4, 0, 0));
            Z11Raid.DEV_MEE.add(p.getUUID());
            Gaven.vul(p);
            c.vecht(sl, List.of(p));
            helper.assertTrue(c.vraag().size() == 1, "solo: one form over his head");
            double v0 = c.vads();
            c.krijgSchade(1000, p);
            double dicht = v0 - c.vads();
            helper.assertTrue(dicht > 1 && dicht < 400, "the crust: damage x 0.25 (" + dicht + ")");
            // a wrong form
            int[] want = c.vraag().get(0);
            HofDing loket = Z11Raid.ding(sl, HofDing.LOKET, (want[0] + 1) % 4), paal = Z11Raid.ding(sl, HofDing.PAAL, want[1]);
            helper.assertTrue(loket != null && paal != null && Z11Raid.ding(sl, HofDing.TOETER, 5) != null, "four booths, four posts, six hooters");
            Z11Raid.gebruik(sl, loket, p);
            Z11Raid.gebruik(sl, paal, p);
            Z11Raid.geefAan(sl, p, -1, c);
            helper.assertTrue(c.fout == 1 && !c.korstOpen(), "a wrong colour: Afgewezen");
            // the right one: fetch, stamp, give
            Z11Raid.gebruik(sl, Z11Raid.ding(sl, HofDing.LOKET, want[0]), p);
            Z11Raid.geefAan(sl, p, -1, c);
            helper.assertTrue(c.goed == 0, "not stamped yet: he waits");
            Z11Raid.gebruik(sl, paal, p);
            Z11Raid.geefAan(sl, p, -1, c);
            helper.assertTrue(c.goed == 1 && c.korstOpen(), "the right form: his crust bursts");
            double v1 = c.vads();
            c.krijgSchade(1000, p);
            helper.assertTrue(Math.abs((v1 - c.vads()) / dicht - 8) < 0.5, "crust open: double damage, 8 x the crust (" + (v1 - c.vads()) + ")");
            // the hooter: Wijsneus points, hold it 2 s to switch it off
            c.toeterT = 1;
            c.vecht(sl, List.of(p));
            int nr = c.toeterNr;
            helper.assertTrue(nr >= 0 && c.toeterFase == 1 && Z11Raid.ding(sl, HofDing.TOETER, nr).stand() > 0.4f, "Wijsneus points: \"Daar.\"");
            for (int i = 0; i < 10; i++) {
                c.toeterUit(sl, nr, p);
            }
            helper.assertTrue(c.toetersUit == 1 && c.toeterFase == 0, "held 2 s: switched off before it talks");
            c.toeterT = 1;
            c.vecht(sl, List.of(p));
            c.toeterT = 1;
            c.vecht(sl, List.of(p));
            helper.assertTrue(c.toeterPraat() && c.toetersPraat == 1, "not switched off: it talks (the colours look grey)");
            // phase 3: down to 19 %, then warm socks
            c.krijgSchade(c.maxVads() * 3, null);
            helper.assertTrue(c.vads() >= c.maxVads() * 0.18 && !c.geplofd(), "never below 19 % before the socks");
            c.krijgSchade(1, null);
            helper.assertTrue(c.fase() >= 3, "phase 3: he melts when he gets warm");
            HofDing komfoor = Z11Raid.ding(sl, HofDing.KOMFOOR, 0);
            helper.assertTrue(komfoor != null, "three stoves");
            double v3 = c.vads();
            c.krijgSchade(1000, p);
            helper.assertTrue(c.vads() == v3, "phase 3: only warm socks");
            for (int i = 0; i < Z11Schaal.SOKKEN; i++) {
                Z11Raid.gebruik(sl, komfoor, p);
                Z11Raid.geefAan(sl, p, Gaven.SOK, c);
            }
            helper.assertTrue(c.sokken == Z11Schaal.SOKKEN && c.geplofd(), "three warm socks: a puddle of himself");
            c.discard();
            weg(helper);
            helper.succeed();
        });
    }

    // ---- part 3 De Kale Kerker, Mascarpone ------------------------------------------------------------------------------------------

    @GuhTest(template = "empty", batch = BATCH + "_kerker", timeoutTicks = 300)
    public static void kerker(GameTestHelper helper) {
        ServerLevel sl = helper.getLevel();
        hier(helper);
        helper.runAfterDelay(20, () -> {
            Vec3 s = Vec3.atBottomCenterOf(Z11RaidPlekken.landing(3));
            vloer(sl, s, 3);
            ServerPlayer p = speler(helper, s);
            Z11Raid.Groep g = Z11Raid.start(sl, List.of(p.getUUID()));
            Z11Raid.naarHalte(sl, g, 3);
            Kerker k = Z11Raid.KERKER;
            p.snapTo(s.x, s.y, s.z);
            k.tick(sl);
            List<Grijper> pat = k.patrouilles(sl);
            helper.assertTrue(k.begonnen() && pat.size() == Z11Schaal.patrouilles(1) && Z11Raid.vinger(sl, Vinger.BRIE) != null && Z11Raid.vinger(sl, Vinger.PIEPVEL) != null,
                    "patrols, Brie, Piepvel in his cell");
            helper.assertTrue(!Z11Raid.magSpawnen(3), "Mascarpone waits behind the cell door");
            // seen in front of a patrol's lantern: back to the last cage
            Grijper a = pat.get(2);
            Vec3 voor = a.position().add(Vec3.directionFromRotation(0, a.getYRot()).scale(3));
            vloer(sl, voor, 1);
            p.snapTo(voor.x, a.getY(), voor.z);
            helper.assertTrue(a.ziet(sl, p), "in front of his lantern: seen");
            k.gezien(sl, p, a);
            helper.assertTrue(p.blockPosition().closerThan(Z11RaidPlekken.kooiPlek(Z11RaidPlekken.kooi(voor.x)), 2) && Spelers.data(p).vads >= Spelers.maxVads(p) - 0.01,
                    "caught: back to the last cage, no damage");
            // Brie's army: every patrol looks at it
            k.mars(sl);
            p.snapTo(voor.x, a.getY(), voor.z);
            helper.assertTrue(k.marcheert(sl) && !a.ziet(sl, p) && k.marsen == 1, "while Brie's army marches: nobody sees you");
            // the jailers: a cookie, the key falls
            int i = 0;
            for (Grijper c : List.copyOf(pat)) {
                c.discard();
            }
            for (var e : sl.getEntitiesOfClass(Grijper.class, new net.minecraft.world.phys.AABB(Z11RaidPlekken.anker()).inflate(300, 20, 40))) {
                if (e.modus() == Grijper.CIPIER) {
                    helper.assertTrue(!Z11Raid.geefAan(sl, p, Gaven.SOK, e) || k.sleutels == i, "a sock is not a cookie");
                    Z11Raid.geefAan(sl, p, Gaven.KOEKJE, e);
                    i++;
                    helper.assertTrue(k.sleutels == i && !e.sleutel, "key " + i);
                }
            }
            helper.assertTrue(i == 3 && k.cellenOpen() && Z11RaidBouw.poortOpen(sl, Z11RaidPlekken.P_CELLEN) && Z11Raid.magSpawnen(3),
                    "three keys: the cell door opens, Mascarpone may come");
            // Mascarpone: the floor turns in phase 2
            Vec3 m = Vec3.atBottomCenterOf(Z11RaidPlekken.midden(3));
            vloer(sl, m, 14);
            Mascarpone ms = zet(sl, Z11RaidRegistry.MASCARPONE.get(), m, 1);
            p.snapTo(m.x + 2, m.y, m.z + 3);
            ms.krijgSchade(ms.maxVads() * 0.55, null);
            helper.assertTrue(ms.fase() >= 2, "phase 2");
            ms.gloei(sl);
            Vec3 tegel = ms.gloeit().get(0);
            p.snapTo(tegel.x, tegel.y, tegel.z);
            Spelers.data(p).vads = Spelers.maxVads(p);
            ms.draai(sl);
            helper.assertTrue(Spelers.data(p).vads >= Spelers.maxVads(p) - 0.01 && ms.geraakt == 0, "on a glowing tile: safe");
            ms.gloei(sl);
            p.snapTo(m.x, m.y, m.z + 13);
            ms.draai(sl);
            helper.assertTrue(ms.geraakt == 1, "off the tiles: hit");
            ms.discard();
            // the stop done: Piepvel's cell opens, he comes along
            Z11Raid.halteKlaar(sl, 3);
            helper.assertTrue(g.halte == 4 && Z11RaidBouw.poortOpen(sl, Z11RaidPlekken.P_PIEPVEL) && Z11RaidBouw.poortOpen(sl, Z11RaidPlekken.P_TROON),
                    "Piepvel free, the way to the troondeur open");
            Vinger pv = Z11Raid.vinger(sl, Vinger.PIEPVEL);
            helper.assertTrue(pv != null && pv.vrij(), "part 4: Piepvel goes along (" + pv + ")");
            helper.assertTrue(Z11Raid.vinger(sl, Vinger.DRUKDUIM) != null, "part 4: Drukduim in the door");
            helper.assertTrue(Z11Raid.bloemen(sl).size() == Z11RaidPlekken.BLOEMEN.length, "part 4: the flowers of hq15 (" + Z11Raid.bloemen(sl).size() + ")");
            weg(helper);
            helper.succeed();
        });
    }

    // ---- part 4 De Troondeur, Pecorino ----------------------------------------------------------------------------------------------

    @GuhTest(template = "empty", batch = BATCH + "_pecorino", timeoutTicks = 300)
    public static void pecorino(GameTestHelper helper) {
        ServerLevel sl = helper.getLevel();
        hier(helper);
        helper.runAfterDelay(20, () -> {
            Vec3 m = Vec3.atBottomCenterOf(Z11RaidPlekken.midden(4));
            vloer(sl, m, 14);
            Z11Raid.testGroep(1);
            Z11Raid.groep().halte = 4;
            Z11Raid.zetHalte(sl, 4);
            Pecorino pc = zet(sl, Z11RaidRegistry.PECORINO.get(), m, 1);
            ServerPlayer p = speler(helper, m.add(5, 0, 0)), q = speler(helper, m.add(-5, 0, 2));
            Z11Raid.DEV_MEE.add(p.getUUID());
            Z11Raid.DEV_MEE.add(q.getUUID());
            Gaven.vul(p);
            Gaven.vul(q);
            Vinger pv = Z11Raid.vinger(sl, Vinger.PIEPVEL);
            // the grab: a gift in his hook in time = it fails, he is open
            int al = pv.alarmen;
            pc.grijp(sl, p);
            helper.assertTrue(pv.alarmen == al + 1, "Piepvel squeaks before a big attack");
            helper.assertTrue(Z11Raid.geefAan(sl, q, Gaven.BLOEM, pc) && pc.mislukt == 1 && pc.open(), "a gift in his hook: the grab fails, he is open");
            double v0 = pc.vads();
            pc.krijgSchade(1000, p);
            helper.assertTrue(v0 - pc.vads() > 1500, "open: double damage (" + (v0 - pc.vads()) + ")");
            // the grab without a gift
            Spelers.data(p).vads = Spelers.maxVads(p);
            pc.grijp(sl, p);
            pc.grijpTot = sl.getGameTime();
            pc.vecht(sl, List.of(p, q));
            helper.assertTrue(pc.gegrepen == 1 && Spelers.data(p).vads < Spelers.maxVads(p), "no gift: grabbed");
            // naar de deur: somebody in between with a gift in hand
            double d0 = pc.deur();
            pc.naarDeur(sl);
            Vec3 dd = pc.drukduim();
            Vec3 tussen = pc.position().lerp(dd, 0.5);
            vloer(sl, tussen, 1);
            q.snapTo(tussen.x, m.y, tussen.z);
            hand(q, Gaven.SOK);
            pc.deurKlaar(sl);
            helper.assertTrue(pc.schilden == 1 && pc.deur() <= d0 + 0.001, "a gift is a shield: the door stays");
            q.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            p.snapTo(m.x + 5, m.y, m.z + 9);   // (p holds his cookies: out of the line)
            pc.naarDeur(sl);
            pc.deurKlaar(sl);
            helper.assertTrue(pc.deurDichter == 1 && pc.deur() > d0, "nobody between: the door shuts a bit more");
            // phase 3: "De Keizer heeft lange armen": safe at a flower
            for (int i = 0; i < 12 && pc.fase() < 3; i++) {
                pc.krijgSchade(pc.maxVads() * 0.1, null);
            }
            helper.assertTrue(pc.fase() >= 3, "phase 3 (" + pc.vads() / pc.maxVads() + ")");
            Vec3 bloem = Z11Raid.bloemen(sl).get(0);
            p.snapTo(bloem.x, bloem.y, bloem.z);
            q.snapTo(m.x, m.y, m.z + 6);
            Spelers.data(p).vads = Spelers.maxVads(p);
            Spelers.data(q).vads = Spelers.maxVads(q);
            int bloemen = Z11Raid.bloemen(sl).size();
            Z11Raid.geefLos(sl, q, Gaven.BLOEM);
            helper.assertTrue(Z11Raid.bloemen(sl).size() == bloemen + 1, "a flower put down: a safe spot of your own");
            pc.armen(sl);
            pc.armenKlaar(sl);
            helper.assertTrue(Spelers.data(p).vads >= Spelers.maxVads(p) - 0.01 && Spelers.data(q).vads >= Spelers.maxVads(q) - 0.01,
                    "at a flower (an old one or your own): safe");
            q.snapTo(m.x, m.y, m.z - 9);
            pc.armen(sl);
            pc.armenKlaar(sl);
            helper.assertTrue(Spelers.data(q).vads < Spelers.maxVads(q), "away from the flowers: hooks out of every wall");
            // the door shut = the enrage
            pc.fouten = 100;
            pc.vecht(sl, List.of(p));
            helper.assertTrue(pc.deur() >= 1, "the troondeur shut");
            pc.discard();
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
            Vec3 s = Vec3.atBottomCenterOf(Z11RaidPlekken.landing(1));
            vloer(sl, s, 3);
            ServerPlayer p = speler(helper, s);
            Z11Raid.Groep g = Z11Raid.start(sl, List.of(p.getUUID()));
            p.snapTo(s.x, s.y, s.z);
            Z11Raid.WACHTRIJ.tick(sl);
            long nu = sl.getGameTime();
            Z11Raid.wipeTick(sl, g, List.of(p), nu);
            helper.assertTrue(g.gevechtStart >= 0 && g.leegInArena == 0, "the queue runs, somebody stands");
            helper.assertTrue(Z11RaidPlekken.landing(1).equals(Z11Raid.checkpoint(p)), "fainting wakes you at the start of this part");
            p.snapTo(s.x, s.y + 60, s.z);   // (out of the rooms)
            for (int i = 0; i < 5; i++) {
                Z11Raid.wipeTick(sl, g, List.of(p), nu);
            }
            helper.assertTrue(g.wipes == 0, "two and a half seconds: not yet");
            Z11Raid.wipeTick(sl, g, List.of(p), nu);
            helper.assertTrue(g.wipes == 1 && g.halte == 1 && !Z11Raid.WACHTRIJ.begonnen() && Z11Raid.WACHTRIJ.zaal == 0, "three seconds nobody: the same part from the start");
            Z11Raid.halteKlaar(sl, 1);
            helper.assertTrue(g.halte == 2, "a part done: on");
            Z11Raid.halteKlaar(sl, 4);
            helper.assertTrue(g.halte == 2, "only the group's own part counts");
            Z11Raid.plat(sl, 4);
            helper.assertTrue(g.wipes == 1, "the door elsewhere: nothing");
            Z11Raid.plat(sl, 2);
            helper.assertTrue(g.wipes == 2 && g.halte == 2, "in your part: that part again");
            weg(helper);
            helper.succeed();
        });
    }

    // ---- rewards ---------------------------------------------------------------------------------------------------------------------

    @GuhTest(template = "empty", batch = BATCH + "_clear")
    public static void beloningEenKeer(GameTestHelper helper) {
        ServerPlayer p = GuhMockPlayer.of(helper);
        Z11Raid.Groep g = Z11Raid.testGroep(1);
        var oud = QuestMotor.ACTIES.get(Z11Ids.ACTIE_SCENE);
        List<String> scenes = new ArrayList<>();
        try {
            LootTabel.Resultaat eerste = Z11RaidLoot.clearKist(p, g, p.getRandom());
            helper.assertTrue(eerste.munten() >= 4800 && !eerste.items().isEmpty(), "first clear: coins and a Welgenoeg piece");
            LootTabel.Resultaat tweede = Z11RaidLoot.clearKist(p, g, p.getRandom());
            helper.assertTrue(tweede.items().size() >= 1, "every clear a chest");
            helper.assertTrue(Spelers.data(p).extra(Z11Ids.RAID_DATA).getIntOr("clears", 0) == 2 && Spelers.data(p).extra(Z11Ids.RAID_DATA).getBooleanOr("clear", false),
                    "2 clears, the flag");
            Z11RaidLoot.titels(p, g);
            helper.assertTrue(Cosmetica.heeftTitel(p, Z11RaidLoot.TITEL) && Z11Ids.TITELS.contains(Z11RaidLoot.TITEL), "title Deurenopener");
            int voor = Z11RaidHaken.geroepen;
            Z11RaidHaken.klaar(p);
            helper.assertTrue(Z11RaidHaken.geroepen == voor + 1 && Z11Stand.vlag(p, Z11Ids.VLAG_RAID), "hook + flag zone11_raid (hq17 opens)");
            helper.assertTrue(!Z11Stand.vlag(p, Z11Ids.VLAG_KEIZER), "the raid never sets keizer_verslagen");
            QuestMotor.ACTIES.put(Z11Ids.ACTIE_SCENE, (q, arg) -> scenes.add(arg));
            Z11RaidNa.begin(p);
            helper.assertTrue(scenes.isEmpty() && Z11RaidNa.rest(p).size() == 3, "a few seconds later");
            Z11RaidNa.vergeet();   // (logged out before they started)
            Z11Raid.in(p);
            helper.assertTrue(Z11RaidNa.speel(p) && Z11RaidNa.speel(p) && Z11RaidNa.speel(p) && !Z11RaidNa.speel(p), "three, one after the other");
            helper.assertTrue(Z11RaidNa.rest(p).isEmpty() && scenes.equals(Z11RaidNa.SCENES), "piepvel_vrij, vijf_vingers, troondeur, exactly once: " + scenes);
            helper.assertTrue(Z11Ids.SCENES.containsAll(Z11RaidNa.SCENES), "the scenes of the contract");
            helper.assertTrue(Z11Ids.MELDINGEN.contains("raid_klaar"), "the meld of the contract");
            helper.assertTrue(Z11RaidLoot.baasKist("camembert", p, p.getRandom()).munten() >= 1350, "Camembert and Mascarpone give a small chest");
            helper.assertTrue(Z11RaidLoot.STUKKEN.contains("welgenoeg_helm") && Z11RaidLoot.SET_ITEMS.size() == 4, "the Welgenoeg set, four pieces");
        } finally {
            if (oud != null) {
                QuestMotor.ACTIES.put(Z11Ids.ACTIE_SCENE, oud);
            } else {
                QuestMotor.ACTIES.remove(Z11Ids.ACTIE_SCENE);
            }
            Z11Raid.wisAlles();
        }
        helper.succeed();
    }

    /** The robot: one player from the cushion in De Poortkamer to the clear, through every part, with the real triggers. */
    @GuhTest(template = "empty", batch = BATCH + "_robot", timeoutTicks = 500)
    public static void soloClear(GameTestHelper helper) {
        ServerLevel sl = helper.getLevel();
        hier(helper);
        helper.runAfterDelay(30, () -> {
            Vec3 k = Vec3.atBottomCenterOf(Z11RaidPlekken.start());
            vloer(sl, k, 3);
            ServerPlayer p = speler(helper, k);
            Z11Raid.actie(p, "open");
            Z11Raid.cirkel(sl, 3000);
            Z11Raid.cirkel(sl, 3070);
            Z11Raid.Groep g = Z11Raid.groep();
            helper.assertTrue(g != null && g.halte == 1 && g.n == 1, "started alone");
            // part 1: three rooms of Grijpers, then the loket
            Wachtrij w = Z11Raid.WACHTRIJ;
            Vec3 s = Vec3.atBottomCenterOf(Z11RaidPlekken.landing(1));
            vloer(sl, s, 3);
            p.snapTo(s.x, s.y, s.z);
            w.tick(sl);
            for (int zaal = 0; zaal < 3; zaal++) {
                for (Grijper gr : w.grijpers(sl)) {
                    Gaven.klaarNu(p);
                    Gaven.vul(p);
                    Z11Raid.geefAan(sl, p, Gaven.KOEKJE, gr);
                    gr.krijgSchade(gr.vads() + 1, null);
                }
                w.tick(sl);
            }
            Gaven.vul(p);
            w.loket(sl, p, Gaven.KOEKJE);
            for (int i = 0; i < 40 && g.halte == 1; i++) {
                w.tick(sl);
            }
            helper.assertTrue(g.halte == 2, "De Wachtrij (" + g.halte + ")");
            // part 2: Camembert, with the real arena spawn
            Vec3 m2 = Vec3.atBottomCenterOf(Z11RaidPlekken.midden(2));
            vloer(sl, m2, 8);
            Camembert c = (Camembert) Z11RaidRegistry.maak(sl, 2);
            c.snapTo(m2.x, m2.y, m2.z, 0, 0);
            c.zetThuis(m2);
            sl.addFreshEntity(c);
            Z11Raid.testCamembert = c;
            p.snapTo(m2.x + 3, m2.y, m2.z);
            helper.assertTrue(c.zDoetMee(p), "Camembert fights the member");
            c.vecht(sl, List.of(p));
            for (int i = 0; i < 40 && c.fase() < 3; i++) {
                int[] want = c.vraag().isEmpty() ? null : c.vraag().get(0);
                if (want != null) {
                    Z11Raid.gebruik(sl, Z11Raid.ding(sl, HofDing.LOKET, want[0]), p);
                    Z11Raid.gebruik(sl, Z11Raid.ding(sl, HofDing.PAAL, want[1]), p);
                    Z11Raid.geefAan(sl, p, -1, c);
                } else {
                    c.nieuweVraag(sl);
                }
                c.krijgSchade(c.maxVads() * 0.1, null);
            }
            Gaven.klaarNu(p);
            Gaven.vul(p);
            for (int i = 0; i < Z11Schaal.SOKKEN; i++) {
                Z11Raid.gebruik(sl, Z11Raid.ding(sl, HofDing.KOMFOOR, i), p);
                Z11Raid.geefAan(sl, p, Gaven.SOK, c);
            }
            helper.assertTrue(c.geplofd() && g.halte == 3, "Camembert melts (" + g.halte + ")");
            c.discard();
            Z11Raid.testCamembert = null;
            // part 3: three cookies, then Mascarpone
            for (var e : sl.getEntitiesOfClass(Grijper.class, new net.minecraft.world.phys.AABB(Z11RaidPlekken.anker()).inflate(300, 20, 40))) {
                if (e.modus() == Grijper.CIPIER) {
                    Gaven.klaarNu(p);
                    Gaven.vul(p);
                    Z11Raid.geefAan(sl, p, Gaven.KOEKJE, e);
                }
            }
            helper.assertTrue(Z11Raid.KERKER.cellenOpen() && Z11Raid.magSpawnen(3), "three keys");
            Vec3 m3 = Vec3.atBottomCenterOf(Z11RaidPlekken.midden(3));
            vloer(sl, m3, 8);
            Mascarpone ms = (Mascarpone) Z11RaidRegistry.maak(sl, 3);
            ms.snapTo(m3.x, m3.y, m3.z, 0, 0);
            ms.zetThuis(m3);
            sl.addFreshEntity(ms);
            p.snapTo(m3.x + 3, m3.y, m3.z);
            for (int i = 0; i < 100 && !ms.geplofd(); i++) {
                ms.krijgSchade(ms.maxVads() * 0.05, null);
            }
            helper.assertTrue(ms.geplofd() && g.halte == 4, "Mascarpone sits (" + g.halte + ")");
            ms.discard();
            // part 4: Pecorino
            Vec3 m4 = Vec3.atBottomCenterOf(Z11RaidPlekken.midden(4));
            vloer(sl, m4, 8);
            Pecorino pc = (Pecorino) Z11RaidRegistry.maak(sl, 4);
            pc.snapTo(m4.x, m4.y, m4.z, 0, 0);
            pc.zetThuis(m4);
            sl.addFreshEntity(pc);
            p.snapTo(m4.x + 4, m4.y, m4.z);
            helper.assertTrue(pc.zDoetMee(p), "Pecorino fights the member");
            for (int i = 0; i < 100 && !pc.geplofd(); i++) {
                pc.krijgSchade(pc.maxVads() * 0.05, null);
            }
            helper.assertTrue(pc.geplofd() && g.klaar(), "Pecorino sits down: the clear");
            helper.assertTrue(Spelers.data(p).extra(Z11Ids.RAID_DATA).getBooleanOr("clear", false) && Spelers.data(p).extra(Z11Ids.RAID_DATA).getIntOr("clears", 0) == 1,
                    "one clear");
            helper.assertTrue(Z11Stand.vlag(p, Z11Ids.VLAG_RAID) && Z11RaidNa.rest(p).size() == 3 && Z11RaidLoot.heeftTitel(p), "flag zone11_raid, the scenes wait, Deurenopener");
            helper.assertTrue(Gaven.aantal(p, Gaven.KOEKJE) == 0, "the gifts went back to Hendel");
            Vec3 uit = Vec3.atBottomCenterOf(Z11RaidPlekken.lokaal(Z11RaidPlekken.UITGANG));
            p.snapTo(uit.x, uit.y, uit.z);
            helper.assertTrue(Z11Raid.bewaak(sl, p) == 3 && p.blockPosition().closerThan(Z11RaidPlekken.buiten(), 2), "the light at the troondeur takes you out");
            pc.discard();
            weg(helper);
            helper.succeed();
        });
    }
}
