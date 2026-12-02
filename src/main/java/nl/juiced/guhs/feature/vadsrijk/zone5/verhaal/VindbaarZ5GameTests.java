package nl.juiced.guhs.feature.vadsrijk.zone5.verhaal;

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
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.npc.Quest;
import nl.juiced.guhs.feature.vadsrijk.npc.QuestPlek;
import nl.juiced.guhs.feature.vadsrijk.npc.QuestStap;
import nl.juiced.guhs.feature.vadsrijk.npc.Questlog;
import nl.juiced.guhs.feature.vadsrijk.npc.Quests;
import nl.juiced.guhs.feature.vadsrijk.vondst.VondstLook;
import nl.juiced.guhs.feature.vadsrijk.vondst.Vondsten;
import nl.juiced.guhs.gametest.GuhMockPlayer;
import nl.juiced.guhs.gametest.GuhTest;

/**
 * 1.11.6 "Vindbaar" in zone 5 (run: {@code -Pgt=VindbaarZ5GameTests}): every objective with objects has a look, a tip and place names in
 * both languages; every spot of every zone-5 objective can be picked up / counted; the tracker goes to another missing spot.
 */
public class VindbaarZ5GameTests {
    private static final String B = "vadsrijk_vindbaar_z5";

    private static JsonObject lang(String taal) throws Exception {
        return JsonParser.parseReader(new InputStreamReader(VindbaarZ5GameTests.class.getResourceAsStream("/assets/guhs/lang/" + taal + ".json"),
                StandardCharsets.UTF_8)).getAsJsonObject();
    }

    private static Quest quest(String id) {
        return Quests.van(id);
    }

    private static void zet(ServerPlayer p, String id, int... v) {
        CompoundTag qs = Questlog.data(p).getCompoundOrEmpty("q");
        Questlog.data(p).put("q", qs);
        CompoundTag t = new CompoundTag();
        t.putInt("s", Questlog.ACTIEF);
        t.putIntArray("v", v);
        qs.put(id, t);
    }

    private static void naar(ServerPlayer p, BlockPos b) {
        p.setPos(b.getX() + 0.5, b.getY(), b.getZ() + 0.5);
    }

    private static ServerPlayer speler(GameTestHelper helper) {
        ServerPlayer p = GuhMockPlayer.of(helper);
        Z5VerhaalRegistry.vergeet(p);
        Questlog.wisAlles(p);
        return p;
    }

    @GuhTest(template = "empty", batch = B)
    public static void looksTipsEnPlekken(GameTestHelper helper) throws Exception {
        JsonObject nl = lang("nl_nl"), en = lang("en_us");
        List<String> fout = new ArrayList<>();
        ServerPlayer p = speler(helper);
        int looks = 0;
        for (Quest q : Quests.alle().values()) {
            if (!q.id().startsWith("z5_")) {
                continue;
            }
            for (Quest.Doel d : q.doelen()) {
                boolean wandel = d.type() == Quest.Doel.Type.GEBIED || d.type() == Quest.Doel.Type.GEHEIM || d.doel().startsWith("z5_verhoor:");
                VondstLook look = VondstLook.van(d.doel());
                if (look == null) {
                    if (wandel) {
                        fout.add(q.id() + " " + d.doel() + ": no look");
                    }
                    continue;
                }
                looks++;
                String tip = VondstLook.tipKey(d.doel());
                if (!nl.has(tip) || !en.has(tip)) {
                    fout.add("no tip " + tip);
                }
                if (!look.item().isEmpty() && !BuiltInRegistries.ITEM.containsKey(Identifier.parse(look.item()))) {
                    fout.add(d.doel() + ": unknown item " + look.item());
                }
                if (!Vondsten.alle().containsKey(d.doel()) && QuestPlek.pos(null, d.plek()) == null) {
                    fout.add(d.doel() + ": no spot for the mark");
                }
            }
        }
        for (Map.Entry<String, Vondsten.Soort> e : Vondsten.alle().entrySet()) {
            String doel = e.getKey();
            if (!doel.contains("z5")) {
                continue;
            }
            if (VondstLook.van(doel) == null) {
                fout.add("registered without a look: " + doel);
            }
            List<String> ids = new ArrayList<>(doel.equals("z5_soep:kom") ? List.of("z5_vluchteling_1", "z5_vluchteling_2", "z5_vluchteling_3", "z5_vluchteling_4")
                    : e.getValue().vind() != null ? e.getValue().mist().apply(p).keySet() : List.of("plek"));
            if (ids.isEmpty()) {
                fout.add(doel + ": no spots");
            }
            for (String id : ids) {
                String k = VondstLook.plekKey(doel, id);
                if (!nl.has(k) || !en.has(k)) {
                    fout.add("no place name " + k);
                }
            }
        }
        helper.assertTrue(looks > 30 && fout.isEmpty(), looks + " looks; " + fout);
        helper.succeed();
    }

