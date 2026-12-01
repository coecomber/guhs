package nl.juiced.guhs.feature.vadsrijk.zone8.verhaal;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import nl.juiced.guhs.feature.vadsrijk.economie.RijdierSoort;
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;
import nl.juiced.guhs.feature.vadsrijk.npc.Quest;
import nl.juiced.guhs.feature.vadsrijk.npc.Questlog;
import nl.juiced.guhs.feature.vadsrijk.voltooiing.NiemandslandBoek;
import nl.juiced.guhs.feature.vadsrijk.voltooiing.Voltooiing;
import nl.juiced.guhs.feature.vadsrijk.voltooiing.Voltooiing.Categorie;
import nl.juiced.guhs.feature.vadsrijk.voltooiing.Voltooiing.Ding;
import nl.juiced.guhs.feature.vadsrijk.voltooiing.Voltooiing.Staat;
import nl.juiced.guhs.feature.vadsrijk.voltooiing.ZoneBoeken;
import nl.juiced.guhs.feature.vadsrijk.wereld.WereldPlekken;
import nl.juiced.guhs.feature.vadsrijk.zone8.Z8Ids;
import nl.juiced.guhs.feature.vadsrijk.zone8.wereld.Z8WereldPlekken;
import nl.juiced.guhs.feature.vadsrijk.zonepoort.ZonePoort;

/**
 * The Verkenningsboek page of zone 8 (every row can be done alone and is counted) and zone 8's part of the no-man's-land pages. Names that
 * give the Das away are only shown once done (Ding.geheim); the Vergeten Vijfde Burcht is one secret, "???: Onder de streep".
 */
final class Z8Boek {
    static final String ID = "zone8", TITEL = "vr_kenner_van_het_ridderrijk";
    static final long BELONING = 180000;
    private static final String Z = Z8Verhaal.Z;

    private Z8Boek() {
    }

    static void registreer() {
        Voltooiing.registreer(new Voltooiing.ZoneBoek(ID, ZoneBoeken.T + "zone.zone8", TITEL, BELONING, Z8Boek::bouw));
        // the strip in front of the zone: only once the server opened zone 8 (until then these things are on nobody's page)
        NiemandslandBoek.quests(id -> id.startsWith("z8_nl_"), q -> open() ? Z8VerhaalPlekken.NPC.get(q.gever()) : null);
        NiemandslandBoek.bron("kampvuur", ZoneBoeken.T + "cat.kampvuur", "minecraft:campfire", () -> {
            BlockPos b = Z8VerhaalPlekken.poi("z8_nl_vuur");
            return open() && b != null ? List.of(ZoneBoeken.kampvuur(b, Z + "nl.vuur")) : List.of();
        });
        NiemandslandBoek.bron("plekje", ZoneBoeken.T + "cat.plekje", "minecraft:oak_sign", () -> {
            List<Ding> l = new ArrayList<>();
            for (String id : open() ? List.of("z8_nl_tapijtrust", "z8_nl_schildknaap") : List.<String>of()) {
                l.add(new Ding(id, Z + "nl." + id, "", ZoneBoeken.T + "hint.plekje", "", false, p -> bezocht(p, id), Z8WereldPlekken.plek(id)));
            }
            return l;
        });
    }

    private static boolean open() {
        return ZonePoort.open() >= 8;
    }

    private static Staat bezocht(ServerPlayer p, String id) {
        return Questlog.map(p, "z8_posten").getBooleanOr(id, false) ? Staat.KLAAR : Staat.NIETS;
    }

    private static Ding spel(String id, String meld) {
        return new Ding("z8spel_" + id, Z + "toernooi." + id, "", Z + "toernooi.hint", "", false,
                p -> Z8Haken.spel(p).getBooleanOr(meld, false) ? Staat.KLAAR : Staat.NIETS, null);
    }

