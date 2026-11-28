package nl.juiced.guhs.feature.vksurvival;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.WeatheringCopper.WeatherState;
import net.minecraft.world.level.block.WeatheringCopperFullBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.feature.guhoven.GuhovenBakken;
import nl.juiced.guhs.feature.vadskracht.BatterijBlock;
import nl.juiced.guhs.feature.vadskracht.BatterijBlockEntity;
import nl.juiced.guhs.feature.vadskracht.VadskrachtFeature;

/**
 * 1.11 survival vadskracht, tiers 1-3 (VASTELAND_REVAMP.md Ronde 6, 9, 10, 18): the steampunk set of the overworld. Only for
 * survival at home: nothing here runs in the Vadsrijk (no building there), and the Vadswatt deco blocks {@code guhs:vw_*}
 * stay what they are (not craftable); these are separate blocks that reuse some of their textures.
 * <ul>
 * <li>T1 Knutselen: Messing (Messingmengsel baked in the Guhoven, {@link GuhovenBakken}), the brass blocks, the copper plates
 * and copper pipes that weather like vanilla copper ({@link KoperbuisBlock}), the Drukmeter ({@link MeterBlock}), the
 * turning axle and gears ({@link DraaiBlock}).</li>
 * <li>T2 Zout: Mastpaal + Vadsmast + Vadskabel ({@link MastBlock}, {@link VadskabelItem}), the Vadscel (a small battery), the
 * Vadslift ({@link LiftBlock}, {@link LiftknopBlock}, {@link LiftkooiEntity}).</li>
 * <li>T3 Saus: Sluisdeur, Vadspoort, Ophaalbrugsegment ({@link StroomDeurBlock}), the Drukmeter-display.</li>
 * </ul>
 * Steam is only looks (pink puffs, whistles); vadskracht stays the only power. Resources, recipes, data maps, texts:
 * tools/features/vk_survival.py; the FTB quests: tools/ftb_techniek.py.
 */
