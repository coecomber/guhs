package nl.juiced.guhs.feature.vadsrijk.zone8.raid;

import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.zone8.wereld.Z8WereldPlekken;

/**
 * Zone 8: where the raid De Rijdende Burcht is: a pocket far off the map (x -12000, z -12000: outside ZeeVulling and the barriers'
 * sea; the Bondenvallei is at -12000, 12000). Asked by Continent (mount speed, 2 leaps, LevelKloof), VInt (music), WebRegistry (hidden),
 * Wachtrijen. The spots inside mirror {@code tools/vadsrijk/zone8/raid/burcht_rijdend.py} (local to {@link #anker()} = the grass under
 * the middle of the castle, feet; the castle drives west, -x).
 * <ul>
 *   <li>The way in: the horseshoe of De Opstelplaats in the open world (spot {@code z8_opstelplaats}); no door of its own.</li>
 *   <li>Six stops ({@code halte}, each a checkpoint) in the four parts of the raid: 1 De achtervolging (part 1); 2 De Machinekamer,
 *       3 De Kanonnenzaal, 4 De Medaillefabriek with De Grote Stempel (part 2, dek voor dek); 5 Sergeant Streng (part 3); 6 the open
 *       top deck, Brie (part 4).</li>
 * </ul>
 */
public final class Z8RaidPlekken {
    public static final int X = -12000, Y = 100, Z = -12000;
    /** Half sizes of the pocket (the running scenery of phase 1 included). */
    public static final int RX = 512, RZ = 256;

    public static final int HALTES = 6;
    /** Feet height of every stop above the grass. */
    static final int[] VOET = {0, 0, 19, 32, 45, 58, 71};
    /** Half sizes (x, z) of the deck of stops 2..5. */
    static final int[][] HALF = {null, null, {35, 28}, {31, 25}, {28, 23}, {25, 21}};
    /** The middle of the hall of stops 2..6. */
    static final int[][] MIDDEN = {{0, 0}, {0, 0}, {-8, 0}, {-6, 0}, {-4, 0}, {-3, 0}, {-3, 0}};
    /** How far the fight goes from the middle (telegraphs stay inside). */
    public static final double STRAAL = 17;
    /** The boss arenas (boss bar, intro): also covers the corners of the hall. */
    public static final int ARENA = 26;
    static final int[] WIELEN = {-25, -8, 8, 25};
    public static final int AANTAL_WIELEN = 8;
    /** Treadmills of De Machinekamer, guns of De Kanonnenzaal (local x, z). */
    static final int[][] BANDEN = {{-26, -16}, {-26, 16}, {-8, -20}, {-8, 20}, {8, -18}, {8, 18}};
    static final int[][] KANONNEN = {{-20, -19}, {-20, 19}, {-6, -19}, {-6, 19}, {8, -19}, {8, 19}};
    public static final int STEMPELS = 8;
    public static final double STEMPEL_R = 10, STEMPEL_MAAT = 2.3;
    /** The ride round the castle: the middle of the lane as a closed line, and how far to the sides. */
    public static final double BAAN_X = 56, BAAN_Z = 43.5, BAAN_BREED = 10;
    /** The horseshoe of De Opstelplaats. */
    public static final double START_R = 3.4;

    /** Dev / gametests: another anchor / start circle (null = the pocket / the world). */
    @Nullable
    public static BlockPos testAnker, testStart;

    private Z8RaidPlekken() {
    }

    public static boolean in(double x, double y, double z) {
        return Math.abs(x - X) <= RX && Math.abs(z - Z) <= RZ;
    }

    /** In the raid's place (the pocket, or a test's). */
    public static boolean inBurcht(double x, double y, double z) {
        if (testAnker != null) {
            return Math.abs(x - testAnker.getX()) <= 80 && Math.abs(z - testAnker.getZ()) <= 80 && y > testAnker.getY() - 30 && y < testAnker.getY() + 110;
        }
        return in(x, y, z);
    }

    public static BlockPos anker() {
        return testAnker != null ? testAnker : new BlockPos(X, Y, Z);
    }

    /** The middle of the horseshoe circle (open world). */
    public static BlockPos start() {
        if (testStart != null) {
            return testStart;
        }
        BlockPos b = Z8WereldPlekken.plek("z8_opstelplaats");
        return b != null ? b : new BlockPos(5596, 70, -290);
    }

    /** Where you stand after leaving the raid: just west of the horseshoe. */
    public static BlockPos buiten() {
        return start().offset(-6, 0, 0);
    }

    /** The part of the raid (1-4) a stop belongs to. */
    public static int deel(int halte) {
        return halte <= 1 ? 1 : halte <= 4 ? 2 : halte == 5 ? 3 : 4;
    }

    public static BlockPos midden(int halte) {
        return anker().offset(MIDDEN[halte][0], VOET[halte], MIDDEN[halte][1]);
    }

    public static int voet(int halte) {
        return anker().getY() + VOET[halte];
    }

    /** The checkpoint of a stop: the lane behind the castle, else the landing north-east of the hall. */
    public static BlockPos landing(int halte) {
        return halte <= 1 ? anker().offset(48, 0, 44) : anker().offset(21, VOET[halte], halte == 6 ? -10 : -9);
    }

