package nl.juiced.guhs.feature.vadsrijk.zone9.verhaal;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.locale.Language;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;
import nl.juiced.guhs.feature.vadsrijk.npc.NpcApi;
import nl.juiced.guhs.feature.vadsrijk.npc.NpcDef;
import nl.juiced.guhs.feature.vadsrijk.npc.Npcs;
import nl.juiced.guhs.feature.vadsrijk.npc.Quest;
import nl.juiced.guhs.feature.vadsrijk.npc.QuestMotor;
import nl.juiced.guhs.feature.vadsrijk.npc.QuestPlek;
import nl.juiced.guhs.feature.vadsrijk.npc.Questlog;
import nl.juiced.guhs.feature.vadsrijk.npc.Quests;
import nl.juiced.guhs.feature.vadsrijk.npc.RijkGuh;
import nl.juiced.guhs.feature.vadsrijk.voltooiing.Voltooiing;
import nl.juiced.guhs.feature.vadsrijk.zone9.Z9Ids;
import nl.juiced.guhs.feature.vadsrijk.zone9.Z9Stand;
import nl.juiced.guhs.feature.vadsrijk.zone9.wereld.Z9WereldPlekken;
import nl.juiced.guhs.feature.vadsrijk.zonepoort.ZonePoort;
import nl.juiced.guhs.feature.vadsrijk.zonepoort.ZonePoortConfig;
import nl.juiced.guhs.feature.verhaal.Praat;
import nl.juiced.guhs.gametest.GuhMockPlayer;
import nl.juiced.guhs.gametest.GuhTest;

/**
 * Zone 9's story: every step has a who and a where; the whole zone through its real hooks with NONE of the other zone-9 slices (the wolf is the real one); talk steps
 * in order; the thirteen closing lines, the dog-ear and the Voorleesboek; the hidden Doornguhsje; the strips; the book page to 100 %; what
 * you see survives logging out. Run: {@code runGameTestServer -Pgt=Z9Verhaal}.
 */
public class Z9VerhaalGameTests {
    private static final String B = "z9_verhaal";
    /** The actions of the other zone-9 slices (taken away for the stand-in tests). */
    private static final List<String> ANDEREN = List.of(Z9Ids.ACTIE_SPEL, Z9Ids.ACTIE_RIJDIER, Z9Ids.ACTIE_HUISDIER);

    private static List<Quest> z9() {
        return Z9Ids.QUESTS.stream().map(Quests::van).toList();
    }

    private static ServerPlayer speler(GameTestHelper helper) {
        ServerPlayer p = GuhMockPlayer.of(helper);
        Questlog.wisAlles(p);
        Z9VerhaalRegistry.vergeet(p);
        ZonePoortConfig.TEST = 9;
        ZonePoort.TEST_STRENG = true;   // (a closed zone is closed for the mock player too)
        p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        ZonePoort.zetHoogste(p, 6);   // (he set foot on the continent)
        Voltooiing.ververs();
        return p;
    }

    private static void klaar(ServerPlayer p) {
        ZonePoortConfig.TEST = null;
        ZonePoort.TEST_STRENG = false;
        Voltooiing.ververs();
        Z9VerhaalRegistry.vergeet(p);
        Questlog.wisAlles(p);
        Praat.vergeet(p);
        QuestMotor.vergeet(p);
        Spelers.data(p).extra.remove("economie");
        Spelers.data(p).extra.remove("zonepoort");
        ZonePoort.vergeetCache(p.getUUID());
        Spelers.zetLevel(p, 1);
        p.getInventory().clearContent();
    }

    private static Map<String, java.util.function.BiConsumer<ServerPlayer, String>> zonderAnderen() {
        Map<String, java.util.function.BiConsumer<ServerPlayer, String>> weg = new HashMap<>();
        for (String a : ANDEREN) {
            var x = QuestMotor.ACTIES.remove(a);
            if (x != null) {
                weg.put(a, x);
            }
        }
        return weg;
    }

