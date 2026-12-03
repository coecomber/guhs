package nl.juiced.guhs.feature.vadsrijk.zone10.raid;

import javax.annotation.Nullable;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/**
 * Zone 10 raid: a moving press of De Grote Pers (BOUWPLAN10 8.3: moving things are drawn, the real blocks stand still): a Duim (a thick iron
 * thumb with a thumbprint underneath) or the plate of De Grote Pers over the last arena. Only its height changes ({@link #naar}: the server
 * moves it, the client draws it from its size; {@code client.Z10RaidClient}). Never saved, never hit.
 */
public class Pers extends Entity {
    public static final int DUIM = 0, PLAAT = 1;
    private static final EntityDataAccessor<Float> BREED = SynchedEntityData.defineId(Pers.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DIEP = SynchedEntityData.defineId(Pers.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DIK = SynchedEntityData.defineId(Pers.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> LOOK = SynchedEntityData.defineId(Pers.class, EntityDataSerializers.INT);
    /** Server: the height it moves to, and how fast (blocks per tick). */
    private double doelY, vaart;

    public Pers(EntityType<? extends Pers> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    /** A press with its underside at v (x/z = the middle). */
    @Nullable
    static Pers zet(ServerLevel sl, Vec3 v, float breed, float diep, float dik, int look) {
        Pers p = Z10RaidRegistry.PERS.get().create(sl, EntitySpawnReason.MOB_SUMMONED);
        if (p == null) {
            return null;
        }
        p.entityData.set(BREED, breed);
        p.entityData.set(DIEP, diep);
        p.entityData.set(DIK, dik);
        p.entityData.set(LOOK, look);
        p.snapTo(v.x, v.y, v.z, 0, 0);
        p.doelY = v.y;
        sl.addFreshEntity(p);
        return p;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        b.define(BREED, 4f);
        b.define(DIEP, 4f);
        b.define(DIK, 3f);
        b.define(LOOK, DUIM);
    }

    public float breed() {
        return entityData.get(BREED);
    }

    public float diep() {
        return entityData.get(DIEP);
    }

    public float dik() {
        return entityData.get(DIK);
    }

    public int look() {
        return entityData.get(LOOK);
    }

    /** Moves the underside to height y at this speed (blocks per tick; 0 = at once). */
    void naar(double y, double snel) {
        doelY = y;
        vaart = snel;
        if (snel <= 0) {
            setPos(getX(), y, getZ());
        }
    }

    double onderkant() {
        return getY();
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            return;
        }
        double d = doelY - getY();
        if (Math.abs(d) > 1e-3 && vaart > 0) {
            setPos(getX(), getY() + Math.signum(d) * Math.min(Math.abs(d), vaart), getZ());
        }
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double d) {
        return d < 160 * 160;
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
}
