package nl.juiced.guhs.feature.vadsrijk.vondst;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;

import javax.annotation.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.locale.Language;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.kern.Vadsrijk;
import nl.juiced.guhs.feature.vadsrijk.kern.scene.RijkScenes;
import nl.juiced.guhs.feature.vadsrijk.npc.NpcHaken;
import nl.juiced.guhs.feature.vadsrijk.npc.Npcs;
import nl.juiced.guhs.feature.vadsrijk.npc.Quest;
import nl.juiced.guhs.feature.vadsrijk.npc.QuestPlek;
import nl.juiced.guhs.feature.vadsrijk.npc.Questlog;

/**
 * "Vindbaar" (1.11.6, user 2026-12-01): every quest target is something you can SEE, click and follow. A zone registers the spots of
 * an objective here ({@link #vondst} for "find n" quests, {@link #doelwit} for "do this at n places"); how they look is data
 * ({@link VondstLook}). Then, for the player's active quests only:
 * <ul>
 *   <li>the real object stands there (client-only, so per player) with a soft glow and a floating mark ({@link #sync}, VondstClient);</li>
 *   <li>a right-click picks it up ({@link #pak}); by itself only for {@code vanzelf} looks or while riding;</li>
 *   <li>the tracker points at the nearest one you still miss and lists the rest ({@link #volgende}); puzzles: the area, and the exact
 *   spot after {@link #PUZZEL_HULP} ticks without a find.</li>
 * </ul>
 * Progress stays where it was (the zones' own {@code Questlog.map}s), so nothing migrates.
 */
public final class Vondsten {
    /** Objects are sent within this distance (blocks); the client shows the mark within 32 and the glow within 24. */
    public static final int ZICHT = 72;
    /** How far you may click (server check). */
    static final double BEREIK = 7;
    /** While riding: picked up by itself this close. */
    static final double RIJDEND = 3;
    /** A puzzle gives its exact spot after this long without a find (5 min). */
    public static final int PUZZEL_HULP = 20 * 60 * 5;
    /** Names shown in the tracker's "still to find" line. */
    static final int NOG_MAX = 4;

    /** What happens when a spot is picked up (the zone's own {@code vind}). */
    @FunctionalInterface
    public interface Vind {
        void vind(ServerPlayer p, ServerLevel sl, String id, BlockPos b);
    }

    /** The targets of one objective: which are still missing for this player, and what a click does (null = the thing there is clicked itself). */
    public record Soort(String doel, Function<ServerPlayer, Map<String, BlockPos>> mist, @Nullable Vind vind) {
    }

    /** Quest id prefixes ("z7_") whose one-place objectives only count in story order: those show no mark before it is their turn. */
    public static final java.util.Set<String> IN_VOLGORDE = ConcurrentHashMap.newKeySet();
    private static final Map<String, Soort> SOORTEN = new ConcurrentHashMap<>();
    /** Player -> objective -> game time of the last find (or of the first time the tracker asked). */
    private static final Map<UUID, Map<String, Long>> LAATST = new ConcurrentHashMap<>();
    private static final Map<UUID, CompoundTag> VERSTUURD = new ConcurrentHashMap<>();

    private Vondsten() {
    }

    // ---- registration ----------------------------------------------------------------------------------------------------------------

    /** A "find n" objective "teller:&lt;teller&gt;": its spots (id -> pos); found ones are in {@code Questlog.map(p, teller)}. */
    public static void vondst(String teller, Map<String, BlockPos> plekken, Vind vind) {
        vondst("teller:" + teller, teller, plekken, vind);
    }

    /** The same for a counter with another objective name (zone 1: objective "knuffel", map "knuffels"). */
    public static void vondst(String doel, String map, Map<String, BlockPos> plekken, Vind vind) {
        SOORTEN.put(doel, new Soort(doel, p -> over(p, map, plekken), vind));
    }

    /** The same with its own "which ones are missing (and may be picked up) now": a story step that only opens later. */
    public static void vondst(String doel, Function<ServerPlayer, Map<String, BlockPos>> mist, Vind vind) {
        SOORTEN.put(doel, new Soort(doel, mist, vind));
    }

    /** Another objective with several places (meld "z8:katrol"): the places this player still has to do, in any order. */
    public static void doelwit(String doel, Function<ServerPlayer, Map<String, BlockPos>> mist) {
        SOORTEN.put(doel, new Soort(doel, mist, null));
    }

