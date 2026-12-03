package nl.juiced.guhs.feature.vadsrijk.zone10.raid;

import java.util.UUID;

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
 * Zone 10 raid: a big cushion of Knus that lies where it was put (SPELEN10 5: Drukduim and his presses can't pick anything up). Half a block
 * high and solid: you can stand on it (a half step). It takes a blow: {@link #plet} flattens it (it protected up to two players), then it is gone.
 * Never saved.
 */
public class Kussen extends Entity {
    private static final EntityDataAccessor<Boolean> PLAT = SynchedEntityData.defineId(Kussen.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> KLEUR = SynchedEntityData.defineId(Kussen.class, EntityDataSerializers.INT);
    @Nullable
    UUID van;
    int halte;
    long gelegd;
    private int platT = -1;

    public Kussen(EntityType<? extends Kussen> type, Level level) {
        super(type, level);
        setNoGravity(false);
    }

    @Nullable
    static Kussen zet(ServerLevel sl, Vec3 v, @Nullable UUID van, int halte) {
        Kussen k = Z10RaidRegistry.KUSSEN.get().create(sl, EntitySpawnReason.MOB_SUMMONED);
        if (k == null) {
            return null;
        }
        k.van = van;
        k.halte = halte;
        k.gelegd = sl.getGameTime();
        k.entityData.set(KLEUR, van == null ? 0 : Math.floorMod(van.hashCode(), 4));
        k.snapTo(v.x, v.y, v.z, sl.getRandom().nextFloat() * 360, 0);
        sl.addFreshEntity(k);
        return k;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        b.define(PLAT, false);
        b.define(KLEUR, 0);
    }

    public boolean plat() {
        return entityData.get(PLAT);
    }

    /** Which of Knus' four patterns (pink, mint, honey, lilac). */
    public int kleur() {
        return entityData.get(KLEUR);
    }

    /** It took a blow: flat, and gone a second later. */
    void plet() {
        if (!plat()) {
            entityData.set(PLAT, true);
            platT = 30;
        }
    }

    boolean heel() {
        return !plat() && !isRemoved();
    }

    @Override
    public void tick() {
        super.tick();
        if (!isNoGravity()) {
            setDeltaMovement(getDeltaMovement().add(0, -0.08, 0).multiply(0.6, 0.98, 0.6));
            move(net.minecraft.world.entity.MoverType.SELF, getDeltaMovement());
            if (onGround()) {
                setDeltaMovement(Vec3.ZERO);
            }
        }
        if (!level().isClientSide() && platT >= 0 && --platT <= 0) {
            discard();
        }
    }

    @Override
    public boolean canBeCollidedWith(@Nullable Entity other) {
        return heel();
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
    public boolean shouldRenderAtSqrDistance(double d) {
        return d < 96 * 96;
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
