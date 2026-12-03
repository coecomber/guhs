package nl.juiced.guhs.feature.vadsrijk.zone10.verhaal;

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
import nl.juiced.guhs.feature.vadsrijk.zone10.Z10Ids;
import nl.juiced.guhs.feature.vadsrijk.zone10.Z10Stand;

/**
 * The Verkenningsboek page of zone 10 (VERHAAL10 11): main and side missions, the 21 Gelukssteentjes (laying them back is not needed for
 * 100 %), campfires, lookouts, treasures, secrets (Het Vergeten Rijk stays "???" until hq04), field bosses, the dungeon and the raid, the
 * letters, the games (one star), the areas; pets and mounts shown, never counted (2026-11-28). Every row can be done alone.
 */
final class Z10Boek {
    static final long BELONING = 200000;
    private static final String Z = Z10Verhaal.Z, T = ZoneBoeken.T;

    private Z10Boek() {
    }

    static void registreer() {
        Voltooiing.registreer(new Voltooiing.ZoneBoek(Z10Ids.BOEK, T + "zone.zone10", Z10Ids.BOEK_TITEL, BELONING, Z10Boek::bouw));
    }

    private static Ding ding(String id, String naam, String naamArg, String hint, boolean geheim, Predicate<ServerPlayer> af, BlockPos plek) {
        return new Ding(id, naam, naamArg, hint, "", geheim, p -> af.test(p) ? Staat.KLAAR : Staat.NIETS, plek);
    }

    static List<Categorie> bouw() {
        List<String> geb = Z10VerhaalPlekken.GEBIEDEN;
        List<Categorie> l = new ArrayList<>();
        l.add(new Categorie("hoofd", T + "cat.hoofd", "minecraft:writable_book", ZoneBoeken.quests(10, Quest.Soort.HOOFD)));
        List<Ding> zij = new ArrayList<>();
        for (Quest.Soort soort : List.of(Quest.Soort.ZIJ, Quest.Soort.RIJDIER)) {
            zij.addAll(ZoneBoeken.quests(10, soort));
        }
        l.add(new Categorie("zij", T + "cat.zij", "minecraft:paper", zij));
        List<Ding> steen = new ArrayList<>();
        for (int n = 1; n <= Z10Ids.STEENTJES; n++) {
            int nr = n;
            steen.add(new Ding("zone10_steentje_" + n, Z + "steentje.naam", "" + n, "vadsrijk.kern.gebied." + Z10Ids.HALLEN.get(Z10Ids.halVanSteentje(n) - 1), "",
                    false, p -> Z10Stand.steentje(p, nr) ? Staat.KLAAR : Staat.NIETS, null));
        }
        l.add(new Categorie("steentjes", Z + "cat.steentjes", "minecraft:flint", steen));
        List<Ding> vuur = new ArrayList<>();
        for (Map.Entry<String, BlockPos> e : Z10VerhaalPlekken.KAMPVUUR.entrySet()) {
            vuur.add(ZoneBoeken.kampvuur(e.getValue(), Z + "kampvuur." + e.getKey()));
        }
        l.add(new Categorie("kampvuur", T + "cat.kampvuur", "minecraft:campfire", vuur));
        List<WereldPlekken.Uitkijk> uit = new ArrayList<>();
        for (String id : Z10VerhaalPlekken.UITKIJK_IDS) {
            BlockPos b = Z10VerhaalPlekken.poi(id);
            if (b != null) {
                uit.add(new WereldPlekken.Uitkijk(id, b));
            }
        }
        l.add(new Categorie("uitkijk", T + "cat.uitkijk", "minecraft:spyglass", ZoneBoeken.uitkijken(uit, geb)));
        l.add(new Categorie("schat", Z + "cat.schat", "minecraft:gold_ingot", ZoneBoeken.geheimen(Z10Haken.SCHATTEN, Z10VerhaalPlekken.SCHAT, Z + "schat.naam.", geb)));
        List<Ding> geheim = new ArrayList<>();
        for (String id : Z10Ids.GEHEIMEN) {
            geheim.add(ding(id, Z + "geheim." + id, "", Z + "geheim.hint." + id, true, p -> Z10Vondsten.geheim(p, id), null));
        }
        geheim.add(new Ding("zone10_rijk", Z + "geheim.rijk", "", Z + "geheim.rijk.hint", "", true,
                p -> Questlog.vlag(p, Z10Ids.VLAG_RIJK) ? Staat.KLAAR : Staat.NIETS, null));
        l.add(new Categorie("geheim", T + "cat.geheim", "minecraft:chest", geheim));
        l.add(new Categorie("baas", T + "cat.baas", "guhs:vr_kussenzwaard", List.of(
                ZoneBoeken.baas("zone10_boorworm", Z + "baas.boorworm", "zone10_put", false, "zone10_di5_boorworm", "guhs:vr_zone10_baas_boorworm"),
                ZoneBoeken.baas("zone10_kristalreus", Z + "baas.kristalreus", "zone10_reuzenbed", false, "zone10_kk2_kristalreus", "guhs:vr_zone10_baas_kristalreus"))));
        l.add(new Categorie("kerker", Z + "cat.kerker", "minecraft:iron_pickaxe", List.of(
                new Ding("zone10_kerker", Z + "baas.kerker", "", Z + "baas.hint.kerker", "", false,
                        p -> Questlog.vlag(p, Z10Ids.VLAG_KERKER_KLAAR) ? Staat.KLAAR : Questlog.vlag(p, Z10Ids.VLAG_SCHACHT_NUL) ? Staat.BEZIG : Staat.NIETS, null),
                new Ding("zone10_raid", Z + "baas.raid", "", Z + "baas.hint.raid", "", false, Z10Boek::raid, null))));
        List<Ding> brief = new ArrayList<>();
        for (String id : Z10Ids.BRIEVEN) {
            brief.add(ding("zone10_brief_" + id, Z + "brief.naam." + id, "", T + "hint.ergens", true, p -> Z10Verhaal.heeftBrief(p, id), null));
        }
        l.add(new Categorie("brieven", Z + "cat.brieven", "minecraft:map", brief));
        List<Ding> spel = new ArrayList<>();
        for (String s : Z10Ids.SPELEN) {
            spel.add(ding("zone10_spel_" + s, Z + "spel." + s, "", Z + "spel.hint." + s, false, p -> Z10Haken.spel(p).getBooleanOr(s + ":ster", false), null));
        }
        l.add(new Categorie("spelen", Z + "cat.spelen", "minecraft:minecart", spel));
        dieren(l);
        l.add(new Categorie("gebieden", T + "cat.gebieden", "minecraft:map", ZoneBoeken.gebieden(geb)));
        return l;
    }

