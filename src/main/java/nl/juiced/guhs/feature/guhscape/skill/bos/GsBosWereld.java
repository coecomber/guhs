package nl.juiced.guhs.feature.guhscape.skill.bos;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FurnaceBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import nl.juiced.guhs.feature.guhscape.kern.GsKern;
import nl.juiced.guhs.feature.guhscape.kern.GsPad;
import nl.juiced.guhs.feature.guhscape.kern.GsTick;
import nl.juiced.guhs.feature.guhscape.stad.GsStad;
import nl.juiced.guhs.feature.guhscape.wereld.GsWereldData;

/**
 * Where skills-bos lives in the world, placed by our own code (never in Knabbelstede's NBT, CONTRACT_GOLF3), and its game tick:
 * <ul>
 *   <li><b>visplekken</b>: groups of fishing spots on the river Knabbel (Knabbelstede-west: net/aas; at the Hertogsbrug: vlieg; at the
 *   steiger: kooi) and in the test area's pond. A group scans its box once for water tiles beside a walkable bank, puts its spots on
 *   free ones, and moves each spot to another free tile every 280..530 ticks (MECHANIEK 4.5). Only while a player is near.</li>
 *   <li><b>fornuizen</b>: the outdoor oven of the Kookhuis (Knabbelstede; the kitchen itself can't be entered yet) and one in the test
 *   area, put back whenever they are missing (a rebuild of the test area clears it).</li>
 *   <li><b>jaagvelden</b>: the edge of the Schapenwei and a meadow in the test area.</li>
 *   <li>fires going out (ashes) and the traps' checks ({@link GsJagen#tick}).</li>
 * </ul>
 * All positions are in {@link #definieer} (scene coordinates of Knabbelstede are turned into world ones with
 * {@link GsStad#oorsprong()}), so the lead can move them in one place.
 */
public final class GsBosWereld {
    /** A spot group: name, world box (x/z, y range scanned), the spot kinds, and whether it belongs to the town or the test area. */
    public record GroepDef(String naam, int x0, int z0, int x1, int z1, boolean stad, List<GsVissen.PlekSoort> spots) {
        public boolean bevat(BlockPos p) {
            return p.getX() >= x0 && p.getX() <= x1 && p.getZ() >= z0 && p.getZ() <= z1;
        }
    }

    /** One fishing spot of a group: its kind, tile, when it moves (game tick) and its entity (null/removed: put back when loaded). */
    static final class Spot {
        final GsVissen.PlekSoort soort;
        BlockPos tile;
        long verhuisOp;
        @Nullable
        GsVisplek entity;

        Spot(GsVissen.PlekSoort soort) {
            this.soort = soort;
        }
    }

    static final class Groep {
        final GroepDef def;
        @Nullable
        List<BlockPos> tegels;
        final List<Spot> spots = new ArrayList<>();

        Groep(GroepDef def) {
            this.def = def;
        }
    }

    /** A fixed fornuis: position, facing, town or test area. */
    public record Fornuis(BlockPos pos, Direction kant, boolean stad) {
    }

    public static final int VERHUIS_MIN = 280, VERHUIS_MAX = 530, ACTIEF_AFSTAND = 96;
    static final Map<String, Groep> GROEPEN = new LinkedHashMap<>();
    static final List<Fornuis> FORNUIZEN = new ArrayList<>();
    private static long laatsteNu = Long.MIN_VALUE;
    private static boolean gedefinieerd;

    private GsBosWereld() {
    }

    // =====================================================================================================================
    // the places (one spot to move things)
    // =====================================================================================================================

    /** Scene (x, z) of Knabbelstede to world. */
    private static int[] stad(int x, int z) {
        BlockPos o = GsStad.oorsprong();
        return new int[] {o.getX() + x, o.getZ() + z};
    }

    private static void groep(String naam, boolean inStad, int x0, int z0, int x1, int z1, GsVissen.PlekSoort... spots) {
        int[] a = inStad ? stad(x0, z0) : new int[] {x0, z0}, b = inStad ? stad(x1, z1) : new int[] {x1, z1};
        GROEPEN.put(naam, new Groep(new GroepDef(naam, a[0], a[1], b[0], b[1], inStad, List.of(spots))));
    }

