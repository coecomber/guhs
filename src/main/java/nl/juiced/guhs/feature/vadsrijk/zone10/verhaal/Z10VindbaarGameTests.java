package nl.juiced.guhs.feature.vadsrijk.zone10.verhaal;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.google.gson.JsonObject;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.locale.Language;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.npc.Quest;
import nl.juiced.guhs.feature.vadsrijk.npc.QuestStap;
import nl.juiced.guhs.feature.vadsrijk.npc.Questlog;
import nl.juiced.guhs.feature.vadsrijk.npc.Quests;
import nl.juiced.guhs.feature.vadsrijk.vondst.VondstLook;
import nl.juiced.guhs.feature.vadsrijk.vondst.Vondsten;
import nl.juiced.guhs.feature.vadsrijk.zone10.Z10Ids;
import nl.juiced.guhs.feature.vadsrijk.zone10.Z10Stand;
import nl.juiced.guhs.feature.vadsrijk.zonepoort.ZonePoortConfig;
import nl.juiced.guhs.gametest.GuhMockPlayer;
import nl.juiced.guhs.gametest.GuhTest;

/**
 * Zone 10 "Vindbaar" (z10-steentjes): every find is a real object with a look, a tip and a place name per spot; the Gelukssteentjes lie
 * there (per player) until you click them, without a quest too; with ga3 the tracker goes to the nearest one you miss ("Volgende",
 * "Nog") and to De Gelukswand when you carry some; the letters are clicked while ga2 wants them; the goats' ledges and the choir spot can
 * be reached. Run: {@code runGameTestServer -Pgt=Z10Vindbaar}.
 */
public class Z10VindbaarGameTests {
    private static final String B = "zone10_vindbaar";
    /** Objectives that need no mark of their own: talking (the NPC has its "?"), campfires, creatures (VondstWezens), whole areas. */
    private static final Set<Quest.Doel.Type> ZONDER = Set.of(Quest.Doel.Type.PRAAT, Quest.Doel.Type.KAMPVUUR, Quest.Doel.Type.OPVROLIJK,
            Quest.Doel.Type.BAAS, Quest.Doel.Type.ELITE);

    private static ServerPlayer speler(GameTestHelper helper) {
        ServerPlayer p = GuhMockPlayer.of(helper);
        Questlog.wisAlles(p);
        Z10VerhaalRegistry.vergeet(p);
        ZonePoortConfig.TEST = 10;
        QuestStap.TEST_IN_RIJK.add(p.getUUID());
        return p;
    }

    private static void klaar(ServerPlayer p) {
        ZonePoortConfig.TEST = null;
        QuestStap.TEST_IN_RIJK.remove(p.getUUID());
        Z10VerhaalRegistry.vergeet(p);
        Questlog.wisAlles(p);
        nl.juiced.guhs.feature.verhaal.Praat.vergeet(p);
        Z10Keuze.vergeet(p);
    }

    private static void eis(List<String> fout, String wat, boolean ok) {
        if (!ok) {
            fout.add(wat);
        }
    }

    private static boolean taal(String k) {
        return Language.getInstance().has(k);
    }

    private static boolean item(String id) {
        Identifier i = id.isEmpty() ? null : Identifier.tryParse(id);
        return id.isEmpty() || i != null && BuiltInRegistries.ITEM.containsKey(i);
    }

    private static void op(ServerPlayer p, BlockPos b) {
        p.setPos(Vec3.atBottomCenterOf(b));
    }

    private static List<CompoundTag> zie(ServerPlayer p, GameTestHelper helper, String doel) {
        ListTag l = Vondsten.lijst(p, helper.getLevel());
        List<CompoundTag> uit = new ArrayList<>();
        for (int i = 0; i < l.size(); i++) {
            CompoundTag t = l.getCompoundOrEmpty(i);
            if (t.getStringOr("doel", "").equals(doel)) {
                uit.add(t);
            }
        }
        return uit;
    }

    private static String key(net.minecraft.network.chat.Component c) {
        return c.getContents() instanceof TranslatableContents t ? t.getKey() : c.getString();
    }

