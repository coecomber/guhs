package nl.juiced.guhs.feature.vadsrijk.zone7.verhaal;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.locale.Language;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;
import nl.juiced.guhs.feature.vadsrijk.npc.NpcApi;
import nl.juiced.guhs.feature.vadsrijk.npc.NpcDef;
import nl.juiced.guhs.feature.vadsrijk.npc.NpcRegistry;
import nl.juiced.guhs.feature.vadsrijk.npc.Npcs;
import nl.juiced.guhs.feature.vadsrijk.npc.Quest;
import nl.juiced.guhs.feature.vadsrijk.npc.QuestMotor;
import nl.juiced.guhs.feature.vadsrijk.npc.QuestPlek;
import nl.juiced.guhs.feature.vadsrijk.npc.Questlog;
import nl.juiced.guhs.feature.vadsrijk.npc.Quests;
import nl.juiced.guhs.feature.vadsrijk.npc.RijkGuh;
import nl.juiced.guhs.feature.vadsrijk.zonepoort.ZonePoort;
import nl.juiced.guhs.feature.vadsrijk.zonepoort.ZonePoortConfig;
import nl.juiced.guhs.feature.verhaal.Praat;
import nl.juiced.guhs.gametest.GuhMockPlayer;
import nl.juiced.guhs.gametest.GuhTest;

/**
 * Zone 7 "Vadswatt", slice verhaal (few, focused): (1) every zone-7 quest step names WHO and WHERE, every NPC has a spot, name,
 * "where" text and lines and stands in zone 7; (2) the main line "De Stille Stad" walked through its real hooks (talk clicks,
 * spots, scenes, the fallbacks of absent slices) up to {@code zone7_klaar}; (3) the actions of the other zone-7 slices are null-safe:
 * with none of them registered nothing throws and every quest meld still comes (our stand-ins); (4) the zone gate: zone 7 stays
 * closed with openZones 6 (the safety net keeps running) and its first quest follows zone 6's last.
 */
public class Z7VerhaalGameTests {
    private static final String B = "vadsrijk_z7_verhaal";

    private static List<Quest> z7() {
        List<Quest> l = new ArrayList<>();
        for (Quest q : Quests.alle().values()) {
            if (q.id().startsWith("z7_")) {
                l.add(q);
            }
        }
        return l;
    }

    @GuhTest(template = "empty", batch = B)
    public static void elkeStapWieEnWaar(GameTestHelper helper) {
        Language t = Language.getInstance();
        List<Quest> z7 = z7();
        long hoofd = z7.stream().filter(q -> Z7Haken.HOOFD.contains(q.id())).count();
        helper.assertTrue(hoofd == 5 && z7.size() >= 30, "zone 7: 5 main quests + ward chains, mount and side quests: " + hoofd + "/" + z7.size());
        List<Quest> alle = new ArrayList<>(Quests.alle().values());
        helper.assertTrue(alle.indexOf(Quests.van(Z7Haken.EERSTE)) > alle.indexOf(Quests.van(Z7Haken.Z6_LAATSTE)), "zone 7 comes after zone 6");
        helper.assertTrue(Quests.van(Z7Haken.EERSTE).na().equals(List.of("z5_hq10_stormrand")), "1.11.5: step 1 only asks for Hoogvads, not for zone 6");
        helper.assertTrue(Z7VerhaalPlekken.NPC.size() >= 50, "about 55 NPCs: " + Z7VerhaalPlekken.NPC.size());
        for (String id : Z7VerhaalPlekken.NPC.keySet()) {
            NpcDef d = Npcs.van(id);
            helper.assertTrue(d != null && d.plek() != null, "NPC " + id + " is registered with a spot");
            helper.assertTrue(t.has(d.naamKey()) && t.has("vadsrijk.npc.plek.npc." + id) && t.has("vadsrijk.npc.praat." + id + ".1"),
                    "NPC " + id + ": name + where + lines");
            helper.assertTrue(Z7VerhaalPlekken.zone7(d.plek().getX(), d.plek().getY(), d.plek().getZ()), "NPC " + id + " stands in zone 7");
        }
        for (Quest q : z7) {
            for (String wie : List.of(q.gever(), q.inleveren())) {
                helper.assertTrue(Npcs.van(wie) != null && t.has("vadsrijk.npc.plek.npc." + wie), q.id() + ": who (" + wie + ") and where");
            }
            helper.assertTrue(t.has(q.titelKey()) && t.has(q.tekstKey()) && t.has(q.sleutel() + ".bezig"), q.id() + ": texts");
            helper.assertTrue(q.lv() >= 62 && q.lv() <= 70, q.id() + ": level 62-70, is " + q.lv());
            for (int i = 0; i < q.doelen().size(); i++) {
                Quest.Doel d = q.doelen().get(i);
                helper.assertTrue(t.has(q.doelKey(i)), q.id() + " step " + i + ": what");
                helper.assertTrue(!d.plek().isEmpty() && QuestPlek.pos(helper.getLevel(), d.plek()) != null, q.id() + " step " + i + ": a target (" + d.plek() + ")");
                helper.assertTrue(t.has(QuestPlek.tekstKey(d.plek())), q.id() + " step " + i + ": where text " + QuestPlek.tekstKey(d.plek()));
            }
        }
        for (String s : Z7Verhaal.DEFS.keySet()) {
            helper.assertTrue(t.has(Z7Verhaal.Z + "scene." + s + ".titel"), "scene " + s + ": title card");
        }
        for (Map.Entry<String, Map<String, BlockPos>> e : Z7VerhaalPlekken.VONDST.entrySet()) {
            helper.assertTrue(Quests.van(Z7VerhaalPlekken.VONDST_QUEST.get(e.getKey())) != null, e.getKey() + ": its quest exists");
        }
        helper.assertTrue(Z7VerhaalPlekken.KNUFFEL.size() == 8 && Z7VerhaalPlekken.SCHAT.size() == 3 && Z7VerhaalPlekken.UITKIJK_IDS.size() == 4,
                "8 knuffels, 3 treasures, 4 lookouts");
        helper.succeed();
    }

