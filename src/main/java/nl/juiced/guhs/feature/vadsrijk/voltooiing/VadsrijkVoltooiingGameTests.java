package nl.juiced.guhs.feature.vadsrijk.voltooiing;

import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import nl.juiced.guhs.feature.vadsrijk.kern.Haken;
import nl.juiced.guhs.feature.vadsrijk.kern.SpelerData;
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;
import nl.juiced.guhs.feature.vadsrijk.npc.NpcPlekken;
import nl.juiced.guhs.feature.vadsrijk.npc.Questlog;
import nl.juiced.guhs.feature.vadsrijk.voltooiing.Voltooiing.Categorie;
import nl.juiced.guhs.feature.vadsrijk.voltooiing.Voltooiing.Ding;
import nl.juiced.guhs.feature.vadsrijk.voltooiing.Voltooiing.Staat;
import nl.juiced.guhs.feature.vadsrijk.voltooiing.Voltooiing.ZoneBoek;
import nl.juiced.guhs.feature.vadsrijk.wereld.WereldPlekken;
import nl.juiced.guhs.gametest.GuhMockPlayer;
import nl.juiced.guhs.gametest.GuhTest;

/**
 * I-VOLTOOIING: the counting of the Verkenningsboek. Zone 1 starts at 0 for a fresh player; every source moves exactly its own
 * category by one (a main quest done, a side quest busy = not counted, a lookout, a campfire through the kern hook snapped to the
 * known spot, a lost knuffel, a clue, a boss first-kill key, an area walked into, an area derived from a secret found there);
 * zone membership by id; the milestones (25/50/75/100 %, only the highest new one, never twice) and the 100 % reward (once).
 * Run: {@code runGameTestServer -Pgt=VadsrijkVoltooiing}.
 */
public class VadsrijkVoltooiingGameTests {
    private static final String BATCH = "vadsrijk_voltooiing";

    private static int cat(ServerPlayer p, ZoneBoek z, String id) {
        for (Categorie c : Voltooiing.categorieen(z)) {
            if (c.id().equals(id)) {
                return Voltooiing.tel(p, c).klaar();
            }
        }
        throw new IllegalStateException("no category " + id);
    }

    private static int totaal(ZoneBoek z, String id) {
        for (Categorie c : Voltooiing.categorieen(z)) {
            if (c.id().equals(id)) {
                return c.dingen().size();
            }
        }
        return -1;
    }

    private static void schoon(ServerPlayer p) {
        SpelerData d = Spelers.data(p);
        d.extra.remove("npc");
        d.extra.remove("huisdieren");
        d.extra.remove(Voltooiing.SLICE);
        d.gezien.removeIf(s -> s.startsWith("vr_w_uitkijk_") || s.startsWith("baaskill:"));
        d.checkpoint = null;
        d.gebied = null;
    }

