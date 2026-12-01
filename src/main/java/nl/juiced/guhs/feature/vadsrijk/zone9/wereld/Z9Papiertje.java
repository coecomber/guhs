package nl.juiced.guhs.feature.vadsrijk.zone9.wereld;

import java.util.Locale;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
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
 * z9-wereld: {@code guhs:vr_z9_papiertje}, the small paper things lying about on the pages of Het Opengeslagen Boek (a loose sheet, a ball, a
 * paper plane, paper flowers, a clip, a pin, a pencil, a little boat): one block, only a picture (no collision, nothing to click, it does not
 * need a floor). {@code laag}: drawn half a block lower, for a thing that lies on a bottom slab. Models: tools/vadsrijk/zone9/papiertje9.py.
 */
public class Z9Papiertje extends HorizontalDirectionalBlock {
    public static final com.mojang.serialization.MapCodec<Z9Papiertje> CODEC = simpleCodec(Z9Papiertje::new);

    /** What it is. */
    public enum Soort implements StringRepresentable {
        VEL, VEL_TEKST, PROP, VLIEGTUIGJE, PAPERCLIP, PUNAISE_ROOD, PUNAISE_BLAUW, BLOEM_ROZE, BLOEM_GEEL, BLOEM_BLAUW, BLOEM_LILA, BLOEM_WIT, BOOTJE, POTLOOD_ROOD,
        POTLOOD_BLAUW;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public static final EnumProperty<Soort> SOORT = EnumProperty.create("soort", Soort.class);
    public static final BooleanProperty LAAG = BooleanProperty.create("laag");
    public static final EnumProperty<Direction> RICHTING = BlockStateProperties.HORIZONTAL_FACING;

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Guhs.MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Guhs.MODID);
    public static final DeferredBlock<Z9Papiertje> PAPIERTJE = BLOCKS.registerBlock("vr_z9_papiertje", Z9Papiertje::new, () -> BlockBehaviour.Properties.of()
            .mapColor(MapColor.NONE).noCollision().noOcclusion().instabreak().sound(SoundType.CHERRY_LEAVES).pushReaction(PushReaction.DESTROY));
    public static final DeferredItem<BlockItem> ITEM = ITEMS.registerSimpleBlockItem(PAPIERTJE);

    private static final VoxelShape HOOG_VORM = Block.box(3, 0, 3, 13, 6, 13), LAAG_VORM = Block.box(3, -8, 3, 13, 1, 13);

    public Z9Papiertje(Properties p) {
        super(p);
        registerDefaultState(stateDefinition.any().setValue(SOORT, Soort.VEL).setValue(RICHTING, Direction.NORTH).setValue(LAAG, false));
    }

    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        modBus.addListener((BuildCreativeModeTabContentsEvent e) -> {
            if (e.getTabKey() == ModCreativeTabs.GUHS_TAB.getKey()) {
                e.accept(new ItemStack(ITEM.get()));
            }
        });
    }

    @Override
    protected com.mojang.serialization.MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(SOORT, RICHTING, LAAG);
    }

    /** By hand: a thing of your own choice by the spot you click (the block has one item). */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext c) {
        BlockState onder = c.getLevel().getBlockState(c.getClickedPos().below());
        boolean laag = onder.getBlock() instanceof SlabBlock && onder.getValue(SlabBlock.TYPE) == SlabType.BOTTOM || onder.getBlock() instanceof Z9Blokken.Sprietplaat;
        Soort[] s = Soort.values();
        return defaultBlockState().setValue(RICHTING, c.getHorizontalDirection()).setValue(LAAG, laag)
                .setValue(SOORT, s[Math.floorMod(c.getClickedPos().getX() * 7 + c.getClickedPos().getZ() * 3, s.length)]);
    }

    @Override
    protected VoxelShape getShape(BlockState s, BlockGetter level, BlockPos pos, CollisionContext c) {
        return s.getValue(LAAG) ? LAAG_VORM : HOOG_VORM;
    }

    @Override
    protected boolean propagatesSkylightDown(BlockState s) {
        return true;
    }

    @Override
    protected BlockState rotate(BlockState s, Rotation r) {
        return s.setValue(RICHTING, r.rotate(s.getValue(RICHTING)));
    }

    @Override
    protected BlockState mirror(BlockState s, Mirror m) {
        return s.rotate(m.getRotation(s.getValue(RICHTING)));
    }
}
