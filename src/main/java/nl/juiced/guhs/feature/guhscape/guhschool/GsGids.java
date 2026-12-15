package nl.juiced.guhs.feature.guhscape.guhschool;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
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
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import nl.juiced.guhs.entity.GuhEntity;

/**
 * A guide of the Guhschool (Guhscape tutorial island): the real guh model with existing clothes (GuhRenderer), standing at its
 * station. Like Knabbelstede's townsguhs it looks at players, never moves, is never tamed, fed, pushed, leashed or hurt (guhs are
 * never enemies or targets) and is never saved: {@link GsGidsen} puts it back whenever its chunk is loaded. Which guide it is:
 * {@link #gidsId()} (synced, so the client menu knows who it is: "Overslaan" on Juf Wijsvinger).
 */
public class GsGids extends GuhEntity {
    private static final EntityDataAccessor<String> GIDS = SynchedEntityData.defineId(GsGids.class, EntityDataSerializers.STRING);
    @Nullable
    BlockPos thuis;

    public GsGids(EntityType<? extends TamableAnimal> type, Level level) {
        super(type, level);
        this.setPersistenceRequired();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(GIDS, "");
    }

    public String gidsId() {
        return this.entityData.get(GIDS);
    }

    void zetGids(String id) {
        this.entityData.set(GIDS, id);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new LookAtPlayerGoal(this, Player.class, 8f));
        this.goalSelector.addGoal(2, new RandomLookAroundGoal(this));
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand == InteractionHand.MAIN_HAND && !this.level().isClientSide() && player instanceof ServerPlayer sp) {
            GsGidsen.zeg(sp, this);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.level().isClientSide() && this.tickCount % 40 == 13 && thuis != null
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
