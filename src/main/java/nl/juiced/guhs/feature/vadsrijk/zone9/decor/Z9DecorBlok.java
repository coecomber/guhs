package nl.juiced.guhs.feature.vadsrijk.zone9.decor;

import java.util.Locale;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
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
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Zone 9, slice decor: the four blocks of this slice. They hold nothing and never change; what they show is drawn for each viewer from his
 * own {@code Z9Stand} ({@code client.Z9DecorRenderer}). No collision, no item, unbreakable, nothing to click; three of them cannot even be seen.
 */
public class Z9DecorBlok extends Block implements EntityBlock {
    public enum Soort {
        DECOR, SLOTBORD, EZELSOOR, SPIEGEL;

        public String id() {
            return "vr_z9_" + name().toLowerCase(Locale.ROOT);
        }
    }

    /** Which tale (1..13, book order). */
    public static final IntegerProperty NR = IntegerProperty.create("nr", 1, 13);
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    private static final VoxelShape BORD_NZ = Shapes.box(0, 0, 0.4, 1, 1, 0.56), BORD_OW = Shapes.box(0.4, 0, 0, 0.56, 1, 1);

    public final Soort soort;

    protected Z9DecorBlok(Soort soort, Properties p) {
        super(p);
        this.soort = soort;
    }

    @Override
    protected RenderShape getRenderShape(BlockState s) {
        return soort == Soort.SLOTBORD ? RenderShape.MODEL : RenderShape.INVISIBLE;
    }

    @Override
    protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos pos, CollisionContext c) {
        return soort == Soort.SLOTBORD ? s.getValue(FACING).getAxis() == Direction.Axis.Z ? BORD_NZ : BORD_OW : Shapes.empty();
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState s, BlockGetter l, BlockPos pos, CollisionContext c) {
        return Shapes.empty();
    }

    @Override
    protected boolean propagatesSkylightDown(BlockState s) {
        return true;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState s) {
        return new Anker(pos, s);
    }

    /** {@code vr_z9_decor[nr]}. */
    public static class Decor extends Z9DecorBlok {
        public Decor(Properties p) {
            super(Soort.DECOR, p);
            registerDefaultState(stateDefinition.any().setValue(NR, 1));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(NR);
        }
    }

    /** {@code vr_z9_slotbord[facing,nr]}: its front looks {@code facing}. */
    public static class Slotbord extends Z9DecorBlok {
        public Slotbord(Properties p) {
            super(Soort.SLOTBORD, p);
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.SOUTH).setValue(NR, 1));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(FACING, NR);
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext ctx) {
            return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
        }

        @Override
        protected BlockState rotate(BlockState s, Rotation r) {
            return s.setValue(FACING, r.rotate(s.getValue(FACING)));
        }

        @Override
        protected BlockState mirror(BlockState s, Mirror m) {
            return s.setValue(FACING, m.mirror(s.getValue(FACING)));
        }
    }

    /** {@code vr_z9_ezelsoor}: the middle of the folded corner (58 x 58). */
    public static class Ezelsoor extends Z9DecorBlok {
        public Ezelsoor(Properties p) {
            super(Soort.EZELSOOR, p);
        }
    }

    /** {@code vr_z9_spiegel}: one above the water in the middle of the Spiegelwater. */
    public static class Spiegel extends Z9DecorBlok {
        public Spiegel(Properties p) {
            super(Soort.SPIEGEL, p);
        }
    }

    /** No data, no ticker: a hook for the renderer. */
    public static class Anker extends BlockEntity {
        public Anker(BlockPos pos, BlockState s) {
            super(Z9DecorRegistry.ANKER.get(), pos, s);
        }

        @Nullable
        public Soort soort() {
            return getBlockState().getBlock() instanceof Z9DecorBlok b ? b.soort : null;
        }

        /** 1..13, 0 = this block belongs to no tale. */
        public int nr() {
            return getBlockState().hasProperty(NR) ? getBlockState().getValue(NR) : 0;
        }
    }
}
