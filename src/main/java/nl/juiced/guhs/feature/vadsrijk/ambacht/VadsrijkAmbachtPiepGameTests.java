package nl.juiced.guhs.feature.vadsrijk.ambacht;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.feature.vadsrijk.ambacht.AmbachtPlekken.Groep;
import nl.juiced.guhs.feature.vadsrijk.ambacht.Materialen.Materiaal;
import nl.juiced.guhs.feature.vadsrijk.ambacht.PlekWereld.Spot;
import nl.juiced.guhs.feature.vadsrijk.geluid.GeluidPlan;
import nl.juiced.guhs.feature.vadsrijk.npc.Questlog;
import nl.juiced.guhs.feature.vadsrijk.piep.sfeer.KaasMaken;
import nl.juiced.guhs.feature.vadsrijk.piep.sfeer.KaasmolentjeBlok;
import nl.juiced.guhs.feature.vadsrijk.piep.sfeer.PiepGebied;
import nl.juiced.guhs.feature.vadsrijk.piep.sfeer.PiepSfeer;
import nl.juiced.guhs.gametest.GuhMockPlayer;
import nl.juiced.guhs.gametest.GuhTest;

/**
 * Het Piep Paradijs: the spot groups and their levels ({@link PiepHaken}), the Paradise materials that never leak elsewhere, the quest
 * events, the cheese mill, the sounds and the rainbow's strength. Run: {@code runGameTestServer -Pgt=VadsrijkAmbachtPiep}.
 */
public class VadsrijkAmbachtPiepGameTests {
    private static final String BATCH = "vadsrijk_ambacht_piep";

    private static ServerPlayer speler(GameTestHelper helper) {
        ServerPlayer p = GuhMockPlayer.of(helper);
        p.setGameMode(GameType.SURVIVAL);
        Questlog.wisAlles(p);
        AmbachtData.reset(p);
        PiepHaken.zetGezien(p, false);
        p.getInventory().clearContent();
        return p;
    }

    private static Spot spot(GameTestHelper helper, Groep g, int n) {
        Spot s = new Spot(g.id() + "_t" + n, g, List.of(helper.absolutePos(new BlockPos(1 + n % 5, 2, 2))), List.of());
        Grondstoffen.get(helper.getLevel().getServer()).wis(s.id());
        return s;
    }

    private static int tel(ServerPlayer p, String id) {
        return MateriaalTas.tel(p, x -> Materialen.van(x) != null && Materialen.van(x).id().equals(id));
    }

