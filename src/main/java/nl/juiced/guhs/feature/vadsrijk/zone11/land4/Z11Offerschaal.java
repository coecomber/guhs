package nl.juiced.guhs.feature.vadsrijk.zone11.land4;

import javax.annotation.Nullable;

import com.mojang.serialization.MapCodec;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import nl.juiced.guhs.feature.vadsrijk.vondst.Vondsten;
import nl.juiced.guhs.feature.vadsrijk.zone11.Z11Ids;
import nl.juiced.guhs.feature.vadsrijk.zone11.Z11Stand;

/**
 * Zone 11 land4: the empty offering bowl on every landing of De Hongertrappen ({@code vr_zone11_offerschaal[nr=1..10]}, BOUWPLAN11 2.4,
 * VERHAAL11 4.4 hq14 / 6.4 r4_2). A real right-click object: with the story's objective open ("leg er iets in om te geven", meld
 * {@code zone11:offerschaal}, spots {@code zone11_offerschaal_<nr>}) the click goes to the shared Vindbaar pick-up ({@link Vondsten#pak}),
 * which runs the story's own find (line, decor switch, count): this block calls no slice code. Without that objective it reads the word in
 * its rim, or, once the player gave something here ({@link Z11Stand#schakelaar}), that it is enough. Unbreakable, nothing ticks.
 */
public class Z11Offerschaal extends HorizontalDirectionalBlock {
    public static final MapCodec<Z11Offerschaal> CODEC = simpleCodec(Z11Offerschaal::new);
    public static final IntegerProperty NR = IntegerProperty.create("nr", 1, 10);
    /** The meld of the story's objective (Z11Ids MELD "zone11" + ":offerschaal"). */
    public static final String DOEL = Z11Ids.MELD + ":offerschaal";
    static final String K = "vadsrijk.zone11land4.";
    private static final VoxelShape VORM = Shapes.or(Block.box(5, 0, 5, 11, 6, 11), Block.box(2, 6, 2, 14, 11, 14));

    public Z11Offerschaal(Properties p) {
        super(p);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(NR, 1));
    }

    /** The spot id of bowl n (the same id the story and the land data use). */
    public static String plek(int nr) {
        return "zone11_offerschaal_" + nr;
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, NR);
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return VORM;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer p) {
            klik(p, state.getValue(NR));
        }
        return InteractionResult.SUCCESS;
    }

    /** What a click does (server). True when the story took it (its objective was open). */
    public static boolean klik(ServerPlayer p, int nr) {
        if (Vondsten.pak(p, DOEL, plek(nr))) {
            return true;
        }
        boolean gegeven = Z11Stand.schakelaar(p, plek(nr));
        p.sendOverlayMessage(Component.translatable(K + (gegeven ? "offerschaal.vol" : "offerschaal.leeg")).withStyle(ChatFormatting.GRAY));
        return false;
    }
}
