package nl.juiced.guhs.feature.vadsrijk.zone9.verhaal;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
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
 * 1.11.6 "Vindbaar", zone 9: every find and every other target of a zone-9 quest has a look (with existing items), a tip and place
 * names in both languages; every single find of every find quest can really be clicked, none is lost on the way, the tracker goes to
 * another missing one, and the objective is done after the last one; the places of the several-places objectives drop out once done;
 * no text of it names what zone 9 still hides.
 */
public class VindbaarZ9GameTests {
    private static final String B = "vadsrijk_z9_vindbaar";
    /** Objectives with several places -> the one-off moment ("gehad") of each of their spot ids . */
    private static final Map<String, String> GEHAD = Map.of("z9:heg", "heg_", "z9:huis_wolf", "bouw_", "z9:mandje", "mandje_", "z9:handdoek", "handdoek_",
            "z9:voorlezen", "voorlees_");

    private static JsonObject taal(String t) throws java.io.IOException {
        try (InputStream in = VindbaarZ9GameTests.class.getResourceAsStream("/assets/guhs/lang/" + t + ".json")) {
            return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        }
    }

    private static boolean vanZone9(String d) {
        return d.startsWith("teller:z9_") || d.startsWith("poi:z9_") || d.startsWith("z9:") || d.startsWith("z9spel:") || d.startsWith("guhs:vr_z9_");
    }

