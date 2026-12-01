package nl.juiced.guhs.feature.vadsrijk.zone9.spelen;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.npc.NpcApi;
import nl.juiced.guhs.feature.vadsrijk.npc.QuestMotor;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.Z8SpelKern;
import nl.juiced.guhs.feature.vadsrijk.zone9.Z9Deuren;
import nl.juiced.guhs.feature.vadsrijk.zone9.Z9Ids;
import nl.juiced.guhs.feature.vadsrijk.zone9.spelen.kern.SpelBlok;
import nl.juiced.guhs.feature.vadsrijk.zone9.spelen.kern.Z9Dag;
import nl.juiced.guhs.feature.vadsrijk.zone9.spelen.kern.Z9Ding;
import nl.juiced.guhs.feature.vadsrijk.zone9.spelen.kern.Z9Effect;
import nl.juiced.guhs.feature.vadsrijk.zone9.spelen.kern.Z9Plek;
import nl.juiced.guhs.feature.vadsrijk.zone9.spelen.kern.Z9Rit;
import nl.juiced.guhs.feature.vadsrijk.zone9.spelen.kern.Z9SpelData;
import nl.juiced.guhs.feature.vadsrijk.zone9.spelen.kern.Z9Stop;
import nl.juiced.guhs.feature.vadsrijk.zone9.spelen.kern.Z9Taak;
import nl.juiced.guhs.feature.vadsrijk.zone9.spelen.kern.Z9Vraag;
import nl.juiced.guhs.feature.vadsrijk.zone9.wereld.Z9WereldPlekken;
import nl.juiced.guhs.gametest.GuhMockPlayer;
import nl.juiced.guhs.gametest.GuhTest;

/** Zone 9, slice spelen: {@code runGameTestServer -Pgt=Z9Spelen,Z9Schaak,Z9Contract}. */
public class Z9SpelenGameTests {
    private static final String BATCH = "z9_spelen";

    /** Counts the melds of one player. */
    private static final class Oor implements NpcApi.MeldHaak, AutoCloseable {
        final ServerPlayer p;
        final List<String> gehoord = new ArrayList<>();

        Oor(ServerPlayer p) {
            this.p = p;
            NpcApi.MELD.add(this);
        }

        @Override
        public void meld(ServerPlayer x, String soort, String waarde) {
            if (x == p) {
                gehoord.add(soort + ":" + waarde);
            }
        }

        long keer(String s) {
            return gehoord.stream().filter(s::equals).count();
        }

        @Override
        public void close() {
            NpcApi.MELD.remove(this);
        }
    }

    private static ServerPlayer speler(GameTestHelper h) {
        ServerPlayer p = GuhMockPlayer.of(h);
        Z9Dag.allesOpen = true;
        Z9Taak.test = true;
        return p;
    }

    private static void klaar(GameTestHelper h, ServerPlayer p) {
        Z9Taak.stopAlles(p, Z9Stop.ZELF);
        Z9Vraag.vergeet(p);
        p.discard();
        Z9Plek.testWeg();
        Z9Dag.allesOpen = false;
        Z9Dag.verschuif = 0;
        Z9Taak.test = false;
        h.succeed();
    }

    /** Lets the running game go on until it is over (or the ticks are gone). */
    private static int loop(ServerPlayer p, int max) {
        int n = 0;
        while (n < max && Z9Taak.van(p) != null) {
            Z9Taak.stapVan(p, Z9Taak.van(p));
            n++;
        }
        return n;
    }

    // ---- data ---------------------------------------------------------------------------------------------------------------------------------

    /** Every spot of every game exists and lies in its tale. */
    @GuhTest(template = "empty", batch = BATCH)
    public static void plekken(GameTestHelper h) {
        for (String id : Z9Plek.ids()) {
            Vec3 v = Z9Plek.van(id);
            h.assertTrue(v != null, "no spot " + id);
            h.assertTrue(Z9WereldPlekken.sprookje((int) v.x, (int) v.z, 4) != null, id + " is in no tale: " + v);
        }
        Vec3 op = Z9Plek.nodig("z9_01_roetsj_op"), af = Z9Plek.nodig("z9_01_roetsj_af");
        List<Vec3> l = Z9Plek.roetsj();
        h.assertTrue(l.get(0).distanceTo(op) < 4, "the slide starts at the top: " + l.get(0) + " / " + op);
        h.assertTrue(l.get(l.size() - 1).distanceTo(af) < 14, "the slide ends at the bottom: " + l.get(l.size() - 1) + " / " + af);
        for (int i = 1; i < l.size(); i++) {
            h.assertTrue(l.get(i).y < l.get(i - 1).y + 0.01 && l.get(i).distanceTo(l.get(i - 1)) < 3, "the slide goes down evenly at " + i);
        }
        h.succeed();
    }

