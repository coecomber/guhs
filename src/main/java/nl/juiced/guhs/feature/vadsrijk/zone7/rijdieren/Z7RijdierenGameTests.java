package nl.juiced.guhs.feature.vadsrijk.zone7.rijdieren;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.feature.vadsrijk.economie.EcoSpul;
import nl.juiced.guhs.feature.vadsrijk.economie.RijdierEntity;
import nl.juiced.guhs.feature.vadsrijk.economie.RijdierSoort;
import nl.juiced.guhs.feature.vadsrijk.economie.Rijdieren;
import nl.juiced.guhs.feature.vadsrijk.npc.QuestMotor;
import nl.juiced.guhs.feature.vadsrijk.rijdier.Aankleden;
import nl.juiced.guhs.feature.vadsrijk.rijdier.Uiterlijk;
import nl.juiced.guhs.feature.vadsrijk.vint.RijdierBuit;
import nl.juiced.guhs.gametest.GuhMockPlayer;
import nl.juiced.guhs.gametest.GuhTest;

/**
 * Z7-RIJDIEREN: the four zone-7 mounts. Registration (entity, saddle, model/textures, coats, sources), the balance (a niche each,
 * none better across the board), the quest action + the raid roll, and the three special movements on real blocks: the Vadsfiets'
 * road check, the Stoomstapper's step height, the Tandwielspin's wall check (never on a barrier). Run:
 * {@code runGameTestServer -Pgt=Z7RijdierenGameTests}.
 */
public class Z7RijdierenGameTests {
    private static final String BATCH = "z7_rijdieren";

    private static boolean bestaat(String pad) {
        return Z7RijdierenGameTests.class.getResource("/assets/guhs/" + pad) != null;
    }

    private static RijdierEntity zet(GameTestHelper helper, RijdierSoort s, BlockPos rel, float yaw) {
        ServerLevel sl = helper.getLevel();
        RijdierEntity r = EcoSpul.type(s).create(sl, EntitySpawnReason.COMMAND);
        Vec3 c = Vec3.atBottomCenterOf(helper.absolutePos(rel));
        r.snapTo(c.x, c.y, c.z, yaw, 0);
        sl.addFreshEntity(r);   // (no owner: it just stands there, also outside the Vadsrijk)
        return r;
    }

    private static String waar(RijdierEntity r) {
        return "y=" + r.getY() + " onder=" + r.level().getBlockState(r.getBlockPosBelowThatAffectsMyMovement()) + " hier="
                + r.level().getBlockState(r.blockPosition());
    }

    @GuhTest(template = "empty", batch = BATCH)
    public static void registratie(GameTestHelper helper) {
        Z7Rijdieren.registreer();
        helper.assertTrue(Z7Rijdieren.SOORTEN.size() == 4, "four mounts");
        for (RijdierSoort s : Z7Rijdieren.SOORTEN) {
            String id = s.id();
            helper.assertTrue(EcoSpul.soort(EcoSpul.type(s)) == s, "entity type " + id);
            helper.assertTrue(BuiltInRegistries.ITEM.getOptional(Guhs.id("vr_item_zadel_" + id)).isPresent(), "saddle item " + id);
            helper.assertTrue(bestaat("geckolib/models/entity/vr_eco_" + id + ".geo.json") && bestaat("geckolib/animations/entity/vr_eco_" + id + ".animation.json"),
                    "model + animations " + id);
            helper.assertTrue(bestaat("textures/entity/vr_eco_" + id + ".png") && bestaat("textures/entity/vr_eco_" + id + "_glowmask.png"), "textures " + id);
            helper.assertTrue(Aankleden.SOORT_BRON.containsKey(s), "a source " + id);
            var vachten = Uiterlijk.van(s, Uiterlijk.As.VACHT);
            helper.assertTrue(vachten.size() == 4 && vachten.get(0).id().equals(Uiterlijk.NATUREL), "four coats, naturel first: " + id);
            for (Uiterlijk.Variant v : vachten) {
                if (!v.id().equals(Uiterlijk.NATUREL)) {
                    helper.assertTrue(bestaat("textures/entity/vr_eco_" + id + "_" + v.id() + ".png"), "coat texture " + v.sleutel());
                }
            }
            for (Uiterlijk.Variant v : Uiterlijk.van(s, Uiterlijk.As.PATROON)) {
                helper.assertTrue(bestaat("textures/entity/vr_rijpatroon_" + id + "_" + v.id() + ".png"), "pattern texture " + id + " " + v.id());
            }
            helper.assertTrue(Z7Rijdieren.soort(id) == s, "lookup " + id);
        }
        helper.assertTrue(Z7Rijdieren.soort("bultguh") == null && Z7Rijdieren.soort("onzin") == null, "only zone-7 ids");
        helper.assertTrue(RijdierBuit.BRONNEN.containsKey(Z7Rijdieren.RAID_BRON) && RijdierBuit.DOELEN.get(Z7Rijdieren.RAID_BRON).soort() == RijdierSoort.TANDWIELSPIN,
                "the raid drop source");
        helper.succeed();
    }

