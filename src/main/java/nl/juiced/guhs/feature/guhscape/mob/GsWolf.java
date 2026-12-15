package nl.juiced.guhs.feature.guhscape.mob;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * The Guhscape wolf (SKILLS 25, cb 18, Knorrewoud): the vanilla wolf's look, always with its angry face, the framework's rules
 * ({@link GsMonsterSoort#WOLF}). It can't be tamed, fed or sat down.
 */
public class GsWolf extends Wolf implements GsMonsterEntity {
    private final GsMonsterBrein brein = new GsMonsterBrein(this, GsMonsterSoort.WOLF);

    public GsWolf(EntityType<? extends Wolf> type, Level level) {
        super(type, level);
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder attributen() {
        return Wolf.createAttributes().add(Attributes.MAX_HEALTH, 1000.0);
    }

    @Override
    public GsMonsterBrein gsBrein() {
        return brein;
    }

    @Override
    public SoundEvent gsAanvalSound() {
        return SoundEvents.FOX_BITE;
    }

    @Override
    public boolean isAngry() {
        return true;
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        return InteractionResult.PASS;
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
}
