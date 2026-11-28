package nl.juiced.guhs.feature.vksurvival;

import javax.annotation.Nullable;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import nl.juiced.guhs.feature.vadskracht.VadsKracht;
import nl.juiced.guhs.feature.vadskracht.VadsNet;

/**
 * 1.11 survival: the meters that really show the vadskracht of their net. Both hang on a wall (the front looks at
 * {@link #FACING}) and join the net through every face but their front; once per {@link VkGetallen#METER_TIK} ticks they read
 * the net as it was at its last evaluation ({@link VadsKracht#bekend}: one map lookup, no fill, no evaluation).
 * <ul>
 * <li>{@code vk_drukmeter} (T1, Drukmeter): a round copper gauge. Its needle ({@link #STAND} 0..10, drawn by
 * {@code client.MeterRenderer}) shows how much of what the sources give the machines ask: 0 = no power, 1 = nothing asked,
 * 9 = all of it (or running on batteries), 10 = in the red: too heavy, the net stands still.</li>
 * <li>{@code vk_drukmeter_display} (T3, Drukmeter-display): a brass frame with a pink screen with the numbers: what the
 * sources give, what the machines ask, the batteries and the state (synced to the client only when a number changes).</li>
 * </ul>
 */
public class MeterBlock extends VkKnoopBlock {
    public static final EnumProperty<Direction> FACING = HorizontalDirectionalBlock.FACING;
    public static final IntegerProperty STAND = IntegerProperty.create("stand", 0, 10);

    private static final VoxelShape[] METER = {
            Block.box(3, 3, 12, 13, 13, 16), Block.box(0, 3, 3, 4, 13, 13), Block.box(3, 3, 0, 13, 13, 4), Block.box(12, 3, 3, 16, 13, 13)};
    private static final VoxelShape[] DISPLAY = {
            Block.box(0, 1, 13, 16, 15, 16), Block.box(0, 1, 0, 3, 15, 16), Block.box(0, 1, 0, 16, 15, 3), Block.box(13, 1, 0, 16, 15, 16)};

    public final boolean display;
    private final MapCodec<MeterBlock> codec;

    public MeterBlock(Properties p, boolean display) {
        super(p);
        this.display = display;
        this.codec = simpleCodec(props -> new MeterBlock(props, display));
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(STAND, 0).setValue(AAN, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return codec;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, STAND, AAN);
    }

    @Override
    public boolean verbindt(BlockState state, Direction kant) {
        return kant != state.getValue(FACING);
    }

    /** On a wall: its front looks away from the wall; on a floor or ceiling: towards you. */
    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction kant = context.getClickedFace();
        Direction f = kant.getAxis().isHorizontal() ? kant : context.getHorizontalDirection().getOpposite();
        return defaultBlockState().setValue(FACING, f);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        int i = switch (state.getValue(FACING)) {
            case EAST -> 1;
            case SOUTH -> 2;
            case WEST -> 3;
            default -> 0;
        };
        return display ? DISPLAY[i] : METER[i];
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    public Component regel(BlockState state) {
        int s = state.getValue(STAND);
        return Component.translatable("guhs.vk.meter.stand." + (s == 0 ? "nul" : s >= 10 ? "rood" : "midden"), Math.max(0, (s - 1) * 100 / 8));
    }

    /** The needle for this net: see the class comment. */
    public static int stand(@Nullable VadsNet net) {
        if (net == null) {
            return 0;
        }
        return switch (net.status()) {
            case TE_ZWAAR -> 10;
            case DRAAIT -> net.aanbod() <= 0 || net.vraag() >= net.aanbod() ? 9 : 1 + Math.round(8f * net.vraag() / net.aanbod());
            default -> 0;
        };
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new Kern(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, VkFeature.METER_BE.get(), (l, pos, s, be) -> be.tik((ServerLevel) l));
    }

    /** The meter's knoop: reads its net now and then (and keeps the numbers for the display, synced to the client). */
    public static class Kern extends VkKern.Kijker {
        private int aanbod, vraag, status;
        private long buffer, max;

        public Kern(BlockPos pos, BlockState state) {
            super(VkFeature.METER_BE.get(), pos, state);
        }

        public int aanbod() {
            return aanbod;
        }

        public int vraag() {
            return vraag;
        }

        public long buffer() {
            return buffer;
        }

        public long max() {
            return max;
        }

        /** {@link VadsNet.Status#ordinal()} of its net ({@link VadsNet.Status#LEEG} when it has none). */
        public VadsNet.Status status() {
            VadsNet.Status[] alle = VadsNet.Status.values();
            return status >= 0 && status < alle.length ? alle[status] : VadsNet.Status.LEEG;
        }

        void tik(ServerLevel level) {
            if (Math.floorMod(level.getGameTime() + worldPosition.hashCode(), VkGetallen.METER_TIK) != 0) {
                return;
            }
            VadsNet net = VadsKracht.bekend(level, worldPosition);
            BlockState s = getBlockState();
            int stand = stand(net);
            if (s.hasProperty(STAND) && s.getValue(STAND) != stand) {
                level.setBlock(worldPosition, s.setValue(STAND, stand), Block.UPDATE_CLIENTS);
            }
            if (!(s.getBlock() instanceof MeterBlock m) || !m.display) {
                return;
            }
            int a = net == null ? 0 : net.aanbod(), v = net == null ? 0 : net.vraag();
            int st = net == null ? VadsNet.Status.LEEG.ordinal() : net.status().ordinal();
            long b = net == null ? 0 : net.buffer(), mx = net == null ? 0 : net.bufferMax();
            if (a != aanbod || v != vraag || st != status || b != buffer || mx != max) {
                aanbod = a;
                vraag = v;
                status = st;
                buffer = b;
                max = mx;
                setChanged();
                level.sendBlockUpdated(worldPosition, s, s, Block.UPDATE_CLIENTS);
            }
        }

        @Override
        protected void loadAdditional(ValueInput in) {
            super.loadAdditional(in);
            aanbod = in.getIntOr("Aanbod", 0);
            vraag = in.getIntOr("Vraag", 0);
            status = in.getIntOr("Status", VadsNet.Status.LEEG.ordinal());
            buffer = in.getLongOr("Buffer", 0L);
            max = in.getLongOr("Max", 0L);
        }

        @Override
        protected void saveAdditional(ValueOutput uit) {
            super.saveAdditional(uit);
            uit.putInt("Aanbod", aanbod);
            uit.putInt("Vraag", vraag);
            uit.putInt("Status", status);
            uit.putLong("Buffer", buffer);
            uit.putLong("Max", max);
        }

        @Override
        public Packet<ClientGamePacketListener> getUpdatePacket() {
            return ClientboundBlockEntityDataPacket.create(this);
        }

        @Override
        public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
            return saveCustomOnly(registries);
        }

        /** (client) Where the needle is drawn now: it swings towards its {@link #STAND}. */
        public float naald = -1;
    }
}
