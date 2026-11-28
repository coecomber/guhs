package nl.juiced.guhs.feature.vadsrijk.contra;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CopperBulbBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;

/**
 * VW-CONTRA: the static frames of the machines (the parts that never move), written as real blocks around the anchor: free to
 * draw (chunk mesh) and with collision. Voxel (x,y,z) = block offset from the anchor at facing south; the anchor's own spot is
 * never written. Also the shared measurements the client's moving parts are fitted to.
 */
public final class Bouwwerken {
    private Bouwwerken() {
    }

    // ---- palette (waxed copper: it must never turn green by itself) -----------------------------------------------------------
    static final BlockState CU = Blocks.WAXED_CUT_COPPER.defaultBlockState();
    static final BlockState CUB = Blocks.WAXED_COPPER_BLOCK.defaultBlockState();
    static final BlockState CUO = Blocks.WAXED_OXIDIZED_CUT_COPPER.defaultBlockState();
    static final BlockState CUOB = Blocks.WAXED_OXIDIZED_COPPER.defaultBlockState();
    static final BlockState ROOSTER = Blocks.WAXED_COPPER_GRATE.defaultBlockState();
    static final BlockState GOUD = Blocks.GOLD_BLOCK.defaultBlockState();
    static final BlockState GLAS = Blocks.GLASS.defaultBlockState();
    static final BlockState ROZE = Blocks.PINK_WOOL.defaultBlockState();
    static final BlockState ROZE_BETON = Blocks.PINK_CONCRETE.defaultBlockState();
    static final BlockState MAGENTA = Blocks.MAGENTA_CONCRETE.defaultBlockState();
    static final BlockState ZWART = Blocks.BLACK_CONCRETE.defaultBlockState();
    static final BlockState BAKSTEEN = Blocks.BRICKS.defaultBlockState();
    static final BlockState DONKER = Blocks.POLISHED_DEEPSLATE.defaultBlockState();
    static final BlockState PAAL = Blocks.POLISHED_DEEPSLATE_WALL.defaultBlockState();
    static final BlockState STAAF = Blocks.WAXED_LIGHTNING_ROD.defaultBlockState();
    static final BlockState LAMP_UIT = Blocks.WAXED_COPPER_BULB.defaultBlockState().setValue(CopperBulbBlock.LIT, false);
    static final BlockState LAMP_AAN = Blocks.WAXED_COPPER_BULB.defaultBlockState().setValue(CopperBulbBlock.LIT, true);

    // ---- deco blocks of the Vadswatt deco slice (guhs_vw_tools/DECO_IDS.md), looked up by id with a vanilla stand-in -----------

    /** A block of the deco slice by id (its default state), or the stand-in when this build does not have it. */
    static BlockState deco(String id, BlockState reserve) {
        return net.minecraft.core.registries.BuiltInRegistries.BLOCK.getOptional(nl.juiced.guhs.Guhs.id(id))
                .map(Block::defaultBlockState).orElse(reserve);
    }

    /** Sets a property by name when the state has it (for deco blocks we do not compile against). */
    static BlockState met(BlockState s, String naam, String waarde) {
        for (var p : s.getProperties()) {
            if (p.getName().equals(naam)) {
                return metWaarde(s, p, waarde);
            }
        }
        return s;
    }

    private static <T extends Comparable<T>> BlockState metWaarde(BlockState s, net.minecraft.world.level.block.state.properties.Property<T> p, String w) {
        return p.getValue(w).map(v -> s.setValue(p, v)).orElse(s);
    }

