package nl.juiced.guhs.feature.vadsrijk.rijdier;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.economie.EcoSpul;
import nl.juiced.guhs.feature.vadsrijk.economie.RijdierEntity;
import nl.juiced.guhs.feature.vadsrijk.economie.RijdierSoort;
import nl.juiced.guhs.feature.vadsrijk.economie.Rijdieren;
import nl.juiced.guhs.feature.vadsrijk.huisdieren.Huisdieren;
import nl.juiced.guhs.feature.vadsrijk.indeling.Barrieres;
import nl.juiced.guhs.feature.vadsrijk.indeling.VastelandVorm;
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;
import nl.juiced.guhs.feature.vadsrijk.npc.QuestMotor;
import nl.juiced.guhs.feature.vadsrijk.npc.Questlog;
import nl.juiced.guhs.gametest.GuhMockPlayer;
import nl.juiced.guhs.gametest.GuhTest;

/**
 * Vahoegje groeit (2026-11-28). Run: {@code runGameTestServer -Pgt=VahoegjeGroeiGameTests}.
 * <ul>
 *   <li>stadia: zone 5 = MIDDEL, +1 per distinct first raid clear (Zijdeland, Wijstoren), the Keizer = the last stage; scale and
 *       Drakenwarmte grow every stage;</li>
 *   <li>inhalen: a character that cleared before the update has the stage at login (one quiet line, no moment);</li>
 *   <li>moment: a new stage waits {@link VahoegjeGroei#WACHT} ticks (after the chest) and then shows once;</li>
 *   <li>keizer: the action {@code vahoegje:keizer} = the final stage + the flying mount; flying hovers in the air and the
 *       barrier areas stay forbidden.</li>
 * </ul>
 */
public class VahoegjeGroeiGameTests {
    private static final String BATCH = "vadsrijk_vahoegje";

    @GuhTest(template = "empty", batch = BATCH + "_stadia")
    public static void stadia(GameTestHelper helper) {
        ServerPlayer p = GuhMockPlayer.of(helper);
        helper.assertTrue(Vahoegje.stadium(p) == Vahoegje.KLEIN, "fresh: klein");
        Questlog.zetVlag(p, Vahoegje.VLAG_ZONE5, true);
        helper.assertTrue(Vahoegje.stadium(p) == Vahoegje.MIDDEL, "after zone 5: middel");
        Spelers.data(p).extra("z6raid").putBoolean("clear", true);
        helper.assertTrue(Vahoegje.stadium(p) == Vahoegje.MIDDEL + 1 && Vahoegje.raids(p) == 1, "Zijdeland raid: +1");
        Spelers.data(p).extra("z7raid").putBoolean("clear", true);
        helper.assertTrue(Vahoegje.stadium(p) == Vahoegje.MIDDEL + 2, "Wijstoren raid: +1 more");
        Spelers.data(p).extra("z7raid").putInt("clears", 9);
        helper.assertTrue(Vahoegje.stadium(p) == Vahoegje.MIDDEL + 2, "more clears of the same raid: no extra stage");
        helper.assertTrue(Vahoegje.RAIDS.size() >= 2 && Vahoegje.maxVoorKeizer() == Vahoegje.MIDDEL + Vahoegje.GEPLANDE_RAIDS
                && Vahoegje.keizerStadium() == Vahoegje.maxVoorKeizer() + 1, "stage count: 2 raids now, 4 planned, then the Keizer");
        for (int s = 1; s <= Vahoegje.keizerStadium(); s++) {
            helper.assertTrue(Vahoegje.schaal(s) > Vahoegje.schaal(s - 1), "bigger every stage (" + s + ")");
            helper.assertTrue(Vahoegje.groei(s) >= Vahoegje.groei(s - 1) && Vahoegje.groei(s) <= 1.6, "warmth grows, modestly (" + s + ")");
        }
        helper.assertTrue(Vahoegje.schaal(Vahoegje.keizerStadium() - 1) < 3f, "still a pet before the Keizer");
        Vahoegje.zetDev(p, 0);
        helper.assertTrue(Vahoegje.stadium(p) == 0, "dev override");
        Vahoegje.zetDev(p, -1);
        helper.succeed();
    }

