package nl.juiced.guhs.feature.guhscape.wereld.lader;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CrossCollisionBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.LecternBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
import nl.juiced.guhs.feature.guhscape.skill.berg.GsBergPlekken;
import nl.juiced.guhs.feature.guhscape.skill.berg.GsRecept;
import nl.juiced.guhs.feature.guhscape.skill.berg.GsRots;
import nl.juiced.guhs.feature.guhscape.skill.berg.GsRune;

/**
 * Golf 4 lader: the Guhschool's 19 stations on the 9 places of the new island (v4 world, "Guhschool-eiland" 878,832..946,892).
 * The island of the world builder has the nine guides of the nine places (Juf, Opa, Splinter, Aanbrand, Bonk, Stoerpoot, Kluis,
 * Mompel, Roeisnor) and their skill objects; the other ten stations get a spot next to one of those places (several stations per
 * place):
 * <ul>
 *   <li>Schoolplein (Juf): besturing (the gate) + bouwen (Timmerguh Morgen's plot) + parcours (Coach Hupsakee's mini course in
 *   the meadow east of it, running west);</li>
 *   <li>Zakkenhoek (Opa): inventaris;</li>
 *   <li>Splinterbosje (Splinter): bos + strikken (Jager Stilletjes' snare field south of the trees);</li>
 *   <li>Aanbrandvijver (Aanbrand): vijver + moestuin (Tuinvrouw Onkruid: two patches and the herb bed west of the pond);</li>
 *   <li>Smidje van Bonk (Bonk): mijn + werkplaats (Juffrouw Priegel: potter's wheel, fletching table) + runen (Meester Kribbel:
 *   the krabbel rock and the Zucht altar south of the smithy);</li>
 *   <li>Rattenkuil (Stoerpoot): oefenveld + schietbaan (Schutter Mikmis) + toverkring (Tovenaar Sputter) + rattenhok (Piepschuw);</li>
 *   <li>Guhschool-kapel (Mompel): kapel (the grave);</li>
 *   <li>Bank (Kluis): bank + kraampje (Kramer Achterdocht's practice stall and chest);</li>
 *   <li>Steiger (Roeisnor): the boat.</li>
 * </ul>
 * The positions are checked against the v4 pieces (free grass, no paths, no props of the builder; tools in the lader report). They
 * are an extra of the register ({@code anker,<id>} / {@code npc,<id>} plekken added by {@link #voegToe}) as long as the csv itself
 * has no line for the id, and only when the package's island is this one (every spot inside "Guhschool-eiland"). The props are
 * built by {@link #zorg} on free grass, only where the key block is missing (a re-placed cell gets them back; a mined rock stays).
 */
public final class GsSchoolEiland {
    /** Anchor id -> feet x, y, z (y 64 = on the grass of y 63). */
    public static final Map<String, int[]> ANKERS = new LinkedHashMap<>();
    /** Guide id -> feet x, z and facing (n/o/z/w). */
    public static final Map<String, String[]> GIDSEN = new LinkedHashMap<>();
    /** The island's name in gebieden.csv. */
    public static final String EILAND = "Guhschool-eiland";

    static {
        a("besturing_hekje", 896, 64, 856);
        a("bouwen_kavel", 888, 64, 857);
        // the mini course (Behendigheid.MINI, runs west from the start; the other anchors as on the old island)
        a("parcours_start", 921, 64, 860);
        a("parcours_balk", 916, 65, 860);
        a("parcours_stapstenen", 907, 64, 859);
        a("parcours_zigzag", 903, 65, 857);
        a("parcours_eind", 901, 64, 853);
        a("jagen_hol", 912, 64, 847);
        a("jagen_strik_1", 909, 64, 849);
        a("jagen_strik_2", 915, 64, 848);
        a("landbouw_vak_1", 924, 64, 854);
        a("landbouw_vak_2", 927, 64, 854);
        a("kruiden_bed", 925, 64, 859);
        for (int i = 0; i < 5; i++) {
            a("oefenveld_pop_" + (i + 1), 902 + 2 * i, 64, 864);
        }
        a("schietbaan_stand", 907, 64, 873);
        a("schietbaan_doel_1", 904, 64, 878);
        a("schietbaan_doel_2", 907, 64, 878);
        a("schietbaan_doel_3", 910, 64, 878);
        a("magie_pop", 902, 64, 869);
        a("magie_boek", 900, 64, 867);
        a("gebed_graf", 897, 64, 881);
        a("runen_altaar", 930, 64, 877);
        a("runen_steenhoop", 927, 64, 879);
        a("dieverij_kraam", 920, 64, 884);
        a("dieverij_kist", 915, 64, 885);
        a("ambacht_pottenbak", 926, 64, 865);
        a("pijlmaken_tafel", 929, 64, 865);

        g("timmerguh_morgen", 886, 854, "z");
        g("coach_hupsakee", 922, 862, "w");
        g("jager_stilletjes", 906, 849, "o");
        g("tuinvrouw_onkruid", 929, 857, "w");
        g("tovenaar_sputter", 899, 869, "o");
        g("schutter_mikmis", 911, 873, "w");
        g("rattenvanger_piepschuw", 923, 872, "w");
        g("meester_kribbel", 933, 879, "w");
        g("kramer_achterdocht", 924, 883, "w");
        g("juffrouw_priegel", 928, 863, "z");
    }

