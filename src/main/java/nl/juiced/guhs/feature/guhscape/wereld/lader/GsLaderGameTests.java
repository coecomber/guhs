package nl.juiced.guhs.feature.guhscape.wereld.lader;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import nl.juiced.guhs.feature.guhscape.gebied.GsGebieden;
import nl.juiced.guhs.feature.guhscape.gebied.GsZone;
import nl.juiced.guhs.feature.guhscape.mob.GsMonsters;
import nl.juiced.guhs.feature.guhscape.skill.berg.GsBergBlokken;
import nl.juiced.guhs.feature.guhscape.skill.berg.GsRecept;
import nl.juiced.guhs.feature.guhscape.skill.bos.GsBosWereld;
import nl.juiced.guhs.feature.guhscape.stad.GsStad;
import nl.juiced.guhs.gametest.GuhTest;

/**
 * Game tests of agent lader (golf 4; run with {@code -Pgt=GsLaderGameTests}), on the real test area of the world builder (the package
 * in data/guhs/structure/guhscape/wereld/). The test server has no guhscape dimension: the pieces are placed far away in the test
 * level, moved by a shift.
 */
public class GsLaderGameTests {
    private static final String BATCH = "gs_lader";

    private static void log(GameTestHelper h, String s) {
        h.getLevel().getServer().sendSystemMessage(Component.literal("[gs_lader] " + s));
    }

    /** One chunk slice of a piece is placed (both layers, nothing outside the slice), and a sea slice gets its sea. */
    @GuhTest(template = "empty", batch = BATCH, timeoutTicks = 400)
    public static void stukPerChunk(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        GsWereldPakket p = GsWereldLader.lees(level.getServer(), GsPlekken.PAKKET);
        h.assertTrue(p != null, "the world package is in the mod");
        h.assertTrue(p.heeftStuk(12, 18) && p.stukken.get(GsWereldPakket.cel(12, 18)).equals(new TreeSet<>(List.of(-1, 0))), "cell 12,18 has layers -1 and 0");
        BlockPos doel = h.absolutePos(BlockPos.ZERO).offset(6000, 0, 6000);
        doel = new BlockPos(doel.getX() & ~15, 0, doel.getZ() & ~15);
        BlockPos schuif = new BlockPos(doel.getX() - p.x0(12), 0, doel.getZ() - p.z0(18));
        List<int[]> plakken = GsWereldLader.plakken(p, 12, 18);
        h.assertTrue(plakken.size() == 16, "a 50x50 cell on a chunk-aligned origin is 4x4 = 16 slices, not " + plakken.size());
        int[] s = plakken.get(5);
        GsWereldLader.plaatsPlak(level, p, 12, 18, s, schuif, false);
        int grond = 0, diep = 0, buiten = 0, kolommen = 0;
        for (int x = s[0]; x <= s[2]; x++) {
            for (int z = s[1]; z <= s[3]; z++) {
                kolommen++;
                BlockPos k = new BlockPos(x, 0, z).offset(schuif);
                boolean iets = false;
                for (int y = 60; y <= 66 && !iets; y++) {
                    iets = !level.getBlockState(k.atY(y)).isAir();
                }
                grond += iets ? 1 : 0;
                diep += !level.getBlockState(k.atY(45)).isAir() ? 1 : 0;
            }
        }
        for (int z = s[1]; z <= s[3]; z++) {
            for (int y = 40; y <= 70; y++) {
                buiten += level.getBlockState(new BlockPos(s[2] + 1, y, z).offset(schuif)).isAir() ? 0 : 1;
            }
        }
        log(h, "plak " + s[0] + "," + s[1] + ".." + s[2] + "," + s[3] + ": " + grond + "/" + kolommen + " met grond, " + diep + " met bodem op y 45, " + buiten + " blokken ernaast");
        h.assertTrue(grond >= kolommen * 9 / 10, "the land layer is there: " + grond + "/" + kolommen);
        h.assertTrue(diep == kolommen, "the layer k -1 (filled from y 40) is there: " + diep + "/" + kolommen);
        h.assertTrue(buiten == 0, "nothing outside the slice: " + buiten);
        // a cell without pieces inside the frame: sea
        h.assertTrue(p.inRaam(12, 16) && !p.heeftStuk(12, 16), "cell 12,16 is sea");
        BlockPos zs = new BlockPos(doel.getX() - p.x0(12), 0, doel.getZ() + 64 - p.z0(16));
        int[] zp = GsWereldLader.plakken(p, 12, 16).get(0);
        GsWereldLader.plaatsPlak(level, p, 12, 16, zp, zs, false);
        BlockPos k = new BlockPos(zp[0], 0, zp[1]).offset(zs);
        h.assertTrue(level.getBlockState(k.atY(62)).is(Blocks.WATER) && level.getBlockState(k.atY(63)).isAir(), "sea: water up to y 62");
        h.assertTrue(level.getBlockState(k.atY(GsWereldLader.ZEE_BODEM)).is(Blocks.STONE), "sea: bottom from y 40");
        h.succeed();
    }