    /** Every zone-10 objective with spots: a look (objects right-clicked, never "vanzelf"), its items exist, a tip and a place for every spot. */
    @GuhTest(template = "empty", batch = B)
    public static void elkeVondstHeeftVoorwerpTipEnPlek(GameTestHelper helper) {
        List<String> fout = new ArrayList<>();
        Map<String, List<String>> spots = new java.util.LinkedHashMap<>();
        Z10VerhaalPlekken.VONDST.forEach((soort, m) -> spots.put(Z10Vondsten.doel(soort), new ArrayList<>(m.keySet())));
        Z10Haken.PLEKKEN.values().forEach(m -> m.forEach((meld, l) -> spots.computeIfAbsent(Z10Ids.MELD + ":" + meld, k -> new ArrayList<>()).addAll(l)));
        List<String> steen = new ArrayList<>();
        for (int n = 1; n <= Z10Ids.STEENTJES; n++) {
            steen.add("steentje_" + n);
        }
        spots.put(Z10Vindbaar.STEENTJE, steen);
        spots.put(Z10Vindbaar.WAND, new ArrayList<>(steen));
        spots.get(Z10Vindbaar.WAND).add("wand");
        spots.put(Z10Vindbaar.BRIEF, new ArrayList<>(Z10VerhaalPlekken.BRIEF.keySet()));
        spots.put(Z10Ids.MELD + ":sokken", Z10Haken.SOKKEN);
        spots.put(Z10Ids.MELD + ":poort", List.of("zone10_poortbeeld_1", "zone10_poortbeeld_2", "zone10_poortbeeld_3"));
        eis(fout, "every find kind of zone 10 has its spots", Z10VerhaalPlekken.VONDST.keySet().containsAll(Z10Vondsten.ITEM.keySet())
                && Z10VerhaalPlekken.STEENTJE.size() == 21 && Z10VerhaalPlekken.BRIEF.size() == 5);
        spots.forEach((doel, l) -> {
            VondstLook look = VondstLook.van(doel);
            if (look == null) {
                fout.add(doel + ": no look");
                return;
            }
            eis(fout, doel + ": registered (tracker + marks)", Vondsten.alle().containsKey(doel) || doel.equals(Z10Vindbaar.STEENTJE));
            eis(fout, doel + ": tip " + VondstLook.tipKey(doel), taal(VondstLook.tipKey(doel)));
            eis(fout, doel + ": item " + look.item(), item(look.item()));
            boolean voorwerp = !look.item().isEmpty();
            eis(fout, doel + ": an object is clicked, not walked up to", !voorwerp || !look.vanzelf());
            for (String id : l) {
                eis(fout, doel + "/" + id + ": place name", taal(VondstLook.plekKey(doel, id)));
                JsonObject o = look.plek().get(id);
                if (o != null && o.has("item")) {
                    eis(fout, doel + "/" + id + ": item " + o.get("item").getAsString(), item(o.get("item").getAsString()));
                }
            }
        });
        for (int n = 1; n <= Z10Ids.STEENTJES; n++) {   // (each stone its own model; the decor slice reuses it)
            JsonObject o = VondstLook.van(Z10Vindbaar.STEENTJE).plek().get("steentje_" + n);
            eis(fout, "steentje " + n + ": its own model", o != null && o.get("item").getAsString().equals(Z10Vindbaar.steentje(n).toString())
                    && BuiltInRegistries.ITEM.containsKey(Z10Vindbaar.steentje(n)));
        }
        // every objective of the 43 quests that is something to find or do at a place has a mark (or is a whole area / a person to talk to)
        for (String id : Z10Ids.QUESTS) {
            Quest q = Quests.van(id);
            for (int i = 0; i < q.doelen().size(); i++) {
                Quest.Doel d = q.doelen().get(i);
                boolean gebied = d.type() == Quest.Doel.Type.GEBIED && !d.doel().startsWith("poi:");
                boolean vrij = ZONDER.contains(d.type()) || gebied || d.type() == Quest.Doel.Type.VERZAMEL && d.kans() > 0
                        || Set.of("poi:zone10_poortmond", "poi:zone10_steiger", "poi:zone10_ploeghuis").contains(d.doel());
                eis(fout, id + "/" + i + " " + d.doel() + ": a mark and a tip", vrij || VondstLook.van(d.doel()) != null && taal(VondstLook.tipKey(d.doel())));
            }
        }
        helper.assertTrue(fout.isEmpty(), fout.size() + ": " + fout.subList(0, Math.min(25, fout.size())));
        helper.succeed();
    }