    @GuhTest(template = "empty", batch = BATCH + "_inhalen", timeoutTicks = 400)
    public static void inhalenEnMoment(GameTestHelper helper) {
        ServerPlayer p = GuhMockPlayer.of(helper);
        Huisdieren.geef(p, Vahoegje.ID);
        Questlog.zetVlag(p, Vahoegje.VLAG_ZONE5, true);
        VahoegjeGroei.data(p).putInt("vahoegje_gezien", Vahoegje.MIDDEL);
        Spelers.data(p).extra("z6raid").putBoolean("clear", true);
        int voor = VahoegjeGroei.momenten;
        VahoegjeGroei.inhalen(p);
        helper.assertTrue(VahoegjeGroei.gezien(p) == Vahoegje.MIDDEL + 1 && VahoegjeGroei.momenten == voor, "login: caught up quietly, no moment");
        // a fresh clear while playing: the moment waits for the chest, then comes once
        Spelers.data(p).extra("z7raid").putBoolean("clear", true);
        long nu = helper.getLevel().getGameTime();
        VahoegjeGroei.tick(p, nu);
        helper.assertTrue(VahoegjeGroei.momenten == voor && VahoegjeGroei.gezien(p) == Vahoegje.MIDDEL + 1, "not at once (the chest first)");
        VahoegjeGroei.tick(p, nu + VahoegjeGroei.WACHT - 1);
        helper.assertTrue(VahoegjeGroei.momenten == voor, "still waiting");
        VahoegjeGroei.tick(p, nu + VahoegjeGroei.WACHT);
        helper.assertTrue(VahoegjeGroei.momenten == voor + 1 && VahoegjeGroei.gezien(p) == Vahoegje.MIDDEL + 2, "the moment, once");
        VahoegjeGroei.tick(p, nu + VahoegjeGroei.WACHT + 40);
        helper.assertTrue(VahoegjeGroei.momenten == voor + 1, "not twice");
        helper.succeed();
    }

    @GuhTest(template = "empty", batch = BATCH + "_keizer", timeoutTicks = 200)
    public static void keizerRijdtEnVliegt(GameTestHelper helper) {
        ServerPlayer p = GuhMockPlayer.of(helper);
        helper.assertTrue(!Rijdieren.heeft(p, RijdierSoort.VAHOEGJE) && !Vahoegje.keizer(p), "not before the Keizer");
        var actie = QuestMotor.ACTIES.get(VahoegjeGroei.ACTIE);
        helper.assertTrue(actie != null, "quest action vahoegje registered");
        actie.accept(p, "keizer");
        helper.assertTrue(Vahoegje.keizer(p) && Questlog.vlag(p, Vahoegje.VLAG_KEIZER) && Vahoegje.stadium(p) == Vahoegje.keizerStadium(),
                "the Keizer hook: final stage");
        helper.assertTrue(Rijdieren.heeft(p, RijdierSoort.VAHOEGJE) && RijdierSoort.VAHOEGJE.vliegt() && EcoSpul.type(RijdierSoort.VAHOEGJE) != null,
                "the flying mount is yours");
        helper.assertTrue(!Barrieres.vrij(VastelandVorm.KEIZER_X, 200, VastelandVorm.KEIZER_Z), "the Keizerzone stays forbidden, also high up");
        helper.assertTrue(!Barrieres.vrij(VastelandVorm.RING_X + VastelandVorm.RING_RI + 110, 250, VastelandVorm.RING_Z), "no flying over the paradise ring");
        BlockPos c = helper.absolutePos(new BlockPos(1, 12, 1));
        RijdierEntity e = EcoSpul.type(RijdierSoort.VAHOEGJE).create(helper.getLevel(), EntitySpawnReason.COMMAND);
        e.snapTo(c.getX() + 0.5, c.getY(), c.getZ() + 0.5, 0, 0);
        helper.getLevel().addFreshEntity(e);
        e.setDeltaMovement(0, -0.5, 0);
        e.vlieg(p, Vec3.ZERO);
        helper.assertTrue(e.isNoGravity() && e.getDeltaMovement().y >= -0.05 && e.getDeltaMovement().y <= 0, "in the air without input: it hovers, "
                + e.getDeltaMovement().y);
        e.discard();
        helper.succeed();
    }
}
