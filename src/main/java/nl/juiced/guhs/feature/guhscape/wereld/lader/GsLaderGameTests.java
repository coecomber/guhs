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
        // the full world: every cell of the frame (26 x 28) has its two layers
        h.assertTrue(p.stukken.size() == 728 && p.stukken.values().stream().allMatch(l -> l.equals(new TreeSet<>(List.of(-1, 0)))),
                "728 cells with layers -1 and 0: " + p.stukken.size());
        // a cell without pieces inside the frame is sea (a package made here: pieces at 0,0 and 2,0, so 1,0 is sea)
        Map<Long, TreeSet<Integer>> twee = new TreeMap<>();
        twee.put(GsWereldPakket.cel(0, 0), new TreeSet<>(List.of(0)));
        twee.put(GsWereldPakket.cel(2, 0), new TreeSet<>(List.of(0)));
        GsWereldPakket zp = GsWereldPakket.maak("proef", 0, 0, 1, twee, List.of(), List.of());
        h.assertTrue(zp.inRaam(1, 0) && !zp.heeftStuk(1, 0), "cell 1,0 of the proef package is sea");
        BlockPos zs = new BlockPos(doel.getX() - zp.x0(1), 0, doel.getZ() + 64 - zp.z0(0));
        int[] zpl = GsWereldLader.plakken(zp, 1, 0).get(0);
        GsWereldLader.plaatsPlak(level, zp, 1, 0, zpl, zs, false);
        BlockPos k = new BlockPos(zpl[0], 0, zpl[1]).offset(zs);
        h.assertTrue(level.getBlockState(k.atY(62)).is(Blocks.WATER) && level.getBlockState(k.atY(63)).isAir(), "sea: water up to y 62");
        h.assertTrue(level.getBlockState(k.atY(GsWereldLader.ZEE_BODEM)).is(Blocks.STONE), "sea: bottom from y 40");
        // clearing first (the world always does: old builds go): a block in the air of a slice is gone after placing it again
        BlockPos los = new BlockPos(s[0], 99, s[1]).offset(schuif);
        level.setBlock(los, Blocks.GLOWSTONE.defaultBlockState(), 2);
        GsWereldLader.plaatsPlak(level, p, 12, 18, s, schuif, true);
        h.assertTrue(level.getBlockState(los).isAir(), "an old block in the slice's air is cleared: " + level.getBlockState(los));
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
        h.assertTrue(p.plekken.size() == 8634 && soorten.get("boom") == 8231 && soorten.get("npc") == 53 && soorten.get("baas") == 11, "8634 plekken: " + soorten);
        h.assertTrue(p.gebieden.size() == 111, "111 gebieden: " + p.gebieden.size());
        // respawn and NPCs (y in the csv = the ground; feet one higher)
        h.assertTrue(GsStad.respawnTile().equals(new BlockPos(729, 65, 540)) && GsStad.respawnYaw() == 180f, "respawn from the csv: " + GsStad.respawnTile());
        h.assertTrue(GsPlekken.npcPlek("hertog_goedhart", BlockPos.ZERO).equals(new BlockPos(726, 65, 538)), "hertog from the csv");
        h.assertTrue(GsPlekken.npcPlek("bestaat_niet", BlockPos.ZERO).equals(BlockPos.ZERO), "unknown NPC: the old place");
        h.assertTrue(GsStad.doorWereld(), "the package covers Knabbelstede (the old pieces are not placed)");
        h.assertTrue(nl.juiced.guhs.feature.guhscape.wereld.GsTestgebied.onderWereld(), "the package covers the POC test area (it is never built)");
        // gebieden: the csv's in; the old map zones in the frame out (also the old Guhschool island and the POC test area)
        List<String> ids = GsGebieden.alle().stream().map(GsZone::id).toList();
        h.assertTrue(ids.contains("csv_keienhol") && ids.contains("csv_knabbelstede") && ids.contains("csv_guhschool-eiland") && !ids.contains("hertogsburcht")
                && !ids.contains("knabbelstede") && !ids.contains("guhschool") && !ids.contains("testgebied"), "gebieden from the csv: " + ids);
        h.assertTrue(ids.contains("ritme_arena"), "the ritme arena stays");
        GsZone z = GsGebieden.plek(new BlockPos(513, 64, 23));
        h.assertTrue(z != null && z.naamSleutel().equals("Keienhol"), "the spot at the Keienhol is 'Keienhol'");
        // monsters: the chickens of the Kippenhof (an old kind) are a spawn point; no POC monsters in the new world
        List<GsMonsters.Spawn> spawns = GsPlekkenWereld.monsterSpawns();
        boolean kip = spawns.stream().anyMatch(s -> s.id().startsWith("plek:kip@") && s.aantal() == 8 && s.midden().equals(new BlockPos(696, 64, 542)));
        h.assertTrue(kip, "the Kippenhof is a spawn point of 8 chickens: " + spawns);
        h.assertTrue(GsMonsters.alle(h.getLevel()).stream().noneMatch(s -> s.id().startsWith("test_")), "no POC monsters");
        // ways
        GsPlek in = GsOvergangen.bij(new BlockPos(470, 67, 700));
        h.assertTrue(in != null && in.id().equals("molshopengangen_in"), "the molehill is a way in");
        GsPlek uit = GsOvergangen.doel(in);
        h.assertTrue(uit != null && uit.voet().equals(new BlockPos(470, 52, 710)), "it leads to the way out in the arena");
        GsPlek pont = GsOvergangen.doel(GsPlekken.metId("boot", "veerpont_knabbelkade"));
        h.assertTrue(pont != null && pont.id().equals("veerpont_snorrehaven") && GsOvergangen.prijs(GsPlekken.metId("boot", "veerpont_knabbelkade")) == 5,
                "the ferry goes to Snorrehaven for 5 guhlden: " + pont);
        h.assertTrue(GsOvergangen.doel(GsPlekken.metId("ingang", "tombe")) == null, "the Tombe stays shut (raid later)");
        h.succeed();
    }

    /** A berg plek (the first station,oven: the Smidse of Knabbelstede) and the trees come out of the register onto a placed cell; a bos group too. */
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
        h.assertTrue(GsBergBlokken.station(level.getBlockState(o)) == GsRecept.Station.OVEN, "the Smidse oven is skills-berg's oven: "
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

    /**
     * The Guhschool on the new island: all 19 guides and every anchor a step of the tour uses have a spot on the island (the nine of
     * the csv + GsSchoolEiland), the props are built on free ground, and from the start every guide and every anchor is reachable on
     * foot (GsPad's rules) on the island's own cells (placed far away in the test level).
     */
    @GuhTest(template = "empty", batch = BATCH, timeoutTicks = 600)
    public static void guhschoolEiland(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        GsWereldPakket p = GsPlekken.pakket();
        GsWereldPakket.Gebied e = p.gebied(GsSchoolEiland.EILAND);
        h.assertTrue(e != null && GsSchoolEiland.past(p), "the package has the Guhschool-eiland these spots were made for");
        h.assertTrue(nl.juiced.guhs.feature.guhscape.guhschool.GsGuhschool.doorWereld(), "the island comes from the package");
        java.util.function.Predicate<BlockPos> op = b -> b.getX() >= e.x0() - 8 && b.getX() <= e.x1() + 8 && b.getZ() >= e.z0() - 8 && b.getZ() <= e.z1() + 8;   // (+ the jetties)
        List<String> fout = new java.util.ArrayList<>();
        Map<String, BlockPos> gidsen = new TreeMap<>();
        for (String id : nl.juiced.guhs.feature.guhscape.guhschool.GsGuhschoolData.GIDS_ID) {
            GsPlek g = GsPlekken.metId("npc", id);
            if (g == null || !op.test(g.voet())) {
                fout.add("gids " + id);
            } else {
                gidsen.put(id, g.voet());
            }
        }
        Map<String, BlockPos> ankers = new TreeMap<>();
        for (String id : nl.juiced.guhs.feature.guhscape.guhschool.GsGuhschoolData.ANKER_ID) {
            if (GsSchoolEiland.ZONDER_PLEK.contains(id)) {
                continue;
            }
            BlockPos a = nl.juiced.guhs.feature.guhscape.guhschool.GsGuhschool.anker(id);
            if (a == null || !op.test(a)) {
                fout.add("anker " + id + " " + a);
            } else {
                ankers.put(id, a);
            }
        }
        h.assertTrue(fout.isEmpty(), "every guide and anchor on the island: " + fout);
        // the island's cells, moved far away
        int i0 = p.celVanX(e.x0() - 8), i1 = p.celVanX(e.x1() + 8), j0 = p.celVanZ(e.z0() - 8), j1 = p.celVanZ(e.z1() + 8);
        BlockPos doel = h.absolutePos(BlockPos.ZERO).offset(12000, 0, 12000);
        BlockPos schuif = new BlockPos((doel.getX() & ~15) - p.x0(i0), 0, (doel.getZ() & ~15) - p.z0(j0));
        for (int i = i0; i <= i1; i++) {
            for (int j = j0; j <= j1; j++) {
                for (int[] s : GsWereldLader.plakken(p, i, j)) {
                    GsWereldLader.plaatsPlak(level, p, i, j, s, schuif, false);
                }
                GsPlekkenWereld.naCel(level, p, i, j, schuif);
            }
        }
        int gebouwd = GsSchoolEiland.repareer(level, schuif);
        h.assertTrue(gebouwd == 1, "the Rattenkuil's step is turned round (until the builder fixes it)");
        for (String id : GsSchoolEiland.ANKERS.keySet()) {
            if (!id.equals("dieverij_kist")) {   // (skills-dorp builds the patches, stall and chest on the real spots only)
                gebouwd += GsSchoolEiland.zet(level, id, GsPlekken.metId("anker", id).voet().offset(schuif)) ? 1 : 0;
            }
        }
        BlockPos hekje = ankers.get("besturing_hekje").offset(schuif), start = ankers.get("parcours_start").offset(schuif);
        h.assertTrue(level.getBlockState(hekje).getBlock() instanceof net.minecraft.world.level.block.FenceGateBlock, "the gate stands: " + level.getBlockState(hekje));
        h.assertTrue(level.getBlockState(start.offset(-21, 3, -7)).is(Blocks.PINK_WOOL) && level.getBlockState(start.offset(-4, 0, 0)).is(Blocks.STRIPPED_SPRUCE_LOG),
                "the mini course stands");
        h.assertTrue(level.getBlockState(ankers.get("oefenveld_pop_3").offset(schuif).above(2)).is(Blocks.TARGET), "a straw dummy stands");
        // on foot from the start (GsPad's steps, inside the island)
        BlockPos van = GsPlekken.metId("respawn", "guhschool_start").voet().offset(schuif);
        h.assertTrue(nl.juiced.guhs.feature.guhscape.kern.GsPad.staanbaar(level, van), "the start tile is standable");
        java.util.Set<Long> gezien = new java.util.HashSet<>();
        java.util.ArrayDeque<BlockPos> rij = new java.util.ArrayDeque<>();
        gezien.add(van.asLong());
        rij.add(van);
        List<BlockPos> bereikt = new java.util.ArrayList<>();
        while (!rij.isEmpty()) {
            BlockPos t = rij.poll();
            bereikt.add(t);
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    BlockPos q = dx == 0 && dz == 0 ? null : nl.juiced.guhs.feature.guhscape.kern.GsPad.stap(level, t, dx, dz);
                    if (q != null && op.test(q.offset(-schuif.getX(), 0, -schuif.getZ())) && gezien.add(q.asLong())) {
                        rij.add(q);
                    }
                }
            }
        }
        List<String> weg = new java.util.ArrayList<>();
        for (Map.Entry<String, BlockPos> g : gidsen.entrySet()) {
            if (afstand(bereikt, g.getValue().offset(schuif)) > 1) {
                weg.add("gids " + g.getKey() + " (" + afstand(bereikt, g.getValue().offset(schuif)) + ")");
            }
        }
        for (Map.Entry<String, BlockPos> a : ankers.entrySet()) {
            int d = afstand(bereikt, a.getValue().offset(schuif));
            if (d > 2) {
                weg.add("anker " + a.getKey() + " (" + d + ")");
            }
        }
        log(h, "Guhschool: " + gidsen.size() + " gidsen, " + ankers.size() + " ankers, " + gebouwd + " dingen gezet, " + bereikt.size() + " tegels te voet; niet bereikbaar: " + weg);
        h.assertTrue(weg.isEmpty(), "every guide (next to it) and every anchor (within 2) reachable on foot from the start: " + weg);
        h.succeed();
    }

    /** The smallest step distance (x/z, y within 2) from a reached tile to {@code b}. */
    private static int afstand(List<BlockPos> bereikt, BlockPos b) {
        int best = Integer.MAX_VALUE;
        for (BlockPos t : bereikt) {
            if (Math.abs(t.getY() - b.getY()) <= 2) {
                best = Math.min(best, Math.max(Math.abs(t.getX() - b.getX()), Math.abs(t.getZ() - b.getZ())));
            }
        }
        return best;
    }
}