    @GuhTest(template = "empty", batch = B)
    public static void elkeStapWieEnWaar(GameTestHelper helper) {
        Language t = Language.getInstance();
        List<String> fout = new ArrayList<>();
        List<Quest> z9 = z9();
        eis(fout, "32 quests", z9.size() == 32 && z9.stream().allMatch(java.util.Objects::nonNull) && z9.stream().noneMatch(Quest::hoofd));
        eis(fout, "xp 81600", z9.stream().mapToLong(q -> q.beloning().xp()).sum() == 81600);
        eis(fout, "at least 66 people: " + Z9VerhaalPlekken.NPC.size(), Z9VerhaalPlekken.NPC.size() >= 66);
        for (String id : Z9VerhaalPlekken.NPC.keySet()) {
            NpcDef d = Npcs.van(id);
            eis(fout, "NPC " + id + " registered", d != null && d.plek() != null);
            if (d == null) {
                continue;
            }
            eis(fout, "NPC " + id + ": name + where + lines", t.has(d.naamKey()) && t.has("vadsrijk.npc.plek.npc." + id) && t.has("vadsrijk.npc.praat." + id + ".3"));
            BlockPos b = d.plek();
            eis(fout, "NPC " + id + " stands in zone 9: " + b, Z9VerhaalPlekken.zone9(b.getX(), b.getY(), b.getZ()));
        }
        for (String id : Z9Zicht.ids()) {
            eis(fout, id + " can be hidden per player", Npcs.van(id) != null && Npcs.type(id) != nl.juiced.guhs.feature.vadsrijk.npc.NpcRegistry.GUH.get());
        }
        for (Quest q : z9) {
            for (String wie : List.of(q.gever(), q.inleveren())) {
                eis(fout, q.id() + ": who (" + wie + ")", Npcs.van(wie) != null);
            }
            eis(fout, q.id() + ": texts", t.has(q.titelKey()) && t.has(q.tekstKey()) && t.has(q.sleutel() + ".bezig") && !q.aanbod().isEmpty() && !q.klaar().isEmpty());
            eis(fout, q.id() + ": advised level 79-86, is " + q.lv(), q.lv() >= 79 && q.lv() <= 86);
            eis(fout, q.id() + ": na " + q.na(), q.na().stream().allMatch(n -> n.equals(Z9Ids.NA) || Z9Ids.QUESTS.contains(n)));
            for (int i = 0; i < q.aanbod().size(); i++) {
                eis(fout, q.id() + " offer " + i, t.has(q.sleutel() + ".aanbod." + i));
            }
            for (int i = 0; i < q.klaar().size(); i++) {
                eis(fout, q.id() + " end " + i, t.has(q.sleutel() + ".klaar." + i));
            }
            for (int i = 0; i < q.doelen().size(); i++) {
                Quest.Doel d = q.doelen().get(i);
                eis(fout, q.id() + " step " + i + ": what", t.has(q.doelKey(i)));
                BlockPos b = QuestPlek.pos(helper.getLevel(), d.plek());
                eis(fout, q.id() + " step " + i + ": a target (" + d.plek() + ")", b != null);
                eis(fout, q.id() + " step " + i + ": where text " + QuestPlek.tekstKey(d.plek()), t.has(QuestPlek.tekstKey(d.plek())));
                eis(fout, q.id() + " never asks a level", d.type() != Quest.Doel.Type.LEVEL);
                if (d.type() == Quest.Doel.Type.VERZAMEL) {
                    eis(fout, q.id() + ": item " + d.doel(), Questlog.item(d.doel()) != Items.AIR);
                }
                // a hunt (also for something the creatures carry) is never sent into a tale's circle or the town
                if (b != null && (d.type() == Quest.Doel.Type.OPVROLIJK || d.type() == Quest.Doel.Type.VERZAMEL && d.kans() > 0)) {
                    Z9WereldPlekken.Gebied g = Z9WereldPlekken.gebied(b.getX(), b.getZ());
                    eis(fout, q.id() + " step " + i + ": hunting ground " + d.plek() + " at " + b + " is " + (g == null ? "-" : g.id()),
                            g != null && ("gebied:" + g.id()).equals(d.plek()) && !g.veilig() && Z9WereldPlekken.sprookje(b.getX(), b.getZ(), 8) == null
                                    && !Z9WereldPlekken.veilig(b.getX(), b.getZ()));
                }
                // what you find during a quest, too: the creatures' ones are the only ones with a chance
                if (d.type() == Quest.Doel.Type.MELD) {
                    eis(fout, q.id() + ": meld " + d.doel(), d.doel().startsWith("z9:") && Z9Ids.MELDINGEN.contains(d.doel().substring(3))
                            || d.doel().startsWith("z9spel:") && Z9Ids.SPELMELDINGEN.contains(d.doel().substring(7)));
                }
            }
        }
        for (String id : Z9Ids.SCENES) {
            Z9Verhaal.Def d = Z9Verhaal.SCENES.get(id);
            eis(fout, "scene " + id, d != null);
            for (int i = 0; d != null && i < d.regels(); i++) {
                eis(fout, "scene " + id + " line " + i, t.has(Z9Verhaal.regelKey(id, i)));
            }
            eis(fout, "scene " + id + ": title only with a camera", d == null || d.camera().isEmpty() || t.has(Z9Verhaal.Z + "scene." + id + ".titel"));
        }
        eis(fout, "a camera only for ezelsoor and optocht", Z9Verhaal.SCENES.entrySet().stream().filter(e -> !e.getValue().camera().isEmpty()).map(Map.Entry::getKey)
                .sorted().toList().equals(List.of("ezelsoor", "optocht")));
        for (Map.Entry<String, Integer> e : Z9Ids.TELLERS.entrySet()) {
            int n = e.getKey().equals("z9_strook") ? Z9VerhaalPlekken.STROOK.size() : Z9VerhaalPlekken.VONDST.getOrDefault(e.getKey(), Map.of()).size();
            eis(fout, e.getKey() + ": " + n + " spots", n == e.getValue());
        }
        for (String k : Z9VerhaalPlekken.VONDST.keySet()) {
            eis(fout, k + ": its quest exists", Quests.van(Z9VerhaalPlekken.VONDST_QUEST.get(k)) != null);
        }
        eis(fout, "secrets, letters, lookouts, campfires", Z9VerhaalPlekken.SCHAT.size() == 3 && Z9VerhaalPlekken.BRIEF.size() == 2 && Z9VerhaalPlekken.UITKIJK_IDS.size() == 4
                && Z9VerhaalPlekken.KAMPVUREN.size() == 4 && Set.copyOf(Z9VerhaalPlekken.KAMPVUREN).size() == 4);
        for (String g : Z9Gids.PAGINAS) {
            eis(fout, "gids " + g, t.has("vadsrijk.npc.gids." + g + ".titel") && t.has("vadsrijk.npc.gids." + g + ".tekst"));
        }
        eis(fout, "her page only once you found her", !Z9Gids.zichtbaar("z9_doornguhsje", "z9_vl1_gered") && Z9Gids.zichtbaar("z9_doornguhsje", "z9_do1_zzz")
                && !Z9Gids.zichtbaar("z9_boek", "z8_hq01"));
        for (int i = 0; i < 10; i++) {
            eis(fout, "gossip " + i, t.has("vadsrijk.stadsleven.roddel.z9." + i));
        }
        af(helper, fout);
    }

