package nl.juiced.guhs.feature.vadsrijk.zone11.afwerking;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import com.google.gson.JsonObject;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.locale.Language;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;
import nl.juiced.guhs.feature.vadsrijk.kleding.Cosmetica;
import nl.juiced.guhs.feature.vadsrijk.kleding.Garderobe;
import nl.juiced.guhs.feature.vadsrijk.kleding.Kledingkast;
import nl.juiced.guhs.feature.vadsrijk.npc.Quest;
import nl.juiced.guhs.feature.vadsrijk.npc.Questlog;
import nl.juiced.guhs.feature.vadsrijk.npc.Quests;
import nl.juiced.guhs.feature.vadsrijk.vondst.VondstLook;
import nl.juiced.guhs.feature.vadsrijk.vondst.Vondsten;
import nl.juiced.guhs.feature.vadsrijk.wereld.TerugportaalPlekken;
import nl.juiced.guhs.feature.vadsrijk.wereld.WereldPatch;
import nl.juiced.guhs.feature.vadsrijk.wereld.WereldPlekken;
import nl.juiced.guhs.feature.vadsrijk.zone11.Z11Ids;
import nl.juiced.guhs.feature.vadsrijk.zone11.verhaal.Z11VerhaalPlekken;
import nl.juiced.guhs.gametest.GuhMockPlayer;
import nl.juiced.guhs.gametest.GuhTest;

/**
 * Zone 11, the finishing slice: the cosmetics ({@link Z11Sierkleding}), Leerdammers luikje ({@link Z11Verhaaltjes}), the places the other slices asked
 * for (the katje on Knuffelkamp, zone 10's two return portals) and the Vindbaar audit of the 59 quests (every objective that is something to find
 * or do at a place has a look, a tip and a place name per spot; an object is clicked, never walked up to; the find spots exist).
 * Run: {@code runGameTestServer -Pgt=Z11AfwerkingGameTests,VadsrijkPatch,Z11Contract}.
 */
public class Z11AfwerkingGameTests {
    private static final String B = "zone11_afwerking";
    /** Objectives without a mark of their own: talking (the NPC has its "?"), campfires, creatures and bosses. */
    private static final Set<Quest.Doel.Type> ZONDER = Set.of(Quest.Doel.Type.PRAAT, Quest.Doel.Type.KAMPVUUR, Quest.Doel.Type.OPVROLIJK,
            Quest.Doel.Type.BAAS, Quest.Doel.Type.ELITE);

    private static void eis(List<String> fout, String wat, boolean ok) {
        if (!ok) {
            fout.add(wat);
        }
    }

    private static void af(GameTestHelper helper, List<String> fout) {
        helper.assertTrue(fout.isEmpty(), fout.size() + ": " + fout.subList(0, Math.min(25, fout.size())));
        helper.succeed();
    }

    private static boolean taal(String k) {
        return Language.getInstance().has(k);
    }

    private static boolean item(String id) {
        Identifier i = id.isEmpty() ? null : Identifier.tryParse(id);
        return id.isEmpty() || i != null && BuiltInRegistries.ITEM.containsKey(i);
    }

