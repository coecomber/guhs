package nl.juiced.guhs.feature.guhscape.baas;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import nl.juiced.guhs.feature.guhscape.kern.GsKern;
import nl.juiced.guhs.feature.guhscape.kern.GsPad;
import nl.juiced.guhs.feature.guhscape.kern.GsTick;
import nl.juiced.guhs.feature.guhscape.wereld.lader.GsPlek;
import nl.juiced.guhs.feature.guhscape.wereld.lader.GsWereldLader;

/**
 * Golf 4 samenvoeg (lead): the fight area of a boss in the real world, from {@code plekken.csv}
 * ({@code baas,<id>,x,y,z,x1;z1;x2;z2}). Shared by the three boss packages (baas, baas2, baas3): their practice arenas keep their
 * own code-built shape; a world arena asks this rectangle instead.
 * <ul>
 *   <li>The fight floor is one height ({@link #voetY}): the feet height most tiles of the rectangle can stand on, near the csv y
 *   (the Zeevads's y is the water; his rocks are one higher). Higher or lower tiles (rocks, pillars, the pond) are obstacles.</li>
 *   <li>{@link #meet} reads the floor from the world (after placing the cells there through the lader, so it never measures air).
 *   The bosses measure again whenever they appear; their own effects (ore, telegraph tiles) never change this set.</li>
 *   <li>{@link #dichtbij}: the boss appears (asleep) once a guh is this near, so you see it before you walk in.</li>
 * </ul>
 */
public final class WereldVak {
    /** A guh this near (horizontal) wakes the place: the boss is put there, asleep. */
    public static final int ZICHT = 48;

    public final String plekId;
    public final int x1, z1, x2, z2;
    /** The csv place (feet). */
    public final BlockPos plek;
    private int voetY;
    private BlockPos start;
    private final Set<Long> vloer = ConcurrentHashMap.newKeySet();
    private boolean gemeten;
    private final boolean laden;

    public WereldVak(GsPlek pl) {
        this(pl, true);
    }

    /** {@code laden}: place the world package's cells first (false: a game test's own room, not the package). */
    public WereldVak(GsPlek pl, boolean laden) {
        this.laden = laden;
        int[] a = pl.arena();
        if (a == null) {
            a = new int[] {pl.x() - 10, pl.z() - 10, pl.x() + 10, pl.z() + 10};
        }
        this.plekId = pl.id();
        this.x1 = a[0];
        this.z1 = a[1];
        this.x2 = a[2];
        this.z2 = a[3];
        this.plek = pl.voet();
        this.voetY = plek.getY();
        this.start = plek;
    }

    public int voetY() {
        return voetY;
    }

    /** The boss's tile at the start (the csv place, or the nearest floor tile to it). */
    public BlockPos start() {
        return start;
    }

    public boolean gemeten() {
        return gemeten && !vloer.isEmpty();
    }

    /** Reads the floor from the world (cells placed first). */
    public void meet(ServerLevel level) {
        if (laden) {
            GsWereldLader.zetDoos(level, x1, z1, x2, z2);
        }
        Map<Integer, Integer> tel = new HashMap<>();
        for (int dy = -1; dy <= 3; dy++) {
            int y = plek.getY() + dy;
            int n = 0;
            for (int x = x1; x <= x2; x++) {
                for (int z = z1; z <= z2; z++) {
                    if (GsPad.staanbaar(level, new BlockPos(x, y, z))) {
                        n++;
                    }
                }
            }
            tel.put(y, n);
        }
        int best = plek.getY(), bestN = -1;
        for (int dy : new int[] {0, 1, -1, 2, 3}) {   // (ties: the csv height first)
            int y = plek.getY() + dy;
            if (tel.getOrDefault(y, 0) > bestN) {
                best = y;
                bestN = tel.getOrDefault(y, 0);
            }
        }
        voetY = best;
        vloer.clear();
        for (int x = x1; x <= x2; x++) {
            for (int z = z1; z <= z2; z++) {
                if (GsPad.staanbaar(level, new BlockPos(x, voetY, z))) {
                    vloer.add(sleutel(x, z));
                }
            }
        }
        start = new BlockPos(plek.getX(), voetY, plek.getZ());
        if (!vloer.contains(sleutel(start.getX(), start.getZ()))) {
            BlockPos dichtst = null;
            int d = Integer.MAX_VALUE;
            for (BlockPos t : vloerTegels()) {
                int dd = Math.abs(t.getX() - plek.getX()) + Math.abs(t.getZ() - plek.getZ());
                if (dd < d) {
                    d = dd;
                    dichtst = t;
                }
            }
            if (dichtst != null && !water(level)) {
                start = dichtst;
            }
        }
        gemeten = true;
    }

