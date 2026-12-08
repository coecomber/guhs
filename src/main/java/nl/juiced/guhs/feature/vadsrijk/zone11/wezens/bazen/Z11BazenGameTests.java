package nl.juiced.guhs.feature.vadsrijk.zone11.wezens.bazen;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.locale.Language;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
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
import nl.juiced.guhs.feature.vadsrijk.zone3.bazen.Z3Doel;
import nl.juiced.guhs.feature.vadsrijk.zone11.Z11Ids;
import nl.juiced.guhs.feature.vadsrijk.zone11.wereld.Z11WereldPlekken;
import nl.juiced.guhs.feature.vadsrijk.zone11.wezens.Z11Geefmandje;
import nl.juiced.guhs.gametest.GuhMockPlayer;
import nl.juiced.guhs.gametest.GuhTest;

/**
 * The zone-11 field bosses (SPELEN11 2): the data (arenas on their places in boss areas, book rows, texts, named items, the action), and
 * each fight's mechanics: De Uitgeholde Kudde (immune behind more than six sheep, filled sheep step out, the charge, the bell, the storm, the
 * meld), De Grote Pomp (the slam, the taps, the drops, the flowers in the leaks), De Stempelkolos (AFGEWEZEN / GOEDGEKEURD, the ink pad, the
 * biscuit) and De Vingerwacht (five statues a fifth of the bar each, the soft first move). Run: {@code runGameTestServer -Pgt=Z11BazenGameTests}.
 */
public class Z11BazenGameTests {
    private static final String B = "zone11_bazen";

    private static void eis(List<String> fout, String wat, boolean ok) {
        if (!ok) {
            fout.add(wat);
        }
    }

    private static ServerPlayer speler(GameTestHelper helper, Vec3 waar) {
        ServerPlayer p = GuhMockPlayer.of(helper);
        p.setGameMode(GameType.SURVIVAL);
        p.snapTo(waar.x, waar.y, waar.z);
        Spelers.zetLevel(p, 97);
        Spelers.data(p).vads = Spelers.maxVads(p);
        return p;
    }

