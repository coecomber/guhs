package nl.juiced.guhs.feature.vadsrijk.zone10.wezens.loot;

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
import nl.juiced.guhs.feature.vadsrijk.zone7.wezens.loot.Z7Loot;
import nl.juiced.guhs.feature.vadsrijk.zone10.wezens.mob.Z10Wezen;

/**
 * Zone-10 loot (lv 84-92; items {@code guhs:vr_zone10_mob_<id>}, weapons {@code guhs:vr_zone10_<id>}), about 6 % above zone 9's pieces. One
 * style for the whole zone (SPELEN10 11.4: the Verzet's miner's helmet with a lamp, a knitted scarf, a leather apron, mittens), per class:
 * <ul>
 *   <li><b>Stut</b> (Ridder), <b>Smokkel</b> (Jager), <b>Zoem</b> (Magier): 6 pieces each, a set ({@link Z10Sets}), from the creatures
 *       ({@code z10wezens:<naam>}, {@code _elite});</li>
 *   <li><b>Bergwerk</b> (4, the field bosses: {@code z10sets:bergwerk}), <b>Mijnkoning</b> (4, De Diepe Mijn: {@code z10sets:mijnkoning} for
 *       the kerker slice) and <b>Persvilt</b> (4 per class, De Grote Pers: {@code z10sets:persvilt_<klasse>} for the raid slice); none of them
 *       is in a creature table, so none is in the zone's open pool;</li>
 *   <li>5 jewellery, 6 weapons (one per specialisation style), zone 7's crystals (no new kind).</li>
 * </ul>
 * Crafting stays at cap 80 (BOUWPLAN10 B1), so everything here is above what you can make.
 */
public final class Z10Loot {
    public static final Map<String, Slot> STUKKEN = new LinkedHashMap<>();
    public static final List<String> STUT = List.of("stuthelm", "stutschort", "stutbroek", "stutlaarzen", "stutwanten", "stutsjaal");
    public static final List<String> SMOKKEL = List.of("smokkelpet", "smokkelvest", "smokkelbroek", "smokkellaarzen", "smokkelwanten", "smokkelsjaal");
    public static final List<String> ZOEM = List.of("zoemhelm", "zoemschort", "zoemrok", "zoemlaarzen", "zoemwanten", "zoemsjaal");
    public static final List<String> SIERADEN = List.of("kiezelring", "kandijring", "lampketting", "kristaloorbel", "touwarmband");
    public static final List<String> BERGWERK = List.of("bergwerkwanten", "bergwerkcape", "bergwerkarmband", "bergwerklaarzen");
    public static final List<String> MIJNKONING = List.of("mijnkoninghelm", "mijnkoningschort", "mijnkoningwanten", "mijnkoninglaarzen");
    public static final List<String> PERSVILT_R = persvilt("r"), PERSVILT_J = persvilt("j"), PERSVILT_M = persvilt("m");
    /** The set tables other slices roll on (by string). */
    public static final String TABEL_BERGWERK = "z10sets:bergwerk", TABEL_MIJNKONING = "z10sets:mijnkoning", TABEL_PERSVILT = "z10sets:persvilt_";

    private static List<String> persvilt(String k) {
        return List.of("persvilthelm_" + k, "persviltjas_" + k, "persviltwanten_" + k, "persviltlaarzen_" + k);
    }

    static {
        Slot[] zes = {Slot.HOOFD, Slot.BORST, Slot.BENEN, Slot.VOETEN, Slot.HANDSCHOENEN, Slot.CAPE};
        for (int i = 0; i < 6; i++) {
            STUKKEN.put(STUT.get(i), zes[i]);
            STUKKEN.put(SMOKKEL.get(i), zes[i]);
            STUKKEN.put(ZOEM.get(i), zes[i]);
        }
        STUKKEN.put("kiezelring", Slot.RING);
        STUKKEN.put("kandijring", Slot.RING);
        STUKKEN.put("lampketting", Slot.KETTING);
        STUKKEN.put("kristaloorbel", Slot.OORBEL);
        STUKKEN.put("touwarmband", Slot.ARMBAND);
        STUKKEN.put("bergwerkwanten", Slot.HANDSCHOENEN);
        STUKKEN.put("bergwerkcape", Slot.CAPE);
        STUKKEN.put("bergwerkarmband", Slot.ARMBAND);
        STUKKEN.put("bergwerklaarzen", Slot.VOETEN);
        Slot[] vier = {Slot.HOOFD, Slot.BORST, Slot.HANDSCHOENEN, Slot.VOETEN};
        for (int i = 0; i < 4; i++) {
            STUKKEN.put(MIJNKONING.get(i), vier[i]);
            STUKKEN.put(PERSVILT_R.get(i), vier[i]);
            STUKKEN.put(PERSVILT_J.get(i), vier[i]);
            STUKKEN.put(PERSVILT_M.get(i), vier[i]);
        }
    }

