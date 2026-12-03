package nl.juiced.guhs.feature.vadsrijk.zone8.verhaal;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.locale.Language;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.titels.Titels;
import nl.juiced.guhs.feature.vadsrijk.economie.Cosmetica;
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
import nl.juiced.guhs.feature.vadsrijk.voltooiing.NiemandslandBoek;
import nl.juiced.guhs.feature.vadsrijk.voltooiing.Voltooiing;
import nl.juiced.guhs.feature.vadsrijk.zone8.Z8Ids;
import nl.juiced.guhs.feature.vadsrijk.zone8.bazen.NachtSchaap;
import nl.juiced.guhs.feature.vadsrijk.zone8.bazen.Z8Baas;
import nl.juiced.guhs.feature.vadsrijk.zone8.bazen.Z8BazenGameTests;
import nl.juiced.guhs.feature.vadsrijk.zone8.bazen.Z8BazenRegistry;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.Lintjes;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.Potje;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.SpelSoort;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.Z8SpelKern;
import nl.juiced.guhs.feature.vadsrijk.zone8.wereld.Z8WereldPlekken;
import nl.juiced.guhs.feature.vadsrijk.zonepoort.ZonePoort;
import nl.juiced.guhs.feature.vadsrijk.zonepoort.ZonePoortConfig;
import nl.juiced.guhs.feature.verhaal.Praat;
import nl.juiced.guhs.gametest.GuhMockPlayer;
import nl.juiced.guhs.gametest.GuhTest;

/**
 * Zone 8's story: every step has a who and a where; the whole zone through its real hooks with NONE of the other zone-8 slices; talk
 * steps in order; nothing about the Das before the reveal; the hidden moles; the book page counts to 100 %; what you see survives
 * logging out; the outposts. Run: {@code runGameTestServer -Pgt=Z8Verhaal}.
 */
public class Z8VerhaalGameTests {
    private static final String B = "z8_verhaal";
    /** The actions of the other zone-8 slices (taken away for the stand-in tests). */
    private static final List<String> ANDEREN = List.of("z8_scene", "z8_baan", "z8_kerker", "z8_raid", "z8_rijdier", "z8_spel", "z8_wapen", "z8_huisdier");

    private static List<Quest> z8() {
        return Quests.alle().values().stream().filter(q -> q.id().startsWith("z8_")).toList();
    }

    private static ServerPlayer speler(GameTestHelper helper) {
        ServerPlayer p = GuhMockPlayer.of(helper);
        Questlog.wisAlles(p);
        Z8VerhaalRegistry.vergeet(p);
        Spelers.data(p).extra.remove("z8raid");
        ZonePoortConfig.TEST = 8;
        Voltooiing.ververs();
        return p;
    }

