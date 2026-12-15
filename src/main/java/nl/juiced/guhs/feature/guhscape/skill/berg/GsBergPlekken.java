package nl.juiced.guhs.feature.guhscape.skill.berg;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.state.BlockState;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.feature.guhscape.kern.GsPad;
import nl.juiced.guhs.feature.guhscape.skill.berg.GsRecept.Station;
import nl.juiced.guhs.feature.guhscape.stad.GsKnabbelstedeData;
import nl.juiced.guhs.feature.guhscape.stad.GsStad;

/**
 * Where skills-berg trains, placed by OUR code (never in the town NBT, guhscape/CONTRACT_GOLF3.md), after kaart/SKILLPLEKKEN.md and
 * kaart/KAART.md. All positions are constants here so the lead can move them in one place.
 * <ul>
 *   <li><b>Kiezelkuil</b> (map {@link #KIEZELKUIL}, south-west of Knabbelstede, Mijnbouw 1-15): a gravel pit with copper, tin and
 *   clay, and a potter's corner (wheel, water barrel, kiln) for the first pots (SKILLPLEKKEN: "Kiezelkuil-klei"; Steenpoot's kiln
 *   comes later). The pit lies on its own patch of grass that joins the town's grass ring; a dirt path leads in from the ring.</li>
 *   <li><b>Pluisaltaar</b> (map {@link #PLUISALTAAR}): the Zuchtrune altar in a ring of stone with pink-and-white fluff tufts, plus a
 *   krabbelsteen block (temporary: the real Runensteengroeve is reached from Tikkerdam's Vonkenschool, which does not exist yet).</li>
 *   <li><b>Smidse</b> (scene {@link #AAMBEELD_SCENE} / {@link #OVEN_SCENE}): our anvil and oven take the place of the vanilla ones the
 *   town NBT puts outside the smidse; they are put back every few seconds if a town rebuild replaced them.</li>
 *   <li><b>Testhoek</b> (world {@link #TEST}, east of the POC test area, joined by a strip of grass): every rock up to level 40, every
 *   station and two altars (Pluisaltaar, Bronaltaar).</li>
 * </ul>
 * World = map + (GsStad.wereldX0, GsStad.wereldZ0); the grass top lies at y {@link #grasY()} (63), feet at 64.
 */
public final class GsBergPlekken {
    /** Raise to have the places built again on the next {@link #zorg}. */
    public static final int VERSIE_KS = 1, VERSIE_TEST = 1;
    /** Map positions (KAART.md). */
    public static final int[] KIEZELKUIL = {602, 668}, PLUISALTAAR = {612, 705};
    /** Scene positions (Knabbelstede scene, as in GsKnabbelstedeData) of the smidse's anvil and oven. */
    public static final int[] AAMBEELD_SCENE = {119, 7, 72}, OVEN_SCENE = {121, 7, 71};
    /** The test corner: its north-west corner (grass top), size 32 x 28. */
    public static final BlockPos TEST = new BlockPos(40, 63, -40);
    public static final int TEST_W = 32, TEST_D = 28;

    /** Named spots for {@code /guhs guhscape berg tp <plek>} (feet tiles). */
    public static final Map<String, Supplier<BlockPos>> TP = new LinkedHashMap<>();

    static {
        TP.put("kiezelkuil", () -> kaart(KIEZELKUIL[0] + 6, KIEZELKUIL[1] - 9).above());
        TP.put("altaar", () -> kaart(PLUISALTAAR[0], PLUISALTAAR[1] - 3).above());
        TP.put("smidse", () -> GsStad.oorsprong().offset(AAMBEELD_SCENE[0] - 1, AAMBEELD_SCENE[1], AAMBEELD_SCENE[2] - 2));
        TP.put("test", () -> TEST.offset(2, 1, 8));
    }

    private GsBergPlekken() {
    }

    /** Grass top y of the town's ground (63). */
    public static int grasY() {
        return GsStad.Y0 + GsKnabbelstedeData.GRAS_Y;
    }

    /** The grass-top block of a map position. */
    public static BlockPos kaart(int x, int z) {
        return new BlockPos(x + GsStad.wereldX0, grasY(), z + GsStad.wereldZ0);
    }

    // =====================================================================================================================
    // public API (also for other agents, e.g. the Guhschool's station of Smid Bonk)
    // =====================================================================================================================

