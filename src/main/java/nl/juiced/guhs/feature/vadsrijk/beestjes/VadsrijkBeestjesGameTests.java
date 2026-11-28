package nl.juiced.guhs.feature.vadsrijk.beestjes;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.huisdieren.AltijdBonus;
import nl.juiced.guhs.feature.vadsrijk.huisdieren.Huisdier;
import nl.juiced.guhs.feature.vadsrijk.huisdieren.Huisdieren;
import nl.juiced.guhs.feature.vadsrijk.kern.Stat;
import nl.juiced.guhs.gametest.GuhTest;

/**
 * Ronde 19: the no-man's-land animals (where they may live, every kind finds its habitat in a little pond + meadow, they move, they
 * go again) and every pet's always-on bonus (one row per registered pet, the kinds do what they say). Run:
 * {@code runGameTestServer -Pgt=VadsrijkBeestjesGameTests}.
 */
public class VadsrijkBeestjesGameTests {
    private static final String BATCH = "vadsrijk_beestjes";

    /** Only the mainland outside the zone boxes counts as no-man's-land. */
    @GuhTest(template = "empty", batch = BATCH + "_waar", timeoutTicks = 20)
    public static void waarNiemandsland(GameTestHelper helper) {
        helper.assertTrue(NlBeestjes.niemandsland(3760, 66, -1505), "the flower meadow between zone 6 and 7");
        helper.assertTrue(NlBeestjes.niemandsland(4000, 64, -1428), "the fishing jetty at De Vadsstroom");
        helper.assertFalse(NlBeestjes.niemandsland(3840, 64, -1920), "not in Vadswatt (zone 7)");
        helper.assertFalse(NlBeestjes.niemandsland(3800, 64, -800), "not in Het Zijdeland (zone 6)");
        helper.assertFalse(NlBeestjes.niemandsland(0, 64, 0), "not in zone 1");
        helper.assertFalse(NlBeestjes.niemandsland(6250, 64, -3150), "not in the Keizerrijk");
        helper.assertTrue(NlPlekken.ALLE.size() >= 8, "the fixed spots");
        helper.succeed();
    }

    /**
     * A pond with a grassy bank: every kind finds a home, and all are gone after alleWeg. (Integration run: neighbouring tests stand
     * close by, so the whole pond fits in a small footprint round the test origin, with air cleared above it.)
     */
    @GuhTest(template = "empty", batch = BATCH + "_vijver", timeoutTicks = 120)
    public static void vijver(GameTestHelper helper) {
        ServerLevel sl = helper.getLevel();
        NlBeestjes.alleWeg();
        BlockPos c = helper.absolutePos(new BlockPos(1, 1, 1));
        for (int x = -6; x <= 6; x++) {
            for (int z = -6; z <= 6; z++) {
                boolean vijver = Math.abs(x) <= 2 && Math.abs(z) <= 2;
                sl.setBlock(c.offset(x, -2, z), Blocks.DIRT.defaultBlockState(), 2);
                sl.setBlock(c.offset(x, -1, z), vijver ? Blocks.WATER.defaultBlockState() : Blocks.DIRT.defaultBlockState(), 2);
                sl.setBlock(c.offset(x, 0, z), vijver ? Blocks.WATER.defaultBlockState() : Blocks.GRASS_BLOCK.defaultBlockState(), 2);
                for (int y = 1; y <= 6; y++) {
                    sl.setBlock(c.offset(x, y, z), Blocks.AIR.defaultBlockState(), 2);
                }
            }
        }
        Vec3 water = Vec3.atBottomCenterOf(c), wei = Vec3.atBottomCenterOf(c.offset(4, 0, 4)), oever = Vec3.atBottomCenterOf(c.offset(3, 0, 0));
        helper.assertTrue(NlBeestjes.oever(sl, c.getX() + 3, c.getZ()) && !Double.isNaN(NlBeestjes.land(sl, c.getX() + 3, c.getZ())), "the bank is land next to water");
        int n = 0;
        for (NlBeestjes.Soort s : NlBeestjes.Soort.values()) {
            Vec3 bij = s.water ? water : s == NlBeestjes.Soort.KIKKERS ? oever : wei;
            NlBeestjes.Groep g = NlBeestjes.maak(sl, s, bij, null, sl.getRandom(), 2);
            helper.assertTrue(g != null && g.aantal() >= 1, s + ": a group with animals");
            n += g.aantal();
        }
        int totaal = n;
        helper.runAfterDelay(20, () -> {
            for (NlBeestjes.Groep g : NlBeestjes.groepen()) {
                for (NlBeestjes.Lid l : g.leden) {
                    helper.assertTrue(!l.b.isRemoved() && l.b.position().distanceTo(g.thuis()) < 24, g.soort + ": still near home");
                }
            }
            helper.assertTrue(NlBeestjes.groepen().size() == NlBeestjes.Soort.values().length && totaal >= 16, "every kind there (" + totaal + " animals)");
            NlBeestjes.alleWeg();
            helper.assertTrue(NlBeestjes.groepen().isEmpty(), "all gone again");
            helper.succeed();
        });
    }

    /** Every pet has its own small always-on bonus, and the kinds give what the table says. */
    @GuhTest(template = "empty", batch = BATCH + "_huisdieren", timeoutTicks = 20)
    public static void altijdBonus(GameTestHelper helper) {
        int n = 0;
        for (Huisdier h : Huisdieren.alle()) {
            helper.assertTrue(AltijdBonus.van(h.id()) != null, "pet " + h.id() + " has an always-on bonus");
            n++;
        }
        helper.assertTrue(n >= 36, "all pets of zones 1-7: " + n);
        helper.assertTrue(AltijdBonus.stats(AltijdBonus.van("klodderreus")).get(Stat.VADS) == 40, "klodderreus: Vads +40");
        helper.assertTrue(AltijdBonus.valFactor(AltijdBonus.van("dakduif")) == 0.75, "dakduif: 25 % less fall damage");
        helper.assertTrue(AltijdBonus.valFactor(AltijdBonus.van("klodderreus")) == 1, "a stat pet: no fall change");
        helper.assertTrue(AltijdBonus.van("kanaaleend").soort() == AltijdBonus.Soort.ZWEM, "kanaaleend swims");
        helper.assertTrue(AltijdBonus.van("roetkatje").soort() == AltijdBonus.Soort.DROP && AltijdBonus.van("roetkatje").waarde() <= 0.03, "roetkatje: small drop chance");
        helper.assertTrue(AltijdBonus.van("koperen_uiltje").soort() == AltijdBonus.Soort.NACHT, "koperen uiltje: night vision underground");
        for (AltijdBonus.Bonus b : AltijdBonus.TABEL.values()) {
            helper.assertTrue(b.soort() != AltijdBonus.Soort.STAT || b.waarde() <= 50, "small: " + b);
            helper.assertTrue(b.soort() == AltijdBonus.Soort.STAT || b.soort() == AltijdBonus.Soort.NACHT || b.waarde() <= 0.25, "small: " + b);
        }
        helper.succeed();
    }
}
