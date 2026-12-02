package nl.juiced.guhs.feature.vadsrijk.zone6.verhaal;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.locale.Language;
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

/** 1.11.6 "Vindbaar" in zone 6 ({@link Z6Vindbaar}): looks, texts, clicking and the tracker. */
public class VindbaarZ6GameTests {
    private static final String B = "vadsrijk_vindbaar_z6";

    private static Map<String, String> taal(String l) {
        try (var in = VindbaarZ6GameTests.class.getResourceAsStream("/assets/guhs/lang/" + l + ".json")) {
            Map<String, String> m = new java.util.HashMap<>();
            com.google.gson.JsonParser.parseReader(new java.io.InputStreamReader(in, java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject().entrySet()
                    .forEach(e -> m.put(e.getKey(), e.getValue().getAsString()));
            return m;
        } catch (Exception e) {
            throw new IllegalStateException(l, e);
        }
    }

    /** Objective -> its spot ids. */
    private static Map<String, List<String>> doelen() {
        Map<String, List<String>> m = new java.util.LinkedHashMap<>();
        Z6VerhaalPlekken.VONDST.forEach((s, p) -> m.put("teller:" + s, new ArrayList<>(p.keySet())));
        Z6Vindbaar.PLEKKEN.keySet().forEach(d -> m.put(d, List.of(Z6Vindbaar.PLEK)));
        m.put(Z6Vindbaar.SOEP_DOEL, List.of("z6_vluchteling_1", "z6_vluchteling_2", "z6_vluchteling_3"));
        return m;
    }

    @GuhTest(template = "empty", batch = B)
    public static void elkDoelHeeftEenBeeldEnTeksten(GameTestHelper helper) {
        Map<String, String> nl = taal("nl_nl"), en = taal("en_us");
        List<String> fout = new ArrayList<>();
        doelen().forEach((doel, ids) -> {
            VondstLook l = VondstLook.van(doel);
            if (l == null || !Vondsten.alle().containsKey(doel)) {
                fout.add(doel + ": no look or not registered");
                return;
            }
            List<String> items = new ArrayList<>(List.of(l.item()));
            l.plek().values().forEach(o -> items.add(o.has("item") ? o.get("item").getAsString() : ""));
            for (String i : items) {
                if (!i.isEmpty() && !BuiltInRegistries.ITEM.containsKey(Identifier.parse(i))) {
                    fout.add(doel + ": no item " + i);
                }
            }
            if (!ids.containsAll(l.plek().keySet())) {
                fout.add(doel + ": a look for a spot that does not exist " + l.plek().keySet());
            }
            if (doel.startsWith("teller:") && (l.item().isEmpty() || l.vanzelf() || !Vondsten.neemtOver(doel.substring(7)))) {
                fout.add(doel + ": a find is an object you click");
            }
            List<String> keys = new ArrayList<>(List.of(VondstLook.tipKey(doel)));
            ids.forEach(id -> keys.add(VondstLook.plekKey(doel, id)));
            for (String k : keys) {
                if (!nl.containsKey(k) || !en.containsKey(k)) {
                    fout.add("no text " + k);
                }
            }
        });
        // no find quest without objects
        for (Quest q : Quests.alle().values()) {
            if (q.id().startsWith("z6_")) {
                for (Quest.Doel d : q.doelen()) {
                    if (d.type() == Quest.Doel.Type.GEHEIM && !doelen().containsKey(d.doel())) {
                        fout.add(q.id() + " " + d.doel() + ": a find without objects");
                    }
                }
            }
        }
        for (String doel : doelen().keySet()) {
            if (Quests.alle().values().stream().noneMatch(q -> q.doelen().stream().anyMatch(d -> d.doel().equals(doel)))) {
                fout.add(doel + ": no quest has this objective");
            }
        }
        helper.assertTrue(fout.isEmpty(), "zone 6: " + fout);
        helper.succeed();
    }

    /** A click beyond the server's reach must not be possible: an object never stands far from its spot. */
    @GuhTest(template = "empty", batch = B)
    public static void voorwerpenStaanBijHunPlek(GameTestHelper helper) {
        for (String doel : doelen().keySet()) {
            VondstLook l = VondstLook.van(doel);
            List<com.google.gson.JsonObject> ls = new ArrayList<>(List.of(new com.google.gson.JsonObject()));
            ls.addAll(l.plek().values());
            for (var o : ls) {
                double dx = o.has("dx") ? o.get("dx").getAsDouble() : l.dx(), dz = o.has("dz") ? o.get("dz").getAsDouble() : l.dz();
                double h = o.has("hoog") ? o.get("hoog").getAsDouble() : l.hoog();
                helper.assertTrue(Math.hypot(dx, dz) <= 2.7 && Math.abs(h) <= 2.5, doel + ": the object stands at its spot: " + dx + " " + h + " " + dz);
            }
        }
        helper.succeed();
    }

    @GuhTest(template = "empty", batch = B, timeoutTicks = 400)
    public static void klikkenEnDeVolgende(GameTestHelper helper) {
        ServerPlayer p = GuhMockPlayer.of(helper);
        Z6VerhaalRegistry.vergeet(p);
        Z6VerhaalRegistry.klaarzetten(p);
        QuestStap.TEST_IN_RIJK.add(p.getUUID());
        Vec3 was = p.position();
        for (String soort : Z6VerhaalPlekken.VONDST.keySet()) {
            Quest q = Quests.van(Z6VerhaalPlekken.VONDST_QUEST.get(soort));
            Questlog.neemAan(p, q);
            helper.assertTrue(Questlog.actief(p, q.id()), q.id() + " runs");
            String doel = "teller:" + soort;
            Map<String, BlockPos> plekken = Z6VerhaalPlekken.VONDST.get(soort);
            int i = 0;
            for (var e : plekken.entrySet()) {
                if (++i > q.doelen().get(0).n()) {
                    break;
                }
                BlockPos b = e.getValue();
                Praat.vergeet(p);
                p.setPos(b.getX() + 0.5, b.getY(), b.getZ() + 0.5);
                Z6Haken.stap(p, helper.getLevel());
                helper.assertTrue(!Questlog.map(p, soort).getBooleanOr(e.getKey(), false), doel + " " + e.getKey() + ": walking past finds nothing");
                QuestStap s = QuestStap.van(p, q);
                helper.assertTrue(b.equals(s.doel()), doel + ": the tracker points at the nearest one, " + b + ", not " + s.doel());
                helper.assertTrue(!Vondsten.pak(p, doel, "bestaat_niet"), "an unknown spot gives nothing");
                p.setPos(b.getX() + 20.5, b.getY(), b.getZ() + 0.5);
                helper.assertTrue(!Vondsten.pak(p, doel, e.getKey()), doel + ": not from 20 blocks away");
                p.setPos(b.getX() + 0.5, b.getY(), b.getZ() + 0.5);
                helper.assertTrue(Vondsten.pak(p, doel, e.getKey()), doel + " " + e.getKey() + ": clicked");
                helper.assertTrue(Questlog.map(p, soort).getBooleanOr(e.getKey(), false), doel + " " + e.getKey() + ": remembered");
                if (!Questlog.doelKlaar(p, q, 0)) {
                    BlockPos na = QuestStap.van(p, q).doel();
                    helper.assertTrue(na != null && !na.equals(b) && plekken.containsValue(na), doel + ": then the tracker goes to another one");
                }
            }
            helper.assertTrue(Questlog.doelKlaar(p, q, 0), doel + " done after " + q.doelen().get(0).n() + " clicks");
        }
        p.setPos(was.x, was.y, was.z);
        QuestStap.TEST_IN_RIJK.remove(p.getUUID());
        Praat.vergeet(p);
        Z6VerhaalRegistry.vergeet(p);
        helper.succeed();
    }

    /** The marks come in story order, and the soup goes to the refugees who have none. */
    @GuhTest(template = "empty", batch = B)
    public static void merkInVolgorde(GameTestHelper helper) {
        ServerPlayer p = GuhMockPlayer.of(helper);
        Z6VerhaalRegistry.vergeet(p);
        Z6VerhaalRegistry.klaarzetten(p);
        Quest q = Quests.van("z6_s06_norias");
        Questlog.neemAan(p, q);
        helper.assertTrue(Vondsten.mist(p, q.doelen().get(0)).containsValue(Z6VerhaalPlekken.poi("z6_noria_1")) && Vondsten.mist(p, q.doelen().get(1)).isEmpty(),
                "only the first noria has a mark");
        p.setPos(Vec3.atBottomCenterOf(Z6VerhaalPlekken.poi("z6_noria_1")));
        Z6Haken.stap(p, helper.getLevel());
        helper.assertTrue(Vondsten.mist(p, q.doelen().get(0)).isEmpty() && Vondsten.mist(p, q.doelen().get(1)).containsValue(Z6VerhaalPlekken.poi("z6_noria_2")),
                "then the second");
        Quest soep = Quests.van("z6_s15_oostroute");
        Questlog.neemAan(p, soep);
        helper.assertTrue(Vondsten.mist(p, soep.doelen().get(0)).size() == 3, "three refugees without soup");
        Questlog.map(p, Z6Haken.SOEP).putBoolean("z6_vluchteling_1", true);
        helper.assertTrue(Vondsten.mist(p, soep.doelen().get(0)).keySet().equals(java.util.Set.of("z6_vluchteling_2", "z6_vluchteling_3")), "two left");
        Praat.vergeet(p);
        Z6VerhaalRegistry.vergeet(p);
        helper.assertTrue(Language.getInstance().has("vadsrijk.vondst.tip.z6_soep.kom"), "tip");
        helper.succeed();
    }
}
