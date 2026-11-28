package nl.juiced.guhs.feature.vksurvival;

import javax.annotation.Nullable;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * 1.11 survival T2: the Liftknop, a brass call button for the Vadslift. It hangs on a wall (its front looks at
 * {@link #FACING}) right next to a lift shaft: the shaft is one of its four sides. Click it and the cage comes to this floor
 * (its floor one block below the button). It needs no vadskracht itself; the motor does.
 */
public class LiftknopBlock extends Block {
    public static final MapCodec<LiftknopBlock> CODEC = simpleCodec(LiftknopBlock::new);
    public static final EnumProperty<Direction> FACING = HorizontalDirectionalBlock.FACING;
    public static final BooleanProperty POWERED = BlockStateProperties.POWERED;
    private static final VoxelShape[] VORM = {Block.box(5, 4, 14, 11, 12, 16), Block.box(0, 4, 5, 2, 12, 11),
            Block.box(5, 4, 0, 11, 12, 2), Block.box(14, 4, 5, 16, 12, 11)};

    public LiftknopBlock(Properties p) {
        super(p);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(POWERED, false));
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, POWERED);
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction kant = context.getClickedFace();
        return defaultBlockState().setValue(FACING, kant.getAxis().isHorizontal() ? kant : context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return VORM[switch (state.getValue(FACING)) {
            case EAST -> 1;
            case SOUTH -> 2;
            case WEST -> 3;
            default -> 0;
        }];
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return net.minecraft.world.phys.shapes.Shapes.empty();
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    /** The motor of the shaft next to this button (null: no shaft with a Vadslift beside it). */
    @Nullable
    public static LiftBlock.Kern motor(Level level, BlockPos knop) {
        for (Direction d : Direction.Plane.HORIZONTAL) {
            BlockPos.MutableBlockPos p = knop.relative(d).mutable();
            for (int i = 0; i <= VkGetallen.SCHACHT_MAX + 1 && p.getY() > level.getMinY(); i++) {
                if (level.getBlockEntity(p) instanceof LiftBlock.Kern k) {
                    return k;
                }
                if (!LiftBlock.schacht(level, p)) {
                    break;
                }
                p.move(Direction.DOWN);
            }
        }
        return null;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level instanceof ServerLevel server) {
            LiftBlock.Kern m = motor(server, pos);
            String wat = m == null ? "geen" : m.roep(pos.getY() - 1);
            player.sendOverlayMessage(Component.translatable("guhs.vk.lift." + wat));
            server.setBlock(pos, state.setValue(POWERED, true), Block.UPDATE_CLIENTS);
            server.scheduleTick(pos, this, 20);
            server.playSound(null, pos, SoundEvents.STONE_BUTTON_CLICK_ON, SoundSource.BLOCKS, 0.5f, 1.4f);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (state.getValue(POWERED)) {
            level.setBlock(pos, state.setValue(POWERED, false), Block.UPDATE_CLIENTS);
        }
    }
}