    private static AABB stadDoos(int x0, int z0, int x1, int z1) {
        BlockPos o = GsStad.oorsprong();
        return new AABB(o.getX() + x0, o.getY() + 3, o.getZ() + z0, o.getX() + x1 + 1, o.getY() + 14, o.getZ() + z1 + 1);
    }

    /** All places of skills-bos (SKILLPLEKKEN.md: Vissen 1-20 de Knabbel bij Knabbelstede-west, Jagen 1-20 rand van de Schapenwei...). */
    public static synchronized void definieer() {
        if (gedefinieerd) {
            return;
        }
        gedefinieerd = true;
        GROEPEN.clear();
        FORNUIZEN.clear();
        GsJagen.VELDEN.clear();
        GsVissen.PlekSoort NET = GsVissen.PlekSoort.NET_AAS, VLIEG = GsVissen.PlekSoort.VLIEG, KOOI = GsVissen.PlekSoort.KOOI;
        // Knabbelstede (scene coordinates, KAART.md / maak_knabbelstede.py)
        if (!nl.juiced.guhs.feature.guhscape.wereld.lader.GsPlekken.heeft("visplek")) {   // (golf 4 lader: else the groups of plekken.csv, below)
            groep("knabbel_west", true, 5, 66, 34, 90, NET, NET, NET);        // the Knabbel south-west of the town: netten + aasvissen
            groep("knabbel_brug", true, 36, 45, 56, 64, VLIEG, VLIEG);         // west of the Hertogsbrug: vliegvissen + snoek
            groep("knabbel_steiger", true, 68, 33, 74, 46, KOOI, KOOI);        // around the steiger: kooien + paling
        }
        lader();
        BlockPos o = GsStad.oorsprong();
        FORNUIZEN.add(new Fornuis(o.offset(74, 7, 64), Direction.WEST, true));   // buitenfornuis of the Kookhuis, by the cauldron
        GsJagen.VELDEN.add(new GsJagen.Jaagveld("schapenwei_west", stadDoos(0, 15, 11, 50),
                List.of(GsJagen.Beest.KWETTERPIEPER, GsJagen.Beest.PATRIJS, GsJagen.Beest.WOLPLUISJE)));
        GsJagen.VELDEN.add(new GsJagen.Jaagveld("schapenwei_noord", stadDoos(0, 12, 56, 21),
                List.of(GsJagen.Beest.KWETTERPIEPER, GsJagen.Beest.PATRIJS, GsJagen.Beest.WOLPLUISJE)));
        // the Guhschool island (golf 3 tutorial; positions: guhschool.GsTutorialPlekken): the pond (nets) and the snare field
        int[] v = nl.juiced.guhs.feature.guhscape.guhschool.GsTutorialPlekken.vijverDoos();
        if (!nl.juiced.guhs.feature.guhscape.guhschool.GsGuhschool.doorWereld()) {   // (golf 4 lader: on the new island the csv's school_vis group)
            groep("guhschool_vijver", false, v[0], v[1], v[2], v[3], NET);
        }
        GsJagen.VELDEN.add(new GsJagen.Jaagveld("guhschool_strikken", nl.juiced.guhs.feature.guhscape.guhschool.GsTutorialPlekken.strikveld(),
                List.of(GsJagen.Beest.KWETTERPIEPER)));
        // the POC test area (around 0, 64, 0): the pond, an oven by the path, a meadow south-east
        if (!nl.juiced.guhs.feature.guhscape.wereld.GsTestgebied.onderWereld()) {   // (golf 4 lader: the new world lies there)
            groep("test_vijver", false, -16, 4, -4, 15, NET, VLIEG, KOOI);
            FORNUIZEN.add(new Fornuis(new BlockPos(13, 64, 3), Direction.NORTH, false));
            GsJagen.VELDEN.add(new GsJagen.Jaagveld("test_wei", new AABB(14, 60, 12, 29, 70, 29),
                    List.of(GsJagen.Beest.KWETTERPIEPER, GsJagen.Beest.PATRIJS, GsJagen.Beest.WOLPLUISJE)));
        }
    }