    /** Marks that are there without a quest (the cloud lifts of zone 5): spots per player, the click (null = the thing there is clicked). */
    private record Altijd(Function<ServerPlayer, Map<String, BlockPos>> plekken, @Nullable Vind klik) {
    }

    /** Those marks show within this distance (blocks). */
    public static final int ALTIJD_ZICHT = 24;
    private static final Map<String, Altijd> ALTIJD = new ConcurrentHashMap<>();

    /**
     * Something a player must be able to see without any quest: a mark + tip (its look and {@code vadsrijk.vondst.tip.<doel>} as for an
     * objective) within {@link #ALTIJD_ZICHT}, for the spots {@code plekken} gives this player; a right-click on it runs {@code klik}.
     */
    public static void altijd(String doel, Function<ServerPlayer, Map<String, BlockPos>> plekken, @Nullable Vind klik) {
        ALTIJD.put(doel, new Altijd(plekken, klik));
    }


    /** The spots this player has not got yet in this map. */
    public static Map<String, BlockPos> over(ServerPlayer p, String map, Map<String, BlockPos> plekken) {
        CompoundTag g = Questlog.map(p, map);
        Map<String, BlockPos> m = new LinkedHashMap<>();
        plekken.forEach((id, b) -> {
            if (!g.getBooleanOr(id, false)) {
                m.put(id, b);
            }
        });
        return m;
    }

    /** For the zones' own finders: true = this counter is clicked now, so no glitter and no finding by itself. */
    public static boolean neemtOver(String teller) {
        Soort s = SOORTEN.get("teller:" + teller);
        VondstLook l = VondstLook.van("teller:" + teller);
        return s != null && s.vind() != null && l != null && !l.vanzelf();
    }

    /**
     * The same for a counter that is also found WITHOUT its quest (secrets): the click takes over only while this player has an active
     * quest with this objective (e.g. "knuffel", "teller:z2_knuffels") not done yet; otherwise the zone's own finder keeps working.
     */
    public static boolean neemtOver(ServerPlayer p, String doel) {
        Soort s = SOORTEN.get(doel);
        VondstLook l = VondstLook.van(doel);
        if (s == null || s.vind() == null || l == null || l.vanzelf()) {
            return false;
        }
        for (Quest q : Questlog.actieve(p)) {
            for (int i = 0; i < q.doelen().size(); i++) {
                if (q.doelen().get(i).doel().equals(doel) && !Questlog.doelKlaar(p, q, i)) {
                    return true;
                }
            }
        }
        return false;
    }

    /** What this player still has to find / do for an objective (its registered spots, else its one place); empty = unknown. */
    public static Map<String, BlockPos> mist(ServerPlayer p, Quest.Doel d) {
        Soort s = SOORTEN.get(d.doel());
        if (s != null) {
            return s.mist().apply(p);
        }
        if (VondstLook.van(d.doel()) != null && d.plek() != null && !d.plek().isEmpty()) {
            BlockPos b = gebied(p, d);
            return b == null ? Map.of() : Map.of("plek", b);
        }
        return Map.of();
    }

    @Nullable
    private static BlockPos gebied(ServerPlayer p, Quest.Doel d) {
        return d.plek() == null || d.plek().isEmpty() ? null : QuestPlek.pos(p.level() instanceof ServerLevel sl ? sl : null, d.plek());
    }

    private static Component gebiedNaam(Quest.Doel d) {
        return Component.translatable(d.plek() == null || d.plek().isEmpty() ? "vadsrijk.npc.plek.overal" : QuestPlek.tekstKey(d.plek()));
    }

    // ---- the tracker -----------------------------------------------------------------------------------------------------------------

    /** What the tracker shows for an objective with spots: where, "still to do: ..." and the spot. */
    public record Volgende(Component waar, @Nullable Component nog, BlockPos pos) {
    }

    /** Quest -> objectives that may be done in any order ({@link #groep}). */
    private static final Map<String, List<Integer>> GROEPEN = new ConcurrentHashMap<>();

    /** These objectives of this quest may be done in any order: the tracker takes the nearest one and lists the others. */
    public static void groep(String quest, Integer... doelen) {
        GROEPEN.put(quest, List.of(doelen));
    }