    private static void klaar(ServerPlayer p) {
        ZonePoortConfig.TEST = null;
        Voltooiing.ververs();
        Z8VerhaalRegistry.vergeet(p);
        Questlog.wisAlles(p);
        Praat.vergeet(p);
        QuestMotor.vergeet(p);
        Spelers.data(p).extra.remove("z8raid");
        Spelers.data(p).extra.remove(Lintjes.SLICE);
        Spelers.data(p).extra.remove(NachtSchaap.DATA);
        Spelers.zetLevel(p, 1);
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
        List<Quest> z8 = z8();
        helper.assertTrue(z8.size() == 43 && z8.stream().filter(Quest::hoofd).map(Quest::id).toList().equals(Z8Ids.HOOFD), "43 quests, 7 main in order: " + z8.size());
        helper.assertTrue(Z8VerhaalPlekken.NPC.size() >= 73, "at least 73 people: " + Z8VerhaalPlekken.NPC.size());
        for (String id : Z8VerhaalPlekken.NPC.keySet()) {
            NpcDef d = Npcs.van(id);
            helper.assertTrue(d != null && d.plek() != null, "NPC " + id + " is registered with a spot");
            helper.assertTrue(t.has(d.naamKey()) && t.has("vadsrijk.npc.plek.npc." + id) && t.has("vadsrijk.npc.praat." + id + ".3"), "NPC " + id + ": name + where + lines");
            BlockPos b = d.plek();
            helper.assertTrue(Z8VerhaalPlekken.hier(b.getX(), b.getY(), b.getZ()), "NPC " + id + " stands in zone 8 or the strip: " + b);
        }
        for (String id : Z8Zicht.ids()) {
            helper.assertTrue(Npcs.van(id) != null && Npcs.type(id) != nl.juiced.guhs.feature.vadsrijk.npc.NpcRegistry.GUH.get(), id + " can be hidden per player");
        }
        for (Quest q : z8) {
            for (String wie : List.of(q.gever(), q.inleveren())) {
                helper.assertTrue(Npcs.van(wie) != null, q.id() + ": who (" + wie + ")");
            }
            helper.assertTrue(t.has(q.titelKey()) && t.has(q.tekstKey()) && t.has(q.sleutel() + ".bezig"), q.id() + ": texts");
            helper.assertTrue(q.lv() >= 71 && q.lv() <= 80, q.id() + ": advised level 71-80, is " + q.lv());
            for (int i = 0; i < q.aanbod().size(); i++) {
                helper.assertTrue(t.has(q.sleutel() + ".aanbod." + i), q.id() + " offer " + i);
            }
            for (int i = 0; i < q.klaar().size(); i++) {
                helper.assertTrue(t.has(q.sleutel() + ".klaar." + i), q.id() + " end " + i);
            }
            for (int i = 0; i < q.doelen().size(); i++) {
                Quest.Doel d = q.doelen().get(i);
                helper.assertTrue(t.has(q.doelKey(i)), q.id() + " step " + i + ": what");
                helper.assertTrue(QuestPlek.pos(helper.getLevel(), d.plek()) != null, q.id() + " step " + i + ": a target (" + d.plek() + ")");
                helper.assertTrue(t.has(QuestPlek.tekstKey(d.plek())), q.id() + " step " + i + ": where text " + QuestPlek.tekstKey(d.plek()));
                helper.assertTrue(d.type() != Quest.Doel.Type.LEVEL, q.id() + " never asks a level");
                if (d.type() == Quest.Doel.Type.VERZAMEL) {
                    helper.assertTrue(Questlog.item(d.doel()) != Items.AIR, q.id() + ": item " + d.doel());
                }
                if (d.type() == Quest.Doel.Type.OPVROLIJK) {   // a hunt is never sent into a safe town
                    BlockPos b = QuestPlek.pos(helper.getLevel(), d.plek());
                    Z8WereldPlekken.Gebied g = Z8WereldPlekken.gebied(b.getX(), b.getZ());
                    helper.assertTrue(g != null && !g.stad(), q.id() + " step " + i + ": hunting ground, not a town: " + b + " " + g);
                }
            }
            for (Quest.Beloning.Ding d : q.beloning().items()) {
                helper.assertTrue(Questlog.item(d.item()) != Items.AIR, q.id() + ": reward " + d.item());
            }
        }
        for (Map.Entry<String, Z8Verhaal.Def> s : Z8Verhaal.SCENES.entrySet()) {
            helper.assertTrue(t.has(Z8Verhaal.Z + "na.scene." + s.getKey() + ".titel") && t.has(Z8Verhaal.Z + "na.scene." + s.getKey() + "." + (s.getValue().regels() - 1))
                    && !t.has(Z8Verhaal.Z + "na.scene." + s.getKey() + "." + s.getValue().regels()), "scene " + s.getKey() + ": its lines");
        }
        for (String id : Z8Ids.SCENES) {
            helper.assertTrue(Z8Verhaal.SCENES.containsKey(id), "a text version of scene " + id);
        }
        for (Map.Entry<String, Map<String, BlockPos>> e : Z8VerhaalPlekken.VONDST.entrySet()) {
            helper.assertTrue(Quests.van(Z8VerhaalPlekken.VONDST_QUEST.get(e.getKey())) != null, e.getKey() + ": its quest exists");
        }
        helper.assertTrue(Z8VerhaalPlekken.KNUFFEL.size() == 8 && Z8VerhaalPlekken.SCHAT.size() == 3 && Z8VerhaalPlekken.UITKIJK_IDS.size() == 5
                && Z8VerhaalPlekken.BRIEF.size() == 5 && Z8VerhaalPlekken.POSTEN.size() == 8 && Z8VerhaalPlekken.KAMPVUREN.size() == 5, "secrets, letters, outposts, campfires");
        for (String titel : Z8VerhaalRegistry.TITELS) {
            helper.assertTrue(Titels.van(titel) != null && t.has("gui.guhs.titels.naam." + titel) && t.has("gui.guhs.titels.hint." + titel), "title " + titel);
        }
        for (String g : Z8Gids.PAGINAS) {
            helper.assertTrue(t.has("vadsrijk.npc.gids." + g + ".titel") && t.has("vadsrijk.npc.gids." + g + ".tekst"), "gids " + g);
        }
        helper.assertTrue(!Z8Gids.zichtbaar("z8_burcht", "z8_hq04_finale") && Z8Gids.zichtbaar("z8_burcht", "z8_hq05_ronde_tafel") && !Z8Gids.zichtbaar("z8_mol", "z8_s05_acht_post"),
                "the last two pages wait for their moment");
        helper.succeed();
    }

    /**
     * All 43 quests through their real hooks, with the actions of the other zone-8 slices taken away (scenes, rides, dungeon, raid: our
     * stand-ins finish those steps). Field bosses are the real ones; only creatures, the games and the banner are counted by hand.
     */
    @GuhTest(template = "empty", batch = B, timeoutTicks = 1200)
    public static void allesZonderAndereSlices(GameTestHelper helper) {
        ServerPlayer p = speler(helper);
        var weg = zonderAnderen();
        try {
            Z8VerhaalRegistry.klaarzetten(p, 60);   // (straight from Hoogvads)
            List<Quest> open = new ArrayList<>(z8());
            int x = 0;
            for (int ronde = 0; ronde < 12 && !open.isEmpty(); ronde++) {
                for (Quest q : List.copyOf(open)) {
                    if (!q.na().stream().allMatch(n -> Questlog.klaar(p, n))) {
                        continue;
                    }
                    if (q.id().equals(Z8Haken.MOL1)) {
                        op(helper, p, Z8VerhaalPlekken.poi("z8_mol_deur"));
                        Z8Keuze.kies(p, 0);   // (ring the bell)
                    } else {
                        helper.assertTrue(Questlog.beschikbaar(p, q), q.id() + " is offered");
                        Praat.vergeet(p);
                        RijkGuh g = guh(helper, q.gever(), x++);
                        for (int i = 0; i < 8 && Questlog.status(p, q.id()) == 0; i++) {   // (an NPC with more to offer gives one at a time)
                            QuestMotor.klik(p, g);
                            QuestMotor.kiesVoorTest(p, QuestMotor.AANNEMEN_OPTIE);
                            QuestMotor.afronden(p);
                        }
                        g.discard();
                    }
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
                    Z8Verhaal.spoel(p);
                    inl.discard();
                    p.getInventory().clearContent();
                    open.remove(q);
                }
            }
            helper.assertTrue(open.isEmpty(), "left: " + open.stream().map(Quest::id).toList());
            for (String v : List.of(Z8Ids.VLAG_HERT, Z8Ids.VLAG_ZWAAN, Z8Ids.VLAG_BEER, Z8Ids.VLAG_ONTHULD, Z8Ids.VLAG_KLAAR, Z8Ids.VLAG_ELF, Z8Ids.VLAG_MOL, Z8Ids.VLAG_MOL_BOVEN)) {
                helper.assertTrue(Questlog.vlag(p, v), "flag " + v);
            }
            for (String titel : Z8VerhaalRegistry.TITELS) {
                helper.assertTrue(Cosmetica.heeftTitel(p, titel), "title " + titel);
            }
        } finally {
            QuestMotor.ACTIES.putAll(weg);
            Spelers.data(p).extra.remove("economie");
            klaar(p);
        }
        helper.succeed();
    }

