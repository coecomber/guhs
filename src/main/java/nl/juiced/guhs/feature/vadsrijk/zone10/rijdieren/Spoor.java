package nl.juiced.guhs.feature.vadsrijk.zone10.rijdieren;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.BaseRailBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.RailShape;
import net.minecraft.world.phys.Vec3;

/**
 * Zone 10, slice rijden: the Mijnlorre on rails ({@code RijdierSoort.Eigenschap.SPOOR}; SPELEN10 7, BESLOTEN S3: "rails als weg; op een rail rijdt
 * hij vanzelf door"). Pure functions on the blocks (the riding client and the server both call them; the tests too): any vanilla or modded rail
 * ({@link BaseRailBlock}), straight, sloped or curved. The mount aims at the middle of the next block along the track, so it stays on the rail
 * and takes a curve by itself; at the end of the track it simply rolls off (and you steer again).
 */
public final class Spoor {
    /** Where the mount aims: so many blocks from the middle of its rail block toward the way out (1 = the middle of the next block). */
    public static final double DOEL = 1.0;

    private Spoor() {
    }

    /** The rail block a mount standing at pos is on: the one at its feet, or one lower (stepping down a slope); null = none. */
    @Nullable
    public static BlockPos rail(BlockGetter l, Vec3 pos) {
        BlockPos b = BlockPos.containing(pos.x, pos.y + 0.1, pos.z);
        if (BaseRailBlock.isRail(l.getBlockState(b))) {
            return b;
        }
        b = b.below();
        return BaseRailBlock.isRail(l.getBlockState(b)) ? b : null;
    }

    public static boolean opRail(BlockGetter l, Vec3 pos) {
        return rail(l, pos) != null;
    }

    /** The shape of the rail at b (null = no rail there). */
    @Nullable
    public static RailShape vorm(BlockGetter l, BlockPos b) {
        BlockState s = l.getBlockState(b);
        if (s.getBlock() instanceof BaseRailBlock r && s.hasProperty(r.getShapeProperty())) {
            return s.getValue(r.getShapeProperty());
        }
        return null;
    }

    /** The two ways out of a rail block (horizontal steps {dx, dz}); a slope goes out at its low and its high side. */
    public static int[][] uitgangen(RailShape s) {
        return switch (s) {
            case NORTH_SOUTH, ASCENDING_NORTH, ASCENDING_SOUTH -> new int[][] {{0, -1}, {0, 1}};
            case EAST_WEST, ASCENDING_EAST, ASCENDING_WEST -> new int[][] {{1, 0}, {-1, 0}};
            case SOUTH_EAST -> new int[][] {{0, 1}, {1, 0}};
            case SOUTH_WEST -> new int[][] {{0, 1}, {-1, 0}};
            case NORTH_WEST -> new int[][] {{0, -1}, {-1, 0}};
            case NORTH_EAST -> new int[][] {{0, -1}, {1, 0}};
        };
    }

    /**
     * One step along the track for a mount at pos that drives roughly {@code richting} (horizontal): the way out of this rail block that goes
     * most along that direction (never back where it came from), and the unit direction from pos to the point {@link #DOEL} past the
     * middle of this block that way (the middle of the next block). Null = not on a rail.
     */
    @Nullable
    public static Vec3 volg(BlockGetter l, Vec3 pos, Vec3 richting) {
        BlockPos b = rail(l, pos);
        RailShape s = b == null ? null : vorm(l, b);
        if (s == null) {
            return null;
        }
        int[] uit = null;
        double best = -2;
        for (int[] u : uitgangen(s)) {
            double d = u[0] * richting.x + u[1] * richting.z;
            if (d > best) {
                best = d;
                uit = u;
            }
        }
        double mx = b.getX() + 0.5, mz = b.getZ() + 0.5;
        double dx = mx + uit[0] * DOEL - pos.x, dz = mz + uit[1] * DOEL - pos.z;
        // (straight on: the point in line with the rail; in a curve the corner is cut a little, like a real cart)
        double len = Math.sqrt(dx * dx + dz * dz);
        if (len < 1e-4) {
            return new Vec3(uit[0], 0, uit[1]);
        }
        return new Vec3(dx / len, 0, dz / len);
    }

    /** The direction a mount starts with when it rolls onto a rail: the way the track goes that is closest to where it looks. */
    public static Vec3 start(float yaw) {
        return Vec3.directionFromRotation(0, yaw);
    }

    /** The yaw (degrees, Minecraft's: 0 = south, +z) of a horizontal direction. */
    public static float yaw(Vec3 r) {
        return (float) (Math.toDegrees(Math.atan2(-r.x, r.z)));
    }
}