    /** Every group: inside the basin, its own level 48-75, its materials exist (T5-T7); every activity can be done at 50, no gap above 6. */
    @GuhTest(template = "empty", batch = BATCH)
    public static void plekkenEnLevels(GameTestHelper helper) {
        Set<String> ids = new HashSet<>();
        TreeSet<Integer> pluk = new TreeSet<>(), vis = new TreeSet<>();
        for (Groep g : AmbachtPlekken.GROEPEN) {
            if (g.id().startsWith(PiepHaken.PRE) != PiepHaken.is(g)) {
                helper.fail(g.id() + ": pp_ and the Paradise number belong together");
            }
            if (!PiepHaken.is(g)) {
                continue;
            }
            ids.add(g.id());
            BlockPos a = g.anker();
            helper.assertTrue(a != null && PiepGebied.in(a.getX(), a.getY(), a.getZ()), g.id() + " in the basin: " + a);
            helper.assertTrue(g.eigenLevel() && g.level() >= 48 && g.level() <= 75 && g.level() <= AmbachtXp.CAP_ZONE7 && Verzamelen.nodig(g) == g.level(), g.id() + ": level " + g.level());
            if (g.soort() == NodeSoort.KORF) {
                helper.assertTrue(Materialen.ALLE.get(g.honing()) != null && Materialen.ALLE.get(g.honing()).soort() == NodeSoort.KORF, g.id() + ": a honey");
            } else {
                helper.assertTrue(PiepHaken.hoofd(g) != null || !Materialen.van(g.soort(), g.tier()).isEmpty(), g.id() + ": something to gather");
                helper.assertTrue(g.tier() >= 5 && g.tier() <= 7 && g.level() >= AmbachtXp.tierLevel(g.tier()), g.id() + ": T5-T7 that fits its level, T" + g.tier());
                (g.soort() == NodeSoort.VIS ? vis : pluk).add(g.level());
            }
        }
        helper.assertTrue(ids.size() == PiepHaken.PLEKKEN.size() + PiepHaken.KORVEN.size(), "registered: " + ids);
        for (TreeSet<Integer> l : List.of(pluk, vis)) {
            helper.assertTrue(l.first() <= 50 && l.last() >= 70, "from 50 or lower to 70+: " + l);
            int vorige = l.first();
            for (int x : l) {
                helper.assertTrue(x - vorige <= 6, "no big gap: " + l);
                vorige = x;
            }
        }
        for (String soort : List.of("pp_pluk_", PiepHaken.FRUIT, "pp_vis_", PiepHaken.KORF)) {   // (the cheese mill asks no level)
            helper.assertTrue(ids.stream().anyMatch(id -> id.startsWith(soort) && AmbachtPlekken.groep(id).level() <= 50), soort + ": the book's activity at level 50");
        }
        Groep fruit = AmbachtPlekken.groep("pp_fruit_bloesem"), kruid = AmbachtPlekken.groep("pp_pluk_theetuin");
        helper.assertTrue(fruit.uiterlijk() == 2 && fruit.tier() == 7 && kruid.uiterlijk() == kruid.tier(), "fruit bushes look like berry bushes");
        helper.assertTrue(AmbachtPlekken.groep("pp_fruit_boomgaard").zoek() == AmbachtPlekken.Zoek.BOOM, "fruit by a trunk");
        // the basin itself: the lake is in it, the ring, the mainland and the deep are not; no zone music, its own bed
        helper.assertTrue(PiepGebied.in(4950, 66, -1380) && !PiepGebied.in(4450, 66, -1399) && !PiepGebied.in(4950, 10, -1380) && !PiepGebied.in(4000, 66, -1400),
                "the basin");
        GeluidPlan.Streek s = GeluidPlan.streekOp(4950, 66, -1380);
        helper.assertTrue(s == PiepSfeer.STREEK && GeluidPlan.themas(s).isEmpty() && s.bed().equals("paradijs") && GeluidPlan.vogelBed("paradijs")
                && GeluidPlan.nachtBed("paradijs").equals("feetjes"), "no music, birds by day, fairies at night: " + s);
        helper.assertTrue(nl.juiced.guhs.feature.vadsrijk.ritme.Steden.zone(4950, 66, -1380) < 0, "no other zone's weather here");
        for (String id : List.of("pp_zangkom", "pp_theewijkje", "pp_molen", "pp_anker_sluierval", "pp_anker_molentje_1", "pp_anker_regenboog")) {
            helper.assertTrue(PiepGebied.plek(id) != null, id + " has a place");
        }
        for (int[][] b : PiepGebied.BEEKJES) {
            for (int[] k : b) {
                helper.assertTrue(Math.hypot(k[0] - PiepGebied.MX, k[1] - PiepGebied.MZ) < 330, "brook in the basin");
            }
        }
        helper.succeed();
    }

    /** Harvesting at level 50: herbs + blossom, fruit, fish + parelkoi, honey; every one reports its quest event. */
    @GuhTest(template = "empty", batch = BATCH)
    public static void oogstEnMeld(GameTestHelper helper) {
        ServerLevel sl = helper.getLevel();
        ServerPlayer p = speler(helper);
        int n = 0;
        AmbachtData.zetLevel(p, Ambacht.VERZAMELEN, 50);
        AmbachtData.zetLevel(p, Ambacht.VISSEN, 50);
        String[][] wat = {{"pp_pluk_bloemenvelden", "geplukt", PiepHaken.BLOESEM}, {"pp_fruit_boomgaard", "fruit", PiepHaken.KERS},
                {"pp_vis_strandje", "gevist", PiepHaken.KOI}};
        for (String[] w : wat) {
            Groep g = AmbachtPlekken.groep(w[0]);
            Spot s = spot(helper, g, n++);
            int voor = PiepSfeer.gedaan(p, w[1]);
            for (int i = 0; i < 2; i++) {   // (a glittering spot always gives the extra)
                Grondstoffen.get(sl.getServer()).maakVol(s, true);
                Verzamelen.LAATSTE.remove(p.getUUID());
                String m = Verzamelen.doeOogst(p, sl, s, 1);
                helper.assertTrue(m.isEmpty(), w[0] + ": " + m);
            }
            helper.assertTrue(tel(p, w[2]) >= 1, w[0] + " gives " + w[2]);
            helper.assertTrue(PiepSfeer.gedaan(p, w[1]) == voor + 2, "pp:" + w[1]);
        }
        helper.assertTrue(AmbachtData.heeft(p, "vissen", PiepHaken.KOI), "the parelkoi in the fish collection");
        Groep hoog = AmbachtPlekken.groep("pp_vis_plonsjesrots");
        AmbachtData.zetLevel(p, Ambacht.VISSEN, hoog.level() - 1);
        Verzamelen.LAATSTE.remove(p.getUUID());
        helper.assertTrue(Verzamelen.doeOogst(p, sl, spot(helper, hoog, n++), 1).equals("vadsrijk.ambacht.oogst.te_laag"), "its own level");
        Groep kg = AmbachtPlekken.groep("pp_korf_boomgaard");
        Spot k = spot(helper, kg, n);
        AmbachtData.zetLevel(p, Ambacht.VERZAMELEN, kg.level() - 1);
        helper.assertTrue(!Verzamelen.doeOogst(p, sl, k, 1).isEmpty() && !Imkeren.eigen(p, k), "not below its level");
        AmbachtData.zetLevel(p, Ambacht.VERZAMELEN, kg.level());
        helper.assertTrue(kg.level() <= 50 && Verzamelen.doeOogst(p, sl, k, 1).isEmpty() && Imkeren.eigen(p, k), "a hive at level 50");
        Imkeren.vul(p, k);
        Verzamelen.doeOogst(p, sl, k, 2);
        helper.assertTrue(tel(p, PiepHaken.HONING) == Imkeren.MAX_RATEN && PiepSfeer.gedaan(p, "honing") == 1, "paradijshoning + pp:honing");
        // the hives here have their own limit: they do not use up another zone's
        helper.assertTrue(Imkeren.inZone(p, PiepHaken.ZONE) == 1 && Imkeren.inZone(p, 6) == 0, "own hive limit");
        helper.succeed();
    }

