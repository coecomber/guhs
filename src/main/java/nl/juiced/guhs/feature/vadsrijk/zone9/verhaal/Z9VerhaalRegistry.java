package nl.juiced.guhs.feature.vadsrijk.zone9.verhaal;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Predicate;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.entity.GuhEntity;
import nl.juiced.guhs.feature.vadsrijk.ambacht.Ambacht;
import nl.juiced.guhs.feature.vadsrijk.ambacht.AmbachtSchermen;
import nl.juiced.guhs.feature.vadsrijk.economie.Winkels;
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
import nl.juiced.guhs.feature.vadsrijk.voltooiing.Voltooiing;
import nl.juiced.guhs.feature.vadsrijk.voltooiing.ZoneBoeken;
import nl.juiced.guhs.feature.vadsrijk.zone9.Z9Ids;
import nl.juiced.guhs.feature.vadsrijk.zone9.Z9Stand;
import nl.juiced.guhs.feature.vadsrijk.zonepoort.ZonePoort;
import nl.juiced.guhs.feature.verhaal.Praat;

/**
 * Zone 9 "Het Opengeslagen Boek" ("Het einde is zoek"), slice verhaal: the people ({@link Z9Npcs}, who sees whom {@link Z9Zicht}), the
 * hooks ({@link Z9Haken}), the finds and strips ({@link Z9Vondsten}), the scenes and closing lines ({@link Z9Verhaal}), travel
 * ({@link Z9Reizen}), the Verkenningsboek ({@link Z9Boek}), the Gids ({@link Z9Gids}). The quests are data
 * (data/guhs/vadsrijk/npc/quests_z9.json, tools/features/vadsrijk_z9verhaal.py). Dev: {@code /guhs vadsrijk z9verhaal ...}.
 */