    /**
     * Golf 4 lader: the fishing spots of plekken.csv ({@code visplek,<net_aas|vlieg|kooi>,x,y,z,<groep>}): one group per extra (the
     * spots of a group move among each other), its box the spots + 3; and {@code jaagveld,<naam>,x,y,z,x1;z1;x2;z2} (all three beasts).
     */
    private static void lader() {
        Map<String, List<nl.juiced.guhs.feature.guhscape.wereld.lader.GsPlek>> per = new LinkedHashMap<>();
        for (var p : nl.juiced.guhs.feature.guhscape.wereld.lader.GsPlekken.van("visplek")) {
            per.computeIfAbsent(p.extra().isEmpty() ? p.id() + "_" + p.x() + "_" + p.z() : p.extra(), k -> new ArrayList<>()).add(p);
        }
        for (Map.Entry<String, List<nl.juiced.guhs.feature.guhscape.wereld.lader.GsPlek>> e : per.entrySet()) {
            int x0 = Integer.MAX_VALUE, z0 = Integer.MAX_VALUE, x1 = Integer.MIN_VALUE, z1 = Integer.MIN_VALUE;
            List<GsVissen.PlekSoort> soorten = new ArrayList<>();
            for (var p : e.getValue()) {
                x0 = Math.min(x0, p.x() - 3);
                z0 = Math.min(z0, p.z() - 3);
                x1 = Math.max(x1, p.x() + 3);
                z1 = Math.max(z1, p.z() + 3);
                for (GsVissen.PlekSoort s : GsVissen.PlekSoort.values()) {
                    if (p.id().startsWith(s.id) || s.id.startsWith(p.id()) || (s == GsVissen.PlekSoort.VLIEG && p.id().contains("vlieg"))
                            || (s == GsVissen.PlekSoort.KOOI && p.id().contains("kooi"))) {
                        soorten.add(s);
                        break;
                    }
                }
            }
            if (!soorten.isEmpty()) {
                String naam = "csv_" + e.getKey();
                GROEPEN.put(naam, new Groep(new GroepDef(naam, x0, z0, x1, z1, true, List.copyOf(soorten))));
            }
        }
        for (var p : nl.juiced.guhs.feature.guhscape.wereld.lader.GsPlekken.van("jaagplek")) {   // (a trap spot: extra starts with its beast)
            String beest = p.extra().split("[\\s(;]", 2)[0].trim().toLowerCase();
            for (GsJagen.Beest b : GsJagen.Beest.values()) {
                if (b.id.equals(beest)) {
                    GsJagen.VELDEN.add(new GsJagen.Jaagveld(p.id(), new AABB(p.x() - 2, p.y() - 2, p.z() - 2, p.x() + 3, p.y() + 6, p.z() + 3), List.of(b)));
                }
            }
        }
        for (var p : nl.juiced.guhs.feature.guhscape.wereld.lader.GsPlekken.van("jaagveld")) {
            int[] a = p.arena();
            if (a != null) {
                GsJagen.VELDEN.add(new GsJagen.Jaagveld(p.id(), new AABB(a[0], p.y() - 3, a[1], a[2] + 1, p.y() + 8, a[3] + 1),
                        List.of(GsJagen.Beest.KWETTERPIEPER, GsJagen.Beest.PATRIJS, GsJagen.Beest.WOLPLUISJE)));
            }
        }
    }

    // =====================================================================================================================
    // the tick
    // =====================================================================================================================

    /** Every server tick (TikWacht): once per Guhscape game tick, the world of skills-bos. */
    static void serverTick(MinecraftServer server) {
        long nu = GsTick.nu();
        if (nu == laatsteNu) {
            return;
        }
        laatsteNu = nu;
        ServerLevel level = GsKern.level(server);
        if (level == null || level.players().isEmpty()) {
            return;
        }
        definieer();
        spelTick(level, nu);
    }

    /** One game tick (also called by the tests). */
    public static void spelTick(ServerLevel level, long nu) {
        boolean stad = GsStad.Data.van(level).gebouwd > 0, test = GsWereldData.van(level).gebouwd > 0;
        for (Groep g : GROEPEN.values()) {
            if ((g.def.stad() ? stad : test) && spelerBij(level, g.def)) {
                tickGroep(level, g, nu);
            }
        }
        if (nu % 10 == 0) {
            for (Fornuis f : FORNUIZEN) {
                if (f.stad() ? stad : test) {
                    zorgFornuis(level, f);
                }
            }
        }
        GsBosData d = GsBosData.van(level);
        long tijd = level.getGameTime();
        for (GsBosData.Vuur v : new ArrayList<>(d.vuren)) {
            if (tijd >= v.uitOp && level.isLoaded(v.pos)) {
                GsVuurmaken.doof(level, v);
                d.vuren.remove(v);
                d.setDirty();
            }
        }
        GsJagen.tick(level, nu);
    }

