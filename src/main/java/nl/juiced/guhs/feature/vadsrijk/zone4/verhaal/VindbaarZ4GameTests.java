package nl.juiced.guhs.feature.vadsrijk.zone4.verhaal;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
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
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.npc.Quest;
import nl.juiced.guhs.feature.vadsrijk.npc.QuestStap;
import nl.juiced.guhs.feature.vadsrijk.npc.Questlog;
import nl.juiced.guhs.feature.vadsrijk.npc.Quests;
import nl.juiced.guhs.feature.vadsrijk.vondst.VondstLook;
import nl.juiced.guhs.feature.vadsrijk.vondst.Vondsten;
import nl.juiced.guhs.gametest.GuhMockPlayer;
import nl.juiced.guhs.gametest.GuhTest;

/** "Vindbaar" (1.11.6), zone 4: every find is an object with a tip and place names, a click finds it, the tracker goes to the next one. */
public class VindbaarZ4GameTests {
    private static final String B = "vadsrijk_vindbaar_z4";

    private static JsonObject taal(String t) {
        try (InputStreamReader r = new InputStreamReader(VindbaarZ4GameTests.class.getResourceAsStream("/assets/guhs/lang/" + t + ".json"),
                StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(r).getAsJsonObject();
        } catch (java.io.IOException e) {
            throw new IllegalStateException(e);
        }
    }

    private static List<Quest> quests() {
        List<Quest> l = new ArrayList<>();
        Quests.alle().values().forEach(q -> {
            if (q.id().startsWith("z4_")) {
                l.add(q);
            }
        });
        return l;
    }

    @GuhTest(template = "empty", batch = B)
    public static void allesHeeftEenUiterlijk(GameTestHelper helper) {
        ServerPlayer p = GuhMockPlayer.of(helper);
        Questlog.wisAlles(p);
        Z4Haken.vergeet(p);
        JsonObject nl = taal("nl_nl"), en = taal("en_us");
        Set<String> doelen = new HashSet<>();
        quests().forEach(q -> q.doelen().forEach(d -> doelen.add(d.doel())));
        for (String doel : Z4Haken.VONDSTEN) {
            helper.assertTrue(doelen.contains(doel) && VondstLook.van(doel) != null, doel + ": a quest objective with a look");
        }
        VondstLook.alle().forEach((doel, look) -> {
            if (!doelen.contains(doel)) {
                return;
            }
            String tip = VondstLook.tipKey(doel);
            helper.assertTrue(nl.has(tip) && en.has(tip), tip);
            helper.assertTrue(look.item().isEmpty() || BuiltInRegistries.ITEM.containsKey(Identifier.parse(look.item())), doel + ": item " + look.item());
            look.plek().forEach((id, o) -> helper.assertTrue(!o.has("item") || BuiltInRegistries.ITEM.containsKey(Identifier.parse(o.get("item").getAsString())),
                    doel + " " + id + ": item"));
        });
        Map<String, Map<String, BlockPos>> plekken = Map.of("teller:" + Z4Haken.TIJ, Z4VerhaalPlekken.TIJKNUFFEL, "teller:" + Z4Haken.WRAK,
                Z4VerhaalPlekken.WRAKKNUFFEL, "teller:" + Z4Haken.VLIEGERSPUL, Z4VerhaalPlekken.VLIEGERSPUL, "teller:" + Z4Haken.PARELS,
                Z4VerhaalPlekken.PARELS, "teller:" + Z4Haken.SCHELPEN, Z4VerhaalPlekken.SCHELPEN, "teller:" + Z4Haken.BIJTJES, Z4VerhaalPlekken.BIJTJES,
                "teller:" + Z4Haken.BLOEMEN, Z4VerhaalPlekken.BLOEMEN, "teller:" + Z4Haken.LAMPIONHAKEN, Z4VerhaalPlekken.LAMPIONHAKEN,
                "teller:" + Z4Haken.MISTBRIEVEN, Z4VerhaalPlekken.MISTBRIEVEN);
        plekken.forEach((doel, m) -> m.keySet().forEach(id -> naam(helper, nl, en, doel, id)));
        Z4VerhaalPlekken.GROTE_KNUFFEL.keySet().forEach(id -> naam(helper, nl, en, "poi:z4_grote_knuffel_" + id.substring(6), id));
        for (String g : List.of("haven", "kade", "koraal", "wrak", "vuurtoren")) {
            naam(helper, nl, en, "z4_vis:gevangen", "z4_vis_" + g);
        }
        helper.assertTrue(Z4Haken.visplek(p).size() == 1 && Vondsten.neemtOver(Z4Haken.SCHELPEN) && !Vondsten.neemtOver(Z4Haken.PARELS)
                && !Vondsten.neemtOver(Z4Haken.KNUFFELS), "one fishing spot; shells are clicked, pearls are dived up, secrets stay secrets");
        helper.succeed();
    }

    private static void naam(GameTestHelper helper, JsonObject nl, JsonObject en, String doel, String id) {
        String k = VondstLook.plekKey(doel, id);
        helper.assertTrue(nl.has(k) && en.has(k), k);
    }

    /** Every find quest from the first spot to the last one: only by clicks (the pearls: by swimming there), the tracker always at one that is left. */
    @GuhTest(template = "empty", batch = B, timeoutTicks = 400)
    public static void elkeVondstKlikbaar(GameTestHelper helper) {
        ServerPlayer p = GuhMockPlayer.of(helper);
        Vec3 was = p.position();
        for (Quest q : quests()) {
            for (int i = 0; i < q.doelen().size(); i++) {
                Quest.Doel d = q.doelen().get(i);
                if (!Z4Haken.VONDSTEN.contains(d.doel())) {
                    continue;
                }
                Questlog.wisAlles(p);
                Z4Haken.vergeet(p);
                Z4Verhaal.vergeet(p);
                Questlog.neemAan(p, q);
                Z4Verhaal.vergeet(p);
                for (int j = 0; j < i; j++) {
                    Quest.Doel e = q.doelen().get(j);
                    Questlog.tel(p, e.type(), x -> x == e, e.n());
                }
                Map<String, BlockPos> alle = Vondsten.mist(p, d);
                helper.assertTrue(alle.size() == d.n(), q.id() + ": " + alle.size() + " spots for " + d.n());
                for (int n = 0; n < d.n(); n++) {
                    // (objectives that may be done in any order (Vondsten.groep): the tracker may take another open one that is nearer)
                    java.util.Set<BlockPos> open = new java.util.HashSet<>();
                    for (int j = 0; j < q.doelen().size(); j++) {
                        if (!Questlog.doelKlaar(p, q, j)) {
                            open.addAll(Vondsten.mist(p, q.doelen().get(j)).values());
                        }
                    }
                    BlockPos b = Vondsten.mist(p, d).values().stream().min(java.util.Comparator.comparingDouble(x -> x.distToCenterSqr(p.position()))).orElse(null);
                    BlockPos t = QuestStap.van(p, q).doel();
                    helper.assertTrue(t != null && open.contains(t), q.id() + " " + d.doel() + ": the tracker points at a missing spot: " + t);
                    p.setPos(b.getX() + 1.5, b.getY(), b.getZ() + 0.5);
                    if (VondstLook.van(d.doel()).vanzelf()) {
                        Z4Haken.stap(p, helper.getLevel(), 100000L);
                    } else {
                        helper.assertTrue(Z4Haken.grijp(p), q.id() + " " + d.doel() + ": clicked at " + b);
                        Z4Haken.stap(p, helper.getLevel(), 100000L);
                    }
                    helper.assertTrue(Vondsten.mist(p, d).size() == d.n() - 1 - n, q.id() + " " + d.doel() + ": one spot less after " + b);
                    p.setPos(was.x, was.y, was.z);
                }
                helper.assertTrue(Questlog.doelKlaar(p, q, i), q.id() + " " + d.doel() + " done");
            }
        }
        Z4Verhaal.vergeet(p);
        Z4Haken.vergeet(p);
        Questlog.wisAlles(p);
        helper.succeed();
    }

    /** z4_hq03: four islands in any order: the tracker takes the nearest big knuffel and names the others. */
    @GuhTest(template = "empty", batch = B)
    public static void grooteKnuffelsInElkeVolgorde(GameTestHelper helper) {
        ServerPlayer p = GuhMockPlayer.of(helper);
        Questlog.wisAlles(p);
        Z4Haken.vergeet(p);
        Quest q = Quests.van(Z4Haken.HQ03);
        Questlog.neemAan(p, q);
        Z4Verhaal.vergeet(p);
        Vec3 was = p.position();
        BlockPos drie = Z4VerhaalPlekken.GROTE_KNUFFEL.get("groot_3");
        p.setPos(drie.getX() + 1.5, drie.getY(), drie.getZ() + 0.5);
        helper.assertTrue(drie.equals(QuestStap.van(p, q).doel()) && QuestStap.van(p, q).extra() != null, "the nearest of the four, the others named");
        helper.assertTrue(Z4Haken.grijp(p) && Questlog.doelKlaar(p, q, 2) && !Questlog.doelKlaar(p, q, 0), "the third one first");
        helper.assertTrue(!drie.equals(QuestStap.van(p, q).doel()), "then another one");
        p.setPos(was.x, was.y, was.z);
        Z4Verhaal.vergeet(p);
        Z4Haken.vergeet(p);
        Questlog.wisAlles(p);
        helper.succeed();
    }
}
