package nl.juiced.guhs.feature.vadsrijk.zone10.hallen;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import nl.juiced.guhs.feature.vadsrijk.kern.wereld.KaartFeature;
import nl.juiced.guhs.feature.vadsrijk.zone10.Z10Ids;
import nl.juiced.guhs.feature.vadsrijk.zone10.wereld.Z10WereldPlekken;
import nl.juiced.guhs.gametest.GuhTest;

/**
 * Zone 10 hal 5 "De Kristalkathedraal" (slice hal5; tools/vadsrijk/zone10/hal_5.py): the hall as it is in the map tiles. The anchors of
 * {@code plekken/hal5.json} lie in their areas (the arena of the heart fight on the platform = De Hartbrug, the giant's bed = its boss
 * area, the stage and the drill towers in the wild cathedral, steentjes 13..15 in hall 5, Het Laatste Kampvuur a rest area); in the tiles
 * the two campfires are campfire blocks, the arena of the heart (radius 14 round {@code zone10_hartplatform}, the wezens slice's
 * Bergeshart) is a flat free floor, the Kristalstemmen crystals stand on their anchors and the chasm still holds its still lava.
 */
public class Z10Hal5GameTests {
    private static final String B = "z10_hal5";

    @GuhTest(template = "empty", batch = B, timeoutTicks = 400)
    public static void kathedraal(GameTestHelper helper) {
        List<String> fout = new ArrayList<>();
        String[][] in = {{"zone10_hartplatform", "zone10_hartbrug"}, {"zone10_hartbrug", "zone10_hartbrug"}, {"zone10_reuzenbed", "zone10_reuzenbed"},
                {"zone10_kathedraal", "zone10_kathedraal"}, {"zone10_kristalstemmen", "zone10_kathedraal"}, {"zone10_zuiltrap", "zone10_kathedraal"},
                {"zone10_boortoren_1", "zone10_kathedraal"}, {"zone10_boortoren_2", "zone10_kathedraal"}, {"zone10_boortoren_3", "zone10_kathedraal"},
                {"zone10_laatste_vuur", "zone10_laatste_vuur"}, {"zone10_kampvuur_laatste_vuur", "zone10_laatste_vuur"}, {"zone10_gal_56", "zone10_gal_56"}};
        for (String[] t : in) {
            BlockPos b = Z10WereldPlekken.plek(t[0]);
            Z10WereldPlekken.Gebied g = b == null ? null : Z10WereldPlekken.gebied(b.getX() + 0.5, b.getY() + 0.5, b.getZ() + 0.5);
            eis(fout, t[0] + " in " + t[1] + ": " + (g == null ? "-" : g.id()), g != null && g.id().equals(t[1]));
        }
        for (int n = 1; n <= 7; n++) {
            eis(fout, "kristal " + n, Z10WereldPlekken.plek("zone10_kristal_" + n) != null);
        }
        for (int n = 13; n <= 15; n++) {
            BlockPos b = Z10WereldPlekken.plek(Z10Ids.steentjeVlag(n));
            eis(fout, "steentje " + n + " in hall 5", b != null && Z10WereldPlekken.hal(b.getX() + 0.5, b.getY() + 0.5, b.getZ() + 0.5) == 5);
        }
        BlockPos balkon = Z10WereldPlekken.plek("zone10_hartbalkon");
        eis(fout, "Het Hartbalkon is high up (" + balkon + ")", balkon != null && balkon.getY() > 140);
        Tegels t = new Tegels(helper.getLevel());
        for (String id : List.of("zone10_kampvuur_kathedraal", "zone10_kampvuur_laatste_vuur")) {
            BlockPos b = Z10WereldPlekken.plek(id);
            eis(fout, id + " is a campfire", b != null && t.blok(b).getBlock() instanceof CampfireBlock);
        }
        // the arena of the heart fight: a flat floor at the anchor's height, nothing in the way (r 14, 16 directions)
        BlockPos a = Z10WereldPlekken.plek("zone10_hartplatform");
        int vrij = 0, alle = 0;
        if (a != null) {
            for (int r = 0; r <= 13; r += 3) {
                for (int h = 0; h < 16; h++) {
                    double hoek = Math.PI * 2 * h / 16;
                    BlockPos p = a.offset((int) Math.round(Math.cos(hoek) * r), 0, (int) Math.round(Math.sin(hoek) * r));
                    alle++;
                    if (!t.blok(p.below()).isAir() && t.blok(p).isAir() && t.blok(p.above()).isAir()) {
                        vrij++;
                    }
                }
            }
        }
        eis(fout, "the heart's arena is flat and free: " + vrij + "/" + alle, alle > 0 && vrij == alle);
        for (int n = 1; n <= 7; n++) {
            BlockPos k = Z10WereldPlekken.plek("zone10_kristal_" + n);
            eis(fout, "kristal " + n + " stands on its anchor", k != null && (!t.blok(k.above(3).east()).isAir() || !t.blok(k.above(3).west()).isAir()
                    || !t.blok(k.above(3).north()).isAir() || !t.blok(k.above(3).south()).isAir()));
        }
        BlockPos br = Z10WereldPlekken.plek("zone10_hartbrug");
        eis(fout, "the chasm under the bridge still holds lava", br != null && t.blok(new BlockPos(br.getX() - 12, 8, br.getZ() - 30)).is(Blocks.LAVA));
        helper.assertTrue(fout.isEmpty(), fout.size() + ": " + fout);
        helper.succeed();
    }