    /** Uilke (hq01) and Bram (hq05) are talked to in the middle AND at the end: only the step whose turn it is counts. */
    @GuhTest(template = "empty", batch = B)
    public static void praatStappenOpVolgorde(GameTestHelper helper) {
        ServerPlayer p = speler(helper);
        try {
            Z8VerhaalRegistry.klaarzetten(p, 60);
            Quest q = Quests.van(Z8Ids.HQ01);
            Questlog.neemAan(p, q);
            klik(helper, p, "z8_uilke", 0);
            helper.assertTrue(!Questlog.doelKlaar(p, q, 3) && !Questlog.doelKlaar(p, q, 6), "Uilke does not count before the campfire");
            for (int i = 0; i < 3; i++) {
                Quest.Doel d = q.doelen().get(i);
                Questlog.tel(p, d.type(), y -> y == d, 1);
            }
            klik(helper, p, "z8_uilke", 1);
            helper.assertTrue(Questlog.doelKlaar(p, q, 3) && !Questlog.doelKlaar(p, q, 6) && Questlog.actief(p, q.id()), "the first talk only");
            klik(helper, p, "z8_uilke", 2);
            helper.assertTrue(!Questlog.doelKlaar(p, q, 6), "not the second one yet");
            for (int i = 4; i < 6; i++) {
                Quest.Doel d = q.doelen().get(i);
                Questlog.tel(p, d.type(), y -> y == d, 1);
            }
            klik(helper, p, "z8_uilke", 3);
            helper.assertTrue(Questlog.klaar(p, q.id()), "and then the hand-in");
            Quest t = Quests.van(Z8Ids.HQ05);
            Z8VerhaalRegistry.naar(p, t);
            klik(helper, p, "z8_odette", 4);
            klik(helper, p, "z8_bram", 5);
            helper.assertTrue(Questlog.doelKlaar(p, t, 0) && Questlog.doelKlaar(p, t, 1) && !Questlog.doelKlaar(p, t, 6), "the leaders in any order, Bram's last talk waits");
            klik(helper, p, "z8_bram", 6);
            helper.assertTrue(!Questlog.doelKlaar(p, t, 6) && Questlog.actief(p, t.id()), "Bram again: still not the last talk");
        } finally {
            klaar(p);
        }
        helper.succeed();
    }

    /** Nothing about the Das before the reveal: who you see, what the letters say, which letters there are; after it everything. */
    @GuhTest(template = "empty", batch = B)
    public static void geenBrieVoorDeOnthulling(GameTestHelper helper) {
        ServerPlayer p = speler(helper);
        Language t = Language.getInstance();
        try {
            helper.assertTrue(Z8Zicht.ziet(p, "z8_brie") && Z8Zicht.ziet(p, "z8_elf") && !Z8Zicht.ziet(p, "z8_brie_na") && !Z8Zicht.ziet(p, "z8_streng_na")
                    && !Z8Zicht.ziet(p, "z8_elf_na"), "before: the stiff knights");
            for (String id : List.of("hobby", "verslag", "bestelling")) {
                for (int i = 0; i < 3; i++) {
                    helper.assertTrue(!Z8Verhaal.briefKey(p, id, i).contains(".na.") && t.has(Z8Verhaal.briefKey(p, id, i)), "letter " + id + " without the name");
                }
            }
            Z8Verhaal.brief(p, "duim");
            Z8Verhaal.brief(p, "bluf");
            helper.assertTrue(Questlog.map(p, Z8Haken.BRIEVEN).isEmpty(), "the letters with his name cannot be found yet");
            NpcApi.meld(p, Z8Ids.MELD, "finale");
            helper.assertTrue(Questlog.vlag(p, Z8Ids.VLAG_ONTHULD) && !Z8Zicht.ziet(p, "z8_brie") && !Z8Zicht.ziet(p, "z8_streng") && !Z8Zicht.ziet(p, "z8_brie_na")
                    && Z8Zicht.ziet(p, "z8_elf_na"), "the finale: the helmet is off, he drove away, Nummer Elf leads the fourth team");
            helper.assertTrue(Z8Verhaal.briefKey(p, "hobby", 1).contains(".na."), "the letters in full now");
            Z8Verhaal.brief(p, "duim");
            helper.assertTrue(Questlog.map(p, Z8Haken.BRIEVEN).size() == 1, "the flat letter too");
            Questlog.neemAan(p, Quests.van(Z8Haken.S08));
            helper.assertTrue(Z8Zicht.ziet(p, "z8_elf") && !Z8Zicht.ziet(p, "z8_elf_na") && Z8Zicht.ziet(p, "z8_knecht_2"), "with soup for him he is behind the burcht");
            Spelers.data(p).extra("z8raid").putBoolean("clear", true);
            Z8Haken.langzaam(p);
            helper.assertTrue(Questlog.vlag(p, Z8Ids.VLAG_BRIE_OM) && Z8Zicht.ziet(p, "z8_brie_na") && Z8Zicht.ziet(p, "z8_streng_na"), "after the raid: at Uilke's, on a cushion");
            Z8Verhaal.brief(p, "bluf");
            Spelers.data(p).extra("z8verhaal").putInt("raidTijd", -Z8Haken.DRIE_DAGEN);
            klik(helper, p, "z8_hinkepoot", 0);
            helper.assertTrue(Questlog.map(p, Z8Haken.BRIEVEN).getBooleanOr("bluf", false) && Questlog.map(p, Z8Haken.BRIEVEN).getBooleanOr("goed", false),
                    "his draft on the table, and 3 days later the one word");
        } finally {
            klaar(p);
        }
        helper.succeed();
    }

