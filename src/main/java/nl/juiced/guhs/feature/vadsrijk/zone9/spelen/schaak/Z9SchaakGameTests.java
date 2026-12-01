package nl.juiced.guhs.feature.vadsrijk.zone9.spelen.schaak;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.npc.NpcApi;
import nl.juiced.guhs.feature.vadsrijk.zone9.spelen.kern.Z9Dag;
import nl.juiced.guhs.feature.vadsrijk.zone9.spelen.kern.Z9Ding;
import nl.juiced.guhs.feature.vadsrijk.zone9.spelen.kern.Z9Vraag;
import nl.juiced.guhs.gametest.GuhMockPlayer;
import nl.juiced.guhs.gametest.GuhTest;

/** Zone 9: the chess puzzles (every one has exactly one solution, by our own rules in Java) and the board in the world. */
public class Z9SchaakGameTests {
    private static final String BATCH = "z9_schaak";

    /** Sixty different puzzles; one key each; nobody is taken; the stored answer leaves exactly one mate. */
    @GuhTest(template = "empty", batch = BATCH, timeoutTicks = 400)
    public static void elkePuzzelHeeftEenOplossing(GameTestHelper h) {
        Set<List<String>> gezien = new HashSet<>();
        h.assertTrue(Puzzel.aantal() == 60, "sixty: " + Puzzel.aantal());
        for (Puzzel p : Puzzel.alle()) {
            String wie = "puzzle " + p.nr();
            h.assertTrue(gezien.add(p.stukken()), wie + " is there twice");
            char[] b = p.bord();
            h.assertTrue(!Schaakregels.schaak(b, false) && !Schaakregels.schaak(b, true), wie + ": nobody in check");
            Schaakregels.Zet z = Schaakregels.Zet.van(p.zet());
            h.assertTrue(b[z.naar()] == 0, wie + ": the key takes a piece");
            List<Schaakregels.Zet> een = Schaakregels.matzetten(b);
            if (p.n() == 1) {
                h.assertTrue(een.equals(List.of(z)), wie + ": mates " + een + ", stored " + z);
            } else {
                h.assertTrue(een.isEmpty(), wie + ": mate in one " + een);
                h.assertTrue(Schaakregels.matInTwee(b).equals(List.of(z)), wie + ": keys " + Schaakregels.matInTwee(b) + ", stored " + z);
                char[] c = Schaakregels.doe(b, z);
                Schaakregels.Zet a = Schaakregels.Zet.van(p.antwoord());
                h.assertTrue(Schaakregels.zetten(c, false).contains(a) && c[a.naar()] == 0, wie + ": the answer");
                char[] d = Schaakregels.doe(c, a);
                Schaakregels.Zet m = Schaakregels.Zet.van(p.mat());
                h.assertTrue(Schaakregels.matzetten(d).equals(List.of(m)) && d[m.naar()] == 0, wie + ": mates " + Schaakregels.matzetten(d));
            }
        }
        Puzzel een = Puzzel.van(1);
        Schaakregels.Zet z = Schaakregels.Zet.van(een.zet());
        h.assertTrue(een.bord()[z.van()] == 'P' && z.naar() >= 56, "puzzle 1 is Pietje's step to the other side");
        h.succeed();
    }

    /** The rules: a start position has twenty moves, a known mate is a mate, a pinned piece can't move. */
    @GuhTest(template = "empty", batch = BATCH)
    public static void regels(GameTestHelper h) {
        char[] b = new char[64];
        String rij = "RNBQKBNR";
        for (int i = 0; i < 8; i++) {
            b[i] = rij.charAt(i);
            b[8 + i] = 'P';
            b[48 + i] = 'p';
            b[56 + i] = Character.toLowerCase(rij.charAt(i));
        }
        h.assertTrue(Schaakregels.zetten(b, true).size() == 20 && Schaakregels.zetten(b, false).size() == 20, "twenty moves");
        h.assertTrue(Schaakregels.mat(leg("kh8", "Ra8", "Rb7", "Kg1"), false), "two rooks");
        h.assertTrue(!Schaakregels.mat(leg("kh8", "Ra8", "Kg1"), false), "one rook is not enough");
        h.assertTrue(Schaakregels.zetten(leg("Ke1", "Ne2", "re8", "kh8"), true).stream().noneMatch(z -> z.van() == Schaakregels.vak("e2")), "a pinned knight");
        h.assertTrue(Schaakregels.doe(leg("Pb7", "Ke1", "kh8"), Schaakregels.Zet.van("b7b8"))[Schaakregels.vak("b8")] == 'Q', "a pawn that arrives");
        h.assertTrue(Schaakregels.naam(Schaakregels.vak("g5")).equals("g5"), "names");
        h.succeed();
    }

    private static char[] leg(String... s) {
        char[] b = new char[64];
        for (String x : s) {
            b[Schaakregels.vak(x.substring(1))] = x.charAt(0);
        }
        return b;
    }

