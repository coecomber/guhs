package nl.juiced.guhs.feature.vadsrijk.zone9.spullen;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Zone 9: the block classes of {@link Z9Sier} (nothing to click; the neighbours decide the ends of the ribbon, thread and curtain). */
public final class Z9SierBlokken {
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    /** The curtain: the top one (with the rail) / the bottom one (with the hem) of its column. */
    public static final BooleanProperty BOVEN = BooleanProperty.create("boven"), ONDER = BooleanProperty.create("onder");
    /** The ribbon: does it end (a swallow tail) at its north/west (a) or south/east (b) side? */
    public static final BooleanProperty EIND_A = BooleanProperty.create("eind_a"), EIND_B = BooleanProperty.create("eind_b");
    private static final Map<Direction, BooleanProperty> KANT = new EnumMap<>(Map.of(Direction.NORTH, BlockStateProperties.NORTH, Direction.EAST,
            BlockStateProperties.EAST, Direction.SOUTH, BlockStateProperties.SOUTH, Direction.WEST, BlockStateProperties.WEST, Direction.UP,
            BlockStateProperties.UP, Direction.DOWN, BlockStateProperties.DOWN));

    private Z9SierBlokken() {
    }

    /** Stands on its spot, its front towards whoever places it. The shape is given for facing north. */
    public static class Staand extends Block {
        private final Map<Direction, VoxelShape> vorm;

        public Staand(Properties p, VoxelShape noord) {
            super(p);
            vorm = Shapes.rotateHorizontal(noord);
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(FACING);
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext c) {
            return defaultBlockState().setValue(FACING, c.getHorizontalDirection().getOpposite());
        }

        @Override
        protected VoxelShape getShape(BlockState s, BlockGetter level, BlockPos pos, CollisionContext c) {
            return vorm.get(s.getValue(FACING));
        }

        @Override
        protected BlockState rotate(BlockState s, Rotation r) {
            return s.setValue(FACING, r.rotate(s.getValue(FACING)));
        }

        @Override
        protected BlockState mirror(BlockState s, Mirror m) {
            return s.rotate(m.getRotation(s.getValue(FACING)));
        }
    }

    /** Hangs on the wall that was clicked (on the floor or ceiling: with its back away from you). */
    public static class Hangend extends Staand {
        public Hangend(Properties p, VoxelShape noord) {
            super(p, noord);
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext c) {
            Direction kant = c.getClickedFace();
            return defaultBlockState().setValue(FACING, kant.getAxis().isHorizontal() ? kant : c.getHorizontalDirection().getOpposite());
        }
    }

    /** A curtain against the wall: the rail on the top one, the hem on the bottom one. */
    public static class Gordijn extends Hangend {
        public Gordijn(Properties p) {
            super(p, Block.box(0, 0, 12, 16, 16, 16));
            registerDefaultState(defaultBlockState().setValue(BOVEN, true).setValue(ONDER, true));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(FACING, BOVEN, ONDER);
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext c) {
            // above or below another one: it continues that curtain
            BlockState s = super.getStateForPlacement(c);
            BlockState buur = c.getLevel().getBlockState(c.getClickedPos().relative(c.getClickedFace().getOpposite()));
            if (buur.is(this)) {
                s = s.setValue(FACING, buur.getValue(FACING));
            }
            return s.setValue(BOVEN, !zelfde(s, c.getLevel().getBlockState(c.getClickedPos().above())))
                    .setValue(ONDER, !zelfde(s, c.getLevel().getBlockState(c.getClickedPos().below())));
        }

        private boolean zelfde(BlockState s, BlockState buur) {
            return buur.is(this) && buur.getValue(FACING) == s.getValue(FACING);
        }

        @Override
        protected BlockState updateShape(BlockState s, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction dir, BlockPos nPos, BlockState n,
                RandomSource r) {
            return dir == Direction.UP ? s.setValue(BOVEN, !zelfde(s, n)) : dir == Direction.DOWN ? s.setValue(ONDER, !zelfde(s, n)) : s;
        }
    }

    /** The plaited rope: any axis. */
    public static class Touw extends RotatedPillarBlock {
        private static final VoxelShape Y = Block.box(5, 0, 5, 11, 16, 11), X = Block.box(0, 5, 5, 16, 11, 11), Z = Block.box(5, 5, 0, 11, 11, 16);

        public Touw(Properties p) {
            super(p);
        }

        @Override
        protected VoxelShape getShape(BlockState s, BlockGetter level, BlockPos pos, CollisionContext c) {
            return switch (s.getValue(AXIS)) {
                case X -> X;
                case Y -> Y;
                case Z -> Z;
            };
        }
    }

    /** The reading ribbon on the floor: runs on into the next one along its axis, a swallow tail at both ends. */
    public static class Leeslint extends Block {
        public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;
        private static final VoxelShape X = Block.box(0, 0, 3, 16, 1, 13), Z = Block.box(3, 0, 0, 13, 1, 16);

        public Leeslint(Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(AXIS, Direction.Axis.Z).setValue(EIND_A, true).setValue(EIND_B, true));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(AXIS, EIND_A, EIND_B);
        }