    /** Every game block does something, blocks nobody and has a name; every meld exists. */
    @GuhTest(template = "empty", batch = BATCH)
    public static void blokken(GameTestHelper h) {
        BlockPos at = h.absolutePos(new BlockPos(2, 1, 2));
        for (SpelBlok.Soort s : SpelBlok.Soort.values()) {
            h.assertTrue(SpelBlok.KLIKS.containsKey(s), s + " does nothing");
            SpelBlok b = Z9SpelenRegistry.BLOKKEN.get(s).get();
            h.assertTrue(b.soort() == s, "kind of " + s);
            h.getLevel().setBlock(at, b.defaultBlockState(), 2);
            h.assertTrue(h.getLevel().getBlockState(at).getCollisionShape(h.getLevel(), at).isEmpty(), s + " blocks the way");
            h.assertTrue(!h.getLevel().getBlockState(at).getShape(h.getLevel(), at).isEmpty(), s + " can't be clicked");
        }
        h.getLevel().setBlock(at, Blocks.AIR.defaultBlockState(), 2);
        for (String m : List.of("roetsj", "soep", "ballen", "klein", "opschuiven", "linksom")) {
            h.assertTrue(Z9Ids.MELDINGEN.contains(m), "no meld " + m);
        }
        for (String m : List.of("glijbaan", "dutje", "niesbaan", "appelschieten", "bal", "soep", "bedjes", "vangdebal", "koor", "passpiegel", "schaak", "linksom", "raad")) {
            h.assertTrue(Z9Ids.SPELMELDINGEN.contains(m + ":gespeeld"), "no meld " + m);
        }
        h.assertTrue(QuestMotor.ACTIES.containsKey(Z9Ids.ACTIE_SPEL), "the quest action");
        for (String s : List.of("glijbaan", "dutje", "niesbaan", "soep", "vangdebal", "schaak", "linksom", "raad", "kikkersprong", "vleugels", "klein", "thee")) {
            h.assertTrue(Z9Spelen.starts().containsKey(s), "no game " + s);
        }
        h.succeed();
    }

    /** Every text exists, in both languages, without a dash. */
    @GuhTest(template = "empty", batch = BATCH)
    public static void teksten(GameTestHelper h) {
        for (String taal : List.of("nl_nl", "en_us")) {
            JsonObject t;
            try (InputStreamReader r = new InputStreamReader(Z9SpelenGameTests.class.getResourceAsStream("/assets/guhs/lang/" + taal + ".json"), StandardCharsets.UTF_8)) {
                t = JsonParser.parseReader(r).getAsJsonObject();
            } catch (java.io.IOException ex) {
                throw new IllegalStateException(ex);
            }
            List<String> nodig = new ArrayList<>();
            reeks(nodig, "droom", Z9Heg.DROMEN);
            reeks(nodig, "soep.klacht", Z9Keuken.KLACHTEN.length);
            reeks(nodig, "soep.klaar", 5);
            reeks(nodig, "soep.fout", 4);
            reeks(nodig, "kus", 7);
            reeks(nodig, "broed.uit", Z9Lelijk.UITKOMSTEN);
            reeks(nodig, "zwaan", 3);
            reeks(nodig, "spiegel", Z9Praatjes.SPIEGEL);
            reeks(nodig, "grootspraak", Z9Praatjes.GROOTSPRAAK);
            reeks(nodig, "smoes", Z9Praatjes.SMOEZEN);
            reeks(nodig, "naam", Z9Praatjes.NAMEN);
            reeks(nodig, "raad.mis", 4);
            reeks(nodig, "schaak.mis", 4);
            reeks(nodig, "schaak.opgelost", 5);
            reeks(nodig, "thee.roep", 5);
            Z9Keuken.DINGEN.forEach(d -> nodig.add("soep.ding." + d));
            Z9Keuken.QUEST_DINGEN.forEach(d -> nodig.add("soep.ding." + d));
            Z9Keuken.QUEST.forEach(d -> nodig.add("soep.quest." + d));
            Z9Kast.PAKKEN.forEach(k -> {
                nodig.add("pak." + k.naam());
                nodig.add("pak.zin." + k.naam());
            });
            for (String k : nodig) {
                h.assertTrue(t.has(Z9Taak.K + k), taal + ": " + k);
            }
            for (SpelBlok.Soort s : SpelBlok.Soort.values()) {
                h.assertTrue(t.has("block.guhs." + s.id()), taal + ": " + s.id());
            }
            t.entrySet().forEach(e -> {
                if (e.getKey().startsWith(Z9Taak.K)) {
                    String v = e.getValue().getAsString();
                    h.assertTrue(v.indexOf('—') < 0 && v.indexOf('–') < 0, taal + ": dash in " + e.getKey());
                }
            });
        }
        h.succeed();
    }

    private static void reeks(List<String> l, String kop, int n) {
        for (int i = 0; i < n; i++) {
            l.add(kop + "." + i);
        }
    }

