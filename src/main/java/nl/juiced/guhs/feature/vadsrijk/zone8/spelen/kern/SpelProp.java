package nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern;

import java.util.HashMap;
import java.util.Map;
import java.util.function.BiConsumer;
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
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.InterpolationHandler;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.Z8SpelenRegistry;

/**
 * One thing of a tournament game ({@code vr_z8_spelprop}): a target, a balloon, Duikje the falcon, a dragon guest, a knight without a
 * helmet. Any Guhs GeckoLib model + texture + animation (synced), scale, tilt and roll; moved by the server, smooth on the client. No
 * physics, never hurt, never saved; may be shown to some players only ({@link #ziet}) and may be clicked ({@link #opKlik}).
 */
public class SpelProp extends Entity implements GeoEntity {
    private static final EntityDataAccessor<String> MODEL = SynchedEntityData.defineId(SpelProp.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<String> TEXTUUR = SynchedEntityData.defineId(SpelProp.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<String> ANIM = SynchedEntityData.defineId(SpelProp.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Float> SCHAAL = SynchedEntityData.defineId(SpelProp.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> KANTEL = SynchedEntityData.defineId(SpelProp.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> ROL = SynchedEntityData.defineId(SpelProp.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> MAAT = SynchedEntityData.defineId(SpelProp.class, EntityDataSerializers.FLOAT);
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final Map<String, RawAnimation> anims = new HashMap<>();
    private final InterpolationHandler glijden = new InterpolationHandler(this, 3);
    /** Client: last tick's tilt and roll. */
    public float kantelO, rolO;
    /** Server: the match it belongs to (or null). */
    @Nullable
    Potje potje;
    /** Server: who sees it (null = everyone). */
    @Nullable
    public Predicate<ServerPlayer> ziet;
    /** Server: a click (null = the match's {@link Potje#klikDing}, or nothing). */
    @Nullable
    public BiConsumer<ServerPlayer, SpelProp> opKlik;
    /** Server: free tag for its game. */
    public String naam = "";

    public SpelProp(EntityType<?> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        setNoGravity(true);
    }

    /** Makes one (not in the world yet: {@link Potje#maak} or addFreshEntity). {@code model} = geo file name, also its animation file. */
    @Nullable
    public static SpelProp nieuw(ServerLevel sl, Vec3 waar, float yaw, String model, String textuur, String anim, float schaal) {
        SpelProp f = Z8SpelenRegistry.PROP.get().create(sl, EntitySpawnReason.EVENT);
        if (f == null) {
            return null;
        }
        f.entityData.set(MODEL, model);
        f.entityData.set(TEXTUUR, textuur);
        f.entityData.set(ANIM, anim);
        f.entityData.set(SCHAAL, schaal);
        f.snapTo(waar.x, waar.y, waar.z, yaw, 0);
        return f;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        b.define(MODEL, "vr_z8_spel_ballon");
        b.define(TEXTUUR, "textures/vadsrijk/z8spelen/ballon.png");
        b.define(ANIM, "");
        b.define(SCHAAL, 1f);
        b.define(KANTEL, 0f);
        b.define(ROL, 0f);
        b.define(MAAT, 0.8f);
    }

    public String model() {
        return entityData.get(MODEL);
    }

    public String textuur() {
        return entityData.get(TEXTUUR);
    }

    public void textuur(String t) {
        entityData.set(TEXTUUR, t);
    }

    public String anim() {
        return entityData.get(ANIM);
    }

    public void anim(String a) {
        entityData.set(ANIM, a);
    }

    public float schaal() {
        return entityData.get(SCHAAL);
    }

    public void schaal(float s) {
        entityData.set(SCHAAL, s);
    }

    /** How big it is to click on (blocks; 0.8 by default). */
    public void maat(float m) {
        entityData.set(MAAT, m);
        refreshDimensions();
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        float m = entityData.get(MAAT);
        return EntityDimensions.scalable(m, m);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> accessor) {
        super.onSyncedDataUpdated(accessor);
        if (MAAT.equals(accessor)) {
            refreshDimensions();
        }
    }

    public float kantel() {
        return entityData.get(KANTEL);
    }

    public void kantel(float graden) {
        entityData.set(KANTEL, graden);
    }

    public float rol() {
        return entityData.get(ROL);
    }

    public void rol(float graden) {
        entityData.set(ROL, graden);
    }

    @Override
    public void tick() {
        kantelO = kantel();
        rolO = rol();
        super.tick();
        if (level().isClientSide()) {
            glijden.interpolate();
        } else if (potje == null && opKlik == null && ziet == null && tickCount > 20 * 60 * 10) {
            discard();   // (a loose one nobody owns any more)
        }
    }

    @Override
    public InterpolationHandler getInterpolation() {
        return glijden;
    }

    /** Server: put it here, facing where it goes. */
    public void zet(Vec3 v, boolean draai) {
        Vec3 d = v.subtract(position());
        if (draai && d.horizontalDistanceSqr() > 1e-4) {
            setYRot((float) Math.toDegrees(Math.atan2(-d.x, d.z)));
        }
        setPos(v.x, v.y, v.z);
    }

    @Override
    public boolean broadcastToPlayer(ServerPlayer player) {
        return ziet == null || ziet.test(player);
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand, Vec3 location) {
        if (hand == InteractionHand.MAIN_HAND && player instanceof ServerPlayer p) {
            if (opKlik != null) {
                opKlik.accept(p, this);
            } else if (potje != null) {
                Deelnemer d = potje.deelnemer(p);
                if (d != null && potje.fase() == Potje.Fase.BEZIG && !d.klaar) {
                    d.invoer = true;
                    potje.klikDing(d, p, this);
                }
            }
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        return false;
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
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(ValueInput in) {
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput out) {
    }

    public AABB cullDoos() {
        return getBoundingBox().inflate(1 + 2 * schaal());
    }

    private RawAnimation raw(String a) {
        return anims.computeIfAbsent(a, k -> k.startsWith("1:") ? RawAnimation.begin().thenPlayAndHold(k.substring(2)) : RawAnimation.begin().thenLoop(k));
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<SpelProp>("anim", 4, s -> s.animatable().anim().isEmpty()
                ? com.geckolib.animation.object.PlayState.STOP : s.setAndContinue(raw(s.animatable().anim()))));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
