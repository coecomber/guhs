package nl.juiced.guhs.feature.vadsrijk.piep.leven;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.indeling.Barrieres;
import nl.juiced.guhs.feature.vadsrijk.indeling.GrauweNevel;
import nl.juiced.guhs.feature.vadsrijk.kern.Flauwvallen;
import nl.juiced.guhs.feature.vadsrijk.kern.Kampvuren;
import nl.juiced.guhs.feature.vadsrijk.kern.Levels;
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;
import nl.juiced.guhs.feature.vadsrijk.kleding.Cosmetica;
import nl.juiced.guhs.feature.vadsrijk.npc.NpcApi;
import nl.juiced.guhs.feature.vadsrijk.npc.NpcDef;
import nl.juiced.guhs.feature.vadsrijk.npc.Npcs;
import nl.juiced.guhs.feature.vadsrijk.npc.Quest;
import nl.juiced.guhs.feature.vadsrijk.npc.QuestMotor;
import nl.juiced.guhs.feature.vadsrijk.npc.QuestPlek;
import nl.juiced.guhs.feature.vadsrijk.npc.QuestStap;
import nl.juiced.guhs.feature.vadsrijk.npc.Questlog;
import nl.juiced.guhs.feature.vadsrijk.npc.Quests;
import nl.juiced.guhs.feature.vadsrijk.npc.Reiskaart;
import nl.juiced.guhs.feature.vadsrijk.npc.ReiskaartIndeling;
import nl.juiced.guhs.feature.vadsrijk.npc.RijkGuh;
import nl.juiced.guhs.feature.vadsrijk.questrobot.QuestRobot;
import nl.juiced.guhs.feature.vadsrijk.voltooiing.BoekIndeling;
import nl.juiced.guhs.feature.vadsrijk.voltooiing.KampvuurReizen;
import nl.juiced.guhs.feature.vadsrijk.voltooiing.Voltooiing;
import nl.juiced.guhs.feature.vadsrijk.voltooiing.Voltooiing.Categorie;
import nl.juiced.guhs.feature.vadsrijk.voltooiing.Voltooiing.Ding;
import nl.juiced.guhs.feature.vadsrijk.voltooiing.ZoneBoeken;
import nl.juiced.guhs.feature.vadsrijk.zonepoort.ZonePoort;
import nl.juiced.guhs.gametest.GuhMockPlayer;
import nl.juiced.guhs.gametest.GuhTest;

/** Het Piep Paradijs, slice leven: the residents, the little quests, the tracker, the book, the choir, resting, open and closed. */
public class PpLevenGameTests {
    private static final String B = "vadsrijk_piep_leven";

    private static List<Quest> quests() {
        return Quests.alle().values().stream().filter(q -> q.id().startsWith("pp_")).toList();
    }

    private static ServerPlayer speler(GameTestHelper helper) {
        ServerPlayer p = GuhMockPlayer.of(helper);
        Questlog.wisAlles(p);
        Voltooiing.reset(p);
        PpHaken.wis(p);
        return p;
    }

    private static void schoon(ServerPlayer p) {
        PpHaken.wis(p);
        Questlog.wisAlles(p);
        Voltooiing.reset(p);
        QuestStap.TEST_IN_RIJK.remove(p.getUUID());
        GrauweNevel.paradijsOpen = GrauweNevel.PARADIJS_OPEN;
        Barrieres.zetLaatstVrij(p, null);
    }

