package nl.juiced.guhs.feature.guhscape.wereld.lader;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

/**
 * One line of {@code plekken.csv} (Guhscape map/AANLEVERSPEC.md): {@code soort,id,x,y,z,extra}. {@code y} is the block the thing or
 * the player stands ON (the grass is y 63), so the feet / the object itself are at {@link #voet()} (y + 1).
 *
 * @param soort respawn, npc, boom, rots, visplek, station, altaar, kraam, kist, moestuin, parcours, bank, winkel, monster, baas,
 *              ingang, uitgang, klimmen, boot (lower case)
 * @param id    the kind (boom/rots/visplek/station/monster/baas) or the unique name (npc, ingang, ...)
 * @param extra the last column as it is (may be empty): facing, group, {@code aantal;straal}, arena {@code x1;z1;x2;z2}, target id
 */
public record GsPlek(String soort, String id, int x, int y, int z, String extra) {
    /** The block the thing stands on. */
    public BlockPos grond() {
        return new BlockPos(x, y, z);
    }

    /** The feet tile / the object's own block: one above {@link #grond()}. */
    public BlockPos voet() {
        return new BlockPos(x, y + 1, z);
    }

    /** The parts of {@code extra} split on {@code ;} (trimmed; empty extra = no parts). */
    public String[] delen() {
        String e = extra.trim();
        if (e.isEmpty()) {
            return new String[0];
        }
        String[] d = e.split(";");
        for (int i = 0; i < d.length; i++) {
            d[i] = d[i].trim();
        }
        return d;
    }

    /** The n-th part of extra as a number, or {@code anders}. */
    public int getal(int n, int anders) {
        String[] d = delen();
        if (n >= d.length) {
            return anders;
        }
        try {
            return Integer.parseInt(d[n]);
        } catch (NumberFormatException e) {
            return anders;
        }
    }

    /** extra as a facing: n / o / z / w (also north/east/south/west), else null. */
    @Nullable
    public Direction kant() {
        String e = extra.trim().toLowerCase();
        return switch (e) {
            case "n", "noord", "north" -> Direction.NORTH;
            case "o", "oost", "e", "east" -> Direction.EAST;
            case "z", "zuid", "s", "south" -> Direction.SOUTH;
            case "w", "west" -> Direction.WEST;
            default -> null;
        };
    }

    /** The facing as a Minecraft yaw (south 0, west 90, north 180, east 270), or {@code anders}. */
    public float yaw(float anders) {
        Direction d = kant();
        return d == null ? anders : d.toYRot();
    }

    /** A baas's arena {@code x1;z1;x2;z2} as {min x, min z, max x, max z}, or null. */
    @Nullable
    public int[] arena() {
        String[] d = delen();
        if (d.length < 4) {
            return null;
        }
        try {
            int x1 = Integer.parseInt(d[0]), z1 = Integer.parseInt(d[1]), x2 = Integer.parseInt(d[2]), z2 = Integer.parseInt(d[3]);
            return new int[] {Math.min(x1, x2), Math.min(z1, z2), Math.max(x1, x2), Math.max(z1, z2)};
        } catch (NumberFormatException e) {
            return null;
        }
    }

    @Override
    public String toString() {
        return soort + "," + id + "@" + x + "," + y + "," + z + (extra.isEmpty() ? "" : " (" + extra + ")");
    }
}
