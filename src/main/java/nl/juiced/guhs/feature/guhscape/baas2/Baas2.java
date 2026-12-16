package nl.juiced.guhs.feature.guhscape.baas2;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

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
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.guhscape.actie.GsActie;
import nl.juiced.guhs.feature.guhscape.bericht.GsBericht;
import nl.juiced.guhs.feature.guhscape.gevecht.GsAanvalType;
import nl.juiced.guhs.feature.guhscape.gevecht.GsSchade;
import nl.juiced.guhs.feature.guhscape.kern.GsBeweging;
import nl.juiced.guhs.feature.guhscape.kern.GsKern;
import nl.juiced.guhs.feature.guhscape.kern.GsPad;
import nl.juiced.guhs.feature.guhscape.kern.GsSpelerData;
import nl.juiced.guhs.feature.guhscape.kern.GsTick;
import nl.juiced.guhs.feature.guhscape.mob.GsGevecht;
import nl.juiced.guhs.feature.guhscape.mob.GsKippen;
import nl.juiced.guhs.feature.guhscape.mob.GsMonsterBrein;

/**
 * The practice arenas of the golf-4 bosses of bazenB at run time: who is in which arena, the boss (put back when missing, 20 ticks
 * after a kill; the dragon just falls asleep again), the ordinary dutkrabs of the beach cove (the monster framework, ticked here), the
 * boss bar and counter for the guhs in a fight, fainting (back at the arena's entrance with full Levenspunten, nothing lost), "Aanporren"
 * and the loot (gevechtsdata.json). Driven once per game tick right after {@code GsTick} ({@link #serverTick}).
 * <p>
 * In and out with {@code /guhs guhscape baas <id>} / {@code baas uit} (creative / operators); see {@link Baas2Commando}.
 */
public final class Baas2 {
    public static final String MOL = "reuzenmol", ZEEVADS = "zeevads", DUTKRAB = "reuzendutkrab", HATSJOERAK = "hatsjoerak";
    public static final List<String> IDS = List.of(MOL, ZEEVADS, DUTKRAB, HATSJOERAK);
    /** The real arenas in guhs:guhscape (from {@link Baas2Arena#PLEKKEN}). */
    public static final Map<String, Baas2Arena> ECHT = new LinkedHashMap<>();

    static {
        for (Baas2Arena.Plek p : Baas2Arena.PLEKKEN) {
            ECHT.put(p.id(), new Baas2Arena(p.id(), p.o(), false));
        }
    }

    /**
     * Golf 4 samenvoeg: the bosses at their {@code plekken.csv} place in the world, the rectangle as their fight
     * ({@link Baas2Arena#wereld}). Made when the world package is there; the lader leaves these ids to us
     * ({@code GsPlekkenWereld.ZELF}). Fainting there is the ordinary Guhscape faint (no practice).
     */
    public static final List<Baas2Arena> WERELD = new java.util.concurrent.CopyOnWriteArrayList<>();
    private static Object wereldVan;

    /** The world arenas of the current package (rebuilt when the package changes). */
    public static List<Baas2Arena> wereld() {
        List<nl.juiced.guhs.feature.guhscape.wereld.lader.GsPlek> l = nl.juiced.guhs.feature.guhscape.wereld.lader.GsPlekken.van("baas");
        if (l != wereldVan) {
            wereldVan = l;
            List<Baas2Arena> nieuw = new ArrayList<>();
            for (var pl : l) {
                if (IDS.contains(pl.id())) {
                    nieuw.add(new Baas2Arena(pl.id(), new nl.juiced.guhs.feature.guhscape.baas.WereldVak(pl)));
                    nl.juiced.guhs.feature.guhscape.wereld.lader.GsPlekkenWereld.ZELF.add(pl.id());
                }
            }
            for (Baas2Arena a : WERELD) {
                if (a.baas != null) {
                    a.baas.discard();
                }
            }
            WERELD.clear();
            WERELD.addAll(nieuw);
        }
        return WERELD;
    }

