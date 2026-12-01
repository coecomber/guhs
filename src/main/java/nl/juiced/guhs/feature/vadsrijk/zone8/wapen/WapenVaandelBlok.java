package nl.juiced.guhs.feature.vadsrijk.zone8.wapen;

import java.util.Locale;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * {@code guhs:vr_z8_wapenvaandel}: a banner with a coat of arms, different for every VIEWER (the client draws it: WapenVaandelRenderer; the
 * block holds nothing). {@link #SOORT}: POORT (castle gate) and ZAAL (castle hall: click it to hang yours) hang from a rod at the top of the
 * block, two blocks down; EER (row of honour) stands on a pole, {@link #NUMMER} = whose: 0 = the first knight of the server; MOL is the
 * ankle-high one. {@link #ROTATIE}: as a vanilla standing banner (0 = facing south, 4 = west, 8 = north, 12 = east). No collision,
 * unbreakable. Builders: sneak-click in creative = the next kind.
 */
public class WapenVaandelBlok extends Block implements EntityBlock {
    public enum Soort implements StringRepresentable {
        POORT, ZAAL, EER, MOL;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public static final IntegerProperty ROTATIE = BlockStateProperties.ROTATION_16;
    public static final EnumProperty<Soort> SOORT = EnumProperty.create("soort", Soort.class);
    /** The plinths of the row of honour (veld.py). */
    public static final int NUMMERS = 12;
    public static final IntegerProperty NUMMER = IntegerProperty.create("nummer", 0, NUMMERS - 1);
    private static final VoxelShape HANGEND = Block.box(1, 0, 1, 15, 16, 15), STAAND = Block.box(4, 0, 4, 12, 16, 12), KLEIN = Block.box(5, 0, 5, 11, 9, 11);

    public WapenVaandelBlok(Properties p) {
        super(p);
        registerDefaultState(stateDefinition.any().setValue(ROTATIE, 0).setValue(SOORT, Soort.ZAAL).setValue(NUMMER, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(ROTATIE, SOORT, NUMMER);
    }

    @Override
    protected BlockState rotate(BlockState s, Rotation r) {
        return s.setValue(ROTATIE, r.rotate(s.getValue(ROTATIE), 16));
    }

    @Override
    protected BlockState mirror(BlockState s, Mirror m) {
        return s.setValue(ROTATIE, m.mirror(s.getValue(ROTATIE), 16));
    }

    @Override
    protected RenderShape getRenderShape(BlockState s) {
        return RenderShape.INVISIBLE;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(ROTATIE, Mth.floor((180 + ctx.getRotation()) * 16 / 360 + 0.5) & 15);
    }

    @Override
    protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos pos, CollisionContext c) {
        return switch (s.getValue(SOORT)) {
            case POORT, ZAAL -> HANGEND;
            case EER -> STAAND;
            case MOL -> KLEIN;
        };
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState s, BlockGetter l, BlockPos pos, CollisionContext c) {
        return Shapes.empty();
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState s, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer p) {
            if (p.isCreative() && p.isShiftKeyDown()) {
                level.setBlock(pos, s.cycle(SOORT), UPDATE_ALL);
            } else {
                Z8Wapens.klik(p, pos, s.getValue(SOORT), s.getValue(NUMMER));
            }
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState s, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        return useWithoutItem(s, level, pos, player, hit);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState s) {
        return new Leeg(pos, s);
    }

    /** No data, no ticker: a hook for the renderer. */
    public static class Leeg extends BlockEntity {
        public Leeg(BlockPos pos, BlockState s) {
            super(Z8WapenRegistry.VAANDEL_BE.get(), pos, s);
        }
    }
}