    @GuhTest(template = "empty", batch = BATCH)
    public static void telling(GameTestHelper helper) {
        ServerPlayer p = GuhMockPlayer.of(helper);
        schoon(p);
        try {
            ZoneBoek z1 = ZoneBoeken.ZONE1, z2 = ZoneBoeken.ZONE2;
            helper.assertTrue(Voltooiing.zone("zone1") == z1 && Voltooiing.zone("zone2") == z2, "both zones registered");
            helper.assertTrue(Voltooiing.tel(p, z1).klaar() == 0, "a fresh player has done nothing in zone 1, got " + Voltooiing.tel(p, z1).klaar());
            helper.assertTrue(totaal(z1, "hoofd") == 14 && totaal(z2, "hoofd") == 12, "14 (1.10.1: + hq03c_opruimen) + 12 main quests (zone by id prefix): " + totaal(z1, "hoofd") + " + " + totaal(z2, "hoofd"));
            helper.assertTrue(totaal(z1, "uitkijk") == WereldPlekken.UITKIJKEN.size() && totaal(z1, "kampvuur") == WereldPlekken.KAMPVUREN.size(),
                    "every lookout and campfire of zone 1");
            helper.assertTrue(totaal(z1, "knuffel") == NpcPlekken.KNUFFEL.size() && totaal(z1, "geheim") == NpcPlekken.AANWIJZING.size() + NpcPlekken.SCHAT.size(),
                    "knuffels; clues + treasures");
            // J-INT: zone 1 = Wolkenschaapje + Knuffelhert + Zwamzwijntje + Slakkie, zone 2 = Guhwolf; a "later" category
            // (mounts start in zone 3): shown, but not in the zone total
            helper.assertTrue(totaal(z1, "rijdier") == 4 && totaal(z2, "rijdier") == 1, "mounts per zone");
            int zonderLater = 0;
            for (Categorie c : Voltooiing.categorieen(z1)) {
                if (c.id().equals("rijdier")) {
                    helper.assertTrue(c.later(), "the mounts are a later category");
                } else {
                    zonderLater += c.dingen().size();
                }
            }
            helper.assertTrue(Voltooiing.tel(p, z1).totaal() == zonderLater, "later categories are not counted in the zone total");
            // V-INT: + u-grotkerker's cave pets (one chibi per cave boss, counted in its zone): zone 1 = 2 + Zwamgrot, zone 2 = 1 + Kristalgrot
            helper.assertTrue(totaal(z1, "huisdier") == 3 && totaal(z2, "huisdier") == 2, "pets by their boss's zone: "
                    + totaal(z1, "huisdier") + "/" + totaal(z2, "huisdier"));
            helper.assertTrue(ZoneBoeken.zoneVan("z2_hq01_x") == 2 && ZoneBoeken.zoneVan("z3_a") == 3 && ZoneBoeken.zoneVan("zij_x") == 1
                    && ZoneBoeken.zoneVan("z17_koning") == 1 && ZoneBoeken.zoneVan("z01_wolletjes") == 1, "zone ids (zone 1's z01..z20 stay zone 1)");

            // quests: done counts, busy doesn't
            CompoundTag q = new CompoundTag();
            CompoundTag k = new CompoundTag();
            k.putInt("s", Questlog.KLAAR);
            q.put("hq01_welkom", k);
            CompoundTag b = new CompoundTag();
            b.putInt("s", Questlog.ACTIEF);
            q.put("z01_wolletjes", b);
            Questlog.data(p).put("q", q);
            helper.assertTrue(cat(p, z1, "hoofd") == 1 && cat(p, z1, "zij") == 0, "one main quest done, a busy side quest not counted");
            helper.assertTrue(cat(p, z2, "hoofd") == 0, "zone 2 untouched");

            // a lookout
            Spelers.data(p).gezien.add("vr_w_uitkijk_" + WereldPlekken.UITKIJKEN.get(0).id());
            helper.assertTrue(cat(p, z1, "uitkijk") == 1, "lookout");

            // a campfire through the kern hook, clicked one block off the known spot
            BlockPos vuur = WereldPlekken.KAMPVUREN.get(0);
            Haken.KAMPVUUR.forEach(h -> h.accept(p, vuur.east()));
            helper.assertTrue(cat(p, z1, "kampvuur") == 1 && Voltooiing.vuurAan(p, vuur), "campfire snapped to the known one");

            // secrets: a knuffel and a clue
            Questlog.map(p, "knuffels").putBoolean("holle_boom", true);
            Questlog.map(p, "aanwijzingen").putBoolean("pluisplukje", true);
            helper.assertTrue(cat(p, z1, "knuffel") == 1 && cat(p, z1, "geheim") == 1, "knuffel + clue");

            // a boss by the kern first-kill key
            Spelers.data(p).gezien.add("baaskill:guhs:vr_baas_koning_klodder");
            helper.assertTrue(cat(p, z1, "baas") == 1, "Koning Klodder by kill key");

            // areas: walked into (hook) + derived (the knuffel in the Sporenwoud's hollow tree) + the campfire's area
            int voor = cat(p, z1, "gebieden");
            Haken.GEBIED_BETREDEN.forEach(h -> h.accept(p, "knuffelkamp"));
            helper.assertTrue(Voltooiing.bezocht(p, "knuffelkamp"), "the hook remembers the area");
            int na = cat(p, z1, "gebieden");
            helper.assertTrue(na == voor + 1 || voor > 0 && na >= voor, "area walked into counts (" + voor + " -> " + na + ")");
            String knuffelGebied = ZoneBoeken.gebiedId(NpcPlekken.KNUFFEL.get("holle_boom"), ZoneBoeken.GEBIEDEN_Z1);
            if (knuffelGebied != null) {
                helper.assertTrue(ZoneBoeken.bezochtAfgeleid(p, knuffelGebied, ZoneBoeken.GEBIEDEN_Z1),
                        "a secret found in " + knuffelGebied + " means you were there");
            }
            helper.assertTrue(Voltooiing.tel(p, z2).klaar() == 0, "nothing of this leaks into zone 2");

            // the screen data agrees with the counting
            CompoundTag scherm = Voltooiing.schermData(p);
            CompoundTag zt = scherm.getListOrEmpty("zones").getCompoundOrEmpty(0);
            helper.assertTrue(zt.getIntOr("k", -1) == Voltooiing.tel(p, z1).klaar() && zt.getIntOr("t", -1) == Voltooiing.tel(p, z1).totaal(),
                    "screen data = counting");
        } finally {
            schoon(p);
        }
        helper.succeed();
    }

