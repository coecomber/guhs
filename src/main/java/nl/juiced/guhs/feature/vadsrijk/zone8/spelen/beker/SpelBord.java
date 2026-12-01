package nl.juiced.guhs.feature.vadsrijk.zone8.spelen.beker;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import com.mojang.serialization.MapCodec;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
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
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.SpelSoort;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.Z8SpelData;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.Z8SpelKern;
import nl.juiced.guhs.feature.verhaal.Praat;

/**
 * The wooden scoreboard of a game ({@code vr_z8_spelbord}): click it for the top 5 of this week and of always of the nearest game (within
 * 60 blocks; further away: every game in a row). Never anything for the 100 %.
 */
public class SpelBord extends HorizontalDirectionalBlock {
    public static final MapCodec<SpelBord> CODEC = simpleCodec(SpelBord::new);
    private static final VoxelShape NZ = Block.box(0, 0, 6, 16, 16, 10), OW = Block.box(6, 0, 0, 10, 16, 16);
    public static final String SLEUTEL = "vr_z8_bord";

    public SpelBord(Properties p) {
        super(p);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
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
        return state.getValue(FACING).getAxis() == Direction.Axis.Z ? NZ : OW;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer p) {
            open(p, dichtst(Vec3.atCenterOf(pos)));
        }
        return InteractionResult.SUCCESS;
    }

    /** The game whose field is nearest, or null when none is within 60 blocks. */
    @Nullable
    static SpelSoort dichtst(Vec3 v) {
        SpelSoort beste = null;
        double bd = 60 * 60;
        for (SpelSoort s : Z8SpelKern.soorten()) {
            double d = Math.min(s.midden().get().distanceToSqr(v), s.veilig().get().distanceToSqr(v));
            if (d < bd) {
                bd = d;
                beste = s;
            }
        }
        return beste;
    }

    /** The board of a game (null: every game, one page each). */
    public static void open(ServerPlayer p, @Nullable SpelSoort s) {
        List<Praat.Regel> r = new ArrayList<>();
        for (SpelSoort x : s != null ? List.of(s) : Z8SpelKern.soorten()) {
            r.add(new Praat.Regel(null, x.naamKey(), Z8SpelKern.K + "bord", lijst(p, x, true), lijst(p, x, false)));
        }
        Praat.scene(p, SLEUTEL, r);
    }

    static Component lijst(ServerPlayer p, SpelSoort s, boolean week) {
        List<Z8SpelData.Regel> l = Z8SpelData.get(p.level().getServer()).top(s.id(), week);
        if (l.isEmpty()) {
            return Component.translatable(Z8SpelKern.K + "bord.leeg").withStyle(ChatFormatting.GRAY);
        }
        MutableComponent c = Component.empty();
        for (int i = 0; i < l.size(); i++) {
            c.append((i > 0 ? "\n" : "") + (i + 1) + ". " + l.get(i).naam() + "  "
                    + (s.lagerIsBeter() ? Z8SpelKern.tijd(l.get(i).score()) : String.valueOf(l.get(i).score())));
        }
        return c;
    }
}
