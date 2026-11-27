package nl.juiced.guhs.feature.vadsrijk.zone7.deco;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The animation clock of the moving Vadswatt deco blocks: pure functions of the game time (+ partial tick) and the block
 * position, so the renderer ({@code client.VwDraaiRenderer}) and the particles ({@link VwBlok#animateTick}) agree and nothing
 * has to be stored or synced. The server does no work for any of it.
 */
public final class VwAnim {
    private VwAnim() {
    }

    /** A per-block phase (radians), so neighbours do not turn in lockstep. */
    public static float fase(BlockPos pos) {
        long h = pos.asLong() * 0x9E3779B97F4A7C15L;
        return (float) ((h >>> 40) % 6283) / 1000f;
    }

    /** Sprayer arm angle (degrees around y; arm 0 points west, arm 1 east, authored facing north). */
    public static float sproeiHoek(int arm, double t, BlockPos pos) {
        return (arm == 0 ? 180f : 0f) + 55f * (float) Math.sin(t * 0.06 + fase(pos) + arm * Math.PI);
    }

    /** The tip of a sprayer arm in world coordinates (block + the turned model). */
    public static double[] sproeiTip(VwBlok blok, BlockState s, BlockPos pos, int arm, long gameTime, float pt) {
        double hoek = Math.toRadians(sproeiHoek(arm, gameTime + pt, pos));
        double px = (arm == 0 ? 3.5 : 12.5) + 5.0 * Math.cos(hoek), pz = 8 - 5.0 * Math.sin(hoek);
        double[] p = blok.punt(new double[]{px, 11, pz}, s);
        return new double[]{pos.getX() + p[0] / 16.0, pos.getY() + p[1] / 16.0, pos.getZ() + p[2] / 16.0};
    }

    /** Where the wind comes from for the weather vanes (degrees): a slow drift over the day plus small gusts. */
    public static float windHoek(double t, BlockPos pos) {
        return (float) (70 * Math.sin(t / 9000.0 * Math.PI * 2) + 14 * Math.sin(t * 0.045 + fase(pos)) + 5 * Math.sin(t * 0.21));
    }
}
