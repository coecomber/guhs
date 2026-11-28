package nl.juiced.guhs.feature.vksurvival;

import java.util.function.Consumer;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import nl.juiced.guhs.feature.vadskracht.VadsKijker;
import nl.juiced.guhs.feature.vadskracht.VadsKnoop;
import nl.juiced.guhs.feature.vadskracht.VadsKracht;
import nl.juiced.guhs.feature.vadskracht.VadsVerbruiker;

/**
 * The block entity of a {@link VkKnoopBlock}: the knoop the nets see. It asks its block everything (which faces, how much)
 * and passes on whether the net runs. Two kinds: {@link Kijker} (only watches: pipes, poles, gears, gauges) and
 * {@link Verbruik} (asks vadskracht: the doors, the lift). Nothing is saved here (subclasses may).
 */
public abstract class VkKern extends BlockEntity implements VadsKnoop {
    /** Did its net run at the last word (not saved: the net tells it again after load). */
    protected boolean kracht;

    protected VkKern(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public BlockPos vadsPlek() {
        return worldPosition;
    }

    @Override
    public boolean vadsVerbindt(Direction kant) {
        BlockState s = getBlockState();
        return s.getBlock() instanceof VkKnoopBlock b && b.verbindt(s, kant);
    }

    /** Does its net run (as told last)? */
    public boolean heeftKracht() {
        return kracht;
    }

    protected void zetStroom(boolean aan) {
        kracht = aan;
        BlockState s = getBlockState();
        if (level instanceof ServerLevel server && !isRemoved() && s.getBlock() instanceof VkKnoopBlock b) {
            b.stroom(server, worldPosition, s, aan);
        }
    }

    /** The block's own hover line ({@link VkKnoopBlock#regel}). */
    @Override
    public void vadsRegels(Consumer<Component> regels) {
        BlockState s = getBlockState();
        if (s.getBlock() instanceof VkKnoopBlock b) {
            Component r = b.regel(s);
            if (r != null) {
                regels.accept(r);
            }
        }
    }

    /** However it got here (a structure, a chunk that loads), its net is built around it at the next tick. */
    @Override
    public void onLoad() {
        super.onLoad();
        if (level instanceof ServerLevel server) {
            VadsKracht.herbouw(server, worldPosition);
        }
    }

    /** A knoop that only watches whether its net runs. */
    public static class Kijker extends VkKern implements VadsKijker {
        public Kijker(BlockPos pos, BlockState state) {
            this(VkFeature.KIJKER_BE.get(), pos, state);
        }

        protected Kijker(BlockEntityType<?> type, BlockPos pos, BlockState state) {
            super(type, pos, state);
        }

        @Override
        public void vadsStroom(boolean aan) {
            zetStroom(aan);
        }
    }

    /** A knoop that asks vadskracht (what its block says). */
    public static class Verbruik extends VkKern implements VadsVerbruiker {
        public Verbruik(BlockPos pos, BlockState state) {
            this(VkFeature.VERBRUIK_BE.get(), pos, state);
        }

        protected Verbruik(BlockEntityType<?> type, BlockPos pos, BlockState state) {
            super(type, pos, state);
        }

        @Override
        public int vadsVraag() {
            BlockState s = getBlockState();
            return s.getBlock() instanceof VkKnoopBlock b ? b.vraag(s) : 0;
        }

        @Override
        public void vadsStroom(boolean aan) {
            zetStroom(aan);
        }
    }
}
