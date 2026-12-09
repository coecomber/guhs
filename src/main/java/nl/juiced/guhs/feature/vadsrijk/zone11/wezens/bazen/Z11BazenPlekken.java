package nl.juiced.guhs.feature.vadsrijk.zone11.wezens.bazen;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.zone11.wereld.Z11WereldPlekken;

/**
 * Where the zone-11 field bosses fight, by PLACE ID (the land slices put the places on their floors; the numbers here are only the fallback when
 * a build has none): De Uitgeholde Kudde on the meadow of land I ({@code zone11_kudde}), De Grote Pomp at the great nodding pump of land II
 * ({@code zone11_grote_pomp}), De Stempelkolos in the stamp hall of the Stempelpaleis ({@code zone11_stempelkolos}), De Vingerwacht on its
 * terrace in land IV ({@code zone11_vingerwacht}). The objects of a fight (the shepherd's bell at the fence, four taps, three ink pads, three
 * desks, five plinths) stand round those places at fixed angles and distances.
 */
public final class Z11BazenPlekken {
    public static final BlockPos KUDDE = plek("zone11_kudde", new BlockPos(6150, 92, -2930));
    public static final BlockPos POMP = plek("zone11_grote_pomp", new BlockPos(5985, 100, -3335));
    public static final BlockPos KOLOS = plek("zone11_stempelkolos", new BlockPos(6015, 115, -3634));
    public static final BlockPos VINGERWACHT = plek("zone11_vingerwacht", new BlockPos(6215, 135, -3455));
    public static final int KUDDE_STRAAL = 68, POMP_STRAAL = 20, KOLOS_STRAAL = 18, VINGER_STRAAL = 18;
    /** The fence of the meadow where Herderin Bel's bell hangs (land1), or null. */
    public static final BlockPos KUDDE_HEK = Z11WereldPlekken.plek("zone11_kudde_hek");

    private Z11BazenPlekken() {
    }

    private static BlockPos plek(String id, BlockPos reserve) {
        BlockPos b = Z11WereldPlekken.plek(id);
        return b == null ? reserve : b;
    }

    /** A point round a centre: angle in degrees (0 = east, 90 = south), distance. */
    public static Vec3 rond(BlockPos c, double hoek, double afstand) {
        double a = Math.toRadians(hoek);
        return new Vec3(c.getX() + 0.5 + Math.cos(a) * afstand, c.getY(), c.getZ() + 0.5 + Math.sin(a) * afstand);
    }

    public static Vec3 rond(Vec3 c, double hoek, double afstand) {
        double a = Math.toRadians(hoek);
        return new Vec3(c.x + Math.cos(a) * afstand, c.y, c.z + Math.sin(a) * afstand);
    }

    /** The floor at this column, a few blocks up or down. */
    public static Vec3 opVloer(ServerLevel sl, Vec3 v) {
        for (int dy = 4; dy >= -6; dy--) {
            BlockPos b = BlockPos.containing(v.x, v.y + dy, v.z);
            if (!sl.getBlockState(b.below()).getCollisionShape(sl, b.below()).isEmpty() && sl.getBlockState(b).getCollisionShape(sl, b).isEmpty()) {
                return new Vec3(v.x, b.getY(), v.z);
            }
        }
        return v;
    }
}
