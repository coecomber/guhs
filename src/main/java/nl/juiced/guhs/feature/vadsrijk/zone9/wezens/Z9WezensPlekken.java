package nl.juiced.guhs.feature.vadsrijk.zone9.wezens;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import nl.juiced.guhs.feature.vadsrijk.indeling.VadsrijkZones;
import nl.juiced.guhs.feature.vadsrijk.zone9.wereld.Z9WereldPlekken;

/**
 * Every spot of the zone-9 creatures (VERHAAL9 6.2). The spots are offsets from the world slice's tales and points
 * ({@link Z9WereldPlekken}); open-air spawners find the ground themselves, the heights are only a hint.
 * <ul>
 *   <li>z9_haag (the ring round the thorn castle): Doornranken; z9_links: Boze Kabouters; z9_linkerrand: Slaapmutswolven;</li>
 *   <li>z9_inkt (round the inkwell): Morsige Inktvlekken; z9_rechts: Zetfoutjes + Ezelsoren; z9_rechterrand: Ezelsoren;</li>
 *   <li>z9_vouw (the west bank in the fold): Vouwvogels.</li>
 * </ul>
 * Nothing inside a tale's circle + {@link Z9WereldPlekken#MARGE} or De Boekenlegger ({@link Z9WereldPlekken#veilig}); every region lies in
 * its own area, 8 or more outside every circle for the most part (the test measures it); nothing within 5 of a path (kern).
 */
public final class Z9WezensPlekken {
    private Z9WezensPlekken() {
    }

    /** A spawn spot: id, area id (kern), level band, centre, radius, and what lives there (kind -> how many). */
    public record Regio(String id, String gebied, int minLevel, int maxLevel, BlockPos centrum, int straal, Map<String, Integer> wezens) {
    }

    public static final List<Regio> REGIOS = new ArrayList<>();

    /** A named leader: kind, level, spot. */
    public record Leider(String naam, String soort, int level, BlockPos plek) {
    }

    public static final List<Leider> LEIDERS = new ArrayList<>();
    /** All spots of this slice (dev command, tests). */
    public static final Map<String, BlockPos> POI = new LinkedHashMap<>();
    /** Nothing within this of a campfire / travel point / viewpoint that is not in a tale. */
    public static final List<String> RUSTIG = List.of("z9_kampvuur_inktpot", "z9_inktpot", "z9_noordlint", "z9_letter_e", "z9_ezelsoor_onder", "z9_brug_1", "z9_brug_2", "z9_brug_3");
    public static final int RUSTIG_STRAAL = 9;

    private static BlockPos w(String plek, int dx, int dz) {
        BlockPos b = Z9WereldPlekken.plek(plek);
        if (b == null) {
            throw new IllegalStateException("no spot " + plek + " in Z9WereldPlekken");
        }
        return b.offset(dx, 0, dz);
    }

    /** From the middle of a tale. */
    private static BlockPos s(String sleutel, int dx, int dz) {
        Z9WereldPlekken.Sprookje t = Z9WereldPlekken.sprookje(sleutel);
        if (t == null) {
            throw new IllegalStateException("no tale " + sleutel);
        }
        return new BlockPos(t.x() + dx, t.y(), t.z() + dz);
    }

    /** From the middle of the inkwell = of its ring (the spot z9_inktpot itself is where you stand in front of it). */
    private static BlockPos inkt(int dx, int dz) {
        var g = Z9WereldPlekken.GEBIEDEN.stream().filter(x -> x.id().equals("z9_inkt")).findFirst().orElseThrow().kern();
        return new BlockPos((g.minX() + g.maxX()) / 2 + dx, w("z9_inktpot", 0, 0).getY(), (g.minZ() + g.maxZ()) / 2 + dz);
    }

