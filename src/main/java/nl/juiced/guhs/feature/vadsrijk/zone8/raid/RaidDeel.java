package nl.juiced.guhs.feature.vadsrijk.zone8.raid;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.IntPredicate;

import javax.annotation.Nullable;

import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.kern.Element;
import nl.juiced.guhs.feature.vadsrijk.kern.Flauwvallen;
import nl.juiced.guhs.feature.vadsrijk.kern.Schade;
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;
import nl.juiced.guhs.feature.vadsrijk.kern.baas.Telegraaf;
import nl.juiced.guhs.feature.vadsrijk.vfx.Vfx;
import nl.juiced.guhs.feature.vadsrijk.zone3.bazen.Z3Doel;

/**
 * Z8-RAID: a stop of the raid that is not one boss (1 the chase, 2 the machine room, 3 the gun room): it owns its objects
 * ({@link RaidDoel}) and its small per-tick tasks, starts when the first member walks in and tells {@link Z8Raid#halteKlaar} when done.
 * A wipe is {@link #stop} + {@link #begin}.
 */
abstract class RaidDeel implements Z3Doel.Doelhouder {
    final int halte;
    protected boolean actief, begonnen;
    /** Ticks since {@link #begonnen}. */
    protected int t;
    @Nullable
    protected Z8Raid.Groep g;
    protected final List<UUID> dingen = new ArrayList<>();
    private final List<IntPredicate> taken = new ArrayList<>();
    /** Gametests: only these players count (parallel tests); null = the raid's own rule. */
    @Nullable
    java.util.function.Predicate<ServerPlayer> testFilter;

    RaidDeel(int halte) {
        this.halte = halte;
    }

    /** Sets everything up (nobody inside yet). */
    void begin(ServerLevel sl, Z8Raid.Groep g) {
        stop(sl);
        this.g = g;
        actief = true;
        t = 0;
        zetKlaar(sl);
    }

    protected abstract void zetKlaar(ServerLevel sl);

    /** The first member is inside. */
    protected void start(ServerLevel sl) {
    }

    protected abstract void speel(ServerLevel sl, List<ServerPlayer> l);

    void stop(ServerLevel sl) {
        actief = false;
        begonnen = false;
        taken.clear();
        for (UUID u : dingen) {
            Entity e = sl.getEntity(u);
            if (e != null) {
                e.discard();
            }
        }
        dingen.clear();
    }

    boolean begonnen() {
        return actief && begonnen;
    }

    int n() {
        return g == null ? 1 : g.n;
    }

    /** Every tick while this is the group's stop. */
    void tick(ServerLevel sl) {
        if (!actief) {
            return;
        }
        List<ServerPlayer> l = spelers(sl);
        if (!begonnen) {
            if (l.isEmpty()) {
                return;
            }
            begonnen = true;
            t = 0;
            start(sl);
        }
        t++;
        for (IntPredicate p : new ArrayList<>(taken)) {
            if (actief && taken.contains(p) && p.test(0)) {
                taken.remove(p);
            }
        }
        if (actief) {
            speel(sl, l);
        }
    }

    /** The members inside that can be hurt (creative only when nobody else). */
    List<ServerPlayer> spelers(ServerLevel sl) {
        List<ServerPlayer> l = new ArrayList<>(), creatief = new ArrayList<>();
        for (ServerPlayer p : sl.players()) {
            if (p.isSpectator() || !p.isAlive() || Flauwvallen.beschermd(p) || !magRaken(p)) {
                continue;
            }
            (p.isCreative() ? creatief : l).add(p);
        }
        return l.isEmpty() ? creatief : l;
    }

    @Override
    public boolean magRaken(Player p) {
        if (!(p instanceof ServerPlayer sp)) {
            return false;
        }
        return testFilter != null ? testFilter.test(sp) : Z8Raid.doetMee(sp, halte);
    }

    @Override
    public boolean bestaat() {
        return actief;
    }

    @Override
    public void kapot(Z3Doel d, @Nullable LivingEntity bron) {
    }

    /** Bars for the raid HUD: {lang key, 0..1, done}. */
    abstract List<Object[]> hud();

    // ---- helpers ---------------------------------------------------------------------------------------------------------------

    protected void taak(IntPredicate p) {
        taken.add(new IntPredicate() {
            int i;

            @Override
            public boolean test(int ignored) {
                return p.test(i++);
            }
        });
    }

    protected void later(int ticks, Runnable r) {
        taak(i -> {
            if (i >= ticks) {
                r.run();
                return true;
            }
            return false;
        });
    }

    @Nullable
    protected RaidDoel zet(ServerLevel sl, EntityType<RaidDoel> type, int nr, double vads, Vec3 v, float yaw) {
        RaidDoel d = type.create(sl, EntitySpawnReason.MOB_SUMMONED);
        if (d == null) {
            return null;
        }
        d.koppel(this, nr, Z8RaidBaas.LEVEL, vads, v);
        d.kijk(yaw);
        d.zetRaakbaar(false);
        sl.addFreshEntity(d);
        dingen.add(d.getUUID());
        return d;
    }

    protected List<RaidDoel> alle(ServerLevel sl, EntityType<RaidDoel> type) {
        List<RaidDoel> l = new ArrayList<>();
        for (UUID u : dingen) {
            if (sl.getEntity(u) instanceof RaidDoel d && d.getType() == type && !d.isRemoved()) {
                l.add(d);
            }
        }
        return l;
    }

    /** A hit of this share of the player's Vads (never more than 60 %). */
    protected void raak(ServerPlayer p, double fractie, String skill) {
        Schade.doe(new Schade.Klap(null, p, Spelers.maxVads(p) * Math.min(0.6, fractie), Element.GEEN, Schade.Soort.WAAR, false, "z8raid_" + skill));
    }

    /** A red circle that goes off after {@code ticks}. */
    protected void inslag(ServerLevel sl, Vec3 v, double r, int ticks, double fractie, String skill, ParticleOptions deeltje) {
        Telegraaf.cirkel(sl, v, r, ticks, 0xFF2A2A);
        later(ticks, () -> {
            sl.sendParticles(deeltje, v.x, v.y + 0.4, v.z, 20, r * 0.4, 0.3, r * 0.4, 0.05);
            sl.playSound(null, v.x, v.y, v.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 0.6f, 1.4f);
            Vfx.golf(sl, v, r * 1.1, 0xF2C25A, 9);
            for (ServerPlayer p : spelers(sl)) {
                double dx = p.getX() - v.x, dz = p.getZ() - v.z;
                if (dx * dx + dz * dz <= r * r && Math.abs(p.getY() - v.y) < 3.5) {
                    raak(p, fractie, skill);
                }
            }
        });
    }

    /** A chat line of somebody ({@code vadsrijk.z8raid.wie.<wie>}) for everyone in the raid. */
    protected void zeg(ServerLevel sl, String wie, String key, Object... args) {
        Z8Raid.zeg(sl, wie, key, args);
    }

    protected void knechten(ServerLevel sl, int n) {
        Vec3 m = Vec3.atBottomCenterOf(Z8RaidPlekken.midden(halte));
        for (int i = 0; i < n; i++) {
            double a = sl.getRandom().nextDouble() * Math.PI * 2;
            BurchtKnecht k = BurchtKnecht.zet(sl, m.add(Math.cos(a) * 10, 0, Math.sin(a) * 10), halte, 0);
            if (k != null) {
                dingen.add(k.getUUID());
                sl.sendParticles(ParticleTypes.POOF, k.getX(), k.getY() + 1, k.getZ(), 8, 0.3, 0.4, 0.3, 0.02);
            }
        }
    }
}
