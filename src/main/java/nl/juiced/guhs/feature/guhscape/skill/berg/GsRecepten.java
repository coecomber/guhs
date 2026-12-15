package nl.juiced.guhs.feature.guhscape.skill.berg;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.annotation.Nullable;

import nl.juiced.guhs.feature.guhscape.skill.GsSkill;
import nl.juiced.guhs.feature.guhscape.skill.berg.GsRecept.Station;
import nl.juiced.guhs.feature.guhscape.skill.berg.GsRecept.Stuk;

/**
 * All recipes of Smeden and Ambacht (SKILLS.md §13 and §14): smelting bars and moulding jewellery at the oven, smithing at the anvil
 * (tier level + offset; the weapons and armour are agent gevecht's items, named by id), pottery (water barrel, wheel, kiln) and
 * cutting gems with the chisel. Levels the tables leave open (necklace / amulet of a gem, the bowl) are our own choice, noted in
 * guhscape/rapporten/RAPPORT_g3_berg.md.
 */
public final class GsRecepten {
    /** Every recipe by id, in screen order. */
    public static final Map<String, GsRecept> ALLE = new LinkedHashMap<>();

    /** Anvil: tier level and XP per bar of each metal (SKILLS.md §13 Aambeeld). */
    public static final int[] TIER_LEVEL = {1, 15, 30, 50, 70, 85, 90};
    public static final double[] XP_PER_STAAF = {12.5, 25, 37.5, 50, 62.5, 75, 90};

    /** Anvil items: kind (id part), level offset, bars, how many come out. Kinds with an own id here are ours, the rest agent gevecht's. */
    public record Smeedsel(String soort, int offset, int staven, int aantal) {
    }

    public static final List<Smeedsel> SMEEDSELS = List.of(
            new Smeedsel("dolk", 0, 1, 1), new Smeedsel("bijl", 1, 1, 1), new Smeedsel("knots", 2, 1, 1),
            new Smeedsel("houweel", 3, 2, 1), new Smeedsel("helm", 3, 1, 1), new Smeedsel("zwaard", 4, 1, 1),
            new Smeedsel("pijlpunt", 5, 1, 15), new Smeedsel("werppijlpunt", 6, 1, 10), new Smeedsel("kromzwaard", 7, 2, 1),
            new Smeedsel("langzwaard", 8, 2, 1), new Smeedsel("volhelm", 9, 2, 1), new Smeedsel("vierkant_schild", 10, 2, 1),
            new Smeedsel("strijdbijl", 11, 3, 1), new Smeedsel("kettinghemd", 12, 3, 1), new Smeedsel("vliegerschild", 13, 3, 1),
            new Smeedsel("tweehander", 14, 3, 1), new Smeedsel("beenplaten", 16, 3, 1), new Smeedsel("borstplaat", 18, 5, 1));

    /** Vadsiet: only five items, own offsets (levels 90-99). */
    public static final List<Smeedsel> VADSIET = List.of(new Smeedsel("zwaard", 0, 1, 1), new Smeedsel("volhelm", 3, 2, 1),
            new Smeedsel("vliegerschild", 5, 3, 1), new Smeedsel("beenplaten", 7, 3, 1), new Smeedsel("borstplaat", 9, 5, 1));

