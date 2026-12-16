package nl.juiced.guhs.feature.guhscape.baas2;

import java.util.Map;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.PathfinderMob;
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
import nl.juiced.guhs.feature.guhscape.kern.GsBeweging;
import nl.juiced.guhs.feature.guhscape.kern.GsKern;
import nl.juiced.guhs.feature.guhscape.wereld.lader.GsSpawnRegister;

/**
 * Guhscape golf 4, agent bazenB: four bosses with the user's models and notes ({@code GuhScape boss models/GuhScape_modellen/<id>/}):
 * Ouwe Molshoop ({@link Reuzenmol}), de Zeevads ({@link Zeevads}), Opa Dutkrab ({@link Reuzendutkrab}, plus the ordinary
 * {@link Dutkrab}) and Hatsjoerak ({@link Hatsjoerak}, with his {@link Snotje}); each in its own practice arena far away in
 * {@code guhs:guhscape} until the world exists ({@link Baas2Arena}, {@code /guhs guhscape baas <id>}). One line in Features (register,
 * payloads), one in FeaturesClient ({@code client.Baas2Client}), one case in GsKlikken ("Aanporren"), one line in GsInvoer (the poke
 * menu line) and the kern's walk hook {@code GsBeweging.VAST} (frozen by the sneeze). Resources: {@code tools/features/guhscape_baas2.py}.
 */
public final class Baas2Feature {
    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES = DeferredRegister.create(Registries.ENTITY_TYPE, Guhs.MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Guhs.MODID);

    private static <T extends PathfinderMob> DeferredHolder<EntityType<?>, EntityType<T>> type(String naam, EntityType.EntityFactory<T> f, float b,
            float h) {
        return ENTITY_TYPES.register(naam, () -> EntityType.Builder.of(f, MobCategory.MONSTER).sized(b, h).eyeHeight(h * 0.7f).clientTrackingRange(12)
                .updateInterval(1).build(ResourceKey.create(Registries.ENTITY_TYPE, Guhs.id(naam))));
    }

    public static final DeferredHolder<EntityType<?>, EntityType<Reuzenmol>> REUZENMOL = type("gs_reuzenmol", Reuzenmol::new, 2.9f, 1.6f);
    public static final DeferredHolder<EntityType<?>, EntityType<Zeevads>> ZEEVADS = type("gs_zeevads", Zeevads::new, 2.9f, 2.6f);
    public static final DeferredHolder<EntityType<?>, EntityType<Reuzendutkrab>> REUZENDUTKRAB = type("gs_reuzendutkrab", Reuzendutkrab::new, 2.9f, 1.5f);
    public static final DeferredHolder<EntityType<?>, EntityType<Hatsjoerak>> HATSJOERAK = type("gs_hatsjoerak", Hatsjoerak::new, 6.9f, 4.5f);
    public static final DeferredHolder<EntityType<?>, EntityType<Snotje>> SNOTJE = type("gs_snotje", Snotje::new, 0.7f, 0.7f);
    public static final DeferredHolder<EntityType<?>, EntityType<Dutkrab>> DUTKRAB = type("gs_dutkrab", Dutkrab::new, 0.9f, 0.5f);

    private static DeferredItem<Item> item(String id) {
        return ITEMS.registerSimpleItem(id, () -> new Item.Properties().stacksTo(1));
    }

