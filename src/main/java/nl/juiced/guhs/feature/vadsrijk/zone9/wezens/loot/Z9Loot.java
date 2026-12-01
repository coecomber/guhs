package nl.juiced.guhs.feature.vadsrijk.zone9.wezens.loot;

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
import nl.juiced.guhs.feature.vadsrijk.zone9.wezens.mob.Z9Wezen;

/**
 * Zone-9 loot (lv 79-86; items {@code guhs:vr_z9_mob_<id>}, weapons {@code guhs:vr_z9_<id>}), about 6 % above zone 8's open-world pieces:
 * <ul>
 *   <li>three looks, no sets (no set bonus): <b>Kaft</b> (Ridder: book covers), <b>Vouw</b> (Jager: folded paper), <b>Inkt</b> (Magier), 6
 *       pieces each, from the creatures ({@code z9wezens:<naam>}, {@code _elite});</li>
 *   <li>5 jewellery, 6 weapons (one per specialisation style), zone 7's crystals (no new kind), Gouden Veren from leaders;</li>
 *   <li>the boss table {@code z9bazen:wolf} is in the bazen slice of this zone.</li>
 * </ul>
 * There is no craft core of this zone.
 */
public final class Z9Loot {
    public static final Map<String, Slot> STUKKEN = new LinkedHashMap<>();
    public static final List<String> KAFT = List.of("kafthelm", "kaftkuras", "kaftbroek", "kaftlaarzen", "kaftwanten", "kaftmantel");
    public static final List<String> VOUW = List.of("vouwhoed", "vouwvest", "vouwbroek", "vouwlaarzen", "vouwwanten", "vouwmantel");
    public static final List<String> INKT = List.of("inkthoed", "inktgewaad", "inktrok", "inktlaarzen", "inktwanten", "inktmantel");
    public static final List<String> SIERADEN = List.of("puntring", "kommaring", "leesketting", "letteroorbel", "bladarmband");

    static {
        Slot[] zes = {Slot.HOOFD, Slot.BORST, Slot.BENEN, Slot.VOETEN, Slot.HANDSCHOENEN, Slot.CAPE};
        for (int i = 0; i < 6; i++) {
            STUKKEN.put(KAFT.get(i), zes[i]);
            STUKKEN.put(VOUW.get(i), zes[i]);
            STUKKEN.put(INKT.get(i), zes[i]);
        }
        STUKKEN.put("puntring", Slot.RING);
        STUKKEN.put("kommaring", Slot.RING);
        STUKKEN.put("leesketting", Slot.KETTING);
        STUKKEN.put("letteroorbel", Slot.OORBEL);
        STUKKEN.put("bladarmband", Slot.ARMBAND);
    }

    public static final String LEESLINTZWAARD = "leeslintzwaard", WOORDENBOEK = "woordenboek", VOUWBOOG = "vouwboog", NIETKRUISBOOG = "nietkruisboog",
            GANZENVEER = "ganzenveer", LEESLAMPSTAF = "leeslampstaf";
    public static final List<String> WAPENS = List.of(LEESLINTZWAARD, WOORDENBOEK, VOUWBOOG, NIETKRUISBOOG, GANZENVEER, LEESLAMPSTAF);
    /** Which specialisation style each weapon is made for (tooltip {@code vadsrijk.z6wezens.spec.<spec>}, shared since zone 6). */
    public static final Map<String, String> SPEC = Map.of(LEESLINTZWAARD, "schildridder", WOORDENBOEK, "reuzenkussen", VOUWBOOG, "scherpschutter", NIETKRUISBOOG,
            "strikkenzetter", GANZENVEER, "sterrenwever", LEESLAMPSTAF, "zegenzanger");

    private Z9Loot() {
    }

    public static String itemId(String basis) {
        return "guhs:vr_z9_mob_" + basis;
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
        BasisTypes.registreer(BasisType.wapen(id, "guhs:vr_z9_" + id, soort, klasse, e, schade, perLevel, basis, groei, 3));
    }

    private static void stuk(String id, double vd, double vads, Object... extra) {
        BasisTypes.registreer(STUKKEN.get(id).harnas() ? harnas(id, vd, vads, extra) : virtueel(id, extra));
    }

