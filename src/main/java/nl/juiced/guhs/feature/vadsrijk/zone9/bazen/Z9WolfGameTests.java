package nl.juiced.guhs.feature.vadsrijk.zone9.bazen;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.locale.Language;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.bazenboek.Bazenboek;
import nl.juiced.guhs.feature.vadsrijk.kern.Element;
import nl.juiced.guhs.feature.vadsrijk.kern.Schade;
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;
import nl.juiced.guhs.feature.vadsrijk.kern.baas.Arena;
import nl.juiced.guhs.feature.vadsrijk.kern.baas.Arenas;
import nl.juiced.guhs.feature.vadsrijk.kern.baas.VadsrijkBaas;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.BasisTypes;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.LootTabel;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.LootTabellen;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.Rollen;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.Uitrusting;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.ZonePools;
import nl.juiced.guhs.feature.vadsrijk.kern.mob.Spawners;
import nl.juiced.guhs.feature.vadsrijk.zone3.bazen.Z3Doel;
import nl.juiced.guhs.feature.vadsrijk.zone3.bazen.Z3Vast;
import nl.juiced.guhs.feature.vadsrijk.zone9.Z9Ids;
import nl.juiced.guhs.feature.vadsrijk.zone9.wereld.Z9WereldPlekken;
import nl.juiced.guhs.gametest.GuhMockPlayer;
import nl.juiced.guhs.gametest.GuhTest;

/**
 * De Grote Boze Wolf: the data (arena, book row, texts, meld, loot), waiting until tapped, every phase and its mechanics, the thresholds
 * (no phase skipped), cheered up, wipe = a fresh one, the loot once, xp, the fight length (printed). Run:
 * {@code runGameTestServer -Pgt=Z9WolfGameTests}.
 */
public class Z9WolfGameTests {
    private static final String B = "z9_wolf";
    /** Ticks before a fight that leaves the test's own chunk: the forced chunks have to come in. */
    private static final int WARM = 40;

    private static ServerPlayer speler(GameTestHelper helper, Vec3 waar, boolean creatief) {
        ServerPlayer p = GuhMockPlayer.of(helper);
        p.setGameMode(creatief ? GameType.CREATIVE : GameType.SURVIVAL);
        p.snapTo(waar.x, waar.y, waar.z);
        Spelers.zetLevel(p, 82);
        Spelers.data(p).vads = Spelers.maxVads(p);
        return p;
    }

    private static void vloer(GameTestHelper helper, int r) {
        ServerLevel sl = helper.getLevel();
        BlockPos m = helper.absolutePos(new BlockPos(1, 1, 1));
        for (int x = -r; x <= r; x++) {
            for (int z = -r; z <= r; z++) {
                sl.setBlock(m.offset(x, 0, z), Blocks.STONE_BRICKS.defaultBlockState(), 2);
                for (int y = 1; y < 7; y++) {
                    if (!sl.getBlockState(m.offset(x, y, z)).isAir()) {
                        sl.setBlock(m.offset(x, y, z), Blocks.AIR.defaultBlockState(), 2);
                    }
                }
            }
        }
    }

    /** The test's chunks and their neighbours keep ticking (the fight leaves the test's own chunk). */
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

    /** (also the story's test of z9_bi2_wolf) */
    public static GroteBozeWolf zet(ServerLevel sl, Vec3 c, ServerPlayer... mee) {
        GroteBozeWolf b = Z9BazenRegistry.WOLF.get().create(sl, EntitySpawnReason.COMMAND);
        b.snapTo(c.x, c.y, c.z, 0, 0);
        b.stelIn(Z9BazenRegistry.LV_WOLF, null, false, Set.of());
        b.zetThuis(c);
        b.testFilter = q -> List.of(mee).contains(q);
        sl.addFreshEntity(b);
        return b;
    }

