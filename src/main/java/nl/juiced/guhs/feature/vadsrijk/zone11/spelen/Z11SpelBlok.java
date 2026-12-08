package nl.juiced.guhs.feature.vadsrijk.zone11.spelen;

import java.util.Map;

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
 * The thing you click to start a game of zone 11 ({@code guhs:vr_zone11_spel_<soort>}): the dinner bell of De Geefronde on the square of
 * Stilleveen, the panel of De Leidingpuzzel at the foot of the wall in a pump station, the counter bell of Het Stempelspel at Het Grote
 * Loket, the glue bucket of Posterplakken at each poster square. Placed by the land1..3 slices with FACING pointing to where the player
 * stands while he plays (for the panel: the wall is behind it). Never blocks anybody (no collision), no item, can't be broken in survival.
 */
public class Z11SpelBlok extends HorizontalDirectionalBlock {
    /** The kinds, with their outline (pixels: x, y, z, x, y, z; drawn facing north) and their game. */
    public enum Soort {
        FEESTBEL("geefronde", 5, 0, 5, 11, 14, 11), PANEEL("leidingpuzzel", 1, 0, 0, 15, 16, 3), LOKETBEL("stempelspel", 4, 0, 4, 12, 7, 12),
        PLAKEMMER("posterplakken", 3, 0, 3, 13, 11, 13);

        public final String spel;
        final double[] vorm;

        Soort(String spel, double... vorm) {
            this.spel = spel;
            this.vorm = vorm;
        }

        public String id() {
            return "vr_zone11_spel_" + name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    public static final Map<Soort, MapCodec<Z11SpelBlok>> CODECS = new java.util.EnumMap<>(Soort.class);
    private final Soort soort;
    private final Map<Direction, VoxelShape> vormen = new java.util.EnumMap<>(Direction.class);

    public Z11SpelBlok(Properties p, Soort soort) {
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
        return CODECS.computeIfAbsent(soort, s -> simpleCodec(p -> new Z11SpelBlok(p, s)));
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
    public void klik(ServerPlayer p, BlockPos pos) {
        Z11Spelen.blokKlik(p, soort, pos);
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (hand == InteractionHand.MAIN_HAND && player instanceof ServerPlayer p) {
            klik(p, pos);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer p) {
            klik(p, pos);
        }
        return InteractionResult.SUCCESS;
    }
}
