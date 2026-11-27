package nl.juiced.guhs.feature.vadsrijk.npc;

import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/**
 * 1.11 revamp (VASTELAND_REVAMP ronde 1-3): the main lines of Hoogvads (zone 5) and the Zijdeland (zone 6) went from 10 to 5 steps.
 * A merged step keeps the id of the LAST old quest in it, and its objectives are the old quests' objectives in story order
 * (tools/features/vadsrijk_t_z5verhaal.py / vadsrijk_u_z6verhaal.py, HQ_SAMEN). The old steps that became side quests (z5 hq04/hq05,
 * z6 hq05-07) keep their ids, so nothing changes for them. This moves the progress of the quests that are gone, once per player at
 * login (the same moment as the 1.10.4 craft-step catch-up {@code AmbachtVerhaal.bijwerken}, which runs a few seconds later and
 * already sees the new state):
 * <ul>
 *   <li>the merged step done: stays done (the gone part is only cleaned up);</li>
 *   <li>the merged step active (so the gone first part was done): its progress moves behind the first part's objectives, which count
 *       as done;</li>
 *   <li>the gone first part active: it becomes the merged step with the same progress (later objectives open);</li>
 *   <li>the gone first part done, the merged step not taken yet (between the two old steps): the merged step starts with the first
 *       part's objectives done;</li>
 *   <li>never paid twice: what the gone first part already paid (its xp, coins, loot roll) is remembered in the merged step ("al_*")
 *       and taken off its reward at hand-in ({@link Questlog#voltooi}).</li>
 * </ul>
 * The old entries are kept under {@code extra("npc").migratie_111} (for a look or a manual roll-back).
 */
public final class HoofdlijnMigratie {
    /** Set once per player when the migration ran (also for players who never came near zone 5: nothing to move). */
    public static final String VLAG = "migratie_111_hoofdlijn";
    public static final String BEWAAR = "migratie_111";
    public static final String AL_XP = "al_xp", AL_MUNTEN = "al_munten", AL_LOOT = "al_loot";

    /** One gone quest: its id, how many objectives it had, and what it paid (json xp before the runtime factors, coins, a loot roll). */
    public record Weg(String id, int doelen, long xp, long munten, boolean loot) {
    }

    /** A merged step: its id (= the old second quest) and the gone first quest. */
    public record Samen(String nieuw, Weg weg) {
    }

    /** Must match HQ_SAMEN in the generators (and the old data of origin/main 1.10.23). */
    public static final List<Samen> SAMEN = List.of(
            new Samen("z5_hq03_mol", new Weg("z5_hq02_verraad", 3, 3060, 12000, false)),
            new Samen("z5_hq07_bewijsbord", new Weg("z5_hq06_verhoren", 2, 3250, 14000, false)),
            new Samen("z5_hq10_stormrand", new Weg("z5_hq09_slaaplied", 2, 3320, 24000, true)),
            new Samen("z6_hq02_karavaan", new Weg("z6_hq01_land", 4, 6130, 26000, false)),
            new Samen("z6_hq04_sultane", new Weg("z6_hq03_duinen", 6, 6300, 27000, false)));

    private HoofdlijnMigratie() {
    }

