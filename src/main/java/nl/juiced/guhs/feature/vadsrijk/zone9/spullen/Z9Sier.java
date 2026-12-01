package nl.juiced.guhs.feature.vadsrijk.zone9.spullen;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Supplier;

import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.registry.ModCreativeTabs;

/**
 * Zone 9, the deco blocks {@code guhs:vr_z9_sier_<id>}: rewards of the tales ({@link Z9Beloningen}), the field boss's handkerchief and the
 * four deco recipes (leven adds the recipes). Plain deco: nothing to click, no block entity. They go home by the Post. Models, textures,
 * loot: tools/features/vadsrijk_z9spullen.py (same ids).
 */
public final class Z9Sier {
    public static final String VOOR = "vr_z9_sier_";
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Guhs.MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Guhs.MODID);
    private static final Map<String, DeferredItem<BlockItem>> PER_ID = new LinkedHashMap<>();
    private static final Map<String, DeferredBlock<? extends Block>> BLOK = new LinkedHashMap<>();

    /** The seven towels, by owner. */
    public static final List<String> HANDDOEKJES = List.of("handdoekje_nat", "handdoekje_natter", "handdoekje_natst", "handdoekje_plons", "handdoekje_spetter",
            "handdoekje_drup", "handdoekje_handdoek");
    /** The results of the deco recipes (VERHAAL9 6.4; the recipes are leven's). */
    public static final List<String> RECEPTEN = List.of("boekensteun", "leeslint", "kaftgordijn", "inktpotlamp");

    static {
        blok("staarttouw", Z9SierBlokken.Touw::new, () -> stof(MapColor.COLOR_YELLOW));
        blok("kussen", p -> new Z9SierBlokken.Staand(p, Block.box(1, 0, 2, 15, 5, 14)), () -> stof(MapColor.COLOR_PINK));
        blok("wafelmuur", Block::new, () -> muur(MapColor.COLOR_ORANGE, SoundType.WOOD));
        blok("peperkoekmuur", Block::new, () -> muur(MapColor.COLOR_BROWN, SoundType.MUD_BRICKS));
        blok("kaasmuur", Block::new, () -> muur(MapColor.COLOR_YELLOW, SoundType.HONEY_BLOCK));
        blok("groepsfoto", p -> new Z9SierBlokken.Hangend(p, Block.box(1, 2, 14, 15, 15, 16)), () -> klein(MapColor.GOLD, SoundType.WOOD).noCollision());
        blok("handspiegeltje", p -> new Z9SierBlokken.Staand(p, Block.box(4, 0, 6, 12, 15, 10)), () -> klein(MapColor.GOLD, SoundType.METAL));
        for (String h : HANDDOEKJES) {
            blok(h, p -> new Z9SierBlokken.Hangend(p, Block.box(1, 2, 12.5, 15, 14.5, 16)), () -> stof(MapColor.COLOR_LIGHT_BLUE).noCollision());
        }
        blok("eerste_sok", p -> new Z9SierBlokken.Hangend(p, Block.box(5, 1, 6, 11, 16, 16)), () -> stof(MapColor.SNOW).noCollision());
        blok("gouden_draad", Z9SierBlokken.Draad::new, () -> klein(MapColor.GOLD, SoundType.WOOL).noCollision().lightLevel(s -> 4));
        blok("zakdoek", p -> new Z9SierBlokken.Staand(p, Block.box(0, 0, 0, 16, 1, 16)), () -> stof(MapColor.COLOR_LIGHT_BLUE).noCollision());
        blok("boekensteun", p -> new Z9SierBlokken.Staand(p, Block.box(1, 0, 3.5, 15, 12, 12.5)), () -> klein(MapColor.GOLD, SoundType.WOOD));
        blok("leeslint", Z9SierBlokken.Leeslint::new, () -> stof(MapColor.COLOR_RED).noCollision());
        blok("kaftgordijn", Z9SierBlokken.Gordijn::new, () -> stof(MapColor.COLOR_RED).noCollision());
        blok("inktpotlamp", p -> new Z9SierBlokken.Staand(p, Block.box(2.5, 0, 2.5, 13.5, 11, 13.5)), () -> klein(MapColor.COLOR_BLUE, SoundType.GLASS).lightLevel(s -> 14));
    }

    private Z9Sier() {
    }

    private static BlockBehaviour.Properties stof(MapColor k) {
        return klein(k, SoundType.WOOL);
    }

    private static BlockBehaviour.Properties muur(MapColor k, SoundType geluid) {
        return BlockBehaviour.Properties.of().mapColor(k).strength(1f, 6f).sound(geluid);
    }

    private static BlockBehaviour.Properties klein(MapColor k, SoundType geluid) {
        return BlockBehaviour.Properties.of().mapColor(k).strength(0.4f).sound(geluid).noOcclusion();
    }

    private static void blok(String id, Function<BlockBehaviour.Properties, ? extends Block> maak, Supplier<BlockBehaviour.Properties> eig) {
        DeferredBlock<Block> b = BLOCKS.registerBlock(VOOR + id, maak::apply, eig);
        BLOK.put(id, b);
        PER_ID.put(id, ITEMS.registerItem(VOOR + id, p -> new BlockItem(b.get(), p), () -> new Item.Properties().useBlockDescriptionPrefix().rarity(Rarity.UNCOMMON)
                .component(DataComponents.LORE, new ItemLore(List.of(Component.translatable(Z9Kleren.P + "sier." + id))))));
    }

    /** Every deco id ("staarttouw"...), in creative order. */
    public static Collection<String> ids() {
        return Collections.unmodifiableSet(PER_ID.keySet());
    }

    public static Block blok(String id) {
        return BLOK.get(id).get();
    }

    /** A stack of a deco block (empty for an unknown id). */
    public static ItemStack stapel(String id, int n) {
        DeferredItem<BlockItem> i = PER_ID.get(id);
        return i == null ? ItemStack.EMPTY : new ItemStack(i.get(), n);
    }

    /** Is this one of ours (ThuisWaren: it may go home)? */
    public static boolean is(Item item) {
        return PER_ID.values().stream().anyMatch(i -> i.get() == item);
    }

    static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        modBus.addListener((BuildCreativeModeTabContentsEvent e) -> {
            if (e.getTabKey() == ModCreativeTabs.GUHS_TAB.getKey()) {
                PER_ID.values().forEach(i -> e.accept(new ItemStack(i.get())));
            }
        });
    }
}
