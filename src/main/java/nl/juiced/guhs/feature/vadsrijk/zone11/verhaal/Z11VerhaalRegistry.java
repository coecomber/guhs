package nl.juiced.guhs.feature.vadsrijk.zone11.verhaal;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Predicate;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;

import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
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
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;
import nl.juiced.guhs.feature.vadsrijk.kern.Vadsrijk;
import nl.juiced.guhs.feature.vadsrijk.npc.NpcHaken;
import nl.juiced.guhs.feature.vadsrijk.npc.NpcRegistry;
import nl.juiced.guhs.feature.vadsrijk.npc.Quest;
import nl.juiced.guhs.feature.vadsrijk.npc.QuestMotor;
import nl.juiced.guhs.feature.vadsrijk.npc.Questlog;
import nl.juiced.guhs.feature.vadsrijk.npc.Quests;
import nl.juiced.guhs.feature.vadsrijk.voltooiing.Voltooiing;
import nl.juiced.guhs.feature.vadsrijk.zone7.raid.Keizersringen;
import nl.juiced.guhs.feature.vadsrijk.zone11.Z11Ids;
import nl.juiced.guhs.feature.vadsrijk.zone11.Z11Stand;
import nl.juiced.guhs.feature.vadsrijk.zonepoort.ZonePoort;

/**
 * Zone 11 "Het Keizerrijk" ("Wie wil er nog?"), slice verhaal: the people ({@link Z11Npcs}, who sees whom {@link Z11Zicht}, the two sets per
 * ring {@link Z11Guh}), the hooks ({@link Z11Haken}: melds at people and places as data, the ring settings, stand-ins, nets), the finds, the
 * 28 Kinderbriefjes, letters, treasures and secrets ({@link Z11Vondsten}), the scenes, waves and flags ({@link Z11Verhaal}), the pluiskoek
 * ({@link Z11Pluiskoek}), travel ({@link Z11Reizen}), the Verkenningsboek ({@link Z11Boek}), the Gids ({@link Z11Gids}). The quests and places
 * are data (quests_zone11.json, PL/verhaal.json; tools/features/vadsrijk_zone11_verhaal.py). Dev: {@code /guhs vadsrijk zone11verhaal ...}.
 */
