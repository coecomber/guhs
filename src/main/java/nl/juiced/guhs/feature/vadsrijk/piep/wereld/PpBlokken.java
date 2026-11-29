package nl.juiced.guhs.feature.vadsrijk.piep.wereld;

import java.util.Locale;

import com.mojang.serialization.MapCodec;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.TransparentBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;
import nl.juiced.guhs.Guhs;

/**
 * Het Piep Paradijs (slice wereld): the few zone-only deco blocks (guhs:pp_*). No items, no loot: they exist only in the map tiles.
 * Models and textures: tools/features/vadsrijk_pp_wereld.py.
 */
public final class PpBlokken {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Guhs.MODID);
    /** The colours of the round doors, in the order of {@code kleur} 0..5. */
    public static final String[] KLEUREN = {"roze", "blauw", "geel", "groen", "paars", "oranje"};

    static {
        for (String k : KLEUREN) {
            BLOCKS.registerBlock("pp_" + k + "_muizen_deur", Muizendeur::new, PpBlokken::hout);
        }
    }

    public static final DeferredBlock<Muizendeurtje> MUIZENDEURTJE = BLOCKS.registerBlock("pp_muizendeurtje", Muizendeurtje::new, PpBlokken::hout);
    public static final DeferredBlock<Rondraam> RONDRAAM = BLOCKS.registerBlock("pp_rondraam", Rondraam::new,
            () -> hout().noCollision().lightLevel(s -> 5));
    public static final DeferredBlock<Hangmat> HANGMAT = BLOCKS.registerBlock("pp_hangmat", Hangmat::new,
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PINK).sound(SoundType.WOOL).strength(0.8f).noOcclusion().noLootTable());
    public static final DeferredBlock<Lint> LINT = BLOCKS.registerBlock("pp_lint", Lint::new,
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PINK).sound(SoundType.WOOL).strength(0.2f).noOcclusion().noCollision()
                    .noLootTable());
    public static final DeferredBlock<Waterval> WATERVAL = BLOCKS.registerBlock("pp_waterval", Waterval::new,
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.WATER).sound(SoundType.EMPTY).strength(100f).noOcclusion().noCollision()
                    .noLootTable().isViewBlocking((s, l, p) -> false).isSuffocating((s, l, p) -> false).pushReaction(PushReaction.BLOCK));

    // ---- 118: sweet light along the paths at night
    /** A little lantern to stand on a post or stump: {@code vorm} 0 mouse ears, 1 teapot, 2 flower, 3 shell. */
    public static final DeferredBlock<Lantaarntje> LANTAARNTJE = BLOCKS.registerBlock("pp_lantaarntje", Lantaarntje::new,
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PINK).sound(SoundType.LANTERN).strength(0.5f).noOcclusion().noLootTable()
                    .lightLevel(s -> 13).pushReaction(PushReaction.BLOCK));
    /** A string with little lights (between blossom trees and posts). */
    public static final DeferredBlock<Lampjessnoer> LAMPJESSNOER = BLOCKS.registerBlock("pp_lampjessnoer", Lampjessnoer::new,
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PINK).sound(SoundType.WOOL).strength(0.3f).noOcclusion().noCollision()
                    .noLootTable().lightLevel(s -> 10).pushReaction(PushReaction.BLOCK));
    /** A water lily with a little light in its heart, floating on the lake (no collision: boats and swimmers pass). */
    public static final DeferredBlock<Lelielampje> LELIELAMPJE = BLOCKS.registerBlock("pp_lelielampje", Lelielampje::new,
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PINK).sound(SoundType.LILY_PAD).strength(0.2f).noOcclusion().noCollision()
                    .noLootTable().lightLevel(s -> 9).pushReaction(PushReaction.BLOCK));

    private PpBlokken() {
    }

    private static BlockBehaviour.Properties hout() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).sound(SoundType.CHERRY_WOOD).strength(2f).noOcclusion().noLootTable()
                .pushReaction(PushReaction.BLOCK);
    }

    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
    }

    /** A real two-high door that looks like a round mouse door; open it does not narrow the doorway. */
    public static class Muizendeur extends DoorBlock {
        public Muizendeur(Properties p) {
            super(BlockSetType.CHERRY, p);
        }

        @Override
        protected VoxelShape getCollisionShape(BlockState s, BlockGetter level, BlockPos pos, CollisionContext c) {
            return s.getValue(OPEN) ? Shapes.empty() : super.getCollisionShape(s, level, pos, c);
        }
    }

    /** The decorative round door of a root hole (attached to the wall behind it). */
    public static class Muizendeurtje extends HorizontalDirectionalBlock {
        public static final MapCodec<Muizendeurtje> CODEC = simpleCodec(Muizendeurtje::new);
        public static final IntegerProperty KLEUR = IntegerProperty.create("kleur", 0, 5);

        public Muizendeurtje(Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(KLEUR, 0));
        }

        @Override
        protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
            return CODEC;
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(FACING, KLEUR);
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext c) {
            return defaultBlockState().setValue(FACING, c.getHorizontalDirection().getOpposite());
        }

        @Override
        protected VoxelShape getShape(BlockState s, BlockGetter level, BlockPos pos, CollisionContext c) {
            return plat(s.getValue(FACING), 4);
        }
    }

    /** A round window on a wall. */
    public static class Rondraam extends HorizontalDirectionalBlock {
        public static final MapCodec<Rondraam> CODEC = simpleCodec(Rondraam::new);
        public static final BooleanProperty BAK = BooleanProperty.create("bak");

        public Rondraam(Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(BAK, false));
        }

        @Override
        protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
            return CODEC;
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(FACING, BAK);
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext c) {
            return defaultBlockState().setValue(FACING, c.getHorizontalDirection().getOpposite());
        }

        @Override
        protected VoxelShape getShape(BlockState s, BlockGetter level, BlockPos pos, CollisionContext c) {
            return plat(s.getValue(FACING), 3);
        }
    }

    /** A thin plate against the wall behind a block that faces {@code f}. */
    static VoxelShape plat(Direction f, double dik) {
        return switch (f) {
            case SOUTH -> Block.box(0, 0, 0, 16, 16, dik);
            case WEST -> Block.box(16 - dik, 0, 0, 16, 16, 16);
            case EAST -> Block.box(0, 0, 0, dik, 16, 16);
            default -> Block.box(0, 0, 16 - dik, 16, 16, 16);
        };
    }

    public enum HangmatDeel implements StringRepresentable {
        EIND, MIDDEN;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    /** A piece of a hammock: two ends (facing the middle) with middle pieces between them. */
    public static class Hangmat extends HorizontalDirectionalBlock {
        public static final MapCodec<Hangmat> CODEC = simpleCodec(Hangmat::new);
        public static final EnumProperty<HangmatDeel> DEEL = EnumProperty.create("deel", HangmatDeel.class);
        public static final IntegerProperty KLEUR = IntegerProperty.create("kleur", 0, 1);
        private static final VoxelShape VORM = Block.box(0, 0, 0, 16, 4, 16);

        public Hangmat(Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.EAST).setValue(DEEL, HangmatDeel.MIDDEN).setValue(KLEUR, 0));
        }

        @Override
        protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
            return CODEC;
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(FACING, DEEL, KLEUR);
        }

        @Override
        protected VoxelShape getShape(BlockState s, BlockGetter level, BlockPos pos, CollisionContext c) {
            return VORM;
        }
    }

    public static class Lantaarntje extends Block {
        public static final IntegerProperty VORM = IntegerProperty.create("vorm", 0, 3);
        private static final VoxelShape DOOS = Block.box(4, 0, 4, 12, 12, 12);

        public Lantaarntje(Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(VORM, 0));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(VORM);
        }

        @Override
        protected VoxelShape getShape(BlockState s, BlockGetter level, BlockPos pos, CollisionContext c) {
            return DOOS;
        }
    }

    public static class Lampjessnoer extends Block {
        public static final EnumProperty<Direction.Axis> AXIS = net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_AXIS;
        private static final VoxelShape DOOS_X = Block.box(0, 8, 6, 16, 15, 10), DOOS_Z = Block.box(6, 8, 0, 10, 15, 16);

        public Lampjessnoer(Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(AXIS, Direction.Axis.X));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(AXIS);
        }

        @Override
        protected VoxelShape getShape(BlockState s, BlockGetter level, BlockPos pos, CollisionContext c) {
            return s.getValue(AXIS) == Direction.Axis.X ? DOOS_X : DOOS_Z;
        }

        @Override
        protected BlockState rotate(BlockState s, net.minecraft.world.level.block.Rotation r) {
            return r == net.minecraft.world.level.block.Rotation.CLOCKWISE_90 || r == net.minecraft.world.level.block.Rotation.COUNTERCLOCKWISE_90
                    ? s.setValue(AXIS, s.getValue(AXIS) == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X) : s;
        }
    }

    public static class Lelielampje extends Block {
        private static final VoxelShape DOOS = Block.box(1, 0, 1, 15, 6, 15);

        public Lelielampje(Properties p) {
            super(p);
        }

        @Override
        protected VoxelShape getShape(BlockState s, BlockGetter level, BlockPos pos, CollisionContext c) {
            return DOOS;
        }
    }

    /** A wish ribbon hanging from a branch. */
    public static class Lint extends Block {
        public static final IntegerProperty KLEUR = IntegerProperty.create("kleur", 0, 4);
        public static final BooleanProperty EIND = BooleanProperty.create("eind");
        private static final VoxelShape VORM = Block.box(6, 0, 6, 10, 16, 10);

        public Lint(Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(KLEUR, 0).setValue(EIND, false));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(KLEUR, EIND);
        }

        @Override
        protected VoxelShape getShape(BlockState s, BlockGetter level, BlockPos pos, CollisionContext c) {
            return VORM;
        }
    }

    /**
     * A falling-water sheet of the Paradise's waterfalls: see-through, no collision, not a fluid (so nobody swims up the ledge wall and
     * nothing flows or ticks). {@code voet} = the foaming foot: white mist.
     */
    public static class Waterval extends TransparentBlock {
        public static final BooleanProperty VOET = BooleanProperty.create("voet");

        public Waterval(Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(VOET, false));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(VOET);
        }

        @Override
        protected VoxelShape getShape(BlockState s, BlockGetter level, BlockPos pos, CollisionContext c) {
            return Shapes.empty();
        }

        @Override
        public void animateTick(BlockState s, Level level, BlockPos pos, RandomSource r) {
            double x = pos.getX() + r.nextDouble(), y = pos.getY() + r.nextDouble(), z = pos.getZ() + r.nextDouble();
            if (s.getValue(VOET)) {
                if (r.nextInt(3) == 0) {
                    level.addParticle(ParticleTypes.CLOUD, x, y, z, r.nextGaussian() * 0.03, 0.02, r.nextGaussian() * 0.03);
                }
                level.addParticle(ParticleTypes.SPLASH, x, pos.getY() + 0.2, z, 0, 0.1, 0);
            } else if (r.nextInt(6) == 0) {
                level.addParticle(ParticleTypes.FALLING_WATER, x, y, z, 0, 0, 0);
            }
        }
    }
}