    @GuhTest(template = "empty", batch = B, timeoutTicks = 60)
    public static void gegevens(GameTestHelper helper) {
        Language t = Language.getInstance();
        List<String> fout = new ArrayList<>();
        Arena a = Arenas.van(Z9BazenRegistry.ARENA);
        if (a == null || !t.has(a.titelKey()) || a.binnen(a.deur().getX() + 0.5, a.deur().getY(), a.deur().getZ() + 0.5)) {
            fout.add("arena (known, named, the wake-up spot outside it)");
        } else {
            for (String o : Arenas.ids()) {
                if (!o.equals(a.id()) && Arenas.van(o).overlapt(a)) {
                    fout.add("overlaps " + o);
                }
            }
            for (int h = 0; h < 360; h += 10) {   // the whole field lies in the safe circle of the three houses: no ordinary creature in the fight
                double x = a.centrum().getX() + 0.5 + Math.cos(Math.toRadians(h)) * a.straal(), z = a.centrum().getZ() + 0.5 + Math.sin(Math.toRadians(h)) * a.straal();
                if (!Z9WereldPlekken.veilig(x, z)) {
                    fout.add("not safe at " + (int) x + "," + (int) z);
                }
            }
            if (Spawners.VERBODEN.stream().noneMatch(v -> v.test(helper.getLevel(), a.centrum()))) {
                fout.add("spawns in the arena");
            }
            if (a.binnen(5779.5, 102, -1240.5)) {
                fout.add("the cross of the niesbaan is in the arena");
            }
        }
        if (Bazenboek.alle().stream().noneMatch(b -> b.id.equals("z9_wolf"))) {
            fout.add("boss book row");
        }
        if (!Z9Ids.MELDINGEN.contains("wolf")) {
            fout.add("meld");
        }
        for (Z9BazenLoot.Benoemd b : Z9BazenLoot.BENOEMD) {
            if (BasisTypes.van(b.type()) == null || !ZonePools.benoemd(b.type()) || ZonePools.zoneVan(b.type()) != 9 || !t.has("vadsrijk.loot." + b.type())
                    || !t.has("vadsrijk.bazen.effect." + b.type()) || !t.has("item.guhs." + b.item().getId().getPath())) {
                fout.add("named " + b.type());
            }
        }
        if (LootTabellen.van(Z9BazenLoot.TABEL) == null || LootTabellen.van(Z9BazenLoot.TABEL).regels().size() < 12) {
            fout.add("table");
        }
        String k = "vadsrijk.z9bazen.";
        for (String s : List.of("baas.wolf", "baas.wolf.onder", "tip.baas_wolf", "tip.baas_wolf.titel", "immuun.wolf", "slaapt", "wolf.op.1", "wolf.op.2", "wolf.mjam.0", "wolf.mjam.1", "wolf.mjam.2",
                "wolf.mjam.kaart", "wolf.mjam.kaart.onder", "wolf.fase2", "wolf.fase2.onder", "wolf.fase3", "wolf.fase3.onder", "wolf.slaap.kaart", "wolf.slaap.kaart.onder", "wolf.wakker.kaart",
                "wolf.wakker.kaart.onder", "wolf.zakdoek.goed", "wolf.zakdoek.goed.onder", "wolf.tsjie.1", "wolf.tsjie.2", "wolf.tsjie.3", "wolf.muts", "wolf.blij.1", "wolf.blij.2", "wolf.klaar", "wolf.weg")) {
            if (!t.has(k + s)) {
                fout.add("text " + s);
            }
        }
        for (String s : List.of("z9_kluwen", "z9_knuffel")) {
            if (!t.has("vadsrijk.z3bazen.vast." + s)) {
                fout.add("text vast " + s);
            }
        }
        helper.assertTrue(fout.isEmpty(), fout.toString());
        helper.succeed();
    }