    /** From Z9WezensRegistry.register. */
    public static void basisTypes() {
        // Kaft (Ridder): book covers with gold corners
        stuk("kafthelm", 29, 83, Stat.KRACHT, 11, Stat.VERDEDIGING, 7);
        stuk("kaftkuras", 46, 135, Stat.KRACHT, 14, Stat.VERDEDIGING, 13);
        stuk("kaftbroek", 39, 115, Stat.KRACHT, 13, Stat.VADS, 43);
        stuk("kaftlaarzen", 25, 74, Stat.KRACHT, 9, Stat.LOOPSNELHEID, 6);
        stuk("kaftwanten", 0, 0, Stat.VERDEDIGING, 16, Stat.KRACHT, 13);
        stuk("kaftmantel", 0, 0, Stat.VADS, 79, Stat.ELEMENTWEERSTAND, 7, Stat.KRACHT, 6);
        // Vouw (Jager): folded paper
        stuk("vouwhoed", 27, 78, Stat.BEHENDIGHEID, 14, Stat.KRITIEK, 2);
        stuk("vouwvest", 43, 128, Stat.BEHENDIGHEID, 16, Stat.VERDEDIGING, 9);
        stuk("vouwbroek", 36, 110, Stat.BEHENDIGHEID, 14, Stat.KRITIEK, 3);
        stuk("vouwlaarzen", 23, 72, Stat.BEHENDIGHEID, 9, Stat.LOOPSNELHEID, 7);
        stuk("vouwwanten", 0, 0, Stat.VERDEDIGING, 11, Stat.BEHENDIGHEID, 13, Stat.KRITIEKSCHADE, 6);
        stuk("vouwmantel", 0, 0, Stat.VADS, 72, Stat.AANVALSSNELHEID, 3, Stat.BEHENDIGHEID, 7);
        // Inkt (Magier)
        stuk("inkthoed", 27, 78, Stat.WIJSHEID, 15, Stat.ELEMENTSCHADE, 5);
        stuk("inktgewaad", 43, 128, Stat.WIJSHEID, 18, Stat.HEALKRACHT, 10);
        stuk("inktrok", 35, 111, Stat.WIJSHEID, 15, Stat.ELEMENTWEERSTAND, 6);
        stuk("inktlaarzen", 23, 72, Stat.WIJSHEID, 12, Stat.COOLDOWNREDUCTIE, 3);
        stuk("inktwanten", 0, 0, Stat.WIJSHEID, 12, Stat.ELEMENTSCHADE, 6, Stat.VERDEDIGING, 11);
        stuk("inktmantel", 0, 0, Stat.VADS, 72, Stat.HEALKRACHT, 11, Stat.WIJSHEID, 7);
        // jewellery
        stuk("puntring", 0, 0, Stat.KRITIEK, 4, Stat.KRITIEKSCHADE, 12);
        stuk("kommaring", 0, 0, Stat.VADS, 89, Stat.HEALKRACHT, 8);
        stuk("leesketting", 0, 0, Stat.VERDEDIGING, 18, Stat.ELEMENTWEERSTAND, 5);
        stuk("letteroorbel", 0, 0, Stat.ELEMENTSCHADE, 14, Stat.COOLDOWNREDUCTIE, 3);
        stuk("bladarmband", 0, 0, Stat.AANVALSSNELHEID, 5, Stat.KRITIEK, 3);
        // weapons: ~6 % above zone 8 (8.3 + 1.66/lv)
        String r = Klassen.RIDDER, j = Klassen.JAGER, m = Klassen.MAGIER;
        wapen(LEESLINTZWAARD, "zwaard", r, Element.NATUUR, 8.8, 1.76, Stats.van(Stat.VERDEDIGING, 15, Stat.VADS, 150), Stats.van(Stat.KRACHT, 0.49, Stat.VERDEDIGING, 0.25));
        wapen(WOORDENBOEK, "knots", r, Element.ROZE, 9.1, 1.83, Stats.van(Stat.KRACHT, 12, Stat.KRITIEKSCHADE, 17), Stats.van(Stat.KRACHT, 0.61));
        wapen(VOUWBOOG, "boog", j, Element.NATUUR, 8.9, 1.78, Stats.van(Stat.KRITIEK, 5, Stat.KRITIEKSCHADE, 13), Stats.van(Stat.BEHENDIGHEID, 0.55, Stat.KRITIEK, 0.05));
        wapen(NIETKRUISBOOG, "kruisboog", j, Element.WATER, 8.8, 1.76, Stats.van(Stat.AANVALSSNELHEID, 6, Stat.BEHENDIGHEID, 8), Stats.van(Stat.BEHENDIGHEID, 0.53));
        wapen(GANZENVEER, "staf", m, Element.WATER, 8.9, 1.78, Stats.van(Stat.ELEMENTSCHADE, 15, Stat.WIJSHEID, 4), Stats.van(Stat.WIJSHEID, 0.55));
        wapen(LEESLAMPSTAF, "staf", m, Element.ROZE, 8.6, 1.72, Stats.van(Stat.WIJSHEID, 5, Stat.HEALKRACHT, 19), Stats.van(Stat.WIJSHEID, 0.52, Stat.HEALKRACHT, 0.19));
        List<LootTabel.Regel> l = new ArrayList<>();
        for (String id : WAPENS) {
            l.add(new LootTabel.Regel(id, 3));
        }
        LootTabellen.registreer("z9wezens:wapens", new LootTabel(l, 1, 1.0, 1.0, 0, 0));
    }

    private static List<LootTabel.Regel> open(String extra, int gewicht) {
        List<LootTabel.Regel> l = new ArrayList<>();
        for (List<String> set : List.of(KAFT, VOUW, INKT)) {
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
        LootTabellen.registreer("z9wezens:" + mob, new LootTabel(r, 1, DropBalans.gewoon(kans), 1.4, muntMin, muntMax));
        List<LootTabel.Regel> elite = new ArrayList<>(r);
        for (String s : SIERADEN) {
            elite.add(new LootTabel.Regel(s, 2));
        }
        LootTabellen.registreer("z9wezens:" + mob + "_elite", new LootTabel(elite, 2, DropBalans.elite(kans), DropBalans.eliteGeluk(3.4), muntMin * 3, muntMax * 3));
    }

    /** One table per creature (after {@link #basisTypes}); the amounts follow zone 8 (+6 %). */
    public static void tabellen() {
        tabel("doornrank", "leesketting", 1, 0.34, 125, 215);
        tabel("kabouter", "bladarmband", 1, 0.31, 115, 200);
        tabel("slaapmutswolf", "kommaring", 1, 0.32, 118, 205);
        tabel("inktvlek", "puntring", 2, 0.34, 125, 215);
        tabel("ezelsoor", "bladarmband", 1, 0.36, 135, 235);
        tabel("zetfoutje", "letteroorbel", 1, 0.31, 115, 200);
        tabel("vouwvogel", "letteroorbel", 1, 0.3, 108, 190);
    }

    /** From Z9WezensRegistry.register: crystals (zone 7's two; no new kind) and the leaders' Gouden Veren. */
    public static void haken() {
        Haken.VERSLAGEN.add(v -> {
            if (!(v.mob() instanceof Z9Wezen w)) {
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
