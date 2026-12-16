package nl.juiced.guhs.feature.guhscape.wereld.lader;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import nl.juiced.guhs.feature.guhscape.kern.GsPad;
import nl.juiced.guhs.gametest.GuhTest;

/**
 * Game tests of golf 5 (stapjes; {@code -Pgt=GsStapjesGameTests}):
 * <ul>
 *   <li>{@link #bereikVoorNa}: the reachability scan of the whole world package, raw and with the lader's stapjes; both reports are
 *   written next to the test server ({@code guhscape_bereik_rauw.md}, {@code guhscape_bereik_stapjes.md}); the stapjes must open up
 *   the Koeienwei and shut nothing.</li>
 *   <li>{@link #stapjesInDeWereld}: a Koeienwei cell placed in the test level with the pass: the tredes (stairs) stand where the
 *   pass says, and GsPad on the real blocks walks from the low tile up onto each and back.</li>
 * </ul>
 */
public class GsStapjesGameTests {
    private static final String BATCH = "gs_stapjes";

    private static void log(GameTestHelper h, String s) {
        h.getLevel().getServer().sendSystemMessage(Component.literal("[gs_stapjes] " + s));
    }

    @GuhTest(template = "empty", batch = BATCH, timeoutTicks = 400)
    public static void bereikVoorNa(GameTestHelper h) throws Exception {
        GsWereldPakket p = GsPlekken.pakket();
        h.assertTrue(p != null && p.raam != null, "the world package is there");
        var server = h.getLevel().getServer();
        long t0 = System.currentTimeMillis();
        GsPakketBlik rauw = new GsPakketBlik(server, p);
        GsBereik.Uitslag voor = GsBereik.scan(rauw, p, "rauw (wereld v4 zoals aangeleverd)");
        long t1 = System.currentTimeMillis();
        GsBereik.Uitslag na = GsBereik.scan(rauw.metStapjes(), p, "met stapjes van de lader");
        long t2 = System.currentTimeMillis();
        log(h, voor.kort().get(0) + " (" + (t1 - t0) + " ms)");
        log(h, na.kort().get(0) + " (" + (t2 - t1) + " ms)");
        // the stapjes per gebied (and per kind of floor they lead onto)
        List<GsWereldPakket.Gebied> gebieden = new java.util.ArrayList<>(p.gebieden);
        gebieden.sort((g1, g2) -> Long.compare((long) (g1.x1() - g1.x0() + 1) * (g1.z1() - g1.z0() + 1), (long) (g2.x1() - g2.x0() + 1) * (g2.z1() - g2.z0() + 1)));
        Map<String, Integer> perGebied = new java.util.TreeMap<>(), perPlaat = new java.util.TreeMap<>();
        GsPakketBlik met = rauw.metStapjes();
        int totaal = 0;
        for (long c : p.cellen()) {
            for (Map.Entry<BlockPos, BlockState> e : met.stapjesVan(GsWereldPakket.celI(c), GsWereldPakket.celJ(c)).entrySet()) {
                perGebied.merge(GsBereik.gebiedVan(gebieden, e.getKey().getX(), e.getKey().getZ()), 1, Integer::sum);
                perPlaat.merge(net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(e.getValue().getBlock()).getPath(), 1, Integer::sum);
                totaal++;
            }
        }
        na.aanhangsel.add("");
        na.aanhangsel.add("## Stapjes van de lader: " + totaal + " blokken veranderd (" + (GsStapjes.ELKE_TEGEL ? "elke tegel" : "een trede per " + (GsStapjes.AFSTAND + 1) + "+ tegels") + ")");
        na.aanhangsel.add("Per blok: " + perPlaat);
        na.aanhangsel.add("");
        perGebied.forEach((g, n) -> na.aanhangsel.add("- " + g + ": " + n));
        log(h, totaal + " stapjes: " + perPlaat);
        Path dir = server.getServerDirectory().toAbsolutePath();
        voor.schrijf(dir.resolve("guhscape_bereik_rauw.md"));
        na.schrijf(dir.resolve("guhscape_bereik_stapjes.md"));
        for (Map.Entry<String, String> e : GsBereik.vergelijk(voor, na).entrySet()) {
            log(h, "  " + e.getKey() + ": " + e.getValue());
        }
        log(h, "reports: " + dir.toAbsolutePath());
        GsBereik.Telling kv = voor.gebied("Koeienwei"), kn = na.gebied("Koeienwei");
        h.assertTrue(kn.natuurWeg < kv.natuurWeg || kv.natuurWeg == 0, "the Koeienwei opens up: " + kv.natuurWeg + " -> " + kn.natuurWeg);
        h.assertTrue(na.totaal.natuurWeg <= voor.totaal.natuurWeg && na.plekkenWeg <= voor.plekkenWeg && na.metOvergangen >= voor.metOvergangen,
                "the stapjes shut nothing: natuur " + voor.totaal.natuurWeg + " -> " + na.totaal.natuurWeg + ", plekken " + voor.plekkenWeg + " -> " + na.plekkenWeg);
        h.succeed();
    }

