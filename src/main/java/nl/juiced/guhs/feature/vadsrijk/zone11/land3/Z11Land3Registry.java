package nl.juiced.guhs.feature.vadsrijk.zone11.land3;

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
 * Zone 11 "Het Keizerrijk", slice land3: land III Grauwhoven (the city on terraces, Het Grote Loket, Het Stempelpaleis, Plein van de
 * Wachtrij, De Omroeptoren, De Kleurkelder) on the land slice's ground. The build itself is data (the map tiles from
 * {@code tools/vadsrijk/zone11/land3.py}, the anchors in {@code data/guhs/vadsrijk/zone11/plekken/land3.json}); the only own block is
 * De Kleurkelder's glowing jar shelf {@link Z11Potjes} ({@code vr_zone11_potjes}). Called from VadsrijkFeature ({@code register},
 * {@code payloads}) and {@code client.Z11Land3Client} from VadsrijkClient. Lang prefix {@code vadsrijk.zone11land3.*}, TF module
 * {@code tools/features/vadsrijk_zone11_land3.py}.
 */
public final class Z11Land3Registry {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Guhs.MODID);

    public static final DeferredBlock<Z11Potjes> POTJES = BLOCKS.registerBlock("vr_zone11_potjes", Z11Potjes::new,
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PINK).strength(-1f, 3_600_000f).sound(SoundType.GLASS)
                    .lightLevel(s -> 6).noOcclusion().noLootTable().pushReaction(PushReaction.BLOCK));

    private Z11Land3Registry() {
    }

    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
    }

    public static void payloads(PayloadRegistrar registrar) {
    }
}
