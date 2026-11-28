package nl.juiced.guhs.feature.vksurvival;

import java.util.List;
import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.HoneycombItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.block.WeatheringCopper;
import net.minecraft.world.level.block.state.BlockState;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.feature.fossielmijn.FossielmijnFeature;
import nl.juiced.guhs.feature.guhoven.GuhOvenBlockEntity;
import nl.juiced.guhs.feature.guhoven.GuhovenFeature;
import nl.juiced.guhs.feature.techbeurs.TechbeursFeature;
import nl.juiced.guhs.feature.techbeurs.VadsschakelaarBlock;
import nl.juiced.guhs.feature.techquest.TechquestFeature;
import nl.juiced.guhs.feature.vadskracht.TestbronBlock;
import nl.juiced.guhs.feature.vadskracht.VadsKracht;
import nl.juiced.guhs.feature.vadskracht.VadsNet;
import nl.juiced.guhs.feature.vadskracht.VadskrachtFeature;
import nl.juiced.guhs.gametest.GuhTest;

/**
 * Game tests of the 1.11 survival vadskracht blocks (feature/vksurvival, batch "vksurvival"): copper pipes carry vadskracht
 * only through their ends and glow, a closed valve cuts the line, copper weathers and waxes through the data maps, the gauge
 * and the display read their net, a Vadskabel joins two far masts into one net (and comes off again), doors open on power,
 * the Vadslift cage rides to a called floor, the Guhoven (and only the Guhoven) bakes brass, and every recipe sits in its
 * tier. Templates: vadskracht_test_kamer (9 x 6 x 11) and techbeurs/vadslamp_kamer (15 x 9 x 15); things stand at y 2.
 */
public class VkSurvivalGameTests {
    private static final String BATCH = "vksurvival", KAMER = "vadskracht_test_kamer", HOOG = "techbeurs/vadslamp_kamer";

    static BlockPos p(int x, int z) {
        return new BlockPos(x, 2, z);
    }

    static void bron(GameTestHelper helper, BlockPos pos) {
        helper.setBlock(pos, VadskrachtFeature.TESTBRON.get().defaultBlockState().setValue(TestbronBlock.KRACHT, 1));
    }

    static BlockState buis(String soort, Direction.Axis as) {
        return VkFeature.koper(soort, VkFeature.Fase.NIEUW, false).defaultBlockState().setValue(KoperbuisBlock.AXIS, as);
    }

    static VadsNet net(GameTestHelper helper, BlockPos pos) {
        return VadsKracht.net(helper.getLevel(), helper.absolutePos(pos));
    }

    static void gelijk(GameTestHelper helper, Object verwacht, Object echt, String wat) {
        helper.assertTrue(verwacht.equals(echt), wat + ": expected " + verwacht + ", got " + echt);
    }

    /** Source - pipe - pipe - valve - Guhoven along x: it runs and the pipes glow; turned pipe or closed valve: the oven sleeps. */
    @GuhTest(template = KAMER, batch = BATCH, timeoutTicks = 100)
    public static void vkBuizenGeleidenAlleenDoorHunEinden(GameTestHelper helper) {
        bron(helper, p(1, 1));
        helper.setBlock(p(2, 1), buis("koperbuis", Direction.Axis.X));
        helper.setBlock(p(3, 1), buis("koperbuis", Direction.Axis.X));
        helper.setBlock(p(4, 1), buis("koperbuis_klep", Direction.Axis.X));
        helper.setBlock(p(5, 1), GuhovenFeature.GUH_OVEN.get());
        GuhOvenBlockEntity oven = (GuhOvenBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(p(5, 1)));
        VadsNet net = net(helper, p(3, 1));
        gelijk(helper, VadsNet.Status.DRAAIT, net.status(), "status");
        gelijk(helper, 5, net.knopen().size(), "source, two pipes, the valve and the oven are one net");
        helper.runAfterDelay(3, () -> {
            helper.assertTrue(oven.heeftKracht(), "the oven has vadskracht through the pipes");
            helper.assertBlockProperty(p(2, 1), VkKnoopBlock.AAN, true);
            helper.assertTrue(!(VadsKracht.knoop(helper.getLevel(), helper.absolutePos(p(2, 1))) instanceof nl.juiced.guhs.feature.vadskracht.VadsVerbruiker),
                    "a pipe only watches: no consumer that reads as switched off");
            // close the valve: the oven sleeps, the pipes before it still glow
            KoperbuisBlock.Klep.zet(helper.getLevel(), helper.absolutePos(p(4, 1)), false);
            helper.runAfterDelay(3, () -> {
                helper.assertFalse(oven.heeftKracht(), "a closed valve cuts the line");
                helper.assertBlockProperty(p(3, 1), VkKnoopBlock.AAN, true);
                KoperbuisBlock.Klep.zet(helper.getLevel(), helper.absolutePos(p(4, 1)), true);
                // a pipe turned across the line joins nothing
                helper.setBlock(p(3, 1), buis("koperbuis", Direction.Axis.Z));
                helper.runAfterDelay(3, () -> {
                    helper.assertFalse(oven.heeftKracht(), "a pipe across the line does not carry it");
                    helper.assertBlockProperty(p(3, 1), VkKnoopBlock.AAN, false);
                    helper.succeed();
                });
            });
        });
    }

