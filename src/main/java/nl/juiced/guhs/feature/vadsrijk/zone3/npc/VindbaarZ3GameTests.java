package nl.juiced.guhs.feature.vadsrijk.zone3.npc;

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
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.imker.ImkerVerhaal;
import nl.juiced.guhs.feature.vadsrijk.npc.NpcApi;
import nl.juiced.guhs.feature.vadsrijk.npc.Quest;
import nl.juiced.guhs.feature.vadsrijk.npc.QuestStap;
import nl.juiced.guhs.feature.vadsrijk.npc.Questlog;
import nl.juiced.guhs.feature.vadsrijk.npc.Quests;
import nl.juiced.guhs.feature.vadsrijk.vondst.VondstLook;
import nl.juiced.guhs.feature.vadsrijk.vondst.Vondsten;
import nl.juiced.guhs.feature.verhaal.Praat;
import nl.juiced.guhs.gametest.GuhMockPlayer;
import nl.juiced.guhs.gametest.GuhTest;

/** 1.11.6 "Vindbaar", zone 3: looks, tips and place names; clicking the finds; the marks of the rings, lanterns and story spots. */
public class VindbaarZ3GameTests {
    private static final String B = "vadsrijk_vindbaar_z3";

    private static JsonObject taal(String t) throws java.io.IOException {
        try (var in = VindbaarZ3GameTests.class.getResourceAsStream("/assets/guhs/lang/" + t + ".json")) {
            return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        }
    }

    /** Every place an objective of zone 3 can ever point at. */
    private static Map<String, List<String>> plekken() {
        List<String> ringen = new ArrayList<>(), lantaarns = new ArrayList<>();
        for (int i = 1; i <= 7; i++) {
            ringen.add("ring_" + i);
        }
        for (int i = 1; i <= 4; i++) {
            lantaarns.add("lantaarn_" + i);
        }
        return Map.of("teller:" + Z3Haken.KUIKENS, List.copyOf(Z3NpcPlekken.KUIKEN.keySet()), "teller:" + Z3Haken.LICHTJES,
                List.copyOf(Z3NpcPlekken.LICHTJE.keySet()), "teller:" + Z3Haken.AANWIJZINGEN, List.copyOf(Z3NpcPlekken.AANWIJZING.keySet()),
                "z3_lantaarn:ring", ringen, "z3_grotlantaarn:aan", lantaarns, "poi:z3_capespeld", List.of("speld"), "z3:ei", List.of("ei"),
                "z3_imker:verslagen", List.of("luik"));
    }

    @GuhTest(template = "empty", batch = B)
    public static void elkDoelHeeftLookTipEnPlek(GameTestHelper helper) throws java.io.IOException {
        JsonObject nl = taal("nl_nl"), en = taal("en_us");
        for (Map.Entry<String, List<String>> e : plekken().entrySet()) {
            helper.assertTrue(Vondsten.alle().containsKey(e.getKey()), e.getKey() + " is registered");
            helper.assertTrue(VondstLook.van(e.getKey()) != null, e.getKey() + " has a look");
            for (String id : e.getValue()) {
                String k = VondstLook.plekKey(e.getKey(), id);
                helper.assertTrue(nl.has(k) && en.has(k), "place name " + k);
            }
        }
        // every doel of zone 3 with a look: an existing objective, a tip in both languages, an item that exists, a place
        int n = 0;
        for (Quest q : Quests.alle().values()) {
            if (!q.id().startsWith("z3_")) {
                continue;
            }
            for (Quest.Doel d : q.doelen()) {
                VondstLook l = VondstLook.van(d.doel());
                if (d.type() == Quest.Doel.Type.GEHEIM || d.type() == Quest.Doel.Type.MELD && d.n() > 1) {
                    helper.assertTrue(l != null && Vondsten.alle().containsKey(d.doel()), q.id() + ": " + d.doel() + " can be found");
                }
                if (l == null) {
                    continue;
                }
                n++;
                String k = VondstLook.tipKey(d.doel());
                helper.assertTrue(nl.has(k) && en.has(k), "tip " + k);
                List<String> items = new ArrayList<>(List.of(l.item()));
                l.plek().values().forEach(o -> items.add(o.has("item") ? o.get("item").getAsString() : ""));
                for (String it : items) {
                    helper.assertTrue(it.isEmpty() || BuiltInRegistries.ITEM.containsKey(Identifier.parse(it)), d.doel() + ": item " + it);
                }
                helper.assertTrue(!d.plek().isEmpty(), q.id() + ": " + d.doel() + " has a place");
            }
        }
        helper.assertTrue(n >= 28, "all looks of zone 3 belong to an objective: " + n);
        for (String id : Z3NpcRegistry.VONDST_ITEMS) {
            helper.assertTrue(nl.has("item.guhs.vr_z3_vondst_" + id) && en.has("item.guhs.vr_z3_vondst_" + id), "name of " + id);
            helper.assertTrue(VindbaarZ3GameTests.class.getResource("/assets/guhs/models/item/vr_z3_vondst_" + id + ".json") != null
                    && VindbaarZ3GameTests.class.getResource("/assets/guhs/items/vr_z3_vondst_" + id + ".json") != null, "model of " + id);
        }
        helper.succeed();
    }