    private static void a(String id, int x, int y, int z) {
        ANKERS.put(id, new int[] {x, y, z});
    }

    private static void g(String id, int x, int z, String kant) {
        GIDSEN.put(id, new String[] {String.valueOf(x), String.valueOf(z), kant});
    }

    private GsSchoolEiland() {
    }

    // =====================================================================================================================
    // the register's extra (GsPlekken.zetStil)
    // =====================================================================================================================

    /** Is this package's island the one these spots were made for (every spot inside its "Guhschool-eiland")? */
    public static boolean past(@Nullable GsWereldPakket p) {
        GsWereldPakket.Gebied e = p == null ? null : p.gebied(EILAND);
        if (e == null) {
            return false;
        }
        for (int[] v : ANKERS.values()) {
            if (v[0] < e.x0() || v[0] > e.x1() || v[2] < e.z0() || v[2] > e.z1()) {
                return false;
            }
        }
        return true;
    }

    /** Adds the anchors and guides the csv has no line for (kinds "anker" and "npc"; y in the csv sense = the block below the feet). */
    static void voegToe(@Nullable GsWereldPakket p, Map<String, List<GsPlek>> perSoort) {
        if (!past(p)) {
            return;
        }
        List<GsPlek> ankers = perSoort.computeIfAbsent("anker", s -> new ArrayList<>());
        for (Map.Entry<String, int[]> e : ANKERS.entrySet()) {
            if (ankers.stream().noneMatch(x -> x.id().equals(e.getKey()))) {
                int[] v = e.getValue();
                ankers.add(new GsPlek("anker", e.getKey(), v[0], v[1] - 1, v[2], "guhschool"));
            }
        }
        List<GsPlek> npcs = perSoort.computeIfAbsent("npc", s -> new ArrayList<>());
        for (Map.Entry<String, String[]> e : GIDSEN.entrySet()) {
            if (npcs.stream().noneMatch(x -> x.id().equals(e.getKey()))) {
                String[] v = e.getValue();
                npcs.add(new GsPlek("npc", e.getKey(), Integer.parseInt(v[0]), 63, Integer.parseInt(v[1]), v[2]));
            }
        }
    }

    // =====================================================================================================================
    // the props (GsGuhschool's tick, world mode)
    // =====================================================================================================================

    @Nullable
    private static BlockPos anker(String id) {
        GsPlek p = GsPlekken.metId("anker", id);
        return p == null ? null : p.voet();
    }

    /**
     * Builds the props that are missing (key block air: a cell placed fresh or anew). Cheap when all is there (one block read per
     * prop). Returns how many props were (re)built.
     */
    public static int zorg(ServerLevel level) {
        if (!past(GsPlekken.pakket())) {
            return 0;
        }
        int n = repareer(level, BlockPos.ZERO);
        kooi();
        for (String id : ANKERS.keySet()) {
            BlockPos a = anker(id);
            if (a == null || !level.isLoaded(a)) {
                continue;
            }
            n += zet(level, id, a) ? 1 : 0;
        }
        return n;
    }

    /**
     * Fixes of the builder's island (v4) that the tour needs, until the world builder fixes them in the pieces: the step down into
     * the Rattenkuil (918,63,871, inside the open gate) faces south, so its tall back is a wall to GsPad and nobody gets in to the
     * rats; facing north it is a half step from the gate down to the pit floor. Returns how many were fixed.
     */
    /**
     * Golf 4 samenvoeg (lead): the Rattenkuil is a cage for its rats (the csv's and the tour's): they stay on the pit floor (x 916..920,
     * z 871..875, below the fence ring 915..921 / 870..876) and only fight a guh who came down into the pit; nobody walking past is hit.
     */
    public static final nl.juiced.guhs.feature.guhscape.mob.GsMonsterBrein.Kooi RATTENKUIL = new nl.juiced.guhs.feature.guhscape.mob.GsMonsterBrein.Kooi(
            916, 871, 920, 875, 60, 66);

    static void kooi() {
        nl.juiced.guhs.feature.guhscape.mob.GsMonsterBrein.zetKooi("rattenkuil", RATTENKUIL);
    }

