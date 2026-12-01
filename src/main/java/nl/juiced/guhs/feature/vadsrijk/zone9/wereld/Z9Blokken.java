package nl.juiced.guhs.feature.vadsrijk.zone9.wereld;

import java.util.List;
import java.util.Locale;
import java.util.function.Function;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.TallGrassBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.registry.ModCreativeTabs;

/**
 * z9-contract: the paper blocks of Het Opengeslagen Boek (BOUWPLAN9 3.1): paper grass, ink letters and bare paper, each with a slab; a paper
 * grass slab with blades in ONE block (nothing can stand on a plain slab); a blade of paper grass; the red ribbon with a slab. Plain blocks:
 * nothing to click. Own texture per colour, no biome tint. Models, textures, loot, tags: tools/features/vadsrijk_z9contract.py.
 * FROZEN ids and states: the map tiles use them.
 */
public final class Z9Blokken {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Guhs.MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Guhs.MODID);

    /** The colours of the paper grass (a meadow is a patchwork of them; creme is the page itself). */
    public enum Kleur implements StringRepresentable {
        CREME(MapColor.QUARTZ), CREME2(MapColor.QUARTZ), LILA(MapColor.ICE), ROZE(MapColor.COLOR_PINK), GEEL(MapColor.SAND), MINT(MapColor.GLOW_LICHEN),
        PERZIK(MapColor.TERRACOTTA_WHITE), BLAUW(MapColor.COLOR_LIGHT_BLUE);

        public final MapColor kaart;

        Kleur(MapColor kaart) {
            this.kaart = kaart;
        }

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public static final EnumProperty<Kleur> KLEUR = EnumProperty.create("kleur", Kleur.class);
    /** Ink letters: the lighter ink (a worn letter). */
    public static final BooleanProperty LICHT = BooleanProperty.create("licht");
    /** Bare paper: the direction the leaves are stacked in (y: lying pages, the edges show as lines on the four sides). */
    public static final EnumProperty<Direction.Axis> AS = EnumProperty.create("as", Direction.Axis.class);

    private static final Function<BlockState, MapColor> KAART = s -> s.hasProperty(KLEUR) ? s.getValue(KLEUR).kaart : MapColor.QUARTZ;

    private static BlockBehaviour.Properties papier() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.QUARTZ).strength(0.6f).sound(SoundType.CHERRY_LEAVES);
    }

    private static BlockBehaviour.Properties gras() {
        return papier().mapColor(KAART);
    }

    private static BlockBehaviour.Properties inkt() {
        return papier().mapColor(MapColor.COLOR_BLUE);
    }

    private static BlockBehaviour.Properties lint() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_RED).strength(0.8f).sound(SoundType.WOOL);
    }

    public static final DeferredBlock<Gekleurd> PAPIERGRAS = BLOCKS.registerBlock("vr_z9_papiergras", Gekleurd::new, Z9Blokken::gras);
    public static final DeferredBlock<GekleurdePlaat> PAPIERGRAS_PLAAT = BLOCKS.registerBlock("vr_z9_papiergras_plaat", GekleurdePlaat::new, Z9Blokken::gras);
    public static final DeferredBlock<Letter> INKTLETTER = BLOCKS.registerBlock("vr_z9_inktletter", Letter::new, Z9Blokken::inkt);
    public static final DeferredBlock<LetterPlaat> INKTLETTER_PLAAT = BLOCKS.registerBlock("vr_z9_inktletter_plaat", LetterPlaat::new, Z9Blokken::inkt);
    public static final DeferredBlock<Papier> PAPIER = BLOCKS.registerBlock("vr_z9_papier", Papier::new, Z9Blokken::papier);
    public static final DeferredBlock<SlabBlock> PAPIER_PLAAT = BLOCKS.registerBlock("vr_z9_papier_plaat", SlabBlock::new, Z9Blokken::papier);
    public static final DeferredBlock<Sprietplaat> SPRIETPLAAT = BLOCKS.registerBlock("vr_z9_papiergras_sprietplaat", Sprietplaat::new, Z9Blokken::gras);
    public static final DeferredBlock<Spriet> SPRIET = BLOCKS.registerBlock("vr_z9_papierspriet", Spriet::new,
            () -> BlockBehaviour.Properties.ofFullCopy(Blocks.SHORT_GRASS).mapColor(KAART).sound(SoundType.CHERRY_LEAVES));
    public static final DeferredBlock<Block> LINT = BLOCKS.registerSimpleBlock("vr_z9_lint", Z9Blokken::lint);
    public static final DeferredBlock<SlabBlock> LINT_PLAAT = BLOCKS.registerBlock("vr_z9_lint_plaat", SlabBlock::new, Z9Blokken::lint);

    /** All of them (creative order). */
    public static final List<DeferredBlock<? extends Block>> ALLE = List.of(PAPIERGRAS, PAPIERGRAS_PLAAT, SPRIETPLAAT, SPRIET, INKTLETTER, INKTLETTER_PLAAT, PAPIER,
            PAPIER_PLAAT, LINT, LINT_PLAAT);
    private static final List<DeferredItem<BlockItem>> ALLE_ITEMS = ALLE.stream().map(b -> (DeferredItem<BlockItem>) ITEMS.registerSimpleBlockItem(b)).toList();

    private Z9Blokken() {
    }

    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        modBus.addListener((BuildCreativeModeTabContentsEvent e) -> {
            if (e.getTabKey() == ModCreativeTabs.GUHS_TAB.getKey()) {
                ALLE_ITEMS.forEach(i -> e.accept(new ItemStack(i.get())));
            }
        });
    }

    /** A full block in one of the {@link Kleur} colours. */
    public static class Gekleurd extends Block {
        public Gekleurd(Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(KLEUR, Kleur.CREME));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(KLEUR);
        }
    }

    /** Its slab. */
    public static class GekleurdePlaat extends SlabBlock {
        public GekleurdePlaat(Properties p) {
            super(p);
            registerDefaultState(defaultBlockState().setValue(KLEUR, Kleur.CREME));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            super.createBlockStateDefinition(b);
            b.add(KLEUR);
        }
    }

    /** A block of a letter (ink grass, never a blade on it). */
    public static class Letter extends Block {
        public Letter(Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(LICHT, false));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(LICHT);
        }
    }

    public static class LetterPlaat extends SlabBlock {
        public LetterPlaat(Properties p) {
            super(p);
            registerDefaultState(defaultBlockState().setValue(LICHT, false));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            super.createBlockStateDefinition(b);
            b.add(LICHT);
        }
    }

    /** Bare paper: a stack of leaves. */
    public static class Papier extends Block {
        public Papier(Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(AS, Direction.Axis.Y));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(AS);
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext c) {
            return defaultBlockState().setValue(AS, c.getClickedFace().getAxis());
        }
    }

    /** A bottom slab of paper grass with blades on it, in one block: you walk on the slab, through the blades. */
    public static class Sprietplaat extends Block implements SimpleWaterloggedBlock {
        public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
        private static final VoxelShape VORM = Block.column(16.0, 0.0, 8.0);

        public Sprietplaat(Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(KLEUR, Kleur.CREME).setValue(WATERLOGGED, false));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(KLEUR, WATERLOGGED);
        }

        @Override
        protected VoxelShape getShape(BlockState s, BlockGetter level, BlockPos pos, CollisionContext c) {
            return VORM;
        }

        @Override
        protected boolean useShapeForLightOcclusion(BlockState s) {
            return true;
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext c) {
            return defaultBlockState().setValue(WATERLOGGED, c.getLevel().getFluidState(c.getClickedPos()).is(Fluids.WATER));
        }

        @Override
        protected FluidState getFluidState(BlockState s) {
            return s.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(s);
        }

        @Override
        protected BlockState updateShape(BlockState s, LevelReader level, ScheduledTickAccess tiks, BlockPos pos, Direction kant, BlockPos buur,
                BlockState buurStaat, RandomSource r) {
            if (s.getValue(WATERLOGGED)) {
                tiks.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
            }
            return super.updateShape(s, level, tiks, pos, kant, buur, buurStaat, r);
        }

        @Override
        protected boolean isPathfindable(BlockState s, PathComputationType type) {
            return type == PathComputationType.WATER && s.getFluidState().is(net.minecraft.tags.FluidTags.WATER);
        }
    }

    /** A blade of paper grass on a full block (it stands on anything with a full top, it never grows). */
    public static class Spriet extends TallGrassBlock {
        public Spriet(Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(KLEUR, Kleur.CREME));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(KLEUR);
        }

        @Override
        protected boolean mayPlaceOn(BlockState s, BlockGetter level, BlockPos pos) {
            return s.isFaceSturdy(level, pos, Direction.UP);
        }

        @Override
        public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState s) {
            return false;
        }
    }

    /** (tests, generators) the slab of a full block: bottom half, dry. */
    public static BlockState plaat(Kleur k) {
        return PAPIERGRAS_PLAAT.get().defaultBlockState().setValue(KLEUR, k).setValue(SlabBlock.TYPE, SlabType.BOTTOM);
    }
}
