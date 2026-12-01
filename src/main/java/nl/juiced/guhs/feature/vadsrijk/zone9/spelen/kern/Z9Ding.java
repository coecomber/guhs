package nl.juiced.guhs.feature.vadsrijk.zone9.spelen.kern;

import java.util.function.BiConsumer;
import java.util.function.Predicate;

import javax.annotation.Nullable;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.InterpolationHandler;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.zone9.spelen.Z9SpelenRegistry;

/**
 * One thing of the little games of zone 9 ({@code vr_z9_spelding}): the invisible seat you slide, fly and brood on, a floating bed you can
 * stand on, a golden ball, the giant key. Moved by the server, smooth on the client. No physics, never hurt, never saved; may be shown to
 * some players only ({@link #ziet}) and clicked ({@link #opKlik}). Drawn by {@code client.Z9Vorm} (boxes, no model files).
 */
public class Z9Ding extends Entity {
    public enum Soort {
        ZIT(0.4f, 0.1f), BED(2.4f, 0.45f), KUSSEN(1.5f, 0.45f), BAL(1.1f, 1.1f), SLEUTEL(0.8f, 0.5f),
        /** A chess piece ({@link #kleur}: its letter) and the mark on a square (colour). */
        STUK(2.2f, 3.2f), VLAK(3.6f, 0.06f);

        final float breed, hoog;

        Soort(float breed, float hoog) {
            this.breed = breed;
            this.hoog = hoog;
        }

        /** You can stand on it. */
        public boolean vast() {
            return this == BED || this == KUSSEN;
        }
    }

    private static final EntityDataAccessor<Integer> SOORT = SynchedEntityData.defineId(Z9Ding.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> KLEUR = SynchedEntityData.defineId(Z9Ding.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> ROL = SynchedEntityData.defineId(Z9Ding.class, EntityDataSerializers.FLOAT);
    private final InterpolationHandler glijden = new InterpolationHandler(this, 3);
    /** Client: last tick's roll. */
    public float rolO;
    /** Server: who sees it (null = everyone). */
    @Nullable
    public Predicate<ServerPlayer> ziet;
    /** Server: a click. */
    @Nullable
    public BiConsumer<ServerPlayer, Z9Ding> opKlik;
    /** Server: gone after this many ticks. */
    public int leven = 20 * 60 * 5;
    private Vec3 uitstap;

    public Z9Ding(EntityType<?> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        setNoGravity(true);
    }

    /** Puts one in the world. */
    @Nullable
    public static Z9Ding maak(ServerLevel sl, Soort s, int kleur, Vec3 waar, float yaw, @Nullable Predicate<ServerPlayer> ziet) {
        Z9Ding d = new Z9Ding(Z9SpelenRegistry.DING.get(), sl);
        d.entityData.set(SOORT, s.ordinal());
        d.entityData.set(KLEUR, kleur);
        d.refreshDimensions();
        d.ziet = ziet;
        d.snapTo(waar.x, waar.y, waar.z, yaw, 0);
        return sl.addFreshEntity(d) ? d : null;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        b.define(SOORT, 0);
        b.define(KLEUR, 0xFFFFFF);
        b.define(ROL, 0f);
    }

    public Soort soort() {
        return Soort.values()[Math.floorMod(entityData.get(SOORT), Soort.values().length)];
    }

    public int kleur() {
        return entityData.get(KLEUR);
    }

    public void kleur(int rgb) {
        entityData.set(KLEUR, rgb);
    }

    public float rol() {
        return entityData.get(ROL);
    }

    public void rol(float graden) {
        entityData.set(ROL, graden);
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        Soort s = soort();
        return EntityDimensions.scalable(s.breed, s.hoog);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> accessor) {
        super.onSyncedDataUpdated(accessor);
        if (SOORT.equals(accessor)) {
            refreshDimensions();
        }
    }

    @Override
    public void tick() {
        rolO = rol();
        super.tick();
        if (level().isClientSide()) {
            glijden.interpolate();
        } else if (tickCount > leven || soort() == Soort.ZIT && tickCount > 5 && getPassengers().isEmpty()) {
            discard();
        }
    }

    @Override
    public InterpolationHandler getInterpolation() {
        return glijden;
    }

    /** Server: put it here. */
    public void zet(Vec3 v) {
        setPos(v.x, v.y, v.z);
    }

    @Override
    public boolean broadcastToPlayer(ServerPlayer player) {
        return ziet == null || ziet.test(player) || hasPassenger(player);
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand, Vec3 location) {
        if (hand == InteractionHand.MAIN_HAND && player instanceof ServerPlayer p && opKlik != null && (ziet == null || ziet.test(p))) {
            opKlik.accept(p, this);
        }
        return isPickable() ? InteractionResult.SUCCESS : InteractionResult.PASS;
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        return false;
    }

    @Override
    public boolean isPickable() {
        return (soort() == Soort.BAL || soort() == Soort.STUK) && !isRemoved();
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean canBeCollidedWith(@Nullable Entity other) {
        return soort().vast() && (other == null || other instanceof Player);
    }

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        return soort() == Soort.ZIT && getPassengers().isEmpty();
    }

    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity passenger, EntityDimensions dimensions, float partialTick) {
        return Vec3.ZERO;
    }

    /** Where the rider stands after getting off (null = here). */
    public void uitstap(@Nullable Vec3 v) {
        uitstap = v;
    }

    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        return uitstap != null ? uitstap : position();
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
