package nl.juiced.guhs.feature.guhscape.client;

import java.util.ArrayDeque;
import java.util.Deque;

import javax.annotation.Nullable;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.guhscape.kern.GsPayloads;
import nl.juiced.guhs.feature.guhscape.kern.GsTick;

/**
 * Your own guh walking in Guhscape, smooth: the server sends the tiles of each game tick ({@link GsPayloads.Stap}); here the guh
 * plays them back at a steady pace (one tile in 12 client ticks, two when running), always facing where it goes, and faces its
 * target (a tree, a chicken) when it stands still. The game's own interpolation between client ticks does the rest.
 * <p>Loop fix (1.14): the playback runs a little behind the server ({@link #VOORSPRONG} client ticks of walking in stock), so a
 * game tick that arrives one client tick early or late never makes the guh stop or hurry. The pace is only adjusted once per game
 * tick, by a few percent, from how much is in stock just before the new tiles arrive (server lag = a bit slower, a backlog = a bit
 * faster). Before, the pace jumped between 0.92x, 1.08x and 2x inside every game tick (2x on every tick while running, because two
 * tiles were always "in stock"): the guh, and the camera on it, lurched.
 */
public final class GsLoopClient {
    private record Stuk(Vec3 naar, double duur) {
    }

    /** Client ticks of walking kept in stock before the next game tick's tiles come in (absorbs network / tick jitter). */
    static final double VOORSPRONG = 3.0;
    /** How much the pace may change per game tick, and its limits (normal / when far behind after a lag spike). */
    private static final double BIJSTUUR = 0.02, TEMPO_MIN = 0.8, TEMPO_MAX = 1.15, TEMPO_INHAAL = 1.5;

    /** (golf 5, tp) Moved further than this (squared, blocks) between two client ticks by something else: a teleport. */
    private static final double SPRONG = 0.25;

    private static final Deque<Stuk> RIJ = new ArrayDeque<>();
    @Nullable
    private static Vec3 van, naar, kijk;
    private static double duur, t, tempo = 1.0;
    /** Client ticks still to wait before a walk starts (to build the stock). */
    private static double wacht;
    private static boolean bezig, einde;
    @Nullable
    private static LocalPlayer wie;
    /** How often something else (a server correction) moved your guh between two client ticks (dev frame log). */
    static int terugGezet;
    @Nullable
    private static Vec3 gezet;
    /** The tile clicked with "Lopen hier" (shown on the ground until you are there). */
    @Nullable
    static BlockPos doelTile;

    private GsLoopClient() {
    }

    static void reset() {
        RIJ.clear();
        van = naar = kijk = null;
        bezig = false;
        einde = false;
        doelTile = null;
        wie = null;
        tempo = 1.0;
        wacht = 0;
    }

    /** Client ticks of walking still in stock (the rest of the current tile plus the queued ones). */
    private static double voorraad() {
        double v = bezig ? Math.max(0, duur - t) : 0;
        for (Stuk s : RIJ) {
            v += s.duur;
        }
        return v;
    }

    static void ontvang(GsPayloads.Stap s) {
        LocalPlayer p = Minecraft.getInstance().player;
        if (p == null) {
            return;
        }
        if (s.reset()) {
            RIJ.clear();
            bezig = false;
            doelTile = null;
            tempo = 1.0;
            if (!s.punten().isEmpty()) {
                Vec3 q = s.punten().get(s.punten().size() - 1);
                naar = q;
                p.setPos(q.x, q.y, q.z);
                gezet = q;
                p.xo = p.xOld = q.x;
                p.yo = p.yOld = q.y;
                p.zo = p.zOld = q.z;
            }
        } else if (!s.punten().isEmpty()) {
            boolean stond = !bezig && RIJ.isEmpty();
            if (stond) {
                // a new walk: build a small stock first, at the normal pace
                tempo = 1.0;
                wacht = VOORSPRONG;
            } else {
                // walking on: once per game tick, nudge the pace toward "VOORSPRONG in stock when the next tiles come in"
                // (far behind, e.g. the server catching up after a lag spike: gradually faster, at most TEMPO_INHAAL)
                double v = voorraad();
                double doel = Mth.clamp(1.0 + (v - VOORSPRONG) * BIJSTUUR, TEMPO_MIN, v > GsTick.SERVER_TICKS ? TEMPO_INHAAL : TEMPO_MAX);
                tempo += (doel - tempo) * 0.5;
            }
            double d = (double) GsTick.SERVER_TICKS / s.punten().size();
            for (Vec3 q : s.punten()) {
                RIJ.addLast(new Stuk(q, d));
            }
        }
        kijk = s.kijk();
        if (s.einde()) {
            einde = true;
        } else if (!s.punten().isEmpty()) {
            einde = false;
        }
    }

