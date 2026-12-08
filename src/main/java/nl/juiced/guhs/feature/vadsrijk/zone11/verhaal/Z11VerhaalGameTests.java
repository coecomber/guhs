package nl.juiced.guhs.feature.vadsrijk.zone11.verhaal;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.locale.Language;
import net.minecraft.resources.Identifier;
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
import nl.juiced.guhs.feature.vadsrijk.questrobot.QuestRobot;
import nl.juiced.guhs.feature.vadsrijk.voltooiing.Voltooiing;
import nl.juiced.guhs.feature.vadsrijk.vondst.Vondsten;
import nl.juiced.guhs.feature.vadsrijk.zone11.Z11Ids;
import nl.juiced.guhs.feature.vadsrijk.zone11.Z11Stand;
import nl.juiced.guhs.feature.vadsrijk.zone11.wereld.Z11WereldPlekken;
import nl.juiced.guhs.feature.vadsrijk.zone7.raid.Keizersringen;
import nl.juiced.guhs.feature.vadsrijk.zonepoort.ZonePoort;
import nl.juiced.guhs.feature.vadsrijk.zonepoort.ZonePoortConfig;
import nl.juiced.guhs.feature.verhaal.Praat;
import nl.juiced.guhs.gametest.GuhMockPlayer;
import nl.juiced.guhs.gametest.GuhTest;

/**
 * Zone 11's story: every step has a who and a where (in the Keizerrijk); the whole zone, all 59 quests, through its real hooks with NONE of the
 * other zone-11 slices (their stand-ins); the state flags of Z11Stand at the right moments (the gates at the end of a wall's scene, the rings
 * at the start of a wave); per player (two players side by side, the npc sets); the pluiskoek and the Kinderbriefjes; the book page; and the
 * quest robot over all 59. Run: {@code runGameTestServer -Pgt=Z11Verhaal,Z11Contract}.
 */
public class Z11VerhaalGameTests {
    private static final String B = "zone11_verhaal";
    /** The actions of the other zone-11 slices (taken away for the stand-in test). */
    private static final List<String> ANDEREN = List.of(Z11Ids.ACTIE_SPEL, Z11Ids.ACTIE_RIJDIER, Z11Ids.ACTIE_HUISDIER, Z11Ids.ACTIE_VELDBAAS, Z11Ids.ACTIE_RAID,
            Z11Ids.ACTIE_FINALE, Z11Ids.ACTIE_GEEFMAND, Z11Ids.ACTIE_DRAISINE, Z11Ids.ACTIE_DECOR, Z11Ids.ACTIE_AFTITELING);
    /** Targets outside the Keizerrijk on purpose: hq18 goes home (Onderdak, Knuffelkamp), na_1 brings the briefjes to the cook. */
    private static final List<String> BUITEN = List.of("gebied:zone10_onderdak", "npc:kok");

    private static List<Quest> z11() {
        return Z11Ids.QUESTS.stream().map(Quests::van).toList();
    }

    private static ServerPlayer speler(GameTestHelper helper) {
        ServerPlayer p = GuhMockPlayer.of(helper);
        Questlog.wisAlles(p);
        Z11VerhaalRegistry.vergeet(p);
        ZonePoortConfig.TEST = 11;
        ZonePoort.TEST_STRENG = true;
        p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        ZonePoort.zetHoogste(p, 6);
        Voltooiing.ververs();
        return p;
    }