    // the loot (gevechtsdata.json; gs_grote_botten and gs_aardappel belong to others)
    public static final DeferredItem<Item> MOLLENVEL = item("gs_mollenvel");
    public static final DeferredItem<Item> STROHOEDJE = item("gs_strohoedje");
    public static final DeferredItem<Item> GOUDEN_BRILLETJE = item("gs_gouden_brilletje");
    public static final DeferredItem<Item> RAUWE_ZEEVIS = item("gs_rauwe_zeevis");
    public static final DeferredItem<Item> ZEEVADSSCHUB = item("gs_zeevadsschub");
    public static final DeferredItem<Item> PAREL = item("gs_parel");
    public static final DeferredItem<Item> ZEEVADSOORTJE = item("gs_zeevadsoortje");
    public static final DeferredItem<Item> KRABBENVLEES = item("gs_krabbenvlees");
    public static final DeferredItem<Item> ZEEPOKKEN = item("gs_zeepokken");
    public static final DeferredItem<Item> SLAAPMUTSJE = item("gs_slaapmutsje");
    public static final DeferredItem<Item> IJSDRAKENBOTTEN = item("gs_ijsdrakenbotten");
    public static final DeferredItem<Item> HOESTSIROOP = item("gs_hoestsiroop");
    public static final DeferredItem<Item> ZAKDOEK = item("gs_zakdoek");
    public static final DeferredItem<Item> IJZIGE_SCHUB = item("gs_ijzige_schub");
    public static final DeferredItem<Item> DRAKENSJAAL = item("gs_drakensjaal");
    public static final DeferredItem<Item> SNOTJE_HUISDIER = item("gs_snotje_huisdier");

    private Baas2Feature() {
    }

    public static void register(IEventBus modBus) {
        ENTITY_TYPES.register(modBus);
        ITEMS.register(modBus);
        modBus.addListener((EntityAttributeCreationEvent e) -> {
            e.put(REUZENMOL.get(), Baas2Baas.attributen().build());
            e.put(ZEEVADS.get(), Baas2Baas.attributen().build());
            e.put(REUZENDUTKRAB.get(), Baas2Baas.attributen().build());
            e.put(HATSJOERAK.get(), Baas2Baas.attributen().build());
            e.put(SNOTJE.get(), Snotje.attributen().build());
            e.put(DUTKRAB.get(), Dutkrab.attributen().build());
        });
        modBus.addListener((FMLCommonSetupEvent e) -> e.enqueueWork(() -> {
            GsGevechtItems.registreerBot("guhs:gs_ijsdrakenbotten", 125.0);
            GsEten.registreerEten("guhs:gs_krabbenvlees", 6, false);
            GsEten.registreerEten("guhs:gs_hoestsiroop", 10, false);
            for (String hoed : new String[] {"guhs:gs_strohoedje", "guhs:gs_gouden_brilletje", "guhs:gs_zeevadsoortje", "guhs:gs_slaapmutsje"}) {
                GsUitrusting.registreer(hoed, GsItemStats.pantser(GsVak.HOOFD, new int[GsItemStats.AANTAL], Map.of()));
            }
            GsUitrusting.registreer("guhs:gs_drakensjaal", GsItemStats.pantser(GsVak.NEK, new int[GsItemStats.AANTAL], Map.of()));
            // golf 4 samenvoeg: in the world these bosses keep their own fight at their csv place (Baas2.wereld); the lader leaves them to us
            nl.juiced.guhs.feature.guhscape.wereld.lader.GsPlekkenWereld.ZELF.addAll(Baas2.IDS);
            // contract golf 4: plekken.csv finds them by id (the lader agent's register; a stub until it is merged)
            for (String id : Baas2.IDS) {
                GsSpawnRegister.registreer(id, (l, p) -> Baas2.losseBaas(l, id, p));
            }
            GsSpawnRegister.registreer("dutkrab", Baas2::losseDutkrab);
        }));
        nl.juiced.guhs.world.TikWacht.post("GsBaas2", e -> Baas2.serverTick(e.getServer()));
        GsSchade.FLAUW_PLEKKEN.add(Baas2::flauw);
        GsBeweging.VAST.add(Baas2::bevroren);
        NeoForge.EVENT_BUS.addListener((RegisterCommandsEvent e) -> Baas2Commando.register(e));
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerChangedDimensionEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer p && e.getFrom() == GsKern.DIM) {
                Baas2Payloads.stuur(p, Baas2Payloads.Teller.UIT);
            }
        });
    }

    public static void payloads(PayloadRegistrar r) {
        Baas2Payloads.register(r);
    }
}