    /** He waits: hits do nothing, walking in starts nothing; tapped he fights. The sneeze: no harm, blows away, leaves three pieces of roof. */
    @GuhTest(template = "empty", batch = B + "_fase1", timeoutTicks = 420)
    public static void blazer(GameTestHelper helper) {
        ServerLevel sl = helper.getLevel();
        vloer(helper, 16);
        chunks(helper, true);
        Vec3 c = midden(helper);
        ServerPlayer p = speler(helper, c.add(0, 0, 4), true);
        GroteBozeWolf w = zet(sl, c, p);
        helper.runAfterDelay(8, () -> {
            helper.assertTrue(!w.wakker() && w.houding() == GroteBozeWolf.WACHT && !w.magIntro(p) && w.kleed() == GroteBozeWolf.WOLF, "he sits there sniffing");
            double voor = w.vads();
            w.krijgSchade(5000, p);
            helper.assertTrue(w.vads() == voor, "hitting him while he waits does nothing");
            w.mobInteract(p, InteractionHand.MAIN_HAND);
            helper.assertTrue(w.wakker() && w.houding() == GroteBozeWolf.STAAT, "tapped");
            w.nies(sl, p);
        });
        helper.runAfterDelay(8 + GroteBozeWolf.HAAA + 10, () -> {
            helper.assertTrue(w.geniesd == 1 && w.onderbroken == 0, "sneezed");
            helper.assertTrue(p.getDeltaMovement().horizontalDistance() > 0.3 || p.position().distanceTo(c) > 5, "blown away");
        });
        helper.runAfterDelay(8 + GroteBozeWolf.HAAA + 50, () -> {
            List<Z3Doel> dak = w.doelen(Z9BazenRegistry.DAKSTUK.get());
            helper.assertTrue(dak.size() == 3 && dak.stream().map(Z3Doel::stand).distinct().count() == 3, "three different pieces of roof: " + dak.size());
            p.snapTo(c.x + 11, c.y, c.z);
            w.doelGebruikt(dak.get(0), p);
            helper.assertTrue(w.draagt(p) && w.doelen(Z9BazenRegistry.DAKSTUK.get()).size() == 2, "picked one up");
            w.doelGebruikt(dak.get(1), p);
            helper.assertTrue(w.doelen(Z9BazenRegistry.DAKSTUK.get()).size() == 2, "one at a time");
            w.nies(sl, p);
        });
        helper.runAfterDelay(8 + GroteBozeWolf.HAAA + 62, () -> {
            w.mobInteract(p, InteractionHand.MAIN_HAND);
            helper.assertTrue(w.gehapt == 1 && w.onderbroken == 1 && !w.draagt(p), "into his mouth during the HAAA: the sneeze is off");
        });
        helper.runAfterDelay(8 + GroteBozeWolf.HAAA * 2 + 70, () -> {
            helper.assertFalse(w.niest(), "he did not sneeze");
            w.stamp(sl);
        });
        helper.runAfterDelay(290, () -> {
            w.legDak(sl, 1, c.add(4, 0, 0));
            p.snapTo(c.x + 4, c.y, c.z);
            w.doelGebruikt(w.doelen(Z9BazenRegistry.DAKSTUK.get()).get(0), p);
        });
        helper.runAfterDelay(400, () -> {
            helper.assertTrue(w.gehapt >= 2, "near him it goes in by itself: " + w.gehapt);
            w.discard();
            helper.assertTrue(sl.getEntitiesOfClass(Z3Doel.class, p.getBoundingBox().inflate(30), d -> d.getType() == Z9BazenRegistry.DAKSTUK.get() && !d.isRemoved()).isEmpty(), "everything goes with him");
            helper.succeed();
        });
    }

    /** Halfway: no phase is skipped, gone for a moment (untouchable), back as grandma. Knitting, wool (a friend helps), the nap. */
    @GuhTest(template = "empty", batch = B + "_fase2", timeoutTicks = 700)
    public static void oma(GameTestHelper helper) {
        ServerLevel sl = helper.getLevel();
        vloer(helper, 16);
        chunks(helper, true);
        Vec3 c = midden(helper);
        ServerPlayer p = speler(helper, c.add(0, 0, 5), true), q = speler(helper, c.add(3, 0, 5), true);
        GroteBozeWolf w = zet(sl, c, p, q);
        helper.runAfterDelay(WARM, () -> {
            w.maakWakker(p);
            w.krijgSchade(w.maxVads() * 2, p);
            helper.assertTrue(w.fase() == 2 && !w.geplofd() && w.verkleedtZich(), "one enormous hit only starts the next phase: " + w.fase());
            double na = w.vads();
            w.krijgSchade(5000, p);
            helper.assertTrue(w.vads() == na, "untouchable while he changes");
        });
        helper.runAfterDelay(WARM + 50, () -> helper.assertTrue(w.houding() == GroteBozeWolf.WEG && w.isInvisible(), "behind a house: " + w.houding()));
        helper.runAfterDelay(WARM + GroteBozeWolf.VERKLEED_TICKS + 10, () -> {
            helper.assertTrue(w.kleed() == GroteBozeWolf.OMA && w.houding() == GroteBozeWolf.STAAT && !w.isInvisible() && !w.verkleedtZich(), "grandma: " + w.kleed() + " " + w.houding());
            helper.assertTrue(w.position().distanceTo(c) < 16, "back on the field");
            w.brei(sl);
            w.strik(sl, p);
            helper.assertTrue(Z3Vast.vast(p) && w.doelen(Z9BazenRegistry.KLUWEN.get()).size() == 1, "tangled up");
            Z3Doel kluwen = w.doelen(Z9BazenRegistry.KLUWEN.get()).get(0);
            w.doelGebruikt(kluwen, p);
            helper.assertTrue(Z3Vast.vast(p), "not by yourself with one click");
            w.doelGebruikt(kluwen, q);
            helper.assertFalse(Z3Vast.vast(p), "a friend pulls you loose");
        });
        helper.runAfterDelay(WARM + GroteBozeWolf.VERKLEED_TICKS + 40, () -> {
            helper.assertTrue(w.doelen(Z9BazenRegistry.KLUWEN.get()).isEmpty(), "the ball is gone");
            w.dutje(sl);
            Schade.doe(new Schade.Klap(p, w, 50, Element.GEEN, Schade.Soort.MELEE, false, "test"));
            helper.assertTrue(w.dut() && w.knuffels == 0, "a hit that was on its way does not count");
        });
        helper.runAfterDelay(WARM + GroteBozeWolf.VERKLEED_TICKS + 60, () -> {
            Schade.doe(new Schade.Klap(p, w, 50, Element.GEEN, Schade.Soort.MAGIE, false, "status"));
            helper.assertTrue(w.knuffels == 0, "a status that is still ticking does not count");
            Schade.doe(new Schade.Klap(p, w, 50, Element.GEEN, Schade.Soort.MELEE, false, "test"));
            helper.assertTrue(w.knuffels == 1 && !w.dut() && Z3Vast.vast(p), "hitting a sleeping grandma = a hug: " + w.knuffels);
        });
        helper.runAfterDelay(WARM + GroteBozeWolf.VERKLEED_TICKS + 115, () -> {
            helper.assertFalse(Z3Vast.vast(p), "two counts, then you are free");
            w.dutje(sl);
        });
        helper.runAfterDelay(WARM + GroteBozeWolf.VERKLEED_TICKS + 115 + GroteBozeWolf.DUT_TICKS + 5, () -> {
            helper.assertTrue(w.geschrokken == 1 && !w.dut() && w.houding() == GroteBozeWolf.STAAT, "nobody hit her: she wakes up with a start");
            double voor = w.vads();
            w.krijgSchade(1000, p);
            helper.assertTrue(voor - w.vads() > 1300, "... and takes more: " + (voor - w.vads()));
            w.discard();
            chunks(helper, false);
            helper.succeed();
        });
    }

