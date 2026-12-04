package nl.juiced.guhs.feature.vadsrijk.zone10.verhaal;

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
import nl.juiced.guhs.feature.vadsrijk.zone10.Z10Ids;
import nl.juiced.guhs.feature.vadsrijk.zone10.Z10Stand;
import nl.juiced.guhs.feature.vadsrijk.zone10.wereld.Z10WereldPlekken;
import nl.juiced.guhs.feature.vadsrijk.zone7.raid.Keizersringen;
import nl.juiced.guhs.feature.vadsrijk.zonepoort.ZonePoort;
import nl.juiced.guhs.feature.vadsrijk.zonepoort.ZonePoortConfig;
import nl.juiced.guhs.feature.verhaal.Praat;
import nl.juiced.guhs.gametest.GuhMockPlayer;
import nl.juiced.guhs.gametest.GuhTest;

/**
 * Zone 10's story: every step has a who and a where; the whole zone through its real hooks with NONE of the other zone-10 slices (their
 * stand-ins); the state flags of Z10Stand at the right moments; the Gelukssteentjes and De Gelukswand; the book page to 100 %.
 * Run: {@code runGameTestServer -Pgt=Z10Verhaal,Z10Tracker,Z10Contract}.
 */
public class Z10VerhaalGameTests {
    private static final String B = "zone10_verhaal";
    /** The actions of the other zone-10 slices (taken away for the stand-in tests). */
    private static final List<String> ANDEREN = List.of(Z10Ids.ACTIE_SPEL, Z10Ids.ACTIE_RIJDIER, Z10Ids.ACTIE_HUISDIER, Z10Ids.ACTIE_KERKER, Z10Ids.ACTIE_RAID,
            Z10Ids.ACTIE_HART, Z10Ids.ACTIE_DECOR);

    private static List<Quest> z10() {
        return Z10Ids.QUESTS.stream().map(Quests::van).toList();
    }

