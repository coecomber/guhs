package nl.juiced.guhs.feature.vadsrijk.zone7.stad;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentLinkedQueue;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.ChunkEvent;
import nl.juiced.guhs.feature.vadsrijk.kern.Vadsrijk;
import nl.juiced.guhs.feature.vadsrijk.zone7.deco.VwBlok;
import nl.juiced.guhs.feature.vadsrijk.zone7.deco.VwDecoRegistry;
import nl.juiced.guhs.feature.vadsrijk.zone7.wereld.Z7WereldPlekken;
import nl.juiced.guhs.feature.vadsrijk.zonepoort.ZonePoort;
import nl.juiced.guhs.storage.GuhSavedData;

/**
 * Z7-STAD: the city's clickable spots. Five ward puzzle consoles (a Vadswatt valve box {@code guhs:vw_klephuisje}) and six tram
 * stop pillars ({@code guhs:vw_postzuil}), set by code next to their Z7WereldPlekken spot the first time its chunk loads in Het
 * Vadsrijk while zone 7 is open (never on live while closed), on a free standable cell 2..6 blocks from the spot (never on the spot
 * itself, where an NPC may stand). Where each one went is saved ({@link Data}). A right-click on that block (or on the same kind of
 * block within {@link #NABIJ} blocks of the spot) opens the puzzle or the tram.
 */
public final class StadPlekken {
    static final int NABIJ = 8;

    /** Puzzle console per ward -> its spot. */
    static final Map<String, String> PUZZEL_PLEK = new LinkedHashMap<>();
    /** Tram stop id -> its spot. */
    static final Map<String, String> HALTE_PLEK = new LinkedHashMap<>();

    static {
        PUZZEL_PLEK.put("ambacht", "gieterij");
        PUZZEL_PLEK.put("haven", "sluis");
        PUZZEL_PLEK.put("uitvinder", "academie_proeftuin");
        PUZZEL_PLEK.put("station", "buispostkantoor");
        PUZZEL_PLEK.put("platteland", "windpark");
        HALTE_PLEK.put("station", "raderstation");
        HALTE_PLEK.put("zuidpoort", "poortplein");
        HALTE_PLEK.put("haven", "binnenhaven");
        HALTE_PLEK.put("gieterij", "gieterij");
        HALTE_PLEK.put("academie", "academie");
        HALTE_PLEK.put("markt", "markt");
    }

    private record Plek(String id, String spot, boolean halte) {
    }

    private static final ConcurrentLinkedQueue<Plek> WACHT = new ConcurrentLinkedQueue<>();

    private StadPlekken() {
    }

    static void register() {
        NeoForge.EVENT_BUS.addListener((ChunkEvent.Load e) -> {
            if (!(e.getLevel() instanceof ServerLevel sl) || !Vadsrijk.in(sl) || ZonePoort.open() < 7) {
                return;
            }
            ChunkPos cp = e.getChunk().getPos();
            for (Plek p : alle()) {
                BlockPos b = Z7WereldPlekken.plek(p.spot());
                if (b != null && ChunkPos.containing(b).equals(cp) && !WACHT.contains(p)) {
                    WACHT.add(p);
                }
            }
        });
        nl.juiced.guhs.world.TikWacht.post("Z7Stad:plekken", e -> {
            Plek p = WACHT.poll();
            if (p != null) {
                ServerLevel sl = Vadsrijk.level(e.getServer());
                if (sl != null) {
                    zet(sl, p);
                }
            }
        });
    }

    private static Iterable<Plek> alle() {
        java.util.List<Plek> l = new java.util.ArrayList<>();
        PUZZEL_PLEK.forEach((w, s) -> l.add(new Plek("puzzel_" + w, s, false)));
        HALTE_PLEK.forEach((h, s) -> l.add(new Plek("halte_" + h, s, true)));
        return l;
    }

    /** Sets one console/pillar when it isn't there yet. Returns where it stands (or null: no spot, no room). */
    @Nullable
    private static BlockPos zet(ServerLevel sl, Plek p) {
        Data d = Data.get(sl.getServer());
        BlockState blok = blok(p.halte());
        BlockPos al = d.plekken.get(p.id());
        if (al != null) {
            if (sl.isLoaded(al) && !sl.getBlockState(al).is(blok.getBlock())) {
                sl.setBlock(al, richt(blok, al, Z7WereldPlekken.plek(p.spot())), Block.UPDATE_CLIENTS);
            }
            return al;
        }
        BlockPos spot = Z7WereldPlekken.plek(p.spot());
        if (spot == null || !sl.isLoaded(spot)) {
            return null;
        }
        BlockPos cel = vrij(sl, spot);
        if (cel == null) {
            return null;
        }
        sl.setBlock(cel, richt(blok, cel, spot), Block.UPDATE_CLIENTS);
        d.plekken.put(p.id(), cel.immutable());
        d.setDirty();
        return cel;
    }

