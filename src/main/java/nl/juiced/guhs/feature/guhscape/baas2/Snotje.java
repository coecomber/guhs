package nl.juiced.guhs.feature.guhscape.baas2;

import java.util.UUID;

import javax.annotation.Nullable;

import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.object.PlayState;
import com.geckolib.util.GeckoLibUtil;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.guhscape.gevecht.GsAanvalType;
import nl.juiced.guhs.feature.guhscape.gevecht.GsMonsterStats;
import nl.juiced.guhs.feature.guhscape.gevecht.GsUitrusting;
import nl.juiced.guhs.feature.guhscape.gevecht.GsVechter;
import nl.juiced.guhs.feature.guhscape.gevecht.GsWapenSoort;
import nl.juiced.guhs.feature.guhscape.kern.GsBeweging;
import nl.juiced.guhs.feature.guhscape.kern.GsTick;
import nl.juiced.guhs.feature.guhscape.mob.GsGevecht;

/**
 * Snotje (model {@code snotje}): the helper of {@link Hatsjoerak}'s sneeze. Lands about 10 tiles from the frozen guh ({@code landen}),
 * hops to it one tile a tick ({@code loop}) and, next to it, swells up and pops ({@code ontplof}, 2 ticks: typeless damage, 60 at full
 * Levenspunten, less when it was hurt). One spell or one melee hit that lands destroys it at once ({@code dood}); arrows only hurt it.
 * Ticked by its dragon; never saved.
 */
public class Snotje extends PathfinderMob implements GeoEntity, GsVechter {
    public static final GsMonsterStats STATS = new GsMonsterStats("entity.guhs.gs_snotje", 40, 38, 1, 1, 1, 1, 1, 0, 0, 0, 0, 0);
    public static final int MAX_PLOF = 60, PLOF_TICKS = 2;
    private static final EntityDataAccessor<Integer> HOUDING = SynchedEntityData.defineId(Snotje.class, EntityDataSerializers.INT);
    public static final int HUPT = 0, ZWELT = 1, DOOD = 2;

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    public int hp = STATS.maxHp();
    @Nullable
    public UUID doel;
    public BlockPos tile = BlockPos.ZERO;
    /** -1 hopping; else the game tick it pops. */
    public long plofOp = -1;
    public long weg = -1;
    public boolean klaar;
    /** The game tick being worked off (its dragon's). */
    public long nuTick;
    private Vec3 van = Vec3.ZERO, naar = Vec3.ZERO;
    private int stapTicks;

    public Snotje(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder attributen() {
        return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 1000.0).add(Attributes.MOVEMENT_SPEED, 0.25);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(HOUDING, HUPT);
    }

    public int houding() {
        return entityData.get(HOUDING);
    }

    public void zetOp(BlockPos t) {
        tile = t.immutable();
        naar = GsBeweging.stand(level(), t);
        van = naar;
        stapTicks = 0;
        setPos(naar.x, naar.y, naar.z);
    }

    private void loopNaar(BlockPos t) {
        van = position();
        tile = t.immutable();
        naar = GsBeweging.stand(level(), t);
        stapTicks = GsTick.SERVER_TICKS;
        double dx = naar.x - van.x, dz = naar.z - van.z;
        if (dx * dx + dz * dz > 1e-6) {
            float yaw = (float) (Mth.atan2(dz, dx) * (180.0 / Math.PI)) - 90f;
            setYRot(yaw);
            setYBodyRot(yaw);
            setYHeadRot(yaw);
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide() || tile == BlockPos.ZERO) {
            return;
        }
        Vec3 p;
        if (stapTicks > 0) {
            stapTicks--;
            p = van.lerp(naar, 1.0 - stapTicks / (double) GsTick.SERVER_TICKS);
        } else {
            p = naar;
        }
        setPos(p.x, p.y, p.z);
        setDeltaMovement(Vec3.ZERO);
    }