    /** z8: hives placed in the Paradise before 1.12.0 were saved as "zone 8"; that number is Het Ridderrijk now: they stay the Paradise's. */
    @GuhTest(template = "empty", batch = BATCH)
    public static void oudeKorven(GameTestHelper helper) {
        ServerPlayer p = speler(helper);
        CompoundTag alle = new CompoundTag();
        for (String id : List.of("pp_korf_boomgaard_0", "pp_korf_bloemenvelden_3", "z7_korf_molens_1", "onbekend_korf_2")) {
            CompoundTag k = new CompoundTag();
            k.putLong("laatst", AmbachtData.nu());
            k.putInt("raten", 3);
            k.putInt("zone", id.startsWith("pp_") ? 8 : id.startsWith("z7_") ? 7 : 5);
            alle.put(id, k);
        }
        AmbachtData.tag(p).put("korven", alle);
        helper.assertTrue(PiepHaken.ZONE == 99 && Imkeren.inZone(p, 8) == 0 && Imkeren.inZone(p, PiepHaken.ZONE) == 2, "2 in the Paradise, 0 in Het Ridderrijk: "
                + Imkeren.inZone(p, PiepHaken.ZONE) + " / " + Imkeren.inZone(p, 8));
        helper.assertTrue(Imkeren.inZone(p, 7) == 1 && Imkeren.inZone(p, 5) == 1, "the others by their group, an unknown one by its number");
        helper.assertTrue(!AmbachtPlekken.zones().contains(8) && AmbachtPlekken.zones().get(AmbachtPlekken.zones().size() - 1) == PiepHaken.ZONE
                || !Zone8Haken.PLEKKEN.isEmpty(), "used zone numbers: " + AmbachtPlekken.zones());
        helper.assertTrue(net.minecraft.locale.Language.getInstance().getOrDefault("vadsrijk.ambacht.boek.cat.plekken.99").contains("Paradijs"), "its page name");
        helper.succeed();
    }

