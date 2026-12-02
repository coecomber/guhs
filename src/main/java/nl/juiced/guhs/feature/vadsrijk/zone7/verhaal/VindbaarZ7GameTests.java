package nl.juiced.guhs.feature.vadsrijk.zone7.verhaal;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.npc.Quest;
import nl.juiced.guhs.feature.vadsrijk.npc.QuestStap;
import nl.juiced.guhs.feature.vadsrijk.npc.Questlog;
import nl.juiced.guhs.feature.vadsrijk.npc.Quests;
import nl.juiced.guhs.feature.vadsrijk.vondst.VondstLook;
import nl.juiced.guhs.feature.vadsrijk.vondst.Vondsten;
import nl.juiced.guhs.feature.verhaal.Praat;
import nl.juiced.guhs.gametest.GuhMockPlayer;
import nl.juiced.guhs.gametest.GuhTest;

/**
 * 1.11.6 "Vindbaar", zone 7: every find and every other target has a look (with existing items), a tip and place names in both
 * languages; every single find of every find quest can really be clicked (from where a player stands at its object), none is lost on
 * the way, the tracker goes to another missing one, and the quest is done after the last one.
 */
public class VindbaarZ7GameTests {
    private static final String B = "vadsrijk_z7_vindbaar";

    private static JsonObject taal(String t) throws java.io.IOException {
        try (InputStream in = VindbaarZ7GameTests.class.getResourceAsStream("/assets/guhs/lang/" + t + ".json")) {
            return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        }
    }

    @GuhTest(template = "empty", batch = B)
    public static void allesHeeftEenLookEnTekst(GameTestHelper helper) {
        List<String> fout = new ArrayList<>();
        try {
            JsonObject nl = taal("nl_nl"), en = taal("en_us");
            List<String> doelen = new ArrayList<>();
            for (Quest q : Quests.alle().values()) {
                if (q.id().startsWith("z7_")) {
                    q.doelen().forEach(d -> doelen.add(d.doel()));
                }
            }
            for (Map.Entry<String, VondstLook> e : VondstLook.alle().entrySet()) {
                String d = e.getKey();
                if (!d.startsWith("teller:z7_") && !d.startsWith("poi:z7_") && !d.startsWith("z7:")) {
                    continue;
                }
                if (!doelen.contains(d)) {
                    fout.add(d + ": no zone-7 quest has this objective");
                }
                if (!nl.has(VondstLook.tipKey(d)) || !en.has(VondstLook.tipKey(d))) {
                    fout.add(d + ": tip");
                }
                List<String> items = new ArrayList<>(List.of(e.getValue().item()));
                e.getValue().plek().values().forEach(o -> {
                    if (o.has("item")) {
                        items.add(o.get("item").getAsString());
                    }
                });
                for (String i : items) {
                    if (!i.isEmpty() && !BuiltInRegistries.ITEM.containsKey(Identifier.parse(i))) {
                        fout.add(d + ": item " + i);
                    }
                }
            }
            for (Map.Entry<String, Map<String, BlockPos>> e : Z7VerhaalPlekken.VONDST.entrySet()) {
                String d = "teller:" + e.getKey();
                if (VondstLook.van(d) == null || !Vondsten.neemtOver(e.getKey())) {
                    fout.add(d + ": not clickable");
                }
                for (String id : e.getValue().keySet()) {
                    String k = VondstLook.plekKey(d, id);
                    if (!nl.has(k) || !en.has(k)) {
                        fout.add(k);
                    }
                }
            }
            for (String d : List.of("z7:puzzel_ambacht", "z7:puzzel_haven", "z7:puzzel_uitvinder", "z7:puzzel_station", "z7:puzzel_platteland", "z7:tramrit")) {
                String k = VondstLook.plekKey(d, "blok");
                if (!Vondsten.alle().containsKey(d) || VondstLook.van(d) == null || !nl.has(k) || !en.has(k)) {
                    fout.add(k);
                }
            }
        } catch (java.io.IOException x) {
            fout.add(x.toString());
        }
        helper.assertTrue(fout.isEmpty(), "zone 7 finds: " + fout);
        helper.succeed();
    }