    /** No name twice with another NPC; the secrets of the zone stand nowhere else. */
    @GuhTest(template = "empty", batch = B)
    public static void namenEnGeheimen(GameTestHelper helper) {
        Language t = Language.getInstance();
        List<String> fout = new ArrayList<>();
        Map<String, String> namen = new HashMap<>();
        for (NpcDef d : Npcs.alle()) {
            if (!d.id().startsWith("z9_")) {
                namen.put(t.getOrDefault(d.naamKey()), d.id());
            }
        }
        for (String id : Z9VerhaalPlekken.NPC.keySet()) {
            String n = t.getOrDefault("vadsrijk.npc.naam." + id);
            eis(fout, id + ": the name " + n + " is also " + namen.get(n), !namen.containsKey(n));
        }
        java.util.regex.Pattern woord = java.util.regex.Pattern.compile("(?i)\\bvadsig"), knip = java.util.regex.Pattern.compile("(?i)knip|schaar");
        t.getLanguageData().forEach((k, v) -> {
            if (!k.contains("z9verhaal") && !k.matches("vadsrijk\\.npc\\.[a-z]+\\.(npc\\.)?z9_.*")) {
                return;
            }
            eis(fout, "the word under the dog-ear in " + k, k.startsWith(Z9Verhaal.Z + "scene.ezelsoor.") || !woord.matcher(v).find());
            eis(fout, "who did it in " + k, k.startsWith(Z9Verhaal.Z + "brief.") || k.startsWith("vadsrijk.npc.q.z9_gu2_geven.") || !knip.matcher(v).find());
        });
        af(helper, fout);
    }

    /** All 32 quests through their real hooks, with none of the other zone-9 slices (the wolf is the real one, only the creatures are counted by hand). */
    @GuhTest(template = "empty", batch = B, timeoutTicks = 1200)
    public static void allesZonderAndereSlices(GameTestHelper helper) {
        ServerPlayer p = speler(helper);
        var weg = zonderAnderen();
        try {
            Z9VerhaalRegistry.klaarzetten(p, 60);   // (straight from Hoogvads)
            List<Quest> open = new ArrayList<>(z9());
            int x = 0;
            for (int ronde = 0; ronde < 8 && !open.isEmpty(); ronde++) {
                for (Quest q : List.copyOf(open)) {
                    if (!q.na().stream().allMatch(n -> Questlog.klaar(p, n))) {
                        continue;
                    }
                    helper.assertTrue(Questlog.beschikbaar(p, q), q.id() + " may be taken");
                    Praat.vergeet(p);
                    RijkGuh g = guh(helper, q.gever(), x++);
                    for (int i = 0; i < 8 && Questlog.status(p, q.id()) == 0; i++) {   // (an NPC with more to offer gives one at a time)
                        QuestMotor.klik(p, g);
                        QuestMotor.kiesVoorTest(p, QuestMotor.AANNEMEN_OPTIE);
                        QuestMotor.afronden(p);
                    }
                    g.discard();
                    helper.assertTrue(Questlog.actief(p, q.id()), q.id() + " taken from " + q.gever());
                    for (int i = 0; i < q.doelen().size(); i++) {
                        Quest.Doel d = q.doelen().get(i);
                        if (Questlog.doelKlaar(p, q, i) || d.type() == Quest.Doel.Type.PRAAT && d.doel().equals(q.inleveren()) && i == q.doelen().size() - 1) {
                            continue;
                        }
                        doe(helper, p, q, d, x++);
                        helper.assertTrue(Questlog.doelKlaar(p, q, i), q.id() + " step " + i + " (" + d.type() + " " + d.doel() + ") counted");
                    }
                    Praat.vergeet(p);
                    RijkGuh inl = guh(helper, q.inleveren(), x++);
                    QuestMotor.klik(p, inl);
                    helper.assertTrue(Questlog.klaar(p, q.id()), q.id() + " handed in at " + q.inleveren());
                    QuestMotor.afronden(p);
                    Praat.vergeet(p);
                    Z9Verhaal.spoel(p);
                    inl.discard();
                    p.getInventory().clearContent();
                    open.remove(q);
                    for (String s : Z9Ids.SPROOKJES) {
                        helper.assertTrue(Z9Stand.slot(p, s) == Questlog.klaar(p, Z9Ids.LAATSTE.get(s)), "after " + q.id() + ": closing line " + s);
                    }
                }
            }
            helper.assertTrue(open.isEmpty(), "left: " + open.stream().map(Quest::id).toList());
            helper.assertTrue(Z9Stand.alle(p) && Z9Stand.ezelsoor(p), "thirteen closing lines, the dog-ear is open");
        } finally {
            QuestMotor.ACTIES.putAll(weg);
            klaar(p);
        }
        helper.succeed();
    }

    /** Every first quest of a tale is open at once from Hoogvads; only the second waits for the first; the Voorleesboek for all thirteen. */
    @GuhTest(template = "empty", batch = B)
    public static void losVanElkaar(GameTestHelper helper) {
        ServerPlayer p = speler(helper);
        try {
            Z9VerhaalRegistry.klaarzetten(p, 60);
            long vrij = z9().stream().filter(q -> Questlog.beschikbaar(p, q)).count();
            helper.assertTrue(vrij == 13, "thirteen first quests at level 60: " + vrij);
            Quest boek = Quests.van("z9_rq_voorlees");
            List<String> laatste = new ArrayList<>(Z9Ids.LAATSTE.values());
            for (int i = 0; i < laatste.size(); i++) {
                helper.assertTrue(!Questlog.beschikbaar(p, boek), "not yet with " + i);
                klaarQuest(p, laatste.get(i));
            }
            helper.assertTrue(Questlog.beschikbaar(p, boek), "with all thirteen");
        } finally {
            klaar(p);
        }
        helper.succeed();
    }

