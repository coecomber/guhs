package nl.juiced.guhs.feature.guhscape.mob;

import java.util.UUID;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.chicken.Chicken;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.guhscape.kern.GsBeweging;
import nl.juiced.guhs.feature.guhscape.kern.GsPad;
import nl.juiced.guhs.feature.guhscape.kern.GsTick;

/**
 * The Guhscape chicken: the vanilla chicken's looks, but it lives on the tile grid. It walks one tile per game tick (smoothly, over
 * the 12 server ticks of that game tick), wanders around its pen, fights back in game ticks, and has its own hit points
 * ({@link #hp}; the vanilla health is only a big buffer so its red hurt flash can show). At 0 it really dies (the vanilla tilt,
 * no poof) and leaves its drops on the ground ({@link GsKippen#drops}). No eggs, no AI goals, nobody can push it.
 */
public class GsKip extends Chicken {
    /** Its stats (MECHANIEK.md 6.1): hit points, combat level, attack, defence, max hit, attack speed (game ticks). */
    public static final int MAX_HP = 3, LEVEL = 1, AANVAL = 1, VERDEDIGING = 1, MAX_HIT = 1, SNELHEID = 4;

    /** The logical tile; the body walks from {@link #van} to it during the current game tick. */
    @Nullable
    private BlockPos tile;
    private Vec3 van = Vec3.ZERO, naar = Vec3.ZERO;
    private int stapTicks;
    public int hp = MAX_HP;
    /** Its pen (the middle; it never wanders more than {@link #straal} tiles away). */
    @Nullable
    public BlockPos thuis;
    public int straal = 4;
    /** Who it fights (and who killed it: the drops' owner). */
    @Nullable
    public UUID doelwit;
    public long aanvalKlaar;
    /** Where it is wandering to (null: standing). */
    @Nullable
    BlockPos wandelDoel;
    boolean dropsGedaan;

    public GsKip(EntityType<? extends Chicken> type, Level level) {
        super(type, level);
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder attributen() {
        return Chicken.createAttributes().add(Attributes.MAX_HEALTH, 1000.0);
    }

    @Override
    protected void registerGoals() {
        // (no goals: it acts in game ticks, GsKippen)
    }

    /** Its tile (made from where it stands the first time). */
    public BlockPos tile() {
        if (tile == null) {
            BlockPos b = blockPosition();
            BlockPos g = GsPad.grond(level(), b.getX(), b.getY(), b.getZ());
            tile = g != null ? g : b;
            naar = GsBeweging.stand(level(), tile);
            van = naar;
        }
        return tile;
    }

    /** One step to this (neighbouring) tile, walked during the coming game tick. */
    public void stapNaar(BlockPos t) {
        tile();
        van = position();
        tile = t.immutable();
        naar = GsBeweging.stand(level(), t);
        stapTicks = GsTick.SERVER_TICKS;
        float yaw = (float) (Mth.atan2(naar.z - van.z, naar.x - van.x) * (180.0 / Math.PI)) - 90f;
        setYRot(yaw);
        setYBodyRot(yaw);
        setYHeadRot(yaw);
    }

    /** Turn to look at this point (the one it fights). */
    public void kijkNaar(Vec3 p) {
        float yaw = (float) (Mth.atan2(p.z - getZ(), p.x - getX()) * (180.0 / Math.PI)) - 90f;
        setYRot(yaw);
        setYBodyRot(yaw);
        setYHeadRot(yaw);
    }

    public boolean levend() {
        return isAlive() && hp > 0 && !isRemoved();
    }

    @Override
    public void tick() {
        eggTime = 6000;   // (never lays eggs)
        super.tick();
        if (!level().isClientSide() && isAlive()) {
            tile();
            Vec3 p;
            if (stapTicks > 0) {
                stapTicks--;
                double t = 1.0 - stapTicks / (double) GsTick.SERVER_TICKS;
                p = van.lerp(naar, t);
            } else {
                p = naar;
            }
            setPos(p.x, p.y, p.z);
            setDeltaMovement(Vec3.ZERO);
        }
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
        return false;   // (its drops come from GsKippen, on its tile, when the body is gone)
    }

    @Override
    protected void tickDeath() {
        deathTime++;
        if (deathTime >= 20 && level() instanceof ServerLevel sl && !isRemoved()) {
            if (!dropsGedaan) {
                dropsGedaan = true;
                GsKippen.drops(sl, this);
            }
            remove(RemovalReason.KILLED);   // (no poof cloud: it is simply gone)
        }
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        GsKippen.gestorven(this);
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput out) {
        super.addAdditionalSaveData(out);
        out.putInt("gs_hp", hp);
        if (thuis != null) {
            out.putLong("gs_thuis", thuis.asLong());
        }
        out.putInt("gs_straal", straal);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput in) {
        super.readAdditionalSaveData(in);
        hp = in.getIntOr("gs_hp", MAX_HP);
        long t = in.getLongOr("gs_thuis", Long.MIN_VALUE);
        thuis = t == Long.MIN_VALUE ? null : BlockPos.of(t);
        straal = in.getIntOr("gs_straal", 4);
    }
}
