package nl.juiced.guhs.feature.vadsrijk.piep.sfeer;

import java.lang.reflect.Method;
import java.util.List;
import java.util.Map;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import nl.juiced.guhs.feature.vadsrijk.indeling.VastelandVorm;

/**
 * Het Piep Paradijs (piep-ambacht slice): where the basin is, and its spots. Common code, no world access.
 * <p>The spots ({@code pp_<naam>}) are the wereld slice's {@code piep.wereld.PpPlekken.plek(String)}, looked up by name at runtime (the
 * string contract of BRIEF_PIEP: no compile dependency); while that class or a spot is missing, the coordinates of the approved layout
 * (renders-paradijs, pindeling.py) are used, so everything here works on its own.
 */
public final class PiepGebied {
    /** The middle of the lake. */
    public static final int MX = 4950, MZ = -1380;
    /** The basin's floor and the sky above it: no ambience deep under it or high above the ring. */
    public static final int Y_LAAG = 40, Y_HOOG = 190;
    /** The wereld slice's spots. */
    public static final String PLEKKEN_KLASSE = "nl.juiced.guhs.feature.vadsrijk.piep.wereld.PpPlekken";

    /** The layout's coordinates (stand y): the fallback of every spot this slice reads. */
    private static final Map<String, BlockPos> INDELING = Map.ofEntries(
            p("pp_muisjesplein", 4800, 66, -1432), p("pp_raadhuisje", 4800, 66, -1457), p("pp_molen", 4808, 66, -1405),
            p("pp_kaasmarkt", 4787, 66, -1426), p("pp_theewijkje", 4782, 68, -1530), p("pp_theetuin", 4714, 69, -1500),
            p("pp_wortelholletjes", 4800, 68, -1260), p("pp_kraamkamer", 4912, 65, -1252), p("pp_wensboom", 4950, 66, -1380),
            p("pp_blub_oever", 5046, 65, -1394), p("pp_zangkom", 5088, 65, -1400), p("pp_badhuis", 5038, 64, -1316),
            p("pp_vakantiehoekje", 5080, 66, -1258), p("pp_boomgaard", 5060, 67, -1530), p("pp_paddenstoelen", 4906, 68, -1566),
            p("pp_bloemenvelden", 4890, 68, -1190), p("pp_wolkenweide", 5160, 69, -1270), p("pp_plonsjesrots", 4920, 65, -1346),
            p("pp_bellendraaknest", 4920, 68, -1594), p("pp_sluierval_grotje", 4929, 74, -1647),
            // the anchors (points in water / air)
            p("pp_anker_sluierval", 4930, 74, -1638), p("pp_anker_bloesemval", 5148, 74, -1595), p("pp_anker_oostval", 5235, 74, -1347),
            p("pp_anker_heuvelval", 4758, 74, -1161), p("pp_anker_fluisterval", 4672, 74, -1473),
            p("pp_anker_molentje_1", 4932, 76, -1530), p("pp_anker_molentje_2", 5068, 77, -1524), p("pp_anker_molentje_3", 4834, 78, -1236),
            p("pp_anker_molentje_4", 5132, 77, -1334), p("pp_anker_molen", 4808, 82, -1405), p("pp_anker_regenboog", 4931, 74, -1630),
            p("pp_anker_vis_1", 5012, 62, -1350), p("pp_anker_vis_5", 4980, 62, -1438), p("pp_anker_vis_6", 4898, 62, -1400));

    /** The brooks of the layout (x, z): the falls' five, then the Paradijsbeek from the lake to the west tunnel. */
    public static final List<int[][]> BEEKJES = List.of(
            new int[][] {{4929, -1650}, {4920, -1630}, {4938, -1602}, {4922, -1570}, {4942, -1540}, {4928, -1508}, {4946, -1478}, {4944, -1450}},
            new int[][] {{5146, -1593}, {5126, -1576}, {5100, -1566}, {5078, -1530}, {5046, -1512}, {5020, -1480}, {4994, -1442}},
            new int[][] {{5231, -1347}, {5202, -1338}, {5174, -1354}, {5146, -1340}, {5114, -1350}, {5080, -1344}, {5056, -1364}, {5014, -1368}},
            new int[][] {{4760, -1163}, {4774, -1190}, {4800, -1204}, {4820, -1240}, {4846, -1254}, {4864, -1284}, {4888, -1316}},
            new int[][] {{4676, -1472}, {4688, -1472}, {4706, -1454}, {4724, -1442}, {4736, -1414}},
            new int[][] {{4890, -1410}, {4880, -1414}, {4810, -1392}, {4745, -1412}, {4700, -1406}, {4660, -1406}});

    private static volatile Method methode;
    private static volatile boolean gezocht;

    private PiepGebied() {
    }

    private static Map.Entry<String, BlockPos> p(String id, int x, int y, int z) {
        return Map.entry(id, new BlockPos(x, y, z));
    }

    /** Inside the basin (the ring's own inner edge, so never out on the mainland side), between the floor and the top of the ring? */
    public static boolean in(double x, double y, double z) {
        if (y < Y_LAAG || y > Y_HOOG || Math.abs(x - MX) > 340 || Math.abs(z - MZ) > 340) {
            return false;
        }
        double[] r = VastelandVorm.ring(x, z);
        return r[0] <= r[1] + 2;
    }

    /** A spot of the Paradise: wereld's, else the layout's (null: unknown). */
    @Nullable
    public static BlockPos plek(String id) {
        BlockPos w = wereldPlek(id);
        return w != null ? w : INDELING.get(id);
    }

    /** Only wereld's spot (null: that class or spot is not there). */
    @Nullable
    public static BlockPos wereldPlek(String id) {
        if (!gezocht) {
            try {
                methode = Class.forName(PLEKKEN_KLASSE).getMethod("plek", String.class);
            } catch (ReflectiveOperationException | LinkageError e) {
                methode = null;
            }
            gezocht = true;
        }
        Method m = methode;
        if (m == null) {
            return null;
        }
        try {
            return m.invoke(null, id) instanceof BlockPos b ? b : null;
        } catch (ReflectiveOperationException | LinkageError e) {
            return null;
        }
    }
}
