package nl.juiced.guhs.feature.vadsrijk.zone10.kerker;

import java.util.Optional;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CopperBulbBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import nl.juiced.guhs.Guhs;

import static nl.juiced.guhs.feature.vadsrijk.zone10.kerker.Z10KerkerPlekken.*;

/**
 * De Diepe Mijn's blocks. The rooms come from tools/vadsrijk/zone10/kerker/diepemijn.py: in the tiles when the land slice stamps them in,
 * else the game places the very same blocks itself from the template (once, when the marker block is missing; also the gametests and
 * {@code zone10kerker bouw}). What a GROUP changes in its run (Het Diepste Gat is the group's private instance, DungeonRij) is set back
 * here: the two gates (iron bars), the eight copper lamps of De Donkere Zaal, the water in the shaft of the emmerlift and the bulkhead at
 * its foot, the props a group put up in De Steunzaal (a column of logs, {@link #stut}), the light Knipperlicht gives once he is happy.
 */
public final class MijnBouw {
    public static final Identifier TEMPLATE = Guhs.id("vadsrijk/zone10/diepe_mijn"), POORT = Guhs.id("vadsrijk/zone10/schacht_nul");
    public static final BlockState LAMP_AAN = Blocks.WAXED_EXPOSED_COPPER_BULB.defaultBlockState().setValue(CopperBulbBlock.LIT, true);
    public static final BlockState LAMP_UIT = Blocks.WAXED_EXPOSED_COPPER_BULB.defaultBlockState().setValue(CopperBulbBlock.LIT, false);
    public static final BlockState STUT = Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState();

    private MijnBouw() {
    }

    /** The copy far off the map stands. */
    public static boolean gebouwd(ServerLevel sl) {
        sl.getChunk(MARKER);
        return sl.getBlockState(MARKER).is(Blocks.CHISELED_TUFF_BRICKS);
    }

    /** Schacht Nul in the mountain stands (normally from the land's tiles). */
    public static boolean poortGebouwd(ServerLevel sl) {
        sl.getChunk(POORT_MARKER);
        return sl.getBlockState(POORT_MARKER).is(Blocks.CHISELED_TUFF_BRICKS);
    }

    /** Places the copy when it is not there ({@code opnieuw}: anyway). Returns true when it placed it. */
    public static boolean bouw(ServerLevel sl, boolean opnieuw) {
        return !opnieuw && gebouwd(sl) ? false : plaats(sl, TEMPLATE, SJABLOON);
    }

    /** Places Schacht Nul (the gate, the passage, the cage) when it is not in the tiles ({@code opnieuw}: anyway). */
    public static boolean bouwPoort(ServerLevel sl, boolean opnieuw) {
        return !opnieuw && poortGebouwd(sl) ? false : plaats(sl, POORT, POORT_SJABLOON);
    }

    static boolean plaats(ServerLevel sl, Identifier id, BlockPos hoek) {
        Optional<StructureTemplate> t = sl.getStructureManager().get(id);
        if (t.isEmpty()) {
            com.mojang.logging.LogUtils.getLogger().warn("Z10-KERKER: template {} missing", id);
            return false;
        }
        var maat = t.get().getSize();
        for (int cx = hoek.getX() >> 4; cx <= (hoek.getX() + maat.getX()) >> 4; cx++) {
            for (int cz = hoek.getZ() >> 4; cz <= (hoek.getZ() + maat.getZ()) >> 4; cz++) {
                sl.getChunk(cx, cz);
            }
        }
        BoundingBox doos = new BoundingBox(hoek.getX(), hoek.getY(), hoek.getZ(), hoek.getX() + maat.getX() - 1, hoek.getY() + maat.getY() - 1,
                hoek.getZ() + maat.getZ() - 1);
        StructurePlaceSettings s = new StructurePlaceSettings().setBoundingBox(doos).setIgnoreEntities(true).setKnownShape(true);
        t.get().placeInWorld(sl, hoek, hoek, s, sl.getRandom(), Block.UPDATE_CLIENTS);
        com.mojang.logging.LogUtils.getLogger().info("Z10-KERKER: {} placed at {} ({})", id, hoek.toShortString(), maat.toShortString());
        return true;
    }

    // ---- what a group changes -----------------------------------------------------------------------------------------------------

    private static void zet(ServerLevel sl, BlockPos p, BlockState s) {
        if (sl.getBlockState(p) != s) {
            sl.setBlock(p, s, Block.UPDATE_CLIENTS);
        }
    }

    /** A gate of iron bars: shut (bars) or open (air). */
    public static void hek(ServerLevel sl, BlockPos van, BlockPos tot, boolean open) {
        BlockState dicht = Blocks.IRON_BARS.defaultBlockState();
        for (BlockPos p : BlockPos.betweenClosed(van, tot)) {
            zet(sl, p.immutable(), open ? Blocks.CAVE_AIR.defaultBlockState() : dicht);
        }
    }

