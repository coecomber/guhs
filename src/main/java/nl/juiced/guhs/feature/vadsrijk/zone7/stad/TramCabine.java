package nl.juiced.guhs.feature.vadsrijk.zone7.stad;

import javax.annotation.Nullable;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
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
 * Z7-STAD: one cabin of the zweeftram with a rider, hanging under the ring cable (r {@link Tram#R}, cable y {@link Tram#KABEL_Y}).
 * It runs a fixed trip: from an angle over an arc (signed, radians) with a speed, starting at a game time; both sides compute the
 * same place from the synced numbers (smooth start and stop), so the rider glides without position packets. At the end the
 * server sets the rider down at the stop ({@link Tram#aangekomen}) and the cabin is gone. Never saved; not hurtable.
 */
public class TramCabine extends Entity {
    private static final EntityDataAccessor<Float> DATA_HOEK = SynchedEntityData.defineId(TramCabine.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_BOOG = SynchedEntityData.defineId(TramCabine.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_V = SynchedEntityData.defineId(TramCabine.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Long> DATA_START = SynchedEntityData.defineId(TramCabine.class, EntityDataSerializers.LONG);
    /** Seconds to speed up and to slow down. */
    static final float AANLOOP = 2.5f;

    /** (server) where the rider gets out, and whether this is the first round trip. */
    @Nullable
    String naarHalte;
    boolean rondrit;
    /** (server) the rider may get off now (arrived, logging out). */
    boolean uit;
    private int leeg;

    public TramCabine(EntityType<? extends TramCabine> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        b.define(DATA_HOEK, 0f);
        b.define(DATA_BOOG, 0f);
        b.define(DATA_V, 14f);
        b.define(DATA_START, 0L);
    }

    void zetRit(float hoek, float boog, float v, long start) {
        entityData.set(DATA_HOEK, hoek);
        entityData.set(DATA_BOOG, boog);
        entityData.set(DATA_V, v);
        entityData.set(DATA_START, start);
        volg(0);
        setOldPosAndRot();
    }

    /** Length of the trip (blocks) and its duration (s). */
    float lengte() {
        return Math.abs(entityData.get(DATA_BOOG)) * Tram.R;
    }

    float duur() {
        return duur(lengte(), entityData.get(DATA_V));
    }

    static float duur(float l, float v) {
        float a = Math.min(AANLOOP, l / Math.max(1, v));
        return l / Math.max(1, v) + a;
    }

    /** The distance travelled after t seconds (trapezoid speed: speed up, cruise, slow down). */
    static float afstand(float l, float v, float t) {
        float a = Math.min(AANLOOP, l / Math.max(1, v));
        float duur = l / Math.max(1, v) + a;
        if (t <= 0) {
            return 0;
        }
        if (t >= duur) {
            return l;
        }
        float acc = v / Math.max(0.01f, a);
        if (t < a) {
            return 0.5f * acc * t * t;
        }
        if (t > duur - a) {
            float r = duur - t;
            return l - 0.5f * acc * r * r;
        }
        return 0.5f * v * a + v * (t - a);
    }

    /** Seconds since the start (both sides). */
    public float tijd(float partial) {
        return (level().getGameTime() - entityData.get(DATA_START) + partial) / 20f;
    }

    /** The angle on the ring now (radians). */
    public float hoek(float partial) {
        float boog = entityData.get(DATA_BOOG);
        float d = afstand(lengte(), entityData.get(DATA_V), tijd(partial));
        return entityData.get(DATA_HOEK) + Math.signum(boog) * d / Tram.R;
    }

    /** Is the cabin moving (for the renderer: the wheels on the cable)? */
    public boolean rijdt() {
        float t = tijd(0);
        return t > 0 && t < duur();
    }

    public float richting() {
        return Math.signum(entityData.get(DATA_BOOG));
    }

    private void volg(float partial) {
        float a = hoek(partial);
        Vec3 p = Tram.opRing(a);
        setPos(p.x, p.y, p.z);
        // facing the way it goes: the tangent of the ring
        float yaw = (float) Math.toDegrees(a) + (richting() >= 0 ? 0 : 180);
        setYRot(yaw);
    }

    @Override
    public void tick() {
        super.tick();
        setOldPosAndRot();
        volg(0);
        if (level().isClientSide()) {
            if (rijdt() && tickCount % 6 == 0) {
                level().addParticle(ParticleTypes.ELECTRIC_SPARK, getX(), Tram.KABEL_Y + 0.2, getZ(), 0, 0, 0);
            }
            return;
        }
        if (getPassengers().isEmpty()) {
            if (++leeg > 40) {
                discard();
            }
            return;
        }
        leeg = 0;
        if (tickCount % 30 == 0 && rijdt()) {
            level().playSound(null, getX(), getY(), getZ(), SoundEvents.MINECART_INSIDE, SoundSource.AMBIENT, 0.25f, 1.4f);
        }
        if (tijd(0) >= duur() + 0.6f) {
            for (Entity e : getPassengers()) {
                if (e instanceof ServerPlayer p) {
                    Tram.aangekomen(p, this);
                }
            }
            discard();
        }
    }

    /** The rider sits on the cabin's bench. */
    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity passenger, EntityDimensions dimensions, float scale) {
        return new Vec3(0, 0.15, 0);
    }

    /** The client ignores the server's position packets: it runs the trip itself. */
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
        return d < 192 * 192;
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

    /** (renderer) a smoothed angle. */
    public static float lerpHoek(TramCabine c, float partial) {
        return c.hoek(partial);
    }

    static float wrap(float a) {
        return Mth.wrapDegrees(a);
    }
}
