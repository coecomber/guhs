package nl.juiced.guhs.feature.vadsrijk.zone10.spelen;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import nl.juiced.guhs.feature.vadsrijk.npc.NpcApi;
import nl.juiced.guhs.feature.vadsrijk.npc.QuestMotor;
import nl.juiced.guhs.feature.vadsrijk.npc.Questlog;
import nl.juiced.guhs.feature.vadsrijk.zone10.Z10Ids;
import nl.juiced.guhs.feature.vadsrijk.zone10.spelen.echo.Echospel;
import nl.juiced.guhs.feature.vadsrijk.zone10.spelen.koek.KoekjesBak;
import nl.juiced.guhs.feature.vadsrijk.zone10.spelen.koek.Koekjespers;
import nl.juiced.guhs.feature.vadsrijk.zone10.spelen.kristal.Kristalstemmen;
import nl.juiced.guhs.feature.vadsrijk.zone10.spelen.lorrie.LorrieRit;
import nl.juiced.guhs.feature.vadsrijk.zone10.spelen.lorrie.Lorriebaan;
import nl.juiced.guhs.feature.vadsrijk.zone10.spelen.lorrie.Lorrierace;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.Deelnemer;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.Potje;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.Spelinvoer;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.Stopreden;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.Z8SpelKern;
import nl.juiced.guhs.gametest.GuhMockPlayer;
import nl.juiced.guhs.gametest.GuhTest;

/**
 * Zone 10, slice spelen: the four games on zone 8's core. Per game: start, play to a score, stars, the reward once, leave half-way; the
 * Lorrierace robot rides every route of the real track. Run: {@code runGameTestServer -Pgt=Z10Spelen,Z10Contract}.
 */
public class Z10SpelenGameTests {
    private static final String B = "zone10_spelen";

    private static ServerPlayer speler(GameTestHelper h) {
        ServerPlayer p = GuhMockPlayer.of(h);
        p.setGameMode(GameType.SURVIVAL);
        p.getInventory().clearContent();
        Questlog.wisAlles(p);
        Z10SpelData.wis(p);
        Z10Spelen.allesOpen = true;
        Z10Spelen.snel = true;
        p.snapTo(h.absoluteVec(new Vec3(2.5, 2, 2.5)));
        return p;
    }

    private static void klaar(GameTestHelper h, ServerPlayer p) {
        Z8SpelKern.stop(p, Stopreden.ZELF);
        Spelinvoer.test(p, null);
        p.discard();
        opruim();
        h.succeed();
    }

    private static void opruim() {
        Z10SpelPlek.testWeg();
        Lorriebaan.TEST = null;
        Z10Spelen.allesOpen = false;
        Z10Spelen.snel = false;
        Z10Spelen.wisInschrijvingen();
    }

    private static List<String> luister(ServerPlayer p, NpcApi.MeldHaak[] haak) {
        List<String> l = new ArrayList<>();
        haak[0] = (x, s, w) -> {
            if (x == p) {
                l.add(s + ":" + w);
            }
        };
        NpcApi.MELD.add(haak[0]);
        return l;
    }

    private static long keer(List<String> l, String s) {
        return l.stream().filter(s::equals).count();
    }

    private static int tel(ServerPlayer p, Item i) {
        return p.getInventory().countItem(i);
    }

    /** A fake mount action of slice rijden: what it was asked. */
    private static List<String> rijdier(BiConsumer<ServerPlayer, String>[] oud) {
        List<String> l = new ArrayList<>();
        oud[0] = QuestMotor.ACTIES.get(Z10Ids.ACTIE_RIJDIER);
        QuestMotor.ACTIES.put(Z10Ids.ACTIE_RIJDIER, (x, a) -> l.add(a));
        return l;
    }

    private static void rijdierTerug(BiConsumer<ServerPlayer, String>[] oud) {
        if (oud[0] == null) {
            QuestMotor.ACTIES.remove(Z10Ids.ACTIE_RIJDIER);
        } else {
            QuestMotor.ACTIES.put(Z10Ids.ACTIE_RIJDIER, oud[0]);
        }
    }

    // ---- the track (no world) ------------------------------------------------------------------------------------------------------

