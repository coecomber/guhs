package nl.juiced.guhs.feature.guhscape.quest;

import static nl.juiced.guhs.feature.guhscape.quest.GsQT.T;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import javax.annotation.Nullable;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import nl.juiced.guhs.feature.guhscape.bericht.GsBericht;
import nl.juiced.guhs.feature.guhscape.kern.GsKern;

/**
 * The quest system of Guhscape (MECHANIEK 13), server side: the registered quests and every player's progress, quest points,
 * the followed quest, rewards, and keeping the client's quest list + tracker up to date.
 * <p><b>API</b> (for quests here and for other slices, e.g. the Guhschool tutorial):
 * <ul>
 *   <li>{@link #registreer(GsQuest)} once at start-up (a {@link GsStappenQuest} for a plain row of steps);</li>
 *   <li>{@link #status}, {@link #stap}, {@link #teller} / {@link #zetTeller} / {@link #telOp} (named counters per quest), {@link #vlag};</li>
 *   <li>{@link #start} (status bezig, step 1, chat line "Je hebt een quest gestart"), {@link #zetStap}, {@link #klaar} (rewards,
 *   quest points, the "Quest voltooid!" scroll, a jingle), {@link #reset};</li>
 *   <li>{@link #questPunten}, {@link #eisenVoldaan}, {@link #volg}.</li>
 * </ul>
 * Everything that changes progress marks the player; once per game tick the client gets the new state (only when it changed).
 */
public final class GsQuests {
    private static final Map<String, GsQuest> QUESTS = Collections.synchronizedMap(new LinkedHashMap<>());
    /** The last state sent per player (resent only when different). */
    private static final Map<UUID, GsQuestPayloads.Staat> VERSTUURD = new ConcurrentHashMap<>();
    public static final Component VOLTOOID = T("dagboek.voltooid", "QUEST VOLTOOID!");

    private GsQuests() {
    }

    // =====================================================================================================================
    // registry
    // =====================================================================================================================

    public static void registreer(GsQuest q) {
        QUESTS.put(q.id, q);
    }

    @Nullable
    public static GsQuest quest(String id) {
        return QUESTS.get(id);
    }

    public static Collection<GsQuest> alle() {
        synchronized (QUESTS) {
            return List.copyOf(QUESTS.values());
        }
    }

    // =====================================================================================================================
    // progress
    // =====================================================================================================================

    private static CompoundTag tag(ServerPlayer p, String id) {
        return GsQuestData.van(p).quest(id);
    }

    public static GsQuestStatus status(ServerPlayer p, String id) {
        GsQuestData d = GsQuestData.van(p);
        return d.heeft(id) ? GsQuestStatus.van(d.quest(id).getIntOr("s", 0)) : GsQuestStatus.NIET_BEGONNEN;
    }

    /** The step (0 = not started; the quest decides what 1, 2... mean). */
    public static int stap(ServerPlayer p, String id) {
        GsQuestData d = GsQuestData.van(p);
        return d.heeft(id) ? d.quest(id).getIntOr("st", 0) : 0;
    }

    public static int teller(ServerPlayer p, String id, String sleutel) {
        GsQuestData d = GsQuestData.van(p);
        return d.heeft(id) ? d.quest(id).getCompoundOrEmpty("t").getIntOr(sleutel, 0) : 0;
    }

    public static boolean vlag(ServerPlayer p, String id, String sleutel) {
        return teller(p, id, sleutel) != 0;
    }

    public static void zetTeller(ServerPlayer p, String id, String sleutel, int n) {
        CompoundTag q = tag(p, id);
        CompoundTag t = q.getCompoundOrEmpty("t");
        t.putInt(sleutel, n);
        q.put("t", t);
    }

    /** Adds {@code n} and returns the new value. */
    public static int telOp(ServerPlayer p, String id, String sleutel, int n) {
        int v = teller(p, id, sleutel) + n;
        zetTeller(p, id, sleutel, v);
        return v;
    }

