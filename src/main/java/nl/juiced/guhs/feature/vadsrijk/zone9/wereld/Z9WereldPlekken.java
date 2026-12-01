package nl.juiced.guhs.feature.vadsrijk.zone9.wereld;

import java.util.List;
import java.util.Map;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import nl.juiced.guhs.feature.vadsrijk.kern.Gebieden;
import nl.juiced.guhs.feature.vadsrijk.kern.Gebieden.Laag;

/**
 * Every position of zone 9 "Het Opengeslagen Boek" (tiles tx 87..98, tz -26..-14; local = world). The ids are FINAL
 * (guhs_vw_tools/Z9_IDS.md), the story uses the same ids. The circles and centres are those of RENDERS_SPROOKJES version 2; the spots
 * INSIDE a tale are PROVISIONAL (z9-contract: guessed) until the wereld slice's generator (tools/vadsrijk/zone9/poi9.py) writes this file
 * from the real map; nobody else edits it. Look spots up by id ({@link #plek}), never copy a number. The zone's border is only
 * {@code VadsrijkZones.zoneVan(x, y, z) == Zone.Z9}.
 */
public final class Z9WereldPlekken {
    /** True once poi9.py wrote this file from the real map. */
    public static final boolean GEBOUWD = false;
    public static final int MIN_LEVEL = 79, MAX_LEVEL = 86;
    /** Nothing spawns inside a tale's circle plus this much. */
    public static final int MARGE = 4;

    /**
     * A tale: its key ({@code Z9Ids}), number 1..13, its area, the middle of its circle (y = walking height), the radius (0: the box of
     * {@code z9_lelijk}) and the origin of its building script.
     */
    public record Sprookje(String sleutel, int nr, String gebied, int x, int y, int z, int straal, int oorsprongX, int oorsprongZ) {
        /** Inside its circle (or box) grown by {@code marge}? */
        public boolean bevat(double px, double pz, double marge) {
            if (straal == 0) {
                return px >= LELIJK[0] - marge && px < LELIJK[2] + 1 + marge && pz >= LELIJK[1] - marge && pz < LELIJK[3] + 1 + marge;
            }
            double dx = px - (x + 0.5), dz = pz - (z + 0.5);
            return dx * dx + dz * dz <= (straal + marge) * (straal + marge);
        }
    }

    /** The box of Het Lelijke Guhje (x1, z1, x2, z2): a bay in the fold, not a circle. */
    static final int[] LELIJK = {5881, -1175, 5931, -1105};

    /** The thirteen, in order (index = nr - 1 = the bit in {@code Z9Stand}). */
    public static final List<Sprookje> SPROOKJES = List.of(
            new Sprookje("toren", 1, "z9_toren", 5782, 101, -1364, 30, 5782, -1360),
            new Sprookje("doorn", 2, "z9_doorn", 5702, 91, -1086, 36, 5702, -1086),
            new Sprookje("bigguhs", 3, "z9_bigguhs", 5787, 102, -1258, 47, 5782, -1259),
            new Sprookje("guhbin", 4, "z9_guhbin", 5806, 103, -1143, 38, 5806, -1145),
            new Sprookje("balzaal", 5, "z9_balzaal", 6171, 92, -1384, 36, 6167, -1387),
            new Sprookje("oma", 6, "z9_oma", 5708, 95, -1212, 30, 5708, -1209),
            new Sprookje("blubs", 7, "z9_blubs", 5711, 92, -1313, 31, 5711, -1316),
            new Sprookje("kikker", 8, "z9_kikker", 6174, 92, -1131, 34, 6174, -1134),
            new Sprookje("lelijk", 9, "z9_lelijk", 5906, 63, -1140, 0, 5906, -1140),
            new Sprookje("guheizer", 10, "z9_kast", 6072, 102, -1262, 33, 6074, -1257),
            new Sprookje("alice", 11, "z9_alice", 6166, 95, -1241, 46, 6164, -1237),
            new Sprookje("laars", 12, "z9_laars", 6084, 99, -1365, 34, 6087, -1367),
            new Sprookje("repel", 13, "z9_klos", 6090, 100, -1181, 30, 6095, -1185));

    /** An area: kern area (shape, levels, town), its biome id ("vadsrijk_" + biome) and whether it is safe ground. First match wins; the last one is the zone. */
    public record Gebied(Gebieden.Gebied kern, String biome, boolean veilig) {
        public String id() {
            return kern.id();
        }

        public boolean stad() {
            return kern.stad();
        }

        public String naamKey() {
            return kern.naamKey();
        }
    }

