package nl.juiced.guhs.feature.vadsrijk.zone11.land4;

import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;
import nl.juiced.guhs.Guhs;

/**
 * Zone 11 "Het Keizerrijk", slice land4: land IV De Hongertrappen (the stair, De Grijpkazerne, Kamp Laatste Tree, De Vingerwacht), the
 * outside of the Burcht, De Duimpoort, De Poortkamer, the gallery, the throne castle and the terrace at the Schaal. The world itself is in the
 * map tiles ({@code tools/vadsrijk/zone11/land4.py}) and the places in {@code data/guhs/vadsrijk/zone11/plekken/land4.json}
 * (Z11WereldPlekken reads them); this class registers the slice's only block, the offering bowl {@link Z11Offerschaal}. Called from
 * VadsrijkFeature ({@code register}, {@code payloads}); {@code client.Z11Land4Client} from VadsrijkClient. Lang prefix
 * {@code vadsrijk.zone11land4.*}, TF module {@code tools/features/vadsrijk_zone11_land4.py}.
 */
public final class Z11Land4Registry {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Guhs.MODID);
    public static final DeferredBlock<Z11Offerschaal> OFFERSCHAAL = BLOCKS.registerBlock("vr_zone11_offerschaal", Z11Offerschaal::new,
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.DEEPSLATE).strength(-1f, 3_600_000f).sound(SoundType.POLISHED_DEEPSLATE)
                    .noOcclusion().noLootTable().pushReaction(PushReaction.BLOCK));

    private Z11Land4Registry() {
    }

    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
    }

    public static void payloads(PayloadRegistrar registrar) {
    }
}