    @GuhTest(template = "empty", batch = BATCH)
    public static void mijlpalenEnBeloning(GameTestHelper helper) {
        ServerPlayer p = GuhMockPlayer.of(helper);
        schoon(p);
        try {
            helper.assertTrue(Voltooiing.mijlpaalVoor(0) == 0 && Voltooiing.mijlpaalVoor(24) == 0 && Voltooiing.mijlpaalVoor(25) == 1
                    && Voltooiing.mijlpaalVoor(74) == 2 && Voltooiing.mijlpaalVoor(99) == 3 && Voltooiing.mijlpaalVoor(100) == 4, "steps");
            // a little test zone of 8 switches (not registered: no title, not in the real book)
            boolean[] aan = new boolean[8];
            List<Ding> dingen = new java.util.ArrayList<>();
            for (int i = 0; i < aan.length; i++) {
                int n = i;
                dingen.add(new Ding("t" + i, "x", "", "", "", false, sp -> aan[n] ? Staat.KLAAR : Staat.NIETS, null));
            }
            AtomicBoolean kapot = new AtomicBoolean();
            dingen.add(new Ding("kapot", "x", "", "", "", false, sp -> {
                kapot.set(true);
                throw new IllegalStateException("a broken slice");
            }, null));
            ZoneBoek test = new ZoneBoek("vr_test_zone", "x", "vr_test_titel", 1234, () -> List.of(new Categorie("c", "x", "minecraft:stone", dingen)));
            List<ZoneBoek> lijst = List.of(test);
            helper.assertTrue(Voltooiing.tel(p, test).totaal() == 9 && Voltooiing.tel(p, test).klaar() == 0 && kapot.get(),
                    "a broken entry counts as not done, never crashes");
            helper.assertTrue(Voltooiing.controleer(p, lijst).isEmpty(), "0 %: nothing");
            aan[0] = aan[1] = aan[2] = true;   // 3/9 = 33 %
            helper.assertTrue(Voltooiing.controleer(p, lijst).equals(List.of("vr_test_zone")), "25 % step");
            helper.assertTrue(Voltooiing.controleer(p, lijst).isEmpty(), "never twice");
            aan[3] = aan[4] = aan[5] = aan[6] = true;   // 7/9 = 77 %: jumps 50 and 75 -> one toast
            helper.assertTrue(Voltooiing.controleer(p, lijst).size() == 1 && Voltooiing.map(p, "mijlpaal").getIntOr("vr_test_zone", 0) == 3,
                    "only the highest new step");
            helper.assertTrue(!Voltooiing.beloond(p, "vr_test_zone"), "no reward before 100 %");
            long munten = Spelers.data(p).munten;
            // make the broken one "done" too: replace the zone with a full one
            aan[7] = true;
            ZoneBoek vol = new ZoneBoek("vr_test_zone", "x", "vr_test_titel", 1234, () -> List.of(new Categorie("c", "x", "minecraft:stone", dingen.subList(0, 8))));
            helper.assertTrue(Voltooiing.tel(p, vol).vol() && Voltooiing.tel(p, vol).procent() == 100, "100 %");
            Voltooiing.controleer(p, List.of(vol));
            helper.assertTrue(Voltooiing.beloond(p, "vr_test_zone") && Spelers.data(p).munten == munten + 1234, "100 %: the reward");
            Voltooiing.controleer(p, List.of(vol));
            helper.assertTrue(Spelers.data(p).munten == munten + 1234, "the reward only once");
            helper.assertTrue(Voltooiing.muntTekst(25000).equals("2 goud 50 zilver") && Voltooiing.muntTekst(0).equals("0 brons"), "coin text");
        } finally {
            schoon(p);
        }
        helper.succeed();
    }