    private static Gebied rond(String id, int x, int z, int rMin, int rMax, int minY, int maxY, String biome, int lv1, int lv2, boolean stad, boolean veilig) {
        return new Gebied(Gebieden.Gebied.cilinder(id, x, z, rMin, rMax, minY, maxY, lv1, lv2, stad), biome, veilig);
    }

    private static Gebied doos(String id, int x1, int z1, int x2, int z2, String biome, int lv1, int lv2, boolean veilig) {
        return new Gebied(new Gebieden.Gebied(id, x1, z1, x2, z2, lv1, lv2, false), biome, veilig);
    }

    /**
     * (z9_boek stops at z -891: south of it lies zone 8's margin, playable while zone 9 is closed, so it stays nameless. The borders
     * z9_linkerrand / z9_rechterrand are whole half-pages: z9_links / z9_rechts come first and cut the middle out.)
     */
    public static final List<Gebied> GEBIEDEN = List.of(
            rond("z9_boekenlegger", 5994, -984, 0, 26, Laag.GEEN_MIN, Laag.GEEN_MAX, "boek_legger", 79, 86, true, true),
            rond("z9_toren_kamer", 5782, -1360, 0, 10, 136, 150, "boek", 79, 80, false, true),
            rond("z9_doorn_kamer", 5702, -1086, 0, 8, 109, 120, "boek_doorn", 82, 83, false, true),
            rond("z9_klok", 6167, -1373, 0, 10, 114, 130, "boek", 83, 84, false, true),
            rond("z9_ballenkelder", 6174, -1134, 0, 16, 74, 89, "boek", 82, 83, false, true),
            rond("z9_spiegelwater", 5918, -1126, 0, 8, 56, 72, "boek_vouw", 81, 82, false, true),
            rond("z9_winkel", 6080, -1256, 0, 12, 86, 100, "boek", 83, 84, false, true),
            rond("z9_hol", 6166, -1241, 0, 20, 70, 92, "boek", 84, 85, false, true),
            rond("z9_vuur", 6103, -1165, 0, 8, 96, 112, "boek", 84, 85, false, true),
            rond("z9_schaak", 6180, -1250, 0, 18, 93, 108, "boek", 84, 85, false, true),
            rond("z9_toren", 5782, -1364, 0, 30, Laag.GEEN_MIN, Laag.GEEN_MAX, "boek", 79, 80, false, true),
            rond("z9_doorn", 5702, -1086, 0, 36, Laag.GEEN_MIN, Laag.GEEN_MAX, "boek_doorn", 82, 83, false, true),
            rond("z9_bigguhs", 5787, -1258, 0, 47, Laag.GEEN_MIN, Laag.GEEN_MAX, "boek", 80, 82, false, true),
            rond("z9_guhbin", 5806, -1143, 0, 38, Laag.GEEN_MIN, Laag.GEEN_MAX, "boek", 80, 81, false, true),
            rond("z9_balzaal", 6171, -1384, 0, 36, Laag.GEEN_MIN, Laag.GEEN_MAX, "boek", 83, 84, false, true),
            rond("z9_oma", 5708, -1212, 0, 30, Laag.GEEN_MIN, Laag.GEEN_MAX, "boek", 81, 82, false, true),
            rond("z9_blubs", 5711, -1313, 0, 31, Laag.GEEN_MIN, Laag.GEEN_MAX, "boek", 81, 82, false, true),
            rond("z9_kikker", 6174, -1131, 0, 34, Laag.GEEN_MIN, Laag.GEEN_MAX, "boek", 82, 83, false, true),
            doos("z9_lelijk", 5881, -1175, 5931, -1105, "boek_vouw", 81, 82, true),
            rond("z9_kast", 6072, -1262, 0, 33, Laag.GEEN_MIN, Laag.GEEN_MAX, "boek", 83, 84, false, true),
            rond("z9_alice", 6166, -1241, 0, 46, Laag.GEEN_MIN, Laag.GEEN_MAX, "boek", 84, 85, false, true),
            rond("z9_laars", 6084, -1365, 0, 34, Laag.GEEN_MIN, Laag.GEEN_MAX, "boek", 82, 83, false, true),
            rond("z9_klos", 6090, -1181, 0, 30, Laag.GEEN_MIN, Laag.GEEN_MAX, "boek", 84, 85, false, true),
            rond("z9_haag", 5702, -1086, 42, 62, Laag.GEEN_MIN, Laag.GEEN_MAX, "boek_doorn", 82, 83, false, false),
            rond("z9_inkt", 6080, -1108, 22, 64, Laag.GEEN_MIN, Laag.GEEN_MAX, "boek_inkt", 83, 85, false, false),
            doos("z9_vouw", 5905, -1465, 5975, -1035, "boek_vouw", 81, 82, false),
            doos("z9_links", 5687, -1433, 5904, -1067, "boek", 79, 81, false),
            doos("z9_rechts", 5976, -1433, 6193, -1067, "boek", 82, 84, false),
            doos("z9_linkerrand", 5637, -1483, 5904, -1017, "boek_kaft", 80, 82, false),
            doos("z9_rechterrand", 5976, -1483, 6243, -1017, "boek_kaft", 83, 86, false),
            doos("z9_boek", 5568, -1664, 6335, -891, "boek", 79, 86, false));

