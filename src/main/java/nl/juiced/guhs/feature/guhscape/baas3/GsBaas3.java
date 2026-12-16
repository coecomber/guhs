package nl.juiced.guhs.feature.guhscape.baas3;

import java.util.ArrayDeque;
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
import net.minecraft.core.particles.BlockParticleOption;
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
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.guhscape.bericht.GsBericht;
import nl.juiced.guhs.feature.guhscape.gevecht.GsAanvalType;
import nl.juiced.guhs.feature.guhscape.gevecht.GsMonsterStats;
import nl.juiced.guhs.feature.guhscape.gevecht.GsSchade;
import nl.juiced.guhs.feature.guhscape.gevecht.GsVechter;
import nl.juiced.guhs.feature.guhscape.kern.GsBeweging;
import nl.juiced.guhs.feature.guhscape.kern.GsTick;
import nl.juiced.guhs.feature.guhscape.mob.GsGevecht;

/**
 * Golf 4, pakket baas3 (agent bazenC; a copy of bazenA's {@code baas.GsBaas} under its own name, so both can be merged and joined
 * later): what every boss shares (the Rattenkoning's way, made general). A boss is moved only by its fight, once per
 * game tick ({@link #spelTick}, from {@link Bazen3}), on a body of {@link #maat} x {@link #maat} tiles in its {@link Baas3Arena}.
 * <ul>
 *   <li><b>Body and walking</b>: {@link #tile} is its anchor; the body covers {@link #laag} .. {@link #hoog} on x and z (odd sizes
 *   around the middle tile, a 2 x 2 is the anchor and the tiles west / north of it). It walks breadth-first over the room, around
 *   obstacles, and glides from tile to tile within the game tick.</li>
 *   <li><b>Attacks</b>: a hit is rolled at its start and lands on its raak-tick ({@link Treffer}); the protection prayer counts at the
 *   landing ({@code GsSchade.opSpeler}), so flicking works. Telegraphed floor tiles ({@link Vlak}) hit whoever stands on them when they
 *   fall, typeless.</li>
 *   <li><b>The fight</b>: asleep until a guh enters the room, then its intro; nobody in the room for {@link #VERGEET} ticks = reset;
 *   at 0 its death animation, then {@link #naDood} (the loot) and it is gone.</li>
 * </ul>
 * Never saved; {@link Bazen3} puts it back (asleep) when it is missing.
 */
public abstract class GsBaas3 extends PathfinderMob implements GeoEntity, GsVechter {
    public static final int VERGEET = 10;
    /** The look of the base animation (synced): 0 = idle / walking, {@link #DOOD} = dead (the rest is the boss's own). */
    private static final EntityDataAccessor<Integer> HOUDING = SynchedEntityData.defineId(GsBaas3.class, EntityDataSerializers.INT);
    /** Hidden-by-default bones that are shown now (bit mask, the boss's own meaning). */
    private static final EntityDataAccessor<Integer> BOTTEN = SynchedEntityData.defineId(GsBaas3.class, EntityDataSerializers.INT);
    public static final int NORMAAL = 0, DOOD = 99;

    /** A hit on its way to a player (rolled already; the prayer counts at landing). */
    public record Treffer(long tick, UUID speler, int schade, GsAanvalType type) {
    }

    /** A telegraphed floor tile: hits whoever stands on it at {@code valt} for min..max, typeless. */
    public record Vlak(BlockPos tile, long valt, int min, int max) {
    }

    /** What the boss counter shows: ticks until it hits, the label key and its colour. */
    public record Voorspel(int ticks, String label, int kleur) {
    }

