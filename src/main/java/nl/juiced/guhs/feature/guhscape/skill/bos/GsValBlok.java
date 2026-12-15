package nl.juiced.guhs.feature.guhscape.skill.bos;

import com.mojang.serialization.MapCodec;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A laid Jagen trap on a tile (Guhscape): the bird snare (a loop of string on two pegs) or the box trap (a little cage). {@link #VOL}
 * = something is caught (the snare shows a fluttering bird, the cage a closed door with a fluffy face). No collision (you walk over
 * it), a small outline so the cursor can find it. Owner and timers live in {@link GsBosData}, never in the block.
 */
public class GsValBlok extends Block {
    public static final MapCodec<GsValBlok> CODEC = simpleCodec(GsValBlok::new);
    public static final BooleanProperty VOL = BooleanProperty.create("vol");
    private static final VoxelShape VORM = Block.box(2, 0, 2, 14, 8, 14);

    public GsValBlok(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(VOL, false));
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(VOL);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return VORM;
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Shapes.empty();
    }
}
