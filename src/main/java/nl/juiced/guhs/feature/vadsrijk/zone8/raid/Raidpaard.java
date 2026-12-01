package nl.juiced.guhs.feature.vadsrijk.zone8.raid;

import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.economie.RijdierEntity;
import nl.juiced.guhs.feature.vadsrijk.economie.RijdierSoort;
import nl.juiced.guhs.feature.vadsrijk.zone8.rijdieren.lijn.Vastzittend;

/**
 * Z8-RAID stop 1: the horse of the chase ({@link RaidRit}): the rider's own Ridderpaard (his look, his coat of arms), or a pony of the
 * stable when he has none. It gallops west all the time (the world runs past); the rider moves it round the castle with the walk keys (the
 * way he looks), jumps with space and slowly falls behind when he does nothing. It stays within the width of its line and never touches a
 * block; no sneaking off ({@link Vastzittend}). Not a mount of the collection: no owner, no xp, never saved, gone when its rider is.
 */
public class Raidpaard extends RijdierEntity implements Vastzittend {
    static final double TOP = 0.55, ACC = 0.07, DRIFT = 0.05;
    private static final RawAnimation GALOP = RawAnimation.begin().thenLoop("ren");
    private double vx, vy, vz;
    private int stil, leeg;
    /** (server) the ground height, the line it may not leave (null = free); may the rider get off now. */
    double grond = Double.NaN;
    RaidRit.Rit rit;
    boolean uit;
    /** Gametests: these keys instead of the client's (forward, strafe left = +1, jump). */
    public float[] testToetsen;

    public Raidpaard(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        setNoGravity(true);
        setNoAi(true);
        this.noPhysics = true;
    }

    @Override
    public RijdierSoort soort() {
        return RijdierSoort.RIDDERPAARD;
    }

    @Override
    public boolean magAf() {
        return uit;
    }

    @Override
    protected boolean opSpoor() {
        return true;
    }

    @Override
    public LivingEntity getControllingPassenger() {
        return null;   // (the server moves it by the rider's keys)
    }

    /** Ran into something: thrown back and slow for a moment. */
    public void bots() {
        vx = 0.55;
        vz *= 0.2;
        stil = 16;
        if (level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.POOF, getX(), getY() + 1, getZ(), 12, 0.6, 0.6, 0.6, 0.05);
            sl.playSound(null, blockPosition(), SoundEvents.HORSE_LAND, SoundSource.NEUTRAL, 1.2f, 0.8f);
        }
    }

    public boolean inLucht() {
        return getY() > grond + 0.35;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            if (tickCount % 3 == 0) {
                level().addParticle(ParticleTypes.DUST_PLUME, getX() + 1.4, getY() + 0.1, getZ() + (random.nextDouble() - 0.5), 0.35, 0.03, 0);
            }
            return;
        }
        if (Double.isNaN(grond)) {
            grond = getY();
        }
        ServerPlayer p = getFirstPassenger() instanceof ServerPlayer sp ? sp : null;
        if (p == null) {
            if (++leeg > 40) {
                uit = true;
                discard();
            }
            return;
        }
        leeg = 0;
        float voor = 0, links = 0;
        boolean spring;
        if (testToetsen != null) {
            voor = testToetsen[0];
            links = testToetsen[1];
            spring = testToetsen[2] > 0;
        } else {
            Input in = p.getLastClientInput();
            voor = (in.forward() ? 1 : 0) - (in.backward() ? 1 : 0);
            links = (in.left() ? 1 : 0) - (in.right() ? 1 : 0);
            spring = in.jump();
        }
        rij(p, voor, links, spring);
        if (tickCount % 9 == 0) {
            level().playSound(null, getX(), getY(), getZ(), SoundEvents.HORSE_GALLOP, SoundSource.NEUTRAL, 0.35f, 1.0f);
        }
    }

    private void rij(ServerPlayer p, float voor, float links, boolean spring) {
        if (stil > 0) {
            stil--;
            voor = 0;
            links = 0;
        }
        double yaw = Math.toRadians(p.getYRot());
        double wx = -Math.sin(yaw) * voor + Math.cos(yaw) * links, wz = Math.cos(yaw) * voor + Math.sin(yaw) * links;
        double len = Math.sqrt(wx * wx + wz * wz);
        if (len > 1e-3) {
            wx /= Math.max(1, len);
            wz /= Math.max(1, len);
        }
        double top = TOP * (1 + Math.min(0.4, Math.max(0, p.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED) - 0.1)));
        vx += (wx * top - vx) * ACC * 2;
        vz += (wz * top - vz) * ACC * 2;
        double x = getX() + vx + (len < 1e-3 ? DRIFT : 0), z = getZ() + vz;
        if (rit != null) {
            Vec3 v = rit.binnen(new Vec3(x, 0, z));
            if (Math.abs(v.x - x) > 1e-4) {
                vx *= 0.3;
            }
            if (Math.abs(v.z - z) > 1e-4) {
                vz *= 0.3;
            }
            x = v.x;
            z = v.z;
        }
        double y = getY();
        if (y <= grond + 1e-3) {
            y = grond;
            vy = spring ? 0.46 : 0;
        } else {
            vy -= 0.055;
        }
        y = Math.max(grond, y + vy);
        setDeltaMovement(Vec3.ZERO);
        setPos(x, y, z);
        float kijk = 90 + (float) Mth.clamp(-vz * 60, -35, 35);
        setYRot(kijk);
        this.yBodyRot = kijk;
        this.yHeadRot = kijk;
        resetFallDistance();
        p.resetFallDistance();
    }

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        return passenger instanceof Player && getPassengers().isEmpty();
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double d) {
        return d < 160 * 160;
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        return false;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    public boolean isInvulnerableTo(ServerLevel level, DamageSource source) {
        return true;
    }

    @Override
    public boolean canBeCollidedWith(@javax.annotation.Nullable Entity other) {
        return false;
    }

    @Override
    public boolean isAttackable() {
        return false;
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        return InteractionResult.PASS;
    }

    @Override
    public void checkDespawn() {
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<Raidpaard>("loop", 4, state -> state.setAndContinue(GALOP)));   // (it stands still in the world: always galloping)
    }
}
