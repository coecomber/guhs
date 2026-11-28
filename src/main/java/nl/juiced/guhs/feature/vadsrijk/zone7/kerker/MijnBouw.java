package nl.juiced.guhs.feature.vadsrijk.zone7.kerker;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.RailBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.RailShape;
import net.minecraft.world.level.block.state.properties.SlabType;
import nl.juiced.guhs.Guhs;

import static nl.juiced.guhs.feature.vadsrijk.zone7.kerker.Z7KerkerPlekken.*;

/**
 * De Kopermijn, the part under the countryside the game builds itself (once; a marker block under the Liftstation says it is
 * there; also when the dungeon door lets a group in and the rooms are missing). The underground of the countryside is empty air
 * (the Vadsrijk generator only lays bedrock), so every room gets a double shell, like zone 6's Sterrenwacht ({@code Z6Bouw}):
 * <ul>
 *   <li><b>Het Liftstation</b> (floor y 51): the hall over the tiles' first chamber, with the head frame of the shaft;</li>
 *   <li><b>De Liftschacht</b>: 9 x 9, from the Liftstation down to <b>De Boorput</b> (a round hall, floor y 6, r 13: the boss);</li>
 *   <li>three stops beside the shaft, each on another side: <b>De Bovengang</b> (east, y 41: rails and ore carts), <b>De
 *       Kopervenen</b> (west, y 30: green copper veins), <b>De Oude Werkplaats</b> (north, y 19: broken drill automatons);</li>
 *   <li>the secret: at the far end of De Kopervenen a crack between two stacks of barrels, a crawl and an old ladder shaft down to
 *       the room of <b>het allereerste Guhrad</b> (an old wooden wheel with a copper axle: where Vadswatt began).</li>
 * </ul>
 * Flat floors, the walking routes without full-block jumps; the cage itself is {@link Liftkooi}.
 */
public final class MijnBouw {
    private MijnBouw() {
    }

    public static final BlockPos MARKER = new BlockPos(STATION_X0, STOP_Y[0] - 1, STATION_Z0);

    public static boolean gebouwd(ServerLevel sl) {
        sl.getChunk(MARKER);
        return sl.getBlockState(MARKER).is(Blocks.WAXED_CHISELED_COPPER) && sl.getBlockState(new BlockPos(SCHACHT_X, STOP_Y[2] + 2, SCHACHT_Z)).isAir();
    }

    static BlockState blok(String id, BlockState reserve) {
        var b = BuiltInRegistries.BLOCK.getOptional(id.contains(":") ? net.minecraft.resources.Identifier.parse(id) : Guhs.id(id));
        return b.map(Block::defaultBlockState).filter(s -> !s.isAir()).orElse(reserve);
    }

    /** The never-touched entrance tunnel of the tiles (the door plane and the stair down to the Liftstation). */
    static boolean tunnel(int x, int y, int z) {
        return x >= 3687 && x <= 3693 && z >= -2415 && z <= -2405 && y >= 51 && y <= 62;
    }

    private static void doos(Set<Long> s, int x0, int y0, int z0, int x1, int y1, int z1) {
        for (int x = Math.min(x0, x1); x <= Math.max(x0, x1); x++) {
            for (int y = Math.min(y0, y1); y <= Math.max(y0, y1); y++) {
                for (int z = Math.min(z0, z1); z <= Math.max(z0, z1); z++) {
                    s.add(BlockPos.asLong(x, y, z));
                }
            }
        }
    }

    private static void rond(Set<Long> s, int cx, int cz, double r, int y0, int y1) {
        int ri = (int) Math.ceil(r);
        for (int x = -ri; x <= ri; x++) {
            for (int z = -ri; z <= ri; z++) {
                if (x * x + z * z <= r * r + 0.5) {
                    for (int y = y0; y <= y1; y++) {
                        s.add(BlockPos.asLong(cx + x, y, cz + z));
                    }
                }
            }
        }
    }