    /** The csv place is in the water (the Zeevads): keep it, he swims. */
    private boolean water(ServerLevel level) {
        return level.getFluidState(plek).is(net.minecraft.tags.FluidTags.WATER) || level.getFluidState(plek.below()).is(net.minecraft.tags.FluidTags.WATER);
    }

    private static long sleutel(int x, int z) {
        return BlockPos.asLong(x, 0, z);
    }

    public boolean inRechthoek(int x, int z) {
        return x >= x1 && x <= x2 && z >= z1 && z <= z2;
    }

    /** In the fight (the boss fights while somebody is). */
    public boolean binnen(BlockPos t) {
        return inRechthoek(t.getX(), t.getZ()) && Math.abs(t.getY() - voetY) <= 2;
    }

    /** A walkable floor tile of the fight. */
    public boolean vloer(BlockPos t) {
        return Math.abs(t.getY() - voetY) <= 1 && vloer.contains(sleutel(t.getX(), t.getZ()));
    }

    /** Anywhere at the arena (2 around the rectangle): the boss bar, the kill count. */
    public boolean inArena(BlockPos p) {
        return p.getX() >= x1 - 2 && p.getX() <= x2 + 2 && p.getZ() >= z1 - 2 && p.getZ() <= z2 + 2 && p.getY() >= voetY - 6 && p.getY() <= voetY + 12;
    }

    public List<BlockPos> vloerTegels() {
        List<BlockPos> l = new ArrayList<>();
        for (int x = x1; x <= x2; x++) {
            for (int z = z1; z <= z2; z++) {
                if (vloer.contains(sleutel(x, z))) {
                    l.add(new BlockPos(x, voetY, z));
                }
            }
        }
        return l;
    }

    /** Near enough to see it: the boss is there (asleep). */
    public boolean dichtbij(BlockPos p) {
        int mx = (x1 + x2) / 2, mz = (z1 + z2) / 2;
        int r = ZICHT + Math.max(x2 - x1, z2 - z1) / 2;
        return Math.abs(p.getX() - mx) <= r && Math.abs(p.getZ() - mz) <= r && Math.abs(p.getY() - voetY) <= 24;
    }

    /** The guhs in Guhscape near this place. */
    public List<ServerPlayer> dichtbij(ServerLevel level) {
        List<ServerPlayer> l = new ArrayList<>();
        for (ServerPlayer p : level.players()) {
            if (GsKern.isInGuhscape(p) && dichtbij(GsTick.loper(p).tile)) {
                l.add(p);
            }
        }
        return l;
    }

    /** A floor tile on the edge of the room, as far from the boss as the floor allows on its row (test helper: walk in from there). */
    public static BlockPos rand(WereldVak v) {
        BlockPos best = v.start();
        int bestD = -1;
        for (BlockPos t : v.vloerTegels()) {
            int d = Math.abs(t.getZ() - v.start().getZ()) * 4 - Math.abs(t.getX() - v.start().getX());
            if (d > bestD) {
                bestD = d;
                best = t;
            }
        }
        return best;
    }

    @Override
    public String toString() {
        return plekId + " " + x1 + ";" + z1 + ";" + x2 + ";" + z2 + " y" + voetY + " vloer " + vloer.size();
    }
}
