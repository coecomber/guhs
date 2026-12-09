package nl.juiced.guhs.feature.vadsrijk.zone11.land2;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import nl.juiced.guhs.feature.vadsrijk.kern.wereld.KaartFeature;
import nl.juiced.guhs.feature.vadsrijk.zone11.wereld.Z11WereldPlekken;
import nl.juiced.guhs.gametest.GuhTest;

/**
 * z11-land2: land II De Pompgordel in the map tiles (tools/vadsrijk/zone11/land2.py). Places single chunks of the zone's tiles far away
 * and looks at the blocks round the anchors of plekken/land2.json: the Leidingpuzzel panels stand in the three stations, the campfires
 * of Kamp Lekke Buis and Pompstation Oost burn, the 64-high chimney of Pompstation Noord has its platform and stair, De Wijsvingerpoort
 * carries its decor (setting, doors, posters), and nothing in the gordel ticks or falls. The world reader serves the same anchors.
 */
public class Z11Land2GameTests {
    private static final String B = "vadsrijk_zone11_land2";

    private record Stuk(ServerLevel sl, int ox, int oz, int wx0, int wz0) {
        String id(int wx, int y, int wz) {
            return BuiltInRegistries.BLOCK.getKey(sl.getBlockState(new BlockPos(ox + Math.floorMod(wx, 64), y, oz + Math.floorMod(wz, 64))).getBlock()).getPath();
        }

        int tel(int y0, int y1, String woord, String niet) {
            int n = 0;
            BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
            for (int y = y0; y < y1; y++) {
                for (int x = 0; x < 16; x++) {
                    for (int z = 0; z < 16; z++) {
                        String s = BuiltInRegistries.BLOCK.getKey(sl.getBlockState(m.set(ox + Math.floorMod(wx0, 64) / 16 * 16 + x, y,
                                oz + Math.floorMod(wz0, 64) / 16 * 16 + z)).getBlock()).getPath();
                        if (s.contains(woord) && (niet == null || !s.contains(niet))) {
                            n++;
                        }
                    }
                }
            }
            return n;
        }
    }

    private static int slot = 0;

