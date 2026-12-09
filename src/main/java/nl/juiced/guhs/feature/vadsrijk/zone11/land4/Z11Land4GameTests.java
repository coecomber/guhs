package nl.juiced.guhs.feature.vadsrijk.zone11.land4;

import java.util.List;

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
import nl.juiced.guhs.feature.vadsrijk.zone11.Z11Ids;
import nl.juiced.guhs.feature.vadsrijk.zone11.kleur.Z11DecorBlok;
import nl.juiced.guhs.feature.vadsrijk.zone11.wereld.Z11WereldPlekken;
import nl.juiced.guhs.gametest.GuhTest;

/**
 * z11-land4: ring IV De Hongertrappen and the Burcht in the map tiles (tools/vadsrijk/zone11/land4.py) and their places (PL/land4.json via
 * Z11WereldPlekken). Places single chunks of the tiles far away and looks: every landing has its offering bowl (the right number), the
 * places the story, the raid and the finale read are there and stand on something real, the cushion of the raid is pink wool with room above,
 * the throne cushion has the treasure's empty cell under it, the per-viewer decor (the Keizer's back, the full Schaal, the gates) is placed
 * with the right kind, and nothing of ring IV ticks or falls.
 */
public class Z11Land4GameTests {
    private static final String B = "vadsrijk_zone11_land4";
    /** Every place this slice owns that other slices read (story, creatures, raid, finale, lookouts, campfires, treasures). */
    static final List<String> PLEKKEN = List.of("zone11_laatste_tree", "zone11_kampvuur_laatste_tree", "zone11_vingerwacht", "zone11_kazerne",
            "zone11_kazernedeur", "zone11_laatste_trede", "zone11_hongertrappen", "zone11_trede900", "zone11_duimtoren", "zone11_troonbalkon",
            "zone11_poortkamer", "zone11_raid_ingang", "zone11_finale_ingang", "zone11_finale_terug", "zone11_keizer_kop", "zone11_kampvuur_schaalrand",
            "zone11_schat_grijphaak", "zone11_schat_troonkussen", "zone11_eerste_kom", "zone11_spinhol", "zone11_badje", "zone11_bord",
            "zone11_nogsteeds", "zone11_bolle", "zone11_manchego", "zone11_drukduim", "zone11_fluister", "zone11_hendel", "zone11_krabbel",
            "zone11_raid_fluister", "zone11_raid_hendel", "zone11_raid_drukduim", "zone11_raid_mand", "zone11_raid_uit", "zone11_poort4",
            "zone11_poort4_buiten", "zone11_schaal");

    private record Stuk(ServerLevel sl, int ox, int oz) {
        BlockState st(int wx, int y, int wz) {
            return sl.getBlockState(new BlockPos(ox + Math.floorMod(wx, 64), y, oz + Math.floorMod(wz, 64)));
        }

