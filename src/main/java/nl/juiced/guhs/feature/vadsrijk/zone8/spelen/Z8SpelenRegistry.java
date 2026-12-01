package nl.juiced.guhs.feature.vadsrijk.zone8.spelen;

import java.util.List;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.entity.GuhEntity;
import nl.juiced.guhs.feature.vadsrijk.economie.DecoBlock;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.beker.BekerNpcs;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.beker.Kraam;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.beker.SpelBord;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.beker.Vierkamp;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.LeenItem;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.SpelPayloads;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.SpelProp;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.Z8SpelKern;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.pension.Pension;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.schieten.Schieten;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.taart.Taart;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.taart.Taartridder;

/**
 * Zone 8 "Het Ridderrijk", slice spelen: the tournament games (kern, taart, schieten, pension, beker; steekspel + zeepkist by rijden),
 * called from VadsrijkFeature ({@code register}, {@code payloads}) and {@code client.Z8SpelenClient} from VadsrijkClient. Lang prefix
 * {@code vadsrijk.z8spelen.*}, dev command {@code /guhs vadsrijk z8spel}; assets and texts: tools/features/vadsrijk_z8spelen.py.
 */
public final class Z8SpelenRegistry {
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, Guhs.MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Guhs.MODID);
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Guhs.MODID);

    public static final DeferredHolder<EntityType<?>, EntityType<SpelProp>> PROP = ENTITIES.register("vr_z8_spelprop",
            () -> EntityType.Builder.<SpelProp>of(SpelProp::new, MobCategory.MISC).sized(0.8f, 0.8f).noSave().noSummon().fireImmune()
                    .clientTrackingRange(8).updateInterval(1).build(ResourceKey.create(Registries.ENTITY_TYPE, Guhs.id("vr_z8_spelprop"))));
    public static final DeferredHolder<EntityType<?>, EntityType<Taartridder>> TAARTRIDDER = ENTITIES.register("vr_z8_taartridder",
            () -> EntityType.Builder.<Taartridder>of(Taartridder::new, MobCategory.MISC).sized(0.9f, 0.9f).eyeHeight(0.6f).noSave().noSummon().fireImmune()
                    .clientTrackingRange(6).updateInterval(2).build(ResourceKey.create(Registries.ENTITY_TYPE, Guhs.id("vr_z8_taartridder"))));

    // ---- loan items (only while a game runs) ---------------------------------------------------------------------------------------
    public static final DeferredItem<LeenItem> BOOG = leen("vr_z8_leenboog", true, ItemUseAnimation.BOW, "boog");
    public static final DeferredItem<LeenItem> TAART = leen("vr_z8_taart", true, ItemUseAnimation.SPEAR, "taart");
    public static final DeferredItem<LeenItem> BRUIDSTAART = leen("vr_z8_bruidstaart", true, ItemUseAnimation.SPEAR, "taart");
    public static final DeferredItem<LeenItem> HANDSCHOEN = leen("vr_z8_valkhandschoen", false, ItemUseAnimation.NONE, "valk");
    public static final DeferredItem<LeenItem> STOK = leen("vr_z8_marshmallowstok", true, ItemUseAnimation.SPYGLASS, "pension");

    /** The wooden scoreboard of a game (click: the boards). */
    public static final DeferredBlock<SpelBord> BORD = BLOCKS.registerBlock("vr_z8_spelbord", SpelBord::new,
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(2f).sound(SoundType.WOOD).noOcclusion());
    /** Madam Lint's deco for home (by post; ThuisWaren knows them), with their prices in ribbons. */
    public static final List<DeferredBlock<DecoBlock>> DECO = List.of(deco("beker", SoundType.METAL, 10), deco("schijf", SoundType.WOOD, 16),
            deco("taart", SoundType.WOOL, 12), deco("valk", SoundType.WOOD, 16));
    public static final int[] DECO_PRIJS = {50, 25, 25, 35};
    static {
        ITEMS.registerSimpleBlockItem(BORD);
        for (DeferredBlock<DecoBlock> b : DECO) {
            ITEMS.registerSimpleBlockItem(b);
        }
    }

    private Z8SpelenRegistry() {
    }

    private static DeferredItem<LeenItem> leen(String id, boolean houden, ItemUseAnimation houding, String... spelen) {
        return ITEMS.registerItem(id, p -> new LeenItem(p, houden, houding, spelen), () -> new Item.Properties().stacksTo(1));
    }

    private static DeferredBlock<DecoBlock> deco(String id, SoundType geluid, int hoog) {
        return BLOCKS.registerBlock("vr_z8_deco_" + id, p -> new DecoBlock(p, Block.box(3, 0, 3, 13, hoog, 13)),
                () -> BlockBehaviour.Properties.of().mapColor(MapColor.GOLD).strength(0.6f).sound(geluid).noOcclusion());
    }

    public static void register(IEventBus modBus) {
        ENTITIES.register(modBus);
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        modBus.addListener((EntityAttributeCreationEvent e) -> e.put(TAARTRIDDER.get(), GuhEntity.createAttributes().build()));
        Z8SpelKern.init();
        Taart.init();
        Schieten.init();
        Pension.init();
        Vierkamp.init();
        BekerNpcs.init();
        Kraam.init();
        Z8SpelCommando.init();
    }

    public static void payloads(PayloadRegistrar registrar) {
        SpelPayloads.register(registrar);
    }
}
