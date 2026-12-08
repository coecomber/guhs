package nl.juiced.guhs.feature.vadsrijk.economie;

import java.util.UUID;

import javax.annotation.Nullable;

import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animation.AnimationController;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.RawAnimation;
import com.geckolib.util.GeckoLibUtil;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.kern.Vadsrijk;

/**
 * A summoned mount (every {@link RijdierSoort}): the rider steers, jump = a big hop (its jump stat), the speed comes from its
 * level (the server computes speed + jump with the balans knobs and syncs them: the riding client moves the mount). It steps up
 * {@link RijdierSoort#STAP} blocks without jumping. It is never hurt (a hit makes it poof away), never pushed, never saved in the world (after a restart it is gone; the
 * rijfluitje brings it back) and only lives in the Vadsrijk. Riding gives it xp (server, one per block).
 */
public class RijdierEntity extends PathfinderMob implements GeoEntity {
    private static final EntityDataAccessor<Integer> DATA_LEVEL = SynchedEntityData.defineId(RijdierEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_KLEUR = SynchedEntityData.defineId(RijdierEntity.class, EntityDataSerializers.INT);
    /** The effective speed / jump (server: soort + level + balans), synced so the riding client uses the same numbers. */
    private static final EntityDataAccessor<Float> DATA_SNELHEID = SynchedEntityData.defineId(RijdierEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_SPRONG = SynchedEntityData.defineId(RijdierEntity.class, EntityDataSerializers.FLOAT);
    /** T-RIJDIER: the look, "vacht|patroon|tuig" (ids of rijdier.Uiterlijk; "" = the plain look). */
    private static final EntityDataAccessor<String> DATA_UITERLIJK = SynchedEntityData.defineId(RijdierEntity.class, EntityDataSerializers.STRING);

    /** Client only: a preview in the mount screen drawn as a dark silhouette (a mount you don't have yet). */
    public boolean silhouet;
    /** Client only: a preview in a screen (never in the world): always the idle animation, no pop-in. */
    public boolean voorbeeld;

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    @Nullable
    private UUID eigenaar;
    private boolean geladen;
    private int zonderRuiter, springWacht;
    /** The Wolkenschaapje's double jump: used in this jump / jump key released since the last jump. */
    private boolean dubbelGebruikt, springLos;
    private double afstand;

    public RijdierEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        var stap = getAttribute(Attributes.STEP_HEIGHT);   // Z7-rijdieren: the Stoomstapper steps higher (RijdierSoort.stap)
        if (stap != null && soort().stap() != RijdierSoort.STAP) {
            stap.setBaseValue(soort().stap());
        }
    }

    /**
     * Z7-rijdieren: client-side extras per tick of a mount in view (zone7.rijdieren.client: steam and pink puffs while it rides).
     * Common code holds only the list; the client registers into it.
     */
    public static final java.util.List<java.util.function.Consumer<RijdierEntity>> CLIENT_TIK = new java.util.concurrent.CopyOnWriteArrayList<>();
    /** z8: the Zeepkist's rolling factor now (1 = flat), kept by whoever moves it; true = the Reuzenzwaan swims this tick. */
    private double rol = 1;
    private boolean zwemt;
    private int zwemTik;
    /** Z7-rijdieren: the Stoompony's wind-up (ticks ridden on) and the Tandwielspin's last ground height and climbing state. */
    private int opwind, stilTicks;
    private double grondY = Double.NaN;
    private boolean klimt;
    /**
     * zone10-rijden: where a rail mount drives along the track now (unit, horizontal; null = not on a rail: you steer), and whether this mount
     * is only lent ({@link #zetLeen}: the free verzetslorrie, Knarretje before he is yours): no riding xp, gone when you get off.
     */
    @Nullable
    private Vec3 spoor;
    private boolean geleend;
    /**
     * zone10-rijden: places where no mount may climb (KLIMT: the Glimrups, the Tandwielspin), e.g. around the raid entrance of De Grote Pers.
     * Common code (the riding client moves the mount, so both sides ask); zone10.rijdieren fills it.
     */
    public static final java.util.List<java.util.function.Predicate<RijdierEntity>> KLIM_VERBOD = new java.util.concurrent.CopyOnWriteArrayList<>();
    /**
     * zone11-rijden: a right click on a mount (server) that another slice handles first (true = handled), e.g. the free verzetsdraisine that
     * stands parked at a camp (an ownerless Pompdraisine: zone11.rijdieren.Z11Draisines).
     */
    public static final java.util.List<java.util.function.BiPredicate<ServerPlayer, RijdierEntity>> KLIK = new java.util.concurrent.CopyOnWriteArrayList<>();
    /** zone11-rijden: the second seat (TANDEM) per species, {height, z} (z > 0 = forward); missing = the Bultguh's old spot. */
    public static final java.util.Map<RijdierSoort, double[]> ZIT2 = new java.util.concurrent.ConcurrentHashMap<>();
    /** zone11-rijden: never saved with the chunk (a parked display mount that its slice puts back itself). */
    public boolean nietBewaren;
    /** zone11-rijden: Vahoegje may fly here (the wing rule), checked every few ticks; sinking gently after it lost the right in the air. */
    private boolean magVlieg, daalt, vleugelHup;
    private int magVliegT = -100;

    public static AttributeSupplier.Builder attributen() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 40).add(Attributes.MOVEMENT_SPEED, 0.25).add(Attributes.STEP_HEIGHT, RijdierSoort.STAP)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0).add(Attributes.SAFE_FALL_DISTANCE, 64);
    }

    public RijdierSoort soort() {
        return EcoSpul.soort(getType());
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(DATA_LEVEL, 1);
        b.define(DATA_KLEUR, 0);
        b.define(DATA_SNELHEID, 0f);
        b.define(DATA_SPRONG, 0f);
        b.define(DATA_UITERLIJK, "");
    }

    public int rijLevel() {
        return entityData.get(DATA_LEVEL);
    }

    /** Round 3: extra base speed of THIS player's mount (the trained Pluimguh: +0.05), part of the synced speed. */
    private double extraSnelheid;

    public void zetExtraSnelheid(double extra) {
        extraSnelheid = extra;
        entityData.set(DATA_SNELHEID, (float) (soort().snelheid(rijLevel()) + extraSnelheid));
    }

    public double extraSnelheid() {
        return extraSnelheid;
    }

    void zetLevel(int level) {
        entityData.set(DATA_LEVEL, Math.max(1, level));
        entityData.set(DATA_SNELHEID, (float) (soort().snelheid(rijLevel()) + extraSnelheid));
        entityData.set(DATA_SPRONG, (float) soort().sprong(rijLevel()));
    }

    /** The ridden speed without the continent bonus (0.1 = walking): the synced number, or the default for its level. */
    public double rijSnelheidBasis() {
        float f = entityData.get(DATA_SNELHEID);
        return f > 0 ? f : soort().snelheid(rijLevel());
    }

    /**
     * The ridden speed (0.1 = walking = 100 %); round 3: + a flat {@link nl.juiced.guhs.feature.vadsrijk.indeling.Continent#RIJDIER_BONUS}
     * (+100 points) on the continent (zone 6 and on, the no-man's-land), the same on the rider's client and the server (checked by
     * position every 10 ticks). Also the carpet's and the boat's top speed.
     */
    public double rijSnelheid() {
        return rijSnelheidBasis() + continentBonus();
    }

    private boolean continent;
    private int continentT = -1;

    /** Round 3: +0.1 (+100 points) on the continent, 0 on the islands. */
    public double continentBonus() {
        if (continentT < 0 || tickCount - continentT >= 10) {
            continentT = tickCount;
            continent = nl.juiced.guhs.feature.vadsrijk.indeling.Continent.op(this);
        }
        return continent ? soort().continentBonus() : 0.0;   // Slakkie: none (slow on purpose)
    }

    /** The jump velocity: the synced number, or the default for its level. */
    public double rijSprong() {
        float f = entityData.get(DATA_SPRONG);
        return f > 0 ? f : soort().sprong(rijLevel());
    }

    public RijdierSoort.PluimKleur kleur() {
        RijdierSoort.PluimKleur[] k = RijdierSoort.PluimKleur.values();
        return k[Math.floorMod(entityData.get(DATA_KLEUR), k.length)];
    }

    public void zetKleur(RijdierSoort.PluimKleur k) {
        entityData.set(DATA_KLEUR, k.ordinal());
    }

    /** T-RIJDIER: the look "vacht|patroon|tuig" (see rijdier.Uiterlijk). */
    public String uiterlijk() {
        return entityData.get(DATA_UITERLIJK);
    }

    public void zetUiterlijk(String u) {
        entityData.set(DATA_UITERLIJK, u == null ? "" : u);
    }

    /** T-RIJDIER (STEVIG mounts): game time of the last hit it shrugged off. */
    private long schrikOp = -1000;

    /** A sturdy mount takes the first hit: true = shrugged off (the next hit within 10 s does scare it). */
    boolean vangSchrikOp() {
        long nu = level().getGameTime();
        if (nu - schrikOp > 200) {
            schrikOp = nu;
            return true;
        }
        return false;
    }

    void zetEigenaar(UUID id, int level) {
        eigenaar = id;
        zetLevel(level);
    }

    /** zone10-rijden: lend this mount to a player (level 1, no riding xp; it hops away when he gets off, like a called one). */
    public void zetLeen(UUID id) {
        zetEigenaar(id, 1);
        geleend = true;
    }

    /** zone10-rijden: only lent ({@link #zetLeen}). */
    public boolean geleend() {
        return geleend;
    }

    /** zone10-rijden: the direction it drives along a rail now, null = not on a rail (tests, sounds). */
    @Nullable
    public Vec3 spoor() {
        return spoor;
    }

    @Nullable
    public UUID eigenaar() {
        return eigenaar;
    }

    // ---- riding -----------------------------------------------------------------------------------------------------------------

    @Nullable
    @Override
    public LivingEntity getControllingPassenger() {
        return eigenRuiter();
    }

    /**
     * U-Z6WEZENS (tandem): the rider who steers = the owner when the owner rides (a passenger behind never steers); without a known
     * owner (client side before the sync, a dev mount) the first passenger.
     */
    @Nullable
    public Player eigenRuiter() {
        for (Entity e : getPassengers()) {
            if (e instanceof Player p && eigenaar != null && p.getUUID().equals(eigenaar)) {
                return p;
            }
        }
        if (eigenaar == null && getFirstPassenger() instanceof Player p) {
            return p;
        }
        if (level().isClientSide() && getFirstPassenger() instanceof Player p) {
            return p;   // (the client does not know the owner: the first passenger is the one who called it)
        }
        return null;
    }

    @Override
    protected void tickRidden(Player player, Vec3 travelVector) {
        super.tickRidden(player, travelVector);
        if (getVehicle() != null) {   // zone11-rijden: carried (the Pompdraisine on its net wagon): it faces the way the wagon goes
            float y = getVehicle().getYRot();
            setRot(y, 0);
            this.yRotO = this.yBodyRot = this.yHeadRot = y;
            return;
        }
        float yaw = spoor != null ? getYRot() + Mth.wrapDegrees(nl.juiced.guhs.feature.vadsrijk.zone10.rijdieren.Spoor.yaw(spoor) - getYRot()) * 0.6f   // zone10-rijden
                : getYRot() + Mth.wrapDegrees(player.getYRot() - getYRot()) * 0.5f;
        setRot(yaw, 0);
        this.yRotO = this.yBodyRot = this.yHeadRot = yaw;
    }

    /**
     * zone10-rijden: on a rail the Mijnlorre drives itself along the track (no steering: W or nothing = go, S = the brake lever); look back
     * and press W to turn round; a jump takes it off the rail (A/D push it sideways then). Off the rails you steer as on any mount.
     */
    private Vec3 spoorInput(Player player) {
        Vec3 rijRichting = spoor != null ? spoor : nl.juiced.guhs.feature.vadsrijk.zone10.rijdieren.Spoor.start(getYRot());
        if (player.zza > 0 && spoor != null && Vec3.directionFromRotation(0, player.getYRot()).dot(spoor) < -0.5) {
            rijRichting = spoor.reverse();   // look back + W: the other way along the track
        }
        Vec3 nieuw = onGround() && !player.isJumping() ? nl.juiced.guhs.feature.vadsrijk.zone10.rijdieren.Spoor.volg(level(), position(), rijRichting) : null;
        spoor = nieuw;
        return nieuw;
    }

    @Override
    protected Vec3 getRiddenInput(Player player, Vec3 travelVector) {
        if (soort().heeft(RijdierSoort.Eigenschap.SPOOR) && spoorInput(player) != null) {
            return new Vec3(0, 0, player.zza < 0 ? 0 : 1);   // zone10-rijden: along the rail by itself; S = brake
        }
        float vooruit = player.zza <= 0 ? player.zza * 0.35f : player.zza;
        if (soort().heeft(RijdierSoort.Eigenschap.BERGAF)) {   // z8: S = the brake; downhill it rolls by itself
            vooruit = player.zza < 0 ? (rol > 1.15 ? 0.5f : -0.5f) : Math.max(player.zza, rol > 1.25 ? 0.85f : 0);
        }
        return new Vec3(player.xxa * 0.5f, 0, vooruit);
    }

    @Override
    protected float getRiddenSpeed(Player player) {
        double v = rijSnelheidBasis();
        if (soort().heeft(RijdierSoort.Eigenschap.ZANDLOPER) && opZand()) {
            v *= 1.3;   // U-Z6WEZENS: the Bultguh on sand
        }
        if (soort().heeft(RijdierSoort.Eigenschap.WEGRIJDER)) {   // round 3: the Vadsfiets flies on roads, crawls off them
            v *= soort().wegFactor(opWeg() || spoor != null || soort().heeft(RijdierSoort.Eigenschap.SPOOR) && opRail());   // (zone10-rijden: rails too)
        }
        if (soort().heeft(RijdierSoort.Eigenschap.OPWIND)) {
            v *= RijdierSoort.opwind(opwind);   // Z7-rijdieren: the Stoompony winds up while you keep riding
        }
        if (soort().heeft(RijdierSoort.Eigenschap.BERGAF)) {
            v *= rol;   // z8: the Zeepkist
        }
        return (float) (v + continentBonus());   // round 3: the continent's flat +100 points on top of the terrain rules
    }

    /** Z7-rijdieren: on a road (the Vadsfiets' bonus: {@link RijdierSoort#isWeg})? */
    public boolean opWeg() {
        if (RijdierSoort.isWeg(level().getBlockState(getBlockPosBelowThatAffectsMyMovement()))) {
            return true;
        }
        // (standing ON a slab/stair: the "below" pos is the block under it; the one at the feet counts too)
        return RijdierSoort.isWeg(level().getBlockState(blockPosition()));
    }

    /** zone10-rijden: on a rail (any vanilla or modded rail at its feet or just under them)? */
    public boolean opRail() {
        return nl.juiced.guhs.feature.vadsrijk.zone10.rijdieren.Spoor.opRail(level(), position());
    }

    /** Z7-rijdieren: the Stoompony's wind-up ticks (tests, HUD). */
    public int opwindTicks() {
        return opwind;
    }

    /** Z7-rijdieren: the Tandwielspin climbs: walking into a visible wall, not higher than {@link RijdierSoort#KLIM_MAX} above its ground. */
    @Override
    public boolean onClimbable() {
        return klimt || super.onClimbable();
    }

    /** Z7-rijdieren: may the Tandwielspin climb here now (pure check, also for tests)? */
    public boolean magKlimmen() {
        if (!soort().heeft(RijdierSoort.Eigenschap.KLIMT) || getControllingPassenger() == null) {
            return false;
        }
        if (!Double.isNaN(grondY) && getY() - grondY > RijdierSoort.KLIM_MAX) {
            return false;
        }
        for (java.util.function.Predicate<RijdierEntity> v : KLIM_VERBOD) {   // zone10-rijden: e.g. not up the walls of De Grote Pers
            if (v.test(this)) {
                return false;
            }
        }
        // only real, visible walls: never a barrier or another invisible wall (zone gates, push-back walls)
        Vec3 kijk = Vec3.directionFromRotation(0, getYRot());
        double r = getBbWidth() / 2 + 0.35;
        boolean muur = false;
        for (double dy : new double[] {0.4, 1.2}) {
            net.minecraft.core.BlockPos bp = net.minecraft.core.BlockPos.containing(getX() + kijk.x * r, getY() + dy, getZ() + kijk.z * r);
            net.minecraft.world.level.block.state.BlockState b = level().getBlockState(bp);
            if (b.isAir()) {
                continue;
            }
            if (b.is(net.minecraft.world.level.block.Blocks.BARRIER) || b.getRenderShape() == net.minecraft.world.level.block.RenderShape.INVISIBLE) {
                return false;
            }
            muur |= !b.getCollisionShape(level(), bp).isEmpty();
        }
        return muur;
    }

    /** z8: the Zeepkist's rolling factor (tests, HUD, sounds). */
    public double rol() {
        return rol;
    }

    /** z8: the Reuzenzwaan is on the water now (animation, tests). */
    public boolean zwemt() {
        return zwemt;
    }

    /** z8: the ground height under (x, z), looked for from a bit above to 5 below this y; NaN = nothing near. */
    private double grondOnder(double x, double z) {
        net.minecraft.core.BlockPos.MutableBlockPos bp = new net.minecraft.core.BlockPos.MutableBlockPos();
        for (int y = Mth.floor(getY() + 2.2); y >= Mth.floor(getY()) - 5; y--) {
            bp.set(Mth.floor(x), y, Mth.floor(z));
            net.minecraft.world.phys.shapes.VoxelShape vorm = level().getBlockState(bp).getCollisionShape(level(), bp);
            if (!vorm.isEmpty()) {
                return y + vorm.max(net.minecraft.core.Direction.Axis.Y);
            }
        }
        return Double.NaN;
    }

    /** z8: the slope the Zeepkist is on, over 2 blocks behind to 3 ahead (blocks up per block; down = negative). */
    public double helling() {
        Vec3 kijk = Vec3.directionFromRotation(0, getYRot());
        double voor = grondOnder(getX() + kijk.x * 3, getZ() + kijk.z * 3), achter = grondOnder(getX() - kijk.x * 2, getZ() - kijk.z * 2);
        if (Double.isNaN(voor) || Double.isNaN(achter) || voor - getY() > 1.6) {
            return Double.isNaN(voor) && !Double.isNaN(achter) ? -0.2 : 0;   // (over an edge: a bit of speed; a wall ahead: none)
        }
        return (voor - achter) / 5.0;
    }

    /** z8: per tick: the Zeepkist winds up downhill, keeps rolling a while on the flat, and brakes hard on S. */
    private void rolTik() {
        Player r = eigenRuiter();
        double doel = r == null ? 1 : RijdierSoort.rolFactor(helling());
        if (r != null && r.zza < 0) {
            rol = Math.max(Math.min(1, doel), rol * 0.86);
        } else if (doel > rol) {
            rol = Math.min(doel, rol + 0.07);
        } else {
            rol = Math.max(doel, rol - (rol > 1 ? 0.035 : 0.08));
        }
        if (r != null && horizontalCollision) {
            rol = Math.min(rol, 1);
        }
    }

    /** z8: the top of the water the Reuzenzwaan floats on here (also just above its feet), or NaN. */
    public double waterTop() {
        net.minecraft.core.BlockPos.MutableBlockPos bp = new net.minecraft.core.BlockPos.MutableBlockPos();
        for (int dy = 2; dy >= -1; dy--) {
            bp.set(getBlockX(), Mth.floor(getY() + 0.1) + dy, getBlockZ());
            net.minecraft.world.level.material.FluidState f = level().getFluidState(bp);
            if (f.is(net.minecraft.tags.FluidTags.WATER)) {
                double top = bp.getY() + f.getHeight(level(), bp);
                return getY() - top < 0.35 ? top : Double.NaN;
            }
        }
        return Double.NaN;
    }

    /** z8: the Reuzenzwaan on the water: it floats on the surface and glides with momentum; at a bank it hops out. */
    private void zwem(Vec3 input, double top) {
        Vec3 dm = getDeltaMovement();
        double max = soort().zwemSnelheid(rijLevel());
        Vec3 kijk = Vec3.directionFromRotation(0, getYRot()), zij = new Vec3(kijk.z, 0, -kijk.x);
        Vec3 wens = kijk.scale(input.z).add(zij.scale(input.x * 0.6));
        double l = wens.horizontalDistance();
        if (l > 1) {
            wens = wens.scale(1 / l);
        }
        double f = l > 0.05 ? 0.10 : 0.06;
        double vx = dm.x + (wens.x * max - dm.x) * f, vz = dm.z + (wens.z * max - dm.z) * f;
        double vy = Mth.clamp((top - 0.2 - getY()) * 0.3, -0.12, 0.22);
        if (horizontalCollision && l > 0.05) {
            vy = 0.34;   // the bank: out of the water
        }
        setDeltaMovement(vx, vy, vz);
        move(net.minecraft.world.entity.MoverType.SELF, getDeltaMovement());
        resetFallDistance();
        if (level().isClientSide() && vx * vx + vz * vz > 0.05 && tickCount % 2 == 0) {
            Vec3 a = kijk.scale(-0.9);
            for (int k = -1; k <= 1; k += 2) {
                level().addParticle(net.minecraft.core.particles.ParticleTypes.SPLASH, getX() + a.x + zij.x * k * 0.7, top + 0.05, getZ() + a.z + zij.z * k * 0.7, 0, 0.1, 0);
            }
        }
    }

    /** Z7-rijdieren: per tick on both sides (the riding client moves the mount): wind-up, ground height, climbing. */
    private void z7Tik() {
        RijdierSoort s = soort();
        if (s.heeft(RijdierSoort.Eigenschap.BERGAF)) {
            rolTik();   // z8
        }
        if (s.heeft(RijdierSoort.Eigenschap.ZWEMMER)) {   // z8 (both sides: the animation; a few ticks of grace against flicker)
            zwemTik = Double.isNaN(waterTop()) ? Math.max(0, zwemTik - 1) : 6;
            zwemt = zwemTik > 0;
        }
        if (s.heeft(RijdierSoort.Eigenschap.OPWIND)) {
            Player r = eigenRuiter();
            double dx = getX() - xo, dz = getZ() - zo;
            if (r != null && dx * dx + dz * dz > 0.0025) {
                if (opwind == RijdierSoort.OPWIND_TICKS - 1 && r instanceof ServerPlayer sp) {
                    sp.sendOverlayMessage(net.minecraft.network.chat.Component.translatable("vadsrijk.z7rijdier.opgewonden"));
                    level().playSound(null, blockPosition(), net.minecraft.sounds.SoundEvents.NOTE_BLOCK_CHIME.value(),
                            net.minecraft.sounds.SoundSource.NEUTRAL, 0.6f, 1.6f);
                }
                opwind = Math.min(RijdierSoort.OPWIND_TICKS, opwind + 1);
                stilTicks = 0;
            } else if (++stilTicks > 10) {
                opwind = 0;   // stood still: wind it up again
            }
        }
        if (s.heeft(RijdierSoort.Eigenschap.KLIMT)) {
            if (onGround()) {
                grondY = getY();
            }
            klimt = horizontalCollision && magKlimmen();
        }
    }

    /** U-Z6WEZENS: on sand (vanilla sand / red sand / sandstone or a modded "zand" block)? */
    public boolean opZand() {
        net.minecraft.world.level.block.state.BlockState b = level().getBlockState(getBlockPosBelowThatAffectsMyMovement());
        if (b.is(net.minecraft.tags.BlockTags.SAND)) {
            return true;
        }
        String id = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(b.getBlock()).getPath();
        return id.contains("sand") || id.contains("zand");
    }

    /** Vahoegje groeit: in the air the flying mount is as fast as on the ground (vanilla: half). zone11-rijden: the kite glides on. */
    @Override
    protected float getFlyingSpeed() {
        if (soort().vliegt() && getControllingPassenger() instanceof Player && magNuVliegen()) {
            return getSpeed() * 0.21f;
        }
        if (soort() == RijdierSoort.FORMULIERENVLIEGER && getControllingPassenger() instanceof Player) {
            return getSpeed() * 0.16f;   // zone11-rijden: the Formulierenvlieger glides far (a tower = half the city)
        }
        return super.getFlyingSpeed();
    }

    /**
     * zone11-rijden: may this flying mount fly where it is now ({@code rijdier.Vahoegje#magVliegen}, the wing rule)? Checked every 5 ticks on
     * both sides (the riding client moves it); without a rider: no.
     */
    public boolean magNuVliegen() {
        if (!soort().vliegt()) {
            return false;
        }
        if (Math.abs(tickCount - magVliegT) >= 5) {
            magVliegT = tickCount;
            magVlieg = eigenRuiter() instanceof Player p && nl.juiced.guhs.feature.vadsrijk.rijdier.Vahoegje.magVliegen(p, getX(), getY(), getZ());
        }
        return magVlieg;
    }

    /** zone11-rijden (tests): forget the cached wing check. */
    public void vergeetVleugels() {
        magVliegT = -100;
    }

    /** zone11-rijden: sinking gently because it flew into air it may not fly in (tests, HUD). */
    public boolean daalt() {
        return daalt;
    }

    /**
     * Vahoegje groeit: flying (runs on the riding client, the server checks the same). Jump = climb, ride on while looking down =
     * dive, no input = hover and sink very slowly; never above {@link RijdierSoort#VLIEG_PLAFOND}. It never flies INTO a barrier:
     * when the next spot is outside the free area ({@code indeling.Barrieres.vrij}: the island sea, the paradise ring, the
     * Keizerzone) while this one is inside, it stops and bounces back a little; the server's barrier and zone gate push-back do
     * the rest (closed zones are per player, server side).
     */
    public void vlieg(Player rider, Vec3 input) {
        Vec3 dm = getDeltaMovement();
        boolean omhoog = rider.isJumping();
        double vy;
        if (omhoog) {
            vy = Math.min(0.42, Math.max(dm.y, 0) + 0.1);
        } else if (onGround()) {
            vy = dm.y;
        } else if (input.z > 0 && rider.getXRot() > 25) {
            vy = -Math.sin(Math.toRadians(rider.getXRot())) * 0.55;
        } else {
            vy = Math.max(dm.y - 0.02, -0.04);
        }
        if (getY() > RijdierSoort.VLIEG_PLAFOND) {
            vy = Math.min(vy, -0.05);
        }
        double nx = getX() + dm.x * 4, nz = getZ() + dm.z * 4, ny = getY() + vy * 4;
        if (!nl.juiced.guhs.feature.vadsrijk.indeling.Barrieres.vrij(nx, ny, nz) && nl.juiced.guhs.feature.vadsrijk.indeling.Barrieres.vrij(getX(), getY(), getZ())) {
            setDeltaMovement(-dm.x * 0.3, Math.min(vy, 0), -dm.z * 0.3);
        } else {
            setDeltaMovement(dm.x, vy, dm.z);
        }
        setNoGravity(!onGround() || omhoog);
        resetFallDistance();
    }

    @Override
    public void travel(Vec3 input) {
        if (isPassenger()) {
            return;   // zone11-rijden: carried by a wagon (the draisine net): the wagon places it, it never walks itself
        }
        if (soort().vliegt() && getControllingPassenger() instanceof Player rider && magNuVliegen()) {   // Vahoegje groeit (zone11: the wing rule)
            daalt = false;
            vlieg(rider, input);
            super.travel(input);
            return;
        }
        if (soort().vliegt() && isNoGravity() && !onGround()) {
            daalt = true;   // zone11-rijden: flew into air it may not fly in (or the rider let go): it sinks gently and lands, no fall damage
        }
        if (soort().heeft(RijdierSoort.Eigenschap.ZWEMMER)) {   // z8: the Reuzenzwaan on water (also without a rider: it just floats)
            double top = waterTop();
            if (!Double.isNaN(top)) {
                zwem(getControllingPassenger() instanceof Player ? input : Vec3.ZERO, top);
                return;
            }
        }
        if (soort().vliegt() && isNoGravity()) {
            setNoGravity(false);   // (nobody steering: it lands)
        }
        if (getControllingPassenger() instanceof Player rider) {
            if (springWacht > 0) {
                springWacht--;
            }
            boolean springt = rider.isJumping();
            if (onGround()) {
                dubbelGebruikt = false;
            }
            if (onGround() && springt && springWacht <= 0) {
                Vec3 dm = getDeltaMovement();
                Vec3 kijk = Vec3.directionFromRotation(0, getYRot()).scale(input.z > 0 ? 0.25 : 0);
                setDeltaMovement(dm.x + kijk.x, rijSprong(), dm.z + kijk.z);
                springWacht = 8;
                springLos = false;
            } else if (!onGround() && springt && springLos && !dubbelGebruikt && soort().zweeft()) {
                // the Wolkenschaapje: a second little hop in the air (a puff of cloud)
                Vec3 dm = getDeltaMovement();
                setDeltaMovement(dm.x, rijSprong() * 0.85, dm.z);
                dubbelGebruikt = true;
                springLos = false;
                for (int i = 0; i < 8; i++) {
                    level().addParticle(net.minecraft.core.particles.ParticleTypes.CLOUD, getX() + (random.nextDouble() - 0.5), getY(),
                            getZ() + (random.nextDouble() - 0.5), 0, -0.05, 0);
                }
            }
            if (!springt) {
                springLos = true;
            }
            if (soort().zweeft() && !onGround() && getDeltaMovement().y < -soort().zweefVal()) {
                Vec3 dm = getDeltaMovement();   // it hovers: falls gently (zone11-rijden: the kite even gentler)
                setDeltaMovement(dm.x, -soort().zweefVal(), dm.z);
            }
            if (soort().vliegt()) {   // zone11-rijden: Vahoegje where it may not fly
                if (onGround()) {
                    daalt = false;
                    vleugelHup = false;
                } else if (springt && !vleugelHup && !daalt && getDeltaMovement().y < 0.02) {
                    Vec3 dm = getDeltaMovement();   // hold space: it spreads its wings, a metre up, and plops back
                    setDeltaMovement(dm.x, 0.3, dm.z);
                    vleugelHup = true;
                }
                if (daalt && getDeltaMovement().y < -0.1) {
                    Vec3 dm = getDeltaMovement();
                    setDeltaMovement(dm.x * 0.98, -0.1, dm.z * 0.98);
                }
                resetFallDistance();
            }
        } else if (soort().vliegt() && daalt && getDeltaMovement().y < -0.1) {
            Vec3 dm = getDeltaMovement();
            setDeltaMovement(dm.x, -0.1, dm.z);
        }
        super.travel(input);
    }

    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity passenger, net.minecraft.world.entity.EntityDimensions dimensions, float partialTick) {
        if (soort().zitplaatsen() > 1 && passenger != getControllingPassenger() && getPassengers().size() > 1) {
            double[] z2 = ZIT2.get(soort());   // zone11-rijden: the Ploegos' second saddle, the draisine's back bench
            if (z2 != null) {
                return new Vec3(0, z2[0], z2[1]).yRot(-getYRot() * Mth.DEG_TO_RAD);
            }
            return new Vec3(0, soort().zit - 0.12, 0.85).yRot(-getYRot() * Mth.DEG_TO_RAD);   // U-Z6WEZENS: the seat behind (tandem)
        }
        double[] zit = nl.juiced.guhs.feature.vadsrijk.rijdier.Uiterlijk.zit(soort(), uiterlijk());   // z8: a coat with its own model sits elsewhere
        if (zit != null) {
            return new Vec3(0, zit[0], zit[1]).yRot(-getYRot() * Mth.DEG_TO_RAD);
        }
        return new Vec3(0, soort().zit, soort() == RijdierSoort.SLAKKIE ? -0.28 : soort().zitplaatsen() > 1 ? -0.25 : 0).yRot(-getYRot() * Mth.DEG_TO_RAD);
    }

    /** Vahoegje groeit: getting off a flying mount high up = a soft landing (slow falling), never a deadly fall. */
    @Override
    protected void removePassenger(Entity passenger) {
        super.removePassenger(passenger);
        if (soort().vliegt() && !onGround() && passenger instanceof ServerPlayer sp) {
            sp.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.SLOW_FALLING, 20 * 20, 0, false, false, true));
        }
    }

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        return getPassengers().size() < soort().zitplaatsen() && passenger instanceof Player;   // U-Z6WEZENS: tandem = 2 seats
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (!level().isClientSide() && player instanceof ServerPlayer sp0) {
            for (java.util.function.BiPredicate<ServerPlayer, RijdierEntity> k : KLIK) {   // zone11-rijden
                if (k.test(sp0, this)) {
                    return InteractionResult.SUCCESS;
                }
            }
        }
        if (!level().isClientSide() && player instanceof ServerPlayer sp && sp.getUUID().equals(eigenaar) && !isVehicle()) {
            sp.startRiding(this);
        } else if (!level().isClientSide() && player instanceof ServerPlayer sp && !sp.getUUID().equals(eigenaar) && !sp.isPassenger()
                && soort().zitplaatsen() > 1 && eigenRuiter() != null && getPassengers().size() < soort().zitplaatsen()) {
            sp.startRiding(this);   // U-Z6WEZENS: hop on behind the owner (tandem)
            if (eigenRuiter() instanceof ServerPlayer baas) {
                baas.sendOverlayMessage(net.minecraft.network.chat.Component.translatable("vadsrijk.rijdier.tandem.erbij", sp.getDisplayName()));
            }
            sp.sendOverlayMessage(net.minecraft.network.chat.Component.translatable("vadsrijk.rijdier.tandem.achterop"));
        }
        return InteractionResult.SUCCESS;
    }

    // ---- life -------------------------------------------------------------------------------------------------------------------

    @Override
    public void tick() {
        super.tick();
        z7Tik();   // Z7-rijdieren
        if (level().isClientSide()) {
            for (java.util.function.Consumer<RijdierEntity> c : CLIENT_TIK) {
                c.accept(this);
            }
            return;
        }
        if (eigenaar == null && !geladen) {
            return;   // (a summoned one without an owner: just stands there and looks cute; creative/screenshots)
        }
        if (geladen || !Vadsrijk.in(this)) {
            Rijdieren.poef(this);
            return;
        }
        if (eigenRuiter() instanceof ServerPlayer p) {   // U-Z6WEZENS: the owner (a passenger behind alone does not keep it)
            zonderRuiter = 0;
            if (tickCount % 5 == 0 && "arena".equals(Rijdieren.afReden(true, getX(), getY(), getZ()))) {
                Rijdieren.arena(p, this);   // no mounts in a boss arena
                return;
            }
            double dx = getX() - xo, dz = getZ() - zo;
            afstand += geleend ? 0 : Math.min(2, Math.sqrt(dx * dx + dz * dz));   // (zone10-rijden: a lent mount gives no riding xp)
            if (tickCount % 20 == 0 && afstand >= 1) {
                long blokken = (long) afstand;
                afstand -= blokken;
                Rijdieren.geefXp(p, soort(), blokken);
            }
        } else if (++zonderRuiter > 10) {
            Rijdieren.poef(this);   // got off: it hops home
        }
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        if (eigenRuiter() instanceof ServerPlayer p) {
            Rijdieren.geraakt(p);
        } else {
            Rijdieren.poef(this);
        }
        return false;
    }

    @Override
    public boolean causeFallDamage(double fallDistance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void pushEntities() {
    }

    @Override
    public boolean canBeLeashed() {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public boolean canUsePortal(boolean ignorePassenger) {
        return false;
    }

    @Override
    public boolean shouldBeSaved() {
        return !nietBewaren && super.shouldBeSaved();   // zone11-rijden: a parked display mount is put back by its slice
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Gefloten", eigenaar != null);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput tag) {
        super.readAdditionalSaveData(tag);
        // a whistled mount is never kept over a restart / chunk reload: the rijfluitje brings a new one
        geladen = tag.getBooleanOr("Gefloten", false);
    }

    // ---- GeckoLib ---------------------------------------------------------------------------------------------------------------

    private static final RawAnimation STIL = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation HUP = RawAnimation.begin().thenLoop("hop");
    private static final RawAnimation LUCHT = RawAnimation.begin().thenLoop("sprong");
    private static final RawAnimation REN = RawAnimation.begin().thenLoop("ren");
    /** z8: the Reuzenzwaan on water. */
    private static final RawAnimation ZWEM = RawAnimation.begin().thenLoop("zwem"), ZWEMSNEL = RawAnimation.begin().thenLoop("zwemsnel");

    /** z8: this mount drives itself along a line (zone8 lijn/steekpaard/kist): no "in the air" pose from its changing height. */
    protected boolean opSpoor() {
        return false;
    }

    /** Horizontal speed (blocks per tick) from the last tick's movement: walk vs run. */
    private double tempo() {
        double dx = getX() - xo, dz = getZ() - zo;
        return Math.sqrt(dx * dx + dz * dz);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<RijdierEntity>("beweeg", 4, state -> {
            if (voorbeeld) {
                return state.setAndContinue(STIL);
            }
            if (zwemt) {   // z8
                return state.setAndContinue(tempo() > 0.35 ? ZWEMSNEL : ZWEM);
            }
            boolean lucht = !opSpoor() && !isPassenger() && !onGround() && !isInWater() && (soort().vliegt() || Math.abs(getY() - yo) > 0.02);   // (Vahoegje: flaps while it hovers)
            double v = tempo();
            return state.setAndContinue(lucht ? LUCHT : v > 0.2 ? REN : v > 0.015 || state.isMoving() ? HUP : STIL);
        }));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