    /** A niche each; on plain ground none beats the zone 1-6 best (Guhwolf speed, Duinhupper jump); every step-up >= 0.5. */
    @GuhTest(template = "empty", batch = BATCH)
    public static void balans(GameTestHelper helper) {
        double wolf = RijdierSoort.GUHWOLF.snelheid(1), hupper = RijdierSoort.springHoogte(RijdierSoort.DUINHUPPER.sprong(1));
        for (RijdierSoort s : Z7Rijdieren.SOORTEN) {
            helper.assertTrue(s.snelheidOp(1, false) < wolf, s.id() + ": not faster than the Guhwolf on plain ground");
            helper.assertTrue(RijdierSoort.springHoogte(s.sprong(1)) < hupper, s.id() + ": jumps lower than the Duinhupper");
            helper.assertTrue(s.stap() >= 0.5, s.id() + ": steps up the half-step routes");
            helper.assertTrue(s.prijs == 0, s.id() + ": not for sale (quest / drop)");
        }
        helper.assertTrue(RijdierSoort.STOOMSTAPPER.stap() >= 3.0 && RijdierSoort.STOOMSTAPPER.stevig(), "the Stoomstapper: 3 blocks, sturdy");
        helper.assertTrue(RijdierSoort.STOOMSTAPPER.snelheid(1) < RijdierSoort.STOOMPONY.snelheid(1), "...but slow");
        // round 3: the Vadsfiets is by far the fastest on a road, and off the roads the slowest after Slakkie
        double weg = RijdierSoort.VADSFIETS.snelheidOp(1, true), gras = RijdierSoort.VADSFIETS.snelheidOp(1, false);
        helper.assertTrue(weg > wolf * 1.4, "the Vadsfiets on a road: much faster than the Guhwolf (" + weg + ")");
        for (RijdierSoort s : RijdierSoort.values()) {
            if (s != RijdierSoort.VADSFIETS && s != RijdierSoort.SLAKKIE && !s.water() && !s.traag()) {   // z8-rijden VERZOEK (+ traag)
                helper.assertTrue(gras < s.snelheidOp(1, false), "off the road the Vadsfiets is slower than " + s.id() + " (" + gras + ")");
            }
        }
        helper.assertTrue(gras > RijdierSoort.SLAKKIE.snelheid(1), "...but still faster than Slakkie");
        helper.assertTrue(RijdierSoort.springHoogte(RijdierSoort.VADSFIETS.sprong(1)) < 2.0, "the Vadsfiets hardly jumps");
        double vorige = 0;
        for (int t = 0; t <= RijdierSoort.OPWIND_TICKS + 10; t += 5) {
            double f = RijdierSoort.opwind(t);
            helper.assertTrue(f >= vorige && f >= RijdierSoort.OPWIND_MIN && f <= RijdierSoort.OPWIND_MAX, "the wind-up only climbs, within bounds");
            vorige = f;
        }
        double pony = RijdierSoort.STOOMPONY.snelheid(1);
        helper.assertTrue(pony * RijdierSoort.OPWIND_MIN < wolf * 0.8 && pony * RijdierSoort.OPWIND_MAX < wolf * 1.05,
                "the Stoompony starts slow and ends about Guhwolf speed");
        helper.assertTrue(RijdierSoort.isWeg(Blocks.DIRT_PATH.defaultBlockState()) && RijdierSoort.isWeg(Blocks.STONE_BRICK_SLAB.defaultBlockState())
                && RijdierSoort.isWeg(Blocks.BRICKS.defaultBlockState()) && RijdierSoort.isWeg(Blocks.OAK_STAIRS.defaultBlockState()),
                "roads: path, slab, bricks, stairs");
        helper.assertTrue(!RijdierSoort.isWeg(Blocks.GRASS_BLOCK.defaultBlockState()) && !RijdierSoort.isWeg(Blocks.SAND.defaultBlockState())
                && !RijdierSoort.isWeg(Blocks.AIR.defaultBlockState()), "no road: grass, sand, air");
        helper.succeed();
    }