        private static Direction kant(BlockState s, boolean a) {
            return Direction.fromAxisAndDirection(s.getValue(AXIS), a ? Direction.AxisDirection.NEGATIVE : Direction.AxisDirection.POSITIVE);
        }

        private boolean door(BlockState s, BlockState buur) {
            return buur.is(this) && buur.getValue(AXIS) == s.getValue(AXIS);
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext c) {
            BlockState s = defaultBlockState().setValue(AXIS, c.getHorizontalDirection().getAxis());
            BlockPos p = c.getClickedPos();
            return s.setValue(EIND_A, !door(s, c.getLevel().getBlockState(p.relative(kant(s, true)))))
                    .setValue(EIND_B, !door(s, c.getLevel().getBlockState(p.relative(kant(s, false)))));
        }

        @Override
        protected BlockState updateShape(BlockState s, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction dir, BlockPos nPos, BlockState n,
                RandomSource r) {
            return dir == kant(s, true) ? s.setValue(EIND_A, !door(s, n)) : dir == kant(s, false) ? s.setValue(EIND_B, !door(s, n)) : s;
        }

        @Override
        protected VoxelShape getShape(BlockState s, BlockGetter level, BlockPos pos, CollisionContext c) {
            return s.getValue(AXIS) == Direction.Axis.X ? X : Z;
        }

        @Override
        protected BlockState rotate(BlockState s, Rotation r) {
            boolean a = s.getValue(EIND_A), b = s.getValue(EIND_B);
            Direction na = r.rotate(kant(s, true));
            boolean om = na.getAxisDirection() == Direction.AxisDirection.POSITIVE;
            return s.setValue(AXIS, na.getAxis()).setValue(EIND_A, om ? b : a).setValue(EIND_B, om ? a : b);
        }

        @Override
        protected BlockState mirror(BlockState s, Mirror m) {
            return m.mirror(kant(s, true)) == kant(s, true) ? s : s.setValue(EIND_A, s.getValue(EIND_B)).setValue(EIND_B, s.getValue(EIND_A));
        }
    }

    /** The golden thread: joins every thread next to it, and stays tied to the block it was put on. */
    public static class Draad extends Block {
        private static final VoxelShape KERN = Block.box(6, 6, 6, 10, 10, 10);
        private final Map<BlockState, VoxelShape> vormen = new HashMap<>();

        public Draad(Properties p) {
            super(p);
            BlockState s = stateDefinition.any();
            for (BooleanProperty k : KANT.values()) {
                s = s.setValue(k, false);
            }
            registerDefaultState(s);
            for (BlockState st : stateDefinition.getPossibleStates()) {
                VoxelShape v = KERN;
                for (Direction d : Direction.values()) {
                    if (st.getValue(KANT.get(d))) {
                        v = Shapes.or(v, Block.box(d == Direction.WEST ? 0 : 6, d == Direction.DOWN ? 0 : 6, d == Direction.NORTH ? 0 : 6,
                                d == Direction.EAST ? 16 : 10, d == Direction.UP ? 16 : 10, d == Direction.SOUTH ? 16 : 10));
                    }
                }
                vormen.put(st, v);
            }
        }

        public static BooleanProperty kant(Direction d) {
            return KANT.get(d);
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(BlockStateProperties.NORTH, BlockStateProperties.EAST, BlockStateProperties.SOUTH, BlockStateProperties.WEST, BlockStateProperties.UP,
                    BlockStateProperties.DOWN);
        }

        private static boolean vast(LevelReader level, BlockPos buur, BlockState n, Direction naar) {
            return n.isFaceSturdy(level, buur, naar.getOpposite());
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext c) {
            BlockState s = defaultBlockState();
            for (Direction d : Direction.values()) {
                BlockPos buur = c.getClickedPos().relative(d);
                BlockState n = c.getLevel().getBlockState(buur);
                s = s.setValue(KANT.get(d), n.is(this) || d == c.getClickedFace().getOpposite() && vast(c.getLevel(), buur, n, d));
            }
            return s;
        }

        @Override
        protected BlockState updateShape(BlockState s, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction dir, BlockPos nPos, BlockState n,
                RandomSource r) {
            return s.setValue(KANT.get(dir), n.is(this) || s.getValue(KANT.get(dir)) && vast(level, nPos, n, dir));
        }

        @Override
        protected VoxelShape getShape(BlockState s, BlockGetter level, BlockPos pos, CollisionContext c) {
            return vormen.get(s);
        }

        @Override
        protected BlockState rotate(BlockState s, Rotation r) {
            BlockState n = s;
            for (Direction d : Direction.Plane.HORIZONTAL) {
                n = n.setValue(KANT.get(r.rotate(d)), s.getValue(KANT.get(d)));
            }
            return n;
        }

        @Override
        protected BlockState mirror(BlockState s, Mirror m) {
            BlockState n = s;
            for (Direction d : Direction.Plane.HORIZONTAL) {
                n = n.setValue(KANT.get(m.mirror(d)), s.getValue(KANT.get(d)));
            }
            return n;
        }
    }
}
