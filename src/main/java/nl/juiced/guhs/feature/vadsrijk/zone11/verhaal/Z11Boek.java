package nl.juiced.guhs.feature.vadsrijk.zone11.verhaal;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import nl.juiced.guhs.feature.vadsrijk.economie.RijdierSoort;
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;
import nl.juiced.guhs.feature.vadsrijk.npc.Quest;
import nl.juiced.guhs.feature.vadsrijk.npc.Questlog;
import nl.juiced.guhs.feature.vadsrijk.voltooiing.Voltooiing;
import nl.juiced.guhs.feature.vadsrijk.voltooiing.Voltooiing.Categorie;
import nl.juiced.guhs.feature.vadsrijk.voltooiing.Voltooiing.Ding;
import nl.juiced.guhs.feature.vadsrijk.voltooiing.Voltooiing.Staat;
import nl.juiced.guhs.feature.vadsrijk.voltooiing.ZoneBoeken;
import nl.juiced.guhs.feature.vadsrijk.wereld.WereldPlekken;
import nl.juiced.guhs.feature.vadsrijk.zone11.Z11Ids;
import nl.juiced.guhs.feature.vadsrijk.zone11.Z11Stand;

/**
 * The Verkenningsboek page of zone 11 (VERHAAL11 11): main (18) and side missions (41, the mount, field boss and secret quests included), the
 * 28 Kinderbriefjes, 9 campfires, 8 lookouts, 5 treasures, 4 secrets (the last reads "???: Wie vroeg het eerst?" until found), the 4 field
 * bosses, the raid and the end boss, the 5 letters, the 4 games (one star), the 4 rings freed (the pink creeping inwards), the areas (four
 * rings and the Schaal); pets and mounts shown, never counted (2026-11-28). 250.000 munten, title Bevrijder van het Keizerrijk.
 */
final class Z11Boek {
    static final long BELONING = 250000;
    static final List<String> GEBIEDEN = List.of("zone11_land1", "zone11_land2", "zone11_stad", "zone11_trappen", "zone11_schaal");
    private static final String Z = Z11Verhaal.Z, T = ZoneBoeken.T;

    private Z11Boek() {
    }

    static void registreer() {
        Voltooiing.registreer(new Voltooiing.ZoneBoek(Z11Ids.BOEK, T + "zone.zone11", Z11Ids.BOEK_TITEL, BELONING, Z11Boek::bouw));
    }

    private static Ding ding(String id, String naam, String naamArg, String hint, String hintArg, boolean geheim, Predicate<ServerPlayer> af) {
        return new Ding(id, naam, naamArg, hint, hintArg, geheim, p -> af.test(p) ? Staat.KLAAR : Staat.NIETS, null);
    }

