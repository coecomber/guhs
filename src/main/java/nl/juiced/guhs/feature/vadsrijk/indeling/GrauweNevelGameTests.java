package nl.juiced.guhs.feature.vadsrijk.indeling;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.locale.Language;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.vehicle.boat.Boat;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.gametest.GuhMockPlayer;
import nl.juiced.guhs.gametest.GuhTest;

/**
 * Ronde 19: De Grauwe nevel (only zone 6 + zone 7 + the no-man's-land between them + a margin are free on the mainland) and the
 * closed Verborgen Paradijs (the entrances visitable, the insides not). Run: {@code -Pgt=GrauweNevelGameTests}.
 */
public class GrauweNevelGameTests {
    private static final String B = "vadsrijk_nevel";

    private static void herstel() {
        GrauweNevel.aan = true;
        GrauweNevel.paradijsOpen = GrauweNevel.PARADIJS_OPEN;
        GrauweNevel.opsVrij = true;
    }

    /** The outline: what is free, what is nevel, what is the closed paradise; and the nevel never closes a zone-6/7 spot. */
    @GuhTest(template = "empty", batch = B)
    public static void nevelVorm(GameTestHelper helper) {
        try {
            herstel();
            helper.assertTrue(GrauweNevel.PARADIJS_OPEN && GrauweNevel.paradijsOpen, "Het Piep Paradijs is open");
            GrauweNevel.paradijsOpen = false;   // (first its closed state)
            // free: the zones, the no-man's-land spots (BRIEF_RONDE3 targets), the coasts, the road ends, the tunnel mouth
            int[][] vrij = {{3730, -760}, {3840, -1828}, {3700, -1235}, {3880, -1390}, {3905, -1362}, {4000, -1428}, {3760, -1505},
                    {4150, -1300}, {4300, -1455}, {3800, -330}, {4200, -300}, {3420, -2200}, {4400, -702}, {4560, -1890}, {4500, -2460},
                    {4405, -1399}, {4300, -1150}};
            for (int[] v : vrij) {
                helper.assertTrue(Barrieres.vrij(v[0], 70, v[1]), "free at " + v[0] + "," + v[1] + " (diepte " + (int) GrauweNevel.diepte(v[0], v[1]) + ")");
            }
            // every published no-man's-land spot near zone 6/7 (guhs_vw_tools/NIEMANDSLAND.md, land slice) is playable
            int[][] plekken = {{3698, -1236}, {3704, -1231}, {3693, -1231}, {3890, -1361}, {4008, -1434}, {4008, -1428}, {3760, -1505},
                    {3767, -1511}, {4150, -1300}, {4294, -1428}, {4297, -1426}, {4566, -622}, {4568, -622}, {4729, -2020}, {4731, -2020},
                    {4572, -2706}, {4574, -2706}, {4415, -683}, {4597, -1920}, {3862, -1314}, {4322, -725}, {3819, -1400}, {3872, -1374},
                    {4447, -1399}};
            for (int[] v : plekken) {
                helper.assertTrue(Barrieres.vrij(v[0], 70, v[1]), "no-man's-land spot " + v[0] + "," + v[1] + " is playable (diepte "
                        + (int) GrauweNevel.diepte(v[0], v[1]) + ")");
            }
            // nevel: the planned zones and the land east of zone 6 / 7
            int[][] nevel = {{5200, -480}, {5480, -2280}, {5080, -3200}, {5980, -1250}, {4700, -900}, {4800, -2100}, {4700, -2140},
                    {4600, -760}, {4760, -560}, {4916, -2152}, {4696, -2892}};
            for (int[] v : nevel) {
                helper.assertTrue(!Barrieres.vrij(v[0], 70, v[1]) && "nevel".equals(Barrieres.soort(v[0], 70, v[1], false)),
                        "nevel at " + v[0] + "," + v[1] + ": " + Barrieres.soort(v[0], 70, v[1], false));
                helper.assertTrue(Barrieres.vrij(v[0], 70, v[1], false), "only the nevel closes " + v[0] + "," + v[1]);
            }
            helper.assertTrue(!Barrieres.vrij(4700, 200, -900), "the nevel goes all the way up (flying mounts)");
            // the closed paradise: the basin, the west tunnel past its mouth, the far tunnel and the pass
            int[][] dicht = {{4950, -1250}, {4500, -1399}, {4600, -1399}, {4950, -1000}, {5170, -1730}};
            for (int[] v : dicht) {
                helper.assertTrue(!Barrieres.vrij(v[0], 70, v[1]) && GrauweNevel.paradijsDicht(v[0], 70, v[1]), "paradise closed at " + v[0] + "," + v[1]);
            }
            helper.assertTrue("paradijs".equals(Barrieres.soort(4950, 66, -1250, false)) && "paradijs".equals(Barrieres.soort(4550, 66, -1399, false)),
                    "message kind in the basin / the tunnel");
            // the single switch opens it (the west tunnel + basin; the other entrances lie behind the nevel)
            GrauweNevel.paradijsOpen = true;
            helper.assertTrue(Barrieres.vrij(4950, 66, -1250) && Barrieres.vrij(4550, 66, -1399), "paradise open: basin + west tunnel free");
            helper.assertTrue(!Barrieres.vrij(4950, 224, -1774), "the ring's crest stays forbidden");
            GrauweNevel.paradijsOpen = false;
            // the nevel never closes what was free before at a zone-6 / zone-7 spot
            for (Map<String, BlockPos> m : java.util.List.of(nl.juiced.guhs.feature.vadsrijk.zone6.wereld.Z6WereldPlekken.ALLE,
                    nl.juiced.guhs.feature.vadsrijk.zone7.wereld.Z7WereldPlekken.ALLE)) {
                for (Map.Entry<String, BlockPos> e : m.entrySet()) {
                    BlockPos b = e.getValue();
                    helper.assertTrue(!Barrieres.vrij(b.getX(), b.getY(), b.getZ(), false) || Barrieres.vrij(b.getX(), b.getY(), b.getZ()),
                            "the nevel closes spot " + e.getKey() + " " + b.toShortString());
                }
            }
            // the switch off = the old free mainland
            GrauweNevel.aan = false;
            helper.assertTrue(Barrieres.vrij(5200, 70, -480), "nevel off: kieszone A free again");
            GrauweNevel.aan = true;
            Set<String> ids = new HashSet<>();
            for (GrauweNevel.Gebied g : GrauweNevel.SPEELBAAR) {
                helper.assertTrue(ids.add(g.id()), "unique area id " + g.id());
            }
            helper.assertTrue(ids.contains("z6") && ids.contains("z7") && ids.contains("niemandsland_6_7") && ids.contains("gang_tunnel_w"), "areas");
            Language taal = Language.getInstance();
            for (int i = 1; i <= Barrieres.NEVEL_REGELS; i++) {
                helper.assertTrue(taal.has("vadsrijk.indeling.barriere.nevel." + i), "nevel line " + i);
            }
            helper.assertTrue(taal.has("vadsrijk.indeling.barriere.paradijs") && taal.has("vadsrijk.indeling.dev.nevel")
                    && taal.has(Barrieres.sleutel("nevel", 125)), "texts");
        } finally {
            herstel();
        }
        helper.succeed();
    }

