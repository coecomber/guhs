package nl.juiced.guhs.feature.guhscape.wereld.lader;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.material.FluidState;
import nl.juiced.guhs.Guhs;

/**
 * Guhscape golf 5 (stapjes): the world package as a {@link BlockGetter}, without placing it: what the lader WOULD put down (the
 * pieces, the sea of a cell without pieces, every door open), read straight from the templates. Fence gates read as open too: in the
 * world they stay shut, but a gate is a way in (the guh clicks "Openen"), so for reachability it counts as a passage. The tiles of {@link
 * nl.juiced.guhs.feature.guhscape.kern.GsPad} work on it unchanged, so the reachability scan ({@link GsBereik}) and the stapjes pass
 * ({@link GsStapjes}) see the whole world at once, neighbours included, whatever is placed already. Not in it: what {@link
 * GsPlekkenWereld#naCel} adds afterwards (trees, rocks, stations).
 * <p>
 * {@link #metStapjes}: the same world with the stapjes of {@link GsStapjes} in it (per cell, computed from the raw package the first
 * time the cell is looked at), i.e. what the lader places since golf 5. Pieces are kept in a small LRU (a piece is ~110k blocks).
 */
public final class GsPakketBlik implements BlockGetter {
    private static final BlockState LUCHT = Blocks.AIR.defaultBlockState();
    private static final int MAX_STUKKEN = 160;
    private static Field palettesVeld;
    /** Fence gates count as open (the guh opens them with "Openen"; the world keeps them shut). */
    private static final boolean hekjesOpen = true;

    public final GsWereldPakket p;
    private final MinecraftServer server;
    /** (i, j, k) -> the piece's blocks. */
    private final LinkedHashMap<Long, Stuk> stukken = new LinkedHashMap<>(256, 0.75f, true);
    private long laatsteSleutel = Long.MIN_VALUE;
    @Nullable
    private Stuk laatste;
    /** With stapjes: the raw package below it, the changes per position and the cells done. */
    @Nullable
    private final GsPakketBlik rauw;
    private final Map<Long, BlockState> extra = new HashMap<>();
    private final Set<Long> extraCellen = new HashSet<>();

    /** A piece: palette + index per block ((y * maatZ + z) * maatX + x); index 0 = air (also a piece that is missing). */
    private record Stuk(BlockState[] palet, short[] blok) {
    }

    public GsPakketBlik(MinecraftServer server, GsWereldPakket p) {
        this(server, p, null);
    }

    private GsPakketBlik(MinecraftServer server, GsWereldPakket p, @Nullable GsPakketBlik rauw) {
        this.server = server;
        this.p = p;
        this.rauw = rauw;
    }

    /** The world with the stapjes of the lader in it (this one must be raw). */
    public GsPakketBlik metStapjes() {
        return new GsPakketBlik(server, p, rauw != null ? rauw : this);
    }

    /** The raw package (what the world builder delivered). */
    public GsPakketBlik rauw() {
        return rauw != null ? rauw : this;
    }

    /** The stapjes of cell (i, j) (with stapjes only; computed when needed). */
    public Map<BlockPos, BlockState> stapjesVan(int i, int j) {
        zorgCel(i, j);
        Map<BlockPos, BlockState> m = new HashMap<>();
        int x0 = p.x0(i), z0 = p.z0(j);
        for (Map.Entry<Long, BlockState> e : extra.entrySet()) {
            BlockPos b = BlockPos.of(e.getKey());
            if (b.getX() >= x0 && b.getX() < x0 + p.maatX && b.getZ() >= z0 && b.getZ() < z0 + p.maatZ) {
                m.put(b, e.getValue());
            }
        }
        return m;
    }

    private void zorgCel(int i, int j) {
        if (rauw == null) {
            return;
        }
        long c = GsWereldPakket.cel(i, j);
        if (extraCellen.add(c) && p.heeftStuk(i, j)) {
            for (GsStapjes.Stapje s : GsStapjes.voorCel(rauw, i, j)) {
                extra.put(s.pos().asLong(), s.state());
            }
        }
    }

    // =====================================================================================================================
    // BlockGetter
    // =====================================================================================================================

    @Override
    public BlockState getBlockState(BlockPos pos) {
        if (rauw != null) {
            int i = p.celVanX(pos.getX()), j = p.celVanZ(pos.getZ());
            zorgCel(i, j);
            BlockState s = extra.get(pos.asLong());
            return s != null ? s : rauw.getBlockState(pos);
        }
        int x = pos.getX(), y = pos.getY(), z = pos.getZ();
        int i = p.celVanX(x), j = p.celVanZ(z);
        if (!p.inRaam(i, j)) {
            return LUCHT;
        }
        TreeSet<Integer> lagen = p.stukken.get(GsWereldPakket.cel(i, j));
        if (lagen == null) {
            return zee(y);
        }
        for (int k : lagen) {
            int yk = p.yVan(k);
            if (y >= yk && y < yk + p.maatY) {
                Stuk s = stuk(i, j, k);
                int idx = s.blok[((y - yk) * p.maatZ + (z - p.z0(j))) * p.maatX + (x - p.x0(i))];
                return s.palet[idx];
            }
        }
        return LUCHT;
    }

