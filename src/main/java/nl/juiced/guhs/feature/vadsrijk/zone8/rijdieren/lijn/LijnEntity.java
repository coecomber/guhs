package nl.juiced.guhs.feature.vadsrijk.zone8.rijdieren.lijn;

import java.util.function.Consumer;
import java.util.function.Supplier;

import javax.annotation.Nullable;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.InterpolationHandler;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.baltoslee.BaltoSleeFeature;
import nl.juiced.guhs.feature.vadsrijk.economie.RijdierEntity;

/**
 * Zone 8: something that rides along an invisible line ({@link Baan}) with free steering inside its width: the Lijnrijder's horse (raid
 * phase 1) and the race's soapbox. The same arrangement as the Nomguh sled: its place is (s, lat) on the line; the rider's own game drives
 * it without delay and reports every tick, the server checks (never faster than {@link #maxV}, never far aside, a budget per tick) and
 * owns everything else; a server reset counts up {@link #gen()} and always wins. Never saved, no collisions, never hurt; sneaking off is
 * refused (Z8RijdierenRegistry). Nobody in it (a bot, a ghost): the server moves it.
 */
public abstract class LijnEntity extends RijdierEntity implements Vastzittend {
    /** Waiting (countdown, put back), riding, done. */
    public static final int WACHT = 0, RIJDT = 1, KLAAR = 2;

