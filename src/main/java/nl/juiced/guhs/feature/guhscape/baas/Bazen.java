package nl.juiced.guhs.feature.guhscape.baas;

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
 * The bosses of golf 4 at run time, one {@link Bazen} per boss: its practice arena (until the real places come from
 * {@code plekken.csv}: then {@link #PLEKKEN} goes), who is in it, the boss (put back asleep when missing, 20 ticks after a kill), the
 * boss counter, fainting (back at the arena's entrance, nothing lost) and the loot (gevechtsdata.json). Driven once per game tick
 * right after {@code GsTick} ({@link #serverTick}).
 * <p>
 * In and out: {@code /guhs guhscape baas <id>} / {@code baas uit} (creative / operators).
 */
public final class Bazen {
    /** One boss: its entity type, the room (half width, length, blocked tiles) and the loot (the first ones with kans 1: always). */
    public record Soort(String id, Supplier<? extends EntityType<? extends GsBaas>> type, int halfB, int lengte, List<int[]> obstakels, List<Loot> loot) {
    }

    private static List<int[]> rij(int x0, int x1, int z) {
        List<int[]> l = new ArrayList<>();
        for (int x = x0; x <= x1; x++) {
            l.add(new int[] {x, z});
        }
        return l;
    }

    private static List<int[]> samen(List<int[]>... ls) {
        List<int[]> l = new ArrayList<>();
        for (List<int[]> x : ls) {
            l.addAll(x);
        }
        return l;
    }

    public static final Map<String, Soort> SOORTEN = new LinkedHashMap<>();

    static {
        SOORTEN.put("takkenkroon", new Soort("takkenkroon", BaasFeature.TAKKENKROON, 6, 13,
                List.of(new int[] {-6, 6}, new int[] {6, 6}, new int[] {-6, 18}, new int[] {6, 18}, new int[] {-6, 7}, new int[] {6, 17}),
                List.of(new Loot("guhs:gs_grote_botten", "minecraft:bone", 1, 1, 1), new Loot("guhs:gs_kei", "minecraft:cobblestone", 3, 8, 4),
                        new Loot("guhs:gs_reuzenknots", "", 1, 1, 120), new Loot("guhs:gs_takkenkroontje", "", 1, 1, 400),
                        new Loot("guhs:gs_vogeltje", "", 1, 1, 2000))));
        // De Stierenwei: two nooks of troughs (4 deep) at the sides: there he cannot reach you
        SOORTEN.put("spierbal", new Soort("spierbal", BaasFeature.SPIERBAL, 8, 17,
                samen(rij(-8, -5, 11), rij(-8, -5, 13), rij(5, 8, 16), rij(5, 8, 18)),
                List.of(new Loot("guhs:gs_rauwe_biefstuk", "minecraft:beef", 1, 2, 1), new Loot("guhs:gs_emmer_melk", "minecraft:milk_bucket", 1, 1, 2),
                        new Loot("guhs:gs_zweetbandje", "", 1, 1, 64), new Loot("guhs:gs_kampioensriem", "", 1, 1, 400))));
        SOORTEN.put("mosmoeke", new Soort("mosmoeke", BaasFeature.MOSMOEKE, 7, 15,
                List.of(new int[] {-5, 8}, new int[] {5, 8}, new int[] {-5, 18}, new int[] {5, 18}),
                List.of(new Loot("zaadjes", "minecraft:wheat_seeds", 2, 5, 1), new Loot("guhs:gs_mosbol", "minecraft:moss_block", 2, 4, 3),
                        new Loot("guhs:gs_schorsstafknop", "", 1, 1, 120), new Loot("guhs:gs_bloemenkransje", "", 1, 1, 400))));
        SOORTEN.put("baron_bloedworst", new Soort("baron_bloedworst", BaasFeature.BARON_BLOEDWORST, 4, 11,
                List.of(new int[] {-3, 8}, new int[] {3, 8}, new int[] {-3, 13}, new int[] {3, 13}),
                List.of(new Loot("guhs:gs_bloedworst", "minecraft:cooked_beef", 1, 2, 1), new Loot("guhs:gs_knoflookteen", "", 1, 3, 4),
                        new Loot("guhs:gs_vampiercape", "", 1, 1, 50))));
    }

    /** The practice arenas: far away in guhs:guhscape, one per boss (all positions in one list). */
    public static final Map<String, BlockPos> PLEKKEN = Map.of(
            "takkenkroon", new BlockPos(-26000, 64, 24000),
            "spierbal", new BlockPos(-26200, 64, 24000),
            "mosmoeke", new BlockPos(-26400, 64, 24000),
            "baron_bloedworst", new BlockPos(-26600, 64, 24000));
    /** The mixed seeds of Mosmoeke (skills-dorp's ids). */
    static final String[] ZAADJES = {"guhs:gs_zaad_aardappel", "guhs:gs_zaad_ui", "guhs:gs_zaad_kool", "guhs:gs_zaad_goudsbloem", "guhs:gs_zaad_bermkruid",
            "guhs:gs_zaad_knabbelblad"};
    /** A unique this rare (1 in this many or rarer) is told to everybody. */
    static final int MELD_VANAF = 50;

    public static final Map<String, Bazen> ECHT = new LinkedHashMap<>();

    public static BaasArena arena(String id, BlockPos o) {
        Soort s = SOORTEN.get(id);
        return new BaasArena(id, o, s.halfB(), s.lengte(), s.obstakels());
    }

    static {
        for (String id : SOORTEN.keySet()) {
            ECHT.put(id, new Bazen(SOORTEN.get(id), arena(id, PLEKKEN.get(id)), false));
        }
    }

    /**
     * Golf 4 samenvoeg: the bosses at their {@code plekken.csv} place in the world ({@code baas,<id>,x,y,z,x1;z1;x2;z2}), the
     * rectangle as their room ({@link WereldVak}). Made when the world package is there; the lader leaves these ids to us
     * ({@code GsPlekkenWereld.ZELF}). Fainting there is the ordinary Guhscape faint (no practice).
     */
    public static final List<Bazen> WERELD = new java.util.concurrent.CopyOnWriteArrayList<>();
    private static Object wereldVan;

    /** The world bosses of the current package (rebuilt when the package changes). */
    public static List<Bazen> wereld() {
        List<nl.juiced.guhs.feature.guhscape.wereld.lader.GsPlek> l = nl.juiced.guhs.feature.guhscape.wereld.lader.GsPlekken.van("baas");
        if (l != wereldVan) {
            wereldVan = l;
            List<Bazen> nieuw = new ArrayList<>();
            for (var pl : l) {
                Soort s = SOORTEN.get(pl.id());
                if (s != null) {
                    nieuw.add(new Bazen(s, BaasArena.wereld(s.id(), new WereldVak(pl)), false));
                    nl.juiced.guhs.feature.guhscape.wereld.lader.GsPlekkenWereld.ZELF.add(pl.id());
                }
            }
            for (Bazen b : WERELD) {
                if (b.baas != null) {
                    b.baas.discard();
                }
            }
            WERELD.clear();
            WERELD.addAll(nieuw);
        }
        return WERELD;
    }

    /** The world boss of this id whose place this guh is at (or nearest to), else null. */
    @Nullable
    public static Bazen wereldBij(String id, BlockPos p) {
        Bazen best = null;
        for (Bazen b : wereld()) {
            if (b.soort.id().equals(id) && (best == null || b.arena.midden().distSqr(p) < best.arena.midden().distSqr(p))) {
                best = b;
            }
        }
        return best;
    }

    public final Soort soort;
    public final BaasArena arena;
    /** A game test's arena: spawns without waiting for entity ticking. */
    final boolean proef;
    @Nullable
    public GsBaas baas;
    long baasTerug;
    private final Set<UUID> tellerAan = new HashSet<>();

    /** Where every guh came from (for "uit"). */
    private static final Map<UUID, BlockPos> VANDAAN = new HashMap<>();
    private static long laatste = Long.MIN_VALUE;

    public Bazen(Soort soort, BaasArena arena, boolean proef) {
        this.soort = soort;
        this.arena = arena;
        this.proef = proef;
    }

    // =====================================================================================================================
    // in and out
    // =====================================================================================================================

    @Nullable
    public static Bazen waar(BlockPos p) {
        for (Bazen b : ECHT.values()) {
            if (b.arena.inArena(p)) {
                return b;
            }
        }
        return null;
    }

    /** {@code /guhs guhscape baas <id>}: to the arena's entrance (logging into Guhscape first; building it on first use). */
    public static boolean in(ServerPlayer p, String id) {
        Bazen b = ECHT.get(id);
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
        GsBericht.stuur(p, "gui.guhs.guhscape.baas." + id + ".welkom");
        level.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.CHAIN_PLACE, SoundSource.PLAYERS, 0.8f, 0.7f);
        return true;
    }

    /** The things the mechanic needs, in a practice arena (only when missing): a pruning shear; garlic, a stake and a hammer. */
    static void oefenspullen(ServerPlayer p, String id) {
        if ("mosmoeke".equals(id) && !Stekje.kanSnoeien(p)) {
            geef(p, "guhs:gs_snoeischaar", 1);
        }
        if ("baron_bloedworst".equals(id)) {
            if (aantal(p, "guhs:gs_knoflookteen") == 0) {
                geef(p, "guhs:gs_knoflookteen", 2);
            }
            if (aantal(p, "guhs:gs_houten_staak") == 0) {
                geef(p, "guhs:gs_houten_staak", 1);
            }
            if (aantal(p, "guhs:gs_hamer") == 0) {
                geef(p, "guhs:gs_hamer", 1);
            }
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

    /** {@code baas uit}: back to where you came from (else Knabbelstede). */
    public static boolean uit(ServerPlayer p) {
        ServerLevel level = GsKern.level(p.level().getServer());
        if (level == null || !GsKern.isInGuhscape(p)) {
            return false;
        }
        BlockPos t = VANDAAN.remove(p.getUUID());
        if (t == null || !GsPad.staanbaar(level, t)) {
            t = nl.juiced.guhs.feature.guhscape.stad.GsStad.respawn(level);
        }
        GsKern.zetOp(p, t);
        BaasPayloads.stuur(p, BaasPayloads.Teller.UIT);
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
        BaasData d = BaasData.van(level);
        if (d.gebouwd.getOrDefault(soort.id(), 0) < BaasBouw.VERSIE) {
            BaasBouw.bouw(level, arena);
            d.gebouwd.put(soort.id(), BaasBouw.VERSIE);
            d.setDirty();
        }
    }

    /** {@code GsSchade}'s faint hook: fainted in an arena = awake at its entrance with full Levenspunten, nothing lost. */
    public static boolean flauw(ServerPlayer p) {
        if (!GsKern.isInGuhscape(p)) {
            return false;
        }
        Bazen b = waar(GsTick.loper(p).tile);
        if (b == null) {
            return false;
        }
        GsKern.zetOp(p, b.arena.ingang());
        GsGevecht.heel(p);
        GsBericht.stuur(p, "gui.guhs.guhscape.baas.flauw");
        BaasPayloads.stuur(p, BaasPayloads.Teller.UIT);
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
        for (Bazen b : ECHT.values()) {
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
        for (Bazen b : wereld()) {   // (golf 4 samenvoeg: in the world the boss is there as soon as a guh is near enough to see it)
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
            GsBaas.Voorspel v = baas.teller(nu);
            BaasPayloads.Teller t = new BaasPayloads.Teller(baas.getId(), v == null ? -1 : v.ticks(), v == null ? "" : v.label(), v == null ? 0 : v.kleur(),
                    baas.hp, baas.max, baas.gsStats().gevechtsLevel(), baas.gsStats().naamSleutel(), baas.status());
            for (ServerPlayer p : inKamer) {
                BaasPayloads.stuur(p, t);
                nuAan.add(p.getUUID());
            }
        }
        for (UUID u : tellerAan) {
            ServerPlayer p = level.getServer().getPlayerList().getPlayer(u);
            if (p != null && !nuAan.contains(u)) {
                BaasPayloads.stuur(p, BaasPayloads.Teller.UIT);
            }
        }
        tellerAan.clear();
        tellerAan.addAll(nuAan);
    }

    @Nullable
    public GsBaas maakBaas(ServerLevel level) {
        GsBaas b = soort.type().get().create(level, EntitySpawnReason.EVENT);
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

    private void dood(ServerLevel level, GsBaas b, @Nullable UUID wie) {
        baasTerug = b.nuTick + 20;
        Vec3 plek = GsBeweging.stand(level, b.tile);
        RandomSource r = b.getRandom();
        ServerPlayer eigenaar = wie == null ? null : level.getServer().getPlayerList().getPlayer(wie);
        for (Loot l : soort.loot()) {
            if (l.kans() > 1 && r.nextInt(l.kans()) != 0) {
                continue;
            }
            int n = l.min() + (l.max() > l.min() ? r.nextInt(l.max() - l.min() + 1) : 0);
            String id = "zaadjes".equals(l.itemId()) ? ZAADJES[r.nextInt(ZAADJES.length)] : l.itemId();
            Item it = item(id);
            if (it == null || it == Items.AIR) {
                it = l.reserve().isEmpty() ? null : item(l.reserve());
            }
            if (it == null || it == Items.AIR) {
                continue;
            }
            leg(level, plek, it, n);
            if (l.kans() >= MELD_VANAF && eigenaar != null) {
                Component c = Component.translatable("gui.guhs.guhscape.baas.uniek", eigenaar.getName(), new ItemStack(it).getHoverName()).withStyle(ChatFormatting.GOLD);
                for (ServerPlayer p : level.players()) {
                    GsBericht.stuur(p, c, GsBericht.OPENBAAR);
                }
            }
        }
        BaasData d = BaasData.van(level);
        Component naam = Component.translatable(b.gsStats().naamSleutel());
        for (ServerPlayer p : level.players()) {
            if (arena.inArena(GsTick.loper(p).tile)) {
                int n = d.telKill(soort.id(), p.getUUID());
                GsBericht.stuur(p, Component.translatable("gui.guhs.guhscape.baas.kc", naam, n), GsBericht.LEVEL);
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