    /** Every client tick of your own player in Guhscape, before it moves (so the walk animation sees the step). */
    static void tick(LocalPlayer p) {
        if (gezet != null && wie == p && gezet.distanceToSqr(p.position()) > 1e-8) {
            terugGezet++;
            if (gezet.distanceToSqr(p.position()) > SPRONG) {
                // (golf 5, tp) the server put the guh somewhere else (a /tp, a spell): walk on from here, never back to the old
                // spot (before, a jump under 6 blocks pulled the guh back until the next game tick)
                naar = p.position();
                RIJ.clear();
                bezig = false;
                doelTile = null;
                tempo = 1.0;
                wacht = 0;
            }
        }
        if (wie != p) {
            wie = p;
            RIJ.clear();
            bezig = false;
            naar = p.position();
        }
        if (naar == null || naar.distanceToSqr(p.position()) > 36) {
            naar = p.position();   // (teleported without a word: start from here)
            RIJ.clear();
            bezig = false;
        }
        double stap = tempo;
        if (!bezig && !RIJ.isEmpty()) {
            if (wacht >= 1.0 && !einde) {
                wacht -= 1.0;   // (still building the stock; a one-tile walk that already ended starts at once)
                stap = 0;
            } else {
                Stuk s = RIJ.pollFirst();
                van = naar;
                naar = s.naar;
                duur = s.duur;
                t = 0;
                bezig = true;
                wacht = 0;
            }
        }
        Vec3 pos;
        if (bezig) {
            t += stap;
            while (bezig && t >= duur) {
                // what is left of a finished tile carries over into the next one: no stop between tiles
                t -= duur;
                if (!RIJ.isEmpty()) {
                    Stuk s = RIJ.pollFirst();
                    van = naar;
                    naar = s.naar;
                    duur = s.duur;
                } else {
                    bezig = false;
                    t = 0;
                }
            }
            pos = bezig ? van.lerp(naar, t / duur) : naar;
            if (bezig && Math.abs(naar.x - van.x) + Math.abs(naar.z - van.z) > 1e-3) {
                draai(p, (float) (Mth.atan2(naar.z - van.z, naar.x - van.x) * (180.0 / Math.PI)) - 90f, 40f);
            }
        } else {
            pos = naar;
            if (kijk != null) {
                draai(p, (float) (Mth.atan2(kijk.z - p.getZ(), kijk.x - p.getX()) * (180.0 / Math.PI)) - 90f, 30f);
            }
            if (einde && RIJ.isEmpty()) {
                doelTile = null;
                einde = false;
            }
        }
        p.setPos(pos.x, pos.y, pos.z);
        gezet = pos;
        p.setDeltaMovement(Vec3.ZERO);
        p.setXRot(Mth.approach(p.getXRot(), 8f, 6f));
    }

    /**
     * After the client tick of your player: put the guh back exactly where this tick put it. In between, vanilla's own physics
     * may have shoved it: mostly the "push out of a block" of a player whose box dips a hair below the top of the next tile's
     * floor (a dirt path is 15/16 high, the grass beside it 16/16), up to 0.1 block sideways per tick, but also other entities
     * pushing (chickens, cows, townsguhs). That push was undone again the next tick: the guh, and the camera on it, shook.
     */
    static void naTick(LocalPlayer p) {
        if (gezet != null && wie == p) {
            if (gezet.distanceToSqr(p.position()) > 1e-10) {
                p.setPos(gezet.x, gezet.y, gezet.z);
            }
            p.setDeltaMovement(Vec3.ZERO);
            p.setOnGround(true);
        }
    }

    private static void draai(LocalPlayer p, float doel, float max) {
        float nu = p.getYRot();
        float stap = Mth.clamp(Mth.wrapDegrees(doel - nu), -max, max);
        p.setYRot(nu + stap);
        p.setYHeadRot(nu + stap);
    }

    /** Is your guh walking right now (for the ui, e.g. a minimap flag)? */
    public static boolean loopt() {
        return bezig || !RIJ.isEmpty();
    }

    /** The tile you clicked to walk to, until you are there (null: none). */
    @Nullable
    public static BlockPos doel() {
        return doelTile;
    }
}