    protected static final EntityDataAccessor<CompoundTag> DATA_BAAN = SynchedEntityData.defineId(LijnEntity.class, BaltoSleeFeature.COMPOUND_TAG);
    private static final EntityDataAccessor<Byte> DATA_FASE = SynchedEntityData.defineId(LijnEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Float> DATA_S = SynchedEntityData.defineId(LijnEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_LAT = SynchedEntityData.defineId(LijnEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_V = SynchedEntityData.defineId(LijnEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_HUP = SynchedEntityData.defineId(LijnEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> DATA_GEN = SynchedEntityData.defineId(LijnEntity.class, EntityDataSerializers.INT);

    /** What the rider does: vooruit -1 (brake) .. 1, stuur -1 (left) .. 1 (right), space. */
    public record Invoer(double vooruit, double stuur, boolean spring) {
        public static final Invoer NIKS = new Invoer(0, 0, false);
    }

    /** Where it is and how it moves. */
    public static class Stand {
        public double s, lat, v, latV, hup, hupV;
        /** Ticks: until the next hop, spinning on a slippery spot, slowed by mud or a chicken. */
        public int wacht, tol, traag;
        /** (race) the last track item driven over (so it counts once) and the ticks since the last bump. */
        public int laatste = -1, bonk = 99;
        /** (race) what happened this tick, for sounds and texts (bits of ZeepkistRijden). */
        public int gebeurd;
    }

    /** Server: who owns this ride. False = it is over, the entity goes. */
    public interface Rit {
        boolean tik(LijnEntity e);
    }

    // --- client hooks (set by Z8RijdierenClient; null on a dedicated server) ---
    @Nullable
    public static Supplier<Player> lokaal;
    @Nullable
    public static Supplier<Invoer> invoer;
    public static Consumer<LijnEntity> clientTik = e -> {
    };

    @Nullable
    private Baan baan;
    @Nullable
    private CompoundTag baanTag;
    public final Stand st = new Stand();
    public double sO, latO, hupO;
    /** Client: the local player rides it and drives it. */
    public boolean eigen;
    private int mijnGen = Integer.MIN_VALUE;
    /** Server: the ride; may the rider get off now; did the rider's game report; was a report refused (no record then). */
    @Nullable
    public Rit rit;
    public boolean uit, gezien, gecorrigeerd;
    private long laatsteMeld = -1;
    private double budget;
    /** Client looks: the eased lean into a bend (degrees). */
    public float leun, leunO;

    protected LijnEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        setNoGravity(true);
        setNoAi(true);
        this.noPhysics = true;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(DATA_BAAN, new CompoundTag());
        b.define(DATA_FASE, (byte) WACHT);
        b.define(DATA_S, 0f);
        b.define(DATA_LAT, 0f);
        b.define(DATA_V, 0f);
        b.define(DATA_HUP, 0f);
        b.define(DATA_GEN, 0);
    }

    // ---- the line ------------------------------------------------------------------------------------------------------------------

    public void zetBaan(Baan b) {
        entityData.set(DATA_BAAN, b.tag());
        baan = b;
        baanTag = entityData.get(DATA_BAAN);
    }

    @Nullable
    public Baan baan() {
        CompoundTag t = entityData.get(DATA_BAAN);
        if (t.isEmpty()) {
            return null;
        }
        if (baan == null || t != baanTag) {
            baan = Baan.lees(t);
            baanTag = t;
        }
        return baan;
    }

    public int fase() {
        return entityData.get(DATA_FASE);
    }

    public void zetFase(int f) {
        entityData.set(DATA_FASE, (byte) f);
    }

    public int gen() {
        return entityData.get(DATA_GEN);
    }

    /** The server's s (client: for other riders). */
    public double serverS() {
        return entityData.get(DATA_S);
    }

    /** One tick of driving (the same on the rider's game and on the server). */
    protected abstract void stap(Baan b, Stand st, Invoer in);

    /** Never faster than this (blocks per tick). */
    public abstract double maxV();

    /** Half the free width. */
    public abstract double halveBreedte();

    // ---- server --------------------------------------------------------------------------------------------------------------------

    /** Server: puts it here (the rider's game must take this spot). */
    public void zetTerug(double s, double lat, double v) {
        st.s = s;
        st.lat = lat;
        st.v = v;
        st.latV = 0;
        st.hup = 0;
        st.hupV = 0;
        st.tol = 0;
        st.traag = 0;
        entityData.set(DATA_GEN, gen() + 1);
        budget = 0;
        sync();
        zetOp();
    }

    /** Server: drive one tick with this input (a bot; a rider whose game says nothing: gametests). */
    public void simuleer(Invoer in) {
        Baan b = baan();
        if (b != null && fase() == RIJDT) {
            stap(b, st, in);
        }
    }

    /** Server: the rider's keys, from vanilla's input packet. */
    public static Invoer invoer(net.minecraft.world.entity.player.Input i) {
        return new Invoer((i.forward() ? 1 : 0) - (i.backward() ? 1 : 0), (i.right() ? 1 : 0) - (i.left() ? 1 : 0), i.jump());
    }

    public void sync() {
        entityData.set(DATA_S, (float) st.s);
        entityData.set(DATA_LAT, (float) st.lat);
        entityData.set(DATA_V, (float) st.v);
        entityData.set(DATA_HUP, (float) st.hup);
    }

    /** Server: the rider's game reports. True = taken. */
    public boolean meld(ServerPlayer p, int gen, double s, double lat, double v, double hup) {
        Baan b = baan();
        if (fase() != RIJDT || b == null || p.getVehicle() != this || gen != gen()) {
            return false;   // (about an old spot: a reset won)
        }
        long nu = level().getGameTime();
        if (laatsteMeld < 0 || nu < laatsteMeld) {
            budget = maxV() * 2;
        } else {
            budget = Math.min(maxV() * 12 + 0.5, budget + (nu - laatsteMeld) * maxV());
        }
        laatsteMeld = nu;
        gezien = true;
        double stap = s - st.s;
        if (stap > budget + 2.5) {
            gecorrigeerd = true;   // (far too fast: never a record)
        }
        double mag = Mth.clamp(stap, 0, budget);
        budget -= mag;
        st.s = Math.min(b.lengte, st.s + mag);
        double w = halveBreedte();
        st.lat = Mth.clamp(Mth.clamp(lat, st.lat - 1.2, st.lat + 1.2), -w, w);
        st.v = Mth.clamp(v, 0, maxV());
        st.hup = Mth.clamp(hup, 0, 2.5);
        return true;
    }

    // ---- both sides ----------------------------------------------------------------------------------------------------------------

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            Player ik = lokaal == null ? null : lokaal.get();
            eigen = ik != null && getPassengers().contains(ik);
            sO = st.s;
            latO = st.lat;
            hupO = st.hup;
            Baan b = baan();
            if (b == null) {
                return;
            }
            if (eigen && fase() == RIJDT) {
                voorspel(b);
            } else {
                neemServer();
            }
            zetOp();
            leunO = leun;
            float doel = (float) Mth.clamp((st.lat - latO) * 90 + b.bocht(st.s) * st.v * 400, -14, 14);
            leun += (doel - leun) * 0.2f;
            clientTik.accept(this);
            return;
        }
        if (rit == null || !rit.tik(this)) {
            if (tickCount > 2 || rit != null) {
                uit = true;
                ejectPassengers();
                discard();
            }
            return;
        }
        sync();
        zetOp();
    }

    private void neemServer() {
        st.s = entityData.get(DATA_S);
        st.lat = entityData.get(DATA_LAT);
        st.v = entityData.get(DATA_V);
        st.hup = entityData.get(DATA_HUP);
        mijnGen = gen();
    }

    private void voorspel(Baan b) {
        if (gen() != mijnGen || Math.abs(entityData.get(DATA_S) - st.s) > 14) {
            neemServer();   // (a server reset, or we got lost: its spot wins)
            st.latV = 0;
            st.hupV = 0;
            st.tol = 0;
            st.traag = 0;
            sO = st.s;
            latO = st.lat;
            hupO = st.hup;
        }
        stap(b, st, invoer == null ? Invoer.NIKS : invoer.get());
        LijnPayloads.stuur(getId(), mijnGen, (float) st.s, (float) st.lat, (float) st.v, (float) st.hup);
    }

    /** Puts the entity on its spot on the line. */
    public void zetOp() {
        Baan b = baan();
        if (b == null) {
            return;
        }
        Vec3 p = b.op(st.s, st.lat);
        setPos(p.x, p.y + st.hup, p.z);
        float yaw = b.yaw(st.s) + st.tol * 22.5f;
        setYRot(yaw);
        this.yBodyRot = yaw;
        this.yHeadRot = yaw;
        resetFallDistance();
    }

    /** The server's position packets would only make it shake: both sides work the place out themselves. */
    private final InterpolationHandler negeer = new InterpolationHandler(this) {
        @Override
        public void interpolateTo(Vec3 position, float yRot, float xRot) {
            if (baan() == null) {
                setPos(position);
                setYRot(yRot);
            }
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
    protected void positionRider(Entity passenger, MoveFunction callback) {
        super.positionRider(passenger, callback);
        if (passenger instanceof Player) {
            float draai = Mth.wrapDegrees(getYRot() - yRotO);
            if (draai != 0 && Math.abs(draai) < 20 && st.tol == 0) {
                passenger.setYRot(passenger.getYRot() + draai);   // (the rider's view turns along in the bends)
                passenger.setYHeadRot(passenger.getYHeadRot() + draai);
            }
        } else if (passenger instanceof LivingEntity l) {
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
