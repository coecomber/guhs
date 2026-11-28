package nl.juiced.guhs.feature.vksurvival.client;

import javax.annotation.Nullable;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vksurvival.DraaiBlock;
import nl.juiced.guhs.feature.vksurvival.VkKnoopBlock;

/**
 * The turning axle and gears: one standalone model (authored around the z axis through the block centre), turned to the
 * block's axis, spun from the game time while the net runs (standing still otherwise) and stretched in its plane for the big
 * ones. Neighbouring gears turn the other way and half a tooth on, so a row of them seems to mesh.
 */
public class DraaiRenderer implements BlockEntityRenderer<DraaiBlock.Kern, DraaiRenderer.State> {
    /** Degrees per tick of a small gear. */
    private static final float SNEL = 6f;

    public static class State extends BlockEntityRenderState {
        DraaiBlock.Soort soort = DraaiBlock.Soort.KLEIN;
        Direction.Axis as = Direction.Axis.Y;
        boolean aan;
        double t;
        BlockPos pos = BlockPos.ZERO;
    }

    public DraaiRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(DraaiBlock.Kern be, State state, float partialTick, Vec3 camera,
                                   @Nullable ModelFeatureRenderer.CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(be, state, partialTick, camera, breakProgress);
        BlockState bs = be.getBlockState();
        state.soort = bs.getBlock() instanceof DraaiBlock d ? d.soort : DraaiBlock.Soort.KLEIN;
        state.as = bs.hasProperty(DraaiBlock.AXIS) ? bs.getValue(DraaiBlock.AXIS) : Direction.Axis.Y;
        state.aan = bs.hasProperty(VkKnoopBlock.AAN) && bs.getValue(VkKnoopBlock.AAN);
        state.pos = be.getBlockPos();
        state.t = be.getLevel() == null ? 0 : (be.getLevel().getGameTime() % 2_400_000L) + partialTick;
    }

    @Override
    public void submit(State s, PoseStack pose, SubmitNodeCollector c, CameraRenderState camera) {
        BlockPos p = s.pos;
        boolean even = ((p.getX() + p.getY() + p.getZ()) & 1) == 0;
        float hoek = (s.aan ? (float) (s.t * SNEL * s.soort.snelheid) : 0) * (even ? 1 : -1) + (even ? 0 : 11.25f);
        pose.pushPose();
        pose.translate(0.5, 0.5, 0.5);
        switch (s.as) {
            case X -> pose.mulPose(Axis.YP.rotationDegrees(90));
            case Y -> pose.mulPose(Axis.XP.rotationDegrees(90));
            default -> {
            }
        }
        pose.mulPose(Axis.ZP.rotationDegrees(hoek));
        if (s.soort != DraaiBlock.Soort.AS && s.soort != DraaiBlock.Soort.KLEIN) {
            float f = s.soort.straal * 16f / 7f;
            pose.scale(f, f, 1);
        }
        pose.translate(-0.5, -0.5, -0.5);
        boolean as = s.soort == DraaiBlock.Soort.AS;
        String deel = (as ? "as" : "tandwiel") + (s.aan ? "_aan" : "");
        VkClient.model(pose, c, deel, s.lightCoords);   // (the pink glow is emissive in the _aan model)
        pose.popPose();
    }

    @Override
    public AABB getRenderBoundingBox(DraaiBlock.Kern be) {
        BlockState bs = be.getBlockState();
        float r = bs.getBlock() instanceof DraaiBlock d ? d.soort.straal : 1;
        return new AABB(be.getBlockPos()).inflate(Math.max(0.5, r));
    }
}