    private static void r(String id, String gebied, BlockPos c, int straal, Object... wezens) {
        Z9WereldPlekken.Gebied g = Z9WereldPlekken.GEBIEDEN.stream().filter(x -> x.id().equals(gebied)).findFirst().orElseThrow();
        Map<String, Integer> m = new LinkedHashMap<>();
        for (int i = 0; i + 1 < wezens.length; i += 2) {
            m.put((String) wezens[i], (Integer) wezens[i + 1]);
        }
        POI.put("z9w_" + id, c);
        REGIOS.add(new Regio("z9w_" + id, gebied, g.kern().minLevel(), g.kern().maxLevel(), c, straal, Map.copyOf(m)));
    }

    private static void leider(String naam, String soort, int lv, BlockPos c) {
        POI.put("z9w_leider_" + naam, c);
        LEIDERS.add(new Leider(naam, soort, lv, c));
    }

    static {
        // the thorn hedge: a ring round the castle (do1: 4)
        int i = 1;
        for (int[] o : new int[][] {{52, 0}, {37, -37}, {0, -52}, {-34, -38}, {37, 36}, {-34, 38}}) {
            r("haag_" + i++, "z9_haag", s("doorn", o[0], o[1]), 8, "doornrank", 2);
        }
        // the left page, between the lines (gu2: 4, sn2: 3)
        r("links_1", "z9_links", s("doorn", 76, 6), 12, "kabouter", 3);
        r("links_2", "z9_links", s("toren", 50, -56), 12, "kabouter", 3);
        r("links_3", "z9_links", s("guhbin", 16, -54), 12, "kabouter", 3);
        r("links_4", "z9_links", s("toren", 100, 58), 12, "kabouter", 2);
        r("links_5", "z9_links", s("blubs", 10, 51), 9, "kabouter", 2);
        r("links_6", "z9_links", s("blubs", -9, -107), 11, "kabouter", 3);
        r("links_7", "z9_links", s("oma", 0, 54), 11, "kabouter", 2);
        r("links_8", "z9_links", s("guhbin", 70, 63), 10, "kabouter", 2);
        // the left margin of the page (ro1: 3)
        r("linkerrand_1", "z9_linkerrand", s("blubs", -39, -86), 11, "slaapmutswolf", 2);
        r("linkerrand_2", "z9_linkerrand", s("blubs", -39, -54), 11, "slaapmutswolf", 2);
        r("linkerrand_3", "z9_linkerrand", s("toren", -62, -85), 11, "slaapmutswolf", 2);
        r("linkerrand_4", "z9_linkerrand", s("toren", 8, -85), 11, "slaapmutswolf", 2);
        r("linkerrand_5", "z9_linkerrand", s("toren", 68, -85), 11, "slaapmutswolf", 2);
        r("linkerrand_6", "z9_linkerrand", s("doorn", 88, 35), 11, "slaapmutswolf", 2);
        r("linkerrand_7", "z9_linkerrand", s("doorn", 138, 35), 11, "slaapmutswolf", 2);
        // round the inkwell and its streams (re1: 4)
        r("inkt_1", "z9_inkt", inkt(52, 16), 10, "inktvlek", 3);
        r("inkt_2", "z9_inkt", inkt(-46, -30), 9, "inktvlek", 3);
        r("inkt_3", "z9_inkt", inkt(-14, 52), 10, "inktvlek", 3);
        r("inkt_4", "z9_inkt", inkt(26, 44), 9, "inktvlek", 2);
        r("inkt_5", "z9_inkt", inkt(-29, -44), 10, "inktvlek", 2);
        r("inkt_6", "z9_inkt", inkt(-38, 30), 9, "inktvlek", 2);
        // the right page, between the lines (la2: 4 Zetfoutjes; rq_koets: both)
        r("rechts_1", "z9_rechts", s("alice", 14, -64), 11, "zetfoutje", 2, "ezelsoor", 1);
        r("rechts_2", "z9_rechts", s("guheizer", -57, 11), 12, "zetfoutje", 3, "ezelsoor", 1);
        r("rechts_3", "z9_rechts", s("laars", -94, -57), 12, "zetfoutje", 2, "ezelsoor", 2);
        r("rechts_4", "z9_rechts", s("laars", 36, -57), 12, "zetfoutje", 2, "ezelsoor", 2);
        r("rechts_5", "z9_rechts", s("guheizer", -62, -48), 11, "zetfoutje", 2);
        r("rechts_6", "z9_rechts", s("laars", -48, 24), 12, "zetfoutje", 2, "ezelsoor", 1);
        r("rechts_7", "z9_rechts", inkt(79, 32), 9, "zetfoutje", 2);
        r("rechts_8", "z9_rechts", inkt(-92, 28), 11, "zetfoutje", 2, "ezelsoor", 1);
        // the right margin (rq_koets)
        r("rechterrand_1", "z9_rechterrand", s("laars", -54, -84), 11, "ezelsoor", 3);
        r("rechterrand_2", "z9_rechterrand", s("laars", 16, -84), 11, "ezelsoor", 3);
        r("rechterrand_3", "z9_rechterrand", s("alice", 43, -69), 10, "ezelsoor", 2);
        r("rechterrand_4", "z9_rechterrand", inkt(62, 57), 10, "ezelsoor", 2);
        r("rechterrand_5", "z9_rechterrand", inkt(-52, 57), 10, "ezelsoor", 2);
        // the west bank in the fold (le2: 4)
        r("vouw_1", "z9_vouw", w("z9_brug_1", -20, -120), 10, "vouwvogel", 2);
        r("vouw_2", "z9_vouw", w("z9_brug_1", -20, -78), 10, "vouwvogel", 2);
        r("vouw_3", "z9_vouw", w("z9_brug_1", -20, -32), 10, "vouwvogel", 2);
        r("vouw_4", "z9_vouw", w("z9_brug_1", -20, 32), 10, "vouwvogel", 2);
        r("vouw_5", "z9_vouw", w("z9_brug_2", -20, -54), 10, "vouwvogel", 2);
        r("vouw_6", "z9_vouw", w("z9_brug_2", -20, -18), 8, "vouwvogel", 2);
        r("vouw_7", "z9_vouw", w("z9_brug_3", -20, 26), 9, "vouwvogel", 2);
        // the named leaders
        leider("rozenknop", "doornrank", 84, s("doorn", 48, -18));
        leider("grommel", "kabouter", 82, s("guhbin", 20, -62));
        leider("wakkere_wim", "slaapmutswolf", 83, s("toren", 40, -86));
        leider("grote_klad", "inktvlek", 86, inkt(46, 30));
        leider("drukfout", "zetfoutje", 85, s("guheizer", -36, -50));
        leider("kreukel", "vouwvogel", 83, w("z9_brug_2", -22, -40));
    }