    /** Talk steps in their order; the giver you talk to in the middle shows his own lines; no soft-lock. */
    @GuhTest(template = "empty", batch = B)
    public static void praatStappenOpVolgorde(GameTestHelper helper) {
        ServerPlayer p = speler(helper);
        try {
            Z9VerhaalRegistry.klaarzetten(p, 60);
            Quest q = Quests.van("z9_vl1_gered");
            Questlog.neemAan(p, q);
            klik(helper, p, "z9_vlechtje", 0);
            klik(helper, p, "z9_optijd", 1);
            helper.assertTrue(!Questlog.doelKlaar(p, q, 1) && !Questlog.doelKlaar(p, q, 2), "nobody counts before the climb");
            op(helper, p, Z9VerhaalPlekken.poi("z9_toren_kamer"));
            klik(helper, p, "z9_optijd", 2);
            helper.assertTrue(Questlog.doelKlaar(p, q, 0) && !Questlog.doelKlaar(p, q, 2), "not before Vlechtje");
            klik(helper, p, "z9_vlechtje", 3);
            helper.assertTrue(Questlog.doelKlaar(p, q, 1) && Questlog.actief(p, q.id()), "Vlechtje in the middle");
            klik(helper, p, "z9_vlechtje", 4);
            helper.assertTrue(Questlog.actief(p, q.id()), "again: not handed in yet");
            klik(helper, p, "z9_optijd", 5);
            klik(helper, p, "z9_vlechtje", 6);
            helper.assertTrue(Questlog.klaar(p, q.id()), "and then the hand-in");
            Quest b = Quests.van("z9_bi1_huizen");
            Questlog.neemAan(p, b);
            klik(helper, p, "z9_peperkoek", 7);
            helper.assertTrue(Questlog.doelKlaar(p, b, 1) && !Questlog.doelKlaar(p, b, 0), "the bigguhs in any order");
            Quest k = Quests.van("z9_rq_koets");
            Z9VerhaalRegistry.naar(p, k);
            Z9Verhaal.spoel(p);
            klik(helper, p, "z9_poef", 8);
            helper.assertTrue(!Questlog.doelKlaar(p, k, 1) && !Questlog.doelKlaar(p, k, 3), "Poef waits for the wheels");
            Questlog.geef(p, new ItemStack(Z9VerhaalRegistry.item("kaaswiel"), 4));
            klik(helper, p, "z9_poef", 9);
            helper.assertTrue(Questlog.doelKlaar(p, k, 1) && !Questlog.doelKlaar(p, k, 3), "the first talk only");
            op(helper, p, Z9VerhaalPlekken.poi("z9_boekenlegger"));
            klik(helper, p, "z9_poef", 10);
            helper.assertTrue(Questlog.klaar(p, k.id()), "after the test ride");
        } finally {
            klaar(p);
        }
        helper.succeed();
    }

    /** Doornguhsje: no offer, no marker, not named anywhere before you found her; a click on the sleeping Geeuw starts it. */
    @GuhTest(template = "empty", batch = B)
    public static void doornguhsjeIsVerborgen(GameTestHelper helper) {
        ServerPlayer p = speler(helper);
        try {
            Z9VerhaalRegistry.klaarzetten(p, 60);
            Quest q = Quests.van(Z9Haken.DO1);
            helper.assertTrue(q.auto(), "never offered");
            for (var c : Z9Boek.bouw()) {
                for (var d : c.dingen()) {
                    if (d.id().contains("doorn") || d.id().startsWith("z9_do") || d.id().equals("z9_spel_dutje")) {
                        helper.assertTrue(d.geheim() && d.plek() == null && d.hintKey().equals(Z9Verhaal.Z + "geheim.doorn.hint"), c.id() + "/" + d.id() + ": ??? : Zzz");
                    }
                }
            }
            helper.assertTrue(Z9VerhaalRegistry.wegwijzerRegels(p).stream().noneMatch(r -> r.tekstKey().endsWith(".doorn")), "Kantlijn does not know her");
            op(helper, p, Z9VerhaalPlekken.poi("z9_heg_1"));
            Z9Haken.kietel(p, 1, false);
            helper.assertTrue(!Z9Haken.gehad(p, "heg_1") && Questlog.status(p, q.id()) == 0, "the hedge stays shut");
            klik(helper, p, "z9_geeuw", 0);
            helper.assertTrue(Questlog.actief(p, q.id()) && Questlog.vlag(p, Z9Ids.VLAG_DOORN), "a click on Geeuw");
            helper.assertTrue(Z9VerhaalRegistry.wegwijzerRegels(p).stream().anyMatch(r -> r.tekstKey().endsWith(".doorn")), "now she is named");
            for (int i = 1; i <= 3; i++) {
                Z9Haken.vergeetBij(p);
                Z9Haken.kietel(p, i, false);
                Z9Haken.vergeetBij(p);
                Z9Haken.kietel(p, i, false);
            }
            helper.assertTrue(Questlog.doelKlaar(p, q, 1), "three hedges, each counts once: " + Questlog.waarde(p, q, 1));
            helper.assertTrue(Z9WereldPlekken.plek("z9_doorn") != null && Z9Reizen.KAPITEINS.size() == 6 && nl.juiced.guhs.feature.vadsrijk.npc.ReiskaartIndeling.NAMEN.stream()
                    .noneMatch(n -> n.toString().contains("doorn")), "never on the travel map");
        } finally {
            klaar(p);
        }
        helper.succeed();
    }

