package nl.juiced.guhs.feature.vadsrijk.zone11.wezens.loot;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.annotation.Nullable;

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
import nl.juiced.guhs.feature.vadsrijk.zone7.wezens.loot.Z7Loot;
import nl.juiced.guhs.feature.vadsrijk.zone11.wezens.mob.Z11Wezen;

/**
 * Zone-11 gear lv 92-100 (SPELEN11 7; items {@code guhs:vr_zone11_<set>_<stuk>} / {@code guhs:vr_zone11_<wapen|sieraad>}), about 6-8 %
 * above zone 10 per tier. Per class ({@code _r} Ridder, {@code _j} Jager, {@code _m} Magier):
 * <ul>
 *   <li><b>Verzetsset</b> (6 per class, the creatures of land I and II, lv 92-95): knitted, a little candle on the cap, a scarf with a red thread;</li>
 *   <li><b>Bevrijdersset</b> (6 per class, the creatures of land III and IV, lv 96-99): paint on the sleeves, a sock as emblem;</li>
 *   <li><b>Veldbazenset</b> (4, one piece per field boss: wool, pipe iron, ink, stone): {@code z11sets:veldbazenset}, never open loot;</li>
 *   <li>(the raid set Welgenoeg is the raid slice's own: {@code vr_zone11_raid_welgenoeg_*});</li>
 *   <li>5 jewellery, 6 weapons (one per specialisation style), zone 7's crystals.</li>
 * </ul>
 * Crafting stays at cap 80 (BOUWPLAN11 B7): everything here is above what you can make.
 */
public final class Z11Loot {
    public static final Map<String, Slot> STUKKEN = new LinkedHashMap<>();
    public static final List<String> KLASSEN = List.of("r", "j", "m");
    public static final List<String> VERZET_DELEN = List.of("muts", "trui", "broek", "laarzen", "wanten", "sjaal");
    public static final List<String> BEVRIJDER_DELEN = List.of("hoed", "jas", "broek", "laarzen", "handschoenen", "cape");
    public static final List<String> VERZET_R = set("verzetsset", VERZET_DELEN, "r"), VERZET_J = set("verzetsset", VERZET_DELEN, "j"),
            VERZET_M = set("verzetsset", VERZET_DELEN, "m");
    public static final List<String> BEVRIJDER_R = set("bevrijdersset", BEVRIJDER_DELEN, "r"), BEVRIJDER_J = set("bevrijdersset", BEVRIJDER_DELEN, "j"),
            BEVRIJDER_M = set("bevrijdersset", BEVRIJDER_DELEN, "m");
    public static final List<String> VELDBAZEN = List.of("veldbazenset_wolcape", "veldbazenset_buiswanten", "veldbazenset_inktring", "veldbazenset_steenlaarzen");
    public static final List<String> SIERADEN = List.of("krijtring", "pluisring", "sleutelketting", "kleurpotoorbel", "feestlintje");
    public static final String TABEL_VELDBAZEN = "z11sets:veldbazenset";

    private static List<String> set(String set, List<String> delen, String k) {
        List<String> l = new ArrayList<>();
        for (String d : delen) {
            l.add(set + "_" + d + "_" + k);
        }
        return List.copyOf(l);
    }

    static {
        Slot[] zes = {Slot.HOOFD, Slot.BORST, Slot.BENEN, Slot.VOETEN, Slot.HANDSCHOENEN, Slot.CAPE};
        for (List<String> s : List.of(VERZET_R, VERZET_J, VERZET_M, BEVRIJDER_R, BEVRIJDER_J, BEVRIJDER_M)) {
            for (int i = 0; i < 6; i++) {
                STUKKEN.put(s.get(i), zes[i]);
            }
        }
        STUKKEN.put("veldbazenset_wolcape", Slot.CAPE);
        STUKKEN.put("veldbazenset_buiswanten", Slot.HANDSCHOENEN);
        STUKKEN.put("veldbazenset_inktring", Slot.RING);
        STUKKEN.put("veldbazenset_steenlaarzen", Slot.VOETEN);
        STUKKEN.put("krijtring", Slot.RING);
        STUKKEN.put("pluisring", Slot.RING);
        STUKKEN.put("sleutelketting", Slot.KETTING);
        STUKKEN.put("kleurpotoorbel", Slot.OORBEL);
        STUKKEN.put("feestlintje", Slot.ARMBAND);
    }

    public static final String KELDERZWAARD = "kelderzwaard", POMPSLEUTEL = "pompsleutel", FORMULIERBOOG = "formulierboog", STEMPELKRUISBOOG = "stempelkruisboog",
            KLEURKWAST = "kleurkwast", LIEDJESSTAF = "liedjesstaf";
    public static final List<String> WAPENS = List.of(KELDERZWAARD, POMPSLEUTEL, FORMULIERBOOG, STEMPELKRUISBOOG, KLEURKWAST, LIEDJESSTAF);
    /** Which specialisation style each weapon is made for (tooltip {@code vadsrijk.z6wezens.spec.<spec>}, shared since zone 6). */
    public static final Map<String, String> SPEC = Map.of(KELDERZWAARD, "schildridder", POMPSLEUTEL, "reuzenkussen", FORMULIERBOOG, "scherpschutter",
            STEMPELKRUISBOOG, "strikkenzetter", KLEURKWAST, "sterrenwever", LIEDJESSTAF, "zegenzanger");

