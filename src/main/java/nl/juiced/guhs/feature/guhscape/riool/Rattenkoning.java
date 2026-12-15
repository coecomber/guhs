package nl.juiced.guhs.feature.guhscape.riool;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.BiConsumer;

import javax.annotation.Nullable;

import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.object.PlayState;
import com.geckolib.animation.RawAnimation;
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
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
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
import nl.juiced.guhs.feature.guhscape.kern.GsPayloads;
import nl.juiced.guhs.feature.guhscape.kern.GsTick;
import nl.juiced.guhs.feature.guhscape.mob.GsGevecht;
import nl.juiced.guhs.feature.guhscape.mob.GsMonsterBrein;
import nl.juiced.guhs.feature.guhscape.riool.KoningLied.Soort;

/**
 * De Rattenkoning (an entry boss, user decision: cb 60, 300 LP, soft hits; the user's model and notes): a fat rat with a crown of bottle caps on a 3 x 3 footprint, the
 * prayer practice boss of the riool. Worked off once per game tick by {@link Riool} ({@link #spelTick}), after the players moved.
 * <ul>
 *   <li><b>The song</b> ({@link KoningLied}): every 4 ticks (phase 3: every 3) one attack with a visible wind-up: melee
 *   ({@code aanval_bijt} / {@code aanval_staart}, a squeak, red crits; hits 1 tick after the start), magic ({@code aanval_magie}:
 *   the magic rat lifts its glowing staff, green sparks, the evoker sound; the green sewer ball flies at +2 and hits at +3) or ranged
 *   ({@code aanval_boog}: the catapult rat, white fluff; the fur ball flies at +2, hits at +3). The right protection prayer at the
 *   hit tick = 0 damage, so flicking pays.</li>
 *   <li><b>Stones</b> ({@code stenen_sprong}): he lands at +2, shadows (black tiles) on every player's tile plus a few more; 3 ticks
 *   later (phase 3: 2) the stones fall, typeless: step away.</li>
 *   <li><b>Phases</b>: 1 (100-80 %) melee, he walks to you (not next to him for a while: a green ball instead); at 80 % and 55 % he
 *   throws a {@link Kaasbrok} and runs to it ({@code ren}) to eat it ({@code eet}: 5 bites, 4 % each), meanwhile only magic, ranged and
 *   stones (phase 2); kick it away or pick it up before he gets there. Below 30 %: {@code fase3} (stamping), to the middle, his
 *   swarm ({@code roep}: 6 rats + 2 per extra guh out of the grates), faster; a second swarm at 15 %.</li>
 *   <li><b>Together</b>: +150 Levenspunten per extra guh in the room (never less during a fight), and a bigger swarm.</li>
 * </ul>
 * Never saved; {@link Riool} puts him back (sleeping) when he is missing.
 */
public class Rattenkoning extends PathfinderMob implements GeoEntity, GsVechter {
    public static final int BASIS_HP = 300, EXTRA_HP = 150, ZWERM = 6, ZWERM_EXTRA = 2, HEEL_PROCENT = 4;
    public static final int MAX_BIJT = 10, MAX_STAART = 9, MAX_MAGIE = 9, MAX_BOOG = 9, STEEN_MIN = 5, STEEN_MAX = 9;
    /** Combat level (user decision, golf 3 round 3: an entry boss for level 40-60 guhs who learn their prayers). */
    public static final int LEVEL = 60;
    /** Ticks without anybody in the room until he resets. */
    public static final int VERGEET = 10;
    /** Game tests fix the song's seed (-1 = random). */
    public static long zaad = -1;

    public enum Doen {
        SLAAP, VECHT, REN, EET, STAMP, NAAR_MIDDEN, ROEP, DOOD
    }

    /** The look of the base animation (synced): 0 idle/walk, 1 run, 2 eat, 3 dead. */
    private static final EntityDataAccessor<Integer> HOUDING = SynchedEntityData.defineId(Rattenkoning.class, EntityDataSerializers.INT);
    public static final int NORMAAL = 0, RENT = 1, EET = 2, DOOD = 3;

    /** A hit on its way to a player (rolled already; the prayer counts at landing). */
    public record Treffer(long tick, UUID speler, int schade, GsAanvalType type) {
    }

