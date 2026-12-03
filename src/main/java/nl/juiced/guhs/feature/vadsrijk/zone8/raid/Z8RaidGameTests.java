package nl.juiced.guhs.feature.vadsrijk.zone8.raid;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.indeling.Barrieres;
import nl.juiced.guhs.feature.vadsrijk.indeling.Continent;
import nl.juiced.guhs.feature.vadsrijk.indeling.VadsrijkZones;
import nl.juiced.guhs.feature.vadsrijk.kern.Aanvalstempo;
import nl.juiced.guhs.feature.vadsrijk.kern.Element;
import nl.juiced.guhs.feature.vadsrijk.kern.LevelKloof;
import nl.juiced.guhs.feature.vadsrijk.kern.Levels;
import nl.juiced.guhs.feature.vadsrijk.kern.Schade;
import nl.juiced.guhs.feature.vadsrijk.kern.SpelerData;
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;
import nl.juiced.guhs.feature.vadsrijk.kern.Stat;
import nl.juiced.guhs.feature.vadsrijk.kern.klasse.Klassen;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.BasisTypes;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.LootTabel;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.Rollen;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.Zeldzaamheid;
import nl.juiced.guhs.feature.vadsrijk.npc.QuestMotor;
import nl.juiced.guhs.feature.vadsrijk.npc.Questlog;
import nl.juiced.guhs.feature.vadsrijk.zone7.raid.Keizersringen;
import nl.juiced.guhs.feature.vadsrijk.zone8.Z8Ids;
import nl.juiced.guhs.feature.vadsrijk.zonepoort.ZonePoort;
import nl.juiced.guhs.gametest.GuhMockPlayer;
import nl.juiced.guhs.gametest.GuhTest;

/**
 * Z8-RAID: De Rijdende Burcht's rules. Run: {@code runGameTestServer -Pgt=Z8RaidGameTests,Z8Contract}. Each test its own batch (the raid
 * is one shared place; {@link Z8RaidPlekken#testAnker} moves it next to the test).
 */
public class Z8RaidGameTests {
    private static final String BATCH = "z8raid";

    private static ServerPlayer speler(GameTestHelper helper, Vec3 waar) {
        ServerPlayer p = GuhMockPlayer.of(helper);
        p.setGameMode(GameType.SURVIVAL);
        p.snapTo(waar.x, waar.y, waar.z);
        Spelers.data(p).vads = Spelers.maxVads(p);
        return p;
    }

    private static void laad(ServerLevel sl, BlockPos c, int r) {
        for (int cx = (c.getX() - r) >> 4; cx <= (c.getX() + r) >> 4; cx++) {
            for (int cz = (c.getZ() - r) >> 4; cz <= (c.getZ() + r) >> 4; cz++) {
                sl.setChunkForced(cx, cz, true);
            }
        }
    }

    private static void los(ServerLevel sl, BlockPos c, int r) {
        for (int cx = (c.getX() - r) >> 4; cx <= (c.getX() + r) >> 4; cx++) {
            for (int cz = (c.getZ() - r) >> 4; cz <= (c.getZ() + r) >> 4; cz++) {
                sl.setChunkForced(cx, cz, false);
            }
        }
    }

    private static void vloer(ServerLevel sl, BlockPos c, int r) {
        laad(sl, c, r + 8);
        for (int x = -r; x <= r; x++) {
            for (int z = -r; z <= r; z++) {
                sl.setBlock(c.offset(x, -1, z), Blocks.SMOOTH_STONE.defaultBlockState(), 2);
                for (int y = 0; y < 4; y++) {
                    sl.setBlock(c.offset(x, y, z), Blocks.AIR.defaultBlockState(), 2);
                }
            }
        }
    }

    private static <T extends Z8RaidBaas> T zet(ServerLevel sl, EntityType<T> type, Vec3 c, int n) {
        T b = type.create(sl, EntitySpawnReason.COMMAND);
        b.testN = n;
        b.snapTo(c.x, c.y, c.z, 0, 0);
        b.stelIn(Z8RaidBaas.LEVEL, Element.GEEN, false, Set.of());
        b.zetThuis(c);
        b.schaal(0);
        sl.addFreshEntity(b);
        return b;
    }

    /** The raid's place next to this test, cleaned up with {@link #weg}. */
    private static BlockPos hier(GameTestHelper helper) {
        BlockPos a = helper.absolutePos(new BlockPos(1, 4, 1));
        Z8RaidPlekken.testAnker = a;
        Z8RaidPlekken.testStart = a.offset(70, 0, 0);
        Z8Raid.TEST_STRENG = true;
        Z8Raid.wisAlles();
        laad(helper.getLevel(), a, 96);
        return a;
    }

    private static void weg(GameTestHelper helper) {
        ServerLevel sl = helper.getLevel();
        for (int h = 1; h <= 3; h++) {
            Z8Raid.deel(h).testFilter = null;
            Z8Raid.deel(h).stop(sl);
        }
        Decorbaan.stop(sl);
        Z8Raid.wisAlles();
        Z8Raid.TEST_STRENG = false;
        if (Z8RaidPlekken.testAnker != null) {
            los(sl, Z8RaidPlekken.testAnker, 96);
        }
        Z8RaidPlekken.testAnker = null;
        Z8RaidPlekken.testStart = null;
    }

    private static void tikken(ServerLevel sl, RaidDeel d, int n) {
        for (int i = 0; i < n; i++) {
            d.tick(sl);
        }
    }

    // ---- numbers ---------------------------------------------------------------------------------------------------------------

