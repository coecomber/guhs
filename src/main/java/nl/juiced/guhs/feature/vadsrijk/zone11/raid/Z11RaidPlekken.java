package nl.juiced.guhs.feature.vadsrijk.zone11.raid;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.zone11.wereld.Z11WereldPlekken;

/**
 * Zone 11: where the raid Het Hof van Nooitgenoeg is: a pocket far off the map (x 15000, z -12000: outside ZeeVulling and the barriers' sea;
 * zone 10's raid is at 12000, -12000 (+-512) and its dungeon copy at x 11957..12043, z -13577..-13436, zone 8's raid at -12000, -12000, the
 * Bondenvallei at -12000, 12000). Asked by Continent (mount speed, 2 leaps, LevelKloof), VInt (music), WebRegistry (hidden), Wachtrijen,
 * Terugkeer (logging out in it: Kamp Laatste Tree). The Burcht in the world stays the outside: De Duimpoort, De Poortkamer (the way in: the
 * cushion at {@code zone11_raid_ingang}), one gallery. The court here is bigger than the burchtring really is (BOUWPLAN11 7).
 * <p>The inside mirrors {@code tools/vadsrijk/zone11/raid/hof_bouw.py} (local to {@link #anker()}, feet on the one floor; west to east):
 * <pre>
 *   stop 1 De Wachtrij    three zigzag rooms x -230..-176 | -172..-118 | -114..-60 (lanes z -10, 0, 10), gates x -174 and -116; the loket room
 *                         x -56..-36 behind a gate at x -58, Edammer's desk (-42, 0, 0), the door to part 2 at x -34
 *   stop 2 De Loketzaal   round hall, middle (0, 0, 0), radius 22; four loket booths on the diagonals, four stamp posts on the axes (radius 8),
 *                         six hooters round the wall, three stoves (phase 3); the exit at x 26
 *   stop 3 De Kale Kerker corridors x 30..124 (main z 0, north z -16, south z 16, cross x 41, 71, 101), cages x 36, 71, 101, three jailers,
 *                         Brie (44, 0, -16); the cell hall of Mascarpone x 126..160 behind bars at x 124, Piepvel's cell (157, 0, 11); on at x 163
 *   stop 4 De Troondeur   the hall x 180..262 (z -16..16, ceiling 28), Pecorino (220, 0, 0), Drukduim in the troondeur (261, 0, 0), six flowers
 * </pre>
 */
public final class Z11RaidPlekken {
    public static final int X = 15000, Y = 100, Z = -12000;
    /** Half sizes of the pocket. */
    public static final int RX = 512, RZ = 512;

    public static final int HALTES = 4;
    /** Landing (checkpoint) of every stop, local. */
    static final int[][] LANDING = {null, {-226, 0, -10}, {-19, 0, 0}, {36, 0, 0}, {184, 0, 0}};
    /** The middle of every stop's fight, local (stop 1: the loket desk; stop 3: Mascarpone). */
    static final int[][] MIDDEN = {null, {-145, 0, 0}, {0, 0, 0}, {143, 0, 0}, {220, 0, 0}};
    /** The arena boxes {x1, x2, z1, z2, y1, y2} (local; a stop's rooms). */
    static final int[][] ARENA = {null, {-232, -34, -16, 16, -3, 14}, {-33, 27, -24, 24, -3, 18}, {28, 163, -23, 23, -3, 12}, {164, 262, -17, 17, -3, 30}};
    public static final double ZAAL_R = 22;

    // ---- stop 1 De Wachtrij ------------------------------------------------------------------------------------------------------
    /** The three zigzag rooms: x from / to. */
    static final int[][] ZALEN = {{-230, -176}, {-172, -118}, {-114, -60}};
    /** Where you start a room (the back of the queue) and where the lanes are (z of the three lanes). */
    static final int[][] ZAAL_START = {{-226, 0, -10}, {-168, 0, 10}, {-110, 0, -10}};
    public static final int[] BANEN = {-10, 0, 10};
    /** The loket room: the desk of Rijbewaarder Edammer-de-Oudere (a thing), where you stand before it. */
    static final int[] LOKET = {-42, 0, 0}, VOOR_LOKET = {-44, 0, 0};
    static final int[] LOKETKAMER = {-56, -36};

    // ---- stop 2 De Loketzaal -----------------------------------------------------------------------------------------------------
    /** The loket booths (red, yellow, blue, green): where you click, in front of their window. */
    static final int[][] LOKETTEN = {{-12, 0, -12}, {12, 0, -12}, {12, 0, 12}, {-12, 0, 12}};
    /** The stamp posts (round, square, triangle, star). */
    static final int[][] PALEN = {{0, 0, -8}, {8, 0, 0}, {0, 0, 8}, {-8, 0, 0}};
    /** The stoves of phase 3. */
    static final int[][] KOMFOREN = {{0, 0, -16}, {12, 0, 11}, {-12, 0, 11}};
    /** The hooters round the wall (six, radius 20.5). */
    public static final int TOETERS = 6;