    /** The data maps: every stage weathers into the next, honeycomb waxes (keeping the state), the last stage stays. */
    @GuhTest(template = "empty", batch = BATCH)
    public static void vkKoperVerweertEnWaxt(GameTestHelper helper) {
        for (String soort : VkFeature.KOPER_SOORTEN) {
            VkFeature.Fase[] f = VkFeature.Fase.values();
            for (int i = 0; i < f.length; i++) {
                var b = VkFeature.koper(soort, f[i], false);
                var volgende = WeatheringCopper.getNext(b);
                if (i + 1 < f.length) {
                    helper.assertTrue(volgende.isPresent() && volgende.get() == VkFeature.koper(soort, f[i + 1], false), soort + " " + f[i] + " weathers on");
                } else {
                    helper.assertTrue(volgende.isEmpty(), soort + " oxidized is the end");
                }
                var was = HoneycombItem.getWaxed(b.defaultBlockState());
                helper.assertTrue(was.isPresent() && was.get().is(VkFeature.koper(soort, f[i], true)), soort + " " + f[i] + " waxes");
                helper.assertTrue(WeatheringCopper.getNext(VkFeature.koper(soort, f[i], true)).isEmpty(), "a waxed " + soort + " stays");
            }
        }
        BlockState bocht = VkFeature.koper("koperbuis_bocht", VkFeature.Fase.NIEUW, false).defaultBlockState()
                .setValue(KoperbuisBlock.BOCHT, KoperbuisBlock.Bocht.OOST_BOVEN);
        helper.assertTrue(HoneycombItem.getWaxed(bocht).orElseThrow().getValue(KoperbuisBlock.BOCHT) == KoperbuisBlock.Bocht.OOST_BOVEN,
                "waxing keeps the bend");
        helper.succeed();
    }

    /** 10 VK of source, a Guhoven of 5 VK: the gauge's needle half way, the display's numbers. */
    @GuhTest(template = KAMER, batch = BATCH, timeoutTicks = 120)
    public static void vkDrukmeterEnDisplayLezenHunNet(GameTestHelper helper) {
        bron(helper, p(1, 1));
        helper.setBlock(p(2, 1), buis("koperbuis", Direction.Axis.X));
        helper.setBlock(p(3, 1), GuhovenFeature.GUH_OVEN.get());
        helper.setBlock(p(3, 2), VkFeature.DRUKMETER.get().defaultBlockState().setValue(MeterBlock.FACING, Direction.SOUTH));
        helper.setBlock(p(1, 2), VkFeature.DRUKMETER_DISPLAY.get().defaultBlockState().setValue(MeterBlock.FACING, Direction.SOUTH));
        helper.succeedWhen(() -> {
            helper.assertBlockProperty(p(3, 2), MeterBlock.STAND, 5);
            MeterBlock.Kern d = (MeterBlock.Kern) helper.getLevel().getBlockEntity(helper.absolutePos(p(1, 2)));
            helper.assertTrue(d != null && d.aanbod() == 10 && d.vraag() == 5 && d.status() == VadsNet.Status.DRAAIT,
                    "the display reads 10 / 5 / runs, got " + (d == null ? "-" : d.aanbod() + " / " + d.vraag() + " / " + d.status()));
        });
    }

