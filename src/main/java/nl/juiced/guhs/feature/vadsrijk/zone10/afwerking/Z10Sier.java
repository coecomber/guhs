package nl.juiced.guhs.feature.vadsrijk.zone10.afwerking;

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
import nl.juiced.guhs.feature.vadsrijk.zone10.spelen.Z10SpelenRegistry;
import nl.juiced.guhs.feature.vadsrijk.zone9.spullen.Z9SierBlokken;
import nl.juiced.guhs.registry.ModCreativeTabs;

/**
 * Zone 10, the finishing slice: the deco of De Holle Berg you make yourself (BOUWPLAN10 3, "Sierrecepten", level 60-80): the blocks
 * {@code guhs:vr_zone10_sier_<id>} for the Mijnbelletje, the Spaarschachtkist, the Vispotje, the Onderdekentje, the Bergsoep and the Knus-sokken.
 * The seventh, the Duimkoekje, is spelen's own block ({@link Z10SpelenRegistry#DUIMKOEKJE}). Plain deco (the block classes of zone 9's
 * {@link Z9SierBlokken}): nothing to click, no inventory, no block entity. The recipes are {@code post_zone10_<id>} in {@code ambacht.Recepten}
 * (they go home by the Post; {@code scheiding.ThuisWaren} lets them). Models, textures, loot, texts: tools/features/zone10_afwerking_sier.py.
 */
public final class Z10Sier {
    public static final String VOOR = "vr_zone10_sier_";
    public static final String LORE = "vadsrijk.zone10afwerking.sier.";
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Guhs.MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Guhs.MODID);
    private static final Map<String, DeferredItem<BlockItem>> PER_ID = new LinkedHashMap<>();
    private static final Map<String, DeferredBlock<? extends Block>> BLOK = new LinkedHashMap<>();

    /** The deco recipes of the mountain (the recipe id is {@code post_zone10_<id>}); "duimkoekje" is spelen's block. */
    public static final List<String> RECEPTEN = List.of("onderdekentje", "knus_sokken", "bergsoep", "spaarschachtkist", "duimkoekje", "vispotje", "mijnbelletje");
    /** Our own blocks (all of {@link #RECEPTEN} but the Duimkoekje). */
    public static final List<String> EIGEN = List.of("mijnbelletje", "spaarschachtkist", "vispotje", "onderdekentje", "bergsoep", "knus_sokken");

    static {
        blok("mijnbelletje", p -> new Z9SierBlokken.Hangend(p, Block.box(4, 1, 8, 12, 16, 16)), () -> klein(MapColor.GOLD, SoundType.METAL));
        blok("spaarschachtkist", p -> new Z9SierBlokken.Staand(p, Block.box(2, 0, 3, 14, 10, 13)), () -> klein(MapColor.WOOD, SoundType.WOOD));
        blok("vispotje", p -> new Z9SierBlokken.Staand(p, Block.box(4, 0, 4, 12, 11, 12)), () -> klein(MapColor.COLOR_LIGHT_BLUE, SoundType.GLASS)
                .lightLevel(s -> 11));
        blok("onderdekentje", p -> new Z9SierBlokken.Staand(p, Block.box(1, 0, 2, 15, 5, 14)), () -> klein(MapColor.COLOR_ORANGE, SoundType.WOOL));
        blok("bergsoep", p -> new Z9SierBlokken.Staand(p, Block.box(3, 0, 3, 13, 8, 13)), () -> klein(MapColor.TERRACOTTA_BROWN, SoundType.DECORATED_POT));
        blok("knus_sokken", p -> new Z9SierBlokken.Hangend(p, Block.box(2, 1, 13, 14, 15, 16)), () -> klein(MapColor.COLOR_RED, SoundType.WOOL).noCollision());
    }

    private Z10Sier() {
    }

    private static BlockBehaviour.Properties klein(MapColor k, SoundType geluid) {
        return BlockBehaviour.Properties.of().mapColor(k).strength(0.4f).sound(geluid).noOcclusion();
    }

    private static void blok(String id, Function<BlockBehaviour.Properties, ? extends Block> maak, Supplier<BlockBehaviour.Properties> eig) {
        DeferredBlock<Block> b = BLOCKS.registerBlock(VOOR + id, maak::apply, eig);
        BLOK.put(id, b);
        PER_ID.put(id, ITEMS.registerItem(VOOR + id, p -> new BlockItem(b.get(), p), () -> new Item.Properties().useBlockDescriptionPrefix().rarity(Rarity.UNCOMMON)
                .component(DataComponents.LORE, new ItemLore(List.of(Component.translatable(LORE + id))))));
    }

    /** Our own deco ids, in creative order. */
    public static Collection<String> ids() {
        return Collections.unmodifiableSet(PER_ID.keySet());
    }

    public static Block blok(String id) {
        return BLOK.get(id).get();
    }

    /** A stack of a deco of the mountain (ours or spelen's Duimkoekje; empty for an unknown id). */
    public static ItemStack stapel(String id, int n) {
        if (id.equals("duimkoekje")) {
            return new ItemStack(Z10SpelenRegistry.DUIMKOEKJE.get().asItem(), n);
        }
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
