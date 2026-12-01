package nl.juiced.guhs.feature.vadsrijk.zone8.verhaal;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;
import nl.juiced.guhs.feature.vadsrijk.npc.Quest;
import nl.juiced.guhs.feature.vadsrijk.npc.QuestStap;
import nl.juiced.guhs.feature.vadsrijk.npc.Questlog;
import nl.juiced.guhs.feature.vadsrijk.npc.Quests;
import nl.juiced.guhs.feature.vadsrijk.questrobot.QuestRobot;
import nl.juiced.guhs.feature.vadsrijk.zone6.verhaal.Z6VerhaalPlekken;
import nl.juiced.guhs.feature.vadsrijk.zone8.Z8Ids;
import nl.juiced.guhs.feature.vadsrijk.zonepoort.ZonePoortConfig;
import nl.juiced.guhs.gametest.GuhMockPlayer;
import nl.juiced.guhs.gametest.GuhTest;

/**
 * Zone 8's tracker (like zone 7's): every step of every quest, seen from every story spot, points inside the zone or its strip; from the
 * Zijdeland on foot. And the quest robot plays the whole zone, at level 78 and at level 60 with only Hoogvads done.
 */
public class Z8TrackerGameTests {
    private static final String B = "z8_tracker";

    private static boolean hier(BlockPos b) {
        return Z8VerhaalPlekken.hier(b.getX() + 0.5, b.getY(), b.getZ() + 0.5);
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

    private static List<String> loop(ServerPlayer p, Map<String, BlockPos> sta, Predicate<BlockPos> goed, int[] stappen) {
        List<String> fout = new ArrayList<>();
        for (Quest q : Quests.alle().values()) {
            if (!q.id().startsWith("z8_")) {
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
                    BlockPos b = e.getValue();
                    p.setPos(b.getX() + 0.5, b.getY(), b.getZ() + 0.5);
                    QuestStap s = QuestStap.van(p, q);
                    if (s.doel() == null || !goed.test(s.doel())) {
                        fout.add(q.id() + " step " + i + " from " + e.getKey() + " -> " + s.doel());
                    }
                }
                Questlog.vergeet(p, q.id());
            }
        }
        return fout;
    }

    private static void run(GameTestHelper helper, Map<String, BlockPos> sta) {
        ServerPlayer p = GuhMockPlayer.of(helper);
        double ox = p.getX(), oy = p.getY(), oz = p.getZ();
        Questlog.wisAlles(p);
        zet(p, Quests.van("hq05_klodderreus"), Questlog.KLAAR, null);
        QuestStap.TEST_IN_RIJK.add(p.getUUID());
        ZonePoortConfig.TEST = 8;
        try {
            int[] n = {0};
            List<String> fout = loop(p, sta, Z8TrackerGameTests::hier, n);
            helper.assertTrue(n[0] > 200, "walked the steps of the zone-8 quests: " + n[0]);
            helper.assertTrue(fout.isEmpty(), fout.size() + " wrong targets: " + fout.subList(0, Math.min(10, fout.size())));
        } finally {
            ZonePoortConfig.TEST = null;
            p.setPos(ox, oy, oz);
            Questlog.wisAlles(p);
            QuestStap.TEST_IN_RIJK.remove(p.getUUID());
        }
        helper.succeed();
    }

    @GuhTest(template = "empty", batch = B, timeoutTicks = 600)
    public static void elkeStapBlijftInHetRidderrijk(GameTestHelper helper) {
        Map<String, BlockPos> sta = new LinkedHashMap<>();
        Z8VerhaalPlekken.POI.forEach((id, b) -> sta.put("poi " + id, b));
        Z8VerhaalPlekken.NPC.forEach((id, b) -> sta.put("npc " + id, b));
        for (Map.Entry<String, BlockPos> e : sta.entrySet()) {
            helper.assertTrue(hier(e.getValue()), e.getKey() + " lies in the zone or its strip: " + e.getValue());
        }
        run(helper, sta);
    }

    /** From the Zijdeland you walk the Saffraanweg (never an airship away from the mainland). */
    @GuhTest(template = "empty", batch = B, timeoutTicks = 400)
    public static void vanuitHetZijdelandTeVoet(GameTestHelper helper) {
        Map<String, BlockPos> sta = new LinkedHashMap<>();
        for (String id : List.of("z6_moederoase", "z6_westpoort", "z6_plein", "z6_zoutvlakte")) {
            sta.put(id, Z6VerhaalPlekken.poi(id));
        }
        run(helper, sta);
    }

