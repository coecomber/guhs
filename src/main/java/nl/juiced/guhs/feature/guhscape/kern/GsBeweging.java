package nl.juiced.guhs.feature.guhscape.kern;

import java.util.List;
import java.util.Objects;
import java.util.function.Predicate;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.phys.Vec3;

/**
 * Walking on the tile grid, one game tick at a time: 1 tile per tick, 2 when running. The server keeps the logical tile
 * ({@link GsLoper#tile}); the client gets the tiles of this tick ({@link GsPayloads.Stap}) and walks them smoothly in 0.6 s.
 */
public final class GsBeweging {
    public enum Uitkomst {
        /** On a goal tile (maybe after walking this tick). */
        AANGEKOMEN,
        /** Walked this tick, not there yet. */
        ONDERWEG,
        /** No way closer: the goal can't be reached from here. */
        VAST
    }

    /** (golf 4, bazenB) Players that may not take a step now (frozen by a boss); attacking what is in reach still works. */
    public static final java.util.List<Predicate<ServerPlayer>> VAST = new java.util.concurrent.CopyOnWriteArrayList<>();

    private GsBeweging() {
    }

    /**
     * One game tick of walking toward the first tile that is a goal ({@code richting}: where the goal lies, for the search and the
     * "closest tile" fallback). {@code sleutel}: what the path is for; a different key (a target that moved) plans again.
     */
    public static Uitkomst naar(ServerPlayer p, Predicate<BlockPos> doel, BlockPos richting, Object sleutel) {
        GsLoper l = GsTick.loper(p);
        BlockGetter level = p.level();
        if (doel.test(l.tile)) {
            if (!l.pad.isEmpty()) {
                l.pad.clear();
                l.padKlaar = true;
            }
            return Uitkomst.AANGEKOMEN;
        }
        if (!VAST.isEmpty() && VAST.stream().anyMatch(f -> f.test(p))) {
            return Uitkomst.ONDERWEG;   // (golf 4: frozen, no step this tick)
        }
        if (!Objects.equals(sleutel, l.padSleutel) || l.pad.isEmpty()) {
            List<BlockPos> pad = GsPad.zoek(level, l.tile, doel, richting);
            l.pad.clear();
            l.padSleutel = sleutel;
            l.padZienNieuw = true;
            l.padVast = pad == null || pad.isEmpty() || !doel.test(pad.get(pad.size() - 1));
            if (pad == null || pad.isEmpty()) {
                return Uitkomst.VAST;
            }
            l.pad.addAll(pad);
        }
        int stappen = GsSpelerData.van(p).rennen ? 2 : 1;
        for (int i = 0; i < stappen && !l.pad.isEmpty(); i++) {
            BlockPos volgende = l.pad.remove(0);
            if (GsPad.afstand(volgende, l.tile) != 1 || !volgende.equals(GsPad.stap(level, l.tile, volgende.getX() - l.tile.getX(), volgende.getZ() - l.tile.getZ()))) {
                l.pad.clear();   // (the world changed under the path: plan again next tick)
                l.padSleutel = null;
                break;
            }
            l.tile = volgende;
            l.stappen.add(stand(level, volgende));
            if (doel.test(volgende)) {
                l.pad.clear();
                break;
            }
        }
        if (l.pad.isEmpty()) {
            l.padKlaar = true;
        }
        if (doel.test(l.tile)) {
            return Uitkomst.AANGEKOMEN;
        }
        return Uitkomst.ONDERWEG;
    }

    /** Walk to exactly this tile (column x, z). */
    public static Uitkomst naarTile(ServerPlayer p, BlockPos tile) {
        return naar(p, t -> t.getX() == tile.getX() && t.getZ() == tile.getZ() && Math.abs(t.getY() - tile.getY()) <= 2, tile, tile);
    }

    /** Stop walking (the path is dropped; the guh finishes the step it is on). */
    public static void stop(ServerPlayer p) {
        GsLoper l = GsTick.loper(p);
        if (!l.pad.isEmpty()) {
            l.pad.clear();
            l.padKlaar = true;
        }
        l.padSleutel = null;
    }

    /** Where the feet are on this tile (the middle of the block, on top of the floor). */
    public static Vec3 stand(BlockGetter level, BlockPos tile) {
        return new Vec3(tile.getX() + 0.5, GsPad.standY(level, tile), tile.getZ() + 0.5);
    }

    /**
     * (golf 3, skills-dorp) A scripted move this game tick: the logical tile becomes {@code tile} and the guh (client and server) goes
     * smoothly through {@code punten} in this tick (agility obstacles, being chased off). Any path is dropped.
     */
    public static void beweegLangs(ServerPlayer p, BlockPos tile, List<Vec3> punten) {
        GsLoper l = GsTick.loper(p);
        l.pad.clear();
        l.padSleutel = null;
        l.tile = tile.immutable();
        l.stappen.addAll(punten);
        l.padKlaar = true;
    }

    /** Teleported (entry, fainting): the logical tile jumps along and the client jumps too. */
    public static void zet(ServerPlayer p, BlockPos tile) {
        GsLoper l = GsTick.loper(p);
        l.tile = tile.immutable();
        l.pad.clear();
        l.padSleutel = null;
        l.stappen.clear();
        l.stappen.add(stand(p.level(), tile));
        l.reset = true;
        l.stopSchuif();
    }
}
