package nl.juiced.guhs.feature.vadsrijk.zone7.deco;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.locale.Language;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import nl.juiced.guhs.gametest.GuhTest;

/**
 * 1.11 Vadswatt deco: every vw_ block is registered with a name and an item and can be placed in every state (the moving ones
 * get their block entity); tubes connect to their partners only; vats stack; the door bell plays its tune and goes quiet again.
 * Run: {@code runGameTestServer -Pgt=VwDeco}.
 */
public class VwDecoGameTests {
    private static final String BATCH = "vadswatt_deco";

    @GuhTest(template = "empty", batch = BATCH)
    public static void allesStaatEnHeeftNaam(GameTestHelper helper) {
        helper.assertTrue(VwDecoRegistry.PER_ID.size() == VwDefs.ALLE.size(), "registered " + VwDecoRegistry.PER_ID.size() + " of " + VwDefs.ALLE.size());
        helper.assertTrue(Language.getInstance().has("itemGroup.guhs.vadswatt"), "name of the Vadswatt tab");
        BlockPos p = new BlockPos(1, 1, 1);
        int staten = 0;
        for (VwDefs.Def d : VwDefs.ALLE.values()) {
            Block b = VwDecoRegistry.blok(d.id());
            helper.assertTrue(Language.getInstance().has(b.getDescriptionId()), "name of " + d.id());
            helper.assertTrue(b.asItem() != Items.AIR, "item of " + d.id());
            for (BlockState s : b.getStateDefinition().getPossibleStates()) {
                helper.setBlock(p, s);
                helper.assertTrue(helper.getBlockState(p) == s, "placed " + s);
                BlockEntity be = helper.getLevel().getBlockEntity(helper.absolutePos(p));
                helper.assertTrue((be != null) == d.be(), "block entity of " + d.id() + ": " + be);
                s.getShape(helper.getLevel(), helper.absolutePos(p));
                staten++;
            }
            helper.setBlock(p, Blocks.AIR.defaultBlockState());
        }
        helper.assertTrue(staten > 500, "states tried: " + staten);
        helper.succeed();
    }

    @GuhTest(template = "empty", batch = BATCH, timeoutTicks = 120)
    public static void buizenVatenEnDeurbel(GameTestHelper helper) {
        BlockPos a = new BlockPos(1, 1, 1), b = a.east(), c = a.above();
        Block post = VwDecoRegistry.blok("vw_buizenpost");
        helper.setBlock(a, post.defaultBlockState());
        helper.setBlock(b, post.defaultBlockState());
        helper.setBlock(c, VwDecoRegistry.blok("vw_postzuil").defaultBlockState());
        BlockState sa = helper.getBlockState(a);
        helper.assertTrue(sa.getValue(BlockStateProperties.EAST) && sa.getValue(BlockStateProperties.UP), "tube joins tube and mail pillar: " + sa);
        helper.setBlock(c, Blocks.STONE.defaultBlockState());
        helper.assertTrue(!helper.getBlockState(a).getValue(BlockStateProperties.UP), "tube does not join stone");
        // vats stack: voet, midden, kap
        Block vat = VwDecoRegistry.blok("vw_vadsvat");
        BlockPos v = new BlockPos(0, 1, 0);
        helper.setBlock(v, vat.defaultBlockState());
        helper.setBlock(v.above(), vat.defaultBlockState());
        helper.setBlock(v.above(2), vat.defaultBlockState().setValue(VwBlok.VAT, VwBlok.VatDeel.KAP));
        helper.assertTrue(helper.getBlockState(v).getValue(VwBlok.VAT) == VwBlok.VatDeel.VOET
                && helper.getBlockState(v.above()).getValue(VwBlok.VAT) == VwBlok.VatDeel.MIDDEN
                && helper.getBlockState(v.above(2)).getValue(VwBlok.VAT) == VwBlok.VatDeel.KAP, "vat stack voet/midden/kap");
        // the door bell: note 1 starts the tune, it ends at 0
        BlockPos d = new BlockPos(2, 1, 2);
        Block bel = VwDecoRegistry.blok("vw_deurbelorgeltje");
        helper.setBlock(d, bel.defaultBlockState().setValue(VwBlok.NOOT, 1));
        helper.getLevel().scheduleTick(helper.absolutePos(d), bel, 1);
        helper.runAfterDelay(VwKlikBlok.STAP * (VwKlikBlok.NOTEN.length + 3), () -> {
            helper.assertTrue(helper.getBlockState(d).getValue(VwBlok.NOOT) == 0, "the tune is over: " + helper.getBlockState(d));
            helper.succeed();
        });
    }
}