    private static void klaar(ServerPlayer p) {
        ZonePoortConfig.TEST = null;
        ZonePoort.TEST_STRENG = false;
        Voltooiing.ververs();
        Z11VerhaalRegistry.vergeet(p);
        Questlog.wisAlles(p);
        Praat.vergeet(p);
        QuestMotor.vergeet(p);
        Spelers.data(p).extra.remove("zonepoort");
        Spelers.data(p).extra.remove("keizersringen");
        Spelers.data(p).gezien.removeIf(s -> s.startsWith("keizersring:"));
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

    private static boolean hier(BlockPos b) {
        return Z11VerhaalPlekken.keizerrijk(b.getX() + 0.5, b.getY(), b.getZ() + 0.5);
    }

    @GuhTest(template = "empty", batch = B)
    public static void elkeStapWieEnWaar(GameTestHelper helper) {
        Language t = Language.getInstance();
        List<String> fout = new ArrayList<>();
        List<Quest> z11 = z11();
        eis(fout, "59 quests, 18 main", z11.size() == 59 && z11.stream().allMatch(java.util.Objects::nonNull) && z11.stream().filter(Quest::hoofd).count() == 18);
        for (String id : Z11Ids.NPCS) {
            eis(fout, "NPC " + id + " has a spot (or is another slice's)", Z11Npcs.ANDERS.contains(id) || Z11Npcs.RAID.contains(id) || Z11VerhaalPlekken.NPC.containsKey(id));
        }
        for (String id : Z11VerhaalPlekken.NPC.keySet()) {
            NpcDef d = Npcs.van(id);
            eis(fout, "NPC " + id + " registered", d != null && d.plek() != null);
            if (d == null) {
                continue;
            }
            eis(fout, "NPC " + id + ": name + where + lines", t.has(d.naamKey()) && t.has("vadsrijk.npc.plek.npc." + id) && t.has("vadsrijk.npc.praat." + id + ".3"));
            eis(fout, "NPC " + id + " stands in the Keizerrijk: " + d.plek(), hier(d.plek()));
            eis(fout, "NPC " + id + " has its own figure (ours, or a cast model of wezens)", Npcs.type(id) != nl.juiced.guhs.feature.vadsrijk.npc.NpcRegistry.GUH.get());
        }
        for (Quest q : z11) {
            if (q == null) {
                continue;
            }
            for (String wie : List.of(q.gever(), q.inleveren())) {
                eis(fout, q.id() + ": who (" + wie + ")", Npcs.van(wie) != null);
            }
            eis(fout, q.id() + ": texts", t.has(q.titelKey()) && t.has(q.tekstKey()) && t.has(q.sleutel() + ".bezig") && !q.aanbod().isEmpty() && !q.klaar().isEmpty());
            eis(fout, q.id() + ": advised level 92-100, is " + q.lv(), q.lv() >= 92 && q.lv() <= 100);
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
                eis(fout, q.id() + " step " + i + " target in the Keizerrijk: " + d.plek() + " " + b, b == null || BUITEN.contains(d.plek()) || hier(b));
                if (d.type() == Quest.Doel.Type.VERZAMEL) {
                    eis(fout, q.id() + ": item " + d.doel(), Questlog.item(d.doel()) != Items.AIR);
                }
                if (d.type() == Quest.Doel.Type.OPVROLIJK) {   // (a hunt is never sent into a town or a rest area)
                    Z11WereldPlekken.Gebied g = Z11WereldPlekken.gebied(d.plek().substring(d.plek().indexOf(':') + 1));
                    eis(fout, q.id() + " step " + i + ": hunting ground " + d.plek(), d.plek().startsWith("gebied:") && g != null && !g.veilig());
                }
                eis(fout, q.id() + " step " + i + ": no level step", d.type() != Quest.Doel.Type.LEVEL);
            }
        }
        for (Z11VerhaalPlekken.MeldPlek m : Z11VerhaalPlekken.MELD) {
            for (String s : m.plekken()) {
                BlockPos b = m.soort().equals("npc") ? (Npcs.van(s) == null ? null : Npcs.van(s).plek()) : Z11VerhaalPlekken.poi(s);
                eis(fout, m.quest() + " " + m.meld() + ": spot " + s, b != null && (m.soort().equals("npc") || hier(b)));
            }
            for (String z : m.zin()) {
                eis(fout, m.quest() + " " + m.meld() + ": line " + z, t.has(z));
            }
            eis(fout, m.quest() + " " + m.meld() + ": a look", m.soort().equals("klik") ? nl.juiced.guhs.feature.vadsrijk.vondst.VondstLook.van(m.doel()) != null : true);
        }
        for (String id : Z11Verhaal.SCENES.keySet()) {
            eis(fout, "scene " + id, t.has(Z11Verhaal.Z + "scene." + id + ".titel") && t.has(Z11Verhaal.regelKey(id, 0)));
        }
        for (String id : Z11Ids.SCENES) {
            eis(fout, "scene " + id + " (ours or the finale's)", Z11Verhaal.SCENES.containsKey(id)
                    || List.of("hapje", "wie_wil_er_nog", "het_oog", "klein_katje", "aftiteling").contains(id));
        }
        eis(fout, "every ring scene says which raid: " + List.of(1, 2, 3, 4), java.util.stream.IntStream.rangeClosed(1, 4).allMatch(n ->
                t.getOrDefault(Z11Verhaal.Z + "scene.ringpoort" + n + ".onder").contains(n == 3 ? "Ridderrijk" : "raid")));
        eis(fout, "28 briefjes, 5 treasures, 5 letters, 9 campfires, 8 lookouts", Z11VerhaalPlekken.BRIEFJE.size() == 28 && Z11VerhaalPlekken.SCHAT.size() == 5
                && Z11VerhaalPlekken.BRIEF.size() == 5 && Z11VerhaalPlekken.KAMPVUUR.size() == 9 && Z11VerhaalPlekken.UITKIJK_IDS.size() == 8);
        for (int n = 1; n <= 28; n++) {
            eis(fout, "briefje " + n, t.has(Z11Verhaal.Z + "briefje." + n) && t.has(Z11Verhaal.Z + "briefje.waar." + n));
        }
        for (String g : Z11Gids.PAGINAS) {
            eis(fout, "gids " + g, t.has("vadsrijk.npc.gids." + g + ".titel") && t.has("vadsrijk.npc.gids." + g + ".tekst"));
        }
        eis(fout, "Burcht's page only after hq16", !Z11Gids.zichtbaar("zone11_burcht", "zone11_hq16_duimpoort") && Z11Gids.zichtbaar("zone11_burcht", "zone11_hq17_lege_schaal")
                && !Z11Gids.zichtbaar("zone11_keizerrijk", "zone10_x"));
        for (String titel : Z11Ids.TITELS) {
            eis(fout, "title " + titel, t.has("gui.guhs.titels.naam." + titel));
        }
        for (String id : Z11VerhaalRegistry.QUEST_ITEMS.keySet()) {
            eis(fout, "item " + id + ": name and lore", t.has("item.guhs.vr_zone11_npc_" + id) && t.has("item.guhs.vr_zone11_npc_" + id + ".lore"));
        }
        eis(fout, "the pluiskoek", t.has("item.guhs." + Z11Ids.PLUISKOEK) && BuiltInRegistries.ITEM.containsKey(Identifier.parse("guhs:" + Z11Ids.PLUISKOEK)));
        af(helper, fout);
    }

