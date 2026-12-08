package nl.juiced.guhs.feature.vadsrijk.zone11.finale;

/**
 * Zone 11: where the solo finale is (hq17, BOUWPLAN11 BESLOTEN B5): one copy of the Schaal with the Keizer PER PLAYER, far off the map
 * (centre x 15000, z -13500: outside ZeeVulling and the barriers' sea, clear of zone 10's raid (12000, -12000 +-512) and dungeon copy
 * (x 11957..12043, z -13577..-13436) and zone 11's raid (15000, -12000 +-512)). Slots in a grid of {@link #VAK} blocks, {@link #RIJ} per row
 * ({@link #slot}): each slot ~300 x 300 x 240 (the kom 240 wide, the rim, the balcony) with margin; {@link #SLOTS} at the same time.
 * Asked by Continent, VInt, WebRegistry, Terugkeer (logging out in it: Kamp Laatste Tree). z11-contract: only the box and the slots; what is
 * built in a slot is the finale slice's.
 */
public final class Z11FinalePlekken {
    public static final int X = 15000, Y = 100, Z = -13500;
    /** Half sizes of the whole pocket. */
    public static final int RX = 1024, RZ = 512;
    /** One slot's size and the number of slots in a row / in total (6 x 3 = 18 finales at once). */
    public static final int VAK = 336, RIJ = 6, SLOTS = 18;

    private Z11FinalePlekken() {
    }

    public static boolean in(double x, double y, double z) {
        return Math.abs(x - X) <= RX && Math.abs(z - Z) <= RZ;
    }

    /** The middle (x, z) of slot n (0..{@link #SLOTS}-1), at y {@link #Y}. */
    public static int[] slot(int n) {
        int k = n % RIJ, r = n / RIJ;
        return new int[] {X - RX + VAK / 2 + 8 + k * VAK, Z - RZ + VAK / 2 + 8 + r * VAK};
    }
}
