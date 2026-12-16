package nl.juiced.guhs.feature.guhscape.kern;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.mojang.logging.LogUtils;

import org.slf4j.Logger;

import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import nl.juiced.guhs.feature.guhscape.actie.GsActie;
import nl.juiced.guhs.feature.guhscape.mob.GsGevecht;
import nl.juiced.guhs.feature.guhscape.mob.GsKippen;
import nl.juiced.guhs.feature.guhscape.wereld.GsBomen;

/**
 * The heartbeat of Guhscape: a game tick every 0.6 s ({@link #SERVER_TICKS} = 12 server ticks), the same moment for everybody.
 * Each game tick, in this order:
 * <ol>
 *   <li>every player in Guhscape: the first action of their queue gets a tick ({@link GsActie#tick}); an action that ends with
 *   {@link GsActie.Stand#KLAAR_DOOR} hands the same tick to the next one (at most {@link #MAX_PER_TICK} per tick); then the
 *   client hears where the guh walked ({@link GsPayloads.Stap}) and, when it changed, the HP/run status;</li>
 *   <li>the chickens (wander, fight back, come back in their pen);</li>
 *   <li>the trees (a felled tree whose time has come grows back).</li>
 * </ol>
 */
public final class GsTick {
    private static final Logger LOG = LogUtils.getLogger();
    /** Server ticks per game tick (0.6 s). */
    public static final int SERVER_TICKS = 12;
    /** How many actions one player may finish in one tick (KLAAR_DOOR chains). */
    public static final int MAX_PER_TICK = 4;

    private static int teller;
    private static long nu;
    private static final Map<UUID, GsLoper> LOPERS = new HashMap<>();

    private GsTick() {
    }

    /** The current game tick number. */
    public static long nu() {
        return nu;
    }

    /** Puts an action at the END of the player's queue (contract API). */
    public static void plan(ServerPlayer p, GsActie a) {
        loper(p).rij.addLast(a);
    }

    /** A new click: the queue is emptied (the busy action stops) and this action is next. */
    public static void vervang(ServerPlayer p, GsActie a) {
        stop(p);
        loper(p).rij.addLast(a);
    }

    /** Stops everything the player was doing (the walk too). */
    public static void stop(ServerPlayer p) {
        GsLoper l = loper(p);
        GsActie eerste = l.rij.peekFirst();
        l.rij.clear();
        if (eerste != null) {
            eerste.gestopt(p);
        }
        l.actieBegin = -1;
        l.kijkNaar(null);
        GsBeweging.stop(p);
    }

    /** The names of the queued actions (busy one first), for tests and /guhs guhscape info. */
    public static List<String> rij(ServerPlayer p) {
        List<String> uit = new ArrayList<>();
        for (GsActie a : loper(p).rij) {
            uit.add(a.naam());
        }
        return uit;
    }

    /** The live state of this player (made on first use, on the tile they stand on). */
    public static GsLoper loper(ServerPlayer p) {
        return LOPERS.computeIfAbsent(p.getUUID(), u -> {
            BlockPos b = p.blockPosition();
            BlockPos g = GsPad.grondRuim(p.level(), b.getX(), b.getY(), b.getZ());   // (golf 5, tp: also a spot well above the floor)
            return new GsLoper(g != null ? g : b);
        });
    }

    /** Forget the live state (logged out, left Guhscape). */
    public static void vergeet(UUID speler) {
        LOPERS.remove(speler);
        GsPadZien.vergeet(speler);
    }

    static void serverTick(MinecraftServer server) {
        sprongen(server);   // (golf 5, tp: before the game tick, so it never walks from the old spot)
        if (++teller >= SERVER_TICKS) {
            teller = 0;
            spelTick(server);
        }
        schuif(server);
        GsPadZien.elkeTick(server);   // (dev frame log only; nothing when nobody measures)
    }

    /**
     * (golf 5, tp) Every server tick: a player in Guhscape who stands somewhere else than our own walk left them (vanilla
     * {@code /tp @s x y z}, {@code /tp} to another player, anything that moves players without {@link GsBeweging#zet}) gets the
     * walking state put on the new spot ({@link GsBeweging#naSprong}).
     */
    private static void sprongen(MinecraftServer server) {
        ServerLevel level = GsKern.level(server);
        if (level == null || LOPERS.isEmpty()) {
            return;
        }
        for (ServerPlayer p : new ArrayList<>(level.players())) {
            try {
                sprong(p);
            } catch (RuntimeException e) {
                LOG.error("Guhscape: teleport check of {} failed", p.getScoreboardName(), e);
            }
        }
    }

