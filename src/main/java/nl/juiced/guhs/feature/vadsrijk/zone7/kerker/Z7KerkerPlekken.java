package nl.juiced.guhs.feature.vadsrijk.zone7.kerker;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.zone7.wereld.Z7WereldPlekken;

/**
 * Every position of the zone-7 kerker slice, in real game coordinates.
 * <ul>
 *   <li><b>Het Hart van de Centrale</b>: the rooms are in the zone-7 tiles (tools/vadsrijk/zone7/bouw7.py {@code kerker()}, spots
 *       {@code kerker_*} of {@link Z7WereldPlekken}); they hang off De Grote Vadscentrale at (3840, -1920), street level 64:
 *       layer A (floor y 55) hatch room, Ketelzaal, Drukkamer; layer B (y 45) the long Tandwielgang round the south, the
 *       Raderkamer, the reuzenrad room, the Werkhoek; layer C (y 36 / 28) the Voorkamer, the Kernhal and the Kernlift.</li>
 *   <li><b>De Kopermijn</b>: the tiles only hold the entrance tunnel and a first chamber ({@code kopermijn_ingang},
 *       {@code kopermijn_kamer}); the underground of the countryside is empty (the map generator only puts bedrock at y 0), so
 *       the Liftstation, the shaft, the three stops, the Boorput and the secret old shaft are built by the game itself
 *       ({@link MijnBouw}, once, like zone 6's Sterrenwacht).</li>
 * </ul>
 */
public final class Z7KerkerPlekken {
    private Z7KerkerPlekken() {
    }

    private static BlockPos p(String id, BlockPos reserve) {
        BlockPos b = Z7WereldPlekken.plek(id);
        return b != null ? b : reserve;
    }

    // ==================================================================================================== Het Hart van de Centrale
    /** Street level and the three layers' standing heights (bouw7.py: A1 = Y0 - 9, B1 = Y0 - 19, C1 = Y0 - 36). */
    public static final int Y0 = 64, LAAG_A = 55, LAAG_B = 45, LAAG_C = 28, VOORKAMER_Y = 36;
    /** Where you stand in the Asput above the hatch (spot kerker_ingang). */
    public static final BlockPos INGANG = p("kerker_ingang", new BlockPos(3840, 67, -1921));
    /** The hatch room's floor, just south of the spiral stair (where the hatch puts you). */
    public static final BlockPos AANKOMST = new BlockPos(3840, LAAG_A, -1919);
    /** The spiral stair's 3x3 core (bouw7 _spiraaltrap(-1, -5)): the hatch covers the ring round it at {@link #LUIK_Y}. */
    public static final int SPIRAAL_X = 3839, SPIRAAL_Z = -1925, LUIK_Y = Y0 + 2;
    public static final BlockPos KETELZAAL = p("kerker_ketelzaal", new BlockPos(3810, LAAG_A, -1924));
    public static final BlockPos DRUKKAMER = p("kerker_drukkamer", new BlockPos(3864, LAAG_A, -1926));
    public static final BlockPos RADERKAMER = p("kerker_raderkamer", new BlockPos(3798, LAAG_B, -1918));
    public static final BlockPos WERKHOEK = p("kerker_werkhoek", new BlockPos(3866, LAAG_B, -1936));
    public static final BlockPos REUZENRAD = new BlockPos(3826, LAAG_B, -1946);
    public static final BlockPos VOORKAMER = p("kerker_voorkamer", new BlockPos(3812, VOORKAMER_Y, -1950));
    /** The core hall: its centre (the core under the blanket) and the spot at its south side. */
    public static final BlockPos KERN = new BlockPos(3840, LAAG_C, -1924);
    public static final BlockPos KERNHAL = p("kerker_kernhal", new BlockPos(3840, LAAG_C, -1912));
    public static final BlockPos KERNLIFT = p("kerker_kernlift", new BlockPos(3874, LAAG_C, -1924));
    /** Where the Kernlift brings you: the Centrale plein. */
    public static final BlockPos BOVEN_PLEIN = p("centrale_plein", new BlockPos(3840, 64, -1866));
    public static final int KETEL_STRAAL = 12, DRUK_STRAAL = 9, RADER_STRAAL = 9, KERN_STRAAL = 17;
    /** The six boilers of the Ketelzaal (bouw7: local (-42|-30|-18, -10|-12|4|6)). */
    public static final List<BlockPos> KETELS = List.of(new BlockPos(3798, LAAG_A, -1930), new BlockPos(3810, LAAG_A, -1932),
            new BlockPos(3822, LAAG_A, -1930), new BlockPos(3798, LAAG_A, -1916), new BlockPos(3810, LAAG_A, -1914), new BlockPos(3822, LAAG_A, -1916));
    /** The four copper pillars of the Kernhal at radius 12 (45, 135, 225, 315 degrees): the blanket's hooks. */
    public static final List<Vec3> HAKEN;
    /** The core's blanket: a disc over the glowing core top (y 33). */
    public static final int DEKEN_Y = LAAG_C + 5;
    public static final double DEKEN_R = 3.6;
    /** The Drukkamer's exit: the corridor towards the stair down to layer B (bouw7: (30,-2) -> (38,6)). */
    public static final Vec3 DRUK_UIT_A = new Vec3(3870.5, LAAG_A, -1921.5), DRUK_UIT_B = new Vec3(3878.5, LAAG_A, -1913.5);
    /** The Tandwielgang (layer B, 5 wide, y 45..50) from the stair at the east round the south to the Raderkamer. */
    public static final List<Vec3> TANDWIELGANG = List.of(new Vec3(3880.5, LAAG_B, -1905.5), new Vec3(3876.5, LAAG_B, -1891.5),
            new Vec3(3860.5, LAAG_B, -1881.5), new Vec3(3840.5, LAAG_B, -1877.5), new Vec3(3820.5, LAAG_B, -1881.5), new Vec3(3804.5, LAAG_B, -1893.5),
            new Vec3(3798.5, LAAG_B, -1909.5));
    /** The kerker's box (players without access are put back in the Asput). */
    public static final int MIN_X = 3786, MAX_X = 3892, MIN_Y = 24, MAX_Y = 63, MIN_Z = -1964, MAX_Z = -1868;

