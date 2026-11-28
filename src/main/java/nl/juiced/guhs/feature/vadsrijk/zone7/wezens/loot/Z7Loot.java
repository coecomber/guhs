package nl.juiced.guhs.feature.vadsrijk.zone7.wezens.loot;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import nl.juiced.guhs.feature.vadsrijk.huisdieren.Huisdieren;
import nl.juiced.guhs.feature.vadsrijk.kern.Element;
import nl.juiced.guhs.feature.vadsrijk.kern.Haken;
import nl.juiced.guhs.feature.vadsrijk.kern.Stat;
import nl.juiced.guhs.feature.vadsrijk.kern.Stats;
import nl.juiced.guhs.feature.vadsrijk.kern.baas.VadsrijkBaas;
import nl.juiced.guhs.feature.vadsrijk.kern.klasse.Klassen;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.BasisType;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.BasisTypes;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.DropBalans;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.LootBundel;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.LootTabel;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.LootTabellen;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.Slot;
import nl.juiced.guhs.feature.vadsrijk.kern.mob.VadsrijkMob;
import nl.juiced.guhs.feature.vadsrijk.zone2.systemen.Kristallen;
import nl.juiced.guhs.feature.vadsrijk.zone3.systemen.GoudenVeren;
import nl.juiced.guhs.feature.vadsrijk.zone7.wezens.Z7WezensPlekken;
import nl.juiced.guhs.feature.vadsrijk.zone7.wezens.Z7WezensRegistry;
import nl.juiced.guhs.feature.vadsrijk.zone7.wezens.mob.Z7Wezen;

/**
 * Zone-7 loot (lv 62-70; items {@code guhs:vr_z7_mob_<id>}, weapons {@code guhs:vr_z7_<id>}), copper and brass steampunk, about 8 %
 * above zone 6:
 * <ul>
 *   <li><b>Monteur</b> (6, Ridder + Jager): pet, overall, broek, klompen, wanten, cape;</li>
 *   <li><b>Uitvinder</b> (6, Magier): bril, jas, broek, laarsjes, handschoenen, cape;</li>
 *   <li><b>Raderwacht</b> (4, field bosses, Episch) and <b>Centralewacht</b> (6, Episch, for the kerker slice's chests:
 *       {@code z7wezens:centralewacht}), see {@code Z7BazenLoot};</li>
 *   <li>5 jewellery: Koperring and Messingring (ring 1 or 2), Tandwielketting, Vonkoorbel, Opwindarmband;</li>
 *   <li>6 weapons, one per specialisation style: Messingsabel (Schildridder), Stoomhamer (Reuzenkussen), Veerboog (Scherpschutter),
 *       Klinknagelkruisboog (Strikkenzetter), Teslastaf (Sterrenwever), Stoomfluit (Zegenzanger);</li>
 *   <li>2 crystals: Kopergroen (Verdediging negeren) and Vonkkwarts (Aanvalssnelheid); pets (Opwindmuisje, Stoomkikker), Opwindveertjes
 *       (material) from automatons and bosses, Gouden Veren from area leaders (10 %).</li>
 * </ul>
 */
public final class Z7Loot {
    public static final Map<String, Slot> STUKKEN = new LinkedHashMap<>();
    public static final List<String> MONTEUR = List.of("monteurspet", "monteursoverall", "monteursbroek", "monteursklompen", "monteurswanten", "monteurscape");
    public static final List<String> UITVINDER = List.of("uitvindersbril", "uitvindersjas", "uitvindersbroek", "uitvinderslaarsjes", "uitvindershandschoenen",
            "uitvinderscape");
    public static final List<String> RADERWACHT = List.of("raderwachtwanten", "raderwachtcape", "raderwachtarmband", "raderwachtlaarzen");
    public static final List<String> CENTRALEWACHT = List.of("centralehelm", "centraleharnas", "centralebroek", "centralelaarzen", "centralehandschoenen",
            "centralecape");
    public static final List<String> SIERADEN = List.of("koperring", "messingring", "tandwielketting", "vonkoorbel", "opwindarmband");