    @GuhTest(template = "empty", batch = BATCH + "_schaal")
    public static void schaal(GameTestHelper helper) {
        helper.assertTrue(Z8Schaal.factor(1) == 0.8 && Math.abs(Z8Schaal.factor(4) - 2.35) < 1e-9 && Math.abs(Z8Schaal.factor(10) - 5.05) < 1e-9, "HP factor");
        int vorigW = 0, vorigB = 0, vorigK = 0;
        for (int n = 1; n <= 10; n++) {
            int w = Z8Schaal.wielen(n), b = Z8Schaal.banden(n), k = Z8Schaal.kanonnen(n);
            helper.assertTrue(w >= vorigW && w <= Z8RaidPlekken.AANTAL_WIELEN && b >= vorigB && b <= Z8RaidPlekken.BANDEN.length && k >= vorigK
                    && k <= Z8RaidPlekken.KANONNEN.length, "counts grow with the group and exist (" + n + ")");
            helper.assertTrue(Z8Schaal.nep(n) >= 1 && Z8Schaal.nep(n) < Z8Schaal.ridders(n) && Z8Schaal.geel(n) <= w && Z8Schaal.mech(n) + 3 <= Z8RaidPlekken.STEMPELS + 1,
                    "row and plates (" + n + ")");
            vorigW = w;
            vorigB = b;
            vorigK = k;
        }
        helper.assertTrue(Z8Schaal.banden(1) == 2 && Z8Schaal.tijd(1) > Z8Schaal.tijd(2) && Z8Schaal.enrageFactor(1) > 1, "solo: fewer treadmills, a slower castle");
        // the chase is possible at any level: more time, not softer wheels (the wheel's Vads do not look at levels)
        helper.assertTrue(Z8Schaal.tijd(1, List.of(80)) == 330 && Z8Schaal.tijd(1, List.of(77)) == 330 && Z8Schaal.tijd(4, List.of(80, 80, 79, 78)) == 240, "at the raid's level: as it was");
        int vorigT = 0;
        for (int lv = 80; lv >= 60; lv--) {
            int t = Z8Schaal.tijd(1, List.of(lv));
            // a geared lv-80 rider does about 1500 a second to a wheel; four wheels of 44k, plus 60 s of riding round
            double kan = 1500 * LevelKloof.factor(lv, 80) * Math.pow(0.96, Math.max(0, 77 - lv)), nodigS = 4 * 44000 / kan + 60;
            helper.assertTrue(t >= vorigT && t <= Z8Schaal.TIJD_MAX && (t >= nodigS * 1.15 || lv < 64), "lv " + lv + " alone: limit " + t + " s, needs about " + Math.round(nodigS) + " s");
            vorigT = t;
        }
        helper.assertTrue(Z8Schaal.tijd(4, List.of(80, 80, 80, 60)) < Z8Schaal.tijd(4, List.of(70, 70, 70, 70)), "the group's mean counts");
        ServerLevel sl = helper.getLevel();
        BlockPos c = helper.absolutePos(new BlockPos(1, 2, 1));
        vloer(sl, c, 4);
        Stempel een = zet(sl, Z8RaidRegistry.STEMPEL.get(), Vec3.atBottomCenterOf(c), 1), tien = zet(sl, Z8RaidRegistry.STEMPEL.get(), Vec3.atBottomCenterOf(c).add(3, 0, 0), 10);
        helper.assertTrue(Math.abs(tien.maxVads() / een.maxVads() - 5.05 / 0.8) < 0.01, "10 players vs solo");
        helper.assertTrue(een.baasZone() == 8 && een.mobLevel() == 80, "a zone-8 boss at lv 80");
        BurchtKnecht k = BurchtKnecht.zet(sl, Vec3.atBottomCenterOf(c), 4, 1);
        helper.assertTrue(k != null && k.baasZone() == 0 && k.xp() == 0 && k.maxVads() < een.maxVads() / 8, "a knecht is a small helper without xp");
        long stap = Levels.beloningXp(80);
        Brie brie = zet(sl, Z8RaidRegistry.BRIE.get(), Vec3.atBottomCenterOf(c), 1);
        helper.assertTrue(brie.baasXp(true) == Math.round(stap * 0.5) && een.baasXp(true) == Math.round(stap * 0.25) && een.baasXp(false) == Math.round(stap * 0.2),
                "boss xp of 1.11.1: end boss half a level, the others a quarter / a fifth");
        for (var e : List.of(een, tien, k, brie)) {
            e.discard();
        }
        helper.succeed();
    }

