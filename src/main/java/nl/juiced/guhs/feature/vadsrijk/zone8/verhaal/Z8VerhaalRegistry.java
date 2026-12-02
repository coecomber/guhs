package nl.juiced.guhs.feature.vadsrijk.zone8.verhaal;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Predicate;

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
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.ServerChatEvent;
import net.neoforged.neoforge.event.entity.living.LivingEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.feature.titels.Titels;
import nl.juiced.guhs.feature.vadsrijk.ambacht.Ambacht;
import nl.juiced.guhs.feature.vadsrijk.ambacht.AmbachtSchermen;
import nl.juiced.guhs.feature.vadsrijk.economie.Cosmetica;
import nl.juiced.guhs.feature.vadsrijk.huizen.Menus;
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;
import nl.juiced.guhs.feature.vadsrijk.kern.Vadsrijk;
import nl.juiced.guhs.feature.vadsrijk.npc.NpcRegistry;
import nl.juiced.guhs.feature.vadsrijk.npc.Npcs;
import nl.juiced.guhs.feature.vadsrijk.npc.Quest;
import nl.juiced.guhs.feature.vadsrijk.npc.QuestMotor;
import nl.juiced.guhs.feature.vadsrijk.npc.Questlog;
import nl.juiced.guhs.feature.vadsrijk.npc.Quests;
import nl.juiced.guhs.feature.vadsrijk.opslag.Bank;
import nl.juiced.guhs.feature.vadsrijk.voltooiing.NiemandslandBoek;
import nl.juiced.guhs.feature.vadsrijk.voltooiing.Voltooiing;
import nl.juiced.guhs.feature.vadsrijk.voltooiing.ZoneBoeken;
import nl.juiced.guhs.feature.vadsrijk.zone8.Z8Ids;
import nl.juiced.guhs.feature.vadsrijk.zonepoort.ZonePoort;

/**
 * Zone 8 "Het Ridderrijk" ("Het Eeuwige Toernooi"), slice verhaal: the people ({@link Z8Npcs}, {@link Z8Figuren}, who sees whom
 * {@link Z8Zicht}), the hooks ({@link Z8Haken}), the moments ({@link Z8Verhaal}), the outposts' little things ({@link Z8Posten}), travel
 * ({@link Z8Reizen}), the Verkenningsboek ({@link Z8Boek}), the Gids ({@link Z8Gids}). The quests are data
 * (data/guhs/vadsrijk/npc/quests_z8.json, tools/features/vadsrijk_z8verhaal.py). Dev: {@code /guhs vadsrijk z8verhaal ...}.
 */
