package nl.juiced.guhs.feature.vadsrijk.zone8.kerker;

/** Zone 8: where the dungeon De Kroonruine is: under the ruin, y 10..60 (z8-contract; the spots inside are the kerker slice's). WebRegistry hides it. */
public final class Z8KerkerPlekken {
    public static final int MIN_X = 5270, MAX_X = 5390, MIN_Y = 8, MAX_Y = 60, MIN_Z = -360, MAX_Z = -240;

    private Z8KerkerPlekken() {
    }

    public static boolean in(double x, double y, double z) {
        return x >= MIN_X && x < MAX_X + 1 && z >= MIN_Z && z < MAX_Z + 1 && y >= MIN_Y && y < MAX_Y;
    }
}