    /** Without a quest: the stone lies there near you, walking up does nothing, a right-click picks it up, then it is gone (only for you). */
    @GuhTest(template = "empty", batch = B)
    public static void steentjeLigtErTotJeHetOpraapt(GameTestHelper helper) {
        ServerPlayer p = speler(helper);
        List<String> fout = new ArrayList<>();
        try {
            for (int n : new int[] {11, 17, 3}) {
                BlockPos b = Z10VerhaalPlekken.STEENTJE.get(n);
                String id = "steentje_" + n;
                op(p, b.offset(60, 0, 0));
                eis(fout, n + ": not drawn from far away", zie(p, helper, Z10Vindbaar.STEENTJE).stream().noneMatch(t -> t.getStringOr("id", "").equals(id)));
                eis(fout, n + ": not picked up from far away", !Vondsten.pak(p, Z10Vindbaar.STEENTJE, id));
                op(p, b.offset(5, 0, 0));
                List<CompoundTag> l = zie(p, helper, Z10Vindbaar.STEENTJE).stream().filter(t -> t.getStringOr("id", "").equals(id)).toList();
                eis(fout, n + ": drawn near, clickable, its own stone", l.size() == 1 && l.get(0).getBooleanOr("klik", false)
                        && l.get(0).getStringOr("item", "").equals(Z10Vindbaar.steentje(n).toString()));
                op(p, b);
                Z10Haken.stap(p, helper.getLevel());
                eis(fout, n + ": walking up to it does not pick it up", !Z10Stand.steentje(p, n));
                eis(fout, n + ": right-click", Vondsten.pak(p, Z10Vindbaar.STEENTJE, id) && Z10Stand.steentje(p, n));
                eis(fout, n + ": gone after picking it up", zie(p, helper, Z10Vindbaar.STEENTJE).stream().noneMatch(t -> t.getStringOr("id", "").equals(id))
                        && !Vondsten.pak(p, Z10Vindbaar.STEENTJE, id));
                Z10Verhaal.spoel(p);
            }
        } finally {
            klaar(p);
        }
        helper.assertTrue(fout.isEmpty(), fout.toString());
        helper.succeed();
    }

    /** ga3: the tracker goes to the nearest stone you miss, the next one after a find, and to De Gelukswand when you carry some. */
    @GuhTest(template = "empty", batch = B)
    public static void gelukswandWijstNaarHetDichtsteSteentje(GameTestHelper helper) {
        ServerPlayer p = speler(helper);
        List<String> fout = new ArrayList<>();
        try {
            Quest ga3 = Quests.van("zone10_ga3_gelukswand");
            Z10VerhaalRegistry.naar(p, ga3);
            BlockPos van = Z10VerhaalPlekken.poi("zone10_ploeghuis");
            op(p, van);
            Map.Entry<Integer, BlockPos> dichtst = Z10VerhaalPlekken.STEENTJE.entrySet().stream()
                    .min(Comparator.comparingDouble(e -> e.getValue().distToCenterSqr(p.position()))).orElseThrow();
            QuestStap s = QuestStap.van(p, ga3);
            eis(fout, "points at the nearest stone " + dichtst.getKey() + ": " + s.doel(), dichtst.getValue().equals(s.doel()));
            eis(fout, "\"Volgende: ...\": " + key(s.waar()), key(s.waar()).equals("vadsrijk.vondst.volgende"));
            eis(fout, "\"Nog: ...\"", s.extra() != null && key(s.extra()).equals("vadsrijk.vondst.nog") || s.extra() == null);
            eis(fout, "with ga3 the stones are its objective (no second mark without quest)", zie(p, helper, Z10Vindbaar.STEENTJE).isEmpty());
            op(p, dichtst.getValue());
            eis(fout, "ga3: drawn as its objective", zie(p, helper, Z10Vindbaar.WAND).stream().anyMatch(t -> t.getStringOr("id", "").equals("steentje_" + dichtst.getKey())));
            eis(fout, "picked up for ga3", Vondsten.pak(p, Z10Vindbaar.WAND, "steentje_" + dichtst.getKey()) && Z10Stand.steentje(p, dichtst.getKey()));
            Z10Verhaal.spoel(p);
            op(p, van);
            QuestStap s2 = QuestStap.van(p, ga3);
            eis(fout, "then another one (or the wall): " + s2.doel(), s2.doel() != null && !s2.doel().equals(dichtst.getValue()));
            eis(fout, "the wall is a spot now (one carried)", Vondsten.mist(p, ga3.doelen().get(0)).containsKey("wand"));
            op(p, Z10VerhaalPlekken.poi("zone10_gelukswand"));
            eis(fout, "a click on the wall asks to lay it back", Vondsten.pak(p, Z10Vindbaar.WAND, "wand") && Z10Keuze.open(p));
            Z10Keuze.losOp(p);
            eis(fout, "laid back: counts for ga3", Z10Stand.inWand(p, dichtst.getKey()) && Z10Haken.stand(p, Z10Vindbaar.WAND) == 1
                    && !Vondsten.mist(p, ga3.doelen().get(0)).containsKey("wand"));
        } finally {
            klaar(p);
        }
        helper.assertTrue(fout.isEmpty(), fout.toString());
        helper.succeed();
    }

