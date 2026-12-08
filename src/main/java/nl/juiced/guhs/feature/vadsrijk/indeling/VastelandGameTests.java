package nl.juiced.guhs.feature.vadsrijk.indeling;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.locale.Language;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import nl.juiced.guhs.feature.vadsrijk.kern.wereld.KaartFeature;
import nl.juiced.guhs.gametest.GuhTest;

/**
 * 1.11 Het Grote Vasteland (tools/vadsrijk/vasteland): one focused test. The map holds the placeholder mainland tiles (the
 * Vadsstroom bridge, the paradise's west tunnel, De Holle Berg's lake and lava) and their chunks place with the right blocks; the
 * barrier makes the mainland one free area (the no-man's-land between zone 6 and 7, the basin, the tunnels) but keeps everybody
 * off the paradise ring and out of the Keizerzone; the sea filler covers the new sea edge.
 */
public class VastelandGameTests {
    private static final String B = "vadsrijk_vasteland";

    /** Places the chunk of world x/z (from its tile) far away and counts the blocks whose id contains one of the words. */
    private static int[] tel(GameTestHelper helper, int wx, int wz, int y0, int y1, String... woorden) {
        ServerLevel sl = helper.getLevel();
        int tx = Math.floorDiv(wx, 64), tz = Math.floorDiv(wz, 64);
        int lcx = Math.floorMod(wx, 64) / 16, lcz = Math.floorMod(wz, 64) / 16;
        StructureTemplate t = KaartFeature.tegel(sl, tx, tz).orElse(null);
        helper.assertTrue(t != null, "mainland tile " + tx + "," + tz + " is in the map");
        int cx = 22000 + lcx * 2, cz = 22000 + lcz * 2;
        sl.getChunk(cx, cz);
        int x0 = cx * 16, z0 = cz * 16;
        BoundingBox chunk = new BoundingBox(x0, sl.getMinY(), z0, x0 + 15, sl.getMaxY(), z0 + 15);
        StructurePlaceSettings s = new StructurePlaceSettings().setBoundingBox(chunk).setIgnoreEntities(true).setKnownShape(true);
        BlockPos hoek = new BlockPos(x0 - lcx * 16, 0, z0 - lcz * 16);
        t.placeInWorld(sl, hoek, hoek, s, sl.getRandom(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        KaartFeature.vergeet(sl, tx, tz);
        int[] n = new int[woorden.length];
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int y = y0; y < y1; y++) {
            for (int x = 0; x < 16; x++) {
                for (int z = 0; z < 16; z++) {
                    String id = BuiltInRegistries.BLOCK.getKey(sl.getBlockState(m.set(x0 + x, y, z0 + z)).getBlock()).getPath();
                    for (int i = 0; i < woorden.length; i++) {
                        if (id.contains(woorden[i])) {
                            n[i]++;
                        }
                    }
                }
            }
        }
        return n;
    }

    @GuhTest(template = "empty", batch = B, timeoutTicks = 400)
    public static void vastelandLaadtEnSluit(GameTestHelper helper) {
        // 1. tiles: the Vadsstroom bridge (stone bricks over water), the west tunnel (lined, lit), a closed Keizer gate (iron bars)
        int[] brug = tel(helper, 3880, -1390, 50, 80, "stone_brick", "water");
        helper.assertTrue(brug[0] > 20 && brug[1] > 300, "the Vadsstroom bridge chunk: stone bricks " + brug[0] + ", water " + brug[1]);
        int[] tunnel = tel(helper, 4552, -1400, 58, 80, "stone_brick", "sea_lantern", "water");
        helper.assertTrue(tunnel[0] > 30 && tunnel[1] >= 1 && tunnel[2] > 10,
                "the west tunnel chunk: stone bricks " + tunnel[0] + ", lights " + tunnel[1] + ", culvert water " + tunnel[2]);
        // [z10 land] the old Keizer placeholder gate is gone; De Holle Berg is hollow: the lake of De Glimgrot (still water y <= 56)
        // and the lava of De Kristalkathedraal's chasm (still lava y 6..11) are in the tiles
        int[] meer = tel(helper, 5299, -2614, 45, 57, "water");
        helper.assertTrue(meer[0] > 300, "De Glimgrot's lake: water " + meer[0]);
        int[] kloof = tel(helper, 5020, -3232, 5, 12, "lava");
        helper.assertTrue(kloof[0] > 300, "De Kristalkathedraal's chasm: lava " + kloof[0]);
        // [113-land] the hidden west entrance: a waterfall curtain in front of the mouth (above the walkway); the no-man's-land
        // spots are built (the caravan rest's campfire + tent, the bridge-keeper's cottage door + chimney)
        int[] gordijn = tel(helper, 4446, -1400, 66, 76, "water");
        helper.assertTrue(gordijn[0] > 20, "the west mouth's waterfall curtain: water " + gordijn[0]);
        int[] rust = tel(helper, 3698, -1236, 60, 75, "campfire", "barrel");
        helper.assertTrue(rust[0] >= 1 && rust[1] >= 3, "the caravan rest: campfire " + rust[0] + ", crates " + rust[1]);
        int[] stal = tel(helper, 3658, -1300, 60, 85, "hay_block", "dark_oak_stairs");
        helper.assertTrue(stal[0] >= 3 && stal[1] > 20, "the Pluimguh stable: hay " + stal[0] + ", roof " + stal[1]);
        int[] huis = tel(helper, 3896, -1361, 60, 85, "spruce_door", "bricks");
        helper.assertTrue(huis[0] >= 2 && huis[1] > 4, "the bridge-keeper's cottage: door " + huis[0] + ", chimney " + huis[1]);
        // 2. the barrier: one free mainland, a forbidden ring + Keizerzone (the shape itself: Grauwe nevel off, paradise open)
        helper.assertTrue(Barrieres.vrij(3880, 67, -1390), "the Vadsstroom bridge (no-man's-land) is free");
        helper.assertTrue(Barrieres.vrij(4000, 66, -1300), "the no-man's-land between zone 6 and 7 is free");
        helper.assertTrue(Barrieres.vrij(3730, 70, -760) && Barrieres.vrij(3840, 64, -1828), "zone 6 and zone 7 stay free");
        try {
            GrauweNevel.aan = false;
            GrauweNevel.paradijsOpen = true;
            helper.assertTrue(Barrieres.vrij(5200, 70, -480) && Barrieres.vrij(5480, 76, -2280), "kieszone A and B are land");
            helper.assertTrue(Barrieres.vrij(4950, 66, -1250), "the paradise basin is open land");
            helper.assertTrue(Barrieres.vrij(4550, 66, -1399) && Barrieres.vrij(4950, 77, -1000), "inside both tunnels is open");
            helper.assertTrue(Barrieres.vrij(5170, 115, -1730), "the pass is open");
        } finally {
            GrauweNevel.aan = true;
            GrauweNevel.paradijsOpen = GrauweNevel.PARADIJS_OPEN;
        }
        // Ronde 19: the Grauwe nevel keeps kieszone A/B out, Het Piep Paradijs is open (its closed state: GrauweNevelGameTests)
        helper.assertTrue(!Barrieres.vrij(5200, 70, -480) && !Barrieres.vrij(5480, 76, -2280), "kieszone A and B lie behind the nevel");
        helper.assertTrue(Barrieres.vrij(4950, 66, -1250) && Barrieres.vrij(4405, 66, -1399), "the paradise and its west entrance are open");
        helper.assertTrue(!Barrieres.vrij(4950, 224, -1774), "the ring's crest is forbidden");
        helper.assertTrue(!Barrieres.vrij(4550, 217, -1399), "the ring above the west tunnel is forbidden");
        helper.assertTrue(!Barrieres.vrij(6250, 146, -3150), "the Keizerzone is forbidden");
        // z10-land: the Keizerzone is the new Keizerrijk ground; De Uitmond, Kaarsvet's cellar, the square outside De Grenspoort and
        // zone10_flank_oost stay outside it (zone 10 / the smuggling route), the mountain itself is not in it
        helper.assertTrue(VastelandVorm.inKeizer(6380, -3640) && VastelandVorm.inKeizer(6000, -3000), "the Keizerrijk is in the Keizerzone");
        helper.assertTrue(!VastelandVorm.inKeizer(5728, -2668) && !VastelandVorm.inKeizer(5752, -2706) && !VastelandVorm.inKeizer(5653, -2926)
                && !VastelandVorm.inKeizer(5715, -2960) && !VastelandVorm.inKeizer(5246, -2371), "De Uitmond, the gate square and the mountain are not");
        helper.assertTrue(!Barrieres.vrij(7100, 62, -1000), "the open sea far off the east coast pushes back");
        helper.assertTrue("keizer".equals(Barrieres.soort(6250, 146, -3150, false))
                && "bergring".equals(Barrieres.soort(4950, 224, -1774, false)), "barrier kinds");
        Language taal = Language.getInstance();
        helper.assertTrue(taal.has("vadsrijk.indeling.barriere.keizer") && taal.has("vadsrijk.indeling.barriere.bergring")
                && taal.has("vadsrijk.indeling.barriere.vasteland") && taal.has("vadsrijk.vasteland.bord.a.1"), "texts");
        // 3. placeholder biomes (names in F3 / on the map): no more "De Zee" on the land
        String[][] bio = {{"4000", "-1300", "vl_niemandsland"}, {"4900", "-1300", "vl_paradijs"}, {"4950", "-1774", "vl_paradijsbergen"},
                {"5200", "-480", "ridderrijk_veld"}, {"5480", "-2280", "holleberg"}, {"5080", "-3200", "holleberg"},   // z10-land: De Holle Berg
                {"5980", "-1250", "boek"}, {"6250", "-3150", "keizerrijk"}};   // z11-land: the Keizerrijk's own biome (Z11Wereld.BIOMEN)
        for (String[] b : bio) {
            String id = nl.juiced.guhs.feature.vadsrijk.biomen.VadsrijkBiomen.id(Integer.parseInt(b[0]), 64, Integer.parseInt(b[1]));
            helper.assertTrue(b[2].equals(id), "biome at " + b[0] + "," + b[1] + ": " + id + " (want " + b[2] + ")");
            helper.assertTrue(taal.has("biome.guhs.vadsrijk_" + b[2]), "biome name " + b[2]);
        }
        helper.assertTrue(!nl.juiced.guhs.feature.vadsrijk.biomen.VadsrijkBiomen.id(7100, 64, -1000).startsWith("vl_"), "the sea stays sea");
        // 4. the sea filler reaches the new sea edge (north of the Keizerzone, east of the continent)
        helper.assertTrue(ZeeVulling.inZee(7100, -4200) && ZeeVulling.inZee(3300, -4280), "ZeeVulling covers the continent's seas");
        helper.succeed();
    }
}