    /** The hidden orde: no offer, no marker, not on the page before you found it; one secret in the book. */
    @GuhTest(template = "empty", batch = B)
    public static void deMolIsVerborgen(GameTestHelper helper) {
        ServerPlayer p = speler(helper);
        try {
            Z8VerhaalRegistry.klaarzetten(p, 60);
            Quest q = Quests.van(Z8Haken.MOL1);
            helper.assertTrue(q.auto(), "never offered");
            var boek = Z8Boek.bouw();
            helper.assertTrue(boek.stream().flatMap(c -> c.dingen().stream()).noneMatch(d -> d.id().startsWith("z8_mol") && !d.id().equals("z8_mol")), "no mole quests on the page");
            var rij = boek.stream().flatMap(c -> c.dingen().stream()).filter(d -> d.id().equals("z8_mol")).findFirst().orElseThrow();
            helper.assertTrue(rij.geheim() && rij.plek() == null && rij.staat().apply(p) == Voltooiing.Staat.NIETS, "??? : Onder de streep, without a spot");
            helper.assertTrue(QuestPlek.POI.get("z8_mol_deur") != null && Z8Gids.PAGINAS.contains("z8_mol"), "its spot is only used by the quest");
            op(helper, p, Z8VerhaalPlekken.poi("z8_mol_deur"));
            helper.assertTrue(Z8Keuze.open(p) && Questlog.status(p, q.id()) == 0, "the string with the sign asks");
            Z8Keuze.kies(p, 1);
            helper.assertTrue(Questlog.status(p, q.id()) == 0, "no is no");
            op(helper, p, Z8VerhaalPlekken.poi("z8_mol_deur"));
            Z8Keuze.kies(p, 0);
            helper.assertTrue(Questlog.actief(p, q.id()) && Questlog.doelKlaar(p, q, 0), "ting");
            op(helper, p, Z8VerhaalPlekken.poi("z8_mol_zaal"));
            helper.assertTrue(Questlog.vlag(p, Z8Ids.VLAG_MOL) && rij.staat().apply(p) == Voltooiing.Staat.BEZIG, "been inside");
        } finally {
            klaar(p);
        }
        helper.succeed();
    }

