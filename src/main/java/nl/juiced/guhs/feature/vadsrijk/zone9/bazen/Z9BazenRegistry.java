package nl.juiced.guhs.feature.vadsrijk.zone9.bazen;

import java.util.List;
import java.util.Set;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.feature.vadsrijk.kern.Schade;
import nl.juiced.guhs.feature.vadsrijk.kern.baas.Arena;
import nl.juiced.guhs.feature.vadsrijk.kern.baas.Arenas;
import nl.juiced.guhs.feature.vadsrijk.kern.mob.VadsrijkMob;
import nl.juiced.guhs.feature.vadsrijk.zone3.bazen.Z3Doel;

/**
 * Zone 9 "Het Opengeslagen Boek", slice wezens, the field boss: De Grote Boze Wolf ({@link GroteBozeWolf}, arena {@code z9bazen:wolf}),
 * his objects (a piece of roof, the hanky, the ball of wool) and his named items ({@link Z9BazenLoot}). Lang {@code vadsrijk.z9bazen.*},
 * dev command {@code /guhs vadsrijk z9bazen}; resources tools/features/vadsrijk_z9wezens.py.
 */
public final class Z9BazenRegistry {
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, Guhs.MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Guhs.MODID);

    private static <T extends Monster> DeferredHolder<EntityType<?>, EntityType<T>> baas(String id, EntityType.EntityFactory<T> f, float b, float h) {
        return ENTITIES.register(id, () -> EntityType.Builder.<T>of(f, MobCategory.MONSTER).sized(b, h).eyeHeight(h * 0.8f).clientTrackingRange(16)
                .build(ResourceKey.create(Registries.ENTITY_TYPE, Guhs.id(id))));
    }

    public static final DeferredHolder<EntityType<?>, EntityType<GroteBozeWolf>> WOLF = baas("vr_z9_baas_wolf", GroteBozeWolf::new, 2.4f, 4.7f);
    /** The mechanic objects (zone 3's Z3Doel with our models; stand of a piece of roof: 0 wafel, 1 kaas, 2 peperkoek). */
    public static final DeferredHolder<EntityType<?>, EntityType<Z3Doel>> DAKSTUK = baas("vr_z9_baas_dakstuk", Z3Doel::new, 1.2f, 0.8f);
    public static final DeferredHolder<EntityType<?>, EntityType<Z3Doel>> ZAKDOEK = baas("vr_z9_baas_zakdoek", Z3Doel::new, 1.0f, 0.3f);
    public static final DeferredHolder<EntityType<?>, EntityType<Z3Doel>> KLUWEN = baas("vr_z9_baas_kluwen", Z3Doel::new, 1.2f, 1.2f);

    public static final String ARENA = "z9bazen:wolf";
    public static final int LV_WOLF = 82, RESPAWN = 1200;

    static {
        Z9BazenLoot.TROFEE.getId();   // (initialises Z9BazenLoot: the named items register on ITEMS too)
    }

    private Z9BazenRegistry() {
    }

    public static void register(IEventBus modBus) {
        ENTITIES.register(modBus);
        ITEMS.register(modBus);
        modBus.addListener((EntityAttributeCreationEvent e) -> {
            e.put(WOLF.get(), VadsrijkMob.basisAttributen().add(Attributes.KNOCKBACK_RESISTANCE, 1.0).add(Attributes.FOLLOW_RANGE, 64)
                    .add(Attributes.MOVEMENT_SPEED, 0.3).add(Attributes.STEP_HEIGHT, 1.6).build());
            for (var t : List.of(DAKSTUK, ZAKDOEK, KLUWEN)) {
                e.put(t.get(), VadsrijkMob.basisAttributen().add(Attributes.KNOCKBACK_RESISTANCE, 1.0).build());
            }
        });
        Z9BazenLoot.typen();
        Z9BazenEffecten.register();
        // the nap: a real hit by a player (not a status that was already ticking) gets a hug
        Schade.NA_KLAP.add(u -> {
            if (u.klap().doel() instanceof GroteBozeWolf w && w.dut() && u.klap().bron() instanceof ServerPlayer p && u.schade() > 0 && !"status".equals(u.klap().skillId())) {
                w.geslagenInSlaap(p);
            }
        });
        if (Arenas.van(ARENA) == null) {
            var c = Z9BazenPlekken.WOLF;
            Arenas.registreer(new Arena(ARENA, c, Z9BazenPlekken.WOLF_STRAAL, c.offset(0, 0, Z9BazenPlekken.WOLF_STRAAL + 3), RESPAWN, c.offset(6, 1, 8),
                    "vadsrijk.z9bazen.baas.wolf").met(Z9BazenPlekken.WOLF_STRAAL, 10, 22), sl -> {
                        GroteBozeWolf w = WOLF.get().create(sl, EntitySpawnReason.SPAWNER);
                        if (w != null) {
                            w.stelIn(LV_WOLF, null, false, Set.of());
                        }
                        return w;
                    });
        }
        NeoForge.EVENT_BUS.addListener(Z9BazenCommando::register);
    }

    public static void payloads(PayloadRegistrar registrar) {
    }
}
