package nl.juiced.guhs.feature.vadsrijk.piep.leven;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import net.minecraft.core.BlockPos;
import nl.juiced.guhs.feature.vadsrijk.economie.RijdierSoort;
import nl.juiced.guhs.feature.vadsrijk.npc.Quest;
import nl.juiced.guhs.feature.vadsrijk.npc.Questlog;
import nl.juiced.guhs.feature.vadsrijk.npc.Quests;
import nl.juiced.guhs.feature.vadsrijk.voltooiing.Voltooiing;
import nl.juiced.guhs.feature.vadsrijk.voltooiing.Voltooiing.Categorie;
import nl.juiced.guhs.feature.vadsrijk.voltooiing.Voltooiing.Ding;
import nl.juiced.guhs.feature.vadsrijk.voltooiing.Voltooiing.Staat;
import nl.juiced.guhs.feature.vadsrijk.voltooiing.Voltooiing.ZoneBoek;
import nl.juiced.guhs.feature.vadsrijk.voltooiing.ZoneBoeken;

/**
 * Het Piep Paradijs in the Verkenningsboek: a page of its own (not a numbered zone, BoekIndeling.ERNA puts it after zone 7), only there
 * once you found the place. 100 % = the little quests + Vriendjes (the knuffelalbum; rare variants shown, not counted) + Plekjes (the
 * quarters + the 8 picnic blankets) + Geheimen + Activiteiten (the Blub choir once, one thing of every craft here). Reward: the title
 * "Vriend van het Paradijs" and Vadsmunten; the sweet clothes come from kleding.Cosmetica (boek:zone_piep:50 / :100). Pets and the
 * mount are shown, never counted.
 */
public final class PpBoek {
    public static final String ID = "zone_piep", TITEL = "vr_vriend_van_het_paradijs";
    static final long BELONING = 25000;
    private static final String T = ZoneBoeken.T, Z = PpHaken.Z;
    /** The activities: id -> any of these events (reported by the ambacht slice's spots here, or our own choir). */
    static final Map<String, String[]> ACTIVITEITEN = new java.util.LinkedHashMap<>();
    static {
        ACTIVITEITEN.put("koortje", new String[] {"koortje_klaar"});
        ACTIVITEITEN.put("plukken", new String[] {"geplukt", "bloemen"});
        ACTIVITEITEN.put("vissen", new String[] {"gevist"});
        ACTIVITEITEN.put("honing", new String[] {"honing"});
        ACTIVITEITEN.put("fruit", new String[] {"fruit"});
    }

    private PpBoek() {
    }

    static void registreer() {
        Voltooiing.VERBORGEN.put(ID, PpGebied::gevonden);
        Voltooiing.registreer(new ZoneBoek(ID, T + "zone." + ID, TITEL, BELONING, PpBoek::bouw));
    }

    static List<Categorie> bouw() {
        List<Categorie> l = new ArrayList<>();
        List<Ding> quests = new ArrayList<>();
        for (Quest q : Quests.alle().values()) {
            if (ZoneBoeken.paradijs(q.id())) {
                quests.add(new Ding(q.id(), q.titelKey(), "", T + "hint.quest", "vadsrijk.npc.naam." + q.gever(), true, p -> {
                    int s = Questlog.status(p, q.id());
                    return s == Questlog.KLAAR ? Staat.KLAAR : s == Questlog.ACTIEF ? Staat.BEZIG : Staat.NIETS;
                }, null));
            }
        }
        l.add(new Categorie("zij", T + "cat.zij", "minecraft:paper", quests));
        List<Ding> vriendjes = PpAlbumBrug.vriendjes();
        if (!vriendjes.isEmpty()) {
            l.add(new Categorie("vriendjes", Z + "cat.vriendjes", "guhs:pieppiepmuisje", vriendjes));
        }
        List<Ding> plekjes = new ArrayList<>();
        PpLevenPlekken.WIJKEN.forEach((id, b) -> plekjes.add(plek(PpHaken.PLEKJES, id, b, Z + "hint.plekje", false)));
        l.add(new Categorie("plekje", T + "cat.plekje", "minecraft:oak_sign", plekjes));
        List<Ding> kleedjes = new ArrayList<>();
        PpLevenPlekken.KLEEDJES.forEach((id, b) -> {
            Ding d = ZoneBoeken.kampvuur(b, Z + "plek." + id);
            kleedjes.add(new Ding(d.id(), d.naamKey(), "", Z + "hint.kleedje", "", false, d.staat(), b));
        });
        l.add(new Categorie("kampvuur", Z + "cat.kleedje", "guhs:park_picknickkleed", kleedjes));   // (id "kampvuur": KampvuurReizen reads it)
        List<Ding> geheim = new ArrayList<>();
        PpLevenPlekken.GEHEIMEN.forEach((id, b) -> geheim.add(plek(PpHaken.GEHEIMEN, id, b, Z + "hint." + id, true)));
        l.add(new Categorie("geheim", T + "cat.geheim", "minecraft:chest", geheim));
        List<Ding> doen = new ArrayList<>();
        ACTIVITEITEN.forEach((id, events) -> doen.add(new Ding("doen_" + id, Z + "doen." + id, "", Z + "doen." + id + ".hint", "", false,
                p -> PpHaken.meldGedaan(p, events) ? Staat.KLAAR : Staat.NIETS, null)));
        l.add(new Categorie("doen", Z + "cat.doen", "minecraft:note_block", doen));
        List<Ding> dieren = ZoneBoeken.paradijsHuisdieren();
        if (!dieren.isEmpty()) {
            l.add(new Categorie("huisdier", T + "cat.huisdier", "minecraft:lead", dieren, true));
        }
        for (RijdierSoort s : RijdierSoort.values()) {
            if (s.name().equals("PLUISEENHOORN")) {
                l.add(new Categorie("rijdier", T + "cat.rijdier", "minecraft:saddle", ZoneBoeken.rijdieren(s), true));
            }
        }
        return l;
    }

    private static Ding plek(String lijst, String id, BlockPos b, String hint, boolean geheim) {
        return new Ding(lijst + "_" + id, Z + "plek." + id, "", hint, "", geheim, p -> Questlog.map(p, lijst).getBooleanOr(id, false) ? Staat.KLAAR : Staat.NIETS, b);
    }
}
