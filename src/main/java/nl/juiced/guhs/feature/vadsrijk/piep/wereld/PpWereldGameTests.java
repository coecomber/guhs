package nl.juiced.guhs.feature.vadsrijk.piep.wereld;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.phys.shapes.VoxelShape;
import nl.juiced.guhs.feature.vadsrijk.indeling.Barrieres;
import nl.juiced.guhs.feature.vadsrijk.indeling.GrauweNevel;
import nl.juiced.guhs.feature.vadsrijk.indeling.VastelandVorm;
import nl.juiced.guhs.feature.vadsrijk.kern.wereld.KaartFeature;
import nl.juiced.guhs.gametest.GuhTest;

/**
 * Het Piep Paradijs, slice wereld: the real map tiles hold what {@link PpPlekken} promises (every stand spot has a floor and two free
 * blocks, the key blocks are there), the ledge wall is a sheer, tall first face whose ledges lie behind the barrier, and the zone-only
 * deco blocks behave (an open mouse door does not block, the waterfall sheet is no fluid). Reachability on foot + the whole wall:
 * tools/vadsrijk/piep/pp_check.py.
 */
public class PpWereldGameTests {
    private static final String B = "vadsrijk_piep_wereld";
    private static final Map<Long, int[]> GEPLAATST = new HashMap<>();