    /** Two masts ten blocks apart: one cable makes them one net (the oven at the far one runs); clicking again takes it off. */
    @GuhTest(template = KAMER, batch = BATCH, timeoutTicks = 100)
    public static void vkKabelMaaktEenNetVanTweeMasten(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        helper.setBlock(p(1, 1), VkFeature.VADSMAST.get());
        helper.setBlock(p(7, 9), VkFeature.VADSMAST.get());
        bron(helper, p(1, 2));
        helper.setBlock(p(7, 8), GuhovenFeature.GUH_OVEN.get());
        gelijk(helper, VadsNet.Status.GEEN_BRON, net(helper, p(7, 8)).status(), "without a cable the oven has no source");
        UUID wie = UUID.randomUUID();
        ItemStack spoel = new ItemStack(VkFeature.VADSKABEL.get(), 3);
        gelijk(helper, "begin", VadskabelItem.klik(level, wie, helper.absolutePos(p(1, 1)), spoel, false, null), "first click");
        gelijk(helper, "vast", VadskabelItem.klik(level, wie, helper.absolutePos(p(7, 9)), spoel, false, null), "second click");
        gelijk(helper, 2, spoel.getCount(), "one spool per cable");
        VadsNet net = net(helper, p(7, 8));
        gelijk(helper, VadsNet.Status.DRAAIT, net.status(), "with the cable");
        helper.assertTrue(net == net(helper, p(1, 2)), "the source and the far oven are one net");
        gelijk(helper, "begin", VadskabelItem.klik(level, wie, helper.absolutePos(p(7, 9)), spoel, false, null), "again, first");
        gelijk(helper, "los", VadskabelItem.klik(level, wie, helper.absolutePos(p(1, 1)), spoel, true, null), "again, second: off");
        gelijk(helper, VadsNet.Status.GEEN_BRON, net(helper, p(7, 8)).status(), "the cable is off");
        VadskabelItem.vergeet();
        helper.succeed();
    }

    /** A sluice door and a drawbridge segment behind a Vadsschakelaar: open / lowered with power, closed / raised without. */
    @GuhTest(template = KAMER, batch = BATCH, timeoutTicks = 100)
    public static void vkDeurenGaanOpenOpVadskracht(GameTestHelper helper) {
        bron(helper, p(1, 5));
        helper.setBlock(p(2, 5), TechbeursFeature.VADSSCHAKELAAR.get());
        helper.setBlock(p(3, 5), VkFeature.SLUISDEUR.get());
        helper.setBlock(p(4, 5), VkFeature.OPHAALBRUG.get());
        helper.runAfterDelay(3, () -> {
            helper.assertBlockProperty(p(3, 5), VkKnoopBlock.AAN, true);
            helper.assertBlockProperty(p(4, 5), VkKnoopBlock.AAN, true);
            gelijk(helper, 2 * VkGetallen.DEUR, net(helper, p(3, 5)).vraag(), "each segment asks its VK");
            VadsschakelaarBlock.zet(helper.getLevel(), helper.absolutePos(p(2, 5)), false);
            helper.runAfterDelay(3, () -> {
                helper.assertBlockProperty(p(3, 5), VkKnoopBlock.AAN, false);
                helper.assertBlockProperty(p(4, 5), VkKnoopBlock.AAN, false);
                helper.succeed();
            });
        });
    }

    /** A shaft with a motor and a button three blocks up: two floors; called, the cage rides up to the button's floor. */
    @GuhTest(template = HOOG, batch = BATCH, timeoutTicks = 160)
    public static void vkLiftRijdtNaarDeKnop(GameTestHelper helper) {
        helper.setBlock(new BlockPos(7, 2, 7), VkFeature.VADSLIFT.get());
        bron(helper, new BlockPos(6, 2, 7));
        helper.setBlock(new BlockPos(8, 5, 7), VkFeature.LIFTKNOP.get());
        LiftBlock.Kern motor = (LiftBlock.Kern) helper.getLevel().getBlockEntity(helper.absolutePos(new BlockPos(7, 2, 7)));
        int vloer = helper.absolutePos(new BlockPos(7, 4, 7)).getY();
        helper.runAfterDelay(5, () -> {
            gelijk(helper, List.of(helper.absolutePos(new BlockPos(7, 3, 7)).getY(), vloer), motor.verdiepingen(), "the floors");
            helper.assertTrue(LiftknopBlock.motor(helper.getLevel(), helper.absolutePos(new BlockPos(8, 5, 7))) == motor, "the button finds the motor");
            gelijk(helper, "komt", motor.roep(vloer), "called");
            helper.runAfterDelay(30, () -> {
                LiftkooiEntity k = motor.kooi();
                helper.assertTrue(k != null && Math.abs(k.getY() - vloer) < 0.01 && !k.rijdt(), "the cage stands at the floor, y " + (k == null ? "-" : k.getY()));
                gelijk(helper, "hier", motor.roep(vloer), "called again");
                helper.getLevel().destroyBlock(helper.absolutePos(new BlockPos(7, 2, 7)), false);
                helper.assertTrue(k.isRemoved(), "the cage goes with its motor");
                helper.succeed();
            });
        });
    }

