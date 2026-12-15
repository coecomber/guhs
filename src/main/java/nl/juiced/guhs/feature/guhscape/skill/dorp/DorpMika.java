package nl.juiced.guhs.feature.guhscape.skill.dorp;

import javax.annotation.Nullable;

import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.object.PlayState;
import com.geckolib.util.GeckoLibUtil;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/**
 * A louche Mika of Guhscape (Dieverij, SKILLS 18): stands about looking shifty, never fights (the Mika's of Dieverij are only louche),
 * can't be hurt, pushed or led away, and is never saved: {@link DorpBouw} puts it back whenever its spot is loaded. Its kind
 * ({@link Dieverij.MikaSoort}, synced) gives its name, level, loot and look. "Zakkenrollen" in the menu (client: DorpClient).
 */
public class DorpMika extends PathfinderMob implements GeoEntity {
    private static final EntityDataAccessor<Integer> DATA_SOORT = SynchedEntityData.defineId(DorpMika.class, EntityDataSerializers.INT);
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("animation.guh.idle");
    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
    @Nullable
    BlockPos thuis;
    String plek = "";
    private long staanTot;

    public DorpMika(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        setPersistenceRequired();
        setCustomNameVisible(true);
    }

    public static AttributeSupplier.Builder attributen() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 20.0).add(Attributes.MOVEMENT_SPEED, 0.0).add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_SOORT, 0);
    }

    public Dieverij.MikaSoort soort() {
        return Dieverij.MikaSoort.van(entityData.get(DATA_SOORT));
    }

    void zetSoort(Dieverij.MikaSoort s) {
        entityData.set(DATA_SOORT, s.ordinal());
        setCustomName(Component.translatable(s.naamSleutel()));
    }

    /** Stands still a moment (it is being robbed). */
    void blijfStaan(int gsTicks) {
        staanTot = level().getGameTime() + gsTicks * 12L;
        getNavigation().stop();
    }

    /** Caught a thief: turns to them, an angry puff. */
    void betrapt(ServerPlayer p) {
        getLookControl().setLookAt(p);
        lookAt(p, 180f, 90f);
        if (level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.ANGRY_VILLAGER, getX(), getY() + 1.0, getZ(), 3, 0.25, 0.1, 0.25, 0.0);
        }
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new LookAtPlayerGoal(this, Player.class, 6f));
        this.goalSelector.addGoal(2, new RandomLookAroundGoal(this));
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide() && tickCount % 40 == 13 && thuis != null
                && distanceToSqr(thuis.getX() + 0.5, thuis.getY(), thuis.getZ() + 0.5) > 2.25) {
            snapTo(thuis.getX() + 0.5, thuis.getY(), thuis.getZ() + 0.5);
        }
    }

    // --- louche, not a fighter: never hurt, pushed, led away or saved ---------------------------------------------------------

    @Override
    public boolean isInvulnerableTo(ServerLevel level, DamageSource source) {
        return !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY);
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public void push(Entity entity) {
    }

    @Override
    protected void doPush(Entity entity) {
    }

    @Override
    public boolean canBeLeashed() {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>("main", 5, state -> state.setAndContinue(IDLE)));
        controllers.add(new AnimationController<>("actie", 0, state -> PlayState.STOP)
                .triggerableAnim("schrik", RawAnimation.begin().thenPlay("animation.guh.emote_schrikken")));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return geoCache;
    }
}