        String id(int wx, int y, int wz) {
            return BuiltInRegistries.BLOCK.getKey(st(wx, y, wz).getBlock()).getPath();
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
        int cx = 31000 + (slot % 16) * 6 + lcx, cz = 31000 + (slot / 16) * 6 + lcz;   // (own spot: land1..3 place theirs at 27000)
        slot++;
        sl.getChunk(cx, cz);
        int x0 = cx * 16, z0 = cz * 16;
        BoundingBox chunk = new BoundingBox(x0, sl.getMinY(), z0, x0 + 15, sl.getMaxY(), z0 + 15);
        StructurePlaceSettings s = new StructurePlaceSettings().setBoundingBox(chunk).setIgnoreEntities(true).setKnownShape(true);
        BlockPos hoek = new BlockPos(x0 - lcx * 16, 0, z0 - lcz * 16);
        t.placeInWorld(sl, hoek, hoek, s, sl.getRandom(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        KaartFeature.vergeet(sl, tx, tz);
        return new Stuk(sl, hoek.getX(), hoek.getZ());
    }

    private static boolean leeg(String id) {
        return id.equals("air") || id.equals("light") || id.contains("carpet") || id.contains("vr_zone11_decor");
    }

    private static BlockPos plek(GameTestHelper helper, String id) {
        BlockPos p = Z11WereldPlekken.plek(id);
        helper.assertTrue(p != null, "place " + id + " is in the data");
        return p;
    }

    @GuhTest(template = "empty", batch = B, timeoutTicks = 400)
    public static void land4Plekken(GameTestHelper helper) {
        for (String id : PLEKKEN) {
            plek(helper, id);
        }
        for (int n = 1; n <= 10; n++) {
            plek(helper, "zone11_offerschaal_" + n);
        }
        for (int n = 22; n <= 28; n++) {
            BlockPos p = plek(helper, "zone11_briefje_" + n);
            helper.assertTrue(Z11WereldPlekken.ring(p.getX(), p.getZ()) == 4, "briefje " + n + " lies in ring IV");
        }
        for (int n = 1; n <= 12; n++) {
            plek(helper, "zone11_kooi_" + n);
        }
        BlockPos kop = plek(helper, "zone11_keizer_kop");
        helper.assertTrue(Z11WereldPlekken.straal(kop.getX(), kop.getZ()) < 120 && kop.getY() >= 200, "the Keizer's chin on the ring's inner edge");
        helper.assertTrue(Z11WereldPlekken.straal(plek(helper, "zone11_finale_ingang").getX(), plek(helper, "zone11_finale_ingang").getZ()) >= 118,
                "the finale entrance is outside the Schaal's barrier (radius >= 118)");
        helper.succeed();
    }

    @GuhTest(template = "empty", batch = B, timeoutTicks = 600)
    public static void land4Offerschalen(GameTestHelper helper) {
        helper.assertTrue(BuiltInRegistries.BLOCK.getKey(Z11Land4Registry.OFFERSCHAAL.get()).getPath().equals("vr_zone11_offerschaal"), "the bowl block");
        for (int n = 1; n <= 10; n++) {
            BlockPos p = plek(helper, "zone11_offerschaal_" + n);
            Stuk s = stuk(helper, p.getX(), p.getZ());
            BlockState st = s.st(p.getX(), p.getY(), p.getZ());
            helper.assertTrue(st.getBlock() == Z11Land4Registry.OFFERSCHAAL.get() && st.getValue(Z11Offerschaal.NR) == n,
                    "landing " + n + ": the empty offering bowl nr " + n + " at " + p.toShortString() + " (" + st + ")");
            helper.assertTrue(!s.id(p.getX(), p.getY() - 1, p.getZ()).equals("air"), "bowl " + n + " stands on stone");
        }
        helper.assertTrue(Z11Offerschaal.DOEL.equals(Z11Ids.MELD + ":offerschaal") && Z11Offerschaal.plek(3).equals("zone11_offerschaal_3"),
                "the bowl clicks the story's spot ids");
        helper.succeed();
    }

    @GuhTest(template = "empty", batch = B, timeoutTicks = 600)
    public static void land4PoortkamerTroonSchaal(GameTestHelper helper) {
        // the raid cushion: pink wool sunk in the floor, free above
        BlockPos r = plek(helper, "zone11_raid_ingang");
        Stuk s = stuk(helper, r.getX(), r.getZ());
        helper.assertTrue(s.id(r.getX(), r.getY() - 1, r.getZ()).equals("pink_wool") && s.id(r.getX(), r.getY(), r.getZ()).equals("air")
                && s.id(r.getX(), r.getY() + 1, r.getZ()).equals("air"), "the raid cushion in De Poortkamer");
        // the throne: an empty cell under the stone cushion (the treasure's chest comes there per player)
        BlockPos t = plek(helper, "zone11_schat_troonkussen");
        Stuk ts = stuk(helper, t.getX(), t.getZ());
        helper.assertTrue(ts.id(t.getX(), t.getY(), t.getZ()).equals("air") && ts.id(t.getX(), t.getY() + 1, t.getZ()).contains("slab")
                && !ts.id(t.getX(), t.getY() - 1, t.getZ()).equals("air"), "the throne cushion with room under it");
        // the campfires of the terrace and the camp
        for (String k : new String[] {"zone11_kampvuur_schaalrand", "zone11_kampvuur_laatste_tree"}) {
            BlockPos v = plek(helper, k);
            helper.assertTrue(stuk(helper, v.getX(), v.getZ()).id(v.getX(), v.getY(), v.getZ()).equals("campfire"), k + " is a campfire");
        }
        // the per-viewer decor in the middle of the Schaal: the Keizer's back (on the ring's height) and the full Schaal
        Stuk m = stuk(helper, Z11Ids.MIDDEN_X, Z11Ids.MIDDEN_Z);
        BlockState rug = m.st(Z11Ids.MIDDEN_X, 212, Z11Ids.MIDDEN_Z), vol = m.st(Z11Ids.MIDDEN_X, 136, Z11Ids.MIDDEN_Z);
        helper.assertTrue(rug.getBlock() instanceof Z11DecorBlok && rug.getValue(Z11DecorBlok.SOORT) == Z11DecorBlok.Soort.KEIZERRUG,
                "the Keizer's back (decor keizerrug): " + rug);
        helper.assertTrue(vol.getBlock() instanceof Z11DecorBlok && vol.getValue(Z11DecorBlok.SOORT) == Z11DecorBlok.Soort.SCHAAL_VOL,
                "the full Schaal (decor schaal_vol): " + vol);
        // the stair foot and the stair top stand on real floor; nothing falls or burns on the stair
        for (String k : new String[] {"zone11_hongertrappen", "zone11_laatste_trede", "zone11_trede900", "zone11_eerste_kom", "zone11_finale_ingang"}) {
            BlockPos p = plek(helper, k);
            Stuk q = stuk(helper, p.getX(), p.getZ());
            helper.assertTrue(!q.id(p.getX(), p.getY() - 1, p.getZ()).equals("air") && leeg(q.id(p.getX(), p.getY(), p.getZ())),
                    k + ": a floor to stand on (" + q.id(p.getX(), p.getY() - 1, p.getZ()) + " / " + q.id(p.getX(), p.getY(), p.getZ()) + ")");
        }
        helper.succeed();
    }
}
