package nl.juiced.guhs.feature.vadsrijk.zone8.wereld;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.locale.Language;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import nl.juiced.guhs.feature.vadsrijk.biomen.VadsrijkBiomen;
import nl.juiced.guhs.feature.vadsrijk.indeling.VadsrijkZones;
import nl.juiced.guhs.feature.vadsrijk.kern.Gebieden;
import nl.juiced.guhs.feature.vadsrijk.kern.wereld.KaartFeature;
import nl.juiced.guhs.gametest.GuhTest;

/**
 * Zone 8 "Het Ridderrijk" (batch z8_wereld): every tile of the zone and of the strip is in the map pack; chunks of the four castles, the
 * field and the strip place and hold what they should; every spot lies in the box (or the strip) and stands on real ground; areas,
 * biomes and names are there. Run: {@code runGameTestServer -Pgt=Z8Wereld}.
 */
public class Z8WereldGameTests {
    private static final String B = "z8_wereld";
    private static final int TX0 = 71, TX1 = 90, TZ0 = -13, TZ1 = 1;
    /** Spots that are no stand place: on the water, on a wall, inside a block (poi8.GEEN_SNAP). */
    private static final List<String> GEEN_STAND = List.of("z8_anker_", "z8_vaandel_", "z8_tuin_", "z8_zwaan_rond", "z8_ronde_tafel", "z8_riviermond", "z8_terugportaal",
            "z8_vijfde_vaandel", "z8_kampvuur_", "z8_post_boot_instap", "z8_lange_baan_eind");

    private static boolean stand(String id) {
        return GEEN_STAND.stream().noneMatch(id::startsWith);
    }