    /**
     * Round 3 (Ronde 19): the zone list of the book: the islands (1-5) and the mainland (6-12) as groups, a placeholder for every zone
     * without a book yet (up to 12), a no-man's-land book as a sub-row of its zone, other books under "Overig"; the book data carries each
     * zone's number and whether it is still closed for this player.
     */
    @GuhTest(template = "empty", batch = BATCH)
    public static void zoneLijstGegroepeerd(GameTestHelper helper) {
        List<BoekIndeling.Rij> r = BoekIndeling.rijen(List.of("zone1", "zone2", "zone3", "zone4", "zone5", "zone6", "zone7", "zone_ambachten",
                "zone6_niemandsland", "zone7_niemandsland"));
        helper.assertTrue(r.get(0).soort() == BoekIndeling.KOP && r.get(0).groep().equals(BoekIndeling.EILAND), "the islands first");
        int kop = -1, n8 = -1, nl = -1, z6 = -1, overig = -1, ambacht = -1;
        for (int i = 0; i < r.size(); i++) {
            BoekIndeling.Rij x = r.get(i);
            if (x.soort() == BoekIndeling.KOP && x.groep().equals(BoekIndeling.VASTELAND)) {
                kop = i;
            } else if (x.soort() == BoekIndeling.PLAATS && x.nr() == 8) {
                n8 = i;
            } else if (x.soort() == BoekIndeling.ZONE && x.nr() == 6) {
                z6 = i;
            } else if (x.soort() == BoekIndeling.SUB && x.index() == 8) {
                nl = i;
            } else if (x.soort() == BoekIndeling.KOP && x.groep().equals(BoekIndeling.OVERIG)) {
                overig = i;
            } else if (x.soort() == BoekIndeling.ZONE && x.index() == 7) {
                ambacht = i;
            }
        }
        long plaats = r.stream().filter(x -> x.soort() == BoekIndeling.PLAATS).count();
        helper.assertTrue(plaats == 4 && n8 > 0, "placeholders for zones 8-11: " + plaats);   // z11: the continent ends at 11
        helper.assertTrue(kop > 0 && z6 == kop + 1 && nl == z6 + 1, "the mainland: zone 6, then no-man's-land: " + kop + "/" + z6 + "/" + nl);
        helper.assertTrue(r.get(nl).nr() == 6 && r.get(nl + 1).nr() == 7 && r.get(nl + 1).soort() == BoekIndeling.ZONE
                && r.get(nl + 2).soort() == BoekIndeling.SUB && r.get(nl + 2).index() == 9, "zone 7 with its own no-man's-land under it");
        helper.assertTrue(BoekIndeling.ouder("zone6_niemandsland") == 6 && BoekIndeling.ouder("zone6") == 0 && BoekIndeling.nr("zone6_niemandsland") == 0
                && BoekIndeling.ouder("zone_ambachten") == 0, "the zone of a no-man's-land book");
        helper.assertTrue(overig > n8 && ambacht == overig + 1, "the Ambachten under Overig, at the end");
        helper.assertTrue(BoekIndeling.nr("zone12") == 12 && BoekIndeling.nr("zone_ambachten") == 0 && BoekIndeling.nr("zone7") == 7, "zone numbers");
        ServerPlayer p = GuhMockPlayer.of(helper);
        CompoundTag data = Voltooiing.schermData(p);
        var zl = data.getListOrEmpty("zones");
        boolean nr1 = false;
        for (int i = 0; i < zl.size(); i++) {
            CompoundTag zt = zl.getCompoundOrEmpty(i);
            if (zt.getStringOr("id", "").equals("zone1")) {
                nr1 = zt.getIntOr("nr", 0) == 1 && !zt.getBooleanOr("dicht", false);
            }
        }
        helper.assertTrue(nr1, "zone 1 carries its number and is never closed");
        helper.succeed();
    }

    /** 1.12.1 (Luc): zone 7's two lookouts on grass hills say so in their hint (not "a tall spire... climb"); the rest keep it. */
    @GuhTest(template = "empty", batch = BATCH)
    public static void uitkijkHeuvels(GameTestHelper helper) {
        ZoneBoek z7 = Voltooiing.zone("zone7");
        Categorie c = categorie(z7, "uitkijk");
        helper.assertTrue(c != null, "zone 7 has lookouts");
        List<String> heuvels = List.of("z7_uitkijk_weerheuvel", "z7_uitkijk_vuurtoren");
        helper.assertTrue(c.dingen().stream().map(Ding::id).toList().containsAll(heuvels), "both hills on the page: " + ids(z7, "uitkijk"));
        for (Ding d : c.dingen()) {
            String wil = heuvels.contains(d.id()) ? "vadsrijk.voltooiing.hint.uitkijk." + d.id() : "vadsrijk.voltooiing.hint.uitkijk";
            helper.assertTrue(d.hintKey().equals(wil), d.id() + ": hint " + d.hintKey() + ", wanted " + wil);
        }
        teksten(helper, new ZoneBoek("zone7_uitkijk", z7.naamKey(), "", 0, () -> List.of(c)));
        helper.succeed();
    }

