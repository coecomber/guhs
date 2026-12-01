package nl.juiced.guhs.feature.vadsrijk.zone8.kerker;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.zone8.wereld.Z8WereldPlekken;

/**
 * Zone 8: where the dungeon De Kroonruine is: under the ruin, y 10..60 (WebRegistry hides the box). The same numbers as
 * tools/vadsrijk/zone8/kroonkerker.py, which builds it.
 */
public final class Z8KerkerPlekken {
    public static final int MIN_X = 5270, MAX_X = 5390, MIN_Y = 8, MAX_Y = 60, MIN_Z = -360, MAX_Z = -240;

    /** The three rooms (arena middles, walk height). */
    public static final BlockPos ZAAL_A = new BlockPos(5285, 49, -312), ZAAL_B = new BlockPos(5285, 40, -257), HAL = new BlockPos(5330, 30, -300);
    public static final int R_A = 12, R_B = 12, R_HAL = 18;
    /** In the Wachtkamer before the gate, and just behind it. */
    public static final BlockPos POORT_VOOR = new BlockPos(5328, 60, -312), POORT_ACHTER = new BlockPos(5323, 60, -312);
    /** Where a fainted fighter wakes: outside the room, never inside an arena. */
    public static final BlockPos WAKKER_A = new BlockPos(5300, 49, -312), WAKKER_B = new BlockPos(5285, 40, -273), WAKKER_HAL = new BlockPos(5330, 30, -268);
    /** Guhrthur's food lift (stand on it) and its hatch in the Wachtkamer (for who has been at the table). */
    public static final BlockPos LIFT = new BlockPos(5330, 30, -320), LIFT_LUIK = new BlockPos(5337, 60, -317), LIFT_VAT = new BlockPos(5338, 60, -316);
    public static final BlockPos BOVEN = Z8WereldPlekken.ALLE.getOrDefault("z8_kroonruine", new BlockPos(5330, 68, -278));
    /** The chairs round the table as offsets from its middle (x, z); 0 = yours, 1 Beer, 2 Zwaan, 3 Hert. */
    public static final List<int[]> STOELEN = List.of(new int[] {-2, 5}, new int[] {5, -2}, new int[] {5, 2}, new int[] {-5, -2}, new int[] {-5, 2}, new int[] {2, 5},
            new int[] {-2, -5}, new int[] {2, -5});
    /** The block that tells the dungeon is there, and the corner of the template. */
    public static final BlockPos MARKER = new BlockPos(5270, 46, -312), SJABLOON = new BlockPos(5270, 27, -327);

    private Z8KerkerPlekken() {
    }

    /** Inside the dungeon (behind the gate): the box below y 60 and the stair down from the gate. */
    public static boolean in(double x, double y, double z) {
        if (x < MIN_X || x >= MAX_X + 1 || z < MIN_Z || z >= MAX_Z + 1 || y < MIN_Y) {
            return false;
        }
        return y < MAX_Y - 0.6 || y < MAX_Y + 5 && x < 5325 && x >= 5296 && z >= -314 && z < -309;
    }

    public static Vec3 stoel(int i) {
        int[] d = STOELEN.get(i);
        return Vec3.atBottomCenterOf(HAL.offset(d[0], 0, d[1]));
    }
}