    // ---- shared measurements (render space: origin = bottom centre of the anchor block) ----------------------------------------
    /** Zonnekroon: the mirror spots (block offsets), the head height, the crown height. */
    public static final List<int[]> SPIEGELS = spiegels();
    public static final float SPIEGEL_Y = 2.6f, KROON_Y = 26f;
    /** Bubbelbatterijen: per tower {x, z, straal (x10), hoogte}. */
    public static final int[][] TORENS = {{0, -4, 26, 18}, {-5, -1, 21, 14}, {5, -1, 21, 14}, {-3, 4, 21, 11}, {3, 4, 21, 11}};
    /** Stoomgeisers: the ring radius of the small jets (the zone-7 plaza's own basins) and of the floor lamps. */
    public static final int GEISER_RING = 8, LAMP_RING = 6;
    /**
     * Raderkade: the wheel's centre (the anchor sits in the niche's back wall at axle height; the niche is x -7..7, y -7..7,
     * z 1..3, canal water in it up to y -4).
     */
    public static final float RAD_Y = 0.5f, RAD_Z = 2f;
    /** Windvlieger: the cable leaves the top of the winch house dome here. */
    public static final float LIER_Y = 12f;
    /** Vadsschroef: the screw runs from (0, -0.5, 0) up and back (-z) to this end, inside the drive house by the terrace tank. */
    public static final float SCHROEF_Y = 12.5f, SCHROEF_Z = -19.5f;
    /** Raderlift: the axle height and the arm length (tub water: lower y+0.9, upper y+15.9 = the aqueduct's water). */
    public static final float LIFT_AS_Y = 8f, LIFT_ARM = 7.5f;

    private static List<int[]> spiegels() {
        List<int[]> l = new ArrayList<>();
        int n = 130;
        for (int i = 0; i < n && l.size() < 120; i++) {
            double r = 7 + 37 * Math.sqrt((i + 0.5) / n), a = i * 2.39996323;
            int x = (int) Math.round(r * Math.sin(a)), z = (int) Math.round(r * Math.cos(a));
            boolean vrij = true;
            for (int[] p : l) {
                if (Math.abs(p[0] - x) < 3 && Math.abs(p[1] - z) < 3) {
                    vrij = false;
                    break;
                }
            }
            if (vrij) {
                l.add(new int[]{x, z});
            }
        }
        return l;
    }

    /** The geiser spots: index 0..5 = the small ones on the ring (every 60 degrees from +x), 6 = the big one in the middle. */
    public static int[] geiser(int i) {
        if (i >= 6) {
            return new int[]{0, 0};
        }
        double a = Math.toRadians(i * 60);
        return new int[]{(int) Math.floor(0.5 + GEISER_RING * Math.cos(a)), (int) Math.floor(0.5 + GEISER_RING * Math.sin(a))};
    }

    public static int[] lamp(int i) {
        double a = Math.toRadians(i * 60);
        return new int[]{(int) Math.floor(0.5 + LAMP_RING * Math.cos(a)), (int) Math.floor(0.5 + LAMP_RING * Math.sin(a))};
    }

    /** The frame of a machine (facing south), with the current fill levels for the battery gauges. */
    public static Voxels frame(ContraSoort soort, ContraBlokEntity be) {
        Voxels v = new Voxels();
        switch (soort) {
            case RADERKADE -> raderkade(v);
            case ZONNEKROON -> zonnekroon(v);
            case STORMVANGER -> stormvanger(v);
            case WINDVLIEGER -> windvlieger(v);
            case POORTWACHTER -> poortwachter(v);
            case STOOMGEISERS -> stoomgeisers(v);
            case HEMELORRERY -> hemelorrery(v);
            case RADERLIFT -> raderlift(v);
            case BUBBELBATTERIJEN -> batterijen(v, be);
            case VADSSCHROEF -> vadsschroef(v);
            case STOOMCARROUSEL -> carrousel(v);
            case VADSSCHIP, KLOKSPITS, TRAMRING -> {
            }
            case GUHRAD -> v.blok(0, 0, -4, 0, 0, -6, CUB).blok(-1, -1, -6, 1, 1, -6, GOUD);
        }
        v.wis(0, 0, 0);
        return v;
    }

    private static void raderkade(Voxels v) {
        // the rising pipe in the pillar right of the niche (glowing deco Gloeibuis, copper bands), free-standing above the
        // pillar, with a collector box on top
        BlockState buis = met(met(deco("vw_gloeibuis", GLAS), "up", "true"), "down", "true");
        for (int y = -3; y <= 12; y++) {
            v.zet(8, y, 3, (y + 3) % 4 == 0 ? CUB : buis);
        }
        v.blok(7, 13, 2, 9, 13, 3, CUB).blok(7, 14, 2, 9, 14, 3, GOUD);
    }