    static {
        Slot[] zes = {Slot.HOOFD, Slot.BORST, Slot.BENEN, Slot.VOETEN, Slot.HANDSCHOENEN, Slot.CAPE};
        for (int i = 0; i < 6; i++) {
            STUKKEN.put(MONTEUR.get(i), zes[i]);
            STUKKEN.put(UITVINDER.get(i), zes[i]);
            STUKKEN.put(CENTRALEWACHT.get(i), zes[i]);
        }
        STUKKEN.put("raderwachtwanten", Slot.HANDSCHOENEN);
        STUKKEN.put("raderwachtcape", Slot.CAPE);
        STUKKEN.put("raderwachtarmband", Slot.ARMBAND);
        STUKKEN.put("raderwachtlaarzen", Slot.VOETEN);
        STUKKEN.put("koperring", Slot.RING);
        STUKKEN.put("messingring", Slot.RING);
        STUKKEN.put("tandwielketting", Slot.KETTING);
        STUKKEN.put("vonkoorbel", Slot.OORBEL);
        STUKKEN.put("opwindarmband", Slot.ARMBAND);
    }

    public static final String MESSINGSABEL = "messingsabel", STOOMHAMER = "stoomhamer", VEERBOOG = "veerboog", KLINKNAGELKRUISBOOG = "klinknagelkruisboog",
            TESLASTAF = "teslastaf", STOOMFLUIT = "stoomfluit";
    public static final List<String> WAPENS = List.of(MESSINGSABEL, STOOMHAMER, VEERBOOG, KLINKNAGELKRUISBOOG, TESLASTAF, STOOMFLUIT);
    /** Which specialisation style each weapon is made for (tooltip {@code vadsrijk.z6wezens.spec.<spec>}, shared with zone 6). */
    public static final Map<String, String> SPEC = Map.of(MESSINGSABEL, "schildridder", STOOMHAMER, "reuzenkussen", VEERBOOG, "scherpschutter",
            KLINKNAGELKRUISBOOG, "strikkenzetter", TESLASTAF, "sterrenwever", STOOMFLUIT, "zegenzanger");

    public static final List<String> KRISTALLEN = List.of("kopergroen", "vonkkwarts");
    public static final int ZONE7_LEVEL = 62;

    private Z7Loot() {
    }

    public static String itemId(String basis) {
        return "guhs:vr_z7_mob_" + basis;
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
        BasisTypes.registreer(BasisType.wapen(id, "guhs:vr_z7_" + id, soort, klasse, e, schade, perLevel, basis, groei, 3));
    }

    public static void stuk(String id, double vd, double vads, Object... extra) {
        BasisTypes.registreer(STUKKEN.get(id).harnas() ? harnas(id, vd, vads, extra) : virtueel(id, extra));
    }

