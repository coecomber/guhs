package nl.juiced.guhs.feature.vadsrijk.zone10.bazen;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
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
import nl.juiced.guhs.feature.vadsrijk.kern.Vadsrijk;
import nl.juiced.guhs.feature.vadsrijk.kern.baas.Arena;
import nl.juiced.guhs.feature.vadsrijk.kern.baas.Arenas;
import nl.juiced.guhs.feature.vadsrijk.kern.mob.VadsrijkMob;
import nl.juiced.guhs.feature.vadsrijk.npc.QuestMotor;
import nl.juiced.guhs.feature.vadsrijk.zone3.bazen.Z3Doel;
import nl.juiced.guhs.feature.vadsrijk.zone10.Z10Ids;

/**
 * Zone 10 "De Holle Berg", slice bazen (SPELEN10 2 and 3): the field bosses De Grote Boorworm ({@link GroteBoorworm}, arena
 * {@code zone10bazen:boorworm}, lv 87, in De Put) and De Kristalreus ({@link Kristalreus}, arena {@code zone10bazen:kristalreus}, lv 89, his bed
 * in the Kathedraal), the victim fight Het Bergeshart ({@link Bergeshart}, hq06: action {@code zone10_hart:start}), their objects, the named
 * items ({@link Z10BazenLoot}) and the dev command {@code /guhs vadsrijk zone10bazen}. Texts tools/features/vadsrijk_zone10_bazen.py (lang
 * {@code vadsrijk.zone10bazen.*}), models tools/features/zone10_modellen.py.
 */
