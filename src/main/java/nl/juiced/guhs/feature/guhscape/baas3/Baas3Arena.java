package nl.juiced.guhs.feature.guhscape.baas3;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import nl.juiced.guhs.feature.guhscape.baas.WereldVak;

/**
 * The shape of a practice arena (golf 4, until the real places come from {@code plekken.csv}): everything relative to {@code o}
 * (x: the middle; y: the floor block; z: the south wall of the entrance), so the game tests build the same room next to them.
 * <pre>
 *   z  0 .. 4             the entrance (x -2..2), where you start and where a fainted guh wakes up
 *   z  5                  the opening in the wall (x -1..1)
 *   z  6 .. 5 + lengte    the boss room (x -halfB..halfB), flat: feet o.y + 1; obstakels are blocked tiles (troughs, pillars)
 * </pre>
 * No roof (the camera looks from above). Everything is walkable without a step up (flat), so the half-step rule holds by itself.
 * <p>
 * {@code wereld} (golf 4 samenvoeg): a boss in the real world: then the room is the csv rectangle ({@link WereldVak}), and
 * entrance, opening and middle are the boss's own place.
 */
public record Baas3Arena(String id, BlockPos o, int halfB, int lengte, List<int[]> obstakels, @Nullable WereldVak wereld) {
    public static final int KAMER_Z = 6;

    public Baas3Arena(String id, BlockPos o, int halfB, int lengte, List<int[]> obstakels) {
        this(id, o, halfB, lengte, obstakels, null);
    }

    /** A boss in the world (golf 4 samenvoeg): the csv rectangle is the room. */
    public static Baas3Arena wereld(String id, WereldVak v) {
        return new Baas3Arena(id, v.plek.below(), 0, 0, List.of(), v);
    }

    public int voetY() {
        return wereld != null ? wereld.voetY() : o.getY() + 1;
    }

    /** A tile (feet) relative to the origin. */
    public BlockPos tegel(int dx, int dz) {
        return new BlockPos(o.getX() + dx, voetY(), o.getZ() + dz);
    }

    public BlockPos ingang() {
        if (wereld != null) {
            return wereld.start();
        }
        return tegel(0, 2);
    }

    /** The opening into the room (the "kamer" test helper stands just inside it). */
    public BlockPos poort() {
        if (wereld != null) {
            return wereld.start();
        }
        return tegel(0, KAMER_Z);
    }

    public int zMax() {
        return KAMER_Z + lengte - 1;
    }

    /** The middle of the room (where the boss sleeps). */
    public BlockPos midden() {
        if (wereld != null) {
            return wereld.start();
        }
        return tegel(0, KAMER_Z + lengte / 2);
    }

    public boolean obstakel(int dx, int dz) {
        for (int[] b : obstakels) {
            if (b[0] == dx && b[1] == dz) {
                return true;
            }
        }
        return false;
    }

    /** In the room (the fight is on while somebody is). */
    public boolean binnen(BlockPos t) {
        if (wereld != null) {
            return wereld.binnen(t);
        }
        int dx = t.getX() - o.getX(), dz = t.getZ() - o.getZ();
        return Math.abs(dx) <= halfB && dz >= KAMER_Z && dz <= zMax() && Math.abs(t.getY() - voetY()) <= 2;
    }

    /** A walkable floor tile of the room. */
    public boolean vloer(BlockPos t) {
        if (wereld != null) {
            return wereld.vloer(t);
        }
        int dx = t.getX() - o.getX(), dz = t.getZ() - o.getZ();
        return binnen(t) && Math.abs(t.getY() - voetY()) <= 1 && !obstakel(dx, dz);
    }

    /** Anywhere in the arena (entrance included, with its walls). */
    public boolean inArena(BlockPos p) {
        if (wereld != null) {
            return wereld.inArena(p);
        }
        int dx = p.getX() - o.getX(), dz = p.getZ() - o.getZ();
        return Math.abs(dx) <= halfB + 2 && dz >= -2 && dz <= zMax() + 2 && p.getY() >= o.getY() - 4 && p.getY() <= o.getY() + 12;
    }

    public List<BlockPos> vloerTegels() {
        if (wereld != null) {
            return wereld.vloerTegels();
        }
        List<BlockPos> l = new ArrayList<>();
        for (int dx = -halfB; dx <= halfB; dx++) {
            for (int dz = KAMER_Z; dz <= zMax(); dz++) {
                if (!obstakel(dx, dz)) {
                    l.add(tegel(dx, dz));
                }
            }
        }
        return l;
    }

    /** Can a body of {@code n} x {@code n} stand with its anchor on {@code m} (every tile floor)? See {@link GsBaas3#laag}. */
    public boolean past(BlockPos m, int n) {
        int lo = n / 2;
        for (int x = 0; x < n; x++) {
            for (int z = 0; z < n; z++) {
                if (!vloer(new BlockPos(m.getX() - lo + x, m.getY(), m.getZ() - lo + z))) {
                    return false;
                }
            }
        }
        return true;
    }
}