    /** Every air cell of the mine (the standing room of every hall, gallery, opening, the shaft and the secret). */
    public static Set<Long> ruimte() {
        Set<Long> b = new HashSet<>();
        int h = SCHACHT_HALF;
        doos(b, STATION_X0, STOP_Y[0] + 1, STATION_Z0, STATION_X1, STOP_Y[0] + 6, STATION_Z1);              // Liftstation
        doos(b, SCHACHT_X - 2, STOP_Y[0] + 1, STATION_Z0 - 1, SCHACHT_X + 2, STOP_Y[0] + 4, STATION_Z0 - 1);   // opening to the shaft
        doos(b, SCHACHT_X - h, STOP_Y[4] + 1, SCHACHT_Z - h, SCHACHT_X + h, STOP_Y[0] + 6, SCHACHT_Z + h);   // the shaft
        // stop 1, De Bovengang (east)
        doos(b, SCHACHT_X + h + 1, STOP_Y[1] + 1, SCHACHT_Z - 2, SCHACHT_X + h + 1, STOP_Y[1] + 4, SCHACHT_Z + 2);
        doos(b, 3696, STOP_Y[1] + 1, -2443, 3712, STOP_Y[1] + 5, -2429);
        // stop 2, De Kopervenen (west)
        doos(b, SCHACHT_X - h - 1, STOP_Y[2] + 1, SCHACHT_Z - 2, SCHACHT_X - h - 1, STOP_Y[2] + 4, SCHACHT_Z + 2);
        doos(b, 3668, STOP_Y[2] + 1, -2445, 3684, STOP_Y[2] + 5, -2427);
        // stop 3, De Oude Werkplaats (north)
        doos(b, SCHACHT_X - 2, STOP_Y[3] + 1, SCHACHT_Z - h - 1, SCHACHT_X + 2, STOP_Y[3] + 4, SCHACHT_Z - h - 1);
        doos(b, 3682, STOP_Y[3] + 1, -2458, 3698, STOP_Y[3] + 5, -2442);
        // De Boorput
        rond(b, SCHACHT_X, SCHACHT_Z, BOORPUT_STRAAL, STOP_Y[4] + 1, STOP_Y[4] + 11);
        // the secret: the crack (1 x 2), the crawl west, the old ladder shaft and the room of the first Guhrad
        doos(b, SCHEUR.getX(), SCHEUR.getY(), SCHEUR.getZ(), SCHEUR.getX(), SCHEUR.getY() + 1, SCHEUR.getZ());
        doos(b, 3661, SCHEUR.getY(), SCHEUR.getZ(), 3666, SCHEUR.getY() + 1, SCHEUR.getZ());
        doos(b, 3660, GUHRAD_KAMER.getY() + 8, SCHEUR.getZ(), 3660, SCHEUR.getY() + 1, SCHEUR.getZ());
        doos(b, 3648, GUHRAD_KAMER.getY(), -2447, 3662, GUHRAD_KAMER.getY() + 7, -2435);
        return b;
    }

    private static final Direction[] RICHTINGEN = Direction.values();

