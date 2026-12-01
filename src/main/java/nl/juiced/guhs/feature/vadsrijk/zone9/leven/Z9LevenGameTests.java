package nl.juiced.guhs.feature.vadsrijk.zone9.leven;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.feature.vadsrijk.ambacht.Ambacht;
import nl.juiced.guhs.feature.vadsrijk.ambacht.AmbachtPlekken;
import nl.juiced.guhs.feature.vadsrijk.ambacht.Brouwsels;
import nl.juiced.guhs.feature.vadsrijk.ambacht.Eten;
import nl.juiced.guhs.feature.vadsrijk.ambacht.Materialen;
import nl.juiced.guhs.feature.vadsrijk.ambacht.NodeSoort;
import nl.juiced.guhs.feature.vadsrijk.ambacht.PiepHaken;
import nl.juiced.guhs.feature.vadsrijk.ambacht.Recepten;
import nl.juiced.guhs.feature.vadsrijk.ambacht.Werkplaats;
import nl.juiced.guhs.feature.vadsrijk.ambacht.Zone7Haken;
import nl.juiced.guhs.feature.vadsrijk.ambacht.Zone9Haken;
import nl.juiced.guhs.feature.vadsrijk.beestjes.NlBeestjes;
import nl.juiced.guhs.feature.vadsrijk.beestjes.NlPlekken;
import nl.juiced.guhs.feature.vadsrijk.geluid.GeluidPlan;
import nl.juiced.guhs.feature.vadsrijk.geluid.GeluidRegistry;
import nl.juiced.guhs.feature.vadsrijk.geluid.Geroezemoes;
import nl.juiced.guhs.feature.vadsrijk.kern.Gebieden;
import nl.juiced.guhs.feature.vadsrijk.kern.wereld.TegelBlokken;
import nl.juiced.guhs.feature.vadsrijk.npc.Npcs;
import nl.juiced.guhs.feature.vadsrijk.npc.QuestMotor;
import nl.juiced.guhs.feature.vadsrijk.scheiding.ThuisWaren;
import nl.juiced.guhs.feature.vadsrijk.stadsmuziek.StadsMuziek;
import nl.juiced.guhs.feature.vadsrijk.zone9.Z9Ids;
import nl.juiced.guhs.feature.vadsrijk.zone9.spullen.Z9Sier;
import nl.juiced.guhs.feature.vadsrijk.zone9.wereld.Z9WereldPlekken;
import nl.juiced.guhs.gametest.GuhTest;

/** Z9-leven: crafts, music, town life and animals of Het Opengeslagen Boek. Run: {@code runGameTestServer -Pgt=Z9Leven}. */
public class Z9LevenGameTests {
    private static final String B = "z9_leven";

