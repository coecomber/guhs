package nl.juiced.guhs.feature.vadsrijk.zone10.kerker;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.feature.vadsrijk.kern.mob.VadsrijkMob;
import nl.juiced.guhs.feature.vadsrijk.zone10.kerker.baas.DiepsteGat;
import nl.juiced.guhs.feature.vadsrijk.zone10.kerker.baas.Knipperlicht;
import nl.juiced.guhs.feature.vadsrijk.zone10.kerker.baas.Stutreus;
import nl.juiced.guhs.feature.vadsrijk.zone10.kerker.baas.Z10KerkerBaas;
import nl.juiced.guhs.feature.vadsrijk.zone3.bazen.Z3Doel;
import nl.juiced.guhs.feature.vadsrijk.zone8.bazen.Z8BazenRegistry;

/**
 * Zone 10 "De Holle Berg", slice kerker: the dungeon De Diepe Mijn under De Put ({@link DiepeMijn}: the run, the rides, the pumps,
 * Kiezelbaard; {@link MijnBouw}: its blocks; {@link Z10KerkerToegang}: Schacht Nul per player, quest action {@code zone10_kerker:open|dicht}),
 * with Knipperlicht, De Stutreus and Het Diepste Gat. Entities {@code vr_zone10_kerker_*}, lang {@code vadsrijk.zone10kerker.*}, dev command
 * {@code /guhs vadsrijk zone10kerker}; resources tools/features/vadsrijk_zone10_kerker.py and tools/vadsrijk/zone10/kerker/*.py.
 */
public final class Z10KerkerRegistry {
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, Guhs.MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Guhs.MODID);

    public static final DeferredHolder<EntityType<?>, EntityType<Knipperlicht>> KNIPPERLICHT = Z8BazenRegistry.baas(ENTITIES, "vr_zone10_kerker_baas_knipperlicht",
            Knipperlicht::new, 2.0f, 3.4f);
    public static final DeferredHolder<EntityType<?>, EntityType<Stutreus>> STUTREUS = Z8BazenRegistry.baas(ENTITIES, "vr_zone10_kerker_baas_stutreus", Stutreus::new,
            3.0f, 7.6f);
    public static final DeferredHolder<EntityType<?>, EntityType<DiepsteGat>> DIEPSTE_GAT = Z8BazenRegistry.baas(ENTITIES, "vr_zone10_kerker_baas_diepste_gat",
            DiepsteGat::new, 6.0f, 1.6f);
    /** The mechanic objects and the run's figures (zone 3's Z3Doel with our models). */
    public static final DeferredHolder<EntityType<?>, EntityType<Z3Doel>> DWAALLICHT = Z8BazenRegistry.baas(ENTITIES, "vr_zone10_kerker_dwaallicht", Z3Doel::new, 0.9f, 0.9f);
    public static final DeferredHolder<EntityType<?>, EntityType<Z3Doel>> LAMPHAAK = Z8BazenRegistry.baas(ENTITIES, "vr_zone10_kerker_lamphaak", Z3Doel::new, 1.2f, 2.2f);
    public static final DeferredHolder<EntityType<?>, EntityType<Z3Doel>> SCHEUR = Z8BazenRegistry.baas(ENTITIES, "vr_zone10_kerker_scheur", Z3Doel::new, 1.6f, 0.4f);
    public static final DeferredHolder<EntityType<?>, EntityType<Z3Doel>> ADER = Z8BazenRegistry.baas(ENTITIES, "vr_zone10_kerker_ader", Z3Doel::new, 1.0f, 1.2f);
    public static final DeferredHolder<EntityType<?>, EntityType<Z3Doel>> KAR = Z8BazenRegistry.baas(ENTITIES, "vr_zone10_kerker_kar", Z3Doel::new, 1.4f, 1.4f);
    public static final DeferredHolder<EntityType<?>, EntityType<Z3Doel>> POMP = Z8BazenRegistry.baas(ENTITIES, "vr_zone10_kerker_pomp", Z3Doel::new, 0.9f, 1.8f);
    public static final DeferredHolder<EntityType<?>, EntityType<Z3Doel>> KIEZELBAARD = Z8BazenRegistry.baas(ENTITIES, "vr_zone10_kerker_kiezelbaard", Z3Doel::new, 1.0f, 2.0f);
    public static final DeferredHolder<EntityType<?>, EntityType<Z3Doel>> WORTELS = Z8BazenRegistry.baas(ENTITIES, "vr_zone10_kerker_wortels", Z3Doel::new, 0.5f, 0.5f);
    /** A seat of the mine's rides (the big lorrie, the bucket, the liftkooi). */
    public static final DeferredHolder<EntityType<?>, EntityType<MijnRit>> RIT = ENTITIES.register("vr_zone10_kerker_rit",
            () -> EntityType.Builder.<MijnRit>of(MijnRit::new, MobCategory.MISC).sized(1.2f, 0.8f).noSummon().fireImmune().clientTrackingRange(10)
                    .updateInterval(20).build(ResourceKey.create(Registries.ENTITY_TYPE, Guhs.id("vr_zone10_kerker_rit"))));

    /** The loan items: the lamp, a prop, a bowl of soup. */
    public static final DeferredItem<Item> LAMP = leen("vr_zone10_kerker_lamp", "lamp");
    public static final DeferredItem<Item> STUT = leen("vr_zone10_kerker_stut", "stut");
    public static final DeferredItem<Item> SOEP = leen("vr_zone10_kerker_soep", "soep");

    /** Command name -> boss type (dev command, gametests). */
    public static final Map<String, DeferredHolder<EntityType<?>, ? extends EntityType<? extends Z10KerkerBaas>>> BAZEN = new LinkedHashMap<>();

    static {
        BAZEN.put("knipperlicht", KNIPPERLICHT);
        BAZEN.put("stutreus", STUTREUS);
        BAZEN.put("diepste_gat", DIEPSTE_GAT);
    }

    private Z10KerkerRegistry() {
    }

    private static DeferredItem<Item> leen(String id, String soort) {
        return ITEMS.registerItem(id, p -> new MijnLeen(p, soort), () -> new Item.Properties().stacksTo(1));
    }

    public static void register(IEventBus modBus) {
        ENTITIES.register(modBus);
        ITEMS.register(modBus);
        modBus.addListener((EntityAttributeCreationEvent e) -> {
            for (var t : List.of(KNIPPERLICHT, STUTREUS, DIEPSTE_GAT)) {
                e.put(t.get(), VadsrijkMob.basisAttributen().add(Attributes.KNOCKBACK_RESISTANCE, 1.0).add(Attributes.FOLLOW_RANGE, 40)
                        .add(Attributes.MOVEMENT_SPEED, 0.3).add(Attributes.STEP_HEIGHT, 1.2).build());
            }
            for (var t : List.of(DWAALLICHT, LAMPHAAK, SCHEUR, ADER, KAR, POMP, KIEZELBAARD, WORTELS)) {
                e.put(t.get(), VadsrijkMob.basisAttributen().add(Attributes.KNOCKBACK_RESISTANCE, 1.0).build());
            }
        });
        Z10KerkerToegang.registreer();
        DiepeMijn.registreer();
        nl.juiced.guhs.feature.vadsrijk.stadsleven.StadsLeven.GEEN_LEVEN.add(v -> Z10KerkerPlekken.in(v.x, v.y, v.z));
        NeoForge.EVENT_BUS.addListener(Z10KerkerCommando::register);
    }

    public static void payloads(PayloadRegistrar registrar) {
    }
}
