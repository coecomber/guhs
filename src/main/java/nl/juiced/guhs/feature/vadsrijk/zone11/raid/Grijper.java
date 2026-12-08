package nl.juiced.guhs.feature.vadsrijk.zone11.raid;

import java.util.List;
import java.util.Set;

import javax.annotation.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.vfx.Deeltje;
import nl.juiced.guhs.feature.vadsrijk.vfx.Vfx;

/**
 * Zone 11 raid: a Grijper of the court (VERHAAL11 13.4: "Grijp. Grijp. *(hun haak zit vol)* ...Hè?"), the raid's own copy of the long thin Mika
 * court guard with grab hooks (the open-world Grijper is slice wezens'). Four jobs ({@link #modus}):
 * <ul>
 *   <li>{@link #HAAK} (part 1): hangs from a ceiling rail over a lane of the queue and glides to and fro. Can't be hit, until somebody puts a
 *       gift in his hook: then he is surprised for 6 s ("...Hè?") and can be cheered up; afterwards he throws the gift away (a flower lands
 *       on the floor, anyone may pick it up again).</li>
 *   <li>{@link #PATROUILLE} (part 3): walks a corridor of De Kale Kerker with a lantern; who is seen is caught (the corridors' rule); looks at
 *       Brie's army when it marches. Never hit.</li>
 *   <li>{@link #CIPIER} (part 3): a jailer with a key in his hook. Give him a cookie: he has to open his hook to take it, and the key falls.</li>
 *   <li>{@link #LOOP} (parts 2 and 4): a Grijper on foot that helps his master: pokes with his hook, can be cheered up, flees after 90 s.</li>
 * </ul>
 * No xp, no loot; flees in smoke when cheered up.
 */