    /** plekken.csv and gebieden.csv of the package are the register; respawn, NPCs, gebieden, monsters and ways read from it. */
    @GuhTest(template = "empty", batch = BATCH, timeoutTicks = 100)
    public static void registerLeestCsv(GameTestHelper h) {
        GsWereldPakket p = GsPlekken.pakket();
        h.assertTrue(p != null && p.naam.equals(GsPlekken.PAKKET), "the server set the package at start");
        Map<String, Integer> soorten = new TreeMap<>();
        for (GsPlek x : p.plekken) {
            soorten.merge(x.soort(), 1, Integer::sum);
        }
        log(h, String.join(" | ", GsPlekken.status()) + " | " + String.join(" | ", GsPlekkenWereld.status()));
        h.assertTrue(p.plekken.size() == 235 && soorten.get("boom") == 194 && soorten.get("npc") == 7 && soorten.get("baas") == 3, "235 plekken: " + soorten);
        h.assertTrue(p.gebieden.size() == 15, "15 gebieden");
        // respawn and NPCs (y in the csv = the ground; feet one higher)
        h.assertTrue(GsStad.respawnTile().equals(new BlockPos(729, 65, 540)) && GsStad.respawnYaw() == 180f, "respawn from the csv: " + GsStad.respawnTile());
        h.assertTrue(GsPlekken.npcPlek("hertog_goedhart", BlockPos.ZERO).equals(new BlockPos(726, 65, 538)), "hertog from the csv");
        h.assertTrue(GsPlekken.npcPlek("bestaat_niet", BlockPos.ZERO).equals(BlockPos.ZERO), "unknown NPC: the old place");
        h.assertTrue(GsStad.doorWereld(), "the package covers Knabbelstede (the old pieces are not placed)");
        // gebieden: the csv's in, the old map zones in the frame out, the test area and the old Guhschool island stay
        List<String> ids = GsGebieden.alle().stream().map(GsZone::id).toList();
        h.assertTrue(ids.contains("csv_keienhol") && ids.contains("csv_knabbelstede") && !ids.contains("hertogsburcht") && !ids.contains("knabbelstede"),
                "gebieden from the csv: " + ids);
        h.assertTrue(ids.contains("testgebied") && ids.contains("guhschool"), "test area and Guhschool island stay");
        GsZone z = GsGebieden.plek(new BlockPos(513, 64, 23));
        h.assertTrue(z != null && z.naamSleutel().equals("Keienhol"), "the spot at the Keienhol is 'Keienhol'");
        // monsters: the chickens of the Kippenhof (an old kind) are a spawn point; koe/ram/heuvelreus wait for GsSpawnRegister
        List<GsMonsters.Spawn> spawns = GsPlekkenWereld.monsterSpawns();
        boolean kip = spawns.stream().anyMatch(s -> s.id().startsWith("plek:kip@") && s.aantal() == 8 && s.midden().equals(new BlockPos(696, 64, 542)));
        h.assertTrue(kip, "the Kippenhof is a spawn point of 8 chickens: " + spawns);
        // ways
        GsPlek in = GsOvergangen.bij(new BlockPos(470, 67, 700));
        h.assertTrue(in != null && in.id().equals("molshopengangen_in"), "the molehill is a way in");
        GsPlek uit = GsOvergangen.doel(in);
        h.assertTrue(uit != null && uit.voet().equals(new BlockPos(470, 52, 710)), "it leads to the way out in the arena");
        h.assertTrue(GsOvergangen.doel(GsPlekken.metId("ingang", "dichte_pas")) == null, "the Dichte Pas stays shut");
        h.succeed();
    }

    /** A berg plek (station,oven of Laatste Lantaarn) and the trees come out of the register onto a placed cell; a bos group too. */
    @GuhTest(template = "empty", batch = BATCH, timeoutTicks = 400)
    public static void plekUitRegister(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        GsWereldPakket p = GsPlekken.pakket();
        GsPlek oven = GsPlekken.metId("station", "oven");
        h.assertTrue(oven != null, "station,oven in the csv");
        int i = p.celVanX(oven.x()), j = p.celVanZ(oven.z());
        BlockPos doel = h.absolutePos(BlockPos.ZERO).offset(9000, 0, 9000);
        BlockPos schuif = new BlockPos((doel.getX() & ~15) - p.x0(i), 0, (doel.getZ() & ~15) - p.z0(j));
        for (int[] s : GsWereldLader.plakken(p, i, j)) {
            GsWereldLader.plaatsPlak(level, p, i, j, s, schuif, false);
        }
        int n = GsPlekkenWereld.naCel(level, p, i, j, schuif);
        BlockPos o = oven.voet().offset(schuif);
        h.assertTrue(GsBergBlokken.station(level.getBlockState(o)) == GsRecept.Station.OVEN, "the oven of Laatste Lantaarn is skills-berg's oven: "
                + level.getBlockState(o));
        long bomen = p.plekken.stream().filter(x -> x.soort().equals("boom") && p.celVanX(x.x()) == i && p.celVanZ(x.z()) == j).count();
        log(h, "cel " + i + "," + j + ": " + n + " plekken gezet, " + bomen + " bomen in de csv");
        h.assertTrue(n >= 1 + bomen, "the oven and every tree of the cell: " + n);
        // a bos group from the register (a package made here; the real one goes back after)
        GsWereldPakket echt = GsPlekken.pakket();
        try {
            GsPlekken.zet(GsWereldPakket.maak("proef", 0, 0, 1, new TreeMap<>(), List.of(new GsPlek("visplek", "net_aas", 10, 62, 10, "vijver"),
                    new GsPlek("visplek", "hengel_vlieg", 14, 62, 10, "vijver")), List.of()));
            GsBosWereld.vergeet();
            GsBosWereld.definieer();
            List<String> info = GsBosWereld.info();
            h.assertTrue(info.stream().anyMatch(r -> r.startsWith("csv_vijver")), "the fishing group 'vijver' of the register: " + info);
            h.assertTrue(info.stream().noneMatch(r -> r.startsWith("knabbel_west")), "the old town groups give way: " + info);
        } finally {
            GsPlekken.zet(echt);
            GsBosWereld.vergeet();
        }
        h.succeed();
    }
}
