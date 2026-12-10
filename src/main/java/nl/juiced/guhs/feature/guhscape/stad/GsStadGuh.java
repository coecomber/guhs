package nl.juiced.guhs.feature.guhscape.stad;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import nl.juiced.guhs.entity.GuhEntity;

/**
 * A townsguh of Knabbelstede (placeholder NPC, Guhscape): the real guh model with existing clothes (drawn by GuhRenderer), standing at
 * its spot. It looks at players, never moves, is never tamed, fed, pushed, leashed or hurt (guhs are never enemies or targets), and is
 * never saved: {@link GsStadNpcs} puts it back whenever its chunk is loaded. Talking ({@link GsStadNpcs#praat}) gives one sample line.
 * Which NPC it is: {@link #npcId} (server side), its name is the custom name (synced).
 */
public class GsStadGuh extends GuhEntity {
    /** The NPC id ("" = not set up). Server side. */
    String npcId = "";
    @Nullable
    BlockPos thuis;

    public GsStadGuh(EntityType<? extends TamableAnimal> type, Level level) {
        super(type, level);
        this.setPersistenceRequired();
    }

    public String npcId() {
        return npcId;
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new LookAtPlayerGoal(this, Player.class, 8f));
        this.goalSelector.addGoal(2, new RandomLookAroundGoal(this));
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand == InteractionHand.MAIN_HAND && !this.level().isClientSide() && player instanceof ServerPlayer sp) {
            GsStadNpcs.zeg(sp, this);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.level().isClientSide() && this.tickCount % 40 == 11 && thuis != null
                && distanceToSqr(thuis.getX() + 0.5, thuis.getY(), thuis.getZ() + 0.5) > 2.25) {
            snapTo(thuis.getX() + 0.5, thuis.getY(), thuis.getZ() + 0.5);   // (back to its spot)
        }
    }

    // --- never anybody's, never hurt, never moved, never saved ---------------------------------------------------------------

    @Override
    public void onOwnerTap(Player player) {
    }

    @Override
    public void onLaunchPressed(Player rider) {
    }

    @Override
    public boolean isInvulnerableTo(ServerLevel serverLevel, DamageSource source) {
        return !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY);
    }

    @Override
    protected void dropEquipment(ServerLevel serverLevel) {
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return false;
    }

    @Override
    public boolean canBeLeashed() {
        return false;
    }

    @Override
    public boolean isSaddleable() {
        return false;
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
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    public boolean shouldShowName() {
        return true;
    }
}