    private Z11Loot() {
    }

    /** The item of a base type: {@code guhs:vr_<id>} for the raid set, {@code guhs:vr_zone11_<id>} for the rest. */
    public static String itemPad(String basis) {
        return basis.startsWith("zone11_") ? "vr_" + basis : "vr_zone11_" + basis;
    }

    public static String itemId(String basis) {
        return "guhs:" + itemPad(basis);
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

    private static void stuk(String id, double vd, double vads, Object... extra) {
        BasisTypes.registreer(STUKKEN.get(id).harnas() ? harnas(id, vd, vads, extra) : virtueel(id, extra));
    }

    private static void wapen(String id, String soort, String klasse, Element e, double schade, double perLevel, Stats basis, Stats groei) {
        BasisTypes.registreer(BasisType.wapen(id, itemId(id), soort, klasse, e, schade, perLevel, basis, groei, 3));
    }

    /** One class's six pieces (factor f over zone 10's numbers; the main stat of the class). */
    private static void zes(List<String> s, String k, double f) {
        Stat hoofd = "r".equals(k) ? Stat.KRACHT : "j".equals(k) ? Stat.BEHENDIGHEID : Stat.WIJSHEID;
        Stat extra = "r".equals(k) ? Stat.VERDEDIGING : "j".equals(k) ? Stat.KRITIEK : Stat.HEALKRACHT;
        double e = "j".equals(k) ? 0.2 : 1;   // (crit is a percentage)
        stuk(s.get(0), 33 * f, 94 * f, hoofd, 13 * f, extra, 8 * f * e);
        stuk(s.get(1), 52 * f, 152 * f, hoofd, 16 * f, extra, 13 * f * e);
        stuk(s.get(2), 43 * f, 129 * f, hoofd, 15 * f, Stat.VADS, 48 * f);
        stuk(s.get(3), 29 * f, 82 * f, hoofd, 11 * f, Stat.LOOPSNELHEID, 6);
        stuk(s.get(4), 0, 0, Stat.VERDEDIGING, 15 * f, hoofd, 15 * f);
        stuk(s.get(5), 0, 0, Stat.VADS, 86 * f, Stat.ELEMENTWEERSTAND, 8, hoofd, 7 * f);
    }

    /** From Z11WezensRegistry.register. */
    public static void basisTypes() {
        zes(VERZET_R, "r", 1.06);
        zes(VERZET_J, "j", 1.06);
        zes(VERZET_M, "m", 1.06);
        zes(BEVRIJDER_R, "r", 1.12);
        zes(BEVRIJDER_J, "j", 1.12);
        zes(BEVRIJDER_M, "m", 1.12);
        // jewellery
        stuk("krijtring", 0, 0, Stat.KRITIEK, 4, Stat.KRITIEKSCHADE, 14);
        stuk("pluisring", 0, 0, Stat.VADS, 102, Stat.HEALKRACHT, 9);
        stuk("sleutelketting", 0, 0, Stat.VERDEDIGING, 21, Stat.ELEMENTWEERSTAND, 6);
        stuk("kleurpotoorbel", 0, 0, Stat.ELEMENTSCHADE, 16, Stat.COOLDOWNREDUCTIE, 3);
        stuk("feestlintje", 0, 0, Stat.AANVALSSNELHEID, 6, Stat.KRITIEK, 3);
        // Veldbazenset: wool, pipe iron, ink, stone
        stuk("veldbazenset_wolcape", 0, 0, Stat.VADS, 116, Stat.ELEMENTWEERSTAND, 9, Stat.WIJSHEID, 9);
        stuk("veldbazenset_buiswanten", 0, 0, Stat.VERDEDIGING, 22, Stat.KRACHT, 12, Stat.BEHENDIGHEID, 12);
        stuk("veldbazenset_inktring", 0, 0, Stat.AANVALSSNELHEID, 6, Stat.KRITIEK, 3, Stat.BAZENSCHADE, 2);
        stuk("veldbazenset_steenlaarzen", 32, 96, Stat.LOOPSNELHEID, 7, Stat.KRACHT, 10, Stat.WIJSHEID, 10);
        // weapons: ~8 % above zone 10 (10.1 + 2.02/lv)
        String r = Klassen.RIDDER, j = Klassen.JAGER, m = Klassen.MAGIER;
        wapen(KELDERZWAARD, "zwaard", r, Element.NATUUR, 10.1, 2.02, Stats.van(Stat.VERDEDIGING, 18, Stat.VADS, 175), Stats.van(Stat.KRACHT, 0.56, Stat.VERDEDIGING, 0.29));
        wapen(POMPSLEUTEL, "knots", r, Element.WATER, 10.4, 2.1, Stats.van(Stat.KRACHT, 14, Stat.KRITIEKSCHADE, 19), Stats.van(Stat.KRACHT, 0.7));
        wapen(FORMULIERBOOG, "boog", j, Element.NATUUR, 10.2, 2.04, Stats.van(Stat.KRITIEK, 5, Stat.KRITIEKSCHADE, 15), Stats.van(Stat.BEHENDIGHEID, 0.63, Stat.KRITIEK, 0.05));
        wapen(STEMPELKRUISBOOG, "kruisboog", j, Element.WATER, 10.1, 2.02, Stats.van(Stat.AANVALSSNELHEID, 7, Stat.BEHENDIGHEID, 9), Stats.van(Stat.BEHENDIGHEID, 0.6));
        wapen(KLEURKWAST, "staf", m, Element.ROZE, 10.2, 2.04, Stats.van(Stat.ELEMENTSCHADE, 17, Stat.WIJSHEID, 5), Stats.van(Stat.WIJSHEID, 0.63));
        wapen(LIEDJESSTAF, "staf", m, Element.NATUUR, 9.8, 1.97, Stats.van(Stat.WIJSHEID, 6, Stat.HEALKRACHT, 22), Stats.van(Stat.WIJSHEID, 0.59, Stat.HEALKRACHT, 0.22));
        LootTabellen.registreer("z11wezens:wapens", lijst(WAPENS, 1.0));
        LootTabellen.registreer(TABEL_VELDBAZEN, lijst(VELDBAZEN, 4.0));
    }

    private static LootTabel lijst(List<String> ids, double geluk) {
        List<LootTabel.Regel> l = new ArrayList<>();
        for (String id : ids) {
            l.add(new LootTabel.Regel(id, 3));
        }
        return new LootTabel(l, 1, 1.0, geluk, 0, 0);
    }

    /** Land I and II drop the Verzetsset, land III and IV the Bevrijdersset (all three classes), plus the weapons and one extra. */
    private static List<LootTabel.Regel> open(boolean bevrijder, String extra, int gewicht) {
        List<LootTabel.Regel> l = new ArrayList<>();
        for (List<String> set : bevrijder ? List.of(BEVRIJDER_R, BEVRIJDER_J, BEVRIJDER_M) : List.of(VERZET_R, VERZET_J, VERZET_M)) {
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

    private static void tabel(String mob, boolean bevrijder, String extra, int gewicht, double kans, int muntMin, int muntMax) {
        List<LootTabel.Regel> r = open(bevrijder, extra, gewicht);
        LootTabellen.registreer("z11wezens:" + mob, new LootTabel(r, 1, DropBalans.gewoon(kans), 1.45, muntMin, muntMax));
        List<LootTabel.Regel> elite = new ArrayList<>(r);
        for (String s : SIERADEN) {
            elite.add(new LootTabel.Regel(s, 2));
        }
        LootTabellen.registreer("z11wezens:" + mob + "_elite", new LootTabel(elite, 2, DropBalans.elite(kans), DropBalans.eliteGeluk(3.5), muntMin * 3, muntMax * 3));
    }

    /** One table per creature (after {@link #basisTypes}); the amounts follow zone 10 (+6 %). */
    public static void tabellen() {
        tabel("holschaap", false, "pluisring", 1, 0.33, 130, 226);
        tabel("leegkraai", false, "feestlintje", 1, 0.33, 130, 226);
        tabel("dorpsteller", false, "krijtring", 1, 0.35, 141, 242);
        tabel("pijpslang", false, "sleutelketting", 1, 0.36, 141, 242);
        tabel("pluisspook", false, "pluisring", 1, 0.35, 138, 236);
        tabel("pompknecht", false, "sleutelketting", 1, 0.37, 144, 247);
        tabel("posterschim", true, "kleurpotoorbel", 1, 0.37, 148, 252);
        tabel("holhond", true, "feestlintje", 1, 0.37, 148, 252);
        tabel("klerk", true, "krijtring", 1, 0.38, 150, 256);
        tabel("stempelaar", true, "kleurpotoorbel", 1, 0.38, 150, 256);
        tabel("holle_wachter", true, "sleutelketting", 2, 0.45, 180, 300);
        tabel("grijper", true, "krijtring", 1, 0.39, 154, 262);
    }

    /** From Z11WezensRegistry.register: crystals (zone 7's two; no new kind). */
    public static void haken() {
        Haken.VERSLAGEN.add(v -> {
            if (!(v.mob() instanceof Z11Wezen w) || w.lootTabel() == null || w.klein()) {
                return;
            }
            int q = Kristallen.dropKwaliteit(w.elite(), false);
            double kans = w.elite() ? 0.35 : 0.08;
            for (ServerPlayer p : v.helpers()) {
                if (p.getRandom().nextDouble() < kans) {
                    ItemStack s = Kristallen.stack(Z7Loot.KRISTALLEN.get(p.getRandom().nextInt(Z7Loot.KRISTALLEN.size())), q, 1);
                    LootBundel.laatVallen(p, w.position().add(0, 0.5, 0), new LootTabel.Resultaat(List.of(s), 0), q);
                }
            }
        });
    }
}
