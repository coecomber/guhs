package nl.juiced.guhs.feature.vadsrijk.zone10.kerker;

import javax.annotation.Nullable;

import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.util.GeckoLibUtil;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.InterpolationHandler;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/**
 * What a rider sits in on one of the mine's rides ({@link MijnBanen}): the big lorrie, the bucket, the liftkooi. One seat per rider, all
 * with the same start time and a sideways offset, so a group sits side by side; only seat 0 draws the vehicle ("iedereen in een grote
 * lorrie"). Both sides compute the same spot from the start time (like zone 8's BaanZitje). At the end the server puts the rider down
 * ({@link DiepeMijn#aangekomen}). Never saved; not hurtable; sneaking off halfway is not possible.
 */
public class MijnRit extends Entity implements GeoEntity {
    private static final EntityDataAccessor<Integer> DATA_BAAN = SynchedEntityData.defineId(MijnRit.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Long> DATA_START = SynchedEntityData.defineId(MijnRit.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Float> DATA_ZIJ = SynchedEntityData.defineId(MijnRit.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> DATA_TOON = SynchedEntityData.defineId(MijnRit.class, EntityDataSerializers.BOOLEAN);
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    /** (server) the rider may get off now (arrived, logged out). */
    boolean uit;
    private int leeg;

    public MijnRit(EntityType<? extends MijnRit> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        b.define(DATA_BAAN, 0);
        b.define(DATA_START, 0L);
        b.define(DATA_ZIJ, 0f);
        b.define(DATA_TOON, true);
    }

    /** The ride, when it starts, how far beside the track this seat is, and whether it draws the vehicle. */
    public void zet(int baan, long start, float zij, boolean toon) {
        entityData.set(DATA_BAAN, baan);
        entityData.set(DATA_START, start);
        entityData.set(DATA_ZIJ, zij);
        entityData.set(DATA_TOON, toon);
        volg(0);
        setOldPosAndRot();
    }

    public int baan() {
        return entityData.get(DATA_BAAN);
    }

    public boolean toon() {
        return entityData.get(DATA_TOON);
    }

    public float tijd(float partial) {
        return (level().getGameTime() - entityData.get(DATA_START) + partial) / 20f;
    }

    public double weg(float partial) {
        return MijnBanen.afstand(baan(), tijd(partial));
    }

    public boolean klaar() {
        return tijd(0) >= MijnBanen.duur(baan()) + 0.3f;
    }

    /** The seat's spot in the world. */
    public Vec3 plek(float partial) {
        MijnBanen.Baan b = MijnBanen.baan(baan());
        double s = weg(partial);
        Vec3 v = b.op(s), d = b.richting(s);
        float zij = entityData.get(DATA_ZIJ);
        Vec3 n = Math.abs(d.y) > 0.9 ? new Vec3(1, 0, 0) : new Vec3(-d.z, 0, d.x).normalize();
        return v.add(n.scale(zij));
    }

    private void volg(float partial) {
        Vec3 p = plek(partial);
        setPos(p.x, p.y, p.z);
        Vec3 d = MijnBanen.baan(baan()).richting(weg(partial));
        if (Math.abs(d.y) < 0.9) {
            setYRot((float) Math.toDegrees(Math.atan2(-d.x, d.z)));
        }
    }

    @Override
    public void tick() {
        super.tick();
        setOldPosAndRot();
        volg(0);
        if (level().isClientSide()) {
            if (baan() == MijnBanen.TRECHTER && tickCount % 4 == 0 && tijd(0) > 0 && !klaar() && toon()) {
                level().addParticle(ParticleTypes.CRIT, getX(), getY() + 0.1, getZ(), 0, 0.05, 0);
            }
            return;
        }
        if (getPassengers().isEmpty()) {
            if (++leeg > 20) {
                discard();
            }
            return;
        }
        leeg = 0;
        if (tickCount % 16 == 0 && tijd(0) > 0 && !klaar() && toon()) {
            level().playSound(null, getX(), getY(), getZ(), baan() == MijnBanen.TRECHTER ? SoundEvents.MINECART_RIDING : SoundEvents.CHAIN_STEP, SoundSource.AMBIENT,
                    0.5f, baan() == MijnBanen.KOOI ? 0.7f : 1.1f);
        }
        if (klaar()) {
            for (Entity e : getPassengers()) {
                if (e instanceof ServerPlayer p) {
                    uit = true;
                    DiepeMijn.aangekomen(p, this);
                }
            }
            discard();
        }
    }

    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity passenger, EntityDimensions dimensions, float scale) {
        return new Vec3(0, baan() == MijnBanen.TRECHTER ? 0.35 : 0.1, 0);
    }

    /** The client ignores the server's position packets: it runs the ride itself. */
    private final InterpolationHandler eigen = new InterpolationHandler(this, 0) {
        @Override
        public void interpolateTo(Vec3 position, float yRot, float xRot) {
            if (tickCount < 2) {
                setPos(position);
                setYRot(yRot);
            }
        }
    };

    @Override
    public InterpolationHandler getInterpolation() {
        return eigen;
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double d) {
        return d < 128 * 128;
    }

    @Override
    public boolean isPickable() {
        return false;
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
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        return false;
    }

    @Override
    public boolean ignoreExplosion(Explosion explosion) {
        return true;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(ValueInput in) {
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput out) {
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        RawAnimation idle = RawAnimation.begin().thenLoop("idle");
        controllers.add(new AnimationController<>("idle", 3, state -> state.setAndContinue(idle)));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