    public static final String PIKZWAARD = "pikzwaard", MIJNHAMER = "mijnhamer", LORRIEBOOG = "lorrieboog", SPIJKERKRUISBOOG = "spijkerkruisboog",
            ZOEMVORK = "zoemvork", KAARSVETSTAF = "kaarsvetstaf";
    public static final List<String> WAPENS = List.of(PIKZWAARD, MIJNHAMER, LORRIEBOOG, SPIJKERKRUISBOOG, ZOEMVORK, KAARSVETSTAF);
    /** Which specialisation style each weapon is made for (tooltip {@code vadsrijk.z6wezens.spec.<spec>}, shared since zone 6). */
    public static final Map<String, String> SPEC = Map.of(PIKZWAARD, "schildridder", MIJNHAMER, "reuzenkussen", LORRIEBOOG, "scherpschutter", SPIJKERKRUISBOOG,
            "strikkenzetter", ZOEMVORK, "sterrenwever", KAARSVETSTAF, "zegenzanger");

    private Z10Loot() {
    }

    public static String itemId(String basis) {
        return "guhs:vr_zone10_mob_" + basis;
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
        BasisTypes.registreer(BasisType.wapen(id, "guhs:vr_zone10_" + id, soort, klasse, e, schade, perLevel, basis, groei, 3));
    }

    private static void stuk(String id, double vd, double vads, Object... extra) {
        BasisTypes.registreer(STUKKEN.get(id).harnas() ? harnas(id, vd, vads, extra) : virtueel(id, extra));
    }

