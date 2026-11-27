package nl.juiced.guhs.feature.vadsrijk.contra;

import javax.annotation.Nullable;

import com.mojang.serialization.MapCodec;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import nl.juiced.guhs.block.Draaien;

/**
 * VW-CONTRA: the anchor of one moving machine ({@link ContraSoort}). Invisible but solid (it usually sits inside the machine's
 * own frame), unbreakable in survival, no item, no drops. Turns with structures (facing). The moving parts are drawn by the
 * client from its block entity; the frame is built once as real blocks ({@link Bouwwerken}).
 */
public class ContraBlok extends BaseEntityBlock {
    public static final MapCodec<ContraBlok> CODEC = simpleCodec(ContraBlok::new);
    public static final EnumProperty<Direction> FACING = HorizontalDirectionalBlock.FACING;
    public static final EnumProperty<ContraSoort> SOORT = EnumProperty.create("soort", ContraSoort.class);

    public ContraBlok(Properties p) {
        super(p);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.SOUTH).setValue(SOORT, ContraSoort.RADERKADE));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<net.minecraft.world.level.block.Block, BlockState> b) {
        b.add(FACING, SOORT);
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return Draaien.facing(state, FACING, rotation);
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return Draaien.facing(state, FACING, mirror);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ContraBlokEntity(pos, state);
    }

    /** Only the Vadsschip's berth ticks (server): it keeps its ship alive. Every other machine never ticks. */
    @Nullable
    @Override
    public <T extends BlockEntity> net.minecraft.world.level.block.entity.BlockEntityTicker<T> getTicker(net.minecraft.world.level.Level level,
            BlockState state, net.minecraft.world.level.block.entity.BlockEntityType<T> type) {
        if (level.isClientSide() || state.getValue(SOORT) != ContraSoort.VADSSCHIP) {
            return null;
        }
        return createTickerHelper(type, Contrapties.BE.get(), nl.juiced.guhs.feature.vadsrijk.contra.schip.Schepen::ankerTik);
    }
}
