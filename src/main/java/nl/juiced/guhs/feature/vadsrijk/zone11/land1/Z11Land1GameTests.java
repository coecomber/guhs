package nl.juiced.guhs.feature.vadsrijk.zone11.land1;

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
 * z11-land1: ring I De Bezette Dorpen in the map tiles (tools/vadsrijk/zone11/land1.py). Places single chunks of the tiles far away and looks
 * at the blocks: every village has its pump (decor) and its houses in tint plaster, every cellar anchor is a real hatch over a dug cellar,
 * the Geefronde has its bell, the crops on the fields are tint crops (nothing grows), and the anchors of land1.json are what
 * Z11WereldPlekken answers.
 */
public class Z11Land1GameTests {
    private static final String B = "vadsrijk_zone11_land1";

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

    private static Stuk stuk(GameTestHelper helper, int wx, int wz) {
        ServerLevel sl = helper.getLevel();
        int tx = Math.floorDiv(wx, 64), tz = Math.floorDiv(wz, 64);
        int lcx = Math.floorMod(wx, 64) / 16, lcz = Math.floorMod(wz, 64) / 16;
        StructureTemplate t = KaartFeature.tegel(sl, tx, tz).orElse(null);
        helper.assertTrue(t != null, "zone 11 tile " + tx + "," + tz + " is in the map");
        int cx = 27000 + (slot % 16) * 6 + lcx, cz = 27000 + (slot / 16) * 6 + lcz;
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

    private static JsonObject land1() {
        try (InputStream in = Z11Land1GameTests.class.getResourceAsStream("/data/guhs/vadsrijk/zone11/plekken/land1.json")) {
            return in == null ? null : JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (Exception e) {
            return null;
        }
    }

    private static int[] plek(GameTestHelper helper, JsonObject j, String id) {
        JsonObject pl = j.getAsJsonObject("plekken");
        helper.assertTrue(pl.has(id), "land1.json has " + id);
        JsonArray a = pl.getAsJsonArray(id);
        return new int[] {a.get(0).getAsInt(), a.get(1).getAsInt(), a.get(2).getAsInt()};
    }

    static final String[] DORPEN = {"zuchtdorp", "grauwbroek", "stilleveen", "mageroord", "holle_hoeve", "kruimelkuil"};
    static final String[] KELDERS = {"zone11_kelder_zuchtdorp", "zone11_kelder_grauwbroek", "zone11_kelder_stilleveen", "zone11_kelder_mageroord",
            "zone11_kelder_holle_hoeve", "zone11_kelder_kruimelkuil", "zone11_kelder2_zuchtdorp", "zone11_kelder2_grauwbroek", "zone11_kelder2_kruimelkuil"};

    @GuhTest(template = "empty", batch = B, timeoutTicks = 600)
    public static void land1AnkersEnData(GameTestHelper helper) {
        JsonObject j = land1();
        helper.assertTrue(j != null && j.get("gebouwd").getAsBoolean(), "land1.json is there and built");
        String[] moet = {"zone11_kaarskelder", "zone11_kampvuur_kaarskelder", "zone11_rietkop",
                "zone11_watertoren", "zone11_geefronde", "zone11_feestbel", "zone11_heg", "zone11_huisje_moos", "zone11_deur_moos", "zone11_schat_pomp",
                "zone11_kampvuur_poortvuur", "zone11_kudde_hek", "zone11_juk", "zone11_feest_accordeon", "zone11_imkerplek"};
        for (String id : moet) {
            int[] p = plek(helper, j, id);
            BlockPos w = Z11WereldPlekken.plek(id);
            helper.assertTrue(w != null && w.getX() == p[0] && w.getY() == p[1] && w.getZ() == p[2], id + ": Z11WereldPlekken answers land1's spot (" + w + ")");
        }
        for (int n = 1; n <= 7; n++) {
            plek(helper, j, "zone11_briefje_" + n);
        }
        // De Kaarskelder lies on zone 10's side (Z11Ids.RAND): its people stand at verhaal's spots, the furniture round them (land1.kelderplekken)
        JsonObject kelder = j.getAsJsonObject("land1").getAsJsonObject("kelderplekken");
        for (String id : new String[] {"zone11_kaarsvet", "zone11_kramer", "zone11_kelder_tafel", "zone11_feest_soeppan", "zone11_leermeester_koken"}) {
            helper.assertTrue(kelder != null && kelder.has(id) && !j.getAsJsonObject("plekken").has(id), id + ": a cellar spot, not an anchor in zone 10's columns");
        }
        for (int n = 1; n <= 6; n++) {
            plek(helper, j, "zone11_geeftafel_" + n);
        }
        for (int n = 1; n <= 4; n++) {
            plek(helper, j, "zone11_geefkraam_" + n);
            plek(helper, j, "zone11_vogelverschrikker_" + n);
        }
        for (String d : DORPEN) {
            plek(helper, j, "zone11_dorpspomp_" + d);
            plek(helper, j, "zone11_" + d);
            helper.assertTrue(Z11WereldPlekken.ring(plek(helper, j, "zone11_" + d)[0], plek(helper, j, "zone11_" + d)[2]) == 1, d + " lies in ring I");
        }
        helper.succeed();
    }

    @GuhTest(template = "empty", batch = B, timeoutTicks = 900)
    public static void land1KeldersEnPompen(GameTestHelper helper) {
        JsonObject j = land1();
        helper.assertTrue(j != null, "land1.json");
        for (String id : KELDERS) {
            int[] p = plek(helper, j, id);
            Stuk s = stuk(helper, p[0], p[2]);
            String luik = s.id(p[0], p[1] - 1, p[2]);
            helper.assertTrue(luik.equals("spruce_trapdoor"), id + ": a real hatch in the ground (" + luik + ")");
            String gat = s.id(p[0], p[1] - 4, p[2]);
            helper.assertTrue(gat.equals("ladder"), id + ": a ladder down into the cellar (" + gat + ")");
        }
        for (String d : DORPEN) {
            int[] p = plek(helper, j, "zone11_dorpspomp_" + d);
            int decor = 0;
            for (int dx = -16; dx <= 16; dx += 16) {
                for (int dz = -16; dz <= 16; dz += 16) {
                    decor += stuk(helper, p[0] + dx, p[2] + dz).tel(p[1] - 1, p[1] + 3, "vr_zone11_decor");
                }
            }
            helper.assertTrue(decor >= 2, d + ": the pump and its fountain are decor blocks (" + decor + ")");
        }
        int[] bel = plek(helper, j, "zone11_feestbel");
        int bellen = 0;
        for (int dx = -16; dx <= 16; dx += 16) {
            for (int dz = -16; dz <= 16; dz += 16) {
                bellen += stuk(helper, bel[0] + dx, bel[2] + dz).tel(bel[1] - 1, bel[1] + 2, "vr_zone11_spel_feestbel");
            }
        }
        helper.assertTrue(bellen >= 1, "the Geefronde's feestbel stands by the square: " + bellen);
        helper.succeed();
    }

    @GuhTest(template = "empty", batch = B, timeoutTicks = 900)
    public static void land1GrauwEnNietsGroeit(GameTestHelper helper) {
        JsonObject j = land1();
        helper.assertTrue(j != null, "land1.json");
        for (String d : DORPEN) {
            int[] p = plek(helper, j, "zone11_dorpspomp_" + d);
            int verf = 0, kaal = 0;
            for (int dx = -16; dx <= 16; dx += 16) {
                for (int dz = -16; dz <= 16; dz += 16) {
                    Stuk s = stuk(helper, p[0] + dx, p[2] + dz);
                    verf += s.tel(p[1], p[1] + 8, "vr_zone11_verf") + s.tel(p[1], p[1] + 8, "vr_zone11_dak");
                    for (String w : new String[] {"white_concrete", "pink_concrete", "yellow_concrete", "orange_concrete", "lime_concrete", "cyan_concrete",
                            "magenta_concrete", "red_concrete", "light_blue_concrete", "cherry_stairs", "acacia_stairs", "bamboo_stairs", "wheat", "carrots",
                            "potatoes", "beetroots", "farmland", "gravel"}) {
                        kaal += s.tel(p[1] - 1, p[1] + 8, w);
                    }
                }
            }
            helper.assertTrue(verf > 40, d + ": houses in tint plaster and roofs (" + verf + ")");
            helper.assertTrue(kaal == 0, d + ": no untinted plaster/roofs/crops and nothing that falls or grows (" + kaal + ")");
        }
        helper.succeed();
    }
}