    private static boolean spelerBij(ServerLevel level, GroepDef d) {
        double mx = (d.x0() + d.x1()) / 2.0, mz = (d.z0() + d.z1()) / 2.0;
        for (ServerPlayer p : level.players()) {
            double dx = p.getX() - mx, dz = p.getZ() - mz;
            if (dx * dx + dz * dz < ACTIEF_AFSTAND * ACTIEF_AFSTAND) {
                return true;
            }
        }
        return false;
    }

    static void tickGroep(ServerLevel level, Groep g, long nu) {
        if (g.tegels == null) {
            if (!geladen(level, g.def)) {
                return;
            }
            g.tegels = scan(level, g.def);
            g.spots.clear();
            for (GsVissen.PlekSoort s : g.def.spots()) {
                g.spots.add(new Spot(s));
            }
        }
        if (g.tegels.isEmpty()) {
            return;
        }
        RandomSource r = level.getRandom();
        for (Spot s : g.spots) {
            if (s.tile == null || nu >= s.verhuisOp) {
                BlockPos nieuw = vrijeTegel(g, s, r);
                if (nieuw != null) {
                    s.tile = nieuw;
                    if (s.entity != null && !s.entity.isRemoved()) {
                        s.entity.zetOp(nieuw);
                    }
                }
                s.verhuisOp = nu + VERHUIS_MIN + r.nextInt(VERHUIS_MAX - VERHUIS_MIN + 1);
            }
            if (s.tile != null && (s.entity == null || s.entity.isRemoved()) && level.isLoaded(s.tile)) {
                GsVisplek e = GsBosItems.VISPLEK.get().create(level, net.minecraft.world.entity.EntitySpawnReason.LOAD);
                if (e != null) {
                    e.zetSoort(s.soort);
                    e.zetOp(s.tile);
                    level.addFreshEntity(e);
                    s.entity = e;
                }
            }
        }
    }

    private static boolean geladen(ServerLevel level, GroepDef d) {
        return level.isLoaded(new BlockPos(d.x0(), 64, d.z0())) && level.isLoaded(new BlockPos(d.x1(), 64, d.z1()));
    }

    /** A random tile of the group no other spot stands on (or next to), or null. */
    @Nullable
    private static BlockPos vrijeTegel(Groep g, Spot zelf, RandomSource r) {
        List<BlockPos> vrij = new ArrayList<>();
        for (BlockPos t : g.tegels) {
            boolean bezet = false;
            for (Spot s : g.spots) {
                if (s != zelf && s.tile != null && GsPad.afstand(s.tile, t) <= 1) {
                    bezet = true;
                    break;
                }
            }
            if (!bezet && !t.equals(zelf.tile)) {
                vrij.add(t);
            }
        }
        return vrij.isEmpty() ? zelf.tile : vrij.get(r.nextInt(vrij.size()));
    }

    /**
     * The fishing tiles in a box: the air block above a water surface (open sky, so not under the bridge) with, straight beside it, a
     * standable bank tile at the same height or one higher.
     */
    public static List<BlockPos> scan(ServerLevel level, GroepDef d) {
        return scan(level, d, 54, 70);
    }

    /** {@link #scan(ServerLevel, GroepDef)} over the heights {@code yLaag..yHoog} (water surface). */
    public static List<BlockPos> scan(ServerLevel level, GroepDef d, int yLaag, int yHoog) {
        List<BlockPos> uit = new ArrayList<>();
        for (int x = d.x0(); x <= d.x1(); x++) {
            for (int z = d.z0(); z <= d.z1(); z++) {
                for (int y = yHoog; y >= yLaag; y--) {
                    BlockPos w = new BlockPos(x, y, z);
                    if (!level.getFluidState(w).is(Fluids.WATER) || !level.getBlockState(w.above()).isAir()) {
                        continue;
                    }
                    BlockPos tile = w.above();
                    if (level.canSeeSky(tile) && heeftOever(level, tile)) {
                        uit.add(tile);
                    }
                    break;
                }
            }
        }
        return uit;
    }

