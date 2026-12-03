package nl.juiced.guhs.feature.vadsrijk.zone10.kerker;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

/**
 * Zone 10: where the dungeon De Diepe Mijn is: in the real world, from Schacht Nul in the north end wall of De Put (Dieptal, y 34) north
 * and down to y 2, under the rim of the Kristalkathedraal. The same numbers as tools/vadsrijk/zone10/kerker/diepemijn.py, which builds it
 * (and writes the anchors to {@code PL/kerker.json}). THE DIMENSION STARTS AT Y 0 (dimension_type/vadsrijk.json): the design's y 30 > -30
 * could not exist, so the mine goes 34 > 2 and Het Diepste Gat lies as close to the Bergeshart as the rock allows (every carved cell at least
 * 16 blocks from the lava of hall 5). Narrowed from the contract's box (x 5030..5210, z -3300..-2975, y -40..31) to the part that holds the
 * mine; the same box is the area {@code zone10_diepe_mijn} in {@code PL/kerker.json}. WebRegistry hides it. Its own class (like zone 8's
 * Kroonruine), not grotkerker.KerkerData.
 */
public final class Z10KerkerPlekken {
    public static final int MIN_X = 5090, MAX_X = 5185, MIN_Y = 0, MAX_Y = 32, MIN_Z = -3175, MAX_Z = -3015;

