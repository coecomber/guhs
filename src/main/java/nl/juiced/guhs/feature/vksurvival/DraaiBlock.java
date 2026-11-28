package nl.juiced.guhs.feature.vksurvival;

import javax.annotation.Nullable;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * 1.11 survival T1 (Ronde 6): the turning parts. A Vadsas (axle) carries vadskracht along its {@link #AXIS}; a Tandwiel
 * (small, groot = looks 3 x 3 blocks, reus = looks 5 x 5) joins the net through every face. They turn while their net runs
 * ({@link VkKnoopBlock#AAN}): drawn by {@code client.DraaiRenderer} from the game time, so the server does nothing per tick.
 * Neighbouring gears turn the other way round (the parity of x + y + z) and slower the bigger they are.
 */
public class DraaiBlock extends VkKnoopBlock {
    public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.AXIS;

    /** The kinds: what it looks like (radius in blocks for the renderer) and how fast it turns. */
    public enum Soort {
        AS(0.19f, 1.0f), KLEIN(0.5f, 1.0f), GROOT(1.5f, 1 / 3f), REUS(2.5f, 1 / 5f);

        public final float straal, snelheid;

        Soort(float straal, float snelheid) {
            this.straal = straal;
            this.snelheid = snelheid;
        }
    }

    private static final VoxelShape AS_X = Block.box(0, 6, 6, 16, 10, 10), AS_Y = Block.box(6, 0, 6, 10, 16, 10), AS_Z = Block.box(6, 6, 0, 10, 10, 16);
    private static final VoxelShape WIEL_X = Block.box(6, 0, 0, 10, 16, 16), WIEL_Y = Block.box(0, 6, 0, 16, 10, 16), WIEL_Z = Block.box(0, 0, 6, 16, 16, 10);

    public final Soort soort;
    private final MapCodec<DraaiBlock> codec;

    public DraaiBlock(Properties p, Soort soort) {
        super(p);
        this.soort = soort;
        this.codec = simpleCodec(props -> new DraaiBlock(props, soort));
        registerDefaultState(stateDefinition.any().setValue(AXIS, Direction.Axis.Y).setValue(AAN, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return codec;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AXIS, AAN);
    }

    @Override
    public boolean verbindt(BlockState state, Direction kant) {
        return soort != Soort.AS || kant.getAxis() == state.getValue(AXIS);
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(AXIS, context.getClickedFace().getAxis());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        Direction.Axis a = state.getValue(AXIS);
        if (soort == Soort.AS) {
            return a == Direction.Axis.X ? AS_X : a == Direction.Axis.Y ? AS_Y : AS_Z;
        }
        return a == Direction.Axis.X ? WIEL_X : a == Direction.Axis.Y ? WIEL_Y : WIEL_Z;
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return RotatedPillarBlock.rotatePillar(state, rotation);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new Kern(pos, state);
    }

    /** The turning part's knoop (its own type, so the renderer can draw it). */
    public static class Kern extends VkKern.Kijker {
        public Kern(BlockPos pos, BlockState state) {
            super(VkFeature.DRAAI_BE.get(), pos, state);
        }
    }
}
