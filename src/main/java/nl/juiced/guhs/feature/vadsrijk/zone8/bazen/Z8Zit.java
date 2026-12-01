package nl.juiced.guhs.feature.vadsrijk.zone8.bazen;

import javax.annotation.Nullable;

import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/** An invisible seat of zone 8 (the Reus's toe and knee, the chairs of the Round Table). Never saved; gone once you get up. */
public class Z8Zit extends Entity {
    /** Where you stand after getting up. */
    @Nullable
    private Vec3 opstaan;
    /** The seat belongs to this entity: gone with it. */
    @Nullable
    private Entity van;

    public Z8Zit(EntityType<?> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        setNoGravity(true);
    }

    /** Sits this player down at {@code v} (the seat height: the cushion), looking along yaw; null when it did not work. */
    @Nullable
    public static Z8Zit zit(ServerLevel sl, ServerPlayer p, Vec3 v, float yaw, @Nullable Vec3 opstaan, @Nullable Entity van) {
        if (p.isPassenger() || p.isSpectator()) {
            return null;
        }
        Z8Zit z = new Z8Zit(Z8BazenRegistry.ZITPLEK.get(), sl);
        z.snapTo(v.x, v.y, v.z, yaw, 0);
        z.opstaan = opstaan;
        z.van = van;
        if (!sl.addFreshEntity(z)) {
            return null;
        }
        if (!p.startRiding(z, true, true)) {
            z.discard();
            return null;
        }
        return z;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
    }

    @Override
    public boolean hurtServer(ServerLevel level, net.minecraft.world.damagesource.DamageSource source, float amount) {
        return false;
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide() && (!isVehicle() || van != null && van.isRemoved())) {
            ejectPassengers();
            discard();
        }
    }

    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity passenger, EntityDimensions dimensions, float partialTick) {
        return Vec3.ZERO;
    }

    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        return opstaan != null ? opstaan : new Vec3(getX(), getY() + 0.5, getZ());
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(ValueInput tag) {
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput tag) {
    }
}