    /** The Paradise materials come from nowhere else, are never ordered, and the recipes are hidden and powerless. */
    @GuhTest(template = "empty", batch = BATCH)
    public static void blijftGeheim(GameTestHelper helper) {
        ServerPlayer p = speler(helper);
        helper.assertTrue(PiepHaken.materialen().size() == 5, "5 materials");
        for (Materiaal m : PiepHaken.materialen()) {
            for (int t = 0; t <= 7; t++) {
                helper.assertTrue(!Materialen.van(m.soort(), t).contains(m) && !Materialen.van(m.ambacht(), t).contains(m), m.id() + ": not from an ordinary spot");
            }
            helper.assertTrue(!Bestelbord.POOL.containsKey("breng_" + m.id()), m.id() + ": no order");
            helper.assertTrue(Recepten.ALLE.values().stream().anyMatch(r -> r.in().stream().anyMatch(i -> i.opties().contains(m.id()))), m.id() + " has a use");
        }
        int n = 0;
        for (Recepten.Recept r : Recepten.ALLE.values()) {
            if (!PiepHaken.recept(r)) {
                continue;
            }
            n++;
            helper.assertTrue(r.level() >= 50 && r.level() <= 65 && r.tier() >= 6, r.id() + ": level 50-65");
            helper.assertTrue(!Bestelbord.POOL.containsKey("breng_" + r.id()), r.id() + ": no order");
            if (r.soort().equals("eten")) {
                Eten.Gerecht g = Eten.GERECHTEN.get(r.doel());
                helper.assertTrue(Eten.GERECHTEN.values().stream().anyMatch(x -> x != g && x.tier() <= g.tier() && x.stats().equals(g.stats())
                        || x != g && x.tier() <= g.tier() && x.stats().toString().equals(g.stats().toString())), r.id() + ": the numbers of an existing dish");
            } else if (r.soort().equals("drank")) {
                Brouwsels.Drank d = Brouwsels.DRANKEN.get(r.doel()), gvd = Brouwsels.DRANKEN.get("stoom_vadsdrank");
                helper.assertTrue(d.vads() == gvd.vads() && d.energie() == 0 && !d.wast(), r.id() + ": the stoom-vadsdrank's numbers");
            }
        }
        helper.assertTrue(n == 4, "4 recipes: " + n);
        // hidden until found, and never part of the 100 %
        helper.assertTrue(!zichtbaar(p) && !plekkenRij(p), "hidden before you found the Paradise");
        PiepHaken.zetGezien(p, true);
        helper.assertTrue(zichtbaar(p) && plekkenRij(p), "shown after");
        for (var c : AmbachtBoek.bouw()) {
            if (c.id().equals("plekken_8")) {   // (page 8 is Het Ridderrijk now: nothing of the Paradise on it)
                helper.assertTrue(c.dingen().stream().allMatch(d -> d.id().startsWith("z8_")), "the Paradise is no longer page 8");
            }
            if (c.id().equals("plekken_99")) {
                helper.assertTrue(c.later() && c.dingen().stream().allMatch(d -> d.geheim()), "the Paradise page: shown, not counted");
            }
            c.dingen().stream().filter(d -> d.id().equals(PiepHaken.KOI) || d.id().equals(PiepHaken.HONING) || d.id().equals("bloesemthee"))
                    .forEach(d -> helper.assertTrue(d.geheim() && d.los(), d.id() + ": secret, not counted"));
        }
        helper.succeed();
    }

    private static boolean zichtbaar(ServerPlayer p) {
        return AmbachtSchermen.recepten(p, Ambacht.KOKEN, new java.util.ArrayList<>(), false).toString().contains("paradijstaartje");
    }

    private static boolean plekkenRij(ServerPlayer p) {
        CompoundTag d = new CompoundTag();
        AmbachtSchermen.plekken(p, d);
        return d.getListOrEmpty("plekken").stream().anyMatch(e -> e instanceof CompoundTag c && c.getIntOr("zone", 0) == PiepHaken.ZONE);
    }

    /** The cheese mill: six turns = a Piepkaasje + pp:kaasgemaakt, then it rests; the block turns; it is placed once, on free floor. */
    @GuhTest(template = "empty", batch = BATCH)
    public static void kaasmolentje(GameTestHelper helper) {
        ServerLevel sl = helper.getLevel();
        ServerPlayer p = speler(helper);
        for (int x = 0; x < 8; x++) {
            for (int z = 0; z < 8; z++) {
                helper.setBlock(new BlockPos(x, 1, z), Blocks.STONE);
                for (int y = 2; y < 6; y++) {
                    helper.setBlock(new BlockPos(x, y, z), Blocks.AIR);
                }
            }
        }
        BlockPos plek = helper.absolutePos(new BlockPos(4, 2, 4));
        BlockPos staat = KaasMaken.zorgVoorMolentje(sl, plek, plek);
        helper.assertTrue(plek.equals(staat) && sl.getBlockState(plek).is(PiepSfeer.KAASMOLENTJE.get()), "placed on its spot: " + staat);
        helper.assertTrue(plek.equals(KaasMaken.zorgVoorMolentje(sl, plek, plek)), "never a second one");
        int stand = sl.getBlockState(plek).getValue(KaasmolentjeBlok.STAND);
        int voor = PiepSfeer.gedaan(p, "kaasgemaakt");
        helper.assertTrue(KaasMaken.draai(p, sl, plek, sl.getBlockState(plek)) == 1, "one turn");
        helper.assertTrue(sl.getBlockState(plek).getValue(KaasmolentjeBlok.STAND) == (stand + 1) % 4, "the crank turns");
        helper.assertTrue(KaasMaken.draai(p, sl, plek, sl.getBlockState(plek)) == 1, "no double click");
        for (int i = 2; i <= KaasMaken.DRAAIEN; i++) {
            int nr = i;
            helper.runAfterDelay(6L * (i - 1), () -> helper.assertTrue(KaasMaken.draai(p, sl, plek, sl.getBlockState(plek)) == nr, "turn " + nr));
        }
        helper.runAfterDelay(6L * KaasMaken.DRAAIEN, () -> {
            helper.assertTrue(tel(p, PiepHaken.KAASJE) == 1 && PiepSfeer.gedaan(p, "kaasgemaakt") == voor + 1, "a Piepkaasje + pp:kaasgemaakt");
            helper.assertTrue(KaasMaken.draai(p, sl, plek, sl.getBlockState(plek)) == -1, "the vat rests");
            helper.succeed();
        });
    }

