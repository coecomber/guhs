package nl.juiced.guhs.feature.vadsrijk.zone9.spelen;

import java.util.EnumMap;
import java.util.Map;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.LeenItem;
import nl.juiced.guhs.feature.vadsrijk.zone9.spelen.kern.SpelBlok;
import nl.juiced.guhs.feature.vadsrijk.zone9.spelen.kern.Z9Ding;

/**
 * Zone 9 "Het Opengeslagen Boek", slice spelen: the thirteen things you can always do (part A: everything without a match; the rhythm
 * games, the apples and the score boards are part B, package {@code potje}, on zone 8's game core). Called from VadsrijkFeature ({@code register}, {@code payloads}) and
 * {@code client.Z9SpelenClient} from VadsrijkClient. Lang prefix {@code vadsrijk.z9spelen.*}, dev command {@code /guhs vadsrijk z9spelen};
 * assets and texts: tools/features/vadsrijk_z9spelen.py; where everything is: tools/vadsrijk/zone9/spelplek9.py.
 */
public final class Z9SpelenRegistry {
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, Guhs.MODID);
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Guhs.MODID);

    public static final DeferredHolder<EntityType<?>, EntityType<Z9Ding>> DING = ENTITIES.register("vr_z9_spelding",
            () -> EntityType.Builder.<Z9Ding>of(Z9Ding::new, MobCategory.MISC).sized(0.8f, 0.8f).noSave().noSummon().fireImmune()
                    .clientTrackingRange(6).updateInterval(1).build(ResourceKey.create(Registries.ENTITY_TYPE, Guhs.id("vr_z9_spelding"))));

    /** The clickable game blocks (no items: they only stand in the world). */
    public static final Map<SpelBlok.Soort, DeferredBlock<SpelBlok>> BLOKKEN = new EnumMap<>(SpelBlok.Soort.class);
    static {
        for (SpelBlok.Soort s : SpelBlok.Soort.values()) {
            BLOKKEN.put(s, BLOCKS.registerBlock(s.id(), p -> new SpelBlok(p, s),
                    () -> BlockBehaviour.Properties.of().mapColor(MapColor.WOOL).strength(-1f, 3600000f).sound(SoundType.WOOL).noCollision().noOcclusion().noLootTable()));
        }
    }

    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Guhs.MODID);
    /** The band's loan bow (zone 8's loan item: only in your hand while the apples are shot). */
    public static final DeferredItem<LeenItem> BOOG = ITEMS.registerItem("vr_z9_leenboog", p -> new LeenItem(p, true, ItemUseAnimation.BOW, "z9_appel"),
            () -> new Item.Properties().stacksTo(1));

    private Z9SpelenRegistry() {
    }

    public static void register(IEventBus modBus) {
        ENTITIES.register(modBus);
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        Z9Spelen.init();
    }

    public static void payloads(PayloadRegistrar registrar) {
        Z9SpelPayloads.register(registrar);
    }
}
