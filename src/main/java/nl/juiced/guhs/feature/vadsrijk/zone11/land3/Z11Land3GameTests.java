package nl.juiced.guhs.feature.vadsrijk.zone11.land3;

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
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import nl.juiced.guhs.feature.vadsrijk.kern.wereld.KaartFeature;
import nl.juiced.guhs.feature.vadsrijk.wereld.TerugportaalPlekken;
import nl.juiced.guhs.gametest.GuhTest;

/**
 * z11-land3: Grauwhoven (ring III) in the map tiles (tools/vadsrijk/zone11/land3.py). Places single chunks of the tiles far away and
 * looks at the blocks at the anchors of {@code data/guhs/vadsrijk/zone11/plekken/land3.json}: every anchor of the story is in ring III,
 * De Kleurkelder has its glowing jars, campfire and return portal, De Omroeptoren its platform and big toeter at the lookout, Het
 * Stempelpaleis its clear stamp hall (with AFGEWEZEN in the floor) and its archive of cabinets, the Plein van de Wachtrij its queue and
 * the statue with the tiny gold crown, the city its houses in the freed colours (tint blocks), the games their start blocks.
 */
public class Z11Land3GameTests {
    private static final String B = "vadsrijk_zone11_land3";
    private static final double CX = 6380, CZ = -3640;

    private record Stuk(ServerLevel sl, int ox, int oz, int wx0, int wz0) {
        String id(int wx, int y, int wz) {
            return BuiltInRegistries.BLOCK.getKey(state(wx, y, wz).getBlock()).getPath();
        }

        BlockState state(int wx, int y, int wz) {
            return sl.getBlockState(new BlockPos(ox + Math.floorMod(wx, 64), y, oz + Math.floorMod(wz, 64)));
        }

        /** count of blocks whose id contains the word in this chunk (16 x 16) between y0 and y1. */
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
        int cx = 29000 + (slot % 16) * 6 + lcx, cz = 29000 + (slot / 16) * 6 + lcz;   // (own spot per ring builder: land1 27000, land2 28000, land3 29000, land4 31000)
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

