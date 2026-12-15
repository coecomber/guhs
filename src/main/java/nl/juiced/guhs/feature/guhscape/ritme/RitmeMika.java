package nl.juiced.guhs.feature.guhscape.ritme;

import java.util.UUID;

import javax.annotation.Nullable;

import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.object.PlayState;
import com.geckolib.util.GeckoLibUtil;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.guhscape.gevecht.GsMonsterStats;
import nl.juiced.guhs.feature.guhscape.gevecht.GsVechter;
import nl.juiced.guhs.feature.guhscape.ritme.RitmeKegel.Kant;

/**
 * The ritme-Mika: a big Mika (the Mika model drawn three times as large, {@code client.RitmeMikaRenderer}) that sits with its back
 * against the arena wall and slams left / middle / right on the beat ({@link RitmeArena}). It never walks or turns; its body tiles are
 * walls (barriers) so nobody stands under it. It has its own Levenspunten ({@link #hp}; the vanilla health is only a big buffer for
 * the red hurt flash) and is a {@link GsVechter}: players hit it with "Aanvallen". Only the player whose fight it is may attack it,
 * and only while the fight runs. Never saved (an arena fight does not survive a restart).
 * <p>
 * A {@link LivingEntity}, not a Mob: it needs no AI, and the kern turns every unknown Mob away in Guhscape, also on the client
 * (where entity tags are not known), so a Mob would never be drawn.
 */
public class RitmeMika extends LivingEntity implements GeoEntity, GsVechter {
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("animation.gs_ritme_mika.idle");
    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);

    public RitmeNiveau niveau = RitmeNiveau.MAKKELIJK;
    public int hp = RitmeNiveau.MAKKELIJK.hp;
    /** Whose fight this is. */
    @Nullable
    public UUID speler;
    /** May he be hit now (the fight runs)? */
    public boolean open;
    /** Where it sits (its feet, the middle of the body). */
    @Nullable
    private Vec3 plek;

    public RitmeMika(EntityType<? extends LivingEntity> type, Level level) {
        super(type, level);
        setNoGravity(true);
        noPhysics = true;
    }

    public static AttributeSupplier.Builder attributen() {
        return LivingEntity.createLivingAttributes().add(Attributes.MAX_HEALTH, 1000.0).add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
    }

    /** Sit here (feet), facing +z (south), for this level. */
    public void zet(Vec3 voeten, RitmeNiveau n, UUID wie) {
        plek = voeten;
        niveau = n;
        hp = n.hp;
        speler = wie;
        snapTo(voeten.x, voeten.y, voeten.z, 0f, 0f);
        kijkRecht();
    }

    private void kijkRecht() {
        setYRot(0f);
        setYBodyRot(0f);
        setYHeadRot(0f);
        yRotO = 0f;
        yBodyRotO = 0f;
        yHeadRotO = 0f;
        setXRot(0f);
    }

    @Override
    public HumanoidArm getMainArm() {
        return HumanoidArm.RIGHT;
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide() && plek != null && isAlive()) {
            setPos(plek.x, plek.y, plek.z);
            setDeltaMovement(Vec3.ZERO);
            kijkRecht();
        }
    }

    /** The slam animation for this side (started a tick before the slam: wind up, then down on the beat). */
    public void slag(Kant k) {
        triggerAnim("slag", k.id());
    }

    public boolean levend() {
        return isAlive() && hp > 0 && !isRemoved();
    }

    // =====================================================================================================================
    // GsVechter
    // =====================================================================================================================

    @Override
    public GsMonsterStats gsStats() {
        return new GsMonsterStats("entity.guhs.gs_ritme_mika", niveau.level, niveau.hp, 1, 1, 1, 1, 1, 0, 0, 0, 0, 0);
    }

    @Override
    public int gsHp() {
        return hp;
    }

    @Override
    public void gsZetHp(int nieuw) {
        hp = Math.max(0, nieuw);
    }

    @Override
    public boolean gsAanvalbaar(ServerPlayer p) {
        return open && levend() && p.getUUID().equals(speler);
    }

    /** The frame's (0, 0) of the slot this Mika stands in. */
    private net.minecraft.core.BlockPos anker() {
        int slot = RitmeArena.slotVan(blockPosition());
        return slot < 0 ? blockPosition() : RitmeArena.anker(slot);
    }

    /** Melee only along a side of the body, not at a corner (RitmeKegel). */
    @Override
    public boolean gsMeleePlek(net.minecraft.core.BlockPos t, net.minecraft.core.BlockPos tile) {
        net.minecraft.core.BlockPos a = anker();
        return RitmeKegel.melee(t.getX() - a.getX(), t.getZ() - a.getZ());
    }

    /** Bows and spells measure to the nearest tile of the 3x5 body. */
    @Override
    public int gsAfstand(net.minecraft.core.BlockPos t, net.minecraft.core.BlockPos tile) {
        net.minecraft.core.BlockPos a = anker();
        int x = t.getX() - a.getX(), z = t.getZ() - a.getZ();
        int dx = Math.max(Math.abs(x) - RitmeKegel.LIJF_X, 0);
        int dz = Math.max(Math.max(RitmeKegel.LIJF_Z0 - z, z - RitmeKegel.LIJF_Z1), 0);
        return Math.max(dx, dz);
    }

    /** Clicked during the countdown: walk there and hit as soon as it starts. */
    @Override
    public boolean gsEvenWachten(ServerPlayer p) {
        return levend() && p.getUUID().equals(speler);
    }

    /** Practice: no XP. */
    @Override
    public boolean gsGeeftXp() {
        return false;
    }

    @Override
    public void gsGeraakt(ServerPlayer door, int schade) {
        if (schade > 0 && level() instanceof ServerLevel sl) {
            invulnerableTime = 0;
            hurtServer(sl, sl.damageSources().generic(), 0.01f);   // (only the red flash)
            setHealth(getMaxHealth());
        }
    }

    @Override
    public void gsDood(ServerPlayer doder) {
        RitmeArena.mikaVerslagen(this, doder);
    }

    /** Falls over (the vanilla tilt, no poof) and is gone a second later. */
    public void val() {
        if (level() instanceof ServerLevel sl && isAlive()) {
            invulnerableTime = 0;
            hurtServer(sl, sl.damageSources().generic(), Float.MAX_VALUE);
        }
    }

    // =====================================================================================================================
    // a statue that only RitmeArena moves
    // =====================================================================================================================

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
    protected int getBaseExperienceReward(ServerLevel level) {
        return 0;
    }

    @Override
    protected boolean shouldDropLoot(ServerLevel level) {
        return false;
    }

    @Override
    protected void tickDeath() {
        deathTime++;
        if (deathTime >= 20 && !level().isClientSide() && !isRemoved()) {
            remove(RemovalReason.KILLED);
        }
    }

    @Override
    public boolean isInvulnerableTo(ServerLevel level, DamageSource source) {
        return false;
    }

    // =====================================================================================================================
    // GeckoLib
    // =====================================================================================================================

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>("main", 4, state -> state.setAndContinue(IDLE)));
        AnimationController<RitmeMika> slag = new AnimationController<>("slag", 0, state -> PlayState.STOP);
        for (Kant k : Kant.values()) {
            slag.triggerableAnim(k.id(), RawAnimation.begin().thenPlay("animation.gs_ritme_mika.slag_" + k.id()));
        }
        controllers.add(slag);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return geoCache;
    }
}
