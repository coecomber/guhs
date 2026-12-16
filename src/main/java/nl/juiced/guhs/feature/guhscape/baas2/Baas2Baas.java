package nl.juiced.guhs.feature.guhscape.baas2;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.BiConsumer;

import javax.annotation.Nullable;

import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.object.PlayState;
import com.geckolib.util.GeckoLibUtil;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.guhscape.bericht.GsBericht;
import nl.juiced.guhs.feature.guhscape.gevecht.GsAanvalType;
import nl.juiced.guhs.feature.guhscape.gevecht.GsMonsterStats;
import nl.juiced.guhs.feature.guhscape.gevecht.GsVechter;
import nl.juiced.guhs.feature.guhscape.kern.GsBeweging;
import nl.juiced.guhs.feature.guhscape.kern.GsTick;
import nl.juiced.guhs.feature.guhscape.mob.GsGevecht;

/**
 * What the four golf-4 bosses of bazenB share (the Rattenkoning of golf 3 is the example): a body on a tile grid that only the fight
 * moves (smooth steps of one game tick, a breadth-first walk for its N x N), Levenspunten and the {@link GsVechter} contract, hits on
 * their way to players (rolled at the release, the protection prayer counts at landing), telegraphed floor tiles (shown only to the
 * guhs in the arena, put back afterwards), kill credit, the red flash, and the synced look ({@link #houding()}: the base animation;
 * {@link #toon()}: optional bones shown). Every boss adds its own song in {@link #vecht}. Never saved: {@link Baas2} puts it back.
 */
public abstract class Baas2Baas extends PathfinderMob implements GeoEntity, GsVechter {
    private static final EntityDataAccessor<Integer> HOUDING = SynchedEntityData.defineId(Baas2Baas.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> TOON = SynchedEntityData.defineId(Baas2Baas.class, EntityDataSerializers.INT);
    /** Base looks: idle/walk, asleep, dead (held), gone (dug in / dived, held + invisible), hiding (held), acid salvo (loop). */
    public static final int NORMAAL = 0, SLAAP = 1, DOOD = 2, WEG = 3, SCHUIL = 4, SALVO = 5, DUIKT = 6;
    /** Ticks without anybody in the fight until the boss resets. */
    public static final int VERGEET = 10;

    /** A hit on its way to a player (rolled already; the prayer counts when it lands). {@code soort}: the counter kind (particles). */
    public record Treffer(long tick, UUID speler, int schade, GsAanvalType type, int soort) {
    }

    /** A floor tile shown as {@code toon} until game tick {@code tot}. */
    public record Tegel(BlockPos tile, long tot, BlockState toon) {
    }

    /**
     * Something that falls on tiles at {@code tick} (typeless: no prayer helps, step away): {@code min..max} on the tiles {@code vol},
     * half that on {@code half}. {@code soort}: the counter kind (particles).
     */
    public record Inslag(List<BlockPos> vol, List<BlockPos> half, long tick, int min, int max, int soort) {
    }

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    @Nullable
    public Baas2Arena arena;
    public int hp, max, fase = 1;
    /** The game tick being worked off. */
    public long nuTick;
    public final List<Treffer> treffers = new ArrayList<>();
    public final Map<BlockPos, Tegel> tegels = new HashMap<>();
    public final List<Inslag> inslagen = new ArrayList<>();
    protected final Map<UUID, Integer> schade = new HashMap<>();
    @Nullable
    public UUID doelwit;
    /** Test / screenshot helpers: no attacks while paused; the next attack is this one. */
    public boolean pauze;
    @Nullable
    public String dwing;
    public boolean dood;
    public long doodTot;
    private long leegSinds = -1;
    /** Called once, when the death animation is over: (the boss, who gets the drop). */
    @Nullable
    public BiConsumer<Baas2Baas, UUID> naDood;

    // the smooth walk; hoogte: how far the body sits under its tile (the Zeevads in the water, a mole underground)
    public BlockPos tile = BlockPos.ZERO;
    private Vec3 van = Vec3.ZERO, naar = Vec3.ZERO;
    private int stapTicks;
    protected double hoogte;

    protected Baas2Baas(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        setPersistenceRequired();
        hp = max = basisStats().maxHp();
    }

    public static AttributeSupplier.Builder attributen() {
        return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 1000.0).add(Attributes.MOVEMENT_SPEED, 0.25)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
    }

