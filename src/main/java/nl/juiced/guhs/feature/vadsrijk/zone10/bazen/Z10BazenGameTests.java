package nl.juiced.guhs.feature.vadsrijk.zone10.bazen;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.locale.Language;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.bazenboek.Bazenboek;
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;
import nl.juiced.guhs.feature.vadsrijk.kern.baas.Arena;
import nl.juiced.guhs.feature.vadsrijk.kern.baas.Arenas;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.BasisTypes;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.ZonePools;
import nl.juiced.guhs.feature.vadsrijk.npc.QuestMotor;
import nl.juiced.guhs.feature.vadsrijk.npc.Questlog;
import nl.juiced.guhs.feature.vadsrijk.zone3.bazen.Z3Doel;
import nl.juiced.guhs.feature.vadsrijk.zone10.Z10Ids;
import nl.juiced.guhs.feature.vadsrijk.zone10.Z10Stand;
import nl.juiced.guhs.feature.vadsrijk.zone10.wereld.Z10WereldPlekken;
import nl.juiced.guhs.feature.vadsrijk.zone10.wezens.mob.BergWezens;
import nl.juiced.guhs.gametest.GuhMockPlayer;
import nl.juiced.guhs.gametest.GuhTest;

/**
 * The zone-10 bosses: the data (arenas in their boss areas, book rows, texts, named items, the action), De Grote Boorworm (asleep under the
 * ground, the dive and the couplings, stuck in a beam, the candy, stopped), De Kristalreus (asleep, the bits, the false note, the six notes)
 * and Het Bergeshart (crusts, drops to the pipes, the four warm spots, the meld and the scene hook). Run:
 * {@code runGameTestServer -Pgt=Z10BazenGameTests}.
 */
public class Z10BazenGameTests {
    private static final String B = "zone10_bazen";

    private static void eis(List<String> fout, String wat, boolean ok) {
        if (!ok) {
            fout.add(wat);
        }
    }

    private static ServerPlayer speler(GameTestHelper helper, Vec3 waar) {
        ServerPlayer p = GuhMockPlayer.of(helper);
        p.setGameMode(GameType.SURVIVAL);
        p.snapTo(waar.x, waar.y, waar.z);
        Spelers.zetLevel(p, 89);
        Spelers.data(p).vads = Spelers.maxVads(p);
        return p;
    }

    private static void vloer(GameTestHelper helper, int r) {
        ServerLevel sl = helper.getLevel();
        BlockPos m = helper.absolutePos(new BlockPos(1, 1, 1));
        for (int x = -r; x <= r; x++) {
            for (int z = -r; z <= r; z++) {
                sl.setBlock(m.offset(x, 0, z), Blocks.STONE.defaultBlockState(), 2);
                for (int y = 1; y < 7; y++) {
                    if (!sl.getBlockState(m.offset(x, y, z)).isAir()) {
                        sl.setBlock(m.offset(x, y, z), Blocks.AIR.defaultBlockState(), 2);
                    }
                }
            }
        }
    }

    private static void chunks(GameTestHelper helper, boolean aan) {
        BlockPos c = helper.absolutePos(new BlockPos(1, 1, 1));
        for (int x = -2; x <= 2; x++) {
            for (int z = -2; z <= 2; z++) {
                helper.getLevel().setChunkForced((c.getX() >> 4) + x, (c.getZ() >> 4) + z, aan);
            }
        }
    }