    /** Starts a quest (only from "not started"): step 1, the chat line, and it becomes the followed one. */
    public static void start(ServerPlayer p, String id) {
        GsQuest q = quest(id);
        if (q == null || status(p, id) != GsQuestStatus.NIET_BEGONNEN) {
            return;
        }
        CompoundTag t = tag(p, id);
        t.putInt("s", 1);
        t.putInt("st", 1);
        GsQuestData.van(p).gevolgd = id;
        GsBericht.stuur(p, T("bericht.gestart", "Je hebt een quest gestart: %s.", q.naam()));
        p.level().playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 0.8f, 1.1f);
    }

    public static void zetStap(ServerPlayer p, String id, int stap) {
        CompoundTag t = tag(p, id);
        if (t.getIntOr("s", 0) == 0) {
            t.putInt("s", 1);
        }
        t.putInt("st", stap);
    }

    /**
     * Finishes a quest: status klaar, the rewards (items, XP, guhlden), the quest points, the chat line, the scroll and a jingle.
     * The followed quest moves on to the next one the player can do.
     */
    public static void klaar(ServerPlayer p, String id) {
        GsQuest q = quest(id);
        if (q == null || status(p, id) == GsQuestStatus.KLAAR) {
            return;
        }
        CompoundTag t = tag(p, id);
        t.putInt("s", 2);
        List<Component> lijst = new ArrayList<>();
        if (q.questPunten > 0) {
            lijst.add(q.questPunten == 1 ? T("beloning.qp1", "1 questpunt") : T("beloning.qp", "%s questpunten", q.questPunten));
        }
        for (GsQuestBeloning b : q.beloningen()) {
            b.geef(p);
            lijst.add(b.tekst());
        }
        GsQuestData d = GsQuestData.van(p);
        if (id.equals(d.gevolgd)) {
            d.gevolgd = "";
        }
        GsBericht.stuur(p, T("bericht.voltooid", "Quest voltooid: %s!", q.naam()), GsBericht.LEVEL);
        GsQuestPayloads.stuur(p, new GsQuestPayloads.Voltooid(q.naam(), q.questPunten, questPunten(p), lijst));
        p.level().playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 0.6f, 1.2f);
    }

    /** Forgets a quest (dev / tests); {@code id} null = all quests and the farm state. */
    public static void reset(ServerPlayer p, @Nullable String id) {
        GsQuestData d = GsQuestData.van(p);
        if (id == null) {
            d.quests = new CompoundTag();
            d.boer = new CompoundTag();
            d.gevolgd = "";
        } else {
            d.quests.remove(id);
            if (id.equals(d.gevolgd)) {
                d.gevolgd = "";
            }
        }
    }

    // =====================================================================================================================
    // points, requirements, following
    // =====================================================================================================================

    public static int questPunten(ServerPlayer p) {
        int n = 0;
        for (GsQuest q : alle()) {
            if (status(p, q.id) == GsQuestStatus.KLAAR) {
                n += q.questPunten;
            }
        }
        return n;
    }

    public static int maxQuestPunten() {
        int n = 0;
        for (GsQuest q : alle()) {
            n += q.questPunten;
        }
        return n;
    }

    public static boolean eisenVoldaan(ServerPlayer p, String id) {
        GsQuest q = quest(id);
        if (q == null) {
            return false;
        }
        for (GsQuestEis e : q.eisen()) {
            if (!e.voldaan(p)) {
                return false;
            }
        }
        return true;
    }

    /** Follow this quest (only one at a time; only with its requirements met, and not when it is done). */
    public static boolean volg(ServerPlayer p, String id) {
        GsQuest q = quest(id);
        if (q == null || status(p, id) == GsQuestStatus.KLAAR || !q.inLijst(p)) {
            return false;
        }
        if (!eisenVoldaan(p, id) && status(p, id) == GsQuestStatus.NIET_BEGONNEN) {
            GsBericht.stuur(p, T("bericht.eisen", "Daarvoor voldoe je nog niet aan de eisen."));
            return false;
        }
        GsQuestData.van(p).gevolgd = id;
        syncNu(p);
        return true;
    }

    /** The followed quest; when none (or it is done) the first one the player is busy with, else the first they can start. */
    @Nullable
    public static GsQuest gevolgd(ServerPlayer p) {
        GsQuestData d = GsQuestData.van(p);
        GsQuest q = d.gevolgd.isEmpty() ? null : quest(d.gevolgd);
        if (q != null && status(p, q.id) != GsQuestStatus.KLAAR && q.inLijst(p)) {
            return q;
        }
        GsQuest kies = null;
        for (GsQuest x : alle()) {
            if (!x.inLijst(p) || status(p, x.id) == GsQuestStatus.KLAAR) {
                continue;
            }
            if (status(p, x.id) == GsQuestStatus.BEZIG) {
                kies = x;
                break;
            }
            if (kies == null && eisenVoldaan(p, x.id)) {
                kies = x;
            }
        }
        d.gevolgd = kies == null ? "" : kies.id;
        return kies;
    }

    // =====================================================================================================================
    // the client's copy
    // =====================================================================================================================

    static GsQuestPayloads.Staat staat(ServerPlayer p) {
        List<GsQuestPayloads.Rij> rijen = new ArrayList<>();
        for (GsQuest q : alle()) {
            if (!q.inLijst(p)) {
                continue;
            }
            List<GsQuest.Vink> eisen = new ArrayList<>();
            boolean ok = true;
            for (GsQuestEis e : q.eisen()) {
                boolean v = e.voldaan(p);
                ok &= v;
                eisen.add(new GsQuest.Vink(e.tekst(), v));
            }
            List<Component> bel = new ArrayList<>();
            if (q.questPunten > 0) {
                bel.add(q.questPunten == 1 ? T("beloning.qp1", "1 questpunt") : T("beloning.qp", "%s questpunten", q.questPunten));
            }
            for (GsQuestBeloning b : q.beloningen()) {
                bel.add(b.tekst());
            }
            rijen.add(new GsQuestPayloads.Rij(q.id, q.naam(), q.groep(), status(p, q.id).ordinal(), q.questPunten, ok, eisen, q.dagboek(p), bel));
        }
        GsQuest g = gevolgd(p);
        GsQuest.Tracker t = g == null ? null : g.tracker(p);
        return new GsQuestPayloads.Staat(questPunten(p), maxQuestPunten(), g == null ? "" : g.id, rijen, t);
    }

    /** Sends the state now (whether it changed or not). */
    public static void syncNu(ServerPlayer p) {
        GsQuestPayloads.Staat s = staat(p);
        VERSTUURD.put(p.getUUID(), s);
        GsQuestPayloads.stuur(p, s);
    }

    /** Once per game tick (12 MC ticks): every player in Guhscape whose quest state changed gets it. */
    static void tick(MinecraftServer server) {
        if (server.getTickCount() % 12 != 5) {
            return;
        }
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            if (!GsKern.isInGuhscape(p)) {
                continue;
            }
            GsQuestPayloads.Staat s = staat(p);
            if (!s.equals(VERSTUURD.get(p.getUUID()))) {
                VERSTUURD.put(p.getUUID(), s);
                GsQuestPayloads.stuur(p, s);
            }
        }
    }

    static void vergeet(UUID speler) {
        VERSTUURD.remove(speler);
    }
}