    /** Every day something else; no day twice the same complaint or name. */
    @GuhTest(template = "empty", batch = BATCH)
    public static void dagen(GameTestHelper h) {
        Set<Integer> dromen = new HashSet<>(), puzzels = new HashSet<>();
        for (int d = 0; d < 120; d++) {
            Z9Dag.verschuif = d;
            if (d < Z9Heg.DROMEN) {
                dromen.add(Z9Heg.droom());
            }
            if (d < 60) {
                puzzels.add(nl.juiced.guhs.feature.vadsrijk.zone9.spelen.schaak.Schaak.vandaag());
            }
            Set<Integer> k = new HashSet<>();
            for (int i = 0; i < Z9Keuken.RONDES; i++) {
                k.add(Z9Keuken.klacht(i));
            }
            h.assertTrue(k.size() == Z9Keuken.RONDES, "the same complaint twice on day " + d);
            int[] n = Z9Praatjes.namen();
            h.assertTrue(n[0] != n[1] && n[1] != n[2] && n[0] != n[2], "the same name twice on day " + d);
        }
        Z9Dag.verschuif = 0;
        h.assertTrue(dromen.size() == Z9Heg.DROMEN, "fourteen dreams in fourteen days: " + dromen.size());
        h.assertTrue(puzzels.size() == 60, "sixty puzzles in sixty days: " + puzzels.size());
        for (int i = 0; i < Z9Keuken.KLACHTEN.length; i++) {
            h.assertTrue(Z9Keuken.KLACHTEN[i] >= 0 && Z9Keuken.KLACHTEN[i] < Z9Keuken.DINGEN.size(), "complaint " + i);
        }
        h.succeed();
    }

    // ---- rides -----------------------------------------------------------------------------------------------------------------------------------

    /** A ride to its end: you stand there, the seat is gone, the meld came once; getting off early: gone too, no meld; nothing is stuck. */
    @GuhTest(template = "empty", batch = BATCH)
    public static void rit(GameTestHelper h) {
        ServerPlayer p = speler(h);
        Vec3 a = h.absoluteVec(new Vec3(1.5, 2, 1.5)), b = h.absoluteVec(new Vec3(4.5, 2, 3.5));
        try (Oor oor = new Oor(p)) {
            int[] tel = {0};
            h.assertTrue(Z9Taak.start(p, new Z9Rit("glijbaan", List.of(a, b), 0.5, 0, b, 90, null).aangekomen(x -> {
                tel[0]++;
                Z9Dag.gespeeld(x, "glijbaan");
            })), "starts");
            h.assertTrue(p.getVehicle() instanceof Z9Ding, "you sit on it");
            h.assertTrue(Z8SpelKern.bezig(p), "attacks are quiet");
            h.assertTrue(!Z9Taak.start(p, new Z9Rit("kabel", List.of(a, b), 0.5, 0, b, 0, null)), "one game at a time");
            Z9Ding stoel = (Z9Ding) p.getVehicle();
            int n = loop(p, 400);
            h.assertTrue(n < 200 && tel[0] == 1, "arrives once, in " + n + " ticks");
            h.assertTrue(p.getVehicle() == null && stoel.isRemoved(), "off the seat");
            h.assertTrue(p.position().distanceTo(b) < 0.6, "stands at the end: " + p.position());
            h.assertTrue(!Z8SpelKern.bezig(p) && !Z9Taak.bezig(p), "free again");
            h.assertTrue(oor.keer("z9spel:glijbaan:gespeeld") == 1, "one meld");

            for (Z9Stop r : Z9Stop.values()) {
                Z9Taak.start(p, new Z9Rit("glijbaan", List.of(a, b), 0.1, 0, b, 90, null).aangekomen(x -> tel[0] += r == Z9Stop.KLAAR ? 1 : 100));
                Z9Ding s = (Z9Ding) p.getVehicle();
                Z9Taak.stapVan(p, Z9Taak.van(p));
                Z9Taak.stopAlles(p, r);
                h.assertTrue(s.isRemoved() && p.getVehicle() == null && !Z9Taak.bezig(p) && !Z8SpelKern.bezig(p), "cleaned up after " + r);
                h.assertTrue(Z9Taak.valtZacht(p), "a soft landing after " + r);
            }
            h.assertTrue(tel[0] == 2, "only arriving counts: " + tel[0]);

            // sneaking off
            Z9Taak.start(p, new Z9Rit("glijbaan", List.of(a, b), 0.05, 0, b, 90, a));
            p.stopRiding();
            Z9Taak.stapVan(p, Z9Taak.van(p));
            h.assertTrue(!Z9Taak.bezig(p) && !Z8SpelKern.bezig(p), "off early = over");
        }
        klaar(h, p);
    }