    /** One game tick (from its dragon): hop to the guh, swell, pop. */
    public void spelTick(ServerLevel level, Baas2Arena arena, long nu) {
        nuTick = nu;
        if (klaar) {
            return;
        }
        if (houding() == DOOD) {
            if (nu >= weg) {
                klaar = true;
                discard();
            }
            return;
        }
        ServerPlayer p = doel == null ? null : level.getServer().getPlayerList().getPlayer(doel);
        if (p == null || p.level() != level || !arena.binnen(GsTick.loper(p).tile) || GsGevecht.hp(p) <= 0) {
            klaar = true;   // (its guh is gone: it melts)
            level.sendParticles(ParticleTypes.ITEM_SNOWBALL, getX(), getY() + 0.3, getZ(), 12, 0.2, 0.2, 0.2, 0.05);
            discard();
            return;
        }
        BlockPos pt = GsTick.loper(p).tile;
        if (plofOp >= 0) {
            if (nu >= plofOp) {
                plof(level, arena);
            }
            return;
        }
        if (Math.max(Math.abs(pt.getX() - tile.getX()), Math.abs(pt.getZ() - tile.getZ())) <= 1) {
            plofOp = nu + PLOF_TICKS;
            entityData.set(HOUDING, ZWELT);
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.CREEPER_PRIMED, SoundSource.HOSTILE, 1.0f, 1.6f);
            return;
        }
        int dx = Integer.signum(pt.getX() - tile.getX()), dz = Integer.signum(pt.getZ() - tile.getZ());
        for (int[] d : new int[][] {{dx, dz}, {dx, 0}, {0, dz}}) {
            BlockPos q = tile.offset(d[0], 0, d[1]);
            if ((d[0] != 0 || d[1] != 0) && arena.vloer(q)) {
                loopNaar(q);
                break;
            }
        }
    }

    /** Pop: typeless damage (60 x what is left of it) on its guh and whoever stands next to it. */
    private void plof(ServerLevel level, Baas2Arena arena) {
        klaar = true;
        int d = Math.round(MAX_PLOF * hp / (float) STATS.maxHp());
        for (ServerPlayer s : level.players()) {
            BlockPos t = GsTick.loper(s).tile;
            if (arena.binnen(t) && GsGevecht.hp(s) > 0 && Math.max(Math.abs(t.getX() - tile.getX()), Math.abs(t.getZ() - tile.getZ())) <= 1) {
                Baas2.raak(s, this, d, GsAanvalType.ONWEERBAAR);
            }
        }
        level.sendParticles(ParticleTypes.ITEM_SLIME, getX(), getY() + 0.4, getZ(), 40, 0.6, 0.4, 0.6, 0.2);
        level.sendParticles(ParticleTypes.SNOWFLAKE, getX(), getY() + 0.4, getZ(), 30, 0.6, 0.4, 0.6, 0.1);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.SLIME_SQUISH, SoundSource.HOSTILE, 1.6f, 0.6f);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 0.6f, 1.6f);
        discard();
    }

    public boolean weg() {
        return klaar || isRemoved();
    }

    // ---- GsVechter -------------------------------------------------------------------------------------------------------------

    @Override
    public GsMonsterStats gsStats() {
        return STATS;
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
        return !klaar && houding() != DOOD && hp > 0 && isAlive();
    }

    /** One spell or melee hit that lands destroys it (arrows only hurt it). */
    @Override
    public void gsGeraakt(ServerPlayer door, int schade, GsWapenSoort.StijlSoort stijl) {
        boolean spreuk = stijl == GsWapenSoort.StijlSoort.SPREUK || stijl == GsWapenSoort.StijlSoort.SPREUK_VERDEDIGEND;
        if (schade > 0 && (spreuk || !GsUitrusting.wapen(door).afstand())) {
            hp = 0;
        }
        gsGeraakt(door, schade);
    }

    @Override
    public void gsGeraakt(ServerPlayer door, int schade) {
        if (schade > 0 && level() instanceof ServerLevel sl && hp > 0) {
            invulnerableTime = 0;
            hurtServer(sl, sl.damageSources().generic(), 0.01f);
            setHealth(getMaxHealth());
        }
    }

    @Override
    public void gsDood(ServerPlayer doder) {
        if (houding() == DOOD || klaar) {
            return;
        }
        hp = 0;
        plofOp = -1;
        entityData.set(HOUDING, DOOD);
        weg = nuTick + 2;
        if (level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.ITEM_SNOWBALL, getX(), getY() + 0.3, getZ(), 20, 0.3, 0.2, 0.3, 0.05);
            sl.playSound(null, getX(), getY(), getZ(), SoundEvents.SLIME_DEATH_SMALL, SoundSource.HOSTILE, 1.2f, 0.8f);
        }
    }

    @Override
    public boolean isInvulnerableTo(ServerLevel level, DamageSource source) {
        return false;
    }

    @Override
    protected void registerGoals() {
    }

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
    public boolean removeWhenFarAway(double distSqr) {
        return false;
    }

    @Override
    public boolean shouldBeSaved() {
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

    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle"), LOOP = RawAnimation.begin().thenLoop("loop"),
            DOOD_ANIM = RawAnimation.begin().thenPlayAndHold("dood"), ZWEL = RawAnimation.begin().thenPlayAndHold("ontplof");

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<Snotje>("beweeg", 2, state -> {
            int h = state.animatable().houding();
            if (h == DOOD) {
                return state.setAndContinue(DOOD_ANIM);
            }
            if (h == ZWELT) {
                return state.setAndContinue(ZWEL);
            }
            return state.setAndContinue(state.isMoving() ? LOOP : IDLE);
        }));
        AnimationController<Snotje> actie = new AnimationController<>("actie", 1, state -> PlayState.STOP);
        actie.triggerableAnim("landen", RawAnimation.begin().thenPlay("landen"));
        controllers.add(actie);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
