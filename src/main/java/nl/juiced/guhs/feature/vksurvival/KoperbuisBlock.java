package nl.juiced.guhs.feature.vksurvival;

import java.util.EnumMap;
import java.util.Map;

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
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.WeatheringCopper;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.common.ItemAbilities;
import nl.juiced.guhs.feature.vadskracht.VadsKracht;

/**
 * 1.11 survival T1 (Ronde 6/9): the copper pipes, made of vanilla copper ingots. A pipe carries vadskracht like Guhdraad, but
 * only through its two ends (a straight pipe along its axis, a bend through its two sides, a valve along its axis while it is
 * open), and it glows pink while its net runs ({@link #AAN}). It weathers like vanilla copper (four stages, honeycomb waxes,
 * an axe scrapes: the NeoForge data maps oxidizables/waxables, tools/features/vk_survival.py); a waxed pipe stays as it is.
 * The model is a hub with an arm per end (multipart), so each kind has exactly the arms it connects through.
 */
public abstract class KoperbuisBlock extends VkKnoopBlock implements WeatheringCopper {
    public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.AXIS;
    public static final EnumProperty<Bocht> BOCHT = EnumProperty.create("bocht", Bocht.class);
    public static final BooleanProperty OPEN = BlockStateProperties.OPEN;

    /** The twelve elbows: the two sides a bend joins. */
    public enum Bocht implements StringRepresentable {
        NOORD_OOST(Direction.NORTH, Direction.EAST), NOORD_WEST(Direction.NORTH, Direction.WEST),
        ZUID_OOST(Direction.SOUTH, Direction.EAST), ZUID_WEST(Direction.SOUTH, Direction.WEST),
        NOORD_BOVEN(Direction.NORTH, Direction.UP), NOORD_ONDER(Direction.NORTH, Direction.DOWN),
        ZUID_BOVEN(Direction.SOUTH, Direction.UP), ZUID_ONDER(Direction.SOUTH, Direction.DOWN),
        OOST_BOVEN(Direction.EAST, Direction.UP), OOST_ONDER(Direction.EAST, Direction.DOWN),
        WEST_BOVEN(Direction.WEST, Direction.UP), WEST_ONDER(Direction.WEST, Direction.DOWN);

        public final Direction a, b;

        Bocht(Direction a, Direction b) {
            this.a = a;
            this.b = b;
        }

        public boolean heeft(Direction d) {
            return d == a || d == b;
        }

        /** The elbow that joins these two sides (null when they are not at right angles). */
        @Nullable
        public static Bocht van(Direction x, Direction y) {
            for (Bocht b : values()) {
                if (b.heeft(x) && b.heeft(y) && x != y) {
                    return b;
                }
            }
            return null;
        }

        @Override
        public String getSerializedName() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    private static final VoxelShape HUB = Block.box(5, 5, 5, 11, 11, 11);
    private static final Map<Direction, VoxelShape> ARM = new EnumMap<>(Direction.class);

    static {
        ARM.put(Direction.NORTH, Block.box(5, 5, 0, 11, 11, 5));
        ARM.put(Direction.SOUTH, Block.box(5, 5, 11, 11, 11, 16));
        ARM.put(Direction.WEST, Block.box(0, 5, 5, 5, 11, 11));
        ARM.put(Direction.EAST, Block.box(11, 5, 5, 16, 11, 11));
        ARM.put(Direction.DOWN, Block.box(5, 0, 5, 11, 5, 11));
        ARM.put(Direction.UP, Block.box(5, 11, 5, 11, 16, 11));
    }

    private static final DustParticleOptions ROZE = new DustParticleOptions(0xFF8CD2, 0.8f);

    private final WeatherState fase;
    private final boolean gewaxt;

    protected KoperbuisBlock(Properties p, WeatherState fase, boolean gewaxt) {
        super(p);
        this.fase = fase;
        this.gewaxt = gewaxt;
    }

    @Override
    public WeatherState getAge() {
        return fase;
    }

    public boolean gewaxt() {
        return gewaxt;
    }

    /** The two sides of the pipe (where its arms are), open or not. */
    public abstract Direction[] einden(BlockState state);

    @Override
    public boolean verbindt(BlockState state, Direction kant) {
        for (Direction d : einden(state)) {
            if (d == kant) {
                return true;
            }
        }
        return false;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        VoxelShape v = HUB;
        for (Direction d : einden(state)) {
            v = Shapes.or(v, ARM.get(d));
        }
        return v;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new VkKern.Kijker(pos, state);
    }

    @Override
    protected boolean isRandomlyTicking(BlockState state) {
        return !gewaxt && WeatheringCopper.getNext(state.getBlock()).isPresent();
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!gewaxt) {
            changeOverTime(state, level, pos, random);
        }
    }