    private static Quest neem(ServerPlayer p, String id) {
        Quest q = Quests.van(id);
        Questlog.neemAan(p, q);
        return q;
    }

    /** Runs {@code doe} with the player at that spot and puts them back before the next tick. */
    private static void bij(ServerPlayer p, BlockPos b, Runnable doe) {
        Vec3 was = p.position();
        p.setPos(b.getX() + 0.5, b.getY(), b.getZ() + 0.5);
        doe.run();
        p.setPos(was.x, was.y, was.z);
    }

    @GuhTest(template = "empty", batch = B)
    public static void vondstenKlikJe(GameTestHelper helper) {
        ServerPlayer p = GuhMockPlayer.of(helper);
        for (String[] s : new String[][] {{"z3_s01_kuikens", Z3Haken.KUIKENS}, {"z3_s04_lichtjes", Z3Haken.LICHTJES}}) {
            Questlog.wisAlles(p);
            Quest q = neem(p, s[0]);
            Map<String, BlockPos> plekken = s[1].equals(Z3Haken.KUIKENS) ? Z3NpcPlekken.KUIKEN : Z3NpcPlekken.LICHTJE;
            String doel = "teller:" + s[1];
            String eerste = plekken.keySet().iterator().next();
            BlockPos b = plekken.get(eerste);
            bij(p, b, () -> {
                Z3Haken.stap(p, helper.getLevel(), 0);
                helper.assertTrue(Questlog.waarde(p, q, 0) == 0, s[1] + ": walking to it finds nothing while the quest asks for a click");
                helper.assertTrue(b.equals(QuestStap.van(p, q).doel()), s[1] + ": the tracker points at the one you stand at");
                helper.assertTrue(Vondsten.pak(p, doel, eerste), s[1] + ": the click picks it up");
                helper.assertTrue(!Vondsten.pak(p, doel, eerste), s[1] + ": only once");
                BlockPos nu = QuestStap.van(p, q).doel();
                helper.assertTrue(Questlog.waarde(p, q, 0) == 1 && nu != null && !nu.equals(b) && plekken.containsValue(nu), s[1] + ": then the next one");
            });
            helper.assertTrue(!Vondsten.pak(p, doel, plekken.keySet().stream().skip(1).findFirst().orElseThrow()), s[1] + ": not from far away");
            plekken.forEach((id, pos) -> bij(p, pos, () -> Vondsten.pak(p, doel, id)));
            helper.assertTrue(Questlog.allesKlaar(p, q), s[1] + ": all spots clicked = done");
        }
        Z3Haken.vergeet(p);
        Questlog.wisAlles(p);
        helper.succeed();
    }

    @GuhTest(template = "empty", batch = B)
    public static void imkerBegintZonderQuest(GameTestHelper helper) {
        ServerPlayer p = GuhMockPlayer.of(helper);
        Questlog.wisAlles(p);
        Z3Haken.vergeet(p);
        Quest q = Quests.van("z3_geheim_imker");
        String doel = "teller:" + Z3Haken.AANWIJZINGEN;
        // the first clue is still found by walking to it: that starts the secret
        bij(p, Z3NpcPlekken.AANWIJZING.get("koningin"), () -> Z3Haken.geheimen(p, helper.getLevel()));
        Praat.vergeet(p);
        helper.assertTrue(Questlog.actief(p, q.id()) && Questlog.waarde(p, q, 0) == 1, "the first clue starts the quest");
        // puzzle: first the area
        helper.assertTrue(Z3NpcPlekken.PLEIN.equals(QuestStap.van(p, q).doel()), "the tracker points at the area first");
        bij(p, Z3NpcPlekken.AANWIJZING.get("luik"), () -> {
            Z3Haken.geheimen(p, helper.getLevel());
            helper.assertTrue(Questlog.waarde(p, q, 0) == 1, "now they are clicked");
        });
        Z3NpcPlekken.AANWIJZING.forEach((id, b) -> bij(p, b, () -> {
            Vondsten.pak(p, doel, id);
            Praat.vergeet(p);
        }));
        helper.assertTrue(Questlog.waarde(p, q, 0) == 5 && Questlog.vlag(p, ImkerVerhaal.OPEN), "5 clues: the hatch opens");
        helper.assertTrue(ImkerVerhaal.luik().equals(QuestStap.van(p, q).doel()), "then the tracker points at the hatch");
        Z3Haken.vergeet(p);
        Questlog.zetVlag(p, ImkerVerhaal.OPEN, false);
        Questlog.wisAlles(p);
        helper.succeed();
    }