    private static Stuk stuk(GameTestHelper helper, int wx, int wz) {
        ServerLevel sl = helper.getLevel();
        int tx = Math.floorDiv(wx, 64), tz = Math.floorDiv(wz, 64);
        int lcx = Math.floorMod(wx, 64) / 16, lcz = Math.floorMod(wz, 64) / 16;
        StructureTemplate t = KaartFeature.tegel(sl, tx, tz).orElse(null);
        helper.assertTrue(t != null, "zone 11 tile " + tx + "," + tz + " is in the map");
        int cx = 28000 + (slot % 16) * 6 + lcx, cz = 28000 + (slot / 16) * 6 + lcz;   // (own spot per ring builder: land1 27000, land2 28000, land3 29000, land4 31000)
        slot++;
        sl.getChunk(cx, cz);
        int x0 = cx * 16, z0 = cz * 16;
        BoundingBox chunk = new BoundingBox(x0, sl.getMinY(), z0, x0 + 15, sl.getMaxY(), z0 + 15);
        StructurePlaceSettings s = new StructurePlaceSettings().setBoundingBox(chunk).setIgnoreEntities(true).setKnownShape(true);
        BlockPos hoek = new BlockPos(x0 - lcx * 16, 0, z0 - lcz * 16);
        t.placeInWorld(sl, hoek, hoek, s, sl.getRandom(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        KaartFeature.vergeet(sl, tx, tz);
        return new Stuk(sl, hoek.getX(), hoek.getZ(), wx, wz);
    }

    private static JsonObject land2() {
        try (InputStream in = Z11Land2GameTests.class.getResourceAsStream("/data/guhs/vadsrijk/zone11/plekken/land2.json")) {
            return in == null ? null : JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (Exception e) {
            return null;
        }
    }

    private static int[] plek(GameTestHelper helper, JsonObject d, String id) {
        JsonObject pl = d.getAsJsonObject("plekken");
        helper.assertTrue(pl.has(id), "land2.json has " + id);
        JsonArray a = pl.getAsJsonArray(id);
        return new int[] {a.get(0).getAsInt(), a.get(1).getAsInt(), a.get(2).getAsInt()};
    }

    @GuhTest(template = "empty", batch = B, timeoutTicks = 600)
    public static void pompgordelPlekken(GameTestHelper helper) {
        JsonObject d = land2();
        helper.assertTrue(d != null && d.get("gebouwd").getAsBoolean(), "land2.json is there and built");
        for (String id : new String[] {"zone11_lekke_buis", "zone11_grote_pomp", "zone11_schoorsteen", "zone11_leidingpaneel_zuid", "zone11_hoofdkraan",
                "zone11_briefje_8", "zone11_briefje_14", "zone11_kampvuur_pomp_oost"}) {
            int[] p = plek(helper, d, id);
            BlockPos w = Z11WereldPlekken.plek(id);
            helper.assertTrue(w != null && w.getX() == p[0] && w.getY() == p[1] && w.getZ() == p[2], "the world reader serves land2's " + id + ": " + w);
        }
        for (int n = 8; n <= 14; n++) {
            int[] p = plek(helper, d, "zone11_briefje_" + n);
            helper.assertTrue(Z11WereldPlekken.ring(p[0], p[2]) == 2, "briefje " + n + " lies in ring II");
        }
        helper.succeed();
    }

    @GuhTest(template = "empty", batch = B, timeoutTicks = 900)
    public static void pompgordelGebouwd(GameTestHelper helper) {
        JsonObject d = land2();
        helper.assertTrue(d != null, "land2.json");
        // the three Leidingpuzzel panels (spelen's start block) at the foot of a flat wall
        for (String st : new String[] {"zuid", "oost", "noord"}) {
            int[] p = plek(helper, d, "zone11_leidingpaneel_" + st);
            Stuk s = stuk(helper, p[0], p[2]);
            String b = s.id(p[0], p[1], p[2]);
            helper.assertTrue(b.equals("vr_zone11_spel_paneel"), "the Leidingpuzzel panel in Pompstation " + st + " (" + b + ")");
        }
        // the campfires of the camp and of the empty tank
        for (String id : new String[] {"zone11_kampvuur_lekke_buis", "zone11_kampvuur_pomp_oost"}) {
            int[] p = plek(helper, d, id);
            String b = stuk(helper, p[0], p[2]).id(p[0], p[1], p[2]);
            helper.assertTrue(b.equals("campfire"), id + " is a campfire (" + b + ")");
        }
        // the chimney of Pompstation Noord: a platform 64 up, a stair inside
        int[] sch = plek(helper, d, "zone11_schoorsteen");
        Stuk s = stuk(helper, sch[0], sch[2]);
        helper.assertTrue(sch[1] >= 160 && !s.id(sch[0], sch[1] - 1, sch[2]).equals("air") && s.id(sch[0], sch[1] + 1, sch[2]).equals("air"),
                "the lookout platform on the chimney at y " + sch[1]);
        helper.assertTrue(s.tel(100, sch[1], "stone_brick_stairs", null) > 40, "the inner stair of the chimney (half steps)");
        // De Wijsvingerpoort: decor (setting, doors, posters) on its outer face
        int[] pb = plek(helper, d, "zone11_poort2_buiten");
        int decor = 0;
        for (int dx = -16; dx <= 16; dx += 16) {
            for (int dz = -16; dz <= 16; dz += 16) {
                decor += stuk(helper, pb[0] + dx, pb[2] + dz).tel(100, 160, "vr_zone11_decor", null);
            }
        }
        helper.assertTrue(decor >= 8, "De Wijsvingerpoort carries its decor: " + decor);
        helper.succeed();
    }

    @GuhTest(template = "empty", batch = B, timeoutTicks = 900)
    public static void pompgordelNietsTikt(GameTestHelper helper) {
        JsonObject d = land2();
        helper.assertTrue(d != null, "land2.json");
        for (String id : new String[] {"zone11_lekke_buis", "zone11_grote_pomp", "zone11_hoofdkraan", "zone11_pluiszak", "zone11_raclette", "zone11_comte",
                "zone11_kampvuur_pomp_oost", "zone11_moestuin_1"}) {
            int[] p = plek(helper, d, id);
            Stuk s = stuk(helper, p[0], p[2]);
            for (String w : new String[] {"grass_block", "farmland", "sand", "gravel", "wheat", "powder", "lava"}) {
                int n = s.tel(84, 180, w, null);
                helper.assertTrue(n == 0, id + ": no " + w + " (" + n + ")");
            }
            int vuur = s.tel(84, 180, "fire", "campfire");
            helper.assertTrue(vuur == 0, id + ": no fire (" + vuur + ")");
        }
        helper.succeed();
    }
}
