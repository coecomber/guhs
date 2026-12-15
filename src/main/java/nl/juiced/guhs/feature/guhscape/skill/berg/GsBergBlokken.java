package nl.juiced.guhs.feature.guhscape.skill.berg;

import java.util.EnumMap;
import java.util.Map;

import javax.annotation.Nullable;

import com.mojang.serialization.MapCodec;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.feature.guhscape.skill.berg.GsRecept.Station;

/**
 * The blocks of skills-berg, only placed by code (Guhscape players never break blocks): the rock ({@code guhs:gs_rots}, kind +
 * full/empty), the stations (oven, anvil, potter's wheel, kiln, water barrel; one block each, turned with {@code facing}) and the rune
 * altar ({@code guhs:gs_runenaltaar}, the rune as a property). All solid (you walk around them, you act from the tile next to them).
 */
public final class GsBergBlokken {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Guhs.MODID);

    public static final DeferredBlock<Rots> ROTS = BLOCKS.registerBlock("gs_rots", Rots::new,
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(-1f, 3600000f).sound(SoundType.STONE).noOcclusion().noLootTable());
    public static final Map<Station, DeferredBlock<StationBlok>> STATIONS = new EnumMap<>(Station.class);
    public static final DeferredBlock<Altaar> ALTAAR = BLOCKS.registerBlock("gs_runenaltaar", Altaar::new,
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(-1f, 3600000f).sound(SoundType.STONE).noOcclusion().noLootTable()
                    .lightLevel(s -> 6));

    static {
        for (Station s : Station.values()) {
            if (s == Station.BEITEL) {
                continue;
            }
            boolean gloeit = s == Station.OVEN || s == Station.POTTENOVEN;
            STATIONS.put(s, BLOCKS.registerBlock("gs_" + s.id, StationBlok::new, () -> BlockBehaviour.Properties.of()
                    .mapColor(s == Station.WIEL || s == Station.WATERTON ? MapColor.WOOD : MapColor.STONE).strength(-1f, 3600000f)
                    .sound(s == Station.WIEL || s == Station.WATERTON ? SoundType.WOOD : SoundType.STONE).noOcclusion().noLootTable()
                    .lightLevel(st -> gloeit ? 10 : 0)));
        }
    }

    /** Collision of every berg block: 1.5 high (like a fence), so the path never steps onto one (GsPad: max one block up). */
    static final VoxelShape HOOG = Block.box(0, 0, 0, 16, 24, 16);

    private GsBergBlokken() {
    }

    /** The station of a block state, or null. */
    @Nullable
    public static Station station(BlockState st) {
        return st.getBlock() instanceof StationBlok b ? b.station() : null;
    }

    public static BlockState station(Station s, Direction facing) {
        return STATIONS.get(s).get().defaultBlockState().setValue(StationBlok.FACING, facing);
    }

    public static BlockState rots(GsRots soort, boolean vol) {
        return ROTS.get().defaultBlockState().setValue(Rots.SOORT, soort).setValue(Rots.VOL, vol);
    }

    public static BlockState altaar(GsRune rune) {
        return ALTAAR.get().defaultBlockState().setValue(Altaar.RUNE, rune);
    }

    // =====================================================================================================================

    /** A rock: a boulder with ore specks; empty ({@code vol=false}) it is plain grey until it comes back. */
    public static class Rots extends Block {
        public static final MapCodec<Rots> CODEC = simpleCodec(Rots::new);
        public static final EnumProperty<GsRots> SOORT = EnumProperty.create("soort", GsRots.class);
        public static final BooleanProperty VOL = BooleanProperty.create("vol");
        private static final VoxelShape VORM = Block.box(0.5, 0, 0.5, 15.5, 13, 15.5);

        public Rots(Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(SOORT, GsRots.KOPER).setValue(VOL, true));
        }

        @Override
        protected MapCodec<? extends Block> codec() {
            return CODEC;
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(SOORT, VOL);
        }

        @Override
        protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return VORM;
        }

        @Override
        protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return HOOG;
        }
    }

    /** A station (oven, anvil, wheel, kiln, barrel), turned toward {@code facing} (its front). */
    public static class StationBlok extends HorizontalDirectionalBlock {
        public static final MapCodec<StationBlok> CODEC = simpleCodec(StationBlok::new);
        private static final VoxelShape LAAG = Block.box(1, 0, 1, 15, 13, 15);

        public StationBlok(Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
        }

        @Override
        protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
            return CODEC;
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(FACING);
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext c) {
            return defaultBlockState().setValue(FACING, c.getHorizontalDirection().getOpposite());
        }

        @Nullable
        public Station station() {
            for (var e : STATIONS.entrySet()) {
                if (e.getValue().get() == this) {
                    return e.getKey();
                }
            }
            return null;
        }

        @Override
        protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            Station s = station();
            return s == Station.OVEN || s == Station.POTTENOVEN ? Block.box(0, 0, 0, 16, 16, 16) : LAAG;
        }

        @Override
        protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return HOOG;
        }
    }

    /** A rune altar: a low stone table with the rune's sign on top, glowing a little. */
    public static class Altaar extends Block {
        public static final MapCodec<Altaar> CODEC = simpleCodec(Altaar::new);
        public static final EnumProperty<GsRune> RUNE = EnumProperty.create("rune", GsRune.class);
        private static final VoxelShape VORM = Block.box(0, 0, 0, 16, 12, 16);

        public Altaar(Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(RUNE, GsRune.ZUCHT));
        }

        @Override
        protected MapCodec<? extends Block> codec() {
            return CODEC;
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(RUNE);
        }

        @Override
        protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return VORM;
        }

        @Override
        protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return HOOG;
        }
    }
}
