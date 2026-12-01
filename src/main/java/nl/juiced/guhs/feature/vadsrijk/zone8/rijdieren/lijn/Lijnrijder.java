package nl.juiced.guhs.feature.vadsrijk.zone8.rijdieren.lijn;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import javax.annotation.Nullable;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.economie.RijdierEntity;
import nl.juiced.guhs.feature.vadsrijk.economie.Rijdieren;
import nl.juiced.guhs.feature.vadsrijk.zone8.rijdieren.Z8Rijdieren;
import nl.juiced.guhs.feature.vadsrijk.zone8.rijdieren.Z8RijdierenRegistry;

/**
 * Zone 8: a player on horseback along a line (Z8_CONTRACT: rijden delivers it, raid phase 1 uses it). Server side. The rider sits on
 * {@code vr_z8_lijnpaard} (his own Ridderpaard's look, or the stable pony) and cannot sneak off; A/D steer inside {@code breedte}, S slows
 * down, space hops. {@code klaar} runs once, only when he reaches the end. Any other way out (log-out, faint, teleport, another
 * dimension, server stop, {@link #stop}) just ends it, without {@code klaar}.
 */
public final class Lijnrijder {
    private static final Map<UUID, Galop> RITTEN = new ConcurrentHashMap<>();

    private Lijnrijder() {
    }

    private static final class Galop implements LijnEntity.Rit {
        final UUID speler;
        final LijnpaardEntity paard;
        final Runnable klaar;
        int factorTot;
        boolean over;

        Galop(UUID speler, LijnpaardEntity paard, Runnable klaar) {
            this.speler = speler;
            this.paard = paard;
            this.klaar = klaar;
        }

        @Override
        public boolean tik(LijnEntity e) {
            ServerPlayer p = e.level().getServer() == null ? null : e.level().getServer().getPlayerList().getPlayer(speler);
            if (over || p == null || p.hasDisconnected() || !p.isAlive() || p.level() != e.level() || p.getVehicle() != e) {
                einde(this);
                return false;
            }
            if (factorTot > 0 && --factorTot == 0) {
                paard.factor(1);
            }
            if (!e.gezien) {
                e.simuleer(LijnEntity.invoer(p.getLastClientInput()));
            }
            Baan b = e.baan();
            if (b == null || e.st.s >= b.lengte - 0.05) {
                einde(this);
                e.uit = true;
                p.stopRiding();
                if (b != null) {
                    Vec3 v = b.op(b.lengte, e.st.lat);
                    p.teleportTo(v.x, v.y + 0.1, v.z);
                }
                klaar.run();
                return false;
            }
            return true;
        }
    }

    /**
     * Starts riding (an older ride of this player ends). The player is put on the horse wherever he is.
     *
     * @param lijn     the middle line (2 points or more)
     * @param breedte  half the free width (blocks)
     * @param snelheid blocks per tick (0.5 = 10 blocks a second)
     * @param klaar    at the end of the line
     */
    public static void start(ServerPlayer p, List<Vec3> lijn, double breedte, double snelheid, Runnable klaar) {
        stop(p);
        ServerLevel sl = p.level();
        LijnpaardEntity e = Z8RijdierenRegistry.LIJNPAARD.get().create(sl, EntitySpawnReason.EVENT);
        if (e == null) {
            return;
        }
        Baan b = new Baan(lijn);
        e.zetBaan(b);
        e.zet(snelheid, Math.max(0, breedte));
        e.zetUiterlijk(Z8Rijdieren.paardLook(p));
        e.zetFase(LijnEntity.RIJDT);
        e.zetOp();
        Galop g = new Galop(p.getUUID(), e, klaar);
        e.rit = g;
        if (p.getVehicle() instanceof RijdierEntity oud && oud.eigenaar() != null) {
            Rijdieren.poef(oud);   // (his own mount hops home)
        }
        if (!sl.addFreshEntity(e)) {
            return;
        }
        p.setYRot(b.yaw(0));
        RITTEN.put(p.getUUID(), g);
        if (!p.startRiding(e, true, true)) {
            RITTEN.remove(p.getUUID());
            e.discard();
            return;
        }
        sl.sendParticles(ParticleTypes.CLOUD, e.getX(), e.getY() + 0.6, e.getZ(), 14, 0.6, 0.4, 0.6, 0.03);
    }

    /** Ends this player's ride (no {@code klaar}); he stands where he is. */
    public static void stop(ServerPlayer p) {
        Galop g = RITTEN.get(p.getUUID());
        if (g != null) {
            einde(g);
            g.paard.uit = true;
            g.paard.ejectPassengers();
            g.paard.discard();
        }
    }

    private static void einde(Galop g) {
        g.over = true;
        RITTEN.remove(g.speler, g);
    }

    /** Blocks along the line, or -1 when he rides no line. */
    public static double plek(ServerPlayer p) {
        Galop g = RITTEN.get(p.getUUID());
        return g == null ? -1 : g.paard.st.s;
    }

    /** Blocks to the right (+) of the middle (0 when he rides no line). */
    public static double zij(ServerPlayer p) {
        Galop g = RITTEN.get(p.getUUID());
        return g == null ? 0 : g.paard.st.lat;
    }

    /** In the air after a hop (space)? */
    public static boolean hup(ServerPlayer p) {
        Galop g = RITTEN.get(p.getUUID());
        return g != null && g.paard.st.hup > 0.25;
    }

    /** Puts him at this spot of the line (after a tumble). */
    public static void zetPlek(ServerPlayer p, double s) {
        Galop g = RITTEN.get(p.getUUID());
        Baan b = g == null ? null : g.paard.baan();
        if (b != null) {
            g.paard.zetTerug(Math.max(0, Math.min(b.lengte - 0.5, s)), 0, 0);
        }
    }

    /** His speed times {@code f} for {@code ticks} (below 1 = slowed, above 1 = a boost, at most 2). */
    public static void remfactor(ServerPlayer p, double f, int ticks) {
        Galop g = RITTEN.get(p.getUUID());
        if (g != null) {
            g.paard.factor(Math.max(0, Math.min(2, f)));
            g.factorTot = Math.max(1, ticks);
        }
    }

    /** The horse he rides along a line, or null (raid: to look at it, to hang something on it). */
    @Nullable
    public static LijnpaardEntity paard(ServerPlayer p) {
        Galop g = RITTEN.get(p.getUUID());
        return g == null ? null : g.paard;
    }

    /** (server stopped) */
    public static void wis() {
        RITTEN.clear();
    }
}
