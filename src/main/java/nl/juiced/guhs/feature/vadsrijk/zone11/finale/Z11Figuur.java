package nl.juiced.guhs.feature.vadsrijk.zone11.finale;

import java.util.UUID;
import java.util.function.Predicate;

import javax.annotation.Nullable;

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
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Zone 11 finale: a figure that only plays (no fight, no AI), a GeckoLib model by {@link #soort}:
 * <ul>
 *   <li>{@link #KEIZER}: the Keizer in the scenes after the koek (he eats, breaks the koek, shrinks: {@link #schaal});</li>
 *   <li>{@link #KOP}: the Keizer's head in the WORLD at the throne balcony (BOUWPLAN11 2.5, B9): it breathes and opens one eye once a minute
 *       ({@link #gloed} 2); only sent to players who have not satisfied him yet (per viewer: {@link #broadcastToPlayer});</li>
 *   <li>{@link #KATJE}: the kitten he becomes; in the copy it runs away with the koek, on Knuffelkamp it sits by the campfire in the evening for
 *       players who finished the zone (per viewer), says "...nog eentje?" and runs away when you come too close (VERHAAL11 4.7, BESLOTEN V4);</li>
 *   <li>{@link #VAHOEGJE}: Vahoegje, grown (the new model, in the scenes; the mount itself is the economy's); {@link #VAHOEGNIR}: his mother
 *       from zone 3 (her own model, pink), who explains the wings.</li>
 * </ul>
 * Moving is just gliding to {@link #naar} (no pathfinding). Never saved: whoever placed it places it again.
 */
public class Z11Figuur extends Entity implements GeoEntity {
    public static final int KEIZER = 0, KOP = 1, KATJE = 2, VAHOEGJE = 3, VAHOEGNIR = 4;
    private static final EntityDataAccessor<Integer> SOORT = SynchedEntityData.defineId(Z11Figuur.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<String> ANIM = SynchedEntityData.defineId(Z11Figuur.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Float> SCHAAL = SynchedEntityData.defineId(Z11Figuur.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> GLOED = SynchedEntityData.defineId(Z11Figuur.class, EntityDataSerializers.INT);
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    /** Who may see it (null = everyone the tracker sends it to). */
    @Nullable
    public Predicate<ServerPlayer> kijker;
    @Nullable
    public UUID eigenaar;
    /** Gliding: to where, how fast (blocks a tick). */
    @Nullable
    public Vec3 naar;
    public double vaart = 0.2;

    public Z11Figuur(EntityType<? extends Z11Figuur> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    @Nullable
    public static Z11Figuur zet(ServerLevel sl, int soort, Vec3 v, float yaw, String anim) {
        Z11Figuur f = Z11FinaleRegistry.FIGUUR.get().create(sl, EntitySpawnReason.MOB_SUMMONED);
        if (f == null) {
            return null;
        }
        f.entityData.set(SOORT, soort);
        f.entityData.set(ANIM, anim);
        f.snapTo(v.x, v.y, v.z, yaw, 0);
        sl.addFreshEntity(f);
        return f;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        b.define(SOORT, KEIZER);
        b.define(ANIM, "idle");
        b.define(SCHAAL, 1f);
        b.define(GLOED, 0);
    }

    public int soort() {
        return entityData.get(SOORT);
    }

    public String anim() {
        return entityData.get(ANIM);
    }

    public void zetAnim(String a) {
        if (!a.equals(anim())) {
            entityData.set(ANIM, a);
        }
    }

    public float schaal() {
        return entityData.get(SCHAAL);
    }

    public void zetSchaal(float s) {
        if (Math.abs(s - schaal()) > 0.001f) {
            entityData.set(SCHAAL, s);
        }
    }

    /** 0 = no glow, 1 = both red eyes glow, 2 = one eye open. */
    public int gloed() {
        return entityData.get(GLOED);
    }

    public void zetGloed(int g) {
        if (g != gloed()) {
            entityData.set(GLOED, g);
        }
    }

    @Override
    public boolean broadcastToPlayer(ServerPlayer p) {
        return (eigenaar == null || eigenaar.equals(p.getUUID())) && (kijker == null || kijker.test(p));
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide() || naar == null) {
            return;
        }
        Vec3 d = naar.subtract(position());
        double l = d.length();
        if (l < 0.05) {
            setPos(naar.x, naar.y, naar.z);
            naar = null;
            return;
        }
        Vec3 stap = d.scale(Math.min(1, vaart / l));
        setPos(getX() + stap.x, getY() + stap.y, getZ() + stap.z);
        if (d.horizontalDistanceSqr() > 0.01) {
            float yaw = (float) (Mth.atan2(d.z, d.x) * Mth.RAD_TO_DEG) - 90f;
            setYRot(Mth.approachDegrees(getYRot(), yaw, 20f));
        }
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
        return d < (soort() == KOP || soort() == KEIZER ? 400 * 400 : 96 * 96);
    }

    /** For the renderer's culling (the head is big). */
    public AABB getBoundingBoxForCulling() {
        double r = switch (soort()) {
            case KEIZER, KOP -> 20 * schaal();
            case VAHOEGJE -> 4;
            default -> 1.5;
        };
        return getBoundingBox().inflate(r);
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

    // ---- GeckoLib -------------------------------------------------------------------------------------------------------------------

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<Z11Figuur>("speel", 6, state -> state.setAndContinue(loop(state.animatable().anim()))));
    }

    private static final java.util.Map<String, RawAnimation> LOOPS = new java.util.concurrent.ConcurrentHashMap<>();

    /** One looping animation per name (built once). */
    public static RawAnimation loop(String naam) {
        return LOOPS.computeIfAbsent(naam, n -> RawAnimation.begin().thenLoop(n));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
