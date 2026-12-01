package nl.juiced.guhs.feature.vadsrijk.zone8.leven;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.feature.vadsrijk.ambacht.AmbachtPlekken;
import nl.juiced.guhs.feature.vadsrijk.ambacht.Materialen;
import nl.juiced.guhs.feature.vadsrijk.ambacht.NodeSoort;
import nl.juiced.guhs.feature.vadsrijk.ambacht.PiepHaken;
import nl.juiced.guhs.feature.vadsrijk.ambacht.Recepten;
import nl.juiced.guhs.feature.vadsrijk.ambacht.Zone7Haken;
import nl.juiced.guhs.feature.vadsrijk.ambacht.Zone8Haken;
import nl.juiced.guhs.feature.vadsrijk.geluid.GeluidPlan;
import nl.juiced.guhs.feature.vadsrijk.kern.Gebieden;
import nl.juiced.guhs.feature.vadsrijk.kern.wereld.TegelBlokken;
import nl.juiced.guhs.feature.vadsrijk.npc.Npcs;
import nl.juiced.guhs.feature.vadsrijk.npc.QuestMotor;
import nl.juiced.guhs.feature.vadsrijk.npc.Questlog;
import nl.juiced.guhs.feature.vadsrijk.scheiding.ThuisWaren;
import nl.juiced.guhs.feature.vadsrijk.stadsmuziek.StadsMuziek;
import nl.juiced.guhs.feature.vadsrijk.zone8.Z8Ids;
import nl.juiced.guhs.feature.vadsrijk.zone8.beweging.Z8Films;
import nl.juiced.guhs.feature.vadsrijk.zone8.wereld.Z8WereldPlekken;
import nl.juiced.guhs.gametest.GuhMockPlayer;
import nl.juiced.guhs.gametest.GuhTest;

/** Z8-leven: crafts, music and town life of Het Ridderrijk. Run: {@code runGameTestServer -Pgt=Z8Leven}. */
public class Z8LevenGameTests {
    private static final String B = "z8_leven";