    /** ... and back: a Zijdeland or Vadswatt target seen from the Ridderrijk stays itself. */
    @GuhTest(template = "empty", batch = B, timeoutTicks = 400)
    public static void terugNaarHetVastelandTeVoet(GameTestHelper helper) {
        ServerPlayer p = GuhMockPlayer.of(helper);
        double ox = p.getX(), oy = p.getY(), oz = p.getZ();
        QuestStap.TEST_IN_RIJK.add(p.getUUID());
        try {
            BlockPos van = Z8VerhaalPlekken.poi("z8_driesprong");
            p.setPos(van.getX() + 0.5, van.getY(), van.getZ() + 0.5);
            for (BlockPos d : List.of(Z6VerhaalPlekken.poi("z6_moederoase"), Z6VerhaalPlekken.poi("z6_plein"), new BlockPos(4000, 80, -2000))) {
                helper.assertTrue(Z8Haken.teVoet(p, d), "on foot to " + d);
            }
            helper.assertTrue(!Z8Haken.teVoet(p, new BlockPos(0, 80, 0)), "zone 1 is across the sea");
        } finally {
            p.setPos(ox, oy, oz);
            QuestStap.TEST_IN_RIJK.remove(p.getUUID());
        }
        helper.succeed();
    }

    @GuhTest(template = "empty", batch = B + "_robot78", timeoutTicks = 1200)
    public static void robotOpLevel78(GameTestHelper helper) {
        robot(helper, 78);
    }

    @GuhTest(template = "empty", batch = B + "_robot60", timeoutTicks = 1200)
    public static void robotRechtstreeksVanHoogvads(GameTestHelper helper) {
        robot(helper, 60);
    }

    private static void robot(GameTestHelper helper, int level) {
        ServerPlayer p = GuhMockPlayer.of(helper);
        ZonePoortConfig.TEST = 8;
        boolean wezens = BuiltInRegistries.ENTITY_TYPE.containsKey(Identifier.parse("guhs:vr_z8_mob_bokje"));   // (the wezens slice is in this tree)
        try {
            QuestRobot.Rapport r = QuestRobot.speelZone(p, 8, level);
            int gehaald = 0, zonderWezens = 0;
            StringBuilder vast = new StringBuilder();
            List<String> problemen = new ArrayList<>();
            for (QuestRobot.Uitslag u : r.quests.values()) {
                problemen.addAll(u.problemen.stream().map(x -> u.quest + ": " + x).toList());
                if (u.status.equals("gehaald")) {
                    gehaald++;
                } else if (!wezens && u.waarom.contains("bestaat niet (entity registry)")) {
                    zonderWezens++;
                } else {
                    vast.append(' ').append(u.quest).append('=').append(u.status).append('[').append(u.stap).append("](").append(u.waarom).append(')');
                }
            }
            int lv = Spelers.level(p);
            com.mojang.logging.LogUtils.getLogger().info("Z8 robot lv {}: {}/{} done ({} need the wezens slice), level at the end {}{} problems {}", level, gehaald,
                    r.quests.size(), zonderWezens, lv, vast, problemen);
            helper.assertTrue(r.quests.size() == 43 && vast.isEmpty() && gehaald + zonderWezens == 43 && (wezens ? zonderWezens == 0 : zonderWezens <= 5),
                    "every zone-8 quest done by the robot: " + gehaald + "/" + r.quests.size() + vast);
            helper.assertTrue(Questlog.vlag(p, Z8Ids.VLAG_KLAAR) && Questlog.vlag(p, Z8Ids.VLAG_ONTHULD), "zone8_klaar");
            helper.assertTrue(problemen.isEmpty(), "problems: " + problemen);
            helper.assertTrue(lv >= level && lv <= 90, "a sane level at the end: " + lv);
        } finally {
            ZonePoortConfig.TEST = null;
            Questlog.wisAlles(p);
            Spelers.zetLevel(p, 1);
            p.getInventory().clearContent();
        }
        helper.succeed();
    }
}
