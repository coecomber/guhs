package nl.juiced.guhs.feature.vadsrijk.zone8.bazen;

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
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.bazenboek.Bazenboek;
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;
import nl.juiced.guhs.feature.vadsrijk.kern.baas.Arena;
import nl.juiced.guhs.feature.vadsrijk.kern.baas.Arenas;
import nl.juiced.guhs.feature.vadsrijk.kern.baas.VadsrijkBaas;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.BasisTypes;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.LootTabel;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.Rollen;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.Uitrusting;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.ZonePools;
import nl.juiced.guhs.feature.vadsrijk.zone3.bazen.Z3Doel;
import nl.juiced.guhs.feature.vadsrijk.zone8.Z8Ids;
import nl.juiced.guhs.feature.vadsrijk.zone8.kerker.Z8KerkerRegistry;
import nl.juiced.guhs.gametest.GuhMockPlayer;
import nl.juiced.guhs.gametest.GuhTest;

/**
 * Zone 8, the field bosses (batch z8_bazen): the data (arenas, book rows, texts, melds, loot), De Roestige Reus (hits do nothing to the
 * statue, sitting on his toe wakes him, the joints per phase, the self-help after missed chances, sitting afterwards, his knee), Gloei
 * (counting = untouchable, a sheep follows and gets home, the sheep that sleeps over per player, kept after a relog), wipe = a fresh
 * boss, the xp pause, the loot, and the fight lengths (printed).
 */
public class Z8BazenGameTests {
    private static final String B = "z8_bazen";

    static ServerPlayer speler(GameTestHelper helper, Vec3 waar, boolean creatief) {
        ServerPlayer p = GuhMockPlayer.of(helper);
        p.setGameMode(creatief ? GameType.CREATIVE : GameType.SURVIVAL);
        p.snapTo(waar.x, waar.y, waar.z);
        Spelers.data(p).vads = Spelers.maxVads(p);
        return p;
    }

    static void vloer(GameTestHelper helper, int r) {
        ServerLevel sl = helper.getLevel();
        BlockPos m = helper.absolutePos(new BlockPos(1, 1, 1));
        for (int x = -r; x <= r; x++) {
            for (int z = -r; z <= r; z++) {
                sl.setBlock(m.offset(x, 0, z), Blocks.STONE_BRICKS.defaultBlockState(), 2);
                for (int y = 1; y < 6; y++) {
                    if (!sl.getBlockState(m.offset(x, y, z)).isAir()) {
                        sl.setBlock(m.offset(x, y, z), Blocks.AIR.defaultBlockState(), 2);
                    }
                }
            }
        }
    }

