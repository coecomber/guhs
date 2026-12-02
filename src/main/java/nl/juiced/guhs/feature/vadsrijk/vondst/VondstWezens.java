package nl.juiced.guhs.feature.vadsrijk.vondst;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.phys.AABB;
import nl.juiced.guhs.feature.vadsrijk.kern.Gebieden;
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;
import nl.juiced.guhs.feature.vadsrijk.kern.Vadsrijk;
import nl.juiced.guhs.feature.vadsrijk.kern.baas.VadsrijkBaas;
import nl.juiced.guhs.feature.vadsrijk.kern.mob.Spawners;
import nl.juiced.guhs.feature.vadsrijk.kern.mob.VadsrijkMob;
import nl.juiced.guhs.feature.vadsrijk.kern.scene.RijkScenes;
import nl.juiced.guhs.feature.vadsrijk.npc.NpcHaken;
import nl.juiced.guhs.feature.vadsrijk.npc.NpcVolg;
import nl.juiced.guhs.feature.vadsrijk.npc.Quest;
import nl.juiced.guhs.feature.vadsrijk.npc.QuestPlek;
import nl.juiced.guhs.feature.vadsrijk.npc.QuestStap;
import nl.juiced.guhs.feature.vadsrijk.npc.Questlog;
import nl.juiced.guhs.feature.vadsrijk.zone7.verhaal.Z7VerhaalPlekken;

/**
 * "Vindbaar" for creatures (1.11.6): an objective that wants creatures (cheer up, elite, a drop of them) points at the NEAREST place
 * where they really are, and the creatures it still needs carry a mark over their head.
 * <ul>
 *   <li>Where: every wild creature comes from a kern {@link Spawners.Spawner}, of whatever zone, so the lookup needs nothing per zone:
 *   {@link #spots} = the spawners whose kind and area the objective counts ({@link NpcHaken#pastMob}, the same test as the progress).
 *   An objective by kind ("guhs:vr_x|guhs:vr_y", "*") whose own target is an area stays in that area (the quest text names it), when
 *   its creatures spawn there. Never a locked dungeon or a test spawner ({@link #NIET}); cave packs and area leaders only when there
 *   is nothing else ({@link Spot#zwak}); night spots only at night.</li>
 *   <li>A living one within {@link #DICHTBIJ} blocks wins ({@link #volgende}). The choice sticks: the arrow only moves on when it is
 *   gone or another is much nearer, and a spot that is empty when you are there is skipped for a while ({@link #LEEG}).</li>
 *   <li>The marks: {@link #tick} sends every player the ids of the creatures near them that an active quest needs (only when that
 *   changes); {@code client.VondstWezensClient} draws them. Not for bosses.</li>
 * </ul>
 * Nothing known = null = the tracker does what it always did; the zones' travel routes run after this (QuestStap.reis).
 * Costs: one entity query per player per half second, only with such a quest; the spawn spots are cached ({@link #TTL}).
 */
public final class VondstWezens {
    /** A living creature this close (flat) is what the tracker points at; it is kept until {@link #KWIJT}. */
    public static final int DICHTBIJ = 48, KWIJT = 56;
    /** How far up / down a living creature still counts as near (it may be in a cave under you). */
    static final int HOOGTE = 16;
    /** Marks are sent for creatures this close (the client shows them within 24). */
    static final int MERK = 28;
    static final int MERK_MAX = 40;
    /** Standing this close to a spawn spot without a creature in sight: the spot is skipped for {@link #LEEG} ticks. */
    static final int ER = 14;
    static final long LEEG = 800;
    /** Another spawn spot must be this much nearer (blocks, and a fifth) before the arrow moves to it. */
    static final double SPRONG = 16;
    /** An objective with its own exact spot (a story fight at "poi:z3_plein"): only the creatures this close to it. */
    static final double BIJ_PLEK = 40;
    /** The cached spawn spots are made again after this long (a dev command or a late registration may change the spawners). */
    private static final long TTL = 5 * 60 * 1_000_000_000L;

