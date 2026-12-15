package nl.juiced.guhs.feature.guhscape.mob;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.skeleton.AbstractSkeleton;
import net.minecraft.world.entity.monster.skeleton.Bogged;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * The Distelkobold (SKILLS 25, cb 7, Knabbelstede's wild edge): a small mossy, thistly creature (the vanilla bogged look, drawn at
 * 70 %) that throws prickly magic from 5 tiles ({@link GsMonsterSoort#DISTELKOBOLD}): the first monster where "Scherm tegen
 * Toverij" helps. Weak to melee.
 */
public class GsDistelkobold extends Bogged implements GsMonsterEntity {
    private final GsMonsterBrein brein = new GsMonsterBrein(this, GsMonsterSoort.DISTELKOBOLD);

    public GsDistelkobold(EntityType<? extends Bogged> type, Level level) {
        super(type, level);
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder attributen() {
        return AbstractSkeleton.createAttributes().add(Attributes.MAX_HEALTH, 1000.0);
    }

    @Override
    public GsMonsterBrein gsBrein() {
        return brein;
    }

    @Override
    public SoundEvent gsAanvalSound() {
        return SoundEvents.EVOKER_CAST_SPELL;
    }

    @Override
    protected void registerGoals() {
    }

    @Override
    public void reassessWeaponGoal() {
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
}