    /** No minimum level, an advice only; and LevelKloof holds in the pocket, far off the map (also for what the bosses bring along). */
    @GuhTest(template = "empty", batch = BATCH + "_plek")
    public static void plekEnLevelKloof(GameTestHelper helper) {
        ServerLevel sl = helper.getLevel();
        Z8RaidPlekken.testAnker = null;   // (the real pocket, also after a test that failed halfway)
        List<Vec3> plekken = new ArrayList<>(Z8RaidPlekken.baan());
        for (int h = 1; h <= Z8RaidPlekken.HALTES; h++) {
            plekken.add(Vec3.atBottomCenterOf(Z8RaidPlekken.landing(h)));
            plekken.add(Vec3.atBottomCenterOf(Z8RaidPlekken.midden(h)));
            helper.assertTrue(Z8RaidPlekken.halteOp(Z8RaidPlekken.landing(h).getX() + 0.5, Z8RaidPlekken.landing(h).getY(), Z8RaidPlekken.landing(h).getZ() + 0.5) == h,
                    "landing " + h + " is in its own stop");
            helper.assertTrue(h == 1 || Z8RaidPlekken.inArena(h, Z8RaidPlekken.midden(h).getX() + 0.5, Z8RaidPlekken.midden(h).getY(), Z8RaidPlekken.midden(h).getZ() + 0.5),
                    "the middle of stop " + h + " is in its arena");
            helper.assertTrue(h == 1 || !Z8RaidPlekken.inArena(h, Z8RaidPlekken.landing(h).getX() + 0.5, Z8RaidPlekken.landing(h).getY(), Z8RaidPlekken.landing(h).getZ() + 0.5),
                    "the landing of stop " + h + " is outside its arena");
        }
        for (int i = 0; i < Z8RaidPlekken.AANTAL_WIELEN; i++) {
            plekken.add(Z8RaidPlekken.wiel(i));
        }
        for (Vec3 v : plekken) {
            helper.assertTrue(Z8RaidPlekken.in(v.x, v.y, v.z) && VadsrijkZones.zoneVan(v.x, v.y, v.z) == null && Continent.op(v.x, v.y, v.z)
                    && !Barrieres.inZeegebied(v.x, v.z) && ZonePoort.zoneOp(v.x, v.y, v.z) == 0, "spot " + v + " lies in the raid's pocket, on the continent, in no zone");
        }
        for (EntityType<? extends nl.juiced.guhs.feature.vadsrijk.kern.mob.VadsrijkMob> t : List.of(Z8RaidRegistry.STEMPEL.get(), Z8RaidRegistry.STRENG.get(),
                Z8RaidRegistry.BRIE.get(), Z8RaidRegistry.KNECHT.get(), Z8RaidRegistry.WIEL.get())) {
            var m = t.create(sl, EntitySpawnReason.COMMAND);
            m.stelIn(Z8RaidBaas.LEVEL, Element.GEEN, false, Set.of());
            Vec3 v = Vec3.atBottomCenterOf(Z8RaidPlekken.midden(6));
            m.snapTo(v.x, v.y, v.z, 0, 0);
            helper.assertTrue(LevelKloof.geldt(m), "LevelKloof holds for " + t.toShortString() + " in the pocket");
            m.stelIn(40, Element.GEEN, false, Set.of());   // (not only by its level: by the place)
            helper.assertTrue(LevelKloof.geldt(m), "LevelKloof holds by the place itself for " + t.toShortString());
        }
        helper.assertTrue(LevelKloof.factor(77, 80) == 1 && LevelKloof.factor(70, 80) < 0.5 && LevelKloof.factor(60, 80) > 0, "far below 80 = less damage, never nothing");
        // the damage itself, in the pocket
        ServerPlayer p = speler(helper, Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(1, 2, 1))));
        SpelerData d = Spelers.data(p);
        d.klasse = Klassen.RIDDER;
        var m = Z8RaidRegistry.KNECHT.get().create(sl, EntitySpawnReason.COMMAND);
        double[] n = new double[2];
        for (int i = 0; i < 2; i++) {
            d.generiekXp = Levels.totaalVoorGeneriek(i == 0 ? 80 : 60);
            d.xp.put(Klassen.RIDDER, Levels.totaalVoor(i == 0 ? 80 : 60));
            m.stelIn(80, Element.GEEN, false, Set.of());
            n[i] = Spelers.level(p);
        }
        helper.assertTrue(n[0] == 80 && n[1] == 60 && Math.abs(LevelKloof.factor((int) n[1], 80) - Math.pow(0.9, 17)) < 1e-9, "a lv-60 player: x0.9 per level from 3 below");
        // the raid asks no level: a lv-60 player with the story flag may in
        Z8Raid.TEST_STRENG = true;
        try {
            p.setGameMode(GameType.SURVIVAL);
            helper.assertTrue(!Z8Raid.open(p), "closed without the Round Table");
            Questlog.zetVlag(p, Z8Ids.VLAG_KLAAR, true);
            helper.assertTrue(Z8Raid.open(p), "lv 60 + zone8_klaar = open, no level asked");
        } finally {
            Z8Raid.TEST_STRENG = false;
        }
        helper.succeed();
    }

    /** The horseshoe: closed, three seconds, queue, party, back in, nobody without business stays inside. */
    @GuhTest(template = "empty", batch = BATCH + "_deur", timeoutTicks = 200)
    public static void deur(GameTestHelper helper) {
        ServerLevel sl = helper.getLevel();
        BlockPos a = hier(helper);
        helper.runAfterDelay(30, () -> {
            try {
                Vec3 ho = Vec3.atBottomCenterOf(Z8RaidPlekken.start());
                ServerPlayer p = speler(helper, ho), q = speler(helper, ho);
                long nu = 1000;
                Z8Raid.cirkel(sl, nu);
                Z8Raid.cirkel(sl, nu + 80);
                helper.assertTrue(Z8Raid.groep() == null, "closed: the horseshoe does nothing");
                var actie = QuestMotor.ACTIES.get("z8_raid");
                helper.assertTrue(actie != null, "quest action z8_raid registered");
                actie.accept(p, "open");
                helper.assertTrue(Z8Raid.open(p) && !Z8Raid.open(q), "z8_raid:open opens it for him only");
                Z8Raid.cirkel(sl, nu + 100);
                helper.assertTrue(Z8Raid.groep() == null, "not yet three seconds");
                Z8Raid.cirkel(sl, nu + 170);
                helper.assertTrue(Z8Raid.groep() != null && Z8Raid.inGroep(p) && !Z8Raid.inGroep(q) && Z8Raid.n() == 1, "three seconds: the solo raid starts, the other one stays");
                helper.assertTrue(p.blockPosition().closerThan(Z8RaidPlekken.landing(1), 2), "on the lane");
                // the second one queues
                actie.accept(q, "open");
                Z8Raid.cirkel(sl, nu + 200);
                Z8Raid.cirkel(sl, nu + 270);
                helper.assertTrue(Z8Raid.RIJ.size() == 1 && Z8Raid.RIJ.get(0).contains(q.getUUID()), "busy: in the queue");
                helper.assertTrue("vadsrijk.party.raid.al_in_rij".equals(Z8Raid.partyInRij(List.of(q))) && "vadsrijk.party.raid.al_bezig".equals(Z8Raid.partyInRij(List.of(p))),
                        "party button: already queued / already inside");
                // out with the button, back over the horseshoe
                helper.assertTrue(Z8Raid.verlaat(p) && p.blockPosition().closerThan(Z8RaidPlekken.buiten(), 2) && Z8Raid.inGroep(p), "out, still a member");
                p.snapTo(ho.x, ho.y, ho.z);
                Z8Raid.cirkel(sl, nu + 300);
                Z8Raid.cirkel(sl, nu + 370);
                helper.assertTrue(p.blockPosition().closerThan(Z8RaidPlekken.landing(1), 2), "back in");
                // a stranger inside is put outside
                Vec3 binnen = Vec3.atBottomCenterOf(Z8RaidPlekken.landing(3));
                q.snapTo(binnen.x, binnen.y, binnen.z);
                helper.assertTrue(Z8Raid.bewaak(sl, q) == 1 && q.blockPosition().closerThan(Z8RaidPlekken.buiten(), 2), "no business inside: outside");
                p.snapTo(a.getX(), a.getY() - 26, a.getZ());
                helper.assertTrue(Z8Raid.bewaak(sl, p) == 2 && p.blockPosition().closerThan(Z8RaidPlekken.landing(1), 2), "fell off: back on the checkpoint");
                Z8Raid.groep().halte = 6;
                Vec3 dek = Vec3.atBottomCenterOf(Z8RaidPlekken.midden(6)), gras = Vec3.atBottomCenterOf(Z8RaidPlekken.landing(1));
                p.snapTo(dek.x, dek.y, dek.z);
                helper.assertTrue(Z8Raid.bewaak(sl, p) == 0, "on the top deck: fine");
                p.snapTo(gras.x, gras.y, gras.z);
                helper.assertTrue(Z8Raid.bewaak(sl, p) == 2 && p.blockPosition().closerThan(Z8RaidPlekken.landing(6), 2), "over the parapet: back on the landing of the stop");
                p.snapTo(dek.x - 30, dek.y - 12, dek.z);
                helper.assertTrue(Z8Raid.bewaak(sl, p) == 2, "on a terrace outside: back too");
                Z8Raid.naarHalte(sl, Z8Raid.groep(), 1);
                p.snapTo(gras.x, gras.y, gras.z);
                // logging out and in: still a member, the horse is gone and comes back
                Z8Raid.uit(p);
                helper.assertTrue(RaidRit.paard(p) == null && Z8Raid.inGroep(p), "logged out: no horse left, the place in the group stays");
                Z8Raid.in(p);
                tikken(sl, Z8Raid.ACHTERVOLGING, 20);
                helper.assertTrue(RaidRit.rijdt(p), "logged in again: in the saddle");
                helper.assertTrue(Z8Raid.hud(sl, Z8Raid.groep(), sl.getGameTime()).getIntOr("halte", 0) == 1, "the frames show the stop");
            } finally {
                weg(helper);
            }
            helper.succeed();
        });
    }

    /** The reveal: no row of the Bazen tab, no area name, no closed line that gives the driving castle away before z8_onthuld. */
    @GuhTest(template = "empty", batch = BATCH + "_geheim")
    public static void geenNaamVoorDeOnthulling(GameTestHelper helper) {
        ServerPlayer p = GuhMockPlayer.of(helper);
        Integer oud = nl.juiced.guhs.feature.vadsrijk.zonepoort.ZonePoortConfig.TEST;
        nl.juiced.guhs.feature.vadsrijk.zonepoort.ZonePoortConfig.TEST = 8;
        try {
            var taal = net.minecraft.locale.Language.getInstance();
            String voor = nl.juiced.guhs.feature.vadsrijk.bazenboek.Bazenboek.scherm(p).toString();
            helper.assertTrue(voor.contains("z8kerker_harnas") && !voor.contains("z8raid") && !voor.contains("z8_rijdende_burcht"), "before: zone 8's other bosses, none of the raid");
            helper.assertTrue(Z8Raid.dichtTekst(p).equals("vadsrijk.z8raid.toegang.nog"), "a neutral closed line");
            // whatever a player can see before the reveal names nobody
            for (String k : List.of("vadsrijk.z8raid.toegang.nog", "vadsrijk.z8raid.party.niet_open", "vadsrijk.z8raid.hud.voorbeeld", "vadsrijk.uhud.deel.z8raid", "vadsrijk.z8raid.bord.titel",
                    "vadsrijk.z8raid.bord.1", "gui.guhs.titels.hint.z8raid_blufdoorziener", "gui.guhs.titels.hint.z8raid_ongedeukt", "vadsrijk.npc.naam.z8raid_toeter",
                    "vadsrijk.npc.praat.z8raid_toeter.1", "vadsrijk.npc.praat.z8raid_toeter.2", "vadsrijk.npc.praat.z8raid_toeter.3", "vadsrijk.npc.naam.z8raid_stijgbeugel",
                    "vadsrijk.npc.praat.z8raid_stijgbeugel.1", "vadsrijk.npc.praat.z8raid_stijgbeugel.2", "vadsrijk.npc.praat.z8raid_stijgbeugel.3", "vadsrijk.npc.optie.rol.z8raid_heraut",
                    "vadsrijk.npc.plek.npc.z8raid_toeter", "vadsrijk.npc.plek.npc.z8raid_stijgbeugel")) {
                String t = taal.getOrDefault(k);
                helper.assertTrue(!t.equals(k) && !t.matches("(?is).*(brie|bluf|vinger|generaal|rijdende|handrem|wielen).*"), k + " = " + t);
            }
            helper.assertTrue(Z8RaidHeraut.ROL != null && !Z8Raid.TEST_STRENG, "set up");
            Questlog.zetVlag(p, Z8Ids.VLAG_ONTHULD, true);
            String na = nl.juiced.guhs.feature.vadsrijk.bazenboek.Bazenboek.scherm(p).toString();
            helper.assertTrue(na.contains("z8raid_stempel") && na.contains("z8raid_streng") && na.contains("z8raid_brie") && na.contains("z8_rijdende_burcht"), "after the reveal: all three rows");
            helper.assertTrue(Z8Raid.dichtTekst(p).equals("vadsrijk.z8raid.toegang.dicht"), "and the handbrake");
        } finally {
            nl.juiced.guhs.feature.vadsrijk.zonepoort.ZonePoortConfig.TEST = oud;
        }
        helper.succeed();
    }

    /** The castle's pieces are in the jar, and the spots the code counts on are really there (portcullises, cardboard, floors). */
    @GuhTest(template = "empty", batch = BATCH + "_bouw")
    public static void burchtSjablonen(GameTestHelper helper) {
        ServerLevel sl = helper.getLevel();
        Z8RaidPlekken.testAnker = null;
        Set<BlockPos> tralies = new java.util.HashSet<>(), karton = new java.util.HashSet<>(), vloer = new java.util.HashSet<>();
        var s = new net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings();
        int n = 0;
        for (int i = 0; i < Z8RaidBouw.NX * Z8RaidBouw.NZ; i++) {
            var id = nl.juiced.guhs.Guhs.id("vadsrijk/zone8/raid/burcht_" + i / Z8RaidBouw.NZ + "_" + i % Z8RaidBouw.NZ);
            var t = sl.getStructureManager().get(id);
            if (t.isEmpty()) {
                continue;
            }
            n++;
            BlockPos hoek = Z8RaidPlekken.anker().offset(Z8RaidBouw.MIN).offset(i / Z8RaidBouw.NZ * Z8RaidBouw.STUK, 0, i % Z8RaidBouw.NZ * Z8RaidBouw.STUK);
            t.get().filterBlocks(hoek, s, Blocks.IRON_BARS).forEach(b -> tralies.add(b.pos()));
            t.get().filterBlocks(hoek, s, Blocks.WHITE_TERRACOTTA).forEach(b -> karton.add(b.pos()));
            for (var blok : List.of(Blocks.SMOOTH_QUARTZ, Blocks.POLISHED_BLACKSTONE, Blocks.DARK_OAK_PLANKS, Blocks.SPRUCE_PLANKS, Blocks.POLISHED_ANDESITE, Blocks.ANDESITE,
                    Blocks.SMOOTH_STONE, Blocks.GRASS_BLOCK, Blocks.COARSE_DIRT, Blocks.ROOTED_DIRT)) {
                t.get().filterBlocks(hoek, s, blok).forEach(b -> vloer.add(b.pos()));
            }
            sl.getStructureManager().remove(id);
        }
        helper.assertTrue(n >= 20, "the pieces are in the jar: " + n);
        for (int h = 2; h <= 5; h++) {
            for (BlockPos b : Z8RaidPlekken.poort(h)) {
                helper.assertTrue(tralies.contains(b), "portcullis " + h + " at " + b);
            }
        }
        BlockPos a = Z8RaidPlekken.anker();
        for (int y = Z8RaidPlekken.KARTON_Y0; y <= Z8RaidPlekken.KARTON_Y1; y++) {
            for (int z = -Z8RaidPlekken.KARTON_Z; z <= Z8RaidPlekken.KARTON_Z; z++) {
                helper.assertTrue(karton.contains(a.offset(Z8RaidPlekken.KARTON_X, y, z)), "cardboard at y " + y + " z " + z);
            }
        }
        for (int h = 1; h <= Z8RaidPlekken.HALTES; h++) {
            helper.assertTrue(vloer.contains(Z8RaidPlekken.landing(h).below()) && (h == 1 || vloer.contains(Z8RaidPlekken.midden(h).below())), "a floor under the landing and the middle of stop " + h);
        }
        for (int i = 0; i < 3; i++) {
            helper.assertTrue(vloer.contains(BlockPos.containing(Z8RaidPlekken.sprong(i)).below()), "grass under bridge " + i);
        }
        helper.succeed();
    }

    // ---- stop 1 -----------------------------------------------------------------------------------------------------------------

    @GuhTest(template = "empty", batch = BATCH + "_jacht", timeoutTicks = 300)
    public static void achtervolging(GameTestHelper helper) {
        ServerLevel sl = helper.getLevel();
        hier(helper);
        helper.runAfterDelay(40, () -> {
            ServerPlayer p = speler(helper, Vec3.atBottomCenterOf(Z8RaidPlekken.landing(1)));
            Z8Raid.Groep g = Z8Raid.start(sl, List.of(p.getUUID()));
            Achtervolging j = Z8Raid.ACHTERVOLGING;
            helper.assertTrue(g.halte == 1 && j.nodig() == 4 && j.geel().size() == 1 && Decorbaan.aantal() > 40, "solo: 4 wheels, one yellow, the scenery runs (" + Decorbaan.aantal() + ")");
            helper.runAfterDelay(10, () -> {
                tikken(sl, j, 20);
                helper.assertTrue(j.begonnen() && RaidRit.rijdt(p) && p.getVehicle() instanceof Raidpaard, "on the borrowed horse");
                Raidpaard e = RaidRit.paard(p);
                helper.assertTrue(e.uiterlijk().equals(nl.juiced.guhs.feature.vadsrijk.zone8.rijdieren.Z8Rijdieren.paardLook(p)) && e.eigenaar() == null && !e.magAf(),
                        "his own Ridderpaard's look (none: the stable's pony), no owner, no sneaking off");
                // a ride: west, towards the castle: never off the lane
                e.testToetsen = new float[] {1, 0, 0};
                p.setYRot(90);
                double x0 = e.getX(), s0 = RaidRit.plek(p);
                for (int i = 0; i < 60; i++) {
                    e.tick();
                }
                helper.assertTrue(e.getX() < x0 - 12 && RaidRit.plek(p) > s0 + 10, "forward = along the lane (" + x0 + " -> " + e.getX() + ")");
                p.setYRot(180);   // north: into the castle
                for (int i = 0; i < 60; i++) {
                    e.tick();
                }
                double dz = e.getZ() - Z8RaidPlekken.anker().getZ() - 0.5;
                helper.assertTrue(Math.abs(dz - (Z8RaidPlekken.BAAN_Z - Z8RaidPlekken.BAAN_BREED)) < 0.6, "never through the castle: stays " + dz + " off the middle");
                helper.assertTrue(Math.abs(Z8RaidPlekken.wiel(6).z - e.getZ()) < 4.5, "and close enough to hit a wheel: " + (Z8RaidPlekken.wiel(6).z - e.getZ()));
                e.testToetsen = new float[] {0, 0, 1};
                e.tick();
                e.tick();
                helper.assertTrue(e.getY() > Z8RaidPlekken.anker().getY() + 0.3, "space = jump");
                e.testToetsen = new float[] {0, 0, 0};
                for (int i = 0; i < 40; i++) {
                    e.tick();
                }
                helper.assertTrue(Math.abs(e.getY() - Z8RaidPlekken.anker().getY()) < 1e-6, "and down again");
                // a tight wheel does nothing, the yellow one comes off
                int geel = j.geel().iterator().next();
                RaidDoel vast = j.wiel(sl, geel == 0 ? 1 : 0), los = j.wiel(sl, geel);
                double v0 = vast.vads();
                vast.krijgSchade(1e9, p);
                helper.assertTrue(vast.vads() == v0 && los.stand() == 1 && los.raakbaar() && j.af() == 0, "only the yellow wheel can be hit");
                // 1.12.4 (Luc): set up while its chunk was not loaded = never marked yellow; the chase marks it within a second
                los.zetRaakbaar(false);
                los.zetStand(0);
                tikken(sl, j, 21);
                helper.assertTrue(los.raakbaar() && los.stand() == 1 && j.geel().contains(geel), "the yellow wheel is loose again after a second");
                for (int k = 0; k < 4; k++) {
                    int w = j.geel().iterator().next();
                    j.wiel(sl, w).krijgSchade(1e9, p);
                    helper.assertTrue(j.af() == k + 1, "wheel " + (k + 1) + " off");
                }
                helper.assertTrue(j.springen() && j.geel().isEmpty(), "four wheels: three little bridges");
                tikken(sl, j, 5);
                helper.assertTrue(g.halte == 1, "nobody jumped yet");
                Vec3 s = Z8RaidPlekken.sprong(0);
                e.setPos(s.x, s.y, s.z);
                p.snapTo(s.x, s.y, s.z);
                tikken(sl, j, 40);
                helper.assertTrue(g.halte == 2 && p.blockPosition().closerThan(Z8RaidPlekken.landing(2), 2), "on board: stop 2, on its landing (halte " + g.halte + ")");
                helper.assertTrue(RaidRit.paard(p) == null && Spelers.data(p).extra("z8raid").getIntOr("fase", 0) == 2, "off the horse; part 2 remembered");
                // too slow = wipe, the stop starts again
                Z8Raid.naarHalte(sl, g, 1);
                p.snapTo(Z8RaidPlekken.landing(1).getX() + 0.5, Z8RaidPlekken.landing(1).getY(), Z8RaidPlekken.landing(1).getZ() + 0.5);
                tikken(sl, j, 3);
                j.afstand = 0.9999;
                tikken(sl, j, 6);
                helper.assertTrue(g.wipes == 1 && g.halte == 1 && j.afstand < 0.1 && j.af() == 0 && j.geel().size() == 1, "too slow: wipe, all wheels back");
                weg(helper);
                helper.succeed();
            });
        });
    }

    // ---- stops 2 and 3 ------------------------------------------------------------------------------------------------------------

    @GuhTest(template = "empty", batch = BATCH + "_dekken", timeoutTicks = 300)
    public static void machinekamerEnKanonnen(GameTestHelper helper) {
        ServerLevel sl = helper.getLevel();
        hier(helper);
        helper.runAfterDelay(40, () -> {
            Vec3 m2 = Vec3.atBottomCenterOf(Z8RaidPlekken.midden(2));
            ServerPlayer p = speler(helper, m2);
            Z8Raid.Groep g = Z8Raid.start(sl, List.of(p.getUUID()));
            Z8Raid.naarHalte(sl, g, 2);
            p.snapTo(m2.x, m2.y, m2.z);
            helper.runAfterDelay(5, () -> {
                Machinekamer m = Z8Raid.MACHINEKAMER;
                tikken(sl, m, 2);
                helper.assertTrue(m.begonnen() && m.banden().size() == 2, "solo: two treadmills");
                List<Integer> eerste = List.copyOf(m.banden());
                m.klik(sl, eerste.get(0), p);
                tikken(sl, m, Machinekamer.WINDOW + 2);
                helper.assertTrue(m.wandelen() == 0 && m.ronde() == 0, "8 seconds over: it runs again");
                for (int r = 1; r <= 3; r++) {
                    for (int i : List.copyOf(m.banden())) {
                        m.klik(sl, i, p);
                    }
                    helper.assertTrue(m.ronde() == r, "round " + r);
                    if (r == 1) {
                        tikken(sl, m, 45);
                        helper.assertTrue(!m.banden().equals(eerste), "other treadmills in round 2");
                    } else if (r == 2) {
                        tikken(sl, m, 45);
                    }
                }
                helper.assertTrue(g.halte == 3, "three rounds: stop 3");
                // Nummer Elf
                Questlog.zetVlag(p, Z8Ids.VLAG_ELF, true);
                Z8Raid.naarHalte(sl, g, 2);
                p.snapTo(m2.x, m2.y, m2.z);
                tikken(sl, m, 90);
                helper.assertTrue(m.elf && m.wandelen() == 1, "he gave him soup: Nummer Elf sets the first one, and it stays");
                tikken(sl, m, Machinekamer.WINDOW + 20);
                helper.assertTrue(m.wandelen() == 1, "his treadmill does not jump back");
                // the guns
                Z8Raid.naarHalte(sl, g, 3);
                Kanonnenzaal k = Z8Raid.KANONNENZAAL;
                Vec3 k0 = Z8RaidPlekken.kanon(0);
                p.snapTo(k0.x + 1.5, k0.y, k0.z);
                helper.assertTrue(Z8RaidPlekken.inArena(3, p.getX(), p.getY(), p.getZ()), "next to gun 0 = in the hall");
                tikken(sl, k, 20);
                p.snapTo(m2.x, Z8RaidPlekken.voet(3), m2.z);
                helper.assertTrue(!k.om(0), "half a push is not enough");
                tikken(sl, k, 60);
                for (int i = 0; i < k.nodig(); i++) {
                    Vec3 v = Z8RaidPlekken.kanon(i);
                    p.snapTo(v.x + 1.5, v.y, v.z);
                    tikken(sl, k, Z8Schaal.draaiTicks(1) + 2);
                    Spelers.data(p).vads = Spelers.maxVads(p);
                    helper.assertTrue(k.om(i), "gun " + i + " turned");
                }
                tikken(sl, k, 95);
                helper.assertTrue(g.halte == 4, "all guns turned and fired: stop 4 (halte " + g.halte + ")");
                weg(helper);
                helper.succeed();
            });
        });
    }

    // ---- wipe, checkpoint, gates ------------------------------------------------------------------------------------------------------

    @GuhTest(template = "empty", batch = BATCH + "_wipe", timeoutTicks = 200)
    public static void wipeEnCheckpoint(GameTestHelper helper) {
        ServerLevel sl = helper.getLevel();
        hier(helper);
        helper.runAfterDelay(30, () -> {
            for (int h = 2; h <= 5; h++) {
                for (BlockPos b : Z8RaidPlekken.poort(h)) {
                    sl.setBlock(b, Blocks.AIR.defaultBlockState(), 2);
                }
            }
            Vec3 m2 = Vec3.atBottomCenterOf(Z8RaidPlekken.midden(2));
            ServerPlayer p = speler(helper, m2);
            Z8Raid.Groep g = Z8Raid.start(sl, List.of(p.getUUID()));
            for (int h = 2; h <= 5; h++) {
                helper.assertTrue(!Z8RaidBouw.poortOpen(sl, h), "a start closes portcullis " + h);
            }
            Z8Raid.naarHalte(sl, g, 2);
            p.snapTo(m2.x, m2.y, m2.z);
            Z8Raid.MACHINEKAMER.tick(sl);
            long nu = sl.getGameTime();
            Z8Raid.wipeTick(sl, g, List.of(p), nu);
            helper.assertTrue(g.gevechtStart >= 0 && g.leegInArena == 0, "the fight runs, somebody stands");
            helper.assertTrue(Z8RaidPlekken.landing(2).equals(Z8Raid.checkpoint(p)), "fainting wakes you on the landing of this stop");
            p.snapTo(Z8RaidPlekken.landing(2).getX() + 0.5, Z8RaidPlekken.landing(2).getY(), Z8RaidPlekken.landing(2).getZ() + 0.5);
            for (int i = 0; i < 5; i++) {
                Z8Raid.wipeTick(sl, g, List.of(p), nu);
            }
            helper.assertTrue(g.wipes == 0, "two and a half seconds: not yet");
            Z8Raid.wipeTick(sl, g, List.of(p), nu);
            helper.assertTrue(g.wipes == 1 && g.halte == 2 && g.gevechtStart == -1 && !Z8Raid.MACHINEKAMER.begonnen(), "three seconds nobody: wipe, same stop from the start");
            Z8Raid.halteKlaar(sl, 2);
            helper.assertTrue(g.halte == 3 && Z8RaidBouw.poortOpen(sl, 2) && !Z8RaidBouw.poortOpen(sl, 3), "a stop done: its portcullis opens, the next one stays down");
            Z8Raid.halteKlaar(sl, 5);
            helper.assertTrue(g.halte == 3, "only the group's own stop counts");
            Z8Raid.flauw(p);
            helper.assertTrue(g.flauw.contains(p.getUUID()), "fainting counts against Ongedeukt");
            helper.assertTrue(nl.juiced.guhs.feature.vadsrijk.zone8.Z8Deuren.ALLE.stream().filter(d -> d.id().startsWith("z8raid_")).count() == 5,
                    "every portcullis and the cardboard wall stand in the door register");
            weg(helper);
            helper.succeed();
        });
    }

    // ---- the bosses ---------------------------------------------------------------------------------------------------------------------

    @GuhTest(template = "empty", batch = BATCH + "_stempel", timeoutTicks = 300)
    public static void stempel(GameTestHelper helper) {
        ServerLevel sl = helper.getLevel();
        BlockPos c = helper.absolutePos(new BlockPos(1, 2, 1));
        vloer(sl, c, 18);
        Stempel s = zet(sl, Z8RaidRegistry.STEMPEL.get(), Vec3.atBottomCenterOf(c), 2);
        ServerPlayer a = speler(helper, s.plaat(0)), b = speler(helper, s.plaat(4));
        s.testFilter = q -> q == a || q == b;
        double v0 = Spelers.data(a).vads;
        s.stamp(sl, 0);
        helper.assertTrue(s.heeftMedaille(a) && !s.heeftMedaille(b) && Spelers.data(a).vads < v0, "on the plate: hit, and a medal (Nog Eentje)");
        helper.assertTrue(s.klangen == 0 && s.gegeven == 1, "one medal");
        b.snapTo(a.getX() + 1, a.getY(), a.getZ());
        helper.onEachTick(() -> {
            if (s.heeftMedaille(a) && s.afgetrokken == 0) {
                b.snapTo(a.getX() + 1, a.getY(), a.getZ());
            }
            Spelers.data(a).vads = Spelers.maxVads(a);
            Spelers.data(b).vads = Spelers.maxVads(b);
        });
        helper.runAfterDelay(40, () -> {
            helper.assertTrue(s.afgetrokken >= 1 && !s.heeftMedaille(a), "a friend next to you for a second: a cuddle, the medal is off");
            // alone: ducking
            s.testFilter = q -> q == a;
            b.snapTo(a.getX() + 40, a.getY(), a.getZ());
            s.geefMedaille(sl, a);
            a.setShiftKeyDown(true);
            int voor = s.afgetrokken;
            helper.runAfterDelay(60, () -> {
                helper.assertTrue(s.afgetrokken > voor, "alone: two seconds ducked, it slides off");
                s.discard();
                helper.succeed();
            });
        });
    }

    @GuhTest(template = "empty", batch = BATCH + "_streng", timeoutTicks = 300)
    public static void streng(GameTestHelper helper) {
        ServerLevel sl = helper.getLevel();
        BlockPos c = helper.absolutePos(new BlockPos(1, 2, 1));
        vloer(sl, c, 20);
        Streng s = zet(sl, Z8RaidRegistry.STRENG.get(), Vec3.atBottomCenterOf(c), 1);
        ServerPlayer a = speler(helper, Vec3.atBottomCenterOf(c).add(7, 0, 0)), b = speler(helper, Vec3.atBottomCenterOf(c).add(7, 1.2, 3));
        s.testFilter = q -> q == a || q == b;
        s.brul(sl, 1);
        helper.onEachTick(() -> {
            if (!s.isRemoved()) {
                a.snapTo(c.getX() + 7.5, c.getY(), c.getZ() + 0.5);
                b.snapTo(c.getX() + 7.5, c.getY() + 1.2, c.getZ() + 3.5);   // (in the air)
                b.setDeltaMovement(Vec3.ZERO);
                Spelers.data(a).vads = Spelers.maxVads(a);
                Spelers.data(b).vads = Spelers.maxVads(b);
            }
        });
        helper.runAfterDelay(85, () -> {
            helper.assertTrue(s.brullen >= 1 && s.golfGeraakt >= 1, "the ring hits who stands");
            int alleenA = s.golfGeraakt;
            helper.assertTrue(alleenA <= s.brullen * 2, "and misses who is in the air (" + alleenA + " hits, " + s.brullen + " roars)");
            // the row
            s.rij(sl);
            List<RaidDoel> l = s.ridders();
            helper.assertTrue(l.size() == Z8Schaal.ridders(1) && l.stream().filter(s::nep).count() == 1 && s.rijBezig(), "a row of 4, one Mika");
            RaidDoel nep = l.stream().filter(s::nep).findFirst().orElseThrow(), echt = l.stream().filter(d -> !s.nep(d)).findFirst().orElseThrow(),
                    tweede = l.stream().filter(d -> !s.nep(d) && d != echt).findFirst().orElseThrow();
            helper.assertTrue(nep.mobLevel() == 80, "the knights have the raid's level (LevelKloof): " + nep.mobLevel());
            s.doelGebruikt(echt, a);
            helper.assertTrue(s.gehapt == 1 && echt.stand() >= 4 && !echt.raakbaar(), "a real one eats");
            s.doelGebruikt(nep, a);
            helper.assertTrue(s.ontmaskerd == 1 && nep.stand() == 3, "a Mika refuses and is unmasked");
            tweede.krijgSchade(10, a);
            helper.assertTrue(s.verkeerd == 1 && !tweede.raakbaar(), "hitting a real one: AU");
            nep.krijgSchade(1e9, a);
            helper.assertTrue(s.rijenGehaald == 1 && s.duizelig() && !s.rijBezig() && s.ridders().isEmpty(), "all Mika's out: Streng is dizzy, the row goes home");
            s.discard();
            helper.succeed();
        });
    }

    @GuhTest(template = "empty", batch = BATCH + "_brie", timeoutTicks = 400)
    public static void brie(GameTestHelper helper) {
        ServerLevel sl = helper.getLevel();
        BlockPos c = helper.absolutePos(new BlockPos(1, 2, 1));
        vloer(sl, c, 20);
        Vec3 m = Vec3.atBottomCenterOf(c);
        Brie b = zet(sl, Z8RaidRegistry.BRIE.get(), m, 1);
        ServerPlayer a = speler(helper, m.add(6, 0, 0));
        b.testFilter = q -> q == a;
        int max = b.maxMedailles();
        helper.assertTrue(max == 4 && b.medailles() == max && b.masker(), "solo: 4 medals, the helmet on");
        // his chest: the phase waits for half the medals
        b.krijgSchade(b.maxVads(), a);
        helper.assertTrue(b.fase() == 1 && b.vads() > b.maxVads() * 0.66, "damage alone does not start phase 2");
        // a bluf believed: one more (never above the start), a bluf seen through: one less
        b.kondigAan(sl, Brie.Zet.KANONNEN, true);
        helper.assertTrue(b.bluft() && b.zet() == Brie.Zet.KANONNEN, "announced");
        b.blufAf(sl, Brie.Zet.KANONNEN);
        helper.assertTrue(b.doorzien == 1 && b.medailles() == max - 1, "stood still: seen through, a medal less");
        b.kondigAan(sl, Brie.Zet.WAPEN, true);
        a.snapTo(m.x - 6, m.y, m.z);
        b.blufAf(sl, Brie.Zet.WAPEN);
        helper.assertTrue(b.geloofd == 1 && b.medailles() == max, "ran away: believed, a medal more");
        // nobody gets stuck: the third believed bluf in a row makes one pop
        for (int i = 0; i < 2; i++) {
            b.kondigAan(sl, Brie.Zet.WAPEN, true);
            a.snapTo(m.x + (i == 0 ? 6 : -6), m.y, m.z);
            b.blufAf(sl, Brie.Zet.WAPEN);
        }
        helper.assertTrue(b.geloofd == 3 && b.medailles() == max - 1, "three believed in a row: one pops off (" + b.medailles() + ")");
        // the dragon is never real
        b.kondigAan(sl, Brie.Zet.DRAAK, false);
        helper.assertTrue(b.bluft(), "the dragon is always a bluf");
        b.blufAf(sl, Brie.Zet.DRAAK);
        helper.assertTrue(b.medailles() == max - 2, "half the medals gone");
        b.krijgSchade(b.maxVads(), a);
        b.krijgSchade(b.maxVads(), a);
        helper.assertTrue(b.fase() == 2 && b.vads() > b.maxVads() * 0.33, "phase 2 starts, and waits for the last medals (fase " + b.fase() + ")");
        helper.assertTrue(!b.masker(), "POP: the helmet is off");
        // a real one hurts
        b.zetMedailles(0);
        double v0 = Spelers.data(a).vads;
        b.eerlijk(sl, 3);
        a.snapTo(m.x + 4, m.y, m.z);
        helper.onEachTick(() -> a.snapTo(m.x + 4, m.y, m.z));
        helper.runAfterDelay(60, () -> {
            helper.assertTrue(Spelers.data(a).vads < v0, "he said from the back, and he came from the back");
            b.krijgSchade(b.maxVads(), a);
            helper.assertTrue(b.fase() == 3 || b.geplofd(), "no medals: phase 3 (fase " + b.fase() + ")");
            b.discard();
            helper.succeed();
        });
    }

    // ---- clear ---------------------------------------------------------------------------------------------------------------------------

    @GuhTest(template = "empty", batch = BATCH + "_clear")
    public static void beloningEenKeer(GameTestHelper helper) {
        ServerPlayer p = GuhMockPlayer.of(helper);
        Z8Raid.Groep g = Z8Raid.testGroep(1);
        var oud = QuestMotor.ACTIES.get(Z8Ids.ACTIE_SCENE);
        List<String> scenes = new ArrayList<>();
        try {
            LootTabel.Resultaat eerste = Z8RaidLoot.clearKist(p, g, p.getRandom());
            helper.assertTrue(eerste.munten() >= 3400 && eerste.items().stream().anyMatch(s -> s.is(Z8RaidLoot.KEIZERSRING.get()))
                    && eerste.items().stream().anyMatch(s -> s.is(Z8RaidLoot.REPLICA.get())), "first clear: coins, the Keizersring, the replica");
            helper.assertTrue(Keizersringen.heeft(p, "langevinger"), "the ring flag langevinger");
            Z8RaidLoot.clearKist(p, g, p.getRandom());
            helper.assertTrue(Spelers.data(p).extra("z8raid").getIntOr("clears", 0) == 2 && Spelers.data(p).extra("z8raid").getBooleanOr("clear", false), "2 clears, the flag");
            Z8RaidLoot.titels(p, g);
            helper.assertTrue(Z8RaidLoot.heeftTitel(p, "blufdoorziener") && Z8RaidLoot.heeftTitel(p, "ongedeukt"), "titles");
            int voor = Z8RaidHaken.geroepen;
            Z8RaidHaken.klaar(p);
            helper.assertTrue(Z8RaidHaken.geroepen == voor + 1 && Questlog.vlag(p, Z8Ids.VLAG_BRIE_OM), "hook + flag z8_brie_om");
            // four scenes in a row, also after logging out before they start
            QuestMotor.ACTIES.put(Z8Ids.ACTIE_SCENE, (q, arg) -> scenes.add(arg));
            Z8RaidNa.begin(p);
            helper.assertTrue(scenes.isEmpty() && Z8RaidNa.wacht(p), "a few seconds later");
            Z8RaidNa.vergeet();   // (logged out before they started)
            Z8Raid.in(p);
            helper.assertTrue(Z8RaidNa.speel(p) && !Z8RaidNa.speel(p), "played once");
            Z8Raid.in(p);
            helper.assertTrue(!Z8RaidNa.wacht(p) && scenes.equals(List.of("medaille+brief+knabbel+troonzaal8")), "the four scenes in a row, exactly once: " + scenes);
            helper.assertTrue(Z8Ids.SCENES.containsAll(Z8RaidNa.SCENES), "the scenes of the contract");
            helper.assertTrue(Z8RaidLoot.baasKist("stempel", p, p.getRandom()).munten() >= 950, "Stempel and Streng give a small chest");
        } finally {
            if (oud != null) {
                QuestMotor.ACTIES.put(Z8Ids.ACTIE_SCENE, oud);
            } else {
                QuestMotor.ACTIES.remove(Z8Ids.ACTIE_SCENE);
            }
            Z8Raid.wisAlles();
        }
        helper.succeed();
    }

    /** The robot: one player from the horseshoe to the clear, through every stop, with the real triggers. */
    @GuhTest(template = "empty", batch = BATCH + "_robot", timeoutTicks = 400)
    public static void robotClear(GameTestHelper helper) {
        ServerLevel sl = helper.getLevel();
        hier(helper);
        int vloerR = 20;
        helper.runAfterDelay(40, () -> {
            Vec3 ho = Vec3.atBottomCenterOf(Z8RaidPlekken.start());
            ServerPlayer p = speler(helper, ho);
            Questlog.zetVlag(p, Z8Ids.VLAG_KLAAR, true);
            Z8Raid.cirkel(sl, 2000);
            Z8Raid.cirkel(sl, 2070);
            Z8Raid.Groep g = Z8Raid.groep();
            helper.assertTrue(g != null && g.halte == 1, "started");
            helper.runAfterDelay(8, () -> {
                // part 1
                Achtervolging j = Z8Raid.ACHTERVOLGING;
                tikken(sl, j, 16);
                for (int i = 0; i < j.nodig(); i++) {
                    RaidDoel w = j.wiel(sl, j.geel().iterator().next());
                    while (!w.isRemoved() && w.vads() > 0.01) {
                        w.krijgSchade(w.maxVads() * 0.3, p);
                    }
                }
                Vec3 s = Z8RaidPlekken.sprong(2);
                p.stopRiding();
                p.snapTo(s.x, s.y, s.z);
                tikken(sl, j, 40);
                helper.assertTrue(g.halte == 2, "aboard (" + g.halte + ")");
                // part 2
                Machinekamer m = Z8Raid.MACHINEKAMER;
                p.snapTo(Z8RaidPlekken.midden(2).getX() + 0.5, Z8RaidPlekken.midden(2).getY(), Z8RaidPlekken.midden(2).getZ() + 0.5);
                tikken(sl, m, 2);
                for (int r = 0; r < 3; r++) {
                    for (int i : List.copyOf(m.banden())) {
                        m.klik(sl, i, p);
                    }
                    tikken(sl, m, 45);
                }
                helper.assertTrue(g.halte == 3, "machine room (" + g.halte + ")");
                Kanonnenzaal k = Z8Raid.KANONNENZAAL;
                for (int i = 0; i < k.nodig(); i++) {
                    Vec3 v = Z8RaidPlekken.kanon(i);
                    p.snapTo(v.x + 1.5, v.y, v.z);
                    tikken(sl, k, Z8Schaal.draaiTicks(1) + 2);
                    Spelers.data(p).vads = Spelers.maxVads(p);
                }
                tikken(sl, k, 95);
                helper.assertTrue(g.halte == 4, "gun room (" + g.halte + ")");
                // the three bosses
                for (int h = 4; h <= 6; h++) {
                    Vec3 mid = Vec3.atBottomCenterOf(Z8RaidPlekken.midden(h));
                    for (int x = -vloerR; x <= vloerR; x += 1) {
                        for (int z = -4; z <= 4; z++) {
                            sl.setBlock(Z8RaidPlekken.midden(h).offset(x, -1, z), Blocks.SMOOTH_STONE.defaultBlockState(), 2);
                        }
                    }
                    Z8RaidBaas b = (Z8RaidBaas) Z8RaidRegistry.maak(sl, h);
                    b.snapTo(mid.x, mid.y, mid.z, 0, 0);
                    b.zetThuis(mid);
                    sl.addFreshEntity(b);
                    p.snapTo(mid.x + 3, mid.y, mid.z);
                    helper.assertTrue(b.zDoetMee(p), "boss " + b.baasId() + " fights the member");
                    int slagen = 0;
                    while (!b.geplofd() && slagen++ < 400) {
                        if (b instanceof Brie br && br.medailles() > 0) {
                            br.kondigAan(sl, Brie.Zet.KANONNEN, true);
                            br.blufAf(sl, Brie.Zet.KANONNEN);
                        }
                        b.krijgSchade(b.maxVads() * 0.04, p);
                    }
                    helper.assertTrue(b.geplofd() && g.halte == h + 1, "boss " + b.baasId() + " cheered up in " + slagen + " hits: stop " + g.halte);
                    b.discard();
                }
                helper.assertTrue(g.klaar() && Spelers.data(p).extra("z8raid").getBooleanOr("clear", false) && Spelers.data(p).extra("z8raid").getIntOr("clears", 0) == 1,
                        "one clear");
                helper.assertTrue(Keizersringen.heeft(p, "langevinger") && Questlog.vlag(p, Z8Ids.VLAG_BRIE_OM) && Z8RaidNa.wacht(p), "ring, flag, the scenes wait");
                p.snapTo(Z8RaidPlekken.midden(6).getX() + 0.5, Z8RaidPlekken.midden(6).getY(), Z8RaidPlekken.midden(6).getZ() + 0.5);
                helper.assertTrue(Z8Raid.bewaak(sl, p) == 3 && p.blockPosition().closerThan(Z8RaidPlekken.buiten(), 2), "the light column takes you out");
                weg(helper);
                helper.succeed();
            });
        });
    }

    // ---- how long does it take ---------------------------------------------------------------------------------------------------------

    private static void kit(ServerPlayer p, String klasse, String wapen) {
        SpelerData d = Spelers.data(p);
        d.klasse = klasse;
        d.generiekXp = Levels.totaalVoorGeneriek(80);
        d.xp.put(klasse, Levels.totaalVoor(80));
        EquipmentSlot[] es = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
        for (int i = 0; i < 4; i++) {
            p.setItemSlot(es[i], Rollen.stack(Rollen.rol(BasisTypes.van("z7raid_" + nl.juiced.guhs.feature.vadsrijk.zone7.raid.Z7RaidLoot.STUKKEN.get(i)), 76,
                    Zeldzaamheid.LEGENDARISCH, p.getRandom())));
        }
        p.setItemSlot(EquipmentSlot.MAINHAND, Rollen.stack(Rollen.rol(BasisTypes.van(wapen), 76, Zeldzaamheid.LEGENDARISCH, p.getRandom())));
    }

    /** Measures (log "Z8RAID"): basic-attack damage per second of three lv-80 kits on the bosses, and the Vads of everything. */
    @GuhTest(template = "empty", batch = BATCH + "_schade")
    public static void schade(GameTestHelper helper) {
        ServerLevel sl = helper.getLevel();
        var log = com.mojang.logging.LogUtils.getLogger();
        BlockPos c = helper.absolutePos(new BlockPos(1, 2, 1));
        vloer(sl, c, 4);
        Vec3 v = Vec3.atBottomCenterOf(c);
        ServerPlayer p = speler(helper, v.add(2, 0, 0));
        double som = 0;
        for (String[] k : new String[][] {{Klassen.RIDDER, "z7raid_galmzwaard"}, {Klassen.JAGER, "z7raid_omroepboog"}, {Klassen.MAGIER, "z7raid_stemvorkstaf"}}) {
            kit(p, k[0], k[1]);
            Streng doel = zet(sl, Z8RaidRegistry.STRENG.get(), v, 1);
            doel.testFilter = q -> q == p;
            Schade.Soort soort = Aanvalstempo.schadeSoort(Spelers.wapen(p).basisType());
            double kans = Math.min(100, Spelers.stats(p).get(Stat.KRITIEK)) / 100.0, n = 0;
            for (int i = 0; i < 2; i++) {
                doel.heal(doel.maxVads() * 2);
                double s = Schade.doe(new Schade.Klap(p, doel, Spelers.klapSchade(p), Spelers.wapenElement(p), soort, false, "basis", i == 1)).schade();
                n += s * (i == 1 ? kans : 1 - kans);
            }
            double sec = Aanvalstempo.seconden(p, Spelers.stats(p).get(Stat.AANVALSSNELHEID));
            som += n / sec;
            log.info("Z8RAID {} lv {}: {} per hit, {} s = {} per second (basic attacks only); model with skills, no gear {}", k[0], Spelers.level(p), f(n), f(sec), f(n / sec),
                    f(nl.juiced.guhs.feature.vadsrijk.klassen.Balans.dps(k[0], k[1], 80)));
            doel.discard();
        }
        for (int n : new int[] {1, 4, 10}) {
            Stempel st = zet(sl, Z8RaidRegistry.STEMPEL.get(), v, n);
            Streng sg = zet(sl, Z8RaidRegistry.STRENG.get(), v, n);
            Brie br = zet(sl, Z8RaidRegistry.BRIE.get(), v, n);
            BurchtKnecht kn = BurchtKnecht.zet(sl, v, 4, n);
            RaidDoel w = Z8RaidRegistry.WIEL.get().create(sl, EntitySpawnReason.COMMAND);
            w.koppel((nl.juiced.guhs.feature.vadsrijk.zone3.bazen.Z3Doel.Doelhouder) null, 0, 80, Z8Schaal.wielVads(n), v);
            log.info("Z8RAID n={}: stempel {} streng {} brie {} knecht {} wiel {} x{}", n, f(st.maxVads()), f(sg.maxVads()), f(br.maxVads()), f(kn.maxVads()), f(w.maxVads()),
                    Z8Schaal.wielen(n));
            for (var e : List.of(st, sg, br, kn)) {
                e.discard();
            }
        }
        helper.assertTrue(som > 0, "measured");
        helper.succeed();
    }

    private static String f(double d) {
        return String.format(Locale.ROOT, "%.0f", d);
    }
}
