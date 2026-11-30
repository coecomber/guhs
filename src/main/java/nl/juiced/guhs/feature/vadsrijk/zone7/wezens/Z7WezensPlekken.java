package nl.juiced.guhs.feature.vadsrijk.zone7.wezens;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import nl.juiced.guhs.feature.vadsrijk.kern.Gebieden;
import nl.juiced.guhs.feature.vadsrijk.zone7.wereld.Z7WereldPlekken;

/**
 * EVERY coordinate of the zone-7 combat slice (wezens), Vadswatt (Het Vadswattse Land, lv 62-70). The map and its named spots are the
 * world slice's ({@link Z7WereldPlekken}); this class only picks spawn spots next to them (offsets into the fields, never on a farm
 * yard, a campfire or an NPC hub) and names them {@code z7w_*} ({@code /guhs vadsrijk z7wezens plekken}).
 * <ul>
 *   <li><b>De stille straten</b> (lv 62-64): the city inside the wall is a TOWN (safe, no spawns). Seven alleys and squares where
 *       Wijsneus' Dempers keep the silence are small areas of their own ({@link #STRATEN}, kern {@link Gebieden}, not a town):
 *       there Dempers and runaway automatons walk;</li>
 *   <li>De Zuidoever (62), De Vadshoeves (64-66), the eastern meadows along the Stoomwals' lap (64-66), the Kopermijn's surface
 *       (66-68), the Weerheuvel with its broken masts (66-68) and Het Proefveld (68-70, plus a night spot);</li>
 *   <li>one named area leader per area ({@link #LEIDERS}); safe spots ({@link #VEILIG}: the Noordhaven, the farm yards, the mine
 *       entrance, the zeppelin wreck);</li>
 *   <li>the field bosses: De Ontspoorde Stoomwals (its depot {@code stoomwals_1} and its lap {@code stoomwals_1..7}) and De
 *       Vonkenkoningin (the Grote Teslatoren).</li>
 * </ul>
 * Open-air spawners find the ground themselves, so the heights here are only a hint.
 */
public final class Z7WezensPlekken {
    private Z7WezensPlekken() {
    }

    /** All spots of this slice (id -> block), in a stable order (dev command). */
    public static final Map<String, BlockPos> POI = new LinkedHashMap<>();

    /** A spot of the world slice moved by (dx, dz), registered under our own id. */
    static BlockPos w(String id, String wereld, int dx, int dz, int x, int y, int z) {
        BlockPos b = Z7WereldPlekken.plek(wereld);
        BlockPos r = b != null ? b.offset(dx, 0, dz) : new BlockPos(x, y, z);
        POI.put(id, r);
        return r;
    }

    static BlockPos w(String id, int x, int y, int z) {
        BlockPos r = new BlockPos(x, y, z);
        POI.put(id, r);
        return r;
    }

    public static boolean inZone(double x, double z) {
        return Z7WereldPlekken.inTegels(x, z);
    }

    // ---- areas -------------------------------------------------------------------------------------------------------------------

    /** A spawn area with its level band. */
    public record Band(String id, int minLevel, int maxLevel) {
    }

    public static final List<Band> GEBIEDEN = List.of(new Band("straten", 62, 64), new Band("zuidoever", 62, 63), new Band("hoeves", 64, 66),
            new Band("weiden", 64, 66), new Band("kopermijn", 66, 68), new Band("weerheuvel", 66, 68), new Band("proefveld", 68, 70));

    @Nullable
    public static Band gebied(String id) {
        for (Band g : GEBIEDEN) {
            if (g.id().equals(id)) {
                return g;
            }
        }
        return null;
    }

    /** A spawn spot: id, area, centre, radius. */
    public record Regio(String id, String gebied, BlockPos centrum, int straal) {
    }

    public static final List<Regio> REGIOS = new ArrayList<>();

    /** A silent street: kern area {@code z7_stil_<naam>} (not a town) around a city spot. */
    public record Straat(String naam, BlockPos centrum, int straal) {
        public String gebiedId() {
            return "z7_stil_" + naam;
        }
    }

    public static final List<Straat> STRATEN = new ArrayList<>();
    public static final int STRAAT_STRAAL = 16, STRAAT_SPAWN = 11;

    /** Leaders: name -> spot. */
    public static final Map<String, BlockPos> LEIDERS = new LinkedHashMap<>();

    /** A safe spot: creatures forget the fight there and never spawn. */
    public record Veilig(String naam, BlockPos centrum, int straal) {
    }

    public static final List<Veilig> VEILIG = new ArrayList<>();

    /** The proefveld night spot (more Vonkwezens, only at night). */
    public static BlockPos PROEF_NACHT;
    public static final int PROEF_NACHT_STRAAL = 12;

