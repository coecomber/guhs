package nl.juiced.guhs.feature.vadsrijk.zone8.bazen;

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
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.feature.vadsrijk.kern.Element;
import nl.juiced.guhs.feature.vadsrijk.kern.baas.Arena;
import nl.juiced.guhs.feature.vadsrijk.kern.baas.Arenas;
import nl.juiced.guhs.feature.vadsrijk.kern.mob.VadsrijkMob;
import nl.juiced.guhs.feature.vadsrijk.zone3.bazen.Z3Doel;

/**
 * Zone 8 "Het Ridderrijk", slice bazen: the field bosses De Roestige Reus ({@link RoestigeReus}, arena {@code z8bazen:reus}) and De
 * draak met heimwee ({@link DraakHeimwee}, {@code z8bazen:draak}), their objects, all named boss items of this slice ({@link
 * Z8BazenLoot}; the dungeon's too), the sheep that sleeps over ({@link NachtSchaap}) and the seats ({@link Z8Zit}). Lang
 * {@code vadsrijk.z8bazen.*}, dev command {@code /guhs vadsrijk z8bazen}; resources tools/features/vadsrijk_z8kerker.py, models
 * tools/vadsrijk/zone8/bazenmodellen.py.
 */
public final class Z8BazenRegistry {
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, Guhs.MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Guhs.MODID);
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Guhs.MODID);

    public static <T extends Monster> DeferredHolder<EntityType<?>, EntityType<T>> baas(DeferredRegister<EntityType<?>> reg, String id, EntityType.EntityFactory<T> f,
            float b, float h) {
        return reg.register(id, () -> EntityType.Builder.<T>of(f, MobCategory.MONSTER).sized(b, h).eyeHeight(h * 0.8f).clientTrackingRange(16)
                .build(ResourceKey.create(Registries.ENTITY_TYPE, Guhs.id(id))));
    }

    public static final DeferredHolder<EntityType<?>, EntityType<RoestigeReus>> REUS = baas(ENTITIES, "vr_z8_baas_reus", RoestigeReus::new, 4.2f, 12.4f);
    public static final DeferredHolder<EntityType<?>, EntityType<DraakHeimwee>> DRAAK = baas(ENTITIES, "vr_z8_baas_draak", DraakHeimwee::new, 3.4f, 4.8f);
    /** The mechanic objects (zone 3's Z3Doel with our models). */
    public static final DeferredHolder<EntityType<?>, EntityType<Z3Doel>> OLIEKAN = baas(ENTITIES, "vr_z8_baas_oliekan", Z3Doel::new, 0.9f, 0.9f);
    public static final DeferredHolder<EntityType<?>, EntityType<Z3Doel>> SMEERPUNT = baas(ENTITIES, "vr_z8_baas_smeerpunt", Z3Doel::new, 1.6f, 1.6f);
    public static final DeferredHolder<EntityType<?>, EntityType<Z3Doel>> SCHAAP = baas(ENTITIES, "vr_z8_baas_schaap", Z3Doel::new, 1.1f, 1.1f);
    public static final DeferredHolder<EntityType<?>, EntityType<NachtSchaap>> NACHTSCHAAP = baas(ENTITIES, "vr_z8_nachtschaap", NachtSchaap::new, 1.0f, 1.0f);
    public static final DeferredHolder<EntityType<?>, EntityType<Z8Zit>> ZITPLEK = ENTITIES.register("vr_z8_zitplek",
            () -> EntityType.Builder.<Z8Zit>of(Z8Zit::new, MobCategory.MISC).sized(0.2f, 0.2f).noSummon().fireImmune().clientTrackingRange(8)
                    .build(ResourceKey.create(Registries.ENTITY_TYPE, Guhs.id("vr_z8_zitplek"))));

    /** Command name -> boss type (dev command, gametests). */
    public static final Map<String, DeferredHolder<EntityType<?>, ? extends EntityType<? extends Z8Baas>>> BAZEN = new LinkedHashMap<>();
    public static final String ARENA_REUS = "z8bazen:reus", ARENA_DRAAK = "z8bazen:draak";
    public static final int LV_REUS = 78, LV_DRAAK = 77, RESPAWN = 1200;

    /** Het Oliekannetje: the little copper oil can of the Reus, to put down at home (a decoration, not clickable). */
    public static final DeferredBlock<Block> OLIEKANNETJE = BLOCKS.registerBlock("vr_z8_oliekannetje", KanBlok::new,
            () -> BlockBehaviour.Properties.of().strength(0.4f).sound(SoundType.COPPER).noOcclusion());
    public static final DeferredItem<BlockItem> OLIEKANNETJE_ITEM = ITEMS.registerSimpleBlockItem(OLIEKANNETJE);

    static class KanBlok extends Block {
        private static final VoxelShape VORM = Block.box(4, 0, 3, 12, 9, 13);

        KanBlok(Properties p) {
            super(p);
        }

        @Override
        protected VoxelShape getShape(BlockState s, BlockGetter l, net.minecraft.core.BlockPos p, CollisionContext c) {
            return VORM;
        }
    }

    static {
        BAZEN.put("reus", REUS);
        BAZEN.put("draak", DRAAK);
        Z8BazenLoot.TROFEEEN.size();   // (initialises Z8BazenLoot: the named items register on ITEMS too)
    }

    private Z8BazenRegistry() {
    }

    public static void register(IEventBus modBus) {
        ENTITIES.register(modBus);
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        modBus.addListener((EntityAttributeCreationEvent e) -> {
            for (var t : List.of(REUS, DRAAK)) {
                e.put(t.get(), VadsrijkMob.basisAttributen().add(Attributes.KNOCKBACK_RESISTANCE, 1.0).add(Attributes.FOLLOW_RANGE, 64)
                        .add(Attributes.MOVEMENT_SPEED, 0.3).add(Attributes.STEP_HEIGHT, 1.6).build());
            }
            for (var t : List.of(OLIEKAN, SMEERPUNT, SCHAAP)) {
                e.put(t.get(), VadsrijkMob.basisAttributen().add(Attributes.KNOCKBACK_RESISTANCE, 1.0).build());
            }
            e.put(NACHTSCHAAP.get(), VadsrijkMob.basisAttributen().add(Attributes.KNOCKBACK_RESISTANCE, 1.0).build());
        });
        Z8BazenLoot.typen();
        Z8BazenEffecten.register();
        arenas();
        nl.juiced.guhs.world.TikWacht.post("Z8Bazen", e -> {
            NachtSchaap.beheer(e.getServer());
            zittendeReus(nl.juiced.guhs.feature.vadsrijk.kern.Vadsrijk.level(e.getServer()));
        });
        NeoForge.EVENT_BUS.addListener(Z8BazenCommando::register);
    }

    public static void payloads(PayloadRegistrar registrar) {
    }

    private static void arena(Arena a, int lv, Element e, java.util.function.Function<ServerLevel, ? extends Z8Baas> maak) {
        Arenas.registreer(a, sl -> {
            Z8Baas b = maak.apply(sl);
            if (b != null) {
                b.stelIn(lv, e, false, Set.of());
            }
            return b;
        });
    }

    private static void arenas() {
        if (Arenas.van(ARENA_REUS) != null) {
            return;
        }
        var r = Z8BazenPlekken.REUS;
        arena(new Arena(ARENA_REUS, r, Z8BazenPlekken.REUS_STRAAL, r.offset(0, 0, Z8BazenPlekken.REUS_STRAAL + 4), RESPAWN, r.offset(5, 1, 9), "vadsrijk.z8bazen.baas.reus")
                .met(Z8BazenPlekken.REUS_STRAAL, 22, 30), LV_REUS, null, sl -> REUS.get().create(sl, EntitySpawnReason.SPAWNER));
        var d = Z8BazenPlekken.DRAAK;
        arena(new Arena(ARENA_DRAAK, d, Z8BazenPlekken.DRAAK_STRAAL, d.offset(0, 0, Z8BazenPlekken.DRAAK_STRAAL + 3), RESPAWN, d.offset(7, 1, 7), "vadsrijk.z8bazen.baas.draak")
                .met(Z8BazenPlekken.DRAAK_STRAAL, 22, 24), LV_DRAAK, null, sl -> DRAAK.get().create(sl, EntitySpawnReason.SPAWNER));
    }

    /** The cheered-up Reus sits there until his statue stands again, also after his chunk was away (he is never saved). */
    static void zittendeReus(ServerLevel sl) {
        if (sl == null || sl.getGameTime() % 40 != 11 || !sl.isLoaded(Z8BazenPlekken.REUS) || Arenas.respawnOp(ARENA_REUS) - sl.getGameTime() < 200
                || Arenas.baas(sl, ARENA_REUS) != null) {
            return;
        }
        if (!sl.getEntitiesOfClass(RoestigeReus.class, new net.minecraft.world.phys.AABB(Z8BazenPlekken.REUS).inflate(32), x -> !x.isRemoved()).isEmpty()
                || !nl.juiced.guhs.feature.vadsrijk.dubbel.Dubbel.klaar(sl, Z8BazenPlekken.REUS)) {
            return;
        }
        RoestigeReus b = REUS.get().create(sl, EntitySpawnReason.SPAWNER);
        if (b == null) {
            return;
        }
        var g = Z8BazenPlekken.opDeGrond(sl, Z8BazenPlekken.REUS);
        b.arenaId = ARENA_REUS;
        b.snapTo(g.getX() + 0.5, g.getY(), g.getZ() + 0.5, 180, 0);
        b.stelIn(LV_REUS, null, false, Set.of());
        sl.addFreshEntity(b);
        b.zitNeer();
    }
}