    /** A full rock of this kind on {@code pos} (it takes part in the shared emptying by itself). */
    public static void zetRots(ServerLevel level, BlockPos pos, GsRots soort) {
        level.setBlock(pos, GsBergBlokken.rots(soort, true), Block.UPDATE_CLIENTS);
        GsBergData d = GsBergData.van(level);
        if (d.leeg.remove(pos.asLong()) != null) {
            d.setDirty();
        }
    }

    /** A station (oven, anvil, wheel, kiln, water barrel) on {@code pos}, its front to {@code voor}. */
    public static void zetStation(ServerLevel level, BlockPos pos, Station s, Direction voor) {
        level.setBlock(pos, GsBergBlokken.station(s, voor), Block.UPDATE_CLIENTS);
    }

    /** A rune altar on {@code pos}. */
    public static void zetAltaar(ServerLevel level, BlockPos pos, GsRune rune) {
        level.setBlock(pos, GsBergBlokken.altaar(rune), Block.UPDATE_CLIENTS);
    }

    // =====================================================================================================================
    // building
    // =====================================================================================================================

    /** Builds what is missing (an older version) and puts the smidse's anvil + oven back. Called every 5 s while players are inside. */
    public static void zorg(ServerLevel level) {
        GsBergData d = GsBergData.van(level);
        boolean wereld = nl.juiced.guhs.feature.guhscape.wereld.lader.GsPlekken.heeft("rots");   // (golf 4 lader: rocks, stations, altars come from plekken.csv)
        if (d.knabbelstede < VERSIE_KS && GsStad.Data.van(level).gebouwd > 0 && !wereld) {
            bouwKnabbelstede(level);
            d.knabbelstede = VERSIE_KS;
            d.setDirty();
        }
        if (d.test < VERSIE_TEST) {
            bouwTest(level);
            d.test = VERSIE_TEST;
            d.setDirty();
        }
        if (d.knabbelstede > 0 && !wereld) {
            smidse(level, false);
        }
    }

    /** Everything anew (the command). Returns the number of places. */
    public static int bouwAlles(ServerLevel level) {
        bouwKnabbelstede(level);
        bouwTest(level);
        GsBergData d = GsBergData.van(level);
        d.knabbelstede = VERSIE_KS;
        d.test = VERSIE_TEST;
        d.setDirty();
        return 4;
    }

    static void bouwKnabbelstede(ServerLevel level) {
        grond(level);
        kiezelkuil(level);
        pluisaltaar(level);
        smidse(level, true);
    }

    /** A deterministic 0..99 per column (for the mix of floor blocks). */
    private static int hash(int x, int z) {
        int h = x * 73856093 ^ z * 19349663;
        h ^= h >>> 13;
        h *= 0x5bd1e995;
        h ^= h >>> 15;
        return Math.floorMod(h, 100);
    }

    private static boolean inEllips(int x, int z, double cx, double cz, double rx, double rz) {
        double dx = (x - cx) / rx, dz = (z - cz) / rz;
        return dx * dx + dz * dz <= 1;
    }