    /** The page: every row has texts and can be done; done everything = exactly 100 % (the no-man's-land part too). */
    @GuhTest(template = "empty", batch = B)
    public static void boekTotHonderd(GameTestHelper helper) {
        ServerPlayer p = speler(helper);
        Language t = Language.getInstance();
        try {
            Voltooiing.ZoneBoek z = Voltooiing.zone("zone8"), nl = Voltooiing.zone(NiemandslandBoek.id(8));
            helper.assertTrue(z != null && nl != null && t.has(z.naamKey()) && t.has("gui.guhs.titels.naam." + z.titelId()), "the two pages and the title");
            List<String> cats = Voltooiing.categorieen(z).stream().map(Voltooiing.Categorie::id).toList();
            helper.assertTrue(cats.containsAll(List.of("hoofd", "zij", "geheim", "knuffel", "posten", "toernooi", "baas", "uitkijk", "kampvuur", "gebieden")), "categories: " + cats);
            for (Voltooiing.ZoneBoek b : List.of(z, nl)) {
                for (Voltooiing.Categorie c : Voltooiing.categorieen(b)) {
                    helper.assertTrue(t.has(c.naamKey()) && !c.dingen().isEmpty(), b.id() + "/" + c.id());
                    for (Voltooiing.Ding d : c.dingen()) {
                        helper.assertTrue(t.has(d.naamKey()), b.id() + "/" + c.id() + "/" + d.id() + ": name " + d.naamKey());
                        helper.assertTrue(d.hintKey().isEmpty() || t.has(d.hintKey()), d.id() + ": hint " + d.hintKey());
                    }
                }
            }
            helper.assertTrue(new java.util.HashSet<>(cats).size() == cats.size(), "every category once: " + cats);
            List<String> dingen = Voltooiing.categorieen(z).stream().flatMap(c -> c.dingen().stream()).map(Voltooiing.Ding::id).toList();
            helper.assertTrue(new java.util.HashSet<>(dingen).size() == dingen.size(), "every thing counts once: " + dingen);
            helper.assertTrue(Voltooiing.tel(p, z).klaar() == 0, "a new player has nothing: " + Voltooiing.tel(p, z).klaar());
            for (Quest q : z8()) {
                klaarQuest(p, q.id());
            }
            Z8VerhaalPlekken.KNUFFEL.keySet().forEach(k -> Questlog.map(p, Z8Haken.KNUFFELS).putBoolean(k, true));
            Z8VerhaalPlekken.SCHAT.keySet().forEach(k -> Questlog.map(p, Z8Haken.SCHATTEN).putBoolean(k, true));
            for (String b : List.of("hobby", "verslag", "bestelling", "duim", "bluf", "goed")) {
                Questlog.map(p, Z8Haken.BRIEVEN).putBoolean(b, true);
            }
            Z8VerhaalPlekken.POSTEN.keySet().forEach(k -> op(helper, p, Z8WereldPlekken.plek(k)));
            op(helper, p, Z8WereldPlekken.plek("z8_nl_tapijtrust"));
            op(helper, p, Z8WereldPlekken.plek("z8_nl_schildknaap"));
            // the games: a real match with a real result, just good enough for one star (the bow for the shooting); the coat of arms
            Vec3 was = p.position();
            for (String spel : List.of("steek", "taart", "boog", "zeepkist", "pension")) {
                SpelSoort s = Z8SpelKern.soort(spel);
                Potje w = s == null ? null : Z8SpelKern.nieuw(s, helper.getLevel(), List.of(p), false);
                helper.assertTrue(w != null, "a match of " + spel);
                w.winVoorTest(s.grenzen()[0]);
                helper.assertTrue(!Z8SpelKern.bezig(p) && Lintjes.ster(p, spel) == 1, spel + ": over, one star: " + Lintjes.ster(p, spel));
                p.setPos(was.x, was.y, was.z);
                Praat.vergeet(p);
            }
            NpcApi.meld(p, Z8Ids.MELD_SPEL, "wapen:gemaakt");
            Questlog.zetVlag(p, Z8Ids.VLAG_BRIE_OM, true);
            Z8VerhaalPlekken.UITKIJK_IDS.forEach(u -> Spelers.data(p).gezien.add("vr_w_uitkijk_" + u));
            for (Voltooiing.ZoneBoek b : List.of(z, nl)) {
                List<String> mis = new ArrayList<>();
                for (Voltooiing.Categorie c : Voltooiing.categorieen(b)) {
                    for (Voltooiing.Ding d : c.dingen()) {
                        boolean elders = c.id().equals("kampvuur") || c.id().equals("gebieden") || d.id().startsWith("nl_");   // (kern's campfires and areas; NlRegistry's own posts)
                        if (!c.later() && !d.los() && !elders && d.staat().apply(p) != Voltooiing.Staat.KLAAR) {
                            mis.add(c.id() + "/" + d.id());
                        }
                    }
                }
                helper.assertTrue(mis.isEmpty(), b.id() + " cannot be done: " + mis);
            }
            helper.assertTrue(Voltooiing.categorieen(nl).stream().flatMap(c -> c.dingen().stream()).map(Voltooiing.Ding::id)
                    .toList().containsAll(List.of("z8_nl_schild1", "z8_nl_schild2", "z8_nl_tapijt", "z8_nl_tapijtrust", "z8_nl_schildknaap")), "the strip's things on page 8");
            helper.assertTrue(Voltooiing.categorieen(z).stream().flatMap(c -> c.dingen().stream()).noneMatch(d -> d.id().startsWith("z8_nl_")), "and not on the zone's page");
            ZonePoortConfig.TEST = 7;
            Voltooiing.ververs();
            helper.assertTrue(Voltooiing.categorieen(Voltooiing.zone(NiemandslandBoek.id(6))).stream().flatMap(c -> c.dingen().stream()).noneMatch(d -> d.id().startsWith("z8_nl_")),
                    "zone 8 closed: on nobody's page");
        } finally {
            for (String u : Z8VerhaalPlekken.UITKIJK_IDS) {
                Spelers.data(p).gezien.remove("vr_w_uitkijk_" + u);
            }
            klaar(p);
        }
        helper.succeed();
    }

    /**
     * 1.12.3 (Luc): step 3 waits for the mount quest of Haverbuik too. Until that one is done the tracker shows its step, not "talk to
     * Trompetje" (who then only offers his joust).
     */
    @GuhTest(template = "empty", batch = B)
    public static void volgerWachtOpRidderpaard(GameTestHelper helper) {
        ServerPlayer p = speler(helper);
        try {
            Quest hq03 = Quests.van(Z8Ids.HQ03), paard = Quests.van("z8_rq_ridderpaard");
            helper.assertTrue(hq03 != null && paard != null && hq03.na().contains(paard.id()), "step 3 waits for the mount quest");
            for (String na : hq03.na()) {
                if (!na.equals(paard.id())) {
                    Z8VerhaalRegistry.voltooi(p, Quests.van(na));
                }
            }
            Spelers.zetLevel(p, 80);
            helper.assertTrue(!Questlog.beschikbaar(p, hq03), "not on offer yet");
            nl.juiced.guhs.feature.vadsrijk.npc.QuestStap s = nl.juiced.guhs.feature.vadsrijk.npc.QuestStap.van(p, hq03);
            helper.assertTrue(s != null && s.quest().equals(paard.id()), "not taken: the mount quest, got " + (s == null ? null : s.quest()));
            Questlog.neemAan(p, paard);
            s = nl.juiced.guhs.feature.vadsrijk.npc.QuestStap.van(p, hq03);
            helper.assertTrue(s != null && s.quest().equals(paard.id()) && s.wat().getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents t
                    && t.getKey().startsWith("vadsrijk.npc.q.z8_rq_ridderpaard.doel."), "taken: its open objective, got " + (s == null ? null : s.wat().getString()));
            Z8VerhaalRegistry.voltooi(p, paard);
            s = nl.juiced.guhs.feature.vadsrijk.npc.QuestStap.van(p, hq03);
            helper.assertTrue(s != null && s.quest().equals(Z8Ids.HQ03), "done: on to Trompetje, got " + (s == null ? null : s.quest()));
        } finally {
            klaar(p);
        }
        helper.succeed();
    }

