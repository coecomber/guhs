package nl.juiced.guhs.feature.vadsrijk.zone9.verhaal;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import nl.juiced.guhs.feature.vadsrijk.npc.Quest;
import nl.juiced.guhs.feature.vadsrijk.npc.QuestStap;
import nl.juiced.guhs.feature.vadsrijk.npc.Questlog;
import nl.juiced.guhs.feature.vadsrijk.npc.Quests;
import nl.juiced.guhs.feature.vadsrijk.zone6.verhaal.Z6VerhaalPlekken;
import nl.juiced.guhs.feature.vadsrijk.zone9.Z9Ids;
import nl.juiced.guhs.feature.vadsrijk.zone9.wereld.Z9WereldPlekken;
import nl.juiced.guhs.feature.vadsrijk.zonepoort.ZonePoortConfig;
import nl.juiced.guhs.gametest.GuhMockPlayer;
import nl.juiced.guhs.gametest.GuhTest;

/**
 * Zone 9's tracker (like zone 8's): every step of every quest, seen from every story spot, points inside the zone; from zone 8 and the
 * Zijdeland on foot; from across the sea first the airship. (The quest robot that plays the whole zone: part B, it needs zone 8's
 * {@code QuestRobot.speelZone}.)
 */
public class Z9TrackerGameTests {
    private static final String B = "z9_tracker";

    private static boolean hier(BlockPos b) {
        return Z9VerhaalPlekken.zone9(b.getX() + 0.5, b.getY(), b.getZ() + 0.5);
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

    private static void run(GameTestHelper helper, Map<String, BlockPos> sta, boolean inZone) {
        ServerPlayer p = GuhMockPlayer.of(helper);
        double ox = p.getX(), oy = p.getY(), oz = p.getZ();
        Questlog.wisAlles(p);
        zet(p, Quests.van("hq05_klodderreus"), Questlog.KLAAR, null);
        QuestStap.TEST_IN_RIJK.add(p.getUUID());
        ZonePoortConfig.TEST = 9;
        int n = 0;
        List<String> fout = new ArrayList<>();
        try {
            for (String id : Z9Ids.QUESTS) {
                Quest q = Quests.van(id);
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
                        if (s.doel() == null || hier(s.doel()) != inZone) {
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
        helper.assertTrue(n > 150, "walked the steps of the zone-9 quests: " + n);
        helper.assertTrue(fout.isEmpty(), fout.size() + " wrong targets: " + fout.subList(0, Math.min(10, fout.size())));
        helper.succeed();
    }

    @GuhTest(template = "empty", batch = B, timeoutTicks = 600)
    public static void elkeStapBlijftInHetBoek(GameTestHelper helper) {
        Map<String, BlockPos> sta = new LinkedHashMap<>();
        Z9VerhaalPlekken.POI.forEach((id, b) -> sta.put("poi " + id, b));
        Z9VerhaalPlekken.NPC.forEach((id, b) -> sta.put("npc " + id, b));
        for (Map.Entry<String, BlockPos> e : sta.entrySet()) {
            helper.assertTrue(hier(e.getValue()), e.getKey() + " lies in the zone: " + e.getValue());
        }
        for (Map<String, BlockPos> m : List.of(Z9VerhaalPlekken.STROOK, Z9VerhaalPlekken.BRIEF, Z9VerhaalPlekken.SCHAT)) {
            m.forEach((k, b) -> helper.assertTrue(hier(b), k + " lies in the zone: " + b));
        }
        run(helper, sta, true);
    }

    /** From zone 8 and the Zijdeland you walk (never an airship away from the mainland). */
    @GuhTest(template = "empty", batch = B, timeoutTicks = 400)
    public static void vanafHetVastelandTeVoet(GameTestHelper helper) {
        Map<String, BlockPos> sta = new LinkedHashMap<>();
        sta.put("driesprong", new BlockPos(5190, 68, -248));
        for (String id : List.of("z6_moederoase", "z6_plein")) {
            sta.put(id, Z6VerhaalPlekken.poi(id));
        }
        run(helper, sta, true);
    }

    /** From across the sea: first the airship of the Zijdeland. */
    @GuhTest(template = "empty", batch = B, timeoutTicks = 400)
    public static void vanOverZeeEerstVliegen(GameTestHelper helper) {
        run(helper, Map.of("zwamzoet", new BlockPos(704, 100, -1100)), false);
    }

    /** ... and back: a mainland target seen from the book is on foot too (zone 8's teVoet asks this after the merge). */
    @GuhTest(template = "empty", batch = B)
    public static void terugTeVoet(GameTestHelper helper) {
        ServerPlayer p = GuhMockPlayer.of(helper);
        double ox = p.getX(), oy = p.getY(), oz = p.getZ();
        try {
            BlockPos van = Z9WereldPlekken.BOEKENLEGGER;
            p.setPos(van.getX() + 0.5, van.getY(), van.getZ() + 0.5);
            for (BlockPos d : List.of(new BlockPos(5190, 68, -248), Z6VerhaalPlekken.poi("z6_moederoase"), new BlockPos(4000, 80, -2000))) {
                helper.assertTrue(Z9Haken.teVoet(p, d), "on foot to " + d);
            }
            helper.assertTrue(!Z9Haken.teVoet(p, new BlockPos(0, 80, 0)), "zone 1 is across the sea");
        } finally {
            p.setPos(ox, oy, oz);
        }
        helper.succeed();
    }
}
