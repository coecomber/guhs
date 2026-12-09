package nl.juiced.guhs.feature.vadsrijk.zone11.rijdieren;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.InterpolationHandler;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.economie.RijdierEntity;

/**
 * Zone 11, slice rijden: the invisible wagon that carries a Pompdraisine (yours, or a free verzetsdraisine) along one track of the draisine
 * net ({@link Draisinenet.Baan}; like zone 8's BaanZitje, but you drive it). The draisine rides ON it (player -> Pompdraisine -> wagon), so
 * you see your own draisine, with its look, and it keeps earning riding xp.
 * <p>The SERVER drives it (it reads the rider's keys): W = pump on (it then keeps rolling by itself), S = brake, look back + W = turn round,
 * A / D = take the left / right branch at the next wissel, jump at a halte = off the net (down the ramp on your draisine); at the end of a
 * track (the grille in a wall, the pipe's start) it stops on a turntable and turns round. Sneak = step off onto the pipe. Both sides know the
 * net: the client moves the wagon itself from the synced track, place and speed (smooth), the server's packets only correct it.
 * Never saved, never hurt.
 */
public class DraisineWagen extends Entity {
    private static final EntityDataAccessor<Integer> DATA_BAAN = SynchedEntityData.defineId(DraisineWagen.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> DATA_S = SynchedEntityData.defineId(DraisineWagen.class, EntityDataSerializers.FLOAT);
    /** Speed along the track in blocks a tick, with its sign (+ = toward growing s). */
    private static final EntityDataAccessor<Float> DATA_V = SynchedEntityData.defineId(DraisineWagen.class, EntityDataSerializers.FLOAT);
    /** Which way it faces along the track (+1 / -1). */
    private static final EntityDataAccessor<Integer> DATA_RICHTING = SynchedEntityData.defineId(DraisineWagen.class, EntityDataSerializers.INT);
    /** Ticks left of a turn (turntable or a quick turn), 0 = none. */
    private static final EntityDataAccessor<Integer> DATA_DRAAI = SynchedEntityData.defineId(DraisineWagen.class, EntityDataSerializers.INT);

    /** Top speed (blocks a tick) on the net at mount level 1: 23 blocks a second, the fastest way of all (SPELEN11 4). */
    public static final double TOP = 1.15;
    /** The tandem pumper adds this (SPELEN11 4: +10 % on the pipe); a lent verzetsdraisine never gets it. */
    public static final double TANDEM = 1.10;
    public static final double OPTREK = 0.035, REM = 0.09;
    /** Ticks of the turntable at a track's end, and of a quick turn (look back + W). */
    public static final int DRAAISCHIJF = 30, KEREN = 12;
    /** A halte is "here" within this many blocks along the track (jump = off). */
    public static final double HALTE_HIER = 3.5;

    private double s;
    private double v;
    private int richting = 1, draai, draaiTotaal = 1, leeg, keuze, keuzeT, syncT;
    private boolean sprongWas, eindGemeld;
    /** Client: where it is along the track (moved by the synced speed, nudged toward the server's place). */
    private double sClient = Double.NaN;
    private int draaiClient;

    public DraisineWagen(EntityType<? extends DraisineWagen> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        b.define(DATA_BAAN, -1);
        b.define(DATA_S, 0f);
        b.define(DATA_V, 0f);
        b.define(DATA_RICHTING, 1);
        b.define(DATA_DRAAI, 0);
    }

    /** (server) Put it on track b at arc length s, facing {@code richting}. */
    public void zet(Draisinenet.Baan b, double s, int richting) {
        entityData.set(DATA_BAAN, Draisinenet.index(b));
        this.s = Mth.clamp(s, 0, b.lengte());
        this.richting = richting >= 0 ? 1 : -1;
        this.v = 0;
        sync(true);
        Vec3 p = b.op(this.s);
        setPos(p.x, p.y, p.z);
        setYRot(yaw(b, this.s, this.richting));
        setOldPosAndRot();
    }

    @Nullable
    public Draisinenet.Baan baan() {
        return Draisinenet.baan(entityData.get(DATA_BAAN));
    }

    public double s() {
        return level().isClientSide() && !Double.isNaN(sClient) ? sClient : s;
    }

    /** Speed now (blocks a tick, without sign). */
    public double snelheid() {
        return level().isClientSide() ? Math.abs(entityData.get(DATA_V)) : v;
    }

    public int richting() {
        return entityData.get(DATA_RICHTING);
    }

    public boolean draait() {
        return entityData.get(DATA_DRAAI) > 0;
    }

    static float yaw(Draisinenet.Baan b, double s, int richting) {
        Vec3 r = b.richting(s).scale(richting);
        return (float) Math.toDegrees(Math.atan2(-r.x, r.z));
    }

    /** The draisine it carries (its only passenger). */
    @Nullable
    public RijdierEntity draisine() {
        return getFirstPassenger() instanceof RijdierEntity r ? r : null;
    }

    @Nullable
    public ServerPlayer rijder() {
        RijdierEntity r = draisine();
        return r != null && r.eigenRuiter() instanceof ServerPlayer p ? p : null;
    }

    /** The top speed for the draisine it carries now (level, tandem pumper, lent or not). */
    public double top() {
        RijdierEntity r = draisine();
        if (r == null) {
            return TOP;
        }
        double t = TOP * r.soort().snelheid(r.rijLevel()) / r.soort().snelheid;
        boolean tweede = r.getPassengers().size() > 1;
        return r.geleend() || !tweede ? t : t * TANDEM;
    }

    private void sync(boolean altijd) {
        if (altijd || syncT++ % 10 == 0 || Math.abs(entityData.get(DATA_V) - (float) (v * richting)) > 0.02) {
            entityData.set(DATA_S, (float) s);
            entityData.set(DATA_V, (float) (v * richting));
            entityData.set(DATA_RICHTING, richting);
        }
    }

    // ---- server: driving ------------------------------------------------------------------------------------------------------------

    /** (server, tests) One tick of driving with these keys. Returns false when the wagon is done (got off / no draisine). */
    boolean rij(@Nullable ServerPlayer p, Input in) {
        Draisinenet.Baan b = baan();
        if (b == null) {
            return false;
        }
        if (in.left() || in.right()) {
            keuze = in.left() ? -1 : 1;
            keuzeT = tickCount;
            if (p != null) {
                p.sendOverlayMessage(net.minecraft.network.chat.Component.translatable(Z11Draisines.K + (keuze < 0 ? "wissel.links" : "wissel.rechts")));
            }
        }
        if (tickCount - keuzeT > 100) {
            keuze = 0;
        }
        boolean sprong = in.jump() && !sprongWas;
        sprongWas = in.jump();
        if (draai > 0) {
            v = 0;
            if (--draai == 0) {
                richting = -richting;
                eindGemeld = false;
                entityData.set(DATA_DRAAI, 0);
            }
        } else {
            Vec3 heading = b.richting(s).scale(richting);
            boolean achterom = p != null && in.forward() && Vec3.directionFromRotation(0, p.getYRot()).dot(heading) < -0.5;
            if (in.backward() || achterom) {
                v = Math.max(0, v - REM);
                if (v == 0 && achterom) {
                    draai(KEREN);
                }
            } else if (in.forward()) {
                v = Math.min(top(), v + OPTREK);
            } else if (v > top()) {
                v = top();
            }
            if (v > 0) {
                stap(b, p);
            }
        }
        if (sprong) {
            Draisinenet.Halte h = Draisinenet.halteOp(baan(), s);
            if (h != null && Math.abs(h.s() - s) <= HALTE_HIER) {
                Z11Draisines.uitstappen(this, h);
                return false;
            }
            if (p != null) {
                p.sendOverlayMessage(net.minecraft.network.chat.Component.translatable(Z11Draisines.K + "uit.niet"));
            }
        }
        sync(false);
        return true;
    }

    private void draai(int ticks) {
        draai = ticks;
        draaiTotaal = ticks;
        v = 0;
        entityData.set(DATA_DRAAI, ticks);
        sync(true);
    }

    /** Move along the track (with a switch at a wissel, a turntable at an end). */
    private void stap(Draisinenet.Baan b, @Nullable ServerPlayer p) {
        double ns = s + richting * v;
        // a wissel between here and there: take the branch the rider chose (A / D)
        Draisinenet.Wissel neem = null;
        boolean eind = ns <= 0 || ns >= b.lengte();
        for (Draisinenet.Wissel w : Draisinenet.wisselsOp(b)) {
            boolean voorbij = richting > 0 ? w.sa() > s && w.sa() <= Math.min(ns, b.lengte()) + (eind ? 3 : 0)
                    : w.sa() < s && w.sa() >= Math.max(ns, 0) - (eind ? 3 : 0);
            if (voorbij && (keuze != 0 || eind)) {
                neem = w;
                break;
            }
        }
        if (neem != null) {
            int nr = kies(b, neem, keuze);
            if (nr != 0) {
                double rest = Math.abs(ns - neem.sa());
                entityData.set(DATA_BAAN, Draisinenet.index(neem.b()));
                richting = nr;
                s = Mth.clamp(neem.sb() + nr * Math.min(rest, 1), 0, neem.b().lengte());
                keuze = 0;
                if (p != null) {
                    p.sendOverlayMessage(net.minecraft.network.chat.Component.translatable(Z11Draisines.K + "wissel.om"));
                }
                sync(true);
                return;
            }
        }
        if (eind || dicht(b.op(ns))) {
            s = Mth.clamp(ns, 0, b.lengte());
            if (dicht(b.op(s))) {
                s -= richting * Math.max(1, v);   // (a pipe that runs into the rock: stop before it)
                s = Mth.clamp(s, 0, b.lengte());
            }
            draai(DRAAISCHIJF);
            if (p != null && !eindGemeld) {
                p.sendOverlayMessage(net.minecraft.network.chat.Component.translatable(Z11Draisines.K + "draaischijf"));
                eindGemeld = true;
            }
            Z11Draisines.geluidDraaischijf(this);
            return;
        }
        s = ns;
    }

    /**
     * Is the way blocked at p: solid blocks where the rider's body would go (the pipe running into the rock), or no rails there at all (the
     * pipe's first stretch out of De Holle Berg has none: the land lays rails only where there is a deck)? Only in loaded chunks; a rail
     * anywhere in the 3 x 3 x 3 round the spot counts (the track's line cuts the corners of the rails' 4-connected staircase).
     */
    boolean dicht(Vec3 p) {
        BlockPos a = BlockPos.containing(p.x, p.y + 1.2, p.z);
        if (!level().isLoaded(a)) {
            return false;   // (never load a chunk for this; the rider's own chunks are loaded anyway)
        }
        if (!level().getBlockState(a).getCollisionShape(level(), a).isEmpty()
                && !level().getBlockState(a.above()).getCollisionShape(level(), a.above()).isEmpty()) {
            return true;
        }
        if (!RAILS_NODIG) {
            return false;
        }
        BlockPos m = BlockPos.containing(p.x, p.y, p.z);
        for (BlockPos q : BlockPos.betweenClosed(m.offset(-1, -1, -1), m.offset(1, 1, 1))) {
            if (net.minecraft.world.level.block.BaseRailBlock.isRail(level().getBlockState(q))) {
                return false;
            }
        }
        return true;
    }

    /** (tests: a wagon in the test world, far from any real pipe) rails are not needed under it. */
    static boolean RAILS_NODIG = true;

    /**
     * Which way onto track {@code w.b} at a wissel: -1 / +1 = along it toward smaller / bigger s; 0 = stay on this track. With a choice
     * (A = left, D = right) the branch that turns that way; at the end of this track without a choice the straightest branch.
     */
    static int kies(Draisinenet.Baan a, Draisinenet.Wissel w, int keuze) {
        return kies(a.richting(w.sa()), w, keuze);
    }

    static int kies(Vec3 heading0, Draisinenet.Wissel w, int keuze) {
        Draisinenet.Baan b = w.b();
        Vec3 heading = heading0.normalize();
        Vec3 links = new Vec3(heading.z, 0, -heading.x);
        Vec3 d = b.richting(w.sb());
        int best = 0;
        double bw = keuze == 0 ? -0.9 : 0.25;
        for (int r : new int[] {1, -1}) {
            if (r > 0 && w.sb() > b.lengte() - 2 || r < 0 && w.sb() < 2) {
                continue;   // (no track that way)
            }
            Vec3 dr = d.scale(r);
            double waarde = keuze == 0 ? dr.dot(heading) : (keuze < 0 ? dr.dot(links) : -dr.dot(links));
            if (waarde > bw) {
                bw = waarde;
                best = r;
            }
        }
        return best;
    }

    // ---- life ----------------------------------------------------------------------------------------------------------------------

    @Override
    public void tick() {
        super.tick();
        setOldPosAndRot();
        Draisinenet.Baan b = baan();
        if (b == null) {
            if (!level().isClientSide()) {
                discard();
            }
            return;
        }
        if (level().isClientSide()) {
            klientStap(b);
            return;
        }
        RijdierEntity r = draisine();
        if (r == null) {
            if (++leeg > 10) {
                discard();
            }
            return;
        }
        leeg = 0;
        ServerPlayer p = rijder();
        if (p == null) {
            v = Math.max(0, v - REM);   // (the rider stepped off: it rolls out; the draisine hops home by itself)
            if (v > 0) {
                stap(b, null);
            }
            sync(false);
        } else if (!rij(p, p.getLastClientInput())) {
            return;
        } else {
            Z11Draisines.gereden(p, this);
        }
        plaats(baan(), s, richting, draai, draaiTotaal);
    }

    private void plaats(@Nullable Draisinenet.Baan b, double s, int richting, int draai, int totaal) {
        if (b == null) {
            return;
        }
        Vec3 p = b.op(s);
        setPos(p.x, p.y, p.z);
        float y = yaw(b, s, richting);
        if (draai > 0) {
            y += 180f * (1f - draai / (float) Math.max(1, totaal));
        }
        setYRot(y);
    }

    /** Client: move along by the synced speed, nudged toward the server's spot (snap when far off or on another track). */
    private void klientStap(Draisinenet.Baan b) {
        double sv = entityData.get(DATA_S), vv = entityData.get(DATA_V);
        if (Double.isNaN(sClient) || Math.abs(sClient - sv) > 4) {
            sClient = sv;
        } else {
            sClient = Mth.clamp(sClient + vv + (sv - sClient) * 0.15, 0, b.lengte());
        }
        int d = entityData.get(DATA_DRAAI);
        draaiClient = d == 0 ? 0 : draaiClient == 0 || draaiClient > d ? d : Math.max(1, draaiClient - 1);
        plaats(b, sClient, entityData.get(DATA_RICHTING), draaiClient, d);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (DATA_BAAN.equals(key)) {
            sClient = Double.NaN;   // (another track: snap)
        }
    }

    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity passenger, EntityDimensions dimensions, float scale) {
        return new Vec3(0, 0.07, 0);
    }

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        return getPassengers().isEmpty() && passenger instanceof RijdierEntity;
    }

    /** The client ignores the server's position packets (it runs the track itself) after the first ticks. */
    private final InterpolationHandler eigen = new InterpolationHandler(this, 0) {
        @Override
        public void interpolateTo(Vec3 position, float yRot, float xRot) {
            if (tickCount < 2) {
                setPos(position);
                setYRot(yRot);
            }
        }
    };

    @Override
    public InterpolationHandler getInterpolation() {
        return eigen;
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
    public boolean canBeCollidedWith(@Nullable Entity other) {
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
    public boolean ignoreExplosion(Explosion explosion) {
        return true;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(ValueInput in) {
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput out) {
    }
}
