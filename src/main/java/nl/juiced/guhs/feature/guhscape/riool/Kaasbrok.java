package nl.juiced.guhs.feature.guhscape.riool;

import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.object.PlayState;
import com.geckolib.animation.RawAnimation;
import com.geckolib.util.GeckoLibUtil;

import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * A chunk of cheese the Rattenkoning throws into his room (the user's {@code kaasbrok} model, drawn at half size: one tile). He runs
 * to it and eats it in {@link #HAPPEN} bites (one heal each); a player who gets there first kicks it away or picks it up
 * ({@link KaasActie}). A {@link LivingEntity}, not a Mob (no AI; the kern lets it into Guhscape), never saved.
 */
public class Kaasbrok extends LivingEntity implements GeoEntity {
    public static final int HAPPEN = 5;
    private static final EntityDataAccessor<Integer> OVER = SynchedEntityData.defineId(Kaasbrok.class, EntityDataSerializers.INT);
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle");
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    /** Its tile (feet) and whether the king is eating it now (then nobody may take it). */
    public BlockPos tile = BlockPos.ZERO;
    public boolean wordtGegeten;

    public Kaasbrok(EntityType<? extends LivingEntity> type, Level level) {
        super(type, level);
        setNoGravity(true);
        noPhysics = true;
    }

    public static AttributeSupplier.Builder attributen() {
        return LivingEntity.createLivingAttributes().add(Attributes.MAX_HEALTH, 1000.0).add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(OVER, HAPPEN);
    }

    /** Bites left (the client hides one chunk per bite). */
    public int over() {
        return entityData.get(OVER);
    }

    public boolean levend() {
        return isAlive() && !isRemoved() && over() > 0;
    }

    /** Lies down on this tile. */
    public void leg(BlockPos t, Vec3 voeten) {
        tile = t.immutable();
        snapTo(voeten.x, voeten.y, voeten.z, getRandom().nextFloat() * 360f, 0f);
    }

    /** One bite: false when it is gone after it. */
    public boolean hap() {
        int n = Math.max(0, over() - 1);
        entityData.set(OVER, n);
        triggerAnim("actie", n > 0 ? "hap" : "op");
        return n > 0;
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide() && tile != BlockPos.ZERO) {
            setDeltaMovement(Vec3.ZERO);
        }
    }

    @Override
    public HumanoidArm getMainArm() {
        return HumanoidArm.RIGHT;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void pushEntities() {
    }

    @Override
    public void push(Entity entity) {
    }

    @Override
    public boolean isPushedByFluid() {
        return false;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    public boolean isInvulnerableTo(ServerLevel level, DamageSource source) {
        return true;
    }

    @Override
    protected boolean shouldDropLoot(ServerLevel level) {
        return false;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<Kaasbrok>("main", 3, state -> state.setAndContinue(IDLE)));
        AnimationController<Kaasbrok> actie = new AnimationController<>("actie", 1, state -> PlayState.STOP);
        actie.triggerableAnim("hap", RawAnimation.begin().thenPlay("hap"));
        actie.triggerableAnim("op", RawAnimation.begin().thenPlayAndHold("op"));
        controllers.add(actie);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