    public static final Map<String, BlockPos> ALLE = Map.ofEntries(
            Map.entry("z9_01_decor", new BlockPos(5782, 101, -1391)),
            Map.entry("z9_01_slotbord", new BlockPos(5778, 101, -1338)),
            Map.entry("z9_02_decor", new BlockPos(5702, 91, -1119)),
            Map.entry("z9_02_slotbord", new BlockPos(5698, 91, -1054)),
            Map.entry("z9_03_decor", new BlockPos(5787, 102, -1302)),
            Map.entry("z9_03_slotbord", new BlockPos(5783, 102, -1215)),
            Map.entry("z9_04_decor", new BlockPos(5806, 103, -1178)),
            Map.entry("z9_04_slotbord", new BlockPos(5802, 103, -1109)),
            Map.entry("z9_05_decor", new BlockPos(6171, 92, -1417)),
            Map.entry("z9_05_slotbord", new BlockPos(6167, 92, -1352)),
            Map.entry("z9_06_decor", new BlockPos(5708, 95, -1239)),
            Map.entry("z9_06_slotbord", new BlockPos(5704, 95, -1186)),
            Map.entry("z9_07_decor", new BlockPos(5711, 92, -1341)),
            Map.entry("z9_07_slotbord", new BlockPos(5707, 92, -1286)),
            Map.entry("z9_08_decor", new BlockPos(6174, 92, -1162)),
            Map.entry("z9_08_slotbord", new BlockPos(6170, 92, -1101)),
            Map.entry("z9_09_decor", new BlockPos(5906, 63, -1157)),
            Map.entry("z9_09_slotbord", new BlockPos(5902, 63, -1124)),
            Map.entry("z9_10_decor", new BlockPos(6072, 102, -1292)),
            Map.entry("z9_10_slotbord", new BlockPos(6068, 102, -1233)),
            Map.entry("z9_11_decor", new BlockPos(6166, 95, -1284)),
            Map.entry("z9_11_slotbord", new BlockPos(6162, 95, -1199)),
            Map.entry("z9_12_decor", new BlockPos(6084, 99, -1396)),
            Map.entry("z9_12_slotbord", new BlockPos(6080, 99, -1335)),
            Map.entry("z9_13_decor", new BlockPos(6090, 100, -1208)),
            Map.entry("z9_13_slotbord", new BlockPos(6086, 100, -1155)),
            Map.entry("z9_aankomst", new BlockPos(5812, 69, -868)),
            Map.entry("z9_ballenkelder", new BlockPos(6174, 83, -1134)),
            Map.entry("z9_balzaal", new BlockPos(6171, 92, -1378)),
            Map.entry("z9_bank", new BlockPos(6008, 69, -1001)),
            Map.entry("z9_bigguhs", new BlockPos(5787, 102, -1240)),
            Map.entry("z9_blubs", new BlockPos(5711, 92, -1295)),
            Map.entry("z9_boekenlegger", new BlockPos(5994, 69, -981)),
            Map.entry("z9_brug_1", new BlockPos(5939, 66, -1320)),
            Map.entry("z9_brug_2", new BlockPos(5939, 66, -1192)),
            Map.entry("z9_brug_3", new BlockPos(5939, 66, -1082)),
            Map.entry("z9_brug_noord", new BlockPos(5952, 66, -1485)),
            Map.entry("z9_brug_zuid", new BlockPos(5712, 68, -890)),
            Map.entry("z9_doorn", new BlockPos(5702, 91, -1062)),
            Map.entry("z9_doorn_kamer", new BlockPos(5702, 113, -1086)),
            Map.entry("z9_drukker", new BlockPos(5988, 69, -973)),
            Map.entry("z9_duim", new BlockPos(6232, 71, -1470)),
            Map.entry("z9_ezelsoor", new BlockPos(6196, 87, -1064)),
            Map.entry("z9_ezelsoor_onder", new BlockPos(6190, 84, -1070)),
            Map.entry("z9_grens_noord", new BlockPos(5865, 74, -1664)),
            Map.entry("z9_grens_west", new BlockPos(5577, 70, -833)),
            Map.entry("z9_grens_zuid", new BlockPos(5796, 68, -833)),
            Map.entry("z9_guhbin", new BlockPos(5806, 103, -1131)),
            Map.entry("z9_herberg", new BlockPos(5994, 69, -1004)),
            Map.entry("z9_hol", new BlockPos(6166, 85, -1241)),
            Map.entry("z9_inktpot", new BlockPos(6080, 96, -1108)),
            Map.entry("z9_inktpot_top", new BlockPos(6080, 158, -1108)),
            Map.entry("z9_kampvuur_boekenlegger", new BlockPos(5994, 69, -984)),
            Map.entry("z9_kampvuur_inktpot", new BlockPos(6062, 96, -1108)),
            Map.entry("z9_kantlijnbos", new BlockPos(5663, 92, -1220)),
            Map.entry("z9_kast", new BlockPos(6072, 102, -1240)),
            Map.entry("z9_kikker", new BlockPos(6174, 92, -1112)),
            Map.entry("z9_klok", new BlockPos(6167, 118, -1373)),
            Map.entry("z9_klos", new BlockPos(6090, 100, -1170)),
            Map.entry("z9_kwartiermeester", new BlockPos(6007, 69, -977)),
            Map.entry("z9_laars", new BlockPos(6084, 99, -1346)),
            Map.entry("z9_laars_hoed", new BlockPos(6087, 148, -1367)),
            Map.entry("z9_legger_bord", new BlockPos(5974, 69, -996)),
            Map.entry("z9_letter_e", new BlockPos(5704, 100, -1416)),
            Map.entry("z9_lezenaar", new BlockPos(5986, 69, -992)),
            Map.entry("z9_lint", new BlockPos(5918, 68, -936)),
            Map.entry("z9_noordlint", new BlockPos(5952, 69, -1480)),
            Map.entry("z9_oma", new BlockPos(5708, 95, -1196)),
            Map.entry("z9_post", new BlockPos(6015, 69, -987)),
            Map.entry("z9_rug", new BlockPos(5936, 64, -1192)),
            Map.entry("z9_schaak", new BlockPos(6180, 95, -1250)),
            Map.entry("z9_schelp", new BlockPos(5906, 63, -1140)),
            Map.entry("z9_spiegelwater", new BlockPos(5918, 63, -1126)),
            Map.entry("z9_terugportaal", new BlockPos(5976, 69, -980)),
            Map.entry("z9_theetafel", new BlockPos(6150, 95, -1220)),
            Map.entry("z9_toren", new BlockPos(5782, 101, -1346)),
            Map.entry("z9_toren_kamer", new BlockPos(5782, 141, -1360)),
            Map.entry("z9_toren_top", new BlockPos(5782, 152, -1360)),
            Map.entry("z9_vuur", new BlockPos(6103, 100, -1163)),
            Map.entry("z9_winkel", new BlockPos(6080, 94, -1256)));

