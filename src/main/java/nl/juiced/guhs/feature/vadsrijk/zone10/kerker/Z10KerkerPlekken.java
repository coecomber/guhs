package nl.juiced.guhs.feature.vadsrijk.zone10.kerker;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

/**
 * Zone 10: where the dungeon De Diepe Mijn is. USER DECISION (VRAAG 1, 2026-12-03): the mine is a COPY far off the map, like the raids
 * (x ~12000, z ~-13500, y 100..165; zone 10's raid pocket is 12000, -12000 +-512: 966 blocks apart), one group at a time (DungeonRij).
 * In the mountain only Schacht Nul stays: De Mijnpoort at the end of the land's tunnel in the north wall of De Put (y 34), the door and a
 * cage over a dark shaft; the ride "deep down" (MijnBanen.AFDAAL) ends in the copy, the liftkooi at the bottom brings you back to the door.
 * The same numbers as tools/vadsrijk/zone10/kerker/diepemijn.py: it builds the copy at the old numbers (under Dieptal) and the game places
 * it shifted by {@link #OX}/{@link #OY}/{@link #OZ}; every spot of the copy below is that old spot + the shift ({@link #m}).
 * <p>The box {@link #MIN_X}..{@link #MAX_Z} is the mountain part (the area {@code zone10_diepe_mijn} in PL/kerker.json); the contract's old
 * box (x 5030..5210, z -3300..-2975, y -40..31) is free again except this. WebRegistry hides both ({@link #in}).
 */
public final class Z10KerkerPlekken {
    // ---- in the mountain (real numbers) ---------------------------------------------------------------------------------------------
    public static final int MIN_X = 5105, MAX_X = 5111, MIN_Y = 20, MAX_Y = 40, MIN_Z = -3042, MAX_Z = -3032;
    /** The dungeon door (DungeonDeur cells x 5107..5109, y 34..36, z -3031), in front of it (De Mijnpoort, outside) and just behind it. */
    public static final int DEUR_Z = -3031;
    public static final BlockPos DEUR_VOOR = new BlockPos(5108, 34, -3028), DEUR_BINNEN = new BlockPos(5108, 34, -3034);
    /** The cage behind the door: stand on its grate and the ride down starts. */
    public static final BlockPos KOOI_BOVEN = new BlockPos(5108, 34, -3038);
    /** The marker block and the corner of the gate's template (schacht_nul.nbt). */
    public static final BlockPos POORT_MARKER = new BlockPos(5106, 24, -3041), POORT_SJABLOON = new BlockPos(5102, 18, -3044);

    // ---- the copy (old numbers + the shift) -------------------------------------------------------------------------------------------
    public static final int OX = 6862, OY = 100, OZ = -10406;
    /** The copy's box (with its shell). */
    public static final int K_MIN_X = 5090 + OX, K_MAX_X = 5185 + OX, K_MIN_Y = OY, K_MAX_Y = 70 + OY, K_MIN_Z = -3175 + OZ, K_MAX_Z = -3025 + OZ;

    public static BlockPos m(int x, int y, int z) {
        return new BlockPos(x + OX, y + OY, z + OZ);
    }