    /** The objective the tracker shows when {@code i} is the first one left: the nearest one of its group, else {@code i} itself. */
    public static int kies(ServerPlayer p, Quest q, int i) {
        int beste = i;
        double bd = Double.MAX_VALUE;
        for (int j : groepVan(q, i)) {
            BlockPos b = Questlog.doelKlaar(p, q, j) ? null : mist(p, q.doelen().get(j)).values().stream().findFirst().orElse(gebied(p, q.doelen().get(j)));
            if (b != null && b.distToCenterSqr(p.position()) < bd) {
                bd = b.distToCenterSqr(p.position());
                beste = j;
            }
        }
        return beste;
    }

    /** The other objectives of this group the player still has to do ("Still: ..."), or null. */
    @Nullable
    public static Component nogGroep(ServerPlayer p, Quest q, int i) {
        MutableComponent uit = Component.empty();
        int n = 0;
        for (int j : groepVan(q, i)) {
            if (j != i && !Questlog.doelKlaar(p, q, j)) {
                Quest.Doel d = q.doelen().get(j);
                Component naam = d.type() == Quest.Doel.Type.PRAAT ? nl.juiced.guhs.feature.vadsrijk.npc.QuestStap.naam(d.doel())
                        : plekNaam(d, mist(p, d).keySet().stream().findFirst().orElse(""));
                uit.append(n++ > 0 ? ", " : "").append(naam);
            }
        }
        return n == 0 ? null : Component.translatable("vadsrijk.vondst.nog", uit);
    }

    private static List<Integer> groepVan(Quest q, int i) {
        List<Integer> l = GROEPEN.getOrDefault(q.id(), List.of());
        return l.contains(i) ? l : List.of();
    }

    /** Null = this objective has no spots here: the tracker does what it always did. */
    @Nullable
    public static Volgende volgende(ServerPlayer p, Quest.Doel d) {
        Soort s = SOORTEN.get(d.doel());
        Map<String, BlockPos> mist = s == null ? Map.of() : s.mist().apply(p);
        if (mist.isEmpty()) {
            return null;
        }
        VondstLook look = VondstLook.van(d.doel());
        boolean puzzel = look != null && look.puzzel();
        List<Map.Entry<String, BlockPos>> l = new ArrayList<>(mist.entrySet());
        l.sort(Comparator.comparingDouble(e -> e.getValue().distToCenterSqr(p.position())));
        if (puzzel && !hulp(p, d.doel())) {
            String eigen = look.gebied(l.get(0).getKey());   // (the area of the nearest one, when the look names it)
            BlockPos g = eigen.isEmpty() ? null : QuestPlek.pos(p.level() instanceof ServerLevel sl ? sl : null, eigen);
            Component naam = g != null ? Component.translatable(QuestPlek.tekstKey(eigen)) : gebiedNaam(d);
            g = g != null ? g : gebied(p, d);
            return g == null ? null : new Volgende(naam, Component.translatable("vadsrijk.vondst.puzzel"), g);
        }
        Component waar = Component.translatable("vadsrijk.vondst.volgende", plekNaam(d, l.get(0).getKey()));
        return new Volgende(waar, puzzel ? null : nog(d, l.subList(1, l.size())), l.get(0).getValue());
    }

    /** "Still: A, B (2x), C +2", each name once; null = nothing left. */
    @Nullable
    private static Component nog(Quest.Doel d, List<Map.Entry<String, BlockPos>> l) {
        Map<Component, Integer> namen = new LinkedHashMap<>();
        l.forEach(e -> namen.merge(plekNaam(d, e.getKey()), 1, Integer::sum));
        if (namen.isEmpty()) {
            return null;
        }
        MutableComponent uit = Component.empty();
        int i = 0, rest = 0;
        for (Map.Entry<Component, Integer> e : namen.entrySet()) {
            if (i >= NOG_MAX) {
                rest += e.getValue();
                continue;
            }
            uit.append(i++ > 0 ? ", " : "").append(e.getKey());
            if (e.getValue() > 1) {
                uit.append(" (" + e.getValue() + "x)");
            }
        }
        if (rest > 0) {
            uit.append(" +" + rest);
        }
        return Component.translatable("vadsrijk.vondst.nog", uit);
    }

    /** The place name of one spot; without its own name: the objective's area. */
    static Component plekNaam(Quest.Doel d, String id) {
        String k = VondstLook.plekKey(d.doel(), id);
        return Language.getInstance().has(k) ? Component.translatable(k) : gebiedNaam(d);
    }

