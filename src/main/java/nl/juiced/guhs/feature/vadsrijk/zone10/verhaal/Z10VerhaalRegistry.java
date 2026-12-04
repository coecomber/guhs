package nl.juiced.guhs.feature.vadsrijk.zone10.verhaal;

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
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.ServerChatEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.entity.GuhEntity;
import nl.juiced.guhs.feature.titels.Titels;
import nl.juiced.guhs.feature.vadsrijk.ambacht.Ambacht;
import nl.juiced.guhs.feature.vadsrijk.ambacht.AmbachtSchermen;
import nl.juiced.guhs.feature.vadsrijk.economie.Cosmetica;
import nl.juiced.guhs.feature.vadsrijk.huizen.Menus;
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;
import nl.juiced.guhs.feature.vadsrijk.kern.Vadsrijk;
import nl.juiced.guhs.feature.vadsrijk.npc.NpcHaken;
import nl.juiced.guhs.feature.vadsrijk.npc.NpcRegistry;
import nl.juiced.guhs.feature.vadsrijk.npc.Npcs;
import nl.juiced.guhs.feature.vadsrijk.npc.Quest;
import nl.juiced.guhs.feature.vadsrijk.npc.QuestMotor;
import nl.juiced.guhs.feature.vadsrijk.npc.Questlog;
import nl.juiced.guhs.feature.vadsrijk.npc.Quests;
import nl.juiced.guhs.feature.vadsrijk.opslag.Bank;
import nl.juiced.guhs.feature.vadsrijk.voltooiing.Voltooiing;
import nl.juiced.guhs.feature.vadsrijk.voltooiing.ZoneBoeken;
import nl.juiced.guhs.feature.vadsrijk.zone10.Z10Ids;
import nl.juiced.guhs.feature.vadsrijk.zone10.Z10Stand;
import nl.juiced.guhs.feature.vadsrijk.zonepoort.ZonePoort;
import nl.juiced.guhs.feature.verhaal.Praat;

/**
 * Zone 10 "De Holle Berg" ("De Laatste Deur"), slice verhaal: the people ({@link Z10Npcs}, who sees whom {@link Z10Zicht}),
 * the hooks ({@link Z10Haken}), the finds and the Gelukssteentjes ({@link Z10Vondsten}), the scenes and flags ({@link Z10Verhaal}), the
 * smuggler boat ({@link Z10Boot}), travel ({@link Z10Reizen}), the Verkenningsboek ({@link Z10Boek}), the Gids ({@link Z10Gids}). The quests
 * are data (data/guhs/vadsrijk/npc/quests_zone10.json, tools/features/vadsrijk_zone10_verhaal.py). Dev: {@code /guhs vadsrijk zone10verhaal ...}.
 */