    static int repareer(ServerLevel level, BlockPos schuif) {
        BlockPos trede = new BlockPos(918, 63, 871).offset(schuif);
        if (!level.isLoaded(trede)) {
            return 0;
        }
        BlockState st = level.getBlockState(trede);
        if (st.is(Blocks.SPRUCE_STAIRS) && st.getValue(net.minecraft.world.level.block.StairBlock.FACING) == Direction.SOUTH) {
            level.setBlock(trede, st.setValue(net.minecraft.world.level.block.StairBlock.FACING, Direction.NORTH), Block.UPDATE_CLIENTS);
            return 1;
        }
        return 0;
    }

    private static boolean leeg(ServerLevel level, BlockPos b) {
        return level.getBlockState(b).isAir();
    }

    private static void z(ServerLevel level, BlockPos b, BlockState s) {
        level.setBlock(b, s, Block.UPDATE_CLIENTS);
    }

    /** One prop when its key block is gone; true = built. */
    static boolean zet(ServerLevel level, String id, BlockPos a) {
        if (id.startsWith("oefenveld_pop_")) {
            return pop(level, a, Blocks.TARGET.defaultBlockState());
        }
        if (id.startsWith("schietbaan_doel_")) {
            if (!leeg(level, a.above())) {
                return false;
            }
            z(level, a, Blocks.HAY_BLOCK.defaultBlockState());
            z(level, a.above(), Blocks.TARGET.defaultBlockState());
            return true;
        }
        switch (id) {
            case "besturing_hekje" -> {
                if (!leeg(level, a)) {
                    return false;
                }
                z(level, a, Blocks.SPRUCE_FENCE_GATE.defaultBlockState().setValue(FenceGateBlock.FACING, Direction.SOUTH).setValue(FenceGateBlock.OPEN, true));
                z(level, a.west(), Blocks.SPRUCE_FENCE.defaultBlockState());
                z(level, a.east(), Blocks.SPRUCE_FENCE.defaultBlockState());
                verbind(level, a.west(), a.east());
                return true;
            }
            case "bouwen_kavel" -> {
                if (!leeg(level, a)) {
                    return false;
                }
                z(level, a, Blocks.SPRUCE_FENCE_GATE.defaultBlockState().setValue(FenceGateBlock.FACING, Direction.SOUTH));
                z(level, a.west(), Blocks.SPRUCE_FENCE.defaultBlockState());
                z(level, a.east(), Blocks.SPRUCE_FENCE.defaultBlockState());
                z(level, a.south(), Blocks.OAK_PLANKS.defaultBlockState());
                z(level, a.south().east(), Blocks.OAK_SLAB.defaultBlockState());
                verbind(level, a.west(), a.east());
                return true;
            }
            case "parcours_start" -> {
                return parcours(level, a);
            }
            case "jagen_hol" -> {
                if (!leeg(level, a)) {
                    return false;
                }
                z(level, a.below(), Blocks.COARSE_DIRT.defaultBlockState());
                z(level, a, Blocks.FERN.defaultBlockState());
                return true;
            }
            case "kruiden_bed" -> {
                if (!leeg(level, a)) {
                    return false;
                }
                BlockState[] bloem = {Blocks.FERN.defaultBlockState(), Blocks.AZURE_BLUET.defaultBlockState(), Blocks.ALLIUM.defaultBlockState(),
                        Blocks.LILY_OF_THE_VALLEY.defaultBlockState()};
                int i = 0;
                for (int dx = -1; dx <= 2; dx++) {
                    for (int dz = -1; dz <= 2; dz++) {
                        BlockPos b = a.offset(dx, 0, dz);
                        z(level, b.below(), Blocks.ROOTED_DIRT.defaultBlockState());
                        z(level, b, bloem[i++ % bloem.length]);
                    }
                }
                return true;
            }
            case "magie_pop" -> {
                return pop(level, a, Blocks.PURPLE_WOOL.defaultBlockState());
            }
            case "magie_boek" -> {
                if (!leeg(level, a)) {
                    return false;
                }
                z(level, a, Blocks.LECTERN.defaultBlockState().setValue(LecternBlock.FACING, Direction.WEST));
                return true;
            }
            case "schietbaan_stand" -> {
                if (level.getBlockState(a.below()).is(Blocks.SPRUCE_PLANKS)) {
                    return false;
                }
                z(level, a.below(), Blocks.SPRUCE_PLANKS.defaultBlockState());
                return true;
            }
            case "gebed_graf" -> {
                if (!leeg(level, a.north())) {
                    return false;
                }
                z(level, a.below(), Blocks.COARSE_DIRT.defaultBlockState());
                z(level, a.north(), Blocks.COBBLESTONE_WALL.defaultBlockState());
                verbind(level, a.north(), a.north());
                return true;
            }
            case "runen_altaar" -> {
                if (!leeg(level, a)) {
                    return false;
                }
                GsBergPlekken.zetAltaar(level, a, GsRune.ZUCHT);
                return true;
            }
            case "runen_steenhoop" -> {
                if (!leeg(level, a)) {
                    return false;
                }
                GsBergPlekken.zetRots(level, a, GsRots.KRABBEL);
                return true;
            }
            case "ambacht_pottenbak" -> {
                if (!leeg(level, a)) {
                    return false;
                }
                GsBergPlekken.zetStation(level, a, GsRecept.Station.WIEL, Direction.EAST);
                return true;
            }
            case "pijlmaken_tafel" -> {
                if (!leeg(level, a)) {
                    return false;
                }
                z(level, a, Blocks.FLETCHING_TABLE.defaultBlockState());
                return true;
            }
            case "dieverij_kist" -> {
                // the two patches, the practice stall and the chest: skills-dorp's own builder for place GS (on these anchors)
                if (!leeg(level, a)) {
                    return false;
                }
                nl.juiced.guhs.feature.guhscape.skill.dorp.DorpBouw.bouw(level, nl.juiced.guhs.feature.guhscape.skill.dorp.DorpPlekken.Plaats.GS);
                return true;
            }
            default -> {
                return false;
            }
        }
    }

