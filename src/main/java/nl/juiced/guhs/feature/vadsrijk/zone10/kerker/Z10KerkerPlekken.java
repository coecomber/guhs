package nl.juiced.guhs.feature.vadsrijk.zone10.kerker;

/**
 * Zone 10: where the dungeon De Diepe Mijn is: in the real world, from Schacht Nul in the north wall of De Put (Dieptal, y 34) north and
 * down to under the Bergeshart (5091, -3268), y 31 down to -40 (BOUWPLAN10 6: at least 16 blocks of rock under the lava of hall 5, away from
 * hall 4 and gallery 3-5). The same box as the area {@code zone10_diepe_mijn} (z10-contract; the kerker slice may narrow it, never widen it
 * into another hall). WebRegistry hides it. Its own class (like zone 8's Kroonruine), not grotkerker.KerkerData.
 */
public final class Z10KerkerPlekken {
    public static final int MIN_X = 5030, MAX_X = 5210, MIN_Y = -40, MAX_Y = 32, MIN_Z = -3300, MAX_Z = -2975;

    private Z10KerkerPlekken() {
    }

    public static boolean in(double x, double y, double z) {
        return x >= MIN_X && x < MAX_X + 1 && z >= MIN_Z && z < MAX_Z + 1 && y >= MIN_Y && y < MAX_Y;
    }
}