    @GuhTest(template = "empty", batch = B)
    public static void allesHeeftEenLookEnTekst(GameTestHelper helper) {
        List<String> fout = new ArrayList<>();
        ServerPlayer p = GuhMockPlayer.of(helper);
        try {
            JsonObject nl = taal("nl_nl"), en = taal("en_us");
            List<String> doelen = new ArrayList<>();
            for (Quest q : Quests.alle().values()) {
                if (q.id().startsWith("z9_")) {
                    q.doelen().forEach(d -> doelen.add(d.doel()));
                }
            }
            int n = 0;
            for (Map.Entry<String, VondstLook> e : VondstLook.alle().entrySet()) {
                String d = e.getKey();
                if (!vanZone9(d)) {
                    continue;
                }
                n++;
                if (!doelen.contains(d)) {
                    fout.add(d + ": no zone-9 quest has this objective");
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
            if (n < 50) {
                fout.add("only " + n + " zone-9 looks (z9.json not loaded?)");
            }
            // every meld / poi objective of zone 8 has a look
            for (String d : doelen) {
                if ((d.startsWith("z9:") || d.startsWith("z9spel:") || d.startsWith("poi:z9_") || d.startsWith("teller:z9_")) && VondstLook.van(d) == null) {
                    fout.add(d + ": no look");
                }
            }
            Map<String, Map<String, BlockPos>> soorten = new LinkedHashMap<>();
            Z9VerhaalPlekken.VONDST.forEach((s, m) -> soorten.put(Z9Vindbaar.doel(s), m));
            for (Map.Entry<String, Map<String, BlockPos>> e : soorten.entrySet()) {
                String d = e.getKey();
                VondstLook l = VondstLook.van(d);
                if (l == null || !Vondsten.alle().containsKey(d) || !l.vanzelf() && Vondsten.alle().get(d).vind() == null) {
                    fout.add(d + ": not registered");
                }
                for (String id : e.getValue().keySet()) {
                    String k = VondstLook.plekKey(d, id);
                    if (!nl.has(k) || !en.has(k)) {
                        fout.add(k);
                    }
                }
            }
            // what zone 9 still hides is never named in these texts
            for (String k : nl.keySet()) {
                if (k.startsWith("vadsrijk.vondst.") && k.contains(".z9")) {
                    String t = (nl.get(k).getAsString() + " " + (en.has(k) ? en.get(k).getAsString() : "")).toLowerCase(java.util.Locale.ROOT);
                    if (t.contains("doornguhs") || t.contains("ezelsoor") || t.contains("dog-ear") || t.contains("dader")) {
                        fout.add(k + ": names a secret");
                    }
                }
            }
            // several places: every spot that can be missing has a name (a fresh player misses them all)
            Z9VerhaalRegistry.vergeet(p);
            for (String d : List.of("z9:heg", "z9:huis_wolf", "z9:mandje", "z9:handdoek", "z9:voorlezen")) {
                Vondsten.Soort s = Vondsten.alle().get(d);
                if (s == null) {
                    fout.add(d + ": not registered");
                    continue;
                }
                Map<String, BlockPos> m = new LinkedHashMap<>(s.mist().apply(p));
                (d.equals("z9:handdoek") ? Z9Haken.BLUBS : List.<String>of()).forEach(id -> m.put(id, BlockPos.ZERO));   // (NPCs: also the ones you do not see yet)
                if (m.size() < 3) {
                    fout.add(d + ": only " + m.size() + " places");
                }
                for (String id : m.keySet()) {
                    String k = VondstLook.plekKey(d, id);
                    if (!nl.has(k) || !en.has(k)) {
                        fout.add(k);
                    }
                }
            }
        } catch (java.io.IOException x) {
            fout.add(x.toString());
        } finally {
            Z9VerhaalRegistry.vergeet(p);
        }
        helper.assertTrue(fout.isEmpty(), "zone 9 finds: " + fout);
        helper.succeed();
    }

    /** Accept q and count the objectives before index ix (story order). */
    private static void totAan(ServerPlayer p, Quest q, int ix) {
        Questlog.neemAan(p, q);
        for (int i = 0; i < ix; i++) {
            Quest.Doel d = q.doelen().get(i);
            Questlog.tel(p, d.type(), x -> x == d, d.n());
        }
    }

    private static int index(Quest q, String doel) {
        for (int i = 0; i < q.doelen().size(); i++) {
            if (q.doelen().get(i).doel().equals(doel)) {
                return i;
            }
        }
        return -1;
    }

    @GuhTest(template = "empty", batch = B, timeoutTicks = 400)
    public static void elkeVondstIsTePakken(GameTestHelper helper) {
        ServerPlayer p = GuhMockPlayer.of(helper);
        Vec3 was = p.position();
        try {
            Map<String, String> quest = new LinkedHashMap<>(Z9VerhaalPlekken.VONDST_QUEST);
            Map<String, Map<String, BlockPos>> plekken = new LinkedHashMap<>(Z9VerhaalPlekken.VONDST);
            for (Map.Entry<String, Map<String, BlockPos>> e : plekken.entrySet()) {
                Z9VerhaalRegistry.vergeet(p);
                p.getInventory().clearContent();
                String soort = e.getKey(), doel = Z9Vindbaar.doel(soort);
                VondstLook look = VondstLook.van(doel);
                Quest q = Quests.van(quest.get(soort));
                int ix = index(q, doel);
                helper.assertTrue(ix >= 0 && q.doelen().get(ix).n() == e.getValue().size(), q.id() + ": as many spots as it asks");
                String eerste = e.getValue().keySet().iterator().next();
                p.setPos(Vec3.atBottomCenterOf(e.getValue().get(eerste)));
                helper.assertTrue(!Vondsten.pak(p, doel, eerste), soort + ": without the quest nothing is picked up");
                totAan(p, q, ix);
                if (look.vanzelf()) {   // (none in zone 9 now; kept for a look that is picked up by walking)
                    int n = 0;
                    for (Map.Entry<String, BlockPos> v : e.getValue().entrySet()) {
                        p.setPos(Vec3.atBottomCenterOf(v.getValue()));
                        helper.assertTrue(!Vondsten.pak(p, doel, v.getKey()), soort + ": not by a click");
                        Z9Haken.stap(p, helper.getLevel());
                Z9Haken.vergeetBij(p);
                        Praat.vergeet(p);
                        helper.assertTrue(Questlog.map(p, soort).size() == ++n, soort + ": found by sailing past " + n);
                    }
                    helper.assertTrue(Questlog.doelKlaar(p, q, ix), q.id() + ": all found");
                    continue;
                }
                Z9Haken.stap(p, helper.getLevel());
                Z9Haken.vergeetBij(p);
                Praat.vergeet(p);
                helper.assertTrue(Questlog.map(p, soort).isEmpty(), soort + ": not found by walking");
                int n = 0;
                for (Map.Entry<String, BlockPos> v : e.getValue().entrySet()) {
                    QuestStap s = QuestStap.van(p, q);
                    helper.assertTrue(look.puzzel() || s.doel() != null && e.getValue().containsValue(s.doel()), soort + ": the tracker points at a missing one");
                    p.setPos(Vec3.atBottomCenterOf(v.getValue()).add(1.5, 0, 0));
                    helper.assertTrue(Vondsten.pak(p, doel, v.getKey()), soort + " " + v.getKey() + ": clicked");
                    Praat.vergeet(p);
                    helper.assertTrue(Questlog.map(p, soort).size() == ++n, soort + ": counted " + n);
                    helper.assertTrue(!Vondsten.pak(p, doel, v.getKey()), soort + ": only once");
                    QuestStap na = QuestStap.van(p, q);
                    helper.assertTrue(look.puzzel() || n == e.getValue().size() || !v.getValue().equals(na.doel()) && e.getValue().containsValue(na.doel()),
                            soort + ": then the tracker points at another one");
                }
                helper.assertTrue(Questlog.doelKlaar(p, q, ix), q.id() + ": all found");
            }
        } finally {
            Z9VerhaalRegistry.vergeet(p);
            Praat.vergeet(p);
            Vondsten.vergeet(p.getUUID());
            p.getInventory().clearContent();
            p.setPos(was);
        }
        helper.succeed();
    }

    @GuhTest(template = "empty", batch = B, timeoutTicks = 200)
    public static void meerderePlekkenVallenAf(GameTestHelper helper) {
        ServerPlayer p = GuhMockPlayer.of(helper);
        Vec3 was = p.position();
        try {
            for (Map.Entry<String, String> e : GEHAD.entrySet()) {
                Z9VerhaalRegistry.vergeet(p);
                String doel = e.getKey();
                Quest q = Quests.alle().values().stream().filter(x -> x.id().startsWith("z9_") && index(x, doel) >= 0).findFirst().orElseThrow();
                int ix = index(q, doel);
                totAan(p, q, ix);
                Map<String, BlockPos> m = Vondsten.alle().get(doel).mist().apply(p);
                helper.assertTrue(!m.isEmpty(), doel + ": places");
                String een = m.keySet().iterator().next();
                p.setPos(Vec3.atBottomCenterOf(m.get(een)));
                QuestStap s = QuestStap.van(p, q);
                helper.assertTrue(m.get(een).equals(s.doel()), doel + ": the tracker points at the nearest one (" + s.doel() + ")");
                helper.assertTrue(Vondsten.lijst(p, helper.getLevel()).stream().anyMatch(t -> doel.equals(((net.minecraft.nbt.CompoundTag) t).getStringOr("doel", ""))),
                        doel + ": the marks are sent");
                Z9Haken.eenmalig(p, e.getValue() + een);
                Map<String, BlockPos> na = Vondsten.alle().get(doel).mist().apply(p);
                helper.assertTrue(na.size() == m.size() - 1 && !na.containsKey(een), doel + ": a done place drops out");
                helper.assertTrue(na.isEmpty() || !m.get(een).equals(QuestStap.van(p, q).doel()) && na.containsValue(QuestStap.van(p, q).doel()),
                        doel + ": then the tracker goes to another one");
            }
        } finally {
            Z9VerhaalRegistry.vergeet(p);
            Vondsten.vergeet(p.getUUID());
            p.setPos(was);
        }
        helper.succeed();
    }
}
