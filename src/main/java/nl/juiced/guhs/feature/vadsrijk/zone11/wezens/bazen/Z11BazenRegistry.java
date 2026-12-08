package nl.juiced.guhs.feature.vadsrijk.zone11.wezens.bazen;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Supplier;

import net.minecraft.core.BlockPos;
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
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.feature.vadsrijk.kern.Vadsrijk;
import nl.juiced.guhs.feature.vadsrijk.kern.baas.Arena;
import nl.juiced.guhs.feature.vadsrijk.kern.baas.Arenas;
import nl.juiced.guhs.feature.vadsrijk.kern.baas.VadsrijkBaas;
import nl.juiced.guhs.feature.vadsrijk.kern.mob.VadsrijkMob;
import nl.juiced.guhs.feature.vadsrijk.npc.QuestMotor;
import nl.juiced.guhs.feature.vadsrijk.zone3.bazen.Z3Doel;
import nl.juiced.guhs.feature.vadsrijk.zone11.Z11Ids;

/**
 * Zone 11 "Het Keizerrijk", the field bosses (SPELEN11 2; part of the slice wezens): De Uitgeholde Kudde ({@link UitgeholdeKudde}, lv 93),
 * De Grote Pomp ({@link GrotePomp}, lv 95), De Stempelkolos ({@link Stempelkolos}, lv 97), De Vingerwacht ({@link Vingerwacht}, lv 98), each
 * in its arena {@code zone11bazen:<id>} on its place ({@link Z11BazenPlekken}); their objects ({@code vr_zone11_baas_<baas>_<deel>}), the
 * named items ({@link Z11BazenLoot}) and the action {@code zone11_veldbaas:<id>} (the boss now, when it is away). Texts
 * tools/features/vadsrijk_zone11_wezens.py (lang {@code vadsrijk.zone11bazen.*}), models tools/features/zone11_modellen.py.
 */
