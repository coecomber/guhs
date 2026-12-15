package nl.juiced.guhs.feature.guhscape.riool;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.BlockPos;

/**
 * The shape of Het Riool onder Tikkerdam around its origin {@code o} (x, z: the middle of the entrance's north wall; y: the floor
 * block of the upper part). Everything is relative, so the game tests build the same room next to their test.
 * <pre>
 *   z  -1 .. 6   De Putkamer (entrance, 7 x 7), feet o.y + 1, the ladder up to the manhole in the north wall
 *   z   7 .. 26  Lange Gang (5 wide) with the sewer stream in the middle (slab bridges), rioolratten
 *   z  27        half step down (a slab), z 28 one block lower: feet o.y
 *   z  28 .. 36  Lage Gang, rioolratten
 *   z  37        the wall with the grated gate (x -2..2)
 *   z  38 .. 54  Het Bezinkbassin: the throne room, 15 x 17 walkable (x -7..7), gutters x +-8, pillars, the throne at z 55
 * </pre>
 */
public record RioolKamer(BlockPos o) {
    public static final int X_MIN = -7, X_MAX = 7, Z_MIN = 38, Z_MAX = 54;
    public static final int[][] PILAREN = {{-5, 41}, {5, 41}, {-5, 51}, {5, 51}};
    /** Where the swarm comes out (tiles next to the wall grates). */
    public static final int[][] ROOSTERS = {{-7, 40}, {7, 40}, {-7, 46}, {7, 46}, {-7, 52}, {7, 52}, {-3, 54}, {3, 54}, {-4, 38}, {4, 38}};

    /** Feet height in the throne room (its floor is o.y - 1). */
    public int voetY() {
        return o.getY();
    }

    /** A tile of the throne room (feet). */
    public BlockPos tegel(int dx, int dz) {
        return new BlockPos(o.getX() + dx, o.getY(), o.getZ() + dz);
    }

    /** The king's middle tile at the start (his 3 x 3 lies around it). */
    public BlockPos midden() {
        return tegel(0, 47);
    }

    /** The entrance tile (start, and where a fainted guh wakes up). */
    public BlockPos ingang() {
        return new BlockPos(o.getX(), o.getY() + 1, o.getZ() + 2);
    }

    /** The tile just inside the gate (the "kamer" test command). */
    public BlockPos poort() {
        return tegel(0, 36);
    }

    public static boolean pilaar(int dx, int dz) {
        for (int[] p : PILAREN) {
            if (p[0] == dx && p[1] == dz) {
                return true;
            }
        }
        return false;
    }

    /** Is this tile on the throne room floor (walkable, not a pillar)? */
    public boolean vloer(BlockPos t) {
        int dx = t.getX() - o.getX(), dz = t.getZ() - o.getZ();
        return dx >= X_MIN && dx <= X_MAX && dz >= Z_MIN && dz <= Z_MAX && Math.abs(t.getY() - voetY()) <= 1 && !pilaar(dx, dz);
    }

    /** Is this tile in the throne room (the fight is on while somebody is)? */
    public boolean binnen(BlockPos t) {
        int dx = t.getX() - o.getX(), dz = t.getZ() - o.getZ();
        return dx >= X_MIN - 1 && dx <= X_MAX + 1 && dz >= Z_MIN && dz <= Z_MAX + 1 && Math.abs(t.getY() - voetY()) <= 2;
    }

    /** Is this position anywhere in the riool (entrance, corridors, throne room)? */
    public boolean inRiool(BlockPos p) {
        int dx = p.getX() - o.getX(), dz = p.getZ() - o.getZ();
        return dx >= -10 && dx <= 10 && dz >= -2 && dz <= 58 && p.getY() >= o.getY() - 4 && p.getY() <= o.getY() + 10;
    }

    /** Every floor tile of the throne room. */
    public List<BlockPos> vloerTegels() {
        List<BlockPos> l = new ArrayList<>();
        for (int dx = X_MIN; dx <= X_MAX; dx++) {
            for (int dz = Z_MIN; dz <= Z_MAX; dz++) {
                if (!pilaar(dx, dz)) {
                    l.add(tegel(dx, dz));
                }
            }
        }
        return l;
    }

    /** Can the king's 3 x 3 stand with its middle here (all nine tiles floor)? */
    public boolean koningPast(BlockPos m) {
        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
                if (!vloer(m.offset(x, 0, z))) {
                    return false;
                }
            }
        }
        return true;
    }
}