    /** Per player: who sees whom, the closing line and its net, the strips, the letters. */
    @GuhTest(template = "empty", batch = B)
    public static void perSpeler(GameTestHelper helper) {
        ServerPlayer p = speler(helper);
        Language t = Language.getInstance();
        var weg = zonderAnderen();
        try {
            Z9VerhaalRegistry.klaarzetten(p, 60);
            helper.assertTrue(!Z9Zicht.ziet(p, "z9_wolf") && Z9Zicht.ziet(p, "z9_nogmeer") && !Z9Zicht.ziet(p, "z9_nogmeer_tuin") && !Z9Zicht.ziet(p, "z9_nogmeer_bezoek"), "at first");
            klaarQuest(p, "z9_bi2_wolf");
            Questlog.neemAan(p, Quests.van("z9_la2_markies"));
            helper.assertTrue(Z9Zicht.ziet(p, "z9_wolf") && Z9Zicht.ziet(p, "z9_nogmeer_bezoek"), "the wolf with his scarf, the king visiting");
            helper.assertTrue(Z9Haken.naRegels(p, "z9_vlechtje").isEmpty(), "no closing lines yet");
            klaarQuest(p, "z9_vl3_vlecht");
            klaarQuest(p, "z9_re2_raad");
            Z9Haken.langzaam(p);   // (the net: handed in, logged out before the scene)
            Z9Verhaal.spoel(p);
            Praat.vergeet(p);
            Z9Haken.langzaam(p);
            Z9Verhaal.spoel(p);
            helper.assertTrue(Z9Stand.slot(p, "toren") && Z9Stand.slot(p, "repel") && Z9Stand.aantal(p) == 2 && !Z9Stand.ezelsoor(p), "two closing lines: " + Z9Stand.aantal(p));
            helper.assertTrue(!Z9Haken.naRegels(p, "z9_vlechtje").isEmpty() && Z9Haken.naRegels(p, "z9_guhbin").isEmpty() && !Z9Zicht.ziet(p, "z9_nogmeer")
                    && Z9Zicht.ziet(p, "z9_nogmeer_tuin"), "the lines of after, and the king in the garden");
            // strips: the number of the sentence, once, all 32
            for (String k : Z9VerhaalPlekken.STROOK.keySet()) {
                op(helper, p, Z9VerhaalPlekken.STROOK.get(k));
                helper.assertTrue(Z9Stand.strook(p, Integer.parseInt(k)) && t.has(Z9Verhaal.Z + "strook." + k), "strip " + k + " found");
            }
            helper.assertTrue(Z9Stand.strookjes(p) == 32 && Questlog.map(p, Z9Haken.STROOK).size() == 32 && Z9Haken.gehad(p, "strookjes_alle"), "all strips");
            Z9Vondsten.leesVoor(p);
            Z9Stand.zetStrook(p, 5, false);
            Z9Vondsten.leesVoor(p);
            Z9Stand.zetStrook(p, 5, true);
            // letters
            Z9Verhaal.brief(p, "lezer");
            helper.assertTrue(!Z9Verhaal.heeftBrief(p, "lezer"), "the last letter waits for thirteen closing lines");
            Praat.vergeet(p);
            op(helper, p, Z9VerhaalPlekken.BRIEF.get("knip"));
            op(helper, p, Z9VerhaalPlekken.BRIEF.get("strook"));
            for (String s : Z9Ids.SPROOKJES) {
                Z9Verhaal.zetSlot(p, s);
            }
            klik(helper, p, "z9_voetnoot", 0);
            helper.assertTrue(Z9Ids.BRIEVEN.stream().allMatch(b -> Z9Verhaal.heeftBrief(p, b)), "three letters");
            Z9Haken.langzaam(p);
            Z9Verhaal.spoel(p);
            helper.assertTrue(Z9Stand.ezelsoor(p), "and the dog-ear by its net");
            // the same after logging out and in
            Map<String, Boolean> voor = new HashMap<>();
            Z9Zicht.ids().forEach(i -> voor.put(i, Z9Zicht.ziet(p, i)));
            var stand = Z9Stand.van(p);
            int boek = Voltooiing.tel(p, Voltooiing.zone("zone9")).klaar();
            CompoundTag npc = Questlog.data(p).copy(), eigen = Spelers.data(p).extra("z9verhaal").copy();
            Questlog.wisAlles(p);
            Spelers.data(p).extra.remove("z9verhaal");
            Z9Haken.uitgelogd(p);
            Z9Verhaal.vergeet(p);
            Spelers.data(p).extra.put("npc", npc);
            Spelers.data(p).extra.put("z9verhaal", eigen);
            voor.forEach((i, v) -> helper.assertTrue(Z9Zicht.ziet(p, i) == v, i + " the same after logging in"));
            helper.assertTrue(Z9Stand.van(p).equals(stand) && boek > 40 && Voltooiing.tel(p, Voltooiing.zone("zone9")).klaar() == boek, "the same picture, the book the same: " + boek);
        } finally {
            QuestMotor.ACTIES.putAll(weg);
            klaar(p);
        }
        helper.succeed();
    }