    static Vec3 midden(GameTestHelper helper) {
        return Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(1, 2, 1)));
    }

    public static <T extends Z8Baas> T zet(ServerLevel sl, EntityType<T> type, Vec3 c, int lv, ServerPlayer p) {
        T b = type.create(sl, EntitySpawnReason.COMMAND);
        b.snapTo(c.x, c.y, c.z, 0, 0);
        b.stelIn(lv, null, false, Set.of());
        b.zetThuis(c);
        b.testFilter = q -> q == p;
        sl.addFreshEntity(b);
        return b;
    }

    @GuhTest(template = "empty", batch = B, timeoutTicks = 60)
    public static void gegevens(GameTestHelper helper) {
        Language t = Language.getInstance();
        List<String> fout = new ArrayList<>();
        for (String a : List.of(Z8BazenRegistry.ARENA_REUS, Z8BazenRegistry.ARENA_DRAAK, Z8KerkerRegistry.ARENA_DEURWACHTERS, Z8KerkerRegistry.ARENA_KRUIMELS,
                Z8KerkerRegistry.ARENA_HARNAS)) {
            Arena ar = Arenas.van(a);
            if (ar == null || !t.has(ar.titelKey()) || ar.binnen(ar.deur().getX() + 0.5, ar.deur().getY(), ar.deur().getZ() + 0.5)) {
                fout.add("arena " + a + " (known, named, the wake-up spot outside it)");
            }
        }
        for (String a : Arenas.ids()) {
            for (String b : List.of(Z8BazenRegistry.ARENA_REUS, Z8BazenRegistry.ARENA_DRAAK, Z8KerkerRegistry.ARENA_DEURWACHTERS, Z8KerkerRegistry.ARENA_KRUIMELS,
                    Z8KerkerRegistry.ARENA_HARNAS)) {
                if (!a.equals(b) && Arenas.van(a).overlapt(Arenas.van(b))) {
                    fout.add(a + " overlaps " + b);
                }
            }
        }
        for (String id : List.of("z8_reus", "z8_draak", "z8kerker_deurwachters", "z8kerker_kruimels", "z8kerker_harnas")) {
            if (Bazenboek.alle().stream().noneMatch(b -> b.id.equals(id))) {
                fout.add("boss book row " + id);
            }
        }
        for (String m : List.of("reus", "draak", "kerker_klaar")) {
            if (!Z8Ids.MELDINGEN.contains(m)) {
                fout.add("meld " + m);
            }
        }
        for (Z8BazenLoot.Benoemd b : Z8BazenLoot.BENOEMD) {
            if (BasisTypes.van(b.type()) == null || !ZonePools.benoemd(b.type()) || !t.has("vadsrijk.loot." + b.type()) || !t.has("vadsrijk.bazen.effect." + b.type())
                    || !t.has("item.guhs." + b.item().getId().getPath())) {
                fout.add("named " + b.type());
            }
        }
        for (String b : List.of("reus", "draak")) {
            for (String k : List.of("baas." + b, "baas." + b + ".onder", "tip.baas_" + b, "tip.baas_" + b + ".titel")) {
                if (!t.has("vadsrijk.z8bazen." + k)) {
                    fout.add("text z8bazen." + k);
                }
            }
        }
        for (int i = 1; i <= NachtSchaap.ROOSTER; i++) {
            if (!t.has("vadsrijk.z8bazen.nacht.naam." + i)) {
                fout.add("sheep name " + i);
            }
        }
        helper.assertTrue(fout.isEmpty(), fout.toString());
        helper.succeed();
    }

    /** Statue: hits do nothing, walking in starts nothing, sitting on the toe for two seconds wakes him. Each phase: its joints. */
    @GuhTest(template = "empty", batch = B + "_reus", timeoutTicks = 500)
    public static void roestigeReus(GameTestHelper helper) {
        ServerLevel sl = helper.getLevel();
        vloer(helper, 12);
        Vec3 c = midden(helper);
        ServerPlayer p = speler(helper, c.add(0, 0, 4), true);
        RoestigeReus r = zet(sl, Z8BazenRegistry.REUS.get(), c, 78, p);
        helper.runAfterDelay(10, () -> {
            helper.assertTrue(!r.wakker() && r.houding() == RoestigeReus.SLAAPT && !r.magIntro(p), "a statue: nobody is pulled into a fight");
            double voor = r.vads();
            r.krijgSchade(5000, p);
            helper.assertTrue(r.vads() == voor, "hitting the statue does nothing");
            r.mobInteract(p, InteractionHand.MAIN_HAND);
            helper.assertTrue(p.getVehicle() instanceof Z8Zit, "a right-click = sitting on his toe");
        });
        helper.runAfterDelay(60, () -> {
            helper.assertTrue(r.wakker() && r.houding() == RoestigeReus.STAAT && !p.isPassenger(), "two seconds on the toe wake him: " + r.wakker());
            List<Z3Doel> kan = r.doelen(Z8BazenRegistry.OLIEKAN.get()), punt = r.doelen(Z8BazenRegistry.SMEERPUNT.get());
            helper.assertTrue(kan.size() == 4 && punt.size() == 2, "four oil cans, two knees: " + kan.size() + "/" + punt.size());
            r.krijgSchade(r.maxVads(), p);
            helper.assertTrue(r.fase() == 1 && r.vads() > r.maxVads() * 0.66, "the phase waits for the knees");
            r.doelGebruikt(punt.get(0), p);
            helper.assertTrue(r.gesmeerd == 0, "no oil, no grease");
            r.doelGebruikt(kan.get(0), p);
            helper.assertTrue(r.heeftOlie(p) && r.doelen(Z8BazenRegistry.OLIEKAN.get()).size() == 3, "took a can");
            r.doelGebruikt(punt.get(0), p);
            helper.assertTrue(r.gesmeerd == 1 && !r.heeftOlie(p), "one knee greased");
            punt.get(1).krijgSchade(1e9, p);
            helper.assertTrue(r.gesmeerd == 2 && r.gesmeerdFase(), "the other one hit loose");
            r.krijgSchade(r.maxVads() * 0.05, p);
            helper.assertTrue(r.fase() == 2 && !r.gesmeerdFase(), "phase 2: the shoulders");
            r.zetPunten(sl);
            helper.assertTrue(r.doelen(Z8BazenRegistry.SMEERPUNT.get()).isEmpty(), "the shoulders are out of reach while he stands");
            r.buig(sl, p);
            r.beurt(sl, p);
            r.stamp(sl, true);
            r.veeg(sl, p);
        });
        helper.runAfterDelay(125, () -> {
            helper.assertTrue(r.houding() == RoestigeReus.BUIGT && r.doelen(Z8BazenRegistry.SMEERPUNT.get()).size() == 2, "bowed: both shoulders in reach: " + r.houding());
            for (Z3Doel d : r.doelen(Z8BazenRegistry.SMEERPUNT.get())) {
                helper.assertTrue(d.getY() - r.getY() < 3.2, "low enough to click: " + (d.getY() - r.getY()));
            }
            r.smeer(sl, 2);
            r.smeer(sl, 3);
            r.krijgSchade(r.vads() - r.maxVads() * 0.32, p);
            helper.assertTrue(r.fase() == 3, "phase 3: " + r.fase());
        });
        helper.runAfterDelay(290, () -> {
            helper.assertTrue(r.houding() == RoestigeReus.STAAT, "stands again: " + r.houding());
            r.val(sl, p);
        });
        helper.runAfterDelay(355, () -> {
            helper.assertTrue(r.houding() == RoestigeReus.LIGT && r.doelen(Z8BazenRegistry.SMEERPUNT.get()).size() == 2, "he lies: the neck in reach: " + r.houding() + " "
                    + r.doelen(Z8BazenRegistry.SMEERPUNT.get()).size());
            r.krijgSchade(r.maxVads(), p);
            helper.assertTrue(!r.geplofd(), "not before the neck is greased");
            for (int i : r.punten()) {
                r.smeer(sl, i);
            }
            r.krijgSchade(r.maxVads(), p);
            helper.assertTrue(r.geplofd() && r.houding() == RoestigeReus.ZIT && r.doelen.isEmpty(), "cheered up: he sits, everything tidied");
        });
        helper.runAfterDelay(440, () -> {
            helper.assertTrue(!r.isRemoved() && r.isPickable() && r.position().distanceTo(c) < 8, "he stays sitting");
            p.snapTo(r.getX(), r.getY(), r.getZ() + 4);
            p.stopRiding();
            r.mobInteract(p, InteractionHand.MAIN_HAND);
            helper.assertTrue(p.getVehicle() instanceof Z8Zit, "you may sit on his knee");
            p.stopRiding();
            r.discard();
            helper.succeed();
        });
    }

    /** Nobody gets stuck: after a few missed chances the joints give way; a phase can always pass. */
    @GuhTest(template = "empty", batch = B + "_reus_vast", timeoutTicks = 300)
    public static void reusNooitVast(GameTestHelper helper) {
        ServerLevel sl = helper.getLevel();
        vloer(helper, 12);
        Vec3 c = midden(helper);
        ServerPlayer p = speler(helper, c.add(0, 0, 5), true);
        RoestigeReus r = zet(sl, Z8BazenRegistry.REUS.get(), c, 78, p);
        r.maakWakker(p);
        for (int i : r.punten()) {
            r.smeer(sl, i);
        }
        r.krijgSchade(r.maxVads() * 0.26, p);
        helper.assertTrue(r.fase() == 2, "phase 2");
        r.testKansen(RoestigeReus.KANSEN - 1);
        r.buig(sl, p);
        helper.runAfterDelay(280, () -> {
            helper.assertTrue(r.gesmeerdFase(), "the last missed chance: the shoulders come loose by themselves");
            r.discard();
            helper.succeed();
        });
    }

    /** Gloei: counting = untouchable; a sheep follows who clicks it (one each) and counts at the gate; all back = he can be hit again. */
    @GuhTest(template = "empty", batch = B + "_draak", timeoutTicks = 400)
    public static void draakMetHeimwee(GameTestHelper helper) {
        ServerLevel sl = helper.getLevel();
        vloer(helper, 16);
        Vec3 c = midden(helper);
        ServerPlayer p = speler(helper, c.add(0, 0, 5), true);
        Spelers.data(p).extra(NachtSchaap.DATA).remove(NachtSchaap.VLAG);
        DraakHeimwee d = zet(sl, Z8BazenRegistry.DRAAK.get(), c, 77, p);
        helper.runAfterDelay(10, () -> {
            d.krijgSchade(d.maxVads() * 0.26, p);
            helper.assertTrue(d.fase() == 2 && d.telt() && d.doelen(Z8BazenRegistry.SCHAAP.get()).size() == 1, "he counts one sheep");
            double voor = d.vads();
            d.krijgSchade(5000, p);
            helper.assertTrue(d.vads() == voor, "untouchable while he counts");
            Z3Doel s = d.doelen(Z8BazenRegistry.SCHAAP.get()).get(0);
            d.doelGebruikt(s, p);
            p.snapTo(d.hek(sl).x, d.hek(sl).y, d.hek(sl).z);
        });
        helper.runAfterDelay(170, () -> {
            helper.assertTrue(d.terug == 1 && !d.telt(), "the sheep walked along and is home: " + d.terug + " " + d.telt());
            d.krijgSchade(d.maxVads() * 0.26, p);
            helper.assertTrue(d.fase() == 3 && d.doelen(Z8BazenRegistry.SCHAAP.get()).size() == 2, "then two");
            List<Z3Doel> l = d.doelen(Z8BazenRegistry.SCHAAP.get());
            d.doelGebruikt(l.get(0), p);
            d.doelGebruikt(l.get(1), p);
            for (Z3Doel s : l) {
                d.schaapThuis(sl, s);
            }
        });
        helper.runAfterDelay(180, () -> {
            helper.assertTrue(!d.telt() && d.terug == 3, "all back: " + d.terug);
            d.zucht(sl, p);
            d.staart(sl);
            d.knuffel(sl, p);
            d.krijgSchade(d.maxVads() * 0.26, p);
            helper.assertTrue(d.fase() == 4 && d.doelen(Z8BazenRegistry.SCHAAP.get()).size() == 2, "the last two");
            for (Z3Doel s : d.doelen(Z8BazenRegistry.SCHAAP.get())) {
                d.schaapThuis(sl, s);
            }
        });
        helper.runAfterDelay(190, () -> {
            helper.assertTrue(d.terug == DraakHeimwee.SCHAPEN, "five sheep in all");
            d.lied(sl);
            helper.assertTrue(!NachtSchaap.ziet(p), "not yet");
            d.krijgSchade(d.maxVads(), p);
            helper.assertTrue(d.geplofd() && NachtSchaap.ziet(p), "cheered up: from now on a sheep sleeps over for this player");
            d.discard();
            helper.succeed();
        });
    }

    /** Per player and kept: who cheered Gloei up sees the sheep (also after a relog: it is in his data), somebody else does not. */
    @GuhTest(template = "empty", batch = B + "_schaap", timeoutTicks = 60)
    public static void logeerschaap(GameTestHelper helper) {
        ServerLevel sl = helper.getLevel();
        Vec3 c = midden(helper);
        ServerPlayer p = speler(helper, c, false), q = speler(helper, c, false);
        Spelers.data(q).extra(NachtSchaap.DATA).remove(NachtSchaap.VLAG);
        NachtSchaap.onthoud(p);
        BlockPos k = BlockPos.containing(c);
        NachtSchaap.beheer(sl, k, true);
        NachtSchaap.beheer(sl, k, true);
        List<NachtSchaap> l = sl.getEntitiesOfClass(NachtSchaap.class, new net.minecraft.world.phys.AABB(k).inflate(4));
        helper.assertTrue(l.size() == 1, "one sheep: " + l.size());
        helper.assertTrue(l.get(0).broadcastToPlayer(p) && !l.get(0).broadcastToPlayer(q), "only for who cheered him up");
        var opgeslagen = Spelers.data(p).extra(NachtSchaap.DATA).copy();
        helper.assertTrue(opgeslagen.getBooleanOr(NachtSchaap.VLAG, false) && !l.get(0).shouldBeSaved(), "kept in the player's data; the sheep itself is not saved");
        NachtSchaap.beheer(sl, k, false);
        helper.assertTrue(l.get(0).isRemoved(), "by day it is gone");
        int v = NachtSchaap.vannacht(sl);
        helper.assertTrue(v >= 1 && v <= NachtSchaap.ROOSTER, "the roster: " + v);
        helper.succeed();
    }

    /** The loot: first kill = a named Legendary + the trophy (bound), the Reus his oil can; later kills without the sure ones. Xp pause. */
    @GuhTest(template = "empty", batch = B + "_buit", timeoutTicks = 60)
    public static void buitEnXp(GameTestHelper helper) {
        ServerLevel sl = helper.getLevel();
        Vec3 c = midden(helper);
        ServerPlayer p = speler(helper, c, false);
        for (String b : List.of("reus", "draak", "harnas")) {
            LootTabel.Resultaat r = Z8BazenLoot.kist(b, p, 78, true, sl.getRandom());
            boolean legendarisch = false, trofee = false;
            for (var s : r.items()) {
                Uitrusting u = Rollen.van(s);
                legendarisch |= u != null && (u.type().startsWith("z8baas_") || u.type().startsWith("z8kerker_")) && u.gebonden();
                trofee |= s.is(Z8BazenLoot.trofee(b).getItem());
                helper.assertTrue(u == null || u.gebonden(), b + ": gear from a chest is bound");
            }
            helper.assertTrue(legendarisch && trofee && r.munten() > 0, b + ": the first kill's named Legendary + trophy + coins");
            helper.assertTrue(!b.equals("reus") || r.items().stream().anyMatch(s -> s.is(Z8BazenRegistry.OLIEKANNETJE_ITEM.get())), "the Oliekannetje");
        }
        for (String b : List.of("deurwachters", "kruimels")) {
            helper.assertTrue(!Z8BazenLoot.kist(b, p, 79, false, sl.getRandom()).items().isEmpty(), b + ": a piece");
        }
        // xp: a first kill pays, the second within ten minutes does not
        RoestigeReus r = zet(sl, Z8BazenRegistry.REUS.get(), c.add(0, 0, 3), 78, p);
        Spelers.data(p).extra(VadsrijkBaas.XP_WACHT).remove(r.killSleutelVoorBuit());
        helper.assertTrue(r.xp() > 0 && r.baasXp(true) > r.baasXp(false), "first kill more than later ones");
        helper.assertTrue(r.geefBaasXp(p, true) > 0 || Spelers.level(p) >= 1, "pays");
        helper.assertTrue(r.geefBaasXp(p, false) == 0, "the xp pause of the same boss");
        helper.assertTrue(!r.shouldBeSaved() && r.baasZone() == 8, "never saved, zone 8");
        r.discard();
        helper.succeed();
    }

    /** Wipe: an arena that stays empty resets the boss (away, the arena makes a fresh sleeping one). */
    @GuhTest(template = "empty", batch = B + "_wipe", timeoutTicks = 760)
    public static void wipe(GameTestHelper helper) {
        ServerLevel sl = helper.getLevel();
        vloer(helper, 8);
        Vec3 c = midden(helper);
        ServerPlayer p = speler(helper, c.add(0, 0, 4), true);
        RoestigeReus r = zet(sl, Z8BazenRegistry.REUS.get(), c, 78, p);
        r.maakWakker(p);
        r.krijgSchade(1000, p);
        helper.assertTrue(r.vads() < r.maxVads(), "in a fight");
        for (ServerPlayer q : sl.players()) {   // (also the mock players earlier tests left here)
            if (q.position().distanceTo(c) < 64) {
                q.snapTo(c.x + 400, c.y, c.z);
            }
        }
        List<Z3Doel> kan = r.doelen(Z8BazenRegistry.OLIEKAN.get());
        helper.assertTrue(kan.size() == 4, "cans");
        helper.runAfterDelay(720, () -> {
            helper.assertTrue(r.isRemoved() && kan.stream().allMatch(d -> d.isRemoved()), "empty for 30 s: gone, with everything it brought");
            helper.succeed();
        });
    }

    /** Prints max Vads and the estimated solo length of every boss of this slice (for NOTITIES; a sane range is checked). */
    @GuhTest(template = "empty", batch = B + "_duur", timeoutTicks = 60)
    public static void duur(GameTestHelper helper) {
        ServerLevel sl = helper.getLevel();
        StringBuilder s = new StringBuilder("Z8-BAZEN lengths (T = typical kit ~3600 dps at lv 78, M = modest ~1450 dps; pure hitting time):\n");
        for (var e : List.of(Z8BazenRegistry.BAZEN.entrySet(), Z8KerkerRegistry.BAZEN.entrySet())) {
            for (var x : e) {
                int lv = switch (x.getKey()) {
                    case "reus" -> 78;
                    case "draak" -> 77;
                    case "harnas" -> 80;
                    default -> 79;
                };
                Z8Baas b = x.getValue().get().create(sl, EntitySpawnReason.COMMAND);
                b.stelIn(lv, null, false, Set.of());
                double v = b.maxVads();
                s.append(String.format(java.util.Locale.ROOT, "  %s lv %d: %.0f Vads, T %.0f s, M %.0f s, enrage %d s%n", x.getKey(), lv, v, v / 3600, v / 1450, b.enrageTijd() / 20));
                helper.assertTrue(v / 1450 < b.enrageTijd() / 20.0, x.getKey() + ": a weak solo player is done before the enrage (" + v / 1450 + " s)");
                helper.assertTrue(v / 3600 > 40, x.getKey() + ": not over in seconds");
                b.discard();
            }
        }
        com.mojang.logging.LogUtils.getLogger().info(s.toString());
        helper.succeed();
    }
}