    private static ServerPlayer speler(GameTestHelper helper) {
        ServerPlayer p = GuhMockPlayer.of(helper);
        Questlog.wisAlles(p);
        Z10VerhaalRegistry.vergeet(p);
        ZonePoortConfig.TEST = 10;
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
        Z10VerhaalRegistry.vergeet(p);
        Questlog.wisAlles(p);
        Praat.vergeet(p);
        QuestMotor.vergeet(p);
        Spelers.data(p).extra.remove("zonepoort");
        Spelers.data(p).extra.remove("keizersringen");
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
        List<Quest> z10 = z10();
        eis(fout, "43 quests, 8 main", z10.size() == 43 && z10.stream().allMatch(java.util.Objects::nonNull) && z10.stream().filter(Quest::hoofd).count() == 8);
        eis(fout, "at least 50 people: " + Z10VerhaalPlekken.NPC.size(), Z10VerhaalPlekken.NPC.size() >= 50);
        eis(fout, "every NPC of Z10Ids has a spot (the raid places Fluister and Hendel)", Z10Ids.NPCS.stream()
                .filter(n -> !n.equals("zone10_fluister") && !n.equals("zone10_hendel")).allMatch(Z10VerhaalPlekken.NPC::containsKey));
        for (String id : Z10VerhaalPlekken.NPC.keySet()) {
            NpcDef d = Npcs.van(id);
            eis(fout, "NPC " + id + " registered", d != null && d.plek() != null);
            if (d == null) {
                continue;
            }
            eis(fout, "NPC " + id + ": name + where + lines", t.has(d.naamKey()) && t.has("vadsrijk.npc.plek.npc." + id) && t.has("vadsrijk.npc.praat." + id + ".3"));
            BlockPos b = d.plek();
            eis(fout, "NPC " + id + " stands in zone 10: " + b, Z10VerhaalPlekken.zone10(b.getX(), b.getY(), b.getZ()));
        }
        for (String id : Z10Zicht.ids()) {
            eis(fout, id + " can be hidden per player", Npcs.van(id) != null && Npcs.type(id) != nl.juiced.guhs.feature.vadsrijk.npc.NpcRegistry.GUH.get());
        }
        for (Quest q : z10) {
            for (String wie : List.of(q.gever(), q.inleveren())) {
                eis(fout, q.id() + ": who (" + wie + ")", Npcs.van(wie) != null);
            }
            eis(fout, q.id() + ": texts", t.has(q.titelKey()) && t.has(q.tekstKey()) && t.has(q.sleutel() + ".bezig") && !q.aanbod().isEmpty() && !q.klaar().isEmpty());
            eis(fout, q.id() + ": advised level 84-91, is " + q.lv(), q.lv() >= 84 && q.lv() <= 91);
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
                eis(fout, q.id() + " step " + i + " target in zone 10: " + b, b == null || Z10VerhaalPlekken.zone10(b.getX(), b.getY(), b.getZ()));
                if (d.type() == Quest.Doel.Type.VERZAMEL) {
                    eis(fout, q.id() + ": item " + d.doel(), Questlog.item(d.doel()) != Items.AIR);
                }
                if (d.type() == Quest.Doel.Type.OPVROLIJK) {   // (a hunt is never sent into a town or a rest area)
                    Z10WereldPlekken.Gebied g = Z10WereldPlekken.gebied(d.plek().substring(d.plek().indexOf(':') + 1));
                    eis(fout, q.id() + " step " + i + ": hunting ground " + d.plek(), d.plek().startsWith("gebied:") && g != null && !g.veilig());
                }
            }
        }
        for (String id : Z10Ids.SCENES) {
            Z10Verhaal.Def d = Z10Verhaal.SCENES.get(id);
            eis(fout, "scene " + id, d != null && t.has(Z10Verhaal.Z + "scene." + id + ".titel"));
            for (int i = 0; d != null && i < d.regels(); i++) {
                eis(fout, "scene " + id + " line " + i, t.has(Z10Verhaal.regelKey(id, i)));
            }
        }
        eis(fout, "a camera for hartslag, poort_open, troonzaal10; keukenkatje walks",
                Z10Verhaal.SCENES.entrySet().stream().filter(e -> !e.getValue().camera().isEmpty() && !e.getValue().camera().equals(Z10Verhaal.HERINNERING))
                        .map(Map.Entry::getKey).sorted().toList().equals(List.of("hartslag", "poort_open", "troonzaal10"))
                        && Z10Verhaal.SCENES.get("keukenkatje").camera().equals(Z10Verhaal.HERINNERING));
        for (Map.Entry<String, Integer> e : Z10Ids.TELLERS.entrySet()) {
            if (e.getKey().equals("zone10_steentje")) {
                continue;
            }
            int n = Z10VerhaalPlekken.VONDST.getOrDefault(e.getKey().substring(7), Map.of()).size();
            eis(fout, e.getKey() + ": " + n + " spots", n == e.getValue());
        }
        eis(fout, "21 steentjes, 4 treasures, 5 letters, 8 campfires", Z10VerhaalPlekken.STEENTJE.size() == 21 && Z10VerhaalPlekken.SCHAT.size() == 4
                && Z10VerhaalPlekken.BRIEF.size() == 5 && Z10VerhaalPlekken.KAMPVUREN.size() == 8);
        for (int n = 1; n <= 21; n++) {
            eis(fout, "steentje " + n, t.has(Z10Verhaal.Z + "steentje." + n + ".gezicht") && t.has(Z10Verhaal.Z + "steentje." + n + ".achter"));
        }
        for (String g : Z10Gids.PAGINAS) {
            eis(fout, "gids " + g, t.has("vadsrijk.npc.gids." + g + ".titel") && t.has("vadsrijk.npc.gids." + g + ".tekst"));
        }
        eis(fout, "the forgotten realm's page only after hq04", !Z10Gids.zichtbaar("zone10_vergeten_rijk", "zone10_hq03_nepkristal")
                && Z10Gids.zichtbaar("zone10_vergeten_rijk", "zone10_rijk_gevonden") && !Z10Gids.zichtbaar("zone10_holle_berg", "z9_x"));
        for (String titel : Z10Ids.TITELS) {
            eis(fout, "title " + titel, t.has("gui.guhs.titels.naam." + titel));
        }
        eis(fout, "the boat's track", nl.juiced.guhs.feature.vadsrijk.zone8.beweging.Banen.van(Z10Boot.HEEN) != null
                && nl.juiced.guhs.feature.vadsrijk.zone8.beweging.Banen.van(Z10Boot.TERUG) != null);
        af(helper, fout);
    }

    /** All 43 quests through their real hooks, with none of the other zone-10 slices (their stand-ins; the creatures counted by hand). */
    @GuhTest(template = "empty", batch = B, timeoutTicks = 1600)
    public static void allesZonderAndereSlices(GameTestHelper helper) {
        ServerPlayer p = speler(helper);
        var weg = zonderAnderen();
        try {
            Z10VerhaalRegistry.klaarzetten(p, 84);
            List<Quest> open = new ArrayList<>(z10());
            int x = 0;
            for (int ronde = 0; ronde < 12 && !open.isEmpty(); ronde++) {
                for (Quest q : List.copyOf(open)) {
                    if (!q.na().stream().allMatch(n -> Questlog.klaar(p, n))) {
                        continue;
                    }
                    helper.assertTrue(Questlog.beschikbaar(p, q), q.id() + " may be taken");
                    Praat.vergeet(p);
                    RijkGuh g = guh(helper, q.gever(), x++);
                    for (int i = 0; i < 8 && Questlog.status(p, q.id()) == 0; i++) {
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
                    Z10Verhaal.spoel(p);
                    inl.discard();
                    p.getInventory().clearContent();
                    open.remove(q);
                }
                Z10Haken.langzaam(p);
                Z10Verhaal.spoel(p);
            }
            helper.assertTrue(open.isEmpty(), "left: " + open.stream().map(Quest::id).toList());
            for (String v : List.of(Z10Ids.VLAG_ONDERDAK, Z10Ids.VLAG_SMOKKELROUTE, Z10Ids.VLAG_PUIN, Z10Ids.VLAG_HIEL, Z10Ids.VLAG_RIJK, Z10Ids.VLAG_KONINGSVUUR,
                    Z10Ids.VLAG_HART, Z10Ids.VLAG_DUIM_OM, Z10Ids.VLAG_LUIK, Z10Ids.VLAG_KLAAR)) {
                helper.assertTrue(Z10Stand.vlag(p, v), "state flag " + v);
            }
            helper.assertTrue(Keizersringen.heeft(p, Z10Ids.RING), "the Duim's ring");
        } finally {
            QuestMotor.ACTIES.putAll(weg);
            klaar(p);
        }
        helper.succeed();
    }

    /** The steentjes: found per player, laid back in the wall (also before ga3, they count once it runs), keepsakes at 7, 14, 21. */
    @GuhTest(template = "empty", batch = B)
    public static void steentjesEnWand(GameTestHelper helper) {
        ServerPlayer p = speler(helper);
        List<String> fout = new ArrayList<>();
        try {
            Z10VerhaalRegistry.klaarzetten(p, 84);
            op(helper, p, Z10VerhaalPlekken.STEENTJE.get(5));
            eis(fout, "not found by walking up to it (it is an object you click)", !Z10Stand.steentje(p, 5));
            p.setPos(Vec3.atBottomCenterOf(Z10VerhaalPlekken.STEENTJE.get(5)));
            eis(fout, "picked up with a right-click", nl.juiced.guhs.feature.vadsrijk.vondst.Vondsten.pak(p, Z10Vindbaar.STEENTJE, "steentje_5"));
            eis(fout, "found once", Z10Stand.steentje(p, 5) && Z10Stand.steentjes(p) == 1 && !Z10Stand.inWand(p, 5)
                    && !nl.juiced.guhs.feature.vadsrijk.vondst.Vondsten.pak(p, Z10Vindbaar.STEENTJE, "steentje_5"));
            for (int n = 1; n <= 7; n++) {
                Z10Vondsten.vindSteentje(p, n);
            }
            eis(fout, "seven: the little bag", p.getInventory().contains(new ItemStack(Z10VerhaalRegistry.item("steentjeszakje"))));
            op(helper, p, Z10VerhaalPlekken.poi("zone10_gelukswand"));
            eis(fout, "the wall asks", Z10Keuze.open(p));
            Z10Keuze.losOp(p);
            eis(fout, "seven in the wall", java.util.stream.IntStream.rangeClosed(1, 7).allMatch(n -> Z10Stand.inWand(p, n)) && !Z10Stand.inWand(p, 8));
            Z10VerhaalRegistry.naar(p, Quests.van("zone10_ga3_gelukswand"));
            Z10Haken.langzaam(p);
            eis(fout, "laid before the quest: they count", Z10Haken.stand(p, "zone10:gelukswand") == 7);
            for (int n = 8; n <= 21; n++) {
                Z10Vondsten.vindSteentje(p, n);
            }
            Z10Vondsten.leg(p, java.util.stream.IntStream.rangeClosed(8, 21).boxed().toList());
            eis(fout, "21 laid: the step is done", Questlog.doelKlaar(p, Quests.van("zone10_ga3_gelukswand"), 0));
            eis(fout, "the wall keepsake", p.getInventory().contains(new ItemStack(Z10VerhaalRegistry.item("gelukswandje"))));
        } finally {
            klaar(p);
        }
        af(helper, fout);
    }

    /** The book page: every category named, a new player has nothing, everything can be reached. */
    @GuhTest(template = "empty", batch = B)
    public static void boekTotHonderd(GameTestHelper helper) {
        ServerPlayer p = speler(helper);
        Language t = Language.getInstance();
        List<String> fout = new ArrayList<>();
        try {
            Voltooiing.ZoneBoek z = Voltooiing.zone(Z10Ids.BOEK);
            eis(fout, "the page and the title", z != null && t.has(z.naamKey()) && t.has("gui.guhs.titels.naam." + z.titelId()) && z.beloning() == 200000);
            Map<String, Integer> wil = Map.ofEntries(Map.entry("hoofd", 8), Map.entry("zij", 35), Map.entry("steentjes", 21), Map.entry("kampvuur", 8),
                    Map.entry("uitkijk", 7), Map.entry("schat", 4), Map.entry("geheim", 5), Map.entry("baas", 2), Map.entry("kerker", 2), Map.entry("brieven", 5),
                    Map.entry("spelen", 4));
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
            eis(fout, "no travel yet", Z10Reizen.slot(p) != null && !Z10Reizen.magZien(p));
            nl.juiced.guhs.feature.vadsrijk.kern.Haken.GEBIED_BETREDEN.forEach(h -> h.accept(p, "zone10_onderdak"));
            eis(fout, "been in Onderdak: travel", Z10Reizen.slot(p) == null && Z10Stand.vlag(p, Z10Ids.VLAG_ONDERDAK));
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

    /** Completes one objective through the hook it really uses in game (the stand-ins for absent slices included). */
    private static void doe(GameTestHelper helper, ServerPlayer p, Quest q, Quest.Doel d, int x) {
        switch (d.type()) {
            case PRAAT -> klik(helper, p, d.doel(), x);
            case GEBIED -> {
                if (d.doel().startsWith("poi:")) {
                    op(helper, p, Z10VerhaalPlekken.poi(d.doel().substring(4)));
                } else {
                    nl.juiced.guhs.feature.vadsrijk.kern.Haken.GEBIED_BETREDEN.forEach(h -> h.accept(p, d.doel()));
                }
            }
            case KAMPVUUR -> nl.juiced.guhs.feature.vadsrijk.kern.Haken.KAMPVUUR.forEach(h -> h.accept(p, Z10VerhaalPlekken.KAMPVUUR.get(d.doel())));
            case MELD -> meld(helper, p, q, d, x);
            case GEHEIM -> pak(helper, p, d.doel(), Z10VerhaalPlekken.VONDST.get(d.doel().substring(14)));
            case VERZAMEL -> {
                String soort = d.doel().endsWith("zingend_erts") ? "erts" : d.doel().substring(d.doel().lastIndexOf('_') + 1);
                if (d.kans() == 0 && Z10VerhaalPlekken.VONDST.containsKey(soort)) {
                    for (int i = 0; i < 2 && !Questlog.allesKlaar(p, q) && p.getInventory().countItem(Questlog.item(d.doel())) < d.n(); i++) {
                        pak(helper, p, d.doel(), Z10VerhaalPlekken.VONDST.get(soort));
                    }
                } else {
                    Questlog.geef(p, new ItemStack(Questlog.item(d.doel()), d.n()));   // (a drop)
                }
                Questlog.kijkLive(p);
            }
            case BAAS -> {   // (no bazen slice: the stand-in at the arena; with it, the real boss counts by kern's own hook)
                op(helper, p, Z10VerhaalPlekken.poi(d.plek().substring(d.plek().indexOf(':') + 1)));
                if (net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.containsKey(net.minecraft.resources.Identifier.parse(d.doel()))) {
                    Questlog.tel(p, d.type(), y -> y == d, d.n());
                }
            }
            default -> Questlog.tel(p, d.type(), y -> y == d, d.n());   // (cheering up: kern's own hook)
        }
    }

    private static void meld(GameTestHelper helper, ServerPlayer p, Quest q, Quest.Doel d, int x) {
        String m = d.doel().substring(d.doel().indexOf(':') + 1);
        switch (m) {
            case "wachtwoord", "wachtersoep", "pakje", "kaarsvet", "vleermuissok" -> klik(helper, p, d.plek().substring(4), x);
            case "raadsel" -> {
                klik2(helper, p, "zone10_dichtbij", x);
                helper.assertTrue(Z10Keuze.open(p), "Dichtbij asks a riddle");
                Z10Keuze.kies(p, 2);   // (wrong for the first one: he asks again)
                helper.assertTrue(Z10Keuze.open(p) && Z10Haken.stand(p, d.doel()) == 0, "a wrong answer: the same riddle again");
                for (int i = 0; i < 3 && Z10Haken.wil(p, d.doel()); i++) {
                    if (!Z10Keuze.open(p)) {
                        klik2(helper, p, "zone10_dichtbij", x);
                    }
                    Z10Keuze.losOp(p);
                }
            }
            case "poort" -> {
                for (int i = 0; i < 3; i++) {
                    klik2(helper, p, "zone10_poortbeeld_" + (i + 1), x);
                    Z10Keuze.losOp(p);
                }
            }
            case "sokken" -> Z10Haken.SOKKEN.forEach(s -> klik(helper, p, s, x));
            case "brief" -> {
                Questlog.zetVlag(p, Z10Ids.VLAG_DUIM_OM, true);   // (two lie there only after the raid)
                Z10VerhaalPlekken.BRIEF.forEach((id, b) -> {
                    boolean had = Z10Verhaal.heeftBrief(p, id), wil = Z10Haken.wil(p, d.doel());   // (found earlier, walking past: it counts)
                    op(helper, p, b);
                    helper.assertTrue(had || !wil || !Z10Verhaal.heeftBrief(p, id), "ga2 runs: letter " + id + " is clicked, not walked up to");
                });
                pak(helper, p, d.doel(), new java.util.LinkedHashMap<>(nl.juiced.guhs.feature.vadsrijk.vondst.Vondsten.mist(p, d)));
            }
            case "kiezels", "flapoor" -> pak(helper, p, d.doel(), new java.util.LinkedHashMap<>(nl.juiced.guhs.feature.vadsrijk.vondst.Vondsten.mist(p, d)));
            case "gelukswand" -> {
                for (int n = 1; n <= 21; n++) {
                    Z10Vondsten.vindSteentje(p, n);
                }
                op(helper, p, Z10VerhaalPlekken.poi("zone10_gelukswand"));
                Z10Keuze.losOp(p);
            }
            case "raid_klaar" -> op(helper, p, Z10VerhaalPlekken.poi("zone10_raid_ingang"));   // (no raid slice: the stand-in at its entrance)
            case "hiel" -> {
                op(helper, p, Z10VerhaalPlekken.poi("zone10_hiel"));
                Z10Keuze.kies(p, 0);   // (knock, knock: not yet)
                op(helper, p, Z10VerhaalPlekken.poi("zone10_hiel"));
                Z10Keuze.losOp(p);
            }
            case "aflossing" -> {
                for (int i = 0; i < 20; i++) {
                    bij(helper, p, "zone10_wachtpost");
                }
            }
            case "sluip" -> {
                op(helper, p, Z10VerhaalPlekken.poi("zone10_sluip"));   // (seen the first time)
                op(helper, p, Z10VerhaalPlekken.poi("zone10_sluip"));
            }
            case "meevaren", "terugvaren" -> op(helper, p, Z10VerhaalPlekken.poi(d.plek().substring(4)));
            default -> {
                if (d.doel().startsWith(Z10Ids.MELD_SPEL)) {
                    op(helper, p, Z10VerhaalPlekken.poi(d.plek().substring(4)));
                    return;
                }
                List<String> plekken = Z10Haken.PLEKKEN.getOrDefault(q.id(), Map.of()).get(m);
                for (int i = 0; i < d.n() + 1 && Z10Haken.wil(p, d.doel()); i++) {
                    String poi = plekken != null && i < plekken.size() ? plekken.get(i) : d.plek().substring(4);
                    op(helper, p, Z10VerhaalPlekken.poi(poi));
                    Z10Keuze.losOp(p);
                    Z10Verhaal.spoel(p);
                }
            }
        }
    }

    private static void klik(GameTestHelper helper, ServerPlayer p, String npc, int x) {
        klik2(helper, p, npc, x);
        QuestMotor.afronden(p);
        Praat.vergeet(p);
        Z10Verhaal.spoel(p);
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
            p.setPos(Vec3.atBottomCenterOf(e.getValue()));
            nl.juiced.guhs.feature.vadsrijk.kern.scene.RijkScenes.vergeet(p);
            var soort = nl.juiced.guhs.feature.vadsrijk.vondst.Vondsten.alle().get(doel);
            if (soort != null && !soort.mist().apply(p).containsKey(e.getKey())) {
                continue;   // (picked before, for another quest: not there now)
            }
            boolean wil = Z10Haken.wil(p, doel);
            helper.assertTrue(nl.juiced.guhs.feature.vadsrijk.vondst.Vondsten.pak(p, doel, e.getKey()) || !wil, "a right-click picks up " + doel + " " + e.getKey());
            Z10Verhaal.spoel(p);
            Praat.vergeet(p);
        }
        p.setPos(was.x, was.y, was.z);
    }

    /** Stands the player at b for one check of the zone-10 hooks, then back. */
    private static void op(GameTestHelper helper, ServerPlayer p, BlockPos b) {
        if (b == null) {
            return;
        }
        Vec3 was = p.position();
        Praat.vergeet(p);
        Z10Keuze.vergeet(p);
        Z10Haken.vergeetBij(p);
        p.setPos(b.getX() + 0.5, b.getY(), b.getZ() + 0.5);
        Z10Haken.stap(p, helper.getLevel());
        if (!Z10Keuze.open(p)) {
            Praat.vergeet(p);
        }
        Z10Verhaal.spoel(p);
        p.setPos(was.x, was.y, was.z);
    }

    /** One check at a spot, the timers kept. */
    private static void bij(GameTestHelper helper, ServerPlayer p, String poi) {
        BlockPos b = Z10VerhaalPlekken.poi(poi);
        Vec3 was = p.position();
        p.setPos(b.getX() + 0.5, b.getY(), b.getZ() + 0.5);
        Z10Haken.verhaal(p, helper.getLevel());
        p.setPos(was.x, was.y, was.z);
    }

    private static RijkGuh guh(GameTestHelper helper, String id, int x) {
        RijkGuh g = helper.spawn(Npcs.type(id), new BlockPos(1 + x % 3, 1, 1 + (x / 3) % 3));
        g.stelIn(Npcs.van(id));
        return g;
    }

    /** (unused helper kept for symmetry with zone 9: a quest set done by hand) */
    static void klaarQuest(ServerPlayer p, String id) {
        CompoundTag qs = Questlog.data(p).getCompoundOrEmpty("q").copy();
        CompoundTag t = new CompoundTag();
        t.putInt("s", Questlog.KLAAR);
        qs.put(id, t);
        Questlog.data(p).put("q", qs);
        NpcApi.meld(p, "zone10", "");
    }
}
