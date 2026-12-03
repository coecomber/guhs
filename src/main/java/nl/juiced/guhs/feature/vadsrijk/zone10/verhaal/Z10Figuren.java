package nl.juiced.guhs.feature.vadsrijk.zone10.verhaal;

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

/** The entity types of the zone-10 people: one for the guhs that not everyone sees, one per figure model (VERHAAL10 13, blad5_npcs, Drukduim C). */
public final class Z10Figuren {
    /** The size of a model in blocks: its scale (the concept models are drawn at 16 pixels per block), hitbox width and height. */
    public record Maat(float schaal, float breed, float hoog) {
    }

    public static final Map<String, Maat> SOORTEN = new LinkedHashMap<>();
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, Guhs.MODID);
    public static final Map<String, DeferredHolder<EntityType<?>, EntityType<Z10Figuur>>> TYPES = new LinkedHashMap<>();
    private static final Maat GEWOON = new Maat(1f, 0.9f, 0.9f);
    public static final DeferredHolder<EntityType<?>, EntityType<Z10Guh>> GUH = ENTITIES.register("vr_zone10_npc",
            () -> EntityType.Builder.<Z10Guh>of(Z10Guh::new, MobCategory.MISC).sized(0.9f, 0.8f).eyeHeight(0.55f).clientTrackingRange(10).noSave()
                    .build(ResourceKey.create(Registries.ENTITY_TYPE, Guhs.id("vr_zone10_npc"))));

    static {   // (the concept models of renders-holleberg/wezens, drawn at 16 pixels per block; tools/features/zone10_verhaal/figuren10.py)
        soort("verzetsleider", 0.72f, 1.0f, 1.9f);
        soort("smokkelaar", 0.75f, 1.0f, 1.7f);
        soort("oudste", 0.75f, 1.0f, 1.7f);
        soort("smid", 0.75f, 1.0f, 1.7f);
        soort("opzichter", 0.78f, 1.0f, 1.7f);
        soort("boorploeg", 0.78f, 1.0f, 1.7f);
        soort("vluchteling", 0.75f, 0.9f, 1.6f);
        soort("kind", 0.6f, 0.7f, 1.0f);
        soort("steenwacht", 0.8f, 1.2f, 2.5f);
        soort("mijnwerker0", 0.75f, 1.0f, 1.7f);
        soort("mijnwerker1", 0.75f, 1.0f, 1.7f);
        soort("verzet0", 0.75f, 1.0f, 1.7f);
        soort("verzet1", 0.75f, 1.0f, 1.7f);
        soort("visser0", 0.75f, 1.0f, 1.7f);
        soort("visser1", 0.75f, 1.0f, 1.7f);
        soort("drukduim", 0.8f, 4.0f, 4.6f);
        soort("persknecht", 0.7f, 1.0f, 2.0f);
        soort("echootje", 0.6f, 0.8f, 1.5f);
        soort("salamandertje", 1.0f, 0.8f, 0.5f);
        soort("kristalreus", 0.8f, 3.0f, 4.2f);
    }

    private Z10Figuren() {
    }

    private static void soort(String id, float schaal, float breed, float hoog) {
        SOORTEN.put(id, new Maat(schaal, breed, hoog));
        String naam = "vr_zone10_npc_" + id;
        TYPES.put(id, ENTITIES.register(naam, () -> EntityType.Builder.<Z10Figuur>of((t, l) -> new Z10Figuur(t, l, id), MobCategory.MISC).sized(breed, hoog)
                .eyeHeight(hoog * 0.8f).clientTrackingRange(10).noSave().build(ResourceKey.create(Registries.ENTITY_TYPE, Guhs.id(naam)))));
    }

    /** The size of this entity type (also asked while the entity is being built, so by type, not by field). */
    static Maat maat(EntityType<?> type) {
        for (Map.Entry<String, DeferredHolder<EntityType<?>, EntityType<Z10Figuur>>> e : TYPES.entrySet()) {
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
