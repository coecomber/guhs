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
    /** The last status sent (hp, max, run) to send only changes. */
    int laatsteHp = Integer.MIN_VALUE, laatsteMax, laatsteRen = -1;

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
