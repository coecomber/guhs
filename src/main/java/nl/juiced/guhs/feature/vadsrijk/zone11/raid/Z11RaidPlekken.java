package nl.juiced.guhs.feature.vadsrijk.zone11.raid;

/**
 * Zone 11: where the raid Het Hof van Nooitgenoeg is: a pocket far off the map (x 15000, z -12000: outside ZeeVulling and the barriers' sea;
 * zone 10's raid is at 12000, -12000 (+-512) and its dungeon copy at x 11957..12043, z -13577..-13436, zone 8's raid at -12000, -12000, the
 * Bondenvallei at -12000, 12000). Asked by Continent (mount speed, 2 leaps, LevelKloof), VInt (music), WebRegistry (hidden), Wachtrijen,
 * Terugkeer (logging out in it: Kamp Laatste Tree). z11-contract: only the box; the spots inside are the raid slice's (the Burcht in the world
 * stays the outside: De Duimpoort, De Poortkamer, one gallery). The court may be bigger than the burchtring really is (BOUWPLAN11 7).
 */
public final class Z11RaidPlekken {
    public static final int X = 15000, Y = 100, Z = -12000;
    /** Half sizes of the pocket. */
    public static final int RX = 512, RZ = 512;

    private Z11RaidPlekken() {
    }

    public static boolean in(double x, double y, double z) {
        return Math.abs(x - X) <= RX && Math.abs(z - Z) <= RZ;
    }
}
