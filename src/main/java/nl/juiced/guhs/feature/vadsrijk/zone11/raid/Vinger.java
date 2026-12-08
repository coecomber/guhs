package nl.juiced.guhs.feature.vadsrijk.zone11.raid;

import java.util.HashMap;
import java.util.Map;

import javax.annotation.Nullable;

import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.util.GeckoLibUtil;

import net.minecraft.network.chat.Component;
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
 * Zone 11 raid: a cheered-up Vinger who helps in one part (VERHAAL11 BESLOTEN V11; SPELEN11 5): Hertogin Ringeling drops stars where a hook will
 * land (part 1), Kanselier Wijsneus points at the hooter that will talk (part 2), Generaal Brie van Bluf lets his army of forty-one march (part 3),
 * Graaf Piepvel is rescued in part 3 and squeaks before every big attack of Pecorino (part 4: "!" over his head), Maarschalk Drukduim holds the
 * troondeur open with his shoulder (part 4). Drawn with their existing models (zones 3, 6, 7, 8, 10: their cheered-up looks); they help, they
 * never fight and can't be hit. Never saved.
 */
public class Vinger extends net.minecraft.world.entity.Entity implements GeoEntity {
    public static final int RINGELING = 0, WIJSNEUS = 1, BRIE = 2, PIEPVEL = 3, DRUKDUIM = 4;
    public static final String[] NAMEN = {"ringeling", "wijsneus", "brie", "piepvel", "drukduim"};
    private static final EntityDataAccessor<Integer> SOORT = SynchedEntityData.defineId(Vinger.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<String> ANIM = SynchedEntityData.defineId(Vinger.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Boolean> VRIJ = SynchedEntityData.defineId(Vinger.class, EntityDataSerializers.BOOLEAN);
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final Map<String, RawAnimation> anims = new HashMap<>();
    private int animT, alarmT;
    /** Gametests: how often it warned. */
    public int alarmen;

    public Vinger(EntityType<? extends Vinger> type, Level level) {
        super(type, level);
        setNoGravity(true);
        noPhysics = true;
    }

    @Nullable
    static Vinger zet(ServerLevel sl, int soort, Vec3 v, float yaw) {
        Vinger d = Z11RaidRegistry.VINGER.get().create(sl, EntitySpawnReason.MOB_SUMMONED);
        if (d == null) {
            return null;
        }
        d.entityData.set(SOORT, soort);
        d.refreshDimensions();
        d.snapTo(v.x, v.y, v.z, yaw, 0);
        d.setYHeadRot(yaw);
        sl.addFreshEntity(d);
        return d;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        b.define(SOORT, 0);
        b.define(ANIM, "idle");
        b.define(VRIJ, false);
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

    public String anim() {
        return entityData.get(ANIM);
    }

    /** Piepvel after his rescue (the socks of Knus), anyone in their happy look. */
    public boolean vrij() {
        return entityData.get(VRIJ);
    }

    void zetVrij(boolean v) {
        entityData.set(VRIJ, v);
    }

    /** Plays an animation of its model for a while, then idle again. */
    void doe(String anim, int ticks) {
        entityData.set(ANIM, anim);
        animT = ticks;
    }

    /** Piepvel's warning: "!" over his head for this long (also for who plays without sound). */
    void alarm(int ticks) {
        alarmen++;
        alarmT = ticks;
        setCustomName(Component.literal("!").withStyle(net.minecraft.ChatFormatting.RED, net.minecraft.ChatFormatting.BOLD));
        setCustomNameVisible(true);
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        return switch (soort()) {
            case DRUKDUIM -> EntityDimensions.fixed(2.6f, 6.0f);
            case PIEPVEL -> EntityDimensions.fixed(0.6f, 1.1f);
            default -> EntityDimensions.fixed(0.9f, 2.4f);
        };
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            return;
        }
        if (animT > 0 && --animT == 0) {
            entityData.set(ANIM, "idle");
        }
        if (alarmT > 0 && --alarmT == 0) {
            setCustomName(null);
            setCustomNameVisible(false);
        }
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand, Vec3 location) {
        if (hand == InteractionHand.MAIN_HAND && player instanceof ServerPlayer p && level() instanceof ServerLevel sl) {
            Z11Raid.vingerKlik(sl, this, p);
        }
        return InteractionResult.SUCCESS;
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
        return d < 128 * 128;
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

    // ---- GeckoLib -------------------------------------------------------------------------------------------------------------

    private RawAnimation raw(String a) {
        return anims.computeIfAbsent(a, k -> RawAnimation.begin().thenLoop(k));
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<Vinger>("anim", 4, s -> s.setAndContinue(raw(s.animatable().anim()))));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