public final class VkFeature {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Guhs.MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Guhs.MODID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, Guhs.MODID);
    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES = DeferredRegister.create(Registries.ENTITY_TYPE, Guhs.MODID);

    /** Every item of this feature in creative-tab order. */
    private static final List<DeferredItem<? extends Item>> TAB = new ArrayList<>();

    // =====================================================================================================================
    // T1: messing
    // =====================================================================================================================
    public static final DeferredItem<Item> MESSINGMENGSEL = los("messingmengsel");
    public static final DeferredItem<Item> MESSINGSTAAF = los("messingstaaf");

    public static final DeferredBlock<Block> MESSINGBLOK = blok("vk_messingblok", Block::new,
            () -> BlockBehaviour.Properties.ofFullCopy(Blocks.GOLD_BLOCK).mapColor(MapColor.GOLD).sound(SoundType.COPPER));
    public static final DeferredBlock<Block> MESSINGPLAAT = blok("vk_messingplaat", Block::new,
            () -> BlockBehaviour.Properties.ofFullCopy(Blocks.GOLD_BLOCK).mapColor(MapColor.GOLD).sound(SoundType.COPPER));
    public static final DeferredBlock<Block> MESSING_KLINKPLAAT = blok("vk_messing_klinkplaat", Block::new,
            () -> BlockBehaviour.Properties.ofFullCopy(Blocks.GOLD_BLOCK).mapColor(MapColor.GOLD).sound(SoundType.COPPER));
    public static final DeferredBlock<Block> MESSING_GLOEIPLAAT = blok("vk_messing_gloeiplaat", Block::new,
            () -> BlockBehaviour.Properties.ofFullCopy(Blocks.GOLD_BLOCK).mapColor(MapColor.COLOR_PINK).sound(SoundType.COPPER).lightLevel(s -> 10));

    // =====================================================================================================================
    // T1: the copper families (4 stages x waxed), like vanilla copper
    // =====================================================================================================================
    /** A stage of weathering: the id suffix and its colour on the map. */
    public enum Fase {
        NIEUW("", WeatherState.UNAFFECTED, MapColor.COLOR_ORANGE),
        BLOOTGESTELD("_blootgesteld", WeatherState.EXPOSED, MapColor.TERRACOTTA_LIGHT_GRAY),
        VERWEERD("_verweerd", WeatherState.WEATHERED, MapColor.WARPED_STEM),
        GEOXIDEERD("_geoxideerd", WeatherState.OXIDIZED, MapColor.WARPED_NYLIUM);

        public final String suffix;
        public final WeatherState staat;
        public final MapColor kleur;

        Fase(String suffix, WeatherState staat, MapColor kleur) {
            this.suffix = suffix;
            this.staat = staat;
            this.kleur = kleur;
        }
    }

    /** The five copper families, each {@code soort -> [stage][waxed]}. */
    public static final Map<String, DeferredBlock<?>[][]> KOPER = new LinkedHashMap<>();
    public static final String[] KOPER_SOORTEN = {"koperplaat", "koperklinkplaat", "koperbuis", "koperbuis_bocht", "koperbuis_klep"};

    static {
        for (String soort : KOPER_SOORTEN) {
            DeferredBlock<?>[][] f = new DeferredBlock<?>[4][2];
            for (Fase fase : Fase.values()) {
                for (int w = 0; w < 2; w++) {
                    boolean gewaxt = w == 1;
                    String id = "vk_" + soort + fase.suffix + (gewaxt ? "_gewaxt" : "");
                    f[fase.ordinal()][w] = koper(id, soort, fase, gewaxt);
                }
            }
            KOPER.put(soort, f);
        }
    }

    /** One block of a copper family (soort, stage, waxed). */
    public static Block koper(String soort, Fase fase, boolean gewaxt) {
        return KOPER.get(soort)[fase.ordinal()][gewaxt ? 1 : 0].get();
    }

    private static DeferredBlock<?> koper(String id, String soort, Fase fase, boolean gewaxt) {
        Supplier<BlockBehaviour.Properties> plaat = () -> BlockBehaviour.Properties.ofFullCopy(Blocks.COPPER_BLOCK).mapColor(fase.kleur);
        Supplier<BlockBehaviour.Properties> buis = () -> BlockBehaviour.Properties.of().mapColor(fase.kleur).strength(3f, 6f).sound(SoundType.COPPER)
                .requiresCorrectToolForDrops().noOcclusion().lightLevel(s -> s.getValue(VkKnoopBlock.AAN) ? 4 : 0);
        String lore = "block.guhs.vk_" + soort + ".lore";
        return switch (soort) {
            case "koperbuis" -> blok(id, p -> new KoperbuisBlock.Recht(p, fase.staat, gewaxt), buis, lore);
            case "koperbuis_bocht" -> blok(id, p -> new KoperbuisBlock.BochtBlok(p, fase.staat, gewaxt), buis, lore);
            case "koperbuis_klep" -> blok(id, p -> new KoperbuisBlock.Klep(p, fase.staat, gewaxt), buis, lore);
            default -> gewaxt ? blok(id, Block::new, plaat, lore) : blok(id, p -> new WeatheringCopperFullBlock(fase.staat, p), plaat, lore);
        };
    }

    // =====================================================================================================================
    // T1: meters and turning parts
    // =====================================================================================================================
    public static final DeferredBlock<MeterBlock> DRUKMETER = blok("vk_drukmeter", p -> new MeterBlock(p, false),
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_ORANGE).strength(1.5f, 6f).sound(SoundType.COPPER).noOcclusion()
                    .pushReaction(PushReaction.DESTROY));
    public static final DeferredBlock<DraaiBlock> AS = draai("vk_as", DraaiBlock.Soort.AS);
    public static final DeferredBlock<DraaiBlock> TANDWIEL = draai("vk_tandwiel", DraaiBlock.Soort.KLEIN);
    public static final DeferredBlock<DraaiBlock> TANDWIEL_GROOT = draai("vk_tandwiel_groot", DraaiBlock.Soort.GROOT);
    public static final DeferredBlock<DraaiBlock> TANDWIEL_REUS = draai("vk_tandwiel_reus", DraaiBlock.Soort.REUS);

    private static DeferredBlock<DraaiBlock> draai(String id, DraaiBlock.Soort soort) {
        return blok(id, p -> new DraaiBlock(p, soort), () -> BlockBehaviour.Properties.of().mapColor(MapColor.GOLD).strength(2f, 6f)
                .sound(SoundType.COPPER).noOcclusion().pushReaction(PushReaction.BLOCK));
    }

    // =====================================================================================================================
    // T2: masts and cables, the Vadscel, the Vadslift
    // =====================================================================================================================
    public static final DeferredBlock<MastBlock> MASTPAAL = blok("vk_mastpaal", p -> new MastBlock(p, false),
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_ORANGE).strength(2f, 6f).sound(SoundType.COPPER).noOcclusion());
    public static final DeferredBlock<MastBlock> VADSMAST = blok("vk_vadsmast", p -> new MastBlock(p, true),
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_ORANGE).strength(2f, 6f).sound(SoundType.COPPER).noOcclusion()
                    .lightLevel(s -> s.getValue(VkKnoopBlock.AAN) ? 6 : 0));
    public static final DeferredItem<VadskabelItem> VADSKABEL = tab(ITEMS.registerItem("vadskabel", VadskabelItem::new, () -> new Item.Properties()));
    public static final DeferredBlock<BatterijBlock> VADSCEL = blok("vk_vadscel",
            p -> new BatterijBlock(p, VkGetallen.VADSCEL, () -> VkFeature.VADSCEL_BE.get()),
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PINK).strength(2f, 6f).sound(SoundType.COPPER).pushReaction(PushReaction.BLOCK));
    public static final DeferredBlock<LiftBlock> VADSLIFT = blok("vk_vadslift", LiftBlock::new,
            () -> BlockBehaviour.Properties.ofFullCopy(Blocks.COPPER_BLOCK).mapColor(MapColor.COLOR_PINK).pushReaction(PushReaction.BLOCK));
    public static final DeferredBlock<LiftknopBlock> LIFTKNOP = blok("vk_liftknop", LiftknopBlock::new,
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.GOLD).strength(1f, 6f).sound(SoundType.COPPER).noOcclusion()
                    .noCollision().pushReaction(PushReaction.DESTROY).lightLevel(s -> 3));

    // =====================================================================================================================
    // T3: doors on vadskracht, the display
    // =====================================================================================================================
    public static final DeferredBlock<StroomDeurBlock> SLUISDEUR = deur("vk_sluisdeur", StroomDeurBlock.Soort.SLUISDEUR);
    public static final DeferredBlock<StroomDeurBlock> VADSPOORT = deur("vk_vadspoort", StroomDeurBlock.Soort.POORT);
    public static final DeferredBlock<StroomDeurBlock> OPHAALBRUG = deur("vk_ophaalbrug", StroomDeurBlock.Soort.OPHAALBRUG);
    public static final DeferredBlock<MeterBlock> DRUKMETER_DISPLAY = blok("vk_drukmeter_display", p -> new MeterBlock(p, true),
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.GOLD).strength(1.5f, 6f).sound(SoundType.COPPER).noOcclusion()
                    .lightLevel(s -> 7).pushReaction(PushReaction.DESTROY));

    private static DeferredBlock<StroomDeurBlock> deur(String id, StroomDeurBlock.Soort soort) {
        return blok(id, p -> new StroomDeurBlock(p, soort), () -> BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_ORANGE).strength(4f, 9f)
                .sound(SoundType.COPPER).noOcclusion().requiresCorrectToolForDrops().pushReaction(PushReaction.BLOCK));
    }

    // =====================================================================================================================
    // block entities and the cage
    // =====================================================================================================================
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<VkKern.Kijker>> KIJKER_BE = BLOCK_ENTITIES.register("vk_kijker",
            () -> new BlockEntityType<>(VkKern.Kijker::new, kijkerBlokken()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<VkKern.Verbruik>> VERBRUIK_BE = BLOCK_ENTITIES.register("vk_verbruik",
            () -> new BlockEntityType<>(VkKern.Verbruik::new, SLUISDEUR.get(), VADSPOORT.get(), OPHAALBRUG.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<DraaiBlock.Kern>> DRAAI_BE = BLOCK_ENTITIES.register("vk_draai",
            () -> new BlockEntityType<>(DraaiBlock.Kern::new, AS.get(), TANDWIEL.get(), TANDWIEL_GROOT.get(), TANDWIEL_REUS.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<MeterBlock.Kern>> METER_BE = BLOCK_ENTITIES.register("vk_meter",
            () -> new BlockEntityType<>(MeterBlock.Kern::new, DRUKMETER.get(), DRUKMETER_DISPLAY.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<MastBlock.Kern>> MAST_BE = BLOCK_ENTITIES.register("vk_mast",
            () -> new BlockEntityType<>(MastBlock.Kern::new, VADSMAST.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<LiftBlock.Kern>> LIFT_BE = BLOCK_ENTITIES.register("vk_lift",
            () -> new BlockEntityType<>(LiftBlock.Kern::new, VADSLIFT.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<BatterijBlockEntity>> VADSCEL_BE = BLOCK_ENTITIES.register("vk_vadscel",
            () -> new BlockEntityType<>((pos, state) -> new BatterijBlockEntity(VkFeature.VADSCEL_BE.get(), pos, state), VADSCEL.get()));

    public static final DeferredHolder<EntityType<?>, EntityType<LiftkooiEntity>> LIFTKOOI = ENTITY_TYPES.register("vk_liftkooi",
            () -> EntityType.Builder.<LiftkooiEntity>of(LiftkooiEntity::new, MobCategory.MISC).sized(0.95f, 2.2f).clientTrackingRange(10)
                    .updateInterval(20).build(ResourceKey.create(Registries.ENTITY_TYPE, Guhs.id("vk_liftkooi"))));

    /** The pipes (every stage, waxed or not) and the mast pole. */
    private static Block[] kijkerBlokken() {
        List<Block> uit = new ArrayList<>();
        for (String soort : KOPER_SOORTEN) {
            if (soort.startsWith("koperbuis")) {
                for (DeferredBlock<?>[] fase : KOPER.get(soort)) {
                    for (DeferredBlock<?> b : fase) {
                        uit.add(b.get());
                    }
                }
            }
        }
        uit.add(MASTPAAL.get());
        return uit.toArray(Block[]::new);
    }

    // =====================================================================================================================
    // registering
    // =====================================================================================================================

    private static <B extends Block> DeferredBlock<B> blok(String id, Function<BlockBehaviour.Properties, B> f, Supplier<BlockBehaviour.Properties> p) {
        return blok(id, f, p, "block.guhs." + id + ".lore");
    }

    private static <B extends Block> DeferredBlock<B> blok(String id, Function<BlockBehaviour.Properties, B> f, Supplier<BlockBehaviour.Properties> p,
                                                         String lore) {
        DeferredBlock<B> b = BLOCKS.registerBlock(id, f, p);
        tab(ITEMS.registerItem(id, props -> new BlockItem(b.get(), props) {
            @Override
            public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
                tooltip.accept(Component.translatable(lore).withStyle(ChatFormatting.GRAY));
            }
        }, () -> new Item.Properties().useBlockDescriptionPrefix()));
        return b;
    }

    private static DeferredItem<Item> los(String id) {
        return tab(ITEMS.registerItem(id, props -> new Item(props) {
            @Override
            public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
                tooltip.accept(Component.translatable("item.guhs." + id + ".lore").withStyle(ChatFormatting.GRAY));
            }
        }, () -> new Item.Properties()));
    }

    private static <I extends Item> DeferredItem<I> tab(DeferredItem<I> item) {
        TAB.add(item);
        return item;
    }

    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        ENTITY_TYPES.register(modBus);
        modBus.addListener(VkFeature::capabilities);
        GuhovenBakken.voegToe(MESSINGMENGSEL, () -> new ItemStack(MESSINGSTAAF.get()), VkGetallen.MESSING_TIKKEN);
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> VadskabelItem.vergeet());
    }

    private static void capabilities(RegisterCapabilitiesEvent event) {
        VadskrachtFeature.knoopCapability(event, KIJKER_BE.get());
        VadskrachtFeature.knoopCapability(event, VERBRUIK_BE.get());
        VadskrachtFeature.knoopCapability(event, DRAAI_BE.get());
        VadskrachtFeature.knoopCapability(event, METER_BE.get());
        VadskrachtFeature.knoopCapability(event, MAST_BE.get());
        VadskrachtFeature.knoopCapability(event, LIFT_BE.get());
        VadskrachtFeature.knoopCapability(event, VADSCEL_BE.get());
    }

    public static void creative(Consumer<ItemStack> output) {
        for (DeferredItem<? extends Item> item : TAB) {
            output.accept(new ItemStack(item.get()));
        }
    }

    private VkFeature() {
    }
}
