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
            if ((pad == null || pad.isEmpty()) && herstelTile(p, l)) {
                pad = GsPad.zoek(level, l.tile, doel, richting);   // (golf 5, tp: the logical tile was not a floor; again from the real one)
            }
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

    /**
     * Teleported (entry, fainting): the logical tile jumps along and the client jumps too. (golf 5, tp) The server's player is put
     * on the tile as well when it is not there yet (callers that only called this, e.g. an obstacle stopped halfway, left the
     * server's player behind: clicks were then measured from the old spot).
     */
    public static void zet(ServerPlayer p, BlockPos tile) {
        GsLoper l = GsTick.loper(p);
        Vec3 pos = stand(p.level(), tile);
        l.tile = tile.immutable();
        l.pad.clear();
        l.padSleutel = null;
        l.stappen.clear();
        l.stappen.add(pos);
        l.reset = true;
        l.stopSchuif();
        if (!p.isPassenger() && pos.distanceToSqr(p.position()) > 1e-4) {
            p.teleportTo(pos.x, pos.y, pos.z);
        }
        l.bekend = p.position();
    }

    /**
     * (golf 5, tp) Is the step from {@code van} to {@code naar} a jump that our own walk did not make? More than one block sideways
     * or more than 1.25 up/down within one server tick (the walk does at most 1/6 block per server tick).
     */
    static boolean isSprong(Vec3 van, Vec3 naar) {
        double dx = naar.x - van.x, dz = naar.z - van.z;
        return dx * dx + dz * dz > 1.0 || Math.abs(naar.y - van.y) > 1.25;
    }

    /**
     * (golf 5, tp) The player was moved by something outside the tile walk (vanilla {@code /tp}, another mod): the same as one of our
     * own teleports. Whatever they were doing stops, the world package there is put down, the logical tile becomes the floor under
     * (or nearest above/below) the new spot, server and client jump there at once. Before, the logical tile stayed on the old spot:
     * every click planned from there (unreachable, or 64+ tiles away) and the server's smooth walk dragged the player back, so the
     * guh could not walk any more after a {@code /tp}.
     */
    public static void naSprong(ServerPlayer p) {
        Vec3 pos = p.position();
        BlockPos b = BlockPos.containing(pos.x, pos.y + 0.01, pos.z);
        if (p.level() instanceof net.minecraft.server.level.ServerLevel sl) {
            nl.juiced.guhs.feature.guhscape.wereld.lader.GsWereldLader.nu(sl, b);   // (a far /tp: the cells there stand now)
        }
        GsTick.stop(p);
        nl.juiced.guhs.feature.guhscape.skill.dorp.DorpBezig.vrij(p);   // (a /tp off an obstacle: not busy any more)
        BlockPos tile = GsPad.grondRuim(p.level(), b.getX(), b.getY(), b.getZ());
        zet(p, tile != null ? tile : b);   // (no floor at all: stay; the walk looks again, see herstelTile)
        GsTick.verstuur(p);   // (the client hears the jump now, not at the next game tick)
    }

    /**
     * (golf 5, tp) The logical tile is no floor (a {@code /tp} into the air, or into a cell that was not put down yet): take the
     * floor under / nearest to where the player really is. True when the tile changed.
     */
    static boolean herstelTile(ServerPlayer p, GsLoper l) {
        BlockGetter level = p.level();
        if (GsPad.staanbaar(level, l.tile)) {
            return false;
        }
        BlockPos b = BlockPos.containing(p.getX(), p.getY() + 0.01, p.getZ());
        BlockPos g = GsPad.grondRuim(level, b.getX(), b.getY(), b.getZ());
        if (g == null || g.equals(l.tile)) {
            return false;
        }
        l.tile = g;
        return true;
    }
}