    /** From Z7WezensRegistry.register. */
    public static void basisTypes() {
        // Monteur: overalls, a cap with goggles on the brim, soot on the nose (Ridder + Jager)
        stuk("monteurspet", 25, 71, Stat.KRACHT, 8, Stat.BEHENDIGHEID, 8, Stat.VERDEDIGING, 6);
        stuk("monteursoverall", 40, 117, Stat.KRACHT, 12, Stat.VERDEDIGING, 11);
        stuk("monteursbroek", 34, 99, Stat.BEHENDIGHEID, 12, Stat.KRITIEK, 3);
        stuk("monteursklompen", 21, 65, Stat.KRACHT, 7, Stat.LOOPSNELHEID, 6);
        stuk("monteurswanten", 0, 0, Stat.VERDEDIGING, 14, Stat.KRACHT, 8, Stat.BEHENDIGHEID, 8);
        stuk("monteurscape", 0, 0, Stat.VADS, 67, Stat.ELEMENTWEERSTAND, 6, Stat.AANVALSSNELHEID, 3);
        // Uitvinder: a long coat with brass buttons, goggles, singed edges (Magier)
        stuk("uitvindersbril", 23, 69, Stat.WIJSHEID, 13, Stat.ELEMENTSCHADE, 5);
        stuk("uitvindersjas", 37, 112, Stat.WIJSHEID, 16, Stat.HEALKRACHT, 8);
        stuk("uitvindersbroek", 31, 97, Stat.WIJSHEID, 13, Stat.ELEMENTWEERSTAND, 6);
        stuk("uitvinderslaarsjes", 21, 63, Stat.WIJSHEID, 10, Stat.COOLDOWNREDUCTIE, 3);
        stuk("uitvindershandschoenen", 0, 0, Stat.WIJSHEID, 10, Stat.ELEMENTSCHADE, 6, Stat.VERDEDIGING, 9);
        stuk("uitvinderscape", 0, 0, Stat.VADS, 63, Stat.HEALKRACHT, 9, Stat.WIJSHEID, 6);
        // jewellery
        stuk("koperring", 0, 0, Stat.KRITIEK, 4, Stat.KRITIEKSCHADE, 10);
        stuk("messingring", 0, 0, Stat.VADS, 78, Stat.HEALKRACHT, 6);
        stuk("tandwielketting", 0, 0, Stat.VERDEDIGING, 16, Stat.ELEMENTWEERSTAND, 5);
        stuk("vonkoorbel", 0, 0, Stat.ELEMENTSCHADE, 12, Stat.COOLDOWNREDUCTIE, 3);
        stuk("opwindarmband", 0, 0, Stat.AANVALSSNELHEID, 5, Stat.KRITIEK, 3);
        // weapons: ~7 % above zone 6 (7.7 + 1.54/lv)
        String r = Klassen.RIDDER, j = Klassen.JAGER, m = Klassen.MAGIER;
        wapen(MESSINGSABEL, "zwaard", r, Element.VUUR, 7.7, 1.54, Stats.van(Stat.VERDEDIGING, 13, Stat.VADS, 130),
                Stats.van(Stat.KRACHT, 0.43, Stat.VERDEDIGING, 0.22));
        wapen(STOOMHAMER, "knots", r, Element.VUUR, 8.0, 1.60, Stats.van(Stat.KRACHT, 10, Stat.KRITIEKSCHADE, 15), Stats.van(Stat.KRACHT, 0.54));
        wapen(VEERBOOG, "boog", j, Element.NATUUR, 7.8, 1.56, Stats.van(Stat.KRITIEK, 5, Stat.KRITIEKSCHADE, 11), Stats.van(Stat.BEHENDIGHEID, 0.48, Stat.KRITIEK, 0.05));
        wapen(KLINKNAGELKRUISBOOG, "kruisboog", j, Element.VUUR, 7.7, 1.54, Stats.van(Stat.AANVALSSNELHEID, 6, Stat.BEHENDIGHEID, 6),
                Stats.van(Stat.BEHENDIGHEID, 0.46));
        wapen(TESLASTAF, "staf", m, Element.ROZE, 7.8, 1.56, Stats.van(Stat.ELEMENTSCHADE, 13, Stat.WIJSHEID, 4), Stats.van(Stat.WIJSHEID, 0.48));
        wapen(STOOMFLUIT, "staf", m, Element.WATER, 7.5, 1.50, Stats.van(Stat.WIJSHEID, 5, Stat.HEALKRACHT, 17), Stats.van(Stat.WIJSHEID, 0.45, Stat.HEALKRACHT, 0.17));
        List<LootTabel.Regel> w = new ArrayList<>();
        for (String id : WAPENS) {
            w.add(new LootTabel.Regel(id, 3));
        }
        LootTabellen.registreer("z7wezens:wapens", new LootTabel(w, 1, 1.0, 1.0, 0, 0));
    }

    private static List<LootTabel.Regel> regels(Object... paren) {
        List<LootTabel.Regel> l = new ArrayList<>();
        for (int i = 0; i + 1 < paren.length; i += 2) {
            l.add(new LootTabel.Regel((String) paren[i], (Integer) paren[i + 1]));
        }
        for (String s : WAPENS) {
            l.add(new LootTabel.Regel(s, 1));
        }
        return l;
    }

    private static void tabel(String mob, List<LootTabel.Regel> r, double kans, int muntMin, int muntMax) {
        LootTabellen.registreer("z7wezens:" + mob, new LootTabel(r, 1, DropBalans.gewoon(kans), 1.4, muntMin, muntMax));
        List<LootTabel.Regel> elite = new ArrayList<>(r);
        for (String s : SIERADEN) {
            elite.add(new LootTabel.Regel(s, 2));
        }
        LootTabellen.registreer("z7wezens:" + mob + "_elite", new LootTabel(elite, 2, DropBalans.elite(kans), DropBalans.eliteGeluk(3.4), muntMin * 3, muntMax * 3));
    }