    // ---- what every boss says about itself ----------------------------------------------------------------------------------------

    /** Its id ({@code reuzenmol}...); the entity is {@code guhs:gs_<id>}. */
    public abstract String baasId();

    /** Its numbers from gevechtsdata.json. */
    public abstract GsMonsterStats basisStats();

    /** One game tick of its song (the hits due have landed already); {@code inArena}: the guhs in the fight now (not empty). */
    protected abstract void vecht(ServerLevel level, List<ServerPlayer> inArena, long nu);

    /** For the boss counter: ticks until the next thing hits and what ({@link Baas2Payloads.Teller}); {-1, -1} = nothing. */
    public abstract int[] teller(long nu);

    /** Back to the start (asleep where it sleeps), its own state. */
    protected abstract void resetEigen(ServerLevel level);

    /** The animations its actie controller can trigger. */
    protected abstract String[] acties();

    /** Asleep (poke it awake)? */
    public boolean slaapt() {
        return false;
    }

    // ---- synced look ----------------------------------------------------------------------------------------------------------------

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(HOUDING, NORMAAL);
        b.define(TOON, 0);
    }

    public int houding() {
        return entityData.get(HOUDING);
    }

    public void zetHouding(int h) {
        if (houding() != h) {
            entityData.set(HOUDING, h);
        }
        setInvisible(h == WEG);
    }

    /** Bit mask of the optional bones shown (the mole's clod...). */
    public int toon() {
        return entityData.get(TOON);
    }

    public void zetToon(int bits) {
        if (toon() != bits) {
            entityData.set(TOON, bits);
        }
    }

    // ---- placing and walking -------------------------------------------------------------------------------------------------------

    /** Into this arena, on its start tile (asleep where it sleeps), full Levenspunten. */
    public void plaats(Baas2Arena a) {
        arena = a;
        zetOp(a.start());
    }

    public void zetOp(BlockPos t) {
        tile = t.immutable();
        naar = stand(t);
        van = naar;
        stapTicks = 0;
        setPos(naar.x, naar.y, naar.z);
    }

    protected Vec3 stand(BlockPos t) {
        return GsBeweging.stand(level(), t).add(0, -hoogte, 0);
    }

    protected void loopNaar(BlockPos t) {
        van = position();
        tile = t.immutable();
        naar = stand(t);
        stapTicks = GsTick.SERVER_TICKS;
        draai(naar.x - van.x, naar.z - van.z);
    }

    /** Sinks / rises the body (hoogte) on its own tile, smoothly within a game tick. */
    protected void zetHoogte(double h) {
        hoogte = h;
        van = position();
        naar = stand(tile);
        stapTicks = GsTick.SERVER_TICKS;
    }

    public void draai(double dx, double dz) {
        if (dx * dx + dz * dz < 1e-6) {
            return;
        }
        float yaw = (float) (Mth.atan2(dz, dx) * (180.0 / Math.PI)) - 90f;
        setYRot(yaw);
        setYBodyRot(yaw);
        setYHeadRot(yaw);
    }

    public void kijkNaar(Vec3 p) {
        draai(p.x - getX(), p.z - getZ());
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide() || !isAlive() || tile == BlockPos.ZERO) {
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

    protected int half() {
        return gsGrootte() / 2;
    }

    /** Is tile {@code t} straight next to its N x N (melee reach, not a corner)? */
    public boolean naast(BlockPos t) {
        return GsVechter.super.gsMeleePlek(t, tile);
    }

    /** Is tile {@code t} under it? */
    public boolean onder(BlockPos t) {
        return Math.abs(t.getX() - tile.getX()) <= half() && Math.abs(t.getZ() - tile.getZ()) <= half();
    }

    /** Tiles from {@code t} to its body (0 = under it). */
    public int afstand(BlockPos t) {
        return GsVechter.super.gsAfstand(t, tile);
    }

    /** Up to {@code n} steps (8 directions, its whole body on the floor) along the shortest way to a tile straight next to {@code doel}. */
    protected void jaag(int n, BlockPos doel) {
        if (arena == null || naast(doel)) {
            return;
        }
        int h = half();
        Map<BlockPos, BlockPos> vanaf = new HashMap<>();
        java.util.ArrayDeque<BlockPos> rij = new java.util.ArrayDeque<>();
        vanaf.put(tile, tile);
        rij.add(tile);
        BlockPos best = tile, eind = null;
        int bestScore = score(tile, doel);
        while (!rij.isEmpty() && eind == null && vanaf.size() < 2000) {
            BlockPos m = rij.poll();
            for (int[] d : RICHTING) {
                BlockPos q = m.offset(d[0], 0, d[1]);
                if (vanaf.containsKey(q) || !arena.past(q, h)) {
                    continue;
                }
                vanaf.put(q, m);
                int sc = score(q, doel);
                if (sc == 0) {
                    eind = q;
                    break;
                }
                if (sc < bestScore) {
                    bestScore = sc;
                    best = q;
                }
                rij.add(q);
            }
        }
        BlockPos doelTegel = eind != null ? eind : best;
        if (doelTegel.equals(tile)) {
            return;
        }
        List<BlockPos> pad = new ArrayList<>();
        for (BlockPos q = doelTegel; !q.equals(tile); q = vanaf.get(q)) {
            pad.add(0, q);
        }
        loopNaar(pad.get(Math.min(n, pad.size()) - 1));
    }

    private int score(BlockPos m, BlockPos p) {
        int h = half();
        int ax = Math.abs(p.getX() - m.getX()), az = Math.abs(p.getZ() - m.getZ());
        if (ax <= h && az <= h) {
            return 1000;
        }
        if (ax <= h && az == h + 1 || az <= h && ax == h + 1) {
            return 0;
        }
        return Math.max(ax, az) * 10 + Math.min(ax, az);
    }

    static final int[][] RICHTING = {{0, 1}, {0, -1}, {1, 0}, {-1, 0}, {1, 1}, {1, -1}, {-1, 1}, {-1, -1}};

    // ---- the fight -----------------------------------------------------------------------------------------------------------------

    /** Back to the start: full Levenspunten, hits and tiles gone, its own state reset. */
    public void reset(ServerLevel level) {
        ruimOp(level);
        hp = max = basisStats().maxHp();
        fase = 1;
        dood = false;
        leegSinds = -1;
        schade.clear();
        doelwit = null;
        hoogte = 0;
        zetToon(0);
        zetHouding(NORMAAL);
        if (arena != null) {
            plaats(arena);
        }
        resetEigen(level);
    }

    /** Hits on their way and shown tiles: gone (the floor put back). Helpers are the boss's own. */
    public void ruimOp(ServerLevel level) {
        for (Tegel t : tegels.values()) {
            toonVloer(level, t.tile(), null);
        }
        tegels.clear();
        treffers.clear();
        inslagen.clear();
    }

    public int procent() {
        return max <= 0 ? 0 : hp * 100 / max;
    }

    /** One game tick of the fight; {@code inArena}: the guhs in the fight now. */
    public void spelTick(ServerLevel level, List<ServerPlayer> inArena, long nu) {
        nuTick = nu;
        landen(level, nu);
        tegelsTerug(level, nu);
        if (dood) {
            if (nu >= doodTot) {
                dood = false;
                if (naDood != null) {
                    naDood.accept(this, besteRaker());
                }
                naDoodKlaar(level);
            }
            return;
        }
        if (inArena.isEmpty()) {
            if (inGevecht()) {
                if (leegSinds < 0) {
                    leegSinds = nu;
                } else if (nu - leegSinds >= VERGEET) {
                    reset(level);
                }
            }
            return;
        }
        leegSinds = -1;
        if (pauze) {
            return;
        }
        vecht(level, inArena, nu);
    }

    /** Is a fight going on (not asleep / untouched)? */
    public abstract boolean inGevecht();

    /** "Aanporren" a sleeping boss (Opa Dutkrab, Hatsjoerak): it wakes up. */
    public void por(ServerLevel level, ServerPlayer p, long nu) {
    }

    /** After the death animation and the loot: gone (the arena brings a new one); the dragon falls asleep instead. */
    protected void naDoodKlaar(ServerLevel level) {
        discard();
    }

    @Nullable
    protected ServerPlayer kiesDoel(List<ServerPlayer> inArena) {
        if (doelwit != null) {
            for (ServerPlayer p : inArena) {
                if (p.getUUID().equals(doelwit)) {
                    return p;
                }
            }
        }
        ServerPlayer best = null;
        int bestAf = Integer.MAX_VALUE;
        for (ServerPlayer p : inArena) {
            int af = afstand(GsTick.loper(p).tile);
            if (af < bestAf) {
                bestAf = af;
                best = p;
            }
        }
        doelwit = best == null ? null : best.getUUID();
        return best;
    }

    /** A hit rolled now, landing at {@code tick}. */
    protected void plan(ServerPlayer p, long tick, int schade, GsAanvalType type, int soort) {
        treffers.add(new Treffer(tick, p.getUUID(), schade, type, soort));
    }

    /** The hits due this tick (only on guhs still in the fight). */
    private void landen(ServerLevel level, long nu) {
        List<Treffer> nuRaak = new ArrayList<>();
        for (Iterator<Treffer> it = treffers.iterator(); it.hasNext();) {
            Treffer t = it.next();
            if (t.tick() <= nu) {
                nuRaak.add(t);
                it.remove();
            }
        }
        for (Treffer t : nuRaak) {
            ServerPlayer p = level.getServer().getPlayerList().getPlayer(t.speler());
            if (p != null && p.level() == level && arena != null && arena.binnen(GsTick.loper(p).tile) && GsGevecht.hp(p) > 0) {
                if (t.type().melee() && !raaktNog(GsTick.loper(p).tile)) {
                    continue;   // (stepped out of its reach during the wind-up)
                }
                int echt = Baas2.raak(p, this, t.schade(), t.type());
                geland(level, p, t, echt);
            }
        }
        List<Inslag> nuVal = new ArrayList<>();
        for (Iterator<Inslag> it = inslagen.iterator(); it.hasNext();) {
            Inslag i = it.next();
            if (i.tick() <= nu) {
                nuVal.add(i);
                it.remove();
            }
        }
        for (Inslag i : nuVal) {
            inslag(level, i);
            if (arena == null) {
                continue;
            }
            for (ServerPlayer p : level.players()) {
                BlockPos t = GsTick.loper(p).tile;
                if (!arena.binnen(t) || GsGevecht.hp(p) <= 0) {
                    continue;
                }
                boolean vol = op(i.vol(), t), half = !vol && op(i.half(), t);
                if (vol || half) {
                    int d = i.min() + getRandom().nextInt(Math.max(1, i.max() - i.min() + 1));
                    Baas2.raak(p, this, half ? d / 2 : d, GsAanvalType.ONWEERBAAR);
                }
            }
        }
    }

    static boolean op(List<BlockPos> l, BlockPos t) {
        for (BlockPos q : l) {
            if (q.getX() == t.getX() && q.getZ() == t.getZ() && Math.abs(q.getY() - t.getY()) <= 1) {
                return true;
            }
        }
        return false;
    }

    /** A melee hit lands only when the guh is still in its reach (default: straight next to its body). */
    protected boolean raaktNog(BlockPos t) {
        return naast(t);
    }

    /** Particles and sound where an {@link Inslag} falls. */
    protected void inslag(ServerLevel level, Inslag i) {
    }

    /** A hit landed on a guh (particles, extra effects). */
    protected void geland(ServerLevel level, ServerPlayer p, Treffer t, int echt) {
    }

    /** Shows a floor tile until {@code tot} (only to the guhs in this arena). */
    protected void markeer(ServerLevel level, BlockPos t, BlockState st, long tot) {
        tegels.put(t.immutable(), new Tegel(t.immutable(), tot, st));
        toonVloer(level, t, st);
    }

    private void tegelsTerug(ServerLevel level, long nu) {
        for (Iterator<Tegel> it = tegels.values().iterator(); it.hasNext();) {
            Tegel t = it.next();
            if (nu >= t.tot()) {
                it.remove();
                toonVloer(level, t.tile(), null);
            }
        }
    }

    /** Show the floor block under a tile as {@code st} to the guhs in the arena (null: the real block again). */
    protected void toonVloer(ServerLevel level, BlockPos tile, @Nullable BlockState st) {
        BlockPos b = tile.below();
        BlockState echt = level.getBlockState(b);
        for (ServerPlayer p : level.players()) {
            if (arena != null && arena.inArena(p.blockPosition())) {
                try {
                    p.connection.send(new ClientboundBlockUpdatePacket(b, st != null ? st : echt));
                } catch (RuntimeException e) {
                    // (a game test's mock player has no connection)
                }
            }
        }
    }

    /** Puts a guh on a tile at once (thrown aside...): its action stops, the client jumps along. */
    protected static void zetSpeler(ServerPlayer p, BlockPos t) {
        GsTick.stop(p);
        Vec3 pos = GsBeweging.stand(p.level(), t);
        p.teleportTo(pos.x, pos.y, pos.z);
        GsBeweging.zet(p, t);
    }

    protected void zeg(List<ServerPlayer> inArena, String sleutel) {
        for (ServerPlayer p : inArena) {
            GsBericht.stuur(p, Component.translatable(sleutel), GsBericht.LET_OP);
        }
    }

    protected void geluid(ServerLevel level, SoundEvent s, float vol, float pitch) {
        level.playSound(null, getX(), getY(), getZ(), s, SoundSource.HOSTILE, vol, pitch);
    }

    protected void deeltjes(ServerLevel level, ParticleOptions o, double x, double y, double z, int n, double spreiding) {
        level.sendParticles(o, x, y, z, n, spreiding, spreiding * 0.5, spreiding, 0.02);
    }

    /** A projectile's trail from its mouth to the guh. */
    protected void spoor(ServerLevel level, Vec3 a, Vec3 b, ParticleOptions o, double boog) {
        for (int i = 0; i <= 12; i++) {
            Vec3 q = a.lerp(b, i / 12.0).add(0, Math.sin(Math.PI * i / 12.0) * boog, 0);
            level.sendParticles(o, q.x, q.y, q.z, 2, 0.05, 0.05, 0.05, 0);
        }
    }

    /** Where its mouth is (for trails): in front of the middle, at {@code y} above it. */
    protected Vec3 bek(double voor, double y) {
        return position().add(Vec3.directionFromRotation(0, getYRot()).scale(voor)).add(0, y + hoogte, 0);
    }

    @Nullable
    protected UUID besteRaker() {
        UUID beste = null;
        int meest = -1;
        for (Map.Entry<UUID, Integer> e : schade.entrySet()) {
            if (e.getValue() > meest) {
                meest = e.getValue();
                beste = e.getKey();
            }
        }
        return beste;
    }

    /** Dies: the death animation ({@code ticks} game ticks), then {@link #naDood} and {@link #naDoodKlaar}. */
    protected void sterf(ServerLevel level, int ticks) {
        dood = true;
        doodTot = nuTick + ticks;
        hp = 0;
        ruimOp(level);
        zetToon(0);
        zetHouding(DOOD);
    }

    // =====================================================================================================================
    // GsVechter
    // =====================================================================================================================

    @Override
    public GsMonsterStats gsStats() {
        return basisStats();
    }

    @Override
    public int gsHp() {
        return hp;
    }

    /** A hit takes {@code verlies}; a boss may change that (halved, nothing while it hides...). */
    protected int pasSchadeAan(int verlies) {
        return verlies;
    }

    @Override
    public void gsZetHp(int nieuw) {
        int verlies = hp - nieuw;
        if (verlies > 0) {
            verlies = Math.max(0, pasSchadeAan(verlies));
        }
        hp = Math.max(0, Math.min(max, hp - verlies));
    }

    @Override
    public int gsGrootte() {
        return 3;
    }

    /** Its own tile, not the one the attack code derives from the body (it may sit in the water or under the floor). */
    @Override
    public boolean gsMeleePlek(BlockPos t, BlockPos ignore) {
        return GsVechter.super.gsMeleePlek(t, tile);
    }

    @Override
    public int gsAfstand(BlockPos t, BlockPos ignore) {
        return GsVechter.super.gsAfstand(t, tile);
    }

    @Override
    public boolean gsAanvalbaar(ServerPlayer p) {
        return !dood && hp > 0 && isAlive() && !slaapt() && arena != null && arena.binnen(GsTick.loper(p).tile);
    }

    @Override
    public void gsGeraakt(ServerPlayer door, int s) {
        schade.merge(door.getUUID(), s, Integer::sum);
        if (doelwit == null) {
            doelwit = door.getUUID();
        }
        if (s > 0 && hp > 0 && level() instanceof ServerLevel sl) {
            invulnerableTime = 0;
            hurtServer(sl, sl.damageSources().generic(), 0.01f);   // (only the red flash)
            setHealth(getMaxHealth());
            geraaktAnim();
        }
    }

    /** The short "geraakt" animation when it is idle. */
    protected void geraaktAnim() {
    }

    @Override
    public void gsDood(ServerPlayer doder) {
        if (dood) {
            return;
        }
        schade.merge(doder.getUUID(), 0, Integer::sum);
        if (level() instanceof ServerLevel sl) {
            sterfNu(sl);
        }
    }

    /** Its own death (animation length, sound). */
    protected abstract void sterfNu(ServerLevel level);

    @Override
    public boolean isInvulnerableTo(ServerLevel level, DamageSource source) {
        return false;
    }

    // =====================================================================================================================
    // a body that only the fight moves
    // =====================================================================================================================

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
    public boolean isPushedByFluid() {
        return false;
    }

    @Override
    public boolean isNoGravity() {
        return true;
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

    // =====================================================================================================================
    // GeckoLib: "beweeg" plays the base look (houding), "actie" the attacks (triggered)
    // =====================================================================================================================

    protected static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle"), LOOP = RawAnimation.begin().thenLoop("loop"),
            SLAAP_ANIM = RawAnimation.begin().thenLoop("slaap"), DOOD_ANIM = RawAnimation.begin().thenPlayAndHold("dood"),
            ONDER_ANIM = RawAnimation.begin().thenPlayAndHold("onderduiken"), SCHUIL_ANIM = RawAnimation.begin().thenPlayAndHold("schuilen"),
            SALVO_ANIM = RawAnimation.begin().thenLoop("zuur_salvo");

    /** Has the model a walk loop? */
    protected boolean heeftLoop() {
        return true;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<Baas2Baas>("beweeg", 3, state -> {
            Baas2Baas b = state.animatable();
            return switch (b.houding()) {
                case SLAAP -> state.setAndContinue(SLAAP_ANIM);
                case DOOD -> state.setAndContinue(DOOD_ANIM);
                case WEG, DUIKT -> state.setAndContinue(ONDER_ANIM);
                case SCHUIL -> state.setAndContinue(SCHUIL_ANIM);
                case SALVO -> state.setAndContinue(SALVO_ANIM);
                default -> state.setAndContinue(state.isMoving() && b.heeftLoop() ? LOOP : IDLE);
            };
        }));
        AnimationController<Baas2Baas> actie = new AnimationController<>("actie", 1, state -> PlayState.STOP);
        for (String a : acties()) {
            actie.triggerableAnim(a, RawAnimation.begin().thenPlay(a));
        }
        controllers.add(actie);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
