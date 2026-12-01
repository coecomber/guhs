package nl.juiced.guhs.feature.vadsrijk.zone8.verhaal;

import java.util.LinkedHashMap;
import java.util.Map;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.entity.GuhEntity;

/** The entity types of the zone-8 people: one for the guhs that not everyone sees, one per figure model. */
public final class Z8Figuren {
    /** The size of a model in blocks: its scale (the concept models are drawn at 16 pixels per block), hitbox width and height. */
    public record Maat(float schaal, float breed, float hoog) {
    }

    public static final Map<String, Maat> SOORTEN = new LinkedHashMap<>();
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, Guhs.MODID);
    public static final Map<String, DeferredHolder<EntityType<?>, EntityType<Z8Figuur>>> TYPES = new LinkedHashMap<>();
    private static final Maat GEWOON = new Maat(1f, 0.9f, 0.9f);
    public static final DeferredHolder<EntityType<?>, EntityType<Z8Guh>> GUH = ENTITIES.register("vr_z8_npc",
            () -> EntityType.Builder.<Z8Guh>of(Z8Guh::new, MobCategory.MISC).sized(0.9f, 0.8f).eyeHeight(0.55f).clientTrackingRange(10).noSave()
                    .build(ResourceKey.create(Registries.ENTITY_TYPE, Guhs.id("vr_z8_npc"))));

    static {
        soort("streng_dicht", 0.9f, 1.4f, 1.3f);   // (visor down: nothing to see before the reveal)
        soort("piekenier", 0.85f, 1.0f, 2.0f);
        soort("dapper", 0.8f, 1.4f, 2.4f);
        soort("harnas", 0.8f, 1.3f, 3.0f);
        soort("gloei", 0.6f, 1.4f, 2.0f);
    }

    private Z8Figuren() {
    }

    private static void soort(String id, float schaal, float breed, float hoog) {
        SOORTEN.put(id, new Maat(schaal, breed, hoog));
        String naam = "vr_z8_npc_" + id;
        TYPES.put(id, ENTITIES.register(naam, () -> EntityType.Builder.<Z8Figuur>of((t, l) -> new Z8Figuur(t, l, id), MobCategory.MISC).sized(breed, hoog)
                .eyeHeight(hoog * 0.8f).clientTrackingRange(10).noSave().build(ResourceKey.create(Registries.ENTITY_TYPE, Guhs.id(naam)))));
    }

    /** The size of this entity type (also asked while the entity is being built, so by type, not by field). */
    static Maat maat(EntityType<?> type) {
        for (Map.Entry<String, DeferredHolder<EntityType<?>, EntityType<Z8Figuur>>> e : TYPES.entrySet()) {
            if (e.getValue().isBound() && e.getValue().get() == type) {
                return SOORTEN.get(e.getKey());
            }
        }
        return GEWOON;
    }

    static void register(IEventBus modBus) {
        ENTITIES.register(modBus);
        modBus.addListener((EntityAttributeCreationEvent e) -> {
            e.put(GUH.get(), GuhEntity.createAttributes().build());
            TYPES.values().forEach(t -> e.put(t.get(), GuhEntity.createAttributes().build()));
        });
    }
}