    /** From Z10WezensRegistry.register. */
    public static void basisTypes() {
        // Stut (Ridder): a yellow miner's helmet with a lamp, a leather apron, a knitted scarf
        stuk("stuthelm", 31, 88, Stat.KRACHT, 12, Stat.VERDEDIGING, 8);
        stuk("stutschort", 49, 143, Stat.KRACHT, 15, Stat.VERDEDIGING, 14);
        stuk("stutbroek", 41, 122, Stat.KRACHT, 14, Stat.VADS, 46);
        stuk("stutlaarzen", 27, 78, Stat.KRACHT, 10, Stat.LOOPSNELHEID, 6);
        stuk("stutwanten", 0, 0, Stat.VERDEDIGING, 17, Stat.KRACHT, 14);
        stuk("stutsjaal", 0, 0, Stat.VADS, 84, Stat.ELEMENTWEERSTAND, 8, Stat.KRACHT, 6);
        // Smokkel (Jager): the smugglers' dark blue, a lamp on a string
        stuk("smokkelpet", 29, 83, Stat.BEHENDIGHEID, 15, Stat.KRITIEK, 2);
        stuk("smokkelvest", 46, 136, Stat.BEHENDIGHEID, 17, Stat.VERDEDIGING, 10);
        stuk("smokkelbroek", 38, 117, Stat.BEHENDIGHEID, 15, Stat.KRITIEK, 3);
        stuk("smokkellaarzen", 25, 76, Stat.BEHENDIGHEID, 10, Stat.LOOPSNELHEID, 7);
        stuk("smokkelwanten", 0, 0, Stat.VERDEDIGING, 12, Stat.BEHENDIGHEID, 14, Stat.KRITIEKSCHADE, 7);
        stuk("smokkelsjaal", 0, 0, Stat.VADS, 76, Stat.AANVALSSNELHEID, 3, Stat.BEHENDIGHEID, 7);
        // Zoem (Magier): pink crystal, a tuning fork on the helmet
        stuk("zoemhelm", 29, 83, Stat.WIJSHEID, 16, Stat.ELEMENTSCHADE, 5);
        stuk("zoemschort", 46, 136, Stat.WIJSHEID, 19, Stat.HEALKRACHT, 11);
        stuk("zoemrok", 37, 118, Stat.WIJSHEID, 16, Stat.ELEMENTWEERSTAND, 7);
        stuk("zoemlaarzen", 25, 76, Stat.WIJSHEID, 13, Stat.COOLDOWNREDUCTIE, 3);
        stuk("zoemwanten", 0, 0, Stat.WIJSHEID, 13, Stat.ELEMENTSCHADE, 7, Stat.VERDEDIGING, 12);
        stuk("zoemsjaal", 0, 0, Stat.VADS, 76, Stat.HEALKRACHT, 12, Stat.WIJSHEID, 7);
        // jewellery
        stuk("kiezelring", 0, 0, Stat.KRITIEK, 4, Stat.KRITIEKSCHADE, 13);
        stuk("kandijring", 0, 0, Stat.VADS, 94, Stat.HEALKRACHT, 8);
        stuk("lampketting", 0, 0, Stat.VERDEDIGING, 19, Stat.ELEMENTWEERSTAND, 6);
        stuk("kristaloorbel", 0, 0, Stat.ELEMENTSCHADE, 15, Stat.COOLDOWNREDUCTIE, 3);
        stuk("touwarmband", 0, 0, Stat.AANVALSSNELHEID, 6, Stat.KRITIEK, 3);
        // Bergwerk (the field bosses): copper and pink crystal
        stuk("bergwerkwanten", 0, 0, Stat.VERDEDIGING, 20, Stat.KRACHT, 11, Stat.BEHENDIGHEID, 11);
        stuk("bergwerkcape", 0, 0, Stat.VADS, 104, Stat.ELEMENTWEERSTAND, 9, Stat.WIJSHEID, 8);
        stuk("bergwerkarmband", 0, 0, Stat.AANVALSSNELHEID, 6, Stat.KRITIEK, 3, Stat.BAZENSCHADE, 2);
        stuk("bergwerklaarzen", 29, 88, Stat.LOOPSNELHEID, 7, Stat.KRACHT, 9, Stat.WIJSHEID, 9);
        // Mijnkoning (De Diepe Mijn): an old guh miner's copper helmet with a crystal lamp, an apron with carved little stones
        stuk("mijnkoninghelm", 33, 96, Stat.WIJSHEID, 11, Stat.KRACHT, 11, Stat.KRITIEK, 3);
        stuk("mijnkoningschort", 53, 156, Stat.VERDEDIGING, 13, Stat.ELEMENTSCHADE, 7);
        stuk("mijnkoningwanten", 0, 0, Stat.KRITIEKSCHADE, 15, Stat.VERDEDIGING, 13);
        stuk("mijnkoninglaarzen", 28, 86, Stat.LOOPSNELHEID, 6, Stat.COOLDOWNREDUCTIE, 3);
        // Persvilt (De Grote Pers, lv 90): felt and iron with a thumbprint, per class
        stuk("persvilthelm_r", 34, 98, Stat.KRACHT, 14, Stat.VERDEDIGING, 9);
        stuk("persviltjas_r", 54, 158, Stat.KRACHT, 17, Stat.VERDEDIGING, 15);
        stuk("persviltwanten_r", 0, 0, Stat.VERDEDIGING, 19, Stat.KRACHT, 15);
        stuk("persviltlaarzen_r", 29, 87, Stat.KRACHT, 11, Stat.LOOPSNELHEID, 6);
        stuk("persvilthelm_j", 32, 93, Stat.BEHENDIGHEID, 17, Stat.KRITIEK, 3);
        stuk("persviltjas_j", 51, 151, Stat.BEHENDIGHEID, 19, Stat.VERDEDIGING, 11);
        stuk("persviltwanten_j", 0, 0, Stat.VERDEDIGING, 13, Stat.BEHENDIGHEID, 15, Stat.KRITIEKSCHADE, 8);
        stuk("persviltlaarzen_j", 28, 84, Stat.BEHENDIGHEID, 11, Stat.LOOPSNELHEID, 7);
        stuk("persvilthelm_m", 32, 93, Stat.WIJSHEID, 18, Stat.ELEMENTSCHADE, 6);
        stuk("persviltjas_m", 51, 151, Stat.WIJSHEID, 21, Stat.HEALKRACHT, 12);
        stuk("persviltwanten_m", 0, 0, Stat.WIJSHEID, 15, Stat.ELEMENTSCHADE, 8, Stat.VERDEDIGING, 13);
        stuk("persviltlaarzen_m", 28, 84, Stat.WIJSHEID, 14, Stat.COOLDOWNREDUCTIE, 3);
        // weapons: ~6 % above zone 9 (9.3 + 1.87/lv)
        String r = Klassen.RIDDER, j = Klassen.JAGER, m = Klassen.MAGIER;
        wapen(PIKZWAARD, "zwaard", r, Element.NATUUR, 9.3, 1.87, Stats.van(Stat.VERDEDIGING, 16, Stat.VADS, 160), Stats.van(Stat.KRACHT, 0.52, Stat.VERDEDIGING, 0.27));
        wapen(MIJNHAMER, "knots", r, Element.VUUR, 9.6, 1.94, Stats.van(Stat.KRACHT, 13, Stat.KRITIEKSCHADE, 18), Stats.van(Stat.KRACHT, 0.65));
        wapen(LORRIEBOOG, "boog", j, Element.NATUUR, 9.4, 1.89, Stats.van(Stat.KRITIEK, 5, Stat.KRITIEKSCHADE, 14), Stats.van(Stat.BEHENDIGHEID, 0.58, Stat.KRITIEK, 0.05));
        wapen(SPIJKERKRUISBOOG, "kruisboog", j, Element.WATER, 9.3, 1.87, Stats.van(Stat.AANVALSSNELHEID, 7, Stat.BEHENDIGHEID, 8), Stats.van(Stat.BEHENDIGHEID, 0.56));
        wapen(ZOEMVORK, "staf", m, Element.ROZE, 9.4, 1.89, Stats.van(Stat.ELEMENTSCHADE, 16, Stat.WIJSHEID, 4), Stats.van(Stat.WIJSHEID, 0.58));
        wapen(KAARSVETSTAF, "staf", m, Element.VUUR, 9.1, 1.82, Stats.van(Stat.WIJSHEID, 5, Stat.HEALKRACHT, 20), Stats.van(Stat.WIJSHEID, 0.55, Stat.HEALKRACHT, 0.2));
        LootTabellen.registreer("z10wezens:wapens", lijst(WAPENS, 1.0));
        LootTabellen.registreer(TABEL_BERGWERK, lijst(BERGWERK, 4.0));
        LootTabellen.registreer(TABEL_MIJNKONING, lijst(MIJNKONING, 4.0));
        LootTabellen.registreer(TABEL_PERSVILT + "ridder", lijst(PERSVILT_R, 4.0));
        LootTabellen.registreer(TABEL_PERSVILT + "jager", lijst(PERSVILT_J, 4.0));
        LootTabellen.registreer(TABEL_PERSVILT + "magier", lijst(PERSVILT_M, 4.0));
    }