    private static Vec3 midden(GameTestHelper helper) {
        return Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(1, 2, 1)));
    }

    /** Arenas, rows, texts, items, the action. */
    @GuhTest(template = "empty", batch = B, timeoutTicks = 60)
    public static void gegevens(GameTestHelper helper) {
        Language t = Language.getInstance();
        List<String> fout = new ArrayList<>();
        for (String id : Z10BazenRegistry.arenaIds()) {
            Arena a = Arenas.van(id);
            if (a == null) {
                fout.add("arena " + id);
                continue;
            }
            eis(fout, id + ": named, door outside", t.has(a.titelKey()) && !a.binnen(a.deur().getX() + 0.5, a.deur().getY(), a.deur().getZ() + 0.5));
            for (String o : Arenas.ids()) {
                eis(fout, id + " overlaps " + o, o.equals(id) || !Arenas.van(o).overlapt(a));
            }
            Z10WereldPlekken.Gebied g = Z10WereldPlekken.gebied(a.centrum().getX() + 0.5, a.centrum().getY() + 0.5, a.centrum().getZ() + 0.5);
            eis(fout, id + ": in a boss area (" + (g == null ? "-" : g.id()) + ")", g != null && g.soort() == Z10WereldPlekken.Soort.BAAS);
        }
        for (String r : List.of("zone10_boorworm", "zone10_kristalreus", "zone10_bergeshart")) {
            eis(fout, "book row " + r, Bazenboek.alle().stream().anyMatch(b -> b.id.equals(r) && b.zone == 10));
        }
        for (Z10BazenLoot.Benoemd b : Z10BazenLoot.BENOEMD) {
            eis(fout, "named " + b.type(), BasisTypes.van(b.type()) != null && ZonePools.benoemd(b.type()) && t.has("vadsrijk.loot." + b.type())
                    && t.has("item.guhs." + b.item().getId().getPath()));
        }
        for (String baas : List.of("boorworm", "kristalreus", "bergeshart")) {
            for (String k : List.of("baas." + baas, "baas." + baas + ".onder", "tip.baas_" + baas, "tip.baas_" + baas + ".titel")) {
                eis(fout, "text " + k, t.has("vadsrijk.zone10bazen." + k));
            }
            eis(fout, "phase banners " + baas, t.has("vadsrijk.kern.beleving.fase.vr_zone10_baas_" + baas + ".2") && t.has("vadsrijk.kern.beleving.fase.vr_zone10_baas_" + baas + ".3"));
        }
        for (String d : Z10BazenRegistry.DOELEN.keySet()) {
            eis(fout, "object " + d, t.has("entity.guhs.vr_zone10_baas_" + d)
                    && Z10BazenGameTests.class.getResource("/assets/guhs/geckolib/models/entity/vadsrijk/zone10/bazen/" + d + ".geo.json") != null);
        }
        eis(fout, "action zone10_hart", QuestMotor.ACTIES.containsKey(Z10Ids.ACTIE_HART));
        eis(fout, "meld hart_klaar", Z10Ids.MELDINGEN.contains("hart_klaar"));
        helper.assertTrue(fout.isEmpty(), fout.size() + ": " + fout);
        helper.succeed();
    }

    /** De Grote Boorworm: asleep under the ground until someone steps in the middle; dive + couplings; stuck in a beam; candy; stopped. */
    @GuhTest(template = "empty", batch = B + "_worm", timeoutTicks = 400)
    public static void boorworm(GameTestHelper helper) {
        vloer(helper, 14);
        chunks(helper, true);
        ServerLevel sl = helper.getLevel();
        Vec3 c = midden(helper);
        ServerPlayer p = speler(helper, c.add(0, 0, 12));
        GroteBoorworm w = Z10BazenRegistry.BOORWORM.get().create(sl, EntitySpawnReason.COMMAND);
        w.snapTo(c.x, c.y, c.z, 0, 0);
        w.stelIn(Z10BazenRegistry.LV_BOORWORM, null, false, Set.of());
        w.zetThuis(c);
        w.testFilter = q -> q == p;
        sl.addFreshEntity(w);
        helper.runAfterDelay(30, () -> {
            helper.assertTrue(!w.wakker() && w.isInvisible(), "asleep under the ground while you stand at the edge");
            p.snapTo(c.x + 2, c.y, c.z);
        });
        helper.runAfterDelay(50, () -> {
            helper.assertTrue(w.wakker(), "woke when someone stepped in the middle");
            w.duik(sl, p);
        });
        helper.runAfterDelay(50 + GroteBoorworm.DUIK_ONDER + GroteBoorworm.BARST + 6, () -> {
            helper.assertTrue(w.gedoken == 1 && !w.isInvisible(), "dived and came up");
            List<Z3Doel> k = w.doelen(Z10BazenRegistry.KOPPELING.get());
            helper.assertTrue(k.size() == GroteBoorworm.KOPPELINGEN, "three couplings: " + k.size());
            k.get(0).krijgSchade(k.get(0).vads() + 1, p);
            helper.assertTrue(w.koppelingenStuk == 1, "a coupling broke");
            w.krijgSchade(w.maxVads() * 0.45, p);
        });
        helper.runAfterDelay(140, () -> {
            helper.assertTrue(w.fase() == 2 && w.balkPlekken().size() == 3, "phase 2, three beams: " + w.fase() + " " + w.balkPlekken().size());
            Vec3 balk = w.balkPlekken().get(0);
            p.snapTo(balk.x + (balk.x - w.getX()) * 0.1, balk.y, balk.z + (balk.z - w.getZ()) * 0.1);
            w.boor(sl, p);
        });
        helper.runAfterDelay(230, () -> {
            helper.assertTrue(w.vastgelopen == 1 && w.houding() == GroteBoorworm.VAST, "stuck in the beam: " + w.vastgelopen + " " + w.houding());
            w.krijgSchade(w.maxVads() * 0.5, p);
        });
        helper.runAfterDelay(250, () -> {
            helper.assertTrue(w.fase() == 3 && w.doelen(Z10BazenRegistry.KANDIJKIST.get()).size() == 2, "phase 3 with two candy crates");
            w.doelGebruikt(w.doelen(Z10BazenRegistry.KANDIJKIST.get()).get(0), p);
            helper.assertTrue(w.draagtKandij(p), "carries candy");
        });
        helper.runAfterDelay(380, () -> {
            w.gooi(sl, p);
            helper.assertTrue(w.gesputterd == 1, "sputters with candy in the open cabin (" + w.houding() + ")");
            w.verslagen(p);
            helper.assertTrue(w.geplofd() && w.houding() == GroteBoorworm.STIL, "stopped");
            chunks(helper, false);
            w.discard();
            helper.succeed();
        });
    }

    /** De Kristalreus: asleep until tapped; the bits; the false note; six notes in phase 3 cheer him up. */
    @GuhTest(template = "empty", batch = B + "_reus", timeoutTicks = 300)
    public static void kristalreus(GameTestHelper helper) {
        vloer(helper, 14);
        chunks(helper, true);
        ServerLevel sl = helper.getLevel();
        Vec3 c = midden(helper);
        ServerPlayer p = speler(helper, c.add(0, 0, 6));
        Kristalreus r = Z10BazenRegistry.KRISTALREUS.get().create(sl, EntitySpawnReason.COMMAND);
        r.snapTo(c.x, c.y, c.z, 0, 0);
        r.stelIn(Z10BazenRegistry.LV_KRISTALREUS, null, false, Set.of());
        r.zetThuis(c);
        r.testFilter = q -> q == p;
        sl.addFreshEntity(r);
        helper.runAfterDelay(20, () -> {
            double v = r.vads();
            r.krijgSchade(1000, p);
            helper.assertTrue(!r.wakker() && r.vads() == v && r.houding() == Kristalreus.LIG, "asleep: no damage");
            r.maakWakker(p);
            r.kniel(sl);
            helper.assertTrue(r.houding() == Kristalreus.KNIEL && r.doelen(Z10BazenRegistry.BOORBITJE.get()).size() == 3, "kneels with three bits");
            r.trekUit(sl, 0);
            r.trekUit(sl, 2);
            helper.assertTrue(r.bitjesEruit() == 2, "two bits out");
            r.krijgSchade(r.maxVads() * 0.4, p);
        });
        helper.runAfterDelay(40, () -> {
            helper.assertTrue(r.fase() == 2 && r.zingkristallen().size() == 3, "phase 2 with three singing crystals");
            r.vals(sl);
            r.krijgSchade(r.maxVads() * 0.5, p);
        });
        helper.runAfterDelay(130, () -> {
            helper.assertTrue(r.fase() == 3 && r.houding() == Kristalreus.ZIT, "phase 3: he sits");
            for (int i = 0; i < Kristalreus.TONEN && !r.geplofd(); i++) {
                if (r.toonKristal() < 0) {
                    break;
                }
                r.toonGoed(sl);
            }
        });
        helper.runAfterDelay(290, () -> {
            for (int i = 0; i < 20 && !r.geplofd(); i++) {
                if (r.toonKristal() >= 0) {
                    r.toonGoed(sl);
                } else {
                    r.krijgSchade(r.maxVads(), p);
                }
            }
            helper.assertTrue(r.geplofd() && r.houding() == Kristalreus.BLIJ, "cheered up, lying down (notes " + r.tonenGoed + ")");
            chunks(helper, false);
            r.discard();
            helper.succeed();
        });
    }

    /** Het Bergeshart: crusts, drops to the pipes (heal), the warm spots, the meld and the scene hook. */
    @GuhTest(template = "empty", batch = B + "_hart", timeoutTicks = 400)
    public static void bergeshart(GameTestHelper helper) {
        vloer(helper, 16);
        chunks(helper, true);
        ServerLevel sl = helper.getLevel();
        Vec3 c = midden(helper);
        ServerPlayer p = speler(helper, c.add(0, 0, 5));
        List<String> scenes = new ArrayList<>();
        var oud = QuestMotor.ACTIES.get(Z10Ids.ACTIE_SCENE);
        QuestMotor.ACTIES.put(Z10Ids.ACTIE_SCENE, (q, arg) -> scenes.add(arg));
        Bergeshart h = Bergeshart.startOp(sl, c, q -> q == p);
        helper.assertTrue(h != null && h.doelen(Z10BazenRegistry.KORST.get()).size() == Bergeshart.KORSTEN
                && h.doelen(Z10BazenRegistry.PERSLEIDING.get()).size() == 3, "four crusts, three pipes");
        helper.runAfterDelay(120, () -> {
            double v = h.vads();
            Z3Doel k = h.doelen(Z10BazenRegistry.KORST.get()).get(0);
            k.krijgSchade(k.vads() + 1, p);
            helper.assertTrue(h.korstenStuk == 1 && h.vads() < v, "a crust broke, the heart hummed");
            for (Z3Doel rest : h.doelen(Z10BazenRegistry.KORST.get())) {
                rest.krijgSchade(rest.vads() + 1, p);
            }
            helper.assertTrue(h.korstenStuk == Bergeshart.KORSTEN, "all four crusts");
            h.krijgSchade(h.maxVads() * 0.45, p);
        });
        helper.runAfterDelay(130, () -> {
            helper.assertTrue(h.fase() == 2, "phase 2");
            h.lek(sl, 2);
            helper.assertTrue(h.gelekt >= 2, "drops leak");
        });
        helper.runAfterDelay(140, () -> {
            List<BergWezens.GrauweDruppel> d = sl.getEntitiesOfClass(BergWezens.GrauweDruppel.class, h.getBoundingBox().inflate(16));
            helper.assertTrue(!d.isEmpty() && d.get(0).leiding != null, "drops crawl to a pipe");
            double v = h.vads();
            d.get(0).snapTo(d.get(0).leiding.x, d.get(0).leiding.y, d.get(0).leiding.z);
            if (d.size() > 1) {
                d.get(1).krijgSchade(d.get(1).maxVads() * 2, p);
            }
            helper.runAfterDelay(4, () -> helper.assertTrue(h.opgevangen >= 1 && h.vads() > v, "a drop at its pipe makes the heart grey again"));
        });
        helper.runAfterDelay(160, () -> {
            h.krijgSchade(h.maxVads() * 0.5, p);
        });
        helper.runAfterDelay(170, () -> {
            helper.assertTrue(h.fase() == 3 && h.warmePlekken().size() == Bergeshart.PLEKKEN, "phase 3: four warm spots");
            for (Z3Doel d : h.warmePlekken()) {
                h.warmAan(sl, d);
            }
        });
        helper.runAfterDelay(176, () -> {
            helper.assertTrue(h.gekleurd == 1 && h.houding() == Bergeshart.KLEUR, "all four burn: colour for a moment");
            h.krijgSchade(h.maxVads() * 2, p);
            helper.assertTrue(h.geplofd(), "cheered up (but empty)");
            helper.assertTrue(scenes.contains("hartslag"), "the scene hook: zone10_scene:hartslag " + scenes);
            if (oud != null) {
                QuestMotor.ACTIES.put(Z10Ids.ACTIE_SCENE, oud);
            } else {
                QuestMotor.ACTIES.remove(Z10Ids.ACTIE_SCENE);
            }
            Bergeshart h2 = Bergeshart.startOp(sl, c, q -> q == p);
            h2.verslagen(p);
            helper.assertTrue(oud != null || Z10Stand.vlag(p, Z10Ids.VLAG_HART), "without the story: the flag at once");
            Questlog.wisAlles(p);
            chunks(helper, false);
            h.discard();
            h2.discard();
            helper.succeed();
        });
    }
}