    /** Spawners the tracker never points at: tests, the test garden, dungeon rooms (locked, per party). Add-only. */
    public static final List<Predicate<String>> NIET = new java.util.concurrent.CopyOnWriteArrayList<>(List.<Predicate<String>>of(
            id -> id.startsWith("test:") || id.startsWith("kern:"), id -> id.contains("kerker"), id -> id.contains("raid")));
    /** A target "gebied:&lt;group&gt;" that is several areas (zone 7's silent streets). Add-only. */
    public static final Map<String, List<String>> GROEPEN = new ConcurrentHashMap<>(Z7VerhaalPlekken.GEBIED_KEUZE);

    private VondstWezens() {
    }

    // ---- what an objective wants ---------------------------------------------------------------------------------------------------

    /** The creatures an objective counts ("*", "gebied:a|b", "type|type"); null = it does not want (wild) creatures. */
    @Nullable
    public static String mobs(Quest.Doel d) {
        return switch (d.type()) {
            case OPVROLIJK, ELITE -> d.doel();
            case VERZAMEL -> d.kans() <= 0 ? null : d.bron().isEmpty() ? "*" : d.bron();
            default -> null;
        };
    }

    static String type(EntityType<?> t) {
        return BuiltInRegistries.ENTITY_TYPE.getKey(t).toString();
    }

    /** Does this living creature count for the objective now? */
    static boolean past(Quest.Doel d, String mobs, VadsrijkMob m, Map<Integer, String> gebieden) {
        if (d.type() == Quest.Doel.Type.ELITE && !m.elite()) {
            return false;
        }
        String gebied = !mobs.startsWith("gebied:") ? "" : gebieden.computeIfAbsent(m.getId(), k -> {
            Gebieden.Gebied g = Gebieden.op(m.getX(), m.getY(), m.getZ());
            return g == null ? "" : g.id();
        });
        return NpcHaken.pastMob(mobs, type(m.getType()), gebied);
    }

    // ---- where they spawn ----------------------------------------------------------------------------------------------------------

    /**
     * One place where one kind spawns.
     *
     * @param pos    a spot of the spawner's circle inside {@code gebied} (its centre when that lies in it)
     * @param vast   is pos.y about the real floor height (a narrow cave / room spawner)? else the ground is looked up when it is loaded
     * @param midden the spawner's centre lies in this area (else only the edge of its circle does)
     * @param leider always an elite (an area leader, a landmark elite)
     * @param zwak   only when nothing else is known: a cave pack, a leader (too strong for "cheer up 8")
     * @param nacht  only spawns at night
     */
    public record Spot(String spawner, String type, EntityType<?> soort, BlockPos pos, boolean vast, boolean midden, String gebied, int minLevel, boolean leider, boolean zwak,
            boolean nacht) {
    }

    private static volatile List<Spot> alle = List.of();
    private static volatile Map<String, List<Spot>> perDoel = new ConcurrentHashMap<>();
    private static final Map<BlockPos, Integer> GROND = new ConcurrentHashMap<>();
    private static long gemaakt;
    private static int aantal = -1;

    /** Forget the cached spots (tests). */
    public static synchronized void vergeetSpots() {
        aantal = -1;
    }

    private static synchronized void vers() {
        int n = Spawners.alle().size();
        if (n == aantal && System.nanoTime() - gemaakt < TTL) {
            return;
        }
        List<Spot> l = new ArrayList<>();
        for (Spawners.Spawner s : new ArrayList<>(Spawners.alle())) {
            if (NIET.stream().anyMatch(t -> t.test(s.id()))) {
                continue;
            }
            EntityType<?> t = s.type().get();
            boolean leider = s.eliteKans() >= 1;
            boolean grot = s.id().startsWith("grot:") || s.id().contains(":grot_");
            gebieden(s).forEach((g, b) -> l.add(new Spot(s.id(), type(t), t, b, s.grot() && s.maxY() - s.minY() <= 32,
                    b.equals(s.centrum()), g, s.minLevel(), leider,
                    leider || grot, s.id().contains("_nacht"))));
        }
        alle = List.copyOf(l);
        perDoel = new ConcurrentHashMap<>();
        GROND.clear();
        aantal = n;
        gemaakt = System.nanoTime();
    }

