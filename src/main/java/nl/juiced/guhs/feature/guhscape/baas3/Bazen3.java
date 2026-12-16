package nl.juiced.guhs.feature.guhscape.baas3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;

import javax.annotation.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.guhscape.baas.WereldVak;
import nl.juiced.guhs.feature.guhscape.bericht.GsBericht;
import nl.juiced.guhs.feature.guhscape.inv.GsInventaris;
import nl.juiced.guhs.feature.guhscape.kern.GsBeweging;
import nl.juiced.guhs.feature.guhscape.kern.GsKern;
import nl.juiced.guhs.feature.guhscape.kern.GsPad;
import nl.juiced.guhs.feature.guhscape.kern.GsTick;
import nl.juiced.guhs.feature.guhscape.mob.GsGevecht;
import nl.juiced.guhs.feature.guhscape.mob.GsKippen;
import nl.juiced.guhs.feature.guhscape.mob.GsMonsterSoort.Loot;

/**
 * The bosses of golf 4, pakket baas3 (agent bazenC: Mijnworm, Roetsnoet, Prutsel), at run time, one {@link Bazen3} per boss: its practice arena (until the real places come from
 * {@code plekken.csv}: then {@link #PLEKKEN} goes), who is in it, the boss (put back asleep when missing, 20 ticks after a kill), the
 * boss counter, fainting (back at the arena's entrance, nothing lost) and the loot (gevechtsdata.json). Driven once per game tick
 * right after {@code GsTick} ({@link #serverTick}).
 * <p>
 * In and out: {@code /guhs guhscape baas <id>} / {@code baas uit} (creative / operators).
 */
public final class Bazen3 {
    /** One boss: its entity type, the room (half width, length, blocked tiles) and the loot (the first ones with kans 1: always). */
    public record Soort(String id, Supplier<? extends EntityType<? extends GsBaas3>> type, int halfB, int lengte, List<int[]> obstakels, List<Loot> loot) {
    }

    public static final Map<String, Soort> SOORTEN = new LinkedHashMap<>();

    static {
        // De wormkamer: a mine cave, four props in the corners (out of his way: he never walks)
        SOORTEN.put("mijnworm", new Soort("mijnworm", Baas3Feature.MIJNWORM, 8, 18,
                List.of(new int[] {-8, 6}, new int[] {8, 6}, new int[] {-8, 23}, new int[] {8, 23}),
                List.of(new Loot("guhs:gs_grote_botten", "minecraft:bone", 1, 1, 1), new Loot("guhs:gs_erts_goud", "minecraft:raw_gold", 3, 8, 2),
                        new Loot("guhs:gs_gloeisteen", "", 1, 1, 8), new Loot("guhs:gs_mijnhelm", "", 1, 1, 200),
                        new Loot("guhs:gs_wormpje", "", 1, 1, 2500))));
        // Het uitgebrande eilandje: black rock, four burnt stumps
        SOORTEN.put("roetsnoet", new Soort("roetsnoet", Baas3Feature.ROETSNOET, 8, 18,
                List.of(new int[] {-7, 8}, new int[] {7, 8}, new int[] {-7, 21}, new int[] {7, 21}),
                List.of(new Loot("guhs:gs_drakenbotten", "guhs:gs_grote_botten", 1, 1, 1), new Loot("guhs:gs_geblakerde_schub", "", 1, 1, 1))));
        // De steencirkel: standing stones in a ring
        SOORTEN.put("prutsel", new Soort("prutsel", Baas3Feature.PRUTSEL, 6, 13,
                List.of(new int[] {-5, 7}, new int[] {5, 7}, new int[] {-6, 12}, new int[] {6, 12}, new int[] {-5, 17}, new int[] {5, 17},
                        new int[] {0, 18}),
                List.of(new Loot("guhs:gs_prutsels_hoorntje", "", 1, 1, 1))));
    }

    /** The ids of {@code plekken.csv} ({@code baas,<id>}) per boss: its own id plus the model/variant form. */
    public static final Map<String, String> PLEK_IDS = Map.of("mijnworm", "mijnworm", "draak/roetsnoet", "roetsnoet", "roetsnoet", "roetsnoet",
            "demon/prutsel", "prutsel", "prutsel", "prutsel");

    /** The practice arenas: far away in guhs:guhscape, one per boss (all positions in one list; bazenA uses x -26000 .. -26600). */
    public static final Map<String, BlockPos> PLEKKEN = Map.of(
            "mijnworm", new BlockPos(-26800, 64, 24000),
            "roetsnoet", new BlockPos(-27000, 64, 24000),
            "prutsel", new BlockPos(-27200, 64, 24000));
    /** A unique this rare (1 in this many or rarer) is told to everybody. */
    static final int MELD_VANAF = 50;