    static {
        // ---- smelting at the oven (Smeden) ----------------------------------------------------------------------------------------
        smelt("brons", 1, 6.2, 0, st("gs_erts_koper", 1), st("gs_erts_tin", 1));
        smelt("ijzer", 15, 12.5, 0.5, st("gs_erts_ijzer", 1));
        smelt("zilver", 20, 13.7, 0, st("gs_erts_zilver", 1));
        smelt("staal", 30, 17.5, 0, st("gs_erts_ijzer", 1), st("gs_steenkool", 2));
        smelt("goud", 40, 22.5, 0, st("gs_erts_goud", 1));
        smelt("kobalt", 50, 30, 0, st("gs_erts_kobalt", 1), st("gs_steenkool", 4));
        smelt("roosstaal", 70, 37.5, 0, st("gs_erts_roosiet", 1), st("gs_steenkool", 6));
        smelt("sterrijzer", 85, 50, 0, st("gs_erts_sterren", 1), st("gs_steenkool", 8));
        smelt("vadsiet", 90, 60, 0, st("gs_vadsietbrok", 1), st("gs_staaf_sterrijzer", 1));
        voeg(new GsRecept("smelt_vadsiet_splinters", Station.OVEN, "staven", GsSkill.SMEDEN, 90, 60, "gs_staaf_vadsiet", 1,
                List.of(st("gs_vadsietsplinter", 10), st("gs_staaf_sterrijzer", 1)), List.of(), 4, 0));

        // ---- jewellery at the oven with a mould (Ambacht) ------------------------------------------------------------------------
        sieraad("goud", "ring", 5, 15);
        sieraad("goud", "ketting", 6, 20);
        sieraad("goud", "amulet", 8, 30);
        voeg(new GsRecept("giet_guhsymbool", Station.OVEN, "sieraden", GsSkill.AMBACHT, 16, 50, "gs_guhsymbool", 1,
                List.of(st("gs_staaf_zilver", 1)), List.of("gs_mal_symbool"), 3, 0));
        int[][] lv = {{20, 22, 24}, {27, 29, 31}, {34, 40, 50}, {43, 56, 70}, {85, 87, 90}};
        double[][] xp = {{40, 55, 65}, {55, 60, 70}, {70, 75, 85}, {85, 90, 165}, {180, 200, 220}};
        String[] vormen = {"ring", "ketting", "amulet"};
        for (int g = 0; g < GsBergItems.EDELSTENEN.length; g++) {
            for (int v = 0; v < 3; v++) {
                sieraad(GsBergItems.EDELSTENEN[g], vormen[v], lv[g][v], xp[g][v]);
            }
        }

        // ---- the anvil (Smeden; hammer in your bag) ------------------------------------------------------------------------------
        for (int t = 0; t < GsBergItems.METALEN.length; t++) {
            String m = GsBergItems.METALEN[t];
            for (Smeedsel s : m.equals("vadsiet") ? VADSIET : SMEEDSELS) {
                int level = Math.min(99, TIER_LEVEL[t] + s.offset());
                voeg(new GsRecept("smeed_" + m + "_" + s.soort(), Station.AAMBEELD, m, GsSkill.SMEDEN, level, XP_PER_STAAF[t] * s.staven(),
                        "gs_" + m + "_" + s.soort(), s.aantal(), List.of(st("gs_staaf_" + m, s.staven())), List.of("gs_hamer"), 5, 0));
            }
        }

        // ---- pottery (Ambacht): wet the clay, shape it, fire it ------------------------------------------------------------------
        voeg(new GsRecept("nat_klei", Station.WATERTON, "klei", GsSkill.AMBACHT, 1, 0, "gs_zachte_klei", 1, List.of(st("gs_klei", 1)),
                List.of(), 1, 0));
        for (String v : new String[] {"pot", "kom"}) {
            voeg(new GsRecept("vorm_" + v, Station.WIEL, "klei", GsSkill.AMBACHT, 1, 6.3, "gs_ongebakken_" + v, 1,
                    List.of(st("gs_zachte_klei", 1)), List.of(), 3, 0));
        }
        for (String v : new String[] {"pot", "kom"}) {
            voeg(new GsRecept("bak_" + v, Station.POTTENOVEN, "klei", GsSkill.AMBACHT, 1, 6, "gs_" + v, 1,
                    List.of(st("gs_ongebakken_" + v, 1)), List.of(), 3, 0));
        }

        // ---- cutting gems (Ambacht; chisel on a rough gem, anywhere) -------------------------------------------------------------
        int[] slijpLv = {20, 27, 34, 43, 80};
        double[] slijpXp = {50, 67.5, 85, 107.5, 150};
        for (int g = 0; g < GsBergItems.EDELSTENEN.length; g++) {
            String e = GsBergItems.EDELSTENEN[g];
            voeg(new GsRecept("slijp_" + e, Station.BEITEL, "edelstenen", GsSkill.AMBACHT, slijpLv[g], slijpXp[g], "gs_" + e, 1,
                    List.of(st("gs_ruw_" + e, 1)), List.of("gs_beitel"), 2, 0));
        }
    }

    private GsRecepten() {
    }

    private static Stuk st(String item, int n) {
        return new Stuk(item, n);
    }

    private static void voeg(GsRecept r) {
        ALLE.put(r.id(), r);
    }

    private static void smelt(String staaf, int level, double xp, double faal, Stuk... in) {
        voeg(new GsRecept("smelt_" + staaf, Station.OVEN, "staven", GsSkill.SMEDEN, level, xp, "gs_staaf_" + staaf, 1, List.of(in),
                List.of(), 4, faal));
    }

    private static void sieraad(String steen, String vorm, int level, double xp) {
        List<Stuk> in = steen.equals("goud") ? List.of(st("gs_staaf_goud", 1)) : List.of(st("gs_staaf_goud", 1), st("gs_" + steen, 1));
        voeg(new GsRecept("giet_" + steen + "_" + vorm, Station.OVEN, "sieraden", GsSkill.AMBACHT, level, xp, "gs_" + steen + "_" + vorm, 1,
                in, List.of("gs_mal_" + vorm), 3, 0));
    }

    @Nullable
    public static GsRecept van(String id) {
        return ALLE.get(id);
    }

    /** The recipes of one station, in order. */
    public static List<GsRecept> van(Station s) {
        List<GsRecept> l = new ArrayList<>();
        for (GsRecept r : ALLE.values()) {
            if (r.station() == s) {
                l.add(r);
            }
        }
        return Collections.unmodifiableList(l);
    }

    /** The cutting recipe for this rough gem (item id), or null. */
    @Nullable
    public static GsRecept slijpVoor(String ruwId) {
        for (GsRecept r : ALLE.values()) {
            if (r.station() == Station.BEITEL && r.in().get(0).item().equals(ruwId)) {
                return r;
            }
        }
        return null;
    }

    /**
     * The chance this make fails: iron without the Smeltring 50 % (SKILLS.md §13); a gem may crack when you just reached its level
     * (25 % at the level, 0 at 15 levels above; MECHANIEK.md 4.3 "gem cutting may crush").
     */
    public static double faalKans(GsRecept r, int level, boolean smeltring) {
        if (r.station() == Station.BEITEL) {
            return Math.max(0, 0.25 * (1 - (level - r.level()) / 15.0));
        }
        if (r.faalKans() > 0 && smeltring && r.id().equals("smelt_ijzer")) {
            return 0;
        }
        return r.faalKans();
    }
}