    /** The non-town areas this spawner can put its creatures in -> a spot of its circle there; nearest to its centre first. */
    private static Map<String, BlockPos> gebieden(Spawners.Spawner s) {
        Map<String, BlockPos> uit = new HashMap<>();
        Map<String, Integer> ver = new HashMap<>();
        int r = s.straal(), stap = Math.max(1, r / 3);
        BlockPos c = s.centrum();
        double y = s.grot() ? (s.minY() + s.maxY()) / 2.0 : c.getY();
        for (int dx = -stap * 3; dx <= stap * 3; dx += stap) {
            for (int dz = -stap * 3; dz <= stap * 3; dz += stap) {
                int d = dx * dx + dz * dz;
                if (d > r * r) {
                    continue;
                }
                Gebieden.Gebied g = Gebieden.op(c.getX() + dx + 0.5, y, c.getZ() + dz + 0.5);
                if (g != null && !g.stad() && d < ver.getOrDefault(g.id(), Integer.MAX_VALUE)) {
                    ver.put(g.id(), d);
                    uit.put(g.id(), c.offset(dx, 0, dz));
                }
            }
        }
        Map<String, BlockPos> op = new LinkedHashMap<>();
        uit.entrySet().stream().sorted(Comparator.comparingInt(e -> ver.get(e.getKey()))).forEach(e -> op.put(e.getKey(), e.getValue()));
        return op;
    }

    /** Every place where the creatures of this objective spawn (one per spawner); empty = unknown. Cached. */
    public static List<Spot> spots(Quest.Doel d) {
        String mobs = mobs(d);
        if (mobs == null) {
            return List.of();
        }
        vers();
        return perDoel.computeIfAbsent(d.type() + "/" + mobs + "/" + d.plek(), k -> zoek(d, mobs));
    }

    private static List<Spot> zoek(Quest.Doel d, String mobs) {
        String plek = d.plek() == null ? "" : d.plek();
        if (!plek.isEmpty() && !plek.startsWith("gebied:")) {
            return List.of();   // (its own exact spot: a story fight)
        }
        List<Spot> l = alle.stream().filter(s -> NpcHaken.pastMob(mobs, s.type(), s.gebied())).toList();
        if (!mobs.startsWith("gebied:") && !plek.isEmpty()) {   // by kind: in the area the quest names, when they spawn there
            List<String> in = GROEPEN.getOrDefault(plek.substring(7), List.of(plek.substring(7)));
            l = liefst(l, s -> in.contains(s.gebied()));
        }
        boolean elite = d.type() == Quest.Doel.Type.ELITE;
        l = liefst(l, s -> elite ? s.leider() && !s.spawner().startsWith("grot:") : !s.zwak());
        l = liefst(l, Spot::midden);   // (not the edge of the next area's, much stronger, creatures)
        Map<String, Spot> per = new LinkedHashMap<>();   // (one per spawner: the area nearest to its centre)
        l.forEach(s -> per.putIfAbsent(s.spawner(), s));
        return List.copyOf(per.values());
    }

    /** The ones that pass, or all of them when none does. */
    private static List<Spot> liefst(List<Spot> l, Predicate<Spot> t) {
        List<Spot> l2 = l.stream().filter(t).toList();
        return l2.isEmpty() ? l : l2;
    }

