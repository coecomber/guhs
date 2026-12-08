package nl.juiced.guhs.feature.vadsrijk.zone11.land3;

import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;

/**
 * Zone 11 land3: De Kleurkelder's jars (BOUWPLAN11 2.3: "honderden potjes, een eigen gloeiend potjesblok, elk potje een eigen kleur,
 * licht 6"). One block = a shelf piece with five little jars (three below, two above), each jar tinted with its own colour from the
 * block's position ({@code client.Z11Land3Client}), glowing (light 6, the jar faces lit from inside). FACING = where the jars look
 * (into the cellar). Nothing ticks, nothing to click; unbreakable like the rest of the Vadsrijk's build.
 */
public class Z11Potjes extends Block {
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;

    public Z11Potjes(Properties p) {
        super(p);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(FACING);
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

    /** The colour of jar {@code n} (0..4) at a block position (pure: the client's tint and the tests use it). */
    public static int kleur(long x, long y, long z, int n) {
        long h = x * 73856093L ^ y * 19349663L ^ z * 83492791L ^ (n + 1) * 2654435761L;
        h ^= h >>> 13;
        h *= 0x5bd1e995L;
        h ^= h >>> 15;
        return KLEUREN[(int) Math.floorMod(h, (long) KLEUREN.length)];
    }

    /** Every colour Moeder Kwast scraped off the walls (the bakery's red, the school's yellow, Mrs Pommel's blue, ...). */
    public static final int[] KLEUREN = {0xE8433A, 0xF6C431, 0x3C6FD8, 0x5DBB4A, 0xF08A2C, 0xC35BD6, 0x4FC9D9, 0xF27BB0, 0x9BD650,
            0xFFFFFF, 0x8E5B3A, 0x2F9E77, 0xFF5E7E, 0x7A8CFF};
}
