package nl.juiced.guhs.feature.vadsrijk.zone7.kerker;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import static nl.juiced.guhs.feature.vadsrijk.zone7.kerker.Z7KerkerPlekken.*;

/**
 * The copper lift cage of De Kopermijn: real blocks (a 7 x 7 copper floor, copper bars on its rim three high, a grate roof, a
 * chain above), moved one block at a time ({@link #stap}: 1 block per {@link #TICKS_PER_BLOK} ticks, "tak-tak" of a winch). At a
 * stop the bars of the side that faces the stop's gallery open (5 wide) and a gangway closes the gap to the gallery; while it
 * moves every side is shut. Players on it simply ride along (going down: the new floor is laid first, then the old one taken
 * away; going up: riders are lifted a block first).
 */
public final class Liftkooi {
    public static final int TICKS_PER_BLOK = 4;

    private Liftkooi() {
    }

    static BlockState vloer() {
        return Blocks.WAXED_CUT_COPPER.defaultBlockState();
    }

    static BlockState tralie() {
        return MijnBouw.blok("minecraft:waxed_copper_bars", Blocks.IRON_BARS.defaultBlockState());
    }

    static BlockState dak() {
        return MijnBouw.blok("minecraft:waxed_copper_grate", Blocks.WAXED_CUT_COPPER_SLAB.defaultBlockState());
    }

    static BlockState ketting() {
        return MijnBouw.blok("minecraft:waxed_copper_chain", Blocks.IRON_CHAIN.defaultBlockState());
    }

    /** Is (dx, dz) (relative to the shaft centre) on the open side {@code kant} (0 S, 1 E, 2 W, 3 N; -1 all) of the rim? */
    static boolean open(int dx, int dz, int kant) {
        int h = KOOI_HALF;
        return switch (kant) {
            case 0 -> dz == h && Math.abs(dx) <= h - 1;
            case 1 -> dx == h && Math.abs(dz) <= h - 1;
            case 2 -> dx == -h && Math.abs(dz) <= h - 1;
            case 3 -> dz == -h && Math.abs(dx) <= h - 1;
            case -1 -> (Math.abs(dx) == h) != (Math.abs(dz) == h);
            default -> false;
        };
    }

    /** The cage's blocks with its floor at y {@code f}; {@code kant} = the open side (-2 = all shut). */
    public static Map<BlockPos, BlockState> blokken(int f, int kant) {
        Map<BlockPos, BlockState> m = new HashMap<>();
        int h = KOOI_HALF;
        for (int dx = -h; dx <= h; dx++) {
            for (int dz = -h; dz <= h; dz++) {
                int x = SCHACHT_X + dx, z = SCHACHT_Z + dz;
                m.put(new BlockPos(x, f, z), vloer());
                m.put(new BlockPos(x, f + 4, z), dak());
                boolean rand = Math.abs(dx) == h || Math.abs(dz) == h;
                if (rand && !open(dx, dz, kant)) {
                    for (int y = f + 1; y <= f + 3; y++) {
                        m.put(new BlockPos(x, y, z), tralie());
                    }
                }
            }
        }
        m.put(new BlockPos(SCHACHT_X, f + 5, SCHACHT_Z), ketting());
        m.put(new BlockPos(SCHACHT_X, f + 6, SCHACHT_Z), ketting());
        // the gangway over the gap to the gallery (not in the Boorput: its own floor is there). 113-kerkerfix (test client 3: you
        // could step off the gangway sideways into the gap and fall down the shaft): the gangway spans the cage's whole side and a
        // railing of bars closes the gap at both its ends
        if (kant >= 0) {
            int g = SCHACHT_HALF;
            for (int s = -g; s <= g; s++) {
                BlockPos p = switch (kant) {
                    case 0 -> new BlockPos(SCHACHT_X + s, f, SCHACHT_Z + g);
                    case 1 -> new BlockPos(SCHACHT_X + g, f, SCHACHT_Z + s);
                    case 2 -> new BlockPos(SCHACHT_X - g, f, SCHACHT_Z + s);
                    default -> new BlockPos(SCHACHT_X + s, f, SCHACHT_Z - g);
                };
                if (Math.abs(s) < g) {
                    m.put(p, Blocks.WAXED_EXPOSED_CUT_COPPER.defaultBlockState());
                } else {
                    for (int y = f + 1; y <= f + 3; y++) {
                        m.put(p.atY(y), tralie());
                    }
                }
            }
        }
        return m;
    }

