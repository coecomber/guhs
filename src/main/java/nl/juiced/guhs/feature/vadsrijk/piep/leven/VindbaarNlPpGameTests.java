package nl.juiced.guhs.feature.vadsrijk.piep.leven;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import nl.juiced.guhs.feature.vadsrijk.niemandsland.NlHaken;
import nl.juiced.guhs.feature.vadsrijk.niemandsland.NlPlekken;
import nl.juiced.guhs.feature.vadsrijk.npc.Quest;
import nl.juiced.guhs.feature.vadsrijk.npc.Questlog;
import nl.juiced.guhs.feature.vadsrijk.npc.Quests;
import nl.juiced.guhs.feature.vadsrijk.npc.QuestStap;
import nl.juiced.guhs.feature.vadsrijk.vondst.VondstLook;
import nl.juiced.guhs.feature.vadsrijk.vondst.Vondsten;
import nl.juiced.guhs.gametest.GuhMockPlayer;
import nl.juiced.guhs.gametest.GuhTest;

/**
 * 1.11.6 "Vindbaar", no-man's-land + Het Piep Paradijs: looks, tips and place names of every objective; every object can be clicked from
 * its spot, the tracker jumps on. Run: {@code runGameTestServer -Pgt=VindbaarNlPp}.
 */
public class VindbaarNlPpGameTests {
    private static final String B = "vindbaar_nlpp";

