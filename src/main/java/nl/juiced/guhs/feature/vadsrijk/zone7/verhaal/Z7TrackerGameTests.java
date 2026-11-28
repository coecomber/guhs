package nl.juiced.guhs.feature.vadsrijk.zone7.verhaal;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;
import nl.juiced.guhs.feature.vadsrijk.niemandsland.NlPlekken;
import nl.juiced.guhs.feature.vadsrijk.npc.Quest;
import nl.juiced.guhs.feature.vadsrijk.npc.QuestStap;
import nl.juiced.guhs.feature.vadsrijk.npc.Questlog;
import nl.juiced.guhs.feature.vadsrijk.npc.Quests;
import nl.juiced.guhs.feature.vadsrijk.questrobot.QuestRobot;
import nl.juiced.guhs.feature.vadsrijk.zone6.verhaal.Z6VerhaalPlekken;
import nl.juiced.guhs.gametest.GuhMockPlayer;
import nl.juiced.guhs.gametest.GuhTest;

/**
 * Round 3 quest audit of zone 7 (like zone5/verhaal/Z5TrackerGameTests): every step of every zone-7 quest (go to the giver, each
 * objective with the earlier ones done, the hand-in), seen from every quest spot and NPC spot, points to a reachable place: in
 * Vadswatt for a player in Vadswatt; in no-man's-land or Vadswatt for the little quests of no-man's-land; from the Zijdeland north
 * on foot (never zone 6's airship). Plus the quest robot plays zones 1-7 and every zone-7 quest must be done, with a sane level.
 * The routes only run for players in the Vadsrijk: the mock player is listed in {@link QuestStap#TEST_IN_RIJK}.
 */
public class Z7TrackerGameTests {
    private static final String B = "vadsrijk_z7_tracker";

    private static boolean vadswatt(BlockPos b) {
        return Z7VerhaalPlekken.zone7(b.getX() + 0.5, b.getY(), b.getZ() + 0.5);
    }

    /** The north of the mainland reached on foot from the Zijdeland: no-man's-land 6-7 or zone 7. */
    private static boolean noord(BlockPos b) {
        return vadswatt(b) || NlPlekken.tussen67(b.getX() + 0.5, b.getY(), b.getZ() + 0.5);
    }

    private static void zet(ServerPlayer p, Quest q, int status, int[] v) {
        CompoundTag qs = Questlog.data(p).getCompoundOrEmpty("q");
        Questlog.data(p).put("q", qs);
        CompoundTag t = new CompoundTag();
        t.putInt("s", status);
        if (v != null) {
            t.putIntArray("v", v);
        }
        qs.put(q.id(), t);
    }

    private static ServerPlayer speler(GameTestHelper helper) {
        ServerPlayer p = GuhMockPlayer.of(helper);
        Questlog.wisAlles(p);
        zet(p, Quests.van("hq05_klodderreus"), Questlog.KLAAR, null);
        QuestStap.TEST_IN_RIJK.add(p.getUUID());
        return p;
    }

    private static QuestStap stapOp(ServerPlayer p, Quest q, BlockPos b) {
        double ox = p.getX(), oy = p.getY(), oz = p.getZ();
        p.setPos(b.getX() + 0.5, b.getY(), b.getZ() + 0.5);
        try {
            return QuestStap.van(p, q);
        } finally {
            p.setPos(ox, oy, oz);
        }
    }

    /** Walks every step of the quests {@code welke} from every spot in {@code sta}; a target failing {@code goed} is reported. */
    private static List<String> loop(ServerPlayer p, Predicate<Quest> welke, Map<String, BlockPos> sta, Predicate<BlockPos> goed, int[] stappen) {
        List<String> fout = new ArrayList<>();
        for (Quest q : Quests.alle().values()) {
            if (!welke.test(q)) {
                continue;
            }
            for (int i = -1; i <= q.doelen().size(); i++) {
                if (i < 0) {
                    Questlog.vergeet(p, q.id());
                } else {
                    int[] v = new int[q.doelen().size()];
                    for (int j = 0; j < i; j++) {
                        v[j] = q.doelen().get(j).n();
                    }
                    zet(p, q, Questlog.ACTIEF, v);
                }
                stappen[0]++;
                for (Map.Entry<String, BlockPos> e : sta.entrySet()) {
                    QuestStap s = stapOp(p, q, e.getValue());
                    if (s.doel() != null && !goed.test(s.doel())) {
                        fout.add(q.id() + " step " + i + " from " + e.getKey() + " " + e.getValue().toShortString() + " -> " + s.doel().toShortString());
                    }
                }
                Questlog.vergeet(p, q.id());
            }
        }
        return fout;
    }

