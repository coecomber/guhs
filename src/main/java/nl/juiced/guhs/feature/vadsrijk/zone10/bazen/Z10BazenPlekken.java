package nl.juiced.guhs.feature.vadsrijk.zone10.bazen;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.zone10.wereld.Z10WereldPlekken;

/**
 * Where the zone-10 bosses fight, by ANCHOR (the hall slices put the anchors on their floors; the numbers here are only the fallback when a
 * build has none): De Grote Boorworm in De Put of Dieptal ({@code zone10_put}), De Kristalreus in his bed in the Kathedraal
 * ({@code zone10_reuzenbed}), Het Bergeshart on the platform at the end of the heart bridge ({@code zone10_hartplatform}). The objects of a
 * fight (three support beams, the candy crates, three singing crystals, three pipes, four warm spots) stand round those anchors at fixed
 * angles and distances.
 */
public final class Z10BazenPlekken {
    public static final BlockPos PUT = plek("zone10_put", new BlockPos(5150, 34, -2925));
    public static final BlockPos REUZENBED = plek("zone10_reuzenbed", new BlockPos(4950, 70, -3200));
    public static final BlockPos HARTPLATFORM = plek("zone10_hartplatform", new BlockPos(5091, 72, -3255));
    public static final int PUT_STRAAL = 18, BED_STRAAL = 16, HART_STRAAL = 14;
    /** Who comes this near the worm's mound wakes him (walking along the edge of De Put does not). */
    public static final double PUT_WEK = 9;

    private Z10BazenPlekken() {
    }

    private static BlockPos plek(String id, BlockPos reserve) {
        BlockPos b = Z10WereldPlekken.plek(id);
        return b == null ? reserve : b;
    }

    /** A point round a centre: angle in degrees (0 = east, 90 = south), distance. */
    public static Vec3 rond(BlockPos c, double hoek, double afstand) {
        double a = Math.toRadians(hoek);
        return new Vec3(c.getX() + 0.5 + Math.cos(a) * afstand, c.getY(), c.getZ() + 0.5 + Math.sin(a) * afstand);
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
