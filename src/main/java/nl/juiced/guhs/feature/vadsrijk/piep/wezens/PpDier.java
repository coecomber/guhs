package nl.juiced.guhs.feature.vadsrijk.piep.wezens;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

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
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.InterpolationHandler;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * One creature of Het Piep Paradijs: a resident in the look of an existing critter ({@code guhs:pp_bewoner}) or one of the four new
 * creatures ({@code guhs:pp_pluiseenhoorntje} ...). A prop: no AI, no physics, never hurt, never hostile, no drops, never saved
 * ({@code noSave}); {@link PpBewoners} moves it and throws it away when nobody is near. Right-click = pet it ({@link PpAlbum}); a hit
 * only says "no hitting here".
 */
public class PpDier extends Entity implements GeoEntity {
    private static final EntityDataAccessor<String> SOORT = SynchedEntityData.defineId(PpDier.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Integer> VARIANT = SynchedEntityData.defineId(PpDier.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<String> ANIM = SynchedEntityData.defineId(PpDier.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Float> SCHAAL = SynchedEntityData.defineId(PpDier.class, EntityDataSerializers.FLOAT);
    /** Client: called every client tick (flowers, glints). */
    public static final List<Consumer<PpDier>> CLIENT_TIK = new CopyOnWriteArrayList<>();

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final Map<String, RawAnimation> anims = new HashMap<>();
    private final InterpolationHandler interpolatie = new InterpolationHandler(this);
    /** Server: the one-shot animation (petted, eating) runs this many ticks more; then {@link #daarna} plays. */
    private int eenmaligT;
    private String daarna = "";

    public PpDier(EntityType<? extends PpDier> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        setNoGravity(true);
    }

    /** Server: one creature here (not yet in the world list of {@link PpBewoners}). Null when the level refuses it. */
    @Nullable
    static PpDier maak(ServerLevel sl, PpSoort s, Vec3 waar, float yaw, int variant, float schaalFactor) {
        PpDier d = PpWezens.type(s).create(sl, net.minecraft.world.entity.EntitySpawnReason.EVENT);
        if (d == null) {
            return null;
        }
        d.entityData.set(SOORT, s.id());
        d.entityData.set(VARIANT, variant);
        d.entityData.set(ANIM, s.look.idle());
        d.entityData.set(SCHAAL, s.look.schaal() * schaalFactor);
        d.refreshDimensions();
        d.snapTo(waar.x, waar.y, waar.z, yaw, 0);
        return sl.addFreshEntity(d) ? d : null;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        PpSoort s = PpWezens.eigen(getType());
        b.define(SOORT, s == null ? "muisje" : s.id());
        b.define(VARIANT, 0);
        b.define(ANIM, (s == null ? PpSoort.MUISJE : s).look.idle());
        b.define(SCHAAL, (s == null ? PpSoort.MUISJE : s).look.schaal());
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (SOORT.equals(key) || SCHAAL.equals(key)) {
            refreshDimensions();
        }
    }

    public PpSoort soort() {
        PpSoort s = entityData == null ? null : PpSoort.van(entityData.get(SOORT));
        return s == null ? PpSoort.MUISJE : s;
    }

    public String textuur() {
        List<String> t = soort().look.tex();
        return t.get(Math.floorMod(entityData.get(VARIANT), t.size()));
    }

    public int variant() {
        return entityData.get(VARIANT);
    }

    public float schaal() {
        return entityData.get(SCHAAL);
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        PpSoort s = soort();
        float f = entityData == null ? 1f : schaal() / s.look.schaal();
        return EntityDimensions.scalable(s.look.breedte() * f, s.look.hoogte() * f);
    }

    // ---- animation ---------------------------------------------------------------------------------------------------------------------

    /** The animation now ("1:name" = once, then hold). */
    public String anim() {
        return entityData.get(ANIM);
    }

    /** Server: the looping animation (kept for later while a one-shot plays). */
    public void anim(String a) {
        if (eenmaligT > 0) {
            daarna = a;
        } else if (!a.equals(entityData.get(ANIM))) {
            entityData.set(ANIM, a);
        }
    }

    /** Server: a one-shot for this many ticks, then back to {@code dan}. */
    public void eenmalig(String a, int ticks, String dan) {
        entityData.set(ANIM, "1:" + a);
        eenmaligT = ticks;
        daarna = dan;
    }

    public boolean bezig() {
        return eenmaligT > 0;
    }

    /** Server: put it here and face where it goes. */
    public void zet(Vec3 v) {
        Vec3 d = v.subtract(position());
        if (d.horizontalDistanceSqr() > 1e-5) {
            setYRot((float) Math.toDegrees(Math.atan2(-d.x, d.z)));
        }
        setPos(v.x, v.y, v.z);
    }

    /** Server: turn towards a point. */
    public void kijk(Vec3 v) {
        Vec3 d = v.subtract(position());
        if (d.horizontalDistanceSqr() > 1e-4) {
            setYRot((float) Math.toDegrees(Math.atan2(-d.x, d.z)));
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            interpolatie.interpolate();
            for (Consumer<PpDier> c : CLIENT_TIK) {
                c.accept(this);
            }
            return;
        }
        if (eenmaligT > 0 && --eenmaligT == 0) {
            anim(daarna.isEmpty() ? soort().look.idle() : daarna);
        }
    }

    @Override
    public InterpolationHandler getInterpolation() {
        return interpolatie;
    }

    // ---- petting; never hurt --------------------------------------------------------------------------------------------------------------

    /** Hidden under water (Plonsje): no target. */
    public boolean verstopt() {
        return soort() == PpSoort.PLONSJE && (anim().equals("onder") || anim().equals("1:duik"));
    }

    @Override
    public boolean isPickable() {
        return !isRemoved() && !verstopt();
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand, Vec3 location) {
        if (hand != InteractionHand.MAIN_HAND || player.isSpectator()) {
            return InteractionResult.PASS;
        }
        if (player instanceof ServerPlayer p) {
            PpAlbum.aai(p, this);
        }
        return InteractionResult.SUCCESS;
    }

    /** A player "hits" it: nothing happens, only a friendly word. */
    @Override
    public boolean skipAttackInteraction(Entity bron) {
        if (bron instanceof ServerPlayer p) {
            PpAlbum.nietSlaan(p, this);
        }
        return true;
    }

    @Override
    public boolean isAttackable() {
        return false;
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            discard();   // (/kill, the void)
        }
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean canUsePortal(boolean ignorePassenger) {
        return false;
    }

    @Override
    protected Component getTypeName() {
        return Component.translatable(soort().naamKey());
    }

    @Override
    protected void readAdditionalSaveData(ValueInput in) {
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput out) {
    }

    public AABB cullDoos() {
        return getBoundingBox().inflate(soort() == PpSoort.PLONSJE ? 2 : 0.8);
    }

    // ---- GeckoLib ---------------------------------------------------------------------------------------------------------------------

    private RawAnimation raw(String a) {
        return anims.computeIfAbsent(a, k -> k.startsWith("1:") ? RawAnimation.begin().thenPlayAndHold(k.substring(2)) : RawAnimation.begin().thenLoop(k));
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<PpDier>("anim", 4, s -> s.setAndContinue(raw(s.animatable().anim()))));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
