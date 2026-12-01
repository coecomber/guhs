package nl.juiced.guhs.feature.vadsrijk.zone8.raid;

/**
 * Zone 8: where the raid De Rijdende Burcht is: a pocket far off the map (x -12000, z -12000: outside ZeeVulling and the barriers'
 * sea; the Bondenvallei is at -12000, 12000). Asked by Continent (mount speed, 2 leaps), VInt (music), WebRegistry (hidden),
 * Wachtrijen. (z8-contract: the box is fixed, the spots inside are the raid slice's.)
 */
public final class Z8RaidPlekken {
    public static final int X = -12000, Y = 100, Z = -12000;
    /** Half sizes of the pocket (the running scenery of phase 1 included). */
    public static final int RX = 512, RZ = 256;

    private Z8RaidPlekken() {
    }

    public static boolean in(double x, double y, double z) {
        return Math.abs(x - X) <= RX && Math.abs(z - Z) <= RZ;
    }
}