    static List<Categorie> bouw() {
        List<Categorie> l = new ArrayList<>();
        l.add(new Categorie("hoofd", T + "cat.hoofd", "minecraft:writable_book", ZoneBoeken.quests(11, Quest.Soort.HOOFD)));
        List<Ding> zij = new ArrayList<>();
        for (Quest.Soort soort : List.of(Quest.Soort.ZIJ, Quest.Soort.RIJDIER, Quest.Soort.GEHEIM)) {
            zij.addAll(ZoneBoeken.quests(11, soort));
        }
        l.add(new Categorie("zij", T + "cat.zij", "minecraft:paper", zij));
        List<Ding> brief = new ArrayList<>();
        for (int n = 1; n <= Z11Ids.BRIEFJES; n++) {
            int nr = n;
            brief.add(new Ding(Z11Ids.briefjeVlag(n), Z + "briefje.naam", "" + n, Z + "briefje.hint",
                    "vadsrijk.kern.gebied." + Z11Ids.LANDEN.get(Z11Ids.ringVanBriefje(n) - 1), false, p -> Z11Stand.briefje(p, nr) ? Staat.KLAAR : Staat.NIETS, null));
        }
        l.add(new Categorie("briefjes", Z + "cat.briefjes", "minecraft:paper", brief));
        List<Ding> vuur = new ArrayList<>();
        for (Map.Entry<String, BlockPos> e : Z11VerhaalPlekken.KAMPVUUR.entrySet()) {
            vuur.add(ZoneBoeken.kampvuur(e.getValue(), Z + "kampvuur." + e.getKey()));
        }
        l.add(new Categorie("kampvuur", T + "cat.kampvuur", "minecraft:campfire", vuur));
        List<WereldPlekken.Uitkijk> uit = new ArrayList<>();
        for (String id : Z11VerhaalPlekken.UITKIJK_IDS) {
            BlockPos b = Z11VerhaalPlekken.poi(id);
            if (b != null) {
                uit.add(new WereldPlekken.Uitkijk(id, b));
            }
        }
        l.add(new Categorie("uitkijk", T + "cat.uitkijk", "minecraft:spyglass", ZoneBoeken.uitkijken(uit, GEBIEDEN)));
        l.add(new Categorie("schat", Z + "cat.schat", "minecraft:gold_ingot", ZoneBoeken.geheimen(Z11Haken.SCHATTEN, Z11VerhaalPlekken.SCHAT, Z + "schat.naam.", GEBIEDEN)));
        List<Ding> geheim = new ArrayList<>();
        for (String id : Z11Ids.GEHEIMEN) {
            geheim.add(ding(id, Z + "geheim." + id, "", Z + "geheim.hint." + id, "", true, p -> Z11Vondsten.geheim(p, id)));
        }
        l.add(new Categorie("geheim", T + "cat.geheim", "minecraft:chest", geheim));
        l.add(new Categorie("baas", T + "cat.baas", "guhs:vr_kussenzwaard", List.of(
                ZoneBoeken.baas("zone11_kudde", Z + "baas.kudde", "zone11_kudde", false, "zone11_r1_4_kudde", "guhs:vr_zone11_baas_kudde"),
                ZoneBoeken.baas("zone11_grote_pomp", Z + "baas.pomp", "zone11_grote_pomp", false, "zone11_r2_2_grote_pomp", "guhs:vr_zone11_baas_grote_pomp"),
                ZoneBoeken.baas("zone11_stempelkolos", Z + "baas.kolos", "zone11_stempelkolos", false, "zone11_r3_3_stempelkolos", "guhs:vr_zone11_baas_stempelkolos"),
                ZoneBoeken.baas("zone11_vingerwacht", Z + "baas.vingerwacht", "zone11_vingerwacht", false, "zone11_r4_1_vingerwacht",
                        "guhs:vr_zone11_baas_vingerwacht"))));
        l.add(new Categorie("raid", Z + "cat.raid", "minecraft:iron_door", List.of(
                new Ding("zone11_raid", Z + "baas.raid", "", Z + "baas.hint.raid", "", false, Z11Boek::raid, null),
                new Ding("zone11_keizer", Z + "baas.keizer", "", Z + "baas.hint.keizer", "", true,
                        p -> Questlog.vlag(p, Z11Ids.VLAG_KEIZER) ? Staat.KLAAR : Questlog.actief(p, Z11Ids.HOOFD.get(16)) ? Staat.BEZIG : Staat.NIETS, null))));
        List<Ding> brieven = new ArrayList<>();
        for (String id : Z11Ids.BRIEVEN) {
            brieven.add(ding("zone11_brief_" + id, Z + "brief.naam." + id, "", T + "hint.ergens", "", true, p -> Z11Vondsten.heeftBrief(p, id)));
        }
        l.add(new Categorie("brieven", Z + "cat.brieven", "minecraft:map", brieven));
        List<Ding> spel = new ArrayList<>();
        for (String s : Z11Ids.SPELEN) {
            spel.add(ding("zone11_spel_" + s, Z + "spel." + s, "", Z + "spel.hint." + s, "", false, p -> Z11Haken.spel(p).getBooleanOr(s + ":ster", false)));
        }
        l.add(new Categorie("spelen", Z + "cat.spelen", "minecraft:minecart", spel));
        List<Ding> vrij = new ArrayList<>();
        for (int n = 1; n <= 4; n++) {
            int nr = n;
            vrij.add(ding("zone11_bevrijd_" + n, Z + "bevrijd." + n, "", Z + "bevrijd.hint", "", false, p -> Z11Stand.vrij(p, nr)));
        }
        l.add(new Categorie("bevrijd", Z + "cat.bevrijd", "minecraft:pink_tulip", vrij));
        dieren(l);
        l.add(new Categorie("gebieden", T + "cat.gebieden", "minecraft:map", ZoneBoeken.gebieden(GEBIEDEN)));
        return l;
    }