    /** Messingmengsel: no furnace recipe, but the Guhoven on vadskracht bakes it into a Messingstaaf. */
    @GuhTest(template = KAMER, batch = BATCH, timeoutTicks = VkGetallen.MESSING_TIKKEN + 120)
    public static void vkGuhovenBaktMessing(GameTestHelper helper) {
        ItemStack mengsel = new ItemStack(VkFeature.MESSINGMENGSEL.get(), 2);
        helper.assertTrue(helper.getLevel().recipeAccess().getRecipeFor(RecipeType.SMELTING, new SingleRecipeInput(mengsel), helper.getLevel()).isEmpty(),
                "a normal furnace cannot bake Messingmengsel");
        bron(helper, p(1, 1));
        helper.setBlock(p(2, 1), GuhovenFeature.GUH_OVEN.get());
        GuhOvenBlockEntity oven = (GuhOvenBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(p(2, 1)));
        oven.setItem(0, mengsel);
        helper.succeedWhen(() -> {
            ItemStack uit = oven.getItem(2);
            helper.assertTrue(uit.is(VkFeature.MESSINGSTAAF.get()) && uit.getCount() == 1, "a Messingstaaf came out, got " + uit);
            helper.assertTrue(oven.getItem(0).getCount() == 1, "one Messingmengsel was used");
        });
    }

    private static Recipe<?> recept(GameTestHelper helper, String naam) {
        var r = helper.getLevel().getServer().getRecipeManager().byKey(ResourceKey.create(Registries.RECIPE, Guhs.id(naam)));
        helper.assertTrue(r.isPresent(), "the recipe guhs:" + naam + " loads");
        return r.get().value();
    }

    private static boolean vraagt(Recipe<?> recept, Item item) {
        ItemStack stack = new ItemStack(item);
        return recept.placementInfo().ingredients().stream().anyMatch(i -> i.test(stack));
    }

    /** T1 needs nothing of the Barbecuether, T2 needs zoutkristal and no card, T3 the card "knabbelende machines". */
    @GuhTest(template = "empty", batch = BATCH)
    public static void vkReceptenInHunTier(GameTestHelper helper) {
        Item zout = FossielmijnFeature.ZOUTKRISTAL.get(), kaart = TechquestFeature.RECEPT_MACHINES.get();
        Item gloeister = BuiltInRegistries.ITEM.getValue(Guhs.id("gloeister"));
        for (String n : List.of("messingmengsel", "vk_messingblok", "vk_koperplaat", "vk_koperbuis", "vk_koperbuis_bocht", "vk_koperbuis_klep",
                "vk_drukmeter", "vk_as", "vk_tandwiel", "vk_tandwiel_groot", "vk_tandwiel_reus", "vk_messing_gloeiplaat")) {
            Recipe<?> r = recept(helper, n);
            helper.assertTrue(!vraagt(r, zout) && !vraagt(r, kaart) && !vraagt(r, gloeister), "T1 " + n + " needs nothing of the Barbecuether");
        }
        for (String n : List.of("vk_mastpaal", "vk_vadsmast", "vadskabel", "vk_vadscel", "vk_vadslift", "vk_liftknop")) {
            Recipe<?> r = recept(helper, n);
            helper.assertTrue(vraagt(r, zout) && !vraagt(r, kaart) && !vraagt(r, gloeister), "T2 " + n + " needs zoutkristal, no card");
        }
        for (String n : List.of("vk_sluisdeur", "vk_vadspoort", "vk_ophaalbrug", "vk_drukmeter_display")) {
            Recipe<?> r = recept(helper, n);
            helper.assertTrue(vraagt(r, kaart) && !vraagt(r, gloeister), "T3 " + n + " needs the card");
        }
        // the Vadswatt deco blocks stay uncraftable
        var context = net.minecraft.world.item.crafting.display.SlotDisplayContext.fromLevel(helper.getLevel());
        for (var houder : helper.getLevel().getServer().getRecipeManager().getRecipes()) {
            for (var d : houder.value().display()) {
                for (ItemStack st : d.result().resolveForStacks(context)) {
                    helper.assertTrue(!BuiltInRegistries.ITEM.getKey(st.getItem()).getPath().startsWith("vw_"), "no recipe makes " + st);
                }
            }
        }
        helper.succeed();
    }
}