    private static boolean heeftOever(ServerLevel level, BlockPos tile) {
        for (Direction dir : Direction.Plane.HORIZONTAL) {
            BlockPos n = tile.relative(dir);
            if (!level.getFluidState(n.below()).isEmpty() && level.getBlockState(n).isAir()) {
                continue;   // (more water)
            }
            BlockPos g = GsPad.grond(level, n.getX(), tile.getY(), n.getZ());
            if (g != null && g.getY() >= tile.getY() && g.getY() <= tile.getY() + 1 && GsPad.naast(g, tile)) {
                return true;
            }
        }
        return false;
    }

    private static void zorgFornuis(ServerLevel level, Fornuis f) {
        if (!level.isLoaded(f.pos())) {
            return;
        }
        BlockState s = level.getBlockState(f.pos());
        if (s.is(Blocks.SMOKER)) {
            return;
        }
        if (s.isAir() || s.canBeReplaced()) {
            level.setBlock(f.pos(), Blocks.SMOKER.defaultBlockState().setValue(FurnaceBlock.FACING, f.kant()).setValue(FurnaceBlock.LIT, true),
                    Block.UPDATE_ALL);
        }
    }

    /** For {@code /guhs guhscape bos info} and the report: the groups, their tiles and spots. */
    public static List<String> info() {
        List<String> l = new ArrayList<>();
        for (Groep g : GROEPEN.values()) {
            StringBuilder b = new StringBuilder(g.def.naam()).append(": ").append(g.tegels == null ? "nog niet gescand" : g.tegels.size() + " tegels");
            for (Spot s : g.spots) {
                b.append(" | ").append(s.soort.id).append(" @ ").append(s.tile == null ? "-" : s.tile.toShortString());
            }
            l.add(b.toString());
        }
        return l;
    }

    /** Forget the scans (after a rebuild of the town or test area); the spots come back on the next tick. */
    public static void vergeet() {
        for (Groep g : GROEPEN.values()) {
            for (Spot s : g.spots) {
                if (s.entity != null) {
                    s.entity.discard();
                }
            }
            g.tegels = null;
            g.spots.clear();
        }
        gedefinieerd = false;
    }

    /**
     * Dev ({@code /guhs guhscape bos tp <plek>}): a standable tile at a place of skills-bos: a spot group (on the bank beside one of
     * its tiles), {@code fornuis_stad} / {@code fornuis_test} (in front of the oven), or a hunting field (its middle). Null = unknown.
     */
    @Nullable
    public static BlockPos tpDoel(ServerLevel level, String naam) {
        definieer();
        Groep g = GROEPEN.get(naam);
        if (g != null) {
            List<BlockPos> tegels = new ArrayList<>();
            for (Spot s : g.spots) {
                if (s.tile != null) {
                    tegels.add(s.tile);   // (beside a spot that is there now, so "vis" needs no walk across the river)
                }
            }
            tegels.addAll(g.tegels != null ? g.tegels : scan(level, g.def));
            for (BlockPos t : tegels) {
                for (Direction dir : Direction.Plane.HORIZONTAL) {
                    BlockPos n = GsPad.grond(level, t.getX() + dir.getStepX(), t.getY(), t.getZ() + dir.getStepZ());
                    if (n != null && GsPad.naast(n, t)) {
                        return n;
                    }
                }
            }
            return null;
        }
        for (Fornuis f : FORNUIZEN) {
            if (naam.equals(f.stad() ? "fornuis_stad" : "fornuis_test")) {
                BlockPos voor = f.pos().relative(f.kant());
                return GsPad.grond(level, voor.getX(), voor.getY(), voor.getZ());
            }
        }
        for (GsJagen.Jaagveld v : GsJagen.VELDEN) {
            if (v.naam().equals(naam)) {
                var m = v.doos().getCenter();
                return GsPad.grond(level, (int) Math.floor(m.x), 64, (int) Math.floor(m.z));
            }
        }
        return null;
    }

    /** The spot entity of a group's n-th spot (tests), or null. */
    @Nullable
    static GsVisplek spot(String groep, int n) {
        Groep g = GROEPEN.get(groep);
        return g == null || n >= g.spots.size() ? null : g.spots.get(n).entity;
    }
}