    // ---- bosses ------------------------------------------------------------------------------------------------------------------
    /** De Ontspoorde Stoomwals: its depot (arena centre, where it appears), the door, the board, and its lap. */
    public static BlockPos STOOMWALS, STOOMWALS_DEUR, STOOMWALS_BORD;
    public static final int STOOMWALS_STRAAL = 30;
    /** The fight circle around where the Stoomwals was stopped (it fights where you catch it). */
    public static final int STOOMWALS_GEVECHT = 26;
    public static final List<BlockPos> STOOMWALS_RONDE = new ArrayList<>();
    /** De Vonkenkoningin at the Grote Teslatoren. */
    public static BlockPos VONKENKONINGIN, VONKENKONINGIN_DEUR, VONKENKONINGIN_BORD;
    public static final int VONKENKONINGIN_STRAAL = 24;

    private static void r(String gebied, int n, BlockPos c, int straal) {
        String id = "z7w_mobs_" + gebied + "_" + n;
        POI.put(id, c);
        REGIOS.add(new Regio(id, gebied, c, straal));
    }

    private static void straat(String naam, String wereld, int x, int z) {
        BlockPos c = w("z7w_straat_" + naam, wereld, 0, 0, x, 64, z);
        STRATEN.add(new Straat(naam, c, STRAAT_STRAAL));
        r("straten", STRATEN.size(), c, STRAAT_SPAWN);
    }

    static {
        // the silent streets (inside the town; each its own small non-town area)
        straat("pijpensteeg", "pijpensteeg", 3872, -1740);
        straat("glazen_passage", "glazen_passage", 3840, -1986);
        straat("tweelinghof", "plein_tweelinghof", 3675, -1898);
        straat("spoelplein", "plein_spoelplein", 3930, -2046);
        straat("ertsplein", "plein_ertsplein", 3819, -2137);
        straat("spiraalplein", "plein_spiraalplein", 4000, -1951);
        straat("kraanplein", "plein_kraanplein", 3689, -1789);
        // De Zuidoever (the bank between the canal and the city wall; never at the bridge or the campfire)
        r("zuidoever", 1, w("z7w_oever_1", 3660, 64, -1636), 10);
        r("zuidoever", 2, w("z7w_oever_2", 3965, 64, -1640), 10);
        r("zuidoever", 3, w("z7w_oever_3", 4185, 64, -1636), 10);
        r("zuidoever", 4, w("z7w_oever_4", 4380, 64, -1640), 10);
        // De Vadshoeves (the fields between the farms)
        r("hoeves", 1, w("z7w_hoeves_1", 4040, 64, -2200), 11);
        r("hoeves", 2, w("z7w_hoeves_2", 4205, 64, -2212), 11);
        r("hoeves", 3, w("z7w_hoeves_3", 4340, 64, -2100), 11);
        r("hoeves", 4, w("z7w_hoeves_4", 4135, 64, -2165), 10);   // (1.11.4: was 4085, inside the town box: nothing ever spawned)
        // the eastern meadows along the Stoomwals' lap
        r("weiden", 1, w("z7w_weiden_1", 4250, 66, -1960), 12);
        r("weiden", 2, w("z7w_weiden_2", 4300, 66, -1800), 12);
        r("weiden", 3, w("z7w_weiden_3", 4180, 64, -1830), 11);
        // De Kopermijn's surface (the cave itself is the kerker slice's run)
        r("kopermijn", 1, w("z7w_koper_1", 3660, 66, -2340), 10);
        r("kopermijn", 2, w("z7w_koper_2", 3750, 66, -2420), 10);
        r("kopermijn", 3, w("z7w_koper_3", 3742, 66, -2336), 10);
        // the Weerheuvel and the broken masts on the north road
        r("weerheuvel", 1, w("z7w_weer_1", "weerheuvel", -25, 25, 3990, 78, -2300), 10);
        r("weerheuvel", 2, w("z7w_weer_2", "weerheuvel", 45, -35, 4060, 74, -2360), 10);
        r("weerheuvel", 3, w("z7w_weer_3", 3960, 70, -2390), 10);
        // Het Proefveld (craters, launch pads; far enough from the Teslatoren arena)
        r("proefveld", 1, w("z7w_proef_1", 4200, 64, -2280), 11);
        r("proefveld", 2, w("z7w_proef_2", 4250, 64, -2372), 11);
        r("proefveld", 3, w("z7w_proef_3", 4300, 64, -2258), 11);
        r("proefveld", 4, w("z7w_proef_4", 4160, 64, -2240), 10);
        PROEF_NACHT = w("z7w_proef_nacht", 4232, 64, -2300);
        // the leaders
        LEIDERS.put("snor", w("z7w_leider_snor", "glazen_passage", 6, -4, 3846, 64, -1990));
        LEIDERS.put("kever_ketel", w("z7w_leider_kever_ketel", 4100, 64, -1640));
        LEIDERS.put("ouwe_ploeg", w("z7w_leider_ouwe_ploeg", 4180, 64, -2240));
        LEIDERS.put("boorbaas_bram", w("z7w_leider_boorbaas_bram", 3712, 66, -2352));
        LEIDERS.put("flits", w("z7w_leider_flits", 4292, 64, -2300));
        // safe spots outside the town (the town itself is safe by kern's area rule)
        veilig("noordhaven", "noordhaven", 64);
        veilig("raderhoeve", "raderhoeve", 20);
        veilig("knabbelhoeve", "knabbelhoeve", 20);
        veilig("pluishoeve", "pluishoeve", 20);
        veilig("wortelhoeve", "wortelhoeve", 20);
        veilig("kaaskassen", "boerderij_kaaskassen", 18);
        veilig("scheerstal", "boerderij_scheerstal", 18);
        veilig("oogsters", "boerderij_oogsters", 18);
        veilig("plantagebakken", "boerderij_plantagebakken", 18);
        veilig("kopermijn_ingang", "kopermijn_ingang", 14);
        veilig("zeppelinwrak", "zeppelinwrak", 12);
        veilig("brughoofd", "brughoofd", 20);
        // the field bosses
        STOOMWALS = w("z7w_stoomwals", "stoomwals_1", 0, 0, 4120, 67, -2040);
        STOOMWALS_DEUR = w("z7w_stoomwals_deur", "stoomwals_1", 0, 22, 4120, 66, -2018);
        STOOMWALS_BORD = w("z7w_stoomwals_bord", "stoomwals_1", -3, 24, 4117, 66, -2016);
        for (int i = 1; i <= 7; i++) {
            BlockPos b = Z7WereldPlekken.plek("stoomwals_" + i);
            if (b != null) {
                STOOMWALS_RONDE.add(b);
            }
        }
        if (STOOMWALS_RONDE.isEmpty()) {
            STOOMWALS_RONDE.add(STOOMWALS);
        }
        VONKENKONINGIN = w("z7w_vonkenkoningin", "teslatoren", 0, 0, 4170, 64, -2345);
        VONKENKONINGIN_DEUR = w("z7w_vonkenkoningin_deur", "teslatoren", 0, 22, 4170, 64, -2323);
        VONKENKONINGIN_BORD = w("z7w_vonkenkoningin_bord", "teslatoren", -3, 24, 4167, 64, -2321);
    }