    public static final int ROOD = 0xFFFF5040, GROEN = 0xFF50F050, GEEL = 0xFFF0D040, GRIJS = 0xFFD8D8D8, ORANJE = 0xFFFFA830, PAARS = 0xFFC070FF;

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    // ---- the fight (server) ---------------------------------------------------------------------------------------------------
    @Nullable
    public Baas3Arena arena;
    public int hp, max;
    public boolean wakker, dood;
    public long doodTot, introTot, volgende;
    /** The attack in progress (its key), when it started and when it hits. */
    @Nullable
    public String aanloop;
    public long aanloopStart, aanloopRaak;
    @Nullable
    protected UUID aanloopDoel;
    public final List<Treffer> treffers = new ArrayList<>();
    public final List<Vlak> vlakken = new ArrayList<>();
    protected final Map<UUID, Integer> schade = new HashMap<>();
    @Nullable
    public UUID doelwit;
    private long leegSinds = -1;
    /** Test / screenshot helper: no attacks while paused. */
    public boolean pauze;
    /** Test / screenshot helper: the next attack is this one. */
    @Nullable
    public String dwing;
    /** Called once, when the death animation is over: (the boss, who gets the drop). */
    @Nullable
    public BiConsumer<GsBaas3, UUID> naDood;
    /** The game tick being worked off (the last {@link #spelTick}). */
    public long nuTick;
    @Nullable
    private GsMonsterStats statsCache;

    // the smooth walk
    public BlockPos tile = BlockPos.ZERO;
    private Vec3 van = Vec3.ZERO, naar = Vec3.ZERO;
    private int stapTicks, stapTotaal = GsTick.SERVER_TICKS;

    protected GsBaas3(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        setPersistenceRequired();
        hp = max = basisHp();
    }

