package nl.juiced.guhs.feature.vadsrijk.zone8.spelen.taart;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.klassen.schot.Schoten;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.Lintjes;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.Potje;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.SpelPlekken;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.Stopreden;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.Z8SpelKern;
import nl.juiced.guhs.feature.vadsrijk.zone8.wereld.Z8WereldPlekken;
import nl.juiced.guhs.gametest.GuhMockPlayer;
import nl.juiced.guhs.gametest.GuhTest;

/** Z8-SPELEN, the cake fight: the map of the cake, the counting, a whole match of knights. Run: {@code -Pgt=Z8Taart}. */
public class Z8TaartGameTests {
    private static final String B = "z8_spelen_taart";

    /** Every pair of spots is connected, the stairs join the floors they should, the points are on the cake. */
    @GuhTest(template = "empty", batch = B)
    public static void kaart(GameTestHelper helper) {
        helper.assertTrue(TaartKaart.RINGPUNTEN.stream().mapToInt(List::size).sum() == 28, "28 places to walk to");
        helper.assertTrue(TaartKaart.TRAPPEN.size() == 10, "4 + 4 + 2 stairs");
        for (TaartKaart.Punt a : TaartKaart.PUNT) {
            for (TaartKaart.Punt b : TaartKaart.PUNT) {
                List<TaartKaart.Kant> w = TaartKaart.weg(a.id(), b.id());
                helper.assertTrue(a == b ? w.isEmpty() : !w.isEmpty() && w.get(0).van() == a.id() && w.get(w.size() - 1).naar() == b.id(), "way " + a + " -> " + b);
            }
            helper.assertTrue(a.r() > 4 && a.r() < 22 && a.y() >= 0 && a.y() <= 13, "on the cake: " + a);
        }
        for (TaartKaart.Trap t : TaartKaart.TRAPPEN) {
            helper.assertTrue(Math.abs(t.y1() - t.y0() - (t.laag() == 0 ? 5 : 4)) < 1e-9 && t.boog() < Math.PI, "stair " + t);
            // half steps: never more than half a block up per block of walking
            helper.assertTrue((t.y1() - t.y0()) / (t.boog() * t.r()) < 0.55, "not too steep " + t);
        }
        helper.assertTrue(TaartKaart.laag(0, 13, 4.9) == 3 && TaartKaart.laag(0, 9, 10.1) == 2 && TaartKaart.laag(15, 5, 0) == 1 && TaartKaart.laag(21, 0, 0) == 0
                && TaartKaart.laag(0, 0, 4) == 0, "floors");
        helper.assertTrue(TaartKaart.schotel(21.3, 0, 0) && !TaartKaart.schotel(15, 5, 0), "the dish");
        if (Z8WereldPlekken.GEBOUWD) {
            BlockPos m = Z8WereldPlekken.plek("z8_taart_midden");
            helper.assertTrue(m != null && SpelPlekken.TAART.subtract(Vec3.atCenterOf(m)).horizontalDistance() < 5, "the real cake is where the game thinks it is");
        }
        helper.succeed();
    }

    private static TaartPotje potje(GameTestHelper helper, ServerPlayer p, Vec3 m) {
        SpelPlekken.test("taart", m);
        Potje w = Z8SpelKern.nieuw(Z8SpelKern.soort("taart"), helper.getLevel(), List.of(p), false);
        w.begin();
        w.meteen();
        return (TaartPotje) w;
    }

    private static ServerPlayer speler(GameTestHelper helper) {
        ServerPlayer p = GuhMockPlayer.of(helper);
        p.setGameMode(GameType.SURVIVAL);
        p.getInventory().clearContent();
        Lintjes.tag(p).remove("lintjes");
        Lintjes.tag(p).putInt("team", 1);
        return p;
    }

    /** A place of its own far from the other tests, chunks loaded. */
    private static Vec3 veld(GameTestHelper helper, int k) {
        BlockPos b = helper.absolutePos(BlockPos.ZERO);
        Vec3 m = new Vec3(b.getX() + 2000 + k * 300 + 0.5, 100, b.getZ() + 2000.5);
        for (int x = -2; x <= 2; x++) {
            for (int z = -2; z <= 2; z++) {
                helper.getLevel().setChunkForced(((int) m.x >> 4) + x, ((int) m.z >> 4) + z, true);
                helper.getLevel().getChunk(((int) m.x >> 4) + x, ((int) m.z >> 4) + z);
            }
        }
        return m;
    }

    private static void los(GameTestHelper helper, Vec3 m) {
        for (int x = -2; x <= 2; x++) {
            for (int z = -2; z <= 2; z++) {
                helper.getLevel().setChunkForced(((int) m.x >> 4) + x, ((int) m.z >> 4) + z, false);
            }
        }
    }