    /** Every berry and every ball: clicked one by one from right next to it; the tracker then points at one you still miss. */
    @GuhTest(template = "empty", batch = B, timeoutTicks = 200)
    public static void allesOpTePakken(GameTestHelper helper) {
        ServerPlayer p = speler(helper);
        Vec3 was = p.position();
        try {
            for (String id : List.of("z5_s01_bessen", "z5_s10_wol")) {
                Quest q = quest(id);
                Quest.Doel d = q.doelen().get(0);
                zet(p, id, 0);
                Map<String, BlockPos> over = Vondsten.mist(p, d);
                helper.assertTrue(over.size() == d.n(), id + ": all " + d.n() + " spots open: " + over);
                int n = 0;
                for (Map.Entry<String, BlockPos> e : over.entrySet()) {
                    naar(p, e.getValue().offset(0, 0, 200));
                    helper.assertTrue(!Vondsten.pak(p, d.doel(), e.getKey()), id + " " + e.getKey() + ": not from far away");
                    naar(p, e.getValue().offset(2, 0, 0));
                    Z5Haken.geheimen(p, helper.getLevel());
                    helper.assertTrue(Questlog.waarde(p, q, 0) == n, id + " " + e.getKey() + ": walking up to it does not find it");
                    QuestStap s = QuestStap.van(p, q);
                    helper.assertTrue(e.getValue().equals(s.doel()) && s.waar().getContents() instanceof TranslatableContents t
                            && t.getKey().equals("vadsrijk.vondst.volgende"), id + ": the tracker goes to the nearest one: " + s.doel());
                    helper.assertTrue(Vondsten.pak(p, d.doel(), e.getKey()), id + " " + e.getKey() + ": picked up");
                    helper.assertTrue(!Vondsten.pak(p, d.doel(), e.getKey()) && Questlog.waarde(p, q, 0) == ++n, id + " " + e.getKey() + ": once");
                    if (n < d.n()) {
                        BlockPos volgende = QuestStap.van(p, q).doel();
                        helper.assertTrue(volgende != null && !volgende.equals(e.getValue()) && Vondsten.mist(p, d).containsValue(volgende),
                                id + ": then the tracker goes to another missing one: " + volgende);
                    }
                }
                helper.assertTrue(Questlog.allesKlaar(p, q), id + ": all found");
                Questlog.vergeet(p, id);
            }
            // the safety net: standing right on one for 20 s finds it too
            Quest q = quest("z5_s10_wol");
            Questlog.data(p).remove(Z5Haken.BOLLEN);
            zet(p, q.id(), 0);
            naar(p, Z5VerhaalPlekken.BOL.get("bol_1"));
            for (int i = 0; i < Z5Haken.VANZELF_NA - 1; i++) {
                Z5Haken.geheimen(p, helper.getLevel());
            }
            helper.assertTrue(Questlog.waarde(p, q, 0) == 0, "not yet");
            Z5Haken.geheimen(p, helper.getLevel());
            helper.assertTrue(Questlog.waarde(p, q, 0) == 1, "20 s on the spot: found");
        } finally {
            p.setPos(was.x, was.y, was.z);
            Z5VerhaalRegistry.vergeet(p);
            Questlog.wisAlles(p);
        }
        helper.succeed();
    }