    /** With the games there: never counted at once, after three minutes near the spot a resident helps. And wrong answers never lock. */
    @GuhTest(template = "empty", batch = B)
    public static void nooitVast(GameTestHelper helper) {
        ServerPlayer p = speler(helper);
        boolean was = QuestMotor.ACTIES.containsKey(Z9Ids.ACTIE_SPEL);
        if (!was) {
            QuestMotor.ACTIES.put(Z9Ids.ACTIE_SPEL, (q, a) -> {
            });
        }
        try {
            Z9VerhaalRegistry.klaarzetten(p, 60);
            Quest q = Quests.van("z9_le1_koor");
            Questlog.neemAan(p, q);
            klik(helper, p, "z9_kwaak", 0);
            for (int i = 0; i < Z9Haken.HULP - 1; i++) {
                bij(helper, p, "z9_koor_spel");
            }
            helper.assertTrue(!Questlog.doelKlaar(p, q, 1), "not at once");
            bij(helper, p, "z9_koor_spel");
            helper.assertTrue(Questlog.doelKlaar(p, q, 1), "then somebody helps");
            Questlog.neemAan(p, Quests.van("z9_re2_raad"));
            Quest r = Quests.van("z9_re2_raad");
            for (int i = 0; i < 3; i++) {
                klik2(helper, p, "z9_repelguhtje", 1);
                Z9Keuze.kies(p, Z9Haken.RAAD_GOED[i]);   // (his real name: everybody jumps, try again)
                helper.assertTrue(Questlog.waarde(p, r, 0) == i && Z9Keuze.open(p), "the right name does not count, round " + i);
                Z9Keuze.kies(p, 3);
                helper.assertTrue(Questlog.waarde(p, r, 0) == i + 1, "a wrong one does, round " + i);
                Z9Keuze.vergeet(p);
            }
            // the parade: running drops the train, after three times the pages hold it
            Quest h = Quests.van("z9_gh2_optocht");
            Questlog.neemAan(p, h);
            for (int i = 0; i < 3; i++) {
                op(helper, p, Z9VerhaalPlekken.poi("z9_sleep_start"));
                p.setSprinting(true);
                op(helper, p, Z9VerhaalPlekken.poi("z9_sleep_start").offset(8, 0, 0));
                p.setSprinting(false);
                op(helper, p, Z9VerhaalPlekken.poi("z9_sleep_eind"));
                helper.assertTrue(!Questlog.doelKlaar(p, h, 0), "dropped " + (i + 1));
            }
            op(helper, p, Z9VerhaalPlekken.poi("z9_sleep_start"));
            p.setSprinting(true);
            op(helper, p, Z9VerhaalPlekken.poi("z9_sleep_eind"));
            p.setSprinting(false);
            helper.assertTrue(Questlog.doelKlaar(p, h, 0), "the pages hold it");
        } finally {
            if (!was) {
                QuestMotor.ACTIES.remove(Z9Ids.ACTIE_SPEL);
            }
            klaar(p);
        }
        helper.succeed();
    }

    /** Zone 8 about the book: the ferryman after your first closing line, the guard at once and after all of them; each once, never while zone 9 is closed. */
    @GuhTest(template = "empty", batch = B)
    public static void zone8PraatErover(GameTestHelper helper) {
        ServerPlayer p = speler(helper);
        Language t = Language.getInstance();
        try {
            ZonePoortConfig.TEST = 8;
            klik(helper, p, "z8_nergens", 0);
            helper.assertTrue(!Z9Haken.gehad(p, "extra_nergens"), "closed: nothing");
            ZonePoortConfig.TEST = 9;
            klik(helper, p, "z8_nergens", 1);
            klik(helper, p, "z8_veerman", 2);
            helper.assertTrue(Z9Haken.gehad(p, "extra_nergens") && !Z9Haken.gehad(p, "extra_veerman"), "open: the guard; the ferryman waits");
            Z9Ids.SPROOKJES.forEach(s -> Z9Stand.zetSlot(p, s, true));
            klik(helper, p, "z8_nergens", 3);
            klik(helper, p, "z8_veerman", 4);
            helper.assertTrue(Z9Haken.gehad(p, "extra_nergens.uit") && Z9Haken.gehad(p, "extra_veerman"), "both");
            for (String k : List.of("nergens", "nergens.uit", "veerman")) {
                helper.assertTrue(t.has(Z9Verhaal.Z + "extra." + k), k);
            }
        } finally {
            klaar(p);
        }
        helper.succeed();
    }

    /** The two pets come from the story: the bookworm with all 32 strips (also when its slice came later), the little pawn from sc2. And the robot wakes the wolf. */
    @GuhTest(template = "empty", batch = B)
    public static void huisdierenEnWolf(GameTestHelper helper) {
        ServerPlayer p = speler(helper);
        try {
            if (!QuestMotor.ACTIES.containsKey(Z9Ids.ACTIE_HUISDIER)) {
                helper.succeed();   // (without the wezens slice)
                return;
            }
            for (int k = 1; k <= 31; k++) {
                Z9Vondsten.vindStrook(p, k);
            }
            helper.assertTrue(!nl.juiced.guhs.feature.vadsrijk.huisdieren.Huisdieren.heeft(p, "boekenwurmpje"), "31 strips: not yet");
            Z9Vondsten.vindStrook(p, 32);
            helper.assertTrue(nl.juiced.guhs.feature.vadsrijk.huisdieren.Huisdieren.heeft(p, "boekenwurmpje"), "32 strips: the bookworm");
            QuestMotor.doeActie(p, Quests.van("z9_sc2_overkant").actieKlaar(), null);
            helper.assertTrue(nl.juiced.guhs.feature.vadsrijk.huisdieren.Huisdieren.heeft(p, "schaakpionnetje"), "sc2: the little pawn");
            Praat.vergeet(p);
            Z9Verhaal.spoel(p);
            var type = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getValue(net.minecraft.resources.Identifier.parse("guhs:vr_z9_baas_wolf"));
            var wolf = helper.spawn(type, new BlockPos(1, 1, 1));
            helper.assertTrue(Z9Haken.wekWolf(p, helper.getLevel()) >= 1, "the robot finds and wakes the wolf");
            wolf.discard();
        } finally {
            Spelers.data(p).extra.remove("huisdieren");
            klaar(p);
        }
        helper.succeed();
    }