    /** Blobs, caked, the dish only from the front, points. */
    @GuhTest(template = "empty", batch = B)
    public static void telling(GameTestHelper helper) {
        helper.assertTrue(TaartPotje.vanVoren(new Vec3(0, 0, 1), new Vec3(0, 0.3, -1)) && !TaartPotje.vanVoren(new Vec3(0, 0, 1), new Vec3(0, 0, 1))
                && !TaartPotje.vanVoren(new Vec3(0, 0, 1), new Vec3(1, 0, 0)), "the dish stops what comes from the front");
        Vec3 m = veld(helper, 0);
        ServerPlayer p = speler(helper);
        try {
            TaartPotje w = potje(helper, p, m);
            helper.assertTrue(w.vechters.size() == 12 && w.vechters.stream().filter(v -> v.bot != null).count() == 11, "11 knights");
            TaartPotje.Vechter ik = w.van(w.deelnemer(p)), bot = w.vechters.stream().filter(v -> v.bot != null && v.team != ik.team).findFirst().orElseThrow();
            helper.assertTrue(ik.team == 1, "the team you asked for");
            for (int i = 0; i < 4; i++) {
                w.klodder(bot, ik, 10, bot.bot);
            }
            helper.assertTrue(w.deelnemer(p).score == 4 && bot.klodders == 4 && !bot.ingetaart(10), "four blobs, four points");
            w.klodder(bot, ik, 10, bot.bot);
            helper.assertTrue(w.deelnemer(p).score == 8 && bot.ingetaart(11) && !bot.ingetaart(10 + TaartPotje.INGETAART), "caked: +1 +3");
            w.klodder(bot, ik, 20, bot.bot);
            helper.assertTrue(w.deelnemer(p).score == 8, "a caked one can't be caked");
            helper.assertTrue(w.schild(ik, 30) && !w.schild(ik, 60) && w.schild(ik, 30 + TaartPotje.SCHAAL + TaartPotje.SCHAAL_WACHT), "the dish needs a rest");
            for (int i = 0; i < 5; i++) {
                w.klodder(ik, bot, 40, p);
            }
            helper.assertTrue(ik.ingetaart(41) && Lintjes.tag(p).getIntOr("ingetaart", 0) >= 1, "you are caked");
            Z8SpelKern.stop(p, Stopreden.ZELF);
            w.stapVoorTest();
            Schoten.tick();
            helper.assertTrue(w.dingen() == 0, "nothing left");
        } finally {
            SpelPlekken.testWeg();
            los(helper, m);
        }
        helper.succeed();
    }

    /** A whole match: everyone keeps moving on the cake, the teams score something sensible, nothing is left; who stands still gets nothing. */
    @GuhTest(template = "empty", batch = B, timeoutTicks = 400)
    public static void heelPotje(GameTestHelper helper) {
        Vec3 m = veld(helper, 1);
        ServerLevel sl = helper.getLevel();
        List<BlockPos> blokken = new ArrayList<>();
        for (int l = 0; l < 3; l++) {
            double r = TaartKaart.RAND[l];
            for (int y = (int) TaartKaart.HOOGTE[l]; y < TaartKaart.HOOGTE[l + 1]; y++) {
                for (int x = -18; x <= 18; x++) {
                    for (int z = -18; z <= 18; z++) {
                        double d = Math.sqrt(x * x + z * z);
                        if (d <= r && d > r - 3) {
                            BlockPos b = BlockPos.containing(m.x + x, m.y + y, m.z + z);
                            sl.setBlock(b, Blocks.PINK_WOOL.defaultBlockState(), 2);
                            blokken.add(b);
                        }
                    }
                }
            }
        }
        ServerPlayer p = speler(helper);
        List<String> fout = new ArrayList<>();
        try {
            TaartPotje w = potje(helper, p, m);
            int[] stil = new int[w.vechters.size()];
            Vec3[] was = new Vec3[w.vechters.size()];
            int worpen = 0;
            for (int t = 0; t < TaartPotje.DUUR - 2 && Z8SpelKern.bezig(p); t++) {
                w.stapVoorTest();
                Schoten.tick();
                for (int i = 0; i < stil.length; i++) {
                    TaartPotje.Vechter v = w.vechters.get(i);
                    if (v.bot == null) {
                        continue;
                    }
                    Vec3 nu = v.bot.position();
                    stil[i] = v.ingetaart(w.tikken()) || was[i] == null || nu.distanceToSqr(was[i]) > 1e-6 ? 0 : stil[i] + 1;
                    was[i] = nu;
                    double h = nu.subtract(m).horizontalDistance(), y = nu.y - m.y;
                    if (stil[i] > 100 && t > 300) {
                        fout.add("knight " + i + " stands still at " + t);
                        stil[i] = 0;
                    }
                    if (h > 25 || y < -0.01 || y > 13.01) {
                        fout.add("knight " + i + " off the cake at " + t + ": " + h + " / " + y);
                    }
                }
            }
            int[] s = w.stand();
            for (int k = 0; k < 4; k++) {
                if (s[k] < 25 || s[k] > 75) {
                    fout.add("team " + k + ": " + java.util.Arrays.toString(s));
                }
            }
            System.out.println("z8 taart: " + java.util.Arrays.toString(s) + " kers " + java.util.Arrays.toString(w.kers) + " ingetaart "
                    + w.vechters.stream().mapToInt(v -> v.keerIngetaart).sum());
            for (int t = 0; t < 10; t++) {
                w.stapVoorTest();
                Schoten.tick();
            }
            if (Z8SpelKern.bezig(p) || w.dingen() != 0) {
                fout.add("not cleaned up: " + w.dingen());
            }
            if (Lintjes.aantal(p) != 0) {
                fout.add("ribbons for standing still: " + Lintjes.aantal(p));
            }
        } finally {
            SpelPlekken.testWeg();
            blokken.forEach(b -> sl.setBlock(b, Blocks.AIR.defaultBlockState(), 2));
            los(helper, m);
        }
        helper.assertTrue(fout.isEmpty(), fout.size() + ": " + String.join("; ", fout.subList(0, Math.min(8, fout.size()))));
        helper.succeed();
    }
}
