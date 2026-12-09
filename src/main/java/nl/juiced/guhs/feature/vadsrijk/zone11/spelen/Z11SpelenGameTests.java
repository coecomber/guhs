package nl.juiced.guhs.feature.vadsrijk.zone11.spelen;

import java.time.DayOfWeek;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.BiConsumer;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.npc.NpcApi;
import nl.juiced.guhs.feature.vadsrijk.npc.QuestMotor;
import nl.juiced.guhs.feature.vadsrijk.npc.Questlog;
import nl.juiced.guhs.feature.vadsrijk.zone11.Z11Ids;
import nl.juiced.guhs.feature.vadsrijk.zone11.Z11Stand;
import nl.juiced.guhs.feature.vadsrijk.zone11.spelen.geef.Geefronde;
import nl.juiced.guhs.feature.vadsrijk.zone11.spelen.leiding.Leidingnet;
import nl.juiced.guhs.feature.vadsrijk.zone11.spelen.leiding.Leidingpuzzel;
import nl.juiced.guhs.feature.vadsrijk.zone11.spelen.poster.Aanplakborden;
import nl.juiced.guhs.feature.vadsrijk.zone11.spelen.poster.Posterplakken;
import nl.juiced.guhs.feature.vadsrijk.zone11.spelen.stempel.Reglement;
import nl.juiced.guhs.feature.vadsrijk.zone11.spelen.stempel.Reglement.Formulier;
import nl.juiced.guhs.feature.vadsrijk.zone11.spelen.stempel.Reglement.Kleur;
import nl.juiced.guhs.feature.vadsrijk.zone11.spelen.stempel.Reglement.Regel;
import nl.juiced.guhs.feature.vadsrijk.zone11.spelen.stempel.Reglement.Stempel;
import nl.juiced.guhs.feature.vadsrijk.zone11.spelen.stempel.Reglement.Vorm;
import nl.juiced.guhs.feature.vadsrijk.zone11.spelen.stempel.Stempelspel;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.Deelnemer;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.Potje;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.SpelProp;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.Spelinvoer;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.Stopreden;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.Z8SpelKern;
import nl.juiced.guhs.gametest.GuhMockPlayer;
import nl.juiced.guhs.gametest.GuhTest;

/**
 * Zone 11, slice spelen: the four games on zone 8's core. The pipe puzzle and the reglement without a world; per game: start (block, quest
 * action), play to a score, stars, the story melds, the reward once, together; the poster squares per viewer. Run:
 * {@code runGameTestServer -Pgt=Z11Spelen,Z11Contract}.
 */
public class Z11SpelenGameTests {
    private static final String B = "zone11_spelen";

    private static ServerPlayer speler(GameTestHelper h) {
        ServerPlayer p = GuhMockPlayer.of(h);
        p.setGameMode(GameType.SURVIVAL);
        p.getInventory().clearContent();
        Questlog.wisAlles(p);
        Z11SpelData.wis(p);
        Z11Spelen.allesOpen = true;
        Z11Spelen.snel = true;
        Z11SpelPlek.TEST_ALLEEN = true;
        p.snapTo(h.absoluteVec(new Vec3(2.5, 2, 2.5)));
        return p;
    }

    private static void klaar(GameTestHelper h, ServerPlayer... ps) {
        for (ServerPlayer p : ps) {
            Z8SpelKern.stop(p, Stopreden.ZELF);
            Spelinvoer.test(p, null);
            p.discard();
        }
        opruim();
        h.succeed();
    }

