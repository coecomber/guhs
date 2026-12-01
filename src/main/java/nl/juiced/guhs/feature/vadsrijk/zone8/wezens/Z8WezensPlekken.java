package nl.juiced.guhs.feature.vadsrijk.zone8.wezens;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import nl.juiced.guhs.feature.vadsrijk.indeling.VadsrijkZones;
import nl.juiced.guhs.feature.vadsrijk.kern.Gebieden;
import nl.juiced.guhs.feature.vadsrijk.zone8.wereld.Z8WereldPlekken;

/**
 * Every spot of the zone-8 creatures. Spots hang on the world slice's spots ({@link Z8WereldPlekken}: id + an offset), so they move
 * along when poi8 writes the real map; open-air spawners find the ground themselves, the heights are only a hint. Where what lives:
 * VERHAAL 13b.
 * <ul>
 *   <li>Het Hertenbos (74-76, outside the palisade): Bokjes + Stekelvarkens, a few Bokjes loose in Het Ridderrijk;</li>
 *   <li>De Ridderakkers (76-78): Mokkende Mollen on the eight fields only; Piekeniers + Schilddragers on the slope north of the Beer's land
 *       gate and at the edges of the fields;</li>
 *   <li>De Ridderkust (76-78): Boze Meeuwen on the sand of the beach;</li>
 *   <li>Het Jachtbos (78-80): Everzwijnen, some Stekelvarkens; De Kroonheuvel (78-80): Harnasjes round the ruin;</li>
 *   <li>Het Dassenland (80-82, east of the Zijdebeek): all four knechten.</li>
 * </ul>
 * Nothing in a town area (four castles, the tournament field, De Driesprong), at a post, the Vijfde Burcht, the pension, the sword, the
 * bald hill of the Reus, the raid square, a campfire (kern) or within 5 of a path (kern).
 */
public final class Z8WezensPlekken {
    private Z8WezensPlekken() {
    }

    /** What ground a spawner's creatures may stand on (nothing on roofs, branches, tracks, stands or bridges). */
    public enum Bodem {
        GRAS, ZAND, AKKER, RUINE
    }

    /** A spawn spot: id, area id (kern), level band, ground, centre, radius, and what lives there (kind -> how many). */
    public record Regio(String id, String gebied, int minLevel, int maxLevel, Bodem bodem, BlockPos centrum, int straal, Map<String, Integer> wezens) {
    }

    public static final List<Regio> REGIOS = new ArrayList<>();

    /** A named leader: kind, level, ground, spot. */
    public record Leider(String naam, String soort, int level, Bodem bodem, BlockPos plek) {
    }

    public static final List<Leider> LEIDERS = new ArrayList<>();

    /** A safe spot: creatures never spawn there and forget the fight. */
    public record Veilig(String plek, BlockPos centrum, int straal) {
    }

    public static final List<Veilig> VEILIG = new ArrayList<>();
    /** All spots of this slice (dev command, tests). */
    public static final Map<String, BlockPos> POI = new LinkedHashMap<>();

    /** The eight fields (the moles live on those only): poi id -> half the short side (radius that surely lies on the field). */
    public static final List<String> AKKERS = List.of("z8_akker_1", "z8_akker_2", "z8_akker_3", "z8_akker_4", "z8_akker_5", "z8_akker_6", "z8_akker_7", "z8_akker_8");

    private static BlockPos w(String plek, int dx, int dz) {
        BlockPos b = Z8WereldPlekken.plek(plek);
        if (b == null) {
            throw new IllegalStateException("no spot " + plek + " in Z8WereldPlekken");
        }
        return b.offset(dx, 0, dz);
    }

    private static void r(String id, String gebied, Bodem bodem, BlockPos c, int straal, Object... wezens) {
        Z8WereldPlekken.Gebied g = Z8WereldPlekken.GEBIEDEN.stream().filter(x -> x.id().equals(gebied)).findFirst().orElseThrow();
        Map<String, Integer> m = new LinkedHashMap<>();
        for (int i = 0; i + 1 < wezens.length; i += 2) {
            m.put((String) wezens[i], (Integer) wezens[i + 1]);
        }
        int min = g.minLevel(), max = g.maxLevel();
        if (gebied.equals("z8_rijk")) {   // (the loose ones between the areas: the whole zone has no single level)
            min = 74;
            max = 77;
        }
        POI.put("z8w_" + id, c);
        REGIOS.add(new Regio("z8w_" + id, gebied, min, max, bodem, c, straal, Map.copyOf(m)));
    }

    private static void leider(String naam, String soort, int lv, Bodem bodem, BlockPos c) {
        POI.put("z8w_leider_" + naam, c);
        LEIDERS.add(new Leider(naam, soort, lv, bodem, c));
    }