    private static Staat raid(ServerPlayer p) {
        return Questlog.vlag(p, Z10Ids.VLAG_DUIM_OM) || Spelers.data(p).gezien.contains("baaskill:guhs:vr_zone10_raid_baas_drukduim") ? Staat.KLAAR : Staat.NIETS;
    }

    /** Pets and mounts (shown, never counted); until the wezens and rijden slices are in the tree, their rows wait under "later". */
    private static void dieren(List<Categorie> l) {
        int voor = l.size();
        ZoneBoeken.dieren(l, Z10Ids.ZONE, rijdieren());
        boolean huisdier = l.stream().skip(voor).anyMatch(c -> c.id().equals("huisdier")), rijdier = rijdieren().length > 0;
        if (!huisdier) {
            List<Ding> d = new ArrayList<>();
            for (String h : Z10Ids.HUISDIEREN) {
                d.add(new Ding("huisdier_" + h, Z + "dier." + h, "", Z + "dier.hint." + h, "", false, p -> Staat.NIETS, null, true));
            }
            l.add(new Categorie("huisdier", T + "cat.huisdier", "minecraft:lead", d, true));
        }
        // the B looks (earned with the games and the lookouts, slice rijden): shown, never counted
        List<Ding> b = new ArrayList<>();
        for (int i = 0; i < Z10Ids.RIJDIEREN_B.size(); i++) {
            String id = Z10Ids.RIJDIEREN_B.get(i), a = Z10Ids.RIJDIEREN.get(i);
            b.add(new Ding("rijdier_" + id, Z + "dier." + id, "", Z + "dier.hint." + id, "", false, p -> heeftB(p, a) ? Staat.KLAAR : Staat.NIETS, null, true));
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
            List<Ding> d = new ArrayList<>();
            for (String r : Z10Ids.RIJDIEREN) {
                d.add(new Ding("rijdier_" + r, Z + "dier." + r, "", Z + "dier.hint." + r, "", false, p -> Staat.NIETS, null, true));
            }
            d.addAll(b);
            l.add(new Categorie("rijdier", T + "cat.rijdier", "minecraft:saddle", d, true));
        }
    }

    /** Does this player have the B look of mount {@code a} (slice rijden's Z10Rijdieren.heeftB, by name; false while it is not in the tree)? */
    static boolean heeftB(ServerPlayer p, String a) {
        try {
            Class<?> c = Class.forName("nl.juiced.guhs.feature.vadsrijk.zone10.rijdieren.Z10Rijdieren");
            RijdierSoort s = RijdierSoort.valueOf(a.toUpperCase(java.util.Locale.ROOT));
            return (Boolean) c.getMethod("heeftB", ServerPlayer.class, RijdierSoort.class).invoke(null, p, s);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError ex) {
            return false;
        }
    }

    /** The zone's mounts that exist in this tree (the rijden slice adds them to RijdierSoort). */
    static RijdierSoort[] rijdieren() {
        List<RijdierSoort> l = new ArrayList<>();
        for (RijdierSoort s : RijdierSoort.values()) {
            if (List.of("MIJNLORRE", "ROTSBOK", "GLIMRUPS").contains(s.name())) {
                l.add(s);
            }
        }
        return l.toArray(new RijdierSoort[0]);
    }
}
