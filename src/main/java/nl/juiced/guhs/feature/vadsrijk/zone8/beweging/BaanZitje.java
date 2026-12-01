package nl.juiced.guhs.feature.vadsrijk.zone8.beweging;

import javax.annotation.Nullable;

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
 * Z8-BEWEGING: what a rider sits in on a zone-8 track: a seat under the cable, an acorn cap on a slide, a crowned swan on the lake.
 * Like zone 7's tram cabin it runs a fixed trip ({@link Banen.Rit}) from a game time on; both sides compute the same place, so it
 * glides. At the end the server puts the rider down ({@link Z8Banen#aangekomen}) and it is gone. Never saved; not hurtable.
 */
public class BaanZitje extends Entity {
    private static final EntityDataAccessor<Integer> DATA_RIT = SynchedEntityData.defineId(BaanZitje.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Long> DATA_START = SynchedEntityData.defineId(BaanZitje.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Float> DATA_VAN = SynchedEntityData.defineId(BaanZitje.class, EntityDataSerializers.FLOAT);

    /** (server) the rider may get off now (arrived, logging out). */
    boolean uit;
    private int leeg;

    public BaanZitje(EntityType<? extends BaanZitje> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        b.define(DATA_RIT, 0);
        b.define(DATA_START, 0L);
        b.define(DATA_VAN, 0f);
    }

    /** The trip, the arc length it starts at (the jetty or the stop), and when. */
    void zetRit(Banen.Rit r, double van, long start) {
        entityData.set(DATA_RIT, Banen.RITTEN.indexOf(r));
        entityData.set(DATA_VAN, (float) van);
        entityData.set(DATA_START, start);
        volg(0);
        setOldPosAndRot();
    }

    public Banen.Rit rit() {
        return Banen.RITTEN.get(Math.floorMod(entityData.get(DATA_RIT), Banen.RITTEN.size()));
    }

    double lengte() {
        return rit().tot() - entityData.get(DATA_VAN);
    }

    float duur() {
        return Banen.duur(lengte(), rit().snel());
    }

    /** Seconds since the start (both sides). */
    public float tijd(float partial) {
        return (level().getGameTime() - entityData.get(DATA_START) + partial) / 20f;
    }

    public long start() {
        return entityData.get(DATA_START);
    }

    /** The arc length on the track now. */
    public double weg(float partial) {
        return entityData.get(DATA_VAN) + Banen.afstand(lengte(), rit().snel(), tijd(partial));
    }

    public boolean rijdt() {
        float t = tijd(0);
        return t > 0 && t < duur();
    }

    /** Where the seat is, in the world. */
    public Vec3 plek(float partial) {
        Banen.Rit r = rit();
        return r.baan().op(weg(partial)).add(0, -r.hang(), 0);
    }

    private void volg(float partial) {
        Vec3 p = plek(partial);
        setPos(p.x, p.y, p.z);
        Vec3 d = rit().baan().richting(weg(partial));
        setYRot((float) Math.toDegrees(Math.atan2(-d.x, d.z)));
    }

    @Override
    public void tick() {
        super.tick();
        setOldPosAndRot();
        volg(0);
        Banen.Soort s = rit().baan().soort;
        if (level().isClientSide()) {
            if (rijdt() && s == Banen.Soort.ZWAAN && tickCount % 3 == 0) {
                Vec3 d = rit().baan().richting(weg(0)).scale(-5);
                level().addParticle(ParticleTypes.SPLASH, getX() + d.x + random.nextGaussian(), getY() + 0.1, getZ() + d.z + random.nextGaussian(), 0, 0.1, 0);
            } else if (rijdt() && s == Banen.Soort.KABEL && tickCount % 5 == 0) {
                level().addParticle(ParticleTypes.CRIT, getX(), getY() + Banen.HANG, getZ(), 0, 0, 0);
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
        if (tickCount % 20 == 0 && rijdt()) {
            level().playSound(null, getX(), getY(), getZ(), s == Banen.Soort.ZWAAN ? SoundEvents.BOAT_PADDLE_WATER : s == Banen.Soort.KABEL
                    ? SoundEvents.MINECART_INSIDE : SoundEvents.WOOD_STEP, SoundSource.AMBIENT, 0.3f, 1.5f);
        }
        if (tijd(0) >= duur() + 0.3f) {
            for (Entity e : getPassengers()) {
                if (e instanceof ServerPlayer p) {
                    Z8Banen.aangekomen(p, this);
                }
            }
            discard();
        }
    }

    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity passenger, EntityDimensions dimensions, float scale) {
        return new Vec3(0, rit().baan().soort == Banen.Soort.ZWAAN ? 2.6 : 0.2, 0);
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
}
