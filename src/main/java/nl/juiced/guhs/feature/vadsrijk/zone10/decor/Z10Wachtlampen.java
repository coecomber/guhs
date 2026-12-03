package nl.juiced.guhs.feature.vadsrijk.zone10.decor;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.zone10.wereld.Z10WereldPlekken;

/**
 * Zone 10 decor: the four turning watch lamps of De Buitenwerken (hall 6, hq07; anchors {@code zone10_wachtlamp_1..4} of hal6.json = the lamp
 * block). Each beam sweeps +-70 degrees round the direction away from the fortress, 18 degrees down, one sweep there and back every 10 s, the
 * lamps out of step. Pure math of the game time, the same on server and client: the client draws the beams ({@code Z10DecorClient}); whether a
 * beam "sees" a player is story logic (verhaal: {@code Z10Haken.sluip} sees you once anyway), {@link #ziet} is there for it (no walls: a story
 * that wants cover can ray-trace from {@link #bron} to the player itself).
 */
public final class Z10Wachtlampen {
    public static final int AANTAL = 4;
    /** Ticks of one sweep there and back. */
    public static final int PERIODE = 200;
    /** Beam length (blocks; the client clips it on the first block), half the opening angle, how far down. */
    public static final double LENGTE = 18, HALF_HOEK = Math.toRadians(11), OMLAAG = Math.toRadians(18), ZWAAI = Math.toRadians(70);
    /** The middle of the fortress (x 5341..5421, z -3201..-3091): the lamps look away from it. */
    public static final double MIDDEN_X = 5381, MIDDEN_Z = -3146;

    private Z10Wachtlampen() {
    }

    /** @param n 1..4; the lamp block, or null when hal6.json has no such anchor. */
    @Nullable
    public static BlockPos lamp(int n) {
        return Z10WereldPlekken.plek("zone10_wachtlamp_" + n);
    }

    /** Where the beam starts (the middle of the lamp block), or null. */
    @Nullable
    public static Vec3 bron(int n) {
        BlockPos b = lamp(n);
        return b == null ? null : Vec3.atCenterOf(b);
    }

    /** The beam's direction (unit) at this game time (partial ticks allowed). */
    public static Vec3 richting(int n, double tijd) {
        BlockPos b = lamp(n);
        double basis = b == null ? 0 : Math.atan2(b.getZ() + 0.5 - MIDDEN_Z, b.getX() + 0.5 - MIDDEN_X);
        double yaw = basis + ZWAAI * Math.sin(2 * Math.PI * tijd / PERIODE + n * 1.9);
        double c = Math.cos(OMLAAG);
        return new Vec3(Math.cos(yaw) * c, -Math.sin(OMLAAG), Math.sin(yaw) * c);
    }

    /** Is (x, y, z) in lamp n's beam (cone, no walls)? */
    public static boolean beschijnt(int n, double x, double y, double z, double tijd) {
        Vec3 o = bron(n);
        if (o == null) {
            return false;
        }
        Vec3 d = new Vec3(x - o.x, y - o.y, z - o.z);
        double l = d.length();
        if (l < 0.5 || l > LENGTE) {
            return l < 0.5;
        }
        return d.dot(richting(n, tijd)) / l >= Math.cos(HALF_HOEK);
    }

    /** The lamp (1..4) whose beam is on (x, y, z), 0 = none. */
    public static int ziet(double x, double y, double z, double tijd) {
        for (int n = 1; n <= AANTAL; n++) {
            if (beschijnt(n, x, y, z, tijd)) {
                return n;
            }
        }
        return 0;
    }
}
