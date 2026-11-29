package nl.juiced.guhs.feature.vadsrijk.piep.wezens;

import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.util.GeckoLibUtil;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.InterpolationHandler;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.npc.NpcApi;

/**
 * A soap bubble of the Bellendraakje ({@code guhs:pp_zeepbel}): drifts up for a while and pops by itself, or earlier when a player
 * walks into it, clicks it or hits it ({@code meld pp:bel_geplopt}). No effect on the player, never saved; at most {@link #MAX} in a level.
 */
public class PpZeepbel extends Entity implements GeoEntity {
    public static final int MAX = 12;
    private static final EntityDataAccessor<Float> MAAT = SynchedEntityData.defineId(PpZeepbel.class, EntityDataSerializers.FLOAT);
    private static final RawAnimation WIEBEL = RawAnimation.begin().thenLoop("idle");
    private static int over;
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final InterpolationHandler interpolatie = new InterpolationHandler(this);
    private Vec3 drift = Vec3.ZERO;
    private int leven = 160;

    public PpZeepbel(EntityType<? extends PpZeepbel> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        setNoGravity(true);
    }

    /** Server: blows one bubble (nothing when there are enough already). */
    static boolean blaas(ServerLevel sl, Vec3 waar, Vec3 richting) {
        if (PpBewoners.bellen(sl) >= MAX) {
            return false;
        }
        PpZeepbel b = PpWezens.ZEEPBEL.get().create(sl, net.minecraft.world.entity.EntitySpawnReason.EVENT);
        if (b == null) {
            return false;
        }
        var r = sl.getRandom();
        b.entityData.set(MAAT, 0.5f + r.nextFloat() * 0.7f);
        b.drift = new Vec3(richting.x * 0.05 + (r.nextDouble() - 0.5) * 0.03, 0.022 + r.nextDouble() * 0.015, richting.z * 0.05 + (r.nextDouble() - 0.5) * 0.03);
        b.leven = 100 + r.nextInt(100);
        b.snapTo(waar.x, waar.y, waar.z, 0, 0);
        if (sl.addFreshEntity(b)) {
            PpBewoners.bel(b);
            return true;
        }
        return false;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        b.define(MAAT, 1f);
    }

    public float maat() {
        return entityData.get(MAAT);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            interpolatie.interpolate();
            return;
        }
        double t = tickCount * 0.12 + getId();
        setPos(getX() + drift.x + Math.sin(t) * 0.008, getY() + drift.y, getZ() + drift.z + Math.cos(t * 0.8) * 0.008);
        drift = new Vec3(drift.x * 0.985, drift.y, drift.z * 0.985);
        if (tickCount > leven || !level().getBlockState(blockPosition()).getCollisionShape(level(), blockPosition()).isEmpty()) {
            plop(null);
            return;
        }
        if (tickCount > 8 && tickCount % 2 == 0) {
            for (Player p : level().players()) {
                if (!p.isSpectator() && p instanceof ServerPlayer sp && p.getBoundingBox().inflate(0.15).intersects(getBoundingBox())) {
                    plop(sp);
                    return;
                }
            }
        }
    }

    void plop(@javax.annotation.Nullable ServerPlayer p) {
        if (isRemoved() || !(level() instanceof ServerLevel sl)) {
            return;
        }
        sl.sendParticles(ParticleTypes.BUBBLE_POP, getX(), getY() + 0.3, getZ(), 6, 0.15, 0.15, 0.15, 0.02);
        if (p != null) {
            sl.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 0.3, getZ(), 3, 0.15, 0.15, 0.15, 0.02);
            sl.playSound(null, blockPosition(), SoundEvents.BUBBLE_POP, SoundSource.NEUTRAL, 0.8f, 1.1f + (over++ % 6) * 0.12f);
            NpcApi.meld(p, "pp", "bel_geplopt");
        } else {
            sl.playSound(null, blockPosition(), SoundEvents.BUBBLE_POP, SoundSource.NEUTRAL, 0.3f, 1.6f);
        }
        discard();
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand, Vec3 location) {
        if (player instanceof ServerPlayer p) {
            plop(p);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public boolean skipAttackInteraction(Entity bron) {
        if (bron instanceof ServerPlayer p) {
            plop(p);
        }
        return true;
    }

    @Override
    public boolean isPickable() {
        return !isRemoved();
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        return false;
    }

    @Override
    public InterpolationHandler getInterpolation() {
        return interpolatie;
    }

    @Override
    protected void readAdditionalSaveData(ValueInput in) {
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput out) {
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<PpZeepbel>("anim", 0, s -> s.setAndContinue(WIEBEL)));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