    /** The spot with its real height: the floor where creatures stand when that is loaded, else the known / this player's height. */
    static BlockPos plek(ServerPlayer p, Spot s) {
        if (s.vast()) {
            return s.pos();
        }
        Integer y = GROND.get(s.pos());
        if (y == null && p.level() instanceof ServerLevel sl && sl.isLoaded(s.pos())) {
            Spawners.Spawner sp = Spawners.van(s.spawner());
            int x = s.pos().getX(), z = s.pos().getZ();
            int g = sp != null && sp.grot() ? Spawners.vloer(sl, x, z, sp.minY(), sp.maxY()) : Spawners.grond(sl, x, z);
            if (g != Integer.MIN_VALUE && g > sl.getMinY() + 1) {
                y = g;
                GROND.put(s.pos(), g);
            }
        }
        return s.pos().atY(y != null ? y : p.blockPosition().getY());
    }

    // ---- per player: the creatures around and the choice ---------------------------------------------------------------------------

    private static final class Keuze {
        @Nullable
        String spawner;
        int mob = -1;
        final Map<String, Long> leeg = new HashMap<>();
    }

    private static final class Staat {
        long tik = Long.MIN_VALUE;
        @Nullable
        ServerLevel level;
        List<VadsrijkMob> rond = List.of();
        /** Creature id -> its area, for this look around. */
        final Map<Integer, String> gebied = new HashMap<>();
        final Map<String, Keuze> keuzes = new HashMap<>();
        Map<Integer, Integer> merken = Map.of();
    }

    private static final Map<UUID, Staat> STAAT = new ConcurrentHashMap<>();

    private static Staat staat(ServerPlayer p) {
        return STAAT.computeIfAbsent(p.getUUID(), u -> new Staat());
    }

    /** The living wild creatures around this player (no bosses); one query per 10 ticks, shared by everything here. */
    private static List<VadsrijkMob> rond(ServerPlayer p, ServerLevel sl) {
        Staat st = staat(p);
        long nu = sl.getServer().getTickCount();
        if (st.level != sl || st.tik == Long.MIN_VALUE || nu - st.tik >= 10 || nu < st.tik) {
            st.tik = nu;
            st.level = sl;
            st.gebied.clear();
            AABB doos = p.getBoundingBox().inflate(KWIJT, HOOGTE + 8, KWIJT);
            st.rond = sl.getEntitiesOfClass(VadsrijkMob.class, doos, m -> m.isAlive() && !m.geplofd() && !(m instanceof VadsrijkBaas));
        }
        return st.rond;
    }

    /** (tests) look again now. */
    static void ververs(ServerPlayer p) {
        staat(p).tik = Long.MIN_VALUE;
    }

    private static double afstand(ServerPlayer p, double x, double y, double z, boolean metY) {
        double dx = x - p.getX(), dz = z - p.getZ(), dy = metY ? 2 * (y - p.getY()) : 0;
        return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }

    private static double afstand(ServerPlayer p, Spot s) {
        return afstand(p, s.pos().getX() + 0.5, s.pos().getY(), s.pos().getZ() + 0.5, s.vast());
    }

    /** The living creature to point at (sticky), or null. */
    @Nullable
    private static VadsrijkMob levend(ServerPlayer p, ServerLevel sl, Quest.Doel d, String mobs, Keuze k) {
        BlockPos bij = d.plek() == null || d.plek().isEmpty() || d.plek().startsWith("gebied:") ? null : QuestPlek.pos(sl, d.plek());
        VadsrijkMob best = null, oud = null;
        double bd = DICHTBIJ, od = Double.MAX_VALUE;
        Map<Integer, String> gebieden = staat(p).gebied;
        for (VadsrijkMob m : rond(p, sl)) {
            if (!m.isAlive() || m.geplofd() || Math.abs(m.getY() - p.getY()) > HOOGTE) {
                continue;
            }
            double a = afstand(p, m.getX(), m.getY(), m.getZ(), true);
            boolean was = m.getId() == k.mob;
            if (a >= bd && !was || bij != null && bij.distToCenterSqr(m.position()) > BIJ_PLEK * BIJ_PLEK || !past(d, mobs, m, gebieden)) {
                continue;
            }
            if (was && a < KWIJT) {
                oud = m;
                od = a;
            }
            if (a < bd) {
                best = m;
                bd = a;
            }
        }
        VadsrijkMob uit = oud != null && (best == null || bd > od * 0.5) ? oud : best;
        k.mob = uit == null ? -1 : uit.getId();
        return uit;
    }