    /** Draak met heimwee (its spot id comes with the bazen slice; until then the agreed place). */
    private static BlockPos draak() {
        BlockPos b = Z8WereldPlekken.plek("z8_draak");
        return b != null ? b : new BlockPos(5236, 74, -726);
    }

    private static void veilig(String plek, int straal) {
        BlockPos b = Z8WereldPlekken.plek(plek);
        if (b != null) {
            VEILIG.add(new Veilig(plek, b, straal));
        }
    }

    static {
        // Het Hertenbos: east of the gate, south, and north of the palisade (hq02a: 4 bosdieren)
        r("hertenbos_1", "z8_hertenbos", Bodem.GRAS, w("z8_hert_poort", 70, -20), 14, "bokje", 3, "stekelvark", 3);
        r("hertenbos_2", "z8_hertenbos", Bodem.GRAS, w("z8_hert_poort", 108, 40), 14, "bokje", 3, "stekelvark", 3);
        r("hertenbos_3", "z8_hertenbos", Bodem.GRAS, w("z8_hert_poort", 60, 80), 14, "bokje", 3, "stekelvark", 2);
        r("hertenbos_4", "z8_hertenbos", Bodem.GRAS, w("z8_hert", 30, -160), 14, "bokje", 3, "stekelvark", 2);
        r("hertenbos_5", "z8_hertenbos", Bodem.GRAS, w("z8_hert", 120, -120), 14, "bokje", 2, "stekelvark", 2);
        // loose Bokjes in the hills between the Hert and the Zwaan
        r("rijk_1", "z8_rijk", Bodem.GRAS, w("z8_zwaard", -44, -86), 14, "bokje", 3);
        r("rijk_2", "z8_rijk", Bodem.GRAS, w("z8_zwaard", 216, 20), 14, "bokje", 3);
        // Het Jachtbos (s09: 6 boars; the basket lies in the middle)
        r("jachtbos_1", "z8_jachtbos", Bodem.GRAS, w("z8_jachtbos", -38, 8), 12, "everzwijn", 4, "stekelvark", 2);
        r("jachtbos_2", "z8_jachtbos", Bodem.GRAS, w("z8_jachtbos", 52, 12), 12, "everzwijn", 4, "stekelvark", 2);
        r("jachtbos_3", "z8_jachtbos", Bodem.GRAS, w("z8_jachtbos", 14, 40), 12, "everzwijn", 3);
        // the beach east of De Berenkuil (be2: 4 gulls)
        r("strand_1", "z8_kust", Bodem.ZAND, w("z8_strand", -120, 0), 16, "meeuw", 3);
        r("strand_2", "z8_kust", Bodem.ZAND, w("z8_strand", -50, 0), 16, "meeuw", 3);
        r("strand_3", "z8_kust", Bodem.ZAND, w("z8_strand", 20, 0), 16, "meeuw", 3);
        r("strand_4", "z8_kust", Bodem.ZAND, w("z8_strand", 100, 0), 16, "meeuw", 3);
        // the eight fields (be2: 3 onions, 0.6 each): moles on farmland only
        for (int i = 0; i < AKKERS.size(); i++) {
            Z8WereldPlekken.Gebied g = Z8WereldPlekken.gebied(w(AKKERS.get(i), 0, 0).getX(), w(AKKERS.get(i), 0, 0).getZ());
            String gebied = g == null || g.stad() ? "z8_velden" : g.id();
            r("akker_" + (i + 1), gebied, Bodem.AKKER, w(AKKERS.get(i), 0, 0), 16, "mol", 3);
        }
        // the slope north of the Beer's land gate, up to the fields (hq02c: 5 knechten, 8 at once)
        r("helling_1", "z8_velden", Bodem.GRAS, w("z8_beer_poort", 12, -38), 12, "piekenier", 3, "schilddrager", 2);
        r("helling_2", "z8_velden", Bodem.GRAS, w("z8_beer_poort", 52, -48), 13, "piekenier", 2, "schilddrager", 3);
        r("helling_3", "z8_velden", Bodem.GRAS, w("z8_beer_poort", 16, -78), 13, "piekenier", 2, "schilddrager", 2);
        // ... and the edges of the fields
        r("akkerrand_1", "z8_velden", Bodem.GRAS, w("z8_akker_3", -10, 46), 12, "piekenier", 2, "schilddrager", 1);
        r("akkerrand_2", "z8_velden", Bodem.GRAS, w("z8_akker_5", 76, 10), 12, "piekenier", 1, "schilddrager", 2);
        // Het Dassenland, from the toll bridge to the Dassenburcht (hq04: 6 knechten, 8 at once)
        r("dassen_1", "z8_dassenland", Bodem.GRAS, w("z8_tolbrug", 64, 26), 13, "piekenier", 2, "plopschutter", 2, "trommelaar", 1);
        r("dassen_2", "z8_dassenland", Bodem.GRAS, w("z8_tolbrug", 92, -22), 13, "schilddrager", 2, "plopschutter", 2, "trommelaar", 1);
        r("dassen_3", "z8_dassenland", Bodem.GRAS, w("z8_tolbrug", 84, 84), 13, "piekenier", 2, "schilddrager", 2, "trommelaar", 1);
        r("dassen_4", "z8_dassenland", Bodem.GRAS, w("z8_post_schildwacht", -46, 56), 13, "piekenier", 2, "plopschutter", 2);
        r("dassen_5", "z8_dassenland", Bodem.GRAS, w("z8_post_schildwacht", 80, 60), 13, "schilddrager", 2, "plopschutter", 2, "trommelaar", 1);
        r("dassen_6", "z8_dassenland", Bodem.GRAS, w("z8_das_achter", 60, 110), 13, "piekenier", 2, "plopschutter", 2);
        // De Kroonheuvel, round the ruin (the kerker below is the kerker slice's)
        r("kroon_1", "z8_kroonheuvel", Bodem.RUINE, w("z8_kroonruine", -18, -42), 9, "harnasje", 3);
        r("kroon_2", "z8_kroonheuvel", Bodem.RUINE, w("z8_kroonruine", 40, -36), 11, "harnasje", 3);
        r("kroon_3", "z8_kroonheuvel", Bodem.RUINE, w("z8_kroonruine", 48, 10), 11, "harnasje", 2);
        // the named leaders
        leider("bokkenbaas", "bokje", 77, Bodem.GRAS, w("z8_hert_poort", 86, 10));
        leider("oude_stekel", "stekelvark", 77, Bodem.GRAS, w("z8_hert", 80, -140));
        leider("mopperbeer", "everzwijn", 81, Bodem.GRAS, w("z8_jachtbos", 8, 22));
        leider("kapitein_kraai", "meeuw", 79, Bodem.ZAND, w("z8_strand", 60, 0));
        leider("mol_modder", "mol", 79, Bodem.AKKER, w("z8_akker_7", 8, 0));
        leider("korporaal_kom", "piekenier", 79, Bodem.GRAS, w("z8_beer_poort", 34, -62));
        leider("tamboer", "trommelaar", 83, Bodem.GRAS, w("z8_tolbrug", 108, 34));
        leider("leeg_blik", "harnasje", 81, Bodem.RUINE, w("z8_kroonruine", 6, -50));
        // safe spots outside the towns
        for (String post : List.of("honing", "wacht", "thee", "boot", "boomhut", "kapel", "tol", "schildwacht")) {
            veilig("z8_post_" + post, 20);
        }
        veilig("z8_mol_heuvel", 30);
        veilig("z8_mol_stamp_1", 8);
        veilig("z8_mol_stamp_2", 8);
        veilig("z8_mol_stamp_3", 8);
        veilig("z8_pension", 36);
        veilig("z8_zwaard", 18);
        veilig("z8_reus", 36);
        VEILIG.add(new Veilig("z8_draak", draak(), 30));   // (slice kerker/bazen: nothing within 26 of either field boss)
        veilig("z8_opstelplaats", 30);
        veilig("z8_kroonruine", 14);
        veilig("z8_jachtbos_mand", 6);
        veilig("z8_valkenklif", 12);
        veilig("z8_grensheuvel", 14);
        veilig("z8_weegschaal", 20);
        veilig("z8_beer_poort", 20);
        veilig("z8_tolbrug", 16);
        veilig("z8_zeephelling", 24);
        veilig("z8_finish", 24);
        veilig("z8_lange_baan_eind", 14);
        veilig("z8_zwaan_oever", 20);
    }

    public static boolean inZone(double x, double y, double z) {
        return VadsrijkZones.zoneVan(x, y, z) == VadsrijkZones.Zone.Z8;
    }

    /** One of our safe spots? (Flat.) */
    public static boolean veiligPlek(double x, double z) {
        for (Veilig v : VEILIG) {
            double dx = x - v.centrum().getX() - 0.5, dz = z - v.centrum().getZ() - 0.5;
            if (dx * dx + dz * dz <= (double) v.straal() * v.straal()) {
                return true;
            }
        }
        return false;
    }

    /** A safe spot of ours, or a town area, in zone 8? */
    public static boolean veilig(double x, double y, double z) {
        if (!inZone(x, y, z)) {
            return false;
        }
        Gebieden.Gebied g = Gebieden.op(x, y, z);
        return veiligPlek(x, z) || g != null && g.stad();
    }

    /** The spot a creature kind is hunted at: the area's spots with it (trackers of the story slice: the first). */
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