    /** Builds the mine (once; {@code opnieuw} = again over the old one). Returns blocks placed (0 = it was there). */
    public static int bouw(ServerLevel sl, boolean opnieuw) {
        if (!opnieuw && gebouwd(sl)) {
            return 0;
        }
        Set<Long> binnen = ruimte();
        Set<Long> vloer = new HashSet<>(), schil = new HashSet<>();
        for (long l : binnen) {
            long onder = BlockPos.offset(l, Direction.DOWN);
            if (!binnen.contains(onder)) {
                vloer.add(onder);
            }
            for (Direction d : RICHTINGEN) {
                long q = BlockPos.offset(l, d);
                if (!binnen.contains(q)) {
                    schil.add(q);
                    long q2 = BlockPos.offset(q, d);
                    if (!binnen.contains(q2)) {
                        schil.add(q2);
                    }
                }
            }
        }
        int n = 0;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (long l : schil) {
            m.set(l);
            if (tunnel(m.getX(), m.getY(), m.getZ())) {
                continue;
            }
            sl.getChunk(m);
            boolean isVloer = vloer.contains(l);
            if (isVloer || sl.getBlockState(m).isAir() || !sl.getFluidState(m).isEmpty()) {
                sl.setBlock(m, isVloer ? vloerBlok(m) : wand(m), Block.UPDATE_CLIENTS);
                n++;
            }
        }
        for (long l : binnen) {
            m.set(l);
            if (tunnel(m.getX(), m.getY(), m.getZ())) {
                continue;
            }
            if (!sl.getBlockState(m).isAir() || !sl.getFluidState(m).isEmpty()) {
                sl.setBlock(m, Blocks.CAVE_AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                n++;
            }
        }
        n += inrichting(sl);
        Liftkooi.bouwOp(sl, 0, true);
        sl.setBlock(MARKER, Blocks.WAXED_CHISELED_COPPER.defaultBlockState(), Block.UPDATE_CLIENTS);
        return n;
    }

    static int hash(int x, int y, int z) {
        int h = x * 73856093 ^ y * 19349663 ^ z * 83492791;
        return Math.floorMod(h ^ (h >>> 13), 1000);
    }

    /** The floor under a room: tuff bricks in the Liftstation, packed rock in the galleries, cracked stone in the Boorput. */
    static BlockState vloerBlok(BlockPos p) {
        int h = hash(p.getX(), p.getY(), p.getZ());
        if (p.getY() == STOP_Y[0]) {
            return h % 7 == 0 ? Blocks.CHISELED_TUFF_BRICKS.defaultBlockState() : Blocks.TUFF_BRICKS.defaultBlockState();
        }
        if (p.getY() == STOP_Y[4]) {
            double d = Math.hypot(p.getX() - SCHACHT_X, p.getZ() - SCHACHT_Z);
            return Math.abs(d - 9) < 0.5 ? Blocks.WAXED_CUT_COPPER.defaultBlockState()
                    : h % 3 == 0 ? Blocks.CRACKED_DEEPSLATE_BRICKS.defaultBlockState() : Blocks.POLISHED_DEEPSLATE.defaultBlockState();
        }
        if (p.getY() < 30) {
            return h % 4 == 0 ? Blocks.COBBLED_DEEPSLATE.defaultBlockState() : Blocks.POLISHED_TUFF.defaultBlockState();
        }
        return h % 5 == 0 ? Blocks.GRAVEL.defaultBlockState() : h % 2 == 0 ? Blocks.PACKED_MUD.defaultBlockState() : Blocks.POLISHED_TUFF.defaultBlockState();
    }

    /** The rock: stone with copper ore and tuff above y 30, deepslate with its copper ore below; green veins in De Kopervenen. */
    static BlockState wand(BlockPos p) {
        int h = hash(p.getX(), p.getY(), p.getZ());
        boolean diep = p.getY() < 28;
        boolean venen = p.getX() < 3686 && p.getX() > 3664 && Math.abs(p.getY() - 33) < 6;
        if (venen) {
            int ader = Math.floorMod(p.getX() + p.getY() * 2 + (p.getZ() / 3), 9);
            if (ader == 0) {
                return h % 2 == 0 ? Blocks.WAXED_OXIDIZED_COPPER.defaultBlockState() : Blocks.WAXED_WEATHERED_COPPER.defaultBlockState();
            }
            if (ader == 1 && h % 3 == 0) {
                return Blocks.COPPER_ORE.defaultBlockState();
            }
        }
        if (h < 60) {
            return diep ? Blocks.DEEPSLATE_COPPER_ORE.defaultBlockState() : Blocks.COPPER_ORE.defaultBlockState();
        }
        if (h < 200) {
            return diep ? Blocks.TUFF.defaultBlockState() : Blocks.ANDESITE.defaultBlockState();
        }
        return diep ? Blocks.DEEPSLATE.defaultBlockState() : Blocks.STONE.defaultBlockState();
    }

    private static void zet(ServerLevel sl, int x, int y, int z, BlockState s) {
        BlockPos p = new BlockPos(x, y, z);
        sl.getChunk(p);
        sl.setBlock(p, s, Block.UPDATE_CLIENTS);
    }

    private static BlockState lamp() {
        return blok("minecraft:copper_lantern", Blocks.LANTERN.defaultBlockState()).trySetValue(LanternBlock.HANGING, true);
    }

    /** Hanging lanterns under the ceiling, rails, carts, the head frame, the veins, the workshop wrecks and the secret room. */
    static int inrichting(ServerLevel sl) {
        int n = 0;
        BlockState spoor = blok("vw_smalspoor", Blocks.RAIL.defaultBlockState());
        BlockState kar = blok("vw_ertskar", Blocks.CAULDRON.defaultBlockState());
        BlockState balk = Blocks.STRIPPED_DARK_OAK_LOG.defaultBlockState();
        // Liftstation: lanterns, a frame of dark beams round the shaft opening, a pressure gauge and a valve house
        for (int x = STATION_X0 + 2; x <= STATION_X1 - 2; x += 5) {
            for (int z = STATION_Z0 + 2; z <= STATION_Z1 - 1; z += 6) {
                zet(sl, x, STOP_Y[0] + 6, z, lamp());
                n++;
            }
        }
        for (int y = STOP_Y[0] + 1; y <= STOP_Y[0] + 5; y++) {
            zet(sl, SCHACHT_X - 3, y, STATION_Z0 - 1, balk);
            zet(sl, SCHACHT_X + 3, y, STATION_Z0 - 1, balk);
            n += 2;
        }
        for (int x = SCHACHT_X - 3; x <= SCHACHT_X + 3; x++) {
            zet(sl, x, STOP_Y[0] + 5, STATION_Z0 - 1, balk);
            n++;
        }
        zet(sl, STATION_X0, STOP_Y[0] + 2, -2423, blok("vw_drukmeter", Blocks.TARGET.defaultBlockState()));
        zet(sl, STATION_X1, STOP_Y[0] + 1, -2421, blok("vw_klephuisje", Blocks.BARREL.defaultBlockState()));
        zet(sl, STATION_X1, STOP_Y[0] + 1, -2425, kar);
        // the shaft: a lantern on every corner every 6 blocks, copper ribs
        for (int y = STOP_Y[4] + 12; y <= STOP_Y[0] + 4; y += 6) {
            for (int[] c : new int[][] {{-SCHACHT_HALF - 1, -SCHACHT_HALF - 1}, {SCHACHT_HALF + 1, SCHACHT_HALF + 1}}) {
                zet(sl, SCHACHT_X + c[0], y, SCHACHT_Z + c[1], blok("minecraft:waxed_copper_bulb", Blocks.GLOWSTONE.defaultBlockState()).trySetValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT, true));
                n++;
            }
        }
        // stop 1, De Bovengang: two rails along the gallery, ore carts at their ends, lanterns
        for (int x = 3697; x <= 3711; x++) {
            for (int z : new int[] {-2439, -2433}) {
                zet(sl, x, STOP_Y[1] + 1, z, spoor.trySetValue(RailBlock.SHAPE, RailShape.EAST_WEST));
                n++;
            }
        }
        zet(sl, 3711, STOP_Y[1] + 1, -2439, kar);
        zet(sl, 3706, STOP_Y[1] + 1, -2433, kar);
        for (int x = 3698; x <= 3712; x += 7) {
            zet(sl, x, STOP_Y[1] + 5, -2436, lamp());
            n++;
        }
        // stop 2, De Kopervenen: dim, green; the barrels that hide the crack in the far west corner
        for (int x = 3670; x <= 3682; x += 6) {
            zet(sl, x, STOP_Y[2] + 5, -2430, lamp());
            n++;
        }
        for (int y = STOP_Y[2] + 1; y <= STOP_Y[2] + 3; y++) {
            zet(sl, 3668, y, SCHEUR.getZ() - 1, Blocks.BARREL.defaultBlockState());
            zet(sl, 3668, y, SCHEUR.getZ() + 1, Blocks.BARREL.defaultBlockState());
            n += 2;
        }
        zet(sl, 3668, STOP_Y[2] + 3, SCHEUR.getZ(), Blocks.BARREL.defaultBlockState());
        zet(sl, 3669, STOP_Y[2] + 1, SCHEUR.getZ() + 2, Blocks.BARREL.defaultBlockState());
        zet(sl, 3672, STOP_Y[2] + 1, -2444, kar);
        // stop 3, De Oude Werkplaats: wrecks of drill automatons (copper, anvils, grindstones), a cold forge
        int[][] wrak = {{3684, -2456}, {3696, -2456}, {3684, -2446}, {3696, -2446}};
        for (int[] w : wrak) {
            zet(sl, w[0], STOP_Y[3] + 1, w[1], Blocks.WAXED_EXPOSED_COPPER.defaultBlockState());
            zet(sl, w[0], STOP_Y[3] + 2, w[1], Blocks.CHIPPED_ANVIL.defaultBlockState());
            zet(sl, w[0] + (w[0] < 3690 ? 1 : -1), STOP_Y[3] + 1, w[1], Blocks.GRINDSTONE.defaultBlockState());
            n += 3;
        }
        zet(sl, 3690, STOP_Y[3] + 1, -2457, blok("vw_locketel", Blocks.BLAST_FURNACE.defaultBlockState()));
        for (int x = 3684; x <= 3696; x += 6) {
            zet(sl, x, STOP_Y[3] + 5, -2450, lamp());
            n++;
        }
        // De Boorput: lanterns round the edge, rails into the dark
        for (int k = 0; k < 8; k++) {
            double a = k * Math.PI / 4;
            int x = (int) Math.round(SCHACHT_X + Math.cos(a) * (BOORPUT_STRAAL - 1)), z = (int) Math.round(SCHACHT_Z + Math.sin(a) * (BOORPUT_STRAAL - 1));
            zet(sl, x, STOP_Y[4] + 11, z, lamp());
            n++;
        }
        n += geheim(sl);
        return n;
    }

