package nl.juiced.guhs.feature.vksurvival;

import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.InterpolationHandler;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/**
 * The cage of a Vadslift ({@link LiftBlock}): a copper cage with a pink lamp that rides its shaft. Where it is follows from
 * three synced numbers (from, to, start tick), the same sum on the server and on every client, so it glides without
 * position packets. Players ride it (click to step in, sneak to step out); while it stands at a floor its rider looks up
 * or down to ride to the next floor. It is never saved (its motor puts it back).
 */
public class LiftkooiEntity extends Entity {
    private static final EntityDataAccessor<Float> VAN = SynchedEntityData.defineId(LiftkooiEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> NAAR = SynchedEntityData.defineId(LiftkooiEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> START = SynchedEntityData.defineId(LiftkooiEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<BlockPos> MOTOR = SynchedEntityData.defineId(LiftkooiEntity.class, EntityDataSerializers.BLOCK_POS);
    private static final DustParticleOptions ROZE = new DustParticleOptions(0xFF8CD2, 1.0f);

    /** Ticks it waits at a floor before a look up or down takes it on (so stepping in does not send it off at once). */
    private int wacht;
    private boolean onderweg;

    public LiftkooiEntity(EntityType<? extends LiftkooiEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.setNoGravity(true);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(VAN, 0f);
        builder.define(NAAR, 0f);
        builder.define(START, 0);
        builder.define(MOTOR, BlockPos.ZERO);
    }

    public BlockPos motor() {
        return entityData.get(MOTOR);
    }

    /** Puts a new cage on its motor's shaft at height y. */
    public void zetMotor(BlockPos motor, double y) {
        entityData.set(MOTOR, motor.immutable());
        entityData.set(VAN, (float) y);
        entityData.set(NAAR, (float) y);
        entityData.set(START, 0);
        setPos(motor.getX() + 0.5, y, motor.getZ() + 0.5);
        xo = xOld = getX();
        yo = yOld = y;
        zo = zOld = getZ();
    }

    private int duur() {
        return Math.max(1, Mth.ceil(Math.abs(entityData.get(NAAR) - entityData.get(VAN)) / VkGetallen.LIFT_SNEL));
    }

    /** The height at game time t. */
    double hoogte(long t) {
        float van = entityData.get(VAN), naar = entityData.get(NAAR);
        if (van == naar) {
            return naar;
        }
        double f = Mth.clamp((t - (long) entityData.get(START)) / (double) duur(), 0, 1);
        // a soft start and stop
        f = f * f * (3 - 2 * f);
        return van + (naar - van) * f;
    }

    /** Is it on its way? */
    public boolean rijdt() {
        return entityData.get(VAN) != entityData.get(NAAR) && level().getGameTime() < (long) entityData.get(START) + duur();
    }

    /** Sends it to the floor at height y (the caller checked the power and the shaft). */
    public void rijNaar(int y) {
        float nu = (float) getY();
        entityData.set(VAN, nu);
        entityData.set(NAAR, (float) y);
        entityData.set(START, (int) level().getGameTime());
        onderweg = true;
        level().playSound(null, blockPosition(), SoundEvents.PISTON_EXTEND, SoundSource.BLOCKS, 0.4f, 0.6f);
        if (level() instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.WHITE_SMOKE, getX(), getY() + 0.2, getZ(), 6, 0.3, 0.1, 0.3, 0.02);
        }
    }

    @Nullable
    private LiftBlock.Kern kern() {
        BlockPos m = motor();
        return level().isLoaded(m) && level().getBlockEntity(m) instanceof LiftBlock.Kern k ? k : null;
    }

    @Override
    public void tick() {
        super.tick();
        BlockPos m = motor();
        double y = hoogte(level().getGameTime());
        setPos(m.getX() + 0.5, y, m.getZ() + 0.5);
        if (!(level() instanceof ServerLevel server)) {
            return;
        }
        LiftBlock.Kern kern = kern();
        if (kern == null) {
            if (tickCount > 40) {
                ejectPassengers();
                discard();
            }
            return;
        }
        if (onderweg && !rijdt()) {
            onderweg = false;
            wacht = 15;
            kern.kooiOp(entityData.get(NAAR));
            server.playSound(null, blockPosition(), SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.BLOCKS, 0.8f, 1.6f);
            server.sendParticles(ParticleTypes.WHITE_SMOKE, getX(), getY() + 0.1, getZ(), 10, 0.35, 0.05, 0.35, 0.03);
            server.sendParticles(ROZE, getX(), getY() + 1.0, getZ(), 8, 0.3, 0.5, 0.3, 0);
            List<Integer> vloeren = kern.verdiepingen();
            int i = vloeren.indexOf((int) Math.round(getY()));
            for (Entity e : getPassengers()) {
                if (e instanceof ServerPlayer p) {
                    p.sendOverlayMessage(Component.translatable("guhs.vk.lift.aangekomen", i + 1, vloeren.size()));
                }
            }
        }
        if (onderweg || rijdt()) {
            return;
        }
        if (wacht > 0) {
            wacht--;
            return;
        }
        // standing at a floor: a rider looking up or down rides on
        for (Entity e : getPassengers()) {
            if (e instanceof ServerPlayer p && Math.abs(p.getXRot()) > 50) {
                ga(kern, p, p.getXRot() < 0);
                break;
            }
        }
    }

    /** One floor up or down for this rider. */
    private void ga(LiftBlock.Kern kern, ServerPlayer p, boolean omhoog) {
        wacht = 20;
        List<Integer> vloeren = kern.verdiepingen();
        int nu = (int) Math.round(getY());
        Integer doel = null;
        for (int v : vloeren) {
            if (omhoog ? v > nu && (doel == null || v < doel) : v < nu && (doel == null || v > doel)) {
                doel = v;
            }
        }
        if (doel == null) {
            p.sendOverlayMessage(Component.translatable(omhoog ? "guhs.vk.lift.bovenste" : "guhs.vk.lift.onderste"));
        } else if (!kern.heeftKracht()) {
            p.sendOverlayMessage(Component.translatable("guhs.vk.lift.stroom"));
        } else if (!kern.vrij(nu, doel)) {
            p.sendOverlayMessage(Component.translatable("guhs.vk.lift.dicht"));
        } else {
            rijNaar(doel);
        }
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand, Vec3 location) {
        if (hand != InteractionHand.MAIN_HAND || player.isPassenger() || isVehicle()) {
            return InteractionResult.PASS;
        }
        if (!level().isClientSide() && player instanceof ServerPlayer p) {
            if (rijdt()) {
                p.sendOverlayMessage(Component.translatable("guhs.vk.lift.bezig"));
            } else if (p.startRiding(this)) {
                wacht = 20;
                p.sendOverlayMessage(Component.translatable("guhs.vk.lift.instappen"));
            }
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        return passenger instanceof Player && getPassengers().isEmpty();
    }

    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity passenger, EntityDimensions dimensions, float scale) {
        return new Vec3(0, 0.05, 0);
    }

    /**
     * Out onto the landing: a free side of the shaft (two blocks of room), the one with a Liftknop beside it first; else it
     * stays where it stands.
     */
    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        BlockPos vloer = BlockPos.containing(getX(), getY() + 0.1, getZ());
        Direction beste = null;
        boolean metKnop = false;
        for (Direction d : Direction.Plane.HORIZONTAL) {
            BlockPos naast = vloer.relative(d);
            if (!LiftBlock.schacht(level(), naast) || !LiftBlock.schacht(level(), naast.above())) {
                continue;
            }
            // the button hangs beside the shaft next to this side, or in the doorway itself
            BlockPos hoog = vloer.above();
            boolean knop = level().getBlockState(hoog.relative(d.getClockWise())).getBlock() instanceof LiftknopBlock
                    || level().getBlockState(hoog.relative(d.getCounterClockWise())).getBlock() instanceof LiftknopBlock
                    || level().getBlockState(naast.above()).getBlock() instanceof LiftknopBlock;
            if (beste == null || (knop && !metKnop)) {
                beste = d;
                metKnop = knop;
            }
        }
        if (beste == null) {
            return new Vec3(getX(), getY() + 0.05, getZ());
        }
        return new Vec3(vloer.getX() + 0.5 + beste.getStepX() * 0.9, vloer.getY() + 0.02, vloer.getZ() + 0.5 + beste.getStepZ() * 0.9);
    }

    // --- an entity that is only a ride ---------------------------------------------------------------------------------------

    private final InterpolationHandler interpolation = new InterpolationHandler(this, 0) {
        @Override
        public void interpolateTo(Vec3 position, float yRot, float xRot) {
            // (its height is worked out on this side too)
        }
    };

    @Override
    public InterpolationHandler getInterpolation() {
        return interpolation;
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        return false;
    }

    @Override
    public boolean isPickable() {
        return !isRemoved();
    }

    @Override
    public boolean canBeCollidedWith(@Nullable Entity other) {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
    }
}