    @GuhTest(template = "empty", batch = B, timeoutTicks = 400)
    public static void elkeVondstIsTePakken(GameTestHelper helper) {
        ServerPlayer p = GuhMockPlayer.of(helper);
        Vec3 was = p.position();
        try {
            for (Map.Entry<String, Map<String, BlockPos>> e : Z7VerhaalPlekken.VONDST.entrySet()) {
                Z7VerhaalRegistry.vergeet(p);
                String soort = e.getKey(), doel = "teller:" + soort;
                Quest q = Quests.van(Z7VerhaalPlekken.VONDST_QUEST.get(soort));
                int ix = -1;
                for (int i = 0; i < q.doelen().size(); i++) {
                    ix = q.doelen().get(i).doel().equals(doel) ? i : ix;
                }
                helper.assertTrue(ix >= 0 && q.doelen().get(ix).n() == e.getValue().size(), q.id() + ": as many spots as it asks");
                String eerste = e.getValue().keySet().iterator().next();
                p.setPos(Vec3.atBottomCenterOf(e.getValue().get(eerste)));
                helper.assertTrue(!Vondsten.pak(p, doel, eerste), soort + ": without the quest nothing is picked up");
                Questlog.neemAan(p, q);
                for (int i = 0; i < ix; i++) {   // (the story-order steps before it)
                    Quest.Doel d = q.doelen().get(i);
                    Questlog.tel(p, d.type(), x -> x == d, d.n());
                }
                // walking to it is no longer enough
                Z7Haken.stap(p, helper.getLevel());
                helper.assertTrue(Questlog.map(p, soort).isEmpty(), soort + ": not found by walking");
                int n = 0;
                for (Map.Entry<String, BlockPos> v : e.getValue().entrySet()) {
                    JsonObject o = VondstLook.van(doel).plek().getOrDefault(v.getKey(), new JsonObject());
                    double dx = o.has("dx") ? o.get("dx").getAsDouble() : VondstLook.van(doel).dx(), dz = o.has("dz") ? o.get("dz").getAsDouble() : VondstLook.van(doel).dz();
                    // next to the object itself, on the side of the spot and a step along the wall on both sides (the server measures to the spot)
                    for (double[] k : new double[][] {{0, 0}, {1.2, 0}, {-1.2, 0}, {0, 1.2}, {0, -1.2}}) {
                        double ex = dx + k[0], ez = dz + k[1];
                        helper.assertTrue(Math.sqrt(ex * ex + ez * ez + 1.62 * 1.62) <= 7, soort + " " + v.getKey() + ": clickable beside its object");
                    }
                    QuestStap s = QuestStap.van(p, q);
                    helper.assertTrue(s.doel() != null && e.getValue().containsValue(s.doel()), soort + ": the tracker points at a missing one");
                    p.setPos(v.getValue().getX() + 0.5 + dx, v.getValue().getY(), v.getValue().getZ() + 0.5 + dz);
                    helper.assertTrue(Vondsten.pak(p, doel, v.getKey()), soort + " " + v.getKey() + ": clicked");
                    Praat.vergeet(p);
                    helper.assertTrue(Questlog.map(p, soort).size() == ++n, soort + ": counted " + n);
                    helper.assertTrue(!Vondsten.pak(p, doel, v.getKey()), soort + ": only once");
                    QuestStap na = QuestStap.van(p, q);
                    helper.assertTrue(n == e.getValue().size() || !v.getValue().equals(na.doel()) && e.getValue().containsValue(na.doel()),
                            soort + ": then the tracker points at another one");
                }
                helper.assertTrue(Questlog.doelKlaar(p, q, ix), q.id() + ": all found");
            }
        } finally {
            Z7VerhaalRegistry.vergeet(p);
            Praat.vergeet(p);
            Vondsten.vergeet(p.getUUID());
            p.setPos(was);
        }
        helper.succeed();
    }
}
