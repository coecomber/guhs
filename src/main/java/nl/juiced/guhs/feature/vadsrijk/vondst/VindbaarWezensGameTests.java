package nl.juiced.guhs.feature.vadsrijk.vondst;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import nl.juiced.guhs.feature.vadsrijk.kern.Gebieden;
import nl.juiced.guhs.feature.vadsrijk.kern.KernRegistry;
import nl.juiced.guhs.feature.vadsrijk.kern.mob.VadsrijkMob;
import nl.juiced.guhs.feature.vadsrijk.npc.NpcHaken;
import nl.juiced.guhs.feature.vadsrijk.npc.Quest;
import nl.juiced.guhs.feature.vadsrijk.npc.QuestStap;
import nl.juiced.guhs.feature.vadsrijk.npc.Questlog;
import nl.juiced.guhs.feature.vadsrijk.npc.Quests;
import nl.juiced.guhs.gametest.GuhMockPlayer;
import nl.juiced.guhs.gametest.GuhTest;

/**
 * 1.11.6 "Vindbaar" for creatures ({@link VondstWezens}) + the check of what is still vague: {@link #elkDoelHeeftEenPlek} logs a table
 * ("[vindbaar]" lines) of every objective whose target is only a whole area, or one point for several things.
 * Run: {@code runGameTestServer -Pgt=VindbaarWezens}.
 */
public class VindbaarWezensGameTests {
    private static final String B = "vindbaar_wezens";
    private static final org.slf4j.Logger LOG = com.mojang.logging.LogUtils.getLogger();

    /** Objectives that point nowhere on purpose: "reach level n" and zone 1's "anywhere" ones (quest id/objective index). */
    static final Set<String> NERGENS = Set.of("z03_knuffels/0", "geheim_spion/0");

    private static String key(Component c) {
        return c.getContents() instanceof TranslatableContents t ? t.getKey() : c.getString();
    }

    private static ServerPlayer speler(GameTestHelper helper) {
        ServerPlayer p = GuhMockPlayer.of(helper);
        Questlog.wisAlles(p);
        VondstWezens.vergeet(p.getUUID());
        return p;
    }

    private static void naar(ServerPlayer p, double x, double y, double z) {
        p.setPos(x, y, z);
        VondstWezens.ververs(p);
    }

    private static boolean bekend(Quest.Doel d) {
        return VondstWezens.mobs(d) != null && (d.plek().isEmpty() || d.plek().startsWith("gebied:"));
    }

    // ---- 1. the spawn spots --------------------------------------------------------------------------------------------------------

    @GuhTest(template = "empty", batch = B, timeoutTicks = 200)
    public static void elkWezenDoelHeeftSpawnplekken(GameTestHelper helper) {
        ServerPlayer p = speler(helper);
        VondstWezens.vergeetSpots();
        List<String> fout = new ArrayList<>();
        int n = 0;
        for (Quest q : Quests.alle().values()) {
            for (int i = 0; i < q.doelen().size(); i++) {
                Quest.Doel d = q.doelen().get(i);
                if (!bekend(d)) {
                    continue;
                }
                n++;
                String wie = q.id() + "/" + i, mobs = VondstWezens.mobs(d);
                List<VondstWezens.Spot> l = VondstWezens.spots(d);
                Map<String, Integer> soorten = new TreeMap<>(), gebieden = new TreeMap<>();
                for (VondstWezens.Spot s : l) {
                    soorten.merge(s.type().replace("guhs:vr_", ""), 1, Integer::sum);
                    gebieden.merge(s.gebied(), 1, Integer::sum);
                    double y = s.pos().getY();
                    Gebieden.Gebied g = Gebieden.op(s.pos().getX() + 0.5, y, s.pos().getZ() + 0.5);
                    if (!NpcHaken.pastMob(mobs, s.type(), s.gebied())) {
                        fout.add(wie + ": " + s.spawner() + " does not count");
                    }
                    if (g != null && g.stad()) {
                        fout.add(wie + ": " + s.spawner() + " points into the safe town " + g.id() + " " + s.pos().toShortString());
                    }
                }
                LOG.info("[vindbaar] wezens {} {} {} ({}): {} spots {} {}", wie, d.type(), mobs, d.plek(), l.size(), gebieden, soorten);
                if (l.isEmpty()) {
                    fout.add(wie + ": no spawn spot for " + mobs);
                    continue;
                }
                // standing 100 blocks from each spot (no creature loaded): the tracker names the nearest spot's creature and place
                for (VondstWezens.Spot s : l.subList(0, Math.min(6, l.size()))) {
                    naar(p, s.pos().getX() + 70.5, s.pos().getY(), s.pos().getZ() + 70.5);
                    VondstWezens.vergeet(p.getUUID());
                    QuestStap st = QuestStap.van(p, q, i);
                    boolean spot = st.doel() != null && l.stream().anyMatch(o -> o.pos().getX() == st.doel().getX() && o.pos().getZ() == st.doel().getZ());
                    if (!spot || !key(st.waar()).startsWith("vadsrijk.vondst.wezen.")) {
                        fout.add(wie + " from " + s.pos().toShortString() + ": " + st.doel() + " " + st.waar());
                    }
                }
                LOG.info("[vindbaar]    {}", QuestStap.van(p, q, i).waar().getString());
            }
        }
        Questlog.wisAlles(p);
        helper.assertTrue(n >= 30, "creature objectives: " + n);
        helper.assertTrue(fout.isEmpty(), fout.size() + ": " + String.join("; ", fout));
        for (String k : new String[] {"bij", "vlakbij", "elite"}) {
            helper.assertTrue(Language.getInstance().has("vadsrijk.vondst.wezen." + k), "text " + k);
        }
        helper.succeed();
    }