    /** Playing on the board: choose, wrong, hint, right, mate; the melds once each; the pieces for nobody else; everything gone when you leave. */
    @GuhTest(template = "empty", batch = BATCH)
    public static void opHetBord(GameTestHelper h) {
        BlockPos hoek = h.absolutePos(new BlockPos(1, 1, 3));
        Schaak.testHoek = hoek;
        Z9Dag.allesOpen = true;
        ServerPlayer p = GuhMockPlayer.of(h), q = GuhMockPlayer.of(h);
        List<String> gehoord = new ArrayList<>();
        NpcApi.MeldHaak oor = (x, s, w) -> {
            if (x == p) {
                gehoord.add(s + ":" + w);
            }
        };
        NpcApi.MELD.add(oor);
        try {
            for (int v = 0; v < 64; v++) {
                h.assertTrue(Schaak.vakVan(Schaak.midden(v)) == v, "square " + v);
            }
            h.assertTrue(Schaak.midden(0).x < Schaak.midden(7).x && Schaak.midden(0).z > Schaak.midden(56).z, "a1 is the south-west corner");
            h.assertTrue(Schaak.vakVan(Schaak.midden(0).add(-4, 0, 0)) == -1 && Schaak.vakVan(Schaak.midden(0).add(0, 20, 0)) == -1, "beside the board");
            for (int nr : new int[] {1, 2, 31, 45, 60}) {
                Puzzel z = Puzzel.van(nr);
                gehoord.clear();
                h.assertTrue(Schaak.begin(p, nr) && Schaak.puzzel(p) == nr, "puzzle " + nr);
                Schaak.Sessie s = Schaak.sessie(p);
                List<Z9Ding> st = List.copyOf(s.stukken);
                h.assertTrue(st.size() == z.stukken().size(), nr + ": only the pieces of the puzzle: " + st.size());
                h.assertTrue(st.stream().allMatch(d -> d.broadcastToPlayer(p) && !d.broadcastToPlayer(q)), nr + ": for this player only");
                h.assertTrue(!Schaak.klikVak(q, Schaak.midden(0)), "somebody else's click is nothing");
                Schaakregels.Zet goed = Schaakregels.Zet.van(z.zet());
                // six wrong legal moves: hints, and the board stays as it was
                Schaakregels.Zet fout = Schaakregels.zetten(s.bord, true).stream().filter(m -> !m.equals(goed)).findFirst().orElseThrow();
                for (int i = 1; i <= 6; i++) {
                    if (s.kies != fout.van()) {
                        Schaak.klikVak(p, Schaak.midden(fout.van()));
                    }
                    Schaak.klikVak(p, Schaak.midden(fout.naar()));
                    if (s.bord[fout.naar()] != 0 && Schaakregels.wit(s.bord[fout.naar()])) {
                        break;
                    }
                    h.assertTrue(s.fouten == i && s.bord[fout.van()] != 0, nr + ": wrong " + i + " / " + s.fouten);
                }
                h.assertTrue(!s.vlakken.isEmpty(), nr + ": marks on the board");
                Schaak.klikVak(p, Schaak.midden(goed.van()));
                if (s.kies != goed.van()) {
                    Schaak.klikVak(p, Schaak.midden(goed.van()));
                }
                h.assertTrue(s.kies == goed.van(), nr + ": chosen");
                Schaak.klikVak(p, Schaak.midden(goed.naar()));
                for (int i = 0; i < 80 && s.fase < (z.n() == 1 ? 3 : 2); i++) {
                    s.stap();
                }
                if (z.n() == 2) {
                    Schaakregels.Zet m = Schaakregels.Zet.van(z.mat());
                    h.assertTrue(s.fase == 2, nr + ": black answered");
                    Schaak.klikVak(p, Schaak.midden(m.van()));
                    Schaak.klikVak(p, Schaak.midden(m.naar()));
                    for (int i = 0; i < 40 && s.fase < 3; i++) {
                        s.stap();
                    }
                }
                h.assertTrue(s.fase == 3 && Schaakregels.mat(s.bord, false), nr + ": mate");
                h.assertTrue(Schaak.opgelost(p, nr) && gehoord.stream().filter("z9spel:schaak:opgelost"::equals).count() == 1
                        && gehoord.stream().filter("z9spel:schaak:gespeeld"::equals).count() == 1, nr + ": melds " + gehoord);
                Schaak.stop(p);
                h.assertTrue(!Schaak.bezig(p) && st.stream().allMatch(net.minecraft.world.entity.Entity::isRemoved), nr + ": all asleep again");
            }
            h.assertTrue(Schaak.aantalOpgelost(p) == 5 && Schaak.volgende(p) == 3, "five solved, next is 3");
            // two on one board, one leaves, the other goes on
            Schaak.begin(p, 5);
            Schaak.Sessie s = Schaak.sessie(p);
            Schaak.doeMee(q, s);
            h.assertTrue(s.stukken.stream().allMatch(d -> d.broadcastToPlayer(q)), "the party member sees them");
            Schaak.stop(p);
            h.assertTrue(Schaak.puzzel(q) == 5 && !s.stukken.isEmpty(), "the other goes on");
            q.snapTo(Schaak.midden().add(Schaak.BIJ + 5, 0, 0));
            h.assertTrue(s.stap() && !Schaak.bezig(q), "walked away: over");
            Schaak.menu(p);
            h.assertTrue(Z9Vraag.open(p), "the menu");
            Z9Vraag.vergeet(p);
        } finally {
            NpcApi.MELD.remove(oor);
            Schaak.Sessie rest = Schaak.sessie(q);
            if (rest != null) {
                rest.ruim();
            }
            Schaak.stop(p);
            Schaak.stop(q);
            Schaak.testHoek = null;
            Z9Dag.allesOpen = false;
            p.discard();
            q.discard();
        }
        h.succeed();
    }
}
