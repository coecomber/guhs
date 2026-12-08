package nl.juiced.guhs.feature.vadsrijk.zone11.wereld;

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
import nl.juiced.guhs.gametest.GuhTest;

/**
 * z11-land: the land of Het Keizerrijk in the map tiles (tools/vadsrijk/zone11/maak11.py). Places single chunks of the zone's tiles far
 * away and looks at the blocks: the four gates are open passages in their walls, Kaarsvet's cellar is dug, the Vadsleidingen carry
 * their track, the throne castle wears its small gold crown, the Schaal has its grey floor, and nothing in the land ticks or falls.
 * The anchors come from the land's own data (data/guhs/vadsrijk/zone11/plekken/land.json), read here directly.
 */
public class Z11LandGameTests {
    private static final String B = "vadsrijk_zone11_land";

    /** One placed chunk: world x/z of the tiles map onto it. */
    private record Stuk(ServerLevel sl, int ox, int oz, int wx0, int wz0) {
        String id(int wx, int y, int wz) {
            return BuiltInRegistries.BLOCK.getKey(sl.getBlockState(new BlockPos(ox + Math.floorMod(wx, 64), y, oz + Math.floorMod(wz, 64))).getBlock()).getPath();
        }

        int tel(int y0, int y1, String woord) {
            int n = 0;
            BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
            for (int y = y0; y < y1; y++) {
                for (int x = 0; x < 16; x++) {
                    for (int z = 0; z < 16; z++) {
                        String s = BuiltInRegistries.BLOCK.getKey(sl.getBlockState(m.set(ox + Math.floorMod(wx0, 64) / 16 * 16 + x, y,
                                oz + Math.floorMod(wz0, 64) / 16 * 16 + z)).getBlock()).getPath();
                        if (s.contains(woord)) {
                            n++;
                        }
                    }
                }
            }
            return n;
        }
    }

    private static int slot = 0;

