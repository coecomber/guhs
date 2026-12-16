package nl.juiced.guhs.feature.guhscape.kern;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.guhscape.actie.GsActie;

/**
 * The live (not saved) game state of one player in Guhscape: the action queue, the tile the server says they are on, the path
 * they follow, the combat timer and what the client still has to hear this tick.
 */
public final class GsLoper {
    /** The queue; the first one is busy. */
    public final Deque<GsActie> rij = new ArrayDeque<>();
    /** The logical tile (feet block). The client walks smoothly behind it. */
    public BlockPos tile;
    /** The path still to walk (next tile first) and what it was computed for. */
    final List<BlockPos> pad = new ArrayList<>();
    @Nullable
    Object padSleutel;
    /** The game tick from which the player may attack again. */
    public long aanvalKlaar;
    /** The game tick the current skilling action started (for its swing rhythm). */
    public long actieBegin = -1;
    /** The earliest game tick of the next skilling roll (NOT reset by clicking again: MECHANIEK.md 4.4). */
    public long rolTimer;
    /** For the client this tick: the tiles walked, what to face. */
    final List<Vec3> stappen = new ArrayList<>();
    @Nullable
    Vec3 kijk;
    boolean kijkNieuw, reset, padKlaar;
    /** For {@code /guhs guhscape pad zien}: a new path was planned / how long the last one sent was / the goal can't be reached. */
    boolean padZienNieuw, padVast;
    int padZienVorig;
    /**
     * (golf 5, tp) Where the server's player stood after the last server tick (our own walk / jump put it there). Anything else that
     * moves the player (vanilla {@code /tp}) shows up as a difference: {@code GsTick.sprongen} then puts the walking state on the new
     * spot (null: not measured yet).
     */
    @Nullable
    Vec3 bekend;
    /** The last status sent (hp, max, run) to send only changes. */
    int laatsteHp = Integer.MIN_VALUE, laatsteMax, laatsteRen = -1;

    /** The server's own smooth walk along the tiles (see {@code GsTick.schuif}): queued points, the current stretch. */
    private final Deque<Vec3> sRij = new ArrayDeque<>();
    private final Deque<Integer> sDuur = new ArrayDeque<>();
    @Nullable
    private Vec3 sVan, sNaar;
    private int sT, sLengte;

    /** After a game tick: the tiles walked in it go into the server's smooth walk (a jump clears it). */
    void speelAf(Vec3 nu) {
        if (reset) {
            stopSchuif();
            return;
        }
        int n = stappen.size();
        for (Vec3 q : stappen) {
            sRij.addLast(q);
            sDuur.addLast(Math.max(1, GsTick.SERVER_TICKS / n));
        }
        if (sNaar == null && !sRij.isEmpty()) {
            sNaar = nu;
        }
    }

    /** A jump (teleport): the server's smooth walk stops at once. */
    void stopSchuif() {
        sRij.clear();
        sDuur.clear();
        sVan = sNaar = null;
        sT = 0;
    }

    /** One server tick of the server's smooth walk: where the player is now (null: standing, nothing to do). */
    @Nullable
    Vec3 schuif() {
        if (sNaar == null) {
            return null;
        }
        if (sVan == null || sT >= sLengte) {
            if (sVan != null) {
                sT -= sLengte;
            }
            if (sRij.isEmpty()) {
                Vec3 eind = sNaar;
                sVan = sNaar = null;
                sT = 0;
                return eind;
            }
            sVan = sNaar;
            sNaar = sRij.pollFirst();
            sLengte = sDuur.pollFirst();
        }
        sT++;
        return sVan.lerp(sNaar, Math.min(1.0, sT / (double) sLengte));
    }

    GsLoper(BlockPos tile) {
        this.tile = tile.immutable();
    }

    /** Look at this point (a tree, a chicken) until something else is looked at. */
    public void kijkNaar(@Nullable Vec3 punt) {
        if (punt == null ? kijk != null : !punt.equals(kijk)) {
            kijk = punt;
            kijkNieuw = true;
        }
    }

    public boolean loopt() {
        return !pad.isEmpty();
    }
}