    /** The world arena of this boss nearest to this tile, else null. */
    @Nullable
    public static Baas2Arena wereldBij(String id, BlockPos p) {
        Baas2Arena best = null;
        for (Baas2Arena a : wereld()) {
            if (a.id.equals(id) && (best == null || a.o.distSqr(p) < best.o.distSqr(p))) {
                best = a;
            }
        }
        return best;
    }

    /** Arenas made by {@link nl.juiced.guhs.feature.guhscape.wereld.lader.GsSpawnRegister} (plekken.csv), ticked like the practice ones. */
    public static final List<Baas2Arena> LOS = new java.util.concurrent.CopyOnWriteArrayList<>();
    /** Ordinary dutkrabs made by the register (their brains think here). */
    static final List<Dutkrab> LOSSE_KRABJES = new java.util.concurrent.CopyOnWriteArrayList<>();

    /** Where every guh came from (for "uit"). */
    private static final Map<UUID, BlockPos> VANDAAN = new HashMap<>();
    private static final Set<UUID> TELLER_AAN = new HashSet<>();
    private static long laatste = Long.MIN_VALUE;

    private Baas2() {
    }

    // =====================================================================================================================
    // in and out
    // =====================================================================================================================

    /** To the entrance of this boss's arena (logging into Guhscape first when needed; building it on first use). */
    public static boolean in(ServerPlayer p, String id) {
        Baas2Arena a = ECHT.get(id);
        if (a == null || !GsKern.isInGuhscape(p) && !GsKern.inloggen(p)) {
            return false;
        }
        ServerLevel level = GsKern.level(p.level().getServer());
        if (level == null) {
            return false;
        }
        zorg(level, a);
        BlockPos hier = GsTick.loper(p).tile;
        if (arenaVan(hier) == null) {
            VANDAAN.put(p.getUUID(), hier);
        }
        GsKern.zetOp(p, a.ingang());
        GsBericht.stuur(p, "gui.guhs.guhscape.baas2." + kort(id) + ".welkom");
        level.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.8f, 0.7f);
        return true;
    }

    /** Back to where you came from (else Knabbelstede). False: not in one of these arenas. */
    public static boolean uit(ServerPlayer p) {
        ServerLevel level = GsKern.level(p.level().getServer());
        if (level == null || !GsKern.isInGuhscape(p)) {
            return false;
        }
        BlockPos t = VANDAAN.remove(p.getUUID());
        if (t == null && arenaVan(GsTick.loper(p).tile) == null) {
            return false;
        }
        if (t == null || !GsPad.staanbaar(level, t)) {
            t = nl.juiced.guhs.feature.guhscape.stad.GsStad.respawn(level);
        }
        GsKern.zetOp(p, t);
        Baas2Payloads.stuur(p, Baas2Payloads.Teller.UIT);
        return true;
    }

    /** The short name in lang keys ({@code mol}, {@code zeevads}, {@code dutkrab}, {@code hatsjoerak}). */
    public static String kort(String id) {
        return switch (id) {
            case MOL -> "mol";
            case DUTKRAB -> "dutkrab";
            default -> id;
        };
    }

    @Nullable
    public static Baas2Arena arenaVan(BlockPos p) {
        for (Baas2Arena a : ECHT.values()) {
            if (a.inArena(p)) {
                return a;
            }
        }
        for (Baas2Arena a : LOS) {
            if (a.inArena(p)) {
                return a;
            }
        }
        return null;
    }

    /** Built (again) when its version is behind. */
    public static void zorg(ServerLevel level, Baas2Arena a) {
        Baas2Data d = Baas2Data.van(level);
        if (d.gebouwd.getOrDefault(a.id, 0) < Baas2Bouw.VERSIE) {
            Baas2Bouw.bouw(level, a);
            d.gebouwd.put(a.id, Baas2Bouw.VERSIE);
            d.setDirty();
        }
    }

    /** {@code GsSchade}'s faint hook: fainted in an arena = awake at its entrance with full Levenspunten, nothing lost. */
    public static boolean flauw(ServerPlayer p) {
        if (!GsKern.isInGuhscape(p)) {
            return false;
        }
        Baas2Arena a = arenaVan(GsTick.loper(p).tile);
        if (a == null) {
            return false;
        }
        GsKern.zetOp(p, a.ingang());
        GsGevecht.heel(p);
        GsBericht.stuur(p, "gui.guhs.guhscape.baas2.flauw");
        Baas2Payloads.stuur(p, Baas2Payloads.Teller.UIT);
        return true;
    }

    /** Test / AutoCheck only ({@code baas <id> taai}): these guhs never faint here; a hit that would floor them first fills them up. */
    public static final Set<UUID> TAAI = new HashSet<>();

    /** Every hit of these bosses on a guh goes through here ({@link GsSchade#opSpeler}, with the {@link #TAAI} test switch). */
    public static int raak(ServerPlayer p, @Nullable Entity bron, int schade, GsAanvalType type) {
        if (TAAI.contains(p.getUUID()) && schade >= GsGevecht.hp(p)) {
            GsSpelerData.van(p).hp = GsGevecht.maxHp(p);
            schade = Math.min(schade, GsGevecht.maxHp(p) - 1);   // (the fire bomb hits harder than a whole guh)
        }
        return GsSchade.opSpeler(p, bron, schade, type);
    }

    /** The kern's walk hook: frozen by Hatsjoerak's sneeze (only while on his island)? */
    public static boolean bevroren(ServerPlayer p) {
        for (Baas2Arena a : ECHT.values()) {
            if (a.baas instanceof Hatsjoerak h && h.bevroren(p) && a.binnen(GsTick.loper(p).tile)) {
                return true;
            }
        }
        for (Baas2Arena a : LOS) {
            if (a.baas instanceof Hatsjoerak h && h.bevroren(p) && a.binnen(GsTick.loper(p).tile)) {
                return true;
            }
        }
        for (Baas2Arena a : WERELD) {
            if (a.baas instanceof Hatsjoerak h && h.bevroren(p) && a.binnen(GsTick.loper(p).tile)) {
                return true;
            }
        }
        return false;
    }

    // =====================================================================================================================
    // the tick
    // =====================================================================================================================

    /** TikWacht, every server tick: once per new game tick. */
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
        Set<UUID> nuAan = new HashSet<>();
        List<Baas2Arena> alle = new ArrayList<>(ECHT.values());
        alle.addAll(LOS);
        for (Baas2Arena a : alle) {
            List<ServerPlayer> binnen = new ArrayList<>();
            for (ServerPlayer p : level.players()) {
                if (GsKern.isInGuhscape(p) && a.inArena(GsTick.loper(p).tile)) {
                    binnen.add(p);
                }
            }
            if (binnen.isEmpty() && a.baas == null && a.krabjes.isEmpty()) {
                continue;
            }
            nuAan.addAll(tick(level, a, binnen, nu));
        }
        for (Baas2Arena a : wereld()) {   // (golf 4 samenvoeg: in the world the boss is there as soon as a guh is near enough to see it)
            List<ServerPlayer> binnen = a.wereld.dichtbij(level);
            if (binnen.isEmpty() && a.baas == null) {
                continue;
            }
            nuAan.addAll(tick(level, a, binnen, nu));
        }
        for (UUID u : TELLER_AAN) {
            ServerPlayer p = server.getPlayerList().getPlayer(u);
            if (p != null && !nuAan.contains(u)) {
                Baas2Payloads.stuur(p, Baas2Payloads.Teller.UIT);
            }
        }
        TELLER_AAN.clear();
        TELLER_AAN.addAll(nuAan);
        LOSSE_KRABJES.removeIf(Entity::isRemoved);
        for (Dutkrab k : LOSSE_KRABJES) {
            if (k.gsBrein().levend() && level.isPositionEntityTicking(k.blockPosition())) {
                k.gsBrein().tick(level, nu);
            }
        }
    }

    /**
     * GsSpawnRegister ({@code baas,<id>}): a boss with its fight on the practice layout around {@code p} (its start tile). The real
     * fight area comes with the world (plekken.csv's rectangle); until then the arena's shape is the practice one.
     */
    @Nullable
    static Entity losseBaas(ServerLevel level, String id, BlockPos p) {
        Baas2Arena tmp = new Baas2Arena(id, BlockPos.ZERO, false);
        BlockPos s = tmp.start();
        Baas2Arena a = new Baas2Arena(id, p.subtract(new BlockPos(s.getX(), 0, s.getZ())), false);
        LOS.add(a);
        return maakBaas(level, a);
    }

    /** GsSpawnRegister ({@code monster,dutkrab}): an ordinary dutkrab at home on this tile. */
    @Nullable
    static Entity losseDutkrab(ServerLevel level, BlockPos p) {
        Dutkrab d = maakDutkrab(level, p, "lader_dutkrab@" + p.asLong());
        if (d != null) {
            LOSSE_KRABJES.add(d);
        }
        return d;
    }

    /** One game tick of an arena; {@code binnen}: the guhs anywhere in it. Returns who got the boss bar. */
    public static Set<UUID> tick(ServerLevel level, Baas2Arena a, List<ServerPlayer> binnen, long nu) {
        if (a.id.equals(DUTKRAB) && !binnen.isEmpty() && a.wereld == null) {   // (the world's dutkrabs are monster plekken)
            krabjes(level, a, nu);
        }
        if (a.baas != null && a.baas.isRemoved()) {
            a.baas = null;
        }
        if (a.baas == null && !binnen.isEmpty() && nu >= a.baasTerug && (a.proef || level.isPositionEntityTicking(a.start()))) {
            maakBaas(level, a);
        }
        List<ServerPlayer> inGevecht = new ArrayList<>();
        for (ServerPlayer p : binnen) {
            if (a.binnen(GsTick.loper(p).tile) && GsGevecht.hp(p) > 0) {
                inGevecht.add(p);
            }
        }
        Set<UUID> aan = new HashSet<>();
        Baas2Baas b = a.baas;
        if (b == null) {
            return aan;
        }
        b.spelTick(level, inGevecht, nu);
        if (b.inGevecht() || b.dood) {
            int[] t = b.teller(nu);
            Baas2Payloads.Teller m = new Baas2Payloads.Teller(b.getId(), b.baasId(), b.basisStats().gevechtsLevel(), t[0], t[1], b.fase, b.hp, b.max);
            for (ServerPlayer p : inGevecht) {
                Baas2Payloads.stuur(p, m);
                aan.add(p.getUUID());
            }
        }
        return aan;
    }

    /** A new boss of this arena, on its start. */
    @Nullable
    public static Baas2Baas maakBaas(ServerLevel level, Baas2Arena a) {
        EntityType<? extends Baas2Baas> type = switch (a.id) {
            case MOL -> Baas2Feature.REUZENMOL.get();
            case ZEEVADS -> Baas2Feature.ZEEVADS.get();
            case DUTKRAB -> Baas2Feature.REUZENDUTKRAB.get();
            default -> Baas2Feature.HATSJOERAK.get();
        };
        Baas2Baas b = type.create(level, EntitySpawnReason.EVENT);
        if (b == null) {
            return null;
        }
        a.meet(level);   // (golf 4 samenvoeg: a world arena reads its floor now)
        b.plaats(a);
        b.reset(level);
        b.naDood = (bb, wie) -> dood(level, a, bb, wie);
        level.addFreshEntity(b);
        a.baas = b;
        return b;
    }

    /** The ordinary dutkrabs of the cove: missing ones come back after their respawn; they think here. */
    private static void krabjes(ServerLevel level, Baas2Arena a, long nu) {
        for (Iterator<Dutkrab> it = a.krabjes.iterator(); it.hasNext();) {
            Dutkrab k = it.next();
            if (k.isRemoved()) {
                it.remove();
                a.krabTerug = Math.max(a.krabTerug, nu + Dutkrab.SOORT.respawn());
            }
        }
        if (a.krabjes.size() < Baas2Arena.KRABJES.length && nu >= a.krabTerug && (a.proef || level.isPositionEntityTicking(a.ingang()))) {
            for (int[] k : Baas2Arena.KRABJES) {
                BlockPos t = a.tegel(k[0], k[1]);
                boolean bezet = a.krabjes.stream().anyMatch(d -> d.gsBrein().thuis != null && d.gsBrein().thuis.equals(t));
                if (!bezet) {
                    Dutkrab d = maakDutkrab(level, t, "baas2_krab_" + k[0]);
                    if (d != null) {
                        a.krabjes.add(d);
                    }
                    break;
                }
            }
            a.krabTerug = nu + 2;
        }
        for (Dutkrab k : a.krabjes) {
            GsMonsterBrein b = k.gsBrein();
            if (b.levend()) {
                b.tick(level, nu);
            }
        }
    }

    /** An ordinary dutkrab on exactly this tile, at home there. */
    @Nullable
    public static Dutkrab maakDutkrab(ServerLevel level, BlockPos t, String spawnId) {
        Dutkrab d = Baas2Feature.DUTKRAB.get().create(level, EntitySpawnReason.EVENT);
        if (d == null) {
            return null;
        }
        Vec3 p = GsBeweging.stand(level, t);
        d.snapTo(p.x, p.y, p.z, level.getRandom().nextFloat() * 360f, 0f);
        GsMonsterBrein b = d.gsBrein();
        b.thuis = t.immutable();
        b.straal = 0;
        b.spawnId = spawnId;
        level.addFreshEntity(d);
        b.zetOp(t);
        return d;
    }

    // =====================================================================================================================
    // "Aanporren" (Opa Dutkrab, Hatsjoerak)
    // =====================================================================================================================

    /** GsKlikken: {@code baas2_por} on a sleeping boss. */
    public static void klik(ServerPlayer p, String actie, @Nullable Entity e) {
        if ("baas2_por".equals(actie) && e instanceof Baas2Baas b && b.slaapt()) {
            GsTick.vervang(p, new Por(b));
        }
    }

    /** Walk to a tile straight next to it, then poke it awake. */
    public static final class Por implements GsActie {
        private final Baas2Baas baas;

        public Por(Baas2Baas baas) {
            this.baas = baas;
        }

        @Override
        public Stand tick(ServerPlayer p, long nu) {
            if (baas.isRemoved() || !baas.slaapt() || baas.dood) {
                return Stand.KLAAR;
            }
            GsBeweging.Uitkomst u = GsBeweging.naar(p, baas::naast, baas.tile, baas);
            if (u == GsBeweging.Uitkomst.VAST) {
                GsBericht.stuur(p, "gui.guhs.guhscape.kan_er_niet_bij");
                return Stand.KLAAR;
            }
            if (u == GsBeweging.Uitkomst.ONDERWEG) {
                return Stand.BEZIG;
            }
            GsTick.loper(p).kijkNaar(baas.position().add(0, 1, 0));
            p.swing(net.minecraft.world.InteractionHand.MAIN_HAND, true);
            if (p.level() instanceof ServerLevel sl) {
                baas.por(sl, p, baas.nuTick + 1);   // (its own fight clock: the arena ticks right after the players)
            }
            return Stand.KLAAR;
        }
    }

    // =====================================================================================================================
    // the loot (gevechtsdata.json)
    // =====================================================================================================================

    /** A drop: item id, count min..max, 1 in {@code kans} (1 = always); {@code uniek}: a rare one (a message for everybody). */
    record Buit(String id, int min, int max, int kans, boolean uniek) {
    }

    static final Map<String, List<Buit>> BUIT = Map.of(
            MOL, List.of(new Buit("guhs:gs_grote_botten", 1, 1, 1, false), new Buit("guhs:gs_mollenvel", 1, 1, 3, false),
                    new Buit("guhs:gs_aardappel", 3, 8, 4, false), new Buit("guhs:gs_strohoedje", 1, 1, 150, true),
                    new Buit("guhs:gs_gouden_brilletje", 1, 1, 400, true)),
            ZEEVADS, List.of(new Buit("guhs:gs_rauwe_zeevis", 2, 4, 1, false), new Buit("guhs:gs_zeevadsschub", 1, 2, 4, false),
                    new Buit("guhs:gs_parel", 1, 1, 32, false), new Buit("guhs:gs_zeevadsoortje", 1, 1, 500, true)),
            DUTKRAB, List.of(new Buit("guhs:gs_krabbenvlees", 2, 4, 1, false), new Buit("guhs:gs_zeepokken", 1, 3, 3, false),
                    new Buit("guhs:gs_slaapmutsje", 1, 1, 200, true)),
            HATSJOERAK, List.of(new Buit("guhs:gs_ijsdrakenbotten", 1, 1, 1, false), new Buit("guhs:gs_hoestsiroop", 1, 2, 8, false),
                    new Buit("guhs:gs_zakdoek", 1, 1, 20, false), new Buit("guhs:gs_ijzige_schub", 1, 2, 3, false),
                    new Buit("guhs:gs_drakensjaal", 1, 1, 500, true), new Buit("guhs:gs_snotje_huisdier", 1, 1, 3000, true)));

    private static void dood(ServerLevel level, Baas2Arena a, Baas2Baas b, @Nullable UUID wie) {
        if (!b.baasId().equals(HATSJOERAK)) {
            a.baasTerug = b.nuTick + 20;
        }
        Vec3 plek = GsBeweging.stand(level, b.baasId().equals(ZEEVADS) ? dichtsteVloer(a, b.tile) : b.baasId().equals(HATSJOERAK)
                ? b.tile.offset(0, 0, 4) : b.tile);
        RandomSource r = b.getRandom();
        ServerPlayer eigenaar = wie == null ? null : level.getServer().getPlayerList().getPlayer(wie);
        for (Buit buit : BUIT.getOrDefault(b.baasId(), List.of())) {
            if (r.nextInt(buit.kans()) != 0) {
                continue;
            }
            leg(level, plek, buit.id(), buit.min() + r.nextInt(buit.max() - buit.min() + 1));
            if (buit.uniek() && eigenaar != null) {
                Item it = item(buit.id());
                Component naam = it == null ? Component.literal(buit.id()) : new ItemStack(it).getHoverName();
                Component c = Component.translatable("gui.guhs.guhscape.baas2.uniek", eigenaar.getName(), naam).withStyle(ChatFormatting.GOLD);
                for (ServerPlayer p : level.players()) {
                    GsBericht.stuur(p, c, GsBericht.OPENBAAR);
                }
            }
        }
        Baas2Data d = Baas2Data.van(level);
        for (ServerPlayer p : level.players()) {
            if (a.binnen(GsTick.loper(p).tile)) {
                int n = d.telKill(b.baasId(), p.getUUID());
                GsBericht.stuur(p, Component.translatable("gui.guhs.guhscape.baas2.kc", Component.translatable("entity.guhs.gs_" + b.baasId()), n),
                        GsBericht.LEVEL);
            }
        }
    }

    /** The Zeevads dies in the water: his drop washes up on the nearest floor tile. */
    private static BlockPos dichtsteVloer(Baas2Arena a, BlockPos t) {
        BlockPos best = a.ingang();
        double bestAf = Double.MAX_VALUE;
        for (BlockPos q : a.vloerTegels()) {
            double af = q.distSqr(t);
            if (af < bestAf) {
                bestAf = af;
                best = q;
            }
        }
        return best;
    }

    private static void leg(ServerLevel level, Vec3 plek, String id, int n) {
        Item it = item(id);
        if (it == null || it == Items.AIR) {
            return;
        }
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