    private static void veilig(String naam, String wereld, int straal) {
        BlockPos b = Z7WereldPlekken.plek(wereld);
        if (b != null) {
            POI.put("z7w_veilig_" + naam, b);
            VEILIG.add(new Veilig(naam, b, straal));
        }
    }

    /** One of our safe spots (farm yards, the harbour, the mine entrance...)? */
    public static boolean veiligPlek(double x, double z) {
        if (!inZone(x, z)) {
            return false;
        }
        for (Veilig v : VEILIG) {
            double dx = x - v.centrum().getX(), dz = z - v.centrum().getZ();
            if (dx * dx + dz * dz <= (double) v.straal() * v.straal()) {
                return true;
            }
        }
        return false;
    }

    /** A safe spot of ours, or a town area of kern (the city outside the silent streets)? */
    public static boolean veilig(double x, double y, double z) {
        if (!inZone(x, z)) {
            return false;
        }
        if (veiligPlek(x, z)) {
            return true;
        }
        Gebieden.Gebied g = Gebieden.op(x, y, z);
        return g != null && g.stad();
    }

    /** The silent street at x/z, or null. */
    @Nullable
    public static Straat straat(double x, double z) {
        for (Straat s : STRATEN) {
            double dx = x - (s.centrum().getX() + 0.5), dz = z - (s.centrum().getZ() + 0.5);
            if (dx * dx + dz * dz <= (double) s.straal() * s.straal()) {
                return s;
            }
        }
        return null;
    }

    /** Adds the silent streets to kern's areas (in front of the town; from Z7WezensRegistry after the world slice's areas). */
    public static void straatGebieden() {
        for (Straat s : STRATEN) {
            int cx = s.centrum().getX(), cz = s.centrum().getZ(), r = s.straal();
            Gebieden.voegVooraan(new Gebieden.Gebied(s.gebiedId(), cx - r, cz - r, cx + r, cz + r, 62, 64, false).metRing(cx, cz, 0, r));
        }
    }

    /** A tp spot per area (dev command) plus the bosses. */
    public static Map<String, BlockPos> tpPlekken() {
        Map<String, BlockPos> m = new LinkedHashMap<>();
        for (Regio r : REGIOS) {
            m.putIfAbsent(r.gebied(), r.centrum().above(2));
        }
        for (Straat s : STRATEN) {
            m.put("straat_" + s.naam(), s.centrum().above(1));
        }
        m.put("proefnacht", PROEF_NACHT.above(2));
        m.put("stoomwals", STOOMWALS_DEUR.above(1));
        m.put("vonkenkoningin", VONKENKONINGIN_DEUR.above(1));
        LEIDERS.forEach((n, b) -> m.put("leider_" + n, b.above(2)));
        return m;
    }
}