    /** The last bit: the cap falls, the hanky (somebody there / nobody there), cheered up he sits with his scarf; the meld once. */
    @GuhTest(template = "empty", batch = B + "_fase3", timeoutTicks = 620)
    public static void uitgeblazen(GameTestHelper helper) {
        ServerLevel sl = helper.getLevel();
        vloer(helper, 16);
        chunks(helper, true);
        Vec3 c = midden(helper);
        ServerPlayer p = speler(helper, c.add(0, 0, 5), false);
        GroteBozeWolf w = zet(sl, c, p);
        helper.runAfterDelay(WARM, () -> {
            w.maakWakker(p);
            w.krijgSchade(w.maxVads(), p);
        });
        helper.runAfterDelay(WARM + GroteBozeWolf.VERKLEED_TICKS + 10, () -> {
            w.krijgSchade(w.maxVads(), p);
            helper.assertTrue(w.fase() == 3 && w.kleed() == GroteBozeWolf.LEEG && !w.geplofd(), "blown out: " + w.fase() + " " + w.kleed());
            w.zakdoek(sl);
            helper.assertTrue(w.doelen(Z9BazenRegistry.ZAKDOEK.get()).size() == 1, "a hanky");
        });
        for (int t = 10; t < GroteBozeWolf.ZAKDOEK_TICKS + 30; t += 5) {
            helper.runAfterDelay(WARM + GroteBozeWolf.VERKLEED_TICKS + 10 + t, () -> {
                Vec3 z = w.zakdoekPlek();
                p.snapTo(z.x, z.y, z.z);
                Spelers.data(p).vads = Spelers.maxVads(p);
            });
        }
        helper.runAfterDelay(WARM + GroteBozeWolf.VERKLEED_TICKS + GroteBozeWolf.ZAKDOEK_TICKS + 45, () -> {
            helper.assertTrue(w.gesnoten >= 1 && w.doelen(Z9BazenRegistry.ZAKDOEK.get()).size() <= 1, "TOEOEOET: " + w.gesnoten);
            w.krijgSchade(w.maxVads(), p);
            helper.assertTrue(w.geplofd() && w.houding() == GroteBozeWolf.ZIT && w.kleed() == GroteBozeWolf.SJAAL && w.isAlive(), "cheered up, sitting with his scarf");
            helper.assertTrue(w.doelen(Z9BazenRegistry.ZAKDOEK.get()).isEmpty(), "everything tidied");
        });
        helper.runAfterDelay(WARM + GroteBozeWolf.VERKLEED_TICKS + GroteBozeWolf.ZAKDOEK_TICKS + 100, () -> {
            helper.assertFalse(w.isRemoved(), "he stays sitting for a while");
            w.discard();
            chunks(helper, false);
            helper.succeed();
        });
    }