    /** 1.12.3 (Luc): the swan ring of De première points at Pirouet's lectern (where the puzzle is), not at the jetty (only a boat ride). */
    @GuhTest(template = "empty", batch = B)
    public static void premiereWijstNaarLessenaar(GameTestHelper helper) {
        Quest q = Quests.van("z8_zn3_premiere");
        helper.assertTrue(q != null && q.doelen().get(0).doel().equals("z8:puzzel_zwaan"), "objective 0 is the swan ring");
        String plek = q.doelen().get(0).plek();
        var lessenaar = nl.juiced.guhs.feature.vadsrijk.zone8.beweging.Toestellen.ALLE.get("puzzel_zwaan");
        helper.assertTrue(lessenaar != null && plek.equals("poi:" + lessenaar.plek()), "points at the lectern: " + plek);
        BlockPos b = Z8VerhaalPlekken.poi(lessenaar.plek());
        helper.assertTrue(b != null && b.equals(Z8WereldPlekken.plek("z8_puzzel_zwaan")), "the poi is the lectern's spot: " + b);
        helper.succeed();
    }

    /** 1.12.4 (Luc): Drie vlaggen points at the hall banners (3-4, you can hang yours there), not at the gate ones (1-2). */
    @GuhTest(template = "empty", batch = B)
    public static void vaandelsInDeZaal(GameTestHelper helper) {
        ServerPlayer p = speler(helper);
        try {
            Quest q = Quests.van("z8_s06_vaandel");
            helper.assertTrue(q != null && q.doelen().get(0).plek().equals("poi:z8_vaandel_hert_3"), "the quest's spot is the hall of Het Gewei");
            Questlog.neemAan(p, q);
            for (String o : nl.juiced.guhs.feature.vadsrijk.zone8.wapen.Z8Wapens.ORDES) {
                BlockPos hal = Z8WereldPlekken.plek("z8_vaandel_" + o + "_3");
                p.setPos(hal.getX() + 0.5, hal.getY() - 2, hal.getZ() + 0.5);   // (standing under it)
                nl.juiced.guhs.feature.vadsrijk.npc.QuestStap s = nl.juiced.guhs.feature.vadsrijk.npc.QuestStap.van(p, q);
                helper.assertTrue(s != null && hal.equals(s.doel()), o + ": the tracker points at the hall banner, got " + (s == null ? null : s.doel()));
            }
        } finally {
            klaar(p);
        }
        helper.succeed();
    }

    /** Logging out and in: the same people, the same book, the same letters (everything comes from the saved data). */
    @GuhTest(template = "empty", batch = B)
    public static void uitloggenZelfdeBeeld(GameTestHelper helper) {
        ServerPlayer p = speler(helper);
        try {
            Z8VerhaalRegistry.naar(p, Quests.van(Z8Ids.HQ03));
            NpcApi.meld(p, Z8Ids.MELD, "finale");
            NpcApi.meld(p, Z8Ids.MELD_SPEL, "steek:ster3");
            Z8Haken.eenmalig(p, "modder_1");
            Z8Posten.vandaag(p, "bel");
            op(helper, p, Z8WereldPlekken.plek("z8_post_tol"));
            Map<String, Boolean> voor = new HashMap<>();
            Z8Zicht.ids().forEach(i -> voor.put(i, Z8Zicht.ziet(p, i)));
            int boek = Voltooiing.tel(p, Voltooiing.zone("zone8")).klaar();
            CompoundTag npc = Questlog.data(p).copy(), eigen = Spelers.data(p).extra("z8verhaal").copy();
            Questlog.wisAlles(p);   // (a fresh session: only what was saved comes back)
            Spelers.data(p).extra.remove("z8verhaal");
            Z8Haken.vergeetBij(p);
            Z8Verhaal.vergeet(p);
            Z8Keuze.vergeet(p);
            Spelers.data(p).extra.put("npc", npc);
            Spelers.data(p).extra.put("z8verhaal", eigen);
            voor.forEach((i, v) -> helper.assertTrue(Z8Zicht.ziet(p, i) == v, i + " the same after logging in"));
            helper.assertTrue(boek > 0 && Voltooiing.tel(p, Voltooiing.zone("zone8")).klaar() == boek, "the book the same: " + boek);
            helper.assertTrue(!Z8Posten.vandaag(p, "bel") && Z8Haken.gehad(p, "modder_1"), "the little things remembered");
        } finally {
            klaar(p);
        }
        helper.succeed();
    }