    /** The dungeon door (DungeonDeur cells x 5107..5109, y 34..36, z -3031), in front of it (De Mijnpoort, outside) and just behind it. */
    public static final int DEUR_Z = -3031;
    public static final BlockPos DEUR_VOOR = new BlockPos(5108, 34, -3028), DEUR_BINNEN = new BlockPos(5108, 34, -3033);
    /** 1 De Lampenkamer: the lamp rack (west wall, x 5099, z -3059..-3052, the lamps hang at y 29), the note, the big lorrie's station. */
    public static final int REK_X = 5099, REK_Z1 = -3059, REK_Z2 = -3052;
    public static final BlockPos LAMPENKAMER = new BlockPos(5102, 26, -3056), BRIEF = new BlockPos(5147, 26, -3060), STATION = new BlockPos(5154, 26, -3055);
    /** 2 De Lorrietrechter: the middle of the funnel (track radius 6.5, from y 26 to 17 in 1.75 turns) and where the ride puts you down. */
    public static final double TR_X = 5166.5, TR_Z = -3054.5, TR_SPOOR = 6.5, TR_DRAAI = 1.75;
    public static final int TR_BOVEN = 26, TR_ONDER = 17;
    public static final BlockPos TRECHTER_ONDER = new BlockPos(5166, 17, -3062);
    /** De Donkere Zaal (Knipperlicht): middle, radius, the eight copper wall lamps, the gate west (iron bars, x 5153, y 17..19, z -3089..-3087). */
    public static final BlockPos DZ = new BlockPos(5166, 17, -3088);
    public static final int DZ_R = 12;
    public static final List<BlockPos> DZ_LAMPEN = List.of(new BlockPos(5177, 19, -3083), new BlockPos(5171, 19, -3077), new BlockPos(5161, 19, -3077),
            new BlockPos(5155, 19, -3083), new BlockPos(5155, 19, -3093), new BlockPos(5161, 19, -3099), new BlockPos(5171, 19, -3099), new BlockPos(5177, 19, -3093));
    public static final BlockPos DZ_HEK_VAN = new BlockPos(5153, 17, -3089), DZ_HEK_TOT = new BlockPos(5153, 19, -3087);
    /** A spare lamp by the entrance of De Donkere Zaal (the lantern in the corridor: who lost his lamp takes this one). */
    public static final BlockPos DZ_RESERVE = new BlockPos(5166, 20, -3068);
    /** 3 De Stuttengang (17 > 12) and De Steunzaal (De Stutreus): middle, radius, the pile of props, the gate north (x 5106..5110, y 12..14, z -3109). */
    public static final BlockPos STUTTENGANG = new BlockPos(5136, 14, -3082), S = new BlockPos(5108, 12, -3096), STAPEL = new BlockPos(5115, 12, -3089);
    public static final int S_R = 11, S_PLAFOND = 22;
    public static final BlockPos S_HEK_VAN = new BlockPos(5106, 12, -3109), S_HEK_TOT = new BlockPos(5110, 14, -3109);
    /** 4 De Natte Gang: water at the feet z -3135..-3115 (x 5106..5110, y 10), the three pumps (alcoves east), the shaft (x 5107..5109, z -3139..-3137,
     * water y 2..9 in the tiles), the bulkhead at its foot (x 5110, y 2..5, z -3139..-3137), the bucket's start. */
    public static final BlockPos NATTE_GANG = new BlockPos(5108, 12, -3110);
    public static final List<BlockPos> POMPEN = List.of(new BlockPos(5111, 10, -3119), new BlockPos(5111, 10, -3125), new BlockPos(5111, 10, -3131));
    public static final int NG_X1 = 5106, NG_X2 = 5110, NG_Z1 = -3135, NG_Z2 = -3115;
    public static final int SCHACHT_X = 5108, SCHACHT_Z = -3138, SCHACHT_Y1 = 2, SCHACHT_Y2 = 9;
    public static final BlockPos SCHOT_VAN = new BlockPos(5110, 2, -3139), SCHOT_TOT = new BlockPos(5110, 5, -3137);
    public static final BlockPos EMMERLIFT = new BlockPos(5108, 10, -3136);
    /** 5 Het Diepste Gat: middle (the hole), radius, the four rails (angle: start of the cart, radius), the throne, the archive niche, Kiezelbaard,
     * the soup pot, the liftkooi (its shaft goes up to y 28). Angle 0 = +x, 90 = +z. */
    public static final BlockPos G = new BlockPos(5122, 2, -3150);
    public static final int G_R = 13;
    public static final double G_X = 5122.5, G_Z = -3149.5, GAT_R = 3.4;
    public static final int[] RAIL_HOEK = {0, 90, 180, 270}, RAIL_LENGTE = {20, 22, 20, 16};
    public static final int TROON_HOEK = 225;
    public static final BlockPos TROON = new BlockPos(5114, 2, -3158), ARCHIEF = new BlockPos(5112, 3, -3160), KIEZELBAARD = new BlockPos(5118, 2, -3154);
    public static final BlockPos SOEP = ketel();
    public static final BlockPos KOOI = new BlockPos(5122, 2, -3126);
    public static final int KOOI_TOP = 28;
    /** Checkpoints (outside every arena): 0 the entrance, 1 the bottom of the funnel, 2 past the gate of De Donkere Zaal, 3 past the gate of De
     * Steunzaal, 4 the foot of the shaft (Het Diepste Gat). */
    public static final List<BlockPos> CHECKPOINTS = List.of(DEUR_BINNEN, TRECHTER_ONDER, new BlockPos(5150, 17, -3088), new BlockPos(5108, 12, -3110),
            new BlockPos(5111, 2, -3138));
    /** The block that tells the mine is there (MijnBouw), and the corner of the template (diepe_mijn.nbt). */
    public static final BlockPos MARKER = new BlockPos(5100, 24, -3062), SJABLOON = new BlockPos(5095, 0, -3171);
    /** Where the liftkooi brings you when Dieptal's ploughhouse is unknown (the door of Schacht Nul). */
    public static final BlockPos BOVEN_STANDAARD = DEUR_VOOR;

    private Z10KerkerPlekken() {
    }

    private static BlockPos ketel() {
        double a = Math.toRadians(TROON_HOEK + 20);
        return BlockPos.containing(G_X + Math.cos(a) * 11, 3, G_Z + Math.sin(a) * 11);
    }

    /** Inside the dungeon (behind the door): the box below y 32 and the stair from the door down (x 5106..5110, z -3050..-3032, y 26..39). */
    public static boolean in(double x, double y, double z) {
        if (x >= MIN_X && x < MAX_X + 1 && z >= MIN_Z && z < MAX_Z + 1 && y >= MIN_Y && y < MAX_Y) {
            return true;
        }
        return x >= 5106 && x < 5111 && z >= -3050 && z < DEUR_Z && y >= 26 && y < 40;
    }

    /** A spot of Het Diepste Gat at this angle and radius (block middle, floor height). */
    public static Vec3 gat(double hoek, double r) {
        double a = Math.toRadians(hoek);
        return new Vec3(G_X + Math.cos(a) * r, G.getY(), G_Z + Math.sin(a) * r);
    }

    /** The middle of De Donkere Zaal / De Steunzaal / Het Diepste Gat (floor). */
    public static Vec3 midden(BlockPos b) {
        return Vec3.atBottomCenterOf(b);
    }
}