    /** What a cell is without the cage (the Boorput's floor where the cage stands at the bottom; else air). */
    static BlockState basis(BlockPos p) {
        if (p.getY() == STOP_Y[4] && Math.hypot(p.getX() - SCHACHT_X, p.getZ() - SCHACHT_Z) <= BOORPUT_STRAAL + 0.5) {
            return MijnBouw.vloerBlok(p);
        }
        return Blocks.CAVE_AIR.defaultBlockState();
    }

    /** Puts the cage at a stop (open to that stop's side, or shut), taking away a cage at {@code vanF} if given. */
    public static void bouwOp(ServerLevel sl, int stop, boolean open) {
        zet(sl, null, blokken(STOP_Y[stop], open ? STOP_KANT[stop] : -2));
    }

    /** Clears every cage block between the bottom and the top (a reset: the cage is somewhere in the shaft). */
    public static void wisAlles(ServerLevel sl) {
        for (int f = STOP_Y[4]; f <= STOP_Y[0]; f++) {
            for (BlockPos p : blokken(f, -2).keySet()) {
                sl.getChunk(p);
                BlockState s = sl.getBlockState(p);
                if (s.is(vloer().getBlock()) || s.is(tralie().getBlock()) || s.is(dak().getBlock()) || s.is(ketting().getBlock())
                        || s.is(Blocks.WAXED_EXPOSED_CUT_COPPER)) {
                    sl.setBlock(p, basis(p), Block.UPDATE_CLIENTS);
                }
            }
            for (int k = 0; k < 4; k++) {
                for (BlockPos p : blokken(f, k).keySet()) {
                    BlockState s = sl.getBlockState(p);
                    if (s.is(Blocks.WAXED_EXPOSED_CUT_COPPER) || s.is(tralie().getBlock())) {   // (gangway + its railings)
                        sl.setBlock(p, basis(p), Block.UPDATE_CLIENTS);
                    }
                }
            }
        }
    }

    /** Places {@code nieuw} and takes away what of {@code oud} is not in it. */
    static void zet(ServerLevel sl, Map<BlockPos, BlockState> oud, Map<BlockPos, BlockState> nieuw) {
        for (var e : nieuw.entrySet()) {
            sl.getChunk(e.getKey());
            if (oud == null || !e.getValue().equals(oud.get(e.getKey()))) {
                sl.setBlock(e.getKey(), e.getValue(), Block.UPDATE_ALL);
            }
        }
        if (oud != null) {
            for (BlockPos p : oud.keySet()) {
                if (!nieuw.containsKey(p)) {
                    sl.setBlock(p, basis(p), Block.UPDATE_ALL);
                }
            }
        }
        for (var e : nieuw.entrySet()) {   // the bars join up with their neighbours
            if (e.getValue().is(tralie().getBlock())) {
                BlockState s = Block.updateFromNeighbourShapes(e.getValue(), sl, e.getKey());
                if (s != e.getValue()) {
                    sl.setBlock(e.getKey(), s, Block.UPDATE_CLIENTS);
                }
            }
        }
    }

    /** Opens/shuts the cage where it stands. */
    public static void deur(ServerLevel sl, int f, int kantVan, int kantNaar) {
        zet(sl, blokken(f, kantVan), blokken(f, kantNaar));
        sl.playSound(null, SCHACHT_X + 0.5, f + 2, SCHACHT_Z + 0.5, kantNaar == -2 ? SoundEvents.IRON_DOOR_CLOSE : SoundEvents.IRON_DOOR_OPEN,
                SoundSource.BLOCKS, 1.2f, 0.8f);
    }

    /** One block on (shut cage): from floor f to f + dy (dy = -1 down, +1 up), the riders with it. */
    public static void stap(ServerLevel sl, int f, int dy, List<ServerPlayer> riders) {
        if (dy > 0) {
            for (ServerPlayer p : riders) {
                p.teleportTo(sl, p.getX(), p.getY() + 1, p.getZ(), Set.of(), p.getYRot(), p.getXRot(), false);
            }
        }
        zet(sl, blokken(f, -2), blokken(f + dy, -2));
        if (Math.floorMod(f, 2) == 0) {
            sl.playSound(null, SCHACHT_X + 0.5, f + 2, SCHACHT_Z + 0.5, SoundEvents.CHAIN_STEP, SoundSource.BLOCKS, 1.4f, 0.7f);
        }
    }

    /** Is this player standing in the cage (floor at f)? */
    public static boolean aanBoord(ServerPlayer p, int f) {
        double h = KOOI_HALF + 0.5;
        return Math.abs(p.getX() - (SCHACHT_X + 0.5)) <= h && Math.abs(p.getZ() - (SCHACHT_Z + 0.5)) <= h && p.getY() >= f + 0.5 && p.getY() < f + 4;
    }
}