    /** The real track: the robot rides every one of the 2^3 routes down without a slip; the short ways are faster; the stars go down in time. */
    @GuhTest(template = "empty", batch = B)
    public static void lorriebaan(GameTestHelper h) {
        Lorriebaan.TEST = null;
        Lorriebaan b = Lorriebaan.nu();
        h.assertTrue(b.wissels.size() == 3, "three switches: " + b.wissels.size());
        h.assertTrue(b.spoor.lengte > 380 && b.spoor.lengte < 520, "about 450 blocks: " + b.spoor.lengte);
        h.assertTrue(b.spoor.midden(0).y > b.spoor.midden(b.spoor.lengte).y + 50, "downhill to De Put");
        int veilig = -1, kort = -1;
        for (boolean[] plan : b.plannen()) {
            int[] slip = new int[1];
            int t = LorrieRit.rijUit(b, plan, 20 * 600, slip);
            h.assertTrue(t > 0 && slip[0] == 0, Arrays.toString(plan) + ": " + t + " ticks, " + slip[0] + " slips");
            boolean alle = true, geen = true;
            for (boolean x : plan) {
                alle &= x;
                geen &= !x;
            }
            veilig = geen ? t : veilig;
            kort = alle ? t : kort;
        }
        h.assertTrue(kort < veilig * 0.95, "the short ways are faster: " + kort + " / " + veilig);
        int[] g = b.grenzen();
        h.assertTrue(g[0] > g[1] && g[1] > g[2] && g[2] > 0 && kort <= g[2] && veilig <= g[1], "stars: " + Arrays.toString(g));
        for (Lorriebaan.Wissel w : b.wissels) {
            h.assertTrue(w.kort().lengte < w.tot() - w.van(), "switch " + w.nr() + ": the chord is shorter");
            h.assertTrue(w.gat1() - w.gat0() == Lorriebaan.GAT && w.gat0() > 5, "switch " + w.nr() + ": a gap in the middle");
        }
        // no hop over a gap: you fall in, two seconds of dust, then you stand on that switch and still get down
        LorrieRit.Stand st = new LorrieRit.Stand();
        boolean[] alle = {true, true, true};
        boolean viel = false;
        for (int t = 0; t < 20 * 600 && !st.finish; t++) {
            LorrieRit.Invoer in = LorrieRit.bot(b, st, alle);
            LorrieRit.stap(b, st, new LorrieRit.Invoer(in.rem(), in.zij(), false));
            if ((st.gebeurd & LorrieRit.GAT) != 0) {
                viel = true;
            }
            if ((st.gebeurd & LorrieRit.TERUG) != 0) {
                double s = st.s;
                h.assertTrue(st.stuk == -1 && b.wissels.stream().anyMatch(w -> Math.abs(w.van() - s) < 1e-6), "back on a switch: " + s);
            }
        }
        h.assertTrue(viel && st.finish, "fell in a gap and still got down");
        // never braking: off the rails in a bend, never anywhere but on the line
        st = new LorrieRit.Stand();
        for (int t = 0; t < 20 * 300 && st.ontspoord == 0 && !st.finish; t++) {
            LorrieRit.stap(b, st, LorrieRit.Invoer.NIETS);
        }
        h.assertTrue(st.ontspoord > 0, "a bend without braking throws you off");
        h.succeed();
    }

    // ---- De Lorrierace ------------------------------------------------------------------------------------------------------------------

    /** A short track by the test: 30 blocks down with one switch (a chord with a gap). */
    private static Lorriebaan testbaan(Vec3 o) {
        List<Vec3> spine = new ArrayList<>();
        for (int i = 0; i <= 15; i++) {
            spine.add(o.add(i * 2, -i * 0.2, 8 * Math.sin(i / 15.0 * Math.PI)));   // (a wide bow: the chord is really shorter)
        }
        List<Vec3> kort = new ArrayList<>();
        for (int i = 0; i <= 8; i++) {
            Vec3 a = spine.get(3), c = spine.get(12);
            kort.add(a.lerp(c, i / 8.0).add(0, 0, 2.5 * Math.sin(i / 8.0 * Math.PI)));
        }
        return Lorriebaan.test(spine, List.of(kort));
    }

    private static Input input(LorrieRit.Invoer in) {
        return new Input(false, in.rem(), in.zij() < 0, in.zij() > 0, in.spring(), false, false);
    }