    private static void zonnekroon(Voxels v) {
        for (int y = 0; y <= 21; y++) {
            v.cilinderY(0.5, 0.5, y, y, 2.6, 0, CUO);
            // the pink spiral stripe
            double a = y * 0.5;
            int sx = (int) Math.floor(0.5 + 2.2 * Math.sin(a)), sz = (int) Math.floor(0.5 + 2.2 * Math.cos(a));
            v.zet(sx, y, sz, ROZE_BETON);
            if (y % 6 == 0) {
                v.ringY(y, y, 0.5, 0.5, 1.6, 2.6, CUB);
            }
        }
        v.cilinderY(0.5, 0.5, 22, 22, 3.6, 0, CUB);
        v.ringY(23, 23, 0.5, 0.5, 2.6, 3.6, GOUD);
        for (int[] p : SPIEGELS) {
            v.zet(p[0], 0, p[1], PAAL).zet(p[0], 1, p[1], PAAL);
        }
    }

    private static void stormvanger(Voxels v) {
        int top = 26;
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int sz = -1; sz <= 1; sz += 2) {
                v.lijn(sx * 4 + 0.5, 0.5, sz * 4 + 0.5, sx * 1 + 0.5, top + 0.5, sz * 1 + 0.5, 0, CUB);
            }
        }
        for (int y = 5; y < top; y += 5) {
            double w = 4 - 3.0 * y / top;
            double[][] hoek = {{-w, -w}, {w, -w}, {w, w}, {-w, w}};
            for (int i = 0; i < 4; i++) {
                double[] a = hoek[i], b = hoek[(i + 1) % 4];
                v.lijn(a[0] + 0.5, y + 0.5, a[1] + 0.5, b[0] + 0.5, y + 0.5, b[1] + 0.5, 0, ROOSTER);
                // a diagonal brace down to the previous level
                double w0 = 4 - 3.0 * (y - 5) / top;
                v.lijn(a[0] / w * w0 + 0.5, y - 4.5, a[1] / w * w0 + 0.5, b[0] + 0.5, y + 0.5, b[1] + 0.5, 0, CU);
            }
        }
        v.blok(-1, top, -1, 1, top + 1, 1, GOUD);
        v.zet(0, top + 2, 0, deco("vw_teslabol", STAAF));   // (the deco Teslabol under the crown)
        // the glass storage globe at the foot, on a copper ring, with a pipe to the tower
        v.ringY(0, 0, 6.5, 0.5, 1.4, 2.9, CUB);
        v.bol(6.5, 3.4, 0.5, 2.8, 1.9, GLAS);
        v.lijn(4.0, 1.5, 0.5, 2.5, 1.5, 0.5, 0, CUB);
    }

    private static void windvlieger(Voxels v) {
        // the winch house (5x5, door to the front) with an onion dome
        for (int y = 0; y <= 4; y++) {
            for (int x = -2; x <= 2; x++) {
                for (int z = -2; z <= 2; z++) {
                    boolean rand = Math.abs(x) == 2 || Math.abs(z) == 2;
                    boolean deur = z == 2 && x == 0 && y <= 1;
                    if (rand && !deur) {
                        v.zet(x, y, z, Math.abs(x) == 2 && Math.abs(z) == 2 ? CUB : (y == 4 ? CU : BAKSTEEN));
                    }
                }
            }
        }
        v.blok(-2, 5, -2, 2, 5, 2, CU);
        v.ui(0.5, 0.5, 6, 2.6, 5, CUOB);
        v.zet(0, 11, 0, GOUD);
    }

    private static void poortwachter(Voxels v) {
        // legs from the canal bottom (anchor = the top water block) up, gold knee bands just above the water
        v.blok(-3, -5, -1, -1, 1, 1, CUB).blok(1, -5, -1, 3, 1, 1, CUB);
        v.blok(-3, 2, -1, -1, 2, 1, GOUD).blok(1, 2, -1, 3, 2, 1, GOUD);
        // the torso: an oxidized copper barrel with gold belts and a glass chest window (the core glows behind it)
        v.cilinderY(0.5, 0.5, 3, 12, 3.6, 0, CUO);
        v.ringY(5, 5, 0.5, 0.5, 2.6, 3.6, GOUD).ringY(11, 11, 0.5, 0.5, 2.6, 3.6, GOUD);
        v.blok(-1, 7, 3, 1, 9, 3, GLAS);
        v.blok(-1, 13, -1, 1, 13, 1, CUB);
    }

    private static void stoomgeisers(Voxels v) {
        v.cilinderY(0.5, 0.5, -1, -1, 3.6, 0, CUO);
        v.ringY(0, 0, 0.5, 0.5, 2.6, 3.6, GOUD);
        v.blok(-1, 0, -1, 1, 0, 1, ROOSTER);
        for (int i = 0; i < 6; i++) {
            int[] g = geiser(i), l = lamp(i);
            v.cilinderY(g[0] + 0.5, g[1] + 0.5, -1, -1, 1.9, 0, CUO);
            v.ringY(0, 0, g[0] + 0.5, g[1] + 0.5, 0.9, 1.9, CUB);
            v.zet(g[0], 0, g[1], ROOSTER);
            v.zet(l[0], -1, l[1], ROOSTER);
        }
        // the steam organ at the back
        v.blok(-3, 0, -11, 3, 1, -11, DONKER);
        for (int x = -3; x <= 3; x++) {
            int h = 4 + (3 - Math.abs(x));
            v.blok(x, 0, -12, x, h, -12, CUB);
            v.zet(x, h + 1, -12, GOUD);
        }
        v.blok(-3, 0, -13, 3, 3, -13, BAKSTEEN);
    }

    private static void hemelorrery(Voxels v) {
        v.blok(-1, 0, -1, 1, 0, 1, CU);
        v.blok(0, 1, 0, 0, 4, 0, CUB);
        v.blok(-1, 5, -1, 1, 5, 1, GOUD);
    }

    private static void raderlift(Voxels v) {
        v.blok(-8, -2, -1, -7, 6, 1, BAKSTEEN);
        v.blok(-8, -2, -1, -8, 6, -1, CUB).blok(-8, -2, 1, -8, 6, 1, CUB);
        v.blok(-7, 7, 0, -7, 8, 0, GOUD).blok(-8, 7, -1, -8, 9, 1, CUB).blok(-7, 9, -1, -7, 9, 1, CUB);
    }

    private static void batterijen(Voxels v, ContraBlokEntity be) {
        for (int t = 0; t < TORENS.length; t++) {
            int[] d = TORENS[t];
            double cx = d[0] + 0.5, cz = d[1] + 0.5, r = d[2] / 10.0;
            int h = d[3];
            v.cilinderY(cx, cz, 0, 0, r + 0.6, 0, CU);
            for (int y = 1; y < h; y++) {
                v.cilinderY(cx, cz, y, y, r, r - 1, y % 4 == 0 ? CUB : GLAS);
            }
            v.cilinderY(cx, cz, h, h, r + 0.6, 0, CUO);
            for (int j = 1; j <= 3; j++) {
                v.cilinderY(cx, cz, h + j, h + j, Math.max(0.6, r + 0.6 - j * 0.9), 0, CUO);
            }
            v.zet(d[0], h + 4, d[1], CUB).zet(d[0], h + 5, d[1], GOUD).zet(d[0], h + 6, d[1], STAAF);
            int vul = be == null ? ContraBlokEntity.VOL : be.vulling(t);
            for (int k = 0; k < 4; k++) {
                v.zet(d[0], meterY(t, k), meterZ(t), vul > k ? LAMP_AAN : LAMP_UIT);
            }
        }
    }

    /** The y of gauge lamp k (0..3) of tower t. */
    static int meterY(int t, int k) {
        int h = TORENS[t][3];
        return 2 + k * (h - 4) / 3;
    }

    static int meterZ(int t) {
        int[] d = TORENS[t];
        return (int) Math.floor(d[1] + 0.5 + d[2] / 10.0 - 0.5);
    }

    private static void vadsschroef(Voxels v) {
        v.blok(0, -3, 0, 0, -2, 0, CUB);
        v.blok(-1, -3, -1, 1, -3, 1, CU);
        // the drive house at the top end (on copper legs): the screw enters its front wall, the chute leaves to +x over the
        // terrace tank's rim (tank water x 3..8, z -21..-15, surface y+12)
        for (int y = 10; y <= 15; y++) {
            for (int x = -2; x <= 2; x++) {
                for (int z = -22; z <= -18; z++) {
                    boolean rand = Math.abs(x) == 2 || z == -22 || z == -18;
                    if (!rand) {
                        continue;
                    }
                    if (z == -18 && x * x + (y - 11.5) * (y - 11.5) < 7) {
                        continue;   // (the hole for the screw)
                    }
                    if (x == 2 && z == -20 && (y == 12 || y == 13)) {
                        continue;   // (the opening to the chute)
                    }
                    v.zet(x, y, z, Math.abs(x) == 2 && (z == -22 || z == -18) ? CUB : (y == 15 ? CU : BAKSTEEN));
                }
            }
        }
        for (int y = 2; y <= 9; y++) {
            v.zet(-2, y, -22, CUB).zet(-2, y, -18, CUB).zet(2, y, -22, CUB).zet(2, y, -18, CUB);
        }
        v.blok(-2, 9, -22, 2, 9, -18, CU).blok(-2, 16, -22, 2, 16, -18, CU);
        v.ui(0.5, -19.5, 17, 2.6, 4, CUOB);
        v.zet(0, 21, -20, GOUD);
        // the chute over the tank's rim
        v.blok(3, 12, -20, 4, 12, -20, CU).blok(3, 13, -21, 4, 13, -21, CU).blok(3, 13, -19, 4, 13, -19, CU);
    }

    private static void carrousel(Voxels v) {
        v.cilinderY(0.5, 0.5, -1, -1, 4.6, 0, CU);
        v.cilinderY(0.5, 0.5, 0, 0, 3.7, 0, CUB);
        v.ringY(0, 0, 0.5, 0.5, 3.7, 4.6, GOUD);
        // the little steam organ on the base
        v.blok(-1, 1, 3, 1, 1, 3, DONKER);
        v.blok(-1, 2, 3, -1, 3, 3, CUB).blok(0, 2, 3, 0, 4, 3, CUB).blok(1, 2, 3, 1, 3, 3, CUB);
        v.zet(-1, 4, 3, GOUD).zet(0, 5, 3, GOUD).zet(1, 4, 3, GOUD);
    }

    // ---- placing / removing ----------------------------------------------------------------------------------------------------

    public static Rotation draai(Direction facing) {
        return switch (facing) {
            case WEST -> Rotation.CLOCKWISE_90;
            case NORTH -> Rotation.CLOCKWISE_180;
            case EAST -> Rotation.COUNTERCLOCKWISE_90;
            default -> Rotation.NONE;
        };
    }

    /** Writes the frame as real blocks around the anchor (no neighbour updates: the states are written as they are). */
    public static int bouw(ServerLevel level, BlockPos anker, ContraSoort soort, Direction facing, ContraBlokEntity be) {
        Rotation r = draai(facing);
        int[] n = {0};
        frame(soort, be).elk((p, s) -> {
            BlockPos w = anker.offset(p.rotate(r));
            level.setBlock(w, s.rotate(r), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            n[0]++;
        });
        return n[0];
    }

    /** Removes the frame again (only blocks that are still the frame's). */
    public static void sloop(ServerLevel level, BlockPos anker, ContraSoort soort, Direction facing, ContraBlokEntity be) {
        Rotation r = draai(facing);
        frame(soort, be).elk((p, s) -> {
            BlockPos w = anker.offset(p.rotate(r));
            if (level.getBlockState(w).is(s.getBlock())) {
                level.setBlock(w, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        });
    }

    /** Z7-STAD: where gauge lamp k (0..3, bottom up) of tower t stands (the client lights them per player). */
    public static BlockPos meterLamp(BlockPos anker, Direction facing, int toren, int k) {
        int[] d = TORENS[toren];
        return anker.offset(new BlockPos(d[0], meterY(toren, k), meterZ(toren)).rotate(draai(facing)));
    }

    /** Z7-STAD: a gauge lamp's state (lit or not). */
    public static BlockState lamp(boolean aan) {
        return aan ? LAMP_AAN : LAMP_UIT;
    }

    /** Bubbelbatterijen: switches the gauge lamps of one tower to its fill level. */
    static void meter(ServerLevel level, BlockPos anker, Direction facing, int toren, int vulling) {
        Rotation r = draai(facing);
        int[] d = TORENS[toren];
        for (int k = 0; k < 4; k++) {
            BlockPos w = anker.offset(new BlockPos(d[0], meterY(toren, k), meterZ(toren)).rotate(r));
            if (level.getBlockState(w).getBlock() instanceof CopperBulbBlock) {
                level.setBlock(w, (vulling > k ? LAMP_AAN : LAMP_UIT), Block.UPDATE_CLIENTS);
            }
        }
    }
}