    static List<Categorie> bouw() {
        String T = ZoneBoeken.T;
        List<String> geb = Z8VerhaalPlekken.GEBIEDEN;
        List<Categorie> l = new ArrayList<>();
        l.add(new Categorie("hoofd", T + "cat.hoofd", "minecraft:writable_book", ZoneBoeken.quests(8, Quest.Soort.HOOFD)));
        l.add(new Categorie("zij", T + "cat.zij", "minecraft:paper",   // (without the hidden orde: that is one secret below)
                ZoneBoeken.quests(8, Quest.Soort.ZIJ).stream().filter(d -> !d.id().startsWith("z8_mol")).toList()));
        List<Ding> geheim = new ArrayList<>(ZoneBoeken.geheimen(Z8Haken.SCHATTEN, Z8VerhaalPlekken.SCHAT, Z + "schat.naam.", geb));
        for (String id : List.of("hobby", "verslag", "bestelling", "duim", "bluf", "goed")) {
            geheim.add(new Ding("z8_brieven_" + id, Z + "brief.naam." + id, "", T + "hint.ergens", "", true,
                    p -> Questlog.map(p, Z8Haken.BRIEVEN).getBooleanOr(id, false) ? Staat.KLAAR : Staat.NIETS, Z8VerhaalPlekken.BRIEF.get(id)));
        }
        geheim.add(new Ding("z8_mol", Z + "geheim.mol", "", Z + "geheim.mol.hint", "", true,
                p -> Questlog.klaar(p, Z8Haken.MOL3) ? Staat.KLAAR : Questlog.vlag(p, Z8Ids.VLAG_MOL) ? Staat.BEZIG : Staat.NIETS, null));
        l.add(new Categorie("geheim", T + "cat.geheim", "minecraft:chest", geheim));
        l.add(new Categorie("knuffel", T + "cat.knuffel", "minecraft:pink_wool", ZoneBoeken.geheimen(Z8Haken.KNUFFELS, Z8VerhaalPlekken.KNUFFEL, Z + "knuffel.", geb)));
        l.add(new Categorie("posten", Z + "cat.posten", "minecraft:oak_sign", Z8VerhaalPlekken.POSTEN.keySet().stream().map(id -> new Ding(id, Z + "post." + id, "",
                Z + "post.hint", "", false, p -> bezocht(p, id), Z8WereldPlekken.plek(id))).toList()));
        l.add(new Categorie("toernooi", Z + "cat.toernooi", "minecraft:golden_apple", List.of(spel("steek", "steek:ster1"), spel("taart", "taart:ster1"),
                spel("boog", "boog:ster1"), spel("zeepkist", "zeepkist:ster1"), spel("pension", "pension:gast"), spel("wapen", "wapen:gemaakt"))));
        l.add(new Categorie("baas", T + "cat.baas", "guhs:vr_kussenzwaard", List.of(
                ZoneBoeken.baas("z8_reus", Z + "baas.reus", "z8_rijk", false, "z8_s04_reus", "guhs:vr_z8_baas_reus"),
                ZoneBoeken.baas("z8_draak", Z + "baas.draak", "z8_rijk", false, "z8_s03_heimwee", "guhs:vr_z8_baas_draak"),
                ZoneBoeken.baas("z8_harnas", Z + "baas.harnas", "z8_kroonheuvel", false, Z8Ids.HQ05, "guhs:vr_z8kerker_baas_harnas"),
                // (the raid: its own first-kill key, or the flag its clear sets)
                new Ding("baas_z8_raid", Z + "onthuld.baas", "", T + "hint.baas", "vadsrijk.kern.gebied.z8_dassenland", true, Z8Boek::raid, null))));
        List<WereldPlekken.Uitkijk> uit = new ArrayList<>();
        for (String id : Z8VerhaalPlekken.UITKIJK_IDS) {
            uit.add(new WereldPlekken.Uitkijk(id, Z8VerhaalPlekken.poi(id)));
        }
        l.add(new Categorie("uitkijk", T + "cat.uitkijk", "minecraft:spyglass", ZoneBoeken.uitkijken(uit, geb)));
        l.add(new Categorie("kampvuur", T + "cat.kampvuur", "minecraft:campfire", ZoneBoeken.kampvuren(Z8VerhaalPlekken.KAMPVUREN, geb)));
        ZoneBoeken.dieren(l, 8, rijdieren());
        l.add(new Categorie("gebieden", T + "cat.gebieden", "minecraft:map", ZoneBoeken.gebieden(geb)));
        return l;
    }

    private static Staat raid(ServerPlayer p) {
        return Questlog.vlag(p, Z8Ids.VLAG_BRIE_OM) || Spelers.data(p).gezien.contains("baaskill:guhs:vr_z8raid_baas_brie") ? Staat.KLAAR : Staat.NIETS;
    }

    /** The zone's mounts that exist in this tree (the rijden slice adds them to RijdierSoort). */
    static RijdierSoort[] rijdieren() {
        List<RijdierSoort> l = new ArrayList<>();
        for (RijdierSoort s : RijdierSoort.values()) {
            if (List.of("RIDDERPAARD", "REUZENZWAAN", "ZEEPKIST").contains(s.name())) {
                l.add(s);
            }
        }
        return l.toArray(new RijdierSoort[0]);
    }
}
