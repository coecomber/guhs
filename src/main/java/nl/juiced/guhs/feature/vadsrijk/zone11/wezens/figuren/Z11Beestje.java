package nl.juiced.guhs.feature.vadsrijk.zone11.wezens.figuren;

import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.object.PlayState;
import com.geckolib.util.GeckoLibUtil;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * A non-enemy of the Keizerrijk (SPELEN11 1.2, 1.4; BESLOTEN S6): a holle guh in the queue, a caged guh of De Grijpkazerne, a skinny Blub, a
 * skinny pieppiepmuisje. A light Vadsrijk figure on the existing models, never the real tameable Blub or mouse: nobody takes one home. It
 * cannot be hurt and never saved (Z11Beestjes keeps them at their spots while a player is near). Right-click = give
 * ({@link Z11Beestjes#klik}). How it looks is PER VIEWER: skinny / hollow, or round / filled once that viewer fed it or freed its land
 * (the client asks {@code Z11Beestjes.Client}).
 */
public class Z11Beestje extends PathfinderMob implements GeoEntity {
    private static final EntityDataAccessor<String> PLEK = SynchedEntityData.defineId(Z11Beestje.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Integer> RING = SynchedEntityData.defineId(Z11Beestje.class, EntityDataSerializers.INT);
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle"), WALK = RawAnimation.begin().thenLoop("walk"),
            BLIJ = RawAnimation.begin().thenPlay("blij");
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final String soort;
    private Vec3 thuis = Vec3.ZERO;

    public Z11Beestje(EntityType<? extends PathfinderMob> type, Level level, String soort) {
        super(type, level);
        this.soort = soort;
        if (soort.equals("gegrepen_guh")) {
            setNoGravity(true);
        }
        goalSelector.addGoal(6, new net.minecraft.world.entity.ai.goal.LookAtPlayerGoal(this, Player.class, 8f));
        goalSelector.addGoal(7, new net.minecraft.world.entity.ai.goal.RandomLookAroundGoal(this));
        if (!guh()) {
            goalSelector.addGoal(5, new net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal(this, 0.6, 0.02f));
        }
    }

    public static AttributeSupplier attributen() {
        return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 20).add(Attributes.MOVEMENT_SPEED, 0.18).build();
    }

    public String soort() {
        return soort;
    }

    public boolean guh() {
        return soort.endsWith("guh");
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(PLEK, "");
        b.define(RING, 1);
    }

    /** The spot id (stable: who fed it is stored per player on it). */
    public String plek() {
        return entityData.get(PLEK);
    }

    public int ring() {
        return entityData.get(RING);
    }

    public void zet(String plek, int ring, Vec3 thuis) {
        entityData.set(PLEK, plek);
        entityData.set(RING, ring);
        this.thuis = thuis;
    }

    @Override
    protected void registerGoals() {
        // (the goals are added in the constructor: registerGoals runs before the kind is known)
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            return;
        }
        if (soort.equals("gegrepen_guh") || guh()) {
            setDeltaMovement(0, soort.equals("gegrepen_guh") ? 0 : getDeltaMovement().y, 0);
        }
        if (!thuis.equals(Vec3.ZERO) && tickCount % 40 == 0 && position().distanceToSqr(thuis) > 16) {   // (stays by its spot)
            if (position().distanceToSqr(thuis) > 100) {
                snapTo(thuis.x, thuis.y, thuis.z, getYRot(), 0);
            } else {
                getNavigation().moveTo(thuis.x, thuis.y, thuis.z, 0.8);
            }
        }
    }

    /** Plays the happy jump on every client (it was just fed). */
    public void blij() {
        if (!level().isClientSide()) {
            triggerAnim("actie", "blij");
        }
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand == InteractionHand.MAIN_HAND && player instanceof ServerPlayer p && level() instanceof ServerLevel) {
            Z11Beestjes.klik(p, this);
            return InteractionResult.SUCCESS_SERVER;
        }
        return hand == InteractionHand.MAIN_HAND ? InteractionResult.SUCCESS : InteractionResult.PASS;
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        return false;   // (never hit: guhs and critters are never hurt)
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double d) {
        return false;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<Z11Beestje>("main", 4, state -> state.setAndContinue(state.isMoving() ? WALK : IDLE)));
        controllers.add(new AnimationController<Z11Beestje>("actie", 2, state -> PlayState.STOP).triggerableAnim("blij", BLIJ));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