    public static AttributeSupplier.Builder attributen() {
        return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 1000.0).add(Attributes.MOVEMENT_SPEED, 0.25)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(HOUDING, NORMAAL);
        b.define(BOTTEN, 0);
    }

    public int houding() {
        return entityData.get(HOUDING);
    }

    protected void zetHouding(int h) {
        if (houding() != h) {
            entityData.set(HOUDING, h);
        }
    }

    /** Is hidden bone {@code bit} shown now? */
    public boolean botZichtbaar(int bit) {
        return (entityData.get(BOTTEN) & (1 << bit)) != 0;
    }

    protected void toonBot(int bit, boolean aan) {
        int m = entityData.get(BOTTEN), n = aan ? m | (1 << bit) : m & ~(1 << bit);
        if (n != m) {
            entityData.set(BOTTEN, n);
        }
    }

    // =====================================================================================================================
    // what a boss is
    // =====================================================================================================================

    /** Its footprint (1 .. 4). */
    public abstract int maat();

    public abstract int basisHp();

    /** Its numbers (the max Levenspunten are filled in by {@link #gsStats}). */
    protected abstract GsMonsterStats stats(int maxHp);

    /** One game tick of its own fight; {@code doel}: the guh it goes for (never null). */
    protected abstract void vecht(ServerLevel level, List<ServerPlayer> inKamer, ServerPlayer doel, long nu);

    /** The intro animation when it wakes and how long it takes (ticks), or null. */
    @Nullable
    protected abstract String introAnim();

    protected abstract int introTicks();

    /** Its own things back to the start (helpers, phases). */
    protected abstract void opReset(ServerLevel level);

    /** Its triggerable animations ("dood" and the intro are added by the base). */
    protected abstract String[] acties();

    /** The base loop for a {@link #houding} other than normal/dead, or null (idle / walk). */
    @Nullable
    protected RawAnimation basisAnim(int houding) {
        return null;
    }

    /** The boss counter now, or null (nothing coming). */
    @Nullable
    protected abstract Voorspel voorspel(long nu);

    /** A status line under the boss bar (key under {@code gui.guhs.guhscape.baas3.status.}), "" none. */
    public String status() {
        return "";
    }

    /** Game ticks of its death animation before the loot. */
    protected int doodTicks() {
        return 4;
    }

    /** The message key part when it wakes ({@code gui.guhs.guhscape.baas3.<id>.wakker}). */
    public abstract String id();

    // =====================================================================================================================
    // the body: placing and walking
    // =====================================================================================================================

    /** The lowest x / z of its body around anchor {@code m}. */
    public int laag(int m) {
        return m - maat() / 2;
    }

    public int hoog(int m) {
        return laag(m) + maat() - 1;
    }

    /** Where it stands with anchor {@code m}: the middle of its body. */
    public Vec3 stand(BlockPos m) {
        Vec3 s = GsBeweging.stand(level(), m);
        double h = maat() / 2.0;
        return new Vec3(laag(m.getX()) + h, s.y, laag(m.getZ()) + h);
    }

    /** Into this arena, asleep, on its middle. */
    public void plaats(Baas3Arena a) {
        arena = a;
        zetOp(a.midden());
        setYRot(180f);
        setYBodyRot(180f);
        setYHeadRot(180f);
    }

    public void zetOp(BlockPos t) {
        tile = t.immutable();
        naar = stand(t);
        van = naar;
        stapTicks = 0;
        setPos(naar.x, naar.y, naar.z);
    }

    /** Glide to anchor {@code t} in {@code serverTicks} (one game tick = 12). */
    protected void loopNaar(BlockPos t, int serverTicks) {
        van = position();
        tile = t.immutable();
        naar = stand(t);
        stapTicks = stapTotaal = Math.max(1, serverTicks);
        draai(naar.x - van.x, naar.z - van.z);
    }

    protected void draai(double dx, double dz) {
        if (dx * dx + dz * dz < 1e-6) {
            return;
        }
        float yaw = (float) (Mth.atan2(dz, dx) * (180.0 / Math.PI)) - 90f;
        setYRot(yaw);
        setYBodyRot(yaw);
        setYHeadRot(yaw);
    }

    protected void kijkNaar(Vec3 p) {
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
            p = van.lerp(naar, 1.0 - stapTicks / (double) stapTotaal);
        } else {
            p = naar;
        }
        setPos(p.x, p.y, p.z);
        setDeltaMovement(Vec3.ZERO);
    }

    /** Is tile {@code t} a melee spot (straight next to its body, not a corner)? */
    public boolean naast(BlockPos t) {
        return gsMeleePlek(t, tile);
    }

    /** Is tile {@code t} under its body? */
    public boolean onder(BlockPos t) {
        return t.getX() >= laag(tile.getX()) && t.getX() <= hoog(tile.getX()) && t.getZ() >= laag(tile.getZ()) && t.getZ() <= hoog(tile.getZ());
    }

    /** Tiles from {@code t} to the nearest tile of its body (0 = under it). */
    public int afstand(BlockPos t) {
        return gsAfstand(t, tile);
    }

    @Override
    public boolean gsMeleePlek(BlockPos t, BlockPos m) {
        int lx = laag(m.getX()), hx = hoog(m.getX()), lz = laag(m.getZ()), hz = hoog(m.getZ());
        if (Math.abs(t.getY() - m.getY()) > 1) {
            return false;
        }
        boolean inX = t.getX() >= lx && t.getX() <= hx, inZ = t.getZ() >= lz && t.getZ() <= hz;
        return inX && (t.getZ() == lz - 1 || t.getZ() == hz + 1) || inZ && (t.getX() == lx - 1 || t.getX() == hx + 1);
    }

    @Override
    public int gsAfstand(BlockPos t, BlockPos m) {
        int dx = Math.max(Math.max(laag(m.getX()) - t.getX(), t.getX() - hoog(m.getX())), 0);
        int dz = Math.max(Math.max(laag(m.getZ()) - t.getZ(), t.getZ() - hoog(m.getZ())), 0);
        return Math.max(dx, dz);
    }

    /** How to walk: after a guh (to a melee spot), to within {@code bij} of a tile. */
    protected static final int JAGEN = 0, BIJ = 1;

    private int score(BlockPos m, BlockPos doel, int modus, int bij) {
        if (modus == JAGEN) {
            if (gsAfstand(doel, m) == 0) {
                return 1000;
            }
            if (gsMeleePlek(doel, m)) {
                return 0;
            }
            int ax = Math.abs(doel.getX() - m.getX()), az = Math.abs(doel.getZ() - m.getZ());
            return Math.max(ax, az) * 10 + Math.min(ax, az);
        }
        return Math.max(0, gsAfstand(doel, m) - bij);
    }

    /** Up to {@code n} steps along the shortest way to a melee spot of {@code doel} (breadth-first, around obstacles). */
    protected void jaag(int n, BlockPos doel) {
        stap(n, doel, JAGEN, 0);
    }

    /**
     * Up to {@code n} steps (8 directions, its whole body on the floor) along the shortest way to a place with score 0; no way there:
     * toward the best reachable place. Returns whether it moved.
     */
    protected boolean stap(int n, BlockPos doel, int modus, int bij) {
        if (arena == null || score(tile, doel, modus, bij) == 0) {
            return false;
        }
        Map<BlockPos, BlockPos> vanaf = new HashMap<>();
        ArrayDeque<BlockPos> rij = new ArrayDeque<>();
        vanaf.put(tile, tile);
        rij.add(tile);
        BlockPos best = tile, eind = null;
        int bestScore = score(tile, doel, modus, bij);
        while (!rij.isEmpty() && eind == null) {
            BlockPos m = rij.poll();
            for (int[] d : RICHTING) {
                BlockPos q = m.offset(d[0], 0, d[1]);
                if (vanaf.containsKey(q) || !arena.past(q, maat()) || d[0] != 0 && d[1] != 0
                        && (!arena.past(m.offset(d[0], 0, 0), maat()) || !arena.past(m.offset(0, 0, d[1]), maat()))) {
                    continue;
                }
                vanaf.put(q, m);
                int sc = score(q, doel, modus, bij);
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
            return false;
        }
        List<BlockPos> pad = new ArrayList<>();
        for (BlockPos q = doelTegel; !q.equals(tile); q = vanaf.get(q)) {
            pad.add(0, q);
        }
        loopNaar(pad.get(Math.min(n, pad.size()) - 1), GsTick.SERVER_TICKS);
        return true;
    }

    /** Straight before diagonal (the search's neighbour order). */
    private static final int[][] RICHTING = {{0, 1}, {0, -1}, {1, 0}, {-1, 0}, {1, 1}, {1, -1}, {-1, 1}, {-1, -1}};

    // =====================================================================================================================
    // the fight
    // =====================================================================================================================

    /** Back to the start: asleep on its middle, full Levenspunten, everything on its way gone. */
    public void reset(ServerLevel level) {
        ruimOp(level);
        hp = max = basisHp();
        statsCache = null;
        wakker = false;
        dood = false;
        aanloop = null;
        leegSinds = -1;
        schade.clear();
        doelwit = null;
        zetHouding(NORMAAL);
        entityData.set(BOTTEN, 0);
        opReset(level);
        if (arena != null) {
            plaats(arena);
        }
    }

    /** Hits on their way and telegraphed tiles: gone (the floor shown again). Subclasses add their helpers. */
    protected void ruimOp(ServerLevel level) {
        for (Vlak v : vlakken) {
            toonVloer(level, v.tile(), null);
        }
        vlakken.clear();
        treffers.clear();
    }

    public int procent() {
        return max <= 0 ? 0 : hp * 100 / max;
    }

    /** One game tick; {@code inKamer}: the players in its room now. */
    public void spelTick(ServerLevel level, List<ServerPlayer> inKamer, long nu) {
        if (arena == null) {
            return;
        }
        nuTick = nu;
        landen(level, nu);
        if (dood) {
            if (nu >= doodTot && !isRemoved()) {
                if (naDood != null) {
                    naDood.accept(this, besteRaker());
                }
                discard();
            }
            return;
        }
        if (inKamer.isEmpty()) {
            if (wakker) {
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
        ServerPlayer doel = kiesDoel(inKamer);
        if (!wakker) {
            wakker = true;
            introTot = nu + introTicks();
            volgende = introTot;
            if (introAnim() != null) {
                triggerAnim("actie", introAnim());
            }
            if (doel != null) {
                kijkNaar(doel.position());
            }
            zeg(inKamer, "gui.guhs.guhscape.baas3." + id() + ".wakker");
            wordtWakker(level, nu);
            return;
        }
        if (nu < introTot || doel == null) {
            return;
        }
        vecht(level, inKamer, doel, nu);
    }

    /** Its own wake-up (sound, coffin...). */
    protected void wordtWakker(ServerLevel level, long nu) {
    }

    @Nullable
    protected ServerPlayer kiesDoel(List<ServerPlayer> inKamer) {
        if (doelwit != null) {
            for (ServerPlayer p : inKamer) {
                if (p.getUUID().equals(doelwit)) {
                    return p;
                }
            }
        }
        ServerPlayer best = null;
        int bestAf = Integer.MAX_VALUE;
        for (ServerPlayer p : inKamer) {
            int af = afstand(GsTick.loper(p).tile);
            if (af < bestAf) {
                bestAf = af;
                best = p;
            }
        }
        doelwit = best == null ? null : best.getUUID();
        return best;
    }

    /** The start of an attack: its key, animation and when it hits. */
    protected void begin(String soort, @Nullable String anim, ServerPlayer doel, long nu, int raak, int snelheid) {
        aanloop = soort;
        aanloopStart = nu;
        aanloopRaak = nu + raak;
        aanloopDoel = doel.getUUID();
        volgende = nu + snelheid;
        kijkNaar(doel.position());
        if (anim != null) {
            triggerAnim("actie", anim);
        }
    }

    /** Plan a rolled hit on a player at tick {@code tick}. */
    protected void plan(ServerPlayer p, long tick, int maxHit, GsAanvalType type) {
        int d = type == GsAanvalType.ONWEERBAAR ? 1 + getRandom().nextInt(Math.max(1, maxHit)) : GsSchade.rol(gsStats(), p, type, maxHit);
        treffers.add(new Treffer(tick, p.getUUID(), d, type));
    }

    /** The hits and tiles due this tick. */
    protected void landen(ServerLevel level, long nu) {
        for (Iterator<Treffer> it = treffers.iterator(); it.hasNext();) {
            Treffer t = it.next();
            if (t.tick() > nu) {
                continue;
            }
            it.remove();
            ServerPlayer p = level.getServer().getPlayerList().getPlayer(t.speler());
            if (p != null && p.level() == level && arena != null && arena.binnen(GsTick.loper(p).tile) && GsGevecht.hp(p) > 0) {
                int echt = GsSchade.opSpeler(p, this, t.schade(), t.type());
                geland(level, p, t, echt);
            }
        }
        boolean gevallen = false;
        for (Iterator<Vlak> it = vlakken.iterator(); it.hasNext();) {
            Vlak v = it.next();
            if (v.valt() > nu) {
                vlakWacht(level, v);
                continue;
            }
            it.remove();
            gevallen = true;
            toonVloer(level, v.tile(), null);
            for (ServerPlayer p : level.players()) {
                BlockPos t = GsTick.loper(p).tile;
                if (t.getX() == v.tile().getX() && t.getZ() == v.tile().getZ() && Math.abs(t.getY() - v.tile().getY()) <= 1 && GsGevecht.hp(p) > 0
                        && arena != null && arena.inArena(t)) {
                    int s = v.min() + getRandom().nextInt(Math.max(1, v.max() - v.min() + 1));
                    GsSchade.opSpeler(p, this, s, GsAanvalType.ONWEERBAAR);
                    vlakRaak(level, p, v);
                }
            }
            vlakGevallen(level, v);
        }
        if (gevallen) {
            vlakkenKlaar(level);
        }
    }

    /** A hit landed on a player (its effect). */
    protected void geland(ServerLevel level, ServerPlayer p, Treffer t, int echt) {
    }

    /** A telegraphed tile still coming (its particles). */
    protected void vlakWacht(ServerLevel level, Vlak v) {
    }

    protected void vlakGevallen(ServerLevel level, Vlak v) {
    }

    protected void vlakRaak(ServerLevel level, ServerPlayer p, Vlak v) {
    }

    protected void vlakkenKlaar(ServerLevel level) {
    }

    /** Telegraph tile {@code t}: shown as {@code st} to the players in the arena until it falls. */
    protected void markeer(ServerLevel level, BlockPos t, long valt, int min, int maxS, BlockState st) {
        vlakken.add(new Vlak(t.immutable(), valt, min, maxS));
        toonVloer(level, t, st);
    }

    /** Show the floor block under a tile as {@code st} to the players in the arena (null: the real block again). */
    protected void toonVloer(ServerLevel level, BlockPos tile, @Nullable BlockState st) {
        BlockPos b = tile.below();
        BlockState echt = level.getBlockState(b);
        for (ServerPlayer p : level.players()) {
            if (arena != null && arena.inArena(p.blockPosition())) {
                p.connection.send(new ClientboundBlockUpdatePacket(b, st != null ? st : echt));
            }
        }
    }

    /** For the boss counter: what comes next. */
    public Voorspel teller(long nu) {
        if (!wakker || dood) {
            return null;
        }
        if (nu < introTot) {
            return new Voorspel((int) (introTot - nu), "intro", GRIJS);
        }
        return voorspel(nu);
    }

    // ---- helpers ----------------------------------------------------------------------------------------------------------------

    protected void zeg(List<ServerPlayer> inKamer, String sleutel) {
        for (ServerPlayer p : inKamer) {
            GsBericht.stuur(p, Component.translatable(sleutel), GsBericht.LET_OP);
        }
    }

    protected void geluid(ServerLevel level, SoundEvent s, float vol, float pitch) {
        level.playSound(null, getX(), getY(), getZ(), s, SoundSource.HOSTILE, vol, pitch);
    }

    protected void deeltjes(ServerLevel level, ParticleOptions o, double x, double y, double z, int n, double spreiding) {
        level.sendParticles(o, x, y, z, n, spreiding, spreiding * 0.5, spreiding, 0.02);
    }

    protected void stof(ServerLevel level, BlockState st, int n) {
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, st), getX(), getY() + 0.1, getZ(), n, maat() * 0.4, 0.1, maat() * 0.4, 0.1);
    }

    /** A trail of particles from {@code a} to {@code b} in an arc. */
    protected static void boog(ServerLevel level, ParticleOptions o, Vec3 a, Vec3 b, double hoogte, int stappen) {
        for (int i = 0; i <= stappen; i++) {
            Vec3 q = a.lerp(b, i / (double) stappen).add(0, Math.sin(Math.PI * i / stappen) * hoogte, 0);
            level.sendParticles(o, q.x, q.y, q.z, 2, 0.05, 0.05, 0.05, 0);
        }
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

    @Nullable
    protected ServerPlayer speler(ServerLevel level, @Nullable UUID u) {
        return u == null ? null : level.getServer().getPlayerList().getPlayer(u);
    }

    protected static final BlockState SCHADUW = Blocks.BLACK_CONCRETE.defaultBlockState();

    // =====================================================================================================================
    // GsVechter
    // =====================================================================================================================

    @Override
    public GsMonsterStats gsStats() {
        if (statsCache == null || statsCache.maxHp() != max) {
            statsCache = stats(max);
        }
        return statsCache;
    }

    /** Forget the cached stats (when they change during the fight, e.g. weakened). */
    protected void statsVeranderd() {
        statsCache = null;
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
    public int gsGrootte() {
        return maat();
    }

    @Override
    public boolean gsAanvalbaar(ServerPlayer p) {
        return !dood && hp > 0 && isAlive() && (arena == null || arena.binnen(GsTick.loper(p).tile));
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
            if (aanloop == null) {
                triggerAnim("actie", "geraakt");
            }
        }
    }

    @Override
    public void gsDood(ServerPlayer doder) {
        if (dood) {
            return;
        }
        schade.merge(doder.getUUID(), 0, Integer::sum);
        sterf();
    }

    /** To its death animation (the loot follows when it is over). */
    protected void sterf() {
        hp = 0;
        dood = true;
        doodTot = nuTick + doodTicks();
        aanloop = null;
        zetHouding(DOOD);
        triggerAnim("actie", "dood");
        if (level() instanceof ServerLevel sl) {
            ruimOp(sl);
        }
    }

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
    // GeckoLib (animation names from the user's notitie.md)
    // =====================================================================================================================

    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle"), LOOP = RawAnimation.begin().thenLoop("loop");

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<GsBaas3>("beweeg", 3, state -> {
            GsBaas3 b = state.animatable();
            int h = b.houding();
            if (h == DOOD) {
                return PlayState.STOP;
            }
            RawAnimation eigen = h == NORMAAL ? null : b.basisAnim(h);
            return state.setAndContinue(eigen != null ? eigen : state.isMoving() && b.kanLopen() ? LOOP : IDLE);
        }));
        AnimationController<GsBaas3> actie = new AnimationController<>("actie", 1, state -> PlayState.STOP);
        for (String a : acties()) {
            actie.triggerableAnim(a, RawAnimation.begin().thenPlay(a));
        }
        actie.triggerableAnim("geraakt", RawAnimation.begin().thenPlay("geraakt"));
        String intro = introAnim();
        if (intro != null) {
            actie.triggerableAnim(intro, RawAnimation.begin().thenPlay(intro));
        }
        actie.triggerableAnim("dood", RawAnimation.begin().thenPlayAndHold(doodAnim()));
        controllers.add(actie);
    }

    /** Does it have a walk animation ({@code loop})? (the Mijnworm does not: he never walks) */
    protected boolean kanLopen() {
        return true;
    }

    /** The death animation's name (held on its last frame). */
    protected String doodAnim() {
        return "dood";
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
