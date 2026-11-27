package nl.juiced.guhs.feature.vadsrijk.npc;

import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;
import nl.juiced.guhs.gametest.GuhMockPlayer;
import nl.juiced.guhs.gametest.GuhTest;

/**
 * 1.11 revamp: the login migration of the zone-5/6 main lines (10 -> 5 steps, {@link HoofdlijnMigratie}). Old save states of every
 * kind (merged step running, the gone first part running, between the two old steps, both done, an old main step that is a side
 * quest now) end up valid, nothing twice, the reward of a merged step minus what its first part already paid, and only once.
 */
public class HoofdlijnMigratieGameTests {
    private static final String B = "vadsrijk_hoofdlijn_migratie";

    @GuhTest(template = "empty", batch = B)
    public static void oudeVoortgangGaatMee(GameTestHelper helper) {
        ServerPlayer p = GuhMockPlayer.of(helper);
        Questlog.wisAlles(p);
        // zone 5: hq02 done + hq03 running (talked to Veerkracht); hq06 running; hq09 done, hq10 not taken; Soepkeuken (now side) running
        zet(p, "z5_hq02_verraad", Questlog.KLAAR, null);
        zet(p, "z5_hq03_mol", Questlog.ACTIEF, new int[] {1, 0, 0});
        zet(p, "z5_hq06_verhoren", Questlog.ACTIEF, new int[] {1, 0});
        zet(p, "z5_hq09_slaaplied", Questlog.KLAAR, null);
        zet(p, "z5_hq04_soep", Questlog.ACTIEF, new int[] {1, 2, 0, 0});
        // zone 6: hq01 + hq02 done; hq03 done + hq04 running
        zet(p, "z6_hq01_land", Questlog.KLAAR, null);
        zet(p, "z6_hq02_karavaan", Questlog.KLAAR, null);
        zet(p, "z6_hq03_duinen", Questlog.KLAAR, null);
        zet(p, "z6_hq04_sultane", Questlog.ACTIEF, new int[] {1, 0, 1, 0});
        int n = HoofdlijnMigratie.migreer(p);
        helper.assertTrue(n == 5, "five merged steps touched: " + n);
        for (String weg : new String[] {"z5_hq02_verraad", "z5_hq06_verhoren", "z5_hq09_slaaplied", "z6_hq01_land", "z6_hq03_duinen"}) {
            helper.assertTrue(Questlog.status(p, weg) == 0 && Quests.van(weg) == null, weg + ": gone from the data and the save");
            helper.assertTrue(Questlog.map(p, HoofdlijnMigratie.BEWAAR).contains(weg), weg + ": the old entry is kept aside");
        }
        // merged step running: the first part's objectives done in front, the old progress behind them, the paid part remembered
        v(helper, p, "z5_hq03_mol", new int[] {1, 1, 1, 1, 0, 0});
        CompoundTag t = Questlog.quests(p).getCompoundOrEmpty("z5_hq03_mol");
        helper.assertTrue(t.getLongOr(HoofdlijnMigratie.AL_XP, 0L) == 3060 && t.getLongOr(HoofdlijnMigratie.AL_MUNTEN, 0L) == 12000,
                "hq03: hq02's xp + coins are remembered");
        // the gone first part running: same progress, nothing paid yet
        v(helper, p, "z5_hq07_bewijsbord", new int[] {1, 0, 0, 0});
        helper.assertTrue(!Questlog.quests(p).getCompoundOrEmpty("z5_hq07_bewijsbord").contains(HoofdlijnMigratie.AL_XP), "hq07: nothing paid yet");
        // between the two old steps: the merged step starts with the first part done (and hq09's loot roll is not rolled again)
        v(helper, p, "z5_hq10_stormrand", new int[] {1, 1, 0, 0, 0, 0});
        helper.assertTrue(Questlog.quests(p).getCompoundOrEmpty("z5_hq10_stormrand").getBooleanOr(HoofdlijnMigratie.AL_LOOT, false), "hq10: no 2nd epic roll");
        // an old main step that is a side quest now: untouched
        v(helper, p, "z5_hq04_soep", new int[] {1, 2, 0, 0});
        helper.assertTrue(Quests.van("z5_hq04_soep").soort() == Quest.Soort.ZIJ, "Soepkeuken is a side quest now");
        // zone 6: both done stays done; merged step running
        helper.assertTrue(Questlog.klaar(p, "z6_hq02_karavaan"), "z6 step 1 stays done");
        v(helper, p, "z6_hq04_sultane", new int[] {1, 1, 1, 1, 1, 1, 1, 0, 1, 0});
        // the main line goes on from here: step 3 of zone 5 is offered (step 2 is still running, so not yet), z5 step 2's side quests wait
        helper.assertTrue(!Questlog.beschikbaar(p, Quests.van("z5_hq07_bewijsbord")), "step 3 is running already (not offered again)");
        // only once
        helper.assertTrue(HoofdlijnMigratie.migreer(p) == 0, "a second login changes nothing");
        v(helper, p, "z5_hq03_mol", new int[] {1, 1, 1, 1, 0, 0});
        Questlog.wisAlles(p);
        helper.succeed();
    }

    /** The reward of a merged step: minus what the gone part paid (a player without the old part gets the whole reward). */
    @GuhTest(template = "empty", batch = B)
    public static void nietDubbelBetaald(GameTestHelper helper) {
        ServerPlayer oud = GuhMockPlayer.of(helper), nieuw = GuhMockPlayer.of(helper);
        Quest q = Quests.van("z5_hq03_mol");
        for (ServerPlayer p : new ServerPlayer[] {oud, nieuw}) {
            Questlog.wisAlles(p);
            Spelers.zetLevel(p, 56);
        }
        zet(oud, "z5_hq02_verraad", Questlog.KLAAR, null);
        zet(oud, "z5_hq03_mol", Questlog.ACTIEF, new int[] {1, 1, 1});
        HoofdlijnMigratie.migreer(oud);
        Questlog.neemAan(nieuw, q);
        long a0 = Spelers.data(oud).generiekXp, b0 = Spelers.data(nieuw).generiekXp;
        Questlog.voltooi(oud, q);
        Questlog.voltooi(nieuw, q);
        long a = Spelers.data(oud).generiekXp - a0, b = Spelers.data(nieuw).generiekXp - b0;
        helper.assertTrue(a > 0 && b > a, "the old player gets only the rest of the merged reward: " + a + " < " + b);
        helper.assertTrue(Questlog.klaar(oud, q.id()) && !Questlog.quests(oud).getCompoundOrEmpty(q.id()).contains(HoofdlijnMigratie.AL_XP),
                "handed in: the remembered payment is gone with the old entry");
        for (ServerPlayer p : new ServerPlayer[] {oud, nieuw}) {
            Questlog.wisAlles(p);
        }
        helper.succeed();
    }

    private static void zet(ServerPlayer p, String id, int s, int[] v) {
        CompoundTag t = new CompoundTag();
        t.putInt("s", s);
        if (v != null) {
            t.putIntArray("v", v);
        }
        Questlog.quests(p).put(id, t);
    }

    private static void v(GameTestHelper helper, ServerPlayer p, String id, int[] verwacht) {
        CompoundTag t = Questlog.quests(p).getCompoundOrEmpty(id);
        int[] v = t.getIntArray("v").orElse(new int[0]);
        helper.assertTrue(t.getIntOr("s", 0) == Questlog.ACTIEF && java.util.Arrays.equals(v, verwacht),
                id + ": active with " + java.util.Arrays.toString(verwacht) + ", got s=" + t.getIntOr("s", 0) + " " + java.util.Arrays.toString(v));
    }
}