public final class Z8VerhaalRegistry {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Guhs.MODID);
    public static final Map<String, DeferredItem<Item>> QUEST_ITEMS = new LinkedHashMap<>();
    /** The items with a line of lore (the generator writes {@code .lore}). */
    private static final String[] LORE = {"ui", "taaie_bast", "zadelriem", "taart", "kom_soep", "tapijt", "grauwe_brief", "broodmes", "ruim_zadel", "sierkabel", "das_strak",
            "valkenhandschoen", "oliekannetje", "posttas", "soepkom", "sierhelm", "bonnenrol", "molhelm", "molshoop", "broodding", "boterham", "hapje"};

    static {
        for (String id : new String[] {"haver", "ui", "taaie_bast", "vlas", "zadelriem", "taart", "kom_soep", "tapijt", "grauwe_brief", "broodmes", "ruim_zadel", "sierkabel",
                "das_strak", "valkenhandschoen", "oliekannetje", "posttas", "soepkom", "sierhelm", "bonnenrol", "molhelm", "molshoop", "broodding", "boterham", "hapje"}) {
            QUEST_ITEMS.put(id, ITEMS.registerSimpleItem("vr_z8_npc_" + id, () -> NpcRegistry.metLore(new Item.Properties().stacksTo(16), id, "vr_z8_npc_", LORE)));
        }
    }

    /** The titles a quest of this zone gives ({@code z8_titel:<id>}, hq05, the mole chain). */
    static final List<String> TITELS = List.of("vr_ridder_van_drie_ordes", "vr_snijder_van_het_ontbijt", "vr_goede_buur", "vr_postridder", "vr_postgeheim", "vr_onder_de_streep");
    /** Teachers -> their craft (they open the T7 workshop: the npc's name says so). Bakker Stokbrood teaches cooking. */
    static final Map<String, Ambacht> LEERMEESTERS = Map.of("z8_leermeester_smeden", Ambacht.SMEDEN, "z8_leermeester_naaien", Ambacht.SMEDEN, "z8_leermeester_brouwen",
            Ambacht.KOKEN);
    static final List<String> VLAGGEN = List.of(Z8Ids.VLAG_HERT, Z8Ids.VLAG_ZWAAN, Z8Ids.VLAG_BEER, Z8Ids.VLAG_DRIESPRONG, Z8Ids.VLAG_ONTHULD, Z8Ids.VLAG_KLAAR,
            Z8Ids.VLAG_BRIE_OM, Z8Ids.VLAG_ELF, Z8Ids.VLAG_MOL, Z8Ids.VLAG_MOL_BOVEN);

    private Z8VerhaalRegistry() {
    }

    public static Item item(String id) {
        return QUEST_ITEMS.get(id).get();
    }

    public static void register(IEventBus modBus) {
        ITEMS.register(modBus);
        Z8Figuren.register(modBus);
        Z8Npcs.init();
        Z8Haken.registreer();
        Z8Vondsten.registreer();   // 1.11.6 Vindbaar
        Z8Keuze.registreer();
        Z8Verhaal.registreerActies();
        Z8Reizen.registreer();
        Z8Posten.registreer();
        Z8Boek.registreer();
        diensten();
        for (String t : TITELS) {
            if (Titels.van(t) == null) {
                Titels.registreer(new Titels.Titel(t, "gui.guhs.titels.naam." + t, ChatFormatting.GOLD, "minecraft:shield", p -> Cosmetica.heeftTitel(p, t)));
            }
        }
        // the zone's two book pages show only once the server opened zone 8 (until then the grey "???" row)
        Voltooiing.VERBORGEN.put("zone8", p -> ZonePoort.open() >= 8);
        Voltooiing.VERBORGEN.put(NiemandslandBoek.id(8), p -> ZonePoort.open() >= 8);
        nl.juiced.guhs.world.TikWacht.post("Z8VerhaalRegistry:tick", e -> {
            Z8Haken.tick(e.getServer());
            Z8Verhaal.tick(e.getServer());
        });
        NeoForge.EVENT_BUS.addListener((RegisterCommandsEvent e) -> commando(e));
        NeoForge.EVENT_BUS.addListener((LivingEvent.LivingJumpEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer p && Vadsrijk.in(p)) {
                Z8Haken.gesprongen(p);
            }
        });
        NeoForge.EVENT_BUS.addListener((ServerChatEvent e) -> Z8Haken.gepraat(e.getPlayer()));
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer p) {
                Z8Haken.vergeetBij(p);
                Z8Verhaal.vergeet(p);
                Z8Keuze.vergeet(p);
            }
        });
    }

    public static void payloads(PayloadRegistrar registrar) {
    }

    /** The bank, the Knuffelkwartier, the teachers' workshops. */
    private static void diensten() {
        Bank.bankier("z8_schatkist");
        optie("z8_kantelaar", "vadsrijk.huizen.optie.naar_wijk", p -> true, p -> Menus.poort(p, p.level() instanceof ServerLevel sl ? Npcs.levend(sl, "z8_kantelaar") : null));
        optie("z8_verfje", Z8Verhaal.Z + "verfje.optie", p -> Z8Verhaal.heeft(Z8Ids.ACTIE_WAPEN), p -> Z8Verhaal.doe(p, Z8Ids.ACTIE_WAPEN + ":teken"));
        LEERMEESTERS.forEach((npc, a) -> optie(npc, "vadsrijk.ambacht.optie.werk", p -> true, p -> AmbachtSchermen.werkplaats(p, a, npc)));
        optie("z8_stokbrood", "vadsrijk.ambacht.optie.werk", p -> true, p -> AmbachtSchermen.werkplaats(p, Ambacht.KOKEN, "z8_leermeester_koken"));
        optie("z8_leermeester_imkeren", "vadsrijk.ambacht.optie.boek", p -> true, p -> AmbachtSchermen.boek(p, "recepten", Ambacht.VERZAMELEN));
    }

    static void optie(String npc, String tekst, Predicate<ServerPlayer> zichtbaar, Consumer<ServerPlayer> doe) {
        QuestMotor.EXTRA.computeIfAbsent(npc, k -> new java.util.concurrent.CopyOnWriteArrayList<>()).add(new QuestMotor.ExtraOptie(tekst, zichtbaar, doe));
    }

    // ---- dev commands: /guhs vadsrijk z8verhaal ... ---------------------------------------------------------------------------------

    static void commando(RegisterCommandsEvent event) {
        LiteralArgumentBuilder<CommandSourceStack> z = Commands.literal("z8verhaal").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS));
        // klaarzetten: only Hoogvads done (the one thing zone 8 asks for); [level] default 78
        z.then(Commands.literal("klaarzetten").executes(c -> klaarzettenCmd(c.getSource(), 78))
                .then(Commands.argument("level", IntegerArgumentType.integer(1, 100)).executes(c -> klaarzettenCmd(c.getSource(), IntegerArgumentType.getInteger(c, "level")))));
        for (String s : Z8Verhaal.SCENES.keySet()) {
            z.then(Commands.literal("scene").then(Commands.literal(s).executes(c -> {
                Z8Verhaal.speel(c.getSource().getPlayerOrException(), s);
                return 1;
            }).then(Commands.literal("tekst").executes(c -> {
                Z8Verhaal.speelTekst(c.getSource().getPlayerOrException(), s);
                return 1;
            }))));
        }
        for (String s : List.of("hobby", "verslag", "bestelling", "duim", "bluf", "goed")) {
            z.then(Commands.literal("brief").then(Commands.literal(s).executes(c -> {
                ServerPlayer p = c.getSource().getPlayerOrException();
                Questlog.map(p, Z8Haken.BRIEVEN).remove(s);
                Z8Verhaal.brief(p, s);
                return 1;
            })));
        }
        // quest skip: any zone-8 quest by id (what it waits for is done first)
        z.then(Commands.literal("quest").then(Commands.argument("id", StringArgumentType.word()).suggests((c, b) -> {
            Quests.alle().keySet().stream().filter(i -> i.startsWith("z8_")).forEach(b::suggest);
            return b.buildFuture();
        }).executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            Quest q = Quests.van(StringArgumentType.getString(c, "id"));
            if (q == null || !q.id().startsWith("z8_")) {
                c.getSource().sendFailure(Component.literal("Geen zone-8-quest"));
                return 0;
            }
            naar(p, q);
            c.getSource().sendSuccess(() -> Component.literal("Zone 8: " + q.id() + " loopt nu."), false);
            return 1;
        })));
        z.then(Commands.literal("stap").executes(c -> {
            String wat = stapKlaar(c.getSource().getPlayerOrException());
            c.getSource().sendSuccess(() -> Component.literal(wat), false);
            return 1;
        }));
        z.then(Commands.literal("ketens").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            Z8Haken.KETENS.values().forEach(k -> k.forEach(id -> voltooi(p, Quests.van(id))));
            c.getSource().sendSuccess(() -> Component.literal("Alle ketens klaar (met hun beloningen)."), false);
            return 1;
        }));
        for (String v : VLAGGEN) {
            z.then(Commands.literal("vlag").then(Commands.literal(v).executes(c -> {
                ServerPlayer p = c.getSource().getPlayerOrException();
                boolean aan = !Questlog.vlag(p, v);
                Questlog.zetVlag(p, v, aan);
                c.getSource().sendSuccess(() -> Component.literal(v + " = " + aan), false);
                return 1;
            })));
        }
        z.then(Commands.literal("tp").then(Commands.argument("wie", StringArgumentType.word()).suggests((c, b) -> {
            Z8VerhaalPlekken.NPC.keySet().forEach(k -> b.suggest(k.substring(3)));
            Z8VerhaalPlekken.POI.keySet().forEach(k -> b.suggest("poi_" + k.substring(3)));
            return b.buildFuture();
        }).executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            String wie = StringArgumentType.getString(c, "wie");
            BlockPos b = wie.startsWith("poi_") ? Z8VerhaalPlekken.poi("z8_" + wie.substring(4)) : Z8VerhaalPlekken.NPC.get(wie.startsWith("z8_") ? wie : "z8_" + wie);
            if (b == null || !Vadsrijk.in(p)) {
                c.getSource().sendFailure(Component.literal("Onbekend (of je bent niet in het Vadsrijk): " + wie));
                return 0;
            }
            Z8Verhaal.zet(p, b.offset(1, 0, 0), p.getYRot());
            return 1;
        })));
        z.then(Commands.literal("vergeet").executes(c -> {
            vergeet(c.getSource().getPlayerOrException());
            c.getSource().sendSuccess(() -> Component.literal("Zone 8 vergeten (quests, geheimen, scenes, vlaggen)."), false);
            return 1;
        }));
        event.getDispatcher().register(nl.juiced.guhs.feature.vadsrijk.kern.VadsrijkCommando.wortel(z));
    }

    private static int klaarzettenCmd(CommandSourceStack s, int level) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        klaarzetten(s.getPlayerOrException(), level);
        s.sendSuccess(() -> Component.literal("Hoogvads klaar + level " + level + ". Stap 1 'De Inschrijving' krijg je bij Heraut Trompetje: "
                + "/guhs vadsrijk z8verhaal tp trompetje_poort"), false);
        return 1;
    }

    /** Only what zone 8 asks for: Hoogvads' story done (zones 1-5), this level. */
    static void klaarzetten(ServerPlayer p, int level) {
        for (Quest q : Quests.alle().values()) {
            if (q.soort() == Quest.Soort.HOOFD && ZoneBoeken.zoneVan(q.id()) <= 5 && !Questlog.klaar(p, q.id())) {
                if (Questlog.status(p, q.id()) == 0) {
                    Questlog.neemAan(p, q);
                }
                Questlog.voltooi(p, q);
            }
        }
        for (String vlag : List.of("zone1_klaar", "zone2_klaar", "zone3_klaar", "zone4_klaar", "zone5_klaar")) {
            Questlog.zetVlag(p, vlag, true);
        }
        Spelers.zetLevel(p, level);
    }

    /** Everything this quest waits for done (with its actions), the quest itself taken. */
    static void naar(ServerPlayer p, Quest q) {
        if (!Questlog.klaar(p, Z8Ids.NA)) {
            klaarzetten(p, Math.max(Spelers.level(p), 60));
        }
        for (String na : q.na()) {
            voltooi(p, Quests.van(na));
        }
        if (Questlog.status(p, q.id()) == 0) {
            Questlog.neemAan(p, q);
            QuestMotor.doeActie(p, q.actieAanname(), null);
        }
    }

    static void voltooi(ServerPlayer p, Quest q) {
        if (q == null || Questlog.klaar(p, q.id()) || !q.id().startsWith("z8_")) {
            return;
        }
        q.na().forEach(na -> voltooi(p, Quests.van(na)));
        if (Questlog.status(p, q.id()) == 0) {
            Questlog.neemAan(p, q);
            QuestMotor.doeActie(p, q.actieAanname(), null);
        }
        Questlog.voltooi(p, q);
        QuestMotor.doeActie(p, q.actieKlaar(), null);
    }

    /** Counts the first open objective of the first active zone-8 quest (dev: "skip this step"). */
    static String stapKlaar(ServerPlayer p) {
        for (Quest q : Questlog.actieve(p)) {
            if (!q.id().startsWith("z8_")) {
                continue;
            }
            for (int i = 0; i < q.doelen().size(); i++) {
                if (Questlog.doelKlaar(p, q, i)) {
                    continue;
                }
                Quest.Doel d = q.doelen().get(i);
                int nodig = Math.max(1, d.n() - Questlog.waarde(p, q, i));
                if (d.type() == Quest.Doel.Type.VERZAMEL) {
                    Questlog.geef(p, new ItemStack(Questlog.item(d.doel()), nodig));
                } else if (d.type() == Quest.Doel.Type.GEHEIM && d.doel().startsWith("teller:")) {
                    for (int k = 0; k < nodig; k++) {
                        Questlog.map(p, d.doel().substring(7)).putBoolean("dev_" + k, true);
                    }
                } else {
                    Questlog.tel(p, d.type(), x -> x == d, nodig);
                }
                Questlog.kijkLive(p);
                return "Klaar: " + q.id() + " stap " + i + " (" + d.type() + " " + d.doel() + "). Lever in bij " + q.inleveren() + ".";
            }
            return q.id() + ": alles klaar, lever in bij " + q.inleveren() + ".";
        }
        return "Geen actieve zone-8 quest.";
    }

    static void vergeet(ServerPlayer p) {
        for (Quest q : Quests.alle().values()) {
            if (q.id().startsWith("z8_")) {
                Questlog.vergeet(p, q.id());
            }
        }
        VLAGGEN.forEach(vlag -> Questlog.zetVlag(p, vlag, false));
        Questlog.data(p).remove("z8_posten");
        Z8Verhaal.vergeet(p);
        Z8Haken.vergeet(p);
        p.sendSystemMessage(Component.literal("(stap 1 krijg je weer bij Heraut Trompetje onder de poortboog)").withStyle(ChatFormatting.GRAY));
    }
}