    /** (golf 5, tp) One player's jump check (also called by the game tests). True: a jump was found and handled. */
    static boolean sprong(ServerPlayer p) {
        GsLoper l = LOPERS.get(p.getUUID());
        if (l == null) {
            return false;
        }
        if (p.isPassenger() || l.bekend == null) {
            l.bekend = p.position();
            return false;
        }
        if (!GsBeweging.isSprong(l.bekend, p.position())) {
            return false;
        }
        LOG.debug("Guhscape: {} jumped from {} to {} outside the walk (a /tp?): walking state moved along", p.getScoreboardName(), l.bekend, p.position());
        GsBeweging.naSprong(p);
        return true;
    }

    /**
     * Every server tick (loop fix): the server moves each player in Guhscape along the tiles walked (MECHANIEK 18.1), at exactly
     * 1/12 tile per server tick walking, 1/6 running. That is the position other players see (vanilla entity tracking) and the
     * one chunk loading follows; the client's own move packets are ignored in Guhscape ({@code mixin.GsLoopControleMixin}).
     * Your own client walks the same tiles by itself ({@code GsLoopClient}), a few ticks behind, so this is never sent to it.
     */
    private static void schuif(MinecraftServer server) {
        ServerLevel level = GsKern.level(server);
        if (level == null || LOPERS.isEmpty()) {
            return;
        }
        for (ServerPlayer p : level.players()) {
            GsLoper l = LOPERS.get(p.getUUID());
            if (l == null) {
                continue;
            }
            net.minecraft.world.phys.Vec3 pos = l.schuif();
            if (pos != null && !p.isPassenger() && pos.distanceToSqr(p.position()) > 1e-10) {
                p.setPos(pos.x, pos.y, pos.z);
                p.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
                p.resetFallDistance();
                level.getChunkSource().move(p);
            }
            l.bekend = p.position();   // (golf 5, tp)
        }
    }

    private static void spelTick(MinecraftServer server) {
        nu++;
        ServerLevel level = GsKern.level(server);
        if (level == null) {
            return;
        }
        for (ServerPlayer p : new ArrayList<>(level.players())) {
            try {
                nl.juiced.guhs.feature.guhscape.gevecht.GsGevechtTick.invoer(p, nu);   // (gevecht: phase 1 inputs + 4a timers)
                tickSpeler(p);
                GsGevecht.tickSpeler(p, nu);
                verstuur(p);
            } catch (RuntimeException e) {
                LOG.error("Guhscape: game tick of {} failed", p.getScoreboardName(), e);
                loper(p).rij.clear();
            }
        }
        try {
            GsKippen.tick(level, nu);
        } catch (RuntimeException e) {
            LOG.error("Guhscape: chickens' game tick failed", e);
        }
        try {
            GsBomen.tick(level);
        } catch (RuntimeException e) {
            LOG.error("Guhscape: trees' game tick failed", e);
        }
    }

    /** One game tick of one player's queue (also called directly by the game tests). */
    public static void tickSpeler(ServerPlayer p) {
        GsLoper l = loper(p);
        for (int i = 0; i < MAX_PER_TICK; i++) {
            GsActie a = l.rij.peekFirst();
            if (a == null) {
                return;
            }
            GsActie.Stand s = a.tick(p, nu);
            if (s == GsActie.Stand.BEZIG) {
                return;
            }
            if (l.rij.peekFirst() == a) {   // (the action may have replaced the queue itself)
                l.rij.pollFirst();
            }
            l.actieBegin = -1;
            if (s == GsActie.Stand.KLAAR) {
                return;
            }
        }
    }

    /** What the client has to hear after this tick: the walked tiles / what to face / a jump, and the status when changed. */
    static void verstuur(ServerPlayer p) {
        GsLoper l = loper(p);
        GsSpelerData d = GsSpelerData.van(p);
        if (!l.stappen.isEmpty() || l.kijkNieuw || l.reset || l.padKlaar) {
            GsPayloads.stuur(p, new GsPayloads.Stap(List.copyOf(l.stappen), l.kijk, l.padKlaar && l.pad.isEmpty(), l.reset, d.rennen));
            l.speelAf(p.position());
            l.stappen.clear();
            l.kijkNieuw = false;
            l.reset = false;
            l.padKlaar = false;
        }
        GsPadZien.stuur(p);
        int max = GsGevecht.maxHp(p);
        int hp = GsGevecht.hp(p);
        int ren = d.rennen ? 1 : 0;
        if (hp != l.laatsteHp || max != l.laatsteMax || ren != l.laatsteRen) {
            l.laatsteHp = hp;
            l.laatsteMax = max;
            l.laatsteRen = ren;
            GsPayloads.stuur(p, new GsPayloads.Status(hp, max, d.rennen));
            // (the ui's orbs show the same: HP now, prayer = its level for now, run energy always full in the POC)
            nl.juiced.guhs.feature.guhscape.ui.GsOrbs.toonRennen(p, d.rennen);
            nl.juiced.guhs.feature.guhscape.ui.GsOrbs.zet(p, hp, nl.juiced.guhs.feature.guhscape.gevecht.GsGebeden.punten(p), 10000);
        }
    }
}