    /** Wipe: an arena that stays empty resets the wolf (away, with everything he brought). */
    @GuhTest(template = "empty", batch = B + "_wipe", timeoutTicks = 760)
    public static void wipe(GameTestHelper helper) {
        ServerLevel sl = helper.getLevel();
        vloer(helper, 8);
        Vec3 c = midden(helper);
        ServerPlayer p = speler(helper, c.add(0, 0, 4), true);
        GroteBozeWolf w = zet(sl, c, p);
        w.maakWakker(p);
        w.krijgSchade(1000, p);
        w.legDak(sl, 0, c.add(3, 0, 0));
        helper.assertTrue(w.vads() < w.maxVads() && !w.shouldBeSaved(), "in a fight, never saved");
        List<Z3Doel> dak = w.doelen(Z9BazenRegistry.DAKSTUK.get());
        for (ServerPlayer q : sl.players()) {
            if (q.position().distanceTo(c) < 64) {
                q.snapTo(c.x + 400, c.y, c.z);
            }
        }
        helper.runAfterDelay(720, () -> {
            helper.assertTrue(w.isRemoved() && dak.stream().allMatch(d -> d.isRemoved()), "empty for 30 s: gone, with everything it brought");
            helper.succeed();
        });
    }

    /** The loot: first kill = a named Legendary + the trophy (bound); xp 0.35 of the base, once in ten minutes. */
    @GuhTest(template = "empty", batch = B + "_buit", timeoutTicks = 60)
    public static void buitEnXp(GameTestHelper helper) {
        ServerLevel sl = helper.getLevel();
        Vec3 c = midden(helper);
        ServerPlayer p = speler(helper, c, false);
        LootTabel.Resultaat r = Z9BazenLoot.kist(p, 82, true, sl.getRandom());
        boolean legendarisch = false;
        for (var s : r.items()) {
            Uitrusting u = Rollen.van(s);
            legendarisch |= u != null && u.type().startsWith("z9baas_");
            helper.assertTrue(u == null || u.gebonden(), "gear from a chest is bound");
        }
        helper.assertTrue(legendarisch && r.items().stream().anyMatch(s -> s.is(Z9BazenLoot.TROFEE.get())) && r.munten() > 0, "the first kill's named Legendary + trophy + coins");
        int vast = 0;
        for (int i = 0; i < 20; i++) {
            vast += Z9BazenLoot.kist(p, 82, false, sl.getRandom()).items().stream().anyMatch(s -> Rollen.van(s) != null && ZonePools.zoneVan(Rollen.van(s).type()) == 9) ? 1 : 0;
        }
        helper.assertTrue(vast == 20, "every chest has a zone-9 piece: " + vast);
        GroteBozeWolf w = zet(sl, c.add(0, 0, 3), p);
        Spelers.data(p).extra(VadsrijkBaas.XP_WACHT).remove(w.killSleutelVoorBuit());
        int basis = nl.juiced.guhs.feature.vadsrijk.kern.Levels.beloningXp(82) * 35 / 100;
        helper.assertTrue(Math.abs(w.xp() - basis) <= 2, "0.35 of the base: " + w.xp() + " / " + basis);
        helper.assertTrue(w.baasXp(true) > w.baasXp(false), "first kill more than later ones");
        w.geefBaasXp(p, true);
        helper.assertTrue(w.geefBaasXp(p, false) == 0, "the xp pause of the same boss");
        helper.assertTrue(w.baasZone() == 9, "zone 9");
        w.discard();
        helper.succeed();
    }

    /** Prints max Vads and the estimated solo length (for NOTITIES; a sane range is checked). */
    @GuhTest(template = "empty", batch = B + "_duur", timeoutTicks = 60)
    public static void duur(GameTestHelper helper) {
        GroteBozeWolf b = Z9BazenRegistry.WOLF.get().create(helper.getLevel(), EntitySpawnReason.COMMAND);
        b.stelIn(Z9BazenRegistry.LV_WOLF, null, false, Set.of());
        double v = b.maxVads();
        com.mojang.logging.LogUtils.getLogger().info(String.format(java.util.Locale.ROOT, "Z9-WOLF lv %d: %.0f Vads, T (3900 dps) %.0f s, M (1570 dps) %.0f s, enrage %d s",
                Z9BazenRegistry.LV_WOLF, v, v / 3900, v / 1570, b.enrageTijd() / 20));
        helper.assertTrue(v / 1570 < b.enrageTijd() / 20.0, "a weak solo player is done before the enrage (" + v / 1570 + " s)");
        helper.assertTrue(v / 3900 > 40, "not over in seconds");
        b.discard();
        helper.succeed();
    }
}