    /** Race to the bottom on the robot's keys: time, three stars, the melds, the B mount once; back on the tower, no lorrie left. */
    @GuhTest(template = "empty", batch = B)
    public static void lorrierace(GameTestHelper h) {
        BiConsumer<ServerPlayer, String>[] oud = new BiConsumer[1];
        List<String> rij = rijdier(oud);
        ServerPlayer p = speler(h);
        Vec3 o = h.absoluteVec(new Vec3(2.5, 4, 2.5));
        Lorriebaan.TEST = testbaan(o);
        Z10SpelPlek.test("zone10_lorrietoren", o.add(0, 0, -2));
        NpcApi.MeldHaak[] haak = new NpcApi.MeldHaak[1];
        List<String> l = luister(p, haak);
        boolean[] alle = {true};
        for (int keer = 1; keer <= 2; keer++) {
            h.assertTrue(Z10Spelen.start(p, "lorrierace", false), "starts " + keer);
            Potje w = Z8SpelKern.potje(p);
            h.assertTrue(w instanceof Lorrierace, "a Lorrierace on the core");
            Lorrierace race = (Lorrierace) w;
            w.meteen();
            Deelnemer d = w.deelnemer(p);
            h.assertTrue(race.lorrie(d) != null && p.getVehicle() == race.lorrie(d), "in the lorrie");
            for (int n = 0; Z8SpelKern.bezig(p) && n < 3000; n++) {
                Spelinvoer.test(p, input(LorrieRit.bot(race.baan, race.rijder(d).st, alle)));
                w.stapVoorTest();
            }
            h.assertTrue(!Z8SpelKern.bezig(p) && !p.isPassenger(), "done, out of the lorrie");
            h.assertTrue(d.score > 0 && Z10SpelData.sterren(p, "lorrierace") == 3, "three stars: " + d.score + " " + Arrays.toString(race.baan.grenzen()));
            h.assertTrue(p.position().distanceTo(o.add(0, 0, -2)) < 1.5, "back on the tower: " + p.position());
            w.stapVoorTest();
            h.assertTrue(w.dingen() == 0, "no lorrie left");
        }
        h.assertTrue(keer(l, "zone10spel:lorrierace:gespeeld") == 2 && keer(l, "zone10spel:lorrierace:ster") == 2, "melds: " + l);
        h.assertTrue(rij.equals(List.of("stoomlorre")) && Questlog.vlag(p, Z10Beloning.vlag("lorrierace")), "the B mount once: " + rij);
        h.assertTrue(Z10SpelData.geest(p).length >= 6 && Z10SpelData.best(p, "lorrierace") > 0, "a ghost and a best time");
        // leave half-way: the lorrie goes, you stand on the tower
        h.assertTrue(Z10Spelen.start(p, "lorrierace", false), "starts again");
        Potje w = Z8SpelKern.potje(p);
        w.meteen();
        for (int n = 0; n < 30; n++) {
            Spelinvoer.test(p, input(LorrieRit.Invoer.NIETS));
            w.stapVoorTest();
        }
        Z8SpelKern.stop(p, Stopreden.ZELF);
        h.assertTrue(!Z8SpelKern.bezig(p) && !p.isPassenger() && p.position().distanceTo(o.add(0, 0, -2)) < 1.5, "half-way: on the tower");
        w.stapVoorTest();
        h.assertTrue(w.dingen() == 0, "half-way: no lorrie left");
        // six racers: three lanes, two rows; the second row's clock starts at the line, everybody gets down
        List<ServerPlayer> zes = new ArrayList<>(List.of(p));
        for (int i = 1; i < 6; i++) {
            ServerPlayer x = GuhMockPlayer.of(h);
            x.setGameMode(GameType.SURVIVAL);
            x.snapTo(o);
            zes.add(x);
        }
        h.assertTrue(Lorrierace.soort().max() == 6, "six racers");
        Lorrierace race = (Lorrierace) Z10Spelen.begin(Lorrierace.soort(), h.getLevel(), zes, false);
        h.assertTrue(race != null && race.actief().size() == 6, "six in the race");
        race.meteen();
        List<Deelnemer> ds = race.deelnemers();
        h.assertTrue(race.lorrie(ds.get(0)).position().distanceTo(race.lorrie(ds.get(3)).position()) > Lorrierace.RIJ - 0.5
                && race.lorrie(ds.get(0)).position().distanceTo(race.lorrie(ds.get(1)).position()) > 1, "two rows, three lanes");
        for (int n = 0; race.actief().size() > 0 && n < 3000; n++) {
            for (Deelnemer x : race.actief()) {
                ServerPlayer sp = race.spelerVan(x);
                if (sp != null) {
                    Spelinvoer.test(sp, input(LorrieRit.bot(race.baan, race.rijder(x).st, alle)));
                }
            }
            race.stapVoorTest();
        }
        int voor = ds.get(0).score, achter = ds.get(3).score;
        h.assertTrue(voor > 0 && achter > 0 && Math.abs(voor - achter) <= 25, "both rows get down, about the same time: " + voor + " / " + achter);
        for (int i = 1; i < 6; i++) {
            Spelinvoer.test(zes.get(i), null);
            zes.get(i).discard();
        }
        NpcApi.MELD.remove(haak[0]);
        rijdierTerug(oud);
        klaar(h, p);
    }