    // ---- stop 3 De Kale Kerker ---------------------------------------------------------------------------------------------------
    /** The cages (checkpoints: caught = back to the last cage you passed). */
    static final int[][] KOOIEN = {{36, 0, 0}, {71, 0, 0}, {101, 0, 0}};
    /** The three jailers with a key in their hook. */
    static final int[][] CIPIERS = {{56, 0, -20}, {86, 0, 20}, {110, 0, 4}};
    /** The patrols: each walks to and fro between two points. */
    static final int[][][] PATROUILLES = {{{46, 0, -16}, {116, 0, -16}}, {{46, 0, 16}, {116, 0, 16}}, {{50, 0, 0}, {116, 0, 0}}, {{71, 0, -14}, {71, 0, 14}}};
    /** Brie and his army of forty-one: where it marches (the north corridor, west to east). */
    static final int[] BRIE = {44, 0, -16}, MARS_VAN = {46, 0, -16}, MARS_NAAR = {118, 0, -16};
    /** Mascarpone's hall and the glowing tiles of phase 2; Piepvel's cell. */
    static final int[][] TEGELS = {{131, 0, -8}, {131, 0, 8}, {143, 0, -10}, {143, 0, 10}, {153, 0, -8}, {153, 0, 8}, {138, 0, 0}, {148, 0, 0}};
    static final int[] PIEPVEL = {157, 0, 11};
    public static final int[] CELLEN_X = {126, 160};

    // ---- stop 4 De Troondeur -----------------------------------------------------------------------------------------------------
    static final int[] DRUKDUIM = {261, 0, 0}, UITGANG = {258, 0, 0};
    /** The flowers of hq15 on the floor (safe spots in phase 3). */
    static final int[][] BLOEMEN = {{200, 0, -10}, {200, 0, 10}, {220, 0, -12}, {220, 0, 12}, {240, 0, -10}, {240, 0, 10}};
    public static final int HAL_X1 = 180, HAL_X2 = 262, HAL_Z = 16;

    /** The gift baskets per stop (refill: Hendel's Geefmandje). */
    static final int[][][] MANDEN = {null, {{-226, 0, -6}, {-168, 0, 6}, {-110, 0, -6}, {-56, 0, 4}}, {{-17, 0, 4}}, {{36, 0, -3}, {128, 0, 4}}, {{186, 0, 6}}};

    /** The gates (iron bars y 0..2): x1, z1, x2, z2, local. */
    public static final String[] POORT_NAMEN = {"zaal2", "zaal3", "loket", "loketdeur", "kerker", "cellen", "piepvel", "troon"};
    static final int[][] POORTEN = {{-174, 8, -174, 12}, {-116, -12, -116, -8}, {-58, 8, -58, 12}, {-34, -2, -34, 2}, {26, -2, 26, 2}, {124, -1, 124, 1},
            {155, 9, 159, 9}, {163, -2, 163, 2}};
    public static final int P_ZAAL2 = 0, P_ZAAL3 = 1, P_LOKET = 2, P_LOKETDEUR = 3, P_KERKER = 4, P_CELLEN = 5, P_PIEPVEL = 6, P_TROON = 7;

    /** The cushion in De Poortkamer (open world): stand on it for 3 s. */
    public static final double START_R = 2.2;

    /** Dev / gametests: another anchor / start (null = the pocket / the world). */
    @Nullable
    public static BlockPos testAnker, testStart;

    private Z11RaidPlekken() {
    }

    public static boolean in(double x, double y, double z) {
        return Math.abs(x - X) <= RX && Math.abs(z - Z) <= RZ;
    }

    /** In the raid's place (the pocket, or a test's). */
    public static boolean inHof(double x, double y, double z) {
        if (testAnker != null) {
            return Math.abs(x - testAnker.getX() - 15) <= 260 && Math.abs(z - testAnker.getZ()) <= 40 && y > testAnker.getY() - 30 && y < testAnker.getY() + 60;
        }
        return in(x, y, z);
    }

    public static BlockPos anker() {
        return testAnker != null ? testAnker : new BlockPos(X, Y, Z);
    }

    /** x relative to the anchor. */
    public static double lokaalX(double x) {
        return x - anker().getX();
    }

    static BlockPos lokaal(int[] o) {
        return anker().offset(o[0], o[1], o[2]);
    }