    /** A stone that falls on a tile at {@code valt}. */
    public record Steen(BlockPos tile, long valt) {
    }

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    // ---- the fight (server) -----------------------------------------------------------------------------------------------------
    @Nullable
    public RioolKamer kamer;
    public int hp = BASIS_HP, max = BASIS_HP, fase = 1;
    public Doen doen = Doen.SLAAP;
    public long doenTot, volgende;
    @Nullable
    public Soort aanloop;
    public long aanloopStart;
    @Nullable
    private UUID aanloopDoel;
    private int meleeWacht;
    public final List<Treffer> treffers = new ArrayList<>();
    public final List<Steen> stenen = new ArrayList<>();
    public KoningLied lied = new KoningLied(1);
    public boolean kaas80, kaas55, zwerm30, zwerm15;
    private long leegSinds = -1, roepRatten = -1, renVanaf;
    @Nullable
    public Kaasbrok kaas;
    private long volgendeHap;
    public final List<Rioolrat> zwerm = new ArrayList<>();
    private final Map<UUID, Integer> schade = new HashMap<>();
    @Nullable
    public UUID doelwit;
    /** Test / screenshot helper: no attacks while paused. */
    public boolean pauze;
    /** Test / screenshot helper: the next attack is this one (then the song goes on). */
    @Nullable
    public Soort dwing;
    /** Called once, when the death animation is over: (the king, who gets the drop). */
    @Nullable
    public BiConsumer<Rattenkoning, UUID> naDood;
    @Nullable
    private GsMonsterStats statsCache;
    /** The game tick being worked off (the last {@link #spelTick}). */
    public long nuTick;

    // the smooth walk
    public BlockPos tile = BlockPos.ZERO;
    private Vec3 van = Vec3.ZERO, naar = Vec3.ZERO;
    private int stapTicks;

    public Rattenkoning(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder attributen() {
        return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 1000.0).add(Attributes.MOVEMENT_SPEED, 0.25)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(HOUDING, NORMAAL);
    }

    public int houding() {
        return entityData.get(HOUDING);
    }

    private void zetHouding(int h) {
        if (houding() != h) {
            entityData.set(HOUDING, h);
        }
    }

    // =====================================================================================================================
    // placing and walking
    // =====================================================================================================================

    /** Into this room, asleep, on its middle. */
    public void plaats(RioolKamer k) {
        kamer = k;
        zetOp(k.midden());
        setYRot(180f);
        setYBodyRot(180f);
        setYHeadRot(180f);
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
        draai(naar.x - van.x, naar.z - van.z);
    }

    private void draai(double dx, double dz) {
        if (dx * dx + dz * dz < 1e-6) {
            return;
        }
        float yaw = (float) (Mth.atan2(dz, dx) * (180.0 / Math.PI)) - 90f;
        setYRot(yaw);
        setYBodyRot(yaw);
        setYHeadRot(yaw);
    }

