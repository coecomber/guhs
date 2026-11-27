package nl.juiced.guhs.feature.vadsrijk.zone7.wereld;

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
import nl.juiced.guhs.feature.vadsrijk.indeling.Barrieres;
import nl.juiced.guhs.feature.vadsrijk.indeling.VadsrijkZones;
import nl.juiced.guhs.feature.vadsrijk.kern.wereld.KaartFeature;
import nl.juiced.guhs.feature.vadsrijk.zonepoort.ZonePoort;
import nl.juiced.guhs.feature.vadsrijk.zonepoort.ZonePoortConfig;
import nl.juiced.guhs.gametest.GuhTest;

/**
 * Zone 7 "Vadswatt" (batch vadsrijk_z7wereld), one focused test: the map pack holds every zone-7 tile and the Ophaalbrug's chunk
 * places with its copper bridge over canal water; the gate/areas/biomes know zone 7 (closed at the live setting openZones 6, open
 * at 7); every contraption anchor and campfire lies in zone 7's tiles (relocated 448 north: tiles tz -39..-26).
 */
public class Z7WereldGameTests {
    private static final String B = "vadsrijk_z7wereld";

    @GuhTest(template = "empty", batch = B, timeoutTicks = 400)
    public static void zone7Laadt(GameTestHelper helper) {
        ServerLevel sl = helper.getLevel();
        // 1. every zone-7 tile is in the map pack (or the .nbt structures)
        int n = 0;
        for (int tx = Z7WereldPlekken.TEGEL_X0; tx <= Z7WereldPlekken.TEGEL_X1; tx++) {
            for (int tz = Z7WereldPlekken.TEGEL_Z0; tz <= Z7WereldPlekken.TEGEL_Z1; tz++) {
                Optional<StructureTemplate> t = KaartFeature.tegel(sl, tx, tz);
                helper.assertTrue(t.isPresent(), "zone-7 tile " + tx + "," + tz + " is in the map");
                n++;
                if (tx != Math.floorDiv(Z7WereldPlekken.CENTRALE_X, 64) || tz != Math.floorDiv(Z7WereldPlekken.GRACHT_Z, 64)) {
                    KaartFeature.vergeet(sl, tx, tz);
                }
            }
        }
        helper.assertTrue(n == 15 * 14, "15 x 14 tiles: " + n);
        // 2. the bridge's chunk: placed far away like KaartFeature does, it holds copper (the bridge deck) and canal water
        BlockPos brug = Z7WereldPlekken.plek("ophaalbrug");
        helper.assertTrue(brug != null, "the Ophaalbrug spot");
        int tx = Math.floorDiv(brug.getX(), 64), tz = Math.floorDiv(brug.getZ(), 64);
        int lcx = Math.floorMod(brug.getX(), 64) / 16, lcz = Math.floorMod(brug.getZ(), 64) / 16;
        StructureTemplate t = KaartFeature.tegel(sl, tx, tz).orElseThrow();
        int cx = 21000, cz = 21000;
        sl.getChunk(cx, cz);
        int x0 = cx * 16, z0 = cz * 16;
        BoundingBox chunk = new BoundingBox(x0, sl.getMinY(), z0, x0 + 15, sl.getMaxY(), z0 + 15);
        StructurePlaceSettings s = new StructurePlaceSettings().setBoundingBox(chunk).setIgnoreEntities(true).setKnownShape(true);
        BlockPos hoek = new BlockPos(x0 - lcx * 16, 0, z0 - lcz * 16);
        t.placeInWorld(sl, hoek, hoek, s, sl.getRandom(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        KaartFeature.vergeet(sl, tx, tz);
        int koper = 0, water = 0;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int y = 50; y < 120; y++) {
            for (int x = 0; x < 16; x++) {
                for (int z = 0; z < 16; z++) {
                    BlockState st = sl.getBlockState(m.set(x0 + x, y, z0 + z));
                    String id = BuiltInRegistries.BLOCK.getKey(st.getBlock()).getPath();
                    if (id.contains("copper") || id.equals("gouden_kroonlijst")) {
                        koper++;
                    }
                    if (st.is(Blocks.WATER)) {
                        water++;
                    }
                }
            }
        }
        helper.assertTrue(koper > 40 && water > 200, "the bridge chunk: copper " + koper + ", water " + water);
        // 3. gate, areas, biomes
        var plein = Z7WereldPlekken.plek("centrale_plein");
        helper.assertTrue(VadsrijkZones.zoneVan(plein.getX(), plein.getZ()) == VadsrijkZones.Zone.Z7, "the Centrale is zone 7");
        helper.assertTrue(ZonePoort.zoneOp(plein.getX(), 64, plein.getZ()) == 7, "zoneOp: 7");
        var zuid = Z7WereldPlekken.plek("zuidweg_zuidrand");
        helper.assertTrue(ZonePoort.zoneOp(zuid.getX(), 64, zuid.getZ()) == 7, "the meadow south of the moat is zone 7 (continent layout)");
        helper.assertTrue(VadsrijkZones.zoneVan(3840, -1100) != VadsrijkZones.Zone.Z7, "the old canal row (now continent land) is not zone 7");
        helper.assertTrue(Barrieres.vrij(plein.getX(), 64, plein.getZ()), "zone 7 is free land (no barrier push)");
        Integer oud = ZonePoortConfig.TEST;
        try {
            ZonePoortConfig.TEST = 6;
            helper.assertTrue(ZonePoort.open() == 6 && 7 > ZonePoort.open(), "openZones 6 (live) keeps zone 7 closed");
            ZonePoortConfig.TEST = 7;
            helper.assertTrue(ZonePoort.open() == 7, "openZones 7 opens it");
        } finally {
            ZonePoortConfig.TEST = oud;
        }
        Language taal = Language.getInstance();
        helper.assertTrue(taal.has("vadsrijk.zonepoort.zone.7"), "zone name");
        helper.assertTrue("vadswatt_stad".equals(Z7Wereld.biome(plein.getX(), plein.getZ())), "city biome");
        helper.assertTrue(VadsrijkBiomen.id(plein.getX(), 64, plein.getZ()).equals("vadswatt_stad"), "VadsrijkBiomen asks zone 7");
        for (Z7WereldPlekken.Gebied g : Z7WereldPlekken.GEBIEDEN) {
            helper.assertTrue(VadsrijkBiomen.IDS.contains(g.biome()), "biome id " + g.biome());
            helper.assertTrue(taal.has("biome.guhs.vadsrijk_" + g.biome()) && taal.has(g.naamKey()), "names of " + g.id());
            helper.assertTrue(g.minLevel() >= 62 && g.maxLevel() <= 70, "levels 62-70: " + g.id());
        }
        // 4. anchors + campfires in the tiles
        helper.assertTrue(Z7WereldPlekken.ANKERS.size() >= 20 && Z7WereldPlekken.KAMPVUREN.size() >= 5, "anchors + campfires");
        for (String a : Z7WereldPlekken.ANKERS) {
            BlockPos p = Z7WereldPlekken.plek("anker_" + a);
            helper.assertTrue(p != null && Z7WereldPlekken.inTegels(p.getX(), p.getZ()), "anchor " + a + " in zone 7's tiles");
        }
        helper.succeed();
    }
}