    /** The lectern, the lockers, the logbook and Flap: a click, from the spot in front of it; standing there for 20 s counts too. */
    @GuhTest(template = "empty", batch = B, timeoutTicks = 200)
    public static void klikDingen(GameTestHelper helper) {
        ServerPlayer p = speler(helper);
        Vec3 was = p.position();
        try {
            for (Map.Entry<String, BlockPos> e : Z5VerhaalPlekken.KLIK.entrySet()) {
                String doel = "poi:" + e.getKey();
                BlockPos poi = Z5VerhaalPlekken.poi(e.getKey());
                helper.assertTrue(poi.closerThan(e.getValue(), 4), doel + ": the thing is right at its spot: " + poi + " " + e.getValue());
                Quest q = Quests.alle().values().stream().filter(x -> x.doelen().stream().anyMatch(d -> d.doel().equals(doel))).findFirst().orElseThrow();
                int i = q.doelen().indexOf(q.doelen().stream().filter(d -> d.doel().equals(doel)).findFirst().orElseThrow());
                int[] v = new int[q.doelen().size()];
                for (int j = 0; j < i; j++) {
                    v[j] = q.doelen().get(j).n();
                }
                zet(p, q.id(), v);
                naar(p, poi);
                helper.assertTrue(e.getValue().equals(QuestStap.van(p, q).doel()), doel + ": the tracker points at the thing itself");
                helper.assertTrue(Vondsten.pak(p, doel, "plek") && Questlog.doelKlaar(p, q, i), doel + ": clicked");
                // the safety net, for who cannot click it
                zet(p, q.id(), v.clone());
                for (int k = 0; k < Z5Haken.VANZELF_NA; k++) {
                    Z5Haken.plekken(p, helper.getLevel());
                }
                helper.assertTrue(Questlog.doelKlaar(p, q, i), doel + ": 20 s at the spot counts too");
                Questlog.vergeet(p, q.id());
            }
            helper.assertTrue(Z5Speurwerk.heeft(p, "haren") && Z5Speurwerk.heeft(p, "bevelbrief") && Z5Speurwerk.heeft(p, "logboek")
                    && !Z5Haken.eenmaligNog(p, "flap"), "the clues and Flap were given");
        } finally {
            p.setPos(was.x, was.y, was.z);
            Z5VerhaalRegistry.vergeet(p);
            Questlog.wisAlles(p);
        }
        helper.succeed();
    }

    /** The soup: the four refugees, only those without a bowl, only while the bowls are handed out. The interrogations: only when open. */
    @GuhTest(template = "empty", batch = B)
    public static void soepEnVerhoren(GameTestHelper helper) {
        ServerPlayer p = speler(helper);
        try {
            Quest q = quest(Z5Haken.HQ04);
            Quest.Doel kom = q.doelen().get(1);
            helper.assertTrue(Vondsten.mist(p, kom).isEmpty(), "no quest: no soup");
            zet(p, q.id(), 1, 0, 0, 0);
            helper.assertTrue(Vondsten.mist(p, kom).size() == 4, "four refugees: " + Vondsten.mist(p, kom));
            CompoundTag soep = Questlog.map(p, Z5Haken.SOEP);
            soep.putBoolean("z5_vluchteling_1", true);
            soep.putBoolean("z5_vluchteling_3", true);
            zet(p, q.id(), 1, 2, 0, 0);
            helper.assertTrue(Vondsten.mist(p, kom).keySet().equals(java.util.Set.of("z5_vluchteling_2", "z5_vluchteling_4")), "the two without a bowl");
            BlockPos doel = QuestStap.van(p, q).doel();
            helper.assertTrue(Vondsten.mist(p, kom).containsValue(doel), "the tracker goes to one of them: " + doel);
            // the archivist: not before the lectern is done, then she is the target; the memory of old interrogations does not matter
            Quest mol = quest(Z5Haken.HQ03);
            Quest.Doel inkt = mol.doelen().get(2);
            zet(p, mol.id(), 1, 0, 0, 0, 0, 0);
            helper.assertTrue(Vondsten.mist(p, inkt).isEmpty() && QuestStap.van(p, mol).doel().equals(Z5VerhaalPlekken.KLIK.get("z5_lessenaar")), "first the lectern");
            zet(p, mol.id(), 1, 1, 0, 0, 0, 0);
            helper.assertTrue(Vondsten.mist(p, inkt).size() == 1 && QuestStap.van(p, mol).doel().equals(Vondsten.mist(p, inkt).get("plek")), "then the archivist");
            // the telescope itself
            Quest oog = quest(Z5Haken.OOG);
            zet(p, oog.id(), 1, 0);
            helper.assertTrue(Z5VerhaalPlekken.TELESCOOP.equals(QuestStap.van(p, oog).doel()), "the tracker points at the telescope");
        } finally {
            Z5VerhaalRegistry.vergeet(p);
            Questlog.wisAlles(p);
        }
        helper.succeed();
    }
}