    /** The three cosmetics: listed with their secret sources (zone 11); the raid's flags and the finale unlock them, once. */
    @GuhTest(template = "empty", batch = B)
    public static void kleding(GameTestHelper helper) {
        List<String> fout = new ArrayList<>();
        Cosmetica.Ding kroon = Cosmetica.van(Z11Sierkleding.KROONTJE), haak = Cosmetica.van(Z11Sierkleding.GRIJPHAAKJE),
                sok = Cosmetica.van(Z11Sierkleding.SOKJES);
        eis(fout, "kroontje", kroon != null && kroon.soort() == Cosmetica.Soort.ACCESSOIRE && kroon.bron().equals("geheim:zone11finale_kroontje"));
        eis(fout, "grijphaakje", haak != null && haak.soort() == Cosmetica.Soort.ACCESSOIRE && haak.bron().equals("geheim:zone11raid_grijphaakje"));
        eis(fout, "sokjes", sok != null && sok.soort() == Cosmetica.Soort.SPOOR && sok.bron().equals("geheim:zone11raid_sokjes"));
        for (Cosmetica.Ding d : new Cosmetica.Ding[] {kroon, haak, sok}) {
            eis(fout, "zone 11 behind the gate: " + d, d != null && Garderobe.zone(d) == 11 && !Garderobe.zichtbaar(d, false, 10) && Garderobe.zichtbaar(d, false, 11));
        }
        ServerPlayer p = GuhMockPlayer.of(helper);
        var gezien = Spelers.data(p).gezien;
        List<String> ids = List.of(Z11Sierkleding.KROONTJE, Z11Sierkleding.GRIJPHAAKJE, Z11Sierkleding.SOKJES);
        try {
            ids.forEach(id -> Kledingkast.vergeet(p, id));
            Z11Sierkleding.VLAGGEN.keySet().forEach(gezien::remove);
            Spelers.data(p).extra(Z11Ids.FINALE_DATA).remove("klaar");
            Questlog.zetVlag(p, Z11Ids.VLAG_KEIZER, false);
            eis(fout, "nothing without the flags", Z11Sierkleding.check(p) == 0 && !Kledingkast.heeft(p, Z11Sierkleding.GRIJPHAAKJE));
            gezien.add("zone11raid:grijphaakje");
            gezien.add("zone11raid:sokjes");
            eis(fout, "the raid's two", Z11Sierkleding.check(p) == 2 && Kledingkast.heeft(p, Z11Sierkleding.GRIJPHAAKJE)
                    && Kledingkast.heeft(p, Z11Sierkleding.SOKJES) && !Kledingkast.heeft(p, Z11Sierkleding.KROONTJE));
            eis(fout, "only once", Z11Sierkleding.check(p) == 0);
            Spelers.data(p).extra(Z11Ids.FINALE_DATA).putBoolean("klaar", true);
            eis(fout, "the finale's crown", Z11Sierkleding.finaleKlaar(p) && Z11Sierkleding.check(p) == 1 && Kledingkast.heeft(p, Z11Sierkleding.KROONTJE));
        } finally {
            ids.forEach(id -> Kledingkast.vergeet(p, id));
            Z11Sierkleding.VLAGGEN.keySet().forEach(gezien::remove);
            Spelers.data(p).extra(Z11Ids.FINALE_DATA).remove("klaar");
        }
        // the hats have their models, everything its texts (both languages: the same Dutch), never a long dash
        for (String n : List.of("kroontje", "grijphaakje")) {
            eis(fout, "hat model " + n, Z11AfwerkingGameTests.class.getResource("/assets/guhs/items/vr_t_kleding_accessoire_zone11_" + n + ".json") != null
                    && Z11AfwerkingGameTests.class.getResource("/assets/guhs/models/item/vr_t_kleding/accessoire_zone11_" + n + ".json") != null);
        }
        for (String k : List.of("vadsrijk.kleding.ding.accessoire.zone11_kroontje", "vadsrijk.kleding.ding.accessoire.zone11_grijphaakje",
                "vadsrijk.kleding.ding.spoor.zone11_sokjes", "vadsrijk.zone11afwerking.goedgekeurd")) {
            for (String s : List.of(k, k + ".bron")) {
                if (s.endsWith("goedgekeurd.bron")) {
                    continue;
                }
                eis(fout, "text " + s, taal(s));
                String v = Language.getInstance().getOrDefault(s);
                eis(fout, "a long dash in " + s, v.indexOf(0x2014) < 0 && v.indexOf(0x2013) < 0);
            }
        }
        af(helper, fout);
    }

    /** Leerdammers luikje: after hq10, walking INTO Het Grote Loket stamps your hand; not before hq10, not while you stay, not twice in a row. */
    @GuhTest(template = "empty", batch = B)
    public static void goedgekeurd(GameTestHelper helper) {
        List<String> fout = new ArrayList<>();
        ServerPlayer p = GuhMockPlayer.of(helper);
        String hq10 = Z11Ids.HOOFD.get(9);
        try {
            Questlog.wisAlles(p);
            eis(fout, "not before hq10", !Z11Verhaaltjes.magStempel(p, true, false, 100000, 0));
            Questlog.voltooi(p, Quests.van(hq10));
            eis(fout, "walking in after hq10", Z11Verhaaltjes.magStempel(p, true, false, 100000, 0));
            eis(fout, "not while you stay inside", !Z11Verhaaltjes.magStempel(p, true, true, 100000, 0));
            eis(fout, "not outside", !Z11Verhaaltjes.magStempel(p, false, false, 100000, 0));
            eis(fout, "a rest between two stamps", !Z11Verhaaltjes.magStempel(p, true, false, 100000, 100000 - Z11Verhaaltjes.RUST + 1));
            eis(fout, "the area exists", nl.juiced.guhs.feature.vadsrijk.zone11.wereld.Z11WereldPlekken.gebied(Z11Verhaaltjes.LOKET) != null);
            Z11Verhaaltjes.stempel(helper.getLevel(), p);   // (no crash)
        } finally {
            Questlog.wisAlles(p);
        }
        af(helper, fout);
    }

