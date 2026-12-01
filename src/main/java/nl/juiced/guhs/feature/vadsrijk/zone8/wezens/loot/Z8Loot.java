package nl.juiced.guhs.feature.vadsrijk.zone8.wezens.loot;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import nl.juiced.guhs.feature.vadsrijk.kern.Element;
import nl.juiced.guhs.feature.vadsrijk.kern.Haken;
import nl.juiced.guhs.feature.vadsrijk.kern.Stat;
import nl.juiced.guhs.feature.vadsrijk.kern.Stats;
import nl.juiced.guhs.feature.vadsrijk.kern.klasse.Klassen;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.BasisType;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.BasisTypes;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.DropBalans;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.LootBundel;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.LootTabel;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.LootTabellen;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.Slot;
import nl.juiced.guhs.feature.vadsrijk.zone2.systemen.Kristallen;
import nl.juiced.guhs.feature.vadsrijk.zone3.systemen.GoudenVeren;
import nl.juiced.guhs.feature.vadsrijk.zone7.wezens.loot.Z7Loot;
import nl.juiced.guhs.feature.vadsrijk.zone8.wezens.mob.Z8Wezen;

/**
 * Zone-8 loot (lv 74-82; items {@code guhs:vr_z8_mob_<id>}, weapons {@code guhs:vr_z8_<id>}), about 8 % above zone 7 (which is 8 % above
 * zone 6):
 * <ul>
 *   <li>three class sets, classic knight's plate in the colours of an order: <b>Beer</b> (Ridder), <b>Hert</b> (Jager), <b>Zwaan</b>
 *       (Magier), 6 pieces each, from the creatures ({@code z8wezens:<naam>}, {@code _elite});</li>
 *   <li><b>Toernooi</b> (4, the field bosses: table {@code z8sets:toernooi} for the bazen slice) and <b>Kroonwacht</b> (6, the dungeon:
 *       {@code z8wezens:kroonwacht} for the kerker slice; not in the open world, ZonePools leaves it out);</li>
 *   <li>5 jewellery, 6 weapons (one per specialisation style), zone 7's crystals (Kopergroen, Vonkkwarts), Gouden Veren from leaders.</li>
 * </ul>
 * Crafted gear stays at cap 80 / T7, so these drops are above it (a decision, BOUWPLAN 1.5).
 */
public final class Z8Loot {
    public static final Map<String, Slot> STUKKEN = new LinkedHashMap<>();
    public static final List<String> BEER = List.of("beerhelm", "beerkuras", "beerbroek", "beerlaarzen", "beerwanten", "beermantel");
    public static final List<String> HERT = List.of("herthelm", "hertkuras", "hertbroek", "hertlaarzen", "hertwanten", "hertmantel");
    public static final List<String> ZWAAN = List.of("zwaanhelm", "zwaankuras", "zwaanbroek", "zwaanlaarzen", "zwaanwanten", "zwaanmantel");
    public static final List<String> TOERNOOI = List.of("toernooiwanten", "toernooicape", "toernooiarmband", "toernooilaarzen");
    public static final List<String> KROONWACHT = List.of("kroonhelm", "kroonharnas", "kroonbroek", "kroonlaarzen", "kroonhandschoenen", "krooncape");
    public static final List<String> SIERADEN = List.of("ridderring", "zegelring", "wapenketting", "zwaanoorbel", "lintarmband");
    /** The set tables other slices roll on (by string). */
    public static final String TABEL_KROONWACHT = "z8wezens:kroonwacht", TABEL_TOERNOOI = "z8sets:toernooi";

    static {
        Slot[] zes = {Slot.HOOFD, Slot.BORST, Slot.BENEN, Slot.VOETEN, Slot.HANDSCHOENEN, Slot.CAPE};
        for (int i = 0; i < 6; i++) {
            STUKKEN.put(BEER.get(i), zes[i]);
            STUKKEN.put(HERT.get(i), zes[i]);
            STUKKEN.put(ZWAAN.get(i), zes[i]);
            STUKKEN.put(KROONWACHT.get(i), zes[i]);
        }
        STUKKEN.put("toernooiwanten", Slot.HANDSCHOENEN);
        STUKKEN.put("toernooicape", Slot.CAPE);
        STUKKEN.put("toernooiarmband", Slot.ARMBAND);
        STUKKEN.put("toernooilaarzen", Slot.VOETEN);
        STUKKEN.put("ridderring", Slot.RING);
        STUKKEN.put("zegelring", Slot.RING);
        STUKKEN.put("wapenketting", Slot.KETTING);
        STUKKEN.put("zwaanoorbel", Slot.OORBEL);
        STUKKEN.put("lintarmband", Slot.ARMBAND);
    }