    private static List<LootTabel.Regel> open(String extra, int gewicht) {
        List<Object> p = new ArrayList<>();
        for (String s : MONTEUR) {
            p.add(s);
            p.add(3);
        }
        for (String s : UITVINDER) {
            p.add(s);
            p.add(3);
        }
        p.add(extra);
        p.add(gewicht);
        return regels(p.toArray());
    }

    /** One table per creature (after {@link #basisTypes}). */
    public static void tabellen() {
        tabel("demper", open("koperring", 1), 0.3, 100, 170);
        tabel("demper_toeteraar", open("vonkoorbel", 1), 0.3, 100, 170);
        tabel("demper_rookguh", open("tandwielketting", 1), 0.32, 105, 180);
        tabel("demper_posterplakker", open("messingring", 1), 0.32, 105, 180);
        tabel("vonkje", open("vonkoorbel", 1), 0.12, 22, 55);
        tabel("vonkwezen", open("vonkoorbel", 2), 0.34, 115, 200);
        tabel("spoelvonk", open("opwindarmband", 2), 0.36, 120, 210);
        tabel("kopervonk", open("koperring", 2), 0.36, 125, 215);
        tabel("automaat_poetser", open("messingring", 1), 0.3, 100, 175);
        tabel("automaat_bezorger", open("koperring", 1), 0.3, 100, 175);
        tabel("automaat_oogster", open("tandwielketting", 2), 0.38, 125, 220);
        tabel("automaat_boor", open("opwindarmband", 2), 0.38, 130, 225);
        tabel("automaat_wachter", open("tandwielketting", 2), 0.42, 140, 250);
        tabel("stoomkever", open("opwindarmband", 1), 0.32, 105, 180);
    }

    // ---- crystals, pets, springs, feathers -----------------------------------------------------------------------------------

    /** Automatons drop the wind-up springs. */
    static boolean automaat(VadsrijkMob m) {
        return m instanceof Z7Wezen w && w.afloop() == Z7Wezen.Afloop.AFSTELLEN;
    }

    /** From Z7WezensRegistry.register: everything a zone-7 foe gives besides its table. */
    public static void haken() {
        Haken.VERSLAGEN.add(v -> {
            VadsrijkMob m = v.mob();
            if (m.mobLevel() < ZONE7_LEVEL - 2 || !(Z7WezensPlekken.inZone(m.getX(), m.getZ()) || m instanceof Z7Wezen)) {
                return;
            }
            boolean baas = m instanceof VadsrijkBaas;
            if (!(m instanceof Z7Wezen) && !baas) {
                return;   // (other slices' trash in our tiles drops their own things)
            }
            int q = Kristallen.dropKwaliteit(m.elite(), baas);
            double kans = baas ? 1.0 : m.elite() ? 0.35 : 0.08;
            for (ServerPlayer p : v.helpers()) {
                if (p.getRandom().nextDouble() < kans) {
                    ItemStack s = Kristallen.stack(KRISTALLEN.get(p.getRandom().nextInt(KRISTALLEN.size())), q, 1);
                    LootBundel.laatVallen(p, m.position().add(0, 0.5, 0), new LootTabel.Resultaat(List.of(s), 0), q);
                }
                int veer = baas ? 3 + p.getRandom().nextInt(4) : automaat(m) && p.getRandom().nextDouble() < 0.25 ? 1 : 0;
                if (veer > 0) {
                    ItemStack s = new ItemStack(Z7WezensRegistry.OPWINDVEERTJE.get(), veer);
                    LootBundel.laatVallen(p, m.position().add(0, 0.5, 0), new LootTabel.Resultaat(List.of(s), 0), 0);
                }
                if (m instanceof Z7Wezen w) {
                    if (w.huisdier() != null && p.getRandom().nextDouble() < w.huisdierKans() && !Huisdieren.heeft(p, w.huisdier())) {
                        Huisdieren.geef(p, w.huisdier());
                        p.sendSystemMessage(Component.translatable("vadsrijk.z7wezens.huisdier.gevonden",
                                Component.translatable("vadsrijk.huisdier." + w.huisdier() + ".naam")).withStyle(ChatFormatting.LIGHT_PURPLE));
                    }
                    if (w.leider() && p.getRandom().nextDouble() < 0.1) {
                        GoudenVeren.geef(p, 1);
                    }
                }
            }
        });
    }
}
