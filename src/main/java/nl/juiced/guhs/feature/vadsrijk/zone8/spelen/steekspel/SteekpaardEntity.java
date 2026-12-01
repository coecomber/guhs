package nl.juiced.guhs.feature.vadsrijk.zone8.spelen.steekspel;

import javax.annotation.Nullable;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.InterpolationHandler;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.economie.RijdierEntity;
import nl.juiced.guhs.feature.vadsrijk.economie.RijdierSoort;
import nl.juiced.guhs.feature.vadsrijk.zone8.rijdieren.lijn.Vastzittend;

/**
 * Zone 8, the joust: a horse in the lists (vr_z8_steekpaard), with the look of its rider's Ridderpaard. Nobody steers it: its place is a
 * pure function of the run's start time ({@link SteekRit#afstand}), so both sides compute the same spot, without position packets and
 * without ever getting stuck. It also carries what the rider shows: lance direction and shield. Never saved, never hurt.
 */
public class SteekpaardEntity extends RijdierEntity implements Vastzittend {
    private static final EntityDataAccessor<Long> DATA_START = SynchedEntityData.defineId(SteekpaardEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<org.joml.Vector3fc> DATA_VAN = SynchedEntityData.defineId(SteekpaardEntity.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<net.minecraft.core.BlockPos> DATA_BLOK = SynchedEntityData.defineId(SteekpaardEntity.class, EntityDataSerializers.BLOCK_POS);
    private static final EntityDataAccessor<Float> DATA_YAW = SynchedEntityData.defineId(SteekpaardEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Byte> DATA_SCHILD = SynchedEntityData.defineId(SteekpaardEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Float> DATA_LANS_YAW = SynchedEntityData.defineId(SteekpaardEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_LANS_PITCH = SynchedEntityData.defineId(SteekpaardEntity.class, EntityDataSerializers.FLOAT);

    /** Server: the rider may come off now (a fall, the end). */
    public boolean uit;
    /** Server: a match made this horse (one that came back from disk with its rider goes at once). */
    public boolean vanPotje;
    /** Server: its match. Several matches may use the lists at once: who rides sees only his own. */
    @Nullable
    SteekPotje potje;
    private int leeg;
    /** Client: the eased shield height and lance. */
    public float schildZicht = 1, schildZichtO = 1, lansYaw, lansYawO, lansPitch, lansPitchO;

    public SteekpaardEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        setNoGravity(true);
        setNoAi(true);
        this.noPhysics = true;
    }

    @Override
    public RijdierSoort soort() {
        return RijdierSoort.RIDDERPAARD;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(DATA_START, -1L);
        b.define(DATA_VAN, new org.joml.Vector3f());
        b.define(DATA_BLOK, net.minecraft.core.BlockPos.ZERO);
        b.define(DATA_YAW, 0f);
        b.define(DATA_SCHILD, (byte) SteekRit.MIDDEN);
        b.define(DATA_LANS_YAW, 0f);
        b.define(DATA_LANS_PITCH, -25f);
    }

    boolean zichtbaarVoor(net.minecraft.server.level.ServerPlayer p) {
        return !(nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.Z8SpelKern.potje(p) instanceof SteekPotje m) || m == potje;
    }

    @Override
    public boolean broadcastToPlayer(net.minecraft.server.level.ServerPlayer p) {
        return super.broadcastToPlayer(p) && zichtbaarVoor(p);
    }

    // ---- server --------------------------------------------------------------------------------------------------------------------

    /** Stands at the start of a run, waiting. */
    public void opstellen(Vec3 van, Vec3 heen) {
        entityData.set(DATA_START, -1L);
        net.minecraft.core.BlockPos blok = net.minecraft.core.BlockPos.containing(van);
        entityData.set(DATA_BLOK, blok);
        entityData.set(DATA_VAN, new org.joml.Vector3f((float) (van.x - blok.getX()), (float) (van.y - blok.getY()), (float) (van.z - blok.getZ())));
        entityData.set(DATA_YAW, SteekVeld.yaw(heen));
        volg();
    }

    /** The run starts at this game time. */
    public void rij(long start) {
        entityData.set(DATA_START, start);
    }

    public void zetSchild(int s) {
        if (entityData.get(DATA_SCHILD) != s) {
            entityData.set(DATA_SCHILD, (byte) s);
        }
    }

    /** The lance's direction, relative to the horse (degrees). */
    public void zetLans(float yaw, float pitch) {
        entityData.set(DATA_LANS_YAW, yaw);
        entityData.set(DATA_LANS_PITCH, pitch);
    }

    // ---- both sides ----------------------------------------------------------------------------------------------------------------

    public int schild() {
        return entityData.get(DATA_SCHILD);
    }

    public float lansDoelYaw() {
        return entityData.get(DATA_LANS_YAW);
    }

    public float lansDoelPitch() {
        return entityData.get(DATA_LANS_PITCH);
    }

    /** Ticks into the run (-1 = waiting). */
    public double rittik() {
        long s = entityData.get(DATA_START);
        return s < 0 ? -1 : level().getGameTime() - s;
    }

    private void volg() {
        org.joml.Vector3fc v = entityData.get(DATA_VAN);
        net.minecraft.core.BlockPos blok = entityData.get(DATA_BLOK);
        if (blok.equals(net.minecraft.core.BlockPos.ZERO)) {
            return;   // (not set up yet)
        }
        float yaw = entityData.get(DATA_YAW);
        double t = rittik(), d = t < 0 ? 0 : SteekRit.afstand(t);
        Vec3 heen = Vec3.directionFromRotation(0, yaw);
        setPos(blok.getX() + v.x() + heen.x * d, blok.getY() + v.y(), blok.getZ() + v.z() + heen.z * d);
        setYRot(yaw);
        this.yBodyRot = yaw;
        this.yHeadRot = yaw;
    }

    @Override
    public void tick() {
        super.tick();
        volg();
        if (level().isClientSide()) {
            schildZichtO = schildZicht;
            lansYawO = lansYaw;
            lansPitchO = lansPitch;
            schildZicht += (schild() - schildZicht) * 0.35f;
            lansYaw += Mth.wrapDegrees(lansDoelYaw() - lansYaw) * 0.4f;
            lansPitch += (lansDoelPitch() - lansPitch) * 0.4f;
            double t = rittik();
            if (t > 4 && t < SteekRit.DUUR - 6 && random.nextInt(2) == 0) {
                Vec3 a = Vec3.directionFromRotation(0, getYRot()).scale(-0.8);
                level().addParticle(net.minecraft.core.particles.ParticleTypes.POOF, getX() + a.x + (random.nextDouble() - 0.5), getY() + 0.1,
                        getZ() + a.z + (random.nextDouble() - 0.5), 0, 0.02, 0);
            }
            return;
        }
        if (!vanPotje) {
            if (tickCount > 2) {
                uit = true;
                ejectPassengers();
                discard();
            }
        } else if (getPassengers().isEmpty()) {
            if (++leeg > 400) {
                discard();   // (its match is gone: never stays behind)
            }
        } else {
            leeg = 0;
        }
    }

    private final InterpolationHandler negeer = new InterpolationHandler(this) {
        @Override
        public void interpolateTo(Vec3 position, float yRot, float xRot) {
        }
    };

    @Override
    public InterpolationHandler getInterpolation() {
        return negeer;
    }

    @Override
    public boolean magAf() {
        return uit;
    }

    @Override
    protected boolean opSpoor() {
        return true;
    }

    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity passenger, EntityDimensions dimensions, float partialTick) {
        Vec3 v = super.getPassengerAttachmentPoint(passenger, dimensions, partialTick);
        return passenger instanceof Player ? v : v.add(0, -0.1, 0);   // (a guh lies on the saddle)
    }

    @Override
    protected void positionRider(Entity passenger, MoveFunction callback) {
        super.positionRider(passenger, callback);
        if (!(passenger instanceof Player) && passenger instanceof LivingEntity l) {
            l.setYRot(getYRot());
            l.setYHeadRot(getYRot());
            l.setYBodyRot(getYRot());
        }
    }

    @Override
    public LivingEntity getControllingPassenger() {
        return null;
    }

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        return getPassengers().isEmpty();
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        return InteractionResult.PASS;
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        return false;
    }

    @Override
    public boolean isInvulnerableTo(ServerLevel level, DamageSource source) {
        return true;
    }

    @Override
    public boolean canBeCollidedWith(@Nullable Entity other) {
        return false;
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean isAttackable() {
        return false;
    }

    @Override
    public void checkDespawn() {
    }

    /** (not "noSave" on the type: vanilla refuses to mount an entity type that cannot be saved) */
    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double d) {
        return d < 160 * 160;
    }
}