    @GuhTest(template = "empty", batch = B + "_keuze")
    public static void dichtstbijEnBlijftStaan(GameTestHelper helper) {
        ServerPlayer p = speler(helper);
        Quest q = Quests.van("z12_kleuren");
        List<VondstWezens.Spot> l = VondstWezens.spots(q.doelen().get(0));
        helper.assertTrue(l.size() >= 10, "many spawn spots in the Klodderweide: " + l.size());
        // from several places: always the nearest one at first sight
        for (int[] van : new int[][] {{200, 0}, {560, -260}, {560, 360}, {300, 200}}) {
            VondstWezens.vergeet(p.getUUID());
            naar(p, van[0], 70, van[1]);
            BlockPos b = QuestStap.van(p, q, 0).doel();
            double bd = l.stream().mapToDouble(s -> plat(p, s.pos())).min().orElse(0);
            helper.assertTrue(b != null && plat(p, b) <= bd + 0.01 || l.stream().anyMatch(VondstWezens.Spot::vast), "nearest from " + van[0] + "," + van[1] + ": " + b + " " + bd);
        }
        // sticks while you walk a little, moves on when another is much nearer
        VondstWezens.vergeet(p.getUUID());
        VondstWezens.Spot a = l.get(0);
        VondstWezens.Spot ver = l.stream().max(java.util.Comparator.comparingDouble(s -> s.pos().distSqr(a.pos()))).orElseThrow();
        naar(p, a.pos().getX() + 30.5, 70, a.pos().getZ() + 0.5);
        BlockPos eerst = QuestStap.van(p, q, 0).doel();
        for (int i = 0; i < 8; i++) {
            naar(p, a.pos().getX() + 30.5 + (i % 2 == 0 ? 4 : -4), 70, a.pos().getZ() + 0.5);
            BlockPos nu = QuestStap.van(p, q, 0).doel();
            helper.assertTrue(nu.getX() == eerst.getX() && nu.getZ() == eerst.getZ(), "the arrow does not jump: " + eerst + " -> " + nu);
        }
        naar(p, ver.pos().getX() + 20.5, 70, ver.pos().getZ() + 0.5);
        BlockPos daar = QuestStap.van(p, q, 0).doel();
        helper.assertTrue(plat(p, daar) <= 45, "far away: a spot over there: " + daar);
        // on an empty spot: the next second another one
        naar(p, daar.getX() + 0.5, 70, daar.getZ() + 0.5);
        QuestStap.van(p, q, 0);
        BlockPos verder = QuestStap.van(p, q, 0).doel();
        helper.assertTrue(verder.getX() != daar.getX() || verder.getZ() != daar.getZ(), "an empty spot is skipped: " + daar);
        helper.succeed();
    }

    private static double plat(ServerPlayer p, BlockPos b) {
        return Math.hypot(b.getX() + 0.5 - p.getX(), b.getZ() + 0.5 - p.getZ());
    }

    // ---- 2. the living ones and the marks ------------------------------------------------------------------------------------------

    private static VadsrijkMob zet(ServerLevel sl, EntityType<?> t, BlockPos b, boolean elite) {
        VadsrijkMob m = (VadsrijkMob) t.create(sl, EntitySpawnReason.COMMAND);
        m.stelIn(1, null, elite, Set.of());
        m.setNoAi(true);
        m.setNoGravity(true);
        m.snapTo(b.getX() + 0.5, b.getY(), b.getZ() + 0.5, 0, 0);
        sl.addFreshEntity(m);
        return m;
    }

