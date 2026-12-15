package nl.juiced.guhs.feature.guhscape.gevecht;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.feature.guhscape.mob.GsDistelkobold;
import nl.juiced.guhs.feature.guhscape.mob.GsRat;
import nl.juiced.guhs.feature.guhscape.mob.GsReuzenspin;
import nl.juiced.guhs.feature.guhscape.mob.GsWolf;

/**
 * Guhscape golf 3, slice gevecht: the real combat (MECHANIEK 5-7, ontwerp ronde 11-14). One line in Features (register, payloads)
 * and FeaturesClient ({@code client.GsGevechtClient}). Owns: package {@code gevecht/}, {@code mob/} (the monster framework, the
 * chicken rebuilt on it), the tabs Uitrusting (1), Gebeden (4), Spreuken (5), Gevecht (8), the special attack and quick prayer orbs,
 * eating and drinking. Resources: tools/features/guhscape_gevecht.py.
 */
public final class GsGevechtFeature {
    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES = DeferredRegister.create(Registries.ENTITY_TYPE, Guhs.MODID);
    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, Guhs.MODID);

    public static final DeferredHolder<AttachmentType<?>, AttachmentType<GsGevechtData>> DATA = ATTACHMENTS.register("gs_gevecht",
            () -> AttachmentType.serializable(GsGevechtData::new).copyOnDeath().build());

    public static final DeferredHolder<EntityType<?>, EntityType<GsRat>> RAT = ENTITY_TYPES.register("gs_rat",
            () -> EntityType.Builder.of(GsRat::new, MobCategory.MONSTER).sized(0.55f, 0.45f).eyeHeight(0.35f).clientTrackingRange(10).updateInterval(1)
                    .build(ResourceKey.create(Registries.ENTITY_TYPE, Guhs.id("gs_rat"))));
    public static final DeferredHolder<EntityType<?>, EntityType<GsReuzenspin>> REUZENSPIN = ENTITY_TYPES.register("gs_reuzenspin",
            () -> EntityType.Builder.of(GsReuzenspin::new, MobCategory.MONSTER).sized(1.4f, 0.9f).eyeHeight(0.65f).clientTrackingRange(10).updateInterval(1)
                    .build(ResourceKey.create(Registries.ENTITY_TYPE, Guhs.id("gs_reuzenspin"))));
    public static final DeferredHolder<EntityType<?>, EntityType<GsWolf>> WOLF = ENTITY_TYPES.register("gs_wolf",
            () -> EntityType.Builder.of(GsWolf::new, MobCategory.MONSTER).sized(0.6f, 0.85f).eyeHeight(0.68f).clientTrackingRange(10).updateInterval(1)
                    .build(ResourceKey.create(Registries.ENTITY_TYPE, Guhs.id("gs_wolf"))));
    public static final DeferredHolder<EntityType<?>, EntityType<GsDistelkobold>> DISTELKOBOLD = ENTITY_TYPES.register("gs_distelkobold",
            () -> EntityType.Builder.of(GsDistelkobold::new, MobCategory.MONSTER).sized(0.5f, 1.4f).eyeHeight(1.2f).clientTrackingRange(10).updateInterval(1)
                    .build(ResourceKey.create(Registries.ENTITY_TYPE, Guhs.id("gs_distelkobold"))));

    private GsGevechtFeature() {
    }

    public static void register(IEventBus modBus) {
        GsGevechtItems.ITEMS.register(modBus);
        ENTITY_TYPES.register(modBus);
        ATTACHMENTS.register(modBus);
        stub("register", modBus);
        modBus.addListener((EntityAttributeCreationEvent e) -> {
            e.put(RAT.get(), GsRat.attributen().build());
            e.put(REUZENSPIN.get(), GsReuzenspin.attributen().build());
            e.put(WOLF.get(), GsWolf.attributen().build());
            e.put(DISTELKOBOLD.get(), GsDistelkobold.attributen().build());
        });
        modBus.addListener((FMLCommonSetupEvent e) -> e.enqueueWork(() -> {
            GsGevechtItems.naRegistratie();
            stub("naRegistratie", null);
        }));
        NeoForge.EVENT_BUS.addListener((RegisterCommandsEvent e) -> GsGevechtCommando.register(e));
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> {
            if (e.getEntity() instanceof net.minecraft.server.level.ServerPlayer p) {
                GsGevechtData d = GsGevechtData.van(p);
                d.invoer.clear();
                d.actief = 0;
            }
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerChangedDimensionEvent e) -> {
            if (e.getEntity() instanceof net.minecraft.server.level.ServerPlayer p) {
                GsGevechtData d = GsGevechtData.van(p);
                d.invoer.clear();
                d.actief = 0;
                d.vuil = true;
            }
        });
    }

    public static void payloads(PayloadRegistrar r) {
        GsGevechtPayloads.register(r);
    }

    /** The test stubs of other agents' items ({@code GsGevechtStub}; the lead deletes that file when merging, this keeps working). */
    private static void stub(String methode, IEventBus modBus) {
        try {
            Class<?> c = Class.forName("nl.juiced.guhs.feature.guhscape.gevecht.GsGevechtStub");
            if (modBus != null) {
                c.getMethod(methode, IEventBus.class).invoke(null, modBus);
            } else {
                c.getMethod(methode).invoke(null);
            }
        } catch (ClassNotFoundException e) {
            // (merged: the real items exist)
        } catch (ReflectiveOperationException e) {
            com.mojang.logging.LogUtils.getLogger().warn("Guhscape gevecht: stub {} failed", methode, e);
        }
    }
}
