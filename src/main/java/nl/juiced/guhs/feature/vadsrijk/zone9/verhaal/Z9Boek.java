package nl.juiced.guhs.feature.vadsrijk.zone9.verhaal;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

import net.minecraft.server.level.ServerPlayer;
import nl.juiced.guhs.feature.vadsrijk.economie.RijdierSoort;
import nl.juiced.guhs.feature.vadsrijk.npc.Quest;
import nl.juiced.guhs.feature.vadsrijk.npc.Questlog;
import nl.juiced.guhs.feature.vadsrijk.voltooiing.Voltooiing;
import nl.juiced.guhs.feature.vadsrijk.voltooiing.Voltooiing.Categorie;
import nl.juiced.guhs.feature.vadsrijk.voltooiing.Voltooiing.Ding;
import nl.juiced.guhs.feature.vadsrijk.voltooiing.Voltooiing.Staat;
import nl.juiced.guhs.feature.vadsrijk.voltooiing.ZoneBoeken;
import nl.juiced.guhs.feature.vadsrijk.wereld.WereldPlekken;
import nl.juiced.guhs.feature.vadsrijk.zone9.Z9Ids;
import nl.juiced.guhs.feature.vadsrijk.zone9.Z9Stand;

/**
 * The Verkenningsboek page of zone 9 (BOUWPLAN9 6): closing lines instead of main quests, strips instead of knuffels (in the order of the
 * story, with the gaps in between). Every row can be done alone and is counted. Doornguhsje is "???: Zzz" until you found her.
 */
final class Z9Boek {
    static final String ID = "zone9", TITEL = "vr_kenner_van_het_boek";
    static final long BELONING = 120000;
    private static final String Z = Z9Verhaal.Z, T = ZoneBoeken.T;

    private Z9Boek() {
    }

    static void registreer() {
        Voltooiing.registreer(new Voltooiing.ZoneBoek(ID, T + "zone.zone9", TITEL, BELONING, Z9Boek::bouw));
    }

    private static Ding ding(String id, String naam, String hint, boolean geheim, Predicate<ServerPlayer> af) {
        return new Ding(id, naam, "", hint, "", geheim, p -> af.test(p) ? Staat.KLAAR : Staat.NIETS, null);
    }

