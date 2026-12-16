package nl.juiced.guhs.feature.guhscape.wereld.lader;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;

import javax.annotation.Nullable;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.logging.LogUtils;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.templatesystem.BlockIgnoreProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.LiquidSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.feature.guhscape.kern.GsKern;
import nl.juiced.guhs.storage.GuhSavedData;

/**
 * Guhscape golf 4 (agent lader): puts the world package down ({@link GsWereldPakket}, {@code data/guhs/structure/guhscape/wereld/}).
 * <ul>
 *   <li><b>When</b>: a chunk of {@code guhs:guhscape} loads and a cell (50 x 50 columns) of the package's frame under it is not placed
 *   yet: the cell goes in the queue. The tick works the queue in slices (one chunk column of one cell at a time, all its layers)
 *   within {@link #BUDGET_NS} per server tick, nearest to a player first. {@link #nu} / {@link #zetDoos} do it at once (a teleport,
 *   the first login into the town).</li>
 *   <li><b>What</b>: a cell with pieces gets its layers low to high ({@code stuk_i_j_-1}, {@code stuk_i_j}, {@code stuk_i_j_1}); a
 *   cell without gets sea (bottom from y 40, sand, water up to y 62; only where it is empty). Then {@link GsPlekkenWereld#naCel}
 *   puts the plekken of that cell (trees, rocks, stations, altars).</li>
 *   <li><b>Once</b>: per cell the version it was placed with is saved ({@link Data}). A higher {@code wereldversie} in the manifest
 *   puts the cells down again (cleared first), queued at server start, but never while a player is within {@link #DICHTBIJ} blocks
 *   of the cell (it waits); {@code herplaats} does one cell at once.</li>
 *   <li>Commands (op): {@code /guhs guhscape wereld status | herplaats <i> <j> | versie | tp [<i> <j>]}.</li>
 * </ul>
 */
public final class GsWereldLader {
    private static final org.slf4j.Logger LOG = LogUtils.getLogger();
    /** Time per server tick for the queue. */
    public static final long BUDGET_NS = 6_000_000L;
    /** A cell that is re-placed for a new version waits while a player is this near. */
    public static final int DICHTBIJ = 64;
    /** The sea: bottom from y 40, sand from 53, water 56..62 (AANLEVERSPEC: water up to and including y 62, filled from y 40). */
    public static final int ZEE_BODEM = 40, ZEE_ZAND = 53, ZEE_WATER = 56, ZEE_TOP = 62;
    private static final int VLAG = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    private static final LinkedHashSet<Long> WACHT = new LinkedHashSet<>();
    private static final Set<Long> DWING = new java.util.HashSet<>();
    @Nullable
    private static Bezig bezig;

    /** A cell being placed: its slices (chunk columns, block x0/z0/x1/z1) still to do, and whether it is cleared first. */
    private static final class Bezig {
        final long cel;
        final List<int[]> plakken = new ArrayList<>();
        final boolean wissen;

        Bezig(long cel, boolean wissen) {
            this.cel = cel;
            this.wissen = wissen;
        }
    }