    /** The page: every row has texts and can be done; done everything = nothing left; travel only once you walked there. */
    @GuhTest(template = "empty", batch = B)
    public static void boekTotHonderd(GameTestHelper helper) {
        ServerPlayer p = speler(helper);
        Language t = Language.getInstance();
        List<String> fout = new ArrayList<>();
        try {
            Voltooiing.ZoneBoek z = Voltooiing.zone("zone9");
            eis(fout, "the page and the title", z != null && t.has(z.naamKey()) && t.has("gui.guhs.titels.naam." + z.titelId()) && z.beloning() == 120000);
            Map<String, Integer> wil = Map.ofEntries(Map.entry("slotregels", 13), Map.entry("strookjes", 32), Map.entry("zij", 32), Map.entry("altijd", 13), Map.entry("baas", 1),
                    Map.entry("geheim", 5), Map.entry("schat", 3), Map.entry("brieven", 3), Map.entry("uitkijk", 4), Map.entry("kampvuur", 4));
            for (Map.Entry<String, Integer> e : wil.entrySet()) {
                eis(fout, e.getKey() + ": " + e.getValue() + " rows", Voltooiing.categorieen(z).stream().anyMatch(c -> c.id().equals(e.getKey()) && c.dingen().size() == e.getValue()));
            }
            for (Voltooiing.Categorie c : Voltooiing.categorieen(z)) {
                eis(fout, "category " + c.id(), t.has(c.naamKey()) && !c.dingen().isEmpty());
                for (Voltooiing.Ding d : c.dingen()) {
                    eis(fout, c.id() + "/" + d.id() + ": name " + d.naamKey(), t.has(d.naamKey()));
                    eis(fout, d.id() + ": hint " + d.hintKey(), d.hintKey().isEmpty() || t.has(d.hintKey()));
                }
            }
            eis(fout, "a new player has nothing: " + Voltooiing.tel(p, z).klaar(), Voltooiing.tel(p, z).klaar() == 0);
            eis(fout, "no travel yet", Z9Reizen.slot(p) != null && !Z9Reizen.magZien(p));
            op(helper, p, Z9WereldPlekken.BOEKENLEGGER);
            eis(fout, "been there: travel", Z9Reizen.slot(p) == null && QuestMotor.reisDoelen(p, "kapitein").contains("opengeslagen_boek"));
            op(helper, p, Z9VerhaalPlekken.poi("z9_noordlint"));
            eis(fout, "the noordlint", Z9Reizen.noordlint(p));
            Z9Ids.QUESTS.forEach(q -> klaarQuest(p, q));
            for (String s : Z9Ids.SPROOKJES) {
                Z9Stand.zetSlot(p, s, true);
            }
            for (int k = 1; k <= 32; k++) {
                Z9Stand.zetStrook(p, k, true);
            }
            Z9Stand.zetEzelsoor(p, true);
            Questlog.zetVlag(p, Z9Ids.VLAG_DOORN, true);
            for (String s : Z9Ids.SPELEN) {
                NpcApi.meld(p, Z9Ids.MELD_SPEL, s + ":gespeeld");
            }
            Z9VerhaalPlekken.SCHAT.values().forEach(b -> op(helper, p, b));
            Z9Ids.BRIEVEN.forEach(b -> Questlog.map(p, Z9Haken.BRIEVEN).putBoolean(b, true));
            Z9Vondsten.GEHEIMEN.forEach(g -> op(helper, p, Z9VerhaalPlekken.poi(g)));
            Z9VerhaalPlekken.UITKIJK_IDS.forEach(u -> op(helper, p, Z9VerhaalPlekken.poi(u)));
            for (Voltooiing.Categorie c : Voltooiing.categorieen(z)) {
                for (Voltooiing.Ding d : c.dingen()) {
                    if (!c.later() && !d.los() && !c.id().equals("kampvuur")) {   // (kern's campfires)
                        eis(fout, "cannot be done: " + c.id() + "/" + d.id(), d.staat().apply(p) == Voltooiing.Staat.KLAAR);
                    }
                }
            }
            ZonePoortConfig.TEST = 8;
            Voltooiing.ververs();
            eis(fout, "zone 9 closed: no travel", !Z9Reizen.magZien(p) && !Voltooiing.VERBORGEN.get("zone9").test(p));
        } finally {
            klaar(p);
        }
        af(helper, fout);
    }

    // ---- helpers ------------------------------------------------------------------------------------------------------------------

    private static void eis(List<String> fout, String wat, boolean ok) {
        if (!ok) {
            fout.add(wat);
        }
    }

    private static void af(GameTestHelper helper, List<String> fout) {
        helper.assertTrue(fout.isEmpty(), fout.size() + ": " + fout.subList(0, Math.min(25, fout.size())));
        helper.succeed();
    }

    private static void klaarQuest(ServerPlayer p, String id) {
        CompoundTag qs = Questlog.data(p).getCompoundOrEmpty("q").copy();
        CompoundTag t = new CompoundTag();
        t.putInt("s", Questlog.KLAAR);
        qs.put(id, t);
        Questlog.data(p).put("q", qs);
    }

    /** Completes one objective through the hook it really uses in game (the stand-ins for absent slices included). */
    private static void doe(GameTestHelper helper, ServerPlayer p, Quest q, Quest.Doel d, int x) {
        switch (d.type()) {
            case PRAAT -> klik(helper, p, d.doel(), x);
            case GEBIED -> op(helper, p, Z9VerhaalPlekken.poi(d.doel().substring(4)));
            case MELD -> meld(helper, p, d, x);
            case GEHEIM -> pak(helper, p, d.doel(), Z9VerhaalPlekken.VONDST.get(d.doel().substring(7)));
            case VERZAMEL -> {
                if (d.kans() == 0) {
                    pak(helper, p, d.doel(), Z9VerhaalPlekken.VONDST.get("z9_appel"));
                } else {
                    Questlog.geef(p, new ItemStack(Questlog.item(d.doel()), d.n()));   // (a drop)
                }
            }
            default -> Questlog.tel(p, d.type(), y -> y == d, d.n());   // (cheering up: kern's own hook)
        }
    }

