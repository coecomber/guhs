package nl.juiced.guhs.feature.guhscape.stad;

import com.mojang.serialization.MapCodec;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A guh ear on a roof (Guhscape, Knabbelstede): "every house is a guh head", so two of these stand on the roof slope above the face in
 * the front gable. A rounded plate of fur, a bit taller than a block, with the pink inside looking at {@link #FACING}. Two colours:
 * lila fur with a pink inside (as the guh itself) and pink fur with a light inside. No collision: it is roof decoration.
 */
public class DakoortjeBlock extends HorizontalDirectionalBlock {
    public static final MapCodec<DakoortjeBlock> CODEC = simpleCodec(DakoortjeBlock::new);
    public static final EnumProperty<Kleur> KLEUR = EnumProperty.create("kleur", Kleur.class);
    private static final VoxelShape NOORD = Block.box(1, 0, 6, 15, 16, 10);
    private static final VoxelShape OOST = Block.box(6, 0, 1, 10, 16, 15);

    public enum Kleur implements StringRepresentable {
        LILA("lila"), ROZE("roze");

        private final String naam;

        Kleur(String naam) {
            this.naam = naam;
        }

        @Override
        public String getSerializedName() {
            return naam;
        }
    }

    public DakoortjeBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(KLEUR, Kleur.LILA));
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, KLEUR);
    }

    /** Placed by hand: the pink inside looks at you. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(FACING).getAxis() == Direction.Axis.Z ? NOORD : OOST;
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Shapes.empty();
    }
}