    public static final Map<String, Bazen3> ECHT = new LinkedHashMap<>();

    public static Baas3Arena arena(String id, BlockPos o) {
        Soort s = SOORTEN.get(id);
        return new Baas3Arena(id, o, s.halfB(), s.lengte(), s.obstakels());
    }

    static {
        for (String id : SOORTEN.keySet()) {
            ECHT.put(id, new Bazen3(SOORTEN.get(id), arena(id, PLEKKEN.get(id)), false));
        }
    }

    /**
     * Golf 4 samenvoeg: the bosses at their {@code plekken.csv} place in the world ({@code baas,<id>,x,y,z,x1;z1;x2;z2}; the csv ids
     * of {@link #PLEK_IDS}), the rectangle as their room ({@link WereldVak}). Made when the world package is there; the lader leaves
     * these ids to us ({@code GsPlekkenWereld.ZELF}). Fainting there is the ordinary Guhscape faint (no practice).
     */
    public static final List<Bazen3> WERELD = new java.util.concurrent.CopyOnWriteArrayList<>();
    private static Object wereldVan;

    /** The world bosses of the current package (rebuilt when the package changes). */
    public static List<Bazen3> wereld() {
        List<nl.juiced.guhs.feature.guhscape.wereld.lader.GsPlek> l = nl.juiced.guhs.feature.guhscape.wereld.lader.GsPlekken.van("baas");
        if (l != wereldVan) {
            wereldVan = l;
            List<Bazen3> nieuw = new ArrayList<>();
            for (var pl : l) {
                String id = PLEK_IDS.get(pl.id());
                Soort s = id == null ? null : SOORTEN.get(id);
                if (s != null) {
                    nieuw.add(new Bazen3(s, Baas3Arena.wereld(s.id(), new WereldVak(pl)), false));
                    nl.juiced.guhs.feature.guhscape.wereld.lader.GsPlekkenWereld.ZELF.add(pl.id());
                }
            }
            for (Bazen3 b : WERELD) {
                if (b.baas != null) {
                    b.baas.discard();
                }
            }
            WERELD.clear();
            WERELD.addAll(nieuw);
        }
        return WERELD;
    }

    /** The world boss of this id nearest to this tile, else null. */
    @Nullable
    public static Bazen3 wereldBij(String id, BlockPos p) {
        Bazen3 best = null;
        for (Bazen3 b : wereld()) {
            if (b.soort.id().equals(id) && (best == null || b.arena.midden().distSqr(p) < best.arena.midden().distSqr(p))) {
                best = b;
            }
        }
        return best;
    }

    public final Soort soort;
    public final Baas3Arena arena;
    /** A game test's arena: spawns without waiting for entity ticking. */
    final boolean proef;
    @Nullable
    public GsBaas3 baas;
    long baasTerug;
    private final Set<UUID> tellerAan = new HashSet<>();

    /** Where every guh came from (for "uit"). */
    private static final Map<UUID, BlockPos> VANDAAN = new HashMap<>();
    private static long laatste = Long.MIN_VALUE;

    public Bazen3(Soort soort, Baas3Arena arena, boolean proef) {
        this.soort = soort;
        this.arena = arena;
        this.proef = proef;
    }

    // =====================================================================================================================
    // in and out
    // =====================================================================================================================

    @Nullable
    public static Bazen3 waar(BlockPos p) {
        for (Bazen3 b : ECHT.values()) {
            if (b.arena.inArena(p)) {
                return b;
            }
        }
        return null;
    }