    /** All now (dev): loads the chunks. Returns how many stand. */
    static int zetAlle(ServerLevel sl) {
        int n = 0;
        for (Plek p : alle()) {
            if (zet(sl, p) != null) {
                n++;
            }
        }
        return n;
    }

    static BlockState blok(boolean halte) {
        var b = VwDecoRegistry.PER_ID.get(halte ? "vw_postzuil" : "vw_klephuisje");
        return b == null ? net.minecraft.world.level.block.Blocks.LODESTONE.defaultBlockState() : b.get().defaultBlockState();
    }

    /** The block faces the spot (where the player comes from). */
    private static BlockState richt(BlockState s, BlockPos cel, @Nullable BlockPos spot) {
        if (spot == null || !s.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) {
            return s;
        }
        Direction d = Direction.getApproximateNearest(spot.getX() - cel.getX(), 0, spot.getZ() - cel.getZ());
        return s.setValue(BlockStateProperties.HORIZONTAL_FACING, d.getAxis().isHorizontal() ? d : Direction.NORTH);
    }

    /** The nearest free standable cell 2..6 blocks from the spot (air + air above, a sturdy floor, not water). */
    @Nullable
    static BlockPos vrij(ServerLevel sl, BlockPos spot) {
        for (int r = 2; r <= 6; r++) {
            for (int dy = 0; dy <= 3; dy++) {
                for (int s = -1; s <= 1; s += 2) {
                    int y = spot.getY() + (dy == 0 ? 0 : s * ((dy + 1) / 2));
                    for (int i = -r; i <= r; i++) {
                        for (BlockPos c : new BlockPos[]{new BlockPos(spot.getX() + i, y, spot.getZ() - r), new BlockPos(spot.getX() + i, y, spot.getZ() + r),
                                new BlockPos(spot.getX() - r, y, spot.getZ() + i), new BlockPos(spot.getX() + r, y, spot.getZ() + i)}) {
                            if (staanbaar(sl, c)) {
                                return c;
                            }
                        }
                    }
                }
            }
        }
        return null;
    }

    private static boolean staanbaar(ServerLevel sl, BlockPos c) {
        return sl.isLoaded(c) && sl.getBlockState(c).isAir() && sl.getBlockState(c.above()).isAir() && sl.getFluidState(c.below()).isEmpty()
                && sl.getBlockState(c.below()).isFaceSturdy(sl, c.below(), Direction.UP);
    }

    // ---- clicks ------------------------------------------------------------------------------------------------------------------

    /** What a click on this block means: "puzzel_<wijk>", "halte_<id>" or null. */
    @Nullable
    static String wat(ServerLevel sl, BlockPos pos, BlockState s) {
        if (!(s.getBlock() instanceof VwBlok vb) || !Vadsrijk.in(sl)) {
            return null;
        }
        boolean klep = vb.def.id().equals("vw_klephuisje"), zuil = vb.def.id().equals("vw_postzuil");
        if (!klep && !zuil) {
            return null;
        }
        Data d = Data.get(sl.getServer());
        for (Map.Entry<String, BlockPos> e : d.plekken.entrySet()) {
            if (e.getValue().equals(pos)) {
                return e.getKey();
            }
        }
        Map<String, String> m = klep ? PUZZEL_PLEK : HALTE_PLEK;
        for (Map.Entry<String, String> e : m.entrySet()) {
            BlockPos spot = Z7WereldPlekken.plek(e.getValue());
            if (spot != null && spot.closerThan(pos, NABIJ)) {
                return (klep ? "puzzel_" : "halte_") + e.getKey();
            }
        }
        return null;
    }

    /** Where a console/pillar stands (saved), or null. */
    @Nullable
    public static BlockPos waar(MinecraftServer server, String id) {
        return Data.get(server).plekken.get(id);
    }

    /** {@code data/guhs_vw_z7stad_plekken.dat}: where each console and pillar was set. */
    static final class Data extends SavedData {
        static final SavedDataType<Data> TYPE = GuhSavedData.tagType("vw_z7stad_plekken", Data::new, Data::load, Data::save);
        final Map<String, BlockPos> plekken = new HashMap<>();

        static Data get(MinecraftServer server) {
            return GuhSavedData.get(server.overworld(), TYPE, "guhs_vw_z7stad_plekken");
        }

        private static Data load(CompoundTag t) {
            Data d = new Data();
            for (String k : t.keySet()) {
                t.getIntArray(k).ifPresent(a -> {
                    if (a.length == 3) {
                        d.plekken.put(k, new BlockPos(a[0], a[1], a[2]));
                    }
                });
            }
            return d;
        }

        private CompoundTag save() {
            CompoundTag t = new CompoundTag();
            plekken.forEach((k, p) -> t.putIntArray(k, new int[]{p.getX(), p.getY(), p.getZ()}));
            return t;
        }
    }
}