    private static JsonObject json(String pad) {
        try (var in = VindbaarNlPpGameTests.class.getResourceAsStream(pad)) {
            return in == null ? null : JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (java.io.IOException e) {
            throw new IllegalStateException(e);
        }
    }

    private static List<Quest> quests() {
        return Quests.alle().values().stream().filter(q -> q.id().startsWith("pp_") || q.id().startsWith("z7_nl_")).toList();
    }

    /** teller -> its spots, of both. */
    private static Map<String, Map<String, BlockPos>> vondsten() {
        Map<String, Map<String, BlockPos>> m = new LinkedHashMap<>(NlPlekken.VONDST);
        m.putAll(PpLevenPlekken.VONDST);
        return m;
    }

    private static void bij(ServerPlayer p, BlockPos b) {
        p.setPos(b.getX() + 1.5, b.getY(), b.getZ() + 0.5);
    }

    /** Every objective with a look: texts in both languages, item + model there, used by a quest; every find has one. */
    @GuhTest(template = "empty", batch = B)
    public static void lookEnTeksten(GameTestHelper helper) {
        JsonObject nl = json("/assets/guhs/lang/nl_nl.json"), en = json("/assets/guhs/lang/en_us.json");
        Set<String> doelen = new HashSet<>(), keys = new HashSet<>();
        quests().forEach(q -> q.doelen().forEach(d -> doelen.add(d.doel())));
        List<String> fout = new ArrayList<>();
        for (String f : List.of("nl", "pp")) {
            for (String doel : json("/data/guhs/vadsrijk/vondsten/" + f + ".json").keySet()) {
                VondstLook l = VondstLook.van(doel);
                if (l == null || !doelen.contains(doel)) {
                    fout.add("no look/quest: " + doel);
                    continue;
                }
                keys.add(VondstLook.tipKey(doel));
                if (!l.item().isEmpty() && !BuiltInRegistries.ITEM.containsKey(Identifier.parse(l.item()))) {
                    fout.add("no item " + l.item());
                }
                if (l.item().startsWith("guhs:")) {
                    String id = l.item().substring(5);
                    keys.add("item.guhs." + id);
                    if (json("/assets/guhs/items/" + id + ".json") == null || json("/assets/guhs/models/item/" + id + ".json") == null) {
                        fout.add("no model of " + id);
                    }
                }
            }
        }
        for (Map.Entry<String, Map<String, BlockPos>> e : vondsten().entrySet()) {
            String doel = "teller:" + e.getKey();
            VondstLook l = VondstLook.van(doel);
            if (l == null || l.item().isEmpty() || !Vondsten.neemtOver(e.getKey()) || !Vondsten.alle().containsKey(doel)) {
                fout.add("not clickable: " + doel);
            }
            e.getValue().keySet().forEach(id -> keys.add(VondstLook.plekKey(doel, id)));
        }
        keys.add(VondstLook.plekKey("poi:z7_nl_kist", "kist"));
        for (int i = 1; i <= 4; i++) {
            keys.add(VondstLook.plekKey("poi:z7_nl_baan_" + i, "z7_nl_baan_" + i));
        }
        for (int i = 1; i <= 3; i++) {
            keys.add(VondstLook.plekKey("poi:pp_deurtje_" + i, "pp_deurtje_" + i));
        }
        for (String s : List.of("wolkenschaapje", "pluiseenhoorntje", "bellendraakje", "glimfeetje")) {
            keys.add(VondstLook.plekKey("pp:geaaid_" + s, s));
        }
        keys.addAll(List.of(VondstLook.plekKey("pp:rust_hangmat", "hangmat_1"), VondstLook.plekKey("pp:rust_hangmat", "hangmat_2"),
                VondstLook.plekKey("pp:bel_geplopt", "bel"), VondstLook.plekKey("pp:bel_geplopt", "bellendraakje")));
        keys.stream().filter(k -> !nl.has(k) || !en.has(k) || nl.get(k).equals(en.get(k)) && k.contains(".tip.")).forEach(k -> fout.add("text " + k));
        for (Quest q : quests()) {
            for (int i = 0; i < q.doelen().size(); i++) {
                String t = nl.get(q.doelKey(i)).getAsString();
                if (t.contains("glinsters") || t.contains("glinster)")) {
                    fout.add("still glitters: " + t);
                }
            }
        }
        helper.assertTrue(fout.isEmpty(), fout.size() + ": " + fout);
        helper.succeed();
    }

    /** The real quests: walking there finds nothing, a click does; the tracker names the nearest missing one; a second click does nothing. */
    @GuhTest(template = "empty", batch = B, timeoutTicks = 200)
    public static void klikkenEnVolgen(GameTestHelper helper) {
        ServerPlayer p = GuhMockPlayer.of(helper);
        Questlog.wisAlles(p);
        double ox = p.getX(), oy = p.getY(), oz = p.getZ();
        QuestStap.TEST_IN_RIJK.add(p.getUUID());
        try {
            for (Map.Entry<String, Map<String, BlockPos>> e : vondsten().entrySet()) {
                String teller = e.getKey(), doel = "teller:" + teller;
                Quest q = quests().stream().filter(x -> x.doelen().stream().anyMatch(d -> d.doel().equals(doel))).findFirst().orElseThrow();
                Questlog.neemAan(p, q);
                List<String> over = new ArrayList<>(e.getValue().keySet());
                while (!over.isEmpty()) {
                    String id = over.remove(0);
                    BlockPos b = e.getValue().get(id);
                    bij(p, b);
                    NlHaken.stap(p, helper.getLevel());
                    PpHaken.stap(p, helper.getLevel());
                    helper.assertFalse(Questlog.map(p, teller).getBooleanOr(id, false), doel + " " + id + ": walking there is not picking up");
                    QuestStap s = QuestStap.van(p, q);
                    helper.assertTrue(b.equals(s.doel()), doel + ": the tracker points at " + id + ": " + s.doel());
                    helper.assertTrue(Vondsten.pak(p, doel, id) && Questlog.map(p, teller).getBooleanOr(id, false), doel + " " + id + ": picked up");
                    helper.assertFalse(Vondsten.pak(p, doel, id), doel + " " + id + ": only once");
                    if (!over.isEmpty()) {
                        BlockPos na = QuestStap.van(p, q).doel();
                        helper.assertTrue(over.stream().anyMatch(o -> e.getValue().get(o).equals(na)), doel + ": then another missing one: " + na);
                    }
                }
                helper.assertTrue(Questlog.allesKlaar(p, q), q.id() + ": done");
                Questlog.vergeet(p, q.id());
                Questlog.data(p).remove(teller);
            }
            // the chest on the bank
            Quest kist = Quests.van("z7_nl_kist");
            Questlog.neemAan(p, kist);
            BlockPos b = NlPlekken.poi("z7_nl_kist");
            helper.assertTrue(b.equals(QuestStap.van(p, kist).doel()), "the tracker: the chest");
            p.setPos(b.getX() + 20, b.getY(), b.getZ());
            helper.assertFalse(Vondsten.pak(p, "poi:z7_nl_kist", "kist"), "too far");
            bij(p, b);
            NlHaken.stap(p, helper.getLevel());
            helper.assertFalse(Questlog.doelKlaar(p, kist, 0), "not by walking");
            helper.assertTrue(Vondsten.pak(p, "poi:z7_nl_kist", "kist") && Questlog.doelKlaar(p, kist, 0), "the chest, picked up");
            // the little doors: in order, only the next one is marked
            Quest wortel = Quests.van("pp_wortel");
            Questlog.neemAan(p, wortel);
            for (int i = 1; i <= 3; i++) {
                BlockPos d = PpLevenPlekken.poi("pp_deurtje_" + i);
                final int nu = i;
                helper.assertTrue(d.equals(QuestStap.van(p, wortel).doel()) || !PpGebied.kom(p.getX(), p.getZ()), "door " + i);
                wortel.doelen().forEach(x -> helper.assertTrue(Vondsten.mist(p, x).isEmpty() != x.doel().equals("poi:pp_deurtje_" + nu), "marked: " + x.doel()));
                bij(p, d);
                PpHaken.stap(p, helper.getLevel());
                helper.assertTrue(Questlog.doelKlaar(p, wortel, i - 1), "read door " + i);
            }
        } finally {
            p.setPos(ox, oy, oz);
            PpHaken.wis(p);
            Questlog.wisAlles(p);
            QuestStap.TEST_IN_RIJK.remove(p.getUUID());
            p.discard();
        }
        helper.succeed();
    }
}