    private static void vloer(GameTestHelper helper, int r) {
        ServerLevel sl = helper.getLevel();
        BlockPos m = helper.absolutePos(new BlockPos(1, 1, 1));
        for (int x = -r; x <= r; x++) {
            for (int z = -r; z <= r; z++) {
                sl.setBlock(m.offset(x, 0, z), Blocks.STONE.defaultBlockState(), 2);
                for (int y = 1; y < 8; y++) {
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

    private static <T extends Z11Baas> T baas(GameTestHelper helper, EntityType<T> type, int level, ServerPlayer p) {
        ServerLevel sl = helper.getLevel();
        Vec3 c = midden(helper);
        T b = type.create(sl, EntitySpawnReason.COMMAND);
        b.snapTo(c.x, c.y, c.z, 0, 0);
        b.stelIn(level, null, false, Set.of());
        b.zetThuis(c);
        b.testFilter = q -> q == p;
        sl.addFreshEntity(b);
        return b;
    }

    /** Arenas, rows, texts, items, the action. */
    @GuhTest(template = "empty", batch = B, timeoutTicks = 60)
    public static void gegevens(GameTestHelper helper) {
        Language t = Language.getInstance();
        List<String> fout = new ArrayList<>();
        eis(fout, "four field bosses in Z11Ids order", new ArrayList<>(Z11BazenRegistry.BAZEN.keySet()).equals(Z11Ids.VELDBAZEN));
        for (String baas : Z11Ids.VELDBAZEN) {
            Z11BazenRegistry.Plek pl = Z11BazenRegistry.PLEKKEN.get(baas);
            Arena a = Arenas.van(pl.arena());
            if (a == null) {
                fout.add("arena " + pl.arena());
                continue;
            }
            eis(fout, baas + ": named, door outside", t.has(a.titelKey()) && !a.binnen(a.deur().getX() + 0.5, a.deur().getY(), a.deur().getZ() + 0.5));
            for (String o : Arenas.ids()) {
                eis(fout, pl.arena() + " overlaps " + o, o.equals(pl.arena()) || !Arenas.van(o).overlapt(a));
            }
            Z11WereldPlekken.Gebied g = Z11WereldPlekken.gebied(a.centrum().getX() + 0.5, a.centrum().getY() + 0.5, a.centrum().getZ() + 0.5);
            eis(fout, baas + ": in a boss area (" + (g == null ? "-" : g.id()) + ")", g != null && g.soort() == Z11WereldPlekken.Soort.BAAS);
            eis(fout, baas + ": on its place", a.centrum().equals(Z11WereldPlekken.plek(baas.equals("grote_pomp") ? "zone11_grote_pomp" : "zone11_" + baas)));
            eis(fout, "book row " + baas, Bazenboek.alle().stream().anyMatch(b -> b.id.equals("zone11_" + baas) && b.zone == 11));
            for (String k : List.of("baas." + baas, "baas." + baas + ".onder", "tip.baas_" + baas, "tip.baas_" + baas + ".titel")) {
                eis(fout, "text " + k, t.has(Z11Baas.key(k)));
            }
            eis(fout, "phase banners " + baas, t.has("vadsrijk.kern.beleving.fase.vr_zone11_baas_" + baas + ".2"));
            eis(fout, "meld " + baas, Z11Ids.MELDINGEN.containsAll(List.of("kudde_vol", "pomp_vol", "kolos_vol", "vingerwacht_vol")));
        }
        eis(fout, "levels 93 95 97 98", Z11BazenRegistry.PLEKKEN.get("kudde").level() == 93 && Z11BazenRegistry.PLEKKEN.get("grote_pomp").level() == 95
                && Z11BazenRegistry.PLEKKEN.get("stempelkolos").level() == 97 && Z11BazenRegistry.PLEKKEN.get("vingerwacht").level() == 98);
        for (Z11BazenLoot.Benoemd b : Z11BazenLoot.BENOEMD) {
            eis(fout, "named " + b.type(), BasisTypes.van(b.type()) != null && ZonePools.benoemd(b.type()) && t.has("vadsrijk.loot." + b.type())
                    && t.has("item.guhs." + b.item().getId().getPath()));
        }
        for (String d : Z11BazenRegistry.DOELEN.keySet()) {
            eis(fout, "object " + d, t.has("entity.guhs.vr_zone11_baas_" + d)
                    && Z11BazenGameTests.class.getResource("/assets/guhs/geckolib/animations/entity/vadsrijk/zone11/bazen/" + d + ".animation.json") != null);
        }
        for (int i = 0; i < 5; i++) {
            eis(fout, "statue " + i, Z11BazenGameTests.class.getResource("/assets/guhs/geckolib/models/entity/vadsrijk/zone11/bazen/vinger" + i + ".geo.json") != null);
        }
        eis(fout, "action zone11_veldbaas", QuestMotor.ACTIES.containsKey(Z11Ids.ACTIE_VELDBAAS));
        helper.assertTrue(fout.isEmpty(), fout.size() + ": " + fout);
        helper.succeed();
    }

    /** De Uitgeholde Kudde: twelve sheep, Leegwol immune behind more than six; filled sheep step out; the charge, the bell, the storm. */
    @GuhTest(template = "empty", batch = B + "_kudde", timeoutTicks = 400)
    public static void kudde(GameTestHelper helper) {
        vloer(helper, 16);
        chunks(helper, true);
        ServerLevel sl = helper.getLevel();
        ServerPlayer p = speler(helper, midden(helper).add(0, 0, 8));
        UitgeholdeKudde k = baas(helper, Z11BazenRegistry.KUDDE.get(), 93, p);
        helper.runAfterDelay(30, () -> {
            List<String> fout = new ArrayList<>();
            eis(fout, "twelve sheep " + k.schapen().size(), k.schapen().size() == UitgeholdeKudde.SCHAPEN);
            eis(fout, "immune behind the flock (" + k.omHem() + ")", k.omHem() > UitgeholdeKudde.DICHT);
            double voor = k.vads();
            k.krijgSchade(k.maxVads() * 0.1, p);
            eis(fout, "no damage while the flock stands round him", k.vads() >= voor - 1);
            int vul = 7;
            for (Z3Doel d : new ArrayList<>(k.leegSchapen())) {
                if (vul-- <= 0) {
                    break;
                }
                d.krijgSchade(d.vads() + 1, p);
            }
            eis(fout, "seven sheep filled and out", k.gevuld == 7 && k.leegSchapen().size() == 5);
            helper.runAfterDelay(20, () -> {
                eis(fout, "hittable with five round him", !k.immuunNu());
                k.stoot(sl);
                k.luid(sl, p.position(), p);
                k.storm(sl, p);
                eis(fout, "charge, bell, storm", k.stoten == 1 && k.gebeld == 1 && k.stormen == 1);
                k.krijgSchade(k.vads() + k.maxVads(), p);
                eis(fout, "filled", k.geplofd());
                k.discard();
                chunks(helper, false);
                helper.assertTrue(fout.isEmpty(), fout.size() + ": " + fout);
                helper.succeed();
            });
        });
    }

    /** De Grote Pomp: four taps (each makes it slower), the drops crawl to the trunk, flowers in all three leaks stop it a while. */
    @GuhTest(template = "empty", batch = B + "_pomp", timeoutTicks = 300)
    public static void pomp(GameTestHelper helper) {
        vloer(helper, 12);
        chunks(helper, true);
        ServerLevel sl = helper.getLevel();
        ServerPlayer p = speler(helper, midden(helper).add(0, 0, 8));
        GrotePomp g = baas(helper, Z11BazenRegistry.GROTE_POMP.get(), 95, p);
        helper.runAfterDelay(20, () -> {
            List<String> fout = new ArrayList<>();
            eis(fout, "four taps", g.kranenLijst().size() == GrotePomp.KRANEN);
            int ritme = g.ritme();
            g.knik(sl, p);
            for (Z3Doel d : g.kranenLijst()) {
                g.dichtKraan(sl, d);
            }
            eis(fout, "all taps shut: slower", g.kranenDicht() == 4 && g.ritme() > ritme);
            Z3Doel dr = g.druppel(sl);
            eis(fout, "a grey drop", dr != null && dr.raakbaar());
            if (dr != null) {
                dr.krijgSchade(dr.vads() + 1, p);
                eis(fout, "cheered up before the trunk", dr.isRemoved());
            }
            for (int i = 0; i < 40 && g.fase() < 3 && !g.geplofd(); i++) {
                g.krijgSchade(g.maxVads() * 0.04, p);
            }
            helper.runAfterDelay(10, () -> {
                eis(fout, "phase 3: three leaks " + g.lekLijst().size() + " (fase " + g.fase() + ", " + (int) (100 * g.vads() / g.maxVads()) + " %)",
                        g.fase() == 3 && g.lekLijst().size() == GrotePomp.LEKKEN);
                Z11Geefmandje.vul(p, false);
                for (Z3Doel d : g.lekLijst()) {
                    g.doelGebruikt(d, p);
                }
                eis(fout, "three flowers: the pressure drops", g.stilgezet() && g.gestopt == 1
                        && Z11Geefmandje.aantal(Z11Geefmandje.mandje(p), "bloem") == Z11Geefmandje.MAX - 3);
                g.krijgSchade(g.vads() + g.maxVads(), p);
                eis(fout, "stopped", g.geplofd());
                g.discard();
                chunks(helper, false);
                helper.assertTrue(fout.isEmpty(), fout.size() + ": " + fout);
                helper.succeed();
            });
        });
    }

    /** De Stempelkolos: a stamp leaves AFGEWEZEN or GOEDGEKEURD; an ink pad under it sticks it; a biscuit on a desk makes it hesitate. */
    @GuhTest(template = "empty", batch = B + "_kolos", timeoutTicks = 300)
    public static void kolos(GameTestHelper helper) {
        vloer(helper, 12);
        chunks(helper, true);
        ServerLevel sl = helper.getLevel();
        ServerPlayer p = speler(helper, midden(helper).add(3, 0, 3));
        Stempelkolos k = baas(helper, Z11BazenRegistry.STEMPELKOLOS.get(), 97, p);
        helper.runAfterDelay(10, () -> {
            k.stempel(sl, p.position());
            helper.runAfterDelay(50, () -> {
                List<String> fout = new ArrayList<>();
                eis(fout, "it stamped", k.gestempeld == 1);
                for (int i = 0; i < 40 && k.fase() < 2; i++) {
                    k.krijgSchade(k.maxVads() * 0.04, p);
                }
                helper.runAfterDelay(10, () -> {
                    List<Z3Doel> kussens = k.doelen(Z11BazenRegistry.INKTKUSSEN.get());
                    eis(fout, "phase 2: three ink pads " + kussens.size(), kussens.size() == 3);
                    if (!kussens.isEmpty()) {
                        Z3Doel kussen = kussens.get(0);
                        k.stempel(sl, kussen.position());
                        helper.runAfterDelay(50, () -> {
                            eis(fout, "an ink pad under the stamp: stuck", k.vast() && k.vastgezet == 1);
                            for (int i = 0; i < 40 && k.fase() < 3 && !k.geplofd(); i++) {
                                k.krijgSchade(k.maxVads() * 0.02, p);
                            }
                            helper.runAfterDelay(10, () -> {
                                List<Z3Doel> lessenaars = k.doelen(Z11BazenRegistry.LESSENAAR.get());
                                eis(fout, "phase 3: three desks " + lessenaars.size() + " (fase " + k.fase() + ")", lessenaars.size() == 3);
                                Z11Geefmandje.vul(p, false);
                                if (!lessenaars.isEmpty()) {
                                    k.doelGebruikt(lessenaars.get(0), p);
                                }
                                eis(fout, "a biscuit: it hesitates", k.aarzelt() && k.gearzeld == 1);
                                k.krijgSchade(k.vads() + k.maxVads(), p);
                                eis(fout, "a heart", k.geplofd());
                                k.discard();
                                chunks(helper, false);
                                helper.assertTrue(fout.isEmpty(), fout.size() + ": " + fout);
                                helper.succeed();
                            });
                        });
                    } else {
                        helper.fail(fout.toString());
                    }
                });
            });
        });
    }

    /** De Vingerwacht: five statues, each a fifth of the bar; every statue's first move is the soft one. */
    @GuhTest(template = "empty", batch = B + "_vinger", timeoutTicks = 300)
    public static void vingerwacht(GameTestHelper helper) {
        vloer(helper, 16);
        chunks(helper, true);
        ServerLevel sl = helper.getLevel();
        ServerPlayer p = speler(helper, midden(helper).add(0, 0, 6));
        Vingerwacht v = baas(helper, Z11BazenRegistry.VINGERWACHT.get(), 98, p);
        helper.runAfterDelay(20, () -> {
            List<String> fout = new ArrayList<>();
            eis(fout, "five statues and plinths", v.doelen(Z11BazenRegistry.BEELD.get()).size() == 5 && v.doelen(Z11BazenRegistry.SOKKEL.get()).size() == 5);
            eis(fout, "the Pink first", v.beeld() == 0);
            v.beweeg(sl, 0, p);
            v.beweeg(sl, 0, p);
            eis(fout, "the soft move once", v.zachtGedaan == 1 && v.gedaan[0] == 2);
            StringBuilder spoor = new StringBuilder();
            for (int i = 0; i < 60 && v.beeld() < 4 && !v.geplofd(); i++) {
                v.krijgSchade(v.maxVads() * 0.03, p);
                spoor.append(v.fase()).append('/').append((int) (100 * v.vads() / v.maxVads())).append(' ');
            }
            helper.runAfterDelay(10, () -> {
                eis(fout, "the Thumb last (" + v.beeld() + ", " + v.getBbHeight() + "; " + spoor + ")", v.beeld() == 4 && v.getBbHeight() > 6);
                for (int i = 1; i <= 4; i++) {
                    v.beweeg(sl, i, p);
                }
                eis(fout, "every statue moved", v.gedaan[1] == 1 && v.gedaan[4] == 1 && v.zachtGedaan == 5);
                v.krijgSchade(v.vads() + v.maxVads(), p);
                eis(fout, "filled", v.geplofd());
                v.discard();
                chunks(helper, false);
                helper.assertTrue(fout.isEmpty(), fout.size() + ": " + fout);
                helper.succeed();
            });
        });
    }
}
