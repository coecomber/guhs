package nl.juiced.guhs.feature.guhscape.mob;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.chicken.Chicken;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/**
 * The Guhscape chicken: the vanilla chicken's looks, the monster framework's rules ({@link GsMonsterBrein}, {@link GsMonsterSoort#KIP}):
 * it wanders in its pen, pecks back when attacked, really dies (the vanilla tilt, no poof) and leaves bones, a raw chicken and
 * sometimes feathers. No eggs, no AI goals, nobody can push it.
 */
public class GsKip extends Chicken implements GsMonsterEntity {
    /** Its stats, for older code (the real numbers are in {@link GsMonsterSoort#KIP}). */
    public static final int MAX_HP = 3, LEVEL = 1;

    private final GsMonsterBrein brein = new GsMonsterBrein(this, GsMonsterSoort.KIP);

    public GsKip(EntityType<? extends Chicken> type, Level level) {
        super(type, level);
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder attributen() {
        return Chicken.createAttributes().add(Attributes.MAX_HEALTH, 1000.0);
    }

    @Override
    public GsMonsterBrein gsBrein() {
        return brein;
    }

    @Override
    public SoundEvent gsAanvalSound() {
        return SoundEvents.CHICKEN_STEP.value();
    }

    // older callers
    public BlockPos tile() {
        return brein.tile();
    }

    public boolean levend() {
        return brein.levend();
    }

    @Nullable
    public BlockPos thuis() {
        return brein.thuis;
    }

    public void kijkNaar(Vec3 p) {
        brein.kijkNaar(p);
    }

    @Override
    protected void registerGoals() {
        // (no goals: it acts in game ticks, GsMonsterBrein)
    }

    @Override
    public void tick() {
        eggTime = 6000;   // (never lays eggs)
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
        return false;   // (its drops come from the brain, on its tile, when the body is gone)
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