    private static JsonObject json(String pad) {
        try (InputStream in = Z9LevenGameTests.class.getResourceAsStream("/assets/guhs/" + pad + ".json")) {
            return in == null ? new JsonObject() : JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (Exception e) {
            return new JsonObject();
        }
    }

    /** VERHAAL9 6.4: level 60-80, T6/T7, names, own anchors inside zone 9, outside the town; teachers with an option and T7. */
    @GuhTest(template = "empty", batch = B)
    public static void ambachtGroepen(GameTestHelper helper) {
        JsonObject ned = json("lang/nl_nl"), en = json("lang/en_us");
        Set<NodeSoort> soorten = new HashSet<>();
        Set<Integer> levels = new HashSet<>();
        int korven = 0, n = 0;
        for (AmbachtPlekken.Groep g : AmbachtPlekken.GROEPEN) {
            if (g.zone() != 9) {
                continue;
            }
            n++;
            levels.add(g.level());
            helper.assertTrue(g.level() >= 60 && g.level() <= 80 && g.eigenLevel() && (g.tier() == 6 || g.tier() == 7), g.id() + ": lv " + g.level() + " T" + g.tier());
            helper.assertTrue(!PiepHaken.is(g) && !Materialen.van(g.soort(), g.tier()).isEmpty(), g.id() + ": materials");
            BlockPos a = g.anker();
            helper.assertTrue(a != null && Z9WereldPlekken.gebied(a.getX() + 0.5, a.getZ() + 0.5) != null, g.id() + ": no anchor in the book");
            helper.assertTrue(ned.has("vadsrijk.ambacht.groep." + g.id()) && en.has("vadsrijk.ambacht.groep." + g.id()), g.id() + ": no name");
            soorten.add(g.soort());
            if (g.soort() == NodeSoort.KORF) {
                korven++;
                helper.assertTrue(Zone7Haken.HONING.contains(g.honing()), g.id() + ": an existing T7 honey");
            }
        }
        helper.assertTrue(n == Zone9Haken.PLEKKEN.size() + 2 && korven == 2 && soorten.containsAll(List.of(NodeSoort.ERTS, NodeSoort.KRUID, NodeSoort.VIS)), "kinds " + soorten + ", hives " + korven);
        helper.assertTrue(levels.containsAll(List.of(60, 64, 68, 70, 74, 76, 80)), "the levels of VERHAAL9: " + levels);
        helper.assertTrue(!Zone9Haken.mag(5782, -1364) && !Zone9Haken.mag(5906, -1140) && !Zone9Haken.mag(5994, -984) && !Zone9Haken.mag(0, 0) && Zone9Haken.mag(5838, -1290),
                "never in a circle or in De Boekenlegger");
        for (String npc : List.of("z9_garen", "z9_leeslamp")) {
            helper.assertTrue(Npcs.van(npc) != null && QuestMotor.EXTRA.containsKey(npc), npc + ": a teacher with an option");
            BlockPos p = Npcs.van(npc).plek();
            Gebieden.Gebied gb = Gebieden.op(p.getX(), p.getY(), p.getZ());
            helper.assertTrue(gb == null || gb.id().equals(Z9Steden.BOEKENLEGGER), npc + " in De Boekenlegger, not " + (gb == null ? "-" : gb.id()));
        }
        helper.succeed();
    }

    /** The deco goes home by the Post, the dishes have the numbers of an existing one, all have names; the teachers may make them. */
    @GuhTest(template = "empty", batch = B)
    public static void recepten(GameTestHelper helper) {
        JsonObject ned = json("lang/nl_nl");
        List<String> ids = new ArrayList<>(Zone9Haken.RECEPTEN);
        Z9Sier.RECEPTEN.forEach(s -> ids.add("post_z9_" + s));
        for (String id : ids) {
            Recepten.Recept r = Recepten.van(id);
            helper.assertTrue(r != null && r.level() >= 60 && r.level() <= 80 && r.tier() == 7 && !Recepten.toon(r).isEmpty() && ned.has(r.naamKey()), id);
            helper.assertTrue(Werkplaats.magHier(r.ambacht() == Ambacht.SMEDEN ? "z9_leermeester_naaien" : "z9_leermeester_koken", r), id + ": made in De Boekenlegger");
            r.in().forEach(i -> i.opties().forEach(o -> helper.assertTrue(Materialen.ALLE.containsKey(o) && !Materialen.ALLE.get(o).paradijs(), id + ": " + o)));
            if (r.soort().equals("post")) {
                helper.assertTrue(ThuisWaren.mag(Recepten.toon(r)), id + " goes home");
            } else if (r.soort().equals("eten")) {
                Eten.Gerecht g = Eten.GERECHTEN.get(r.doel());
                helper.assertTrue(Eten.GERECHTEN.values().stream().anyMatch(x -> x != g && !Zone9Haken.RECEPTEN.contains(x.id()) && x.tier() <= 7
                        && x.stats().toString().equals(g.stats().toString())), id + ": the numbers of an existing dish");
            } else {
                Brouwsels.Drank d = Brouwsels.DRANKEN.get(r.doel()), x = Brouwsels.DRANKEN.get("stoom_energiedrank");
                helper.assertTrue(d.vads() == x.vads() && d.energie() == x.energie() && !d.wast(), id + ": the numbers of an existing drink");
            }
        }
        helper.succeed();
    }

    /** Every area has its music (the pages, the fold, the ink, the hedge, per group of tales) or is the town; the wolf has three phases; every sound exists. */
    @GuhTest(template = "empty", batch = B)
    public static void muziek(GameTestHelper helper) {
        JsonObject snd = json("sounds");
        Set<String> gebruikt = new HashSet<>(), bedden = new HashSet<>();
        for (Z9WereldPlekken.Gebied g : Z9WereldPlekken.GEBIEDEN) {
            String stad = StadsMuziek.stadVan(g.id());
            GeluidPlan.Streek s = GeluidPlan.streek(g.id(), 0, 64, 0);
            if (g.stad()) {
                helper.assertTrue(Z9Steden.BOEKENLEGGER.equals(stad) && StadsMuziek.muziekVan(stad).size() == 2 && GeluidPlan.themas(s).isEmpty(), g.id() + ": the town: " + stad);
            } else {
                helper.assertTrue(stad == null && s != null && s.id().equals(g.id()) && !s.themas().isEmpty() && s.themas().stream().allMatch(t -> t.startsWith("boek_")), g.id() + " -> " + s);
                gebruikt.addAll(s.themas());
                bedden.add(s.bed());
            }
        }
        helper.assertTrue(gebruikt.equals(new HashSet<>(GeluidPlan.GEBIED_THEMAS.stream().filter(t -> t.startsWith("boek_")).toList())), "every theme is used: " + gebruikt);
        helper.assertTrue(GeluidPlan.BEDDEN.containsAll(bedden), "beds: " + bedden);
        List<String> ids = new ArrayList<>(List.of("vr.stad.muziek.z9_boekenlegger_1", "vr.stad.muziek.z9_boekenlegger_2", "vr.stad.sfeer.z9_boekenlegger", "vr.z9leven.blad",
                GeluidPlan.baasId("wolf"), GeluidPlan.faseId("wolf"), GeluidPlan.fanfareId("wolf"), GeluidPlan.baasId(GeluidPlan.WOLF_OMA),
                GeluidPlan.stingerId("slotregel"), GeluidPlan.stingerId("ezelsoor")));
        gebruikt.forEach(t -> ids.add(GeluidPlan.gebiedId(t)));
        for (String b : List.of("papier", "papiernacht", "inkt", "dut")) {
            ids.add(GeluidPlan.bedId(b));
            ids.add(GeluidPlan.sfeerId(b));
        }
        for (String id : ids) {
            helper.assertTrue(snd.has(id) && BuiltInRegistries.SOUND_EVENT.containsKey(Guhs.id(id)), id);
            snd.getAsJsonObject(id).getAsJsonArray("sounds").forEach(x -> {
                JsonObject o = x.getAsJsonObject();
                String naam = o.get("name").getAsString();
                if (!o.has("type") && naam.startsWith("guhs:")) {
                    helper.assertTrue(Z9LevenGameTests.class.getResource("/assets/guhs/sounds/" + naam.substring(5) + ".ogg") != null, id + ": no file " + naam);
                }
            });
        }
        String r = "guhs:vr.z9baas.muziek.wolf";
        helper.assertTrue(GeluidPlan.alias(r).equals(new GeluidPlan.Alias("wolf", false)) && GeluidPlan.alias(r + "_2").equals(new GeluidPlan.Alias(GeluidPlan.WOLF_OMA, false))
                && GeluidPlan.alias(r + "_3").equals(new GeluidPlan.Alias("wolf", true)) && "wolf".equals(GeluidPlan.themaVanId(r + "_2")) && "wolf".equals(GeluidPlan.themaVanId(r))
                && GeluidPlan.baasThema("vr_z9_baas_wolf").equals("wolf"), "the wolf's three phases and his fanfare");
        helper.assertTrue("papiernacht".equals(GeluidPlan.nachtBed("papier")) && GeluidPlan.vogelBed("papier") && GeluidPlan.binnenBed("papiernacht")
                && "boek_papier_nacht".equals(GeluidPlan.dagNacht(List.of("boek_papier", "boek_papier_nacht"), true)), "day and night");
        helper.assertTrue(GeluidRegistry.ALLE.containsKey("vr.z9leven.blad") && Z9Steden.BOEKENLEGGER.equals(Geroezemoes.plekVan("z9_boekenlegger", true))
                && Geroezemoes.PLEKKEN.containsKey(Z9Steden.BOEKENLEGGER), "murmur");
        helper.succeed();
    }

    /** De Boekenlegger is in the three tables with all its texts; none of them names what lies under the dog-ear or the hidden tale. */
    @GuhTest(template = "empty", batch = B)
    public static void stad(GameTestHelper helper) {
        JsonObject ned = json("lang/nl_nl"), en = json("lang/en_us");
        String s = Z9Steden.BOEKENLEGGER;
        var rit = nl.juiced.guhs.feature.vadsrijk.ritme.Steden.van(s);
        BlockPos plein = Z9WereldPlekken.BOEKENLEGGER;
        helper.assertTrue(nl.juiced.guhs.feature.vadsrijk.stadsleven.Steden.van(s) != null && rit != null && StadsMuziek.STEDEN.contains(s), "in the three tables");
        BlockPos bord = rit.bord().get();
        helper.assertTrue(bord != null && rit.bevat(bord.getX(), bord.getY(), bord.getZ()) && rit.bevat(plein.getX(), plein.getY(), plein.getZ()) && !rit.bevat(5918, 66, -937),
                "the board and the square lie in it, the ribbon does not");
        helper.assertTrue(new TegelBlokken(helper.getLevel()).heeftTegel(bord), "the board lies on the map");
        List<String> sleutels = new ArrayList<>(List.of("vadsrijk.stadsleven.stad." + s, "vadsrijk.uritme.stad." + s, "vadsrijk.uritme.krant.titel." + s));
        for (int i = 1; i <= 6; i++) {
            sleutels.add("vadsrijk.uritme.krant.nieuws." + s + "." + i);
        }
        for (int i = 0; i < 10; i++) {
            sleutels.add("vadsrijk.stadsleven.roddel.z9." + i);
        }
        for (int i = 0; i < 6; i++) {
            for (int k = 0; k < 4; k++) {
                sleutels.add(Z9LevenRegistry.L + "verhaal." + i + "." + k);
            }
        }
        for (int i = 0; i < 8; i++) {
            sleutels.add(Z9LevenRegistry.L + "luister." + i);
        }
        for (int i = 0; i < 5; i++) {
            sleutels.add(Z9LevenRegistry.L + "lezer." + i);
        }
        List<String> fout = new ArrayList<>();
        for (String k : sleutels) {
            if (!ned.has(k) || !en.has(k)) {
                fout.add(k);
            } else if (ned.get(k).getAsString().contains("Doornguhsje") || ned.get(k).getAsString().toLowerCase().contains("vadsig")) {
                fout.add("spoiler " + k);
            }
        }
        helper.assertTrue(fout.isEmpty(), "texts: " + fout);
        helper.succeed();
    }

    /** Animals: on the pages yes; in De Boekenlegger, at the hidden tale and elsewhere no; random groups never in a circle; day and night kinds; the fixed spots. */
    @GuhTest(template = "empty", batch = B)
    public static void beestjes(GameTestHelper helper) {
        BlockPos plein = Z9WereldPlekken.BOEKENLEGGER, toren = Z9WereldPlekken.plek("z9_toren"), brug = Z9WereldPlekken.plek("z9_brug_1"), doorn = Z9WereldPlekken.plek("z9_doorn");
        helper.assertTrue(Z9Leven.beestjes(brug.getX(), brug.getY(), brug.getZ()) && Z9Leven.wild(brug.getX(), brug.getY(), brug.getZ()), "on the pages");
        helper.assertTrue(Z9Leven.beestjes(toren.getX(), toren.getY(), toren.getZ()) && !Z9Leven.wild(toren.getX(), toren.getY(), toren.getZ()), "in a circle only the fixed ones");
        helper.assertTrue(!Z9Leven.beestjes(plein.getX(), plein.getY(), plein.getZ()) && !Z9Leven.beestjes(doorn.getX(), doorn.getY(), doorn.getZ()) && !Z9Leven.beestjes(0, 64, 0), "nowhere else");
        helper.assertTrue(Z9Leven.wakker(NlBeestjes.Soort.KAASMEESJES, false) && !Z9Leven.wakker(NlBeestjes.Soort.KAASMEESJES, true) && Z9Leven.wakker(NlBeestjes.Soort.WURMPJES, true)
                && Z9Leven.wakker(NlBeestjes.Soort.EENDJES, true), "day and night");
        Set<String> sleutels = new HashSet<>();
        TegelBlokken tegels = new TegelBlokken(helper.getLevel());
        int n = 0;
        for (NlPlekken.Plek p : NlPlekken.ALLE) {
            if (p.sleutel().startsWith("z9_")) {
                n++;
                helper.assertTrue(sleutels.add(p.sleutel()) && tegels.heeftTegel(p.pos()) && Z9Leven.beestjes(p.pos().getX(), p.pos().getY(), p.pos().getZ()), p.sleutel());
                BlockPos wolf = Z9WereldPlekken.plek("z9_03_veldbaas");
                helper.assertTrue(Vec3.atCenterOf(p.pos()).distanceTo(Vec3.atCenterOf(wolf)) > 20, p.sleutel() + ": not in the arena of the wolf");
                if (p.soort().water) {   // water within the search radius (a bridge deck lies 5 above it)
                    boolean nat = false;
                    for (BlockPos q : BlockPos.betweenClosed(p.pos().offset(-12, -6, -12), p.pos().offset(12, 1, 12))) {
                        nat |= tegels.staat(q).is(net.minecraft.world.level.block.Blocks.WATER);
                    }
                    helper.assertTrue(nat, p.sleutel() + ": water");
                }
            }
        }
        helper.assertTrue(n == 18, "fixed animal spots: " + n);
        helper.assertTrue(Z9Ids.AANTAL == 13, "tales");
        helper.succeed();
    }
}
