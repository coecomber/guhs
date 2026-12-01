package nl.juiced.guhs.feature.vadsrijk.zone9.figuren;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BiPredicate;

import javax.annotation.Nullable;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.entity.GuhEntity;
import nl.juiced.guhs.feature.vadsrijk.npc.Npcs;

/**
 * Zone 9, slice figuren: one entity type {@code vr_z9_npc_<id>} per figure of the tales (npc id = {@code z9_<id>}), registered with
 * {@link Npcs#soort}: whoever makes the NpcDef (slice verhaal) gets the right model by the npc id alone. Models and sizes:
 * tools/vadsrijk/zone9/figuren9.py. What changes for a viewer after a closing line (Het Mooie Guhje, Pietje's hat, the sock ...) is hidden
 * or shown per viewer by the renderer.
 */
public final class Z9Figuren {
    /** Scale of the model (16 units = 1 block), hitbox width and height, top of the model (the name floats above it), in blocks. */
    public record Maat(float schaal, float breed, float hoog, float top) {
    }

    public static final Map<String, Maat> SOORTEN = new LinkedHashMap<>();
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, Guhs.MODID);
    public static final Map<String, DeferredHolder<EntityType<?>, EntityType<Z9Figuur>>> TYPES = new LinkedHashMap<>();
    /** Npc ids that share another figure's model: Slip is the second page. */
    public static final Map<String, String> ZELFDE = Map.of("slip", "sleep");
    /** The seven Blubs: one model, seven textures. */
    public static final List<String> BLUBS = List.of("nat", "natter", "natst", "plons", "spetter", "drup", "handdoek");
    /** Does this player see this figure (npc id)? All must agree (slice verhaal: the Wolf with the scarf, the king in the garden ...). */
    public static final List<BiPredicate<ServerPlayer, String>> ZICHT = new CopyOnWriteArrayList<>();
    private static final Maat GEWOON = new Maat(1f, 0.9f, 0.9f, 1f);

    static {
        Z9FigurenMaten.vul();
    }

    private Z9Figuren() {
    }

    static void soort(String id, float schaal, float breed, float hoog, float top) {
        SOORTEN.put(id, new Maat(schaal, breed, hoog, top));
        String naam = "vr_z9_npc_" + id;
        TYPES.put(id, ENTITIES.register(naam, () -> EntityType.Builder.<Z9Figuur>of((t, l) -> new Z9Figuur(t, l, id), MobCategory.MISC).sized(breed, hoog)
                .eyeHeight(hoog * 0.8f).clientTrackingRange(6).noSave().build(ResourceKey.create(Registries.ENTITY_TYPE, Guhs.id(naam)))));
    }

    /** The figure id of an npc id ({@code z9_slip} gives {@code sleep}); null: not one of ours. */
    @Nullable
    public static String figuur(String npc) {
        String id = npc.startsWith("z9_") ? npc.substring(3) : npc;
        id = ZELFDE.getOrDefault(id, id);
        return SOORTEN.containsKey(id) ? id : null;
    }

    /** The entity type of a figure, by its name or its npc id (null: not one of ours). */
    @Nullable
    public static EntityType<Z9Figuur> type(String naam) {
        String id = figuur(naam);
        return id == null ? null : TYPES.get(id).get();
    }

    /** The sizes of a figure, by its name or its npc id. */
    public static Maat maat(String naam) {
        String id = figuur(naam);
        return id == null ? GEWOON : SOORTEN.get(id);
    }

    /** The sizes of this entity type (also asked while the entity is being built, so by type, not by field). */
    static Maat maat(EntityType<?> type) {
        for (Map.Entry<String, DeferredHolder<EntityType<?>, EntityType<Z9Figuur>>> e : TYPES.entrySet()) {
            if (e.getValue().isBound() && e.getValue().get() == type) {
                return SOORTEN.get(e.getKey());
            }
        }
        return GEWOON;
    }

    static void register(IEventBus modBus) {
        ENTITIES.register(modBus);
        TYPES.forEach((id, t) -> Npcs.soort("z9_" + id, t));
        ZELFDE.forEach((id, van) -> Npcs.soort("z9_" + id, TYPES.get(van)));
        modBus.addListener((EntityAttributeCreationEvent e) -> TYPES.values().forEach(t -> e.put(t.get(), GuhEntity.createAttributes().build())));
    }
}
