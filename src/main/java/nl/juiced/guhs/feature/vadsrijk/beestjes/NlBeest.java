package nl.juiced.guhs.feature.vadsrijk.beestjes;

import java.util.HashMap;
import java.util.Map;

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
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * One little animal of the no-man's-land (vr_nl_beest): a duck, a frog, a fish, the otter guh, a rabbit, a butterfly, a wild guh or a
 * Blub. Like the town props of U-LEVEN-STAD (an existing Guhs GeckoLib model + texture + animation, synced; a render scale) but its
 * own type, because the town sweep removes every town prop it does not own. No physics, no hitbox, never hurt, never saved
 * ({@code noSave}); {@link NlBeestjes} moves it kinematically and throws it away when nobody is near.
 */
public class NlBeest extends Entity implements GeoEntity {
    private static final EntityDataAccessor<String> MODEL = SynchedEntityData.defineId(NlBeest.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<String> TEXTUUR = SynchedEntityData.defineId(NlBeest.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<String> ANIMBESTAND = SynchedEntityData.defineId(NlBeest.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<String> ANIM = SynchedEntityData.defineId(NlBeest.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Float> SCHAAL = SynchedEntityData.defineId(NlBeest.class, EntityDataSerializers.FLOAT);
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final Map<String, RawAnimation> anims = new HashMap<>();

    public NlBeest(EntityType<?> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        setNoGravity(true);
    }

    /**
     * z11-leven: the entity tag the next animals of NlBeestjes get BEFORE they join the level (the npc-set tag {@code zone11_set:<ring>:na}:
     * the tracker asks the set rule the moment the entity is added). Null = none. Server thread only.
     */
    @javax.annotation.Nullable
    static String volgendeTag;

    /** Server: one animal here. Null when the level refuses it. */
    static NlBeest maak(ServerLevel sl, Vec3 waar, float yaw, String model, String textuur, String animBestand, String anim, float schaal) {
        return maak(BeestjesRegistry.BEEST.get(), sl, waar, yaw, model, textuur, animBestand, anim, schaal, volgendeTag);
    }

    /** z10-leven: the same with another prop type (BeestjesRegistry.FIGUUR: the atmosphere figures of De Holle Berg). */
    public static NlBeest maak(EntityType<NlBeest> type, ServerLevel sl, Vec3 waar, float yaw, String model, String textuur, String animBestand, String anim,
            float schaal) {
        return maak(type, sl, waar, yaw, model, textuur, animBestand, anim, schaal, null);
    }

    /** z11-leven: the same with an entity tag set before it joins (the zone-11 npc sets: {@code zone11_set:<ring>:voor|na}). */
    public static NlBeest maak(EntityType<NlBeest> type, ServerLevel sl, Vec3 waar, float yaw, String model, String textuur, String animBestand, String anim,
            float schaal, @javax.annotation.Nullable String tag) {
        NlBeest b = type.create(sl, net.minecraft.world.entity.EntitySpawnReason.EVENT);
        if (b == null) {
            return null;
        }
        b.entityData.set(MODEL, model);
        b.entityData.set(TEXTUUR, textuur);
        b.entityData.set(ANIMBESTAND, animBestand);
        b.entityData.set(ANIM, anim);
        b.entityData.set(SCHAAL, schaal);
        b.snapTo(waar.x, waar.y, waar.z, yaw, 0);
        if (tag != null) {
            b.addTag(tag);
        }
        return sl.addFreshEntity(b) ? b : null;
    }

    /**
     * z10-afwerking: a client-only figure (never on the server: the zone-10 decor adds it to the viewer's own level with a negative id, like the
     * Vindbaar displays). Not added here; the caller does {@code level.addEntity}.
     */
    public static NlBeest client(EntityType<NlBeest> type, Level l, Vec3 waar, float yaw, String model, String anim, float schaal) {
        NlBeest b = new NlBeest(type, l);
        b.entityData.set(MODEL, model);
        b.entityData.set(TEXTUUR, "textures/entity/" + model + ".png");
        b.entityData.set(ANIMBESTAND, model);
        b.entityData.set(ANIM, anim);
        b.entityData.set(SCHAAL, schaal);
        b.snapTo(waar.x, waar.y, waar.z, yaw, 0);
        b.setYHeadRot(yaw);
        b.setOldPosAndRot();
        return b;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        b.define(MODEL, "guh_eendje");
        b.define(TEXTUUR, "textures/entity/guh_eendje.png");
        b.define(ANIMBESTAND, "guh_eendje");
        b.define(ANIM, "idle");
        b.define(SCHAAL, 1f);
    }

    public String model() {
        return entityData.get(MODEL);
    }

    public String textuur() {
        return entityData.get(TEXTUUR);
    }

    public String animBestand() {
        return entityData.get(ANIMBESTAND);
    }

    public String anim() {
        return entityData.get(ANIM);
    }

    public void anim(String a) {
        if (!a.equals(entityData.get(ANIM))) {
            entityData.set(ANIM, a);
        }
    }

    public float schaal() {
        return entityData.get(SCHAAL);
    }

    /** Server: put it here and face where it goes. */
    public void zet(Vec3 v) {
        Vec3 d = v.subtract(position());
        if (d.horizontalDistanceSqr() > 1e-4) {
            setYRot((float) Math.toDegrees(Math.atan2(-d.x, d.z)));
        }
        setPos(v.x, v.y, v.z);
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        return false;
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
    protected void readAdditionalSaveData(ValueInput in) {
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput out) {
    }

    public AABB cullDoos() {
        return getBoundingBox().inflate(1);
    }

    private RawAnimation raw(String a) {
        return anims.computeIfAbsent(a, k -> k.startsWith("1:") ? RawAnimation.begin().thenPlayAndHold(k.substring(2)) : RawAnimation.begin().thenLoop(k));
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<NlBeest>("anim", 4, s -> s.animatable().anim().isEmpty()
                ? com.geckolib.animation.object.PlayState.STOP : s.setAndContinue(raw(s.animatable().anim()))));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