    public static boolean inZone(double x, double y, double z) {
        return VadsrijkZones.zoneVan(x, y, z) == VadsrijkZones.Zone.Z9;
    }

    /** Safe ground (flat): a tale + margin, De Boekenlegger, or a quiet spot of ours. */
    public static boolean veiligPlek(double x, double z) {
        if (Z9WereldPlekken.veilig(x, z)) {
            return true;
        }
        for (String p : RUSTIG) {
            BlockPos b = Z9WereldPlekken.plek(p);
            if (b != null) {
                double dx = x - b.getX() - 0.5, dz = z - b.getZ() - 0.5;
                if (dx * dx + dz * dz <= RUSTIG_STRAAL * RUSTIG_STRAAL) {
                    return true;
                }
            }
        }
        return false;
    }

    /** In a tale or De Boekenlegger, in zone 9? (A chase ends there.) */
    public static boolean veilig(double x, double y, double z) {
        return inZone(x, y, z) && Z9WereldPlekken.veilig(x, z);
    }

    /** The spots a creature kind is hunted at (trackers of the story slice: the first). */
    public static List<Regio> regios(String soort, @Nullable String gebied) {
        return REGIOS.stream().filter(r -> r.wezens().containsKey(soort) && (gebied == null || r.gebied().equals(gebied))).toList();
    }

    /** A tp spot per region and leader (dev command). */
    public static Map<String, BlockPos> tpPlekken() {
        Map<String, BlockPos> m = new LinkedHashMap<>();
        POI.forEach((id, b) -> m.put(id.substring(4), b));
        return m;
    }
}