    /** Honeycomb and axes do their copper thing (waxing, scraping), whatever the pipe would do on a click. */
    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
                                          BlockHitResult hit) {
        if (stack.is(Items.HONEYCOMB) || stack.canPerformAction(ItemAbilities.AXE_SCRAPE) || stack.canPerformAction(ItemAbilities.AXE_WAX_OFF)) {
            return InteractionResult.PASS;
        }
        return super.useItemOn(stack, state, level, pos, player, hand, hit);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource r) {
        if (!state.getValue(AAN) || r.nextInt(14) != 0) {
            return;
        }
        Direction[] e = einden(state);
        Direction d = e[r.nextInt(e.length)];
        double x = pos.getX() + 0.5 + d.getStepX() * 0.3, y = pos.getY() + 0.5 + d.getStepY() * 0.3, z = pos.getZ() + 0.5 + d.getStepZ() * 0.3;
        level.addParticle(ROZE, x + r.nextGaussian() * 0.08, y + 0.2, z + r.nextGaussian() * 0.08, 0, 0.02, 0);
        if (this instanceof Klep && r.nextInt(3) == 0) {
            level.addParticle(ParticleTypes.WHITE_SMOKE, pos.getX() + 0.5, pos.getY() + 0.9, pos.getZ() + 0.5, 0, 0.04, 0);
        }
    }

    // =====================================================================================================================
    // the three kinds
    // =====================================================================================================================

    /** A straight pipe along its {@link #AXIS}. */
    public static class Recht extends KoperbuisBlock {
        private final MapCodec<Recht> codec;

        public Recht(Properties p, WeatherState fase, boolean gewaxt) {
            super(p, fase, gewaxt);
            this.codec = simpleCodec(props -> new Recht(props, fase, gewaxt));
            registerDefaultState(stateDefinition.any().setValue(AXIS, Direction.Axis.Z).setValue(AAN, false));
        }

        @Override
        protected MapCodec<? extends BaseEntityBlock> codec() {
            return codec;
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(AXIS, AAN);
        }

        @Override
        public Direction[] einden(BlockState state) {
            Direction.Axis a = state.getValue(AXIS);
            return new Direction[]{Direction.fromAxisAndDirection(a, Direction.AxisDirection.NEGATIVE),
                    Direction.fromAxisAndDirection(a, Direction.AxisDirection.POSITIVE)};
        }

        @Nullable
        @Override
        public BlockState getStateForPlacement(BlockPlaceContext context) {
            return defaultBlockState().setValue(AXIS, context.getClickedFace().getAxis());
        }

        @Override
        protected BlockState rotate(BlockState state, net.minecraft.world.level.block.Rotation rotation) {
            return net.minecraft.world.level.block.RotatedPillarBlock.rotatePillar(state, rotation);
        }
    }

    /** An elbow: joins the two sides of its {@link #BOCHT}. Sneak + click with an empty hand turns it to the next elbow. */
    public static class BochtBlok extends KoperbuisBlock {
        private final MapCodec<BochtBlok> codec;

        public BochtBlok(Properties p, WeatherState fase, boolean gewaxt) {
            super(p, fase, gewaxt);
            this.codec = simpleCodec(props -> new BochtBlok(props, fase, gewaxt));
            registerDefaultState(stateDefinition.any().setValue(BOCHT, Bocht.NOORD_ONDER).setValue(AAN, false));
        }

        @Override
        protected MapCodec<? extends BaseEntityBlock> codec() {
            return codec;
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(BOCHT, AAN);
        }

        @Override
        public Direction[] einden(BlockState state) {
            Bocht b = state.getValue(BOCHT);
            return new Direction[]{b.a, b.b};
        }

        /**
         * One end goes into the block you clicked; the other one to a neighbour that has an end (or Guhdraad) pointing
         * here, else up or down when you look steeply up or down, else the way you look.
         */
        @Nullable
        @Override
        public BlockState getStateForPlacement(BlockPlaceContext context) {
            Direction a = context.getClickedFace().getOpposite();
            Level level = context.getLevel();
            BlockPos pos = context.getClickedPos();
            Direction b = null;
            for (Direction d : Direction.values()) {
                if (d.getAxis() == a.getAxis()) {
                    continue;
                }
                BlockPos buur = pos.relative(d);
                BlockState s = level.getBlockState(buur);
                if (s.getBlock() instanceof VkKnoopBlock k && k.verbindt(s, d.getOpposite())) {
                    b = d;
                    break;
                }
            }
            if (b == null) {
                float pitch = context.getPlayer() == null ? 0 : context.getPlayer().getXRot();
                if (a.getAxis() != Direction.Axis.Y && pitch < -35) {
                    b = Direction.UP;
                } else if (a.getAxis() != Direction.Axis.Y && pitch > 35) {
                    b = Direction.DOWN;
                } else {
                    Direction h = context.getHorizontalDirection();
                    b = h.getAxis() == a.getAxis() ? h.getClockWise() : h;
                }
            }
            Bocht bocht = Bocht.van(a, b);
            return defaultBlockState().setValue(BOCHT, bocht == null ? Bocht.NOORD_ONDER : bocht);
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (!player.isSecondaryUseActive()) {
                return InteractionResult.PASS;
            }
            if (level instanceof ServerLevel server) {
                Bocht[] alle = Bocht.values();
                Bocht volgende = alle[(state.getValue(BOCHT).ordinal() + 1) % alle.length];
                server.setBlock(pos, state.setValue(BOCHT, volgende), Block.UPDATE_ALL);
                server.playSound(null, pos, SoundEvents.COPPER_PLACE, SoundSource.BLOCKS, 0.7f, 1.3f);
                VadsKracht.herbouw(server, pos);
            }
            return InteractionResult.SUCCESS;
        }

        @Override
        protected BlockState rotate(BlockState state, net.minecraft.world.level.block.Rotation rotation) {
            Bocht b = state.getValue(BOCHT);
            Bocht n = Bocht.van(rotation.rotate(b.a), rotation.rotate(b.b));
            return n == null ? state : state.setValue(BOCHT, n);
        }
    }

    /**
     * A valve along its {@link #AXIS}: open it carries vadskracht, closed it cuts the line (everything behind it sleeps).
     * Click it to turn the handwheel (also in a protected spot, like the Vadsschakelaar).
     */
    public static class Klep extends KoperbuisBlock {
        private final MapCodec<Klep> codec;

        public Klep(Properties p, WeatherState fase, boolean gewaxt) {
            super(p, fase, gewaxt);
            this.codec = simpleCodec(props -> new Klep(props, fase, gewaxt));
            registerDefaultState(stateDefinition.any().setValue(AXIS, Direction.Axis.Z).setValue(OPEN, true).setValue(AAN, false));
        }

        @Override
        protected MapCodec<? extends BaseEntityBlock> codec() {
            return codec;
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(AXIS, OPEN, AAN);
        }

        @Override
        public Direction[] einden(BlockState state) {
            Direction.Axis a = state.getValue(AXIS);
            return new Direction[]{Direction.fromAxisAndDirection(a, Direction.AxisDirection.NEGATIVE),
                    Direction.fromAxisAndDirection(a, Direction.AxisDirection.POSITIVE)};
        }

        @Override
        public boolean verbindt(BlockState state, Direction kant) {
            return state.getValue(OPEN) && super.verbindt(state, kant);
        }

        @Override
        public Component regel(BlockState state) {
            return Component.translatable(state.getValue(OPEN) ? "guhs.vk.klep.open" : "guhs.vk.klep.dicht");
        }

        @Nullable
        @Override
        public BlockState getStateForPlacement(BlockPlaceContext context) {
            return defaultBlockState().setValue(AXIS, context.getClickedFace().getAxis());
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (level instanceof ServerLevel server) {
                boolean open = zet(server, pos, !state.getValue(OPEN));
                player.sendOverlayMessage(Component.translatable(open ? "guhs.vk.klep.open" : "guhs.vk.klep.dicht"));
            }
            return InteractionResult.SUCCESS;
        }

        /** Opens or closes the valve (code and tests); returns the new state. */
        public static boolean zet(ServerLevel level, BlockPos pos, boolean open) {
            BlockState state = level.getBlockState(pos);
            if (!state.hasProperty(OPEN)) {
                return false;
            }
            if (state.getValue(OPEN) != open) {
                level.setBlock(pos, state.setValue(OPEN, open), Block.UPDATE_ALL);
                level.playSound(null, pos, open ? SoundEvents.COPPER_TRAPDOOR_OPEN : SoundEvents.COPPER_TRAPDOOR_CLOSE, SoundSource.BLOCKS, 0.7f, 1.2f);
                level.sendParticles(ParticleTypes.WHITE_SMOKE, pos.getX() + 0.5, pos.getY() + 0.9, pos.getZ() + 0.5, 6, 0.15, 0.05, 0.15, 0.02);
                VadsKracht.herbouw(level, pos);
            }
            return open;
        }

        @Override
        protected BlockState rotate(BlockState state, net.minecraft.world.level.block.Rotation rotation) {
            return net.minecraft.world.level.block.RotatedPillarBlock.rotatePillar(state, rotation);
        }
    }
}
