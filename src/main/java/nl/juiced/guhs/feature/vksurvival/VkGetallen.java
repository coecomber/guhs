package nl.juiced.guhs.feature.vksurvival;

/**
 * Every tunable number of the survival vadskracht blocks of 1.11 (T1-T3, Ronde 6/9/10/18), in one place.
 * (The numbers of the older machines stay in {@link nl.juiced.guhs.feature.vadskracht.VadsGetallen}.)
 */
public final class VkGetallen {
    /** What one Vadscel holds, in VK (= VK-seconds): a quarter of a Knabbelbatterij. */
    public static final long VADSCEL = 4_500;
    /** What a sluice door, gate or drawbridge segment asks (VK per second), and the lift motor. */
    public static final int DEUR = 1, VADSLIFT = 6;
    /** A Vadskabel reaches this far (blocks, straight line between the two masts), and a mast holds this many cables. */
    public static final int KABEL_MAX = 48, KABELS_PER_MAST = 4;
    /** The lift: how high its shaft may reach above the motor, and how fast the cage goes (blocks per tick). */
    public static final int SCHACHT_MAX = 96;
    public static final double LIFT_SNEL = 0.25;
    /** Gauges and displays read their net once per this many ticks. */
    public static final int METER_TIK = 20;
    /** The Guhoven bakes one Messingmengsel into a Messingstaaf in this many ticks (like a furnace). */
    public static final int MESSING_TIKKEN = 200;

    private VkGetallen() {
    }
}