    @GuhTest(template = "empty", batch = BATCH, timeoutTicks = 400)
    public static void stapjesInDeWereld(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        GsWereldPakket p = GsPlekken.pakket();
        h.assertTrue(p != null, "the world package is there");
        GsPakketBlik blik = new GsPakketBlik(level.getServer(), p).metStapjes();
        // the Koeienwei cell with the most stapjes
        int bi = 0, bj = 0;
        Map<BlockPos, BlockState> beste = Map.of();
        for (int i = 13; i <= 14; i++) {
            for (int j = 17; j <= 18; j++) {
                Map<BlockPos, BlockState> s = blik.stapjesVan(i, j);
                if (s.size() > beste.size()) {
                    beste = s;
                    bi = i;
                    bj = j;
                }
            }
        }
        h.assertTrue(!beste.isEmpty(), "the Koeienwei cells have stapjes");
        BlockPos doel = h.absolutePos(BlockPos.ZERO).offset(9000, 0, 9000);
        doel = new BlockPos(doel.getX() & ~15, 0, doel.getZ() & ~15);
        BlockPos schuif = new BlockPos(doel.getX() - p.x0(bi), 0, doel.getZ() - p.z0(bj));
        for (int[] s : GsWereldLader.plakken(p, bi, bj)) {
            GsWereldLader.plaatsPlak(level, p, bi, bj, s, schuif, true);
        }
        boolean was = GsStapjes.aan;
        GsStapjes.aan = true;
        int n = GsStapjes.zet(level, p, bi, bj, schuif);
        GsStapjes.aan = was;
        h.assertTrue(n == beste.size(), "the lader puts the pass's changes: " + n + " / " + beste.size());
        int treden = 0, goed = 0, loopt = 0, binnen = 0;
        GsPad.Raster r = new GsPad.Raster(level);
        for (Map.Entry<BlockPos, BlockState> e : beste.entrySet()) {
            if (!(e.getValue().getBlock() instanceof StairBlock)) {
                continue;   // (a tuft of grass taken off the step)
            }
            treden++;
            BlockPos w = e.getKey().offset(schuif);
            goed += level.getBlockState(w).equals(e.getValue()) ? 1 : 0;
            // the low tile in front of the stair steps up onto it (only away from the cell's border: no neighbour cells here)
            BlockPos k = e.getKey();
            if (k.getX() <= p.x0(bi) + 1 || k.getX() >= p.x0(bi) + p.maatX - 2 || k.getZ() <= p.z0(bj) + 1 || k.getZ() >= p.z0(bj) + p.maatZ - 2) {
                continue;
            }
            binnen++;
            Direction f = e.getValue().getValue(StairBlock.FACING);
            BlockPos laag = w.relative(f.getOpposite());
            BlockPos q = r.stap(laag, f.getStepX(), f.getStepZ());
            loopt += w.above().equals(q) && r.stap(w.above(), -f.getStepX(), -f.getStepZ()) != null ? 1 : 0;
        }
        log(h, "cell " + bi + "," + bj + ": " + beste.size() + " changes, " + treden + " tredes, " + goed + " in place, " + loopt + "/" + binnen
                + " (away from the border) walkable up and down; e.g. " + List.copyOf(beste.keySet()).subList(0, Math.min(3, beste.size())));
        h.assertTrue(treden > 0 && goed == treden, "every trede is a stair in the world: " + goed + " / " + treden);
        h.assertTrue(loopt == binnen, "every trede is walked up and down: " + loopt + " / " + binnen);
        h.succeed();
    }
}