    /** The spawn spot to go to (sticky), or null when none is known. */
    @Nullable
    private static Spot spot(ServerPlayer p, ServerLevel sl, Quest q, Quest.Doel d, Keuze k) {
        List<Spot> l = spots(d);
        if (l.isEmpty()) {
            return null;
        }
        boolean nacht = !sl.isBrightOutside();
        l = liefst(l, s -> nacht || !s.nacht());
        int lv = Math.max(Spelers.level(p), q.lv()) + 4;   // (not the far stronger ones: "any creature", the border of an area)
        l = liefst(l, s -> s.minLevel() <= lv);
        long nu = sl.getGameTime();
        k.leeg.values().removeIf(t -> t <= nu || t > nu + LEEG);
        l = liefst(l, s -> !k.leeg.containsKey(s.spawner()));
        Spot best = null, oud = null;
        double bd = Double.MAX_VALUE, od = 0;
        for (Spot s : l) {
            double a = afstand(p, s);
            if (a < bd) {
                best = s;
                bd = a;
            }
            if (s.spawner().equals(k.spawner)) {
                oud = s;
                od = a;
            }
        }
        Spot uit = oud != null && !(bd + SPRONG < od && bd < od * 0.8) ? oud : best;
        if (uit == null) {
            return null;
        }
        k.spawner = uit.spawner();
        if (afstand(p, uit) <= ER) {   // there, and nothing alive in sight: next time another spot (and not the other kind of this camp)
            for (Spot s : l) {
                if (afstand(p, s) <= ER) {
                    k.leeg.put(s.spawner(), nu + LEEG);
                }
            }
        }
        return uit;
    }

    /** What the tracker shows for an objective that wants creatures; null = nothing known (the old behaviour). */
    @Nullable
    public static Vondsten.Volgende volgende(ServerPlayer p, Quest q, int i) {
        try {
            return volgende0(p, q, i);
        } catch (RuntimeException e) {
            fout(e);
            return null;
        }
    }

    private static boolean gemeld;

    /** A bug here may never take the tracker or the server down: logged once, and the old behaviour. */
    private static void fout(RuntimeException e) {
        if (!gemeld) {
            gemeld = true;
            com.mojang.logging.LogUtils.getLogger().error("vondst wezens", e);
        }
    }

    @Nullable
    private static Vondsten.Volgende volgende0(ServerPlayer p, Quest q, int i) {
        Quest.Doel d = q.doelen().get(i);
        String mobs = mobs(d);
        if (mobs == null || !(p.level() instanceof ServerLevel sl)) {
            return null;
        }
        Keuze k = staat(p).keuzes.computeIfAbsent(q.id() + "/" + i, x -> new Keuze());
        VadsrijkMob m = levend(p, sl, d, mobs, k);
        if (m != null) {
            return new Vondsten.Volgende(Component.translatable("vadsrijk.vondst.wezen.vlakbij", m.getType().getDescription()), null, m.blockPosition());
        }
        Spot s = spot(p, sl, q, d, k);
        if (s == null) {
            return null;
        }
        // which kinds live here (the mixed group of this spot), and where that is
        MutableComponent wie = Component.empty().append(s.soort().getDescription());
        for (Spot o : spots(d)) {
            if (!o.type().equals(s.type()) && o.gebied().equals(s.gebied()) && o.pos().distSqr(s.pos()) <= 12 * 12) {
                wie.append(" / ").append(o.soort().getDescription());
                break;
            }
        }
        boolean elite = d.type() == Quest.Doel.Type.ELITE;
        return new Vondsten.Volgende(Component.translatable("vadsrijk.vondst.wezen." + (elite ? "elite" : "bij"), wie, gebiedNaam(d, s)), null, plek(p, s));
    }