    private static String eerste(List<String> fout) {
        return fout.size() + " wrong targets: " + fout.subList(0, Math.min(12, fout.size()));
    }

    @GuhTest(template = "empty", batch = B, timeoutTicks = 400)
    public static void elkeStapBlijftInVadswatt(GameTestHelper helper) {
        ServerPlayer p = speler(helper);
        try {
            Map<String, BlockPos> sta = new LinkedHashMap<>();
            Z7VerhaalPlekken.POI.forEach((id, b) -> {
                if (vadswatt(b)) {
                    sta.put("poi " + id, b);
                }
            });
            Z7VerhaalPlekken.NPC.forEach((id, b) -> sta.put("npc " + id, b));
            helper.assertTrue(sta.size() > 100, "stand spots in Vadswatt: " + sta.size());
            int[] n = {0};
            List<String> fout = loop(p, q -> q.id().startsWith("z7_") && !q.id().startsWith("z7_nl_"), sta, Z7TrackerGameTests::vadswatt, n);
            helper.assertTrue(n[0] > 100, "walked the steps of the zone-7 quests: " + n[0]);
            helper.assertTrue(fout.isEmpty(), "from Vadswatt: " + eerste(fout));
        } finally {
            Questlog.wisAlles(p);
            QuestStap.TEST_IN_RIJK.remove(p.getUUID());
        }
        helper.succeed();
    }

    @GuhTest(template = "empty", batch = B, timeoutTicks = 400)
    public static void niemandslandStappen(GameTestHelper helper) {
        ServerPlayer p = speler(helper);
        try {
            Map<String, BlockPos> sta = new LinkedHashMap<>();
            NlPlekken.POI.forEach((id, b) -> sta.put("poi " + id, b));
            NlPlekken.NPC.forEach((id, b) -> {
                if (NlPlekken.tussen67(b.getX() + 0.5, b.getY(), b.getZ() + 0.5)) {
                    sta.put("npc " + id, b);   // (two travellers rest at campfires on other mainland roads)
                }
            });
            for (BlockPos b : sta.values()) {
                helper.assertTrue(NlPlekken.tussen67(b.getX() + 0.5, b.getY(), b.getZ() + 0.5), "a no-man's-land spot outside every zone box: " + b);
            }
            int[] n = {0};
            List<String> fout = loop(p, q -> q.id().startsWith("z7_nl_"), sta, Z7TrackerGameTests::noord, n);
            helper.assertTrue(n[0] >= 6 * 2, "walked the no-man's-land quests: " + n[0]);
            helper.assertTrue(fout.isEmpty(), "in no-man's-land: " + eerste(fout));
        } finally {
            Questlog.wisAlles(p);
            QuestStap.TEST_IN_RIJK.remove(p.getUUID());
        }
        helper.succeed();
    }

    /** From the Zijdeland the way to Vadswatt and no-man's-land is on foot, north over the bridge (never zone 6's airship). */
    @GuhTest(template = "empty", batch = B, timeoutTicks = 400)
    public static void vanuitHetZijdelandTeVoet(GameTestHelper helper) {
        ServerPlayer p = speler(helper);
        try {
            Map<String, BlockPos> sta = new LinkedHashMap<>();
            for (String id : List.of("z6_moederoase", "z6_westpoort", "z6_plein", "z6_zoutvlakte")) {
                BlockPos b = Z6VerhaalPlekken.poi(id);
                if (b != null) {
                    sta.put("z6 " + id, b);
                }
            }
            helper.assertTrue(sta.size() == 4, "zone-6 spots: " + sta.size());
            int[] n = {0};
            List<String> fout = loop(p, q -> q.id().startsWith("z7_"), sta, Z7TrackerGameTests::noord, n);
            helper.assertTrue(fout.isEmpty(), "from the Zijdeland: " + eerste(fout));
        } finally {
            Questlog.wisAlles(p);
            QuestStap.TEST_IN_RIJK.remove(p.getUUID());
        }
        helper.succeed();
    }