    public static final String TOERNOOIZWAARD = "toernooizwaard", GOEDENDAG = "goedendag", GEWEIBOOG = "geweiboog", PLOPKRUISBOOG = "plopkruisboog",
            ZWANENSTAF = "zwanenstaf", MINNESTAF = "minnestaf";
    public static final List<String> WAPENS = List.of(TOERNOOIZWAARD, GOEDENDAG, GEWEIBOOG, PLOPKRUISBOOG, ZWANENSTAF, MINNESTAF);
    /** Which specialisation style each weapon is made for (tooltip {@code vadsrijk.z6wezens.spec.<spec>}, shared since zone 6). */
    public static final Map<String, String> SPEC = Map.of(TOERNOOIZWAARD, "schildridder", GOEDENDAG, "reuzenkussen", GEWEIBOOG, "scherpschutter", PLOPKRUISBOOG,
            "strikkenzetter", ZWANENSTAF, "sterrenwever", MINNESTAF, "zegenzanger");

    private Z8Loot() {
    }

    public static String itemId(String basis) {
        return "guhs:vr_z8_mob_" + basis;
    }

    private static void voegToe(Stats basis, Stats groei, Object... extra) {
        for (int i = 0; i + 1 < extra.length; i += 2) {
            Stat s = (Stat) extra[i];
            double v = ((Number) extra[i + 1]).doubleValue();
            basis.plus(s, v);
            groei.plus(s, v * (s.hoofd() ? BasisType.hoofdGroei(s) : 0.06));
        }
    }

    private static BasisType harnas(String id, double vd, double vads, Object... extra) {
        Stats basis = Stats.van(Stat.VERDEDIGING, vd, Stat.VADS, vads);
        Stats groei = Stats.van(Stat.VERDEDIGING, vd * 0.25, Stat.VADS, vads * 0.2);
        voegToe(basis, groei, extra);
        return new BasisType(id, itemId(id), STUKKEN.get(id), "harnas", null, Element.GEEN, 0, 0, basis, groei, 3);
    }

    private static BasisType virtueel(String id, Object... stats) {
        Slot s = STUKKEN.get(id);
        String soort = s == Slot.HANDSCHOENEN ? "handschoenen" : s == Slot.CAPE ? "cape" : "sieraad";
        Stats basis = new Stats(), groei = new Stats();
        voegToe(basis, groei, stats);
        return new BasisType(id, itemId(id), s, soort, null, Element.GEEN, 0, 0, basis, groei, 3);
    }

    private static void wapen(String id, String soort, String klasse, Element e, double schade, double perLevel, Stats basis, Stats groei) {
        BasisTypes.registreer(BasisType.wapen(id, "guhs:vr_z8_" + id, soort, klasse, e, schade, perLevel, basis, groei, 3));
    }

    private static void stuk(String id, double vd, double vads, Object... extra) {
        BasisTypes.registreer(STUKKEN.get(id).harnas() ? harnas(id, vd, vads, extra) : virtueel(id, extra));
    }