    private static JsonObject land3() {
        try (InputStream in = Z11Land3GameTests.class.getResourceAsStream("/data/guhs/vadsrijk/zone11/plekken/land3.json")) {
            return in == null ? null : JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (Exception e) {
            return null;
        }
    }

    private static int[] plek(GameTestHelper helper, JsonObject d, String id) {
        JsonObject pl = d.getAsJsonObject("plekken");
        helper.assertTrue(pl.has(id), "land3.json has " + id);
        JsonArray a = pl.getAsJsonArray(id);
        return new int[] {a.get(0).getAsInt(), a.get(1).getAsInt(), a.get(2).getAsInt()};
    }

    private static boolean staan(Stuk s, int[] p) {
        return s.state(p[0], p[1] - 1, p[2]).isSolid() || s.id(p[0], p[1] - 1, p[2]).contains("slab") || s.id(p[0], p[1] - 1, p[2]).contains("stairs");
    }

    @GuhTest(template = "empty", batch = B, timeoutTicks = 600)
    public static void grauwhovenPlekken(GameTestHelper helper) {
        JsonObject d = land3();
        helper.assertTrue(d != null && d.get("gebouwd").getAsBoolean(), "land3.json is there and built");
        String[] nodig = {"zone11_loket", "zone11_stempelpaleis", "zone11_stempelkolos", "zone11_wachtrijplein", "zone11_omroeptoren", "zone11_omroeptop",
                "zone11_paleisdak", "zone11_kleurkelder", "zone11_kampvuur_kleurkelder", "zone11_schat_dossier", "zone11_stempelspel",
                "zone11_posterplein_1", "zone11_posterplein_2", "zone11_posterplein_3", "zone11_kwast", "zone11_stoffer", "zone11_stilton",
                "zone11_leerdammer", "zone11_halloumi", "zone11_volgende", "zone11_kluif", "zone11_knipsel", "zone11_kelderluik", "zone11_aanvraag_een",
                "zone11_beeld_keizer", "zone11_grote_toeter", "zone11_potjes", "zone11_dak_krabbel", "zone11_toeter_tas"};
        for (String id : nodig) {
            plek(helper, d, id);
        }
        for (int n = 15; n <= 21; n++) {
            plek(helper, d, "zone11_briefje_" + n);
        }
        for (var e : d.getAsJsonObject("plekken").entrySet()) {
            JsonArray a = e.getValue().getAsJsonArray();
            double r = Math.hypot(a.get(0).getAsInt() + 0.5 - CX, a.get(2).getAsInt() + 0.5 - CZ);
            helper.assertTrue(r > 280 && r < 455, e.getKey() + " lies in ring III (r " + Math.round(r) + ")");
        }
        helper.assertTrue(TerugportaalPlekken.ALLE.containsKey("zone11_terugportaal_kleurkelder"), "De Kleurkelder has a return portal in terugportalen.txt");
        helper.succeed();
    }

    @GuhTest(template = "empty", batch = B, timeoutTicks = 600)
    public static void grauwhovenKleurkelder(GameTestHelper helper) {
        JsonObject d = land3();
        int[] v = plek(helper, d, "zone11_kampvuur_kleurkelder");
        Stuk s = stuk(helper, v[0], v[2]);
        helper.assertTrue(s.id(v[0], v[1], v[2]).equals("campfire"), "a campfire in De Kleurkelder (" + s.id(v[0], v[1], v[2]) + ")");
        int potjes = s.tel(v[1], v[1] + 13, "vr_zone11_potjes");
        int[] k = plek(helper, d, "zone11_kwast");
        Stuk s2 = stuk(helper, k[0], k[2]);
        potjes += s2.tel(k[1], k[1] + 13, "vr_zone11_potjes");
        helper.assertTrue(potjes >= 60, "the walls of De Kleurkelder are full of jars (" + potjes + ")");
        helper.assertTrue(Z11Land3Registry.POTJES.get().defaultBlockState().getLightEmission() == 6, "a jar shelf glows with light 6");
        BlockPos pt = TerugportaalPlekken.ALLE.get("zone11_terugportaal_kleurkelder");
        if (pt != null) {
            Stuk p = stuk(helper, pt.getX(), pt.getZ());
            helper.assertTrue(p.tel(pt.getY(), pt.getY() + 8, "portaal") + p.tel(pt.getY(), pt.getY() + 8, "poortsteen") > 10, "the return portal stands in the cellar");
        }
        int[] l = plek(helper, d, "zone11_kelderluik");
        Stuk sl = stuk(helper, l[0], l[2]);
        helper.assertTrue(sl.tel(l[1] - 14, l[1], "stone_brick_stairs") >= 6, "a stair goes down from the bakery to the cellar");
        helper.succeed();
    }

    @GuhTest(template = "empty", batch = B, timeoutTicks = 600)
    public static void grauwhovenToren(GameTestHelper helper) {
        JsonObject d = land3();
        int[] t = plek(helper, d, "zone11_omroeptop");
        helper.assertTrue(t[1] >= 220, "the lookout is on top of De Omroeptoren, 100 high (" + t[1] + ")");
        Stuk s = stuk(helper, t[0], t[2]);
        helper.assertTrue(s.id(t[0], t[1], t[2]).equals("air") && staan(s, t), "the top platform carries you");
        helper.assertTrue(s.tel(t[1], t[1] + 12, "iron_block") >= 15, "the big toeter on the tower: " + s.tel(t[1], t[1] + 12, "iron_block"));
        int[] h = plek(helper, d, "zone11_halloumi");
        Stuk s2 = stuk(helper, h[0], h[2]);
        helper.assertTrue(s2.tel(h[1] - 80, h[1], "stone_brick_slab") >= 20, "the inner stair goes up in half steps");
        helper.succeed();
    }

    @GuhTest(template = "empty", batch = B, timeoutTicks = 600)
    public static void grauwhovenPaleis(GameTestHelper helper) {
        JsonObject d = land3();
        int[] k = plek(helper, d, "zone11_stempelkolos");
        Stuk s = stuk(helper, k[0], k[2]);
        for (int dy = 0; dy < 12; dy++) {
            helper.assertTrue(s.id(k[0] + 3, k[1] + dy, k[2] + 3).equals("air") || s.id(k[0] + 3, k[1] + dy, k[2] + 3).equals("light"),
                    "the stamp hall is clear above its floor at +" + dy + " (" + s.id(k[0] + 3, k[1] + dy, k[2] + 3) + ")");
        }
        helper.assertTrue(s.tel(k[1] - 1, k[1], "polished_blackstone") >= 10, "AFGEWEZEN in the floor");
        int[] a = plek(helper, d, "zone11_aanvraag_een");
        Stuk ar = stuk(helper, a[0], a[2]);
        helper.assertTrue(ar.tel(a[1], a[1] + 14, "bookshelf") > 150, "the archive is full of cabinets: " + ar.tel(a[1], a[1] + 14, "bookshelf"));
        int[] dak = plek(helper, d, "zone11_paleisdak");
        Stuk sd = stuk(helper, dak[0], dak[2]);
        helper.assertTrue(dak[1] >= a[1] + 30 && staan(sd, dak), "the roof lookout is on the archive's roof, 30 up");
        int[] sc = plek(helper, d, "zone11_schat_dossier");
        Stuk ss = stuk(helper, sc[0], sc[2]);
        helper.assertTrue(ss.id(sc[0], sc[1], sc[2]).equals("air") && staan(ss, sc), "an empty floor cell for Dossier SCHAT's chest");
        helper.succeed();
    }

    @GuhTest(template = "empty", batch = B, timeoutTicks = 600)
    public static void grauwhovenPleinEnStad(GameTestHelper helper) {
        JsonObject d = land3();
        int[] w = plek(helper, d, "zone11_wachtrijplein");
        Stuk s = stuk(helper, w[0], w[2] + 12);
        helper.assertTrue(s.tel(w[1], w[1] + 1, "fence") >= 30, "the zigzag queue of fences on the plaza");
        int[] b = plek(helper, d, "zone11_beeld_keizer");
        int goud = 0;
        for (int dz = -16; dz <= 0; dz += 16) {
            goud += stuk(helper, b[0], b[2] + dz).tel(b[1] + 20, b[1] + 32, "gold_block");
        }
        helper.assertTrue(goud >= 1 && goud <= 2, "the Keizer's statue wears a crown far too small: " + goud);
        int verf = 0, dak = 0, decor = 0;
        for (int dx = -48; dx <= 48; dx += 16) {
            Stuk c = stuk(helper, w[0] + dx, w[2] - 40);
            verf += c.tel(100, 150, "vr_zone11_verf");
            dak += c.tel(100, 150, "vr_zone11_dak");
            decor += c.tel(100, 150, "vr_zone11_decor");
        }
        helper.assertTrue(verf > 300 && dak > 50, "the houses round the plaza in their freed colours (tint) with roofs: verf " + verf + ", dak " + dak);
        helper.assertTrue(decor >= 1, "posters, toeters or lampjes (per-viewer decor) near the plaza: " + decor);
        for (String w2 : new String[] {"sand", "gravel", "powder", "farmland", "lava"}) {
            helper.assertTrue(s.tel(100, 200, w2) == 0, "nothing that falls or burns on the plaza: " + w2);
        }
        helper.succeed();
    }

    @GuhTest(template = "empty", batch = B, timeoutTicks = 600)
    public static void grauwhovenSpelen(GameTestHelper helper) {
        JsonObject d = land3();
        int[] l = plek(helper, d, "zone11_loketbel");
        Stuk s = stuk(helper, l[0], l[2]);
        helper.assertTrue(s.id(l[0], l[1], l[2]).equals("vr_zone11_spel_loketbel"), "the Stempelspel's bell on Het Grote Loket's counter (" + s.id(l[0], l[1], l[2]) + ")");
        int[] st = plek(helper, d, "zone11_stempelspel");
        helper.assertTrue(Math.abs(st[0] - l[0]) + Math.abs(st[2] - l[2]) <= 4, "the player stands at the counter, by the bell");
        for (int n = 1; n <= 3; n++) {
            int[] e = plek(helper, d, "zone11_plakemmer_" + n);
            int[] p = plek(helper, d, "zone11_posterplein_" + n);
            Stuk c = stuk(helper, e[0], e[2]);
            helper.assertTrue(c.id(e[0], e[1], e[2]).equals("vr_zone11_spel_plakemmer"), "the glue bucket at poster square " + n);
            Stuk m = stuk(helper, p[0], p[2]);
            for (int dy = 0; dy < 4; dy++) {
                helper.assertTrue(m.id(p[0], p[1] + dy, p[2]).equals("air") || m.id(p[0], p[1] + dy, p[2]).equals("light"),
                        "poster square " + n + " is free at its middle (+" + dy + ")");
            }
            helper.assertTrue(staan(m, p), "poster square " + n + " has a floor");
        }
        helper.succeed();
    }
}
