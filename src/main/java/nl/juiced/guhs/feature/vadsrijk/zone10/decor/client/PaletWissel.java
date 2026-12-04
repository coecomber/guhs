package nl.juiced.guhs.feature.vadsrijk.zone10.decor.client;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.function.BooleanSupplier;

import javax.annotation.Nullable;

import it.unimi.dsi.fastutil.ints.IntArrayList;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import nl.juiced.guhs.feature.vadsrijk.kern.Vadsrijk;
import nl.juiced.guhs.feature.vadsrijk.zone10.wereld.Z10WereldPlekken;

/**
 * Zone 10 decor (z10-afwerking), client: {@link KathedraalGrauw}'s technique made general: while {@code aan} holds, every cell of an area whose
 * block is a key of {@code heen} shows its value instead, in the client's own copy of the chunk sections only (same light and same shape both
 * ways: no light update, no heightmap, nothing for the server). Done when a chunk of the area arrives (before its first mesh) and, when the switch
 * flips, a few chunks per tick; a section is walked only when its palette holds such a block. Every swapped cell is remembered, so switching
 * back restores exactly those. Used for hall 6 warm after the raid (cold lamps -> warm).
 */
final class PaletWissel {
    private final String gebiedId;
    private final Map<BlockState, BlockState> heen, terug = new IdentityHashMap<>();
    private final BooleanSupplier aan;
    private final int yLaag, yHoog;
    /** chunk -> swapped cells (x | z << 4 | (y - minY) << 8) */
    private final Map<Long, IntArrayList> gewisseld = new HashMap<>();
    private final ArrayDeque<Long> rij = new ArrayDeque<>();
    private ClientLevel level;
    private boolean nu;
    @Nullable
    private Z10WereldPlekken.Gebied gebied;

    PaletWissel(String gebiedId, Map<BlockState, BlockState> heen, int yLaag, int yHoog, BooleanSupplier aan) {
        this.gebiedId = gebiedId;
        this.heen = heen;
        this.aan = aan;
        this.yLaag = yLaag;
        this.yHoog = yHoog;
        heen.forEach((a, b) -> terug.put(b, a));
    }

    @Nullable
    private Z10WereldPlekken.Gebied gebied() {
        if (gebied == null) {
            gebied = Z10WereldPlekken.gebied(gebiedId);
        }
        return gebied;
    }

    private boolean raakt(int cx, int cz) {
        Z10WereldPlekken.Gebied g = gebied();
        return g != null && (cx << 4) + 15 >= g.kern().minX() && cx << 4 <= g.kern().maxX() && (cz << 4) + 15 >= g.kern().minZ() && cz << 4 <= g.kern().maxZ();
    }

    private void nieuwLevel(@Nullable ClientLevel l) {
        if (l != level) {
            level = l;
            gewisseld.clear();
            rij.clear();
            nu = false;
        }
    }

    void geladen(LevelChunk c) {
        if (!(c.getLevel() instanceof ClientLevel l)) {
            return;
        }
        nieuwLevel(l);
        gewisseld.remove(c.getPos().pack());   // (its blocks are the server's again)
        if (nu && Vadsrijk.in(l) && raakt(c.getPos().x(), c.getPos().z())) {
            wissel(l, c, true);
        }
    }

    void weg(LevelChunk c) {
        if (c.getLevel() == level) {
            gewisseld.remove(c.getPos().pack());
        }
    }

    void tik(Minecraft mc) {
        ClientLevel l = mc.level;
        nieuwLevel(l);
        if (l == null) {
            return;
        }
        boolean wil = Vadsrijk.in(l) && aan.getAsBoolean();
        if (wil != nu) {
            nu = wil;
            rij.clear();
            Z10WereldPlekken.Gebied g = gebied();
            if (g != null) {
                for (int cx = g.kern().minX() >> 4; cx <= g.kern().maxX() >> 4; cx++) {
                    for (int cz = g.kern().minZ() >> 4; cz <= g.kern().maxZ() >> 4; cz++) {
                        rij.add(ChunkPos.pack(cx, cz));
                    }
                }
            }
        }
        for (int i = 0; i < 6 && !rij.isEmpty(); i++) {
            long k = rij.poll();
            int cx = ChunkPos.getX(k), cz = ChunkPos.getZ(k);
            if (l.getChunkSource().hasChunk(cx, cz)) {
                wissel(l, l.getChunk(cx, cz), nu);
            }
        }
    }

    private void wissel(ClientLevel l, LevelChunk c, boolean naarHeen) {
        Z10WereldPlekken.Gebied g = gebied();
        if (g == null) {
            return;
        }
        long k = c.getPos().pack();
        int x0 = c.getPos().getMinBlockX(), z0 = c.getPos().getMinBlockZ(), minY = l.getMinY();
        int lo = Math.max(c.getMinSectionY(), SectionPos.blockToSectionCoord(yLaag)), hi = Math.min(c.getMaxSectionY(), SectionPos.blockToSectionCoord(yHoog));
        if (naarHeen) {
            IntArrayList lijst = gewisseld.computeIfAbsent(k, q -> new IntArrayList());
            for (int sy = lo; sy <= hi; sy++) {
                LevelChunkSection s = c.getSection(c.getSectionIndexFromSectionY(sy));
                if (s.hasOnlyAir() || !s.maybeHas(heen::containsKey)) {
                    continue;
                }
                boolean iets = false;
                for (int y = 0; y < 16; y++) {
                    for (int z = 0; z < 16; z++) {
                        for (int x = 0; x < 16; x++) {
                            BlockState naar = heen.get(s.getBlockState(x, y, z));
                            if (naar == null || !g.bevat(x0 + x + 0.5, z0 + z + 0.5)) {
                                continue;
                            }
                            s.setBlockState(x, y, z, naar, false);
                            lijst.add(x | z << 4 | ((sy << 4) + y - minY) << 8);
                            iets = true;
                        }
                    }
                }
                if (iets) {
                    Minecraft.getInstance().levelRenderer.setSectionDirty(c.getPos().x(), sy, c.getPos().z());
                }
            }
            if (lijst.isEmpty()) {
                gewisseld.remove(k);
            }
            return;
        }
        IntArrayList lijst = gewisseld.remove(k);
        if (lijst == null) {
            return;
        }
        boolean[] vuil = new boolean[c.getSectionsCount()];
        for (int i = 0; i < lijst.size(); i++) {
            int v = lijst.getInt(i), x = v & 15, z = v >> 4 & 15, y = (v >> 8) + minY;
            int idx = c.getSectionIndex(y);
            LevelChunkSection s = c.getSection(idx);
            BlockState oud = terug.get(s.getBlockState(x, y & 15, z));
            if (oud != null) {
                s.setBlockState(x, y & 15, z, oud, false);
                vuil[idx] = true;
            }
        }
        for (int i = 0; i < vuil.length; i++) {
            if (vuil[i]) {
                Minecraft.getInstance().levelRenderer.setSectionDirty(c.getPos().x(), c.getSectionYFromSectionIndex(i), c.getPos().z());
            }
        }
    }
}