    /** The sneeze: better timing, further; always between the bounds; the arc starts and ends where it should. */
    @GuhTest(template = "empty", batch = BATCH)
    public static void niesbaan(GameTestHelper h) {
        int vorig = Integer.MAX_VALUE;
        for (int d = 0; d < 40; d++) {
            int x = Z9Ritten.niesAfstand(d);
            h.assertTrue(x <= vorig && x >= Z9Ritten.NIES_MIN && x <= Z9Ritten.NIES_MAX && x == Z9Ritten.niesAfstand(-d), "distance at " + d + ": " + x);
            vorig = x;
        }
        h.assertTrue(Z9Ritten.niesAfstand(3) == Z9Ritten.NIES_MAX, "a human reaction is good enough");
        Vec3 a = new Vec3(0, 10, 0), b = new Vec3(-30, 16, -2);
        List<Vec3> l = Z9Rit.boog(a, b, 8);
        h.assertTrue(l.get(0).distanceTo(a) < 1e-6 && l.get(l.size() - 1).distanceTo(b) < 1e-6 && l.get(l.size() / 2).y > 20, "the arc");
        ServerPlayer p = speler(h);
        Vec3 hier = h.absoluteVec(new Vec3(2.5, 2, 2.5));
        Z9Plek.test("z9_03_kruis", hier);
        Z9Plek.test("z9_03_hooi_top", hier.add(-30, 5, 0));
        p.snapTo(hier);
        Z9SpelData.get(h.getLevel().getServer()).wis();
        try (Oor oor = new Oor(p)) {
            h.assertTrue(Z9Ritten.nies(p), "starts on the cross");
            Z9Ritten.Nies n = (Z9Ritten.Nies) Z9Taak.van(p);
            for (int i = 0; i < n.hatsjoe(); i++) {
                Z9Taak.stapVan(p, n);
            }
            n.spring();
            for (int i = 0; i < 3 && Z9Taak.van(p) == n; i++) {
                Z9Taak.stapVan(p, n);
            }
            h.assertTrue(Z9Taak.van(p) instanceof Z9Rit, "you fly");
            loop(p, 400);
            h.assertTrue(p.position().distanceTo(hier.add(-30, 5, 0)) < 1, "into the hay: " + p.position());
            h.assertTrue(oor.keer("z9spel:niesbaan:gespeeld") == 1, "played once");
            h.assertTrue(Z9SpelData.get(h.getLevel().getServer()).score("niesbaan", Z9Dag.dag()) == Z9Ritten.NIES_MAX, "the record of the day");
        }
        Z9SpelData.get(h.getLevel().getServer()).wis();
        klaar(h, p);
    }

    // ---- the hedge ---------------------------------------------------------------------------------------------------------------------------------

    /** In through three walls, out from every pocket, and the courtyard feather puts you outside the whole hedge: nobody is ever locked in. */
    @GuhTest(template = "empty", batch = BATCH)
    public static void heg(GameTestHelper h) {
        h.assertTrue(Z9Deuren.alle().stream().filter(d -> d.id().startsWith("z9_doornheg_")).count() == 3, "three doors in the register");
        ServerPlayer p = speler(h);
        Vec3 o = h.absoluteVec(new Vec3(2.5, 1, 2.5));
        // the whole row in the test's own column: outside 1, inside 1, outside 2, ... each 5 further
        for (int k = 1; k <= 3; k++) {
            Z9Plek.test(Z9Heg.buiten(k), o.add(0, 0, -(k - 1) * 10));
            Z9Plek.test(Z9Heg.binnen(k), o.add(0, 0, -(k - 1) * 10 - 5));
        }
        Z9Plek.test("z9_02_uitgang", o.add(0, 0, -40));
        for (int k = 1; k <= 3; k++) {
            p.snapTo(Z9Plek.nodig(Z9Heg.buiten(k)));
            h.assertTrue(Z9Heg.kietel(p, p.position()), "tickle " + k);
            h.assertTrue(p.position().distanceTo(Z9Plek.nodig(Z9Heg.binnen(k))) < 0.5, "through wall " + k + ": " + p.position());
        }
        Z9Dag.allesOpen = false;          // (no quest at all: not in, but still always out)
        p.snapTo(Z9Plek.nodig(Z9Heg.buiten(1)));
        h.assertTrue(!Z9Heg.kietel(p, p.position()) && p.position().distanceTo(Z9Plek.nodig(Z9Heg.buiten(1))) < 0.5, "not in before Geeuw asks");
        for (int k = 3; k >= 1; k--) {
            p.snapTo(Z9Plek.nodig(Z9Heg.binnen(k)));
            h.assertTrue(Z9Heg.kietel(p, p.position()), "back " + k);
            h.assertTrue(p.position().distanceTo(Z9Plek.nodig(Z9Heg.buiten(k))) < 0.5, "out through wall " + k + ": " + p.position());
        }
        p.snapTo(Z9Plek.nodig("z9_02_uitgang"));
        h.assertTrue(Z9Heg.kietel(p, p.position()) && p.position().distanceTo(Z9Plek.nodig(Z9Heg.buiten(1))) < 0.5, "from the courtyard straight out");
        klaar(h, p);
    }

    // ---- talking games -------------------------------------------------------------------------------------------------------------------------------