    /** The crawl, the ladder down and the room of the very first Guhrad. */
    static int geheim(ServerLevel sl) {
        int n = 0;
        int x = 3660, z = SCHEUR.getZ(), ky = GUHRAD_KAMER.getY();
        // a support column against the west side of the ladder in the room (the ladder runs all the way down)
        for (int y = ky; y <= SCHEUR.getY() + 1; y++) {
            zet(sl, x - 1, y, z, Blocks.STRIPPED_DARK_OAK_LOG.defaultBlockState());
            zet(sl, x, y, z, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.EAST));
            n += 2;
        }
        // the crawl floor is the gallery's floor height: the crack ends at the ladder
        zet(sl, 3661, SCHEUR.getY() - 1, z, Blocks.OAK_PLANKS.defaultBlockState());
        // the wheel: an old wooden ring (radius 4, in the north-south plane) on a copper axle, an old pink glow at the hub
        int cx = GUHRAD_KAMER.getX(), cy = ky + 4;
        for (int dz = -4; dz <= 4; dz++) {
            for (int dy = -4; dy <= 4; dy++) {
                double d = Math.hypot(dz, dy);
                BlockPos p = new BlockPos(cx, cy + dy, z + dz);
                if (Math.abs(d - 3.6) < 0.55) {
                    zet(sl, p.getX(), p.getY(), p.getZ(), (dz + dy) % 2 == 0 ? Blocks.STRIPPED_OAK_LOG.defaultBlockState() : Blocks.DARK_OAK_PLANKS.defaultBlockState());
                    n++;
                } else if (d < 3 && (dz == 0 || dy == 0)) {
                    zet(sl, p.getX(), p.getY(), p.getZ(), Blocks.DARK_OAK_FENCE.defaultBlockState());
                    n++;
                }
            }
        }
        zet(sl, cx, cy, z, Blocks.PEARLESCENT_FROGLIGHT.defaultBlockState());
        zet(sl, cx - 1, cy, z, Blocks.WAXED_COPPER_BLOCK.defaultBlockState());
        zet(sl, cx + 1, cy, z, Blocks.WAXED_COPPER_BLOCK.defaultBlockState());
        for (int dx : new int[] {-2, 2}) {
            zet(sl, cx + dx, ky, z, Blocks.WAXED_OXIDIZED_CUT_COPPER.defaultBlockState());
            zet(sl, cx + dx, ky + 1, z, Blocks.WAXED_OXIDIZED_CUT_COPPER.defaultBlockState());
            zet(sl, cx + dx, ky + 2, z, Blocks.WAXED_OXIDIZED_CUT_COPPER_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM));
            n += 3;
        }
        // cobwebs in the corners, two old lanterns, a little workbench
        for (int[] c : new int[][] {{3648, -2447}, {3662, -2447}, {3648, -2435}}) {
            zet(sl, c[0], ky + 7, c[1], Blocks.COBWEB.defaultBlockState());
            n++;
        }
        zet(sl, 3651, ky + 7, -2438, lamp());
        zet(sl, 3651, ky + 7, -2444, lamp());
        zet(sl, 3661, ky, -2446, Blocks.CRAFTING_TABLE.defaultBlockState());
        zet(sl, 3661, ky, -2445, Blocks.BARREL.defaultBlockState());
        return n + 3;
    }

    /** Standable floor spots of a stop's gallery (for the wave): on the floor, two free above, not in the shaft. */
    public static List<BlockPos> plekken(ServerLevel sl, int stop) {
        List<BlockPos> l = new ArrayList<>();
        BlockPos g = galerij(stop);
        int y = STOP_Y[stop] + 1;
        int x0, x1, z0, z1;
        switch (stop) {
            case 1 -> { x0 = 3697; x1 = 3711; z0 = -2442; z1 = -2430; }
            case 2 -> { x0 = 3669; x1 = 3683; z0 = -2444; z1 = -2428; }
            case 3 -> { x0 = 3683; x1 = 3697; z0 = -2457; z1 = -2443; }
            default -> {
                if (g == null) {
                    return l;
                }
                x0 = x1 = g.getX();
                z0 = z1 = g.getZ();
            }
        }
        for (int x = x0; x <= x1; x += 2) {
            for (int z = z0; z <= z1; z += 2) {
                BlockPos p = new BlockPos(x, y, z);
                if (sl.getBlockState(p).isAir() && sl.getBlockState(p.above()).isAir() && !sl.getBlockState(p.below()).isAir()) {
                    l.add(p);
                }
            }
        }
        return l;
    }
}