    /** Places one map chunk far away, as KaartFeature does, and gives its corner. */
    private static BlockPos zet(ServerLevel sl, BlockPos plek, int cx, int cz) {
        int tx = Math.floorDiv(plek.getX(), 64), tz = Math.floorDiv(plek.getZ(), 64);
        int lcx = Math.floorMod(plek.getX(), 64) / 16, lcz = Math.floorMod(plek.getZ(), 64) / 16;
        StructureTemplate t = KaartFeature.tegel(sl, tx, tz).orElseThrow();
        sl.getChunk(cx, cz);
        int x0 = cx * 16, z0 = cz * 16;
        StructurePlaceSettings s = new StructurePlaceSettings().setBoundingBox(new BoundingBox(x0, sl.getMinY(), z0, x0 + 15, sl.getMaxY(), z0 + 15)).setIgnoreEntities(true).setKnownShape(true);
        BlockPos hoek = new BlockPos(x0 - lcx * 16, 0, z0 - lcz * 16);
        t.placeInWorld(sl, hoek, hoek, s, sl.getRandom(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        return new BlockPos(x0, 0, z0);
    }

    private static int tel(ServerLevel sl, BlockPos hoek, String woord) {
        int n = 0;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int y = 48; y < 180; y++) {
            for (int x = 0; x < 16; x++) {
                for (int z = 0; z < 16; z++) {
                    BlockState st = sl.getBlockState(m.set(hoek.getX() + x, y, hoek.getZ() + z));
                    if (BuiltInRegistries.BLOCK.getKey(st.getBlock()).getPath().contains(woord)) {
                        n++;
                    }
                }
            }
        }
        return n;
    }

    @GuhTest(template = "empty", batch = B, timeoutTicks = 600)
    public static void zone8Laadt(GameTestHelper helper) {
        ServerLevel sl = helper.getLevel();
        int n = 0;
        List<String> weg = new ArrayList<>();
        for (int tx = 67; tx <= TX1; tx++) {
            for (int tz = TZ0; tz <= TZ1; tz++) {
                if (tx < TX0 && tz > -2) {
                    continue;                       // (the strip: x 4288..4543, z -832..-65)
                }
                Optional<StructureTemplate> t = KaartFeature.tegel(sl, tx, tz);
                if (t.isEmpty()) {
                    weg.add(tx + "," + tz);
                }
                n++;
                KaartFeature.vergeet(sl, tx, tz);
            }
        }
        helper.assertTrue(weg.isEmpty() && n == 20 * 15 + 4 * 12, n + " tiles, missing " + weg);
        Map<String, BlockPos> wat = Map.of("brick", new BlockPos(4850, 0, -108), "concrete", new BlockPos(5640, 0, -270), "spruce", new BlockPos(4740, 0, -600),
                "quartz", new BlockPos(5570, 0, -670), "packed_mud", new BlockPos(5114, 0, -351), "sandstone", new BlockPos(4420, 0, -709));
        int cx = 21100;
        for (Map.Entry<String, BlockPos> e : wat.entrySet()) {
            BlockPos h = zet(sl, e.getValue(), cx, 21000);
            cx += 3;
            int k = tel(sl, h, e.getKey());
            helper.assertTrue(k > 60, e.getKey() + " at " + e.getValue().toShortString() + ": " + k);
        }
        helper.succeed();
    }

    /** Every spot: in the box or the strip, and (stand spots) real ground under it and two free cells. */
    @GuhTest(template = "empty", batch = B, timeoutTicks = 1200)
    public static void plekkenStaan(GameTestHelper helper) {
        helper.assertTrue(Z8WereldPlekken.GEBOUWD, "poi8.py wrote the spots from the real tiles");
        ServerLevel sl = helper.getLevel();
        List<String> fout = new ArrayList<>();
        Map<Long, BlockPos> geplaatst = new java.util.HashMap<>();
        int cx = 21300;
        for (Map.Entry<String, BlockPos> e : Z8WereldPlekken.ALLE.entrySet()) {
            BlockPos p = e.getValue();
            boolean nl = e.getKey().startsWith("z8_nl_");
            if (nl ? p.getX() < 4330 || p.getX() > 4543 : VadsrijkZones.zoneVan(p.getX(), p.getY(), p.getZ()) != VadsrijkZones.Zone.Z8) {
                fout.add(e.getKey() + " outside: " + p.toShortString());
            }
            if (!stand(e.getKey())) {
                continue;
            }
            long sleutel = (long) Math.floorDiv(p.getX(), 16) << 32 ^ (Math.floorDiv(p.getZ(), 16) & 0xffffffffL);
            BlockPos h = geplaatst.get(sleutel);
            if (h == null) {
                h = zet(sl, p, cx, 21040);
                cx += 2;
                geplaatst.put(sleutel, h);
            }
            BlockPos q = h.offset(Math.floorMod(p.getX(), 16), p.getY(), Math.floorMod(p.getZ(), 16));
            BlockState in = sl.getBlockState(q), onder = sl.getBlockState(q.below()), boven = sl.getBlockState(q.above());
            boolean vloer = !onder.getCollisionShape(sl, q.below()).isEmpty() || !in.getCollisionShape(sl, q).isEmpty();
            boolean vrij = in.getCollisionShape(sl, q).isEmpty() || in.getCollisionShape(sl, q).max(net.minecraft.core.Direction.Axis.Y) <= 0.75;
            if (!vloer || !vrij || !boven.getCollisionShape(sl, q.above()).isEmpty() || in.is(Blocks.WATER)) {
                fout.add(e.getKey() + " " + p.toShortString() + ": " + onder.getBlock() + " / " + in.getBlock() + " / " + boven.getBlock());
            }
        }
        helper.assertTrue(fout.isEmpty(), fout.size() + ": " + fout);
        helper.succeed();
    }

    @GuhTest(template = "empty", batch = B)
    public static void gebiedenEnBiomen(GameTestHelper helper) {
        Language taal = Language.getInstance();
        for (Z8WereldPlekken.Gebied g : Z8WereldPlekken.GEBIEDEN) {
            helper.assertTrue(VadsrijkBiomen.IDS.contains(g.biome()), "biome id " + g.biome());
            helper.assertTrue(taal.has("biome.guhs.vadsrijk_" + g.biome()) && taal.has(g.naamKey()) && Gebieden.van(g.id()) != null, "names of " + g.id());
            helper.assertTrue(g.minLevel() >= 74 && g.maxLevel() <= 82, "levels 74-82: " + g.id());
        }
        String[][] bio = {{"4740", "-600", "ridderrijk_hert"}, {"5560", "-670", "ridderrijk_zwaan"}, {"4850", "-70", "ridderrijk_beer"}, {"5650", "-270", "ridderrijk_das"},
                {"5180", "-405", "ridderrijk_veld"}, {"5330", "-300", "ridderrijk_kroonheuvel"}, {"4560", "-640", "ridderrijk_hertenbos"}, {"5800", "100", "ridderrijk_kust"}};
        for (String[] b : bio) {
            String id = VadsrijkBiomen.id(Integer.parseInt(b[0]), 64, Integer.parseInt(b[1]));
            helper.assertTrue(b[2].equals(id), "biome at " + b[0] + "," + b[1] + ": " + id);
        }
        for (int x = 4544; x <= 5823; x += 37) {
            for (int z = -832; z <= 127; z += 31) {
                helper.assertTrue(VadsrijkBiomen.id(x, 64, z).startsWith("ridderrijk"), "no placeholder biome at " + x + "," + z);
            }
        }
        helper.succeed();
    }
}