    /** The main line through its real hooks, with NONE of the other zone-7 slices' actions present (their stand-ins must carry it). */
    @GuhTest(template = "empty", batch = B, timeoutTicks = 600)
    public static void hoofdlijnZonderAndereSlices(GameTestHelper helper) {
        ServerPlayer p = GuhMockPlayer.of(helper);
        Map<String, java.util.function.BiConsumer<ServerPlayer, String>> weg = new java.util.HashMap<>();
        for (String a : List.of("z7_stad", "z7_licht", "z7_kerker", "z7_grot", "z7_raid", "z7_rijdier", "z7_huisdier")) {
            var x = QuestMotor.ACTIES.remove(a);
            if (x != null) {
                weg.put(a, x);
            }
        }
        try {
            schoon(p);
            Z7VerhaalRegistry.klaarzetten(p);
            int x = 0;
            String vorige = Z7Haken.Z6_LAATSTE;
            for (String id : Z7Haken.HOOFD) {
                Quest q = Quests.van(id);
                for (String na : q.na()) {   // (a craft step of the ambacht slice may sit in between: done like the story's own)
                    if (!na.equals(vorige) && na.startsWith("z7_")) {
                        Z7VerhaalRegistry.voltooi(p, Quests.van(na));
                    }
                }
                helper.assertTrue(q.na().contains(vorige) || !q.na().isEmpty(), id + " follows " + vorige);
                vorige = id;
                if (Spelers.level(p) < q.lv()) {
                    Spelers.zetLevel(p, q.lv());
                }
                helper.assertTrue(Questlog.beschikbaar(p, q), id + " is offered");
                Questlog.neemAan(p, q);
                QuestMotor.doeActie(p, q.actieAanname(), null);   // (absent slice: nothing, no exception)
                for (int i = 0; i < q.doelen().size(); i++) {
                    Quest.Doel d = q.doelen().get(i);
                    if (Questlog.doelKlaar(p, q, i) || d.type() == Quest.Doel.Type.PRAAT && d.doel().equals(q.inleveren())) {
                        continue;
                    }
                    doe(helper, p, q, d, x++);
                    helper.assertTrue(Questlog.doelKlaar(p, q, i), id + " step " + i + " (" + d.type() + " " + d.doel() + ") counted");
                }
                Praat.vergeet(p);
                RijkGuh inl = guh(helper, q.inleveren(), x++);
                QuestMotor.klik(p, inl);
                helper.assertTrue(Questlog.klaar(p, id), id + " handed in at " + q.inleveren());
                QuestMotor.afronden(p);   // (the dialogue closes: the quest action runs; z7_doe with absent slices = stand-ins)
                Z7Verhaal.spoel(p);
                inl.discard();
            }
            helper.assertTrue(Z7VerhaalApi.zone7Klaar(p) && Questlog.vlag(p, Z7Verhaal.VLAG_BEVEL), "zone7_klaar + the Stiltebevel known");
            helper.assertTrue(Z7VerhaalApi.luid(p), "after step 4 the town is loud");
            // a ward finale with the stad slice absent: the stand-in counts its puzzle at the spot
            Quest fin = Quests.van("z7_amb3_laatste_klok");
            for (String id : Z7Haken.KETENS.get("ambacht")) {
                if (!id.equals(fin.id())) {
                    Z7VerhaalRegistry.voltooi(p, Quests.van(id));
                }
            }
            Questlog.neemAan(p, fin);
            op(helper, p, Z7VerhaalPlekken.poi("z7_gieterij"));
            helper.assertTrue(Questlog.doelKlaar(p, fin, 0), "the ward puzzle's stand-in counted (no stad slice)");
            QuestMotor.doeActie(p, fin.actieKlaar(), null);   // (z7_doe with z7_licht + z7_huisdier absent: nothing throws)
        } finally {
            QuestMotor.ACTIES.putAll(weg);
            schoon(p);
        }
        helper.succeed();
    }