    /** The outposts' little things, the daily bread, sewing; travel only once you walked there. */
    @GuhTest(template = "empty", batch = B)
    public static void kleinigheden(GameTestHelper helper) {
        ServerPlayer p = speler(helper);
        try {
            p.getInventory().clearContent();
            Z8Posten.bel(p);
            Z8Posten.bel(p);
            helper.assertTrue(tel(p, "hapje") == 1, "one snack a day");
            for (int i = 0; i < 10; i++) {
                Spelers.data(p).extra("z8verhaal").remove("tol");
                Z8Posten.tol(p);
            }
            Z8Posten.tol(p);
            helper.assertTrue(tel(p, "bonnenrol") == 1 && Spelers.data(p).extra("z8verhaal").getIntOr("bon", 0) == 10, "ten tickets = one roll, not twice in a minute");
            Z8Posten.brood(p);
            Z8Posten.brood(p);
            helper.assertTrue(tel(p, "broodmes") + tel(p, "boterham") + tel(p, "broodding") == 1, "one pull a day");
            Z8Posten.lantaarn(p);
            Z8Keuze.kies(p, 0);
            helper.assertTrue(Spelers.data(p).extra("z8verhaal").contains("dag_lantaarn"), "the wish lantern burns a day");
            Z8Posten.thee(p, false);
            Z8Keuze.kies(p, 1);
            helper.assertTrue(Z8Keuze.open(p), "a wrong rhyme asks again");
            Z8Keuze.kies(p, 0);
            helper.assertTrue(!Z8Keuze.open(p), "tea");
            Questlog.neemAan(p, Quests.van("z8_hq02e_zadelriem"));
            Z8Posten.naai(p);
            helper.assertTrue(tel(p, "zadelriem") == 0, "not without bark and flax");
            Questlog.geef(p, new ItemStack(Z8VerhaalRegistry.item("taaie_bast"), 3));
            Questlog.geef(p, new ItemStack(Z8VerhaalRegistry.item("vlas"), 2));
            Z8Posten.naai(p);
            helper.assertTrue(tel(p, "zadelriem") == 1 && tel(p, "taaie_bast") == 0 && tel(p, "vlas") == 0, "sewn");
            helper.assertTrue(Z8Reizen.slot(p) != null, "no travel yet");
            op(helper, p, Z8WereldPlekken.DRIESPRONG);
            helper.assertTrue(Questlog.vlag(p, Z8Ids.VLAG_DRIESPRONG) && Z8Reizen.slot(p) == null && QuestMotor.reisDoelen(p, "kapitein").contains("ridderrijk"), "been there: travel");
            // the Stille Boom: moving or talking starts over
            Questlog.neemAan(p, Quests.van(Z8Ids.HQ02A));
            BlockPos b = Z8VerhaalPlekken.poi("z8_stilleboom");
            Vec3 was = p.position();
            p.setPos(b.getX() + 0.5, b.getY(), b.getZ() + 0.5);
            for (int i = 0; i < 15; i++) {
                Z8Haken.verhaal(p, helper.getLevel());
            }
            Z8Haken.gepraat(p);
            for (int i = 0; i < 15; i++) {
                Z8Haken.verhaal(p, helper.getLevel());
            }
            boolean nog = Z8Haken.wil(p, "z8:stille_boom");
            for (int i = 0; i < 6; i++) {
                Z8Haken.verhaal(p, helper.getLevel());
            }
            p.setPos(was.x, was.y, was.z);
            helper.assertTrue(nog && !Z8Haken.wil(p, "z8:stille_boom"), "ten seconds, in one go");
        } finally {
            p.getInventory().clearContent();
            klaar(p);
        }
        helper.succeed();
    }

    // ---- helpers ------------------------------------------------------------------------------------------------------------------

