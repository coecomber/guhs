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
 * walks them at a steady pace (one tile in 12 client ticks, two when running), always facing where it goes, and faces its target
 * (a tree, a chicken) when it stands still. The game's own interpolation between client ticks does the rest. When it falls behind
 * (lag) it walks a bit faster until it caught up.
 */
public final class GsLoopClient {
    private record Stuk(Vec3 naar, int duur) {
    }

    private static final Deque<Stuk> RIJ = new ArrayDeque<>();
    @Nullable
    private static Vec3 van, naar, kijk;
    private static int duur;
    private static double t;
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
            if (!s.punten().isEmpty()) {
                Vec3 q = s.punten().get(s.punten().size() - 1);
                naar = q;
                p.setPos(q.x, q.y, q.z);
                gezet = q;
                p.xo = p.xOld = q.x;
                p.yo = p.yOld = q.y;
                p.zo = p.zOld = q.z;
            }
        } else {
            int n = s.punten().size();
            int d = n >= 2 ? GsTick.SERVER_TICKS / 2 : GsTick.SERVER_TICKS;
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
        if (!bezig && !RIJ.isEmpty()) {
            Stuk s = RIJ.pollFirst();
            van = naar;
            naar = s.naar;
            duur = Math.max(1, s.duur);
            t = 0;
            bezig = true;
        }
        Vec3 pos;
        if (bezig) {
            // a steady pace that never runs dry: a hair slower while the next tile is not in yet, a hair faster when it is,
            // double when behind (lag); what is left of a finished tile carries over into the next one (no stop between tiles)
            t += RIJ.isEmpty() ? (einde ? 1.0 : 0.92) : RIJ.size() >= 2 ? 2.0 : 1.08;
            while (bezig && t >= duur) {
                t -= duur;
                if (!RIJ.isEmpty()) {
                    Stuk s = RIJ.pollFirst();
                    van = naar;
                    naar = s.naar;
                    duur = Math.max(1, s.duur);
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