    private GsWereldLader() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener((ServerStartedEvent e) -> laad(e.getServer()));
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent e) -> {
            synchronized (WACHT) {
                WACHT.clear();
                DWING.clear();
                bezig = null;
            }
            GsPlekken.vergeet();
            GsStapjes.vergeet();
        });
        NeoForge.EVENT_BUS.addListener((ChunkEvent.Load e) -> {
            if (e.getLevel() instanceof ServerLevel level && level.dimension() == GsKern.DIM) {
                chunkGeladen(level, e.getChunk().getPos());
            }
        });
        NeoForge.EVENT_BUS.addListener((RegisterCommandsEvent e) -> commando(e));
        nl.juiced.guhs.world.TikWacht.post("GsWereldLader", e -> tick(e.getServer()));
        GsPlekkenWereld.register();
    }

    // =====================================================================================================================
    // the package
    // =====================================================================================================================

    /** Reads the package from the server's resources (null = there is none). */
    @Nullable
    public static GsWereldPakket lees(MinecraftServer server, String naam) {
        ResourceManager rm = server.getResourceManager();
        String map = "structure/guhscape/" + naam;
        List<String> stukken = new ArrayList<>();
        for (Identifier id : rm.listResources(map, id -> id.getNamespace().equals(Guhs.MODID) && id.getPath().endsWith(".nbt")).keySet()) {
            stukken.add(id.getPath());
        }
        return GsWereldPakket.lees(naam, f -> {
            Optional<Resource> r = rm.getResource(Guhs.id(map + "/" + f));
            try {
                return r.isPresent() ? r.get().open() : null;
            } catch (IOException ex) {
                return null;
            }
        }, stukken);
    }

    /** Server start: the package becomes the register; cells of an older version are queued. */
    static void laad(MinecraftServer server) {
        GsWereldPakket p = null;
        try {
            p = lees(server, GsPlekken.PAKKET);
        } catch (RuntimeException e) {
            LOG.error("Guhscape: wereldpakket niet te lezen", e);
        }
        GsPlekken.zet(p);
        if (p == null) {
            return;
        }
        LOG.info("[GsWereldLader] {}", String.join(" | ", p.beschrijving()));
        GsPlekkenWereld.meldBazen();
        ServerLevel level = GsKern.level(server);
        if (level == null) {
            return;
        }
        Data d = Data.van(level);
        int oud = 0;
        for (long c : p.cellen()) {
            Integer v = d.cellen.get(c);
            if (v != null && v < doel(p)) {
                wacht(c);
                oud++;
            }
        }
        if (oud > 0) {
            LOG.info("[GsWereldLader] wereldversie {} (stapjes {}): {} cellen gaan opnieuw", p.versie, GsStapjes.REVISIE, oud);
        }
    }

    /**
     * The version a cell is placed with: the package's wereldversie and the revision of the stapjes pass ({@link GsStapjes#REVISIE}),
     * so a new pass places the cells again too (an old save holds the bare wereldversie: lower, so its cells go again).
     */
    public static int doel(GsWereldPakket p) {
        return p.versie * 100 + GsStapjes.REVISIE;
    }

    // =====================================================================================================================
    // the queue
    // =====================================================================================================================

    private static void wacht(long c) {
        synchronized (WACHT) {
            WACHT.add(c);
        }
    }

    static void chunkGeladen(ServerLevel level, ChunkPos chunk) {
        GsWereldPakket p = GsPlekken.pakket();
        if (p == null || p.raam == null) {
            return;
        }
        Data d = Data.van(level);
        int i0 = p.celVanX(chunk.getMinBlockX()), i1 = p.celVanX(chunk.getMaxBlockX());
        int j0 = p.celVanZ(chunk.getMinBlockZ()), j1 = p.celVanZ(chunk.getMaxBlockZ());
        for (int i = i0; i <= i1; i++) {
            for (int j = j0; j <= j1; j++) {
                if (p.inRaam(i, j) && d.cellen.getOrDefault(GsWereldPakket.cel(i, j), 0) < doel(p)) {
                    wacht(GsWereldPakket.cel(i, j));
                }
            }
        }
    }

    static void tick(MinecraftServer server) {
        GsWereldPakket p = GsPlekken.pakket();
        ServerLevel level = GsKern.level(server);
        if (p == null || level == null) {
            return;
        }
        if (server.getTickCount() % 40 == 29) {
            GsPlekkenWereld.onderhoud(level, p);
        }
        long eind = System.nanoTime() + BUDGET_NS;
        Data d = Data.van(level);
        while (System.nanoTime() < eind) {
            if (bezig == null) {
                bezig = volgende(level, p, d);
                if (bezig == null) {
                    return;
                }
            }
            if (bezig.plakken.isEmpty()) {
                klaar(level, p, d, bezig.cel);
                bezig = null;
                continue;
            }
            int[] s = bezig.plakken.remove(0);
            plaatsPlak(level, p, GsWereldPakket.celI(bezig.cel), GsWereldPakket.celJ(bezig.cel), s, BlockPos.ZERO, bezig.wissen);
        }
    }

    /** The next cell to place: forced ones first, then the one nearest a player; a cell of an older version waits for players. */
    @Nullable
    private static Bezig volgende(ServerLevel level, GsWereldPakket p, Data d) {
        synchronized (WACHT) {
            Long beste = null;
            double besteAfstand = Double.MAX_VALUE;
            for (Iterator<Long> it = WACHT.iterator(); it.hasNext(); ) {
                long c = it.next();
                int i = GsWereldPakket.celI(c), j = GsWereldPakket.celJ(c);
                Integer v = d.cellen.get(c);
                boolean dwing = DWING.contains(c);
                if (!p.inRaam(i, j) || (!dwing && v != null && v >= doel(p))) {
                    it.remove();
                    continue;
                }
                double afstand = afstandTotSpeler(level, p, i, j);
                if (!dwing && v != null && afstand < DICHTBIJ) {
                    continue;   // (a new version: not under a player's feet)
                }
                if (dwing) {
                    afstand = -1;
                }
                if (afstand < besteAfstand) {
                    besteAfstand = afstand;
                    beste = c;
                }
            }
            if (beste == null) {
                return null;
            }
            WACHT.remove(beste);
            DWING.remove(beste);
            // always cleared first (also a first placement): old code-built things in the frame (the POC test area, the old
            // Knabbelstede scene, the old Guhschool island of an existing world) must not poke out of the new terrain
            Bezig b = new Bezig(beste, true);
            b.plakken.addAll(plakken(p, GsWereldPakket.celI(beste), GsWereldPakket.celJ(beste)));
            return b;
        }
    }

    private static double afstandTotSpeler(ServerLevel level, GsWereldPakket p, int i, int j) {
        double mx = p.x0(i) + p.maatX / 2.0, mz = p.z0(j) + p.maatZ / 2.0, best = Double.MAX_VALUE;
        for (ServerPlayer s : level.players()) {
            double dx = Math.max(0, Math.abs(s.getX() - mx) - p.maatX / 2.0), dz = Math.max(0, Math.abs(s.getZ() - mz) - p.maatZ / 2.0);
            best = Math.min(best, Math.sqrt(dx * dx + dz * dz));
        }
        return best;
    }

    /** The slices of a cell: the parts of the chunk columns it overlaps (block x0, z0, x1, z1). */
    static List<int[]> plakken(GsWereldPakket p, int i, int j) {
        List<int[]> l = new ArrayList<>();
        int x0 = p.x0(i), z0 = p.z0(j), x1 = x0 + p.maatX - 1, z1 = z0 + p.maatZ - 1;
        for (int cx = x0 >> 4; cx <= x1 >> 4; cx++) {
            for (int cz = z0 >> 4; cz <= z1 >> 4; cz++) {
                l.add(new int[] {Math.max(x0, cx << 4), Math.max(z0, cz << 4), Math.min(x1, (cx << 4) + 15), Math.min(z1, (cz << 4) + 15)});
            }
        }
        return l;
    }

    private static void klaar(ServerLevel level, GsWereldPakket p, Data d, long c) {
        d.cellen.put(c, doel(p));
        d.setDirty();
        vergeetTemplates(level, p, GsWereldPakket.celI(c), GsWereldPakket.celJ(c));
        GsStapjes.zet(level, p, GsWereldPakket.celI(c), GsWereldPakket.celJ(c), BlockPos.ZERO);   // (golf 5: half steps over the 1-block edges)
        GsPlekkenWereld.naCel(level, p, GsWereldPakket.celI(c), GsWereldPakket.celJ(c), BlockPos.ZERO);
    }

    // =====================================================================================================================
    // placing
    // =====================================================================================================================

    /**
     * One slice ({@code s} = block x0, z0, x1, z1 of cell i, j) moved by {@code schuif} (game tests; ZERO in the world): the layers of
     * the cell's pieces, or the sea. {@code wissen}: first everything in the slice's height range becomes air (the world always does: old builds go).
     */
    public static void plaatsPlak(ServerLevel level, GsWereldPakket p, int i, int j, int[] s, BlockPos schuif, boolean wissen) {
        java.util.TreeSet<Integer> lagen = p.stukken.get(GsWereldPakket.cel(i, j));
        int yLaag = lagen == null ? ZEE_BODEM : p.yVan(lagen.first()), yHoog = lagen == null ? p.yVan(0) + p.maatY - 1 : p.yVan(lagen.last()) + p.maatY - 1;
        if (wissen) {
            BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
            for (int x = s[0]; x <= s[2]; x++) {
                for (int z = s[1]; z <= s[3]; z++) {
                    for (int y = yLaag; y <= yHoog; y++) {
                        m.set(x + schuif.getX(), y + schuif.getY(), z + schuif.getZ());
                        if (!level.getBlockState(m).isAir()) {
                            level.setBlock(m, Blocks.AIR.defaultBlockState(), VLAG | Block.UPDATE_SUPPRESS_DROPS);
                        }
                    }
                }
            }
        }
        if (lagen == null) {
            zee(level, s, schuif);
            return;
        }
        for (int k : lagen) {
            StructureTemplate t = template(level, p, i, j, k);
            if (t == null) {
                continue;
            }
            BlockPos at = new BlockPos(p.x0(i), p.yVan(k), p.z0(j)).offset(schuif);
            BoundingBox doos = new BoundingBox(s[0] + schuif.getX(), level.getMinY(), s[1] + schuif.getZ(), s[2] + schuif.getX(), level.getMaxY(),
                    s[3] + schuif.getZ());
            StructurePlaceSettings st = new StructurePlaceSettings().setRotation(Rotation.NONE).setMirror(Mirror.NONE).setBoundingBox(doos)
                    .addProcessor(BlockIgnoreProcessor.STRUCTURE_BLOCK).setLiquidSettings(LiquidSettings.IGNORE_WATERLOGGING).setIgnoreEntities(true)
                    .setKnownShape(true);
            t.placeInWorld(level, at, at, st, RandomSource.create(0L), VLAG);
        }
        deurenOpen(level, s, schuif, yLaag, yHoog);
    }

    /**
     * The world builder counts doors as a way through ("the mod opens them"): every door in the slice stands open (an open door's
     * panel lies along the side of the doorway, so GsPad walks through).
     */
    static void deurenOpen(ServerLevel level, int[] s, BlockPos schuif, int yLaag, int yHoog) {
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int x = s[0]; x <= s[2]; x++) {
            for (int z = s[1]; z <= s[3]; z++) {
                for (int y = yLaag; y <= yHoog; y++) {
                    m.set(x + schuif.getX(), y + schuif.getY(), z + schuif.getZ());
                    BlockState st = level.getBlockState(m);
                    if (st.getBlock() instanceof net.minecraft.world.level.block.DoorBlock && !st.getValue(net.minecraft.world.level.block.DoorBlock.OPEN)) {
                        level.setBlock(m, st.setValue(net.minecraft.world.level.block.DoorBlock.OPEN, true), VLAG);
                    }
                }
            }
        }
    }

    /** Forget the templates of a placed cell (StructureTemplateManager keeps every loaded one: 1456 pieces would not fit). */
    static void vergeetTemplates(ServerLevel level, GsWereldPakket p, int i, int j) {
        java.util.TreeSet<Integer> lagen = p.stukken.get(GsWereldPakket.cel(i, j));
        if (lagen == null) {
            return;
        }
        var m = level.getServer().getStructureManager();
        for (int k : lagen) {
            m.remove(Guhs.id("guhscape/" + p.naam + "/" + GsWereldPakket.stukNaam(i, j, k)));
            if (k == 0) {
                m.remove(Guhs.id("guhscape/" + p.naam + "/stuk_" + i + "_" + j + "_0"));
            }
        }
    }

    @Nullable
    private static StructureTemplate template(ServerLevel level, GsWereldPakket p, int i, int j, int k) {
        var m = level.getServer().getStructureManager();
        Optional<StructureTemplate> t = m.get(Guhs.id("guhscape/" + p.naam + "/" + GsWereldPakket.stukNaam(i, j, k)));
        if (t.isEmpty() && k == 0) {
            t = m.get(Guhs.id("guhscape/" + p.naam + "/stuk_" + i + "_" + j + "_0"));
        }
        if (t.isEmpty()) {
            LOG.warn("[GsWereldLader] stuk ontbreekt: {} {} {}", i, j, k);
        }
        return t.orElse(null);
    }

    /** Sea in a slice: stone from y 40, sand, water up to y 62; only into air (and water into water), and no flowing. */
    static void zee(ServerLevel level, int[] s, BlockPos schuif) {
        BlockState steen = Blocks.STONE.defaultBlockState(), zand = Blocks.SAND.defaultBlockState(), water = Blocks.WATER.defaultBlockState();
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int x = s[0]; x <= s[2]; x++) {
            for (int z = s[1]; z <= s[3]; z++) {
                for (int y = ZEE_BODEM; y <= ZEE_TOP; y++) {
                    m.set(x + schuif.getX(), y + schuif.getY(), z + schuif.getZ());
                    if (!level.getBlockState(m).isAir()) {
                        continue;
                    }
                    level.setBlock(m, y < ZEE_ZAND ? steen : y < ZEE_WATER ? zand : water, VLAG | Block.UPDATE_SKIP_ON_PLACE);
                }
            }
        }
    }

    /** Places every cell (not placed at the current version) that touches this rectangle, now. Returns how many. */
    public static int zetDoos(ServerLevel level, int xa, int za, int xb, int zb) {
        GsWereldPakket p = GsPlekken.pakket();
        if (p == null || p.raam == null) {
            return 0;
        }
        Data d = Data.van(level);
        int n = 0;
        for (int i = p.celVanX(Math.min(xa, xb)); i <= p.celVanX(Math.max(xa, xb)); i++) {
            for (int j = p.celVanZ(Math.min(za, zb)); j <= p.celVanZ(Math.max(za, zb)); j++) {
                long c = GsWereldPakket.cel(i, j);
                if (!p.inRaam(i, j) || d.cellen.getOrDefault(c, 0) >= doel(p)) {
                    continue;
                }
                zetCel(level, p, d, c);
                n++;
            }
        }
        return n;
    }

    /** A cell at once (also when it is in the queue or half done). */
    private static void zetCel(ServerLevel level, GsWereldPakket p, Data d, long c) {
        boolean wissen = true;   // (see volgende: a first placement clears too)
        synchronized (WACHT) {
            WACHT.remove(c);
            DWING.remove(c);
            if (bezig != null && bezig.cel == c) {
                bezig = null;
            }
        }
        for (int[] s : plakken(p, GsWereldPakket.celI(c), GsWereldPakket.celJ(c))) {
            plaatsPlak(level, p, GsWereldPakket.celI(c), GsWereldPakket.celJ(c), s, BlockPos.ZERO, wissen);
        }
        klaar(level, p, d, c);
    }

    /** Before a player is put on this tile (GsKern's hook): the cells within 24 blocks stand. */
    public static void nu(ServerLevel level, BlockPos tile) {
        if (GsPlekken.actief() && level.dimension() == GsKern.DIM) {
            zetDoos(level, tile.getX() - 24, tile.getZ() - 24, tile.getX() + 24, tile.getZ() + 24);
        }
    }

    // =====================================================================================================================
    // commands (op): /guhs guhscape wereld status | herplaats <i> <j> | versie | tp [<i> <j>]
    // =====================================================================================================================

    private static void commando(RegisterCommandsEvent event) {
        LiteralArgumentBuilder<CommandSourceStack> w = Commands.literal("wereld").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS));
        w.then(Commands.literal("status").executes(c -> {
            for (String r : status(c.getSource().getServer())) {
                c.getSource().sendSuccess(() -> Component.literal(r), false);
                LOG.info("[GsWereldLader] status: {}", r);
            }
            return 1;
        }));
        w.then(Commands.literal("herplaats").then(Commands.argument("i", IntegerArgumentType.integer()).then(Commands.argument("j", IntegerArgumentType.integer())
                .executes(c -> {
                    int i = IntegerArgumentType.getInteger(c, "i"), j = IntegerArgumentType.getInteger(c, "j");
                    GsWereldPakket p = GsPlekken.pakket();
                    if (p == null || !p.inRaam(i, j)) {
                        c.getSource().sendFailure(Component.literal("Cel " + i + " " + j + " ligt niet in het raam van het wereldpakket."));
                        return 0;
                    }
                    synchronized (WACHT) {
                        DWING.add(GsWereldPakket.cel(i, j));
                        WACHT.add(GsWereldPakket.cel(i, j));
                    }
                    c.getSource().sendSuccess(() -> Component.literal("Cel " + i + " " + j + " (x " + p.x0(i) + ", z " + p.z0(j) + ") gaat opnieuw."), true);
                    return 1;
                }))));
        w.then(Commands.literal("versie").executes(c -> {
            ServerLevel level = GsKern.level(c.getSource().getServer());
            GsWereldPakket p = GsPlekken.pakket();
            if (level == null || p == null) {
                c.getSource().sendFailure(Component.literal("Geen wereldpakket."));
                return 0;
            }
            Data d = Data.van(level);
            Map<Integer, Integer> per = new TreeMap<>();
            int oud = 0;
            for (long cel : p.cellen()) {
                int v = d.cellen.getOrDefault(cel, 0);
                per.merge(v, 1, Integer::sum);
                if (v > 0 && v < doel(p)) {
                    wacht(cel);
                    oud++;
                }
            }
            int o = oud;
            c.getSource().sendSuccess(() -> Component.literal("Wereldversie " + p.versie + " (lader " + doel(p) + ", stapjes revisie " + GsStapjes.REVISIE + "); cellen per geplaatste versie (0 = nog niet): " + per
                    + (o > 0 ? "; " + o + " oude cellen in de rij (wachten als er spelers dichtbij zijn)" : "")), true);
            return 1;
        }));
        // golf 5: the reachability scan (rauw = the package as delivered, stapjes = with the lader's half steps, echt = the placed level)
        for (String modus : new String[] {"rauw", "stapjes", "echt"}) {
            w.then(Commands.literal("bereik").then(Commands.literal(modus).executes(c -> bereik(c.getSource(), modus))));
        }
        w.then(Commands.literal("stapjes").then(Commands.literal("aan").executes(c -> {
            GsStapjes.aan = true;
            c.getSource().sendSuccess(() -> Component.literal("Stapjes van de lader aan (geldt voor cellen die vanaf nu geplaatst worden; herplaats i j)."), true);
            return 1;
        })).then(Commands.literal("uit").executes(c -> {
            GsStapjes.aan = false;
            c.getSource().sendSuccess(() -> Component.literal("Stapjes van de lader UIT (alleen om te vergelijken; herplaats i j)."), true);
            return 1;
        })).then(Commands.literal("rand").executes(c -> {
            GsStapjes.ELKE_TEGEL = !GsStapjes.ELKE_TEGEL;
            c.getSource().sendSuccess(() -> Component.literal("Stapjes: " + (GsStapjes.ELKE_TEGEL ? "een trede op elke tegel van een rand" : "een trede per paar tegels van een rand")), true);
            return 1;
        })));
        w.then(Commands.literal("naar").then(Commands.argument("x", IntegerArgumentType.integer()).then(Commands.argument("z", IntegerArgumentType.integer())
                .executes(c -> naar(c.getSource().getPlayerOrException(), IntegerArgumentType.getInteger(c, "x"), IntegerArgumentType.getInteger(c, "z"))))));
        w.then(Commands.literal("tp").executes(c -> tp(c.getSource().getPlayerOrException(), null, null))
                .then(Commands.argument("i", IntegerArgumentType.integer()).then(Commands.argument("j", IntegerArgumentType.integer())
                        .executes(c -> tp(c.getSource().getPlayerOrException(), IntegerArgumentType.getInteger(c, "i"), IntegerArgumentType.getInteger(c, "j"))))));
        event.getDispatcher().register(Commands.literal("guhs").then(Commands.literal("guhscape").then(w)));
    }

    /** {@code bereik rauw|stapjes|echt}: the scan of {@link GsBereik}, the report to {@code <server dir>/guhscape_bereik_<modus>.md}. */
    private static int bereik(CommandSourceStack bron, String modus) {
        GsWereldPakket p = GsPlekken.pakket();
        ServerLevel level = GsKern.level(bron.getServer());
        if (p == null || p.raam == null || level == null) {
            bron.sendFailure(Component.literal("Geen wereldpakket."));
            return 0;
        }
        long t0 = System.currentTimeMillis();
        net.minecraft.world.level.BlockGetter b = switch (modus) {
            case "echt" -> level;
            case "stapjes" -> new GsPakketBlik(bron.getServer(), p).metStapjes();
            default -> new GsPakketBlik(bron.getServer(), p);
        };
        GsBereik.Uitslag u = GsBereik.scan(b, p, modus);
        java.nio.file.Path pad = bron.getServer().getServerDirectory().resolve("guhscape_bereik_" + modus + ".md");
        try {
            u.schrijf(pad);
        } catch (IOException e) {
            LOG.warn("[GsWereldLader] bereik: {} niet te schrijven", pad, e);
        }
        long ms = System.currentTimeMillis() - t0;
        for (String r : u.kort()) {
            bron.sendSuccess(() -> Component.literal(r + " (" + ms + " ms) -> " + pad.toAbsolutePath()), false);
            LOG.info("[GsWereldLader] bereik {}", r);
        }
        return 1;
    }

    /** Test helper ({@code naar <x> <z>}): onto the highest standable tile of column x, z (its cells placed first). */
    private static int naar(ServerPlayer pl, int x, int z) {
        ServerLevel level = GsKern.level(pl.level().getServer());
        if (level == null || !GsKern.isInGuhscape(pl)) {
            return 0;
        }
        zetDoos(level, x, z, x, z);
        for (int y = 140; y > 14; y--) {
            if (nl.juiced.guhs.feature.guhscape.kern.GsPad.staanbaar(level, new BlockPos(x, y, z))) {
                return GsKern.zetOp(pl, new BlockPos(x, y, z)) ? 1 : 0;
            }
        }
        return 0;
    }

    /** Test helper: to the respawn of the package, or the middle of a cell (on the highest standable ground). */
    private static int tp(ServerPlayer pl, @Nullable Integer i, @Nullable Integer j) {
        GsWereldPakket p = GsPlekken.pakket();
        ServerLevel level = GsKern.level(pl.level().getServer());
        if (p == null || level == null || !GsKern.isInGuhscape(pl)) {
            return 0;
        }
        BlockPos doel;
        if (i == null) {
            doel = GsPlekken.respawn(nl.juiced.guhs.feature.guhscape.stad.GsStad.respawnTile());
        } else {
            int x = p.x0(i) + p.maatX / 2, z = p.z0(j) + p.maatZ / 2;
            zetDoos(level, x, z, x, z);
            BlockPos g = null;
            for (int y = 140; y > 14 && g == null; y--) {
                g = nl.juiced.guhs.feature.guhscape.kern.GsPad.staanbaar(level, new BlockPos(x, y, z)) ? new BlockPos(x, y, z) : null;
            }
            if (g == null) {
                return 0;
            }
            doel = g;
        }
        return GsKern.zetOp(pl, doel) ? 1 : 0;
    }

    /** What the lader and the register hold (the status command, the game test log). */
    public static List<String> status(MinecraftServer server) {
        List<String> l = new ArrayList<>(GsPlekken.status());
        GsWereldPakket p = GsPlekken.pakket();
        ServerLevel level = GsKern.level(server);
        if (p != null && level != null) {
            Data d = Data.van(level);
            int stuk = 0, zee = 0, open = 0;
            for (long c : p.cellen()) {
                if (d.cellen.getOrDefault(c, 0) >= doel(p)) {
                    if (p.stukken.containsKey(c)) {
                        stuk++;
                    } else {
                        zee++;
                    }
                } else {
                    open++;
                }
            }
            int rij;
            synchronized (WACHT) {
                rij = WACHT.size();
            }
            l.add("geplaatst: " + stuk + " stuk-cellen, " + zee + " zee-cellen; nog niet: " + open + "; in de rij: " + rij + (bezig != null ? " (bezig)" : ""));
        }
        l.addAll(GsPlekkenWereld.status());
        l.add("GsSpawnRegister: " + GsSpawnRegister.ids());
        return l;
    }

    // =====================================================================================================================
    // saved: which cell is placed at which version
    // =====================================================================================================================

    /** SavedData {@code guhs:gs_wereld_lader} (with the guhscape level): cell -> the wereldversie it was placed with. */
    public static final class Data extends SavedData {
        public static final SavedDataType<Data> TYPE = GuhSavedData.tagType("gs_wereld_lader", Data::new, Data::load, Data::save);
        public final Map<Long, Integer> cellen = new HashMap<>();

        public static Data van(ServerLevel level) {
            return level.getDataStorage().computeIfAbsent(TYPE);
        }

        private CompoundTag save() {
            CompoundTag t = new CompoundTag();
            long[] k = new long[cellen.size()];
            int[] v = new int[cellen.size()];
            int n = 0;
            for (Map.Entry<Long, Integer> e : cellen.entrySet()) {
                k[n] = e.getKey();
                v[n++] = e.getValue();
            }
            t.putLongArray("cellen", k);
            t.putIntArray("versies", v);
            return t;
        }

        private static Data load(CompoundTag t) {
            Data d = new Data();
            long[] k = t.getLongArray("cellen").orElse(new long[0]);
            int[] v = t.getIntArray("versies").orElse(new int[0]);
            for (int n = 0; n < Math.min(k.length, v.length); n++) {
                d.cellen.put(k[n], v[n]);
            }
            return d;
        }
    }
}