    static {
        List<Vec3> h = new ArrayList<>();
        for (int k = 0; k < 4; k++) {
            double a = Math.toRadians(45 + k * 90);
            h.add(new Vec3(3840.5 + Math.cos(a) * 10.6, LAAG_C, -1923.5 + Math.sin(a) * 10.6));
        }
        HAKEN = List.copyOf(h);
    }

    public static boolean inKerker(double x, double y, double z) {
        return x >= MIN_X && x < MAX_X + 1 && y >= MIN_Y && y < MAX_Y + 1 && z >= MIN_Z && z < MAX_Z + 1;
    }

    /** The ring cells of the spiral stair (5x5 round the 3x3 core) where the hatch lies. */
    public static List<BlockPos> luikCellen() {
        List<BlockPos> l = new ArrayList<>();
        for (int x = SPIRAAL_X - 1; x <= SPIRAAL_X + 3; x++) {
            for (int z = SPIRAAL_Z - 1; z <= SPIRAAL_Z + 3; z++) {
                boolean kern = x >= SPIRAAL_X && x <= SPIRAAL_X + 2 && z >= SPIRAAL_Z && z <= SPIRAAL_Z + 2;
                if (!kern) {
                    l.add(new BlockPos(x, LUIK_Y, z));
                }
            }
        }
        return l;
    }

    /** A point along the Tandwielgang at fraction t (0..1 of its length) and the corridor direction there. */
    public static Vec3[] gangPunt(double t) {
        double totaal = 0;
        for (int i = 1; i < TANDWIELGANG.size(); i++) {
            totaal += TANDWIELGANG.get(i).distanceTo(TANDWIELGANG.get(i - 1));
        }
        double doel = t * totaal;
        for (int i = 1; i < TANDWIELGANG.size(); i++) {
            Vec3 a = TANDWIELGANG.get(i - 1), b = TANDWIELGANG.get(i);
            double l = b.distanceTo(a);
            if (doel <= l || i == TANDWIELGANG.size() - 1) {
                double f = Math.min(1, doel / l);
                return new Vec3[] {a.lerp(b, f), b.subtract(a).normalize()};
            }
            doel -= l;
        }
        return new Vec3[] {TANDWIELGANG.get(0), new Vec3(0, 0, 1)};
    }

    // ==================================================================================================== De Kopermijn
    /** The cave run's dungeon id (DungeonRij, clears in "grotkerker"). */
    public static final String MIJN = "kopermijn";
    public static final BlockPos MIJN_INGANG = p("kopermijn_ingang", new BlockPos(3690, 65, -2386));
    /** The Liftstation hall (rebuilt over the tiles' first chamber): floor y 51 (you stand at 52). */
    public static final int STATION_X0 = 3682, STATION_X1 = 3698, STATION_Z0 = -2430, STATION_Z1 = -2416, STATION_Y = 52;
    /** Just inside the door (the group is teleported here) and the door plane in the entrance tunnel. */
    public static final BlockPos MIJN_BINNEN = new BlockPos(3690, STATION_Y, -2419);
    public static final int DEUR_Z = -2413;
    /** The shaft: 9x9 inside round (3690, -2436); the cage: a 7x7 floor (3687..3693, -2439..-2433), bars on its rim. */
    public static final int SCHACHT_X = 3690, SCHACHT_Z = -2436, SCHACHT_HALF = 4, KOOI_HALF = 3;
    /** The cage floor's y per stop: 0 the Liftstation, 1..3 the stops, 4 the Boorput (the boss). */
    public static final int[] STOP_Y = {51, 41, 30, 19, 6};
    /** The side of the shaft each stop opens to (0 south, 1 east, 2 west, 3 north; the Boorput: all). */
    public static final int[] STOP_KANT = {0, 1, 2, 3, -1};
    /** The secret: the crack at stop 2 (between the barrels) and the room of the first Guhrad. */
    public static final BlockPos SCHEUR = new BlockPos(3667, 31, -2441);
    public static final BlockPos GUHRAD_KAMER = new BlockPos(3656, 20, -2441);
    public static final int BOORPUT_STRAAL = 13;
    /** The mine's box (only the group may be in it). */
    public static final int MIJN_X0 = 3640, MIJN_X1 = 3726, MIJN_Y0 = 1, MIJN_Y1 = 60, MIJN_Z0 = -2470, MIJN_Z1 = -2414;

    public static boolean inMijn(double x, double y, double z) {
        return x >= MIJN_X0 && x < MIJN_X1 + 1 && y >= MIJN_Y0 && y < MIJN_Y1 + 1 && z >= MIJN_Z0 && z < MIJN_Z1 + 1;
    }

    /** The centre of a stop's gallery (where its wave comes from); null for the Liftstation / the Boorput. */
    @Nullable
    public static BlockPos galerij(int stop) {
        return switch (stop) {
            case 1 -> new BlockPos(3704, STOP_Y[1] + 1, -2436);
            case 2 -> new BlockPos(3676, STOP_Y[2] + 1, -2436);
            case 3 -> new BlockPos(3690, STOP_Y[3] + 1, -2450);
            default -> null;
        };
    }

    public static BlockPos boorput() {
        return new BlockPos(SCHACHT_X, STOP_Y[4] + 1, SCHACHT_Z);
    }
}
