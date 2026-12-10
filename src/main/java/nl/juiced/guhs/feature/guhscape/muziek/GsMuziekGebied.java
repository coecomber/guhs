package nl.juiced.guhs.feature.guhscape.muziek;

import net.minecraft.core.BlockPos;

/**
 * A music area (MECHANIEK 15): a rectangle of tiles (block x/z, both ends included) in {@code guhs:guhscape}, on the floors
 * y0..y1 (both included), with its track. Where areas overlap, the highest {@code prioriteit} wins (a building inside a town, a
 * dungeon under it); on a tie the smaller area wins.
 *
 * @param id a unique name (adding an area with the same id replaces it)
 */
public record GsMuziekGebied(String id, GsMuziekNummer nummer, int x0, int z0, int x1, int z1, int y0, int y1, int prioriteit) {
    public GsMuziekGebied {
        if (x1 < x0) {
            int t = x0;
            x0 = x1;
            x1 = t;
        }
        if (z1 < z0) {
            int t = z0;
            z0 = z1;
            z1 = t;
        }
        if (y1 < y0) {
            int t = y0;
            y0 = y1;
            y1 = t;
        }
    }

    /** All floors, priority 0. */
    public GsMuziekGebied(String id, GsMuziekNummer nummer, int x0, int z0, int x1, int z1) {
        this(id, nummer, x0, z0, x1, z1, -64, 320, 0);
    }

    public boolean bevat(BlockPos p) {
        return p.getX() >= x0 && p.getX() <= x1 && p.getZ() >= z0 && p.getZ() <= z1 && p.getY() >= y0 && p.getY() <= y1;
    }

    long oppervlak() {
        return (long) (x1 - x0 + 1) * (z1 - z0 + 1);
    }
}
