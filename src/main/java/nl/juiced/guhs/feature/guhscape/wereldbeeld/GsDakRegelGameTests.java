package nl.juiced.guhs.feature.guhscape.wereldbeeld;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import nl.juiced.guhs.gametest.GuhTest;

/**
 * Golf 5 invoer ({@code -Pgt=GsDakRegelGameTests}): the mouse goes through what daken verbergen does not draw.
 * <ul>
 *   <li>{@link #regelPerBlok}: the rule (the same one the mesh uses): a roof above the cut is hidden with daken, leaves only with
 *   boomkruinen, a trunk / terrain never, a plant only when what it stands on is hidden, nothing under the cut;</li>
 *   <li>{@link #straalDoorDak}: a ray straight down through a hidden roof (with a flower on it) lands on the floor below; with the
 *   setting off it stops on the roof; a section still meshed with "nothing hidden" stops it too (the mouse follows the picture);
 *   the cave ceiling ({@code plafond}) makes everything above it see-through.</li>
 * </ul>
 */
public class GsDakRegelGameTests {
    private static final String BATCH = "gs_dakregel";

    /** A cleared 9 x 1 x 8 strip: stone floor at o.y - 1, air above; the cut at o.y + 3. */
    private static BlockPos strook(GameTestHelper h) {
        BlockPos o = h.absolutePos(new BlockPos(1, 2, 1));
        ServerLevel level = h.getLevel();
        for (int x = 0; x <= 8; x++) {
            level.setBlockAndUpdate(o.offset(x, -1, 0), Blocks.STONE.defaultBlockState());
            for (int y = 0; y <= 7; y++) {
                level.setBlockAndUpdate(o.offset(x, y, 0), Blocks.AIR.defaultBlockState());
            }
        }
        return o;
    }

    private static boolean verborgen(BlockGetter g, BlockPos p, int s) {
        return GsDakRegel.verborgen(new GsDakRegel.Zicht(g, s, Integer.MAX_VALUE), p, g.getBlockState(p), s);
    }

    @GuhTest(template = "empty", batch = BATCH, timeoutTicks = 60)
    public static void regelPerBlok(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos o = strook(h);
        int snede = o.getY() + 3;
        BlockState stam = Blocks.OAK_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y);
        BlockPos dak = o.offset(0, 3, 0), bloemOpDak = o.offset(0, 4, 0), blad = o.offset(2, 3, 0), boom = o.offset(4, 3, 0),
                gras = o.offset(6, 3, 0), bloemOpGras = o.offset(6, 4, 0), muur = o.offset(8, 2, 0);
        level.setBlockAndUpdate(dak, Blocks.OAK_PLANKS.defaultBlockState());
        level.setBlockAndUpdate(bloemOpDak, Blocks.POPPY.defaultBlockState());
        level.setBlockAndUpdate(blad, Blocks.OAK_LEAVES.defaultBlockState());
        level.setBlockAndUpdate(boom, stam);
        level.setBlockAndUpdate(gras, Blocks.GRASS_BLOCK.defaultBlockState());
        level.setBlockAndUpdate(bloemOpGras, Blocks.POPPY.defaultBlockState());
        level.setBlockAndUpdate(muur, Blocks.OAK_PLANKS.defaultBlockState());