    // ---- Het Echospel ----------------------------------------------------------------------------------------------------------------

    /** Every row struck right up to twelve: score 12, three stars, the Echobelletje once; wrong three times: the echo sleeps, the best row counts. */
    @GuhTest(template = "empty", batch = B)
    public static void echospel(GameTestHelper h) {
        ServerPlayer p = speler(h);
        Z10SpelPlek.test("zone10_echospel", h.absoluteVec(new Vec3(4.5, 2, 4.5)));
        NpcApi.MeldHaak[] haak = new NpcApi.MeldHaak[1];
        List<String> l = luister(p, haak);
        for (int keer = 1; keer <= 2; keer++) {
            h.assertTrue(Z10Spelen.start(p, "echospel", false), "starts");
            Echospel w = (Echospel) Z8SpelKern.potje(p);
            w.meteen();
            Deelnemer d = w.deelnemer(p);
            for (int n = 0; Z8SpelKern.bezig(p) && n < 20000; n++) {
                if (w.naspelen()) {
                    w.sla(d, w.volgende());
                }
                w.stapVoorTest();
            }
            h.assertTrue(d.score == Echospel.LANGST && Z10SpelData.sterren(p, "echospel") == 3, "all twelve: " + d.score);
            w.stapVoorTest();
            h.assertTrue(w.dingen() == 0, "the bells are gone");
        }
        h.assertTrue(tel(p, Z10SpelenRegistry.ECHOBEL.get().asItem()) == 1, "one Echobelletje");
        h.assertTrue(keer(l, "zone10spel:echospel:ster") == 2, "melds: " + l);
        // three wrong: the echo falls asleep; the longest row done counts
        h.assertTrue(Z10Spelen.start(p, "echospel", false), "starts");
        Echospel w = (Echospel) Z8SpelKern.potje(p);
        w.meteen();
        Deelnemer d = w.deelnemer(p);
        int rondes = 0, fouten = 0;
        for (int n = 0; Z8SpelKern.bezig(p) && n < 20000; n++) {
            if (w.naspelen()) {
                if (rondes < 2) {
                    int was = w.lengte();
                    w.sla(d, w.volgende());
                    if (w.lengte() > was) {
                        rondes++;
                    }
                } else {
                    w.sla(d, (w.volgende() + 1) % Echospel.BELLEN);
                    fouten++;
                }
            }
            w.stapVoorTest();
        }
        h.assertTrue(fouten == Echospel.LEVENS && d.score == Echospel.MIN + 1, "asleep after three, best row 4: " + fouten + " " + d.score);
        h.assertTrue(keer(l, "zone10spel:echospel:gespeeld") == 3 && keer(l, "zone10spel:echospel:ster") == 2, "no star for 4: " + l);
        // leave half-way
        h.assertTrue(Z10Spelen.start(p, "echospel", false), "starts");
        w = (Echospel) Z8SpelKern.potje(p);
        w.meteen();
        w.stapVoorTest();
        NeoForge.EVENT_BUS.post(new PlayerEvent.PlayerLoggedOutEvent(p));
        h.assertTrue(!Z8SpelKern.bezig(p), "logged out: done");
        w.stapVoorTest();
        h.assertTrue(w.dingen() == 0, "logged out: no bells");
        NpcApi.MELD.remove(haak[0]);
        klaar(h, p);
    }

    // ---- Kristalstemmen -------------------------------------------------------------------------------------------------------------

