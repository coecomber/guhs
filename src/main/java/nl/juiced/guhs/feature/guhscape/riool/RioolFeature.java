package nl.juiced.guhs.feature.guhscape.riool;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.feature.guhscape.gevecht.GsEten;
import nl.juiced.guhs.feature.guhscape.gevecht.GsGevechtItems;
import nl.juiced.guhs.feature.guhscape.gevecht.GsItemStats;
import nl.juiced.guhs.feature.guhscape.gevecht.GsSchade;
import nl.juiced.guhs.feature.guhscape.gevecht.GsUitrusting;
import nl.juiced.guhs.feature.guhscape.gevecht.GsVak;
import nl.juiced.guhs.feature.guhscape.kern.GsKern;

/**
 * Guhscape golf 3, slice rattenkoning: Het Riool onder Tikkerdam (a loose test dungeon far away in {@code guhs:guhscape}, until
 * Tikkerdam exists) with its sewer rats and De Rattenkoning, the prayer practice boss (ontwerp ronde 9 + 11-14, the user's model
 * notes in {@code GuhScape boss models/.../rattenkoning/notitie.md}). One line in Features (register, payloads) and in FeaturesClient
 * ({@code client.RioolClient}). Resources: {@code tools/features/guhscape_riool.py} (texts, item icons); the models are copies of
 * the user's GeckoLib files under {@code geckolib/.../entity/guhscape/riool/} and {@code textures/entity/guhscape/riool/}.
 */
public final class RioolFeature {
    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES = DeferredRegister.create(Registries.ENTITY_TYPE, Guhs.MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Guhs.MODID);

    public static final DeferredHolder<EntityType<?>, EntityType<Rattenkoning>> RATTENKONING = ENTITY_TYPES.register("gs_rattenkoning",
            () -> EntityType.Builder.of(Rattenkoning::new, MobCategory.MONSTER).sized(2.9f, 1.9f).eyeHeight(1.4f).clientTrackingRange(12).updateInterval(1)
                    .build(ResourceKey.create(Registries.ENTITY_TYPE, Guhs.id("gs_rattenkoning"))));
    /** The sewer rat of the corridors (the swarm rat model, its cork hat hidden). */
    public static final DeferredHolder<EntityType<?>, EntityType<Rioolrat>> RIOOLRAT = ENTITY_TYPES.register("gs_rioolrat",
            () -> EntityType.Builder.of(Rioolrat::new, MobCategory.MONSTER).sized(0.7f, 0.5f).eyeHeight(0.35f).clientTrackingRange(10).updateInterval(1)
                    .build(ResourceKey.create(Registries.ENTITY_TYPE, Guhs.id("gs_rioolrat"))));
    /** A rat of the king's swarm (with the cork hat). */
    public static final DeferredHolder<EntityType<?>, EntityType<Rioolrat>> ZWERMRATJE = ENTITY_TYPES.register("gs_zwermratje",
            () -> EntityType.Builder.of(Rioolrat::new, MobCategory.MONSTER).sized(0.6f, 0.45f).eyeHeight(0.3f).clientTrackingRange(10).updateInterval(1)
                    .build(ResourceKey.create(Registries.ENTITY_TYPE, Guhs.id("gs_zwermratje"))));
    public static final DeferredHolder<EntityType<?>, EntityType<Kaasbrok>> KAASBROK = ENTITY_TYPES.register("gs_kaasbrok",
            () -> EntityType.Builder.of(Kaasbrok::new, MobCategory.MISC).sized(0.9f, 0.6f).eyeHeight(0.3f).clientTrackingRange(10).updateInterval(1)
                    .build(ResourceKey.create(Registries.ENTITY_TYPE, Guhs.id("gs_kaasbrok"))));

    /** Always from the king (SKILLS 26): Gebed XP 80. */
    public static final DeferredItem<Item> KONINGSBOTJE = ITEMS.registerSimpleItem("gs_koningsbotje", () -> new Item.Properties().stacksTo(1));
    /** The unique (SKILLS 26, 1/128): cosmetic, worn on the head; title "Rattenvorst". */
    public static final DeferredItem<Item> KROONTJE = ITEMS.registerSimpleItem("gs_kroonkurkenkroontje", () -> new Item.Properties().stacksTo(1));
    /** A cheese chunk picked up before the king got there: a snack (heals 4). */
    public static final DeferredItem<Item> KAASBROKJE = ITEMS.registerSimpleItem("gs_kaasbrokje", () -> new Item.Properties().stacksTo(1));

    private RioolFeature() {
    }

    public static void register(IEventBus modBus) {
        ENTITY_TYPES.register(modBus);
        ITEMS.register(modBus);
        modBus.addListener((EntityAttributeCreationEvent e) -> {
            e.put(RATTENKONING.get(), Rattenkoning.attributen().build());
            e.put(RIOOLRAT.get(), Rioolrat.attributen().build());
            e.put(ZWERMRATJE.get(), Rioolrat.attributen().build());
            e.put(KAASBROK.get(), Kaasbrok.attributen().build());
        });
        modBus.addListener((FMLCommonSetupEvent e) -> e.enqueueWork(() -> {
            GsGevechtItems.registreerBot("guhs:gs_koningsbotje", 80.0);
            GsEten.registreerEten("guhs:gs_kaasbrokje", 4, false);
            GsUitrusting.registreer("guhs:gs_kroonkurkenkroontje", GsItemStats.pantser(GsVak.HOOFD, new int[GsItemStats.AANTAL], java.util.Map.of()));
        }));
        nl.juiced.guhs.world.TikWacht.post("GsRiool", e -> Riool.serverTick(e.getServer()));
        GsSchade.FLAUW_PLEKKEN.add(Riool::flauw);
        NeoForge.EVENT_BUS.addListener((RegisterCommandsEvent e) -> RioolCommando.register(e));
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerChangedDimensionEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer p && e.getFrom() == GsKern.DIM) {
                RioolPayloads.stuur(p, RioolPayloads.Teller.UIT);
            }
        });
    }

    public static void payloads(PayloadRegistrar r) {
        RioolPayloads.register(r);
    }
}