    /** Soup: the right answer three times; three times wrong and Oma helps: it always ends. */
    @GuhTest(template = "empty", batch = BATCH)
    public static void soep(GameTestHelper h) {
        ServerPlayer p = speler(h);
        try (Oor oor = new Oor(p)) {
            h.assertTrue(Z9Keuken.soep(p) && Z9Vraag.open(p), "asks");
            for (int i = 0; i < Z9Keuken.RONDES; i++) {
                Z9Vraag.antwoord(p, Z9Keuken.KLACHTEN[Z9Keuken.klacht(i)]);
            }
            h.assertTrue(oor.keer("z9:soep") == 1 && oor.keer("z9spel:soep:gespeeld") == 1, "cooked: " + oor.gehoord);
            Z9Keuken.soep(p);
            int n = 0;
            while (Z9Vraag.open(p) && n++ < 30) {
                int goed = 0;
                for (int i = 0; i < Z9Keuken.RONDES; i++) {
                    goed |= 1 << Z9Keuken.KLACHTEN[Z9Keuken.klacht(i)];
                }
                int fout = 0;
                while ((goed >> fout & 1) != 0) {
                    fout++;
                }
                Z9Vraag.antwoord(p, fout);
            }
            h.assertTrue(n == 9 && oor.keer("z9:soep") == 2, "always wrong also ends: " + n);
            Z9Vraag.antwoord(p, -1);
        }
        klaar(h, p);
    }

    /** Guessing: the right name does not count, a wrong one does, once a day, and it comes on the wall. */
    @GuhTest(template = "empty", batch = BATCH)
    public static void raad(GameTestHelper h) {
        ServerPlayer p = speler(h);
        try (Oor oor = new Oor(p)) {
            int goed = (int) Math.floorMod(Z9Dag.dag(), 4L);
            Z9Praatjes.raad(p);
            Z9Vraag.antwoord(p, goed);
            h.assertTrue(oor.gehoord.isEmpty() && !Z9Dag.vandaagGedaan(p, "raad"), "the right name: again");
            Z9Praatjes.raad(p);
            Z9Vraag.antwoord(p, (goed + 1) % 4);
            h.assertTrue(oor.keer("z9spel:raad:gespeeld") == 1 && Z9Praatjes.muurNamen(p).size() == 1, "a wrong one");
            Z9Praatjes.raad(p);
            h.assertTrue(!Z9Vraag.open(p), "tomorrow again");
            Z9Dag.verschuif++;
            Z9Praatjes.raad(p);
            h.assertTrue(Z9Vraag.open(p), "a new day");
            Z9Praatjes.muur(p);
        }
        klaar(h, p);
    }

    /** The basket: plain food only, once a day, from somebody else. */
    @GuhTest(template = "empty", batch = BATCH)
    public static void geefmand(GameTestHelper h) {
        ServerPlayer p = speler(h);
        Z9SpelData d = Z9SpelData.get(h.getLevel().getServer());
        d.wis();
        h.assertTrue(!Z9Keuken.mand(p, new ItemStack(Items.DIAMOND)), "no diamonds");
        ItemStack vreemd = new ItemStack(Items.APPLE);
        vreemd.set(DataComponents.CUSTOM_NAME, Component.literal("x"));
        h.assertTrue(!Z9Keuken.mand(p, vreemd), "nothing with data");
        d.leg("iemand", "minecraft:bread");
        ItemStack st = new ItemStack(Items.APPLE, 3);
        h.assertTrue(Z9Keuken.mand(p, st) && st.getCount() == 2, "an apple goes in");
        h.assertTrue(p.getInventory().countItem(Items.BREAD) == 1, "bread comes out");
        h.assertTrue(d.mand().size() == 1 && d.mand().get(0).endsWith("minecraft:apple"), "the apple lies there: " + d.mand());
        h.assertTrue(!Z9Keuken.mand(p, st) && st.getCount() == 2, "once a day");
        Z9Dag.verschuif++;
        h.assertTrue(Z9Keuken.mand(p, st) && p.getInventory().countItem(Items.COOKIE) == 1 && p.getInventory().countItem(Items.APPLE) == 0, "never your own apple back");
        for (int i = 0; i < 100; i++) {
            d.leg("iemand", "minecraft:bread");
        }
        h.assertTrue(d.mand().size() == Z9SpelData.MAND, "it is never overfull");
        d.wis();
        klaar(h, p);
    }

    // ---- effects -------------------------------------------------------------------------------------------------------------------------------------