    /** The patch of ground for the pit and the altar (map), joined to the town's grass ring; only where the void is empty. */
    static void grond(ServerLevel level) {
        int kx = KIEZELKUIL[0], kz = KIEZELKUIL[1], ax = PLUISALTAAR[0], az = PLUISALTAAR[1];
        int g = grasY();
        BlockState gras = Blocks.GRASS_BLOCK.defaultBlockState(), aarde = Blocks.DIRT.defaultBlockState(), steen = Blocks.STONE.defaultBlockState();
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int x = kx - 20; x <= ax + 14; x++) {
            for (int z = kz - 20; z <= az + 12; z++) {
                double wiebel = (hash(x, z) - 50) / 400.0;   // (a slightly ragged edge)
                boolean in = inEllips(x, z, kx + 1, kz + 2, 17 + wiebel * 8, 15 + wiebel * 8)
                        || (x >= kx + 3 && x <= ax + 5 && z >= kz + 8 && z <= az - 4)
                        || inEllips(x, z, ax, az, 9.5 + wiebel * 6, 9 + wiebel * 6);
                if (!in) {
                    continue;
                }
                BlockPos top = kaart(x, z);
                m.set(top);
                if (!level.getBlockState(m).isAir()) {
                    continue;   // (the town's ring or anything else that is already there)
                }
                for (int y = GsStad.Y0; y <= g; y++) {
                    m.setY(y);
                    level.setBlock(m, y == g ? gras : y >= g - 3 ? aarde : steen, Block.UPDATE_CLIENTS);
                }
            }
        }
    }

    private static void zet(ServerLevel level, BlockPos p, BlockState s) {
        level.setBlock(p, s, Block.UPDATE_CLIENTS);
    }

    /** Clears a box of air above the ground (decoration of an earlier version). */
    private static void lucht(ServerLevel level, BlockPos van, BlockPos tot) {
        for (BlockPos p : BlockPos.betweenClosed(van, tot)) {
            if (!level.getBlockState(p).isAir()) {
                zet(level, p, Blocks.AIR.defaultBlockState());
            }
        }
    }

    /** Paints a dirt path (only on grass) along a line of map positions, 2 wide. */
    private static void pad(ServerLevel level, int x0, int z0, int x1, int z1) {
        int n = Math.max(Math.abs(x1 - x0), Math.abs(z1 - z0));
        for (int i = 0; i <= n; i++) {
            int x = x0 + Math.round((x1 - x0) * (float) i / Math.max(1, n)), z = z0 + Math.round((z1 - z0) * (float) i / Math.max(1, n));
            for (int[] d : new int[][] {{0, 0}, {1, 0}, {0, 1}}) {
                BlockPos p = kaart(x + d[0], z + d[1]);
                if (level.getBlockState(p).is(Blocks.GRASS_BLOCK) && level.getBlockState(p.above()).isAir()) {
                    zet(level, p, Blocks.DIRT_PATH.defaultBlockState());
                }
            }
        }
    }

    /** The Kiezelkuil: a gravel floor, rocks of copper / tin / clay, a ragged rim of boulders, the potter's corner, paths. */
    static void kiezelkuil(ServerLevel level) {
        int kx = KIEZELKUIL[0], kz = KIEZELKUIL[1];
        lucht(level, kaart(kx - 12, kz - 11).above(), kaart(kx + 14, kz + 11).above(4));
        // the floor: gravel, coarse dirt, a bit of stone and cobble; a muddy corner by the clay
        for (int x = kx - 9; x <= kx + 9; x++) {
            for (int z = kz - 8; z <= kz + 8; z++) {
                if (!inEllips(x, z, kx, kz, 8.6, 7.6)) {
                    continue;
                }
                int h = hash(x, z);
                boolean modder = inEllips(x, z, kx - 5, kz + 5, 3.2, 2.6);
                BlockState s = modder ? (h < 70 ? Blocks.MUD.defaultBlockState() : Blocks.PACKED_MUD.defaultBlockState())
                        : h < 38 ? Blocks.GRAVEL.defaultBlockState() : h < 70 ? Blocks.COARSE_DIRT.defaultBlockState()
                        : h < 86 ? Blocks.STONE.defaultBlockState() : Blocks.COBBLESTONE.defaultBlockState();
                zet(level, kaart(x, z), s);
            }
        }
        // the rim: boulders on the south-west side (north and east stay open)
        for (int i = 0; i < 36; i++) {
            double hoek = Math.PI * 2 * i / 36;
            if (hoek < Math.PI * 0.35 || hoek > Math.PI * 1.25) {
                continue;   // (north and east open: the way in, and the potter's corner)
            }
            int x = kx + (int) Math.round(Math.cos(hoek) * 9.6), z = kz + (int) Math.round(Math.sin(hoek) * 8.6);
            int h = hash(x, z);
            if (h < 45) {
                continue;
            }
            BlockState s = h < 62 ? Blocks.MOSSY_COBBLESTONE.defaultBlockState() : h < 80 ? Blocks.ANDESITE.defaultBlockState() : Blocks.COBBLESTONE.defaultBlockState();
            BlockPos p = kaart(x, z).above();
            zet(level, p, s);
            if (h > 90) {
                zet(level, p.above(), Blocks.COBBLESTONE_SLAB.defaultBlockState());
            }
        }
        // the rocks
        int[][] koper = {{-4, -3}, {-6, 1}, {-2, 3}}, tin = {{1, -4}, {4, -1}, {3, 3}}, klei = {{-6, 5}, {-3, 6}};
        for (int[] r : koper) {
            zetRots(level, kaart(kx + r[0], kz + r[1]).above(), GsRots.KOPER);
        }
        for (int[] r : tin) {
            zetRots(level, kaart(kx + r[0], kz + r[1]).above(), GsRots.TIN);
        }
        for (int[] r : klei) {
            zetRots(level, kaart(kx + r[0], kz + r[1]).above(), GsRots.KLEI);
        }
        // the potter's corner east of the pit: wheel, water barrel, kiln (with a guh ear on top), two lanterns on posts
        int px = kx + 11;
        for (int z = kz - 4; z <= kz + 4; z++) {
            for (int x = px - 1; x <= px + 1; x++) {
                zet(level, kaart(x, z), (x + z) % 2 == 0 ? Blocks.SPRUCE_PLANKS.defaultBlockState() : Blocks.STRIPPED_SPRUCE_WOOD.defaultBlockState());
            }
        }
        zetStation(level, kaart(px + 1, kz - 2).above(), Station.WIEL, Direction.WEST);
        zetStation(level, kaart(px + 1, kz).above(), Station.WATERTON, Direction.WEST);
        zetStation(level, kaart(px + 1, kz + 2).above(), Station.POTTENOVEN, Direction.WEST);
        Block oortje = BuiltInRegistries.BLOCK.getOptional(Guhs.id("dakoortje")).orElse(null);
        if (oortje != null) {
            BlockState o = oortje.defaultBlockState();
            if (o.hasProperty(HorizontalDirectionalBlock.FACING)) {
                o = o.setValue(HorizontalDirectionalBlock.FACING, Direction.WEST);
            }
            zet(level, kaart(px + 1, kz + 2).above(2), o);
        }
        for (int dz : new int[] {-4, 4}) {
            BlockPos paal = kaart(px + 1, kz + dz).above();
            zet(level, paal, Blocks.SPRUCE_FENCE.defaultBlockState());
            zet(level, paal.above(), Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, false));
        }
        // paths: from the town's south gate over the grass ring to the pit (north-east), and on south to the altar
        int[] poort = GsKnabbelstedeData.UITGANG[1];
        int poortX = GsStad.KAART_X + poort[0], poortZ = GsStad.KAART_Z + poort[2];
        pad(level, poortX, poortZ + 2, poortX - 30, kz - 22);
        pad(level, poortX - 30, kz - 22, kx + 9, kz - 22);
        pad(level, kx + 9, kz - 22, kx + 6, kz - 10);
        pad(level, kx + 6, kz - 10, kx + 4, kz - 7);
        pad(level, kx + 7, kz + 6, kx + 9, kz + 14);
        pad(level, kx + 9, kz + 14, PLUISALTAAR[0], PLUISALTAAR[1] - 5);
    }

    /** The Pluisaltaar: a round stone floor, the altar in the middle, fluff tufts around it, and a krabbelsteen block. */
    static void pluisaltaar(ServerLevel level) {
        int ax = PLUISALTAAR[0], az = PLUISALTAAR[1];
        lucht(level, kaart(ax - 7, az - 7).above(), kaart(ax + 7, az + 7).above(4));
        for (int x = ax - 4; x <= ax + 4; x++) {
            for (int z = az - 4; z <= az + 4; z++) {
                if (!inEllips(x, z, ax, az, 3.7, 3.7)) {
                    continue;
                }
                int h = hash(x, z);
                zet(level, kaart(x, z), h < 50 ? Blocks.STONE_BRICKS.defaultBlockState() : h < 80 ? Blocks.MOSSY_STONE_BRICKS.defaultBlockState()
                        : Blocks.CRACKED_STONE_BRICKS.defaultBlockState());
            }
        }
        zetAltaar(level, kaart(ax, az).above(), GsRune.ZUCHT);
        // fluff tufts: white wool with a pink carpet, every 60 degrees (the north one left out: the way in)
        for (int i = 0; i < 6; i++) {
            double hoek = Math.PI / 6 + Math.PI / 3 * i;
            int x = ax + (int) Math.round(Math.cos(hoek) * 5.2), z = az + (int) Math.round(Math.sin(hoek) * 5.2);
            if (z < az - 3 && Math.abs(x - ax) < 2) {
                continue;
            }
            BlockPos p = kaart(x, z).above();
            zet(level, p, (i % 2 == 0 ? Blocks.WHITE_WOOL : Blocks.PINK_WOOL).defaultBlockState());
            zet(level, p.above(), (i % 2 == 0 ? Blocks.PINK_CARPET : Blocks.WHITE_CARPET).defaultBlockState());
        }
        zetRots(level, kaart(ax - 6, az - 1).above(), GsRots.KRABBEL);
    }

    /** The smidse: our anvil and oven on the places of the vanilla ones (only when the chunk is loaded; {@code altijd}: also load it). */
    static void smidse(ServerLevel level, boolean altijd) {
        BlockPos o = GsStad.oorsprong();
        BlockPos aambeeld = o.offset(AAMBEELD_SCENE[0], AAMBEELD_SCENE[1], AAMBEELD_SCENE[2]);
        BlockPos oven = o.offset(OVEN_SCENE[0], OVEN_SCENE[1], OVEN_SCENE[2]);
        if (!altijd && (!level.isLoaded(aambeeld) || !level.isLoaded(oven))) {
            return;
        }
        if (GsBergBlokken.station(level.getBlockState(aambeeld)) != Station.AAMBEELD) {
            zetStation(level, aambeeld, Station.AAMBEELD, Direction.EAST);
        }
        if (GsBergBlokken.station(level.getBlockState(oven)) != Station.OVEN) {
            zetStation(level, oven, Station.OVEN, Direction.NORTH);
        }
    }

    /** The test corner east of the POC test area: every rock to level 40, every station, two altars. */
    static void bouwTest(ServerLevel level) {
        int g = TEST.getY();
        BlockState gras = Blocks.GRASS_BLOCK.defaultBlockState(), aarde = Blocks.DIRT.defaultBlockState(), steen = Blocks.STONE.defaultBlockState();
        BlockState lucht = Blocks.AIR.defaultBlockState();
        // ground (and the strip of grass to the test area, x 36..39)
        for (int x = TEST.getX() - 4; x < TEST.getX() + TEST_W; x++) {
            for (int z = TEST.getZ(); z < TEST.getZ() + TEST_D; z++) {
                boolean strook = x < TEST.getX() && (z - TEST.getZ() < 11 || z - TEST.getZ() > 14);
                if (strook) {
                    continue;
                }
                for (int y = g + 1; y <= g + 8; y++) {
                    zet(level, new BlockPos(x, y, z), lucht);
                }
                zet(level, new BlockPos(x, g, z), gras);
                zet(level, new BlockPos(x, g - 1, z), aarde);
                zet(level, new BlockPos(x, g - 2, z), aarde);
                zet(level, new BlockPos(x, g - 3, z), steen);
            }
        }
        // paths along the rows
        for (int x = TEST.getX() - 4; x < TEST.getX() + TEST_W - 1; x++) {
            for (int rz : new int[] {8, 16}) {
                zet(level, new BlockPos(x, g, TEST.getZ() + rz), Blocks.DIRT_PATH.defaultBlockState());
            }
            zet(level, new BlockPos(x, g, TEST.getZ() + 13), Blocks.DIRT_PATH.defaultBlockState());
        }
        // row 1: the rocks (rx 2, 4, .. 28 at rz 4)
        GsRots[] rotsen = {GsRots.KOPER, GsRots.KOPER, GsRots.TIN, GsRots.TIN, GsRots.KLEI, GsRots.KLEI, GsRots.KRABBEL, GsRots.IJZER,
                GsRots.IJZER, GsRots.ZILVER, GsRots.KOOL, GsRots.KOOL, GsRots.GOUD, GsRots.EDELSTEEN};
        for (int i = 0; i < rotsen.length; i++) {
            zetRots(level, TEST.offset(2 + 2 * i, 1, 4), rotsen[i]);
        }
        // row 2: the stations (rz 11, fronts to the south path)
        zetStation(level, TEST.offset(4, 1, 11), Station.OVEN, Direction.SOUTH);
        zetStation(level, TEST.offset(8, 1, 11), Station.AAMBEELD, Direction.SOUTH);
        zetStation(level, TEST.offset(12, 1, 11), Station.WIEL, Direction.SOUTH);
        zetStation(level, TEST.offset(14, 1, 11), Station.WATERTON, Direction.SOUTH);
        zetStation(level, TEST.offset(16, 1, 11), Station.POTTENOVEN, Direction.SOUTH);
        // row 3: the altars (rz 20)
        zetAltaar(level, TEST.offset(6, 1, 20), GsRune.ZUCHT);
        zetAltaar(level, TEST.offset(12, 1, 20), GsRune.PLENS);
    }

    /** A standable tile next to {@code pos} (for tp), or null. */
    @Nullable
    static BlockPos vrijNaast(ServerLevel level, BlockPos pos) {
        for (int r = 1; r <= 3; r++) {
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    BlockPos t = GsPad.grond(level, pos.getX() + dx, pos.getY(), pos.getZ() + dz);
                    if (t != null) {
                        return t;
                    }
                }
            }
        }
        return null;
    }
}