    private static JsonObject taal(String t) {
        try (var in = PpLevenGameTests.class.getResourceAsStream("/assets/guhs/lang/" + t + ".json")) {
            return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (java.io.IOException e) {
            throw new IllegalStateException(e);
        }
    }

    private static void op(ServerPlayer p, BlockPos b, Runnable doe) {
        double x = p.getX(), y = p.getY(), z = p.getZ();
        p.setPos(b.getX() + 0.5, b.getY(), b.getZ() + 0.5);
        try {
            doe.run();
        } finally {
            p.setPos(x, y, z);
        }
    }

    private static Categorie cat(String id) {
        return Voltooiing.categorieen(Voltooiing.zone(PpBoek.ID)).stream().filter(c -> c.id().equals(id)).findFirst().orElse(null);
    }

    /** Every resident, quest and text: all there, all in the basin, no fights, small xp. */
    @GuhTest(template = "empty", batch = B)
    public static void bewonersEnQuests(GameTestHelper helper) {
        JsonObject nl = taal("nl_nl"), en = taal("en_us");
        Set<String> keys = new HashSet<>();
        helper.assertTrue(PpLevenPlekken.NPC.size() >= 20, "residents: " + PpLevenPlekken.NPC.size());
        int muizen = 0;
        for (Map.Entry<String, BlockPos> e : PpLevenPlekken.NPC.entrySet()) {
            NpcDef d = Npcs.van(e.getKey());
            helper.assertTrue(d != null && PpGebied.kom(d.plek().getX() + 0.5, d.plek().getZ() + 0.5), "resident in the basin: " + e.getKey());
            RijkGuh g = Npcs.type(e.getKey()).create(helper.getLevel(), EntitySpawnReason.COMMAND);
            helper.assertTrue(g != null, "entity of " + e.getKey());
            g.stelIn(d);
            helper.assertTrue(g.npcId().equals(e.getKey()), "set up " + e.getKey());
            muizen += g instanceof PpNpc n && !n.blub() ? 1 : 0;
            g.discard();
            keys.add(d.naamKey());
            keys.add("vadsrijk.npc.plek.npc." + e.getKey());
            for (int i = 1; i <= 3; i++) {
                keys.add("vadsrijk.npc.praat." + e.getKey() + "." + i);
            }
        }
        helper.assertTrue(muizen >= 9, "mice first: " + muizen);
        for (Map.Entry<String, BlockPos> e : PpLevenPlekken.POI.entrySet()) {
            helper.assertTrue(e.getValue() != null && GrauweNevel.inParadijs(e.getValue().getX() + 0.5, e.getValue().getZ() + 0.5), "spot in the Paradijs: " + e.getKey());
        }
        long xp = 0;
        Set<Quest.Doel.Type> mag = Set.of(Quest.Doel.Type.PRAAT, Quest.Doel.Type.GEBIED, Quest.Doel.Type.GEHEIM, Quest.Doel.Type.MELD);
        for (Quest q : quests()) {
            xp += q.beloning().xp();
            helper.assertTrue(q.soort() == Quest.Soort.ZIJ && q.lv() == 1 && ZoneBoeken.zoneVan(q.id()) == 6, "a little quest: " + q.id());
            helper.assertTrue(PpLevenPlekken.NPC.containsKey(q.gever()) && PpLevenPlekken.NPC.containsKey(q.inleveren()), "giver of " + q.id());
            keys.add(q.titelKey());
            keys.add(q.tekstKey());
            keys.add(q.sleutel() + ".bezig");
            for (int i = 0; i < q.doelen().size(); i++) {
                Quest.Doel d = q.doelen().get(i);
                keys.add(q.doelKey(i));
                helper.assertTrue(mag.contains(d.type()), q.id() + ": no fighting or collecting here: " + d.type());
                helper.assertTrue(QuestPlek.pos(null, d.plek()) != null, q.id() + ": spot " + d.plek());
                keys.add(QuestPlek.tekstKey(d.plek()));
                if (d.doel().startsWith("teller:")) {
                    helper.assertTrue(PpLevenPlekken.VONDST.get(d.doel().substring(7)).size() == d.n(), q.id() + ": as many finds as asked");
                }
            }
            for (int i = 0; i < q.aanbod().size(); i++) {
                keys.add(q.sleutel() + ".aanbod." + i);
            }
            for (int i = 0; i < q.klaar().size(); i++) {
                keys.add(q.sleutel() + ".klaar." + i);
            }
        }
        helper.assertTrue(quests().size() >= 22, "quests: " + quests().size());
        helper.assertTrue(xp < 25000, "being sweet is no levelling: " + xp + " xp");
        // (no player at the top of the islands gains a level of the mainland from all of it together)
        helper.assertTrue(xp < Levels.xpVoor(62), xp + " xp against " + Levels.xpVoor(62)
                + " for level 62");
        com.mojang.logging.LogUtils.getLogger().info("PP-LEVEN: {} quests, {} xp; level 62 -> 63 asks {} class xp, {} generic xp", quests().size(), xp,
                Levels.xpVoor(62), Levels.xpVoorGeneriek(62));
        for (Categorie c : Voltooiing.categorieen(Voltooiing.zone(PpBoek.ID))) {
            keys.add(c.naamKey());
            for (Ding d : c.dingen()) {
                keys.add(d.naamKey());
                if (!d.hintKey().isEmpty()) {
                    keys.add(d.hintKey());
                }
            }
        }
        PpLevenPlekken.GEHEIMEN.keySet().forEach(id -> keys.add(PpHaken.Z + "geheim.tekst." + id));
        PpLevenPlekken.VONDST.keySet().forEach(id -> keys.add(PpHaken.Z + "vondst." + id));
        PpLevenPlekken.VONDST.get("pp_herinnering").keySet().forEach(id -> keys.add(PpHaken.Z + "herinnering." + id));
        PpHaken.MOMENTEN.forEach(id -> keys.add(PpHaken.Z + "moment." + id.substring(3)));
        for (int s = 0; s <= 3; s++) {
            keys.add(PpKoortje.K + "einde." + s);
        }
        for (int r = 1; r <= 3; r++) {
            keys.add(PpKoortje.K + "uitleg." + r);
        }
        keys.addAll(List.of("vadsrijk.npc.plek.poi.pp_ingang", "vadsrijk.kern.gebied.piep_paradijs", "gui.guhs.titels.naam." + PpBoek.TITEL,
                "gui.guhs.titels.hint." + PpBoek.TITEL, "vadsrijk.voltooiing.zone." + PpBoek.ID));
        for (String id : List.of("accessoire:bloemenkransje", "accessoire:muisjesoortjes")) {
            Cosmetica.Ding d = Cosmetica.van(id);
            helper.assertTrue(d != null, "cosmetic " + id);
            keys.add(d.naamKey());
            keys.add(d.bronKey());
            helper.assertTrue(PpLevenGameTests.class.getResource("/assets/guhs/items/vr_t_kleding_accessoire_" + d.naam() + ".json") != null, "model of " + id);
        }
        List<String> weg = keys.stream().filter(k -> !k.startsWith("vadsrijk.pp_wezens.") && (!nl.has(k) || !en.has(k))).sorted().toList();
        helper.assertTrue(weg.isEmpty(), "missing texts: " + weg);
        helper.succeed();
    }

    private static void zet(ServerPlayer p, Quest q, int[] v) {
        CompoundTag qs = Questlog.data(p).getCompoundOrEmpty("q");
        Questlog.data(p).put("q", qs);
        CompoundTag t = new CompoundTag();
        t.putInt("s", v == null ? Questlog.KLAAR : Questlog.ACTIEF);
        if (v != null) {
            t.putIntArray("v", v);
        }
        qs.put(q.id(), t);
    }

    /** Every step of every pp_ quest, from every spot here: the tracker stays in the basin; from outside it points at the way in. */
    @GuhTest(template = "empty", batch = B, timeoutTicks = 400)
    public static void trackerOveral(GameTestHelper helper) {
        ServerPlayer p = speler(helper);
        try {
            zet(p, Quests.van("hq05_klodderreus"), null);
            QuestStap.TEST_IN_RIJK.add(p.getUUID());
            Map<String, BlockPos> binnen = new LinkedHashMap<>(PpLevenPlekken.NPC), buiten = new LinkedHashMap<>();
            PpLevenPlekken.POI.forEach((id, b) -> {
                if (PpGebied.kom(b.getX() + 0.5, b.getZ() + 0.5)) {
                    binnen.put(id, b);
                }
            });
            helper.assertTrue(binnen.size() > 45, "stand spots: " + binnen.size());
            buiten.put("brugwachter", new BlockPos(3890, 66, -1361));
            buiten.put("karavaanrust", new BlockPos(3698, 65, -1236));
            buiten.put("poortplein", nl.juiced.guhs.feature.vadsrijk.zone7.verhaal.Z7VerhaalPlekken.POORTPLEIN);
            buiten.put("rozenkloof", nl.juiced.guhs.feature.vadsrijk.zone6.verhaal.Z6VerhaalPlekken.AANKOMST);
            buiten.put("tunnel", new BlockPos(4500, 66, -1399));
            BlockPos mond = PpGebied.westmond();
            List<String> fout = new ArrayList<>();
            int n = 0;
            for (Quest q : quests()) {
                for (int i = -1; i <= q.doelen().size(); i++) {
                    if (i < 0) {
                        Questlog.vergeet(p, q.id());
                    } else {
                        int[] v = new int[q.doelen().size()];
                        for (int j = 0; j < i; j++) {
                            v[j] = q.doelen().get(j).n();
                        }
                        zet(p, q, v);
                    }
                    n++;
                    final int stap = i;
                    binnen.forEach((id, b) -> op(p, b, () -> {
                        QuestStap s = QuestStap.van(p, q);
                        if (s.doel() == null || !PpGebied.kom(s.doel().getX() + 0.5, s.doel().getZ() + 0.5)) {
                            fout.add(q.id() + " step " + stap + " from " + id + " -> " + s.doel());
                        }
                    }));
                    buiten.forEach((id, b) -> op(p, b, () -> {
                        QuestStap s = QuestStap.van(p, q);
                        if (s.doel() == null || !s.doel().equals(mond)) {
                            fout.add(q.id() + " step " + stap + " from outside " + id + " -> " + s.doel());
                        }
                    }));
                    op(p, new BlockPos(0, 70, 0), () -> {
                        QuestStap s = QuestStap.van(p, q);
                        if (s.doel() == null || PpGebied.kom(s.doel().getX(), s.doel().getZ())) {
                            fout.add(q.id() + " step " + stap + " from Zwamzoet -> " + s.doel());
                        }
                    });
                    Questlog.vergeet(p, q.id());
                }
            }
            helper.assertTrue(n > 60, "steps walked: " + n);
            helper.assertTrue(fout.isEmpty(), fout.size() + " wrong targets: " + fout.subList(0, Math.min(10, fout.size())));
        } finally {
            schoon(p);
        }
        helper.succeed();
    }

    /** The real engine with a level-1 player who never saw a zone: every quest can be taken and finished, and gives no zone. */
    @GuhTest(template = "empty", batch = B, timeoutTicks = 400)
    public static void nieuwelingMagAlles(GameTestHelper helper) {
        ServerPlayer p = speler(helper);
        ZonePoort.TEST_STRENG = true;
        try {
            p.setGameMode(GameType.SURVIVAL);
            ZonePoort.zetHoogste(p, 1);
            Questlog.zetVlag(p, PpGebied.GEVONDEN, true);
            ServerLevel sl = helper.getLevel();
            for (Quest q : quests()) {
                for (String na : q.na()) {
                    helper.assertTrue(Questlog.klaar(p, na), q.id() + " after " + na);
                }
                GrauweNevel.paradijsOpen = false;
                helper.assertTrue(!Questlog.beschikbaar(p, q), q.id() + ": closed Paradijs, no quest");
                GrauweNevel.paradijsOpen = true;
                Questlog.zetVlag(p, PpGebied.GEVONDEN, false);
                helper.assertTrue(!Questlog.beschikbaar(p, q), q.id() + ": unknown before you found the Paradijs (the quest board)");
                Questlog.zetVlag(p, PpGebied.GEVONDEN, true);
                helper.assertTrue(Questlog.beschikbaar(p, q), q.id() + ": open for everybody who found it");
                RijkGuh gever = npc(sl, q.gever());
                QuestMotor.klik(p, gever);
                QuestMotor.kiesVoorTest(p, QuestMotor.AANNEMEN_OPTIE);
                helper.assertTrue(Questlog.actief(p, q.id()), q.id() + ": taken from " + q.gever());
                for (int i = 0; i < q.doelen().size(); i++) {
                    Quest.Doel d = q.doelen().get(i);
                    switch (d.type()) {
                        case PRAAT -> QuestMotor.klik(p, npc(sl, d.doel()));
                        case GEBIED -> op(p, PpLevenPlekken.poi(d.doel().substring(4)), () -> PpHaken.stap(p, sl));
                        case GEHEIM -> PpLevenPlekken.VONDST.get(d.doel().substring(7)).forEach((id, b) -> op(p, b,
                                () -> nl.juiced.guhs.feature.vadsrijk.vondst.Vondsten.pak(p, d.doel(), id)));
                        default -> {
                            for (int k = 0; k < d.n(); k++) {
                                NpcApi.meld(p, "pp", d.doel().substring(3));
                            }
                        }
                    }
                    helper.assertTrue(Questlog.doelKlaar(p, q, i), q.id() + " objective " + i + " " + d.doel());
                }
                QuestMotor.klik(p, npc(sl, q.inleveren()));
                QuestMotor.afronden(p);
                helper.assertTrue(Questlog.klaar(p, q.id()), q.id() + ": handed in");
            }
            helper.assertTrue(ZonePoort.hoogste(p) == 1 && !ZonePoort.toegang(p, 6) && ZonePoort.plafond(p) > 0,
                    "being sweet opens no zone: hoogste " + ZonePoort.hoogste(p) + " plafond " + ZonePoort.plafond(p));
        } finally {
            ZonePoort.TEST_STRENG = false;
            schoon(p);
        }
        helper.succeed();
    }

    private static RijkGuh npc(ServerLevel sl, String id) {
        RijkGuh g = Npcs.type(id).create(sl, EntitySpawnReason.COMMAND);
        g.stelIn(Npcs.van(id));
        return g;
    }

    /** The quest robot (zones 1-6 + the pp_ quests) finishes every one of them. */
    @GuhTest(template = "empty", batch = B + "_robot", timeoutTicks = 1200)
    public static void robotSpeeltParadijs(GameTestHelper helper) {
        ServerPlayer p = GuhMockPlayer.of(helper);
        try {
            QuestRobot.Rapport r = QuestRobot.speel(p, 6);
            int n = 0, af = 0;
            StringBuilder vast = new StringBuilder();
            for (QuestRobot.Uitslag u : r.quests.values()) {
                if (u.quest.startsWith("pp_")) {
                    n++;
                    if (u.status.equals("gehaald") && u.problemen.isEmpty()) {
                        af++;
                    } else {
                        vast.append(' ').append(u.quest).append('=').append(u.status).append('[').append(u.stap).append("](").append(u.waarom).append(')').append(u.problemen);
                    }
                }
            }
            helper.assertTrue(n == quests().size() && af == n, "pp quests by the robot: " + af + "/" + n + vast);
        } finally {
            Questlog.wisAlles(p);
        }
        helper.succeed();
    }

    /** The book page: hidden until found, a row after zone 7, the counting, the rare variants and animals uncounted, the reward once. */
    @GuhTest(template = "empty", batch = B)
    public static void boek(GameTestHelper helper) {
        ServerPlayer p = speler(helper);
        ServerLevel sl = helper.getLevel();
        try {
            Voltooiing.ZoneBoek z = Voltooiing.zone(PpBoek.ID);
            helper.assertTrue(z != null && z.titelId().equals(PpBoek.TITEL) && KampvuurReizen.zoneNr(z) == KampvuurReizen.PARADIJS && BoekIndeling.nr(z.id()) == 0, "the page");
            helper.assertTrue(staatIn(p) < 0, "hidden while not found");
            NpcApi.meld(p, "pp", "gevist");
            helper.assertTrue(!Voltooiing.controleer(p).contains(PpBoek.ID), "no toast for a hidden page");
            PpHaken.binnen(p, sl);
            helper.assertTrue(PpGebied.gevonden(p) && staatIn(p) >= 0, "found: in the book");
            List<String> ids = Voltooiing.zones().stream().map(Voltooiing.ZoneBoek::id).toList();
            List<BoekIndeling.Rij> rijen = BoekIndeling.rijen(ids);
            int rij = -1, zeven = -1, acht = -1;
            for (int i = 0; i < rijen.size(); i++) {
                BoekIndeling.Rij r = rijen.get(i);
                if (r.index() >= 0 && ids.get(r.index()).equals(PpBoek.ID)) {
                    helper.assertTrue(rij < 0, "one row only");
                    rij = i;
                    helper.assertTrue(r.soort() == BoekIndeling.ZONE && r.nr() == 0 && r.groep().equals(BoekIndeling.VASTELAND), "an own row without a number");
                }
                zeven = r.nr() == 7 ? i : zeven;
                acht = r.nr() == 8 && acht < 0 ? i : acht;
            }
            helper.assertTrue(rij > zeven && rij < acht, "between zone 7 (+ its no-man's-land) and zone 8: " + zeven + " < " + rij + " < " + acht);
            // nothing of it on a zone page
            for (int n = 1; n <= 7; n++) {
                for (Categorie c : Voltooiing.categorieen(Voltooiing.zone("zone" + n))) {
                    helper.assertTrue(c.dingen().stream().noneMatch(d -> d.id().startsWith("pp_") || d.id().startsWith("huisdier_pp_")), "zone " + n + "/" + c.id());
                }
            }
            helper.assertTrue(cat("zij").dingen().size() == quests().size() && cat("plekje").dingen().size() == PpLevenPlekken.WIJKEN.size()
                    && cat("kampvuur").dingen().size() == 8 && cat("geheim").dingen().size() == 3 && cat("doen").dingen().size() == 5, "the categories");
            for (Categorie c : Voltooiing.categorieen(z)) {
                helper.assertTrue(c.later() == (c.id().equals("huisdier") || c.id().equals("rijdier")), c.id() + " counted?");
            }
            if (cat("vriendjes") != null) {   // (only with the wezens slice)
                long zeldzaam = cat("vriendjes").dingen().stream().filter(Ding::los).count();
                helper.assertTrue(zeldzaam == 3 && cat("vriendjes").dingen().size() == 27, "24 friends + 3 rare ones");
            }
            int voor = Voltooiing.tel(p, z).klaar();
            helper.assertTrue(voor == 1, "the fish counts: " + voor);
            PpLevenPlekken.WIJKEN.values().forEach(b -> op(p, b, () -> PpHaken.stap(p, sl)));
            PpLevenPlekken.GEHEIMEN.values().forEach(b -> op(p, b, () -> PpHaken.stap(p, sl)));
            helper.assertTrue(Voltooiing.tel(p, cat("plekje")).vol() && Voltooiing.tel(p, cat("geheim")).vol(), "quarters and secrets by walking up");
            for (String e : List.of("geplukt", "honing", "fruit", "koortje_klaar")) {
                NpcApi.meld(p, "pp", e);
            }
            helper.assertTrue(Voltooiing.tel(p, cat("doen")).vol(), "the activities");
            for (BlockPos b : PpLevenPlekken.KLEEDJES.values()) {
                nl.juiced.guhs.feature.vadsrijk.kern.Haken.KAMPVUUR.forEach(h -> h.accept(p, b));
            }
            helper.assertTrue(Voltooiing.tel(p, cat("kampvuur")).vol(), "the blankets");
            for (Quest q : quests()) {
                zet(p, q, null);
            }
            helper.assertTrue(Voltooiing.tel(p, cat("zij")).vol(), "the quests");
            if (cat("vriendjes") == null) {
                helper.assertTrue(Voltooiing.tel(p, z).vol(), "100 %");
                long munten = Spelers.data(p).munten;
                Voltooiing.controleer(p);
                Voltooiing.controleer(p);
                helper.assertTrue(Voltooiing.beloond(p, z.id()) && Spelers.data(p).munten == munten + PpBoek.BELONING, "the reward, once");
            }
            // the travel map: the label only for who found it
            helper.assertTrue(Reiskaart.namen(p).stream().anyMatch(n -> n.gebied().equals(ReiskaartIndeling.PARADIJS.gebied())), "on the map");
            Questlog.zetVlag(p, PpGebied.GEVONDEN, false);
            helper.assertTrue(Reiskaart.namen(p).stream().noneMatch(n -> n.gebied().equals(ReiskaartIndeling.PARADIJS.gebied())), "hidden on the map");
        } finally {
            schoon(p);
        }
        helper.succeed();
    }

    /** The guh with the spyglass: outside the hidden entrance on playable ground, his lines, looking the wrong way, the special line. */
    @GuhTest(template = "empty", batch = B)
    public static void verrekijker(GameTestHelper helper) {
        ServerPlayer p = speler(helper);
        try {
            BlockPos b = PpKijker.PLEK;
            NpcDef d = Npcs.van(PpKijker.ID);
            helper.assertTrue(d != null && d.plek().equals(b) && Npcs.type(PpKijker.ID) == PpRegistry.KIJKER.get(), "he is there");
            GrauweNevel.paradijsOpen = false;   // (also while it is closed)
            helper.assertTrue(Barrieres.vrij(b.getX() + 0.5, b.getY(), b.getZ() + 0.5) && GrauweNevel.diepte(b.getX(), b.getZ()) > 20
                    && !GrauweNevel.inParadijs(b.getX(), b.getZ()) && ZonePoort.zoneOp(b.getX(), b.getY(), b.getZ()) == 0, "open no-man's-land, not in the nevel");
            GrauweNevel.paradijsOpen = true;
            double ver = Math.hypot(b.getX() - 4447, b.getZ() + 1399);
            helper.assertTrue(ver > 26 && ver < 36, "about 30 blocks in front of the tunnel mouth: " + ver);
            // the real map tile: grass under him, two free blocks, the path and land round him, the fall ahead
            var sl = helper.getLevel();
            var t = nl.juiced.guhs.feature.vadsrijk.kern.wereld.KaartFeature.tegel(sl, Math.floorDiv(b.getX(), 64), Math.floorDiv(b.getZ(), 64)).orElse(null);
            helper.assertTrue(t != null, "his tile");
            int cx = 23900 * 16, cz = 23900 * 16;
            sl.getChunk(23900, 23900);
            int lx = Math.floorMod(b.getX(), 64) / 16 * 16, lz = Math.floorMod(b.getZ(), 64) / 16 * 16;
            var hoek = new BlockPos(cx - lx, 0, cz - lz);
            t.placeInWorld(sl, hoek, hoek, new net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings()
                    .setBoundingBox(new net.minecraft.world.level.levelgen.structure.BoundingBox(cx, sl.getMinY(), cz, cx + 15, sl.getMaxY(), cz + 15)).setIgnoreEntities(true)
                    .setKnownShape(true), sl.getRandom(), 2 | 16);
            nl.juiced.guhs.feature.vadsrijk.kern.wereld.KaartFeature.vergeet(sl, Math.floorDiv(b.getX(), 64), Math.floorDiv(b.getZ(), 64));
            BlockPos hier = new BlockPos(cx + Math.floorMod(b.getX(), 16), b.getY(), cz + Math.floorMod(b.getZ(), 16));
            helper.assertTrue(sl.getBlockState(hier.below()).isFaceSturdy(sl, hier.below(), net.minecraft.core.Direction.UP) && sl.getBlockState(hier).isAir()
                    && sl.getBlockState(hier.above()).isAir() && sl.getBlockState(hier.below()).getFluidState().isEmpty(),
                    "a stand spot: " + sl.getBlockState(hier.below()) + " / " + sl.getBlockState(hier));
            RijkGuh g = npc(sl, PpKijker.ID);
            helper.assertTrue(g instanceof PpKijker && g.getMainHandItem().is(net.minecraft.world.item.Items.SPYGLASS), "his spyglass");
            boolean op = false, af = false, waterval = false;
            int west = 0;
            for (int i = 0; i < PpKijker.RONDE; i++) {
                op |= PpKijker.omhoog(i);
                af |= !PpKijker.omhoog(i);
                waterval |= PpKijker.richting(i) == PpKijker.OOST;
                west += PpKijker.richting(i) > 0 ? 1 : 0;
            }
            helper.assertTrue(op && af && waterval && west > PpKijker.RONDE / 2, "up, down, mostly the wrong way, once a round at the waterfall");
            JsonObject nl = taal("nl_nl"), en = taal("en_us");
            Set<String> gehad = new HashSet<>();
            for (int i = 0; i < PpKijker.REGELS; i++) {
                gehad.add(PpKijker.regel(p));
            }
            helper.assertTrue(gehad.size() == PpKijker.REGELS && gehad.stream().allMatch(k -> nl.has(k) && en.has(k)), "his lines in turn: " + gehad);
            Questlog.zetVlag(p, PpGebied.GEVONDEN, true);
            gehad.clear();
            for (int i = 0; i < PpKijker.GEWEEST; i++) {
                gehad.add(PpKijker.regel(p));
            }
            helper.assertTrue(gehad.size() == PpKijker.GEWEEST && gehad.stream().allMatch(k -> k.contains(".geweest.") && nl.has(k) && en.has(k)), "you were there: " + gehad);
            QuestMotor.klik(p, g);   // (the real click: no crash, no quest)
            helper.assertTrue(Questlog.actieve(p).isEmpty() && quests().stream().noneMatch(q -> q.gever().equals(PpKijker.ID)), "no quest");
            g.discard();
        } finally {
            schoon(p);
        }
        helper.succeed();
    }

    private static int staatIn(ServerPlayer p) {
        var zl = Voltooiing.schermData(p).getListOrEmpty("zones");
        for (int i = 0; i < zl.size(); i++) {
            if (zl.getCompoundOrEmpty(i).getStringOr("id", "").equals(PpBoek.ID)) {
                return i;
            }
        }
        return -1;
    }

    /** The picnic blankets: rest + travel at once (no 100 %), closed with the Paradijs; waking up on one after fainting. */
    @GuhTest(template = "empty", batch = B)
    public static void kleedjes(GameTestHelper helper) {
        ServerPlayer p = speler(helper);
        try {
            Questlog.zetVlag(p, PpGebied.GEVONDEN, true);
            BlockPos a = PpLevenPlekken.KLEEDJES.get("pp_picknick_2"), b = PpLevenPlekken.KLEEDJES.get("pp_picknick_6");
            helper.assertTrue(Kampvuren.kleedje(a.offset(1, 0, 1)).equals(a) && Kampvuren.kleedje(a.offset(9, 0, 0)) == null, "found near its spot");
            helper.assertTrue(PpHaken.isKleed("park_picknickkleed") && !PpHaken.isKleed("grass_block"), "the block");
            helper.assertTrue(paradijsVuren(p).isEmpty(), "none yet");
            for (BlockPos x : List.of(a, b)) {
                nl.juiced.guhs.feature.vadsrijk.kern.Haken.KAMPVUUR.forEach(h -> h.accept(p, x.above()));   // (snapped)
            }
            helper.assertTrue(paradijsVuren(p).size() == 2, "two blankets to travel between: " + paradijsVuren(p));
            KampvuurReizen.Vuur v = KampvuurReizen.bij(a);
            helper.assertTrue(v != null && v.zone() == KampvuurReizen.PARADIJS && KampvuurReizen.vrij(p, v.boek()), "the blanket is a travel spot");
            GrauweNevel.paradijsOpen = false;
            helper.assertTrue(paradijsVuren(p).isEmpty(), "closed: no travel into it");
            GrauweNevel.paradijsOpen = true;
            helper.assertTrue(Flauwvallen.CHECKPOINT_KIEZER.size() > 0 && PpHaken.wakker(p) == null, "outside the basin: the normal rule");
        } finally {
            schoon(p);
        }
        helper.succeed();
    }

    private static List<KampvuurReizen.Vuur> paradijsVuren(ServerPlayer p) {
        return KampvuurReizen.lijst(p).stream().filter(v -> v.zone() == KampvuurReizen.PARADIJS).toList();
    }

    /**
     * The choir: played well it counts once for the book, played badly it does not; a wrong Blub is a miss, not a stop. 1.12.1: it only
     * starts once you stand on the conductor's spot (the choir waits, then gives up), from there every Blub is in reach (a longer arm
     * while you play, back to normal afterwards), and the Blub that glows is exactly the one you may tap now.
     */
    @GuhTest(template = "empty", batch = B)
    public static void koortje(GameTestHelper helper) {
        ServerPlayer p = speler(helper);
        ServerLevel sl = helper.getLevel();
        List<RijkGuh> koor = PpNpcs.KOOR.stream().map(id -> npc(sl, id)).toList();
        Vec3 plek = PpKoortje.dirigeerplek();
        double arm = p.getAttributeValue(Attributes.ENTITY_INTERACTION_RANGE);
        try {
            helper.assertTrue(!PpKoortje.klik(p, koor.get(0)), "no game: a click is just a chat");
            // from anywhere in the lilac ring every choir Blub is in reach with the longer arm (the root cause: Do and Sol are 8 apart)
            for (String id : PpNpcs.KOOR) {
                Vec3 b = Vec3.atBottomCenterOf(PpLevenPlekken.NPC.get(id));
                double ver = Math.hypot(b.x - plek.x, b.z - plek.z) + PpKoortje.OP_PLEK - 0.38;   // (half a Blub: 0.9 x 0.85 / 2)
                helper.assertTrue(ver + 0.3 < arm + PpKoortje.EXTRA_REIK, id + " out of reach from the conductor's spot: " + ver);
            }
            // not on the spot yet: the choir waits (no beat, no glow), a click is still part of the game; the arm is longer already
            p.setPos(plek.x + 6, plek.y, plek.z);
            PpKoortje.begin(p);
            helper.assertTrue(p.getAttributeValue(Attributes.ENTITY_INTERACTION_RANGE) == arm + PpKoortje.EXTRA_REIK, "longer arm while playing");
            for (int t = 0; t < 200; t++) {
                PpKoortje.stapVoorTest(p, sl);
                helper.assertTrue(PpKoortje.nuNoot(p) < 0 && PpKoortje.gloeitVoorTest(p) < 0, "no beat before you stand on the spot");
            }
            helper.assertTrue(PpKoortje.bezig(p) && !PpKoortje.opPlekVoorTest(p) && PpKoortje.klik(p, koor.get(0)), "the choir waits");
            for (int t = 0; t < PpKoortje.WACHT_MAX && PpKoortje.bezig(p); t++) {
                PpKoortje.stapVoorTest(p, sl);
            }
            helper.assertTrue(!PpKoortje.bezig(p) && p.getAttributeValue(Attributes.ENTITY_INTERACTION_RANGE) == arm, "it gives up, the arm is normal again");
            // on the spot; nobody clicks: not done, and every beat its own Blub glows
            p.setPos(plek.x + 0.4, plek.y, plek.z - 0.3);
            PpKoortje.begin(p);
            int beats = 0;
            for (int t = 0; t < 1000 && PpKoortje.bezig(p); t++) {
                PpKoortje.stapVoorTest(p, sl);
                int noot = PpKoortje.nuNoot(p);
                if (noot >= 0) {
                    helper.assertTrue(PpKoortje.gloeitVoorTest(p) == noot, "on the beat its Blub glows: " + noot + " vs " + PpKoortje.gloeitVoorTest(p));
                    beats++;
                }
            }
            helper.assertTrue(beats == PpKoortje.MAAT, "all beats came by: " + beats);
            helper.assertTrue(!PpKoortje.bezig(p) && !PpHaken.meldGedaan(p, "koortje_klaar"), "silence does not count");
            helper.assertTrue(p.getAttributeValue(Attributes.ENTITY_INTERACTION_RANGE) == arm, "the arm is normal after the song");
            // every beat right: 32 points, done, and a quest that waits counts
            Quest q = Quests.van("pp_koortje");
            Questlog.neemAan(p, q);
            for (int keer = 0; keer < 2; keer++) {
                PpKoortje.begin(p);
                int raak = 0;
                for (int t = 0; t < 1000 && PpKoortje.bezig(p); t++) {
                    PpKoortje.stapVoorTest(p, sl);
                    int noot = PpKoortje.nuNoot(p);
                    if (noot >= 0) {
                        QuestMotor.klik(p, koor.get(noot));   // (through the real click)
                        helper.assertTrue(PpKoortje.gloeitVoorTest(p) < 0, "tapped: it stops glowing");
                        raak++;
                    }
                }
                helper.assertTrue(raak == PpKoortje.MAAT && !PpKoortje.bezig(p), "played to the end: " + raak);
                helper.assertTrue(PpHaken.meldGedaan(p, "koortje_klaar") && Questlog.allesKlaar(p, q), "done once is done");
            }
            helper.assertTrue(PpKoortje.sterren(PpKoortje.MAX) == 3 && PpKoortje.sterren(PpKoortje.GENOEG) == 1 && PpKoortje.sterren(PpKoortje.GENOEG - 1) == 0, "stars");
            PpKoortje.begin(p);
            PpHaken.wis(p);
            helper.assertTrue(!PpKoortje.bezig(p) && p.getAttributeValue(Attributes.ENTITY_INTERACTION_RANGE) == arm, "a reset stops it, arm and all");
        } finally {
            schoon(p);
        }
        helper.succeed();
    }

    /** Resting: full Vads, a little speed for 5 minutes, gone afterwards; the extra choices at the bath and the hammocks. */
    @GuhTest(template = "empty", batch = B)
    public static void uitrusten(GameTestHelper helper) {
        ServerPlayer p = speler(helper);
        try {
            double voor = p.getAttributeValue(Attributes.MOVEMENT_SPEED);
            Quest q = Quests.van("pp_hangmat");
            Questlog.neemAan(p, q);
            Spelers.data(p).vads = 1;
            QuestMotor.doeActie(p, "pp_rust", null);
            double na = p.getAttributeValue(Attributes.MOVEMENT_SPEED);
            helper.assertTrue(PpHaken.uitgerust(p) && na > voor * 1.04 && na < voor * 1.12, "a little faster: " + voor + " -> " + na);
            helper.assertTrue(Spelers.data(p).vads >= Spelers.maxVads(p) - 0.01 && Questlog.allesKlaar(p, q), "rested, and the quest counts");
            PpHaken.rust(p, "bad");
            helper.assertTrue(Math.abs(p.getAttributeValue(Attributes.MOVEMENT_SPEED) - na) < 1e-6, "resting twice does not stack");
            helper.assertTrue(PpHaken.RUST_TICKS <= 20 * 600, "short");
            PpHaken.rustAf(p, p.level().getGameTime() + PpHaken.RUST_TICKS + 1);
            helper.assertTrue(!PpHaken.uitgerust(p) && Math.abs(p.getAttributeValue(Attributes.MOVEMENT_SPEED) - voor) < 1e-6, "over");
            for (String n : List.of("pp_badmeester", "pp_vakantieguh", "pp_zangmeester")) {
                helper.assertTrue(QuestMotor.EXTRA.get(n) != null && !QuestMotor.EXTRA.get(n).isEmpty(), "choice at " + n);
            }
        } finally {
            schoon(p);
        }
        helper.succeed();
    }

    /** Open: a survival player walks in (no level, no quest); closed: pushed out. No zone gate, no hostile creatures. */
    @GuhTest(template = "empty", batch = B)
    public static void openEnDicht(GameTestHelper helper) {
        ServerPlayer p = speler(helper);
        ServerLevel sl = helper.getLevel();
        boolean ops = GrauweNevel.opsVrij;
        ZonePoort.TEST_STRENG = true;
        try {
            p.setGameMode(GameType.SURVIVAL);
            GrauweNevel.opsVrij = false;
            ZonePoort.zetHoogste(p, 1);
            helper.assertTrue(GrauweNevel.PARADIJS_OPEN, "open");
            int[][] plekken = {{4405, -1399}, {4500, -1399}, {4600, -1399}, {4950, -1380}, {4800, -1432}, {5160, -1270}, {4950, -1250}};
            for (int[] v : plekken) {
                op(p, new BlockPos(v[0], 67, v[1]), () -> {
                    GrauweNevel.paradijsOpen = true;
                    helper.assertTrue(!Barrieres.controleer(sl, p, 24), "free at " + v[0] + "," + v[1]);
                    helper.assertTrue(!ZonePoort.controleer(sl, p, 10), "no zone gate at " + v[0] + "," + v[1]);
                });
            }
            Barrieres.zetLaatstVrij(p, null);
            for (Map.Entry<String, BlockPos> e : PpLevenPlekken.POI.entrySet()) {
                BlockPos b = e.getValue();
                GrauweNevel.paradijsOpen = true;
                helper.assertTrue(Barrieres.vrij(b.getX() + 0.5, b.getY(), b.getZ() + 0.5), e.getKey() + " is free ground " + b.toShortString());
                GrauweNevel.paradijsOpen = false;
                helper.assertTrue(!Barrieres.vrij(b.getX() + 0.5, b.getY(), b.getZ() + 0.5), e.getKey() + " is closed when closed");
            }
            GrauweNevel.paradijsOpen = true;
            // coming back: a spot in the basin is a fine return spot
            helper.assertTrue(nl.juiced.guhs.feature.vadsrijk.wereld.Terugkeer.uitgangVoor(4950, 67, -1300, false) != null, "remembered on leaving");
            helper.assertTrue(PpHaken.vijandig(EntityType.ZOMBIE.create(sl, EntitySpawnReason.COMMAND)) && !PpHaken.vijandig(EntityType.COW.create(sl, EntitySpawnReason.COMMAND)),
                    "hostile or not");
            helper.assertTrue(PpGebied.kom(4950, -1380) && PpGebied.kom(4714, -1500) && !PpGebied.kom(4500, -1399) && !PpGebied.kom(3840, -1866), "the basin");
        } finally {
            ZonePoort.TEST_STRENG = false;
            GrauweNevel.opsVrij = ops;
            schoon(p);
        }
        helper.succeed();
    }
}