    /** All 59 quests through their real hooks, with none of the other zone-11 slices (their stand-ins; the creatures and feeding counted by hand). */
    @GuhTest(template = "empty", batch = B, timeoutTicks = 3000)
    public static void allesZonderAndereSlices(GameTestHelper helper) {
        ServerPlayer p = speler(helper);
        var weg = zonderAnderen();
        try {
            Z11VerhaalRegistry.klaarzetten(p, 92);
            List<Quest> open = new ArrayList<>(z11());
            List<String> vast = new ArrayList<>();
            int x = 0;
            for (int ronde = 0; ronde < 20 && !open.isEmpty(); ronde++) {
                for (Quest q : List.copyOf(open)) {
                    if (!q.na().stream().allMatch(n -> Questlog.klaar(p, n))) {
                        continue;
                    }
                    if (Questlog.status(p, q.id()) == 0) {
                        if (q.id().equals("zone11_r4_6_eerste_kom")) {
                            op(helper, p, Z11VerhaalPlekken.poi("zone11_eerste_kom"));   // (the secret quest starts when you find the hollow)
                        } else if (q.auto() && !q.hoofd()) {
                            continue;
                        } else {
                            Praat.vergeet(p);
                            RijkGuh g = guh(helper, q.gever(), x++);
                            for (int i = 0; i < 8 && Questlog.status(p, q.id()) == 0; i++) {
                                QuestMotor.klik(p, g);
                                Z11Keuze.losOp(p);   // (our own offer while another quest of his runs)
                                QuestMotor.kiesVoorTest(p, QuestMotor.AANNEMEN_OPTIE);
                                QuestMotor.afronden(p);
                            }
                            g.discard();
                        }
                        Z11Verhaal.spoel(p);
                    }
                    helper.assertTrue(Questlog.status(p, q.id()) != 0, q.id() + " taken from " + q.gever());
                    boolean later = false;
                    for (int i = 0; i < q.doelen().size() && Questlog.actief(p, q.id()); i++) {
                        Quest.Doel d = q.doelen().get(i);
                        if (Questlog.doelKlaar(p, q, i) || d.type() == Quest.Doel.Type.PRAAT && d.doel().equals(q.inleveren()) && i == q.doelen().size() - 1) {
                            continue;
                        }
                        doe(helper, p, q, d, x++);
                        Z11Verhaal.spoel(p);
                        if (!Questlog.doelKlaar(p, q, i)) {
                            later = true;   // (it needs something that comes later: try again next round)
                            break;
                        }
                    }
                    if (later) {
                        continue;
                    }
                    if (Questlog.actief(p, q.id())) {
                        Praat.vergeet(p);
                        RijkGuh inl = guh(helper, q.inleveren(), x++);
                        QuestMotor.klik(p, inl);
                        QuestMotor.afronden(p);
                        inl.discard();
                    }
                    helper.assertTrue(Questlog.klaar(p, q.id()), q.id() + " handed in at " + q.inleveren());
                    Praat.vergeet(p);
                    Z11Verhaal.spoel(p);
                    p.getInventory().clearContent();
                    open.remove(q);
                }
                for (int i = 0; i < 4; i++) {
                    Praat.vergeet(p);
                    Z11Haken.langzaam(p);
                    Z11Verhaal.spoel(p);
                }
            }
            for (Quest q : open) {
                int i = 0;
                while (i < q.doelen().size() && Questlog.doelKlaar(p, q, i)) {
                    i++;
                }
                vast.add(q.id() + "[" + i + (i < q.doelen().size() ? " " + q.doelen().get(i).doel() : "") + "]");
            }
            helper.assertTrue(open.isEmpty(), "left: " + vast);
            for (String v : List.of(Z11Ids.VLAG_BINNEN, Z11Ids.poortVlag(1), Z11Ids.poortVlag(2), Z11Ids.poortVlag(3), Z11Ids.poortVlag(4), Z11Ids.ringVrij(1),
                    Z11Ids.ringVrij(2), Z11Ids.ringVrij(3), Z11Ids.ringVrij(4), Z11Ids.VLAG_RAID, Z11Ids.VLAG_KEIZER, Z11Ids.VLAG_SCHAAL_VOL, Z11Ids.VLAG_KLAAR,
                    Z11Ids.VLAG_WELGENOEG, Z11Ids.restgrauwVrij(1), Z11Ids.restgrauwVrij(2), Z11Ids.restgrauwVrij(3), Z11Ids.restgrauwVrij(4))) {
                helper.assertTrue(Z11Stand.vlag(p, v), "state flag " + v);
            }
            helper.assertTrue(Z11Stand.briefjes(p) == 28 && Z11Vondsten.geheim(p, "zone11_geheim_eerste_kom") && Z11Vondsten.geheim(p, "zone11_geheim_aanvraag_een"),
                    "the briefjes and the secrets of the quests");
        } finally {
            QuestMotor.ACTIES.putAll(weg);
            klaar(p);
        }
        helper.succeed();
    }