public class Grijper extends Z11RaidBaas {
    public static final int HAAK = 0, PATROUILLE = 1, CIPIER = 2, LOOP = 3;
    private static final EntityDataAccessor<Integer> MODUS = SynchedEntityData.defineId(Grijper.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> VERBAASD = SynchedEntityData.defineId(Grijper.class, EntityDataSerializers.BOOLEAN);
    int halte = 1;
    /** HAAK / PATROUILLE: the line it moves along (a to b and back), blocks per tick. */
    Vec3 a = Vec3.ZERO, b = Vec3.ZERO;
    double snelheid = 0.06;
    private double pos;
    private int richting = 1;
    int verbaasdT;
    private int gaveSoort = -1;
    /** CIPIER: still holds his key; PATROUILLE: looks at something else until this game time. */
    boolean sleutel = true;
    long afgeleidTot = -1;
    @Nullable
    Vec3 kijkNaar;

    public Grijper(EntityType<? extends Monster> type, Level level) {
        super(type, level);
    }

    @Nullable
    private static Grijper maak(ServerLevel sl, Vec3 v, int halte, int testN, int modus) {
        if (!(Z11RaidRegistry.GRIJPER.get().create(sl, EntitySpawnReason.MOB_SUMMONED) instanceof Grijper k)) {
            return null;
        }
        k.halte = halte;
        k.testN = testN;
        k.entityData.set(MODUS, modus);
        k.stelIn(LEVEL, k.standaardElement(), false, Set.of());
        k.schaal(0);
        k.snapTo(v.x, v.y, v.z, sl.getRandom().nextFloat() * 360, 0);
        k.zetThuis(v);
        if (modus != LOOP) {
            k.setNoGravity(true);
        }
        return k;
    }

    /** Part 1: one on a rail from a to b (feet one block over the floor). */
    @Nullable
    static Grijper haak(ServerLevel sl, Vec3 a, Vec3 b, int testN, double start) {
        Grijper k = maak(sl, a, 1, testN, HAAK);
        if (k == null) {
            return null;
        }
        k.a = a;
        k.b = b;
        k.pos = start;
        k.snelheid = 0.05 + sl.getRandom().nextDouble() * 0.03;
        Vec3 v = k.plek();
        k.snapTo(v.x, v.y, v.z, 0, 0);
        sl.addFreshEntity(k);
        return k;
    }

    @Nullable
    static Grijper patrouille(ServerLevel sl, Vec3 a, Vec3 b, int testN) {
        Grijper k = maak(sl, a, 3, testN, PATROUILLE);
        if (k == null) {
            return null;
        }
        k.a = a;
        k.b = b;
        k.snelheid = 0.11;
        sl.addFreshEntity(k);
        return k;
    }

    @Nullable
    static Grijper cipier(ServerLevel sl, Vec3 v, int testN) {
        Grijper k = maak(sl, v, 3, testN, CIPIER);
        if (k != null) {
            sl.addFreshEntity(k);
        }
        return k;
    }

    @Nullable
    static Grijper loop(ServerLevel sl, Vec3 v, int halte, int testN) {
        Grijper k = maak(sl, v, halte, testN, LOOP);
        if (k == null) {
            return null;
        }
        if (testN == 0) {
            k.zetThuis(Vec3.atBottomCenterOf(Z11RaidPlekken.midden(halte)));
        }
        sl.addFreshEntity(k);
        sl.sendParticles(ParticleTypes.POOF, v.x, v.y + 1, v.z, 8, 0.3, 0.4, 0.3, 0.02);
        Z11Raid.grijperErbij(k);
        return k;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder bld) {
        super.defineSynchedData(bld);
        bld.define(MODUS, LOOP);
        bld.define(VERBAASD, false);
    }

    public int modus() {
        return entityData.get(MODUS);
    }

    public boolean verbaasd() {
        return entityData.get(VERBAASD);
    }

    /** Where it hangs / walks now. */
    Vec3 plek() {
        return a.lerp(b, Math.max(0, Math.min(1, pos)));
    }

    @Override
    public String baasId() {
        return "grijper";
    }

    @Override
    public String titelKey() {
        return "vadsrijk.zone11raid.grijper." + modus();
    }

    @Override
    public int halte() {
        return halte;
    }

    @Override
    public boolean echteBaas() {
        return false;
    }

    @Override
    public int baasZone() {
        return 0;   // (a helper: not the x5 of the zone-4+ bosses)
    }

    @Override
    protected double basisHp() {
        return 3600;
    }

    @Override
    protected double basisKlap() {
        return 115;
    }

    @Override
    protected double hpFactor(int n) {
        return 0.7 + 0.1 * n;
    }

    @Override
    protected double[] fases() {
        return new double[] {};
    }

    @Override
    protected String[] actieAnimaties() {
        return new String[] {"grijp", "verbaasd", "prik"};
    }

    @Override
    protected boolean slaapt() {
        return modus() != LOOP;
    }

    @Override
    protected boolean immuun() {
        return modus() == PATROUILLE || modus() == CIPIER || (modus() == HAAK && !verbaasd());
    }

    @Override
    protected String immuunKey() {
        return modus() == HAAK ? "vadsrijk.zone11raid.grijper.immuun" : "vadsrijk.zone11raid.grijper.immuun.kerker";
    }

    @Override
    public boolean isPushable() {
        return modus() == LOOP;
    }

    @Override
    protected double jaagSnelheid() {
        return modus() == LOOP ? 0.6 : 0;
    }

    // ---- the jobs -------------------------------------------------------------------------------------------------------------

    /** A gift in his hook (HAAK): surprised 6 s, then he throws it away. False = he was already. */
    boolean verbaas(ServerLevel sl, int soort) {
        if (modus() != HAAK || verbaasd() || geplofd()) {
            return false;
        }
        entityData.set(VERBAASD, true);
        verbaasdT = Z11Schaal.VERBAASD;
        gaveSoort = soort;
        anim("verbaasd");
        spreek("vadsrijk.zone11raid.grijper.he");
        Vfx.deeltjes(sl, Deeltje.STER, position().add(0, getBbHeight() + 0.3, 0), 8, 0xFFE89A, 0.4, 0.04);
        sl.playSound(null, blockPosition(), SoundEvents.CHAIN_PLACE, SoundSource.HOSTILE, 1f, 1.6f);
        return true;
    }

    /** A cookie for the jailer: the key falls. False = no key (any more), or not a cookie. */
    boolean neemKoekje(ServerLevel sl) {
        if (modus() != CIPIER || !sleutel) {
            return false;
        }
        sleutel = false;
        anim("grijp");
        spreek("vadsrijk.zone11raid.cipier.koekje");
        sl.playSound(null, blockPosition(), SoundEvents.CHAIN_BREAK, SoundSource.HOSTILE, 1.2f, 1.4f);
        Vfx.deeltjes(sl, Deeltje.STER, position().add(0, 1.2, 0), 10, 0xFFD86A, 0.4, 0.05);
        return true;
    }

    /** PATROUILLE: does it see this player (in its lantern's cone, not looking at Brie's army)? */
    boolean ziet(ServerLevel sl, ServerPlayer p) {
        if (modus() != PATROUILLE || sl.getGameTime() < afgeleidTot) {
            return false;
        }
        Vec3 o = position().add(0, 2.4, 0), q = p.position().add(0, 1.0, 0);
        Vec3 d = q.subtract(o);
        double l = d.horizontalDistance();
        if (l > Z11Schaal.ZICHT || Math.abs(d.y) > 3) {
            return false;
        }
        if (l < 1.6) {
            return true;
        }
        Vec3 kijk = Vec3.directionFromRotation(0, getYRot()).multiply(1, 0, 1).normalize();
        if (kijk.dot(d.multiply(1, 0, 1).normalize()) < Z11Schaal.ZICHT_COS) {
            return false;
        }
        return sl.clip(new net.minecraft.world.level.ClipContext(o, q, net.minecraft.world.level.ClipContext.Block.COLLIDER,
                net.minecraft.world.level.ClipContext.Fluid.NONE, this)).getType() == net.minecraft.world.phys.HitResult.Type.MISS;
    }

    /** Looks at Brie's army for a while. */
    void afgeleid(long tot, Vec3 naar) {
        afgeleidTot = tot;
        kijkNaar = naar;
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel sl) || geplofd()) {
            return;
        }
        int m = modus();
        if (m == HAAK) {
            if (verbaasdT > 0 && --verbaasdT == 0) {
                entityData.set(VERBAASD, false);
                if (gaveSoort == Gaven.BLOEM) {   // the gift thrown away: a flower on the floor
                    HofDing d = HofDing.zet(sl, HofDing.BLOEM, 0, new Vec3(getX(), Z11RaidPlekken.anker().getY(), getZ()), 0);
                    if (d != null) {
                        d.totT = sl.getGameTime() + 20 * 40;
                        Z11Raid.dingErbij(d);
                    }
                }
                gaveSoort = -1;
            }
            if (!verbaasd()) {
                double lengte = Math.max(1, a.distanceTo(b));
                pos += richting * snelheid / lengte;
                if (pos >= 1 || pos <= 0) {
                    richting = -richting;
                    pos = Math.max(0, Math.min(1, pos));
                }
            }
            Vec3 v = plek();
            setPos(v.x, v.y, v.z);
            setDeltaMovement(Vec3.ZERO);
            setYRot(richting > 0 ? yaw(b.subtract(a)) : yaw(a.subtract(b)));
            setYBodyRot(getYRot());
        } else if (m == PATROUILLE) {
            if (sl.getGameTime() < afgeleidTot && kijkNaar != null) {
                setYRot(yaw(kijkNaar.subtract(position())));
            } else {
                double lengte = Math.max(1, a.distanceTo(b));
                pos += richting * snelheid / lengte;
                if (pos >= 1 || pos <= 0) {
                    richting = -richting;
                    pos = Math.max(0, Math.min(1, pos));
                }
                setYRot(richting > 0 ? yaw(b.subtract(a)) : yaw(a.subtract(b)));
            }
            Vec3 v = plek();
            setPos(v.x, v.y, v.z);
            setDeltaMovement(Vec3.ZERO);
            setYBodyRot(getYRot());
            setYHeadRot(getYRot());
            if (tickCount % 6 == 0) {   // the lantern: a warm cone of light in front of him
                Vec3 k = position().add(Vec3.directionFromRotation(0, getYRot()).scale(1.2)).add(0, 1.6, 0);
                sl.sendParticles(ParticleTypes.WAX_ON, k.x, k.y, k.z, 2, 0.3, 0.3, 0.3, 0.0);
            }
        } else if (m == CIPIER) {
            setDeltaMovement(Vec3.ZERO);
            if (sleutel && tickCount % 20 == 0) {
                Vfx.deeltjes(sl, Deeltje.GLOED, position().add(0, getBbHeight() * 0.7, 0), 2, 0xFFD86A, 0.2, 0.01);
            }
        } else if (tickCount > 20 * 90) {
            rook(sl, position(), getBbWidth());
            discard();
        }
    }

    private static float yaw(Vec3 d) {
        return (float) (Math.atan2(-d.x, d.z) * 180 / Math.PI);
    }

    @Override
    protected void kiesAanval(ServerLevel sl, List<ServerPlayer> l) {
        if (l.isEmpty() || modus() != LOOP) {
            rustT = 40;
            return;
        }
        ServerPlayer d = l.get(getRandom().nextInt(l.size()));
        anim("grijp");
        Vec3 r = d.position().subtract(position()).multiply(1, 0, 1);
        r = r.lengthSqr() < 0.01 ? new Vec3(1, 0, 0) : r.normalize();
        rol(position(), position().add(r.scale(7)), 1.4, tg(28), 6, 0.12, "haak", ParticleTypes.CRIT, null);
        rustT = 110;
    }

    @Override
    protected void bijt(ServerLevel sl, ServerPlayer d) {
        if (modus() == LOOP) {
            anim("prik");
            zRaak(d, 1.0, "grijper_prik");
        }
    }

    @Override
    protected void vecht(ServerLevel sl, List<ServerPlayer> l) {
    }

    @Override
    protected boolean vechtZonderStrijders() {
        return true;
    }

    @Override
    public void intro(ServerPlayer p, boolean eersteKeer) {
    }

    @Override
    public boolean magIntro(ServerPlayer p) {
        return false;
    }

    @Override
    public boolean causeFallDamage(double fallDistance, float multiplier, net.minecraft.world.damagesource.DamageSource source) {
        return false;
    }

    @Override
    public void verslagen(@Nullable LivingEntity laatste) {
        boolean was = geplofd();
        super.verslagen(laatste);
        if (!was && geplofd()) {
            entityData.set(VERBAASD, false);
            if (getRandom().nextInt(2) == 0) {
                spreek("vadsrijk.zone11raid.grijper.zeg." + getRandom().nextInt(4));
            }
            if (level() instanceof ServerLevel sl) {
                for (ServerPlayer p : Z11Raid.leden(sl)) {
                    if (p.distanceToSqr(this) < 30 * 30) {
                        meld(p, "vadsrijk.zone11raid.grijper.op", ChatFormatting.GREEN);
                    }
                }
            }
        }
    }
}