    /** The places the slices asked for: the katje's spot on Knuffelkamp (by the fire, on the floor), zone 10's two return portals in the data. */
    @GuhTest(template = "empty", batch = B)
    public static void plekken(GameTestHelper helper) {
        List<String> fout = new ArrayList<>();
        BlockPos katje = WereldPlekken.plek("zone11_katje"), vuur = WereldPlekken.plek("kampvuur_kamp");
        eis(fout, "katje by Kok Knapperkorst's fire", katje != null && vuur != null && katje.distManhattan(vuur) <= 8 && katje.getY() == vuur.getY());
        for (String stad : List.of("zone10_steiger", "zone10_dorp_dieptal")) {
            eis(fout, "return portal " + stad, TerugportaalPlekken.PORTALEN.stream().anyMatch(r -> r.stad().equals(stad)));
            eis(fout, "patch portaal_" + stad, WereldPatch.PORTALEN.contains("portaal_" + stad) && WereldPatch.laad("portaal_" + stad).isPresent());
        }
        af(helper, fout);
    }

    /**
     * Vindbaar (Z11_BRIEF_ALGEMEEN 8): every objective of the 59 quests that is something to find, collect or do at a place has a look, a tip and
     * a place name per spot; an object (a look with an item) is right-clicked, never "vanzelf"; its items exist; the find spots resolve.
     * Free: talking, campfires, creatures, bosses, whole areas, drops, the feeding melds (the wezens' figures), the field bosses, the games' melds.
     */
    @GuhTest(template = "empty", batch = B)
    public static void vindbaar(GameTestHelper helper) {
        List<String> fout = new ArrayList<>();
        int gezien = 0;
        for (String id : Z11Ids.QUESTS) {
            Quest q = Quests.van(id);
            if (q == null) {
                fout.add(id + ": no quest");
                continue;
            }
            for (int i = 0; i < q.doelen().size(); i++) {
                Quest.Doel d = q.doelen().get(i);
                String m = d.doel().startsWith(Z11Ids.MELD + ":") ? d.doel().substring(Z11Ids.MELD.length() + 1) : "";
                boolean gebied = d.type() == Quest.Doel.Type.GEBIED && !d.doel().startsWith("poi:");
                boolean vrij = ZONDER.contains(d.type()) || gebied || d.type() == Quest.Doel.Type.VERZAMEL && d.kans() > 0
                        || m.startsWith("voer_") || m.endsWith("_vol") || m.equals("volle_haak") || d.doel().startsWith(Z11Ids.MELD_SPEL + ":");
                if (vrij) {
                    continue;
                }
                gezien++;
                VondstLook look = VondstLook.van(d.doel());
                eis(fout, id + "/" + i + " " + d.doel() + ": a mark and a tip", look != null && taal(VondstLook.tipKey(d.doel())));
                if (look == null) {
                    continue;
                }
                eis(fout, d.doel() + ": item " + look.item(), item(look.item()));
                eis(fout, d.doel() + ": an object is clicked, not walked up to", look.item().isEmpty() || !look.vanzelf());
                for (JsonObject o : look.plek().values()) {
                    if (o.has("item")) {
                        eis(fout, d.doel() + ": spot item " + o.get("item").getAsString(), item(o.get("item").getAsString()));
                    }
                }
                Z11VerhaalPlekken.MeldPlek mp = m.isEmpty() ? null : Z11VerhaalPlekken.meldPlek(id, m);
                if (mp != null) {
                    eis(fout, id + "/" + m + ": a click spot is an object (" + mp.soort() + ")", !mp.soort().equals("klik") || !look.item().isEmpty());
                    for (String plek : mp.plekken()) {
                        eis(fout, id + "/" + m + "/" + plek + ": resolves", mp.soort().equals("npc") || Z11VerhaalPlekken.poi(plek) != null);
                        // (a single spot may go without a name of its own: Vondsten.plekNaam falls back on the objective's area)
                        eis(fout, id + "/" + m + "/" + plek + ": place name", mp.soort().equals("npc") || mp.plekken().size() == 1
                                || taal(VondstLook.plekKey(d.doel(), plek)));
                    }
                }
            }
        }
        eis(fout, "the audit saw the place objectives: " + gezien, gezien >= 90);
        // every find kind of the story: registered for the tracker, every spot resolved and named
        for (Z11VerhaalPlekken.Vondst v : Z11VerhaalPlekken.VONDSTEN.values()) {
            eis(fout, v.soort() + ": registered", Vondsten.alle().containsKey(v.doel()));
            eis(fout, v.soort() + ": spots", !v.plekken().isEmpty());
            for (String plek : v.plekken().keySet()) {
                eis(fout, v.soort() + "/" + plek + ": place name", taal(VondstLook.plekKey(v.doel(), plek)));
            }
        }
        af(helper, fout);
    }
}
