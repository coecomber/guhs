package nl.juiced.guhs.feature.vadsrijk.zone10.raid;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.zone10.wereld.Z10WereldPlekken;

/**
 * Zone 10: where the raid De Grote Pers is: a pocket far off the map (x 12000, z -12000: outside ZeeVulling and the barriers' sea; zone 8's
 * raid is at -12000, -12000, the Bondenvallei at -12000, 12000). Asked by Continent (mount speed, 2 leaps, LevelKloof), VInt (music),
 * WebRegistry (hidden), Wachtrijen. Hall 6 in the world stays the outside (the quay, the outer works, De Meterzaal, the Duimtuintje); the way in
 * is the cushion on the quay (spot {@code zone10_raid_ingang}).
 * <p>The inside mirrors {@code tools/vadsrijk/zone10/raid/pers_bouw.py} (local to {@link #anker()}, feet on the main floor; the parts run from
 * west to east):
 * <pre>
 *   stop 1 De Gracht      quay x -162..-145, bridge x -144..-111 (z -2..2) over the lava ditch, the first Duim over x -133..-121,
 *                         valve platform x -110..-80 (z -16..16), portcullis x -79 (z -2..2)
 *   stop 2 De Persvloer   hall x -72..-12 (z -20..20), belts z -9 / +9 from x -62 to x -26, the second Duim x -24..-16, Knarsbeen's catwalk
 *                         y 9 at x -20; portcullis x -11
 *   stop 3 De Buizenpost  the tube mouth (2, 0, 0); the tubes (buizen.json) up to De Postkamer x 62..98 (z -16..16, feet 30); the drop tube
 *                         from (99, 30, 0) down to the arena
 *   stop 4 Drukduim       round arena, middle (140, 0, 0), radius 22, under De Grote Pers (plate y 16); De Grote Meter at x 163
 * </pre>
 */
public final class Z10RaidPlekken {
    public static final int X = 12000, Y = 100, Z = -12000;
    /** Half sizes of the pocket. */
    public static final int RX = 512, RZ = 512;

    public static final int HALTES = 4;
    /** Landing (checkpoint) of every stop, local. */
    static final int[][] LANDING = {null, {-153, 0, 0}, {-66, 0, 0}, {-4, 0, 0}, {114, 0, 0}};
    /** The middle of every stop's fight, local. */
    static final int[][] MIDDEN = {null, {-95, 0, 0}, {-42, 0, 0}, {80, 30, 0}, {140, 0, 0}};
    /** The arena boxes {x1, x2, z1, z2, y1, y2} (local; a stop's fight). */
    static final int[][] ARENA = {null, {-162, -79, -17, 17, -3, 14}, {-72, -12, -20, 20, -2, 15}, {-6, 99, -18, 18, -2, 46}, {112, 164, -26, 26, -2, 18}};
    /** Stop 1: the bridge's press (x range) and the three valves. */
    public static final int PERS1_X1 = -133, PERS1_X2 = -121;
    static final int[][] VENTIELEN = {{-102, 0, -10}, {-92, 0, 11}, {-84, 0, -6}};
    /** Stop 2: the belts (z), from / to x; the safe tiles. */
    public static final int BAND_Z = 9, BAND_X1 = -62, BAND_X2 = -26;
    static final int[][] VEILIG = {{-52, 0, 0}, {-42, 0, 0}, {-32, 0, 0}};
    static final int[][] KRATTEN = {{-64, 0, -14}, {-64, 0, 14}};
    /** Knarsbeen up on his catwalk / down on the floor to look at the stuck Duim. */
    static final int[] BRUG = {-20, 9, 0}, BENEDEN = {-27, 0, 0};
    /** Stop 3: the mouth of the big tube; De Postkamer's three emergency brakes and Kwark's hiding place. */
    static final int[] MOND = {2, 0, 0};
    static final int[][] REMMEN = {{66, 30, -13}, {94, 30, 13}, {86, 30, -14}};
    static final int[] KWARK = {92, 30, 0}, VALBUIS = {99, 30, 0};
    /** De Postkamer's floor (x1..x2, z -16..16, feet 30). */
    public static final int POST_X1 = 62, POST_X2 = 98, POST_Y = 30;
    /** Stop 4: the arena; the four doors (exits) round it. */
    public static final double ARENA_R = 22;
    static final int[][] DEUREN = {{125, 0, -16}, {156, 0, -16}, {125, 0, 16}, {156, 0, 16}};
    /** The cushion baskets per stop. */
    static final int[][][] MANDEN = {null, {{-150, 0, 5}, {-104, 0, -12}, {-94, 0, 13}, {-86, 0, -9}}, {{-66, 0, 6}, {-48, 0, 0}, {-36, 0, 0}},
            {{70, 30, 0}, {81, 30, 0}}, {{124, 0, 0}, {140, 0, -18}, {140, 0, 18}, {156, 0, 0}}};
    /** The portcullis after stop 1 and 2 (x, z1..z2, y 0..3). */
    static final int[] POORT_X = {0, -79, -11};
    /** The cushion of the quay (open world): stand on it for 3 s. */
    public static final double START_R = 2.2;

