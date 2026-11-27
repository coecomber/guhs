package nl.juiced.guhs.feature.vadsrijk.zone7.deco;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Supplier;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.feature.bouwhulp.blokken.BouwBlokken;

/**
 * 1.11 Vadswatt (zone 7), slice "deco": the Vadswatt deco blocks (guhs:vw_*; ids, states and placement notes in
 * guhs_vw_tools/DECO_IDS.md). Deco only: not craftable, each drops itself; all in the creative tab "Guhs: Vadswatt".
 * The table is {@link VwDefs} (generated with the resources by tools/features/vadswatt_deco.py). Plain blocks are
 * {@link VwBlok}, the moving ones {@link VwDraaiBlok} (one empty block entity type {@link #DRAAI_BE}, drawn by
 * client.VwDraaiRenderer), the clickable ones {@link VwKlikBlok}. Called from wereld.WereldRegistry (one marked line).
 */
public final class VwDecoRegistry {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Guhs.MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Guhs.MODID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, Guhs.MODID);
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, Guhs.MODID);

    /** Every Vadswatt deco block by id, in the order of {@link VwDefs#ALLE} (= the creative order). */
    public static final Map<String, DeferredBlock<? extends Block>> PER_ID = new LinkedHashMap<>();

    static {
        Map<String, DeferredBlock<? extends Block>> los = new HashMap<>();
        // the clickable ones, by name (the wiki's blokuitleg check reads these registrations)
        los.put("vw_deurbelorgeltje", BLOCKS.registerBlock("vw_deurbelorgeltje", p -> new VwKlikBlok(p, def("vw_deurbelorgeltje")),
                () -> props(def("vw_deurbelorgeltje"))));
        los.put("vw_huisnummer", BLOCKS.registerBlock("vw_huisnummer", p -> new VwKlikBlok(p, def("vw_huisnummer")), () -> props(def("vw_huisnummer"))));
        los.put("vw_muurvaandel", BLOCKS.registerBlock("vw_muurvaandel", p -> new VwKlikBlok(p, def("vw_muurvaandel")), () -> props(def("vw_muurvaandel"))));
        los.put("vw_seinpaalarm", BLOCKS.registerBlock("vw_seinpaalarm", p -> new VwKlikBlok(p, def("vw_seinpaalarm")), () -> props(def("vw_seinpaalarm"))));
        Map<String, String> basis = Map.of("vw_messing_trap", "vw_messing", "vw_uikoepel_trap", "vw_uikoepel", "vw_weergangdak", "vw_klinkplaat");
        for (VwDefs.Def d : VwDefs.ALLE.values()) {
            if (los.containsKey(d.id()) || d.rot().equals("plaat") || d.rot().equals("trap")) {
                continue;
            }
            Function<BlockBehaviour.Properties, ? extends Block> maak = d.be() ? p -> new VwDraaiBlok(p, d) : p -> new VwBlok(p, d);
            los.put(d.id(), BLOCKS.registerBlock(d.id(), maak, () -> props(d)));
        }
        for (VwDefs.Def d : VwDefs.ALLE.values()) {
            if (d.rot().equals("plaat")) {
                los.put(d.id(), BLOCKS.registerBlock(d.id(), SlabBlock::new, () -> props(d)));
            } else if (d.rot().equals("trap")) {
                Supplier<Block> b = () -> los.get(basis.get(d.id())).get();
                los.put(d.id(), BLOCKS.registerBlock(d.id(), p -> new StairBlock(b.get().defaultBlockState(), p), () -> props(d)));
            }
        }
        for (String id : VwDefs.ALLE.keySet()) {
            DeferredBlock<? extends Block> b = los.get(id);
            PER_ID.put(id, b);
            ITEMS.registerSimpleBlockItem(b);
        }
    }

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<VwDraaiBlok.Leeg>> DRAAI_BE = BLOCK_ENTITIES.register("vw_draaiblok",
            () -> new BlockEntityType<>(VwDraaiBlok.Leeg::new, PER_ID.values().stream().map(DeferredBlock::get)
                    .filter(b -> b instanceof VwDraaiBlok).toArray(Block[]::new)));

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> TAB = TABS.register("vadswatt", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.guhs.vadswatt"))
            .withTabsBefore(BouwBlokken.TAB.getKey())
            .icon(() -> new ItemStack(blok("vw_zonnebloempaneel")))
            .displayItems((params, output) -> PER_ID.values().forEach(b -> output.accept(new ItemStack(b.get()))))
            .build());

    private VwDecoRegistry() {
    }

    static VwDefs.Def def(String id) {
        return VwDefs.ALLE.get(id);
    }

    public static Block blok(String id) {
        return PER_ID.get(id).get();
    }

    /** Material -> map colour, sound, hardness; light by {@link VwBlok#AAN}; collision and occlusion by the Def. */
    static BlockBehaviour.Properties props(VwDefs.Def d) {
        BlockBehaviour.Properties p = BlockBehaviour.Properties.of();
        switch (d.mat()) {
            case "messing" -> p.mapColor(MapColor.GOLD).sound(SoundType.METAL).strength(2f, 6f);
            case "glas" -> p.mapColor(MapColor.COLOR_PINK).sound(SoundType.GLASS).strength(0.8f);
            case "steen" -> p.mapColor(MapColor.STONE).sound(SoundType.STONE).strength(1.5f, 6f);
            case "hout" -> p.mapColor(MapColor.WOOD).sound(SoundType.WOOD).strength(1.5f).ignitedByLava();
            case "stof" -> p.mapColor(MapColor.COLOR_PINK).sound(SoundType.WOOL).strength(0.8f);
            case "plant" -> p.mapColor(MapColor.PLANT).sound(SoundType.VINE).strength(0.2f);
            case "water" -> p.mapColor(MapColor.COLOR_PINK).sound(SoundType.HONEY_BLOCK).strength(0.5f);
            default -> p.mapColor(MapColor.COLOR_ORANGE).sound(SoundType.COPPER).strength(2f, 6f);
        }
        int licht = d.licht();
        if (licht > 0) {
            p.lightLevel(s -> VwBlok.aan(s) ? licht : 0);
        }
        boolean vol = d.vorm() == null && !d.id().equals("vw_vakwerkmast") && !d.id().equals("vw_zeppelinstof_gescheurd")
                && !d.id().equals("vw_vadswater");
        if (!vol) {
            p.noOcclusion();
        }
        if (!d.botst()) {
            p.noCollision();
        }
        return p;
    }

    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        TABS.register(modBus);
    }
}
