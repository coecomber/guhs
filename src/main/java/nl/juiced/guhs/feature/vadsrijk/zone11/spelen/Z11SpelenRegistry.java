package nl.juiced.guhs.feature.vadsrijk.zone11.spelen;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.feature.vadsrijk.economie.DecoBlock;
import nl.juiced.guhs.feature.vadsrijk.zone11.spelen.geef.GaveItem;
import nl.juiced.guhs.feature.vadsrijk.zone11.spelen.geef.Geefronde;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.LeenItem;

/**
 * Zone 11 "Het Keizerrijk", slice spelen: the four games (SPELEN11 8: De Geefronde on the square of Stilleveen, De Leidingpuzzel on the walls
 * of the pump stations, Het Stempelspel at Het Grote Loket, Posterplakken on three squares of Grauwhoven), all on zone 8's game core
 * ({@code zone8.spelen.kern}, nothing copied or changed). Called from VadsrijkFeature ({@code register}, {@code payloads}) and
 * {@code client.Z11SpelenClient} from VadsrijkClient. Lang prefix {@code vadsrijk.zone11spelen.*} (the game names under
 * {@code vadsrijk.z8spelen.spel.zone11_*}: the core reads them there), dev command {@code /guhs vadsrijk zone11spelen}; models, textures and
 * texts: tools/features/vadsrijk_zone11_spelen.py.
 */
public final class Z11SpelenRegistry {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Guhs.MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Guhs.MODID);

    /** The start blocks (no items: the land slices place them). */
    public static final Map<Z11SpelBlok.Soort, DeferredBlock<Z11SpelBlok>> BLOKKEN = new EnumMap<>(Z11SpelBlok.Soort.class);
    static {
        for (Z11SpelBlok.Soort s : Z11SpelBlok.Soort.values()) {
            BLOKKEN.put(s, BLOCKS.registerBlock(s.id(), p -> new Z11SpelBlok(p, s), () -> BlockBehaviour.Properties.of().mapColor(MapColor.WOOD)
                    .strength(-1f, 3600000f).sound(SoundType.WOOD).noCollision().noOcclusion().noLootTable()));
        }
    }

    /** Deco for home: three stars in Het Stempelspel. */
    public static final DeferredBlock<DecoBlock> STEMPELREK = BLOCKS.registerBlock("vr_zone11_spel_stempelrek",
            p -> new DecoBlock(p, Block.box(1, 0, 4, 15, 12, 12)), () -> BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PINK).strength(0.6f)
                    .sound(SoundType.WOOD).noOcclusion());
    public static final List<DeferredBlock<DecoBlock>> DECO = List.of(STEMPELREK);

    /** The gifts of De Geefronde (loan items, two at most). */
    public static final List<DeferredItem<GaveItem>> GAVEN = new ArrayList<>();
    static {
        for (int i = 0; i < Geefronde.SOORTEN.length; i++) {
            int s = i;
            GAVEN.add(ITEMS.registerItem("vr_zone11_spel_gave_" + Geefronde.SOORTEN[i], p -> new GaveItem(p, s), () -> new Item.Properties().stacksTo(2)));
        }
    }

    /** The whistle of Posterplakken: het Oogje turns to who whistles. */
    public static final DeferredItem<LeenItem> FLUITJE = ITEMS.registerItem("vr_zone11_spel_fluitje",
            p -> new LeenItem(p, false, ItemUseAnimation.NONE, "zone11_posterplakken"), () -> new Item.Properties().stacksTo(1));

    static {
        for (DeferredBlock<DecoBlock> b : DECO) {
            ITEMS.registerSimpleBlockItem(b);
        }
    }

    private Z11SpelenRegistry() {
    }

    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        Z11Spelen.init();
    }

    public static void payloads(PayloadRegistrar registrar) {
    }
}
