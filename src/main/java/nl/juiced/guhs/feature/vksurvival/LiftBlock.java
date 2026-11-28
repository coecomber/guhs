package nl.juiced.guhs.feature.vksurvival;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import javax.annotation.Nullable;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * 1.11 survival T2 (Ronde 6/10): the Vadslift. The motor ({@code vk_vadslift}, {@link VkGetallen#VADSLIFT} VK) stands at the
 * bottom of a 1 x 1 shaft of air; its cage ({@link LiftkooiEntity}) rides up and down that shaft. A floor is every height
 * where a Liftknop ({@link LiftknopBlock}) sits next to the shaft: the cage stops with its floor one block below the button
 * (put the button at chest height beside the door), and the lowest floor is always right on the motor.
 * <p>
 * Call the cage with a Liftknop; step in (click the cage); look up or down to ride to the next floor; sneak to step out. The
 * cage is never saved: the motor keeps its height and puts it back when the chunk loads. The floors are found by walking
 * the shaft once per call (at most {@link VkGetallen#SCHACHT_MAX} blocks, four lookups each), never per tick.
 */
public class LiftBlock extends VkKnoopBlock {
    public static final MapCodec<LiftBlock> CODEC = simpleCodec(LiftBlock::new);

    public LiftBlock(Properties p) {
        super(p);
        registerDefaultState(stateDefinition.any().setValue(AAN, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AAN);
    }

    /** Every face but the top (that is the shaft). */
    @Override
    public boolean verbindt(BlockState state, Direction kant) {
        return kant != Direction.UP;
    }

    @Override
    public int vraag(BlockState state) {
        return VkGetallen.VADSLIFT;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new Kern(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, VkFeature.LIFT_BE.get(), (l, pos, s, be) -> be.tik((ServerLevel) l));
    }

    /** Is this spot part of the shaft (nothing a cage or player bumps into)? */
    static boolean schacht(Level level, BlockPos p) {
        BlockState s = level.getBlockState(p);
        return !s.blocksMotion() && !(s.getBlock() instanceof LiftBlock);
    }

    /** The motor's knoop: the cage and the floors. */
    public static class Kern extends VkKern.Verbruik {
        @Nullable
        private UUID kooi;
        private double kooiY = Double.NaN;

        public Kern(BlockPos pos, BlockState state) {
            super(VkFeature.LIFT_BE.get(), pos, state);
        }

        /** The heights the cage stops at (its floor), lowest first: right on the motor, then one below every Liftknop. */
        public List<Integer> verdiepingen() {
            List<Integer> uit = new ArrayList<>();
            if (level == null) {
                return uit;
            }
            int onder = worldPosition.getY() + 1;
            uit.add(onder);
            BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
            for (int y = onder; y <= worldPosition.getY() + VkGetallen.SCHACHT_MAX; y++) {
                p.set(worldPosition.getX(), y, worldPosition.getZ());
                if (!level.isLoaded(p) || !schacht(level, p)) {
                    break;
                }
                for (Direction d : Direction.Plane.HORIZONTAL) {
                    if (level.getBlockState(p.relative(d)).getBlock() instanceof LiftknopBlock) {
                        int vloer = y - 1;
                        if (vloer > onder && !uit.contains(vloer)) {
                            uit.add(vloer);
                        }
                    }
                }
            }
            return uit;
        }

        /** Is the shaft free for the cage (two blocks high) from floor van to floor naar? */
        boolean vrij(int van, int naar) {
            if (level == null) {
                return false;
            }
            BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
            for (int y = Math.min(van, naar); y <= Math.max(van, naar) + 1; y++) {
                p.set(worldPosition.getX(), y, worldPosition.getZ());
                if (!schacht(level, p)) {
                    return false;
                }
            }
            return true;
        }

        /** The cage of this lift (spawned when it is missing). */
        @Nullable
        public LiftkooiEntity kooi() {
            if (!(level instanceof ServerLevel server)) {
                return null;
            }
            if (kooi != null && server.getEntity(kooi) instanceof LiftkooiEntity k && k.isAlive()) {
                return k;
            }
            LiftkooiEntity k = VkFeature.LIFTKOOI.get().create(server, EntitySpawnReason.TRIGGERED);
            if (k == null) {
                return null;
            }
            double y = Double.isNaN(kooiY) ? worldPosition.getY() + 1 : kooiY;
            k.zetMotor(worldPosition, y);
            server.addFreshEntity(k);
            kooi = k.getUUID();
            setChanged();
            return k;
        }

        /** The cage reached a floor (remembered for after a restart). */
        void kooiOp(double y) {
            if (y != kooiY) {
                kooiY = y;
                setChanged();
            }
        }

        /**
         * A Liftknop called the cage to this floor (code and tests). Returns what the player reads: komt (it is coming), hier
         * (it is here already), stroom (no vadskracht), dicht (something blocks the shaft), bezig (it is on its way).
         */
        public String roep(int vloer) {
            LiftkooiEntity k = kooi();
            if (k == null) {
                return "dicht";
            }
            if (k.rijdt()) {
                return "bezig";
            }
            int nu = (int) Math.round(k.getY());
            if (nu == vloer) {
                return "hier";
            }
            if (!heeftKracht()) {
                return "stroom";
            }
            if (!vrij(nu, vloer)) {
                return "dicht";
            }
            k.rijNaar(vloer);
            return "komt";
        }

        void tik(ServerLevel level) {
            if (Math.floorMod(level.getGameTime() + worldPosition.hashCode(), 20) == 0) {
                kooi();
            }
        }

        /** Broken: the cage goes with it (its riders get off where they are). */
        @Override
        public void preRemoveSideEffects(BlockPos pos, BlockState state) {
            super.preRemoveSideEffects(pos, state);
            if (level instanceof ServerLevel server && kooi != null && server.getEntity(kooi) instanceof Entity k) {
                k.ejectPassengers();
                k.discard();
            }
        }

        @Override
        protected void loadAdditional(ValueInput in) {
            super.loadAdditional(in);
            kooiY = in.getDoubleOr("KooiY", Double.NaN);
            kooi = in.read("Kooi", UUIDUtil.CODEC).orElse(null);
        }

        @Override
        protected void saveAdditional(ValueOutput uit) {
            super.saveAdditional(uit);
            if (!Double.isNaN(kooiY)) {
                uit.putDouble("KooiY", kooiY);
            }
            if (kooi != null) {
                uit.store("Kooi", UUIDUtil.CODEC, kooi);
            }
        }

        @Override
        public void vadsRegels(java.util.function.Consumer<Component> regels) {
            regels.accept(Component.translatable("guhs.vk.lift.verdiepingen", verdiepingen().size()));
        }
    }
}