    /** The push-back: near the edge pushed back (on foot and in a boat), deep in put on playable ground, exemptions. */
    @GuhTest(template = "empty", batch = B, timeoutTicks = 400)
    public static void nevelDuwt(GameTestHelper helper) {
        ServerPlayer p = GuhMockPlayer.of(helper);
        ServerLevel sl = helper.getLevel();
        try {
            herstel();
            p.setGameMode(GameType.SURVIVAL);
            GrauweNevel.opsVrij = false;   // (whatever the mock's permissions)
            GrauweNevel.paradijsOpen = false;   // (the closed state)
            // 1. near the edge east of the saffraan road end: pushed back west-ish, towards the last free spot
            p.snapTo(4680.5, 70, -588.5);
            helper.assertTrue("nevel".equals(Barrieres.soort(p.getX(), p.getY(), p.getZ(), false)), "in the nevel at the road's end");
            Barrieres.zetLaatstVrij(p, new Vec3(4662.5, 70, -595.5));
            p.setDeltaMovement(0.3, 0.2, 0);
            helper.assertTrue(Barrieres.controleer(sl, p, 8), "caught by the nevel");
            helper.assertTrue(p.getDeltaMovement().x < -0.2 && p.getDeltaMovement().y <= 0, "pushed back west, no climbing: " + p.getDeltaMovement());
            // 2. the same in a boat (the root vehicle is pushed)
            Boat boot = EntityType.OAK_BOAT.create(sl, EntitySpawnReason.COMMAND);
            helper.assertTrue(boot != null, "a boat");
            boot.snapTo(4680.5, 70, -588.5);
            helper.assertTrue(p.startRiding(boot, true, false), "in the boat");
            boot.setDeltaMovement(0.3, 0, 0);
            helper.assertTrue(Barrieres.controleer(sl, p, 12) && boot.getDeltaMovement().x < -0.2, "the boat is pushed back: " + boot.getDeltaMovement());
            // 3. an airship (a TAG_VRIJ vehicle) is never pushed
            boot.addTag(Barrieres.TAG_VRIJ);
            helper.assertTrue(!Barrieres.controleer(sl, p, 16), "airship passengers pass");
            p.stopRiding();
            // 4. deep in (no free spot known): put on playable ground
            Barrieres.zetLaatstVrij(p, null);
            p.snapTo(5200.5, 90, -480.5);
            helper.assertTrue(Barrieres.controleer(sl, p, 20), "deep in the nevel: caught");
            helper.assertTrue(GrauweNevel.diepte(p.getX(), p.getZ()) > 4 && Barrieres.vrij(p.getX(), 70, p.getZ()),
                    "put on playable ground: " + p.position());
            // 5. the closed paradise: pushed back out of the west tunnel
            Barrieres.zetLaatstVrij(p, new Vec3(4452.5, 66, -1398.5));   // (within 24 blocks: a push, not a put-back)
            p.snapTo(4470.5, 66, -1398.5);
            p.setDeltaMovement(0.3, 0, 0);
            if (GrauweNevel.paradijsDicht(p.getX(), p.getY(), p.getZ())) {
                helper.assertTrue(Barrieres.controleer(sl, p, 24) && p.getDeltaMovement().x < -0.2, "pushed back out of the tunnel: " + p.getDeltaMovement());
            }
            p.snapTo(4560.5, 66, -1398.5);
            helper.assertTrue(Barrieres.controleer(sl, p, 28), "in the tunnel: caught");
            GrauweNevel.paradijsOpen = true;
            p.snapTo(4560.5, 66, -1398.5);
            helper.assertTrue(!Barrieres.controleer(sl, p, 32), "paradise open: free");
            GrauweNevel.paradijsOpen = false;
            // 6. ops (the default) and creative pass the nevel; the old barriers still hold for ops
            GrauweNevel.opsVrij = true;
            p.setGameMode(GameType.CREATIVE);
            p.snapTo(4680.5, 70, -588.5);
            helper.assertTrue(!Barrieres.controleer(sl, p, 36), "creative: free");
        } finally {
            herstel();
            p.stopRiding();
            Barrieres.vergeet(p.getUUID());
        }
        helper.succeed();
    }
}