    /**
     * 1.12.1: the secret room of the very first Guhrad found BEFORE z7_s07_eerste_guhrad was taken. Its meld objective still completes:
     * (a) back in the room (the kerker's once-only find melds again, without the title), (b) right after accepting, anywhere in zone 7
     * (the hook sees the room in the seen keys). Without the find the hook does not count it.
     */
    @GuhTest(template = "empty", batch = B + "_guhrad")
    public static void eersteGuhradAlGevonden(GameTestHelper helper) {
        Quest q = Quests.van("z7_s07_eerste_guhrad");
        String geheim = nl.juiced.guhs.feature.vadsrijk.zone7.kerker.Kopermijn.GEHEIM;
        helper.assertTrue(q != null && q.doelen().get(0).type() == Quest.Doel.Type.MELD && q.doelen().get(0).doel().equals("z7:eerste_guhrad"),
                "z7_s07 starts with the meld z7:eerste_guhrad");
        helper.assertTrue(geheim.equals("z7grot:eerste_guhrad"), "the hook's seen key is the kerker's (" + geheim + ")");
        BlockPos gever = Npcs.van(q.gever()).plek();
        ServerPlayer a = GuhMockPlayer.of(helper), b = GuhMockPlayer.of(helper), c = GuhMockPlayer.of(helper);
        try {
            for (ServerPlayer p : List.of(a, b, c)) {
                schoon(p);
                Spelers.data(p).gezien.remove(geheim);
                Z7VerhaalRegistry.klaarzetten(p);
            }
            // (a) found first (title + messages: once), then the quest, then back in the room
            helper.assertTrue(nl.juiced.guhs.feature.vadsrijk.zone7.kerker.Kopermijn.gevonden(a), "the first find: the title");
            helper.assertTrue(!nl.juiced.guhs.feature.vadsrijk.zone7.kerker.Kopermijn.gevonden(a), "found again without the quest: no title again");
            helper.assertTrue(!nl.juiced.guhs.feature.vadsrijk.zone7.kerker.Kopermijn.wachtOpGeheim(a), "no quest waits yet");
            Questlog.neemAan(a, q);
            helper.assertTrue(!Questlog.doelKlaar(a, q, 0) && nl.juiced.guhs.feature.vadsrijk.zone7.kerker.Kopermijn.wachtOpGeheim(a), "(a) the quest waits for the room");
            helper.assertTrue(!nl.juiced.guhs.feature.vadsrijk.zone7.kerker.Kopermijn.gevonden(a), "(a) back in the room: still no title");
            helper.assertTrue(Questlog.doelKlaar(a, q, 0), "(a) back in the room: the meld objective is done");
            helper.assertTrue(!nl.juiced.guhs.feature.vadsrijk.zone7.kerker.Kopermijn.wachtOpGeheim(a), "(a) nothing waits any more");
            // (b) found first, then the quest at Kopergraaf's: the next zone-7 check counts it, no trip back needed
            helper.assertTrue(nl.juiced.guhs.feature.vadsrijk.zone7.kerker.Kopermijn.gevonden(b), "(b) the first find");
            Questlog.neemAan(b, q);
            helper.assertTrue(!Questlog.doelKlaar(b, q, 0), "(b) not done at accepting");
            op(helper, b, gever);
            helper.assertTrue(Questlog.doelKlaar(b, q, 0), "(b) right after accepting (at " + q.gever() + "): the meld objective is done");
            // (c) never found: the same check does not count it (when the kerker's grot slice is there to meld the real find)
            Questlog.neemAan(c, q);
            op(helper, c, gever);
            helper.assertTrue(!Z7Verhaal.heeft("z7_grot") || !Questlog.doelKlaar(c, q, 0), "(c) the room not found: not done");
        } finally {
            for (ServerPlayer p : List.of(a, b, c)) {
                schoon(p);
                Spelers.data(p).gezien.remove(geheim);
            }
        }
        helper.succeed();
    }