    /** ga2: the letters that lie there are objects you click (walking up no longer finds them), the tracker goes to the nearest one. */
    @GuhTest(template = "empty", batch = B)
    public static void brievenZijnVoorwerpen(GameTestHelper helper) {
        ServerPlayer p = speler(helper);
        List<String> fout = new ArrayList<>();
        try {
            Quest ga2 = Quests.van("zone10_ga2_brieven");
            Z10VerhaalRegistry.naar(p, ga2);
            Questlog.zetVlag(p, Z10Ids.VLAG_DUIM_OM, true);
            Map<String, BlockPos> mist = Vondsten.mist(p, ga2.doelen().get(0));
            eis(fout, "the letters that lie there now: " + mist.keySet(), mist.size() >= 4);
            String eerste = mist.keySet().iterator().next();
            op(p, mist.get(eerste));
            Z10Haken.stap(p, helper.getLevel());
            eis(fout, "walking up does not take it", !Z10Verhaal.heeftBrief(p, eerste));
            eis(fout, "a right-click takes it", Vondsten.pak(p, Z10Vindbaar.BRIEF, eerste) && Z10Verhaal.heeftBrief(p, eerste)
                    && Z10Haken.stand(p, Z10Vindbaar.BRIEF) == 1);
            Z10Verhaal.spoel(p);
            nl.juiced.guhs.feature.verhaal.Praat.vergeet(p);
            QuestStap s = QuestStap.van(p, ga2);
            eis(fout, "the tracker: another letter", s.doel() != null && !s.doel().equals(mist.get(eerste)) && mist.containsValue(s.doel()));
        } finally {
            klaar(p);
        }
        helper.assertTrue(fout.isEmpty(), fout.toString());
        helper.succeed();
    }

    /** rq_rotsbok and di4: the goats stand on ledges you can get under, the choir spot is on the terrace (PL/verhaal.json). */
    @GuhTest(template = "empty", batch = B)
    public static void bokkenEnKoorBereikbaar(GameTestHelper helper) {
        ServerPlayer p = speler(helper);
        List<String> fout = new ArrayList<>();
        try {
            Quest bok = Quests.van("zone10_rq_rotsbok");
            Z10VerhaalRegistry.naar(p, bok);
            int[][] onder = {{5724, 90, -2989}, {5719, 90, -3002}, {5728, 90, -2971}, {5702, 90, -2977}};
            for (int i = 0; i < 4; i++) {
                eis(fout, "bok " + (i + 1) + " from verhaal.json", Z10VerhaalPlekken.poi("zone10_bok_" + (i + 1)) != null
                        && Z10VerhaalPlekken.poi("zone10_bok_" + (i + 1)).getY() == 94);
                op(p, new BlockPos(onder[i][0], onder[i][1], onder[i][2]));
                Z10Haken.vergeetBij(p);
                Z10Haken.stap(p, helper.getLevel());
                Z10Verhaal.spoel(p);
                nl.juiced.guhs.feature.verhaal.Praat.vergeet(p);
            }
            eis(fout, "four goats found from the flank: " + Z10Haken.stand(p, Z10Ids.MELD + ":bok"), Questlog.doelKlaar(p, bok, 0));
            eis(fout, "the choir spot on terrace 82", new BlockPos(5204, 82, -2942).equals(Z10VerhaalPlekken.poi("zone10_koor_plek")));
        } finally {
            klaar(p);
        }
        helper.assertTrue(fout.isEmpty(), fout.toString());
        helper.succeed();
    }
}
