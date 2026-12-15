package nl.juiced.guhs.feature.guhscape.gebied;

import net.minecraft.core.BlockPos;

/**
 * A named zone of Oud-Guhland (common code): a rectangle of tiles (block x/z in {@code guhs:guhscape}, both ends included) on the
 * floors y0..y1. A {@link Soort#GEBIED} is a whole region ("Knabbelstede"), a {@link Soort#PLEK} a spot inside one ("Kippenhof").
 * Where zones of one kind overlap, the highest {@code prioriteit} wins, then the smallest.
 *
 * @param id          unique (adding a zone with the same id replaces it)
 * @param naamSleutel the translation key of its name
 */
public record GsZone(String id, Soort soort, String naamSleutel, int x0, int z0, int x1, int z1, int y0, int y1, int prioriteit) {
    public enum Soort {
        GEBIED, PLEK
    }

    public GsZone {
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

    /** All floors. */
    public GsZone(String id, Soort soort, String naamSleutel, int x0, int z0, int x1, int z1, int prioriteit) {
        this(id, soort, naamSleutel, x0, z0, x1, z1, -64, 320, prioriteit);
    }

    public boolean bevat(BlockPos p) {
        return p.getX() >= x0 && p.getX() <= x1 && p.getZ() >= z0 && p.getZ() <= z1 && p.getY() >= y0 && p.getY() <= y1;
    }

    public long oppervlak() {
        return (long) (x1 - x0 + 1) * (z1 - z0 + 1);
    }
}