    @GuhTest(template = "empty", batch = B)
    public static void ringenEnLantaarns(GameTestHelper helper) {
        ServerPlayer p = GuhMockPlayer.of(helper);
        Questlog.wisAlles(p);
        Z3Haken.vergeet(p);
        Quest hq10 = neem(p, Z3Haken.HQ10);
        for (int i = 1; i <= 7; i++) {
            BlockPos ring = Z3NpcPlekken.poi("z3_ring_" + i);
            helper.assertTrue(ring.equals(QuestStap.van(p, hq10).doel()), "the tracker points at ring " + i);
            helper.assertTrue(Vondsten.mist(p, hq10.doelen().get(0)).size() == 1, "only the next ring is marked");
            bij(p, ring, () -> Z3Haken.ringen(p, helper.getLevel()));
            Praat.vergeet(p);
        }
        helper.assertTrue(Questlog.doelKlaar(p, hq10, 0) && Vondsten.mist(p, hq10.doelen().get(0)).isEmpty(), "7 rings lit");
        helper.assertTrue(Vondsten.mist(p, hq10.doelen().get(3)).isEmpty(), "the pin is not marked before the Count is gone");
        NpcApi.meld(p, "z3_piepvel", "verslagen");
        NpcApi.meld(p, "z3", "flash_f1");
        helper.assertTrue(Z3NpcPlekken.poi("z3_capespeld").equals(QuestStap.van(p, hq10).doel()), "then the pin");

        Quest hq12 = neem(p, Z3Haken.HQ12);
        Quest.Doel d = hq12.doelen().get(2);
        for (int i = 4; i >= 1; i--) {
            helper.assertTrue(Vondsten.mist(p, d).size() == i, i + " lanterns left");
            BlockPos b = Z3NpcPlekken.poi("z3_grotlantaarn_" + i);
            bij(p, b, () -> Z3Haken.verhaal(p, helper.getLevel(), 0));
        }
        helper.assertTrue(Questlog.doelKlaar(p, hq12, 2) && Vondsten.mist(p, d).isEmpty(), "4 lanterns lit");

        Quest hq13 = neem(p, Z3Haken.HQ13);
        bij(p, Z3NpcPlekken.PLEIN, () -> helper.assertTrue(Z3NpcPlekken.poi("z3_hartpoort").equals(QuestStap.van(p, hq13).doel()), "from outside: the gate"));
        bij(p, Z3NpcPlekken.BAAS.get("z3_hartzaal_bleu"), () -> helper.assertTrue(
                Z3NpcPlekken.BAAS.get("z3_hartzaal_wortelwurger").equals(QuestStap.van(p, hq13).doel()), "inside the ring: the hall"));
        NpcApi.meld(p, "z3_wortelwurger", "verslagen");
        NpcApi.meld(p, "z3_nestwachter", "opgevrolijkt");
        helper.assertTrue(Vondsten.mist(p, hq13.doelen().get(3)).isEmpty(), "the egg is not marked yet");
        NpcApi.meld(p, "z3_bleu", "verslagen");
        helper.assertTrue(Z3NpcPlekken.poi("z3_nestkamer").equals(QuestStap.van(p, hq13).doel()), "three guards done: the egg");
        Z3Haken.vergeet(p);
        Z3Verhaal.vergeet(p);
        CompoundTag leeg = Questlog.map(p, Z3Haken.GROT);
        helper.assertTrue(leeg.isEmpty(), "cleaned up");
        Questlog.wisAlles(p);
        helper.succeed();
    }
}