    /** From Z8WezensRegistry.register. */
    public static void basisTypes() {
        // Beer (Ridder): broad plate, round ears
        stuk("beerhelm", 27, 78, Stat.KRACHT, 10, Stat.VERDEDIGING, 7);
        stuk("beerkuras", 43, 127, Stat.KRACHT, 13, Stat.VERDEDIGING, 12);
        stuk("beerbroek", 37, 108, Stat.KRACHT, 12, Stat.VADS, 40);
        stuk("beerlaarzen", 23, 70, Stat.KRACHT, 8, Stat.LOOPSNELHEID, 6);
        stuk("beerwanten", 0, 0, Stat.VERDEDIGING, 15, Stat.KRACHT, 12);
        stuk("beermantel", 0, 0, Stat.VADS, 74, Stat.ELEMENTWEERSTAND, 7, Stat.KRACHT, 5);
        // Hert (Jager): light plate, antlers and leaves
        stuk("herthelm", 25, 74, Stat.BEHENDIGHEID, 13, Stat.KRITIEK, 2);
        stuk("hertkuras", 40, 121, Stat.BEHENDIGHEID, 15, Stat.VERDEDIGING, 8);
        stuk("hertbroek", 34, 104, Stat.BEHENDIGHEID, 13, Stat.KRITIEK, 3);
        stuk("hertlaarzen", 22, 68, Stat.BEHENDIGHEID, 8, Stat.LOOPSNELHEID, 7);
        stuk("hertwanten", 0, 0, Stat.VERDEDIGING, 10, Stat.BEHENDIGHEID, 12, Stat.KRITIEKSCHADE, 6);
        stuk("hertmantel", 0, 0, Stat.VADS, 68, Stat.AANVALSSNELHEID, 3, Stat.BEHENDIGHEID, 6);
        // Zwaan (Magier): polished white plate with down
        stuk("zwaanhelm", 25, 74, Stat.WIJSHEID, 14, Stat.ELEMENTSCHADE, 5);
        stuk("zwaankuras", 40, 121, Stat.WIJSHEID, 17, Stat.HEALKRACHT, 9);
        stuk("zwaanbroek", 33, 105, Stat.WIJSHEID, 14, Stat.ELEMENTWEERSTAND, 6);
        stuk("zwaanlaarzen", 22, 68, Stat.WIJSHEID, 11, Stat.COOLDOWNREDUCTIE, 3);
        stuk("zwaanwanten", 0, 0, Stat.WIJSHEID, 11, Stat.ELEMENTSCHADE, 6, Stat.VERDEDIGING, 10);
        stuk("zwaanmantel", 0, 0, Stat.VADS, 68, Stat.HEALKRACHT, 10, Stat.WIJSHEID, 6);
        // Toernooi (field bosses): rusty, waiting for its turn for three hundred years
        stuk("toernooiwanten", 0, 0, Stat.VERDEDIGING, 18, Stat.KRACHT, 10, Stat.BEHENDIGHEID, 10);
        stuk("toernooicape", 0, 0, Stat.VADS, 93, Stat.ELEMENTWEERSTAND, 8, Stat.WIJSHEID, 7);
        stuk("toernooiarmband", 0, 0, Stat.AANVALSSNELHEID, 6, Stat.KRITIEK, 3, Stat.BAZENSCHADE, 2);
        stuk("toernooilaarzen", 26, 79, Stat.LOOPSNELHEID, 7, Stat.KRACHT, 8, Stat.WIJSHEID, 8);
        // Kroonwacht (the dungeon): old grey plate with a purple heart
        stuk("kroonhelm", 30, 86, Stat.WIJSHEID, 10, Stat.KRACHT, 10, Stat.KRITIEK, 3);
        stuk("kroonharnas", 48, 140, Stat.VERDEDIGING, 12, Stat.ELEMENTSCHADE, 6);
        stuk("kroonbroek", 41, 119, Stat.BEHENDIGHEID, 11, Stat.WIJSHEID, 11);
        stuk("kroonlaarzen", 25, 77, Stat.LOOPSNELHEID, 6, Stat.COOLDOWNREDUCTIE, 3);
        stuk("kroonhandschoenen", 0, 0, Stat.KRITIEKSCHADE, 14, Stat.VERDEDIGING, 12);
        stuk("krooncape", 0, 0, Stat.VADS, 89, Stat.COOLDOWNREDUCTIE, 3, Stat.HEALKRACHT, 8);
        // jewellery
        stuk("ridderring", 0, 0, Stat.KRITIEK, 4, Stat.KRITIEKSCHADE, 11);
        stuk("zegelring", 0, 0, Stat.VADS, 84, Stat.HEALKRACHT, 7);
        stuk("wapenketting", 0, 0, Stat.VERDEDIGING, 17, Stat.ELEMENTWEERSTAND, 5);
        stuk("zwaanoorbel", 0, 0, Stat.ELEMENTSCHADE, 13, Stat.COOLDOWNREDUCTIE, 3);
        stuk("lintarmband", 0, 0, Stat.AANVALSSNELHEID, 5, Stat.KRITIEK, 3);
        // weapons: ~8 % above zone 7 (8.3 + 1.66/lv)
        String r = Klassen.RIDDER, j = Klassen.JAGER, m = Klassen.MAGIER;
        wapen(TOERNOOIZWAARD, "zwaard", r, Element.WATER, 8.3, 1.66, Stats.van(Stat.VERDEDIGING, 14, Stat.VADS, 140), Stats.van(Stat.KRACHT, 0.46, Stat.VERDEDIGING, 0.24));
        wapen(GOEDENDAG, "knots", r, Element.NATUUR, 8.6, 1.73, Stats.van(Stat.KRACHT, 11, Stat.KRITIEKSCHADE, 16), Stats.van(Stat.KRACHT, 0.58));
        wapen(GEWEIBOOG, "boog", j, Element.NATUUR, 8.4, 1.68, Stats.van(Stat.KRITIEK, 5, Stat.KRITIEKSCHADE, 12), Stats.van(Stat.BEHENDIGHEID, 0.52, Stat.KRITIEK, 0.05));
        wapen(PLOPKRUISBOOG, "kruisboog", j, Element.WATER, 8.3, 1.66, Stats.van(Stat.AANVALSSNELHEID, 6, Stat.BEHENDIGHEID, 7), Stats.van(Stat.BEHENDIGHEID, 0.5));
        wapen(ZWANENSTAF, "staf", m, Element.WATER, 8.4, 1.68, Stats.van(Stat.ELEMENTSCHADE, 14, Stat.WIJSHEID, 4), Stats.van(Stat.WIJSHEID, 0.52));
        wapen(MINNESTAF, "staf", m, Element.ROZE, 8.1, 1.62, Stats.van(Stat.WIJSHEID, 5, Stat.HEALKRACHT, 18), Stats.van(Stat.WIJSHEID, 0.49, Stat.HEALKRACHT, 0.18));
        LootTabellen.registreer("z8wezens:wapens", lijst(WAPENS, 1.0));
        LootTabellen.registreer(TABEL_KROONWACHT, lijst(KROONWACHT, 4.0));
        LootTabellen.registreer(TABEL_TOERNOOI, lijst(TOERNOOI, 4.0));
    }

