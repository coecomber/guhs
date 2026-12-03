package nl.juiced.guhs.feature.vadsrijk.zone10.spelen;

import java.util.List;

import net.minecraft.world.item.Item;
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
import nl.juiced.guhs.feature.vadsrijk.zone10.spelen.koek.KoekjesBak;

/**
 * Zone 10 "De Holle Berg", slice spelen: the four games (SPELEN10 8: De Lorrierace in Dieptal, Het Echospel in Het Vergeten Rijk, Kristalstemmen in
 * De Kristalkathedraal, De Koekjespers on the kade of De Grote Pers), all on zone 8's game core ({@code zone8.spelen.kern}, nothing copied or
 * changed). Called from VadsrijkFeature ({@code register}, {@code payloads}) and {@code client.Z10SpelenClient} from VadsrijkClient. Lang prefix
 * {@code vadsrijk.zone10spelen.*} (the game names under {@code vadsrijk.z8spelen.spel.zone10_*}: the core reads them there), dev command
 * {@code /guhs vadsrijk zone10spelen}; models, textures and texts: tools/features/vadsrijk_zone10_spelen.py; the race track:
 * tools/vadsrijk/zone10/spelen/lorriebaan.py.
 */
public final class Z10SpelenRegistry {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Guhs.MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Guhs.MODID);

    /** Deco for home (three stars in the Echospel, three in the Koekjespers, a Duimkoekje a day for cookies in De Vluchthoek). */
    public static final DeferredBlock<DecoBlock> ECHOBEL = deco("echobel", SoundType.AMETHYST, 4, 13);
    public static final DeferredBlock<DecoBlock> KOEKJESSCHAAL = deco("koekjesschaal", SoundType.STONE, 2, 5);
    public static final DeferredBlock<DecoBlock> DUIMKOEKJE = deco("duimkoekje", SoundType.WOOL, 4, 3);
    public static final List<DeferredBlock<DecoBlock>> DECO = List.of(ECHOBEL, KOEKJESSCHAAL, DUIMKOEKJE);
    /** A tray of cookies from the Koekjespers (for De Vluchthoek). */
    public static final DeferredItem<KoekjesBak> KOEKJESBAK = ITEMS.registerItem("vr_zone10_spel_koekjesbak", KoekjesBak::new, () -> new Item.Properties().stacksTo(16));

    static {
        for (DeferredBlock<DecoBlock> b : DECO) {
            ITEMS.registerSimpleBlockItem(b);
        }
    }

    private Z10SpelenRegistry() {
    }

    private static DeferredBlock<DecoBlock> deco(String id, SoundType geluid, int rand, int hoog) {
        return BLOCKS.registerBlock("vr_zone10_spel_" + id, p -> new DecoBlock(p, Block.box(rand, 0, rand, 16 - rand, hoog, 16 - rand)),
                () -> BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PINK).strength(0.6f).sound(geluid).noOcclusion());
    }

    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        Z10Spelen.init();
    }

    public static void payloads(PayloadRegistrar registrar) {
    }
}
