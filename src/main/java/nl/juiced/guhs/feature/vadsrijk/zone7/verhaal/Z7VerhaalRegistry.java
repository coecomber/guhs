package nl.juiced.guhs.feature.vadsrijk.zone7.verhaal;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;

import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.feature.vadsrijk.ambacht.Ambacht;
import nl.juiced.guhs.feature.vadsrijk.ambacht.AmbachtSchermen;
import nl.juiced.guhs.feature.vadsrijk.economie.RijdierSoort;
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;
import nl.juiced.guhs.feature.vadsrijk.kern.Vadsrijk;
import nl.juiced.guhs.feature.vadsrijk.npc.Npcs;
import nl.juiced.guhs.feature.vadsrijk.npc.Quest;
import nl.juiced.guhs.feature.vadsrijk.npc.QuestMotor;
import nl.juiced.guhs.feature.vadsrijk.npc.Questlog;
import nl.juiced.guhs.feature.vadsrijk.npc.Quests;
import nl.juiced.guhs.feature.vadsrijk.npc.Reiskaart;
import nl.juiced.guhs.feature.vadsrijk.opslag.Bank;
import nl.juiced.guhs.feature.vadsrijk.voltooiing.Voltooiing;
import nl.juiced.guhs.feature.vadsrijk.voltooiing.Voltooiing.Categorie;
import nl.juiced.guhs.feature.vadsrijk.voltooiing.Voltooiing.Ding;
import nl.juiced.guhs.feature.vadsrijk.voltooiing.ZoneBoeken;
import nl.juiced.guhs.feature.vadsrijk.wereld.WereldPlekken;

/**
 * Het Vadsrijk zone 7 "Vadswatt", slice verhaal (112-z7-verhaal): the story "De Stille Stad" (lv 62-70). The NPC guhs
 * ({@link Z7Npcs}), the scenes, travel and the end ({@link Z7Verhaal}), the quest hooks, fallbacks and secrets ({@link Z7Haken})
 * and a small API ({@link Z7VerhaalApi}). It reuses zone 1's quest system: the quests are data in
 * data/guhs/vadsrijk/npc/quests_z7.json. Texts and quests: tools/features/vadsrijk_u_z7verhaal.py. Every coordinate:
 * {@link Z7VerhaalPlekken} (tools/vadsrijk/zone7/verhaalplek7.py).
 * <p>Also here: the zone-7 page of the Verkenningsboek, the bank / teachers / travel choices and the dev commands
 * {@code /guhs vadsrijk z7verhaal ...}.
 */