public final class Z10BazenRegistry {
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, Guhs.MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Guhs.MODID);
    /** Object name -> type (the client draws each with its own model). */
    public static final Map<String, DeferredHolder<EntityType<?>, EntityType<Z3Doel>>> DOELEN = new LinkedHashMap<>();

    private static <T extends Monster> DeferredHolder<EntityType<?>, EntityType<T>> baas(String id, EntityType.EntityFactory<T> f, float b, float h) {
        return ENTITIES.register(id, () -> EntityType.Builder.<T>of(f, MobCategory.MONSTER).sized(b, h).eyeHeight(h * 0.8f).clientTrackingRange(16)
                .build(ResourceKey.create(Registries.ENTITY_TYPE, Guhs.id(id))));
    }

    private static DeferredHolder<EntityType<?>, EntityType<Z3Doel>> doel(String naam, float b, float h) {
        var d = baas("vr_zone10_baas_" + naam, Z3Doel::new, b, h);
        DOELEN.put(naam, d);
        return d;
    }

    public static final DeferredHolder<EntityType<?>, EntityType<GroteBoorworm>> BOORWORM = baas("vr_zone10_baas_boorworm", GroteBoorworm::new, 3.4f, 3.3f);
    public static final DeferredHolder<EntityType<?>, EntityType<Kristalreus>> KRISTALREUS = baas("vr_zone10_baas_kristalreus", Kristalreus::new, 2.6f, 5.2f);
    public static final DeferredHolder<EntityType<?>, EntityType<Bergeshart>> BERGESHART = baas("vr_zone10_baas_bergeshart", Bergeshart::new, 3.0f, 5.2f);
    public static final DeferredHolder<EntityType<?>, EntityType<Z3Doel>> KOPPELING = doel("koppeling", 0.9f, 0.9f);
    public static final DeferredHolder<EntityType<?>, EntityType<Z3Doel>> STEUNBALK = doel("steunbalk", 1.0f, 4.0f);
    public static final DeferredHolder<EntityType<?>, EntityType<Z3Doel>> KANDIJKIST = doel("kandijkist", 1.0f, 1.0f);
    public static final DeferredHolder<EntityType<?>, EntityType<Z3Doel>> UITLAAT = doel("uitlaat", 1.0f, 1.0f);
    public static final DeferredHolder<EntityType<?>, EntityType<Z3Doel>> BOORBITJE = doel("boorbitje", 0.8f, 0.8f);
    public static final DeferredHolder<EntityType<?>, EntityType<Z3Doel>> ZINGKRISTAL = doel("zingkristal", 1.2f, 1.6f);
    public static final DeferredHolder<EntityType<?>, EntityType<Z3Doel>> KORST = doel("korst", 1.2f, 1.2f);
    public static final DeferredHolder<EntityType<?>, EntityType<Z3Doel>> PERSLEIDING = doel("persleiding", 1.0f, 1.6f);
    public static final DeferredHolder<EntityType<?>, EntityType<Z3Doel>> WARM_LANTAARN = doel("warm_lantaarn", 1.0f, 0.8f);
    public static final DeferredHolder<EntityType<?>, EntityType<Z3Doel>> WARM_SOEP = doel("warm_soep", 1.0f, 0.8f);
    public static final DeferredHolder<EntityType<?>, EntityType<Z3Doel>> WARM_SJAAL = doel("warm_sjaal", 1.0f, 0.8f);
    public static final DeferredHolder<EntityType<?>, EntityType<Z3Doel>> WARM_GLIMVIS = doel("warm_glimvis", 1.0f, 0.8f);

    public static final String ARENA_BOORWORM = "zone10bazen:boorworm", ARENA_KRISTALREUS = "zone10bazen:kristalreus";
    public static final int LV_BOORWORM = 87, LV_KRISTALREUS = 89, RESPAWN = 1200;

    static {
        Z10BazenLoot.TROFEEEN.size();   // (initialises Z10BazenLoot: the named items register on ITEMS too)
    }

    private Z10BazenRegistry() {
    }

    public static void register(IEventBus modBus) {
        ENTITIES.register(modBus);
        ITEMS.register(modBus);
        modBus.addListener((EntityAttributeCreationEvent e) -> {
            e.put(BOORWORM.get(), VadsrijkMob.basisAttributen().add(Attributes.KNOCKBACK_RESISTANCE, 1.0).add(Attributes.FOLLOW_RANGE, 64)
                    .add(Attributes.MOVEMENT_SPEED, 0.3).add(Attributes.STEP_HEIGHT, 1.6).build());
            e.put(KRISTALREUS.get(), VadsrijkMob.basisAttributen().add(Attributes.KNOCKBACK_RESISTANCE, 1.0).add(Attributes.FOLLOW_RANGE, 64)
                    .add(Attributes.MOVEMENT_SPEED, 0.26).add(Attributes.STEP_HEIGHT, 1.6).build());
            e.put(BERGESHART.get(), VadsrijkMob.basisAttributen().add(Attributes.KNOCKBACK_RESISTANCE, 1.0).add(Attributes.MOVEMENT_SPEED, 0.0).build());
            for (var t : DOELEN.values()) {
                e.put(t.get(), VadsrijkMob.basisAttributen().add(Attributes.KNOCKBACK_RESISTANCE, 1.0).build());
            }
        });
        Z10BazenLoot.typen();
        Z10BazenLoot.register();
        arenas();
        QuestMotor.ACTIES.put(Z10Ids.ACTIE_HART, (p, arg) -> {
            ServerLevel sl = Vadsrijk.level(p.level().getServer());
            if (sl != null && (arg == null || arg.isEmpty() || "start".equals(arg))) {
                Bergeshart.start(sl, p);
            }
        });
        NeoForge.EVENT_BUS.addListener(Z10BazenCommando::register);
    }

    private static void arenas() {
        if (Arenas.van(ARENA_BOORWORM) == null) {
            var c = Z10BazenPlekken.PUT;
            Arenas.registreer(new Arena(ARENA_BOORWORM, c, Z10BazenPlekken.PUT_STRAAL, c.offset(0, 0, Z10BazenPlekken.PUT_STRAAL + 3), RESPAWN, c.offset(6, 1, 8),
                    "vadsrijk.zone10bazen.baas.boorworm").met(Z10BazenPlekken.PUT_STRAAL, 8, 24), sl -> {
                        GroteBoorworm w = BOORWORM.get().create(sl, EntitySpawnReason.SPAWNER);
                        if (w != null) {
                            w.stelIn(LV_BOORWORM, null, false, Set.of());
                        }
                        return w;
                    });
        }
        if (Arenas.van(ARENA_KRISTALREUS) == null) {
            var c = Z10BazenPlekken.REUZENBED;
            Arenas.registreer(new Arena(ARENA_KRISTALREUS, c, Z10BazenPlekken.BED_STRAAL, c.offset(0, 0, Z10BazenPlekken.BED_STRAAL + 3), RESPAWN, c.offset(6, 1, 8),
                    "vadsrijk.zone10bazen.baas.kristalreus").met(Z10BazenPlekken.BED_STRAAL, 10, 30), sl -> {
                        Kristalreus r = KRISTALREUS.get().create(sl, EntitySpawnReason.SPAWNER);
                        if (r != null) {
                            r.stelIn(LV_KRISTALREUS, null, false, Set.of());
                        }
                        return r;
                    });
        }
    }

    /** The arenas of this slice (tests, the dev command). */
    public static List<String> arenaIds() {
        return List.of(ARENA_BOORWORM, ARENA_KRISTALREUS);
    }

    public static void payloads(PayloadRegistrar registrar) {
    }
}