public final class Z9VerhaalRegistry {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Guhs.MODID);
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, Guhs.MODID);
    public static final Map<String, DeferredItem<Item>> QUEST_ITEMS = new LinkedHashMap<>();
    /** A plain NPC guh that not everyone sees (until the slice figuren gives it its own body). */
    public static final DeferredHolder<EntityType<?>, EntityType<Z9Guh>> GUH = ENTITIES.register("vr_z9_verhaalguh",
            () -> EntityType.Builder.<Z9Guh>of(Z9Guh::new, MobCategory.MISC).sized(0.9f, 0.8f).eyeHeight(0.55f).clientTrackingRange(10).noSave()
                    .build(ResourceKey.create(Registries.ENTITY_TYPE, Guhs.id("vr_z9_verhaalguh"))));
    /** The items with a line of lore (the generator writes {@code .lore}). */
    private static final String[] LORE = {"kaaswiel", "grauwe_brief"};

    static {
        for (String id : new String[] {"kaaswiel", "appel", "grauwe_brief"}) {
            QUEST_ITEMS.put(id, ITEMS.registerSimpleItem("vr_z9_npc_" + id, () -> NpcRegistry.metLore(new Item.Properties().stacksTo(16), id, "vr_z9_npc_", LORE)));
        }
    }

    private Z9VerhaalRegistry() {
    }

    public static Item item(String id) {
        return QUEST_ITEMS.get(id).get();
    }

    public static void register(IEventBus modBus) {
        ITEMS.register(modBus);
        ENTITIES.register(modBus);
        modBus.addListener((EntityAttributeCreationEvent e) -> e.put(GUH.get(), GuhEntity.createAttributes().build()));
        modBus.addListener((FMLCommonSetupEvent e) -> e.enqueueWork(() -> {
            Z9Zicht.verbind();
            drukker();
        }));
        Z9Npcs.init();
        Z9Haken.registreer();
        Z9Vindbaar.registreer();   // 1.11.6 Vindbaar
        Z9Keuze.registreer();
        Z9Verhaal.registreerActies();
        Z9Reizen.registreer();
        Z9Boek.registreer();
        diensten();
        // the zone's book page shows only once the server opened zone 9 (until then the grey "???" row); there is no no-man's-land page 9
        Voltooiing.VERBORGEN.put("zone9", p -> ZonePoort.open() >= 9);
        nl.juiced.guhs.world.TikWacht.post("Z9VerhaalRegistry:tick", e -> {
            Z9Haken.tick(e.getServer());
            Z9Verhaal.tick(e.getServer());
        });
        NeoForge.EVENT_BUS.addListener((RegisterCommandsEvent e) -> commando(e));
        NeoForge.EVENT_BUS.addListener((PlayerInteractEvent.RightClickBlock e) -> {
            if (e.getEntity() instanceof ServerPlayer p && Vadsrijk.in(p) && e.getHand() == net.minecraft.world.InteractionHand.MAIN_HAND) {
                Z9Haken.geklikt(p, e.getPos());
            }
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer p) {
                Z9Haken.uitgelogd(p);
                Z9Verhaal.vergeet(p);
                Z9Keuze.vergeet(p);
            }
        });
    }

    public static void payloads(PayloadRegistrar registrar) {
    }

    /** De Boekenlegger: bank, Knuffelkwartier, the teachers' workshops, the inn's bed, Kantlijn who knows which tales have no end yet. */
    private static void diensten() {
        Bank.bankier("z9_hoofdletter");
        optie("z9_zetfout", Z9Verhaal.Z + "drukker.optie", p -> Winkels.winkel(DRUKKER) != null, p -> Winkels.open(p, DRUKKER));
        optie("z9_kolom", "vadsrijk.huizen.optie.naar_wijk", p -> true, p -> Menus.poort(p, p.level() instanceof ServerLevel sl ? Npcs.levend(sl, "z9_kolom") : null));
        optie("z9_garen", "vadsrijk.ambacht.optie.werk", p -> true, p -> AmbachtSchermen.werkplaats(p, Ambacht.SMEDEN, "z9_leermeester_naaien"));
        optie("z9_leeslamp", "vadsrijk.ambacht.optie.werk", p -> true, p -> AmbachtSchermen.werkplaats(p, Ambacht.KOKEN, "z9_leermeester_koken"));
        optie("z9_leeslamp", Z9Verhaal.Z + "herberg.optie", p -> true, p -> {
            Spelers.data(p).vads = -1;
            Spelers.sync(p);
            Z9Verhaal.zegt(p, "z9_leeslamp", "herberg");
        });
        optie("z9_kantlijn", Z9Verhaal.Z + "wijs.optie", p -> true, Z9VerhaalRegistry::wegwijzer);
        optie("z9_kantlijn", Z9Verhaal.Z + "strook.optie", p -> Z9Stand.strookjes(p) > 0, Z9Vondsten::leesVoor);
        optie("z9_kantlijn", Z9Verhaal.Z + "slot.optie", p -> Z9Stand.aantal(p) > 0, p -> {
            List<Praat.Regel> l = new ArrayList<>();
            Z9Ids.SPROOKJES.stream().filter(s -> Z9Stand.slot(p, s)).forEach(s -> l.add(new Praat.Regel(null, Z9Verhaal.Z + "sprookje." + s, Z9Verhaal.Z + "slotregel." + s)));
            Praat.scene(p, Z9Verhaal.SLEUTEL, l);
        });
    }

    /** Which tales have no end yet (never a name of the hidden one before you found her). */
    static void wegwijzer(ServerPlayer p) {
        Praat.scene(p, Z9Verhaal.SLEUTEL, wegwijzerRegels(p));
    }

    static List<Praat.Regel> wegwijzerRegels(ServerPlayer p) {
        String naam = "vadsrijk.npc.naam.z9_kantlijn", Z = Z9Verhaal.Z;
        List<Praat.Regel> l = new ArrayList<>();
        int open = Z9Ids.AANTAL - Z9Stand.aantal(p);
        if (open == 0) {
            l.add(new Praat.Regel(null, naam, Z + "wijs.geen"));
            return l;
        }
        l.add(new Praat.Regel(null, naam, Z + "wijs.kop", open));
        for (String s : Z9Ids.SPROOKJES) {
            if (Z9Stand.slot(p, s)) {
                continue;
            }
            boolean verborgen = s.equals("doorn") && !Questlog.vlag(p, Z9Ids.VLAG_DOORN);
            l.add(new Praat.Regel(null, naam, verborgen ? Z + "wijs.verborgen" : Z + "wijs." + s));
        }
        return l;
    }

    /** Drukker Zetfout's second counter: the walls of the bigguhs (blocks of the slice spullen, sent home by the Post); nothing without it. */
    static final String DRUKKER = "z9_drukker";
    static final List<String> MUREN = List.of("wafelmuur", "peperkoekmuur", "kaasmuur");
    static final int MUUR_AANTAL = 16;
    static final long MUUR_PRIJS = 1500;

    private static void drukker() {
        List<Winkels.Waar> waren = new ArrayList<>();
        for (String m : MUREN) {
            Identifier id = Guhs.id("vr_z9_sier_" + m);
            if (BuiltInRegistries.ITEM.containsKey(id)) {
                Item i = BuiltInRegistries.ITEM.getValue(id);
                waren.add(new Winkels.Waar(m, Winkels.Soort.POST, MUUR_PRIJS, () -> new ItemStack(i, MUUR_AANTAL), ""));
            }
        }
        if (!waren.isEmpty()) {
            Winkels.registreer(new Winkels.Winkel(DRUKKER, false, List.copyOf(waren)));
        }
    }

    static void optie(String npc, String tekst, Predicate<ServerPlayer> zichtbaar, Consumer<ServerPlayer> doe) {
        QuestMotor.EXTRA.computeIfAbsent(npc, k -> new java.util.concurrent.CopyOnWriteArrayList<>()).add(new QuestMotor.ExtraOptie(tekst, zichtbaar, doe));
    }

    // ---- dev commands: /guhs vadsrijk z9verhaal ... ---------------------------------------------------------------------------------

    static void commando(RegisterCommandsEvent event) {
        LiteralArgumentBuilder<CommandSourceStack> z = Commands.literal("z9verhaal").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS));
        // klaarzetten: only Hoogvads done (the one thing the continent asks for); [level] default 81
        z.then(Commands.literal("klaarzetten").executes(c -> klaarzettenCmd(c.getSource(), 81))
                .then(Commands.argument("level", IntegerArgumentType.integer(1, 100)).executes(c -> klaarzettenCmd(c.getSource(), IntegerArgumentType.getInteger(c, "level")))));
        for (String s : Z9Verhaal.SCENES.keySet()) {
            z.then(Commands.literal("scene").then(Commands.literal(s).executes(c -> {
                Z9Verhaal.speel(c.getSource().getPlayerOrException(), s);
                return 1;
            })));
        }
        for (String s : Z9Ids.BRIEVEN) {
            z.then(Commands.literal("brief").then(Commands.literal(s).executes(c -> {
                ServerPlayer p = c.getSource().getPlayerOrException();
                Questlog.map(p, Z9Haken.BRIEVEN).remove(s);
                Z9Verhaal.brief(p, s);
                return 1;
            })));
        }
        // a closing line on or off, or all thirteen; a strip, or all of them
        for (String s : Z9Ids.SPROOKJES) {
            z.then(Commands.literal("slot").then(Commands.literal(s).executes(c -> {
                ServerPlayer p = c.getSource().getPlayerOrException();
                boolean aan = !Z9Stand.slot(p, s);
                Z9Stand.zetSlot(p, s, aan);
                c.getSource().sendSuccess(() -> Component.literal("slotregel " + s + " = " + aan), false);
                return 1;
            })));
        }
        z.then(Commands.literal("slot").then(Commands.literal("alle").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            Z9Ids.SPROOKJES.forEach(s -> Z9Verhaal.zetSlot(p, s));
            Z9Verhaal.ezelsoorNet(p);
            return 1;
        })));
        z.then(Commands.literal("strook").then(Commands.argument("nr", IntegerArgumentType.integer(0, 32)).executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            int nr = IntegerArgumentType.getInteger(c, "nr");
            for (int k = 1; k <= Z9Ids.STROOKJES; k++) {
                if (nr == 0 || nr == k) {   // (0 = all)
                    Z9Vondsten.vindStrook(p, k);
                }
            }
            return 1;
        })));
        // quest skip: any zone-9 quest by id (what it waits for is done first)
        z.then(Commands.literal("quest").then(Commands.argument("id", StringArgumentType.word()).suggests((c, b) -> {
            Z9Ids.QUESTS.forEach(b::suggest);
            return b.buildFuture();
        }).executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            Quest q = Quests.van(StringArgumentType.getString(c, "id"));
            if (q == null || !q.id().startsWith("z9_")) {
                c.getSource().sendFailure(Component.literal("Geen zone-9-quest"));
                return 0;
            }
            naar(p, q);
            c.getSource().sendSuccess(() -> Component.literal("Zone 9: " + q.id() + " loopt nu."), false);
            return 1;
        })));
        z.then(Commands.literal("stap").executes(c -> {
            String wat = stapKlaar(c.getSource().getPlayerOrException());
            c.getSource().sendSuccess(() -> Component.literal(wat), false);
            return 1;
        }));
        z.then(Commands.literal("tp").then(Commands.argument("wie", StringArgumentType.word()).suggests((c, b) -> {
            Z9VerhaalPlekken.NPC.keySet().forEach(k -> b.suggest(k.substring(3)));
            Z9VerhaalPlekken.POI.keySet().forEach(k -> b.suggest("poi_" + k.substring(3)));
            Z9VerhaalPlekken.STROOK.keySet().forEach(k -> b.suggest("strook_" + k));
            return b.buildFuture();
        }).executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            String wie = StringArgumentType.getString(c, "wie");
            BlockPos b = wie.startsWith("poi_") ? Z9VerhaalPlekken.poi("z9_" + wie.substring(4)) : wie.startsWith("strook_") ? Z9VerhaalPlekken.STROOK.get(wie.substring(7))
                    : Z9VerhaalPlekken.NPC.get(wie.startsWith("z9_") ? wie : "z9_" + wie);
            if (b == null || !Vadsrijk.in(p)) {
                c.getSource().sendFailure(Component.literal("Onbekend (of je bent niet in het Vadsrijk): " + wie));
                return 0;
            }
            Z9Verhaal.zet(p, wie.startsWith("strook_") ? b.offset(3, 0, 0) : b.offset(1, 0, 0), p.getYRot());
            return 1;
        })));
        z.then(Commands.literal("vergeet").executes(c -> {
            vergeet(c.getSource().getPlayerOrException());
            c.getSource().sendSuccess(() -> Component.literal("Zone 9 vergeten (quests, slotregels, strookjes, geheimen, scenes)."), false);
            return 1;
        }));
        event.getDispatcher().register(nl.juiced.guhs.feature.vadsrijk.kern.VadsrijkCommando.wortel(z));
    }

    private static int klaarzettenCmd(CommandSourceStack s, int level) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        klaarzetten(s.getPlayerOrException(), level);
        s.sendSuccess(() -> Component.literal("Hoogvads klaar + level " + level + ". Alle eerste quests van de sprookjes zijn open: /guhs vadsrijk z9verhaal tp kantlijn"), false);
        return 1;
    }

    /** Only what the continent asks for: Hoogvads' story done (zones 1-5), this level. */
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
        if (!Questlog.klaar(p, Z9Ids.NA)) {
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
        if (q == null || Questlog.klaar(p, q.id()) || !q.id().startsWith("z9_")) {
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

    /** Counts the first open objective of the first active zone-9 quest (dev: "skip this step"). */
    static String stapKlaar(ServerPlayer p) {
        for (Quest q : Questlog.actieve(p)) {
            if (!q.id().startsWith("z9_")) {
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
        return "Geen actieve zone-9 quest.";
    }

    static void vergeet(ServerPlayer p) {
        Z9Ids.QUESTS.forEach(q -> Questlog.vergeet(p, q));
        Z9Ids.SPROOKJES.forEach(s -> Questlog.zetVlag(p, Z9Ids.slotVlag(s), false));
        for (int k = 1; k <= Z9Ids.STROOKJES; k++) {
            Questlog.zetVlag(p, Z9Ids.strookVlag(k), false);
        }
        for (String v : List.of(Z9Ids.VLAG_EZELSOOR, Z9Ids.VLAG_DOORN, Z9Ids.VLAG_BOEKENLEGGER)) {
            Questlog.zetVlag(p, v, false);
        }
        Z9Stand.stuur(p, false);
        Z9Verhaal.vergeet(p);
        Z9Haken.vergeet(p);
        Z9Haken.uitgelogd(p);
    }
}