public final class Z10VerhaalRegistry {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Guhs.MODID);
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, Guhs.MODID);
    /** A plain NPC guh that not everyone sees ({@link Z10Zicht}). */
    public static final DeferredHolder<EntityType<?>, EntityType<Z10Guh>> GUH = ENTITIES.register("vr_zone10_npc",
            () -> EntityType.Builder.<Z10Guh>of(Z10Guh::new, MobCategory.MISC).sized(0.9f, 0.8f).eyeHeight(0.55f).clientTrackingRange(10).noSave()
                    .build(ResourceKey.create(Registries.ENTITY_TYPE, Guhs.id("vr_zone10_npc"))));
    public static final Map<String, DeferredItem<Item>> QUEST_ITEMS = new LinkedHashMap<>();
    /** Every quest item and keepsake (tools/features/zone10_verhaal/teksten10.py QUEST_ITEMS; every one has a line of lore). */
    static final String[] ITEM_IDS = {"kom_soep", "muziekschijf", "sjaal", "vleermuisdons", "onderdekentje", "glimzwam", "steenwortel", "soepkom", "tekening",
            "knus_sokken", "pakje", "glimvis", "vispotje", "kreeftenkiezels", "soeppot", "lampje", "olie", "zingend_erts", "mijnbelletje", "lunchtrommel",
            "persknechtpak", "spaarkist", "opscheplepel", "wachtershelm", "vaandel", "bordje", "dekenmand", "jouw_steentje", "grauwe_brief", "steentjeszakje",
            "kerfmesje", "gelukswandje", "kaartje"};

    static {
        for (String id : ITEM_IDS) {
            QUEST_ITEMS.put(id, ITEMS.registerSimpleItem("vr_zone10_npc_" + id, () -> NpcRegistry.metLore(new Item.Properties().stacksTo(16), id, "vr_zone10_npc_",
                    ITEM_IDS)));
        }
        // Vindbaar (z10-steentjes): the objects you see in the world (vondst.VondstLook, data vondsten/zone10.json); never given to a player
        for (String id : Z10Vindbaar.MODELLEN) {
            ITEMS.registerSimpleItem("vr_zone10_vd_" + id);
        }
    }

    private Z10VerhaalRegistry() {
    }

    public static Item item(String id) {
        return QUEST_ITEMS.get(id).get();
    }

    public static void register(IEventBus modBus) {
        ITEMS.register(modBus);
        ENTITIES.register(modBus);
        modBus.addListener((EntityAttributeCreationEvent e) -> e.put(GUH.get(), GuhEntity.createAttributes().build()));
        modBus.addListener((FMLCommonSetupEvent e) -> e.enqueueWork(Z10Zicht::verbind));
        NpcHaken.EIGEN_POI.add(id -> id.startsWith("zone10_"));   // the zone10_ places are found by this slice's own check
        // the zone's book page shows only once the server opened zone 10 (until then the grey "???" row); there is no no-man's-land page 10
        Voltooiing.VERBORGEN.put(Z10Ids.BOEK, p -> ZonePoort.open() >= Z10Ids.ZONE);
        Z10Npcs.init();
        Z10Haken.registreer();
        Z10Vondsten.registreer();
        Z10Keuze.registreer();
        Z10Verhaal.registreerActies();
        Z10Boot.registreer();
        voorraadPoort();
        Z10Reizen.registreer();
        Z10Boek.registreer();
        diensten();
        for (String t : Z10Ids.TITELS) {
            if (!t.equals(Z10Ids.BOEK_TITEL) && Titels.van(t) == null) {
                Titels.registreer(new Titels.Titel(t, "gui.guhs.titels.naam." + t, ChatFormatting.GOLD, "minecraft:lantern", p -> Cosmetica.heeftTitel(p, t)));
            }
        }
        nl.juiced.guhs.world.TikWacht.post("Z10VerhaalRegistry:tick", e -> {
            Z10Haken.tick(e.getServer());
            Z10Verhaal.tick(e.getServer());
        });
        NeoForge.EVENT_BUS.addListener((RegisterCommandsEvent e) -> commando(e));
        NeoForge.EVENT_BUS.addListener((ServerChatEvent e) -> Z10Haken.echo(e.getPlayer(), e.getRawText()));
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer p) {
                Z10Haken.uitgelogd(p);
                Z10Verhaal.vergeet(p);
                Z10Keuze.vergeet(p);
                Z10Boot.vergeet(p);
            }
        });
    }

    public static void payloads(PayloadRegistrar registrar) {
        registrar.playToClient(Z10Verhaal.HerinneringPayload.TYPE, Z10Verhaal.HerinneringPayload.STREAM_CODEC,
                (s, c) -> c.enqueueWork(() -> Z10Verhaal.herinneringTot = System.currentTimeMillis() + s.ticks() * 50L));
    }

    /** Onderdak: bank, Knuffelkwartier, the teachers' workshops; Bikkel and Schacht Nul. */
    private static void diensten() {
        Bank.bankier("zone10_bank");
        optie("zone10_kwartiermeester", "vadsrijk.huizen.optie.naar_wijk", p -> true,
                p -> Menus.poort(p, p.level() instanceof ServerLevel sl ? Npcs.levend(sl, "zone10_kwartiermeester") : null));
        optie("zone10_leermeester_smeden", "vadsrijk.ambacht.optie.werk", p -> true, p -> AmbachtSchermen.werkplaats(p, Ambacht.SMEDEN, "zone10_leermeester_smeden"));
        optie("zone10_leermeester_koken", "vadsrijk.ambacht.optie.werk", p -> true, p -> AmbachtSchermen.werkplaats(p, Ambacht.KOKEN, "zone10_leermeester_koken"));
        // after hq05: "the other side of the mine is down" (VERHAAL10 6.3b); the kerker slice's action opens the dungeon
        optie("zone10_bikkel", Z10Verhaal.Z + "kerker.optie", p -> Questlog.klaar(p, Z10Ids.HOOFD.get(4)) && !Questlog.vlag(p, Z10Ids.VLAG_SCHACHT_NUL),
                Z10VerhaalRegistry::schachtNul);
    }

    /**
     * The third old gate (hal 4: open air in the tiles, behind the First King) to De Koninklijke Voorraadkamer: shut per player until the three
     * riddles are solved (vr2). The passage is 3 wide, y 14..17, two blocks in from its anchor towards the room (NOTITIES_Z10_HAL4).
     */
    static void voorraadPoort() {
        BlockPos a = nl.juiced.guhs.feature.vadsrijk.zone10.wereld.Z10WereldPlekken.plek("zone10_oude_poort_3");
        BlockPos k = nl.juiced.guhs.feature.vadsrijk.zone10.wereld.Z10WereldPlekken.plek("zone10_voorraadkamer");
        if (a == null || nl.juiced.guhs.feature.vadsrijk.zone10.Z10Deuren.van("zone10_voorraad_poort") != null) {
            return;
        }
        int dz = k == null || k.getZ() >= a.getZ() ? 1 : -1;   // (towards the room)
        BlockPos van = a.offset(-1, 0, 2 * dz), tot = a.offset(1, 3, 3 * dz);
        nl.juiced.guhs.feature.vadsrijk.zone10.Z10Deuren.voeg("zone10_voorraad_poort", new BlockPos(Math.min(van.getX(), tot.getX()), van.getY(),
                Math.min(van.getZ(), tot.getZ())), new BlockPos(Math.max(van.getX(), tot.getX()), tot.getY(), Math.max(van.getZ(), tot.getZ())),
                "de drie raadsels van de oude poorten (zone10_vr2_poorten)",
                p -> Questlog.klaar(p, "zone10_vr2_poorten") || Z10Haken.stand(p, Z10Ids.MELD + ":poort") >= 3, List.of(a));
    }

    static void schachtNul(ServerPlayer p) {
        Praat.scene(p, Z10Verhaal.SLEUTEL, List.of(new Praat.Regel(null, "vadsrijk.npc.naam.zone10_bikkel", Z10Verhaal.Z + "kerker.zin.0"),
                new Praat.Regel(null, "vadsrijk.npc.naam.zone10_bikkel", Z10Verhaal.Z + "kerker.zin.1"),
                new Praat.Regel(null, "vadsrijk.npc.verteller", Z10Verhaal.Z + "kerker.bikkel")));
        Z10Verhaal.vlag(p, Z10Ids.VLAG_SCHACHT_NUL, null);
        Z10Verhaal.doe(p, Z10Ids.ACTIE_KERKER + ":open");
        Z10Haken.meld(p, "kerker_open");
    }

    static void optie(String npc, String tekst, Predicate<ServerPlayer> zichtbaar, Consumer<ServerPlayer> doe) {
        QuestMotor.EXTRA.computeIfAbsent(npc, k -> new java.util.concurrent.CopyOnWriteArrayList<>()).add(new QuestMotor.ExtraOptie(tekst, zichtbaar, doe));
    }

    // ---- dev commands: /guhs vadsrijk zone10verhaal ... ---------------------------------------------------------------------------------

    static void commando(RegisterCommandsEvent event) {
        LiteralArgumentBuilder<CommandSourceStack> z = Commands.literal("zone10verhaal").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS));
        // klaarzetten: only Hoogvads done (the one thing zone 10 asks for); [level] default 84
        z.then(Commands.literal("klaarzetten").executes(c -> klaarzettenCmd(c.getSource(), 84))
                .then(Commands.argument("level", IntegerArgumentType.integer(1, 100)).executes(c -> klaarzettenCmd(c.getSource(), IntegerArgumentType.getInteger(c, "level")))));
        for (String s : Z10Verhaal.SCENES.keySet()) {
            z.then(Commands.literal("scene").then(Commands.literal(s).executes(c -> {
                Z10Verhaal.speel(c.getSource().getPlayerOrException(), s);
                return 1;
            }).then(Commands.literal("tekst").executes(c -> {
                Z10Verhaal.speelTekst(c.getSource().getPlayerOrException(), s);
                return 1;
            }))));
        }
        for (String s : Z10Ids.BRIEVEN) {
            z.then(Commands.literal("brief").then(Commands.literal(s).executes(c -> {
                ServerPlayer p = c.getSource().getPlayerOrException();
                Questlog.map(p, Z10Haken.BRIEVEN).remove(s);
                Z10Verhaal.brief(p, s);
                return 1;
            })));
        }
        z.then(Commands.literal("quest").then(Commands.argument("id", StringArgumentType.word()).suggests((c, b) -> {
            Z10Ids.QUESTS.forEach(b::suggest);
            return b.buildFuture();
        }).executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            Quest q = Quests.van(StringArgumentType.getString(c, "id"));
            if (q == null || !q.id().startsWith("zone10_")) {
                c.getSource().sendFailure(Component.literal("Geen zone-10-quest"));
                return 0;
            }
            naar(p, q);
            c.getSource().sendSuccess(() -> Component.literal("Zone 10: " + q.id() + " loopt nu."), false);
            return 1;
        })));
        z.then(Commands.literal("stap").executes(c -> {
            String wat = stapKlaar(c.getSource().getPlayerOrException());
            c.getSource().sendSuccess(() -> Component.literal(wat), false);
            return 1;
        }));
        for (String v : Z10Stand.VLAGGEN) {
            z.then(Commands.literal("vlag").then(Commands.literal(v).executes(c -> {
                ServerPlayer p = c.getSource().getPlayerOrException();
                boolean aan = !Questlog.vlag(p, v);
                Z10Stand.zet(p, v, aan);
                c.getSource().sendSuccess(() -> Component.literal(v + " = " + aan), false);
                return 1;
            })));
        }
        z.then(Commands.literal("steentje").then(Commands.argument("n", IntegerArgumentType.integer(0, Z10Ids.STEENTJES)).executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            int n = IntegerArgumentType.getInteger(c, "n");
            for (int i = n == 0 ? 1 : n; i <= (n == 0 ? Z10Ids.STEENTJES : n); i++) {
                Z10Vondsten.vindSteentje(p, i);
            }
            return 1;
        })));
        z.then(Commands.literal("tp").then(Commands.argument("wie", StringArgumentType.word()).suggests((c, b) -> {
            Z10VerhaalPlekken.NPC.keySet().forEach(k -> b.suggest(k.substring(7)));
            Z10VerhaalPlekken.POI.keySet().forEach(k -> b.suggest("poi_" + k.substring(7)));
            return b.buildFuture();
        }).executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            String wie = StringArgumentType.getString(c, "wie");
            BlockPos b = wie.startsWith("poi_") ? Z10VerhaalPlekken.poi("zone10_" + wie.substring(4)) : Z10VerhaalPlekken.NPC.get(wie.startsWith("zone10_") ? wie : "zone10_" + wie);
            if (b == null || !Vadsrijk.in(p)) {
                c.getSource().sendFailure(Component.literal("Onbekend (of je bent niet in het Vadsrijk): " + wie));
                return 0;
            }
            Z10Verhaal.zet(p, b.offset(1, 0, 0), p.getYRot());
            return 1;
        })));
        z.then(Commands.literal("vergeet").executes(c -> {
            vergeet(c.getSource().getPlayerOrException());
            c.getSource().sendSuccess(() -> Component.literal("Zone 10 vergeten (quests, steentjes, geheimen, scenes, vlaggen)."), false);
            return 1;
        }));
        event.getDispatcher().register(nl.juiced.guhs.feature.vadsrijk.kern.VadsrijkCommando.wortel(z));
    }

    private static int klaarzettenCmd(CommandSourceStack s, int level) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        klaarzetten(s.getPlayerOrException(), level);
        s.sendSuccess(() -> Component.literal("Hoogvads klaar + level " + level + ". Stap 1 'Onderdak' krijg je bij Poortwachter Dichtbij: "
                + "/guhs vadsrijk zone10verhaal tp dichtbij"), false);
        return 1;
    }

    /** Only what zone 10 asks for: Hoogvads' story done (zones 1-5), this level. */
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
        if (!Questlog.klaar(p, Z10Ids.NA)) {
            klaarzetten(p, Math.max(Spelers.level(p), 84));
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
        if (q == null || Questlog.klaar(p, q.id()) || !q.id().startsWith("zone10_")) {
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

    /** Counts the first open objective of the first active zone-10 quest (dev: "skip this step"). */
    static String stapKlaar(ServerPlayer p) {
        for (Quest q : Questlog.actieve(p)) {
            if (!q.id().startsWith("zone10_")) {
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
        return "Geen actieve zone-10-quest.";
    }

    static void vergeet(ServerPlayer p) {
        for (String q : Z10Ids.QUESTS) {
            Questlog.vergeet(p, q);
        }
        for (String v : Z10Stand.VLAGGEN) {
            Questlog.zetVlag(p, v, false);
        }
        for (int n = 1; n <= Z10Ids.STEENTJES; n++) {
            Questlog.zetVlag(p, Z10Ids.steentjeVlag(n), false);
            Questlog.zetVlag(p, Z10Ids.wandVlag(n), false);
        }
        Z10Stand.stuur(p, true);
        Z10Verhaal.vergeet(p);
        Z10Haken.vergeet(p);
        Z10Boot.vergeet(p);
    }
}