    private static Staat raid(ServerPlayer p) {
        return Questlog.vlag(p, Z11Ids.VLAG_RAID) || Spelers.data(p).extra(Z11Ids.RAID_DATA).getBooleanOr("clear", false)
                || Spelers.data(p).gezien.contains("baaskill:guhs:vr_zone11_raid_baas_pecorino") ? Staat.KLAAR : Staat.NIETS;
    }

    /** Pets and mounts (shown, never counted); until the wezens and rijden slices are in the tree, their rows wait under "later". */
    private static void dieren(List<Categorie> l) {
        int voor = l.size();
        ZoneBoeken.dieren(l, Z11Ids.ZONE, rijdieren());
        boolean huisdier = l.stream().skip(voor).anyMatch(c -> c.id().equals("huisdier")), rijdier = rijdieren().length > 0;
        if (!huisdier) {
            List<Ding> d = new ArrayList<>();
            for (String h : Z11Ids.HUISDIEREN) {
                d.add(new Ding("huisdier_" + h, Z + "dier." + h, "", Z + "dier.hint." + h, "", false, p -> Staat.NIETS, null, true));
            }
            l.add(new Categorie("huisdier", T + "cat.huisdier", "minecraft:lead", d, true));
        }
        // the B looks (earned with the games and the book, slice rijden): shown, never counted
        List<Ding> b = new ArrayList<>();
        for (int i = 0; i < Z11Ids.RIJDIEREN_B.size(); i++) {
            String id = Z11Ids.RIJDIEREN_B.get(i);
            b.add(new Ding("rijdier_" + id, Z + "dier." + id, "", Z + "dier.hint." + id, "", false, p -> heeftB(p, id) ? Staat.KLAAR : Staat.NIETS, null, true));
        }
        for (int i = 0; i < l.size(); i++) {
            Categorie c = l.get(i);
            if (rijdier && c.id().equals("rijdier")) {
                List<Ding> d = new ArrayList<>(c.dingen());
                d.addAll(b);
                l.set(i, new Categorie(c.id(), c.naamKey(), c.icoon(), d, true));
            }
        }
        if (!rijdier) {
            List<Ding> d = new ArrayList<>(b);
            for (String r : List.of("ploegos", "pompdraisine", "formulierenvlieger", "vahoegje")) {
                d.add(new Ding("rijdier_" + r, Z + "dier." + r, "", Z + "dier.hint." + r, "", false, p -> Staat.NIETS, null, true));
            }
            l.add(new Categorie("rijdier", T + "cat.rijdier", "minecraft:saddle", d, true));
        }
    }

    /** Does this player have B look {@code id} (slice rijden's Z11Rijdieren.heeftB(p, id), by name; false while it is not in the tree)? */
    static boolean heeftB(ServerPlayer p, String id) {
        try {
            Class<?> c = Class.forName("nl.juiced.guhs.feature.vadsrijk.zone11.rijdieren.Z11Rijdieren");
            return (Boolean) c.getMethod("heeftB", ServerPlayer.class, String.class).invoke(null, p, id);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError ex) {
            return false;
        }
    }

    /** The zone's mounts that exist in this tree (the rijden slice adds them to RijdierSoort). */
    static RijdierSoort[] rijdieren() {
        List<RijdierSoort> l = new ArrayList<>();
        for (RijdierSoort s : RijdierSoort.values()) {
            if (List.of("PLOEGOS", "POMPDRAISINE", "FORMULIERENVLIEGER").contains(s.name())) {
                l.add(s);
            }
        }
        return l.toArray(new RijdierSoort[0]);
    }
}
