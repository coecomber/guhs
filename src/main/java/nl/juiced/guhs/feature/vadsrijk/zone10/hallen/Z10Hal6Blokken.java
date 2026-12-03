package nl.juiced.guhs.feature.vadsrijk.zone10.hallen;

import com.mojang.serialization.MapCodec;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;
import nl.juiced.guhs.Guhs;

/**
 * Zone 10 hall 6 De Grote Pers (slice hal67): the blocks of the hall. Only the lava flower of Het Duimtuintje
 * ({@code guhs:vr_zone10_hal6_lavabloem}): a cross plant that glows a little and never burns (BOUWPLAN10 8.2: nothing burnable near
 * lava, so its own flower), placed in the map tiles by tools/vadsrijk/zone10/hal_6.py. No survival rule (it never pops off on a
 * neighbour update), no collision, nothing that ticks. Assets: tools/vadsrijk/zone10/hal_6_bloem.py.
 */
public final class Z10Hal6Blokken {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Guhs.MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Guhs.MODID);

    public static final DeferredBlock<Lavabloem> LAVABLOEM = BLOCKS.registerBlock("vr_zone10_hal6_lavabloem", Lavabloem::new,
            () -> BlockBehaviour.Properties.of().noCollision().instabreak().noOcclusion().sound(SoundType.NETHER_SPROUTS).lightLevel(s -> 6)
                    .pushReaction(PushReaction.DESTROY));

    static {
        ITEMS.registerSimpleBlockItem(LAVABLOEM);
    }

    private Z10Hal6Blokken() {
    }

    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
    }

    /** The lava flower: no collision, no survival rule, not flammable (no FireBlock entry), not ignited by lava. */
    public static final class Lavabloem extends Block {
        public static final MapCodec<Lavabloem> CODEC = simpleCodec(Lavabloem::new);
        private static final VoxelShape VORM = Block.box(3, 0, 3, 13, 12, 13);

        public Lavabloem(BlockBehaviour.Properties p) {
            super(p);
        }

        @Override
        protected MapCodec<? extends Block> codec() {
            return CODEC;
        }

        @Override
        protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
            return VORM;
        }
    }
}