    /** Places the chunk of world x/z (from its tile) far away (once) and returns its origin there. */
    private static int[] chunk(GameTestHelper helper, int wx, int wz) {
        int wcx = Math.floorDiv(wx, 16), wcz = Math.floorDiv(wz, 16);
        return GEPLAATST.computeIfAbsent(((long) wcx << 32) ^ (wcz & 0xffffffffL), k -> {
            ServerLevel sl = helper.getLevel();
            int tx = Math.floorDiv(wx, 64), tz = Math.floorDiv(wz, 64);
            StructureTemplate t = KaartFeature.tegel(sl, tx, tz).orElse(null);
            helper.assertTrue(t != null, "Paradise tile " + tx + "," + tz + " is in the map");
            int lcx = Math.floorMod(wx, 64) / 16, lcz = Math.floorMod(wz, 64) / 16;
            int n = GEPLAATST.size();
            int cx = 23000 + (n % 24) * 2, cz = 23000 + (n / 24) * 2;
            sl.getChunk(cx, cz);
            int x0 = cx * 16, z0 = cz * 16;
            BoundingBox chunk = new BoundingBox(x0, sl.getMinY(), z0, x0 + 15, sl.getMaxY(), z0 + 15);
            StructurePlaceSettings s = new StructurePlaceSettings().setBoundingBox(chunk).setIgnoreEntities(true).setKnownShape(true);
            BlockPos hoek = new BlockPos(x0 - lcx * 16, 0, z0 - lcz * 16);
            t.placeInWorld(sl, hoek, hoek, s, sl.getRandom(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            KaartFeature.vergeet(sl, tx, tz);
            return new int[] {x0, z0};
        });
    }

    private static BlockPos naar(GameTestHelper helper, int x, int y, int z) {
        int[] c = chunk(helper, x, z);
        return new BlockPos(c[0] + Math.floorMod(x, 16), y, c[1] + Math.floorMod(z, 16));
    }

    private static double top(ServerLevel sl, BlockPos p) {
        VoxelShape v = sl.getBlockState(p).getCollisionShape(sl, p);
        return v.isEmpty() ? 0 : v.max(net.minecraft.core.Direction.Axis.Y);
    }

    @GuhTest(template = "empty", batch = B, timeoutTicks = 1200)
    public static void elkePlekIsEchtEnStaanbaar(GameTestHelper helper) {
        ServerLevel sl = helper.getLevel();
        helper.assertTrue(PpPlekken.ALLE.size() > 150 && PpPlekken.PICKNICK.size() == 8 && PpPlekken.INGANGEN.size() == 3
                && PpPlekken.GEHEIMEN.size() == 3, "counts");
        for (String id : List.of("pp_muisjesplein", "pp_raadhuisje", "pp_molen", "pp_kaasmarkt", "pp_theewijkje", "pp_theetuin", "pp_wortelholletjes",
                "pp_kraamkamer", "pp_wensboom", "pp_blub_oever", "pp_zangkom", "pp_badhuis", "pp_vakantiehoekje", "pp_boomgaard", "pp_paddenstoelen",
                "pp_bloemenvelden", "pp_wolkenweide", "pp_plonsjesrots", "pp_bellendraaknest", "pp_sluierval_grotje")) {
            helper.assertTrue(PpPlekken.plek(id) != null, "contract spot " + id);
        }
        List<String> fout = new ArrayList<>();
        for (Map.Entry<String, BlockPos> e : PpPlekken.ALLE.entrySet()) {
            if (PpPlekken.ANKERS.contains(e.getKey())) {
                continue;
            }
            BlockPos w = e.getValue();
            BlockPos p = naar(helper, w.getX(), w.getY(), w.getZ());
            double voet = top(sl, p);                  // (a slab / carpet in the feet block)
            double onder = top(sl, p.below());
            BlockState water = sl.getBlockState(p.below());
            boolean vloer = voet > 0 && voet <= 0.5 || onder >= 0.4 || !water.getFluidState().isEmpty();
            if (!vloer || voet > 0.5 || top(sl, p.above()) > 0) {
                fout.add(e.getKey() + " " + w.toShortString() + " feet=" + sl.getBlockState(p).getBlock() + " below=" + water.getBlock() + " head="
                        + sl.getBlockState(p.above()).getBlock());
            }
            helper.assertTrue(!VastelandVorm.verboden(w.getX() + 0.5, w.getY(), w.getZ() + 0.5), e.getKey() + " lies in front of the barrier");
        }
        helper.assertTrue(fout.isEmpty(), "stand spots: " + fout);
        // fishing water is water; the mill's sails, the picnic blankets, a hive and a round door are where they should be
        for (String id : PpPlekken.ANKERS) {
            if (id.startsWith("pp_anker_vis_") || id.equals("pp_anker_plonsje")) {
                BlockPos w = PpPlekken.plek(id);
                helper.assertTrue(!sl.getBlockState(naar(helper, w.getX(), 62, w.getZ())).getFluidState().isEmpty(), id + " is water");
            }
        }
        for (String id : PpPlekken.PICKNICK) {
            BlockPos w = PpPlekken.plek(id);
            helper.assertTrue(naam(sl, naar(helper, w.getX(), w.getY(), w.getZ() - 2)).equals("park_picknickkleed"), id + ": a blanket 2 north");
        }
        for (int i = 1; i <= 3; i++) {
            BlockPos w = PpPlekken.plek("pp_bijenkorf_" + i);
            boolean korf = false;
            for (int dy = -2; dy <= 3; dy++) {
                korf |= naam(sl, naar(helper, w.getX(), w.getY() + dy, w.getZ() - 1)).equals("bee_nest");
            }
            helper.assertTrue(korf, "hive " + i);
        }
        helper.succeed();
    }

    private static String naam(ServerLevel sl, BlockPos p) {
        return BuiltInRegistries.BLOCK.getKey(sl.getBlockState(p).getBlock()).getPath();
    }

    /**
     * The inside of the mountain ring, 24 directions: the first face is sheer and tall (no climbing it with a double C-leap or any
     * mount's jump) and every ledge above it is behind the barrier, which holds at any height.
     */
    @GuhTest(template = "empty", batch = B, timeoutTicks = 1200)
    public static void ringwandBlijftDicht(GameTestHelper helper) {
        ServerLevel sl = helper.getLevel();
        try {
            GrauweNevel.aan = false;
            GrauweNevel.paradijsOpen = true;
            for (int i = 0; i < 24; i++) {
                double a = Math.PI * 2 * (i + 0.5) / 24, ux = Math.cos(a), uz = Math.sin(a);
                double r = 200;
                while (true) {                                       // the cliff edge in this direction
                    double[] m = VastelandVorm.ring(PpPlekken.MIDDEN_X + ux * r, PpPlekken.MIDDEN_Z + uz * r);
                    if (m[0] > m[1]) {
                        break;
                    }
                    r += 0.25;
                }
                int vx = (int) Math.floor(PpPlekken.MIDDEN_X + ux * (r - 18)), vz = (int) Math.floor(PpPlekken.MIDDEN_Z + uz * (r - 18));
                int wx = (int) Math.floor(PpPlekken.MIDDEN_X + ux * (r + 1.5)), wz = (int) Math.floor(PpPlekken.MIDDEN_Z + uz * (r + 1.5));
                boolean gang = false;
                for (VastelandVorm.Gang g : VastelandVorm.GANGEN) {
                    for (int d = -14; d <= 14; d += 4) {
                        gang |= g.bevat(wx - uz * d, 64, wz + ux * d);
                    }
                }
                if (gang) {
                    continue;
                }
                int voet = hoogte(sl, helper, vx, vz), wand = hoogte(sl, helper, wx, wz);
                helper.assertTrue(voet < 96 && wand - voet >= 14, "direction " + i + ": the wall at " + wx + "," + wz + " is " + wand + ", its foot " + voet);
                for (double d : new double[] {4.5, 8, 14, 22, 40, 80}) {
                    for (int y : new int[] {66, 80, 100, 130, 170, 240}) {
                        double x = PpPlekken.MIDDEN_X + ux * (r + d), z = PpPlekken.MIDDEN_Z + uz * (r + d);
                        helper.assertTrue(!Barrieres.vrij(x, y, z), "the ledges are behind the barrier: " + x + " " + y + " " + z);
                    }
                }
                helper.assertTrue(Barrieres.vrij(vx, 72, vz), "the foot of the wall is free: " + vx + "," + vz);
            }
        } finally {
            GrauweNevel.aan = true;
            GrauweNevel.paradijsOpen = GrauweNevel.PARADIJS_OPEN;
        }
        helper.succeed();
    }

    /** The top ground y of a column (no leaves, logs, plants). */
    private static int hoogte(ServerLevel sl, GameTestHelper helper, int x, int z) {
        for (int y = 235; y > 50; y--) {
            BlockPos p = naar(helper, x, y, z);
            String n = naam(sl, p);
            if (top(sl, p) >= 1 && !n.contains("leaves") && !n.contains("log")) {
                return y;
            }
        }
        return 0;
    }

    @GuhTest(template = "empty", batch = B)
    public static void paradijsBlokjes(GameTestHelper helper) {
        ServerLevel sl = helper.getLevel();
        BlockPos p = helper.absolutePos(new BlockPos(1, 2, 1));
        for (String k : PpBlokken.KLEUREN) {
            Block b = BuiltInRegistries.BLOCK.getValue(Identifier.fromNamespaceAndPath("guhs", "pp_" + k + "_muizen_deur"));
            helper.assertTrue(b instanceof DoorBlock, "round door " + k);
            BlockState dicht = b.defaultBlockState(), open = dicht.setValue(DoorBlock.OPEN, true);
            helper.assertTrue(!dicht.getCollisionShape(sl, p).isEmpty() && open.getCollisionShape(sl, p).isEmpty(), "an open round door is passable");
        }
        BlockState w = PpBlokken.WATERVAL.get().defaultBlockState();
        helper.assertTrue(w.getFluidState().isEmpty() && w.getCollisionShape(sl, p).isEmpty(), "the waterfall sheet is no fluid and no wall");
        helper.assertTrue(!PpBlokken.HANGMAT.get().defaultBlockState().getCollisionShape(sl, p).isEmpty(), "you can lie on a hammock");
        helper.succeed();
    }
}