    /** The sea of a cell without pieces (as {@link GsWereldLader#zee}). */
    private static BlockState zee(int y) {
        if (y < GsWereldLader.ZEE_BODEM || y > GsWereldLader.ZEE_TOP) {
            return LUCHT;
        }
        return y < GsWereldLader.ZEE_ZAND ? Blocks.STONE.defaultBlockState() : y < GsWereldLader.ZEE_WATER ? Blocks.SAND.defaultBlockState()
                : Blocks.WATER.defaultBlockState();
    }

    @Override
    public FluidState getFluidState(BlockPos pos) {
        return getBlockState(pos).getFluidState();
    }

    @Nullable
    @Override
    public BlockEntity getBlockEntity(BlockPos pos) {
        return null;
    }

    @Override
    public int getHeight() {
        return 384;
    }

    @Override
    public int getMinY() {
        return -64;
    }

    // =====================================================================================================================
    // pieces
    // =====================================================================================================================

    private Stuk stuk(int i, int j, int k) {
        long sleutel = GsWereldPakket.cel(i, j) * 31 + k;
        if (sleutel == laatsteSleutel && laatste != null) {
            return laatste;
        }
        Stuk s = stukken.get(sleutel);
        if (s == null) {
            s = lees(i, j, k);
            stukken.put(sleutel, s);
            if (stukken.size() > MAX_STUKKEN) {
                stukken.remove(stukken.keySet().iterator().next());
            }
        }
        laatsteSleutel = sleutel;
        laatste = s;
        return s;
    }

    @SuppressWarnings("unchecked")
    private Stuk lees(int i, int j, int k) {
        var m = server.getStructureManager();
        var id = Guhs.id("guhscape/" + p.naam + "/" + GsWereldPakket.stukNaam(i, j, k));
        Optional<StructureTemplate> t = m.get(id);
        if (t.isEmpty() && k == 0) {
            id = Guhs.id("guhscape/" + p.naam + "/stuk_" + i + "_" + j + "_0");
            t = m.get(id);
        }
        short[] blok = new short[p.maatX * p.maatY * p.maatZ];
        List<BlockState> palet = new ArrayList<>();
        palet.add(LUCHT);
        if (t.isEmpty()) {
            return new Stuk(palet.toArray(new BlockState[0]), blok);
        }
        Map<BlockState, Integer> nummer = new IdentityHashMap<>();
        nummer.put(LUCHT, 0);
        try {
            if (palettesVeld == null) {
                Field f = StructureTemplate.class.getDeclaredField("palettes");
                f.setAccessible(true);
                palettesVeld = f;
            }
            List<StructureTemplate.Palette> lijst = (List<StructureTemplate.Palette>) palettesVeld.get(t.get());
            if (!lijst.isEmpty()) {
                for (StructureTemplate.StructureBlockInfo b : lijst.get(0).blocks()) {
                    BlockPos q = b.pos();
                    if (q.getX() < 0 || q.getY() < 0 || q.getZ() < 0 || q.getX() >= p.maatX || q.getY() >= p.maatY || q.getZ() >= p.maatZ
                            || b.state().is(Blocks.STRUCTURE_BLOCK)) {
                        continue;
                    }
                    BlockState st = b.state();
                    if (st.getBlock() instanceof DoorBlock && !st.getValue(DoorBlock.OPEN)) {
                        st = st.setValue(DoorBlock.OPEN, true);   // (the lader opens every door: GsWereldLader.deurenOpen)
                    } else if (hekjesOpen && st.getBlock() instanceof FenceGateBlock && !st.getValue(FenceGateBlock.OPEN)) {
                        st = st.setValue(FenceGateBlock.OPEN, true);   // (a gate is a way in: the guh opens it, "Openen")
                    }
                    Integer n = nummer.get(st);
                    if (n == null) {
                        n = palet.size();
                        palet.add(st);
                        nummer.put(st, n);
                    }
                    blok[(q.getY() * p.maatZ + q.getZ()) * p.maatX + q.getX()] = (short) (int) n;
                }
            }
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("StructureTemplate.palettes not readable", e);
        } finally {
            m.remove(id);   // (the manager would keep all 1456 pieces)
        }
        return new Stuk(palet.toArray(new BlockState[0]), blok);
    }
}