    /** Has this player looked long enough for the exact spot of a puzzle? */
    static boolean hulp(ServerPlayer p, String doel) {
        long nu = p.level().getGameTime();
        long sinds = LAATST.computeIfAbsent(p.getUUID(), u -> new ConcurrentHashMap<>()).computeIfAbsent(doel, k -> nu);
        return nu - sinds >= PUZZEL_HULP;
    }

    // ---- the tick: objects to the client, riders -------------------------------------------------------------------------------------

    public static void tick(MinecraftServer server) {
        if (server.getTickCount() % 10 != 3) {
            return;
        }
        ServerLevel sl = Vadsrijk.level(server);
        if (sl == null) {
            return;
        }
        for (ServerPlayer p : sl.players()) {
            if (p.isSpectator() || RijkScenes.bezig(p)) {
                continue;
            }
            sync(p, sl, server.getTickCount() % 100 == 3);   // (sent again every 5 s: the client forgets its marks outside the Vadsrijk)
            if (p.isPassenger()) {
                rijdend(p, sl);
            }
        }
    }

    @FunctionalInterface
    private interface Bezoek {
        void bezoek(Quest q, Quest.Doel d, VondstLook look, String id, BlockPos pos);
    }

    /** Every (quest, objective, spot) this player can do now. */
    private static void elk(ServerPlayer p, Bezoek b) {
        for (Quest q : Questlog.actieve(p)) {
            boolean wacht = false;   // (an earlier objective of a story-order quest is still open)
            List<Integer> vrij = List.of();   // (the group of the first open objective: those may be done in any order, so none of them waits)
            for (int i = 0; i < q.doelen().size(); i++) {
                Quest.Doel d = q.doelen().get(i);
                VondstLook look = VondstLook.van(d.doel());
                if (Questlog.doelKlaar(p, q, i)) {
                    continue;
                }
                if (look != null && (!wacht || vrij.contains(i) || SOORTEN.containsKey(d.doel()))) {
                    mist(p, d).forEach((id, pos) -> b.bezoek(q, d, look, id, pos));
                }
                if (!wacht && IN_VOLGORDE.stream().anyMatch(q.id()::startsWith)) {
                    wacht = true;
                    vrij = groepVan(q, i);
                }
            }
        }
    }

    static void sync(ServerPlayer p, ServerLevel sl, boolean altijd) {
        ListTag l = lijst(p, sl);
        CompoundTag c = new CompoundTag();
        c.put("l", l);
        CompoundTag vorige = VERSTUURD.get(p.getUUID());
        if (altijd || (vorige == null ? !l.isEmpty() : !vorige.equals(c))) {
            VERSTUURD.put(p.getUUID(), c);
            VondstPayloads.stuur(p, c);
        }
    }

    /** What this player sees now (also for tests): the targets of the active quests + the {@link #altijd} marks near them. */
    public static ListTag lijst(ServerPlayer p, ServerLevel sl) {
        ListTag l = new ListTag();
        elk(p, (q, d, look, id, pos) -> {
            if (pos.distToCenterSqr(p.position()) > ZICHT * ZICHT) {
                return;
            }
            Soort s = SOORTEN.get(d.doel());
            l.add(ding(sl, d.doel(), look, id, pos, s != null && s.vind() != null && !look.vanzelf()));
        });
        ALTIJD.forEach((doel, a) -> {
            VondstLook look = VondstLook.van(doel);
            if (look != null) {
                a.plekken().apply(p).forEach((id, pos) -> {
                    if (pos.distToCenterSqr(p.position()) <= ALTIJD_ZICHT * ALTIJD_ZICHT) {
                        CompoundTag t = ding(sl, doel, look, id, pos, a.klik() != null);
                        t.putBoolean("altijd", true);
                        l.add(t);
                    }
                });
            }
        });
        return l;
    }

    private static CompoundTag ding(ServerLevel sl, String doel, VondstLook look, String id, BlockPos pos, boolean klik) {
        CompoundTag t = new CompoundTag();
        t.putString("doel", doel);
        t.putString("id", id);
        t.putBoolean("klik", klik);
        Vec3 v = plaats(sl, look, id, pos);
        t.putDouble("x", v.x);
        t.putDouble("y", v.y);
        t.putDouble("z", v.z);
        look.schrijf(t, id);
        return t;
    }