    /** Per player: freeing a ring, the gate, the two npc sets and the briefjes are one player's; the other sees his own. */
    @GuhTest(template = "empty", batch = B)
    public static void perSpeler(GameTestHelper helper) {
        ServerPlayer a = speler(helper);
        ServerPlayer b = GuhMockPlayer.of(helper);
        Questlog.wisAlles(b);
        List<String> fout = new ArrayList<>();
        var weg = zonderAnderen();
        try {
            Z11VerhaalRegistry.klaarzetten(a, 94);
            eis(fout, "Kaarsvet of zone 11 for who came through the flap, not for a stranger", Z11Zicht.kaarsvet(a) && !Z11Zicht.kaarsvet(b));
            eis(fout, "zone 10's Kaarsvet steps aside for him only", !nl.juiced.guhs.feature.vadsrijk.zone10.verhaal.Z10Zicht.ziet(a, "zone10_kaarsvet")
                    && nl.juiced.guhs.feature.vadsrijk.zone10.verhaal.Z10Zicht.ziet(b, "zone10_kaarsvet"));
            Z11Verhaal.golf(a, 1);
            Z11Verhaal.spoel(a);
            eis(fout, "ring 1 freed for A at once (the flag first), not for B", Z11Stand.vrij(a, 1) && !Z11Stand.vrij(b, 1));
            eis(fout, "the set tags", "zone11_set:1:voor".equals(Z11Zicht.setTag("zone11_opa_zucht")) && "zone11_set:1:na".equals(Z11Zicht.setTag("zone11_opa_zucht_na"))
                    && "zone11_set:2:na".equals(Z11Zicht.setTag("zone11_raclette_na")) && Z11Zicht.setTag("zone11_kaarsvet") == null);
            if (!Z11Zicht.kleurSlice()) {
                eis(fout, "A sees the freed Opa Zucht, B the waiting one", Z11Zicht.ziet(a, "zone11_opa_zucht_na") && !Z11Zicht.ziet(a, "zone11_opa_zucht")
                        && Z11Zicht.ziet(b, "zone11_opa_zucht") && !Z11Zicht.ziet(b, "zone11_opa_zucht_na") && Z11Zicht.ziet(a, "zone11_moos") && !Z11Zicht.ziet(b, "zone11_moos"));
            }
            eis(fout, "the _na figure is the same person", "zone11_opa_zucht".equals(Z11Zicht.persoon("zone11_opa_zucht_na"))
                    && "zone11_kaarsvet".equals(Z11Zicht.persoon("zone11_kaarsvet")));
            RijkGuh g = guh(helper, "zone11_opa_zucht_na", 0);
            eis(fout, "the second figure answers as Opa Zucht and wears its tag", "zone11_opa_zucht".equals(g.npcId()) && g.entityTags().contains("zone11_set:1:na"));
            g.discard();
            // the ring settings: without the ring only the line where it is; with it the scene, the gate at its END
            Spelers.data(a).gezien.removeIf(s -> s.equals("keizersring:ringvinger"));
            Z11VerhaalRegistry.naar(a, Quests.van(Z11Ids.HOOFD.get(4)));
            Haken(a, "zone11_poort1");
            Z11Haken.vatting(a, 1);
            Z11Verhaal.spoel(a);
            eis(fout, "no ring: gate 1 stays shut", !Z11Stand.poortOpen(a, 1));
            Keizersringen.geef(a, "ringvinger");
            Z11Haken.vergeetBij(a);
            Z11Haken.vatting(a, 1);
            eis(fout, "the scene runs, the gate is not open yet", Z11Verhaal.staatInRij(a, "ringpoort1") && !Z11Stand.poortOpen(a, 1));
            Z11Verhaal.spoel(a);
            eis(fout, "at the end of ringpoort1: gate 1 open for A, not for B", Z11Stand.poortOpen(a, 1) && !Z11Stand.poortOpen(b, 1));
            eis(fout, "and the step counted", Questlog.doelKlaar(a, Quests.van(Z11Ids.HOOFD.get(4)), 1));
            // the briefjes: invisible before hq11, per player after
            eis(fout, "no briefjes before hq11", Z11Vondsten.briefjes(a).isEmpty());
            Z11VerhaalRegistry.voltooi(a, Quests.van(Z11Ids.HOOFD.get(10)));
            eis(fout, "28 briefjes after hq11", Z11Vondsten.briefjes(a).size() == 28 && Z11Vondsten.briefjes(b).isEmpty());
            for (int n = 1; n <= 7; n++) {
                Z11Vondsten.vindBriefje(a, n);
            }
            eis(fout, "seven: the little pencil, one player only", a.getInventory().contains(new ItemStack(Z11VerhaalRegistry.item("kleurpotloodje")))
                    && Z11Stand.briefjes(a) == 7 && Z11Stand.briefjes(b) == 0 && Questlog.map(a, Z11Haken.BRIEFJES).size() == 7);
        } finally {
            QuestMotor.ACTIES.putAll(weg);
            klaar(a);
            klaar(b);
        }
        af(helper, fout);
    }

