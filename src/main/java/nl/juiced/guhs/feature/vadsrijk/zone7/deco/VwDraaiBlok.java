package nl.juiced.guhs.feature.vadsrijk.zone7.deco;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A Vadswatt deco block with moving parts (sun flower, rooftop turbines, cowls, vanes, wheels, the clock, the tube post...):
 * its {@link Leeg} block entity only exists so {@code client.VwDraaiRenderer} can draw the parts. It stores nothing and never
 * ticks; all motion is client-side, from the game time ({@link VwAnim}).
 */
public class VwDraaiBlok extends VwBlok implements EntityBlock {
    public VwDraaiBlok(BlockBehaviour.Properties p, VwDefs.Def def) {
        super(p, def);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new Leeg(pos, state);
    }

    /** No data, no ticker: just a hook for the renderer. */
    public static class Leeg extends BlockEntity {
        public Leeg(BlockPos pos, BlockState state) {
            super(VwDecoRegistry.DRAAI_BE.get(), pos, state);
        }
    }
}