    /** Small, frog jump, wings, costume: off again after every stop reason, and nothing is left. */
    @GuhTest(template = "empty", batch = BATCH)
    public static void effecten(GameTestHelper h) {
        ServerPlayer p = speler(h);
        Vec3 o = h.absoluteVec(new Vec3(2.5, 2, 2.5));
        Z9Plek.test("z9_11_landing", o);
        Z9Plek.test("z9_11_kamer", o.add(10, 0, 0));
        p.snapTo(o);
        double spring = p.getAttributeValue(Attributes.JUMP_STRENGTH), maat = p.getAttributeValue(Attributes.SCALE);
        for (Z9Stop r : Z9Stop.values()) {
            h.assertTrue(Z9Alice.drink(p), "drinks (" + r + ")");
            h.assertTrue(Math.abs(p.getAttributeValue(Attributes.SCALE) - maat * (1 + Z9Alice.KLEIN)) < 1e-6, "small");
            Z9Kikker.sprong(p);
            h.assertTrue(p.getAttributeValue(Attributes.JUMP_STRENGTH) > spring + 0.2, "jumps");
            Z9Lelijk.vleugels(p);
            h.assertTrue(Z9Effect.heeft(p, "zwaan"), "wings");
            h.assertTrue(Z9Kast.draag(p, 6) && Z9Effect.heeft(p, "pak") && !Z9Effect.heeft(p, "zwaan"), "a costume instead of the wings");
            Z9Taak.stopAlles(p, r);
            h.assertTrue(Math.abs(p.getAttributeValue(Attributes.SCALE) - maat) < 1e-6 && Math.abs(p.getAttributeValue(Attributes.JUMP_STRENGTH) - spring) < 1e-6, "normal after " + r);
            for (String e : List.of("klein", "kikker", "zwaan", "pak")) {
                h.assertTrue(!Z9Effect.heeft(p, e), e + " is off after " + r);
            }
        }
        // leaving the place ends it (and the jump is only for round the well: this test is not there)
        Z9Alice.drink(p);
        Z9Kikker.sprong(p);
        p.snapTo(o.add(0, 60, 0));
        Z9Effect.tickVan(p);
        h.assertTrue(!Z9Effect.heeft(p, "klein") && !Z9Effect.heeft(p, "kikker"), "walked out of the place");
        // the same bottle again
        p.snapTo(o);
        Z9Alice.drink(p);
        h.assertTrue(Z9Alice.drink(p) && !Z9Effect.heeft(p, "klein"), "normal by drinking again");
        // no room to grow: it waits
        Z9Alice.drink(p);
        BlockPos boven = BlockPos.containing(o).above();
        h.getLevel().setBlock(boven, Blocks.STONE.defaultBlockState(), 2);
        h.assertTrue(!Z9Alice.drink(p) && Z9Effect.heeft(p, "klein"), "no room: stays small");
        h.getLevel().setBlock(boven, Blocks.AIR.defaultBlockState(), 2);
        h.assertTrue(Z9Alice.drink(p), "room again");
        // costumes only from looks that exist
        Z9Kast.PAKKEN.forEach(k -> k.dingen().forEach(l -> h.assertTrue(l.equals(List.of("leen:" + l.get(0).replace("leen:", ""))) || l.stream().anyMatch(id -> nl.juiced.guhs.feature.vadsrijk.kleding.Cosmetica.van(id) != null),
                k.naam() + ": nothing of " + l + " exists")));
        klaar(h, p);
    }

    /** The key only for who is small, five pushes, one meld; the shaft catches a fall. */
    @GuhTest(template = "empty", batch = BATCH, timeoutTicks = 400)
    public static void alice(GameTestHelper h) {
        ServerPlayer p = speler(h);
        Vec3 o = h.absoluteVec(new Vec3(2.5, 2, 2.5));
        Z9Plek.test("z9_11_landing", o);
        Z9Plek.test("z9_11_kamer", o.add(4, 0, 0));
        Z9Plek.test("z9_11_sleutel", o.add(0, 8, 0));
        p.snapTo(o);
        h.assertTrue(!Z9Alice.duw(p), "too big");
        Z9Alice.drink(p);
        Oor oor = new Oor(p);
        for (int i = 0; i < Z9Alice.DUWEN; i++) {
            Z9Dag.data(p).remove("duw_tot");
            h.assertTrue(Z9Alice.duw(p), "push " + i);
            h.assertTrue(!Z9Alice.duw(p), "not twice in one tick");
        }
        oor.close();
        h.assertTrue(oor.keer("z9:klein") == 1, "one meld: " + oor.gehoord);
        p.snapTo(o.add(0, 20, 0));
        p.fallDistance = 30;
        p.setOnGround(false);
        h.assertTrue(Z9Alice.schacht(p) && p.hasEffect(net.minecraft.world.effect.MobEffects.SLOW_FALLING) && p.fallDistance == 0 && Z9Taak.valtZacht(p), "falls slowly");
        p.snapTo(o.add(12, 20, 0));
        h.assertTrue(!Z9Alice.schacht(p), "not beside the shaft");
        klaar(h, p);
    }