    /** The "where" phrase of a spot: its own area; an area without a phrase: the objective's own one. */
    private static Component gebiedNaam(Quest.Doel d, Spot s) {
        String k = QuestStap.PLEK + "gebied." + s.gebied();
        if (Language.getInstance().has(k)) {
            return Component.translatable(k);
        }
        if (d.plek() != null && !d.plek().isEmpty()) {
            return Component.translatable(QuestPlek.tekstKey(d.plek()));
        }
        Gebieden.Gebied g = Gebieden.van(s.gebied());
        return Component.translatable(g != null && Language.getInstance().has(g.naamKey()) ? g.naamKey() : QuestStap.PLEK + "overal");
    }

    // ---- the marks -----------------------------------------------------------------------------------------------------------------

    private record Wens(Quest q, Quest.Doel d, String mobs) {
        int rang() {
            return q.hoofd() ? 0 : NpcVolg.isKlasse(q.id()) ? 1 : 2;
        }

        /** The quest's colour: that of its line in the tracker. */
        int kleur() {
            return q.hoofd() ? 0xFFB21A : NpcVolg.isKlasse(q.id()) ? 0x7AD8FF : 0xFFF27A;
        }
    }

    /** The creatures around this player that an active quest still needs: entity id -> colour (main story first), nearest first. */
    public static Map<Integer, Integer> merken(ServerPlayer p, ServerLevel sl) {
        List<Wens> wensen = new ArrayList<>();
        for (Quest q : Questlog.actieve(p)) {
            for (int i = 0; i < q.doelen().size(); i++) {
                Quest.Doel d = q.doelen().get(i);
                String mobs = mobs(d);
                if (mobs != null && !Questlog.doelKlaar(p, q, i)) {
                    wensen.add(new Wens(q, d, mobs));
                }
            }
        }
        if (wensen.isEmpty()) {
            return Map.of();
        }
        wensen.sort(Comparator.comparingInt(Wens::rang));
        List<VadsrijkMob> l = new ArrayList<>(rond(p, sl));
        l.removeIf(m -> !m.isAlive() || m.geplofd() || m.distanceToSqr(p) > MERK * MERK);
        l.sort(Comparator.comparingDouble(m -> m.distanceToSqr(p)));
        Map<Integer, Integer> uit = new TreeMap<>();
        Map<Integer, String> gebieden = staat(p).gebied;
        for (VadsrijkMob m : l) {
            if (uit.size() >= MERK_MAX) {
                break;
            }
            for (Wens w : wensen) {
                if (past(w.d(), w.mobs(), m, gebieden)) {
                    uit.put(m.getId(), w.kleur());
                    break;
                }
            }
        }
        return uit;
    }

    /** Twice a second: the marks of every player in the Vadsrijk, sent only when they change. */
    public static void tick(MinecraftServer server) {
        if (server.getTickCount() % 10 != 5) {
            return;
        }
        ServerLevel rijk = Vadsrijk.level(server);
        if (rijk == null) {
            return;
        }
        STAAT.forEach((u, st) -> {   // (left the Vadsrijk: the client forgot its marks, so they are sent again at the return)
            ServerPlayer p = server.getPlayerList().getPlayer(u);
            if (p == null || p.level() != rijk) {
                st.merken = Map.of();
                st.rond = List.of();
                st.tik = Long.MIN_VALUE;
            }
        });
        for (ServerPlayer p : rijk.players()) {
            if (RijkScenes.bezig(p)) {
                continue;
            }
            try {
                Map<Integer, Integer> m = p.isSpectator() ? Map.of() : merken(p, rijk);
                Staat st = STAAT.get(p.getUUID());
                if (st == null ? !m.isEmpty() : !st.merken.equals(m)) {
                    staat(p).merken = m;
                    VondstWezensPayload.stuur(p, m);
                }
            } catch (RuntimeException e) {
                fout(e);
            }
        }
    }

    /** Logged out: forget. */
    public static void vergeet(UUID id) {
        STAAT.remove(id);
    }
}
