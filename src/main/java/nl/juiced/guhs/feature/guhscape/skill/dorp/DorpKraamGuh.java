package nl.juiced.guhs.feature.guhscape.skill.dorp;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import nl.juiced.guhs.entity.GuhEntity;
import nl.juiced.guhs.feature.emotes.Emote;
import nl.juiced.guhs.feature.emotes.GuhEmotes;

/**
 * The guh behind a stall (Dieverij): a townsguh (the real guh model, GuhRenderer) that keeps an eye on its wares. Guhs are never a
 * target: you can't rob, hurt or push it. It looks over its counter for a while ({@link #kijkt()}), then turns round to rummage in
 * its crates (yawning now and then) and you have a chance. Seen stealing = it shouts and chases you off ({@link Dieverij#wegjagen}).
 * Never saved: {@link DorpBouw} puts it back.
 */
public class DorpKraamGuh extends GuhEntity {
    @Nullable
    BlockPos thuis;
    Direction kant = Direction.EAST;
    String plek = "";
    private boolean kijkt = true;
    private long wisselOp;

    public DorpKraamGuh(EntityType<? extends TamableAnimal> type, Level level) {
        super(type, level);
        this.setPersistenceRequired();
    }

    /** Is it watching its counter right now? */
    public boolean kijkt() {
        return kijkt;
    }

    /** Test helper / the "boos" moment: watch for a while (after catching a thief it keeps an eye out longer). */
    public void zetKijkt(boolean k, int gsTicks) {
        kijkt = k;
        wisselOp = level().getGameTime() + gsTicks * 12L;
        richt();
    }

    void boos() {
        zetKijkt(true, 12);
        emotes.start(Emote.SCHRIKKEN, false, GuhEmotes.Source.SELF);
    }

    private void richt() {
        float yaw = kijkt ? kant.toYRot() : kant.getOpposite().toYRot();
        setYRot(yaw);
        setYHeadRot(yaw);
        setYBodyRot(yaw);
    }

    @Override
    protected void registerGoals() {
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            return;
        }
        long t = level().getGameTime();
        if (t >= wisselOp) {
            kijkt = !kijkt;
            // watching 6-12 game ticks, rummaging 6-14
            wisselOp = t + (kijkt ? 6 + random.nextInt(7) : 6 + random.nextInt(9)) * 12L;
            if (!kijkt && random.nextInt(3) == 0) {
                emotes.start(Emote.GAPEN, false, GuhEmotes.Source.SELF);
            }
        }
        richt();
        if (tickCount % 40 == 11 && thuis != null && distanceToSqr(thuis.getX() + 0.5, thuis.getY(), thuis.getZ() + 0.5) > 0.5) {
            snapTo(thuis.getX() + 0.5, thuis.getY(), thuis.getZ() + 0.5);
        }
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        return InteractionResult.PASS;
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
