package nl.juiced.guhs.feature.vadsrijk.zone10.verhaal;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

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
import nl.juiced.guhs.feature.vadsrijk.zone10.Z10Ids;
import nl.juiced.guhs.feature.vadsrijk.zone10.Z10Stand;
import nl.juiced.guhs.feature.vadsrijk.zonepoort.ZonePoortConfig;
import nl.juiced.guhs.gametest.GuhMockPlayer;
import nl.juiced.guhs.gametest.GuhTest;

/**
 * Zone 10's tracker (like zones 8 and 9): every step of every quest, seen from every story spot, points inside the mountain. And the quest
 * robot plays all 43 zone-10 quests straight from Hoogvads (level 84), with or without the other zone-10 slices in the tree.
 */
public class Z10TrackerGameTests {
    private static final String B = "zone10_tracker";

    private static boolean hier(BlockPos b) {
        return Z10VerhaalPlekken.zone10(b.getX() + 0.5, b.getY(), b.getZ() + 0.5);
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

    @GuhTest(template = "empty", batch = B, timeoutTicks = 800)
    public static void elkeStapBlijftInDeBerg(GameTestHelper helper) {
        Map<String, BlockPos> sta = new LinkedHashMap<>();
        Z10VerhaalPlekken.NPC.forEach((id, b) -> sta.put("npc " + id, b));
        for (String id : List.of("zone10_poortmond", "zone10_steiger", "zone10_ploeghuis", "zone10_lessenaar", "zone10_hartbrug", "zone10_pers_kade", "zone10_poort")) {
            sta.put("poi " + id, Z10VerhaalPlekken.poi(id));
        }
        ServerPlayer p = GuhMockPlayer.of(helper);
        double ox = p.getX(), oy = p.getY(), oz = p.getZ();
        Questlog.wisAlles(p);
        zet(p, Quests.van("hq05_klodderreus"), Questlog.KLAAR, null);
        QuestStap.TEST_IN_RIJK.add(p.getUUID());
        ZonePoortConfig.TEST = 10;
        int n = 0;
        List<String> fout = new ArrayList<>();
        try {
            for (String id : Z10Ids.QUESTS) {
                Quest q = Quests.van(id);
                for (String na : q.na()) {   // (1.12.3: a quest that still waits for an earlier one points at that one first)
                    zet(p, Quests.van(na), Questlog.KLAAR, null);
                }
                for (int i = -1; i <= q.doelen().size(); i++) {
                    if (i < 0) {
                        Questlog.vergeet(p, id);
                    } else {
                        int[] v = new int[q.doelen().size()];
                        for (int j = 0; j < i; j++) {
                            v[j] = q.doelen().get(j).n();
                        }
                        zet(p, q, Questlog.ACTIEF, v);
                    }
                    n++;
                    for (Map.Entry<String, BlockPos> e : sta.entrySet()) {
                        BlockPos b = e.getValue();
                        p.setPos(b.getX() + 0.5, b.getY(), b.getZ() + 0.5);
                        QuestStap s = QuestStap.van(p, q);
                        if (s.doel() == null || !hier(s.doel())) {
                            fout.add(id + " step " + i + " from " + e.getKey() + " -> " + s.doel());
                        }
                    }
                    Questlog.vergeet(p, id);
                }
            }
        } finally {
            ZonePoortConfig.TEST = null;
            p.setPos(ox, oy, oz);
            Questlog.wisAlles(p);
            QuestStap.TEST_IN_RIJK.remove(p.getUUID());
        }
        helper.assertTrue(n > 200, "walked the steps of the zone-10 quests: " + n);
        helper.assertTrue(fout.isEmpty(), fout.size() + " wrong targets: " + fout.subList(0, Math.min(10, fout.size())));
        helper.succeed();
    }

    /** The quest robot over every zone-10 quest, straight from Hoogvads at level 84 (the continent has no level lock). */
    @GuhTest(template = "empty", batch = B + "_robot84", timeoutTicks = 2400)
    public static void robotOpLevel84(GameTestHelper helper) {
        ServerPlayer p = GuhMockPlayer.of(helper);
        ZonePoortConfig.TEST = 10;
        boolean wezens = BuiltInRegistries.ENTITY_TYPE.containsKey(Identifier.parse("guhs:vr_zone10_mob_grotvleermuis"));   // (the wezens slice is in this tree)
        try {
            Z10VerhaalRegistry.vergeet(p);
            QuestRobot.Rapport r = QuestRobot.speelZone(p, 10, 84);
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
            for (int i = 0; i < 6; i++) {   // (a quest that was pushed through: its state flags by the net)
                nl.juiced.guhs.feature.verhaal.Praat.vergeet(p);
                Z10Haken.langzaam(p);
                Z10Verhaal.spoel(p);
            }
            int lv = Spelers.level(p);
            com.mojang.logging.LogUtils.getLogger().info("Z10 robot lv 84: {}/{} done ({} need the wezens slice), level at the end {}{} problems {}", gehaald,
                    r.quests.size(), zonderWezens, lv, vast, problemen);
            helper.assertTrue(r.quests.size() == 43 && vast.isEmpty() && gehaald + zonderWezens == 43,
                    "every zone-10 quest done by the robot: " + gehaald + "/" + r.quests.size() + " (" + zonderWezens + " wait for the wezens slice)" + vast);
            helper.assertTrue(!wezens || zonderWezens == 0, "with the wezens slice nothing waits");
            if (gehaald == 43) {
                helper.assertTrue(Z10Stand.vlag(p, Z10Ids.VLAG_KLAAR) && Z10Stand.vlag(p, Z10Ids.VLAG_HART), "the story's flags at the end");
            }
            helper.assertTrue(problemen.isEmpty(), "problems: " + problemen);
            helper.assertTrue(lv >= 84 && lv <= 100, "a sane level at the end: " + lv);
        } finally {
            ZonePoortConfig.TEST = null;
            Z10VerhaalRegistry.vergeet(p);
            Questlog.wisAlles(p);
            Spelers.zetLevel(p, 1);
            p.getInventory().clearContent();
        }
        helper.succeed();
    }
}
