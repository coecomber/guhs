package nl.juiced.guhs.feature.vksurvival;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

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
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import nl.juiced.guhs.feature.vadskracht.VadsKracht;

/**
 * 1.11 survival T2 (Ronde 6/10): long-distance vadskracht. A {@code vk_mastpaal} (Mastpaal) is a copper lattice pole that
 * carries vadskracht through every face (stack them, feed the bottom with Guhdraad); a {@code vk_vadsmast} (Vadsmast) on top
 * holds up to {@link VkGetallen#KABELS_PER_MAST} Vadskabels to other masts up to {@link VkGetallen#KABEL_MAX} blocks away
 * ({@link VadskabelItem}). Two masts joined by a cable are one net ({@link nl.juiced.guhs.feature.vadskracht.VadsKnoop#vadsVerre}):
 * the fill looks at a cable only when a net is built, so a long line costs nothing per tick. The sagging cable is drawn by
 * {@code client.MastRenderer} (pink while the net runs). Breaking a mast drops its cables and unhooks the other ends.
 */
public class MastBlock extends VkKnoopBlock {
    private static final VoxelShape PAAL = Block.box(5, 0, 5, 11, 16, 11);
    private static final VoxelShape MAST = Shapes.or(Block.box(5, 0, 5, 11, 10, 11), Block.box(3, 10, 3, 13, 12, 13), Block.box(6, 12, 6, 10, 16, 10));

    public final boolean top;
    private final MapCodec<MastBlock> codec;

    public MastBlock(Properties p, boolean top) {
        super(p);
        this.top = top;
        this.codec = simpleCodec(props -> new MastBlock(props, top));
        registerDefaultState(stateDefinition.any().setValue(AAN, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return codec;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AAN);
    }

    @Override
    public boolean verbindt(BlockState state, Direction kant) {
        return true;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return top ? MAST : PAAL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return top ? new Kern(pos, state) : new VkKern.Kijker(pos, state);
    }

    @Override
    public Component regel(BlockState state) {
        return null;
    }

    /** The mast's knoop: its cables (saved, and synced to the client for the drawing). */
    public static class Kern extends VkKern.Kijker {
        private final List<BlockPos> kabels = new ArrayList<>();

        public Kern(BlockPos pos, BlockState state) {
            super(VkFeature.MAST_BE.get(), pos, state);
        }

        public List<BlockPos> kabels() {
            return List.copyOf(kabels);
        }

        @Override
        public Collection<BlockPos> vadsVerre() {
            return kabels;
        }

        @Override
        public void vadsRegels(java.util.function.Consumer<Component> regels) {
            regels.accept(Component.translatable("guhs.vk.mast.kabels", kabels.size(), VkGetallen.KABELS_PER_MAST));
        }

        boolean heeft(BlockPos ander) {
            return kabels.contains(ander);
        }

        boolean vol() {
            return kabels.size() >= VkGetallen.KABELS_PER_MAST;
        }

        void voegToe(BlockPos ander) {
            if (!kabels.contains(ander)) {
                kabels.add(ander.immutable());
                veranderd();
            }
        }

        void haalWeg(BlockPos ander) {
            if (kabels.remove(ander)) {
                veranderd();
            }
        }

        private void veranderd() {
            setChanged();
            if (level instanceof ServerLevel server) {
                server.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
                VadsKracht.herbouw(server, worldPosition);
            }
        }

        /** Broken: every cable comes off (dropped here), the other ends let go. */
        @Override
        public void preRemoveSideEffects(BlockPos pos, BlockState state) {
            super.preRemoveSideEffects(pos, state);
            if (level instanceof ServerLevel server && !kabels.isEmpty()) {
                for (BlockPos ander : List.copyOf(kabels)) {
                    if (server.isLoaded(ander) && server.getBlockEntity(ander) instanceof Kern k) {
                        k.haalWeg(pos);
                    }
                }
                Containers.dropItemStack(server, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                        new ItemStack(VkFeature.VADSKABEL.get(), kabels.size()));
                kabels.clear();
            }
        }

        @Override
        protected void loadAdditional(ValueInput in) {
            super.loadAdditional(in);
            kabels.clear();
            in.read("Kabels", BlockPos.CODEC.listOf()).ifPresent(l -> {
                for (BlockPos p : l) {
                    if (kabels.size() < VkGetallen.KABELS_PER_MAST) {
                        kabels.add(p);
                    }
                }
            });
        }

        @Override
        protected void saveAdditional(ValueOutput uit) {
            super.saveAdditional(uit);
            uit.store("Kabels", BlockPos.CODEC.listOf(), List.copyOf(kabels));
        }

        @Override
        public Packet<ClientGamePacketListener> getUpdatePacket() {
            return ClientboundBlockEntityDataPacket.create(this);
        }

        @Override
        public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
            return saveCustomOnly(registries);
        }
    }
}