    /** Every sound is registered, in sounds.json with a Dutch subtitle, and its own files exist. */
    @GuhTest(template = "empty", batch = BATCH)
    public static void geluiden(GameTestHelper helper) throws Exception {
        JsonObject s, nl;
        try (var r = new InputStreamReader(VadsrijkAmbachtPiepGameTests.class.getResourceAsStream("/assets/guhs/sounds.json"), StandardCharsets.UTF_8)) {
            s = JsonParser.parseReader(r).getAsJsonObject();
        }
        try (var r = new InputStreamReader(VadsrijkAmbachtPiepGameTests.class.getResourceAsStream("/assets/guhs/lang/nl_nl.json"), StandardCharsets.UTF_8)) {
            nl = JsonParser.parseReader(r).getAsJsonObject();
        }
        List<String> alle = new java.util.ArrayList<>(PiepSfeer.geluiden());
        helper.assertTrue(alle.size() == PiepSfeer.LUSSEN.size() + PiepSfeer.LOS.size(), "sounds: " + alle);
        for (String b : List.of("paradijs", "feetjes")) {
            alle.add(GeluidPlan.bedId(b));
            alle.add(GeluidPlan.sfeerId(b));
        }
        for (String id : alle) {
            helper.assertTrue(BuiltInRegistries.SOUND_EVENT.containsKey(Guhs.id(id)), "not registered: " + id);
            helper.assertTrue(s.has(id), "not in sounds.json: " + id);
            JsonObject e = s.getAsJsonObject(id);
            if (id.startsWith("pp.")) {
                helper.assertTrue(e.has("subtitle") && nl.has(e.get("subtitle").getAsString()), id + ": a Dutch subtitle");
            }
            for (var x : e.getAsJsonArray("sounds")) {
                JsonObject o = x.getAsJsonObject();
                String naam = o.get("name").getAsString();
                if (o.has("type") && o.get("type").getAsString().equals("event") || !naam.startsWith("guhs:")) {
                    continue;
                }
                helper.assertTrue(VadsrijkAmbachtPiepGameTests.class.getResource("/assets/guhs/sounds/" + naam.substring(5) + ".ogg") != null, id + ": missing " + naam);
            }
        }
        helper.succeed();
    }

    /** The rainbow: always there; bright by day, brightest after rain, faint at night and under clouds; never above 1. */
    @GuhTest(template = "empty", batch = BATCH)
    public static void regenboog(GameTestHelper helper) {
        float dag = PiepSfeer.regenboog(6000, 0, 0, 0), nacht = PiepSfeer.regenboog(18000, 0, 0, 0), na = PiepSfeer.regenboog(6000, 0, 0, 1),
                nat = PiepSfeer.regenboog(6000, 1, 0, 0), onweer = PiepSfeer.regenboog(6000, 1, 1, 0), nachtNa = PiepSfeer.regenboog(18000, 0, 0, 1);
        helper.assertTrue(na > dag && dag > nat && nat > onweer && dag > nachtNa && nachtNa > nacht, "order: " + na + " " + dag + " " + nat + " " + onweer + " " + nachtNa + " " + nacht);
        helper.assertTrue(na >= 0.9f && dag >= 0.5f && nacht <= 0.15f, "day " + dag + ", after rain " + na + ", night " + nacht);
        float vorige = -1;
        for (int t = 0; t <= 24000; t += 50) {
            for (float r : new float[] {0, 0.5f, 1}) {
                float k = PiepSfeer.regenboog(t, r, r, 1 - r);
                helper.assertTrue(k >= 0.04f && k <= 1f, "always there at " + t + ": " + k);
            }
            float k = PiepSfeer.regenboog(t, 0, 0, 0);
            helper.assertTrue(vorige < 0 || Math.abs(k - vorige) < 0.03f, "no jump at " + t);
            vorige = k;
        }
        helper.succeed();
    }
}
