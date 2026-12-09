package nl.juiced.guhs.feature.vadsrijk.zone11.finale;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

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
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Zone 11 finale: a thing in the Schaal you click or hold (right mouse button; holding repeats the click every 4 ticks, so "vasthouden" needs
 * no new control, as in zone 10's raid), drawn with block models on the client ({@code client.Z11FinaleClient}):
 * <ul>
 *   <li>{@link #KRAAN}: the valve at the foot of a living Vadsleiding (hold 3 s; {@link #stand} 0..1 = how far it is turned);</li>
 *   <li>{@link #BUIS}: a living Vadsleiding: a grey hose from its spout on the rim ({@link #tuit}) to its end ({@link #eind}), which grabs; closed
 *       = slack and in bloom ({@link #stand} 1);</li>
 *   <li>{@link #SPIEGEL} (from the Spiegelburcht of zone 2; {@link #nr} = which of 8 directions it faces, {@link #stand} 1 = fallen over,
 *       2 = done) and {@link #LANTAARN} (from Honingtak, zone 3; {@link #stand} 1 = lit);</li>
 *   <li>{@link #WARMTE}: a warm spot of the Lege Maag ({@link #nr} 0..3 = Kaarsvet's lamp, Pikhouweel's soup, Moeder Kwast's paint, the sock of
 *       Nogsteeds; {@link #stand} = its size 0..1);</li>
 *   <li>{@link #OOG}: the Oog over the Schaal ({@link #nr} 0 grey, 1 blinking pink, 2 closed, 3 pink for ever); {@link #VLOEISTOF}: the
 *       filling Schaal ({@link #stand} = height in blocks); {@link #MAND}: the basket in Vahoegje's mouth (fills your gifts).</li>
 * </ul>
 * Never saved; the finale that placed it takes it away.
 */
public class Z11FinaleDing extends Entity {
    public static final int KRAAN = 0, BUIS = 1, SPIEGEL = 2, LANTAARN = 3, WARMTE = 4, OOG = 5, VLOEISTOF = 6, MAND = 7;
    private static final EntityDataAccessor<Integer> SOORT = SynchedEntityData.defineId(Z11FinaleDing.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> NR = SynchedEntityData.defineId(Z11FinaleDing.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> STAND = SynchedEntityData.defineId(Z11FinaleDing.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> TX = SynchedEntityData.defineId(Z11FinaleDing.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> TY = SynchedEntityData.defineId(Z11FinaleDing.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> TZ = SynchedEntityData.defineId(Z11FinaleDing.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> EX = SynchedEntityData.defineId(Z11FinaleDing.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> EY = SynchedEntityData.defineId(Z11FinaleDing.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> EZ = SynchedEntityData.defineId(Z11FinaleDing.class, EntityDataSerializers.FLOAT);

    /** Who uses it (the finale). */
    public static Gebruik gebruik = (sl, d, p) -> {
    };
    /** Holding: who clicked it last, and when (game time). */
    final Map<UUID, Long> vast = new HashMap<>();
    /** Which of its kind (0..3), the owner's slot, and the owner. */
    public int index, slot = -1;
    @Nullable
    public UUID eigenaar;

    public interface Gebruik {
        void gebruik(ServerLevel sl, Z11FinaleDing d, ServerPlayer p);
    }

    public Z11FinaleDing(EntityType<? extends Z11FinaleDing> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    @Nullable
    static Z11FinaleDing zet(ServerLevel sl, int soort, int index, Vec3 v, float yaw) {
        Z11FinaleDing d = Z11FinaleRegistry.DING.get().create(sl, EntitySpawnReason.MOB_SUMMONED);
        if (d == null) {
            return null;
        }
        d.entityData.set(SOORT, soort);
        d.index = index;
        d.refreshDimensions();
        d.snapTo(v.x, v.y, v.z, yaw, 0);
        sl.addFreshEntity(d);
        return d;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        b.define(SOORT, 0);
        b.define(NR, 0);
        b.define(STAND, 0f);
        b.define(TX, 0f);
        b.define(TY, 0f);
        b.define(TZ, 0f);
        b.define(EX, 0f);
        b.define(EY, 0f);
        b.define(EZ, 0f);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (SOORT.equals(key)) {
            refreshDimensions();
        }
    }

    public int soort() {
        return entityData.get(SOORT);
    }

    public int nr() {
        return entityData.get(NR);
    }

    public void zetNr(int n) {
        if (n != nr()) {
            entityData.set(NR, n);
        }
    }

    public float stand() {
        return entityData.get(STAND);
    }

    public void zetStand(float f) {
        if (Math.abs(f - stand()) > 0.001f) {
            entityData.set(STAND, f);
        }
    }

    /** A hose: where its spout is (relative to this entity). */
    public Vec3 tuit() {
        return new Vec3(entityData.get(TX), entityData.get(TY), entityData.get(TZ));
    }

    /** A hose: where its end is now (relative to this entity; 0 = at rest, over its valve). */
    public Vec3 eind() {
        return new Vec3(entityData.get(EX), entityData.get(EY), entityData.get(EZ));
    }

    public void zetTuit(Vec3 v) {
        entityData.set(TX, (float) v.x);
        entityData.set(TY, (float) v.y);
        entityData.set(TZ, (float) v.z);
    }

    public void zetEind(Vec3 v) {
        if (eind().distanceToSqr(v) > 0.0004) {
            entityData.set(EX, (float) v.x);
            entityData.set(EY, (float) v.y);
            entityData.set(EZ, (float) v.z);
        }
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        return switch (soort()) {
            case KRAAN -> EntityDimensions.fixed(1.4f, 1.6f);
            case SPIEGEL -> EntityDimensions.fixed(1.6f, 2.6f);
            case LANTAARN -> EntityDimensions.fixed(0.9f, 1.8f);
            case WARMTE -> EntityDimensions.fixed(1.4f, 1.2f);
            case MAND -> EntityDimensions.fixed(1.2f, 1.0f);
            default -> EntityDimensions.fixed(0.5f, 0.5f);
        };
    }

    /** Held by this player right now (clicked within the last 8 ticks, standing close)? */
    boolean houdt(ServerPlayer p, long nu) {
        Long t = vast.get(p.getUUID());
        return t != null && nu - t <= 8 && p.distanceToSqr(this) < 5 * 5;
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand, Vec3 location) {
        if (hand != InteractionHand.MAIN_HAND) {
            return InteractionResult.PASS;
        }
        if (player instanceof ServerPlayer p && level() instanceof ServerLevel sl) {
            vast.put(p.getUUID(), sl.getGameTime());
            gebruik.gebruik(sl, this, p);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public boolean isPickable() {
        return switch (soort()) {
            case KRAAN, SPIEGEL, LANTAARN, WARMTE, MAND -> true;
            default -> false;
        };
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
        return d < 400 * 400;
    }

    /** For the renderer's culling (hoses and the filling are long). */
    public AABB getBoundingBoxForCulling() {
        return switch (soort()) {
            case BUIS, VLOEISTOF -> getBoundingBox().inflate(130);
            case OOG -> getBoundingBox().inflate(24);
            default -> getBoundingBox().inflate(2);
        };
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