    /** Where the object stands (before its own dx/hoog/dz): on the floor of its column, or exactly at the spot. */
    static Vec3 plaats(ServerLevel sl, VondstLook look, String id, BlockPos pos) {
        double y = look.opGrond(id) && sl.isLoaded(pos) ? Npcs.vloer(sl, pos) : pos.getY();
        return new Vec3(pos.getX() + 0.5, y, pos.getZ() + 0.5);
    }

    /** Close enough to click: to the spot or to the object itself (a poster may hang up to 5 blocks beside its spot). */
    private static boolean inBereik(ServerPlayer p, ServerLevel sl, VondstLook look, String id, BlockPos b) {
        Vec3 v = plaats(sl, look, id, b);
        double r = BEREIK * BEREIK;
        return p.getEyePosition().distanceToSqr(v) <= r || p.getEyePosition().distanceToSqr(v.add(look.verschuiving(id))) <= r;
    }

    private static void rijdend(ServerPlayer p, ServerLevel sl) {
        List<Runnable> doe = new ArrayList<>();
        elk(p, (q, d, look, id, pos) -> {
            Soort s = SOORTEN.get(d.doel());
            if (s != null && s.vind() != null && !look.vanzelf() && NpcHaken.bij(p, pos, RIJDEND, 4)) {
                doe.add(() -> vind(p, sl, q, d, s, id, pos));
            }
        });
        if (!doe.isEmpty()) {
            doe.get(0).run();   // (one a round: a find may open its own little scene)
        }
    }

    // ---- picking up ------------------------------------------------------------------------------------------------------------------

    /** The client clicked an object. True when it was picked up. */
    public static boolean pak(ServerPlayer p, String doel, String id) {
        // (no RijkScenes.bezig check: that is also true while a title card is shown, e.g. on entering an area, and a click would silently fail)
        if (!(p.level() instanceof ServerLevel sl) || p.isSpectator()) {
            return false;
        }
        Soort s = SOORTEN.get(doel);
        VondstLook look = VondstLook.van(doel);
        Altijd a = ALTIJD.get(doel);
        if (a != null && a.klik() != null && look != null) {
            BlockPos b = a.plekken().apply(p).get(id);
            if (b == null || p.getEyePosition().distanceToSqr(plaats(sl, look, id, b)) > BEREIK * BEREIK) {
                return false;
            }
            a.klik().vind(p, sl, id, b);
            return true;
        }
        if (s == null || s.vind() == null || look == null || look.vanzelf()) {
            return false;
        }
        for (Quest q : Questlog.actieve(p)) {
            for (int i = 0; i < q.doelen().size(); i++) {
                Quest.Doel d = q.doelen().get(i);
                BlockPos b = d.doel().equals(doel) && !Questlog.doelKlaar(p, q, i) ? s.mist().apply(p).get(id) : null;
                if (b != null && inBereik(p, sl, look, id, b)) {
                    vind(p, sl, q, d, s, id, b);
                    return true;
                }
            }
        }
        return false;
    }

    private static void vind(ServerPlayer p, ServerLevel sl, Quest q, Quest.Doel d, Soort s, String id, BlockPos b) {
        s.vind().vind(p, sl, id, b);
        gevonden(p, q, d);
        sync(p, sl, true);
    }

    /** Something of this objective was found: the puzzle clock starts again, and what is left comes on screen. */
    public static void gevonden(ServerPlayer p, Quest q, Quest.Doel d) {
        LAATST.computeIfAbsent(p.getUUID(), u -> new ConcurrentHashMap<>()).put(d.doel(), p.level().getGameTime());
        int i = q.doelen().indexOf(d), n = i < 0 ? 0 : Questlog.waarde(p, q, i);
        VondstLook look = VondstLook.van(d.doel());
        MutableComponent t = Component.translatable("vadsrijk.vondst.gevonden", Component.translatable(q.titelKey()), n, d.n());
        Component nog = look != null && look.puzzel() ? null : n < d.n() ? nog(d, new ArrayList<>(mist(p, d).entrySet())) : i < 0 ? null : nogGroep(p, q, i);
        if (nog != null) {
            t.append(" ").append(nog);
        }
        p.sendOverlayMessage(t.withStyle(ChatFormatting.LIGHT_PURPLE));
    }

    /** Logged out: forget. */
    public static void vergeet(UUID id) {
        LAATST.remove(id);
        VERSTUURD.remove(id);
    }

    /** (tests) every registered objective. */
    public static Map<String, Soort> alle() {
        return Map.copyOf(SOORTEN);
    }
}
