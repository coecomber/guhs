package nl.juiced.guhs.feature.vadsrijk.zone8.kerker;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.feature.vadsrijk.kern.baas.Arena;
import nl.juiced.guhs.feature.vadsrijk.kern.baas.Arenas;
import nl.juiced.guhs.feature.vadsrijk.kern.mob.VadsrijkMob;
import nl.juiced.guhs.feature.vadsrijk.zone3.bazen.Z3Doel;
import nl.juiced.guhs.feature.vadsrijk.zone8.bazen.Z8Baas;
import nl.juiced.guhs.feature.vadsrijk.zone8.bazen.Z8BazenRegistry;
import nl.juiced.guhs.feature.vadsrijk.zone8.kerker.baas.Deurwachters;
import nl.juiced.guhs.feature.vadsrijk.zone8.kerker.baas.Kruimelwacht;
import nl.juiced.guhs.feature.vadsrijk.zone8.kerker.baas.LegeHarnas;

/**
 * Zone 8 "Het Ridderrijk", slice kerker: the dungeon De Kroonruine under the ruin ({@link Kroonruine}: gate, doors, lift, chairs;
 * {@link KroonBouw}: its rooms), with De Deurwachters, De Kruimelwacht and Het Lege Harnas. Open for who has hq05 ({@link
 * Z8KerkerToegang}, quest action {@code z8_kerker:open|dicht}). Arenas {@code z8kerker:*}, lang {@code vadsrijk.z8kerker.*}, dev command
 * {@code /guhs vadsrijk z8kerker}; resources tools/features/vadsrijk_z8kerker.py.
 */
public final class Z8KerkerRegistry {
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, Guhs.MODID);

    public static final DeferredHolder<EntityType<?>, EntityType<Deurwachters>> DEURWACHTERS = Z8BazenRegistry.baas(ENTITIES, "vr_z8kerker_baas_deurwachters",
            Deurwachters::new, 4.4f, 3.1f);
    public static final DeferredHolder<EntityType<?>, EntityType<Kruimelwacht>> KRUIMELS = Z8BazenRegistry.baas(ENTITIES, "vr_z8kerker_baas_kruimels",
            Kruimelwacht::new, 2.2f, 3.6f);
    public static final DeferredHolder<EntityType<?>, EntityType<LegeHarnas>> HARNAS = Z8BazenRegistry.baas(ENTITIES, "vr_z8kerker_baas_harnas", LegeHarnas::new,
            2.6f, 5.4f);
    /** The mechanic objects (zone 3's Z3Doel with our models). */
    public static final DeferredHolder<EntityType<?>, EntityType<Z3Doel>> DUWPLEK = Z8BazenRegistry.baas(ENTITIES, "vr_z8kerker_duwplek", Z3Doel::new, 1.5f, 1.5f);
    public static final DeferredHolder<EntityType<?>, EntityType<Z3Doel>> KRUIMELHOOP = Z8BazenRegistry.baas(ENTITIES, "vr_z8kerker_kruimelhoop", Z3Doel::new, 1.5f, 1.0f);
    public static final DeferredHolder<EntityType<?>, EntityType<Z3Doel>> KUSSEN = Z8BazenRegistry.baas(ENTITIES, "vr_z8kerker_zitkussen", Z3Doel::new, 0.8f, 0.5f);

    /** Command name -> boss type (dev command, gametests). */
    public static final Map<String, DeferredHolder<EntityType<?>, ? extends EntityType<? extends Z8Baas>>> BAZEN = new LinkedHashMap<>();
    public static final String ARENA_DEURWACHTERS = "z8kerker:deurwachters", ARENA_KRUIMELS = "z8kerker:kruimels", ARENA_HARNAS = "z8kerker:harnas";
    public static final int LV_DEURWACHTERS = 79, LV_KRUIMELS = 79, LV_HARNAS = 80, RESPAWN = 300;

    static {
        BAZEN.put("deurwachters", DEURWACHTERS);
        BAZEN.put("kruimels", KRUIMELS);
        BAZEN.put("harnas", HARNAS);
    }

    private Z8KerkerRegistry() {
    }

    public static void register(IEventBus modBus) {
        ENTITIES.register(modBus);
        modBus.addListener((EntityAttributeCreationEvent e) -> {
            for (var t : List.of(DEURWACHTERS, KRUIMELS, HARNAS)) {
                e.put(t.get(), VadsrijkMob.basisAttributen().add(Attributes.KNOCKBACK_RESISTANCE, 1.0).add(Attributes.FOLLOW_RANGE, 48)
                        .add(Attributes.MOVEMENT_SPEED, 0.3).add(Attributes.STEP_HEIGHT, 1.2).build());
            }
            for (var t : List.of(DUWPLEK, KRUIMELHOOP, KUSSEN)) {
                e.put(t.get(), VadsrijkMob.basisAttributen().add(Attributes.KNOCKBACK_RESISTANCE, 1.0).build());
            }
        });
        Z8KerkerToegang.registreer();
        arenas();
        Kroonruine.registreer();
        nl.juiced.guhs.feature.vadsrijk.stadsleven.StadsLeven.GEEN_LEVEN.add(v -> Z8KerkerPlekken.in(v.x, v.y, v.z));
        NeoForge.EVENT_BUS.addListener(Z8KerkerCommando::register);
    }

    public static void payloads(PayloadRegistrar registrar) {
    }

    private static void arena(Arena a, int lv, Function<ServerLevel, ? extends Z8Baas> maak) {
        Arenas.registreer(a, sl -> {
            Z8Baas b = maak.apply(sl);
            if (b != null) {
                b.stelIn(lv, null, false, Set.of());
            }
            return b;
        });
    }

    /** The three arenas (respawn 5 min, like the other story dungeons). */
    private static void arenas() {
        if (Arenas.van(ARENA_HARNAS) != null) {
            return;
        }
        var a = Z8KerkerPlekken.ZAAL_A;
        arena(new Arena(ARENA_DEURWACHTERS, a, Z8KerkerPlekken.R_A + 1, Z8KerkerPlekken.WAKKER_A, RESPAWN, a.offset(9, 1, 6), "vadsrijk.z8kerker.baas.deurwachters")
                .met(Z8KerkerPlekken.R_A + 1, 2, 9), LV_DEURWACHTERS, sl -> DEURWACHTERS.get().create(sl, EntitySpawnReason.SPAWNER));
        var b = Z8KerkerPlekken.ZAAL_B;
        arena(new Arena(ARENA_KRUIMELS, b, Z8KerkerPlekken.R_B + 1, Z8KerkerPlekken.WAKKER_B, RESPAWN, b.offset(6, 1, -9), "vadsrijk.z8kerker.baas.kruimels")
                .met(Z8KerkerPlekken.R_B + 1, 2, 9), LV_KRUIMELS, sl -> KRUIMELS.get().create(sl, EntitySpawnReason.SPAWNER));
        var h = Z8KerkerPlekken.HAL;
        arena(new Arena(ARENA_HARNAS, h, Z8KerkerPlekken.R_HAL + 1, Z8KerkerPlekken.WAKKER_HAL, RESPAWN, h.offset(6, 1, 14), "vadsrijk.z8kerker.baas.harnas")
                .met(Z8KerkerPlekken.R_HAL + 1, 2, 16), LV_HARNAS, sl -> HARNAS.get().create(sl, EntitySpawnReason.SPAWNER));
    }
}
