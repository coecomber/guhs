package nl.juiced.guhs.feature.vadsrijk.zone10.decor;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Zone 10 decor: the geometry of the great doors of De Grenspoort (hall 7), the same frame as the hal67 build ({@code tools/vadsrijk/zone10/hal_7.py
 * poort}, {@code vorm10.UITGANG}: origin 5653, -2926, heading 162; a = into the hall, b = + south). The door slab is a 6.5..9.5, b -25..25, y 90..126
 * (the transom bars above stay), every passage cell of it filled with dark leaves (polished deepslate, deepslate tiles, polished blackstone bricks,
 * iron bands every 8, blackstone seams); the cat flap (the contract's box round {@code zone10_kattenluik}) is free air in it.
 * <p>Open (all four rings, {@code zone10_poort_open}): the two leaves have swung out onto the square outside (hinges at a 6.5, b +-25), each one
 * 25 long and 3 thick lying along the passage wall (b +-22..25, a -18.5..6.5). Pure geometry: the client draws it ({@code Z10DecorClient}).
 */
public final class Z10Poort {
    public static final double X0 = 5653, Z0 = -2926, KOP = 162;
    public static final double UX = Math.cos(Math.toRadians(KOP)), UZ = -Math.sin(Math.toRadians(KOP));
    public static final double VX = Math.cos(Math.toRadians(KOP + 90)), VZ = -Math.sin(Math.toRadians(KOP + 90));
    public static final double DA0 = 6.5, DA1 = 9.5, HALF = 25, DIK = 3;
    public static final int Y0 = 90, Y1 = 126;

    /** A cell with the frame coordinates of its middle. */
    public record Cel(BlockPos pos, double a, double b) {
    }

    private static List<Cel> deur, vleugels;

    private Z10Poort() {
    }

    /** (a, b) of a world point. */
    public static double[] l(double x, double z) {
        double dx = x - X0, dz = z - Z0;
        return new double[] {dx * UX + dz * UZ, dx * VX + dz * VZ};
    }

    /** The world (x, z) of (a, b). */
    public static double[] w(double a, double b) {
        return new double[] {X0 + a * UX + b * VX, Z0 + a * UZ + b * VZ};
    }

    /** Every cell of the door slab (rock cells included: the client only touches door material or air), without the cat flap box. */
    public static synchronized List<Cel> deur() {
        if (deur == null) {
            deur = Collections.unmodifiableList(cellen(DA0, DA1, -HALF, HALF, true));
        }
        return deur;
    }

    /** Every cell the two open leaves may fill (b +-22..25, a -18.5..6.5); {@link #dichtB} says which closed column each one is. */
    public static synchronized List<Cel> vleugels() {
        if (vleugels == null) {
            List<Cel> l = cellen(DA0 - HALF, DA0, -HALF, -HALF + DIK, false);
            l.addAll(cellen(DA0 - HALF, DA0, HALF - DIK, HALF, false));
            vleugels = Collections.unmodifiableList(l);
        }
        return vleugels;
    }

    private static List<Cel> cellen(double a0, double a1, double b0, double b1, boolean zonderLuik) {
        List<Cel> uit = new ArrayList<>();
        double minX = Double.MAX_VALUE, maxX = -Double.MAX_VALUE, minZ = Double.MAX_VALUE, maxZ = -Double.MAX_VALUE;
        for (double a : new double[] {a0, a1}) {
            for (double b : new double[] {b0, b1}) {
                double[] p = w(a, b);
                minX = Math.min(minX, p[0]);
                maxX = Math.max(maxX, p[0]);
                minZ = Math.min(minZ, p[1]);
                maxZ = Math.max(maxZ, p[1]);
            }
        }
        BlockPos luik = Z10Decor.kattenluik();
        for (int x = (int) Math.floor(minX) - 1; x <= (int) Math.ceil(maxX) + 1; x++) {
            for (int z = (int) Math.floor(minZ) - 1; z <= (int) Math.ceil(maxZ) + 1; z++) {
                double[] ab = l(x + 0.5, z + 0.5);
                if (ab[0] < a0 || ab[0] >= a1 || ab[1] < b0 || ab[1] >= b1) {
                    continue;
                }
                for (int y = Y0; y <= Y1; y++) {
                    if (zonderLuik && Math.abs(x - luik.getX()) <= 1 && Math.abs(z - luik.getZ()) <= 1 && y - luik.getY() >= 0 && y - luik.getY() <= 2) {
                        continue;
                    }
                    uit.add(new Cel(new BlockPos(x, y, z), ab[0], ab[1]));
                }
            }
        }
        return uit;
    }

    /** For an open-leaf cell: the b of the closed column it stood in (the leaf turned 90 degrees out about its hinge at a 6.5, b +-25). */
    public static double dichtB(Cel c) {
        double s = DA0 - c.a();                      // 0..25 from the hinge
        return Math.signum(c.b()) * (HALF - s);
    }

    /** The key of a closed column cell (b rounded down, y) for the leaf's silhouette. */
    public static long sleutel(double b, int y) {
        return (long) Math.floor(b) << 16 | (y & 0xFFFF);
    }

    /** True for the blocks the hal67 build used for the leaves (and the band at 126). */
    public static boolean deurMateriaal(BlockState s) {
        Block b = s.getBlock();
        return b == Blocks.POLISHED_DEEPSLATE || b == Blocks.DEEPSLATE_TILES || b == Blocks.POLISHED_BLACKSTONE_BRICKS || b == Blocks.IRON_BLOCK
                || b == Blocks.POLISHED_BLACKSTONE;
    }

    /** The leaf's look at closed column b, height y (the build's pattern: band at 126, iron every 8, seams in the middle and every 9). */
    public static BlockState materiaal(double b, int y, BlockPos p) {
        if (y == Y1) {
            return Blocks.POLISHED_DEEPSLATE.defaultBlockState();
        }
        if ((y - Y0) % 8 == 7) {
            return Blocks.IRON_BLOCK.defaultBlockState();
        }
        double m = Math.abs(b);
        if (m < 0.55 || m % 9 < 0.7) {
            return Blocks.POLISHED_BLACKSTONE.defaultBlockState();
        }
        int h = Math.floorMod(p.getX() * 73856093 ^ p.getY() * 19349663 ^ p.getZ() * 83492791, 100);
        return (h < 45 ? Blocks.POLISHED_DEEPSLATE : h < 75 ? Blocks.DEEPSLATE_TILES : Blocks.POLISHED_BLACKSTONE_BRICKS).defaultBlockState();
    }
}