    private static void eis(List<String> fout, String wat, boolean ok) {
        if (!ok) {
            fout.add(wat);
        }
    }

    /** Reads blocks of the map tiles: places the chunk of a world x/z (from its tile) far away once and looks there. */
    private static final class Tegels {
        private final ServerLevel sl;
        private final Map<Long, BlockPos> geplaatst = new HashMap<>();

        Tegels(ServerLevel sl) {
            this.sl = sl;
        }

        BlockState blok(BlockPos w) {
            int tx = Math.floorDiv(w.getX(), 64), tz = Math.floorDiv(w.getZ(), 64);
            int lcx = Math.floorMod(w.getX(), 64) / 16, lcz = Math.floorMod(w.getZ(), 64) / 16;
            long sleutel = (((long) tx * 4 + lcx) << 32) ^ ((tz * 4L + lcz) & 0xffffffffL);
            BlockPos o = geplaatst.computeIfAbsent(sleutel, k -> plaats(tx, tz, lcx, lcz));
            if (o == null) {
                return Blocks.VOID_AIR.defaultBlockState();
            }
            return sl.getBlockState(o.offset(Math.floorMod(w.getX(), 16), w.getY(), Math.floorMod(w.getZ(), 16)));
        }

        private BlockPos plaats(int tx, int tz, int lcx, int lcz) {
            StructureTemplate t = KaartFeature.tegel(sl, tx, tz).orElse(null);
            if (t == null) {
                return null;
            }
            int cx = 24000 + (Math.floorMod(tx, 32) * 4 + lcx) * 2, cz = 24000 + (Math.floorMod(tz, 32) * 4 + lcz) * 2;
            sl.getChunk(cx, cz);
            int x0 = cx * 16, z0 = cz * 16;
            BoundingBox chunk = new BoundingBox(x0, sl.getMinY(), z0, x0 + 15, sl.getMaxY(), z0 + 15);
            StructurePlaceSettings s = new StructurePlaceSettings().setBoundingBox(chunk).setIgnoreEntities(true).setKnownShape(true);
            BlockPos hoek = new BlockPos(x0 - lcx * 16, 0, z0 - lcz * 16);
            t.placeInWorld(sl, hoek, hoek, s, sl.getRandom(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            KaartFeature.vergeet(sl, tx, tz);
            return new BlockPos(x0, 0, z0);
        }
    }
}