    /** Today's tune is the same for everyone; the wheel turns the crystal you look at; seven tuned: a time, stars, the lila glimrups once. */
    @GuhTest(template = "empty", batch = B)
    public static void kristalstemmen(GameTestHelper h) {
        h.assertTrue(Arrays.equals(Kristalstemmen.vandaag(9000), Kristalstemmen.vandaag(9000)) && !Arrays.equals(Kristalstemmen.vandaag(9000), Kristalstemmen.vandaag(9001)),
                "the same today, another tomorrow");
        h.assertTrue(Arrays.stream(Kristalstemmen.vandaag(9000)).allMatch(f -> Math.abs(f) >= 2 && Math.abs(f) <= 7), "every crystal out of tune");
        BiConsumer<ServerPlayer, String>[] oud = new BiConsumer[1];
        List<String> rij = rijdier(oud);
        ServerPlayer p = speler(h);
        Vec3 o = h.absoluteVec(new Vec3(2.5, 2, 2.5));
        for (int i = 0; i < Kristalstemmen.KRISTALLEN; i++) {
            double a = i * Math.PI * 2 / Kristalstemmen.KRISTALLEN;
            Z10SpelPlek.test("zone10_kristal_" + (i + 1), o.add(Math.cos(a) * 12, 0, Math.sin(a) * 12));
        }
        Z10SpelPlek.test("zone10_kristalstemmen", o);
        NpcApi.MeldHaak[] haak = new NpcApi.MeldHaak[1];
        List<String> l = luister(p, haak);
        for (int keer = 1; keer <= 2; keer++) {
            h.assertTrue(Z10Spelen.start(p, "kristalstemmen", false), "starts");
            Kristalstemmen w = (Kristalstemmen) Z8SpelKern.potje(p);
            w.meteen();
            Deelnemer d = w.deelnemer(p);
            if (keer == 1) {   // the wheel: look at crystal 1, one slot on = one step lower
                p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, Kristalstemmen.midden(0));
                h.assertTrue(Kristalstemmen.gekeken(p) == 0, "looking at crystal 1");
                int was = w.fout(0);
                p.getInventory().setSelectedSlot((p.getInventory().getSelectedSlot() + 1) % 9);
                w.stapVoorTest();
                h.assertTrue(w.fout(0) == was - 1, "the wheel turned it down: " + was + " > " + w.fout(0));
            }
            for (int k = 0; k < Kristalstemmen.KRISTALLEN; k++) {
                w.draai(d, k, -w.fout(k));
                for (int n = 0; n < Kristalstemmen.VAST && Z8SpelKern.bezig(p); n++) {
                    w.kijkVoorTest(p, k);
                }
                w.stapVoorTest();
            }
            h.assertTrue(!Z8SpelKern.bezig(p) && d.score > 0 && Z10SpelData.sterren(p, "kristalstemmen") == 3, "all seven, fast: " + d.score);
            w.stapVoorTest();
            h.assertTrue(w.dingen() == 0, "the glow goes");
        }
        h.assertTrue(rij.equals(List.of("lila_glimrups")), "the lila glimrups once: " + rij);
        h.assertTrue(keer(l, "zone10spel:kristalstemmen:ster") == 2, "melds: " + l);
        // not open before the heart (without the dev switch), and leaving half-way
        Z10Spelen.allesOpen = false;
        h.assertTrue(!Z10Spelen.start(p, "kristalstemmen", false) && !Z8SpelKern.bezig(p), "closed before hq06");
        Questlog.zetVlag(p, Z10Ids.VLAG_HART, true);
        h.assertTrue(Z10Spelen.start(p, "kristalstemmen", false), "open after the heart");
        Potje w = Z8SpelKern.potje(p);
        w.meteen();
        w.stapVoorTest();
        Z8SpelKern.stop(p, Stopreden.FLAUW);
        h.assertTrue(!Z8SpelKern.bezig(p), "fainted: done");
        NpcApi.MELD.remove(haak[0]);
        rijdierTerug(oud);
        klaar(h, p);
    }

    // ---- De Koekjespers ---------------------------------------------------------------------------------------------------------------

    /** Every dough pressed on the moment: hearts, three stars, the Koekjesschaal once, trays; the trays in De Vluchthoek: a meld each, one Duimkoekje a day. */
    @GuhTest(template = "empty", batch = B)
    public static void koekjespers(GameTestHelper h) {
        ServerPlayer p = speler(h);
        Vec3 o = h.absoluteVec(new Vec3(8.5, 2, 2.5));
        Z10SpelPlek.test("zone10_koekjespers", o);
        Z10SpelPlek.test("zone10_vluchthoek", o.add(0, 0, 40));
        NpcApi.MeldHaak[] haak = new NpcApi.MeldHaak[1];
        List<String> l = luister(p, haak);
        int bakken = 0;
        for (int keer = 1; keer <= 2; keer++) {
            h.assertTrue(Z10Spelen.start(p, "koekjespers", false), "starts");
            Koekjespers w = (Koekjespers) Z8SpelKern.potje(p);
            w.meteen();
            Deelnemer d = w.deelnemer(p);
            for (int n = 0; Z8SpelKern.bezig(p) && n < 3000; n++) {
                if (Math.abs(w.moment(d)) <= 0.5) {
                    h.assertTrue(w.druk(d, p, 0) == Koekjespers.Soort.HART, "on the moment: a heart");
                }
                w.stapVoorTest();
            }
            h.assertTrue(d.score >= 20 && Z10SpelData.sterren(p, "koekjespers") == 3, "hearts: " + d.score);
            bakken += Koekjespers.bakken(d.score);
            w.stapVoorTest();
            h.assertTrue(w.dingen() == 0, "no dough left");
        }
        h.assertTrue(tel(p, Z10SpelenRegistry.KOEKJESSCHAAL.get().asItem()) == 1, "one Koekjesschaal");
        h.assertTrue(tel(p, Z10SpelenRegistry.KOEKJESBAK.get()) == bakken && bakken >= 2, "trays: " + bakken);
        h.assertTrue(!KoekjesBak.geef(p), "not here");
        p.snapTo(o.add(0, 0, 40));
        h.assertTrue(KoekjesBak.geef(p) && KoekjesBak.geef(p), "two trays to De Vluchthoek");
        h.assertTrue(keer(l, "zone10:koekjes") == 2 && tel(p, Z10SpelenRegistry.DUIMKOEKJE.get().asItem()) == 1, "two melds, one Duimkoekje: " + l);
        // too early, too late
        p.snapTo(o);
        h.assertTrue(Z10Spelen.start(p, "koekjespers", false), "starts");
        Koekjespers w = (Koekjespers) Z8SpelKern.potje(p);
        w.meteen();
        Deelnemer d = w.deelnemer(p);
        Koekjespers.Soort vroeg = null, laat = null;
        for (int n = 0; n < 600 && (vroeg == null || laat == null); n++) {
            double m = w.moment(d);
            if (vroeg == null && Math.abs(m - 5) <= 0.5) {
                vroeg = w.druk(d, p, 0);
            } else if (vroeg != null && laat == null && Math.abs(m + 5) <= 0.5) {
                laat = w.druk(d, p, 0);
            }
            w.stapVoorTest();
        }
        h.assertTrue(vroeg == Koekjespers.Soort.PANNENKOEK && laat == Koekjespers.Soort.DUIM, "early a pancake, late a thumb: " + vroeg + " " + laat);
        Z8SpelKern.stop(p, Stopreden.DIMENSIE);
        h.assertTrue(!Z8SpelKern.bezig(p), "left half-way");
        w.stapVoorTest();
        h.assertTrue(w.dingen() == 0, "half-way: nothing left");
        NpcApi.MELD.remove(haak[0]);
        klaar(h, p);
    }

    // ---- all of them ----------------------------------------------------------------------------------------------------------------

    /** Whatever ends it (log-out, faint, dimension, walking off, the player): no game, no prop, not in a lorrie. Unknown games never start. */
    @GuhTest(template = "empty", batch = B)
    public static void opruimen(GameTestHelper h) {
        record Reden(String naam, Consumer<ServerPlayer> doe) {
        }
        List<Reden> redenen = List.of(new Reden("log-out", x -> NeoForge.EVENT_BUS.post(new PlayerEvent.PlayerLoggedOutEvent(x))),
                new Reden("faint", x -> Z8SpelKern.stop(x, Stopreden.FLAUW)), new Reden("dimension", x -> Z8SpelKern.stop(x, Stopreden.DIMENSIE)),
                new Reden("zelf", x -> Z8SpelKern.stop(x, Stopreden.ZELF)));
        Vec3 o = h.absoluteVec(new Vec3(2.5, 2, 2.5));
        for (String spel : Z10Ids.SPELEN) {
            for (Reden r : redenen) {
                ServerPlayer p = speler(h);
                Lorriebaan.TEST = testbaan(o.add(0, 2, 0));
                Z10SpelPlek.test("zone10_lorrietoren", o);
                Z10SpelPlek.test("zone10_echospel", o);
                Z10SpelPlek.test("zone10_koekjespers", o);
                for (int i = 1; i <= 7; i++) {
                    Z10SpelPlek.test("zone10_kristal_" + i, o.add(i * 2, 0, 6));
                }
                h.assertTrue(Z10Spelen.start(p, spel, true), spel + ": starts");
                Potje w = Z8SpelKern.potje(p);
                w.meteen();
                for (int n = 0; n < 5; n++) {
                    w.stapVoorTest();
                }
                h.assertTrue(!Z10Spelen.start(p, spel, false), spel + ": one at a time");
                r.doe().accept(p);
                h.assertTrue(!Z8SpelKern.bezig(p) && Z8SpelKern.potje(p) == null && !p.isPassenger(), spel + " / " + r.naam() + ": cleaned up");
                w.stapVoorTest();
                h.assertTrue(w.dingen() == 0, spel + " / " + r.naam() + ": nothing in the world");
                p.discard();
                opruim();
            }
        }
        ServerPlayer p = speler(h);
        h.assertTrue(!Z10Spelen.start(p, "zeepkist", false) && !Z8SpelKern.bezig(p), "an unknown game never starts");
        BiConsumer<ServerPlayer, String> actie = QuestMotor.ACTIES.get(Z10Ids.ACTIE_SPEL);
        h.assertTrue(actie != null, "the quest action zone10_spel");
        for (String spel : Z10Ids.SPELEN) {
            h.assertTrue(QuestMotor.EXTRA.getOrDefault(Z10Spelen.NPC.get(spel), List.of()).size() >= 3, spel + ": choices at " + Z10Spelen.NPC.get(spel));
        }
        klaar(h, p);
    }

    /** Every text in both languages (the core reads the game names under its own prefix), never a long dash. */
    @GuhTest(template = "empty", batch = B)
    public static void teksten(GameTestHelper h) {
        String[] sleutels = {"uitslag", "uitslag.best", "geenuitslag", "optie.nu", "wacht", "uitnodiging", "doetmee", "wachtop", "alingeschreven", "bak.uitleg",
            "bak.nietHier", "bak.duimkoekje", "lorrie.uitleg", "lorrie.hud.wissel", "echo.uitleg", "echo.hud", "kristal.uitleg", "kristal.hud", "koek.uitleg", "koek.hud",
            "nog.kristalstemmen", "nog.koekjespers"};
        for (String taal : List.of("nl_nl", "en_us")) {
            JsonObject t;
            try (InputStreamReader r = new InputStreamReader(Z10SpelenGameTests.class.getResourceAsStream("/assets/guhs/lang/" + taal + ".json"), StandardCharsets.UTF_8)) {
                t = JsonParser.parseReader(r).getAsJsonObject();
            } catch (java.io.IOException ex) {
                throw new IllegalStateException(ex);
            }
            for (String spel : Z10Ids.SPELEN) {
                for (String k : List.of("vadsrijk.z8spelen.spel." + Z10Potje.VOOR + spel, Z10Potje.K + "hulp." + spel, Z10Potje.K + "drie." + spel,
                        Z10Potje.K + "optie." + spel, Z10Potje.K + "optie.meedoen." + spel, Z10Potje.K + "npc." + spel)) {
                    h.assertTrue(t.has(k), taal + ": " + k);
                }
            }
            for (String k : sleutels) {
                h.assertTrue(t.has(Z10Potje.K + k), taal + ": " + k);
            }
            for (int i = 0; i < KoekjesBak.ZINNEN; i++) {
                h.assertTrue(t.has(Z10Potje.K + "bak.dank." + i), taal + ": bak.dank." + i);
            }
            for (String b : List.of("block.guhs.vr_zone10_spel_echobel", "block.guhs.vr_zone10_spel_koekjesschaal", "block.guhs.vr_zone10_spel_duimkoekje",
                    "item.guhs.vr_zone10_spel_koekjesbak")) {
                h.assertTrue(t.has(b), taal + ": " + b);
            }
            t.entrySet().forEach(e -> {
                if (e.getKey().startsWith(Z10Potje.K)) {
                    String v = e.getValue().getAsString();
                    h.assertTrue(v.indexOf(0x2014) < 0 && v.indexOf(0x2013) < 0, taal + ": a long dash in " + e.getKey());
                }
            });
        }
        h.succeed();
    }
}
