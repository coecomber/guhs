package nl.juiced.guhs.feature.vadsrijk.zone10.raid;

/**
 * Zone 10: where the raid De Grote Pers is: a pocket far off the map (x 12000, z -12000: outside ZeeVulling and the barriers' sea; zone 8's
 * raid is at -12000, -12000, the Bondenvallei at -12000, 12000). Asked by Continent (mount speed, 2 leaps, LevelKloof), VInt (music),
 * WebRegistry (hidden), Wachtrijen. z10-contract: only the box; the spots inside are the raid slice's (hall 6 in the world stays the outside:
 * the quay, the outer works, De Meterzaal, the Duimtuintje).
 */
public final class Z10RaidPlekken {
    public static final int X = 12000, Y = 100, Z = -12000;
    /** Half sizes of the pocket. */
    public static final int RX = 512, RZ = 512;

    private Z10RaidPlekken() {
    }

    public static boolean in(double x, double y, double z) {
        return Math.abs(x - X) <= RX && Math.abs(z - Z) <= RZ;
    }
}