    static Vec3 punt(int[] o) {
        return Vec3.atBottomCenterOf(lokaal(o));
    }

    /** The cushion in De Poortkamer (open world; land4 builds the room, the spot is data: {@code zone11_raid_ingang}). */
    public static BlockPos start() {
        if (testStart != null) {
            return testStart;
        }
        BlockPos b = Z11WereldPlekken.plek("zone11_raid_ingang");
        return b != null ? b : new BlockPos(6291, 150, -3541);
    }

    /** Where you stand after leaving the raid: next to the cushion in De Poortkamer. */
    public static BlockPos buiten() {
        BlockPos b = testStart == null ? Z11WereldPlekken.plek("zone11_raid_uit") : null;
        return b != null ? b : start().offset(-3, 0, 0);
    }

    public static BlockPos landing(int halte) {
        return lokaal(LANDING[Math.max(1, Math.min(HALTES, halte))]);
    }

    public static BlockPos midden(int halte) {
        return lokaal(MIDDEN[Math.max(1, Math.min(HALTES, halte))]);
    }

    /** Inside the rooms of this stop (the landing included)? */
    public static boolean inArena(int halte, double x, double y, double z) {
        if (halte < 1 || halte > HALTES) {
            return false;
        }
        int[] b = ARENA[halte];
        BlockPos a = anker();
        double dx = x - a.getX(), dy = y - a.getY(), dz = z - a.getZ();
        return dx >= b[0] && dx <= b[1] + 1 && dz >= b[2] && dz <= b[3] + 1 && dy > b[4] && dy < b[5];
    }

    /** The stop whose rooms these are (0 = none). */
    public static int halteOp(double x, double y, double z) {
        if (!inHof(x, y, z)) {
            return 0;
        }
        for (int h = HALTES; h >= 1; h--) {
            if (inArena(h, x, y, z)) {
                return h;
            }
        }
        return 0;
    }

    /** Stop 1: which zigzag room (0..2), 3 = the loket room, -1 = none. */
    public static int zaal(double x, double z) {
        double dx = x - anker().getX();
        for (int i = 0; i < ZALEN.length; i++) {
            if (dx >= ZALEN[i][0] - 0.5 && dx <= ZALEN[i][1] + 1.5) {
                return i;
            }
        }
        return dx >= LOKETKAMER[0] - 2 && dx <= LOKETKAMER[1] + 1 ? 3 : -1;
    }

    public static BlockPos zaalStart(int zaal) {
        return lokaal(ZAAL_START[Math.max(0, Math.min(2, zaal))]);
    }

    /** Stop 3: the last cage this x passed (0..2). */
    public static int kooi(double x) {
        double dx = x - anker().getX();
        int k = 0;
        for (int i = 0; i < KOOIEN.length; i++) {
            if (dx >= KOOIEN[i][0] - 1) {
                k = i;
            }
        }
        return k;
    }

    public static BlockPos kooiPlek(int k) {
        return lokaal(KOOIEN[Math.max(0, Math.min(KOOIEN.length - 1, k))]);
    }

    /** The bars of a gate. */
    public static BlockPos[] poort(int i) {
        int[] p = POORTEN[i];
        int n = (p[2] - p[0] + 1) * (p[3] - p[1] + 1) * 3;
        BlockPos[] l = new BlockPos[n];
        int k = 0;
        for (int x = p[0]; x <= p[2]; x++) {
            for (int z = p[1]; z <= p[3]; z++) {
                for (int y = 0; y < 3; y++) {
                    l[k++] = anker().offset(x, y, z);
                }
            }
        }
        return l;
    }

    public static boolean poortLangsX(int i) {
        return POORTEN[i][0] != POORTEN[i][2];
    }

    public static Vec3 poortMidden(int i) {
        int[] p = POORTEN[i];
        return Vec3.atBottomCenterOf(anker()).add((p[0] + p[2]) / 2.0, 0, (p[1] + p[3]) / 2.0);
    }

    /** Stop 2: a point round the hall (radius r, angle in degrees from east). */
    public static Vec3 rond(double r, double graden) {
        Vec3 m = punt(MIDDEN[2]);
        double a = Math.toRadians(graden);
        return m.add(Math.cos(a) * r, 0, Math.sin(a) * r);
    }

    public static Vec3 toeter(int i) {
        return rond(20.5, i * 60 + 30);
    }

    /** Stop 4: in the hall before the troondeur? */
    public static boolean inHal(double x, double z) {
        double dx = x - anker().getX(), dz = z - anker().getZ();
        return dx >= HAL_X1 && dx <= HAL_X2 + 1 && Math.abs(dz) <= HAL_Z + 1;
    }
}