public final class Z11VerhaalRegistry {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Guhs.MODID);
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, Guhs.MODID);
    /** Every NPC guh of zone 11 (the set tags, the per-player sight). */
    public static final DeferredHolder<EntityType<?>, EntityType<Z11Guh>> GUH = ENTITIES.register("vr_zone11_npc",
            () -> EntityType.Builder.<Z11Guh>of(Z11Guh::new, MobCategory.MISC).sized(0.9f, 0.8f).eyeHeight(0.55f).clientTrackingRange(10).noSave()
                    .build(ResourceKey.create(Registries.ENTITY_TYPE, Guhs.id("vr_zone11_npc"))));
    public static final Map<String, DeferredItem<Item>> QUEST_ITEMS = new LinkedHashMap<>();
    /** The pluiskoek of Kok Knapperkorst (Z11Ids.PLUISKOEK): one in every bag (Z11Pluiskoek). */
    public static final DeferredItem<Item> PLUISKOEK;
    /** The quest items and keepsakes (tools: teksten11.QUEST_ITEMS + teksten11_zij.QUEST_ITEMS, listed in PL/verhaal.json "items"). */
    static final String[] ITEM_IDS = itemIds();

    static {
        for (String id : ITEM_IDS) {
            QUEST_ITEMS.put(id, ITEMS.registerSimpleItem("vr_zone11_npc_" + id, () -> NpcRegistry.metLore(new Item.Properties().stacksTo(16), id, "vr_zone11_npc_",
                    ITEM_IDS)));
        }
        PLUISKOEK = ITEMS.registerSimpleItem(Z11Ids.PLUISKOEK, () -> NpcRegistry.metLore(new Item.Properties().stacksTo(1), "pluiskoek", "vr_zone11_",
                "pluiskoek"));
        ITEMS.registerSimpleItem("vr_zone11_vd_briefje");   // (Vindbaar: the folded note you see in the world; never given)
    }

    private Z11VerhaalRegistry() {
    }

    private static String[] itemIds() {
        List<String> l = new ArrayList<>();
        try (InputStream in = Z11VerhaalRegistry.class.getResourceAsStream("/data/guhs/vadsrijk/zone11/plekken/verhaal.json")) {
            if (in != null) {
                JsonObject o = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
                for (JsonElement e : o.getAsJsonObject("verhaal").getAsJsonArray("items")) {
                    l.add(e.getAsString());
                }
            }
        } catch (Exception e) {
            com.mojang.logging.LogUtils.getLogger().error("zone11 verhaal: items of verhaal.json", e);
        }
        return l.toArray(new String[0]);
    }

    public static Item item(String id) {
        DeferredItem<Item> i = QUEST_ITEMS.get(id);
        return i == null ? net.minecraft.world.item.Items.PAPER : i.get();
    }

    public static void register(IEventBus modBus) {
        ITEMS.register(modBus);
        ENTITIES.register(modBus);
        modBus.addListener((EntityAttributeCreationEvent e) -> e.put(GUH.get(), GuhEntity.createAttributes().build()));
        modBus.addListener((net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent e) -> e.enqueueWork(Z11Zicht::verbind));
        NpcHaken.EIGEN_POI.add(id -> id.startsWith("zone11_"));   // the zone11_ places are found by this slice's own check
        // the zone's book page shows only once the server opened zone 11 (until then the grey "???" row)
        Voltooiing.VERBORGEN.put(Z11Ids.BOEK, p -> ZonePoort.open() >= Z11Ids.ZONE);
        Z11Npcs.init();
        Z11Haken.registreer();
        Z11Vondsten.registreer();
        Z11Keuze.registreer();
        Z11Verhaal.registreerActies();
        Z11Reizen.registreer();
        Z11Boek.registreer();
        diensten();
        for (String t : Z11Ids.TITELS) {
            if (!t.equals(Z11Ids.BOEK_TITEL) && Titels.van(t) == null) {
                Titels.registreer(new Titels.Titel(t, "gui.guhs.titels.naam." + t, ChatFormatting.GOLD, "minecraft:lantern", p -> Cosmetica.heeftTitel(p, t)));
            }
        }
        nl.juiced.guhs.world.TikWacht.post("Z11VerhaalRegistry:tick", e -> {
            Z11Haken.tick(e.getServer());
            Z11Verhaal.tick(e.getServer());
        });
        NeoForge.EVENT_BUS.addListener((RegisterCommandsEvent e) -> commando(e));
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer p) {
                Z11Haken.uitgelogd(p);
                Z11Verhaal.vergeet(p);
                Z11Keuze.vergeet(p);
            }
        });
    }

    public static void payloads(PayloadRegistrar registrar) {
        registrar.playToClient(Z11Verhaal.HerinneringPayload.TYPE, Z11Verhaal.HerinneringPayload.STREAM_CODEC,
                (s, c) -> c.enqueueWork(() -> Z11Verhaal.herinneringTot = System.currentTimeMillis() + s.ticks() * 50L));
        registrar.playToServer(Z11Verhaal.HerinneringKnop.TYPE, Z11Verhaal.HerinneringKnop.STREAM_CODEC, (s, c) -> c.enqueueWork(() -> {
            if (c.player() instanceof ServerPlayer p) {
                Z11Verhaal.knop(p, s.wat());
            }
        }));
    }

    /** The craft teachers' workshops (Kaarsvet's cellar, Kamp Lekke Buis). */
    private static void diensten() {
        Z11Reizen.optie("zone11_leermeester_smeden", "vadsrijk.ambacht.optie.werk", p -> true,
                p -> AmbachtSchermen.werkplaats(p, Ambacht.SMEDEN, "zone11_leermeester_smeden"));
        Z11Reizen.optie("zone11_leermeester_koken", "vadsrijk.ambacht.optie.werk", p -> true,
                p -> AmbachtSchermen.werkplaats(p, Ambacht.KOKEN, "zone11_leermeester_koken"));
    }

    static void optie(String npc, String tekst, Predicate<ServerPlayer> zichtbaar, Consumer<ServerPlayer> doe) {
        Z11Reizen.optie(npc, tekst, zichtbaar, doe);
    }

    // ---- dev commands: /guhs vadsrijk zone11verhaal ... ---------------------------------------------------------------------------------

    static void commando(RegisterCommandsEvent event) {
        LiteralArgumentBuilder<CommandSourceStack> z = Commands.literal("zone11verhaal").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS));
        // klaarzetten: zone 10 done (by the cat flap) and the four Keizersringen; [level] default 92
        z.then(Commands.literal("klaarzetten").executes(c -> klaarzettenCmd(c.getSource(), 92))
                .then(Commands.argument("level", IntegerArgumentType.integer(1, 100)).executes(c -> klaarzettenCmd(c.getSource(), IntegerArgumentType.getInteger(c, "level")))));
        for (String s : Z11Verhaal.SCENES.keySet()) {
            z.then(Commands.literal("scene").then(Commands.literal(s).executes(c -> {
                Z11Verhaal.speel(c.getSource().getPlayerOrException(), s);
                return 1;
            }).then(Commands.literal("tekst").executes(c -> {
                Z11Verhaal.speelTekst(c.getSource().getPlayerOrException(), s);
                return 1;
            }))));
        }
        for (String s : Z11Ids.BRIEVEN) {
            z.then(Commands.literal("brief").then(Commands.literal(s).executes(c -> {
                ServerPlayer p = c.getSource().getPlayerOrException();
                Questlog.map(p, Z11Haken.BRIEVEN).remove(s);
                Z11Vondsten.brief(p, s);
                return 1;
            })));
        }
        z.then(Commands.literal("briefje").then(Commands.argument("n", IntegerArgumentType.integer(0, Z11Ids.BRIEFJES)).executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            int n = IntegerArgumentType.getInteger(c, "n");
            for (int i = n == 0 ? 1 : n; i <= (n == 0 ? Z11Ids.BRIEFJES : n); i++) {
                Z11Vondsten.vindBriefje(p, i);
            }
            return 1;
        })));
        z.then(Commands.literal("quest").then(Commands.argument("id", StringArgumentType.word()).suggests((c, b) -> {
            Z11Ids.QUESTS.forEach(b::suggest);
            return b.buildFuture();
        }).executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            Quest q = Quests.van(StringArgumentType.getString(c, "id"));
            if (q == null || !q.id().startsWith("zone11_")) {
                c.getSource().sendFailure(Component.literal("Geen zone-11-quest"));
                return 0;
            }
            naar(p, q);
            c.getSource().sendSuccess(() -> Component.literal("Zone 11: " + q.id() + " loopt nu."), false);
            return 1;
        })));
        z.then(Commands.literal("stap").executes(c -> {
            String wat = stapKlaar(c.getSource().getPlayerOrException());
            c.getSource().sendSuccess(() -> Component.literal(wat), false);
            return 1;
        }));
        for (String v : Z11Stand.VLAGGEN) {
            z.then(Commands.literal("vlag").then(Commands.literal(v).executes(c -> {
                ServerPlayer p = c.getSource().getPlayerOrException();
                boolean aan = !Questlog.vlag(p, v);
                Z11Stand.zet(p, v, aan);
                c.getSource().sendSuccess(() -> Component.literal(v + " = " + aan), false);
                return 1;
            })));
        }
        z.then(Commands.literal("tp").then(Commands.argument("wie", StringArgumentType.word()).suggests((c, b) -> {
            Z11VerhaalPlekken.NPC.keySet().forEach(k -> b.suggest(k.substring(7)));
            Z11VerhaalPlekken.POI.keySet().forEach(k -> b.suggest("poi_" + k.substring(7)));
            return b.buildFuture();
        }).executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            String wie = StringArgumentType.getString(c, "wie");
            BlockPos b = wie.startsWith("poi_") ? Z11VerhaalPlekken.poi("zone11_" + wie.substring(4)) : Z11VerhaalPlekken.NPC.get(wie.startsWith("zone11_") ? wie : "zone11_" + wie);
            if (b == null || !Vadsrijk.in(p)) {
                c.getSource().sendFailure(Component.literal("Onbekend (of je bent niet in het Vadsrijk): " + wie));
                return 0;
            }
            Z11Verhaal.zet(p, b.offset(1, 0, 0), p.getYRot());
            return 1;
        })));
        z.then(Commands.literal("pluiskoek").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            Questlog.geef(p, new ItemStack(PLUISKOEK.get()));
            Z11Pluiskoek.zeg(p);
            return 1;
        }));
        z.then(Commands.literal("vergeet").executes(c -> {
            vergeet(c.getSource().getPlayerOrException());
            c.getSource().sendSuccess(() -> Component.literal("Zone 11 vergeten (quests, briefjes, geheimen, scenes, vlaggen)."), false);
            return 1;
        }));
        event.getDispatcher().register(nl.juiced.guhs.feature.vadsrijk.kern.VadsrijkCommando.wortel(z));
    }

    private static int klaarzettenCmd(CommandSourceStack s, int level) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        klaarzetten(s.getPlayerOrException(), level);
        s.sendSuccess(() -> Component.literal("Zone 10 klaar (kattenluik) + de vier Keizersringen + level " + level
                + ". Stap 1 'Eén lampje per kelder' krijg je bij Kelderguh Kaarsvet: /guhs vadsrijk zone11verhaal tp kaarsvet"), false);
        return 1;
    }

    /** What zone 11 asks for: zone 10's story done (through the cat flap: hq08), the four Keizersringen, this level. */
    static void klaarzetten(ServerPlayer p, int level) {
        for (String id : List.of(Z11Ids.NA_LUIK)) {
            Quest q = Quests.van(id);
            if (q != null && !Questlog.klaar(p, id)) {
                if (Questlog.status(p, id) == 0) {
                    Questlog.neemAan(p, q);
                }
                Questlog.voltooi(p, q);
            }
        }
        for (String r : Z11Ids.RINGEN) {
            if (!Keizersringen.heeft(p, r)) {
                Keizersringen.geef(p, r);
            }
        }
        Spelers.zetLevel(p, level);
    }

    /** Everything this quest waits for done (with its actions), the quest itself taken. */
    static void naar(ServerPlayer p, Quest q) {
        if (!Questlog.klaar(p, Z11Ids.NA_LUIK) && !Questlog.klaar(p, Z11Ids.NA_BOOT)) {
            klaarzetten(p, Math.max(Spelers.level(p), 92));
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
        if (q == null || Questlog.klaar(p, q.id()) || !q.id().startsWith("zone11_")) {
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

    /** Counts the first open objective of the first active zone-11 quest (dev: "skip this step"). */
    static String stapKlaar(ServerPlayer p) {
        for (Quest q : Questlog.actieve(p)) {
            if (!q.id().startsWith("zone11_")) {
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
                } else if (d.type() == Quest.Doel.Type.MELD) {
                    int c = d.doel().indexOf(':');
                    for (int k = 0; k < nodig; k++) {
                        nl.juiced.guhs.feature.vadsrijk.npc.NpcApi.meld(p, d.doel().substring(0, c), d.doel().substring(c + 1));
                    }
                } else {
                    Questlog.tel(p, d.type(), x -> x == d, nodig);
                }
                Questlog.kijkLive(p);
                return "Klaar: " + q.id() + " stap " + i + " (" + d.type() + " " + d.doel() + "). Lever in bij " + q.inleveren() + ".";
            }
            return q.id() + ": alles klaar, lever in bij " + q.inleveren() + ".";
        }
        return "Geen actieve zone-11-quest.";
    }

    static void vergeet(ServerPlayer p) {
        for (String q : Z11Ids.QUESTS) {
            Questlog.vergeet(p, q);
        }
        for (String v : Z11Stand.VLAGGEN) {
            Questlog.zetVlag(p, v, false);
        }
        for (String v : Z11Stand.SCHAKELAARS) {
            Questlog.zetVlag(p, v, false);
        }
        for (int n = 1; n <= Z11Ids.BRIEFJES; n++) {
            Questlog.zetVlag(p, Z11Ids.briefjeVlag(n), false);
        }
        Questlog.zetVlag(p, Z11Pluiskoek.VLAG, false);
        Z11Stand.stuur(p, true);
        Z11Verhaal.vergeet(p);
        Z11Haken.vergeet(p);
    }
}