    /** The string contract: z7_rijdier:<id> gives it, an unknown id does nothing, rol_tandwielspin is the 10 % / pity-15 roll. */
    @GuhTest(template = "empty", batch = BATCH)
    public static void questActie(GameTestHelper helper) {
        ServerPlayer p = GuhMockPlayer.of(helper);
        Rijdieren.reset(p);
        try {
            var actie = QuestMotor.ACTIES.get(Z7Rijdieren.ACTIE);
            helper.assertTrue(actie != null, "the action is registered");
            actie.accept(p, "vadsfiets");
            helper.assertTrue(Rijdieren.heeft(p, RijdierSoort.VADSFIETS), "z7_rijdier:vadsfiets gives it");
            helper.assertTrue(Rijdieren.actief(p) == RijdierSoort.VADSFIETS, "the first mount becomes the active one");
            actie.accept(p, "stoomstapper");
            actie.accept(p, "Stoompony");
            helper.assertTrue(Rijdieren.heeft(p, RijdierSoort.STOOMSTAPPER) && Rijdieren.heeft(p, RijdierSoort.STOOMPONY), "the other two quests (any case)");
            actie.accept(p, "bultguh");
            actie.accept(p, "");
            helper.assertTrue(!Rijdieren.heeft(p, RijdierSoort.BULTGUH), "only zone-7 mounts through this action");
            boolean gekregen = false;
            for (int i = 0; i <= RijdierBuit.PITY && !gekregen; i++) {
                actie.accept(p, Z7Rijdieren.ROL);
                gekregen = Rijdieren.heeft(p, RijdierSoort.TANDWIELSPIN);
            }
            helper.assertTrue(gekregen, "the raid roll gives the Tandwielspin at the latest after " + (RijdierBuit.PITY + 1) + " tries");
            helper.assertTrue(!Z7Rijdieren.rolRaid(p) && RijdierBuit.pech(p, Z7Rijdieren.RAID_BRON) == 0, "owned: no more rolls, no pity");
        } finally {
            Rijdieren.reset(p);
        }
        helper.succeed();
    }

    /** The movements on real blocks: the road under the Vadsfiets, the Stoomstapper's step height, the Tandwielspin and a wall. */
    @GuhTest(template = "empty", batch = BATCH, timeoutTicks = 60)
    public static void beweging(GameTestHelper helper) {
        ServerLevel sl = helper.getLevel();
        for (int x = 0; x < 6; x++) {
            for (int z = 0; z < 6; z++) {
                sl.setBlock(helper.absolutePos(new BlockPos(x, 0, z)), (x < 3 ? Blocks.STONE_BRICKS : Blocks.GRASS_BLOCK).defaultBlockState(), 2);
            }
        }
        RijdierEntity fietsWeg = zet(helper, RijdierSoort.VADSFIETS, new BlockPos(1, 1, 1), 0);
        RijdierEntity fietsGras = zet(helper, RijdierSoort.VADSFIETS, new BlockPos(4, 1, 1), 0);
        RijdierEntity stapper = zet(helper, RijdierSoort.STOOMSTAPPER, new BlockPos(4, 1, 4), 0);
        RijdierEntity pony = zet(helper, RijdierSoort.STOOMPONY, new BlockPos(0, 1, 4), 0);
        // the spider faces south (+z) into a two-high stone wall right in front of its nose (block z 2: its box reaches 2.3)
        sl.setBlock(helper.absolutePos(new BlockPos(2, 1, 2)), Blocks.STONE.defaultBlockState(), 2);
        sl.setBlock(helper.absolutePos(new BlockPos(2, 2, 2)), Blocks.STONE.defaultBlockState(), 2);
        RijdierEntity spin = zet(helper, RijdierSoort.TANDWIELSPIN, new BlockPos(2, 1, 1), 0);
        ServerPlayer p = GuhMockPlayer.of(helper);
        helper.runAfterDelay(3, () -> {
            try {
                helper.assertTrue(fietsWeg.opWeg() && !fietsGras.opWeg(), "the Vadsfiets knows the street from the grass: weg " + fietsWeg.opWeg() + " "
                        + waar(fietsWeg) + ", gras " + fietsGras.opWeg() + " " + waar(fietsGras));
                helper.assertTrue(Math.abs(stapper.maxUpStep() - RijdierSoort.HOOG_STAP) < 1e-6, "the Stoomstapper steps 3: " + stapper.maxUpStep());
                helper.assertTrue(Math.abs(pony.maxUpStep() - RijdierSoort.STAP) < 1e-6 && fietsWeg.maxUpStep() >= 0.5, "the others step " + RijdierSoort.STAP);
                helper.assertTrue(pony.opwindTicks() == 0, "a pony nobody rides is not wound up");
                helper.assertTrue(!spin.magKlimmen(), "no rider: no climbing");
                helper.assertTrue(p.startRiding(spin), "riding the spider");
                helper.assertTrue(spin.magKlimmen(), "a stone wall in front: it may climb");
                sl.setBlock(helper.absolutePos(new BlockPos(2, 1, 2)), Blocks.BARRIER.defaultBlockState(), 2);
                helper.assertTrue(!spin.magKlimmen(), "never up a barrier");
                sl.setBlock(helper.absolutePos(new BlockPos(2, 1, 2)), Blocks.AIR.defaultBlockState(), 2);
                sl.setBlock(helper.absolutePos(new BlockPos(2, 2, 2)), Blocks.AIR.defaultBlockState(), 2);
                helper.assertTrue(!spin.magKlimmen(), "nothing in front: nothing to climb");
            } finally {
                p.stopRiding();
                for (RijdierEntity r : new RijdierEntity[] {fietsWeg, fietsGras, stapper, pony, spin}) {
                    r.discard();
                }
            }
            helper.succeed();
        });
    }
}