    private static EntityType<?> soort(String id) {
        return BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.parse(id));
    }

    @GuhTest(template = "empty", batch = B + "_levend")
    public static void levendWezenEnMerk(GameTestHelper helper) {
        ServerLevel sl = helper.getLevel();
        ServerPlayer p = speler(helper);
        BlockPos o = helper.absolutePos(new BlockPos(1, 2, 1));
        List<VadsrijkMob> weg = new ArrayList<>();
        try {
            naar(p, o.getX() + 0.5, o.getY(), o.getZ() + 0.5);
            Quest q = Quests.van("z7_uit1_vonken");
            Questlog.neemAan(p, q);
            VadsrijkMob dichtbij = zet(sl, soort("guhs:vr_z7_mob_vonkje"), o.offset(6, 0, 0), false);
            VadsrijkMob verder = zet(sl, soort("guhs:vr_z7_mob_vonkje"), o.offset(0, 0, 10), false);
            VadsrijkMob ander = zet(sl, soort("guhs:vr_z7_mob_stoomkever"), o.offset(2, 0, 0), false);
            VadsrijkMob klodder = zet(sl, KernRegistry.PROEFKLODDER.get(), o.offset(3, 0, 0), false);
            weg.addAll(List.of(dichtbij, verder, ander, klodder));
            VondstWezens.ververs(p);
            QuestStap s = QuestStap.van(p, q, 1);
            helper.assertTrue(dichtbij.blockPosition().equals(s.doel()) && key(s.waar()).equals("vadsrijk.vondst.wezen.vlakbij"),
                    "the nearest living vonkje: " + s.doel() + " " + s.waar());
            // the other one is a little nearer now: the arrow stays
            naar(p, o.getX() + 0.5, o.getY(), o.getZ() + 4.5);
            helper.assertTrue(dichtbij.blockPosition().equals(QuestStap.van(p, q, 1).doel()), "sticky");
            // much nearer: it moves on
            naar(p, o.getX() + 0.5, o.getY(), o.getZ() + 8.5);
            helper.assertTrue(verder.blockPosition().equals(QuestStap.van(p, q, 1).doel()), "another one is twice as near");
            // the marks: the two vonkjes only, in the side-quest colour
            Map<Integer, Integer> m = VondstWezens.merken(p, sl);
            helper.assertTrue(m.equals(Map.of(dichtbij.getId(), 0xFFF27A, verder.getId(), 0xFFF27A)), "marks: " + m);
            // a collecting quest of the main story marks what can drop it, in gold
            Quest veer = Quests.van("z7_hq03_raderstation");
            Questlog.neemAan(p, veer);
            VadsrijkMob poetser = zet(sl, soort("guhs:vr_z7_mob_automaat_poetser"), o.offset(-4, 0, 0), false);
            weg.add(poetser);
            VondstWezens.ververs(p);
            m = VondstWezens.merken(p, sl);
            helper.assertTrue(m.size() == 3 && m.get(poetser.getId()) == 0xFFB21A, "the Poetser can drop a gear spring: " + m);
            helper.assertTrue(poetser.blockPosition().equals(QuestStap.van(p, veer, 1).doel()), "... and the tracker points at it");
            for (int i = 0; i < 3; i++) {
                Questlog.geef(p, new net.minecraft.world.item.ItemStack(Questlog.item("guhs:vr_z7_npc_tandwielveer")));
            }
            helper.assertTrue(!VondstWezens.merken(p, sl).containsKey(poetser.getId()), "enough springs: no mark any more");
            // beaten: no longer a target
            verder.verslagen(null);
            VondstWezens.ververs(p);
            helper.assertTrue(dichtbij.blockPosition().equals(QuestStap.van(p, q, 1).doel()), "the beaten one is dropped");
            helper.assertTrue(!VondstWezens.merken(p, sl).containsKey(verder.getId()), "... and has no mark");
            Questlog.tel(p, Quest.Doel.Type.OPVROLIJK, d -> d == q.doelen().get(1), 6);
            helper.assertTrue(VondstWezens.merken(p, sl).isEmpty(), "done: no marks");
            // nothing alive any more: the spawn spots again
            weg.forEach(VadsrijkMob::discard);
            VondstWezens.ververs(p);
            helper.assertTrue(key(QuestStap.van(p, q, 1).waar()).equals("vadsrijk.vondst.wezen.bij"), "nothing near: where they spawn");
        } finally {
            weg.forEach(VadsrijkMob::discard);
            Questlog.wisAlles(p);
            VondstWezens.vergeet(p.getUUID());
        }
        helper.succeed();
    }

    @GuhTest(template = "empty", batch = B + "_elite")
    public static void eliteEnEigenPlek(GameTestHelper helper) {
        ServerLevel sl = helper.getLevel();
        ServerPlayer p = speler(helper);
        BlockPos o = helper.absolutePos(new BlockPos(1, 2, 1));
        List<VadsrijkMob> weg = new ArrayList<>();
        try {
            VadsrijkMob gewoon = zet(sl, KernRegistry.PROEFKLODDER.get(), o.offset(3, 0, 0), false), elite = zet(sl, KernRegistry.PROEFKLODDER.get(), o.offset(8, 0, 0), true);
            weg.addAll(List.of(gewoon, elite));
            Quest.Doel d = new Quest.Doel(Quest.Doel.Type.ELITE, "*", 1, "", 0);
            helper.assertTrue(VondstWezens.past(d, "*", elite, new java.util.HashMap<>()) && !VondstWezens.past(d, "*", gewoon, new java.util.HashMap<>()), "only elites count for an elite objective");
            // a story fight at its own spot: creatures elsewhere are no target (Leaf Bandits on the Blossom Square)
            naar(p, o.getX() + 0.5, o.getY(), o.getZ() + 0.5);
            Quest hq02 = Quests.van("z3_hq02_bezoek");
            helper.assertTrue(VondstWezens.volgende(p, hq02, 0) == null, "z3_hq02: only creatures at the square");
            helper.assertTrue(QuestStap.van(p, hq02, 0).doel().equals(nl.juiced.guhs.feature.vadsrijk.npc.QuestPlek.pos(null, "poi:z3_plein")), "... so the square");
        } finally {
            weg.forEach(VadsrijkMob::discard);
            VondstWezens.vergeet(p.getUUID());
        }
        helper.succeed();
    }

    // ---- 3. what is still vague ----------------------------------------------------------------------------------------------------

    /** Every objective of every quest has a place (or is in {@link #NERGENS}); the table says which places are only a whole area. */
    @GuhTest(template = "empty", batch = B, timeoutTicks = 200)
    public static void elkDoelHeeftEenPlek(GameTestHelper helper) {
        ServerPlayer p = speler(helper);
        naar(p, 0.5, 70, 0.5);
        Map<String, List<String>> tabel = new LinkedHashMap<>();
        List<String> fout = new ArrayList<>();
        Map<String, Integer> tel = new TreeMap<>();
        for (Quest q : Quests.alle().values()) {
            for (int i = 0; i < q.doelen().size(); i++) {
                Quest.Doel d = q.doelen().get(i);
                QuestStap s = QuestStap.van(p, q, i);
                String wie = q.id() + "/" + i;
                Vondsten.Soort soort = Vondsten.alle().get(d.doel());
                VondstLook look = VondstLook.van(d.doel());
                String wat;
                if (s.doel() == null) {
                    wat = NERGENS.contains(wie) || d.type() == Quest.Doel.Type.LEVEL ? "geen (afgesproken)" : "GEEN PLEK";
                    if (wat.equals("GEEN PLEK")) {
                        fout.add(wie + " " + d.type() + " " + d.doel());
                    }
                } else if (soort != null) {
                    wat = look != null && look.puzzel() ? "voorwerpen (puzzel)" : "voorwerpen";
                } else if (VondstWezens.mobs(d) != null && key(s.waar()).startsWith("vadsrijk.vondst.wezen.")) {
                    wat = "wezens";
                } else if (d.n() > 1 && (d.type() == Quest.Doel.Type.GEHEIM || d.type() == Quest.Doel.Type.MELD)) {
                    wat = "EEN PUNT VOOR " + (d.type() == Quest.Doel.Type.GEHEIM ? "N VONDSTEN" : "N KEER");
                } else if (d.type() == Quest.Doel.Type.GEBIED && !d.doel().startsWith("poi:")) {
                    wat = d.plek().startsWith("poi:") || d.plek().startsWith("npc:") ? "kom in gebied (met punt)" : "kom in gebied";
                } else if (d.plek().startsWith("gebied:") || d.plek().isEmpty() && (d.type() == Quest.Doel.Type.OPVROLIJK || d.type() == Quest.Doel.Type.ELITE
                        || d.type() == Quest.Doel.Type.VERZAMEL)) {
                    wat = "HEEL GEBIED";
                } else {
                    wat = "precies";
                }
                tel.merge(wat, 1, Integer::sum);
                if (!wat.equals("precies") && !wat.equals("wezens") && !wat.startsWith("voorwerpen")) {
                    tabel.computeIfAbsent(wat, k -> new ArrayList<>()).add(String.format("%-28s %-9s n=%-2d %-34s plek=%-28s -> %s", wie, d.type(), d.n(), d.doel(),
                            d.plek(), s.doel() == null ? "-" : s.doel().toShortString()));
                }
            }
        }
        StringBuilder b = new StringBuilder("objectives per kind: " + tel);
        tabel.forEach((k, l) -> {
            b.append("\n== ").append(k).append(" (").append(l.size()).append(")");
            l.forEach(x -> b.append("\n   ").append(x));
        });
        for (String r : b.toString().split("\n")) {
            LOG.info("[vindbaar] {}", r);
        }
        Questlog.wisAlles(p);
        VondstWezens.vergeet(p.getUUID());
        helper.assertTrue(fout.isEmpty(), "objectives that point nowhere: " + fout);
        helper.succeed();
    }
}
