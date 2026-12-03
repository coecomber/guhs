package nl.juiced.guhs.feature.vadsrijk.zone10.raid;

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
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/**
 * Zone 10 raid: a thing of De Grote Pers you click or hold (right mouse button; holding it repeats the click every 4 ticks, so "vasthouden" works
 * without new controls): a cushion basket, a pressure valve, a crate of kandij, a grey crystal on a belt, an emergency brake. Drawn with
 * blocks on the client ({@code client.Z10RaidClient}); {@link #stand} 0..1 is how far it is turned / pulled (or 1 = the crystal became kandij).
 * Never saved; the stop that placed it takes it away.
 */
public class RaidDing extends Entity {
    public static final int MAND = 0, VENTIEL = 1, KRAT = 2, KRISTAL = 3, REM = 4;
    private static final EntityDataAccessor<Integer> SOORT = SynchedEntityData.defineId(RaidDing.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> STAND = SynchedEntityData.defineId(RaidDing.class, EntityDataSerializers.FLOAT);
    /** Who uses it: the raid. */
    public static Gebruik gebruik = (sl, d, p) -> {
    };
    /** Holding: who held it last, and when (game time). */
    final Map<UUID, Long> vast = new HashMap<>();
    int nr;
    /** A crystal on a belt: blocks per tick along +x (0 = stands). */
    double vaart;

    public interface Gebruik {
        void gebruik(ServerLevel sl, RaidDing d, ServerPlayer p);
    }

    public RaidDing(EntityType<? extends RaidDing> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    @Nullable
    static RaidDing zet(ServerLevel sl, int soort, int nr, Vec3 v, float yaw) {
        RaidDing d = Z10RaidRegistry.DING.get().create(sl, net.minecraft.world.entity.EntitySpawnReason.MOB_SUMMONED);
        if (d == null) {
            return null;
        }
        d.entityData.set(SOORT, soort);
        d.nr = nr;
        d.refreshDimensions();
        d.snapTo(v.x, v.y, v.z, yaw, 0);
        sl.addFreshEntity(d);
        return d;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        b.define(SOORT, 0);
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
            case MAND -> EntityDimensions.fixed(1.3f, 1.0f);
            case VENTIEL -> EntityDimensions.fixed(1.3f, 1.5f);
            case KRAT -> EntityDimensions.fixed(1.1f, 1.1f);
            case KRISTAL -> EntityDimensions.fixed(0.9f, 0.9f);
            default -> EntityDimensions.fixed(0.9f, 2.0f);
        };
    }

    /** Held by this player right now (clicked within the last 8 ticks)? */
    boolean houdt(ServerPlayer p, long nu) {
        Long t = vast.get(p.getUUID());
        return t != null && nu - t <= 8 && p.distanceToSqr(this) < 4.5 * 4.5;
    }

    /** How many hold it right now. */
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
        if (vaart != 0 && !level().isClientSide()) {
            setPos(getX() + vaart, getY(), getZ());
        }
    }

    @Override
    public boolean isPickable() {
        return true;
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