    /** The pluiskoek: silent and retroactive after zone 1's first quest, never twice; Krabbel makes sure it is there. */
    @GuhTest(template = "empty", batch = B)
    public static void pluiskoek(GameTestHelper helper) {
        ServerPlayer p = speler(helper);
        List<String> fout = new ArrayList<>();
        try {
            Z11Pluiskoek.netten(p);
            eis(fout, "not before zone 1's first quest", !Z11Pluiskoek.heeft(p));
            Quest hq01 = Quests.van(Z11Pluiskoek.HQ01);
            Questlog.neemAan(p, hq01);
            Questlog.voltooi(p, hq01);
            Z11Pluiskoek.netten(p);
            eis(fout, "in the bag after it (retroactive)", Z11Pluiskoek.heeft(p));
            p.getInventory().clearContent();
            Z11Pluiskoek.netten(p);
            eis(fout, "never twice by itself", !Z11Pluiskoek.heeft(p));
            Z11Pluiskoek.geef(p, false);
            eis(fout, "Krabbel finds it (hq17)", Z11Pluiskoek.heeft(p));
        } finally {
            klaar(p);
        }
        af(helper, fout);
    }

    /** The book page: every category named, a new player has nothing; travel only after hq01. */
    @GuhTest(template = "empty", batch = B)
    public static void boekEnReizen(GameTestHelper helper) {
        ServerPlayer p = speler(helper);
        Language t = Language.getInstance();
        List<String> fout = new ArrayList<>();
        try {
            Voltooiing.ZoneBoek z = Voltooiing.zone(Z11Ids.BOEK);
            eis(fout, "the page and the title", z != null && t.has(z.naamKey()) && t.has("gui.guhs.titels.naam." + z.titelId()) && z.beloning() == 250000);
            Map<String, Integer> wil = new LinkedHashMap<>();
            wil.put("hoofd", 18);
            wil.put("zij", 41);
            wil.put("briefjes", 28);
            wil.put("kampvuur", 9);
            wil.put("uitkijk", 8);
            wil.put("schat", 5);
            wil.put("geheim", 4);
            wil.put("baas", 4);
            wil.put("raid", 2);
            wil.put("brieven", 5);
            wil.put("spelen", 4);
            wil.put("bevrijd", 4);
            for (Map.Entry<String, Integer> e : wil.entrySet()) {
                eis(fout, e.getKey() + ": " + e.getValue() + " rows", z != null && Voltooiing.categorieen(z).stream().anyMatch(c -> c.id().equals(e.getKey()) && c.dingen().size() == e.getValue()));
            }
            for (Voltooiing.Categorie c : z == null ? List.<Voltooiing.Categorie>of() : Voltooiing.categorieen(z)) {
                eis(fout, "category " + c.id(), t.has(c.naamKey()) && !c.dingen().isEmpty());
                for (Voltooiing.Ding d : c.dingen()) {
                    eis(fout, c.id() + "/" + d.id() + ": name " + d.naamKey(), t.has(d.naamKey()));
                    eis(fout, d.id() + ": hint " + d.hintKey(), d.hintKey().isEmpty() || t.has(d.hintKey()));
                }
            }
            eis(fout, "a new player has nothing: " + (z == null ? -1 : Voltooiing.tel(p, z).klaar()), z != null && Voltooiing.tel(p, z).klaar() == 0);
            eis(fout, "no travel yet", Z11Reizen.slot(p) != null && !Z11Reizen.magZien(p));
            Z11VerhaalRegistry.naar(p, Quests.van(Z11Ids.HOOFD.get(0)));
            eis(fout, "hq01 taken: inside, travel", Z11Reizen.slot(p) == null && Z11Stand.vlag(p, Z11Ids.VLAG_BINNEN));
        } finally {
            klaar(p);
        }
        af(helper, fout);
    }