    /** The arrival spot (travel map, logging in again, /tp): De Boekenlegger. */
    public static final BlockPos BOEKENLEGGER = ALLE.get("z9_boekenlegger");

    private Z9WereldPlekken() {
    }

    @Nullable
    public static BlockPos plek(@Nullable String id) {
        return id == null ? null : ALLE.get(id);
    }

    /** The area at x/y/z (first match), or null outside them. */
    @Nullable
    public static Gebied gebied(double x, double y, double z) {
        for (Gebied g : GEBIEDEN) {
            if (g.kern().bevat(x, y, z)) {
                return g;
            }
        }
        return null;
    }

    /** The area at x/z without a height (the little rooms with a y-range are skipped). */
    @Nullable
    public static Gebied gebied(double x, double z) {
        for (Gebied g : GEBIEDEN) {
            if (!g.kern().gelaagd() && g.kern().bevat(x, z)) {
                return g;
            }
        }
        return null;
    }

    /** The tale whose circle (+ marge) holds x/z, or null. */
    @Nullable
    public static Sprookje sprookje(double x, double z, double marge) {
        for (Sprookje s : SPROOKJES) {
            if (s.bevat(x, z, marge)) {
                return s;
            }
        }
        return null;
    }

    @Nullable
    public static Sprookje sprookje(String sleutel) {
        for (Sprookje s : SPROOKJES) {
            if (s.sleutel().equals(sleutel)) {
                return s;
            }
        }
        return null;
    }

    /** Safe ground: a tale's circle + {@link #MARGE}, or De Boekenlegger (the slice wezens uses this in Spawners.VERBODEN). */
    public static boolean veilig(double x, double z) {
        double dx = x - 5994.5, dz = z + 983.5;   // (the middle of De Boekenlegger = its campfire)
        return sprookje(x, z, MARGE) != null || dx * dx + dz * dz <= (26 + MARGE) * (26 + MARGE);
    }
}
