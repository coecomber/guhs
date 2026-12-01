package nl.juiced.guhs.feature.vadsrijk.zone9.spelen.kern;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import javax.annotation.Nullable;

import com.mojang.serialization.MapCodec;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A thing you click to play one of the little games of zone 9: {@code guhs:vr_z9_spel_<soort>}. It never blocks anybody (no collision), has no
 * item and can't be broken in survival. Which game it is follows from its kind and where it stands; placed by tools/vadsrijk/zone9/spelplek9.py.
 */
public class SpelBlok extends HorizontalDirectionalBlock {
    /** The kinds, with their outline (pixels: x, height, x width; the thing stands in the middle, or against the back). */
    public enum Soort {
        /** A tassel rope: slides, cable, shoe catapult, the clock hand. */
        KOORD(5, 0, 5, 11, 16, 11),
        /** A feather in the hedge of Doornguhsje. */
        KIETEL(2, 2, 11, 14, 14, 16),
        DUTKUSSEN(2, 0, 2, 14, 6, 14), NIESKRUIS(0, 0, 0, 16, 1, 16), GEEFMAND(2, 0, 2, 14, 11, 14), SOEPLEPEL(4, 0, 4, 12, 16, 12), SCHEPNET(3, 0, 3, 13, 16, 13),
        KUSBEL(4, 0, 4, 12, 13, 12), BROEDEI(4, 0, 4, 12, 13, 12), PASKAART(4, 0, 6, 12, 13, 10), KLIMVLAG(4, 0, 4, 12, 16, 12), DRANKJE(5, 0, 5, 11, 13, 11),
        SLEUTEL(1, 0, 5, 15, 6, 11), THEEBEL(4, 0, 4, 12, 12, 12), SCHAAKBORD(1, 0, 1, 15, 14, 15), NAAMMUUR(1, 1, 6, 15, 15, 10), LAARZENKIST(2, 0, 2, 14, 12, 14),
        /** Part B: the rhythm games, the apples, the score boards. */
        MUZIEK(3, 0, 4, 13, 16, 12), BOOGREK(2, 0, 4, 14, 16, 12), BORD(0, 0, 6, 16, 16, 10);

        final double[] vorm;

        Soort(double... vorm) {
            this.vorm = vorm;
        }

        public String id() {
            return "vr_z9_spel_" + name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    @FunctionalInterface
    public interface Klik {
        void klik(ServerPlayer p, BlockPos pos, ItemStack inHand);
    }

    /** What a kind does (each game registers its own). */
    public static final Map<Soort, Klik> KLIKS = new ConcurrentHashMap<>();
    private final Soort soort;
    private final Map<Direction, VoxelShape> vormen = new java.util.EnumMap<>(Direction.class);

    public SpelBlok(Properties p, Soort soort) {
        super(p);
        this.soort = soort;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
        double[] v = soort.vorm;
        // (drawn facing north: the back is south)
        vormen.put(Direction.NORTH, Block.box(v[0], v[1], v[2], v[3], v[4], v[5]));
        vormen.put(Direction.SOUTH, Block.box(16 - v[3], v[1], 16 - v[5], 16 - v[0], v[4], 16 - v[2]));
        vormen.put(Direction.EAST, Block.box(16 - v[5], v[1], v[0], 16 - v[2], v[4], v[3]));
        vormen.put(Direction.WEST, Block.box(v[2], v[1], 16 - v[3], v[5], v[4], 16 - v[0]));
    }

    public Soort soort() {
        return soort;
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return simpleCodec(p -> new SpelBlok(p, soort));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return vormen.get(state.getValue(FACING));
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Shapes.empty();
    }

    /** (also for tests) */
    public void klik(ServerPlayer p, BlockPos pos, ItemStack inHand) {
        Klik k = KLIKS.get(soort);
        if (k != null) {
            k.klik(p, pos, inHand);
        }
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (hand == InteractionHand.MAIN_HAND && player instanceof ServerPlayer p) {
            klik(p, pos, stack);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer p) {
            klik(p, pos, ItemStack.EMPTY);
        }
        return InteractionResult.SUCCESS;
    }
}