    private static void meld(GameTestHelper helper, ServerPlayer p, Quest.Doel d, int x) {
        String m = d.doel().substring(d.doel().indexOf(':') + 1);
        switch (m) {
            case "handdoek" -> Z9Haken.BLUBS.forEach(b -> klik(helper, p, b, x));
            case "wolf" -> {   // (the real boss: standing on his field counts for nothing, cheering him up does)
                op(helper, p, Z9VerhaalPlekken.poi(d.plek().substring(4)));
                helper.assertTrue(Z9Haken.wil(p, d.doel()), "wolf: not by walking up to him");
                var w = nl.juiced.guhs.feature.vadsrijk.zone9.bazen.Z9WolfGameTests.zet(helper.getLevel(), p.position(), p);
                w.maakWakker(p);
                w.bijdragen().schade(p.getUUID(), 100);
                w.verslagen(p);
                w.discard();
            }
            case "wolf_soep" -> klik(helper, p, "z9_wolf", x);
            case "kikkerkus" -> {
                klik2(helper, p, "z9_kikkerblub", x);
                Z9Keuze.kies(p, 1);   // (not yet)
                helper.assertTrue(Z9Haken.wil(p, d.doel()), "no is no");
                klik2(helper, p, "z9_kikkerblub", x);
                Z9Keuze.losOp(p);
            }
            case "complimenten" -> {
                klik2(helper, p, "z9_spiegel", x);
                Z9Keuze.kies(p, 2);   // (wrong: he asks again)
                Z9Keuze.losOp(p);
            }
            case "raad" -> {
                klik2(helper, p, "z9_repelguhtje", x);
                Z9Keuze.losOp(p);
            }
            case "heg" -> {
                for (int i = 1; i <= 3; i++) {
                    p.setShiftKeyDown(true);
                    op(helper, p, Z9VerhaalPlekken.poi("z9_heg_" + i));
                    p.setShiftKeyDown(false);
                }
            }
            case "huis_wolf", "mandje" -> {
                for (int i = 1; i <= 3; i++) {
                    op(helper, p, Z9VerhaalPlekken.poi((m.equals("mandje") ? "z9_mandje_" : "z9_bouw_") + i));
                }
            }
            case "pakje" -> {
                for (int i = 1; i <= 3; i++) {
                    op(helper, p, Z9VerhaalPlekken.poi("z9_pakje_" + i));
                    op(helper, p, Z9VerhaalPlekken.poi("z9_pakje_af"));
                }
            }
            case "sleep" -> {
                op(helper, p, Z9VerhaalPlekken.poi("z9_sleep_start"));
                op(helper, p, Z9VerhaalPlekken.poi("z9_sleep_eind"));
            }
            case "voorlezen" -> Z9Haken.VOORLEES.forEach(v -> {
                op(helper, p, Z9VerhaalPlekken.poi(v));
                Z9Keuze.losOp(p);
            });
            default -> {
                op(helper, p, Z9VerhaalPlekken.poi(d.plek().substring(4)));
                Z9Keuze.losOp(p);
            }
        }
    }

    private static void klik(GameTestHelper helper, ServerPlayer p, String npc, int x) {
        klik2(helper, p, npc, x);
        QuestMotor.afronden(p);
        Praat.vergeet(p);
        Z9Verhaal.spoel(p);
    }

    /** A click whose question stays open. */
    private static void klik2(GameTestHelper helper, ServerPlayer p, String npc, int x) {
        Praat.vergeet(p);
        RijkGuh g = guh(helper, npc, x);
        QuestMotor.klik(p, g);
        g.discard();
    }

    /** Stands the player at b for one check of the zone-9 hooks, then back. */
    /** 1.11.6: a find is clicked (Vondsten.pak, next to it); what is still found by walking the old way. */
    private static void pak(GameTestHelper helper, ServerPlayer p, String doel, Map<String, BlockPos> plekken) {
        Vec3 was = p.position();
        for (Map.Entry<String, BlockPos> e : plekken.entrySet()) {
            p.setPos(Vec3.atBottomCenterOf(e.getValue()));
            nl.juiced.guhs.feature.vadsrijk.kern.scene.RijkScenes.vergeet(p);   // (no click during a scene: the robot does it all in one tick)
            if (!nl.juiced.guhs.feature.vadsrijk.vondst.Vondsten.pak(p, doel, e.getKey())) {
                op(helper, p, e.getValue());
            }
            Z9Verhaal.spoel(p);
            Praat.vergeet(p);
        }
        p.setPos(was.x, was.y, was.z);
    }

    private static void op(GameTestHelper helper, ServerPlayer p, BlockPos b) {
        Vec3 was = p.position();
        Praat.vergeet(p);
        Z9Keuze.vergeet(p);
        Z9Haken.vergeetBij(p);
        p.setPos(b.getX() + 0.5, b.getY(), b.getZ() + 0.5);
        Z9Haken.stap(p, helper.getLevel());
        if (!Z9Keuze.open(p)) {
            Praat.vergeet(p);
        }
        Z9Verhaal.spoel(p);
        p.setPos(was.x, was.y, was.z);
    }

    /** One check at a spot, the timers kept. */
    private static void bij(GameTestHelper helper, ServerPlayer p, String poi) {
        BlockPos b = Z9VerhaalPlekken.poi(poi);
        Vec3 was = p.position();
        p.setPos(b.getX() + 0.5, b.getY(), b.getZ() + 0.5);
        Z9Haken.verhaal(p, helper.getLevel());
        p.setPos(was.x, was.y, was.z);
    }

    private static RijkGuh guh(GameTestHelper helper, String id, int x) {
        RijkGuh g = helper.spawn(Npcs.type(id), new BlockPos(1 + x % 3, 1, 1 + (x / 3) % 3));
        g.stelIn(Npcs.van(id));
        return g;
    }
}