    /** Is this spot on the lanes round the castle (stop 1)? */
    static boolean opBaan(double x, double y, double z) {
        BlockPos a = anker();
        double dx = Math.abs(x - a.getX()), dz = Math.abs(z - a.getZ()), dy = y - a.getY();
        return dx <= 72 && dz <= 60 && dy > -4 && dy < 14;
    }

    /** Inside the room of this stop (also the landing and the stairs up to the next one)? */
    public static boolean inHalte(int halte, double x, double y, double z) {
        if (halte <= 1) {
            return opBaan(x, y, z);
        }
        BlockPos a = anker();
        double dx = Math.abs(x - a.getX()), dz = Math.abs(z - a.getZ()), dy = y - a.getY() - VOET[halte];
        return dx <= 36 && dz <= 29 && dy > -1.5 && dy < (halte == 6 ? 26 : 11.5);
    }

    /** Inside the fight of this stop: the hall without the stairs (stop 6: the deck west of the stair head). */
    public static boolean inArena(int halte, double x, double y, double z) {
        if (halte <= 1) {
            return opBaan(x, y, z);
        }
        BlockPos a = anker();
        double dx = x - a.getX(), dz = z - a.getZ(), dy = y - a.getY() - VOET[halte];
        if (dy <= -2 || dy >= (halte == 6 ? 18 : 11.5)) {
            return false;
        }
        if (halte == 6) {
            return dx > -25 && dx < 25 && Math.abs(dz) < 21 && !(dx > 18 && dz < 1.5);
        }
        return dx > -HALF[halte][0] + 1 && dx < 18 && Math.abs(dz) < HALF[halte][1] - 1;
    }

    /** Within the walls of the castle (any deck, or the open top deck within its parapet)? */
    public static boolean inGebouw(double x, double y, double z) {
        BlockPos a = anker();
        double dx = Math.abs(x - a.getX() - 0.5), dz = Math.abs(z - a.getZ() - 0.5), dy = y - a.getY();
        for (int h = 2; h <= 5; h++) {
            if (dx < HALF[h][0] && dz < HALF[h][1] && dy > VOET[h] - 1.5 && dy < VOET[h] + 12.5) {
                return true;
            }
        }
        return dx < 25.4 && dz < 21.4 && dy > VOET[6] - 1.5 && dy < VOET[6] + 40;
    }

    /** The stop whose room this is (highest first), 0 = none. */
    public static int halteOp(double x, double y, double z) {
        if (!inBurcht(x, y, z)) {
            return 0;
        }
        for (int h = HALTES; h >= 1; h--) {
            if (inHalte(h, x, y, z)) {
                return h;
            }
        }
        return 0;
    }

    /** The portcullis out of the hall of stop 2..5 (12 iron bars). */
    public static BlockPos[] poort(int halte) {
        BlockPos[] l = new BlockPos[12];
        int i = 0;
        for (int z = 9; z <= 11; z++) {
            for (int y = 0; y < 4; y++) {
                l[i++] = anker().offset(18, VOET[halte] + y, z);
            }
        }
        return l;
    }

    /** Wheel i (0-3 north side, 4-7 south side): the spot on the grass under its hub. */
    public static Vec3 wiel(int i) {
        BlockPos a = anker();
        return new Vec3(a.getX() + WIELEN[i % 4] + 0.5, a.getY(), a.getZ() + 0.5 + (i < 4 ? -30 : 30));
    }

    public static Vec3 band(int i) {
        return Vec3.atBottomCenterOf(anker().offset(BANDEN[i][0], VOET[2], BANDEN[i][1]));
    }

    /** The lever of treadmill i: 5 east of its middle. */
    public static Vec3 hendel(int i) {
        return band(i).add(5.5, 0, 0);
    }

    public static Vec3 kanon(int i) {
        return Vec3.atBottomCenterOf(anker().offset(KANONNEN[i][0], VOET[3], KANONNEN[i][1]));
    }

    /** The cardboard wall of De Kanonnenzaal: x, y0..y1, z0..z1 (local). */
    static final int KARTON_X = -28, KARTON_Y0 = 33, KARTON_Y1 = 40, KARTON_Z = 12;

    public static Vec3 stempel(int k) {
        double t = k * Math.PI * 2 / STEMPELS;
        return Vec3.atBottomCenterOf(midden(4)).add(Math.cos(t) * STEMPEL_R, 0, Math.sin(t) * STEMPEL_R);
    }

    /** The closed middle line of the lanes (four corners, clockwise from the south-east). */
    public static List<Vec3> baan() {
        Vec3 a = Vec3.atBottomCenterOf(anker());
        return List.of(a.add(BAAN_X, 0, BAAN_Z), a.add(-BAAN_X, 0, BAAN_Z), a.add(-BAAN_X, 0, -BAAN_Z), a.add(BAAN_X, 0, -BAAN_Z), a.add(BAAN_X, 0, BAAN_Z));
    }

    /** The three little bridges to the deck: 0 the swan (south lane), 1 the cable of the Hert (behind the castle), 2 Bolle Bram (north lane). */
    public static Vec3 sprong(int i) {
        Vec3 a = Vec3.atBottomCenterOf(anker());
        return switch (i) {
            case 0 -> a.add(4, 0, 42);
            case 1 -> a.add(57, 0, 0);
            default -> a.add(4, 0, -42);
        };
    }
}
