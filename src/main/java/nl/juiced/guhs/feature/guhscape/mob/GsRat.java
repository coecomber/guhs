package nl.juiced.guhs.feature.guhscape.mob;

import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.util.GeckoLibUtil;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * The Guhscape rat (SKILLS 25, Knabbelstede), with the monster framework's rules ({@link GsMonsterSoort#RAT}). Golf 4: the models
 * session's {@code rattenzwerm_ratje} model without its cork hat (drawn by {@code mob/model/client/GsModelRenderer}; it was a grey
 * pieppiepmuisje). Also the base of the riool's rats (which keep their own renderer and controllers).
 */
public class GsRat extends PathfinderMob implements GsMonsterEntity, GeoEntity {
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final GsMonsterBrein brein;

    public GsRat(EntityType<? extends PathfinderMob> type, Level level) {
        this(type, level, GsMonsterSoort.RAT);
    }

    protected GsRat(EntityType<? extends PathfinderMob> type, Level level, GsMonsterSoort soort) {
        super(type, level);
        this.brein = new GsMonsterBrein(this, soort);
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder attributen() {
        return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 1000.0).add(Attributes.MOVEMENT_SPEED, 0.25);
    }

    @Override
    public GsMonsterBrein gsBrein() {
        return brein;
    }

    /** Only the test area's own rat type (the riool's rats trigger their own animations). */
    private boolean eigenType() {
        return getType() == nl.juiced.guhs.feature.guhscape.gevecht.GsGevechtFeature.RAT.get();
    }

    @Override
    public void gsAanvalStart(GsMonsterSoort.Aanval a) {
        GsMonsterEntity.super.gsAanvalStart(a);
        if (eigenType()) {
            triggerAnim(nl.juiced.guhs.feature.guhscape.mob.model.GsModelAnim.ACTIE, "aanval_melee");
        }
    }

    @Override
    public void gsGeraakt(net.minecraft.server.level.ServerPlayer door, int schade) {
        GsMonsterEntity.super.gsGeraakt(door, schade);
        if (eigenType() && schade > 0 && brein.levend()) {
            triggerAnim(nl.juiced.guhs.feature.guhscape.mob.model.GsModelAnim.ACTIE, "geraakt");
        }
    }

    @Override
    public SoundEvent gsAanvalSound() {
        return SoundEvents.SILVERFISH_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(net.minecraft.world.damagesource.DamageSource source) {
        return SoundEvents.SILVERFISH_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.SILVERFISH_DEATH;
    }

    @Override
    protected void registerGoals() {
    }

    @Override
    public void tick() {
        super.tick();
        brein.serverTick();
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void pushEntities() {
    }

    @Override
    public boolean isPushedByFluid() {
        return false;
    }

    @Override
    public void push(Entity entity) {
    }

    @Override
    public boolean removeWhenFarAway(double distSqr) {
        return false;
    }

    @Override
    protected int getBaseExperienceReward(ServerLevel level) {
        return 0;
    }

    @Override
    protected boolean shouldDropLoot(ServerLevel level) {
        return false;
    }

    @Override
    protected void tickDeath() {
        brein.tickDood();
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput out) {
        super.addAdditionalSaveData(out);
        brein.schrijf(out);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput in) {
        super.readAdditionalSaveData(in);
        brein.lees(in);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        nl.juiced.guhs.feature.guhscape.mob.model.GsModelAnim.standaard(this, controllers,
                nl.juiced.guhs.feature.guhscape.mob.model.GsModelData.model("rattenzwerm_ratje"));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