    public static boolean hekOpen(ServerLevel sl, BlockPos van) {
        return !sl.getBlockState(van).is(Blocks.IRON_BARS);
    }

    public static void lamp(ServerLevel sl, int i, boolean aan) {
        zet(sl, DZ_LAMPEN.get(i), aan ? LAMP_AAN : LAMP_UIT);
    }

    public static boolean lampAan(ServerLevel sl, int i) {
        BlockState s = sl.getBlockState(DZ_LAMPEN.get(i));
        return s.hasProperty(CopperBulbBlock.LIT) && s.getValue(CopperBulbBlock.LIT);
    }

    /** The shaft of the emmerlift: {@code laag} of its 8 water layers still full (from the bottom), and the bulkhead shut while any is. */
    public static void schacht(ServerLevel sl, int laag) {
        for (int y = SCHACHT_Y1; y <= SCHACHT_Y2; y++) {
            boolean nat = y - SCHACHT_Y1 < laag;
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    zet(sl, new BlockPos(SCHACHT_X + dx, y, SCHACHT_Z + dz), nat ? Blocks.WATER.defaultBlockState() : Blocks.CAVE_AIR.defaultBlockState());
                }
            }
        }
        for (BlockPos p : BlockPos.betweenClosed(SCHOT_VAN, SCHOT_TOT)) {
            zet(sl, p.immutable(), laag > 0 ? Blocks.SPRUCE_PLANKS.defaultBlockState() : Blocks.CAVE_AIR.defaultBlockState());
        }
    }

    public static int waterLagen(ServerLevel sl) {
        int n = 0;
        for (int y = SCHACHT_Y1; y <= SCHACHT_Y2; y++) {
            if (sl.getBlockState(new BlockPos(SCHACHT_X, y, SCHACHT_Z)).is(Blocks.WATER)) {
                n++;
            }
        }
        return n;
    }

    /** A prop under a crack of De Steunzaal: a column of logs from the floor to the ceiling ({@code weg}: air again). */
    public static void stut(ServerLevel sl, BlockPos voet, boolean weg) {
        for (int y = S.getY(); y < S_PLAFOND; y++) {
            BlockPos p = new BlockPos(voet.getX(), y, voet.getZ());
            BlockState s = sl.getBlockState(p);
            if (weg ? s.is(Blocks.STRIPPED_SPRUCE_LOG) : s.isAir()) {
                sl.setBlock(p, weg ? Blocks.CAVE_AIR.defaultBlockState() : STUT, Block.UPDATE_CLIENTS);
            }
        }
    }

    /** Knipperlicht, happy, lights the mine: light blocks over De Donkere Zaal (off again on a reset). */
    public static void licht(ServerLevel sl, boolean aan) {
        BlockState l = aan ? Blocks.LIGHT.defaultBlockState().setValue(net.minecraft.world.level.block.LightBlock.LEVEL, 12) : Blocks.CAVE_AIR.defaultBlockState();
        for (int[] o : new int[][] {{0, 0}, {6, 0}, {-6, 0}, {0, 6}, {0, -6}}) {
            BlockPos p = DZ.offset(o[0], 8, o[1]);
            BlockState s = sl.getBlockState(p);
            if (aan ? s.isAir() : s.is(Blocks.LIGHT)) {
                sl.setBlock(p, l, Block.UPDATE_CLIENTS);
            }
        }
    }

    /** Everything as the tiles hold it (a new group, a reset). */
    public static void rust(ServerLevel sl) {
        hek(sl, DZ_HEK_VAN, DZ_HEK_TOT, false);
        hek(sl, S_HEK_VAN, S_HEK_TOT, false);
        for (int i = 0; i < DZ_LAMPEN.size(); i++) {
            lamp(sl, i, true);
        }
        schacht(sl, SCHACHT_Y2 - SCHACHT_Y1 + 1);
        licht(sl, false);
        for (int x = S.getX() - S_R; x <= S.getX() + S_R; x++) {
            for (int z = S.getZ() - S_R; z <= S.getZ() + S_R; z++) {
                BlockPos p = new BlockPos(x, S.getY() + 2, z);
                if (sl.getBlockState(p).is(Blocks.STRIPPED_SPRUCE_LOG) && sl.getBlockState(p.above(4)).is(Blocks.STRIPPED_SPRUCE_LOG)
                        && Math.hypot(x - S.getX(), z - S.getZ()) < S_R - 1.5) {
                    stut(sl, p, true);
                }
            }
        }
    }
}