    /** The zone gate: openZones 6 keeps zone 7 closed (the safety net must keep running: alleOpen() is false). */
    @GuhTest(template = "empty", batch = B)
    public static void zonePoortZeven(GameTestHelper helper) {
        ServerPlayer p = GuhMockPlayer.of(helper);
        Integer was = ZonePoortConfig.TEST;
        boolean streng = ZonePoort.TEST_STRENG;
        try {
            ZonePoortConfig.TEST = 6;
            ZonePoort.TEST_STRENG = true;
            helper.assertTrue(!ZonePoort.alleOpen(), "openZones 6: not everything is open (zone 7 exists)");
            helper.assertTrue(ZonePoort.serverDicht(p, 7), "zone 7 closed by the server gate");
            helper.assertTrue(ZonePoort.questDicht(p, Quests.van(Z7Haken.EERSTE)), "zone 7's first quest is never offered then");
            helper.assertTrue(ZonePoort.plekZone("vadswatt") == 7 && ZonePoort.zoneOp(3840.5, 64, -1866.5) == 7, "Vadswatt is zone 7");
            ZonePoortConfig.TEST = 7;
            helper.assertTrue(!ZonePoort.serverDicht(p, 7) && ZonePoort.serverDicht(p, 8), "openZones 7: open, zone 8 not yet");
        } finally {
            ZonePoortConfig.TEST = was;
            ZonePoort.TEST_STRENG = streng;
        }
        helper.succeed();
    }

    // ---- helpers ------------------------------------------------------------------------------------------------------------------

    private static void schoon(ServerPlayer p) {
        Z7VerhaalRegistry.vergeet(p);
        Praat.vergeet(p);
        QuestMotor.vergeet(p);
        Spelers.zetLevel(p, 1);
    }

    /** Completes one objective through the hook it really uses in game (the stand-ins for absent slices included). */
    private static void doe(GameTestHelper helper, ServerPlayer p, Quest q, Quest.Doel d, int x) {
        switch (d.type()) {
            case PRAAT -> klik(helper, p, d.doel(), x);
            case GEBIED -> {
                op(helper, p, Z7VerhaalPlekken.poi(d.doel().substring(4)));
                Z7Verhaal.spoel(p);
            }
            case MELD -> {
                String plek = d.plek();
                if (plek.startsWith("poi:")) {
                    op(helper, p, Z7VerhaalPlekken.poi(plek.substring(4)));
                    Z7Verhaal.spoel(p);
                }
                if (!Questlog.doelKlaar(p, q, q.doelen().indexOf(d))) {
                    String[] s = d.doel().split(":", 2);
                    NpcApi.meld(p, s[0], s[1]);   // (what the owning slice melds)
                }
            }
            case OPVROLIJK, KAMPVUUR, VERZAMEL, GEHEIM -> {
                if (d.type() == Quest.Doel.Type.GEHEIM && d.doel().startsWith("teller:")) {
                    String soort = d.doel().substring(7);   // (1.11.6: an object you click)
                    Z7VerhaalPlekken.VONDST.get(soort).forEach((id, b) -> Z7Haken.vind(p, helper.getLevel(), soort, id, b));
                } else if (d.type() == Quest.Doel.Type.VERZAMEL) {
                    Questlog.geef(p, new net.minecraft.world.item.ItemStack(Questlog.item(d.doel()), d.n()));
                } else {
                    Questlog.tel(p, d.type(), y -> y == d, d.n());   // (kills / campfire: kern's own hooks, tested elsewhere)
                }
            }
            default -> helper.fail(q.id() + ": no test path for " + d.type());
        }
    }

    private static void klik(GameTestHelper helper, ServerPlayer p, String npc, int x) {
        Praat.vergeet(p);
        RijkGuh g = guh(helper, npc, x);
        QuestMotor.klik(p, g);
        QuestMotor.afronden(p);
        Z7Verhaal.spoel(p);
        g.discard();
    }

    /** Stands the player at b for one check of the zone-7 hooks, then back. */
    private static void op(GameTestHelper helper, ServerPlayer p, BlockPos b) {
        Vec3 was = p.position();
        Praat.vergeet(p);
        Z7Haken.vergeetBij(p);
        p.setPos(b.getX() + 0.5, b.getY(), b.getZ() + 0.5);
        Z7Haken.stap(p, helper.getLevel());
        Z7Verhaal.spoel(p);
        p.setPos(was.x, was.y, was.z);
    }

    private static RijkGuh guh(GameTestHelper helper, String id, int x) {
        RijkGuh g = helper.spawn(NpcRegistry.GUH.get(), new BlockPos(1 + x % 3, 1, 1 + (x / 3) % 3));
        g.stelIn(Npcs.van(id));
        return g;
    }
}
