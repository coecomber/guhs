package nl.juiced.guhs.feature.vksurvival.client;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import org.joml.Matrix4f;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.feature.vksurvival.MastBlock;
import nl.juiced.guhs.feature.vksurvival.VkKnoopBlock;

/**
 * The Vadskabels between masts: each cable is drawn once (by the mast with the lower position key), from insulator to
 * insulator, sagging like a real cable (a parabola, about 3 % of its length in the middle), copper when its net stands
 * still, glowing pink while it runs. Two crossed flat strips per segment, so it reads from every side.
 */
public class MastRenderer implements BlockEntityRenderer<MastBlock.Kern, MastRenderer.State> {
    private static final Identifier KOPER = Guhs.id("textures/entity/vk_kabel.png");
    private static final Identifier ROZE = Guhs.id("textures/entity/vk_kabel_aan.png");
    /** Where the cable hangs on the mast (block coordinates). */
    private static final Vec3 OOG = new Vec3(0.5, 0.92, 0.5);

    public static class State extends BlockEntityRenderState {
        final List<Vec3> naar = new ArrayList<>();
        boolean aan;
    }

    public MastRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(MastBlock.Kern be, State state, float partialTick, Vec3 camera,
                                   @Nullable ModelFeatureRenderer.CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(be, state, partialTick, camera, breakProgress);
        BlockState bs = be.getBlockState();
        state.aan = bs.hasProperty(VkKnoopBlock.AAN) && bs.getValue(VkKnoopBlock.AAN);
        state.naar.clear();
        BlockPos hier = be.getBlockPos();
        for (BlockPos p : be.kabels()) {
            if (p.asLong() > hier.asLong()) {
                state.naar.add(Vec3.atLowerCornerOf(p.subtract(hier)).add(OOG));
            }
        }
    }

    @Override
    public void submit(State s, PoseStack pose, SubmitNodeCollector c, CameraRenderState camera) {
        if (s.naar.isEmpty()) {
            return;
        }
        int licht = s.aan ? LightCoordsUtil.FULL_BRIGHT : s.lightCoords;
        c.submitCustomGeometry(pose, RenderTypes.entityCutout(s.aan ? ROZE : KOPER), (last, vc) -> {
            for (Vec3 b : s.naar) {
                kabel(OOG, b, vc, last, licht);
            }
        });
    }

    private static void kabel(Vec3 a, Vec3 b, VertexConsumer vc, PoseStack.Pose last, int licht) {
        Matrix4f m = last.pose();
        Vec3 d = b.subtract(a);
        double len = d.length();
        if (len < 0.1) {
            return;
        }
        double zak = 0.03 * len + 0.1;
        Vec3 zij = new Vec3(-d.z, 0, d.x);
        zij = zij.lengthSqr() < 1e-6 ? new Vec3(0.04, 0, 0) : zij.normalize().scale(0.04);
        Vec3 op = new Vec3(0, 0.04, 0);
        int n = Math.max(8, (int) Math.ceil(len / 1.5));
        for (int k = 0; k < n; k++) {
            double f0 = (double) k / n, f1 = (double) (k + 1) / n;
            Vec3 p0 = a.add(d.scale(f0)).subtract(0, 4 * zak * f0 * (1 - f0), 0);
            Vec3 p1 = a.add(d.scale(f1)).subtract(0, 4 * zak * f1 * (1 - f1), 0);
            quad(vc, m, last, p0.add(zij), p0.subtract(zij), p1.subtract(zij), p1.add(zij), 0, 1, licht);
            quad(vc, m, last, p0.add(op), p0.subtract(op), p1.subtract(op), p1.add(op), 0, 1, licht);
        }
    }

    private static void quad(VertexConsumer vc, Matrix4f m, PoseStack.Pose last, Vec3 a, Vec3 b, Vec3 c, Vec3 d, float u0, float u1, int licht) {
        punt(vc, m, last, a, u0, 0, licht);
        punt(vc, m, last, b, u0, 1, licht);
        punt(vc, m, last, c, u1, 1, licht);
        punt(vc, m, last, d, u1, 0, licht);
        // (the back side, so the strip shows from both sides)
        punt(vc, m, last, d, u1, 0, licht);
        punt(vc, m, last, c, u1, 1, licht);
        punt(vc, m, last, b, u0, 1, licht);
        punt(vc, m, last, a, u0, 0, licht);
    }

    private static void punt(VertexConsumer vc, Matrix4f m, PoseStack.Pose last, Vec3 p, float u, float v, int licht) {
        vc.addVertex(m, (float) p.x, (float) p.y, (float) p.z).setColor(255, 255, 255, 255).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(licht).setNormal(last, 0, 1, 0);
    }

    @Override
    public AABB getRenderBoundingBox(MastBlock.Kern be) {
        AABB box = new AABB(be.getBlockPos());
        for (BlockPos p : be.kabels()) {
            box = box.minmax(new AABB(p));
        }
        return box.inflate(1.5);
    }

    @Override
    public int getViewDistance() {
        return 128;
    }
}