    private static LootTabel lijst(List<String> ids, double geluk) {
        List<LootTabel.Regel> l = new ArrayList<>();
        for (String id : ids) {
            l.add(new LootTabel.Regel(id, 3));
        }
        return new LootTabel(l, 1, 1.0, geluk, 0, 0);
    }

    private static List<LootTabel.Regel> open(String extra, int gewicht) {
        List<LootTabel.Regel> l = new ArrayList<>();
        for (List<String> set : List.of(BEER, HERT, ZWAAN)) {
            for (String s : set) {
                l.add(new LootTabel.Regel(s, 2));
            }
        }
        l.add(new LootTabel.Regel(extra, gewicht));
        for (String s : WAPENS) {
            l.add(new LootTabel.Regel(s, 1));
        }
        return l;
    }

    private static void tabel(String mob, String extra, int gewicht, double kans, int muntMin, int muntMax) {
        List<LootTabel.Regel> r = open(extra, gewicht);
        LootTabellen.registreer("z8wezens:" + mob, new LootTabel(r, 1, DropBalans.gewoon(kans), 1.4, muntMin, muntMax));
        List<LootTabel.Regel> elite = new ArrayList<>(r);
        for (String s : SIERADEN) {
            elite.add(new LootTabel.Regel(s, 2));
        }
        LootTabellen.registreer("z8wezens:" + mob + "_elite", new LootTabel(elite, 2, DropBalans.elite(kans), DropBalans.eliteGeluk(3.4), muntMin * 3, muntMax * 3));
    }

    /** One table per creature (after {@link #basisTypes}); the amounts follow zone 7 (+8 %). */
    public static void tabellen() {
        tabel("bokje", "lintarmband", 1, 0.3, 108, 185);
        tabel("stekelvark", "wapenketting", 1, 0.3, 108, 185);
        tabel("everzwijn", "zegelring", 2, 0.38, 135, 240);
        tabel("meeuw", "zwaanoorbel", 1, 0.28, 100, 175);
        tabel("mol", "ridderring", 1, 0.3, 108, 185);
        tabel("piekenier", "ridderring", 1, 0.32, 115, 195);
        tabel("schilddrager", "wapenketting", 1, 0.34, 120, 205);
        tabel("plopschutter", "lintarmband", 1, 0.32, 115, 195);
        tabel("trommelaar", "zwaanoorbel", 2, 0.36, 130, 225);
        tabel("harnasje", "zegelring", 2, 0.4, 145, 255);
    }

    /** From Z8WezensRegistry.register: crystals (zone 7's two; no new kind) and the leaders' Gouden Veren. */
    public static void haken() {
        Haken.VERSLAGEN.add(v -> {
            if (!(v.mob() instanceof Z8Wezen w)) {
                return;
            }
            int q = Kristallen.dropKwaliteit(w.elite(), false);
            double kans = w.elite() ? 0.35 : 0.08;
            for (ServerPlayer p : v.helpers()) {
                if (p.getRandom().nextDouble() < kans) {
                    ItemStack s = Kristallen.stack(Z7Loot.KRISTALLEN.get(p.getRandom().nextInt(Z7Loot.KRISTALLEN.size())), q, 1);
                    LootBundel.laatVallen(p, w.position().add(0, 0.5, 0), new LootTabel.Resultaat(List.of(s), 0), q);
                }
                if (w.leider() && p.getRandom().nextDouble() < 0.1) {
                    GoudenVeren.geef(p, 1);
                }
            }
        });
    }
}
