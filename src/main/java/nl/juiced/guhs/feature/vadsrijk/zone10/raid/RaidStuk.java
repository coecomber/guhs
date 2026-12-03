package nl.juiced.guhs.feature.vadsrijk.zone10.raid;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.IntPredicate;

import javax.annotation.Nullable;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.kern.Element;
import nl.juiced.guhs.feature.vadsrijk.kern.Flauwvallen;
import nl.juiced.guhs.feature.vadsrijk.kern.Schade;
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;

/**
 * Zone 10 raid: the part of a stop that is not one boss (stop 1 De Gracht, the tube ride of stop 3): it owns its things ({@link RaidDing},
 * {@link Pers}, cushions are the raid's) and its small per-tick tasks, starts when the first member walks in, and tells
 * {@link Z10Raid#halteKlaar} when done. A wipe is {@link #stop} + {@link #begin}.
 */
abstract class RaidStuk {
    final int halte;
    protected boolean actief, begonnen;
    /** Ticks since {@link #begonnen}. */
    protected int t;
    @Nullable
    protected Z10Raid.Groep g;
    protected final List<UUID> dingen = new ArrayList<>();
    private final List<IntPredicate> taken = new ArrayList<>();
    /** Gametests: only these players count (parallel tests); null = the raid's own rule. */
    @Nullable
    java.util.function.Predicate<ServerPlayer> testFilter;

    RaidStuk(int halte) {
        this.halte = halte;
    }

    /** Sets everything up (nobody inside yet). */
    void begin(ServerLevel sl, Z10Raid.Groep g) {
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

    boolean magRaken(ServerPlayer p) {
        return testFilter != null ? testFilter.test(p) : Z10Raid.doetMee(p, halte);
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

    protected <T extends Entity> T houd(@Nullable T e) {
        if (e != null) {
            dingen.add(e.getUUID());
        }
        return e;
    }

    /** A hit of this share of the player's Vads (never more than 60 %). */
    protected void raak(ServerPlayer p, double fractie, String skill) {
        Schade.doe(new Schade.Klap(null, p, Spelers.maxVads(p) * Math.min(0.6, fractie), Element.GEEN, Schade.Soort.WAAR, false, "zone10raid_" + skill));
    }

    /** Pushes a player away from v (horizontal), a little up. */
    protected static void duw(ServerPlayer p, Vec3 van, double kracht) {
        Vec3 d = p.position().subtract(van).multiply(1, 0, 1);
        d = d.lengthSqr() < 0.01 ? new Vec3(1, 0, 0) : d.normalize();
        p.setDeltaMovement(d.x * kracht, 0.35, d.z * kracht);
        p.hurtMarked = true;
    }

    protected void zeg(ServerLevel sl, String wie, String key, Object... args) {
        Z10Raid.zeg(sl, wie, key, args);
    }

    protected void knechten(ServerLevel sl, int n, List<Vec3> deuren) {
        for (int i = 0; i < n; i++) {
            Vec3 v = deuren.get((i + sl.getRandom().nextInt(deuren.size())) % deuren.size());
            Persknecht k = Persknecht.zet(sl, v, halte, 0, sl.getRandom().nextInt(Persknecht.SOORTEN));
            if (k != null) {
                dingen.add(k.getUUID());
                if (testFilter != null) {
                    k.testFilter = testFilter;
                }
            }
        }
    }
}