    /** A straw dummy: fence, hay bale, a head on top. */
    private static boolean pop(ServerLevel level, BlockPos a, BlockState hoofd) {
        if (!leeg(level, a.above(2))) {
            return false;
        }
        z(level, a, Blocks.SPRUCE_FENCE.defaultBlockState());
        z(level, a.above(), Blocks.HAY_BLOCK.defaultBlockState());
        z(level, a.above(2), hoofd);
        return true;
    }

    /**
     * The mini course as on the old island (Behendigheid.MINI, relative to the start, running west): the balance beam with its
     * rails, the ditch with four stepping stones, the slab zigzag and the finish flag.
     */
    private static boolean parcours(ServerLevel level, BlockPos s) {
        BlockPos vlag = s.offset(-21, 3, -8);
        if (!leeg(level, vlag) || !level.isLoaded(s.offset(-21, 0, -8))) {
            return false;
        }
        BlockState slab = Blocks.SPRUCE_SLAB.defaultBlockState();
        z(level, s.offset(-8, 0, 0), slab);
        z(level, s.offset(-1, 0, 0), slab);
        for (int dx = -7; dx <= -2; dx++) {
            z(level, s.offset(dx, 0, 0), Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X));
            z(level, s.offset(dx, 0, -1), Blocks.SPRUCE_FENCE.defaultBlockState());
            z(level, s.offset(dx, 0, 1), Blocks.SPRUCE_FENCE.defaultBlockState());
        }
        for (int dx = -15; dx <= -12; dx++) {
            for (int dz = -7; dz <= 2; dz++) {
                BlockState st = dz != -1 ? Blocks.WATER.defaultBlockState()
                        : (dx % 2 != 0 ? Blocks.SPRUCE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP) : Blocks.SPRUCE_PLANKS.defaultBlockState());
                z(level, s.offset(dx, -1, dz), st);
            }
        }
        int[][] zig = {{-20, -6}, {-19, -5}, {-19, -4}, {-18, -3}, {-18, -2}, {-17, -1}};
        for (int[] p : zig) {
            z(level, s.offset(p[0], 0, p[1]), Blocks.OAK_SLAB.defaultBlockState());
        }
        for (int dy = 0; dy <= 3; dy++) {
            z(level, s.offset(-21, dy, -8), Blocks.SPRUCE_FENCE.defaultBlockState());
        }
        z(level, s.offset(-21, 2, -7), Blocks.PINK_WOOL.defaultBlockState());
        z(level, s.offset(-21, 3, -7), Blocks.PINK_WOOL.defaultBlockState());
        verbind(level, s.offset(-21, 0, -8), s.offset(0, 3, 1));
        return true;
    }

    /** Fences, walls and gates get their shapes from their neighbours. */
    private static void verbind(ServerLevel level, BlockPos van, BlockPos tot) {
        for (BlockPos b : BlockPos.betweenClosed(van.offset(-1, 0, -1), tot.offset(1, 0, 1))) {
            BlockState st = level.getBlockState(b);
            if (st.getBlock() instanceof CrossCollisionBlock || st.getBlock() instanceof WallBlock || st.getBlock() instanceof FenceGateBlock) {
                BlockState nieuw = Block.updateFromNeighbourShapes(st, level, b);
                if (nieuw != st) {
                    level.setBlock(b, nieuw, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                }
            }
        }
    }

    /** The anchors of the old island that have no spot on the new one (no step of the tour uses them; decoration only). */
    public static final List<String> ZONDER_PLEK = List.of("inventaris_kist", "bos_eik", "mijn_gangetje", "ambacht_werkbank", "kruiden_tafel");
}
