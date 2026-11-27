package nl.juiced.guhs.feature.vadsrijk.piepcape;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import nl.juiced.guhs.entity.GuhEntity;
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.Rollen;
import nl.juiced.guhs.feature.vadsrijk.kleding.Cosmetica;
import nl.juiced.guhs.feature.vadsrijk.kleding.KledingData;
import nl.juiced.guhs.feature.vadsrijk.kleding.Kledingkast;
import nl.juiced.guhs.feature.vadsrijk.zone3.bazen.Z3BazenApi;
import nl.juiced.guhs.gametest.GuhMockPlayer;
import nl.juiced.guhs.gametest.GuhTest;
import nl.juiced.guhs.registry.ModEntities;

/**
 * The Piepcape: beating Graaf Piepvel gives it (once), wearing it makes a wild guh go after you and a tame guh answer only
 * "BOOS! PIEPPIEP!", and taking it off calms them down. Run: {@code runGameTestServer -Pgt=PiepcapeGameTests}.
 */
public class PiepcapeGameTests {
    private static final String BATCH = "vr_piepcape";

    private static ServerPlayer speler(GameTestHelper helper) {
        ServerPlayer p = GuhMockPlayer.of(helper);
        KledingData.wis(p);
        Spelers.data(p).extra(Piepcape.DATA).remove(Piepcape.GEKREGEN);
        return p;
    }

    private static int stukken(ServerPlayer p) {
        int n = 0;
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            ItemStack s = p.getInventory().getItem(i);
            if (Piepcape.isPiepcape(s)) {
                n += s.getCount();
            }
        }
        return n;
    }

    @GuhTest(template = "empty", batch = BATCH)
    public static void piepvelGeeftDeCapeEenmaal(GameTestHelper helper) {
        ServerPlayer p = speler(helper);
        // beating Graaf Piepvel (the z3-bazen moment): the look for the account
        Z3BazenApi.moment(p, "baas:piepvel");
        helper.assertTrue(Kledingkast.heeft(p, Piepcape.KAAP.id()), "beating Piepvel unlocks the Piepcape look");
        // the piece only in the Vadsrijk (this is the overworld), and only once per character
        helper.assertTrue(stukken(p) == 0, "no Vadsrijk piece handed out at home");
        helper.assertTrue(Piepcape.geefItem(p, true), "the first time in the Vadsrijk: the piece");
        helper.assertTrue(!Piepcape.geefItem(p, true), "never a second one");
        Z3BazenApi.moment(p, "baas:piepvel");
        helper.assertTrue(stukken(p) == 1, "exactly one Piepcape, got " + stukken(p));
        // a joke: no stats, also not with stars
        ItemStack s = Piepcape.maakItem();
        helper.assertTrue(Rollen.stats(Rollen.van(s)).alles().values().stream().allMatch(v -> v == 0), "the Piepcape gives no stats");
        helper.assertTrue(Rollen.stats(Rollen.van(s).metSterren(5)).alles().values().stream().allMatch(v -> v == 0), "not even with stars");
        // catch-up: somebody who beat him before the cape existed gets the look at login
        ServerPlayer oud = speler(helper);
        Spelers.data(oud).extra("z3bazen").putBoolean("eerste_piepvel", true);
        Piepcape.inhalen(oud);
        helper.assertTrue(Kledingkast.heeft(oud, Piepcape.KAAP.id()), "catch-up: the look for an old Piepvel winner");
        Spelers.data(oud).extra("z3bazen").remove("eerste_piepvel");
        helper.succeed();
    }

    @GuhTest(template = "empty", batch = BATCH, timeoutTicks = 200)
    public static void boosMetCapeKalmZonder(GameTestHelper helper) {
        PiepBoos.kalmeerAlles();
        ServerPlayer p = speler(helper);
        p.setGameMode(GameType.SURVIVAL);
        BlockPos at = helper.absolutePos(new BlockPos(0, 1, 0));
        p.snapTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
        GuhEntity wild = helper.spawn(ModEntities.GUH.get(), new BlockPos(4, 1, 4));   // (the "empty" room is 5 x 4 x 5)
        GuhEntity tam = helper.spawn(ModEntities.GUH.get(), new BlockPos(0, 1, 4));
        tam.tame(p);
        MinecraftServer s = helper.getLevel().getServer();
        // without the cape: nothing
        PiepBoos.scan(s, s.getTickCount());
        helper.assertTrue(!PiepBoos.boosOp(wild, p) && !PiepBoos.blokkeer(tam, p), "no cape: no anger");
        // the cape on (as the Garderobe look, here at home)
        Kledingkast.ontgrendel(p, Piepcape.KAAP.id(), false);
        helper.assertTrue(Kledingkast.kies(p, Cosmetica.Soort.KAAP, Piepcape.KAAP.id()), "the Piepcape look goes on");
        helper.assertTrue(Piepcape.draagt(p), "worn");
        PiepBoos.scan(s, s.getTickCount());
        helper.assertTrue(PiepBoos.boosOp(wild, p), "the wild guh is angry at the wearer (sees him: " + wild.hasLineOfSight(p) + ", piepdier: "
                + PiepBoos.isPiepdier(wild) + ", " + wild.distanceTo(p) + " blocks)");
        helper.assertTrue(PiepBoos.boosOp(tam, p), "the tame guh too");
        helper.assertTrue(PiepBoos.blokkeer(tam, p) && PiepBoos.zegBoos(tam, p), "a click on the tame guh only gets the BOOS line");
        helper.runAfterDelay(30, () -> {
            boolean jaagt = false;
            for (WrappedGoal w : wild.goalSelector.getAvailableGoals()) {
                jaagt |= w.isRunning() && w.getGoal() instanceof PiepBoos.Kopstoot k && k.doel() == p;
            }
            helper.assertTrue(jaagt, "the wild guh goes after the wearer");
            boolean kijkt = false;
            for (WrappedGoal w : tam.goalSelector.getAvailableGoals()) {
                kijkt |= w.isRunning() && w.getGoal() instanceof PiepBoos.Kijk;
            }
            helper.assertTrue(kijkt, "the tame guh glares (and does not chase)");
            // the cape off: after the forget time everybody is calm, clicks work normally again
            Kledingkast.kies(p, Cosmetica.Soort.KAAP, "");
            helper.assertTrue(!Piepcape.draagt(p), "taken off");
            PiepBoos.scan(s, s.getTickCount() + PiepBoos.VERGEET + 1);
            helper.assertTrue(!PiepBoos.boosOp(wild, p) && !PiepBoos.boosOp(tam, p), "calm again without the cape");
            helper.assertTrue(!PiepBoos.blokkeer(tam, p), "the tame guh can be clicked normally again");
            helper.succeed();
        });
    }
}