    /** The quest robot plays zones 1-7 through the real engine: every zone-7 quest (incl. no-man's-land) must be done. */
    @GuhTest(template = "empty", batch = B + "_robot", timeoutTicks = 1200)
    public static void robotSpeeltVadswatt(GameTestHelper helper) {
        ServerPlayer p = GuhMockPlayer.of(helper);
        nl.juiced.guhs.feature.vadsrijk.niemandsland.NlHaken.TEST_RIJDT.add(p.getUUID());   // (the Pluimguh-stal track: "on your Pluimguh")
        try {
            QuestRobot.Rapport r = QuestRobot.speel(p, 7);
            int z7 = 0, gehaald = 0;
            StringBuilder vast = new StringBuilder();
            for (QuestRobot.Uitslag u : r.quests.values()) {
                if (u.zone != 7 && !nl.juiced.guhs.feature.vadsrijk.voltooiing.ZoneBoeken.NL_ZONE6.contains(u.quest)) {   // (+ the 7 NL quests on zone 6's gate)
                    continue;
                }
                z7++;
                if (u.status.equals("gehaald")) {
                    gehaald++;
                } else {
                    vast.append(' ').append(u.quest).append('=').append(u.status).append('[').append(u.stap).append("](").append(u.waarom).append(')');
                }
                if (!u.problemen.isEmpty()) {
                    com.mojang.logging.LogUtils.getLogger().warn("Z7 robot {}: {}", u.quest, u.problemen);
                }
            }
            int lv = Spelers.level(p);
            com.mojang.logging.LogUtils.getLogger().info("Z7 robot: zone 7 {}/{} done, level at the end {}{}", gehaald, z7, lv, vast);
            helper.assertTrue(z7 >= 44 && gehaald == z7, "every zone-7 quest done by the robot: " + gehaald + "/" + z7 + vast);
            helper.assertTrue(lv < 90, "nobody near 100 after zone 7: level " + lv);
        } finally {
            nl.juiced.guhs.feature.vadsrijk.niemandsland.NlHaken.TEST_RIJDT.remove(p.getUUID());
            Questlog.wisAlles(p);
        }
        helper.succeed();
    }

    /** The Pluimguh-stal: the training track only counts on your Pluimguh; the reward waits (flag) when the mounts slice is absent. */
    @GuhTest(template = "empty", batch = B)
    public static void pluimguhstal(GameTestHelper helper) {
        ServerPlayer p = speler(helper);
        java.util.function.BiConsumer<ServerPlayer, String> training = nl.juiced.guhs.feature.vadsrijk.npc.QuestMotor.ACTIES.remove("nl_pluimguh");
        try {
            Quest baan = Quests.van("z7_nl_pluim2"), keuring = Quests.van("z7_nl_pluim3");
            helper.assertTrue(baan != null && keuring != null && keuring.actieKlaar().contains("nl_pluimguh:training"), "the stable's quests and reward");
            Questlog.neemAan(p, baan);
            BlockPos paal = NlPlekken.poi("z7_nl_baan_1");
            double ox = p.getX(), oy = p.getY(), oz = p.getZ();
            p.setPos(paal.getX() + 0.5, paal.getY(), paal.getZ() + 0.5);
            nl.juiced.guhs.feature.vadsrijk.niemandsland.NlHaken.stap(p, helper.getLevel());
            helper.assertTrue(!Questlog.doelKlaar(p, baan, 0), "walking past the post does not count");
            nl.juiced.guhs.feature.vadsrijk.niemandsland.NlHaken.TEST_RIJDT.add(p.getUUID());
            nl.juiced.guhs.feature.vadsrijk.niemandsland.NlHaken.stap(p, helper.getLevel());
            p.setPos(ox, oy, oz);
            helper.assertTrue(Questlog.doelKlaar(p, baan, 0), "on the Pluimguh it counts");
            nl.juiced.guhs.feature.vadsrijk.npc.QuestMotor.doeActie(p, keuring.actieKlaar(), null);
            helper.assertTrue(Questlog.vlag(p, "nl_pluimguh_wacht"), "without the mounts slice the training waits (flag)");
        } finally {
            if (training != null) {
                nl.juiced.guhs.feature.vadsrijk.npc.QuestMotor.ACTIES.put("nl_pluimguh", training);
            }
            nl.juiced.guhs.feature.vadsrijk.niemandsland.NlHaken.TEST_RIJDT.remove(p.getUUID());
            Questlog.zetVlag(p, "nl_pluimguh_wacht", false);
            Questlog.wisAlles(p);
            QuestStap.TEST_IN_RIJK.remove(p.getUUID());
        }
        helper.succeed();
    }
}