    private static int tel(ServerPlayer p, String item) {
        int n = 0;
        for (int s = 0; s < p.getInventory().getContainerSize(); s++) {
            ItemStack st = p.getInventory().getItem(s);
            n += st.is(Z8VerhaalRegistry.item(item)) ? st.getCount() : 0;
        }
        return n;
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
            case GEBIED -> {
                if (d.doel().startsWith("poi:")) {
                    op(helper, p, Z8VerhaalPlekken.poi(d.doel().substring(4)));
                } else {
                    nl.juiced.guhs.feature.vadsrijk.kern.Haken.GEBIED_BETREDEN.forEach(h -> h.accept(p, d.doel()));
                }
            }
            case MELD -> meld(helper, p, d, x);
            case GEHEIM -> {
                String soort = d.doel().substring(7);
                pak(helper, p, d.doel(), soort.equals(Z8Haken.BRIEVEN) ? Z8VerhaalPlekken.BRIEF : Z8VerhaalPlekken.VONDST.get(soort));
            }
            case VERZAMEL -> {
                if (d.doel().endsWith("_haver")) {
                    pak(helper, p, d.doel(), Z8VerhaalPlekken.VONDST.get("z8_haver"));
                } else {
                    Questlog.geef(p, new ItemStack(Questlog.item(d.doel()), d.n()));   // (a drop, gathering, the sewing table)
                }
            }
            default -> Questlog.tel(p, d.type(), y -> y == d, d.n());   // (cheering up, a campfire: kern's own hooks)
        }
    }

    private static void meld(GameTestHelper helper, ServerPlayer p, Quest.Doel d, int x) {
        String m = d.doel().substring(d.doel().indexOf(':') + 1);
        if (d.doel().startsWith("z8spel:")) {   // (the games and the banner: their slices' own)
            for (int i = 0; i < d.n(); i++) {
                NpcApi.meld(p, Z8Ids.MELD_SPEL, m);
            }
            return;
        }
        switch (m) {
            case "omhelzing" -> Z8Haken.BEREN.stream().limit(d.n()).forEach(b -> klik(helper, p, b, x));
            case "knabbeltest" -> Z8Haken.KNABBELRIDDERS.forEach(k -> klik(helper, p, k, x));
            case "paard_gerust" -> {
                for (int i = 0; i < 3; i++) {
                    klik(helper, p, "z8_dapper", x);
                }
            }
            case "finale", "puzzel_das" -> {
                klik(helper, p, d.plek().substring(4), x);
                Z8Keuze.losOp(p);
                Z8Verhaal.spoel(p);
            }
            case "voer_knecht" -> {
                klik(helper, p, "z8_knecht_1", x);   // (clicked, or walked up to)
                klik(helper, p, "z8_knecht_1", x);
                op(helper, p, Z8VerhaalPlekken.poi("z8_kom_2"));
                op(helper, p, Z8VerhaalPlekken.poi("z8_kom_3"));
            }
            case "modder", "katrol" -> {
                for (int i = 1; i <= 3; i++) {
                    op(helper, p, Z8VerhaalPlekken.poi("z8_" + m + "_" + i));
                }
            }
            case "mol_stamp" -> {
                for (int i = 1; i <= 3; i++) {
                    BlockPos b = Z8VerhaalPlekken.poi("z8_mol_stamp_" + i);
                    p.setPos(b.getX() + 0.5, b.getY(), b.getZ() + 0.5);
                    Z8Haken.gesprongen(p);
                    Z8Haken.gesprongen(p);
                }
            }
            case "zwaan_groet" -> {
                op(helper, p, Z8VerhaalPlekken.poi("z8_steiger"));
                helper.assertTrue(Z8Haken.wil(p, "z8:zwaan_groet"), "not without bowing");
                p.setShiftKeyDown(true);
                op(helper, p, Z8VerhaalPlekken.poi("z8_steiger"));
                p.setShiftKeyDown(false);
            }
            case "reus", "draak" -> {   // (the real boss: standing at his spot counts for nothing, cheering him up does)
                op(helper, p, Z8VerhaalPlekken.poi(d.plek().substring(4)));
                helper.assertTrue(Z8Haken.wil(p, d.doel()), m + ": not by walking up to him");
                Z8Baas b = m.equals("reus") ? Z8BazenGameTests.zet(helper.getLevel(), Z8BazenRegistry.REUS.get(), p.position(), 78, p)
                        : Z8BazenGameTests.zet(helper.getLevel(), Z8BazenRegistry.DRAAK.get(), p.position(), 77, p);
                b.bijdragen().schade(p.getUUID(), 100);
                b.verslagen(p);
                b.discard();
            }
            case "stille_boom" -> {
                BlockPos b = Z8VerhaalPlekken.poi("z8_stilleboom");
                p.setPos(b.getX() + 0.5, b.getY(), b.getZ() + 0.5);
                for (int i = 0; i < 22; i++) {
                    Z8Haken.verhaal(p, helper.getLevel());
                }
            }
            default -> {
                op(helper, p, Z8VerhaalPlekken.poi(d.plek().substring(4)));
                Z8Keuze.losOp(p);
            }
        }
    }

    private static void klik(GameTestHelper helper, ServerPlayer p, String npc, int x) {
        Praat.vergeet(p);
        RijkGuh g = guh(helper, npc, x);
        QuestMotor.klik(p, g);
        QuestMotor.afronden(p);
        Z8Verhaal.spoel(p);
        g.discard();
    }

    /** Stands the player at b for one check of the zone-8 hooks (and the outposts' ticker), then back. */
    /** 1.11.6: a find is clicked (Vondsten.pak, next to it); what is still found by walking (sailing past, secrets) the old way. */
    private static void pak(GameTestHelper helper, ServerPlayer p, String doel, Map<String, BlockPos> plekken) {
        Vec3 was = p.position();
        for (Map.Entry<String, BlockPos> e : plekken.entrySet()) {
            p.setPos(Vec3.atBottomCenterOf(e.getValue()));
            nl.juiced.guhs.feature.vadsrijk.kern.scene.RijkScenes.vergeet(p);   // (no click during a scene: the robot does it all in one tick)
            if (!nl.juiced.guhs.feature.vadsrijk.vondst.Vondsten.pak(p, doel, e.getKey())) {
                op(helper, p, e.getValue());
            }
            Z8Verhaal.spoel(p);
            Praat.vergeet(p);
        }
        p.setPos(was.x, was.y, was.z);
    }

    private static void op(GameTestHelper helper, ServerPlayer p, BlockPos b) {
        Vec3 was = p.position();
        Praat.vergeet(p);
        Z8Haken.vergeetBij(p);
        p.setPos(b.getX() + 0.5, b.getY(), b.getZ() + 0.5);
        Z8Haken.stap(p, helper.getLevel());
        Z8Posten.tik(p, helper.getLevel());
        Z8Verhaal.spoel(p);
        p.setPos(was.x, was.y, was.z);
    }

    private static RijkGuh guh(GameTestHelper helper, String id, int x) {
        RijkGuh g = helper.spawn(Npcs.type(id), new BlockPos(1 + x % 3, 1, 1 + (x / 3) % 3));
        g.stelIn(Npcs.van(id));
        return g;
    }
}