    private static JsonObject json(String pad) {
        try (InputStream in = Z8LevenGameTests.class.getResourceAsStream("/assets/guhs/" + pad + ".json")) {
            return in == null ? new JsonObject() : JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (Exception e) {
            return new JsonObject();
        }
    }

    /** Level 60-80, T6/T7 materials, own anchors inside zone 8 and outside the towns, two bee meadows apart from the Paradise. */
    @GuhTest(template = "empty", batch = B)
    public static void ambachtGroepen(GameTestHelper helper) {
        JsonObject ned = json("lang/nl_nl"), en = json("lang/en_us");
        Set<NodeSoort> soorten = new HashSet<>();
        int korven = 0;
        for (AmbachtPlekken.Groep g : AmbachtPlekken.GROEPEN) {
            if (g.zone() != 8) {
                continue;
            }
            helper.assertTrue(g.level() >= 60 && g.level() <= 80 && g.eigenLevel() && (g.tier() == 6 || g.tier() == 7), g.id() + ": lv " + g.level() + " T" + g.tier());
            helper.assertTrue(!PiepHaken.is(g), g.id() + " is not the Paradise's");
            helper.assertTrue(!Materialen.van(g.soort(), g.tier()).isEmpty(), g.id() + ": materials");
            BlockPos a = g.anker();
            helper.assertTrue(a != null, g.id() + ": no anchor");
            Z8WereldPlekken.Gebied k = Z8WereldPlekken.gebied(a.getX() + 0.5, a.getZ() + 0.5);
            helper.assertTrue(k != null && !k.stad(), g.id() + ": anchor in " + (k == null ? "nothing" : k.id()));
            helper.assertTrue(ned.has("vadsrijk.ambacht.groep." + g.id()) && en.has("vadsrijk.ambacht.groep." + g.id()), g.id() + ": no name");
            soorten.add(g.soort());
            if (g.soort() == NodeSoort.KORF) {
                korven++;
                helper.assertTrue(Zone7Haken.HONING.contains(g.honing()), g.id() + ": an existing T7 honey");
            }
        }
        helper.assertTrue(korven == 2 && soorten.containsAll(List.of(NodeSoort.ERTS, NodeSoort.HOUT, NodeSoort.KRUID, NodeSoort.VIS)), "kinds " + soorten + ", hives " + korven);
        helper.assertTrue(AmbachtPlekken.zones().contains(8) && PiepHaken.ZONE != Zone8Haken.ZONE, "its own page in the book");
        for (String npc : List.of("z8_leermeester_smeden", "z8_leermeester_naaien", "z8_leermeester_brouwen", "z8_leermeester_imkeren", "z8_stokbrood")) {
            helper.assertTrue(Npcs.van(npc) != null && QuestMotor.EXTRA.containsKey(npc), npc + ": a teacher with an option");
            Gebieden.Gebied gb = Gebieden.op(Npcs.van(npc).plek().getX(), Npcs.van(npc).plek().getY(), Npcs.van(npc).plek().getZ());
            helper.assertTrue(gb == null || gb.id().equals("z8_driesprong"), npc + " in De Driesprong, not " + (gb == null ? "-" : gb.id()));
        }
        for (String s : Z8LevenRegistry.SIER) {
            helper.assertTrue(Recepten.ALLE.containsKey("post_z8_" + s) && ThuisWaren.mag(Z8LevenRegistry.sier(s)) && ned.has("block.guhs.vr_z8_sier_" + s), "deco " + s);
        }
        helper.succeed();
    }

    /** Every area has music or is a town with two tunes; the bosses and the raid ids read as our themes; every sound has its file. */
    @GuhTest(template = "empty", batch = B)
    public static void muziek(GameTestHelper helper) {
        JsonObject snd = json("sounds");
        for (Z8WereldPlekken.Gebied g : Z8WereldPlekken.GEBIEDEN) {
            String stad = StadsMuziek.stadVan(g.id());
            GeluidPlan.Streek s = GeluidPlan.streek(g.id(), 0, 64, 0);
            if (g.stad()) {
                helper.assertTrue(stad != null && StadsMuziek.muziekVan(stad).size() == 2 && GeluidPlan.themas(s).isEmpty(), g.id() + ": a town with tunes: " + stad);
                for (String id : List.of("vr.stad.muziek." + stad + "_1", "vr.stad.muziek." + stad + "_2", "vr.stad.sfeer." + stad)) {
                    helper.assertTrue(snd.has(id) && BuiltInRegistries.SOUND_EVENT.containsKey(Guhs.id(id)), id);
                }
            } else {
                helper.assertTrue(stad == null && s != null && !s.themas().isEmpty() && s.themas().stream().allMatch(t -> t.startsWith("ridder_")), g.id() + " -> " + s);
            }
        }
        for (String t : List.of("reus", "draak", "deurwachters", "kruimels", "harnas", "stempel", "streng", "brie")) {
            helper.assertTrue(GeluidPlan.BAAS_THEMAS.contains(t), t);
            for (String id : List.of(GeluidPlan.baasId(t), GeluidPlan.faseId(t), GeluidPlan.fanfareId(t))) {
                helper.assertTrue(snd.has(id), id + " in sounds.json");
            }
        }
        for (String id : List.of("vr.geluid.baas.brie_vals", "vr.z8raid.muziek.achtervolging", "vr.z8leven.film.finale", "vr.z8leven.juich", "vr.geluid.stinger.ridderslag",
                "vr.geluid.bed.toernooi", "vr.geluid.bed.burcht", "vr.geluid.sfeer.toernooi", "vr.geluid.sfeer.burcht")) {
            helper.assertTrue(snd.has(id) && BuiltInRegistries.SOUND_EVENT.containsKey(Guhs.id(id)), id);
        }
        helper.assertTrue(GeluidPlan.baasThema("vr_z8_baas_reus").equals("reus") && GeluidPlan.baasThema("vr_z8kerker_baas_harnas").equals("harnas")
                && GeluidPlan.baasThema("vr_z8raid_baas_brie").equals("brie"), "boss themes by entity id");
        String r = "guhs:vr.z8raid.muziek.";
        helper.assertTrue(!GeluidPlan.alias(r + "stempel").laatsteFase() && GeluidPlan.alias(r + "stempel_2").laatsteFase() && !GeluidPlan.alias(r + "streng_2").laatsteFase()
                && GeluidPlan.alias(r + "streng_3").laatsteFase() && GeluidPlan.alias(r + "brie_2").thema().equals(GeluidPlan.BRIE_VALS)
                && GeluidPlan.alias(r + "brie_3").equals(new GeluidPlan.Alias("brie", true)) && GeluidPlan.alias(r + "achtervolging") == null, "raid ids");
        helper.assertTrue("brie".equals(GeluidPlan.themaVanId(r + "brie_2")) && GeluidPlan.themaVanId("guhs:vr.geluid.baas.brie_vals") == null, "his fanfare");
        // the finale film's music is written to the film's clock (tools/vadsrijk/geluid/ridderrijk.py FINALE): change both
        Map<String, Integer> klok = Map.of("rit1", 205, "bluf1", 370, "rit2", 468, "bluf2", 623, "rit3", 721, "bluf3", 876, "samen", 994, "pop", 1082, "wielen", 1672, "rem", 1823);
        List<String> fout = new ArrayList<>();
        klok.forEach((m, t) -> {
            if (Z8Films.tijd(Z8Films.FINALE, m) != t) {
                fout.add(m + " " + Z8Films.tijd(Z8Films.FINALE, m) + " != " + t);
            }
        });
        helper.assertTrue(fout.isEmpty() && Z8Films.tijd(Z8Films.FINALE, "terug") == 1965, "film clock: " + fout);
        helper.assertTrue("vr.z8leven.film.finale".equals(Z8Leven.filmMuziek(Z8Films.FINALE)) && Z8Leven.filmMuziek("iets_anders") == null && Z8Leven.filmMuziek(null) == null, "film");
        helper.succeed();
    }

    /** Every town of zone 8 is in the three tables with all its texts; the gossip per order exists; no spoilers. */
    @GuhTest(template = "empty", batch = B)
    public static void steden(GameTestHelper helper) {
        JsonObject ned = json("lang/nl_nl"), en = json("lang/en_us");
        List<String> sleutels = new ArrayList<>();
        for (String s : Z8Steden.GEBIED.keySet()) {
            helper.assertTrue(nl.juiced.guhs.feature.vadsrijk.stadsleven.Steden.van(s) != null && nl.juiced.guhs.feature.vadsrijk.ritme.Steden.van(s) != null
                    && StadsMuziek.STEDEN.contains(s), s + " in the three tables");
            var rit = nl.juiced.guhs.feature.vadsrijk.ritme.Steden.van(s);
            BlockPos bord = rit.bord().get();
            helper.assertTrue(bord != null && rit.bevat(bord.getX(), bord.getY(), bord.getZ()) && (rit.markt() == null || rit.markt().get() != null), s + ": board and market in town");
            sleutels.add("vadsrijk.stadsleven.stad." + s);
            for (int i = 0; i < Z8Steden.RODDEL; i++) {
                sleutels.add(Z8LevenRegistry.L + "roddel." + s + "." + i);
            }
        }
        for (String s : List.of("z8_hert", "z8_zwaan", "z8_beer", "z8_das")) {
            for (int i = 0; i < 4; i++) {
                sleutels.add(Z8LevenRegistry.L + "buig." + s + "." + i);
                sleutels.add(Z8LevenRegistry.L + "wacht." + s + "." + i);
            }
        }
        for (int i = 0; i < 12; i++) {
            sleutels.add(Z8LevenRegistry.L + "publiek." + i);
        }
        for (int i = 0; i < 10; i++) {
            sleutels.add("vadsrijk.stadsleven.roddel.z8." + i);
        }
        List<String> fout = new ArrayList<>();
        for (String k : sleutels) {
            if (!ned.has(k) || !en.has(k)) {
                fout.add(k);
            } else if (ned.get(k).getAsString().contains("Brie") || ned.get(k).getAsString().contains("Vinger")) {
                fout.add("spoiler " + k);
            }
        }
        helper.assertTrue(fout.isEmpty(), "texts: " + fout);
        ServerPlayer p = GuhMockPlayer.of(helper);
        helper.assertTrue(!Z8Leven.buigt(p, "z8_hert") && !Z8Leven.buigt(p, "z8_veld"), "a stranger gets no bow");
        Questlog.zetVlag(p, Z8Ids.VLAG_HERT, true);
        helper.assertTrue(Z8Leven.buigt(p, "z8_hert") && !Z8Leven.buigt(p, "z8_zwaan") && !Z8Leven.buigt(p, "z8_das"), "only the own order bows");
        Questlog.zetVlag(p, Z8Ids.VLAG_HERT, false);
        // the little animals: hills and fields yes, towns, bosses and other zones no
        BlockPos akkers = Z8WereldPlekken.plek("z8_akkers"), reus = Z8WereldPlekken.plek("z8_reus"), plein = Z8WereldPlekken.plek("z8_driesprong");
        helper.assertTrue(Z8Leven.beestjes(akkers.getX(), akkers.getY(), akkers.getZ()) && !Z8Leven.beestjes(reus.getX(), reus.getY(), reus.getZ())
                && !Z8Leven.beestjes(plein.getX(), plein.getY(), plein.getZ()) && !Z8Leven.beestjes(0, 64, 0), "animals");
        BlockPos mol = Z8WereldPlekken.plek("z8_mol_zaal"), gang = Z8WereldPlekken.plek("z8_mol_gang");
        helper.assertTrue(Z8Leven.inMol(mol.getX(), mol.getY(), mol.getZ()) && Z8Leven.inMol(gang.getX(), gang.getY(), gang.getZ()) && !Z8Leven.inMol(mol.getX(), 72, mol.getZ()), "the mole's halls");
        helper.succeed();
    }

    /** The gate guards' gates lie on the tiles, and the anchor of every fixed animal spot exists. */
    @GuhTest(template = "empty", batch = B)
    public static void plekkenBestaan(GameTestHelper helper) {
        TegelBlokken tegels = new TegelBlokken(helper.getLevel());
        for (String s : List.of("z8_hert", "z8_zwaan", "z8_beer", "z8_das")) {
            BlockPos p = Z8WereldPlekken.plek(s + "_poort");
            helper.assertTrue(p != null && Z8WereldPlekken.plek(s) != null && tegels.heeftTegel(p), s + ": gate and square");
        }
        long n = nl.juiced.guhs.feature.vadsrijk.beestjes.NlPlekken.ALLE.stream().filter(k -> k.sleutel().startsWith("z8_")).count();
        helper.assertTrue(n == 8, "fixed animal spots: " + n);
        helper.succeed();
    }
}