    /** The Persvilt table for a class (the raid slice; one of the three when the class is unknown). */
    public static String persviltTabel(@javax.annotation.Nullable String klasse) {
        return TABEL_PERSVILT + (Klassen.JAGER.equals(klasse) ? "jager" : Klassen.MAGIER.equals(klasse) ? "magier" : "ridder");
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
        for (List<String> set : List.of(STUT, SMOKKEL, ZOEM)) {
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
        LootTabellen.registreer("z10wezens:" + mob, new LootTabel(r, 1, DropBalans.gewoon(kans), 1.4, muntMin, muntMax));
        List<LootTabel.Regel> elite = new ArrayList<>(r);
        for (String s : SIERADEN) {
            elite.add(new LootTabel.Regel(s, 2));
        }
        LootTabellen.registreer("z10wezens:" + mob + "_elite", new LootTabel(elite, 2, DropBalans.elite(kans), DropBalans.eliteGeluk(3.4), muntMin * 3, muntMax * 3));
    }

    /** One table per creature (after {@link #basisTypes}); the amounts follow zone 9 (+6 %). */
    public static void tabellen() {
        tabel("grotvleermuis", "touwarmband", 1, 0.31, 122, 212);
        tabel("kristalkruiper", "kristaloorbel", 1, 0.35, 133, 228);
        tabel("stofmot", "lampketting", 1, 0.33, 128, 220);
        tabel("boorkever", "kiezelring", 1, 0.35, 133, 228);
        tabel("echootje", "kristaloorbel", 2, 0.33, 128, 220);
        tabel("rotsrol", "kiezelring", 1, 0.34, 130, 224);
        tabel("lavasalamander", "kandijring", 2, 0.37, 140, 240);
        tabel("persknecht", "lampketting", 1, 0.34, 130, 224);
        tabel("persknecht_stoker", "kandijring", 1, 0.35, 133, 228);
        tabel("persknecht_stempelaar", "touwarmband", 1, 0.35, 133, 228);
        tabel("boorknecht", "kiezelring", 1, 0.36, 136, 232);
        tabel("lichtmotje", "lampketting", 1, 0.14, 50, 90);
        tabel("grauw_gruisje", "kiezelring", 1, 0.12, 45, 80);
        tabel("oude_bok", "touwarmband", 2, 0.6, 250, 400);
    }

    /** From Z10WezensRegistry.register: crystals (zone 7's two; no new kind). */
    public static void haken() {
        Haken.VERSLAGEN.add(v -> {
            if (!(v.mob() instanceof Z10Wezen w) || w.lootTabel() == null || w.klein()) {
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
