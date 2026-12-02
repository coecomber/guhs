package nl.juiced.guhs.feature.vadsrijk.vondst;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import nl.juiced.guhs.feature.vadsrijk.npc.NpcPlekken;
import nl.juiced.guhs.feature.vadsrijk.npc.Quest;
import nl.juiced.guhs.feature.vadsrijk.npc.QuestPlek;
import nl.juiced.guhs.feature.vadsrijk.npc.QuestStap;
import nl.juiced.guhs.feature.vadsrijk.npc.Questlog;
import nl.juiced.guhs.feature.vadsrijk.npc.Quests;
import nl.juiced.guhs.feature.vadsrijk.zone2.npc.Z2NpcPlekken;
import nl.juiced.guhs.gametest.GuhMockPlayer;
import nl.juiced.guhs.gametest.GuhTest;

/**
 * "Vindbaar" (1.11.6), zones 1 and 2: (1) every look has its tip (both languages), a target, a real item, and every "find n" spot its
 * place name and (puzzles) its area; (2) the plushes and clues: with the quest active a click finds one ({@link Vondsten#pak}) and the
 * tracker goes to another missing spot; without the quest the old finder keeps working; all of them can be picked up.
 */
public class VindbaarZ12GameTests {
    private static final String B = "vadsrijk_vindbaar_z12";
    private static final Map<String, Map<String, BlockPos>> VIND = Map.of("knuffel", NpcPlekken.KNUFFEL, "aanwijzing", NpcPlekken.AANWIJZING,
            "teller:z2_knuffels", Z2NpcPlekken.KNUFFEL, "teller:z2_aanwijzingen", Z2NpcPlekken.AANWIJZING);
    private static final Map<String, String> QUEST = Map.of("knuffel", "z03_knuffels", "aanwijzing", "geheim_spion", "teller:z2_knuffels", "z2_s03_knuffels",
            "teller:z2_aanwijzingen", "z2_geheim_boormeester");

    private static JsonObject json(String pad) {
        try (InputStreamReader in = new InputStreamReader(VindbaarZ12GameTests.class.getResourceAsStream(pad), StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(in).getAsJsonObject();
        } catch (Exception e) {
            throw new IllegalStateException(pad, e);
        }
    }

    @GuhTest(template = "empty", batch = B)
    public static void elkeLookCompleet(GameTestHelper helper) {
        for (String taal : List.of("nl_nl", "en_us")) {
            JsonObject t = json("/assets/guhs/lang/" + taal + ".json");
            for (String f : List.of("z1", "z2")) {
                JsonObject looks = json("/data/guhs/vadsrijk/vondsten/" + f + ".json");
                for (String doel : looks.keySet()) {
                    VondstLook look = VondstLook.van(doel);
                    helper.assertTrue(look != null && t.has(VondstLook.tipKey(doel)), taal + ": tip of " + doel);
                    helper.assertTrue(look.item().isEmpty() || BuiltInRegistries.ITEM.containsKey(Identifier.tryParse(look.item())), "item of " + doel);
                    Map<String, BlockPos> plekken = VIND.get(doel);
                    if (plekken != null) {
                        for (String id : plekken.keySet()) {
                            helper.assertTrue(t.has(VondstLook.plekKey(doel, id)), taal + ": place name of " + doel + " " + id);
                            JsonObject o = look.plek().get(id);
                            String item = o != null && o.has("item") ? o.get("item").getAsString() : look.item();
                            helper.assertTrue(item.isEmpty() ? doel.equals("knuffel") : BuiltInRegistries.ITEM.containsKey(Identifier.tryParse(item)), doel + " " + id + ": " + item);
                            helper.assertTrue(!look.puzzel() || QuestPlek.pos(null, look.gebied(id)) != null && t.has(QuestPlek.tekstKey(look.gebied(id))), doel + " " + id + ": area");
                        }
                    }
                    for (String id : look.plek().keySet()) {
                        helper.assertTrue(plekken != null && plekken.containsKey(id), doel + ": a look for a spot that exists: " + id);
                    }
                    boolean gebruikt = Quests.alle().values().stream().flatMap(q -> q.doelen().stream()).anyMatch(d -> d.doel().equals(doel)
                            && (plekken != null || d.plek() != null && QuestPlek.pos(null, d.plek()) != null));
                    helper.assertTrue(gebruikt, doel + ": a quest objective with a target uses it");
                }
            }
        }
        helper.succeed();
    }

    @GuhTest(template = "empty", batch = B)
    public static void klikVindtEnTrackerSpringtDoor(GameTestHelper helper) {
        for (String doel : VIND.keySet()) {
            ServerPlayer p = GuhMockPlayer.of(helper);
            Questlog.wisAlles(p);
            Quest q = Quests.van(QUEST.get(doel));
            Map<String, BlockPos> plekken = VIND.get(doel);
            String eerste = plekken.keySet().iterator().next();
            BlockPos b = plekken.get(eerste);
            p.snapTo(b.getX() + 0.5, b.getY(), b.getZ() + 0.5);
            helper.assertTrue(!Vondsten.neemtOver(p, doel) && !Vondsten.pak(p, doel, eerste), doel + ": without the quest the old finder works, no click");
            Questlog.neemAan(p, q);
            helper.assertTrue(Vondsten.neemtOver(p, doel), doel + ": with the quest the click takes over");
            Quest.Doel d = q.doelen().get(0);
            helper.assertTrue(Vondsten.mist(p, d).size() == plekken.size(), doel + ": all spots still missing");
            boolean puzzel = VondstLook.van(doel).puzzel();
            BlockPos naar = QuestStap.van(p, q).doel();
            helper.assertTrue(naar != null && (puzzel || naar.equals(b)), doel + ": the tracker points at the nearest: " + naar);
            helper.assertTrue(!Vondsten.pak(p, doel, "bestaat_niet"), doel + ": only real spots");
            helper.assertTrue(Vondsten.pak(p, doel, eerste), doel + ": the click finds it");
            helper.assertTrue(Questlog.waarde(p, q, 0) == 1 && !Vondsten.mist(p, d).containsKey(eerste), doel + ": counted");
            naar = QuestStap.van(p, q).doel();
            helper.assertTrue(naar != null && (puzzel || !naar.equals(b) && plekken.containsValue(naar)), doel + ": then the tracker points at another: " + naar);
            for (var e : plekken.entrySet()) {
                BlockPos x = e.getValue();
                p.snapTo(x.getX() + 0.5, x.getY(), x.getZ() + 0.5);
                nl.juiced.guhs.feature.verhaal.Praat.sluit(p);
                helper.assertTrue(e.getKey().equals(eerste) || Vondsten.pak(p, doel, e.getKey()), doel + ": " + e.getKey() + " can be picked up");
            }
            helper.assertTrue(Questlog.doelKlaar(p, q, 0) && !Vondsten.neemtOver(p, doel), doel + ": done, and the finder is free again");
            Questlog.wisAlles(p);
            Vondsten.vergeet(p.getUUID());
        }
        helper.succeed();
    }
}