    /** Dev / gametests: another anchor / start (null = the pocket / the world). */
    @Nullable
    public static BlockPos testAnker, testStart;

    private Z10RaidPlekken() {
    }

    public static boolean in(double x, double y, double z) {
        return Math.abs(x - X) <= RX && Math.abs(z - Z) <= RZ;
    }

    /** In the raid's place (the pocket, or a test's). */
    public static boolean inPers(double x, double y, double z) {
        if (testAnker != null) {
            return Math.abs(x - testAnker.getX()) <= 180 && Math.abs(z - testAnker.getZ()) <= 40 && y > testAnker.getY() - 30 && y < testAnker.getY() + 60;
        }
        return in(x, y, z);
    }

    public static BlockPos anker() {
        return testAnker != null ? testAnker : new BlockPos(X, Y, Z);
    }

    static BlockPos lokaal(int[] o) {
        return anker().offset(o[0], o[1], o[2]);
    }

    static Vec3 punt(int[] o) {
        return Vec3.atBottomCenterOf(lokaal(o));
    }

    /** The cushion on the quay (open world). */
    public static BlockPos start() {
        if (testStart != null) {
            return testStart;
        }
        BlockPos b = Z10WereldPlekken.plek("zone10_raid_ingang");
        return b != null ? b : new BlockPos(5304, 78, -3166);
    }

    /** Where you stand after leaving the raid: next to the cushion, on the quay. */
    public static BlockPos buiten() {
        return start().offset(-4, 0, 0);
    }

    public static BlockPos landing(int halte) {
        return lokaal(LANDING[Math.max(1, Math.min(HALTES, halte))]);
    }

    public static BlockPos midden(int halte) {
        return lokaal(MIDDEN[Math.max(1, Math.min(HALTES, halte))]);
    }

    /** Inside the fight of this stop (its whole room, the landing included)? */
    public static boolean inArena(int halte, double x, double y, double z) {
        if (halte < 1 || halte > HALTES) {
            return false;
        }
        int[] b = ARENA[halte];
        BlockPos a = anker();
        double dx = x - a.getX(), dy = y - a.getY(), dz = z - a.getZ();
        if (halte == 4) {
            double rx = dx - MIDDEN[4][0];
            return (rx * rx + dz * dz <= (ARENA_R + 2) * (ARENA_R + 2) || dx >= b[0] && dx < MIDDEN[4][0] && Math.abs(dz) <= 3) && dy > b[4] && dy < b[5];
        }
        return dx >= b[0] && dx <= b[1] + 1 && dz >= b[2] && dz <= b[3] + 1 && dy > b[4] && dy < b[5];
    }

    /** The stop whose room this is (0 = none). */
    public static int halteOp(double x, double y, double z) {
        if (!inPers(x, y, z)) {
            return 0;
        }
        for (int h = HALTES; h >= 1; h--) {
            if (inArena(h, x, y, z)) {
                return h;
            }
        }
        return 0;
    }

    /** The portcullis out of stop 1 / 2 (15 iron bars). */
    public static BlockPos[] poort(int halte) {
        BlockPos[] l = new BlockPos[15];
        int i = 0;
        for (int z = -2; z <= 2; z++) {
            for (int y = 0; y < 3; y++) {
                l[i++] = anker().offset(POORT_X[halte], y, z);
            }
        }
        return l;
    }

    public static Vec3 ventiel(int i) {
        return punt(VENTIELEN[i]);
    }

    public static Vec3 rem(int i) {
        return punt(REMMEN[i]);
    }

    public static Vec3 deur(int i) {
        return punt(DEUREN[i]);
    }

    /** Is this spot under the bridge's press (stop 1)? */
    public static boolean onderPers1(double x, double y, double z) {
        BlockPos a = anker();
        double dx = x - a.getX(), dz = z - a.getZ(), dy = y - a.getY();
        return dx >= PERS1_X1 && dx <= PERS1_X2 + 1 && Math.abs(dz - 0.5) <= 3.2 && dy > -1.5 && dy < 6;
    }

    /** Stop 2: 0 = the middle aisle, -1 = the left (north) half, 1 = the right (south) half. */
    public static int kant(double z) {
        double dz = z - anker().getZ() - 0.5;
        return dz < -2.5 ? -1 : dz > 2.5 ? 1 : 0;
    }

    /** Stop 2: on one of the pink safe tiles (2 x 2)? */
    public static boolean opVeilig(double x, double y, double z) {
        for (int[] v : VEILIG) {
            Vec3 c = punt(v);
            if (Math.abs(x - c.x) <= 1.3 && Math.abs(z - c.z) <= 1.3 && Math.abs(y - c.y) < 1.5) {
                return true;
            }
        }
        return false;
    }
}