    static void registreer() {
        // (LOW: after the player's data attachment is there and the other login listeners set up; synchronous, so no hook ever sees an
        // old progress array against the new objective list)
        NeoForge.EVENT_BUS.addListener(EventPriority.LOW, (PlayerEvent.PlayerLoggedInEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer p) {
                migreer(p);
            }
        });
    }

    /** Runs the migration for this player once. Returns how many merged steps changed (0 = nothing to do or already done). */
    public static int migreer(ServerPlayer p) {
        CompoundTag d = Questlog.data(p);
        if (d.getBooleanOr(VLAG, false)) {
            return 0;
        }
        int n = 0;
        for (Samen s : SAMEN) {
            if (een(p, s)) {
                n++;
            }
        }
        d.putBoolean(VLAG, true);
        if (n > 0) {
            p.sendSystemMessage(Component.translatable("vadsrijk.npc.migratie_111").withStyle(ChatFormatting.LIGHT_PURPLE));
            NpcMarkers.vies(p);
        }
        return n;
    }

    /** One merged step. True when something changed in the quest data. */
    static boolean een(ServerPlayer p, Samen s) {
        CompoundTag q = Questlog.quests(p);
        CompoundTag oudA = q.getCompoundOrEmpty(s.weg().id()), oudB = q.getCompoundOrEmpty(s.nieuw());
        int sA = oudA.getIntOr("s", 0), sB = oudB.getIntOr("s", 0);
        if (sA == 0 && sB != Questlog.ACTIEF) {
            return false;   // (the gone part never started: the merged step is just the next quest, or was done the normal way)
        }
        Quest nieuw = Quests.van(s.nieuw());
        if (nieuw == null) {
            return false;
        }
        CompoundTag bewaar = Questlog.map(p, BEWAAR);
        if (sA != 0) {
            bewaar.put(s.weg().id(), oudA.copy());
        }
        if (sB != 0) {
            bewaar.put(s.nieuw(), oudB.copy());
        }
        int k = s.weg().doelen();
        CompoundTag t;
        if (sB == Questlog.KLAAR) {
            t = null;   // (both done: nothing to move)
        } else if (sB == Questlog.ACTIEF) {
            // the merged step runs with the OLD second-part progress: the first part's objectives in front, done (also when the first
            // part has no entry: a dev skip; then nothing was paid for it)
            t = oudB.copy();
            t.putIntArray("v", samen(nieuw, k, null, oudB.getIntArray("v").orElse(new int[0])));
            t.putBoolean("gemeld", false);
            korting(t, s.weg(), sA == Questlog.KLAAR);
        } else if (sA == Questlog.ACTIEF) {
            // the gone first part was running: it is the merged step now, same progress
            t = new CompoundTag();
            t.putInt("s", Questlog.ACTIEF);
            t.putIntArray("v", samen(nieuw, k, oudA.getIntArray("v").orElse(new int[0]), new int[0]));
        } else {
            // the first part done, the second not taken yet: the merged step starts with the first part done
            t = new CompoundTag();
            t.putInt("s", Questlog.ACTIEF);
            t.putIntArray("v", samen(nieuw, k, null, new int[0]));
            korting(t, s.weg(), true);
        }
        if (t != null) {
            q.put(s.nieuw(), t);
        }
        q.remove(s.weg().id());
        return true;
    }

    /**
     * The new progress array: the first k objectives from {@code eerste} (null = all done), the rest from {@code rest} (the old second
     * quest's progress, in the same order).
     */
    static int[] samen(Quest nieuw, int k, int[] eerste, int[] rest) {
        int[] v = new int[nieuw.doelen().size()];
        for (int i = 0; i < v.length; i++) {
            int n = nieuw.doelen().get(i).n();
            if (i < k) {
                v[i] = eerste == null ? n : (i < eerste.length ? Math.min(n, eerste[i]) : 0);
            } else {
                v[i] = i - k < rest.length ? Math.min(n, rest[i - k]) : 0;
            }
        }
        return v;
    }

    private static void korting(CompoundTag t, Weg w, boolean betaald) {
        if (!betaald) {
            return;
        }
        t.putLong(AL_XP, t.getLongOr(AL_XP, 0L) + w.xp());
        t.putLong(AL_MUNTEN, t.getLongOr(AL_MUNTEN, 0L) + w.munten());
        if (w.loot()) {
            t.putBoolean(AL_LOOT, true);
        }
    }

    /** (tests) forget that the migration ran for this player. */
    public static void vergeet(ServerPlayer p) {
        Questlog.data(p).remove(VLAG);
        Questlog.data(p).remove(BEWAAR);
    }
}