    /** The quest robot over every zone-11 quest, straight in at level 92 (the continent has no level lock). */
    @GuhTest(template = "empty", batch = B + "_robot92", timeoutTicks = 3000)
    public static void robotOpLevel92(GameTestHelper helper) {
        ServerPlayer p = GuhMockPlayer.of(helper);
        ZonePoortConfig.TEST = 11;
        boolean wezens = BuiltInRegistries.ENTITY_TYPE.containsKey(Identifier.parse("guhs:vr_zone11_mob_leegkraai"));   // (the wezens slice is in this tree)
        try {
            Z11VerhaalRegistry.vergeet(p);
            QuestRobot.Rapport r = QuestRobot.speelZone(p, 11, 92);
            int gehaald = 0, zonderWezens = 0;
            StringBuilder vast = new StringBuilder();
            List<String> problemen = new ArrayList<>();
            for (QuestRobot.Uitslag u : r.quests.values()) {
                problemen.addAll(u.problemen.stream().map(x -> u.quest + ": " + x).toList());
                if (u.status.equals("gehaald")) {
                    gehaald++;
                } else if (!wezens && u.waarom.contains("bestaat niet (entity registry)")) {
                    zonderWezens++;
                } else {
                    vast.append(' ').append(u.quest).append('=').append(u.status).append('[').append(u.stap).append("](").append(u.waarom).append(')');
                }
            }
            for (int i = 0; i < 6; i++) {   // (a quest that was pushed through: its state flags by the net)
                Praat.vergeet(p);
                Z11Haken.langzaam(p);
                Z11Verhaal.spoel(p);
            }
            int lv = Spelers.level(p);
            com.mojang.logging.LogUtils.getLogger().info("Z11 robot lv 92: {}/{} done ({} need the wezens slice), level at the end {}{} problems {}", gehaald,
                    r.quests.size(), zonderWezens, lv, vast, problemen);
            helper.assertTrue(r.quests.size() == 59 && vast.isEmpty() && gehaald + zonderWezens == 59,
                    "every zone-11 quest done by the robot: " + gehaald + "/" + r.quests.size() + " (" + zonderWezens + " wait for the wezens slice)" + vast);
            helper.assertTrue(!wezens || zonderWezens == 0, "with the wezens slice nothing waits");
            helper.assertTrue(problemen.isEmpty(), "problems: " + problemen);
            helper.assertTrue(lv >= 92 && lv <= 100, "a sane level at the end: " + lv);
        } finally {
            ZonePoortConfig.TEST = null;
            Z11VerhaalRegistry.vergeet(p);
            Questlog.wisAlles(p);
            Spelers.zetLevel(p, 1);
            p.getInventory().clearContent();
        }
        helper.succeed();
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

    private static void Haken(ServerPlayer p, String gebied) {
        nl.juiced.guhs.feature.vadsrijk.kern.Haken.GEBIED_BETREDEN.forEach(h -> h.accept(p, gebied));
    }

    /** Completes one objective through the hook it really uses in game (the stand-ins for absent slices included). */
    private static void doe(GameTestHelper helper, ServerPlayer p, Quest q, Quest.Doel d, int x) {
        switch (d.type()) {
            case PRAAT -> klik(helper, p, d.doel(), x);
            case GEBIED -> {
                if (d.doel().startsWith("poi:")) {
                    op(helper, p, Z11VerhaalPlekken.poi(d.doel().substring(4)));
                } else {
                    Haken(p, d.doel());
                }
            }
            case KAMPVUUR -> nl.juiced.guhs.feature.vadsrijk.kern.Haken.KAMPVUUR.forEach(h -> h.accept(p, QuestPlek.pos(helper.getLevel(), d.plek())));
            case MELD -> meld(helper, p, q, d, x);
            case GEHEIM -> geheim(helper, p, q, d);
            case VERZAMEL -> {
                Z11VerhaalPlekken.Vondst v = Z11VerhaalPlekken.VONDSTEN.values().stream().filter(y -> y.doel().equals(d.doel())).findFirst().orElse(null);
                if (v != null) {
                    pak(helper, p, d.doel(), new LinkedHashMap<>(Vondsten.mist(p, d)));
                } else {
                    Questlog.geef(p, new ItemStack(Questlog.item(d.doel()), d.n()));   // (a drop)
                }
                Questlog.kijkLive(p);
            }
            default -> Questlog.tel(p, d.type(), y -> y == d, d.n());   // (cheering up: kern's own hook)
        }
    }

    private static void geheim(GameTestHelper helper, ServerPlayer p, Quest q, Quest.Doel d) {
        switch (d.doel()) {
            case "teller:zone11_briefje" -> {
                for (int n = 1; n <= 28; n++) {
                    Z11Vondsten.vindBriefje(p, n);
                }
            }
            case "teller:zone11_brieven" -> pak(helper, p, d.doel(), new LinkedHashMap<>(Vondsten.mist(p, d)));
            default -> pak(helper, p, d.doel(), new LinkedHashMap<>(Vondsten.mist(p, d)));
        }
        Questlog.kijkLive(p);
    }

    private static void meld(GameTestHelper helper, ServerPlayer p, Quest q, Quest.Doel d, int x) {
        if (!d.doel().startsWith(Z11Ids.MELD + ":")) {   // a game's own meld: its stand-in at the spot
            op(helper, p, QuestPlek.pos(helper.getLevel(), d.plek()));
            for (int i = 0; i < d.n() && !Questlog.doelKlaar(p, q, q.doelen().indexOf(d)); i++) {
                Z11Haken.vergeetBij(p);
                op(helper, p, QuestPlek.pos(helper.getLevel(), d.plek()));
            }
            return;
        }
        String m = d.doel().substring(Z11Ids.MELD.length() + 1);
        if (m.startsWith("voer_") || m.equals("volle_haak")) {
            for (int i = 0; i < d.n(); i++) {
                NpcApi.meld(p, Z11Ids.MELD, m);   // (the wezens slice: feeding, a gift in a hook)
            }
            return;
        }
        if (m.matches("ring[1-4]")) {
            int n = m.charAt(4) - '0';
            Keizersringen.geef(p, Z11Ids.RINGEN.get(n - 1));
            pak(helper, p, d.doel(), Map.of("zone11_vatting_" + n, Z11VerhaalPlekken.poi("zone11_vatting_" + n)));
            return;
        }
        Z11VerhaalPlekken.MeldPlek mp = Z11VerhaalPlekken.meldPlek(q.id(), m);
        if (mp != null) {
            int i = q.doelen().indexOf(d);
            for (int k = 0; k < mp.plekken().size() + 1 && Questlog.actief(p, q.id()) && !Questlog.doelKlaar(p, q, i); k++) {
                switch (mp.soort()) {
                    case "klik" -> {
                        Map<String, BlockPos> mis = new LinkedHashMap<>(Z11Haken.missend(p, d.doel()));
                        if (mis.isEmpty()) {
                            return;
                        }
                        var e = mis.entrySet().iterator().next();
                        pak(helper, p, d.doel(), Map.of(e.getKey(), e.getValue()));
                        Z11Keuze.losOp(p);
                        Z11Verhaal.spoel(p);
                    }
                    case "npc" -> {
                        Map<String, BlockPos> mis = Z11Haken.missend(p, d.doel());
                        if (mis.isEmpty()) {
                            return;
                        }
                        klik2(helper, p, mis.keySet().iterator().next(), x);
                        Z11Keuze.losOp(p);
                        Z11Verhaal.spoel(p);
                        Praat.vergeet(p);
                    }
                    default -> {
                        Map<String, BlockPos> mis = Z11Haken.missend(p, d.doel());
                        if (mis.isEmpty()) {
                            return;
                        }
                        op(helper, p, mis.values().iterator().next());
                        Z11Keuze.losOp(p);
                        Z11Verhaal.spoel(p);
                    }
                }
            }
            return;
        }
        // the Java-side ones: the games, the field bosses, the raid, the finale, hq18's way home
        String spot = switch (m) {
            case "geefronde", "leidingpuzzel", "loket", "posters" -> Z11Haken.SPEL.get(m)[1];
            case "kudde_vol", "pomp_vol", "kolos_vol", "vingerwacht_vol" -> Z11Haken.BAZEN.get(m)[1];
            case "raid_klaar" -> "zone11_raid_ingang";
            case "finale_klaar" -> "zone11_finale_ingang";
            case "rit", "bloeiwegen" -> "zone11_laatste_tree";
            default -> "zone11_troonbalkon";
        };
        for (int i = 0; i < 3 && !Questlog.doelKlaar(p, q, q.doelen().indexOf(d)); i++) {
            Z11Haken.vergeetBij(p);
            op(helper, p, Z11VerhaalPlekken.poi(spot));
            Praat.vergeet(p);
            Z11Haken.langzaam(p);
            Z11Verhaal.spoel(p);
        }
    }

    private static void klik(GameTestHelper helper, ServerPlayer p, String npc, int x) {
        klik2(helper, p, npc, x);
        QuestMotor.afronden(p);
        Praat.vergeet(p);
        Z11Verhaal.spoel(p);
    }

    /** A click whose question stays open. */
    private static void klik2(GameTestHelper helper, ServerPlayer p, String npc, int x) {
        Praat.vergeet(p);
        RijkGuh g = guh(helper, npc, x);
        QuestMotor.klik(p, g);
        g.discard();
    }

    private static void pak(GameTestHelper helper, ServerPlayer p, String doel, Map<String, BlockPos> plekken) {
        Vec3 was = p.position();
        for (Map.Entry<String, BlockPos> e : plekken.entrySet()) {
            if (e.getValue() == null) {
                continue;
            }
            p.setPos(Vec3.atBottomCenterOf(e.getValue()));
            nl.juiced.guhs.feature.vadsrijk.kern.scene.RijkScenes.vergeet(p);
            var soort = Vondsten.alle().get(doel);
            if (soort != null && !soort.mist().apply(p).containsKey(e.getKey())) {
                continue;   // (picked before, for another quest: not there now)
            }
            boolean wil = Z11Haken.wil(p, doel);
            helper.assertTrue(Vondsten.pak(p, doel, e.getKey()) || !wil, "a right-click picks up " + doel + " " + e.getKey());
            Z11Keuze.losOp(p);
            Z11Verhaal.spoel(p);
            Praat.vergeet(p);
        }
        p.setPos(was.x, was.y, was.z);
    }

    /** Stands the player at b for one check of the zone-11 hooks, then back. */
    private static void op(GameTestHelper helper, ServerPlayer p, BlockPos b) {
        if (b == null) {
            return;
        }
        Vec3 was = p.position();
        Praat.vergeet(p);
        Z11Keuze.vergeet(p);
        Z11Haken.vergeetBij(p);
        p.setPos(b.getX() + 0.5, b.getY(), b.getZ() + 0.5);
        Z11Haken.stap(p, helper.getLevel());
        if (!Z11Keuze.open(p)) {
            Praat.vergeet(p);
        } else {
            Z11Keuze.losOp(p);
        }
        Z11Verhaal.spoel(p);
        p.setPos(was.x, was.y, was.z);
    }

    private static RijkGuh guh(GameTestHelper helper, String id, int x) {
        RijkGuh g = helper.spawn(Npcs.type(id), new BlockPos(1 + x % 3, 1, 1 + (x / 3) % 3));
        g.stelIn(Npcs.van(id));
        return g;
    }
}
