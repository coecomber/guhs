package nl.juiced.guhs.feature.vadsrijk.zone8.raid;

import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.util.GeckoLibUtil;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.InterpolationHandler;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/**
 * Z8-RAID: one piece of the scenery that runs past the castle (tree, bush, hay, stall, tent, fence, ruts, a fleeing guh). Both sides
 * work out the same place from the synced numbers (start x + speed x time, round and round over {@link #LENGTE} blocks), so nothing is
 * sent while it runs; only a new speed is ({@link #zet}). Hay and stalls on the lane are in the way ({@link #hindernis}).
 */
public class RaidDecor extends Entity implements GeoEntity {
    public static final int LENGTE = 176;
    public static final String[] SOORTEN = {"boom", "struik", "hooi", "kraam", "tent", "hek", "spoor", "guh"};
    private static final EntityDataAccessor<Integer> SOORT = SynchedEntityData.defineId(RaidDecor.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> BASIS = SynchedEntityData.defineId(RaidDecor.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> VAART = SynchedEntityData.defineId(RaidDecor.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Long> SINDS = SynchedEntityData.defineId(RaidDecor.class, EntityDataSerializers.LONG);
    /** The x of the middle of the run, the fixed y and z. */
    private static final EntityDataAccessor<Float> MX = SynchedEntityData.defineId(RaidDecor.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> VY = SynchedEntityData.defineId(RaidDecor.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> VZ = SynchedEntityData.defineId(RaidDecor.class, EntityDataSerializers.FLOAT);
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    public RaidDecor(EntityType<? extends RaidDecor> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        b.define(SOORT, 0);
        b.define(BASIS, 0f);
        b.define(VAART, 0f);
        b.define(SINDS, 0L);
        b.define(MX, 0f);
        b.define(VY, 0f);
        b.define(VZ, 0f);
    }

    void stel(int soort, Vec3 midden, float basis, float vaart) {
        entityData.set(SOORT, soort);
        entityData.set(MX, (float) midden.x);
        entityData.set(VY, (float) midden.y);
        entityData.set(VZ, (float) midden.z);
        entityData.set(BASIS, basis);
        entityData.set(VAART, vaart);
        entityData.set(SINDS, level().getGameTime());
        setPos(plek(0), midden.y, midden.z);
        setOldPosAndRot();
    }

    /** Another speed from now on (the place stays where it is). */
    void zet(float vaart) {
        float nu = afgelegd();
        entityData.set(BASIS, nu);
        entityData.set(SINDS, level().getGameTime());
        entityData.set(VAART, vaart);
    }

    public int soort() {
        return Math.max(0, Math.min(SOORTEN.length - 1, entityData.get(SOORT)));
    }

    public boolean hindernis() {
        return soort() == 2 || soort() == 3;
    }

    private float afgelegd() {
        float d = entityData.get(BASIS) + entityData.get(VAART) * (level().getGameTime() - entityData.get(SINDS));
        return d - (float) Math.floor(d / LENGTE) * LENGTE;
    }

    /** x now (runs from -LENGTE/2 to +LENGTE/2 round the middle: to the east, the castle drives west). */
    private double plek(int extra) {
        return entityData.get(MX) - LENGTE / 2.0 + afgelegd() + extra;
    }

    @Override
    public void tick() {
        super.tick();
        double oud = getX();
        setOldPosAndRot();
        setPos(plek(0), entityData.get(VY), entityData.get(VZ));
        if (Math.abs(getX() - oud) > LENGTE / 2.0) {
            setOldPosAndRot();   // (round again: no streak across the field)
        }
        if (!level().isClientSide() && tickCount > 40 && tickCount % 20 == 0 && !Decorbaan.heeft(this)) {
            discard();
        }
    }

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
        return d < 176 * 176;
    }

    @Override
    public boolean isPickable() {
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
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput out) {
    }

    @Override
    protected void readAdditionalSaveData(ValueInput in) {
    }

    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle"), VLUCHT = RawAnimation.begin().thenLoop("vlucht");

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<RaidDecor>("lus", 2, state -> state.setAndContinue(soort() == 7 ? VLUCHT : IDLE)));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