    private void kijkNaar(Vec3 p) {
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

    /** Is tile {@code t} straight next to his 3 x 3 (melee reach, not a corner)? */
    public boolean naast(BlockPos t) {
        return naastVan(tile, t);
    }

    static boolean naastVan(BlockPos m, BlockPos t) {
        int ax = Math.abs(t.getX() - m.getX()), az = Math.abs(t.getZ() - m.getZ());
        return Math.abs(t.getY() - m.getY()) <= 1 && (ax <= 1 && az == 2 || az <= 1 && ax == 2);
    }

    /** Is tile {@code t} under him? */
    public boolean onder(BlockPos t) {
        return onderVan(tile, t);
    }

    static boolean onderVan(BlockPos m, BlockPos t) {
        return Math.abs(t.getX() - m.getX()) <= 1 && Math.abs(t.getZ() - m.getZ()) <= 1;
    }

    /** How good a middle tile is to fight a player on {@code p} from (0 = next to him; lower is better). */
    private static int chaseScore(BlockPos m, BlockPos p) {
        int ax = Math.abs(p.getX() - m.getX()), az = Math.abs(p.getZ() - m.getZ());
        if (ax <= 1 && az <= 1) {
            return 1000;
        }
        if (naastVan(m, p)) {
            return 0;
        }
        return Math.max(ax, az) * 10 + Math.min(ax, az);
    }

    /** How to walk: after a guh (to a tile straight next to him), to within 2 of a tile (cheese), exactly onto a tile. */
    private static final int JAGEN = 0, BIJ = 1, OP = 2;

    private static int score(BlockPos m, BlockPos doel, int modus) {
        if (modus == JAGEN) {
            return chaseScore(m, doel);
        }
        int af = Math.max(Math.abs(doel.getX() - m.getX()), Math.abs(doel.getZ() - m.getZ()));
        return modus == BIJ ? Math.max(0, af - 2) : af;
    }

    /**
     * Up to {@code n} steps (8 directions, his whole 3 x 3 on the floor) along the shortest way to a place with score 0 (a breadth-first
     * search over the room's middle tiles: around pillars too); no way there: toward the best reachable place.
     */
    private void stap(int n, BlockPos doel, int modus) {
        if (kamer == null || score(tile, doel, modus) == 0) {
            return;
        }
        java.util.Map<BlockPos, BlockPos> van = new java.util.HashMap<>();
        java.util.ArrayDeque<BlockPos> rij = new java.util.ArrayDeque<>();
        van.put(tile, tile);
        rij.add(tile);
        BlockPos best = tile, eind = null;
        int bestScore = score(tile, doel, modus);
        while (!rij.isEmpty() && eind == null) {
            BlockPos m = rij.poll();
            for (int[] d : RICHTING) {
                BlockPos q = m.offset(d[0], 0, d[1]);
                if (van.containsKey(q) || !kamer.koningPast(q)) {
                    continue;
                }
                van.put(q, m);
                int sc = score(q, doel, modus);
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
        for (BlockPos q = doelTegel; !q.equals(tile); q = van.get(q)) {
            pad.add(0, q);
        }
        loopNaar(pad.get(Math.min(n, pad.size()) - 1));
    }

    /** Straight before diagonal (the search's neighbour order). */
    private static final int[][] RICHTING = {{0, 1}, {0, -1}, {1, 0}, {-1, 0}, {1, 1}, {1, -1}, {-1, 1}, {-1, -1}};

    // =====================================================================================================================
    // the fight
    // =====================================================================================================================

    /** Back to the start: asleep on his middle, full Levenspunten, his swarm, cheese and stones gone. */
    public void reset(ServerLevel level) {
        ruimOp(level);
        hp = BASIS_HP;
        max = BASIS_HP;
        statsCache = null;
        fase = 1;
        doen = Doen.SLAAP;
        aanloop = null;
        kaas80 = kaas55 = zwerm30 = zwerm15 = false;
        leegSinds = -1;
        roepRatten = -1;
        meleeWacht = 0;
        schade.clear();
        doelwit = null;
        lied = new KoningLied(zaad >= 0 ? zaad : level.getRandom().nextLong());
        zetHouding(NORMAAL);
        if (kamer != null) {
            plaats(kamer);
        }
    }

    /** Swarm, cheese, falling stones and hits on their way: gone (the shadows put back). */
    void ruimOp(ServerLevel level) {
        for (Rioolrat r : zwerm) {
            r.discard();
        }
        zwerm.clear();
        if (kaas != null) {
            kaas.discard();
            kaas = null;
        }
        for (Steen s : stenen) {
            toonVloer(level, s.tile(), null);
        }
        stenen.clear();
        treffers.clear();
    }

    public int procent() {
        return max <= 0 ? 0 : hp * 100 / max;
    }

    /** One game tick of the fight; {@code inKamer}: the players in the throne room now. */
    public void spelTick(ServerLevel level, List<ServerPlayer> inKamer, long nu) {
        if (kamer == null) {
            return;
        }
        nuTick = nu;
        landen(level, nu);
        if (doen == Doen.DOOD) {
            if (nu >= doenTot && !isRemoved()) {
                if (naDood != null) {
                    naDood.accept(this, besteRaker());
                }
                discard();
            }
            return;
        }
        zwerm.removeIf(r -> r.isRemoved());
        for (Rioolrat r : new ArrayList<>(zwerm)) {
            GsMonsterBrein b = r.gsBrein();
            if (b.levend()) {
                b.tick(level, nu);
            }
        }
        if (kaas != null && kaas.isRemoved()) {
            kaas = null;
        }
        if (inKamer.isEmpty()) {
            if (doen != Doen.SLAAP) {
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
        if (doen == Doen.SLAAP) {
            doen = Doen.VECHT;
            volgende = nu + 2;
            for (ServerPlayer p : inKamer) {
                GsBericht.stuur(p, "gui.guhs.guhscape.riool.wakker");
            }
            geluid(level, SoundEvents.SILVERFISH_AMBIENT, 1.2f, 0.5f);
        }
        schaal(inKamer.size());
        ServerPlayer doel = kiesDoel(inKamer);
        faseWissel(level, inKamer, nu);
        switch (doen) {
            case STAMP -> {
                if (nu >= doenTot) {
                    doen = Doen.NAAR_MIDDEN;
                }
            }
            case NAAR_MIDDEN -> {
                BlockPos voor = tile;
                if (!tile.equals(kamer.midden())) {
                    stap(1, kamer.midden(), OP);
                }
                if (tile.equals(kamer.midden()) || tile.equals(voor)) {
                    roep(level, nu);   // (there, or stuck: call the swarm from here)
                }
            }
            case ROEP -> {
                if (nu == roepRatten) {
                    zwermUit(level, inKamer, nu);
                }
                if (nu >= doenTot) {
                    doen = Doen.VECHT;
                    volgende = Math.max(volgende, nu + 1);
                }
            }
            case REN -> rennen(level, inKamer, nu);
            case EET -> eten(level, inKamer, nu);
            default -> {
            }
        }
        if (doen == Doen.VECHT || doen == Doen.EET || doen == Doen.NAAR_MIDDEN) {
            vecht(level, doel, nu);
        }
        if (doen != Doen.REN && doen != Doen.EET) {
            zetHouding(NORMAAL);
        }
    }

    /** More guhs in the room: more Levenspunten (never less during a fight). */
    void schaal(int spelers) {
        int wil = BASIS_HP + EXTRA_HP * Math.max(0, spelers - 1);
        if (wil > max) {
            hp += wil - max;
            max = wil;
            statsCache = null;
        }
    }

    @Nullable
    private ServerPlayer kiesDoel(List<ServerPlayer> inKamer) {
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
            BlockPos t = GsTick.loper(p).tile;
            int af = Math.max(Math.abs(t.getX() - tile.getX()), Math.abs(t.getZ() - tile.getZ()));
            if (af < bestAf) {
                bestAf = af;
                best = p;
            }
        }
        doelwit = best == null ? null : best.getUUID();
        return best;
    }

    private void faseWissel(ServerLevel level, List<ServerPlayer> inKamer, long nu) {
        if (aanloop != null) {
            return;
        }
        int pct = procent();
        if (!zwerm30 && pct < 30 && doen != Doen.ROEP) {
            zwerm30 = true;
            fase = 3;
            lied.fase(3);
            if (kaas != null) {
                kaas.discard();   // (stamped flat)
                kaas = null;
            }
            doen = Doen.STAMP;
            doenTot = nu + 3;
            triggerAnim("actie", "fase3");
            geluid(level, SoundEvents.RAVAGER_ROAR, 1.0f, 1.4f);
            stof(level, 30);
            zeg(inKamer, "gui.guhs.guhscape.riool.fase3");
            return;
        }
        if (doen != Doen.VECHT) {
            return;
        }
        if (!kaas80 && pct <= 80) {
            kaas80 = true;
            fase = 2;
            lied.fase(2);
            gooiKaas(level, inKamer, nu);
        } else if (kaas80 && !kaas55 && fase == 2 && pct <= 55) {
            kaas55 = true;
            gooiKaas(level, inKamer, nu);
        } else if (fase == 3 && !zwerm15 && pct <= 15) {
            zwerm15 = true;
            roep(level, nu);
        }
    }

    // ---- attacks ------------------------------------------------------------------------------------------------------------------

    private int interval() {
        return fase >= 3 ? 3 : 4;
    }

    /** Ticks from the stones' shadows to their fall. */
    public int steenVal() {
        return fase >= 3 ? 2 : 3;
    }

    private void vecht(ServerLevel level, @Nullable ServerPlayer doel, long nu) {
        if (aanloop != null) {
            long sinds = nu - aanloopStart;
            if (aanloop == Soort.MAGIE || aanloop == Soort.BOOG) {
                if (sinds == 1) {
                    windupDeeltjes(level, aanloop);
                } else if (sinds == 2) {
                    los(level, aanloop, nu);
                }
            } else if (aanloop == Soort.STENEN && sinds == 2) {
                schaduwen(level, nu);
            }
            if (sinds >= (aanloop.melee() ? 1 : 2)) {
                aanloop = null;
            }
            return;
        }
        if (doel == null) {
            return;
        }
        BlockPos pt = GsTick.loper(doel).tile;
        if (nu < volgende) {
            if (doen == Doen.VECHT && (fase == 1 && !naast(pt) || onder(pt))) {
                stap(1, pt, JAGEN);   // (between attacks: after you, or out from on top of you)
            }
            return;
        }
        if (dwing != null) {
            Soort d = dwing;
            dwing = null;
            begin(level, d, doel, nu);
            return;
        }
        Soort s = lied.volgende();
        if (s.melee() && !naast(pt)) {
            if (doen == Doen.VECHT) {
                stap(1, pt, JAGEN);
            }
            if (!naast(GsTick.loper(doel).tile)) {
                if (++meleeWacht < 2) {
                    return;   // (wait a tick: he is coming)
                }
                lied.neem();
                meleeWacht = 0;
                begin(level, Soort.MAGIE, doel, nu);   // (out of reach for too long: a sewer ball instead)
                return;
            }
        }
        meleeWacht = 0;
        lied.neem();
        begin(level, s, doel, nu);
    }

    /** The start of an attack: animation, sound and sparks (the wind-up), melee rolled now. */
    private void begin(ServerLevel level, Soort s, ServerPlayer doel, long nu) {
        aanloop = s;
        aanloopStart = nu;
        aanloopDoel = doel.getUUID();
        volgende = nu + interval();
        kijkNaar(doel.position());
        triggerAnim("actie", s.anim);
        switch (s) {
            case BIJT, STAART -> {
                geluid(level, SoundEvents.SILVERFISH_AMBIENT, 1.4f, s == Soort.BIJT ? 0.6f : 0.45f);
                deeltjes(level, ParticleTypes.CRIT, getX(), getY() + 1.2, getZ(), 12, 0.8);
                int maxHit = s == Soort.BIJT ? MAX_BIJT : MAX_STAART;
                int d = naast(GsTick.loper(doel).tile) ? GsSchade.rol(gsStats(), doel, s.type, maxHit) : 0;
                treffers.add(new Treffer(nu + 1, doel.getUUID(), d, s.type));
            }
            case MAGIE -> {
                geluid(level, SoundEvents.EVOKER_PREPARE_ATTACK, 1.0f, 1.4f);
                windupDeeltjes(level, s);
            }
            case BOOG -> {
                geluid(level, SoundEvents.ARMOR_EQUIP_LEATHER.value(), 1.2f, 0.7f);
                windupDeeltjes(level, s);
            }
            case STENEN -> {
                geluid(level, SoundEvents.RAVAGER_STEP, 1.2f, 0.6f);
            }
        }
    }

    private void windupDeeltjes(ServerLevel level, Soort s) {
        Vec3 staart = position().add(Vec3.directionFromRotation(0, getYRot()).scale(-1.4)).add(0, 1.6, 0);
        if (s == Soort.MAGIE) {
            deeltjes(level, ParticleTypes.HAPPY_VILLAGER, staart.x, staart.y, staart.z, 10, 0.3);
            deeltjes(level, ParticleTypes.ITEM_SLIME, staart.x, staart.y, staart.z, 6, 0.2);
        } else {
            deeltjes(level, ParticleTypes.WHITE_ASH, staart.x, staart.y, staart.z, 14, 0.3);
            deeltjes(level, ParticleTypes.CLOUD, staart.x, staart.y, staart.z, 3, 0.1);
        }
    }

    /** The ball leaves the staff / catapult: rolled now, lands next tick (the prayer counts then). */
    private void los(ServerLevel level, Soort s, long nu) {
        ServerPlayer p = aanloopDoel == null ? null : level.getServer().getPlayerList().getPlayer(aanloopDoel);
        if (p == null || p.level() != level || kamer == null || !kamer.binnen(GsTick.loper(p).tile)) {
            return;
        }
        int d = GsSchade.rol(gsStats(), p, s.type, s == Soort.MAGIE ? MAX_MAGIE : MAX_BOOG);
        treffers.add(new Treffer(nu + 1, p.getUUID(), d, s.type));
        Vec3 a = position().add(Vec3.directionFromRotation(0, getYRot()).scale(-1.4)).add(0, 1.6, 0), b = p.position().add(0, 0.6, 0);
        ParticleOptions spoor = s == Soort.MAGIE ? ParticleTypes.ITEM_SLIME : ParticleTypes.WHITE_ASH;
        for (int i = 0; i <= 12; i++) {
            Vec3 q = a.lerp(b, i / 12.0).add(0, Math.sin(Math.PI * i / 12.0) * 0.8, 0);
            level.sendParticles(spoor, q.x, q.y, q.z, 2, 0.05, 0.05, 0.05, 0);
            if (s == Soort.MAGIE) {
                level.sendParticles(ParticleTypes.HAPPY_VILLAGER, q.x, q.y, q.z, 1, 0.05, 0.05, 0.05, 0);
            }
        }
        geluid(level, s == Soort.MAGIE ? SoundEvents.EVOKER_CAST_SPELL : SoundEvents.SNOWBALL_THROW, 1.0f, s == Soort.MAGIE ? 0.8f : 0.6f);
    }

    /** The stones' shadows: one on every guh's tile in the room, plus a few more; they fall {@link #steenVal} ticks later. */
    private void schaduwen(ServerLevel level, long nu) {
        if (kamer == null) {
            return;
        }
        List<BlockPos> spelers = new ArrayList<>();
        for (ServerPlayer p : level.players()) {
            BlockPos t = GsTick.loper(p).tile;
            if (kamer.binnen(t) && GsGevecht.hp(p) > 0) {
                spelers.add(t);
            }
        }
        Set<BlockPos> tegels = new HashSet<>();
        for (BlockPos t : spelers) {
            if (kamer.vloer(t)) {
                tegels.add(kamer.tegel(t.getX() - kamer.o().getX(), t.getZ() - kamer.o().getZ()));
            }
        }
        RandomSource r = getRandom();
        List<BlockPos> vrij = new ArrayList<>();
        for (BlockPos t : kamer.vloerTegels()) {
            boolean dichtbij = false;
            for (BlockPos s : spelers) {
                dichtbij |= Math.max(Math.abs(s.getX() - t.getX()), Math.abs(s.getZ() - t.getZ())) <= 1;
            }
            if (!dichtbij) {
                vrij.add(t);   // (never next to a guh: one step always gets you out)
            }
        }
        int extra = 2 + 2 * spelers.size();
        for (int i = 0; i < extra && !vrij.isEmpty(); i++) {
            tegels.add(vrij.remove(r.nextInt(vrij.size())));
        }
        long valt = nu + steenVal();
        for (BlockPos t : tegels) {
            stenen.add(new Steen(t, valt));
            toonVloer(level, t, Blocks.BLACK_CONCRETE.defaultBlockState());
            level.sendParticles(ParticleTypes.SMOKE, t.getX() + 0.5, t.getY() + 0.1, t.getZ() + 0.5, 4, 0.25, 0.02, 0.25, 0.0);
        }
        stof(level, 20);
        geluid(level, SoundEvents.RAVAGER_STEP, 1.4f, 0.5f);
    }

    /** Show the floor block under a tile as {@code st} to the players in the riool (null: the real block again). */
    void toonVloer(ServerLevel level, BlockPos tile, @Nullable BlockState st) {
        BlockPos b = tile.below();
        BlockState echt = level.getBlockState(b);
        for (ServerPlayer p : level.players()) {
            if (kamer != null && kamer.inRiool(p.blockPosition())) {
                p.connection.send(new ClientboundBlockUpdatePacket(b, st != null ? st : echt));
            }
        }
    }

    /** The hits and stones due this tick. */
    private void landen(ServerLevel level, long nu) {
        for (Iterator<Treffer> it = treffers.iterator(); it.hasNext();) {
            Treffer t = it.next();
            if (t.tick() > nu) {
                continue;
            }
            it.remove();
            ServerPlayer p = level.getServer().getPlayerList().getPlayer(t.speler());
            if (p != null && p.level() == level && kamer != null && kamer.binnen(GsTick.loper(p).tile) && GsGevecht.hp(p) > 0) {
                GsSchade.opSpeler(p, this, t.schade(), t.type());
                if (t.type() == GsAanvalType.MAGIE) {
                    level.sendParticles(ParticleTypes.ITEM_SLIME, p.getX(), p.getY() + 0.6, p.getZ(), 10, 0.3, 0.3, 0.3, 0.05);
                    level.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.SLIME_SQUISH, SoundSource.HOSTILE, 0.8f, 0.8f);
                } else if (t.type() == GsAanvalType.BOOG) {
                    level.sendParticles(ParticleTypes.WHITE_ASH, p.getX(), p.getY() + 0.6, p.getZ(), 16, 0.3, 0.3, 0.3, 0.02);
                }
            }
        }
        boolean geveld = false;
        for (Iterator<Steen> it = stenen.iterator(); it.hasNext();) {
            Steen s = it.next();
            if (s.valt() > nu) {   // (still coming: grit trickles down from the vault, visible above a guh standing there)
                BlockPos t = s.tile();
                level.sendParticles(new BlockParticleOption(ParticleTypes.FALLING_DUST, Blocks.GRAVEL.defaultBlockState()), t.getX() + 0.5, t.getY() + 3.2,
                        t.getZ() + 0.5, 6, 0.25, 0.1, 0.25, 0);
                level.sendParticles(ParticleTypes.SMOKE, t.getX() + 0.5, t.getY() + 0.1, t.getZ() + 0.5, 3, 0.3, 0.02, 0.3, 0);
                continue;
            }
            it.remove();
            geveld = true;
            toonVloer(level, s.tile(), null);
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.COBBLESTONE.defaultBlockState()), s.tile().getX() + 0.5,
                    s.tile().getY() + 0.3, s.tile().getZ() + 0.5, 18, 0.3, 0.2, 0.3, 0.1);
            for (ServerPlayer p : level.players()) {
                BlockPos t = GsTick.loper(p).tile;
                if (t.getX() == s.tile().getX() && t.getZ() == s.tile().getZ() && Math.abs(t.getY() - s.tile().getY()) <= 1 && GsGevecht.hp(p) > 0) {
                    GsSchade.opSpeler(p, this, STEEN_MIN + getRandom().nextInt(STEEN_MAX - STEEN_MIN + 1), GsAanvalType.ONWEERBAAR);
                }
            }
        }
        if (geveld) {
            geluid(level, SoundEvents.STONE_BREAK, 1.2f, 0.6f);
        }
    }

    // ---- cheese -------------------------------------------------------------------------------------------------------------------

    /** He throws a chunk of cheese into the room and goes for it (2 ticks later, running). */
    void gooiKaas(ServerLevel level, List<ServerPlayer> inKamer, long nu) {
        if (kamer == null) {
            return;
        }
        List<BlockPos> goed = new ArrayList<>(), redelijk = new ArrayList<>();
        for (BlockPos t : kamer.vloerTegels()) {
            int bAf = Math.max(Math.abs(t.getX() - tile.getX()), Math.abs(t.getZ() - tile.getZ()));
            if (bAf < 5 || !eetPlek(t)) {
                continue;
            }
            int pAf = Integer.MAX_VALUE;
            for (ServerPlayer p : inKamer) {
                BlockPos q = GsTick.loper(p).tile;
                pAf = Math.min(pAf, Math.max(Math.abs(t.getX() - q.getX()), Math.abs(t.getZ() - q.getZ())));
            }
            redelijk.add(t);
            if (bAf <= 10 && pAf >= 2 && pAf <= 6) {
                goed.add(t);
            }
        }
        List<BlockPos> uit = goed.isEmpty() ? redelijk : goed;
        if (uit.isEmpty()) {
            return;
        }
        BlockPos t = uit.get(getRandom().nextInt(uit.size()));
        Kaasbrok k = RioolFeature.KAASBROK.get().create(level, net.minecraft.world.entity.EntitySpawnReason.EVENT);
        if (k == null) {
            return;
        }
        k.leg(t, GsBeweging.stand(level, t));
        level.addFreshEntity(k);
        kaas = k;
        Vec3 a = position().add(0, 1.6, 0), b = Vec3.atBottomCenterOf(t).add(0, 0.3, 0);
        for (int i = 0; i <= 14; i++) {
            Vec3 q = a.lerp(b, i / 14.0).add(0, Math.sin(Math.PI * i / 14.0) * 2.5, 0);
            level.sendParticles(ParticleTypes.WAX_ON, q.x, q.y, q.z, 1, 0.05, 0.05, 0.05, 0);
        }
        level.playSound(null, t.getX() + 0.5, t.getY(), t.getZ() + 0.5, SoundEvents.SLIME_BLOCK_PLACE, SoundSource.HOSTILE, 1.0f, 0.8f);
        kijkNaar(b);
        doen = Doen.REN;
        renVanaf = nu + 2;
        aanloop = null;
        zeg(inKamer, "gui.guhs.guhscape.riool.kaas");
    }

    /** Is there a middle tile within 2 of this cheese where his 3 x 3 fits? */
    private boolean eetPlek(BlockPos t) {
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                if (kamer != null && kamer.koningPast(t.offset(dx, 0, dz))) {
                    return true;
                }
            }
        }
        return false;
    }

    private void rennen(ServerLevel level, List<ServerPlayer> inKamer, long nu) {
        if (kaas == null || !kaas.levend()) {
            kaas = null;
            doen = Doen.VECHT;
            volgende = Math.max(volgende, nu + 1);
            zetHouding(NORMAAL);
            zeg(inKamer, "gui.guhs.guhscape.riool.kaas_weg");
            geluid(level, SoundEvents.SILVERFISH_HURT, 1.2f, 0.5f);
            return;
        }
        if (nu < renVanaf) {
            return;
        }
        BlockPos k = kaas.tile;
        if (Math.max(Math.abs(k.getX() - tile.getX()), Math.abs(k.getZ() - tile.getZ())) <= 2) {
            doen = Doen.EET;
            kaas.wordtGegeten = true;
            volgendeHap = nu + 1;
            zetHouding(EET);
            kijkNaar(Vec3.atCenterOf(k));
            return;
        }
        zetHouding(RENT);
        stap(2, k, BIJ);
    }

    private void eten(ServerLevel level, List<ServerPlayer> inKamer, long nu) {
        if (kaas == null || !kaas.levend()) {
            kaas = null;
            doen = Doen.VECHT;
            zetHouding(NORMAAL);
            return;
        }
        zetHouding(EET);
        if (nu < volgendeHap) {
            return;
        }
        int heel = Math.max(1, max * HEEL_PROCENT / 100);
        hp = Math.min(max, hp + heel);
        GsGevecht.splat(this, heel, GsPayloads.SPLAT_HEEL, hp, max);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.GENERIC_EAT.value(), SoundSource.HOSTILE, 1.0f, 0.7f);
        if (!kaas.hap()) {
            Kaasbrok op = kaas;
            kaas = null;
            op.wordtGegeten = false;
            Riool.later(op, nu + 3);
            doen = Doen.VECHT;
            volgende = Math.max(volgende, nu + 1);
            zetHouding(NORMAAL);
        } else {
            volgendeHap = nu + 2;
        }
    }

    // ---- the swarm --------------------------------------------------------------------------------------------------------------

    private void roep(ServerLevel level, long nu) {
        doen = Doen.ROEP;
        doenTot = nu + 4;
        roepRatten = nu + 3;
        aanloop = null;
        triggerAnim("actie", "roep");
        geluid(level, SoundEvents.SILVERFISH_HURT, 1.6f, 0.4f);
    }

    private void zwermUit(ServerLevel level, List<ServerPlayer> inKamer, long nu) {
        if (kamer == null || inKamer.isEmpty()) {
            return;
        }
        int n = ZWERM + ZWERM_EXTRA * (inKamer.size() - 1);
        for (int i = 0; i < n; i++) {
            int[] r = RioolKamer.ROOSTERS[i % RioolKamer.ROOSTERS.length];
            BlockPos t = kamer.tegel(r[0], r[1]);
            Rioolrat rat = Riool.maakRat(level, RioolFeature.ZWERMRATJE.get(), t, kamer.midden(), 8, "riool_zwerm");
            if (rat != null) {
                rat.gsBrein().geraakt(inKamer.get(i % inKamer.size()), 0);   // (each one goes for a guh)
                zwerm.add(rat);
            }
        }
        zeg(inKamer, "gui.guhs.guhscape.riool.zwerm");
    }

    // ---- helpers ----------------------------------------------------------------------------------------------------------------

    private void zeg(List<ServerPlayer> inKamer, String sleutel) {
        for (ServerPlayer p : inKamer) {
            GsBericht.stuur(p, Component.translatable(sleutel), GsBericht.LET_OP);
        }
    }

    private void geluid(ServerLevel level, SoundEvent s, float vol, float pitch) {
        level.playSound(null, getX(), getY(), getZ(), s, SoundSource.HOSTILE, vol, pitch);
    }

    private void deeltjes(ServerLevel level, ParticleOptions o, double x, double y, double z, int n, double spreiding) {
        level.sendParticles(o, x, y, z, n, spreiding, spreiding * 0.5, spreiding, 0.02);
    }

    private void stof(ServerLevel level, int n) {
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.STONE_BRICKS.defaultBlockState()), getX(), getY() + 0.1, getZ(), n, 1.2, 0.1,
                1.2, 0.1);
    }

    @Nullable
    private UUID besteRaker() {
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

    /** For the boss counter: ticks until the next thing hits you, and what (-1 nothing; see {@link RioolPayloads.Teller}). */
    public int[] teller(long nu) {
        if (doen == Doen.SLAAP || doen == Doen.DOOD) {
            return new int[] {-1, -1};
        }
        if (doen == Doen.REN) {
            return new int[] {(int) Math.max(0, renVanaf - nu), RioolPayloads.Teller.KAAS};
        }
        if (doen == Doen.ROEP || doen == Doen.STAMP) {
            return new int[] {(int) Math.max(0, (doen == Doen.ROEP ? roepRatten : doenTot) - nu), RioolPayloads.Teller.ZWERM};
        }
        if (aanloop != null) {
            long raak = aanloop == Soort.STENEN ? aanloopStart + 2 + steenVal() : aanloopStart + aanloop.raak;
            return new int[] {(int) Math.max(0, raak - nu), soortIndex(aanloop)};
        }
        if (!stenen.isEmpty()) {
            return new int[] {(int) Math.max(0, stenen.get(0).valt() - nu), RioolPayloads.Teller.PUIN};
        }
        Soort s = lied.volgende();
        int raak = s == Soort.STENEN ? 2 + steenVal() : s.raak;
        return new int[] {(int) Math.max(0, volgende - nu) + raak, soortIndex(s)};
    }

    private static int soortIndex(Soort s) {
        return switch (s) {
            case BIJT, STAART -> RioolPayloads.Teller.KLAP;
            case MAGIE -> RioolPayloads.Teller.MAGIE;
            case BOOG -> RioolPayloads.Teller.BOOG;
            case STENEN -> RioolPayloads.Teller.PUIN;
        };
    }

    // =====================================================================================================================
    // GsVechter
    // =====================================================================================================================

    @Override
    public GsMonsterStats gsStats() {
        if (statsCache == null || statsCache.maxHp() != max) {
            statsCache = new GsMonsterStats("entity.guhs.gs_rattenkoning", LEVEL, max, 45, 45, 40, 45, 45, -5, 20, 20, -5, 15);
        }
        return statsCache;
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
        return 3;
    }

    @Override
    public boolean gsAanvalbaar(ServerPlayer p) {
        return doen != Doen.DOOD && hp > 0 && isAlive() && kamer != null && kamer.binnen(GsTick.loper(p).tile);
    }

    @Override
    public void gsGeraakt(ServerPlayer door, int s) {
        schade.merge(door.getUUID(), s, Integer::sum);
        if (doelwit == null || fase == 1) {
            doelwit = door.getUUID();
        }
        if (s > 0 && hp > 0 && level() instanceof ServerLevel sl) {
            invulnerableTime = 0;
            hurtServer(sl, sl.damageSources().generic(), 0.01f);   // (only the red flash)
            setHealth(getMaxHealth());
            if (aanloop == null && doen == Doen.VECHT) {
                triggerAnim("actie", "geraakt");
            }
        }
    }

    @Override
    public void gsDood(ServerPlayer doder) {
        if (doen == Doen.DOOD) {
            return;
        }
        schade.merge(doder.getUUID(), 0, Integer::sum);
        hp = 0;
        doen = Doen.DOOD;
        doenTot = nuTick + 4;
        aanloop = null;
        zetHouding(DOOD);
        triggerAnim("actie", "dood");
        if (level() instanceof ServerLevel sl) {
            ruimOp(sl);
            geluid(sl, SoundEvents.SILVERFISH_DEATH, 1.5f, 0.4f);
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

    public static final String[] ACTIES = {"aanval_bijt", "aanval_staart", "aanval_magie", "aanval_boog", "stenen_sprong", "roep", "geraakt", "fase3"};
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle"), LOOP = RawAnimation.begin().thenLoop("loop"),
            REN = RawAnimation.begin().thenLoop("ren"), ETEN = RawAnimation.begin().thenLoop("eet");

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<Rattenkoning>("beweeg", 3, state -> {
            int h = state.animatable().houding();
            if (h == DOOD) {
                return PlayState.STOP;
            }
            return state.setAndContinue(h == EET ? ETEN : h == RENT ? REN : state.isMoving() ? LOOP : IDLE);
        }));
        AnimationController<Rattenkoning> actie = new AnimationController<>("actie", 1, state -> PlayState.STOP);
        for (String a : ACTIES) {
            actie.triggerableAnim(a, RawAnimation.begin().thenPlay(a));
        }
        actie.triggerableAnim("dood", RawAnimation.begin().thenPlayAndHold("dood"));
        controllers.add(actie);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