    /** Places the chunk of world x/z (from its tile) far away (each call its own spot). */
    private static Stuk stuk(GameTestHelper helper, int wx, int wz) {
        ServerLevel sl = helper.getLevel();
        int tx = Math.floorDiv(wx, 64), tz = Math.floorDiv(wz, 64);
        int lcx = Math.floorMod(wx, 64) / 16, lcz = Math.floorMod(wz, 64) / 16;
        StructureTemplate t = KaartFeature.tegel(sl, tx, tz).orElse(null);
        helper.assertTrue(t != null, "zone 11 tile " + tx + "," + tz + " is in the map");
        int cx = 26000 + (slot % 16) * 6 + lcx, cz = 26000 + (slot / 16) * 6 + lcz;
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

    private static JsonObject land() {
        try (InputStream in = Z11LandGameTests.class.getResourceAsStream("/data/guhs/vadsrijk/zone11/plekken/land.json")) {
            return in == null ? null : JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (Exception e) {
            return null;
        }
    }

    private static int[] plek(GameTestHelper helper, JsonObject land, String id) {
        JsonObject pl = land.getAsJsonObject("plekken");
        helper.assertTrue(pl.has(id), "land.json has " + id);
        JsonArray a = pl.getAsJsonArray(id);
        return new int[] {a.get(0).getAsInt(), a.get(1).getAsInt(), a.get(2).getAsInt()};
    }

    @GuhTest(template = "empty", batch = B, timeoutTicks = 600)
    public static void keizerrijkPoortenEnMuren(GameTestHelper helper) {
        JsonObject land = land();
        helper.assertTrue(land != null && land.get("gebouwd").getAsBoolean(), "the land's land.json is there and built");
        int[] hoog = {0, 15, 19, 25, 26};
        String[] steen = {"", "stone_brick", "polished_andesite", "deepslate_brick", "polished_blackstone_brick"};
        for (int n = 1; n <= 4; n++) {
            int[] p = plek(helper, land, "zone11_poort" + n);
            Stuk s = stuk(helper, p[0], p[2]);
            for (int dy : new int[] {2, 6, hoog[n] - 4}) {
                String b = s.id(p[0], p[1] + dy, p[2]);
                helper.assertTrue(b.equals("air"), "gate " + n + " at " + p[0] + "," + (p[1] + dy) + "," + p[2] + " is open (" + b + ")");
            }
            int muur = s.tel(p[1] - 4, p[1] + hoog[n] + 30, steen[n]);
            helper.assertTrue(muur > 60, "gate " + n + ": its wall and towers stand round it (" + steen[n] + ": " + muur + ")");
        }
        JsonArray muren = land.getAsJsonArray("muren");
        helper.assertTrue(muren.size() == 4, "four walls in the data");
        for (int i = 0; i < 3; i++) {
            JsonObject m = muren.get(i).getAsJsonObject();
            helper.assertTrue(m.getAsJsonArray("koppen").size() == 2 && m.get("wiebel").getAsInt() >= 0 && m.get("top").getAsInt() > m.get("bodem").getAsInt(),
                    "wall " + (i + 1) + ": two ends in the water, a top above its floor");
        }
        helper.assertTrue(land.getAsJsonObject("kammen").getAsJsonArray("punten").size() >= 3, "De Grauwe Kammen have an outline");
        helper.succeed();
    }

    @GuhTest(template = "empty", batch = B, timeoutTicks = 600)
    public static void keizerrijkKelderLeidingBurcht(GameTestHelper helper) {
        JsonObject land = land();
        helper.assertTrue(land != null, "land.json");
        // Kaarsvet's cellar: a room under the plain, a stair up
        int[] k = plek(helper, land, "zone11_kaarskelder");
        Stuk s = stuk(helper, k[0], k[2]);
        helper.assertTrue(s.id(k[0], k[1] + 1, k[2]).equals("air") && s.id(k[0], k[1] - 1, k[2]).contains("stone_brick"),
                "the cellar room is dug, with a floor (" + s.id(k[0], k[1] + 1, k[2]) + " / " + s.id(k[0], k[1] - 1, k[2]) + ")");
        Stuk trap = stuk(helper, k[0], k[2] + 10);
        helper.assertTrue(trap.tel(k[1], k[1] + 9, "stone_brick_stairs") >= 6, "the cellar stair goes up to the plain");
        // a Vadsleiding: concrete pipe with a deck and a rail on top
        JsonObject lg = land.getAsJsonObject("leidingen").getAsJsonObject("pers_2");
        JsonArray sp = lg.getAsJsonArray("spoor");
        JsonArray mid = sp.get(sp.size() / 3).getAsJsonArray();
        Stuk buis = stuk(helper, mid.get(0).getAsInt(), mid.get(2).getAsInt());
        int y = mid.get(1).getAsInt();
        helper.assertTrue((buis.tel(y - 12, y + 4, "light_gray_concrete") + buis.tel(y - 12, y + 4, "zone11_leiding")) > 20 && buis.tel(y - 4, y + 5, "rail") >= 4 && buis.tel(y - 5, y + 4, "smooth_stone_slab") >= 4,
                "Vadsleiding pers_2 near " + mid + ": pipe, deck and track");
        // the throne castle: the too-small gold crown at the very top; the Schaal: a grey floor at y 70
        int[] b = plek(helper, land, "zone11_burcht");
        int goud = 0;
        for (int dx = -16; dx <= 16; dx += 16) {
            for (int dz = -16; dz <= 16; dz += 16) {
                goud += stuk(helper, b[0] + dx, b[2] + dz).tel(300, 307, "gold_block");
            }
        }
        helper.assertTrue(goud >= 4, "the gold crown on the throne castle: " + goud);
        int[] sch = plek(helper, land, "zone11_schaal");
        Stuk kom = stuk(helper, sch[0], sch[2]);
        String vloer = kom.id(sch[0], sch[1] - 1, sch[2]);
        helper.assertTrue(vloer.contains("concrete") && kom.id(sch[0], sch[1] + 2, sch[2]).equals("air"), "the Schaal's floor at y 70: " + vloer);
        helper.succeed();
    }

    @GuhTest(template = "empty", batch = B, timeoutTicks = 600)
    public static void keizerrijkNietsTiktOfValt(GameTestHelper helper) {
        JsonObject land = land();
        helper.assertTrue(land != null, "land.json");
        String[] dorpen = {"zone11_zuchtdorp", "zone11_grauwbroek", "zone11_stilleveen", "zone11_holle_hoeve", "zone11_kruimelkuil", "zone11_grote_pomp",
                "zone11_wachtrijplein", "zone11_laatste_tree"};
        for (String d : dorpen) {
            int[] p = plek(helper, land, d);
            Stuk s = stuk(helper, p[0], p[2]);
            for (String w : new String[] {"sand", "gravel", "powder", "farmland", "lava", "fire"}) {
                int n = s.tel(40, 200, w);
                helper.assertTrue(n == 0, d + ": no " + w + " (" + n + ")");
            }
        }
        // Grauwbroek's ditches are still water, one block below the polder
        int[] g = plek(helper, land, "zone11_grauwbroek");
        int water = 0;
        for (int dx = 60; dx <= 90; dx += 15) {
            water += stuk(helper, g[0] + dx, g[2]).tel(g[1] - 3, g[1], "water");
        }
        helper.assertTrue(water > 20, "the ditches round Grauwbroek hold water: " + water);
        helper.succeed();
    }
}
