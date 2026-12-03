package nl.juiced.guhs.feature.vadsrijk.zone10.decor.client;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Map;

import javax.annotation.Nullable;

import it.unimi.dsi.fastutil.ints.IntArrayList;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import nl.juiced.guhs.feature.vadsrijk.kern.Vadsrijk;
import nl.juiced.guhs.feature.vadsrijk.zone10.decor.Z10Decor;
import nl.juiced.guhs.feature.vadsrijk.zone10.wereld.Z10WereldPlekken;

/**
 * Zone 10 decor, client: De Kristalkathedraal (hall 5) drained grey for a viewer whose Bergeshart is not pink yet ({@code zone10_hart} off).
 * <p><b>Technique (the cheapest that works):</b> the hall's pink is five vanilla blocks (pink/magenta concrete-terracotta and stained glass,
 * {@link Z10Decor#GRIJS}); their models have no tint index, so a colour layer (the Littekens way) cannot recolour them without retiling the hall.
 * Instead the client swaps them, in its own copy of the chunk sections only, for their grey twins: opaque for opaque, glass for glass, no light
 * either way, so no light update, no heightmap change and nothing for the server. It happens when a chunk of the hall arrives (before its first
 * mesh, so no flash of pink) and, when the flag changes, a few chunks per tick; a section is only walked when its palette holds a pink block
 * ({@code maybeHas}), and only re-meshed when something changed. Every swapped cell is remembered (the hall has grey blocks of its own, the Mika
 * gear), so colouring back puts exactly those back. The froglight cores stay: grey with pink dots, as BOUWPLAN10 2.6 asks. Cost: a one-time
 * walk per chunk on arrival; nothing per frame.
 */
final class KathedraalGrauw {
    private static final Map<BlockState, BlockState> NAAR_GRIJS = new IdentityHashMap<>(), NAAR_ROZE = new IdentityHashMap<>();
    /** chunk -> swapped cells (x | z << 4 | (y - minY) << 8) */
    private static final Map<Long, IntArrayList> GEWISSELD = new HashMap<>();
    private static final ArrayDeque<Long> RIJ = new ArrayDeque<>();
    private static ClientLevel level;
    private static boolean grijs = true;
    @Nullable
    private static Z10WereldPlekken.Gebied hal;

    static {
        for (Map.Entry<Block, Block> e : Z10Decor.GRIJS.entrySet()) {
            NAAR_GRIJS.put(e.getKey().defaultBlockState(), e.getValue().defaultBlockState());
            NAAR_ROZE.put(e.getValue().defaultBlockState(), e.getKey().defaultBlockState());
        }
    }

    private KathedraalGrauw() {
    }

    @Nullable
    private static Z10WereldPlekken.Gebied hal() {
        if (hal == null) {
            hal = Z10WereldPlekken.gebied("zone10_kathedraal");
        }
        return hal;
    }

    private static boolean raakt(int cx, int cz) {
        Z10WereldPlekken.Gebied g = hal();
        if (g == null) {
            return false;
        }
        return (cx << 4) + 15 >= g.kern().minX() && cx << 4 <= g.kern().maxX() && (cz << 4) + 15 >= g.kern().minZ() && cz << 4 <= g.kern().maxZ();
    }

    private static boolean nieuwLevel(@Nullable ClientLevel l) {
        if (l != level) {
            level = l;
            GEWISSELD.clear();
            RIJ.clear();
            return true;
        }
        return false;
    }

    /** A chunk arrived (ChunkEvent.Load on the client). */
    static void geladen(LevelChunk c) {
        if (!(c.getLevel() instanceof ClientLevel l)) {
            return;
        }
        nieuwLevel(l);
        long k = c.getPos().pack();
        GEWISSELD.remove(k);   // (its blocks are the server's again)
        if (grijs && Vadsrijk.in(l) && raakt(c.getPos().x(), c.getPos().z())) {
            wissel(l, c, true);
        }
    }

    static void weg(LevelChunk c) {
        if (c.getLevel() == level) {
            GEWISSELD.remove(c.getPos().pack());
        }
    }

    /** Every tick: follow the flag (a few chunks per tick when it changed). */
    static void tik(Minecraft mc) {
        ClientLevel l = mc.level;
        nieuwLevel(l);
        if (l == null) {
            return;
        }
        boolean wil = Vadsrijk.in(l) && Z10Decor.kathedraalGrauw(nl.juiced.guhs.feature.vadsrijk.zone10.Z10Stand.Client.nu());
        if (wil != grijs) {
            grijs = wil;
            RIJ.clear();
            Z10WereldPlekken.Gebied g = hal();
            if (g != null) {
                for (int cx = g.kern().minX() >> 4; cx <= g.kern().maxX() >> 4; cx++) {
                    for (int cz = g.kern().minZ() >> 4; cz <= g.kern().maxZ() >> 4; cz++) {
                        RIJ.add(ChunkPos.pack(cx, cz));
                    }
                }
            }
        }
        for (int i = 0; i < 6 && !RIJ.isEmpty(); i++) {
            long k = RIJ.poll();
            int cx = ChunkPos.getX(k), cz = ChunkPos.getZ(k);
            if (l.getChunkSource().hasChunk(cx, cz)) {
                wissel(l, l.getChunk(cx, cz), grijs);
            }
        }
    }

    /** Pink -> grey (naarGrijs) or back, in one chunk. */
    private static void wissel(ClientLevel l, LevelChunk c, boolean naarGrijs) {
        Z10WereldPlekken.Gebied g = hal();
        if (g == null) {
            return;
        }
        long k = c.getPos().pack();
        int x0 = c.getPos().getMinBlockX(), z0 = c.getPos().getMinBlockZ(), minY = l.getMinY();
        int lo = Math.max(c.getMinSectionY(), 0), hi = Math.min(c.getMaxSectionY(), SectionPos.blockToSectionCoord(255));   // (the hall: y 0..254)
        if (naarGrijs) {
            IntArrayList lijst = GEWISSELD.computeIfAbsent(k, q -> new IntArrayList());
            for (int sy = lo; sy <= hi; sy++) {
                LevelChunkSection s = c.getSection(c.getSectionIndexFromSectionY(sy));
                if (s.hasOnlyAir() || !s.maybeHas(NAAR_GRIJS::containsKey)) {
                    continue;
                }
                boolean iets = false;
                for (int y = 0; y < 16; y++) {
                    for (int z = 0; z < 16; z++) {
                        for (int x = 0; x < 16; x++) {
                            BlockState grijsBlok = NAAR_GRIJS.get(s.getBlockState(x, y, z));
                            if (grijsBlok == null || !g.bevat(x0 + x + 0.5, z0 + z + 0.5)) {
                                continue;
                            }
                            s.setBlockState(x, y, z, grijsBlok, false);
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
                GEWISSELD.remove(k);
            }
            return;
        }
        IntArrayList lijst = GEWISSELD.remove(k);
        if (lijst == null) {
            return;
        }
        boolean[] vuil = new boolean[c.getSectionsCount()];
        for (int i = 0; i < lijst.size(); i++) {
            int v = lijst.getInt(i), x = v & 15, z = v >> 4 & 15, y = (v >> 8) + minY;
            int idx = c.getSectionIndex(y);
            LevelChunkSection s = c.getSection(idx);
            BlockState roze = NAAR_ROZE.get(s.getBlockState(x, y & 15, z));
            if (roze != null) {
                s.setBlockState(x, y & 15, z, roze, false);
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