public final class Z7VerhaalRegistry {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Guhs.MODID);
    public static final Map<String, DeferredItem<Item>> QUEST_ITEMS = new LinkedHashMap<>();
    static {
        for (String id : new String[] {"tandwielveer", "spoeldraad", "schroot", "brief", "wrakdeel", "hoed", "poster", "noot", "koekjes", "grauwe_brief",
                "eerste_guhrad"}) {
            QUEST_ITEMS.put(id, ITEMS.registerSimpleItem("vr_z7_npc_" + id, () -> new Item.Properties().stacksTo(16)));
        }
        // 1.11.6: the 3D objects you see in the world (vondst.VondstLook, data vondsten/z7.json); never given to a player
        for (String id : new String[] {"hoed", "poster", "aanplakbord", "brief", "grauwe_brief", "bladmuziek", "schroot", "propeller", "stuurklep", "fluitje",
                "theepot", "mengketel", "gereedschap", "vliegpak"}) {
            ITEMS.registerSimpleItem("vr_z7_vd_" + id);
        }
    }

    /** Teachers -> their craft (they open t-ambacht's workshop like the other towns: QuestMotor.EXTRA). */
    static final Map<String, Ambacht> LEERMEESTERS = Map.of("z7_leermeester_smeden", Ambacht.SMEDEN, "z7_leermeester_naaien", Ambacht.SMEDEN,
            "z7_leermeester_koken", Ambacht.KOKEN, "z7_leermeester_brouwen", Ambacht.KOKEN);
    /** The captains/havenmeesters whose travel list gets Vadswatt (shown once the player may know it: QuestMotor.reisDoelen). */
    static final List<String> KAPITEINS = List.of("kapitein", "luchtschipper", "z2_kapitein", "z3_kapitein", "z5_havenmeester", "z6_zandloper");

    private Z7VerhaalRegistry() {
    }

    public static Item item(String id) {
        return QUEST_ITEMS.get(id).get();
    }

    public static void register(IEventBus modBus) {
        ITEMS.register(modBus);
        Z7Npcs.init();
        Z7Haken.registreer();
        Z7Vondsten.registreer();
        reizen();
        diensten();
        Voltooiing.registreer(new Voltooiing.ZoneBoek("zone7", "vadsrijk.voltooiing.zone.zone7", "vr_kenner_van_vadswatt", 140000,
                Z7VerhaalRegistry::boek));
        nl.juiced.guhs.world.TikWacht.post("Z7VerhaalRegistry:tick", e -> {
            Z7Haken.tick(e.getServer());
            Z7Verhaal.tick(e.getServer());
        });
        NeoForge.EVENT_BUS.addListener((RegisterCommandsEvent e) -> commando(e));
    }

    /** Vadswatt on the captains' lists; the travel map + zeppelin at the Luchtschiphaven, the zeppelin back at the hoeves mast. */
    static void reizen() {
        for (String kapitein : KAPITEINS) {
            List<String> l = new ArrayList<>(QuestMotor.REIZEN.getOrDefault(kapitein, List.of()));
            if (!l.isEmpty() && !l.contains("vadswatt")) {
                l.add("vadswatt");
                QuestMotor.REIZEN.put(kapitein, List.copyOf(l));
            }
        }
        optie("z7_propeller", new QuestMotor.ExtraOptie("vadsrijk.npc.optie.reiskaart", p -> true, Reiskaart::open));
        optie("z7_propeller", new QuestMotor.ExtraOptie("vadsrijk.npc.optie.vlieg.z7_hoeves", p -> true, p -> Z7Verhaal.zeppelin(p, true)));
        optie("z7_mastwachter", new QuestMotor.ExtraOptie("vadsrijk.npc.optie.vlieg.z7_stad", p -> true, p -> Z7Verhaal.zeppelin(p, false)));
        optie("z7_mastwachter", new QuestMotor.ExtraOptie("vadsrijk.npc.optie.reiskaart", p -> true, Reiskaart::open));
    }

    /** The bank (t-opslag) and the profession teachers (t-ambacht's workshops). */
    static void diensten() {
        Bank.bankier("z7_bankier");
        LEERMEESTERS.forEach((npc, a) -> optie(npc, new QuestMotor.ExtraOptie("vadsrijk.ambacht.optie.werk", p -> true,
                p -> AmbachtSchermen.werkplaats(p, a, npc))));
        optie("z7_leermeester_imkeren", new QuestMotor.ExtraOptie("vadsrijk.ambacht.optie.boek", p -> true,
                p -> AmbachtSchermen.boek(p, "recepten", Ambacht.VERZAMELEN)));
    }

    private static void optie(String npc, QuestMotor.ExtraOptie o) {
        QuestMotor.EXTRA.computeIfAbsent(npc, k -> new java.util.concurrent.CopyOnWriteArrayList<>()).add(o);
    }

    // ---- the Verkenningsboek page (i-voltooiing) ------------------------------------------------------------------------------------

    static List<Categorie> boek() {
        String T = ZoneBoeken.T;
        List<String> geb = Z7VerhaalPlekken.GEBIEDEN;
        List<Categorie> l = new ArrayList<>();
        l.add(new Categorie("hoofd", T + "cat.hoofd", "minecraft:writable_book", ZoneBoeken.quests(7, Quest.Soort.HOOFD)));
        l.add(new Categorie("zij", T + "cat.zij", "minecraft:paper", ZoneBoeken.quests(7, Quest.Soort.ZIJ)));
        List<Ding> geheim = new ArrayList<>(ZoneBoeken.geheimen(Z7Haken.SCHATTEN, Z7VerhaalPlekken.SCHAT, "vadsrijk.z7verhaal.schat.naam.", geb));
        geheim.addAll(ZoneBoeken.geheimen(Z7Haken.BRIEVEN, Z7VerhaalPlekken.BRIEF, "vadsrijk.z7verhaal.brief.naam.", geb));
        // the secret shaft of De Kopermijn with the very first Guhrad (kerker's meld z7:eerste_guhrad, side quest z7_s07)
        geheim.add(new Ding("z7_eerste_guhrad", "vadsrijk.z7verhaal.geheim.eerste_guhrad", "", T + "hint.ergens", "vadsrijk.kern.gebied.z7_kopermijn", true,
                p -> Questlog.klaar(p, "z7_s07_eerste_guhrad") ? Voltooiing.Staat.KLAAR : Voltooiing.Staat.NIETS, Z7VerhaalPlekken.poi("z7_eerste_guhrad")));
        l.add(new Categorie("geheim", T + "cat.geheim", "minecraft:chest", geheim));
        l.add(new Categorie("knuffel", T + "cat.knuffel", "minecraft:pink_wool",
                ZoneBoeken.geheimen(Z7Haken.KNUFFELS, Z7VerhaalPlekken.KNUFFEL, "vadsrijk.z7verhaal.knuffel.", geb)));
        l.add(new Categorie("baas", T + "cat.baas", "guhs:vr_kussenzwaard", List.of(
                ZoneBoeken.baas("stoomwals", "vadsrijk.z7verhaal.baas.stoomwals", "z7_hoeves", false, "z7_s08_stoomwals", "guhs:vr_z7_baas_stoomwals"),
                ZoneBoeken.baas("vonkenkoningin", "vadsrijk.z7verhaal.baas.vonkenkoningin", "z7_proefveld", false, "z7_s09_vonkenkoningin",
                        "guhs:vr_z7_baas_vonkenkoningin"),
                ZoneBoeken.baas("boorkop", "vadsrijk.z7verhaal.baas.boorkop", "z7_kopermijn", false, "z7_s06_kopermijn", "guhs:vr_z7_baas_boorkop"),
                ZoneBoeken.baas("grote_demper", "vadsrijk.z7verhaal.baas.grote_demper", "z7_vadswatt", false, Z7Haken.HQ04, "guhs:vr_z7_baas_grote_demper"),
                ZoneBoeken.baas("wijsneus", "vadsrijk.z7verhaal.baas.wijsneus", "z7_vadswatt", true, null, "guhs:vr_z7_baas_wijsneus"))));
        List<WereldPlekken.Uitkijk> uit = new ArrayList<>();
        for (String id : Z7VerhaalPlekken.UITKIJK_IDS) {
            uit.add(new WereldPlekken.Uitkijk(id, Z7VerhaalPlekken.poi(id)));
        }
        l.add(new Categorie("uitkijk", T + "cat.uitkijk", "minecraft:spyglass", ZoneBoeken.uitkijken(uit, geb)));
        l.add(new Categorie("kampvuur", T + "cat.kampvuur", "minecraft:campfire", ZoneBoeken.kampvuren(Z7VerhaalPlekken.KAMPVUREN, geb)));
        ZoneBoeken.dieren(l, 7, RijdierSoort.VADSFIETS, RijdierSoort.STOOMSTAPPER, RijdierSoort.STOOMPONY, RijdierSoort.TANDWIELSPIN);
        l.add(new Categorie("gebieden", T + "cat.gebieden", "minecraft:map", ZoneBoeken.gebieden(geb)));
        return l;
    }

    // ---- dev commands: /guhs vadsrijk z7verhaal ... ------------------------------------------------------------------------------

    static final String[] SCENES = {"brug", "bevel", "tram", "kerker", "leiding", "ontwaken", "verzegeld", "omroep", "wijsneus", "zeppelin", "brief",
            "klaar"};

    static void commando(RegisterCommandsEvent event) {
        LiteralArgumentBuilder<CommandSourceStack> z = Commands.literal("z7verhaal").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS));
        // klaarzetten: zones 1-6 done (main quests + flags), level 62; step 1 is offered by Brugwachter Klinkhamer
        z.then(Commands.literal("klaarzetten").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            klaarzetten(p);
            c.getSource().sendSuccess(() -> Component.literal("Zone 1-6 klaar + level 62. Stap 1 'De Ophaalbrug' krijg je bij Brugwachter Klinkhamer: "
                    + "/guhs vadsrijk z7verhaal tp klinkhamer"), false);
            return 1;
        }));
        for (String s : SCENES) {
            z.then(Commands.literal("scene").then(Commands.literal(s).executes(c -> {
                ServerPlayer p = c.getSource().getPlayerOrException();
                switch (s) {
                    case "brief" -> {
                        Questlog.map(p, Z7Haken.GEGEVEN).remove("brief_piepklep");
                        Z7Verhaal.brief(p, "piepklep");
                    }
                    case "klaar" -> {
                        Questlog.zetVlag(p, Z7Verhaal.VLAG_ZONE7, false);
                        Z7Verhaal.zone7Klaar(p);
                    }
                    case "zeppelin" -> Z7Verhaal.zeppelin(p, true);
                    default -> Z7Verhaal.speel(p, s, null);
                }
                return 1;
            })));
        }
        // quest skip: finish every main quest before the given one (1..5) and start it
        z.then(Commands.literal("quest").then(Commands.argument("stap", IntegerArgumentType.integer(1, Z7Haken.HOOFD.size())).executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            int n = IntegerArgumentType.getInteger(c, "stap");
            naarStap(p, n);
            c.getSource().sendSuccess(() -> Component.literal("Zone 7: hoofdquest " + n + " (" + Z7Haken.HOOFD.get(n - 1) + ") loopt nu."), false);
            return 1;
        })));
        // the current objective done at once (the tracker's step)
        z.then(Commands.literal("stap").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            String wat = stapKlaar(p);
            c.getSource().sendSuccess(() -> Component.literal(wat), false);
            return 1;
        }));
        // every ward chain done (with their rewards: the districts glow half, pets, the stoompony)
        z.then(Commands.literal("ketens").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            ketens(p);
            c.getSource().sendSuccess(() -> Component.literal("Alle vijf wijkketens klaar (met hun beloningen)."), false);
            return 1;
        }));
        // npc tp: to an NPC's spot (or a POI); "z7_" may be left out
        z.then(Commands.literal("tp").then(Commands.argument("wie", StringArgumentType.word()).suggests((c, b) -> {
            Z7VerhaalPlekken.NPC.keySet().forEach(k -> b.suggest(k.startsWith("z7_") ? k.substring(3) : k));
            Z7VerhaalPlekken.POI.keySet().forEach(k -> b.suggest("poi_" + k.substring(3)));
            return b.buildFuture();
        }).executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            String wie = StringArgumentType.getString(c, "wie");
            BlockPos b = wie.startsWith("poi_") ? Z7VerhaalPlekken.POI.get("z7_" + wie.substring(4))
                    : Z7VerhaalPlekken.NPC.containsKey(wie) ? Z7VerhaalPlekken.NPC.get(wie) : Z7VerhaalPlekken.NPC.get("z7_" + wie);
            if (b == null || !(p.level() instanceof ServerLevel sl) || !Vadsrijk.in(sl)) {
                c.getSource().sendFailure(Component.literal("Onbekend (of je bent niet in het Vadsrijk): " + wie));
                return 0;
            }
            p.teleport(new TeleportTransition(sl, new Vec3(b.getX() + 1.5, Npcs.vloer(sl, b), b.getZ() + 0.5), Vec3.ZERO, p.getYRot(), 0f,
                    TeleportTransition.DO_NOTHING));
            return 1;
        })));
        z.then(Commands.literal("vergeet").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            vergeet(p);
            c.getSource().sendSuccess(() -> Component.literal("Zone 7 vergeten (quests, geheimen, scenes, vlaggen)."), false);
            return 1;
        }));
        event.getDispatcher().register(nl.juiced.guhs.feature.vadsrijk.kern.VadsrijkCommando.wortel(z));
    }

    /** Zones 1-6 done (their main quests + flags), level 62. */
    static void klaarzetten(ServerPlayer p) {
        for (Quest q : Quests.alle().values()) {
            if (q.soort() == Quest.Soort.HOOFD && !q.id().startsWith("z7_") && !Questlog.klaar(p, q.id())) {
                if (Questlog.status(p, q.id()) == 0) {
                    Questlog.neemAan(p, q);
                }
                Questlog.voltooi(p, q);
            }
        }
        for (String vlag : List.of("zone1_klaar", "zone2_klaar", "zone3_klaar", "zone4_klaar", "zone5_klaar", "zone6_klaar", "z6_lijn_e_open")) {
            Questlog.zetVlag(p, vlag, true);
        }
        if (Spelers.level(p) < 62) {
            Spelers.zetLevel(p, 62);
        }
    }

    /** Every main quest before step n done (with its actions), step n taken (and its accept action run). */
    static void naarStap(ServerPlayer p, int n) {
        klaarzetten(p);
        for (int i = 0; i < n - 1; i++) {
            voltooi(p, Quests.van(Z7Haken.HOOFD.get(i)));
        }
        Quest q = Quests.van(Z7Haken.HOOFD.get(n - 1));
        for (String na : q == null ? List.<String>of() : q.na()) {
            if (na.startsWith("z7_")) {
                voltooi(p, Quests.van(na));
            }
        }
        if (q != null && Questlog.status(p, q.id()) == 0) {
            Questlog.neemAan(p, q);
            QuestMotor.doeActie(p, q.actieAanname(), null);
        }
    }

    static void voltooi(ServerPlayer p, Quest q) {
        if (q == null || Questlog.klaar(p, q.id())) {
            return;
        }
        for (String na : q.na()) {   // (the ambacht slice's craft steps between main steps first, e.g. z7_hq02a/b before step 3)
            if (na.startsWith("z7_") && !Questlog.klaar(p, na)) {
                voltooi(p, Quests.van(na));
            }
        }
        if (Questlog.status(p, q.id()) == 0) {
            Questlog.neemAan(p, q);
            QuestMotor.doeActie(p, q.actieAanname(), null);
        }
        Questlog.voltooi(p, q);
        QuestMotor.doeActie(p, q.actieKlaar(), null);
    }

    static void ketens(ServerPlayer p) {
        for (List<String> keten : Z7Haken.KETENS.values()) {
            for (String id : keten) {
                voltooi(p, Quests.van(id));
            }
        }
    }

    /** Counts the first open objective of the first active zone-7 quest (dev: "skip this step"). */
    static String stapKlaar(ServerPlayer p) {
        for (Quest q : Questlog.actieve(p)) {
            if (!q.id().startsWith("z7_")) {
                continue;
            }
            for (int i = 0; i < q.doelen().size(); i++) {
                if (Questlog.doelKlaar(p, q, i)) {
                    continue;
                }
                Quest.Doel d = q.doelen().get(i);
                int nodig = d.n() - Questlog.waarde(p, q, i);
                if (d.type() == Quest.Doel.Type.VERZAMEL) {
                    Questlog.geef(p, new net.minecraft.world.item.ItemStack(Questlog.item(d.doel()), Math.max(1, nodig)));
                } else {
                    Questlog.tel(p, d.type(), x -> x == d, nodig);
                }
                return "Klaar: " + q.id() + " stap " + i + " (" + d.type() + " " + d.doel() + "). Lever in bij " + q.inleveren() + ".";
            }
            return q.id() + ": alles klaar, lever in bij " + q.inleveren() + ".";
        }
        return "Geen actieve zone-7 quest.";
    }

    static void vergeet(ServerPlayer p) {
        for (Quest q : Quests.alle().values()) {
            if (q.id().startsWith("z7_")) {
                Questlog.vergeet(p, q.id());
            }
        }
        for (String vlag : List.of(Z7Verhaal.VLAG_ZONE7, Z7Verhaal.VLAG_BEVEL, Z7Verhaal.VLAG_LUID, Z7Verhaal.VLAG_WIJSNEUS)) {
            Questlog.zetVlag(p, vlag, false);
        }
        Z7Verhaal.vergeet(p);
        Z7Haken.vergeet(p);
        p.sendSystemMessage(Component.literal("(stap 1 krijg je weer bij Brugwachter Klinkhamer)").withStyle(ChatFormatting.GRAY));
    }
}