    /** The tea party: always the next chair on your side; good = the sparkling chair; the calls that only sound like it = stay. */
    @GuhTest(template = "empty", batch = BATCH)
    public static void thee(GameTestHelper h) {
        for (int k = 1; k <= Z9Alice.STOELEN; k++) {
            int n = Z9Alice.Thee.volgende(k);
            h.assertTrue(n >= 1 && n <= Z9Alice.STOELEN && n != k && (n - k) % 2 == 0, "chair after " + k + ": " + n);
            h.assertTrue(Z9Plek.nodig("z9_11_stoel_" + k).distanceTo(Z9Plek.nodig("z9_11_stoel_" + n)) < 3, "near");
        }
        ServerPlayer p = speler(h);
        Vec3 o = h.absoluteVec(new Vec3(2.5, 2, 2.5));
        Z9Plek.test("z9_theetafel", o);
        for (int k = 1; k <= Z9Alice.STOELEN; k++) {
            Z9Plek.test("z9_11_stoel_" + k, o.add(k * 0.7 - 6, 0, k % 2 * 4));
        }
        p.snapTo(Z9Plek.nodig("z9_11_stoel_3"));
        try (Oor oor = new Oor(p)) {
            h.assertTrue(Z9Alice.thee(p), "starts");
            Z9Alice.Thee t = (Z9Alice.Thee) Z9Taak.van(p);
            h.assertTrue(t.stoel == 3, "the nearest chair: " + t.stoel);
            int n = 0;
            while (Z9Taak.van(p) == t && n++ < 2000) {
                int doel = t.wat == 0 ? Z9Alice.Thee.volgende(t.stoel) : t.stoel;
                p.snapTo(Z9Plek.nodig("z9_11_stoel_" + doel));
                Z9Taak.stapVan(p, t);
            }
            h.assertTrue(t.goed == Z9Alice.RONDES && oor.keer("z9:opschuiven") == 1, "all good: " + t.goed + " in " + n);
            // one that never moves from a wrong spot: ends too, no meld
            Z9Alice.thee(p);
            t = (Z9Alice.Thee) Z9Taak.van(p);
            n = 0;
            while (Z9Taak.van(p) == t && n++ < 3000) {
                if (t.wat < 0) {
                    p.snapTo(Z9Plek.nodig("z9_11_stoel_" + t.stoel));
                } else {
                    p.snapTo(o.add(0, 0, -5));
                }
                Z9Taak.stapVan(p, t);
            }
            h.assertTrue(t.goed == 0 && oor.keer("z9:opschuiven") == 1 && !Z9Taak.bezig(p), "tea over you");
        }
        klaar(h, p);
    }

    /** Left boots: counter-clockwise through all spots; the pull turns to the left; the flag goes off at every stop. */
    @GuhTest(template = "empty", batch = BATCH)
    public static void linksom(GameTestHelper h) {
        Vec3 zuid = Z9Linksom.punt(0), oost = Z9Linksom.punt(2), noord = Z9Linksom.punt(4);
        h.assertTrue(zuid.distanceTo(Z9Plek.nodig("z9_12_testrondje")) < 0.1, "starts at the south");
        h.assertTrue(oost.x > zuid.x + 6 && noord.z < zuid.z - 14, "then east, then north: counter-clockwise");
        ServerPlayer p = speler(h);
        Vec3 o = h.absoluteVec(new Vec3(2.5, 2, 2.5));
        Z9Plek.test("z9_12_testrondje", o);
        p.snapTo(o);
        try (Oor oor = new Oor(p)) {
            h.assertTrue(Z9Linksom.start(p), "starts");
            for (int i = 1; i <= Z9Linksom.PUNTEN; i++) {
                p.snapTo(Z9Linksom.punt(i % Z9Linksom.PUNTEN));
                Z9Taak.stapVan(p, Z9Taak.van(p));
            }
            h.assertTrue(!Z9Taak.bezig(p) && oor.keer("z9:linksom") == 1 && oor.keer("z9spel:linksom:gespeeld") == 1, "round: " + oor.gehoord);
            // the other way round does not count
            p.snapTo(o);
            Z9Linksom.start(p);
            for (int i = Z9Linksom.PUNTEN - 1; i >= 2; i--) {
                p.snapTo(Z9Linksom.punt(i));
                Z9Taak.stapVan(p, Z9Taak.van(p));
            }
            h.assertTrue(((Z9Linksom.Ronde) Z9Taak.van(p)).volgende == 1, "clockwise is nothing");
            for (int i = 0; i < Z9Linksom.TIJD && Z9Taak.van(p) != null; i++) {
                Z9Taak.stapVan(p, Z9Taak.van(p));
            }
            h.assertTrue(!Z9Taak.bezig(p) && oor.keer("z9:linksom") == 1, "the minute is over");
        }
        klaar(h, p);
    }

