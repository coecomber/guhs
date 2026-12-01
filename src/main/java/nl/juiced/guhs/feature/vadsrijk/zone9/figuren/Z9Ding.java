package nl.juiced.guhs.feature.vadsrijk.zone9.figuren;

import com.mojang.serialization.MapCodec;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A loose model of zone 9 ({@link Z9Dingen}): no shape at all (you walk, look and click straight through it), only something to see. */
public class Z9Ding extends BaseEntityBlock implements SimpleWaterloggedBlock {
    public static final IntegerProperty DRAAI = BlockStateProperties.ROTATION_16;
    public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
    private final String soort;

    public Z9Ding(BlockBehaviour.Properties p, String soort) {
        super(p);
        this.soort = soort;
        registerDefaultState(stateDefinition.any().setValue(DRAAI, 0).setValue(WATERLOGGED, false));
    }

    public String soort() {
        return soort;
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return simpleCodec(p -> new Z9Ding(p, soort));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(DRAAI, WATERLOGGED);
    }

    @Override
    protected BlockState rotate(BlockState s, Rotation r) {
        return s.setValue(DRAAI, r.rotate(s.getValue(DRAAI), 16));
    }

    @Override
    protected BlockState mirror(BlockState s, Mirror m) {
        return s.setValue(DRAAI, m.mirror(s.getValue(DRAAI), 16));
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext c) {
        return defaultBlockState().setValue(DRAAI, Mth.floor((c.getRotation() + 180f) * 16f / 360f + 0.5) & 15)
                .setValue(WATERLOGGED, c.getLevel().getFluidState(c.getClickedPos()).is(Fluids.WATER));
    }

    @Override
    protected VoxelShape getShape(BlockState s, BlockGetter level, BlockPos pos, CollisionContext c) {
        return Shapes.empty();
    }

    @Override
    protected RenderShape getRenderShape(BlockState s) {
        return RenderShape.INVISIBLE;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState s) {
        return new Z9DingBlockEntity(pos, s);
    }

    @Override
    protected FluidState getFluidState(BlockState s) {
        return s.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(s);
    }

    @Override
    protected BlockState updateShape(BlockState s, LevelReader level, ScheduledTickAccess tiks, BlockPos pos, Direction kant, BlockPos buur, BlockState buurStaat,
            RandomSource r) {
        if (s.getValue(WATERLOGGED)) {
            tiks.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        }
        return super.updateShape(s, level, tiks, pos, kant, buur, buurStaat, r);
    }

    @Override
    protected boolean isPathfindable(BlockState s, PathComputationType type) {
        return true;
    }
}
