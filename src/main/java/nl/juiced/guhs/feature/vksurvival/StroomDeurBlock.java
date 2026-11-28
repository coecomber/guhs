package nl.juiced.guhs.feature.vksurvival;

import javax.annotation.Nullable;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * 1.11 survival T3 (Ronde 6/10): blocks that move on vadskracht. Each segment asks {@link VkGetallen#DEUR} VK and joins the
 * net through every face, so a whole wall of them (and the Vadsschakelaar or copper valve that switches them) is one net.
 * While the net runs ({@link #AAN}) they are open; without vadskracht they close (a switch, a closed valve, a cut cable).
 * <ul>
 * <li>{@code vk_sluisdeur} (Sluisdeur): a thick copper sluice panel across the block; open it slides up into a thin lintel.</li>
 * <li>{@code vk_vadspoort} (Vadspoort): a brass portcullis grid; open it is pulled up the same way.</li>
 * <li>{@code vk_ophaalbrug} (Ophaalbrugsegment): a bridge deck; without vadskracht it stands up against its hinge side (the
 * back, opposite {@link #FACING}), with vadskracht it lies flat as a walkway.</li>
 * </ul>
 */
public class StroomDeurBlock extends VkKnoopBlock {
    public static final EnumProperty<Direction> FACING = HorizontalDirectionalBlock.FACING;

    public enum Soort {
        SLUISDEUR, POORT, OPHAALBRUG
    }

    private static final DustParticleOptions ROZE = new DustParticleOptions(0xFF8CD2, 1.0f);
    // closed panels across the block (plane perpendicular to facing): z-plane for north/south, x-plane for east/west
    private static final VoxelShape DICHT_Z = Block.box(0, 0, 6, 16, 16, 10), DICHT_X = Block.box(6, 0, 0, 10, 16, 16);
    private static final VoxelShape POORT_Z = Block.box(0, 0, 7, 16, 16, 9), POORT_X = Block.box(7, 0, 0, 9, 16, 16);
    private static final VoxelShape LATEI_Z = Block.box(0, 13, 6, 16, 16, 10), LATEI_X = Block.box(6, 13, 0, 10, 16, 16);
    private static final VoxelShape DEK = Block.box(0, 0, 0, 16, 3, 16);
    private static final VoxelShape[] OP = {Block.box(0, 0, 13, 16, 16, 16), Block.box(0, 0, 0, 3, 16, 16),
            Block.box(0, 0, 0, 16, 16, 3), Block.box(13, 0, 0, 16, 16, 16)};

    public final Soort soort;
    private final MapCodec<StroomDeurBlock> codec;

    public StroomDeurBlock(Properties p, Soort soort) {
        super(p);
        this.soort = soort;
        this.codec = simpleCodec(props -> new StroomDeurBlock(props, soort));
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(AAN, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return codec;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, AAN);
    }

    @Override
    public boolean verbindt(BlockState state, Direction kant) {
        return true;
    }

    @Override
    public int vraag(BlockState state) {
        return VkGetallen.DEUR;
    }

    @Override
    public Component regel(BlockState state) {
        String wat = soort == Soort.OPHAALBRUG ? (state.getValue(AAN) ? "omlaag" : "omhoog") : (state.getValue(AAN) ? "open" : "dicht");
        return Component.translatable("guhs.vk.deur." + wat);
    }

    /** The door faces you; the drawbridge's hinge is on the far side, so it folds away from you. */
    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    public void stroom(ServerLevel level, BlockPos pos, BlockState state, boolean aan) {
        if (state.getValue(AAN) == aan) {
            return;
        }
        level.setBlock(pos, state.setValue(AAN, aan), Block.UPDATE_ALL);
        float toon = 0.85f + level.getRandom().nextFloat() * 0.2f;
        if (soort == Soort.OPHAALBRUG) {
            level.playSound(null, pos, aan ? SoundEvents.WOODEN_TRAPDOOR_OPEN : SoundEvents.WOODEN_TRAPDOOR_CLOSE, SoundSource.BLOCKS, 0.6f, toon * 0.8f);
        } else {
            level.playSound(null, pos, aan ? SoundEvents.IRON_DOOR_OPEN : SoundEvents.IRON_DOOR_CLOSE, SoundSource.BLOCKS, 0.5f, toon);
        }
        level.sendParticles(ParticleTypes.WHITE_SMOKE, pos.getX() + 0.5, pos.getY() + 0.8, pos.getZ() + 0.5, 3, 0.25, 0.1, 0.25, 0.01);
        level.sendParticles(ROZE, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 3, 0.3, 0.3, 0.3, 0);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        Direction f = state.getValue(FACING);
        boolean z = f.getAxis() == Direction.Axis.Z;
        boolean aan = state.getValue(AAN);
        return switch (soort) {
            case SLUISDEUR -> aan ? (z ? LATEI_Z : LATEI_X) : (z ? DICHT_Z : DICHT_X);
            case POORT -> aan ? (z ? LATEI_Z : LATEI_X) : (z ? POORT_Z : POORT_X);
            case OPHAALBRUG -> aan ? DEK : OP[switch (f) {
                case EAST -> 1;
                case SOUTH -> 2;
                case WEST -> 3;
                default -> 0;
            }];
        };
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return getShape(state, level, pos, context);
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return state.getValue(AAN) && soort != Soort.OPHAALBRUG;
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new VkKern.Verbruik(pos, state);
    }
}