    private static Categorie categorie(ZoneBoek z, String id) {
        return Voltooiing.categorieen(z).stream().filter(c -> c.id().equals(id)).findFirst().orElse(null);
    }

    private static List<String> ids(ZoneBoek z, String cat) {
        Categorie c = categorie(z, cat);
        return c == null ? List.of() : c.dingen().stream().map(Ding::id).sorted().toList();
    }

    /** Every text key this page shows exists in the mod's nl_nl (the gametest server has no client language). */
    private static void teksten(GameTestHelper helper, ZoneBoek z) {
        com.google.gson.JsonObject nl = null;
        try (var in = VadsrijkVoltooiingGameTests.class.getResourceAsStream("/assets/guhs/lang/nl_nl.json")) {
            nl = com.google.gson.JsonParser.parseReader(new java.io.InputStreamReader(in, java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (java.io.IOException e) {
            helper.assertTrue(false, "no nl_nl.json: " + e);
        }
        helper.assertTrue(nl.has(z.naamKey()), "text " + z.naamKey());
        for (Categorie c : Voltooiing.categorieen(z)) {
            helper.assertTrue(nl.has(c.naamKey()), "text " + c.naamKey());
            for (Ding d : c.dingen()) {
                for (String k : List.of(d.naamKey(), d.naamArg(), d.hintKey(), d.hintArg())) {
                    String kaal = k.contains("#") ? k.substring(0, k.indexOf('#')) : k;
                    helper.assertTrue(kaal.isEmpty() || nl.has(kaal), z.id() + "/" + c.id() + "/" + d.id() + ": text " + kaal);
                }
            }
        }
    }

    /** z8: "Nerd" belongs to the whole continent: nobody has it yet; who wore it wears no title now (never some other one), told once. */
    @GuhTest(template = "empty", batch = BATCH)
    public static void nerdKomtLater(GameTestHelper helper) {
        ServerPlayer p = GuhMockPlayer.of(helper);
        schoon(p);
        var t = nl.juiced.guhs.quest.GuhQuests.saved(p);
        var nerd = nl.juiced.guhs.feature.titels.Titels.van(VoltooiingTitels.CONTINENT_TITEL);
        try {
            CompoundTag beloond = Voltooiing.map(p, "beloond");
            for (String id : VoltooiingTitels.CONTINENT) {
                beloond.putBoolean(id, true);
            }
            helper.assertTrue(nerd != null && VoltooiingTitels.CONTINENT.containsAll(List.of("zone8", "zone9", "zone10", "zone11", "zone8_niemandsland"))
                    && VoltooiingTitels.CONTINENT.stream().allMatch(id -> Voltooiing.beloond(p, id)), "every page rewarded");
            helper.assertTrue(!VoltooiingTitels.CONTINENT_AF && !nl.juiced.guhs.feature.titels.Titels.heeft(p, nerd)
                    && !nl.juiced.guhs.feature.titels.Titels.kies(p, VoltooiingTitels.CONTINENT_TITEL), "not to be had before the continent is done");
            t.putString(nl.juiced.guhs.feature.titels.Titels.KEUZE, VoltooiingTitels.CONTINENT_TITEL);
            t.putString(nl.juiced.guhs.feature.titels.Titels.BEKEND, "guhkenner," + VoltooiingTitels.CONTINENT_TITEL);
            VoltooiingTitels.nerdAf(p);
            helper.assertTrue(nl.juiced.guhs.feature.titels.Titels.actief(p) == null && t.getStringOr(nl.juiced.guhs.feature.titels.Titels.BEKEND, "").equals("guhkenner")
                    && t.getBooleanOr("guhs_nerd_later", false), "no title, forgotten as known, told");
            t.putString(nl.juiced.guhs.feature.titels.Titels.KEUZE, "guhkenner");
            VoltooiingTitels.nerdAf(p);
            helper.assertTrue(nl.juiced.guhs.feature.titels.Titels.keuze(p).equals("guhkenner"), "another choice stays");
        } finally {
            for (String k : List.of(nl.juiced.guhs.feature.titels.Titels.KEUZE, nl.juiced.guhs.feature.titels.Titels.BEKEND, "guhs_nerd_later")) {
                t.remove(k);
            }
            schoon(p);
        }
        helper.succeed();
    }

    /**
     * 2026-11-28: pets and mounts on every zone page. Zones 4-7: shown, never counted; zones 1-3 count what they counted before
     * (zone 3: the Pluimguh counts, the Wolkwalkalfje is shown only). Every pet is on exactly one page.
     */
    @GuhTest(template = "empty", batch = BATCH)
    public static void huisdierenEnRijdieren(GameTestHelper helper) {
        ServerPlayer p = GuhMockPlayer.of(helper);
        schoon(p);
        java.util.Map<String, List<String>> rijdieren = java.util.Map.of(
                "zone1", List.of("rijdier_knuffelhert", "rijdier_slakkie", "rijdier_wolkenschaapje", "rijdier_zwamzwijntje"),
                "zone2", List.of("rijdier_guhwolf"), "zone3", List.of("rijdier_pluimguh"),
                "zone4", List.of("rijdier_duinhupper", "rijdier_zeilbootje"), "zone5", List.of("rijdier_wolkwalkalfje"),
                "zone6", List.of("rijdier_bultguh", "rijdier_tapijt"),
                "zone7", List.of("rijdier_stoompony", "rijdier_stoomstapper", "rijdier_tandwielspin", "rijdier_vadsfiets"));
        rijdieren.forEach((z, l) -> helper.assertTrue(ids(Voltooiing.zone(z), "rijdier").equals(l), z + " mounts: " + ids(Voltooiing.zone(z), "rijdier")));
        int som = 0;
        for (int n = 1; n <= nl.juiced.guhs.feature.vadsrijk.zonepoort.ZonePoort.MAX_ZONE; n++) {   // 1.12: zones 8 and 9 too
            if (n == 10 && nl.juiced.guhs.feature.vadsrijk.zone10.Z10ContractGameTests.WACHT.contains("boek")
                    || n == 11 && nl.juiced.guhs.feature.vadsrijk.zone11.Z11ContractGameTests.WACHT.contains("boek")) {
                continue;   // z10, z11: the page comes with the verhaal slice (it takes "boek" off the list)
            }
            ZoneBoek z = Voltooiing.zone("zone" + n);
            Categorie h = categorie(z, "huisdier"), r = categorie(z, "rijdier");
            helper.assertTrue(h != null && !h.dingen().isEmpty() && h.later() == (n >= 4), "zone " + n + " pets, counted only in 1-3");
            helper.assertTrue(r != null && r.later() == (n != 3), "zone " + n + " mounts, counted only in 3");
            som += h.dingen().size();
            for (Categorie c : List.of(h, r == null ? h : r)) {
                teksten(helper, new ZoneBoek(z.id() + "_dieren", z.naamKey(), "", 0, () -> List.of(c)));
            }
        }
        Categorie piep = categorie(Voltooiing.zone(nl.juiced.guhs.feature.vadsrijk.piep.leven.PpBoek.ID), "huisdier");   // (Het Piep Paradijs' own page)
        som += piep == null ? 0 : piep.dingen().size();
        helper.assertTrue(som == nl.juiced.guhs.feature.vadsrijk.huisdieren.Huisdieren.alle().size(), "every pet on a page: " + som);
        helper.assertTrue(ids(Voltooiing.zone("zone4"), "huisdier").containsAll(List.of("huisdier_vliegertje", "huisdier_zeeslurfje")), "zone 4 pets");
        helper.assertTrue(ids(Voltooiing.zone("zone6"), "huisdier").containsAll(List.of("huisdier_bobbeltje", "huisdier_fennekje", "huisdier_sterrenguhtje",
                "huisdier_" + nl.juiced.guhs.feature.vadsrijk.zone6.raid.Z6RaidLoot.HUISDIER)), "zone 6: creatures + the raid pet");
        for (var g : java.util.Map.of("koraalgrot", "zone4", "wolkengrot", "zone5", "zoutgrot", "zone6").entrySet()) {
            helper.assertTrue(nl.juiced.guhs.feature.vadsrijk.huisdieren.Huisdieren.alle().stream().filter(x -> x.baas().equals("guhs:grotpet_" + g.getKey()))
                    .anyMatch(x -> ids(Voltooiing.zone(g.getValue()), "huisdier").contains("huisdier_" + x.id())), "the pet of the " + g.getKey());
        }
        helper.assertTrue(totaal(Voltooiing.zone("zone7"), "huisdier") == 8, "zone 7: 8 pets");
        // zone 3: the loose row is shown, not counted
        ZoneBoek z3 = Voltooiing.zone("zone3");
        Categorie r3 = categorie(z3, "rijdier");
        helper.assertTrue(Voltooiing.tel(p, r3).totaal() == 1 && r3.dingen().stream().noneMatch(Ding::los),
                "zone 3: only the Pluimguh (the Wolkwalkalfje is on zone 5's uncounted page)");
        int geteld = 0;
        for (Categorie c : Voltooiing.categorieen(z3)) {
            geteld += c.later() ? 0 : (int) c.dingen().stream().filter(d -> !d.los()).count();
        }
        helper.assertTrue(Voltooiing.tel(p, z3).totaal() == geteld, "zone 3 counts every row but the loose one");
        // the book data agrees with the counting, for every page
        var zl = Voltooiing.schermData(p).getListOrEmpty("zones");
        for (int i = 0; i < zl.size(); i++) {
            CompoundTag zt = zl.getCompoundOrEmpty(i);
            Voltooiing.Telling t = Voltooiing.tel(p, Voltooiing.zone(zt.getStringOr("id", "")));
            helper.assertTrue(zt.getIntOr("k", -1) == t.klaar() && zt.getIntOr("t", -1) == t.totaal(), "book data of " + zt.getStringOr("id", ""));
        }
        schoon(p);
        helper.succeed();
    }

    /**
     * 2026-11-28: no-man's-land = a sub-page under the nearest main zone, with its own categories and percentage: the split of every
     * thing, nothing of it left on zone 7's page, nothing lost, unreachable things (in the Grauwe nevel) left out, spots you walk up
     * to, and the reward without a title.
     */
    @GuhTest(template = "empty", batch = BATCH)
    public static void niemandslandPerZone(GameTestHelper helper) {
        ServerPlayer p = GuhMockPlayer.of(helper);
        schoon(p);
        // (which sub-page a thing is on follows the open zones, and the pages are built once: a test elsewhere that opened zone 8/9 with
        // ZonePoortConfig.TEST may have left them built that way. Build them again for the gate as it is now.)
        Voltooiing.ververs();
        double ox = p.getX(), oy = p.getY(), oz = p.getZ();
        ZoneBoek n6 = Voltooiing.zone("zone6_niemandsland"), n7 = Voltooiing.zone("zone7_niemandsland"), z7 = Voltooiing.zone("zone7");
        try {
            helper.assertTrue(NiemandslandBoek.paginas().equals(List.of(6, 7, 8)), "the sub-pages");
            List<String> orde = Voltooiing.zones().stream().map(ZoneBoek::id).toList();
            helper.assertTrue(orde.indexOf("zone6_niemandsland") == orde.indexOf("zone6") + 1, "sorted after its zone");
            // (the Saffraanweg campfire lies nearer to zone 8 than to zone 6: once zone 8 is open it is on zone 8's sub-page)
            boolean z8open = !nl.juiced.guhs.feature.vadsrijk.indeling.GrauweNevel.dicht("z8");
            List<String> vuur6 = z8open ? List.of("vuur_3698,65,-1236") : List.of("vuur_3698,65,-1236", "vuur_4566,69,-622");
            if (z8open) {
                helper.assertTrue(ids(Voltooiing.zone(NiemandslandBoek.id(8)), "kampvuur").contains("vuur_4566,69,-622"), "zone 8 open: the Saffraanweg campfire on its page");
            }
            java.util.Map<String, List<String>> w6 = java.util.Map.of(
                    "zij", List.of("z7_nl_geruchten", "z7_nl_kist", "z7_nl_pluim1", "z7_nl_pluim2", "z7_nl_pluim3", "z7_nl_tol", "z7_nl_uitkijk"),
                    "uitkijk", List.of("z7_nl_uitkijktoren"), "kampvuur", vuur6, "knuffel", List.of(),
                    "grenspaal", List.of("nl_grenspaal_saffraanweg"),
                    "plekje", List.of("nl_brugwachter", "nl_karavaanrust", "nl_pluimguhstal", "nl_wegwijzer_kruispunt", "nl_wegwijzer_saffraan"));
            java.util.Map<String, List<String>> w7 = java.util.Map.of(
                    "zij", List.of("z7_nl_dobber", "z7_nl_picknick"), "uitkijk", List.of(), "kampvuur", List.of("vuur_4572,70,-2706", "vuur_4729,78,-2020"),
                    "knuffel", List.of("nl_knuffels_knuffel_kar"), "grenspaal", List.of(),
                    "plekje", List.of("nl_bloemenweide", "nl_omgevallen_kar", "nl_picknickplek", "nl_uitzichtbank", "nl_vissersplek"));
            w6.forEach((c, l) -> helper.assertTrue(ids(n6, c).equals(l), "zone 6 " + c + ": " + ids(n6, c)));
            w7.forEach((c, l) -> helper.assertTrue(ids(n7, c).equals(l), "zone 7 " + c + ": " + ids(n7, c)));
            teksten(helper, n6);
            teksten(helper, n7);
            helper.assertTrue(categorie(z7, "niemandsland") == null && ids(z7, "zij").stream().noneMatch(x -> x.startsWith("z7_nl_"))
                    && !ids(z7, "zij").isEmpty(), "nothing of no-man's-land left on zone 7's page");
            long quests = nl.juiced.guhs.feature.vadsrijk.npc.Quests.alle().keySet().stream().filter(x -> x.startsWith("z7_nl_")).count();
            helper.assertTrue(ids(n6, "zij").size() + ids(n7, "zij").size() == quests, "every no-man's-land quest is on a page");
            // counting: a spot you walk up to, a campfire (snapped), a quest; only its own page moves
            int z7klaar = Voltooiing.tel(p, z7).klaar();
            helper.assertTrue(Voltooiing.tel(p, n6).klaar() == 0 && Voltooiing.tel(p, n7).klaar() == 0, "nothing yet");
            p.setPos(3893, 66, -1361);
            NiemandslandBoek.stap(p);
            p.setPos(3760, 80, -1505);   // (far above the flower meadow: not found)
            NiemandslandBoek.stap(p);
            helper.assertTrue(cat(p, n6, "plekje") == 1 && cat(p, n7, "plekje") == 0, "the bridge keeper's cottage, walked up to");
            CompoundTag q = new CompoundTag(), k = new CompoundTag();
            k.putInt("s", Questlog.KLAAR);
            q.put("z7_nl_dobber", k);
            Questlog.data(p).put("q", q);
            Haken.KAMPVUUR.forEach(h -> h.accept(p, new BlockPos(3698, 65, -1237)));   // (zone 6's own side whatever is open)
            helper.assertTrue(cat(p, n6, "kampvuur") == 1 && cat(p, n7, "zij") == 1, "the campfire (snapped) and the quest");
            helper.assertTrue(Voltooiing.tel(p, n6).klaar() == 2 && Voltooiing.tel(p, n7).klaar() == 1 && Voltooiing.tel(p, z7).klaar() == z7klaar,
                    "the sub-pages have their own count");
            // the book data: closed with its zone, never asked for by the zone gate, no title
            var zl = Voltooiing.schermData(p).getListOrEmpty("zones");
            for (int i = 0; i < zl.size(); i++) {
                CompoundTag zt = zl.getCompoundOrEmpty(i);
                if (zt.getStringOr("id", "").equals("zone7_niemandsland")) {
                    helper.assertTrue(zt.getIntOr("eis", -1) == 0 && zt.getIntOr("nr", -1) == 0 && zt.getStringOr("titel", "x").isEmpty()
                            && zt.getBooleanOr("dicht", false) == nl.juiced.guhs.feature.vadsrijk.zonepoort.ZonePoort.dicht(p, 7), "the sub-page's data");
                }
            }
            helper.assertTrue(KampvuurReizen.zoneNr(n6) == 0, "not a campfire travel zone");
            // 100 %: coins, once, no title
            ZoneBoek vol = new ZoneBoek("test_niemandsland", n6.naamKey(), "", 777,
                    () -> List.of(new Categorie("a", "a", "minecraft:paper", List.of(new Ding("a", "a", "", "", "", false, x -> Staat.KLAAR, null)))));
            long munten = Spelers.data(p).munten;
            Voltooiing.controleer(p, List.of(vol));
            Voltooiing.controleer(p, List.of(vol));
            helper.assertTrue(Spelers.data(p).munten == munten + 777 && Voltooiing.beloond(p, vol.id())
                    && nl.juiced.guhs.feature.titels.Titels.van("") == null, "the reward: coins once, no title");
        } finally {
            p.setPos(ox, oy, oz);
            schoon(p);
        }
        helper.succeed();
    }
}
