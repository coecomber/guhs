package nl.juiced.guhs.feature.vadsrijk.zone11.raid;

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
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/**
 * Zone 11 raid: a thing of the court you click, hold or give to (right mouse button; holding repeats the click every 4 ticks, so "vasthouden"
 * needs no new controls): a gift basket, a loket booth (its colour), a stamp post (its shape), a hooter, a stove, a flower on the floor, one of
 * Brie's stone soldiers (or his cheese horn), a hollow guh in the queue, Edammer-de-Oudere's desk. Drawn with blocks on the client
 * ({@code client.Z11RaidClient}); {@link #stand} 0..1 is what it shows (a hooter: 0.5 pointed at, 1 talking; a flower: 1 = a safe spot of
 * its own). Never saved; the stop that placed it takes it away.
 */
public class HofDing extends net.minecraft.world.entity.Entity {
    public static final int MAND = 0, LOKET = 1, PAAL = 2, TOETER = 3, KOMFOOR = 4, BLOEM = 5, SOLDAAT = 6, HOLLE_GUH = 7, EDAMMER = 8;
    private static final EntityDataAccessor<Integer> SOORT = SynchedEntityData.defineId(HofDing.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> NR = SynchedEntityData.defineId(HofDing.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> STAND = SynchedEntityData.defineId(HofDing.class, EntityDataSerializers.FLOAT);
    /** Who uses it: the raid. */
    public static Gebruik gebruik = (sl, d, p) -> {
    };
    /** Holding: who held it last, and when (game time). */
    final Map<UUID, Long> vast = new HashMap<>();
    /** A thing that walks (Brie's soldiers): blocks per tick along this. */
    Vec3 vaart = Vec3.ZERO;
    /** Gone after this game time (-1 = stays). */
    long totT = -1;

    public interface Gebruik {
        void gebruik(ServerLevel sl, HofDing d, ServerPlayer p);
    }

    public HofDing(EntityType<? extends HofDing> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    @Nullable
    static HofDing zet(ServerLevel sl, int soort, int nr, Vec3 v, float yaw) {
        HofDing d = Z11RaidRegistry.DING.get().create(sl, EntitySpawnReason.MOB_SUMMONED);
        if (d == null) {
            return null;
        }
        d.entityData.set(SOORT, soort);
        d.entityData.set(NR, nr);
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

    public float stand() {
        return entityData.get(STAND);
    }

    void zetStand(float f) {
        if (Math.abs(f - stand()) > 0.001f) {
            entityData.set(STAND, f);
        }
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        return switch (soort()) {
            case MAND -> EntityDimensions.fixed(1.2f, 1.0f);
            case LOKET -> EntityDimensions.fixed(1.4f, 2.2f);
            case PAAL -> EntityDimensions.fixed(0.9f, 1.6f);
            case TOETER -> EntityDimensions.fixed(1.2f, 2.4f);
            case KOMFOOR -> EntityDimensions.fixed(1.2f, 1.2f);
            case BLOEM -> EntityDimensions.fixed(0.8f, 0.6f);
            case HOLLE_GUH -> EntityDimensions.fixed(0.8f, 1.2f);
            case EDAMMER -> EntityDimensions.fixed(1.6f, 2.0f);
            default -> EntityDimensions.fixed(0.7f, 1.4f);
        };
    }

    /** Held by this player right now (clicked within the last 8 ticks)? */
    boolean houdt(ServerPlayer p, long nu) {
        Long t = vast.get(p.getUUID());
        return t != null && nu - t <= 8 && p.distanceToSqr(this) < 4.5 * 4.5;
    }

    int houders(ServerLevel sl, long nu) {
        int n = 0;
        for (UUID u : vast.keySet()) {
            if (sl.getEntity(u) instanceof ServerPlayer p && houdt(p, nu)) {
                n++;
            }
        }
        return n;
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
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            return;
        }
        if (vaart.lengthSqr() > 0) {
            setPos(getX() + vaart.x, getY(), getZ() + vaart.z);
        }
        if (totT >= 0 && level().getGameTime() >= totT) {
            discard();
        }
    }

    @Override
    public boolean isPickable() {
        return soort() != SOLDAAT;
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
