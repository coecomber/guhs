package nl.juiced.guhs.feature.vadsrijk.zone10.decor.client;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;

import javax.annotation.Nullable;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/**
 * Zone 10 decor, client: one per-viewer block layer (the technique of the drawbridge of zone 7 and {@code Z10Hal4Client}, made general): a list of
 * wishes "on this cell, if the server's block there passes {@code mag}, show {@code zet}". Only this client's level changes; the server never
 * does, so nobody else sees it. Every pass sets what is missing (at most {@code budget} cells, so a big gate spreads over a few passes), notices a
 * chunk the server sent again (the cell is the server's block again: drawn again next pass) and puts back what is no longer wished (only if the
 * cell still shows what we put there). Never draws a solid block into the viewer. A new level forgets everything (its chunks are new).
 */
final class ClientLaag {
    record Wens(BlockPos pos, Predicate<BlockState> mag, BlockState zet) {
    }

    private static final int VLAGGEN = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
    /** cell -> {the server's block, ours} */
    private final Map<BlockPos, BlockState[]> gezet = new HashMap<>();
    private ClientLevel level;

    /** What we put where (read-only use). */
    Map<BlockPos, BlockState[]> gezet() {
        return gezet;
    }

    boolean leeg() {
        return gezet.isEmpty();
    }

    /** One pass. {@code wensen} empty = put everything back. Returns how many cells changed. */
    int werk(@Nullable ClientLevel l, @Nullable Player speler, List<Wens> wensen, int budget) {
        if (l != level) {
            gezet.clear();
            level = l;
        }
        if (l == null) {
            return 0;
        }
        int n = 0;
        Set<BlockPos> wil = wensen.isEmpty() ? Set.of() : new HashSet<>(wensen.size() * 2);
        AABB lijf = speler == null ? null : speler.getBoundingBox().inflate(0.1);
        for (Wens w : wensen) {
            BlockPos p = w.pos();
            wil.add(p);
            if (!l.isLoaded(p)) {
                continue;
            }
            BlockState nu = l.getBlockState(p);
            BlockState[] r = gezet.get(p);
            if (r != null) {
                if (nu == r[1]) {
                    continue;
                }
                gezet.remove(p);   // the chunk came again from the server
            }
            if (n >= budget || nu == w.zet() || !w.mag().test(nu)) {
                continue;
            }
            if (lijf != null && w.zet().blocksMotion() && lijf.intersects(new AABB(p))) {
                continue;
            }
            l.setBlock(p, w.zet(), VLAGGEN);
            gezet.put(p.immutable(), new BlockState[] {nu, w.zet()});
            n++;
        }
        for (Iterator<Map.Entry<BlockPos, BlockState[]>> it = gezet.entrySet().iterator(); it.hasNext();) {
            Map.Entry<BlockPos, BlockState[]> e = it.next();
            if (wil.contains(e.getKey())) {
                continue;
            }
            if (l.isLoaded(e.getKey()) && l.getBlockState(e.getKey()) == e.getValue()[1]) {
                if (n >= budget) {
                    continue;   // (next pass)
                }
                l.setBlock(e.getKey(), e.getValue()[0], VLAGGEN);
                n++;
            }
            it.remove();
        }
        return n;
    }
}