    /** Vang de Bal: three balls in reach, the giggling one counts, everything is gone afterwards. */
    @GuhTest(template = "empty", batch = BATCH)
    public static void vangDeBal(GameTestHelper h) {
        for (Vec3 v : Z9Kikker.banen(Vec3.ZERO, 270)) {
            h.assertTrue(v.length() < 2.8 && v.x > 1, "in reach, to the east: " + v);
        }
        ServerPlayer p = speler(h);
        Vec3 o = h.absoluteVec(new Vec3(2.5, 2, 2.5));
        Z9Plek.test("z9_08_vangplek", o);
        p.snapTo(o);
        try (Oor oor = new Oor(p)) {
            h.assertTrue(Z9Kikker.vang(p), "starts");
            Z9Kikker.Vang t = (Z9Kikker.Vang) Z9Taak.van(p);
            int n = 0;
            while (Z9Taak.van(p) == t && n++ < 2000) {
                Z9Taak.stapVan(p, t);
                if (t.goedeBal() != null) {
                    h.assertTrue(t.ballen().size() == 3, "three balls");
                    t.goedeBal().opKlik.accept(p, t.goedeBal());
                }
            }
            h.assertTrue(t.goed == Z9Kikker.RONDES && oor.keer("z9:ballen") == 1 && oor.keer("z9spel:vangdebal:gespeeld") == 1, "all five: " + oor.gehoord);
            Z9Kikker.vang(p);
            t = (Z9Kikker.Vang) Z9Taak.van(p);
            n = 0;
            while (t.goedeBal() == null && n++ < 100) {
                Z9Taak.stapVan(p, t);
            }
            List<Z9Ding> b = List.copyOf(t.ballen());
            Z9Taak.stopAlles(p, Z9Stop.FLAUW);
            h.assertTrue(b.size() == 3 && b.stream().allMatch(net.minecraft.world.entity.Entity::isRemoved), "no balls left");
        }
        klaar(h, p);
    }

    /** The beds: jumpable gaps on the real spots; staying on one sinks it and it comes back; gone when nobody is near. */
    @GuhTest(template = "empty", batch = BATCH)
    public static void bedjes(GameTestHelper h) {
        List<Vec3> l = Z9Bedjes.plekken();
        h.assertTrue(l.size() == 13, "seven beds, six cushions");
        for (int i = 1; i < l.size(); i++) {
            double gat = Math.max(Math.abs(l.get(i).x - l.get(i - 1).x), Math.abs(l.get(i).z - l.get(i - 1).z)) - 1.2 - 0.75;
            h.assertTrue(gat < 2.6, "gap " + i + ": " + gat);
        }
        ServerPlayer p = speler(h);
        Vec3 o = h.absoluteVec(new Vec3(2.5, 2, 2.5));
        Z9Bedjes.weg();
        for (int k = 1; k <= Z9Bedjes.BEDDEN; k++) {
            Z9Plek.test("anker_z9_07_bed_" + k, o.add(0, 0, (k - 1) * 6));
        }
        Z9Bedjes.tick(h.getLevel(), List.of(p));
        List<Z9Ding> d = Z9Bedjes.dingen();
        h.assertTrue(d.size() == 13 && d.get(0).soort().vast() && d.get(0).canBeCollidedWith(p), "they are there and you can stand on them: " + d.size());
        double hoog = d.get(0).getY();
        try (Oor oor = new Oor(p)) {
            for (int i = 0; i < Z9Bedjes.ZAK + 12; i++) {
                AABB b = d.get(0).getBoundingBox();
                p.snapTo(b.getCenter().x, b.maxY, b.getCenter().z);
                Z9Bedjes.tick(h.getLevel(), List.of(p));
            }
            h.assertTrue(d.get(0).getY() < hoog - 0.7, "it sinks: " + d.get(0).getY() + " / " + hoog);
            p.snapTo(o.add(20, 0, 0));
            for (int i = 0; i < 100; i++) {
                Z9Bedjes.tick(h.getLevel(), List.of(p));
            }
            h.assertTrue(Math.abs(d.get(0).getY() - hoog) < 0.15, "it comes up again");
            for (int i : new int[] {0, 12}) {
                AABB b = d.get(i).getBoundingBox();
                p.snapTo(b.getCenter().x, b.maxY, b.getCenter().z);
                Z9Bedjes.tick(h.getLevel(), List.of(p));
            }
            h.assertTrue(oor.keer("z9spel:bedjes:gespeeld") == 1, "from the first to the last counts once");
        }
        Z9Bedjes.tick(h.getLevel(), List.of());
        h.assertTrue(Z9Bedjes.dingen().isEmpty() && d.get(0).isRemoved(), "nobody there: gone");
        klaar(h, p);
    }

    /** Three times wrong = help, and then the count starts again. */
    @GuhTest(template = "empty", batch = BATCH)
    public static void drieKeerMis(GameTestHelper h) {
        ServerPlayer p = speler(h);
        h.assertTrue(!Z9Dag.mislukt(p, "x") && !Z9Dag.mislukt(p, "x") && Z9Dag.mislukt(p, "x"), "the third time");
        h.assertTrue(!Z9Dag.mislukt(p, "x"), "again from one");
        Z9Dag.gelukt(p, "x");
        h.assertTrue(!Z9Dag.mislukt(p, "x") && !Z9Dag.mislukt(p, "x"), "a win clears it");
        h.assertTrue(Z9Dag.record(p, "t", 100, true) && !Z9Dag.record(p, "t", 120, true) && Z9Dag.record(p, "t", 90, true) && Z9Dag.best(p, "t") == 90, "a time");
        klaar(h, p);
    }
}