public final class Z11BazenRegistry {
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, Guhs.MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Guhs.MODID);
    public static final Map<String, DeferredHolder<EntityType<?>, EntityType<Z3Doel>>> DOELEN = new LinkedHashMap<>();
    public static final Map<String, DeferredHolder<EntityType<?>, ? extends EntityType<? extends Z11Baas>>> BAZEN = new LinkedHashMap<>();

    private static <T extends Monster> DeferredHolder<EntityType<?>, EntityType<T>> type(String id, EntityType.EntityFactory<T> f, float b, float h) {
        return ENTITIES.register(id, () -> EntityType.Builder.<T>of(f, MobCategory.MONSTER).sized(b, h).eyeHeight(h * 0.8f).clientTrackingRange(16)
                .build(ResourceKey.create(Registries.ENTITY_TYPE, Guhs.id(id))));
    }

    private static <T extends Z11Baas> DeferredHolder<EntityType<?>, EntityType<T>> baas(String naam, EntityType.EntityFactory<T> f, float b, float h) {
        DeferredHolder<EntityType<?>, EntityType<T>> d = type("vr_zone11_baas_" + naam, f, b, h);
        BAZEN.put(naam, d);
        return d;
    }

    private static DeferredHolder<EntityType<?>, EntityType<Z3Doel>> doel(String naam, float b, float h) {
        var d = type("vr_zone11_baas_" + naam, Z3Doel::new, b, h);
        DOELEN.put(naam, d);
        return d;
    }

    public static final DeferredHolder<EntityType<?>, EntityType<UitgeholdeKudde>> KUDDE = baas("kudde", UitgeholdeKudde::new, 3.0f, 4.2f);
    public static final DeferredHolder<EntityType<?>, EntityType<GrotePomp>> GROTE_POMP = baas("grote_pomp", GrotePomp::new, 3.4f, 6.0f);
    public static final DeferredHolder<EntityType<?>, EntityType<Stempelkolos>> STEMPELKOLOS = baas("stempelkolos", Stempelkolos::new, 3.6f, 3.0f);
    public static final DeferredHolder<EntityType<?>, EntityType<Vingerwacht>> VINGERWACHT = baas("vingerwacht", Vingerwacht::new, 1.6f, 3.0f);
    public static final DeferredHolder<EntityType<?>, EntityType<Z3Doel>> SCHAAP = doel("kudde_schaap", 1.1f, 1.5f);
    public static final DeferredHolder<EntityType<?>, EntityType<Z3Doel>> HERDERSBEL = doel("kudde_herdersbel", 0.8f, 1.6f);
    public static final DeferredHolder<EntityType<?>, EntityType<Z3Doel>> KRAAN = doel("grote_pomp_kraan", 0.9f, 1.2f);
    public static final DeferredHolder<EntityType<?>, EntityType<Z3Doel>> DRUPPEL = doel("grote_pomp_druppel", 0.7f, 0.7f);
    public static final DeferredHolder<EntityType<?>, EntityType<Z3Doel>> LEK = doel("grote_pomp_lek", 0.9f, 1.0f);
    public static final DeferredHolder<EntityType<?>, EntityType<Z3Doel>> INKTKUSSEN = doel("stempelkolos_inktkussen", 1.2f, 0.6f);
    public static final DeferredHolder<EntityType<?>, EntityType<Z3Doel>> LESSENAAR = doel("stempelkolos_lessenaar", 1.0f, 1.3f);
    public static final DeferredHolder<EntityType<?>, EntityType<Z3Doel>> BEELD = doel("vingerwacht_beeld", 1.6f, 3.0f);
    public static final DeferredHolder<EntityType<?>, EntityType<Z3Doel>> SOKKEL = doel("vingerwacht_sokkel", 1.6f, 0.5f);

    /** Arena id per boss, level, place and radius. */
    public record Plek(String arena, int level, BlockPos centrum, int straal) {
    }

    public static final Map<String, Plek> PLEKKEN = Map.of(
            "kudde", new Plek("zone11bazen:kudde", 93, Z11BazenPlekken.KUDDE, Z11BazenPlekken.KUDDE_STRAAL),
            "grote_pomp", new Plek("zone11bazen:grote_pomp", 95, Z11BazenPlekken.POMP, Z11BazenPlekken.POMP_STRAAL),
            "stempelkolos", new Plek("zone11bazen:stempelkolos", 97, Z11BazenPlekken.KOLOS, Z11BazenPlekken.KOLOS_STRAAL),
            "vingerwacht", new Plek("zone11bazen:vingerwacht", 98, Z11BazenPlekken.VINGERWACHT, Z11BazenPlekken.VINGER_STRAAL));
    public static final int RESPAWN = 1200;

    static {
        Z11BazenLoot.TROFEEEN.size();   // (initialises Z11BazenLoot: the named items register on ITEMS too)
    }

    private Z11BazenRegistry() {
    }

    public static void register(IEventBus modBus) {
        ENTITIES.register(modBus);
        ITEMS.register(modBus);
        modBus.addListener((EntityAttributeCreationEvent e) -> {
            e.put(KUDDE.get(), VadsrijkMob.basisAttributen().add(Attributes.KNOCKBACK_RESISTANCE, 1.0).add(Attributes.FOLLOW_RANGE, 64)
                    .add(Attributes.MOVEMENT_SPEED, 0.28).add(Attributes.STEP_HEIGHT, 1.6).build());
            for (var t : List.of(GROTE_POMP, STEMPELKOLOS, VINGERWACHT)) {
                e.put(t.get(), VadsrijkMob.basisAttributen().add(Attributes.KNOCKBACK_RESISTANCE, 1.0).add(Attributes.FOLLOW_RANGE, 64)
                        .add(Attributes.MOVEMENT_SPEED, 0.0).build());
            }
            for (var t : DOELEN.values()) {
                e.put(t.get(), VadsrijkMob.basisAttributen().add(Attributes.KNOCKBACK_RESISTANCE, 1.0).build());
            }
        });
        Z11BazenLoot.typen();
        arenas();
        QuestMotor.ACTIES.put(Z11Ids.ACTIE_VELDBAAS, (p, arg) -> {
            ServerLevel sl = Vadsrijk.level(p.level().getServer());
            Plek pl = arg == null ? null : PLEKKEN.get(arg.equals("pomp") ? "grote_pomp" : arg.equals("kolos") ? "stempelkolos" : arg);
            if (sl != null && pl != null && Arenas.baas(sl, pl.arena()) == null) {
                Arenas.reset(sl.getServer(), pl.arena());
            }
        });
        NeoForge.EVENT_BUS.addListener(Z11BazenCommando::register);
    }

    @SuppressWarnings("unchecked")
    private static void arenas() {
        for (Map.Entry<String, Plek> e : PLEKKEN.entrySet()) {
            Plek pl = e.getValue();
            if (Arenas.van(pl.arena()) != null) {
                continue;
            }
            Supplier<? extends EntityType<? extends Z11Baas>> type = BAZEN.get(e.getKey());
            BlockPos c = pl.centrum();
            Function<ServerLevel, VadsrijkBaas> maker = sl -> {
                Z11Baas b = type.get().create(sl, EntitySpawnReason.SPAWNER);
                if (b != null) {
                    b.stelIn(pl.level(), null, false, Set.of());
                }
                return b;
            };
            Arenas.registreer(new Arena(pl.arena(), c, pl.straal(), c.offset(0, 0, pl.straal() + 3), RESPAWN, c.offset(6, 1, 8),
                    "vadsrijk.zone11bazen.baas." + e.getKey()).met(pl.straal(), 8, 24), maker);
        }
    }

    /** The arenas of the field bosses (tests, the dev command), in SPELEN11 order. */
    public static List<String> arenaIds() {
        return Z11Ids.VELDBAZEN.stream().map(b -> PLEKKEN.get(b).arena()).toList();
    }
}
