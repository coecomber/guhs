package nl.juiced.guhs.feature.vadsrijk.zone10.decor.client;

import java.util.List;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.builders.UVPair;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import nl.juiced.guhs.feature.vadsrijk.kern.Vadsrijk;
import nl.juiced.guhs.feature.vadsrijk.zone10.Z10Stand;
import nl.juiced.guhs.feature.vadsrijk.zone10.decor.Z10Wereldstand;

/**
 * Zone 10 decor (z10-afwerking), client: at night, once the smuggler's route is his (hq02), three little smuggler boats with a lantern sail a fixed
 * round over the lake of De Glimgrot (SPELEN10 10: "lichtjes op het water, decor, geen entiteit per bootje"). Drawn per frame from two block
 * models (a dark oak slab as the hull, a lantern at full light), only within 140 blocks of the lake. Six models a frame, nothing else.
 */
final class Smokkelbootjes {
    static final double ZICHT = 140;
    private static final double MEER_X = 5265, MEER_Z = -2645;
    private static final BlockState ROMP = Blocks.DARK_OAK_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM);
    private static final BlockState LAMP = Blocks.LANTERN.defaultBlockState();
    private static final int VOL_LICHT = 0xF000F0;

    private Smokkelbootjes() {
    }

    static void teken(RenderLevelStageEvent.AfterTranslucentBlocks event) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel l = mc.level;
        if (l == null || mc.player == null || !Vadsrijk.in(l)) {
            return;
        }
        Vec3 cam = event.getLevelRenderState().cameraRenderState.pos;
        if (Math.abs(cam.x - MEER_X) > ZICHT || Math.abs(cam.z - MEER_Z) > ZICHT || cam.y < 30 || cam.y > 140
                || !Z10Wereldstand.bootjes(Z10Stand.Client.nu(), l.isDarkOutside())) {
            return;
        }
        float tijd = l.getGameTime() + mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        PoseStack pose = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        RenderType type = RenderTypes.cutoutMovingBlock();
        VertexConsumer vc = buffers.getBuffer(type);
        for (int k = 0; k < Z10Wereldstand.BOOTJES; k++) {
            double[] b = Z10Wereldstand.boot(k, tijd);
            double deinen = Math.sin(tijd * 0.08 + k * 2.1) * 0.04;
            int licht = LevelRenderer.getLightCoords(l, BlockPos.containing(b[0], Z10Wereldstand.MEER_Y + 0.5, b[1]));
            pose.pushPose();
            pose.translate(b[0] - cam.x, Z10Wereldstand.MEER_Y - 0.32 + deinen - cam.y, b[1] - cam.z);
            pose.mulPose(Axis.YP.rotation((float) (Math.PI / 2 - b[2])));
            pose.pushPose();
            pose.scale(0.9f, 0.9f, 1.9f);
            pose.translate(-0.5, 0, -0.5);
            model(pose, vc, ROMP, licht);
            pose.popPose();
            pose.translate(0, 0.42, 0.15);
            pose.scale(0.55f, 0.55f, 0.55f);
            pose.translate(-0.5, 0, -0.5);
            model(pose, vc, LAMP, VOL_LICHT);
            pose.popPose();
        }
        buffers.endBatch(type);
    }

    private static void model(PoseStack pose, VertexConsumer vc, BlockState st, int licht) {
        Matrix4f mat = pose.last().pose();
        Vector3f v = new Vector3f();
        List<BakedQuad>[] q = DecorTekenaar.quads(st);
        for (int i = 0; i < 7; i++) {
            for (BakedQuad quad : q[i]) {
                Direction d = quad.direction();
                for (int k = 0; k < 4; k++) {
                    mat.transformPosition(quad.position(k), v);
                    long uv = quad.packedUV(k);
                    vc.addVertex(v.x, v.y, v.z, 0xFFFFFFFF, UVPair.unpackU(uv), UVPair.unpackV(uv), OverlayTexture.NO_OVERLAY, licht, d.getStepX(), d.getStepY(),
                            d.getStepZ());
                }
            }
        }
    }
}