        int daken = GsDakRegel.maak(snede, true, false), kruinen = GsDakRegel.maak(snede, false, true), beide = GsDakRegel.maak(snede, true, true);
        h.assertTrue(GsDakRegel.snede(daken) == snede, "the cut round-trips: " + GsDakRegel.snede(daken) + " vs " + snede);
        // a roof: hidden with daken, not with only boomkruinen, never with the setting off
        h.assertTrue(verborgen(level, dak, daken), "a roof above the cut is hidden with daken");
        h.assertFalse(verborgen(level, dak, kruinen), "a roof stays with only boomkruinen");
        h.assertFalse(verborgen(level, dak, 0), "nothing is hidden with the setting off");
        // leaves: only with boomkruinen
        h.assertFalse(verborgen(level, blad, daken), "leaves stay with only daken");
        h.assertTrue(verborgen(level, blad, kruinen), "leaves are hidden with boomkruinen");
        // trunks and terrain never
        h.assertFalse(verborgen(level, boom, beide), "an upright trunk is never hidden (you chop it)");
        h.assertFalse(verborgen(level, gras, beide), "terrain is never hidden");
        // a plant: only when what it stands on is hidden
        h.assertTrue(verborgen(level, bloemOpDak, daken), "a flower on a hidden roof is hidden");
        h.assertFalse(verborgen(level, bloemOpGras, daken), "a flower on the grass stays");
        // under the cut nothing
        h.assertFalse(verborgen(level, muur, beide), "a wall under the cut stays");
        // the Zicht answers hidden blocks as air
        GsDakRegel.Zicht z = new GsDakRegel.Zicht(level, daken, Integer.MAX_VALUE);
        h.assertTrue(z.getBlockState(dak).isAir() && z.getBlockState(bloemOpDak).isAir(), "the picker's world has no roof");
        h.assertTrue(z.getBlockState(muur).is(Blocks.OAK_PLANKS), "the picker's world keeps the wall");
        h.succeed();
    }

    @GuhTest(template = "empty", batch = BATCH, timeoutTicks = 60)
    public static void straalDoorDak(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos o = strook(h);
        int snede = o.getY() + 3;
        BlockPos dak = o.offset(0, 3, 0), muur = o.offset(8, 2, 0);
        level.setBlockAndUpdate(dak, Blocks.OAK_PLANKS.defaultBlockState());
        level.setBlockAndUpdate(o.offset(0, 4, 0), Blocks.POPPY.defaultBlockState());
        level.setBlockAndUpdate(muur, Blocks.OAK_PLANKS.defaultBlockState());
        int daken = GsDakRegel.maak(snede, true, false);

        // straight down through the roof column
        Vec3 van = Vec3.atCenterOf(o.offset(0, 7, 0)), naar = Vec3.atCenterOf(o.offset(0, -3, 0));
        ClipContext ctx = new ClipContext(van, naar, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, CollisionContext.empty());
        BlockHitResult echt = level.clip(ctx);
        h.assertTrue(echt.getType() == HitResult.Type.BLOCK && echt.getBlockPos().getY() >= snede, "without hiding the ray stops on the roof: " + echt.getBlockPos());
        BlockHitResult zicht = new GsDakRegel.Zicht(level, daken, Integer.MAX_VALUE).clip(ctx);
        h.assertTrue(zicht.getType() == HitResult.Type.BLOCK && zicht.getBlockPos().equals(o.below()),
                "through the hidden roof (and its flower) onto the floor: " + zicht.getBlockPos() + " vs " + o.below());

        // per section: a section still meshed with "nothing hidden" keeps its roof for the mouse too
        long dakSectie = SectionPos.asLong(SectionPos.blockToSectionCoord(dak.getX()), SectionPos.blockToSectionCoord(dak.getY()),
                SectionPos.blockToSectionCoord(dak.getZ()));
        BlockHitResult oud = new GsDakRegel.Zicht(level, k -> k == dakSectie ? 0 : daken, Integer.MAX_VALUE).clip(ctx);
        h.assertTrue(oud.getType() == HitResult.Type.BLOCK && oud.getBlockPos().getY() >= snede, "an old mesh with its roof stops the ray: " + oud.getBlockPos());

        // the cave ceiling: from plafond up everything is see-through, also with the setting off
        Vec3 van2 = Vec3.atCenterOf(o.offset(8, 7, 0)), naar2 = Vec3.atCenterOf(o.offset(8, -3, 0));
        ClipContext ctx2 = new ClipContext(van2, naar2, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, CollisionContext.empty());
        h.assertTrue(level.clip(ctx2).getBlockPos().equals(muur), "the wall stops a plain ray");
        BlockHitResult plafond = new GsDakRegel.Zicht(level, 0, muur.getY()).clip(ctx2);
        h.assertTrue(plafond.getBlockPos().equals(o.offset(8, -1, 0)), "above the ceiling everything is see-through: " + plafond.getBlockPos());
        h.assertTrue(new GsDakRegel.Zicht(level, 0, Integer.MAX_VALUE).verborgen(muur) == false, "no ceiling, setting off: the wall is solid");
        h.succeed();
    }
}
