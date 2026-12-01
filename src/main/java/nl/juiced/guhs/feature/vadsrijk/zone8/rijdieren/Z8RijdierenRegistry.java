package nl.juiced.guhs.feature.vadsrijk.zone8.rijdieren;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.EntityMountEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.entity.GuhEntity;
import nl.juiced.guhs.feature.vadsrijk.economie.RijdierEntity;
import nl.juiced.guhs.feature.vadsrijk.kern.Haken;
import nl.juiced.guhs.feature.vadsrijk.zone8.rijdieren.lijn.LijnPayloads;
import nl.juiced.guhs.feature.vadsrijk.zone8.rijdieren.lijn.Lijnrijder;
import nl.juiced.guhs.feature.vadsrijk.zone8.rijdieren.lijn.LijnpaardEntity;
import nl.juiced.guhs.feature.vadsrijk.zone8.rijdieren.lijn.Vastzittend;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.steekspel.SteekPayloads;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.steekspel.SteekpaardEntity;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.steekspel.Steekspel;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.zeepkist.Baandingen;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.zeepkist.KistEntity;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.zeepkist.Mandjeslift;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.zeepkist.Zeepkist;

/**
 * Zone 8 "Het Ridderrijk", slice rijden: Ridderpaard, Reuzenzwaan, Zeepkist (A + B), the rail rider ({@link Lijnrijder}) and the two riding
 * games (steekspel, zeepkist) on the game core of slice spelen. Called from VadsrijkFeature ({@code register}, {@code payloads}) and
 * {@code client.Z8RijdierenClient} from VadsrijkClient. Lang prefixes {@code vadsrijk.z8rijdier.*}, {@code vadsrijk.z8spelen.steek.*},
 * {@code vadsrijk.z8spelen.zeepkist.*}; dev command {@code /guhs vadsrijk z8rijdier}.
 */
public final class Z8RijdierenRegistry {
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, Guhs.MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Guhs.MODID);

    // (the ridden ones are not "noSave": vanilla refuses to mount such a type; they refuse to be saved themselves)
    public static final DeferredHolder<EntityType<?>, EntityType<LijnpaardEntity>> LIJNPAARD = paard("vr_z8_lijnpaard", LijnpaardEntity::new, 1.4f, 2.4f);
    public static final DeferredHolder<EntityType<?>, EntityType<SteekpaardEntity>> STEEKPAARD = paard("vr_z8_steekpaard", SteekpaardEntity::new, 1.4f, 2.4f);
    public static final DeferredHolder<EntityType<?>, EntityType<KistEntity>> KIST = paard("vr_z8_kist", KistEntity::new, 1.4f, 1.3f);
    public static final DeferredHolder<EntityType<?>, EntityType<RuiterEntity>> RUITER = ENTITIES.register("vr_z8_ruiter",
            () -> EntityType.Builder.<RuiterEntity>of(RuiterEntity::new, MobCategory.MISC).sized(0.9f, 0.8f).eyeHeight(0.55f).noSave().noSummon().fireImmune()
                    .clientTrackingRange(8).build(ResourceKey.create(Registries.ENTITY_TYPE, Guhs.id("vr_z8_ruiter"))));
    public static final DeferredHolder<EntityType<?>, EntityType<Baandingen.Ding>> BAANDING = ENTITIES.register("vr_z8_baanding",
            () -> EntityType.Builder.<Baandingen.Ding>of(Baandingen.Ding::new, MobCategory.MISC).sized(0f, 0f).noSave().noSummon().fireImmune()
                    .clientTrackingRange(8).updateInterval(20).build(ResourceKey.create(Registries.ENTITY_TYPE, Guhs.id("vr_z8_baanding"))));
    /** The basket of the lift in the soapbox tower (ridden: not "noSave"). */
    public static final DeferredHolder<EntityType<?>, EntityType<Mandjeslift.Mandje>> MANDJE = ENTITIES.register("vr_z8_mandje",
            () -> EntityType.Builder.<Mandjeslift.Mandje>of(Mandjeslift.Mandje::new, MobCategory.MISC).sized(0f, 0f).noSummon().fireImmune()
                    .clientTrackingRange(8).updateInterval(20).build(ResourceKey.create(Registries.ENTITY_TYPE, Guhs.id("vr_z8_mandje"))));

    /** The joust's lance and shield: only drawn on a horse, never handed out. */
    public static final DeferredItem<Item> LANS = ITEMS.registerSimpleItem("vr_z8_lans"), STEEKSCHILD = ITEMS.registerSimpleItem("vr_z8_steekschild");

    private Z8RijdierenRegistry() {
    }

    private static <E extends PathfinderMob> DeferredHolder<EntityType<?>, EntityType<E>> paard(String id, EntityType.EntityFactory<E> maak, float b, float h) {
        return ENTITIES.register(id, () -> EntityType.Builder.of(maak, MobCategory.MISC).sized(b, h).eyeHeight(h * 0.8f).noSummon().fireImmune()
                .clientTrackingRange(10).updateInterval(1).build(ResourceKey.create(Registries.ENTITY_TYPE, Guhs.id(id))));
    }

    public static void register(IEventBus modBus) {
        ENTITIES.register(modBus);
        ITEMS.register(modBus);
        modBus.addListener((EntityAttributeCreationEvent e) -> {
            e.put(LIJNPAARD.get(), RijdierEntity.attributen().build());
            e.put(STEEKPAARD.get(), RijdierEntity.attributen().build());
            e.put(KIST.get(), RijdierEntity.attributen().build());
            e.put(RUITER.get(), GuhEntity.createAttributes().build());
        });
        Z8Rijdieren.register();
        Steekspel.register();
        Zeepkist.register();
        Haken.FLAUW.add(Lijnrijder::stop);
        nl.juiced.guhs.world.TikWacht.post("Z8Mandjeslift", e -> Mandjeslift.tik(e.getServer()));
        NeoForge.EVENT_BUS.addListener((RegisterCommandsEvent e) -> Z8RijdierCommando.register(e));
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer p) {
                Lijnrijder.stop(p);
                Toeter.vergeet(p.getUUID());
            }
        });
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent e) -> {
            Lijnrijder.wis();
            Baandingen.wis();
        });
        NeoForge.EVENT_BUS.addListener((EntityMountEvent e) -> {
            // no sneaking off a ride on a line; a teleport, a log-out or the ride itself may take you off
            if (e.isDismounting() && !e.getLevel().isClientSide() && e.getEntityBeingMounted() instanceof Vastzittend v && !v.magAf()
                    && e.getEntityMounting() instanceof ServerPlayer p && p.isShiftKeyDown() && !e.getEntityBeingMounted().isRemoved() && p.isAlive()) {
                e.setCanceled(true);
            }
        });
    }

    public static void payloads(PayloadRegistrar registrar) {
        LijnPayloads.register(registrar);
        Toeter.register(registrar);
        SteekPayloads.register(registrar);
    }
}