    private static void opruim() {
        Z11SpelPlek.testWeg();
        Z11Spelen.allesOpen = false;
        Z11Spelen.snel = false;
        Z11Spelen.wisInschrijvingen();
        Z11Spelen.PANEEL.clear();
        Stempelspel.TEST_DAG = null;
        Posterplakken.TEST_STIL = false;
        Aanplakborden.TEST = false;
        Aanplakborden.wis();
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

    /** A fake mount action of slice rijden: what it was asked. */
    private static List<String> rijdier(BiConsumer<ServerPlayer, String>[] oud) {
        List<String> l = new ArrayList<>();
        oud[0] = QuestMotor.ACTIES.get(Z11Ids.ACTIE_RIJDIER);
        QuestMotor.ACTIES.put(Z11Ids.ACTIE_RIJDIER, (x, a) -> l.add(a));
        return l;
    }

    private static void rijdierTerug(BiConsumer<ServerPlayer, String>[] oud) {
        if (oud[0] == null) {
            QuestMotor.ACTIES.remove(Z11Ids.ACTIE_RIJDIER);
        } else {
            QuestMotor.ACTIES.put(Z11Ids.ACTIE_RIJDIER, oud[0]);
        }
    }

    /** Sets a quest's status (1 running, 2 done). */
    private static void quest(ServerPlayer p, String id, int s) {
        CompoundTag t = new CompoundTag();
        t.putInt("s", s);
        Questlog.map(p, "q").put(id, t);
    }

    private static void kijkNaar(ServerPlayer p, Vec3 v) {
        Vec3 d = v.subtract(p.getEyePosition());
        float yaw = (float) Math.toDegrees(Math.atan2(-d.x, d.z));
        float pitch = (float) -Math.toDegrees(Math.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z)));
        p.setYRot(yaw);
        p.setXRot(pitch);
        p.setYHeadRot(yaw);
    }

    private static void uitspelen(Potje w, int max) {
        for (int t = 0; t < max && Z8SpelKern.lopend().contains(w); t++) {
            w.stapVoorTest();
        }
    }

    // ---- De Leidingpuzzel without a world ------------------------------------------------------------------------------------------

    /** Every made puzzle is unsolved and solvable by its own path; the same seed the same puzzle; hq06's has exactly three wrong pieces. */
    @GuhTest(template = "empty", batch = B)
    public static void leidingnet(GameTestHelper h) {
        for (int n = 5; n <= 8; n++) {
            for (long seed = 1; seed <= 25; seed++) {
                Leidingnet net = Leidingnet.maak(n, seed * 7919 + n, 0);
                h.assertTrue(!net.opgelost(), n + "/" + seed + ": unsolved at the start");
                h.assertTrue(net.minimaal >= 3 && net.fout() >= 3, n + "/" + seed + ": something to do: " + net.minimaal + " " + net.fout());
                List<int[]> l = net.oplossing();
                h.assertTrue(l.size() == net.minimaal, n + "/" + seed + ": the shortest turns " + l.size() + " = " + net.minimaal);
                for (int[] s : l) {
                    net.draaiStuk(s[0], s[1]);
                }
                h.assertTrue(net.opgelost() && net.fout() == 0, n + "/" + seed + ": solved by its path");
                boolean[] nat = net.nat();
                h.assertTrue(nat[net.index(net.bron, 0)] && nat[net.index(net.doel, n - 1)], "wet from the tap to the spout");
            }
        }
        Leidingnet a = Leidingnet.maak(6, 4242, 0), b = Leidingnet.maak(6, 4242, 0), c = Leidingnet.maak(6, 4243, 0);
        h.assertTrue(Arrays.equals(a.stuk, b.stuk) && Arrays.equals(a.draai, b.draai), "the same day, the same puzzle");
        h.assertTrue(!Arrays.equals(a.stuk, c.stuk) || !Arrays.equals(a.draai, c.draai), "another day, another puzzle");
        for (long seed = 1; seed <= 20; seed++) {
            Leidingnet net = Leidingnet.maak(5, seed, 3);
            h.assertTrue(net.fout() == 3 && !net.opgelost(), "hq06: three pieces wrong: " + net.fout());
        }
        h.assertTrue(Leidingnet.draai(Leidingnet.Stuk.BOCHT.gaten, 1) == (Leidingnet.RECHTS | Leidingnet.ONDER), "a quarter clockwise: up+right > right+down");
        h.succeed();
    }

    // ---- De Leidingpuzzel ------------------------------------------------------------------------------------------------------------

    private static Leidingpuzzel startLeiding(GameTestHelper h, ServerPlayer p, String station, boolean actie) {
        if (actie) {
            QuestMotor.ACTIES.get(Z11Ids.ACTIE_SPEL).accept(p, "leidingpuzzel:" + station);
        } else {
            h.assertTrue(Z11Spelen.start(p, "leidingpuzzel", station, false), "starts at " + station);
        }
        Potje w = Z8SpelKern.potje(p);
        h.assertTrue(w instanceof Leidingpuzzel, "a Leidingpuzzel on the core");
        w.meteen();
        return (Leidingpuzzel) w;
    }

    private static void los(Leidingpuzzel w, Deelnemer d) {
        for (int[] s : w.net().oplossing()) {
            w.draai(d, s[0], s[1]);
        }
    }

    /**
     * hq06 at Pompstation Zuid from the quest action: a 5 x 5 with three wrong; looking at a piece and clicking turns it; solved in the
     * fewest turns: three stars, the melds, the garden switch, the B mount once; r2_4 counts a station once.
     */
    @GuhTest(template = "empty", batch = B, timeoutTicks = 200)
    public static void leidingpuzzel(GameTestHelper h) {
        BiConsumer<ServerPlayer, String>[] oud = new BiConsumer[1];
        List<String> rij = rijdier(oud);
        ServerPlayer p = speler(h);
        NpcApi.MeldHaak[] haak = new NpcApi.MeldHaak[1];
        List<String> l = luister(p, haak);
        for (String s : Z11SpelPlek.STATIONS) {
            Z11SpelPlek.test("zone11_leidingpaneel_" + s, h.absoluteVec(new Vec3(4.5, 2, 1.5)));
            Z11SpelPlek.testRichting("zone11_leidingpaneel_" + s, Direction.SOUTH);
        }
        quest(p, Leidingpuzzel.HQ06, 1);
        Leidingpuzzel w = startLeiding(h, p, "zuid", true);
        Deelnemer d = w.deelnemer(p);
        h.assertTrue(w.verhaal() && w.net().n == 5 && w.net().fout() == 3, "hq06: 5 x 5, three wrong: " + w.net().n + " " + w.net().fout());
        // look at a wrong piece and click: it turns
        int[] eerste = w.net().oplossing().get(0);
        kijkNaar(p, w.stuk(eerste[0]));
        h.assertTrue(w.gekeken(p) == eerste[0], "looking at piece " + eerste[0] + ": " + w.gekeken(p));
        int was = w.net().draai[eerste[0]];
        w.stapVoorTest();
        w.draai(d, eerste[0], eerste[1]);
        h.assertTrue(w.net().draai[eerste[0]] != was && w.draaien() == 1, "turned");
        los(w, d);
        h.assertTrue(w.opgelostNu() && w.draaien() <= w.net().minimaal + 2, "solved: " + w.draaien() + " / " + w.net().minimaal);
        uitspelen(w, 200);
        h.assertTrue(!Z8SpelKern.bezig(p) && w.dingen() == 0, "done, the pieces gone");
        h.assertTrue(Z11SpelData.sterren(p, "leidingpuzzel") == 3, "three stars");
        h.assertTrue(keer(l, "zone11spel:leidingpuzzel:gespeeld") == 1 && keer(l, "zone11spel:leidingpuzzel:ster") == 1
                && keer(l, "zone11:leidingpuzzel") == 1, "melds: " + l);
        h.assertTrue(Z11Stand.schakelaar(p, "zone11_moestuin_1"), "the garden of Kamp Lekke Buis has water");
        h.assertTrue(rij.equals(List.of("bloeidraisine")) && Questlog.vlag(p, Z11Beloning.vlag("leidingpuzzel")), "the B mount once: " + rij);
        // closed without the quest
        Z11Spelen.allesOpen = false;
        Questlog.vergeet(p, Leidingpuzzel.HQ06);
        h.assertTrue(!Z11Spelen.start(p, "leidingpuzzel", "zuid", false) && !Z8SpelKern.bezig(p), "closed before hq06");
        quest(p, Leidingpuzzel.HQ06, 2);
        quest(p, Leidingpuzzel.R2_4, 1);
        // r2_4: Oost twice counts once, then Noord; a bigger panel; the gardens per station
        l.clear();
        for (String s : List.of("oost", "oost", "noord")) {
            w = startLeiding(h, p, s, false);
            h.assertTrue(w.net().n == Leidingpuzzel.maat(s, 1), s + ": size " + w.net().n);
            los(w, w.deelnemer(p));
            uitspelen(w, 200);
        }
        h.assertTrue(keer(l, "zone11:leidingpuzzel") == 2, "r2_4 counts a station once: " + l);
        h.assertTrue(Z11Stand.schakelaar(p, "zone11_moestuin_2") && Z11Stand.schakelaar(p, "zone11_moestuin_3"), "three gardens");
        h.assertTrue(rij.size() == 1, "the B mount only once: " + rij);
        // walking off half-way: no pieces left
        w = startLeiding(h, p, "zuid", false);
        w.stapVoorTest();
        Z8SpelKern.stop(p, Stopreden.ZELF);
        w.stapVoorTest();
        h.assertTrue(w.dingen() == 0 && !Z8SpelKern.bezig(p), "stopped: nothing left");
        NpcApi.MELD.remove(haak[0]);
        rijdierTerug(oud);
        klaar(h, p);
    }

    /** Together: one 7 x 7 panel, everyone turns his own strip only; the start block remembers where the panel hangs. */
    @GuhTest(template = "empty", batch = B, timeoutTicks = 200)
    public static void leidingSamen(GameTestHelper h) {
        ServerPlayer p = speler(h), q = speler(h);
        BlockPos blok = h.absolutePos(new BlockPos(4, 2, 1));
        h.getLevel().setBlockAndUpdate(blok, Z11SpelenRegistry.BLOKKEN.get(Z11SpelBlok.Soort.PANEEL).get().defaultBlockState()
                .setValue(HorizontalDirectionalBlock.FACING, Direction.SOUTH));
        for (String s : Z11SpelPlek.STATIONS) {   // (test spots win over the real anchors of land2)
            Z11SpelPlek.test("zone11_leidingpaneel_" + s, Vec3.atBottomCenterOf(blok).add(s.equals("zuid") ? 0 : 900, 0, s.equals("noord") ? 900 : 0));
        }
        Z11SpelBlok b = (Z11SpelBlok) h.getLevel().getBlockState(blok).getBlock();
        b.klik(p, blok);
        Potje w0 = Z8SpelKern.potje(p);
        h.assertTrue(w0 instanceof Leidingpuzzel && blok.equals(Z11Spelen.PANEEL.get("zuid")), "the panel block starts it at its station: " + Z11Spelen.PANEEL);
        Z8SpelKern.stop(p, Stopreden.ZELF);
        Leidingpuzzel w = (Leidingpuzzel) Z11Spelen.begin(Leidingpuzzel.soort("zuid"), h.getLevel(), List.of(p, q), false);
        h.assertTrue(w != null && w.net().n == 7, "together: 7 x 7");
        h.assertTrue(w.voorkant().z > 0.5, "it faces where the block faces");
        Deelnemer dp = w.deelnemer(p), dq = w.deelnemer(q);
        w.meteen();
        int rechts = w.net().index(0, 6);
        int was = w.net().draai[rechts];
        w.draai(dp, rechts, 1);
        h.assertTrue(w.net().draai[rechts] == was && w.draaien() == 0, "not your strip");
        for (int[] s : w.net().oplossing()) {
            w.draai(w.eigenaar(s[0]) == 0 ? dp : dq, s[0], s[1]);
        }
        h.assertTrue(w.opgelostNu(), "together solved");
        uitspelen(w, 200);
        h.assertTrue(Z11SpelData.sterren(p, "leidingpuzzel") > 0 && Z11SpelData.sterren(q, "leidingpuzzel") > 0, "stars for both");
        h.assertTrue(Z11Stand.schakelaar(p, "zone11_moestuin_1") && Z11Stand.schakelaar(q, "zone11_moestuin_1"), "the garden for both");
        h.getLevel().removeBlock(blok, false);
        klaar(h, p, q);
    }

    // ---- Het Stempelspel without a world -----------------------------------------------------------------------------------------------

    /** The reglement: the three base rules, each extra rule, later wins, never two the same side by side, red only on Tuesday. */
    @GuhTest(template = "empty", batch = B)
    public static void reglement(GameTestHelper h) {
        DayOfWeek wo = DayOfWeek.WEDNESDAY, di = DayOfWeek.TUESDAY;
        Stempel G = Stempel.GOEDGEKEURD, A = Stempel.AFGEWEZEN, I = Stempel.IN_BEHANDELING, N = Stempel.NIET_RELEVANT;
        h.assertTrue(Arrays.equals(Reglement.juist(new Formulier(Kleur.GROEN, Vorm.RONDJE, "DELEN"), List.of(), wo), new Stempel[] {G, G, I}), "base");
        h.assertTrue(Arrays.equals(Reglement.juist(new Formulier(Kleur.BLAUW, Vorm.STER, "SOK"), List.of(), wo), new Stempel[] {N, N, N}), "base blue");
        h.assertTrue(Arrays.equals(Reglement.juist(new Formulier(Kleur.GROEN, Vorm.RONDJE, "DELEN"), List.of(Regel.NIET_NAAST), wo), new Stempel[] {G, N, I}),
                "never two side by side");
        h.assertTrue(Arrays.equals(Reglement.juist(new Formulier(Kleur.BLAUW, Vorm.STER, "SOK"), List.of(Regel.NIET_NAAST), wo), new Stempel[] {N, I, N}),
                "never two: a third NIET RELEVANT after IN BEHANDELING is fine");
        h.assertTrue(Reglement.juist(new Formulier(Kleur.ROOD, Vorm.VIERKANT, "NEE"), List.of(Regel.ROOD_DINSDAG), wo)[0] == I, "red on Wednesday");
        h.assertTrue(Reglement.juist(new Formulier(Kleur.ROOD, Vorm.VIERKANT, "NEE"), List.of(Regel.ROOD_DINSDAG), di)[0] == A, "red on Tuesday");
        h.assertTrue(Reglement.juist(new Formulier(Kleur.GEEL, Vorm.STER, "KAAS"), List.of(Regel.K_WOORD, Regel.STER_WOORD), wo)[2] == N, "later wins (star)");
        h.assertTrue(Reglement.juist(new Formulier(Kleur.GEEL, Vorm.STER, "KAAS"), List.of(Regel.STER_WOORD, Regel.K_WOORD), wo)[2] == A, "later wins (K)");
        h.assertTrue(Reglement.juist(new Formulier(Kleur.GEEL, Vorm.STER, "SOK"), List.of(Regel.K_WOORD), wo)[2] == A, "a K");
        h.assertTrue(Reglement.juist(new Formulier(Kleur.GROEN, Vorm.VIERKANT, "NEE"), List.of(Regel.GROEN_VORM), wo)[1] == G, "green: the shape is good");
        h.assertTrue(Reglement.juist(new Formulier(Kleur.BLAUW, Vorm.VIERKANT, "NEE"), List.of(Regel.BLAUW_NEE), wo)[0] == G, "twice no is yes");
        h.assertTrue(Reglement.juist(new Formulier(Kleur.GROEN, Vorm.DRIEHOEK, "NEE"), List.of(Regel.DRIEHOEK_KLEUR), wo)[0] == I, "a triangle");
        h.assertTrue(Reglement.volgorde(5).equals(Reglement.volgorde(5)) && Reglement.volgorde(5).size() == Regel.values().length, "a fixed order of all rules");
        h.assertTrue(Stempelspel.tijd(1) > Stempelspel.tijd(5) && Stempelspel.tijd(99) == 140, "faster and faster, never under 7 s");
        h.succeed();
    }

    // ---- Het Stempelspel ---------------------------------------------------------------------------------------------------------------

    /** Alone: stamp right for 90 s: three stars, the Stempelrekje once, the melds (loket, the queue of r3_1); a wrong stamp is AFGEWEZEN. */
    @GuhTest(template = "empty", batch = B, timeoutTicks = 200)
    public static void stempelspel(GameTestHelper h) {
        ServerPlayer p = speler(h);
        Z11SpelPlek.test("zone11_stempelspel", h.absoluteVec(new Vec3(3.5, 2, 3.5)));
        Stempelspel.TEST_DAG = DayOfWeek.WEDNESDAY;
        quest(p, Stempelspel.R3_1, 1);
        NpcApi.MeldHaak[] haak = new NpcApi.MeldHaak[1];
        List<String> l = luister(p, haak);
        for (int keer = 1; keer <= 2; keer++) {
            h.assertTrue(Z11Spelen.start(p, "stempelspel", "", false), "starts " + keer);
            Stempelspel w = (Stempelspel) Z8SpelKern.potje(p);
            w.meteen();
            Deelnemer d = w.deelnemer(p);
            h.assertTrue(w.zietFormulier(p) && w.leest(d), "alone: the form and the reglement");
            int fout = 0;
            for (int t = 0; t < 20 * 95 && Z8SpelKern.lopend().contains(w); t++) {
                if (w.wacht()) {
                    Stempel[] j = w.juistNu();
                    if (keer == 1 && fout == 0) {
                        int g = w.goed();
                        w.stempel(d, (j[0].ordinal() + 1) % 4);
                        w.stempel(d, j[1].ordinal());
                        w.stempel(d, j[2].ordinal());
                        h.assertTrue(w.goed() == g, "a wrong stamp: AFGEWEZEN");
                        fout++;
                    } else {
                        for (Stempel s : j) {
                            w.stempel(d, s.ordinal());
                        }
                    }
                }
                w.stapVoorTest();
            }
            h.assertTrue(!Z8SpelKern.bezig(p) && w.dingen() == 0, "done after 90 s, the counter empty");
            h.assertTrue(d.score >= 9 && Z11SpelData.sterren(p, "stempelspel") == 3, "three stars: " + d.score);
            h.assertTrue(w.nummer() > 7, "every rule came: " + w.nummer());
        }
        h.assertTrue(p.getInventory().countItem(Z11SpelenRegistry.STEMPELREK.get().asItem()) == 1, "one Stempelrekje");
        h.assertTrue(keer(l, "zone11:loket") == 2 && keer(l, "zone11spel:stempelspel:ster") == 2 && keer(l, "zone11:wachtrij_hulp") >= 18, "melds: " + l.size());
        NpcApi.MELD.remove(haak[0]);
        klaar(h, p);
    }

    /** Together: the one at the counter sees the forms and stamps, the other reads the reglement and can't stamp. */
    @GuhTest(template = "empty", batch = B, timeoutTicks = 200)
    public static void stempelSamen(GameTestHelper h) {
        ServerPlayer p = speler(h), q = speler(h);
        Z11SpelPlek.test("zone11_stempelspel", h.absoluteVec(new Vec3(3.5, 2, 3.5)));
        Stempelspel.TEST_DAG = DayOfWeek.TUESDAY;
        Stempelspel w = (Stempelspel) Z11Spelen.begin(Stempelspel.soort(), h.getLevel(), List.of(p, q), false);
        h.assertTrue(w != null, "two at the counter");
        w.meteen();
        Deelnemer dp = w.deelnemer(p), dq = w.deelnemer(q);
        h.assertTrue(w.aanLoket(dp) && !w.leest(dp) && w.leest(dq) && !w.aanLoket(dq), "one stamps, one reads");
        h.assertTrue(w.zietFormulier(p) && !w.zietFormulier(q), "only the one at the counter sees the form");
        Stempel[] j = w.juistNu();
        for (Stempel s : j) {
            w.stempel(dq, s.ordinal());
        }
        h.assertTrue(w.goed() == 0 && w.wacht(), "the reader can't stamp");
        for (Stempel s : j) {
            w.stempel(dp, s.ordinal());
        }
        h.assertTrue(w.goed() == 1 && dq.score == 1, "one good form counts for both");
        klaar(h, p, q);
    }

    // ---- De Geefronde ------------------------------------------------------------------------------------------------------------------

    /** Fetch and give for 90 s: two things at a time, grey after the slurp, three stars and the Bloesemos once; failing still tells hq04. */
    @GuhTest(template = "empty", batch = B, timeoutTicks = 200)
    public static void geefronde(GameTestHelper h) {
        BiConsumer<ServerPlayer, String>[] oud = new BiConsumer[1];
        List<String> rij = rijdier(oud);
        ServerPlayer p = speler(h);
        Z11SpelPlek.test("zone11_geefronde", h.absoluteVec(new Vec3(3.5, 2, 3.5)));
        NpcApi.MeldHaak[] haak = new NpcApi.MeldHaak[1];
        List<String> l = luister(p, haak);
        // closed before hq04; the dinner bell starts it with the quest
        Z11Spelen.allesOpen = false;
        h.assertTrue(!Z11Spelen.start(p, "geefronde", "", false), "closed before the feast");
        quest(p, "zone11_hq04_deelfeest", 1);
        BlockPos bel = h.absolutePos(new BlockPos(1, 2, 1));
        h.getLevel().setBlockAndUpdate(bel, Z11SpelenRegistry.BLOKKEN.get(Z11SpelBlok.Soort.FEESTBEL).get().defaultBlockState());
        ((Z11SpelBlok) h.getLevel().getBlockState(bel).getBlock()).klik(p, bel);
        Geefronde w = (Geefronde) Z8SpelKern.potje(p);
        h.assertTrue(w != null, "the bell starts it once hq04 runs");
        w.meteen();
        Deelnemer d = w.deelnemer(p);
        for (int t = 0; t < 130; t++) {
            w.stapVoorTest();
        }
        h.assertTrue(w.wens(0) >= 0 && w.wens(5) >= 0, "the tables want something");
        w.pak(d, p, 0);
        w.pak(d, p, 1);
        w.pak(d, p, 2);
        h.assertTrue(Geefronde.draagt(p) == 2, "two things at a time");
        w.geef(d, p, 0);
        int na = w.gaven();
        h.assertTrue(Geefronde.draagt(p) <= 2, "carrying");
        w.verouder();
        int wensen = 0;
        for (int i = 0; i < Geefronde.TAFELS; i++) {
            wensen += w.wens(i) >= 0 ? 1 : 0;
        }
        w.slurp();
        h.assertTrue(w.grijs() == wensen && wensen > 0, "the slurp greys every old wish: " + w.grijs() + " / " + wensen);
        p.getInventory().clearContent();
        for (int t = 0; t < 20 * 95 && Z8SpelKern.lopend().contains(w); t++) {
            for (int i = 0; i < Geefronde.TAFELS; i++) {
                int ws = w.wens(i);
                if (ws >= 0) {
                    w.pak(d, p, ws);
                    w.geef(d, p, i);
                }
            }
            w.stapVoorTest();
        }
        h.assertTrue(!Z8SpelKern.bezig(p) && w.dingen() == 0 && Geefronde.draagt(p) == 0, "done, the tables gone, no gifts left");
        h.assertTrue(d.score >= 20 && Z11SpelData.sterren(p, "geefronde") == 3, "three stars: " + d.score + " (" + na + " after one)");
        h.assertTrue(rij.equals(List.of("bloesemos")), "the Bloesemos: " + rij);
        h.assertTrue(keer(l, "zone11:geefronde") == 1 && keer(l, "zone11spel:geefronde:ster") == 1, "melds: " + l);
        // failing is fine for hq04: the meld comes anyway
        Z11Spelen.allesOpen = true;
        h.assertTrue(Z11Spelen.start(p, "geefronde", "", false), "again");
        w = (Geefronde) Z8SpelKern.potje(p);
        w.meteen();
        w.pak(w.deelnemer(p), p, 0);
        uitspelen(w, 20 * 95);
        h.assertTrue(keer(l, "zone11:geefronde") == 2 && keer(l, "zone11spel:geefronde:ster") == 1, "no star, still the meld: " + l);
        NpcApi.MELD.remove(haak[0]);
        rijdierTerug(oud);
        h.getLevel().removeBlock(bel, false);
        klaar(h, p);
    }

    /** Together: everyone his own stalls; a gift thrown to a team mate counts double at the table. */
    @GuhTest(template = "empty", batch = B, timeoutTicks = 200)
    public static void geefSamen(GameTestHelper h) {
        ServerPlayer p = speler(h), q = speler(h);
        Z11SpelPlek.test("zone11_geefronde", h.absoluteVec(new Vec3(3.5, 2, 3.5)));
        Geefronde w = (Geefronde) Z11Spelen.begin(Geefronde.soort(), h.getLevel(), List.of(p, q), false);
        h.assertTrue(w != null, "two at the feast");
        w.meteen();
        Deelnemer dp = w.deelnemer(p), dq = w.deelnemer(q);
        h.assertTrue(w.eigenaar(0) == dp.baan && w.eigenaar(1) == dq.baan, "the stalls are shared out");
        w.pak(dp, p, 1);
        h.assertTrue(Geefronde.draagt(p) == 0, "not your stall");
        w.pak(dq, q, 1);
        w.gooi(q, p, 1);
        h.assertTrue(Geefronde.draagt(p) == 1 && Geefronde.draagt(q) == 0, "thrown and caught");
        w.zetWens(3, 1);
        w.geef(dp, p, 3);
        h.assertTrue(w.gaven() == 2 && dq.score == 2, "a passed gift counts double, for both: " + w.gaven());
        w.pak(dp, p, 0);
        w.zetWens(4, 0);
        w.geef(dp, p, 4);
        h.assertTrue(w.gaven() == 3, "your own gift counts once");
        klaar(h, p, q);
    }

    // ---- Posterplakken -----------------------------------------------------------------------------------------------------------------

    /** Hold right-click on poster i next to it for a second, het Oogje looking away. */
    private static void plakVol(GameTestHelper h, Posterplakken w, Deelnemer d, ServerPlayer p, int i) {
        Vec3 c = w.midden(), b = Posterplakken.bordPlek(c, i);
        Vec3 v = b.add(c.subtract(b).normalize().scale(1.5));
        w.naar(d, p, v, Z11Potje.yaw(v, b), 0);
        w.zetHoek(Z11Potje.yaw(c, v) + 180);
        for (int t = 0; t <= Posterplakken.PLAK + 2 && !w.klaar(i); t++) {
            if (t % 3 == 0) {
                w.plak(d, p, i);
            }
            w.stapVoorTest();
        }
    }

    private static Posterplakken speelPlein(GameTestHelper h, ServerPlayer p, int wijk) {
        h.assertTrue(Z11Spelen.start(p, "posterplakken", String.valueOf(wijk), false), "starts at square " + wijk);
        Posterplakken w = (Posterplakken) Z8SpelKern.potje(p);
        w.meteen();
        Deelnemer d = w.deelnemer(p);
        for (int i = 0; i < Posterplakken.POSTERS; i++) {
            plakVol(h, w, d, p, i);
        }
        uitspelen(w, 40);
        return w;
    }

    /**
     * In the dark a second of holding pastes a drawing; in the light it tears off and het Oogje turns faster; all ten: a time, three stars,
     * the melds (posters; posters_wijk once per square for r3_2), the Kindertekeningvlieger once; the square stays drawn for that player
     * only (per viewer).
     */
    @GuhTest(template = "empty", batch = B, timeoutTicks = 300)
    public static void posterplakken(GameTestHelper h) {
        BiConsumer<ServerPlayer, String>[] oud = new BiConsumer[1];
        List<String> rij = rijdier(oud);
        ServerPlayer p = speler(h), q = speler(h);
        Posterplakken.TEST_STIL = true;
        for (int w = 1; w <= 3; w++) {
            Z11SpelPlek.test("zone11_posterplein_" + w, h.absoluteVec(new Vec3(4.5, 2, 4.5)));
        }
        h.assertTrue(Posterplakken.inLicht(Vec3.ZERO, 0, new Vec3(0, 0, 5)) && !Posterplakken.inLicht(Vec3.ZERO, 180, new Vec3(0, 0, 5))
                && !Posterplakken.inLicht(Vec3.ZERO, 0, new Vec3(0, 0, 0.5)) && !Posterplakken.inLicht(Vec3.ZERO, 0, new Vec3(0, 0, 20)), "the light's wedge");
        quest(p, Posterplakken.R3_2, 1);
        NpcApi.MeldHaak[] haak = new NpcApi.MeldHaak[1];
        List<String> l = luister(p, haak);
        // caught in the light
        h.assertTrue(Z11Spelen.start(p, "posterplakken", "1", false), "starts");
        Posterplakken w = (Posterplakken) Z8SpelKern.potje(p);
        w.meteen();
        Deelnemer d = w.deelnemer(p);
        Vec3 c = w.midden(), b = Posterplakken.bordPlek(c, 0), v = b.add(c.subtract(b).normalize().scale(1.5));
        w.naar(d, p, v, 0, 0);
        w.zetHoek(Z11Potje.yaw(c, v));
        int periode = w.periode();
        w.plak(d, p, 0);
        w.stapVoorTest();
        h.assertTrue(w.periode() == periode, "in the light you can't start (no penalty)");
        w.zetHoek(Z11Potje.yaw(c, v) + 180);
        for (int t = 0; t < 25; t++) {
            if (t == 9) {
                w.zetHoek(Z11Potje.yaw(c, v));   // (the light comes round while pasting)
            }
            if (t % 3 == 0) {
                w.plak(d, p, 0);
            }
            w.stapVoorTest();
        }
        h.assertTrue(!w.klaar(0) && w.periode() == periode - Posterplakken.SNELLER, "caught while pasting: torn off, faster once: " + w.periode());
        Z8SpelKern.stop(p, Stopreden.ZELF);
        w.stapVoorTest();
        h.assertTrue(w.dingen() == 0, "stopped: the square empty");
        // three squares, the first twice
        for (int wijk : new int[] {1, 1, 2}) {
            w = speelPlein(h, p, wijk);
            h.assertTrue(!Z8SpelKern.bezig(p) && w.geplakt() == Posterplakken.POSTERS, "all ten at square " + wijk);
        }
        h.assertTrue(Z11SpelData.sterren(p, "posterplakken") == 3 && Z11SpelData.best(p, "posterplakken") > 0, "three stars, a time");
        h.assertTrue(keer(l, "zone11:posters") == 3 && keer(l, "zone11:posters_wijk") == 2, "melds: " + l);
        h.assertTrue(rij.equals(List.of("kindertekeningvlieger")), "the Kindertekeningvlieger once: " + rij);
        // per viewer: the square's posters are drawings for p only
        Aanplakborden.TEST = true;
        Aanplakborden.testBijwerken(1, h.getLevel());
        List<SpelProp> dingen = Aanplakborden.dingen(1);
        h.assertTrue(dingen.size() == 2 * Posterplakken.POSTERS + 2, "twenty posters, the pole, het Oogje: " + dingen.size());
        long pZiet = dingen.stream().filter(s -> s.textuur().contains("tekening") && s.ziet.test(p)).count();
        long qZiet = dingen.stream().filter(s -> s.textuur().contains("tekening") && s.ziet.test(q)).count();
        long qMager = dingen.stream().filter(s -> s.textuur().contains("mager") && s.ziet.test(q)).count();
        long pMager = dingen.stream().filter(s -> s.textuur().contains("mager") && s.ziet.test(p)).count();
        h.assertTrue(pZiet == 10 && pMager == 0 && qZiet == 0 && qMager == 10, "p sees drawings, q MAGER IS MOOI: " + pZiet + " " + pMager + " " + qZiet + " "
                + qMager);
        Aanplakborden.testBijwerken(1, null);
        h.assertTrue(Aanplakborden.dingen(1).isEmpty() && dingen.stream().allMatch(SpelProp::isRemoved), "nobody near: gone");
        NpcApi.MELD.remove(haak[0]);
        rijdierTerug(oud);
        klaar(h, p, q);
    }
}
