package nl.juiced.guhs.feature.vksurvival;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import nl.juiced.guhs.feature.vadskracht.VadsKracht;

/**
 * The base of the survival vadskracht blocks that are a knoop of a net (pipes, gears, masts, gauges, doors): the block says
 * through which faces it joins the net ({@link #verbindt}), what it asks ({@link #vraag}, only for {@link VkKern.Verbruik})
 * and what it does when its net starts or stops ({@link #stroom}: by default it flips {@link #AAN}). Placing or breaking it
 * tells the nets ({@link VadsKracht#veranderd}).
 */
public abstract class VkKnoopBlock extends BaseEntityBlock {
    /** The net of this block runs (pipes glow, gears turn, a door is open...). */
    public static final BooleanProperty AAN = BooleanProperty.create("aan");

    protected VkKnoopBlock(Properties p) {
        super(p);
    }

    /** Does this block join Guhdraad or another knoop through this face? */
    public abstract boolean verbindt(BlockState state, Direction kant);

    /** What it asks in VK per second (only blocks with a {@link VkKern.Verbruik}). */
    public int vraag(BlockState state) {
        return 0;
    }

    /** An extra line of this block in the hover readout (null: none). */
    @javax.annotation.Nullable
    public net.minecraft.network.chat.Component regel(BlockState state) {
        return null;
    }

    /** The net started or stopped: by default {@link #AAN} follows it. */
    public void stroom(ServerLevel level, BlockPos pos, BlockState state, boolean aan) {
        if (state.hasProperty(AAN) && state.getValue(AAN) != aan) {
            level.setBlock(pos, state.setValue(AAN, aan), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        if (!oldState.is(this)) {
            VadsKracht.veranderd(level, pos);
        }
    }

    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
        super.affectNeighborsAfterRemoval(state, level, pos, movedByPiston);
        VadsKracht.veranderd(level, pos);
    }
}