    static List<Categorie> bouw() {
        List<String> geb = Z9VerhaalPlekken.GEBIEDEN;
        List<Categorie> l = new ArrayList<>();
        List<Ding> slot = new ArrayList<>();
        for (String s : Z9Ids.SPROOKJES) {   // (the line itself only once it is back; the hint says which tale, for hers only "Zzz")
            slot.add(ding("z9_slot_" + s, Z + "slotregel." + s, s.equals("doorn") ? Z + "geheim.doorn.hint" : Z + "sprookje." + s, true, p -> Z9Stand.slot(p, s)));
        }
        l.add(new Categorie("slotregels", Z + "cat.slotregels", "minecraft:writable_book", slot));
        List<Ding> strook = new ArrayList<>();
        for (int k = 1; k <= Z9Ids.STROOKJES; k++) {
            int nr = k;
            strook.add(ding("z9_strook_" + k, Z + "strook." + k, Z + "strook.hint", true, p -> Z9Stand.strook(p, nr)));
        }
        l.add(new Categorie("strookjes", Z + "cat.strookjes", "minecraft:paper", strook));
        List<Ding> zij = new ArrayList<>();
        for (Quest.Soort soort : List.of(Quest.Soort.ZIJ, Quest.Soort.RIJDIER)) {
            for (Ding d : ZoneBoeken.quests(9, soort)) {
                boolean haar = d.id().startsWith("z9_do");
                zij.add(haar ? new Ding(d.id(), d.naamKey(), d.naamArg(), Z + "geheim.doorn.hint", "", true, d.staat(), null) : d);
            }
        }
        l.add(new Categorie("zij", T + "cat.zij", "minecraft:feather", zij));
        List<Ding> altijd = new ArrayList<>();
        for (int i = 0; i < Z9Ids.SPELEN.size(); i++) {
            String s = Z9Ids.SPELEN.get(i), tale = Z9Ids.SPROOKJES.get(i);
            altijd.add(ding("z9_spel_" + s, Z + "spel." + s, tale.equals("doorn") ? Z + "geheim.doorn.hint" : Z + "sprookje." + tale, tale.equals("doorn"),
                    p -> Z9Haken.spel(p).getBooleanOr(s + ":gespeeld", false)));
        }
        l.add(new Categorie("altijd", Z + "cat.altijd", "minecraft:cookie", altijd));
        l.add(new Categorie("baas", T + "cat.baas", "guhs:vr_kussenzwaard", List.of(
                ZoneBoeken.baas("z9_wolf", Z + "baas.wolf", "z9_bigguhs", false, "z9_bi2_wolf", "guhs:vr_z9_baas_wolf"))));
        List<Ding> geheim = new ArrayList<>();
        geheim.add(ding("z9_doorn", Z + "geheim.doorn", Z + "geheim.doorn.hint", true, p -> Questlog.vlag(p, Z9Ids.VLAG_DOORN)));
        geheim.add(ding("z9_ezelsoor", Z + "geheim.ezelsoor", Z + "geheim.ezelsoor.hint", true, Z9Stand::ezelsoor));
        for (String id : Z9Vondsten.GEHEIMEN) {
            geheim.add(new Ding(id, Z + "geheim." + id, "", T + "hint.ergens", "", true,
                    p -> Questlog.map(p, Z9Haken.GEHEIM).getBooleanOr(id, false) ? Staat.KLAAR : Staat.NIETS, Z9VerhaalPlekken.poi(id)));
        }
        l.add(new Categorie("geheim", T + "cat.geheim", "minecraft:chest", geheim));
        l.add(new Categorie("schat", Z + "cat.schat", "minecraft:gold_ingot", ZoneBoeken.geheimen(Z9Haken.SCHATTEN, Z9VerhaalPlekken.SCHAT, Z + "schat.naam.", geb)));
        List<Ding> brief = new ArrayList<>();
        for (String id : Z9Ids.BRIEVEN) {
            brief.add(ding("z9_brief_" + id, Z + "brief.naam." + id, T + "hint.ergens", true, p -> Z9Verhaal.heeftBrief(p, id)));
        }
        l.add(new Categorie("brieven", Z + "cat.brieven", "minecraft:map", brief));
        List<WereldPlekken.Uitkijk> uit = new ArrayList<>();
        for (String id : Z9VerhaalPlekken.UITKIJK_IDS) {
            uit.add(new WereldPlekken.Uitkijk(id, Z9VerhaalPlekken.poi(id)));
        }
        l.add(new Categorie("uitkijk", T + "cat.uitkijk", "minecraft:spyglass", ZoneBoeken.uitkijken(uit, geb)));
        l.add(new Categorie("kampvuur", T + "cat.kampvuur", "minecraft:campfire", List.of(
                ZoneBoeken.kampvuur(Z9VerhaalPlekken.KAMPVUREN.get(0), Z + "kampvuur.0"), ZoneBoeken.kampvuur(Z9VerhaalPlekken.KAMPVUREN.get(1), Z + "kampvuur.1"),
                ZoneBoeken.kampvuur(Z9VerhaalPlekken.KAMPVUREN.get(2), Z + "kampvuur.2"), ZoneBoeken.kampvuur(Z9VerhaalPlekken.KAMPVUREN.get(3), Z + "kampvuur.3"))));
        ZoneBoeken.dieren(l, 9, rijdieren());
        return l;
    }

    /** The zone's mounts that exist in this tree (the rijden slice adds them to RijdierSoort). */
    static RijdierSoort[] rijdieren() {
        List<RijdierSoort> l = new ArrayList<>();
        for (RijdierSoort s : RijdierSoort.values()) {
            if (List.of("POMPOENKOETS", "VOORLEESBOEK").contains(s.name())) {
                l.add(s);
            }
        }
        return l.toArray(new RijdierSoort[0]);
    }
}