    /** Where the ride down puts you: the top of De Schachttrap (the old door behind you is shut for good). */
    public static final BlockPos AANKOMST = m(5108, 34, -3033);
    /** 1 De Lampenkamer: the lamp rack (west wall, the lamps hang at y 29), the note, the big lorrie's station. */
    public static final int REK_X = 5099 + OX, REK_Z1 = -3059 + OZ, REK_Z2 = -3052 + OZ, REK_Y1 = 26 + OY, REK_Y2 = 30 + OY;
    public static final BlockPos LAMPENKAMER = m(5102, 26, -3056), BRIEF = m(5147, 26, -3060), STATION = m(5154, 26, -3055);
    /** 2 De Lorrietrechter: the middle of the funnel (track radius 6.5, from y 26 to 17 in 1.75 turns) and where the ride puts you down. */
    public static final double TR_X = 5166.5 + OX, TR_Z = -3054.5 + OZ, TR_SPOOR = 6.5, TR_DRAAI = 1.75;
    public static final int TR_BOVEN = 26 + OY, TR_ONDER = 17 + OY;
    public static final BlockPos TRECHTER_ONDER = m(5166, 17, -3062);
    /** De Donkere Zaal (Knipperlicht): middle, radius, the eight copper wall lamps, the gate west (iron bars). */
    public static final BlockPos DZ = m(5166, 17, -3088);
    public static final int DZ_R = 12;
    public static final List<BlockPos> DZ_LAMPEN = List.of(m(5177, 19, -3083), m(5171, 19, -3077), m(5161, 19, -3077), m(5155, 19, -3083), m(5155, 19, -3093),
            m(5161, 19, -3099), m(5171, 19, -3099), m(5177, 19, -3093));
    public static final BlockPos DZ_HEK_VAN = m(5153, 17, -3089), DZ_HEK_TOT = m(5153, 19, -3087);
    /** A spare lamp by the entrance of De Donkere Zaal (the lantern in the corridor: who lost his lamp takes this one). */
    public static final BlockPos DZ_RESERVE = m(5166, 20, -3068);
    /** 3 De Stuttengang (17 > 12) and De Steunzaal (De Stutreus): middle, radius, the pile of props, the gate north. */
    public static final BlockPos STUTTENGANG = m(5136, 14, -3082), S = m(5108, 12, -3096), STAPEL = m(5115, 12, -3089);
    public static final int S_R = 11, S_PLAFOND = 22 + OY;
    public static final BlockPos S_HEK_VAN = m(5106, 12, -3109), S_HEK_TOT = m(5110, 14, -3109);
    /** 4 De Natte Gang: the three pumps (alcoves east), the shaft (x 5107..5109, z -3139..-3137, water y 2..9 in the template), the bulkhead at
     * its foot, the bucket's start (the lip). */
    public static final BlockPos NATTE_GANG = m(5108, 12, -3110);
    public static final List<BlockPos> POMPEN = List.of(m(5111, 10, -3119), m(5111, 10, -3125), m(5111, 10, -3131));
    public static final int SCHACHT_X = 5108 + OX, SCHACHT_Z = -3138 + OZ, SCHACHT_Y1 = 2 + OY, SCHACHT_Y2 = 9 + OY;
    public static final BlockPos SCHOT_VAN = m(5110, 2, -3139), SCHOT_TOT = m(5110, 5, -3137);
    public static final BlockPos EMMERLIFT = m(5108, 10, -3136);
    /** 5 Het Diepste Gat: middle (the hole), radius, the four rails (angle, length), the throne, the archive niche, Kiezelbaard, the soup pot,
     * the liftkooi (its shaft up to {@link #KOOI_TOP}). Over the hall a cavern up to a glass ceiling with lava on it: the bottom of the
     * Kristalkathedraal's chasm. Angle 0 = +x, 90 = +z. */
    public static final BlockPos G = m(5122, 2, -3150);
    public static final int G_R = 13;
    public static final double G_X = 5122.5 + OX, G_Z = -3149.5 + OZ, GAT_R = 3.4;
    public static final int[] RAIL_HOEK = {0, 90, 180, 270}, RAIL_LENGTE = {20, 22, 20, 16};
    public static final int TROON_HOEK = 225;
    public static final BlockPos TROON = m(5114, 2, -3158), ARCHIEF = m(5112, 3, -3160), KIEZELBAARD = m(5118, 2, -3154);
    public static final BlockPos SOEP = ketel();
    public static final BlockPos KOOI = m(5122, 2, -3126);
    public static final int KOOI_TOP = 28 + OY;
    /** Checkpoints (outside every arena): 0 the arrival, 1 the bottom of the funnel, 2 past the gate of De Donkere Zaal, 3 past the gate of De
     * Steunzaal, 4 the foot of the shaft (Het Diepste Gat). */
    public static final List<BlockPos> CHECKPOINTS = List.of(AANKOMST, TRECHTER_ONDER, m(5150, 17, -3088), m(5108, 12, -3110), m(5111, 2, -3138));
    /** The block that tells the copy is there (MijnBouw), and the corner of its template (diepe_mijn.nbt). */
    public static final BlockPos MARKER = m(5100, 24, -3062), SJABLOON = m(5095, 0, -3171);

    private Z10KerkerPlekken() {
    }

    private static BlockPos ketel() {
        double a = Math.toRadians(TROON_HOEK + 20);
        return BlockPos.containing(G_X + Math.cos(a) * 11, 3 + OY, G_Z + Math.sin(a) * 11);
    }

    /** Behind the door in the mountain (the passage and the cage). */
    public static boolean inPoort(double x, double y, double z) {
        return x >= MIN_X && x < MAX_X + 1 && z >= MIN_Z && z < MAX_Z + 1 && y >= MIN_Y && y < MAX_Y;
    }

    /** In the copy. */
    public static boolean inMijn(double x, double y, double z) {
        return x >= K_MIN_X && x < K_MAX_X + 1 && z >= K_MIN_Z && z < K_MAX_Z + 1 && y >= K_MIN_Y && y < K_MAX_Y;
    }

    /** Inside the dungeon: behind the door in the mountain, or in the copy. */
    public static boolean in(double x, double y, double z) {
        return inPoort(x, y, z) || inMijn(x, y, z);
    }

    /** A spot of Het Diepste Gat at this angle and radius (block middle, floor height). */
    public static Vec3 gat(double hoek, double r) {
        double a = Math.toRadians(hoek);
        return new Vec3(G_X + Math.cos(a) * r, G.getY(), G_Z + Math.sin(a) * r);
    }
}
