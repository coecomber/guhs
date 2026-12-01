package nl.juiced.guhs.feature.vadsrijk.zone9.wereld;

import java.util.ArrayList;
import java.util.HashMap;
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
 * Zone 9 "Het Opengeslagen Boek" (batch z9_wereld): every tile is in the map pack; the letters are in them; chunks place and hold what they
 * should; every spot lies in the box and stands on real ground; the alias table is whole; areas, biomes and names are there.
 * Run: {@code runGameTestServer -Pgt=Z9Wereld}.
 */
public class Z9WereldGameTests {
    private static final String B = "z9_wereld";
    private static final int TX0 = 87, TX1 = 98, TZ0 = -26, TZ1 = -14;
    private static final int LETTERS = 19499;

    /** Spots that are no stand place: a campfire's block, a board, the portal, something in the air (poi9.GEEN_STAND). */
    private static boolean stand(String id) {
        return !(id.startsWith("z9_kampvuur_") || id.startsWith("z9_anker_") || id.equals("z9_ezelsoor") || id.equals("z9_13_vuurblok") || id.equals("z9_03_hooi_top")
                || id.equals("z9_terugportaal") || id.endsWith("_decor") || id.endsWith("_slotbord"));
    }

    /** Places one map chunk far away, as KaartFeature does, and gives its corner. */
    private static BlockPos zet(ServerLevel sl, BlockPos plek, int cx, int cz) {
        int tx = Math.floorDiv(plek.getX(), 64), tz = Math.floorDiv(plek.getZ(), 64);
        int lcx = Math.floorMod(plek.getX(), 64) / 16, lcz = Math.floorMod(plek.getZ(), 64) / 16;
        StructureTemplate t = KaartFeature.tegel(sl, tx, tz).orElseThrow();
        for (int a = -1; a <= 1; a++) {             // (a carved pumpkin looks round itself when it is placed)
            for (int b = -1; b <= 1; b++) {
                sl.getChunk(cx + a, cz + b);
            }
        }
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
    public static void zone9Laadt(GameTestHelper helper) {
        ServerLevel sl = helper.getLevel();
        int n = 0, letters = 0, decor = 0;
        List<String> weg = new ArrayList<>();
        StructurePlaceSettings s = new StructurePlaceSettings();
        for (int tx = TX0; tx <= TX1; tx++) {
            for (int tz = TZ0; tz <= TZ1; tz++) {
                Optional<StructureTemplate> t = KaartFeature.tegel(sl, tx, tz);
                if (t.isEmpty()) {
                    weg.add(tx + "," + tz);
                } else {
                    letters += t.get().filterBlocks(BlockPos.ZERO, s, Z9Blokken.INKTLETTER.get()).size() + t.get().filterBlocks(BlockPos.ZERO, s, Z9Blokken.INKTLETTER_PLAAT.get()).size();
                    decor += t.get().filterBlocks(BlockPos.ZERO, s, BuiltInRegistries.BLOCK.getValue(net.minecraft.resources.Identifier.fromNamespaceAndPath("guhs", "vr_z9_decor"))).size()
                            + t.get().filterBlocks(BlockPos.ZERO, s, BuiltInRegistries.BLOCK.getValue(net.minecraft.resources.Identifier.fromNamespaceAndPath("guhs", "vr_z9_slotbord"))).size();
                }
                n++;
                KaartFeature.vergeet(sl, tx, tz);
            }
        }
        helper.assertTrue(weg.isEmpty() && n == 12 * 13, n + " tiles, missing " + weg);
        helper.assertTrue(letters >= LETTERS && letters < LETTERS + 600, "letter blocks (with the thumb print and the dry ink): " + letters);
        helper.assertTrue(decor == 26, "decor and board blocks: " + decor);
        Map<String, BlockPos> wat = Map.of("papiergras", new BlockPos(5850, 0, -1290), "vr_z9_lint", new BlockPos(5957, 0, -1400), "terracotta", new BlockPos(5645, 0, -1300),
                "inktletter", new BlockPos(5896, 0, -1432), "gold", new BlockPos(5690, 0, -1420), "resin", new BlockPos(6167, 0, -1385), "cherry", new BlockPos(5940, 0, -1320));
        int cx = 22100;
        for (Map.Entry<String, BlockPos> e : wat.entrySet()) {
            BlockPos h = zet(sl, e.getValue(), cx, 21000);
            cx += 3;
            int k = tel(sl, h, e.getKey());
            helper.assertTrue(k > 25, e.getKey() + " at " + e.getValue().toShortString() + ": " + k);
        }
        helper.succeed();
    }

    /** Every spot: in the box, and (stand spots) real ground under it and two free cells. */
    @GuhTest(template = "empty", batch = B, timeoutTicks = 1200)
    public static void plekkenStaan(GameTestHelper helper) {
        helper.assertTrue(Z9WereldPlekken.GEBOUWD, "poi9.py wrote the spots from the real tiles");
        ServerLevel sl = helper.getLevel();
        List<String> fout = new ArrayList<>();
        Map<Long, BlockPos> geplaatst = new HashMap<>();
        int cx = 22300;
        for (Map.Entry<String, BlockPos> e : Z9WereldPlekken.ALLE.entrySet()) {
            BlockPos p = e.getValue();
            if (VadsrijkZones.zoneVan(p.getX(), p.getY(), p.getZ()) != VadsrijkZones.Zone.Z9) {
                fout.add(e.getKey() + " outside: " + p.toShortString());
            }
            if (!stand(e.getKey())) {
                continue;
            }
            long sleutel = (long) Math.floorDiv(p.getX(), 16) << 32 ^ (Math.floorDiv(p.getZ(), 16) & 0xffffffffL);
            BlockPos h = geplaatst.get(sleutel);
            if (h == null) {
                h = zet(sl, p, cx, 21040);
                cx += 3;
                geplaatst.put(sleutel, h);
            }
            BlockPos q = h.offset(Math.floorMod(p.getX(), 16), p.getY(), Math.floorMod(p.getZ(), 16));
            BlockState in = sl.getBlockState(q), onder = sl.getBlockState(q.below()), boven = sl.getBlockState(q.above());
            boolean vloer = !onder.getCollisionShape(sl, q.below()).isEmpty() || !in.getCollisionShape(sl, q).isEmpty();
            boolean vrij = in.getCollisionShape(sl, q).isEmpty() || in.getCollisionShape(sl, q).max(net.minecraft.core.Direction.Axis.Y) <= 1.0;
            if (!vloer || !vrij || !boven.getCollisionShape(sl, q.above()).isEmpty() || in.is(Blocks.WATER)) {
                fout.add(e.getKey() + " " + p.toShortString() + ": " + onder.getBlock() + " / " + in.getBlock() + " / " + boven.getBlock());
            }
        }
        helper.assertTrue(fout.isEmpty(), fout.size() + ": " + fout);
        helper.succeed();
    }

    /** The alias table: every npc and poi of VERHAAL9 leads to a spot; the five anchors every tale must have. */
    @GuhTest(template = "empty", batch = B)
    public static void aliassen(GameTestHelper helper) {
        List<String> fout = new ArrayList<>();
        Z9Aliassen.NPC.forEach((npc, anker) -> {
            if (Z9WereldPlekken.plek(anker) == null || Z9Aliassen.npc(npc) == null) {
                fout.add(npc + " -> " + anker);
            }
        });
        Z9Aliassen.POI.forEach((poi, anker) -> {
            if (Z9WereldPlekken.plek(anker) == null || !Z9WereldPlekken.plek(anker).equals(Z9WereldPlekken.plek(poi))) {
                fout.add(poi + " -> " + anker);
            }
        });
        helper.assertTrue(Z9Aliassen.NPC.keySet().stream().filter(k -> !k.contains("@")).count() == 64, "64 npcs: " + Z9Aliassen.NPC.size());
        for (int nr = 1; nr <= 13; nr++) {
            for (String a : List.of("slotbord", "decor", "pad", "strook_1", "strook_2")) {
                if (Z9WereldPlekken.plek(String.format("z9_%02d_%s", nr, a)) == null) {
                    fout.add("z9_" + nr + "_" + a);
                }
            }
        }
        for (String[] t : new String[][] {{"klit", "3"}, {"pannenkoek", "3"}, {"bouwkoek", "4"}, {"pompoen", "4"}, {"kruimel", "6"}, {"pion_spoor", "3"}, {"bordje", "5"}}) {
            for (int k = 1; k <= Integer.parseInt(t[1]); k++) {
                if (Z9WereldPlekken.plek("z9_" + t[0] + "_" + k) == null) {
                    fout.add("z9_" + t[0] + "_" + k);
                }
            }
        }
        for (int k = 1; k <= 4; k++) {                          // between the letters: never inside a tale's circle
            BlockPos p = Z9WereldPlekken.plek("z9_bouwkoek_" + k);
            if (p == null || Z9WereldPlekken.sprookje(p.getX(), p.getZ(), 4) != null) {
                fout.add("z9_bouwkoek_" + k + " in a circle");
            }
        }
        helper.assertTrue(fout.isEmpty(), fout.toString());
        helper.succeed();
    }

    @GuhTest(template = "empty", batch = B)
    public static void gebiedenEnBiomen(GameTestHelper helper) {
        Language taal = Language.getInstance();
        for (Z9WereldPlekken.Gebied g : Z9WereldPlekken.GEBIEDEN) {
            helper.assertTrue(VadsrijkBiomen.IDS.contains(g.biome()) && Z9Wereld.BIOMEN.contains(g.biome()), "biome id " + g.biome());
            helper.assertTrue(taal.has("biome.guhs.vadsrijk_" + g.biome()) && taal.has(g.naamKey()) && Gebieden.van(g.id()) != null, "names of " + g.id());
        }
        String[][] bio = {{"5782", "-1364", "boek"}, {"5702", "-1086", "boek_doorn"}, {"5940", "-1250", "boek_vouw"}, {"5994", "-984", "boek_legger"}, {"5645", "-1300", "boek_kaft"},
                {"6080", "-1108", "boek_inkt"}, {"6050", "-1108", "boek_inkt"}, {"6174", "-1131", "boek"}, {"5700", "-900", "boek"}};
        for (String[] b : bio) {
            String id = VadsrijkBiomen.id(Integer.parseInt(b[0]), 64, Integer.parseInt(b[1]));
            helper.assertTrue(b[2].equals(id), "biome at " + b[0] + "," + b[1] + ": " + id);
        }
        for (int z = -1460; z <= -1040; z += 4) {               // the brook is never ink
            helper.assertTrue(!"boek_inkt".equals(VadsrijkBiomen.id(5940, 62, z)) && !"boek_inkt".equals(VadsrijkBiomen.id(5948, 62, z)), "the brook is ink at z " + z);
        }
        // every room's area lies where the builders made the room
        String[][] kamer = {{"z9_toren_kamer", "z9_01_vlechtje"}, {"z9_doorn_kamer", "z9_02_doornguhsje"}, {"z9_klok", "z9_klok"}, {"z9_ballenkelder", "z9_ballenkelder"},
                {"z9_spiegelwater", "z9_spiegelwater"}, {"z9_winkel", "z9_10_niks"}, {"z9_hol", "z9_11_kamer"}, {"z9_vuur", "z9_vuur"}, {"z9_schaak", "z9_11_a1"}};
        for (String[] k : kamer) {
            BlockPos p = Z9WereldPlekken.plek(k[1]);
            Z9WereldPlekken.Gebied g = p == null ? null : Z9WereldPlekken.gebied(p.getX() + 0.5, p.getY(), p.getZ() + 0.5);
            helper.assertTrue(g != null && g.id().equals(k[0]), k[1] + " lies in " + (g == null ? "-" : g.id()));
        }
        helper.assertTrue(Z9Wegen.ALLE.containsKey("lint") && Z9Wegen.INKTSTROMEN.length == 2, "ribbon and ink streams");
        helper.succeed();
    }
}
