package nl.juiced.guhs.feature.vadsrijk.zone8.raid;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import javax.annotation.Nullable;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.phys.Vec3;

/**
 * Z8-RAID: the ride of stop 1, with the three methods of the contract's Lijnrijder (slice rijden: {@code start}, {@code stop},
 * {@code plek}; Z8_CONTRACT 3): a rider on a borrowed {@link Raidpaard} that may go anywhere within {@code breedte} of a line. Here the
 * line is the closed lane round the castle, so nobody reaches an end ({@code klaar} may be null).
 */
public final class RaidRit {
    /** One rider's line. */
    static final class Rit {
        final List<Vec3> lijn;
        final double breedte;
        final UUID speler;
        @Nullable
        final Runnable klaar;
        @Nullable
        Raidpaard paard;

        Rit(UUID speler, List<Vec3> lijn, double breedte, @Nullable Runnable klaar) {
            this.speler = speler;
            this.lijn = List.copyOf(lijn);
            this.breedte = breedte;
            this.klaar = klaar;
        }

        /** The spot itself, or the nearest one that is not further than the width from the line (flat). */
        Vec3 binnen(Vec3 v) {
            Vec3 q = dichtst(v);
            double dx = v.x - q.x, dz = v.z - q.z, d = Math.sqrt(dx * dx + dz * dz);
            return d <= breedte ? v : new Vec3(q.x + dx / d * breedte, v.y, q.z + dz / d * breedte);
        }

        Vec3 dichtst(Vec3 v) {
            Vec3 best = lijn.get(0);
            double bd = Double.MAX_VALUE;
            for (int i = 0; i + 1 < lijn.size(); i++) {
                Vec3 q = opStuk(v, lijn.get(i), lijn.get(i + 1));
                double d = (q.x - v.x) * (q.x - v.x) + (q.z - v.z) * (q.z - v.z);
                if (d < bd) {
                    bd = d;
                    best = q;
                }
            }
            return best;
        }

        double plek(Vec3 v) {
            double s = 0, best = 0, bd = Double.MAX_VALUE;
            for (int i = 0; i + 1 < lijn.size(); i++) {
                Vec3 a = lijn.get(i), q = opStuk(v, a, lijn.get(i + 1));
                double d = (q.x - v.x) * (q.x - v.x) + (q.z - v.z) * (q.z - v.z);
                if (d < bd) {
                    bd = d;
                    best = s + q.subtract(a).multiply(1, 0, 1).length();
                }
                s += lijn.get(i + 1).subtract(a).multiply(1, 0, 1).length();
            }
            return best;
        }

        private static Vec3 opStuk(Vec3 v, Vec3 a, Vec3 b) {
            double dx = b.x - a.x, dz = b.z - a.z, l2 = dx * dx + dz * dz;
            double t = l2 < 1e-6 ? 0 : Math.max(0, Math.min(1, ((v.x - a.x) * dx + (v.z - a.z) * dz) / l2));
            return new Vec3(a.x + dx * t, v.y, a.z + dz * t);
        }
    }

    private static final Map<UUID, Rit> RITTEN = new HashMap<>();

    private RaidRit() {
    }

    /** Puts the player on a borrowed horse where he is (or at the start of the line when he is far off it). */
    public static void start(ServerPlayer p, List<Vec3> lijn, double breedte, double snelheid, @Nullable Runnable klaar) {
        stop(p);
        if (!(p.level() instanceof ServerLevel sl)) {
            return;
        }
        Rit r = new Rit(p.getUUID(), lijn, breedte, klaar);
        Vec3 v = p.position(), b = r.binnen(v);
        if (b.distanceTo(v) > 3 * breedte) {
            b = lijn.get(0);
        }
        Raidpaard e = Z8RaidRegistry.PAARD.get().create(sl, EntitySpawnReason.MOB_SUMMONED);
        if (e == null) {
            return;
        }
        double grond = lijn.get(0).y;
        e.zetUiterlijk(nl.juiced.guhs.feature.vadsrijk.zone8.rijdieren.Z8Rijdieren.paardLook(p));
        if (p.getVehicle() instanceof nl.juiced.guhs.feature.vadsrijk.economie.RijdierEntity oud && oud.eigenaar() != null) {
            nl.juiced.guhs.feature.vadsrijk.economie.Rijdieren.poef(oud);   // (his own mount hops home)
        }
        e.snapTo(b.x, grond, b.z, 90, 0);
        e.grond = grond;
        e.rit = r;
        sl.addFreshEntity(e);
        r.paard = e;
        RITTEN.put(p.getUUID(), r);
        p.startRiding(e, true, true);
    }

    /** Off the horse; the horse is gone. */
    public static void stop(ServerPlayer p) {
        Rit r = RITTEN.remove(p.getUUID());
        if (p.getVehicle() instanceof Raidpaard e) {
            e.uit = true;
        }
        if (p.getVehicle() instanceof Raidpaard) {
            p.stopRiding();
        }
        if (r != null && r.paard != null) {
            r.paard.discard();
        }
    }

    /** How far along its line the player is (blocks), -1 = not riding. */
    public static double plek(ServerPlayer p) {
        Rit r = RITTEN.get(p.getUUID());
        return r == null ? -1 : r.plek(r.paard != null && !r.paard.isRemoved() ? r.paard.position() : p.position());
    }

    @Nullable
    public static Raidpaard paard(ServerPlayer p) {
        Rit r = RITTEN.get(p.getUUID());
        return r == null || r.paard == null || r.paard.isRemoved() ? null : r.paard;
    }

    /** In the saddle? */
    public static boolean rijdt(ServerPlayer p) {
        Raidpaard e = paard(p);
        return e != null && p.getVehicle() == e;
    }

    static void vergeet() {
        RITTEN.values().forEach(r -> {
            if (r.paard != null) {
                r.paard.discard();
            }
        });
        RITTEN.clear();
    }
}