    /** {@code /guhs guhscape baas <id>}: to the arena's entrance (logging into Guhscape first; building it on first use). */
    public static boolean in(ServerPlayer p, String id) {
        Bazen3 b = ECHT.get(id);
        if (b == null || !GsKern.isInGuhscape(p) && !GsKern.inloggen(p)) {
            return false;
        }
        ServerLevel level = GsKern.level(p.level().getServer());
        if (level == null) {
            return false;
        }
        b.zorg(level);
        BlockPos hier = GsTick.loper(p).tile;
        if (waar(hier) == null) {
            VANDAAN.put(p.getUUID(), hier);
        }
        GsKern.zetOp(p, b.arena.ingang());
        oefenspullen(p, id);
        GsBericht.stuur(p, "gui.guhs.guhscape.baas3." + id + ".welkom");
        level.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.CHAIN_PLACE, SoundSource.PLAYERS, 0.8f, 0.7f);
        return true;
    }

    /** The things the mechanic needs, in a practice arena (only when missing): Prutsel's silver sword. */
    static void oefenspullen(ServerPlayer p, String id) {
        if ("prutsel".equals(id) && aantal(p, Prutsel.ZWAARD) == 0 && !Prutsel.zilverInHand(p)) {
            geef(p, Prutsel.ZWAARD, 1);
        }
    }

    static int aantal(ServerPlayer p, String id) {
        Item it = item(id);
        return it == null || it == Items.AIR ? 0 : GsInventaris.aantal(p, it);
    }

    /** Into the bag; when it is full the guh is told what did not fit (golf 4 samenvoeg: no silent nothing). */
    static void geef(ServerPlayer p, String id, int n) {
        Item it = item(id);
        if (it != null && it != Items.AIR) {
            int mis = 0;
            for (int i = 0; i < n; i++) {
                if (!GsInventaris.voegToe(p, new ItemStack(it))) {
                    mis++;
                }
            }
            if (mis > 0) {
                GsBericht.stuur(p, Component.translatable("gui.guhs.guhscape.baas.oefen_tas_vol", new ItemStack(it).getHoverName(), mis), GsBericht.LET_OP);
            }
        }
    }

    /**
     * {@code baas uit}: back to where you came from (else Knabbelstede). False (nothing done) when the guh is in none of these arenas
     * and did not come through them: then the command hands over to another agent's {@code baas uit}.
     */
    public static boolean uit(ServerPlayer p) {
        ServerLevel level = GsKern.level(p.level().getServer());
        if (level == null || !GsKern.isInGuhscape(p) || !VANDAAN.containsKey(p.getUUID()) && waar(GsTick.loper(p).tile) == null) {
            return false;
        }
        BlockPos t = VANDAAN.remove(p.getUUID());
        if (t == null || !GsPad.staanbaar(level, t)) {
            t = nl.juiced.guhs.feature.guhscape.stad.GsStad.respawn(level);
        }
        GsKern.zetOp(p, t);
        Baas3Payloads.stuur(p, Baas3Payloads.Teller.UIT);
        return true;
    }

    /** The test command "kamer": just inside the opening of the room. */
    public static boolean naarKamer(ServerPlayer p, String id) {
        if (!in(p, id)) {
            return false;
        }
        GsKern.zetOp(p, ECHT.get(id).arena.poort());
        return true;
    }

    /** Built (again) when its version is behind. */
    public void zorg(ServerLevel level) {
        Baas3Data d = Baas3Data.van(level);
        if (d.gebouwd.getOrDefault(soort.id(), 0) < Baas3Bouw.VERSIE) {
            Baas3Bouw.bouw(level, arena);
            d.gebouwd.put(soort.id(), Baas3Bouw.VERSIE);
            d.setDirty();
        }
    }

    /** {@code GsSchade}'s faint hook: fainted in an arena = awake at its entrance with full Levenspunten, nothing lost. */
    public static boolean flauw(ServerPlayer p) {
        if (!GsKern.isInGuhscape(p)) {
            return false;
        }
        Bazen3 b = waar(GsTick.loper(p).tile);
        if (b == null) {
            return false;
        }
        GsKern.zetOp(p, b.arena.ingang());
        GsGevecht.heel(p);
        GsBericht.stuur(p, "gui.guhs.guhscape.baas3.flauw");
        Baas3Payloads.stuur(p, Baas3Payloads.Teller.UIT);
        return true;
    }

    // =====================================================================================================================
    // the tick
    // =====================================================================================================================

    static void serverTick(MinecraftServer server) {
        long nu = GsTick.nu();
        if (nu == laatste) {
            return;
        }
        laatste = nu;
        ServerLevel level = GsKern.level(server);
        if (level == null) {
            return;
        }
        for (Bazen3 b : ECHT.values()) {
            List<ServerPlayer> binnen = new ArrayList<>();
            for (ServerPlayer p : level.players()) {
                if (GsKern.isInGuhscape(p) && b.arena.inArena(GsTick.loper(p).tile)) {
                    binnen.add(p);
                }
            }
            if (binnen.isEmpty() && b.baas == null && b.tellerAan.isEmpty()) {
                continue;
            }
            b.tick(level, binnen, nu);
        }
        for (Bazen3 b : wereld()) {   // (golf 4 samenvoeg: in the world the boss is there as soon as a guh is near enough to see it)
            List<ServerPlayer> binnen = b.arena.wereld().dichtbij(level);
            if (binnen.isEmpty() && b.baas == null && b.tellerAan.isEmpty()) {
                continue;
            }
            b.tick(level, binnen, nu);
        }
    }

    /** One game tick of this arena; {@code binnen}: the guhs anywhere in it. */
    public void tick(ServerLevel level, List<ServerPlayer> binnen, long nu) {
        if (baas != null && baas.isRemoved()) {
            baas = null;
        }
        if (baas == null && !binnen.isEmpty() && nu >= baasTerug && (proef || level.isPositionEntityTicking(arena.midden()))) {
            maakBaas(level);
        }
        List<ServerPlayer> inKamer = new ArrayList<>();
        for (ServerPlayer p : binnen) {
            if (arena.binnen(GsTick.loper(p).tile) && GsGevecht.hp(p) > 0) {
                inKamer.add(p);
            }
        }
        if (baas != null) {
            baas.spelTick(level, inKamer, nu);
        }
        Set<UUID> nuAan = new HashSet<>();
        if (baas != null && baas.wakker && !baas.dood) {
            GsBaas3.Voorspel v = baas.teller(nu);
            Baas3Payloads.Teller t = new Baas3Payloads.Teller(baas.getId(), v == null ? -1 : v.ticks(), v == null ? "" : v.label(), v == null ? 0 : v.kleur(),
                    baas.hp, baas.max, baas.gsStats().gevechtsLevel(), baas.gsStats().naamSleutel(), baas.status());
            for (ServerPlayer p : inKamer) {
                Baas3Payloads.stuur(p, t);
                nuAan.add(p.getUUID());
            }
        }
        for (UUID u : tellerAan) {
            ServerPlayer p = level.getServer().getPlayerList().getPlayer(u);
            if (p != null && !nuAan.contains(u)) {
                Baas3Payloads.stuur(p, Baas3Payloads.Teller.UIT);
            }
        }
        tellerAan.clear();
        tellerAan.addAll(nuAan);
    }

    @Nullable
    public GsBaas3 maakBaas(ServerLevel level) {
        GsBaas3 b = soort.type().get().create(level, EntitySpawnReason.EVENT);
        if (b == null) {
            return null;
        }
        if (arena.wereld() != null) {
            arena.wereld().meet(level);   // (golf 4 samenvoeg: the floor of the world's room, read now)
        }
        b.plaats(arena);
        b.reset(level);
        b.naDood = (bb, wie) -> dood(level, bb, wie);
        level.addFreshEntity(b);
        baas = b;
        return b;
    }

    // =====================================================================================================================
    // the loot (gevechtsdata.json)
    // =====================================================================================================================

    private void dood(ServerLevel level, GsBaas3 b, @Nullable UUID wie) {
        baasTerug = b.nuTick + 20;
        Vec3 plek = GsBeweging.stand(level, b.tile);
        RandomSource r = b.getRandom();
        ServerPlayer eigenaar = wie == null ? null : level.getServer().getPlayerList().getPlayer(wie);
        for (Loot l : soort.loot()) {
            if (l.kans() > 1 && r.nextInt(l.kans()) != 0) {
                continue;
            }
            int n = l.min() + (l.max() > l.min() ? r.nextInt(l.max() - l.min() + 1) : 0);
            Item it = item(l.itemId());
            if (it == null || it == Items.AIR) {
                it = l.reserve().isEmpty() ? null : item(l.reserve());
            }
            if (it == null || it == Items.AIR) {
                continue;
            }
            leg(level, plek, it, n);
            if (l.kans() >= MELD_VANAF && eigenaar != null) {
                Component c = Component.translatable("gui.guhs.guhscape.baas3.uniek", eigenaar.getName(), new ItemStack(it).getHoverName()).withStyle(ChatFormatting.GOLD);
                for (ServerPlayer p : level.players()) {
                    GsBericht.stuur(p, c, GsBericht.OPENBAAR);
                }
            }
        }
        Baas3Data d = Baas3Data.van(level);
        Component naam = Component.translatable(b.gsStats().naamSleutel());
        for (ServerPlayer p : level.players()) {
            if (arena.inArena(GsTick.loper(p).tile)) {
                int n = d.telKill(soort.id(), p.getUUID());
                GsBericht.stuur(p, Component.translatable("gui.guhs.guhscape.baas3.kc", naam, n), GsBericht.LEVEL);
            }
        }
    }

    private static void leg(ServerLevel level, Vec3 plek, Item it, int n) {
        int max = new ItemStack(it).getMaxStackSize();
        while (n > 0) {
            int nu = Math.min(n, max);
            GsKippen.leg(level, plek, new ItemStack(it, nu));
            n -= nu;
        }
    }

    @Nullable
    static Item item(String id) {
        Identifier i = Identifier.tryParse(id);
        return i == null ? null : BuiltInRegistries.ITEM.getOptional(i).orElse(null);
    }
}
