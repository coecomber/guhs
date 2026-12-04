package nl.juiced.guhs.feature.vadsrijk.zone10.decor.client;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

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
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import nl.juiced.guhs.feature.vadsrijk.kern.Vadsrijk;
import nl.juiced.guhs.feature.vadsrijk.zone10.Z10Ids;
import nl.juiced.guhs.feature.vadsrijk.zone10.Z10Stand;
import nl.juiced.guhs.feature.vadsrijk.zone10.Z10StandPayload;
import nl.juiced.guhs.feature.vadsrijk.zone10.decor.Z10Decor;
import nl.juiced.guhs.feature.vadsrijk.zone10.decor.Z10Wachtlampen;

/**
 * Zone 10 decor, client: what is drawn per frame, and only near it: the Gelukssteentjes laid back in De Gelukswand (21 at most, a pebble of the
 * stone of its hall, real block light; within 40 blocks) and the four watch-lamp beams of De Buitenwerken (a soft cone each, clipped on the first
 * solid block; within 96 blocks). No entities, no loops over anything but these 25 things.
 */
final class DecorTekenaar {
    static final double NIS_ZICHT = 40, LAMP_ZICHT = 96;
    /** The pebble per hall the steentje came from (1..7). */
    private static final Block[] STEEN = {Blocks.GRANITE, Blocks.PRISMARINE, Blocks.TUFF, Blocks.COBBLED_DEEPSLATE, Blocks.CALCITE, Blocks.POLISHED_ANDESITE,
            Blocks.SMOOTH_BASALT};
    private static final Map<BlockState, List<BakedQuad>[]> QUADS = new HashMap<>();

    private DecorTekenaar() {
    }

    static void vergeet() {
        QUADS.clear();
    }

    @SuppressWarnings("unchecked")
    private static List<BakedQuad>[] quads(BlockState s) {
        return QUADS.computeIfAbsent(s, st -> {
            List<BakedQuad>[] uit = new List[7];
            for (int i = 0; i < 7; i++) {
                uit[i] = new ArrayList<>();
            }
            List<BlockStateModelPart> delen = new ArrayList<>();
            Minecraft.getInstance().getModelManager().getBlockStateModelSet().get(st).collectParts(RandomSource.create(42L), delen);
            for (BlockStateModelPart deel : delen) {
                for (Direction d : Direction.values()) {
                    uit[d.ordinal()].addAll(deel.getQuads(d));
                }
                uit[6].addAll(deel.getQuads(null));
            }
            return uit;
        });
    }

    static void teken(RenderLevelStageEvent.AfterTranslucentBlocks event) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel l = mc.level;
        if (l == null || mc.player == null || !Vadsrijk.in(l)) {
            return;
        }
        Vec3 cam = event.getLevelRenderState().cameraRenderState.pos;
        PoseStack pose = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        Z10StandPayload s = Z10Stand.Client.nu();
        if (s.gelegd() != 0 && !NisSteentjes.echt() && Vec3.atCenterOf(Z10Decor.nis(11)).closerThan(cam, NIS_ZICHT)) {
            nissen(l, pose, buffers, cam, s);
        }
        float tijd = l.getGameTime() + mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        boolean stil = (s.vlaggen() >> Z10Stand.VLAGGEN.indexOf(Z10Ids.VLAG_DUIM_OM) & 1) != 0;
        boolean iets = false;
        for (int n = 1; n <= Z10Wachtlampen.AANTAL; n++) {
            Vec3 o = Z10Wachtlampen.bron(n);
            if (o == null || !o.closerThan(cam, LAMP_ZICHT)) {
                continue;
            }
            // after the raid the Pers is still: the lamps hang still and dim
            Vec3 d = Z10Wachtlampen.richting(n, stil ? 0 : tijd);
            double lengte = vrij(l, o, d);
            if (lengte < 1) {
                continue;
            }
            bundel(pose, buffers.getBuffer(RenderTypes.debugQuads()), cam, o, d, lengte, stil ? 0.45f : 1f);
            iets = true;
        }
        if (iets) {
            buffers.endBatch(RenderTypes.debugQuads());
        }
    }

    // ---- De Gelukswand ------------------------------------------------------------------------------------------------------------------
    private static void nissen(ClientLevel l, PoseStack pose, MultiBufferSource.BufferSource buffers, Vec3 cam, Z10StandPayload s) {
        RenderType type = RenderTypes.cutoutMovingBlock();
        VertexConsumer vc = buffers.getBuffer(type);
        Vector3f v = new Vector3f();
        for (int n : Z10Decor.nissen(s)) {
            BlockPos b = Z10Decor.nis(n);
            BlockState steen = STEEN[Z10Ids.halVanSteentje(n) - 1].defaultBlockState();
            int licht = LevelRenderer.getLightCoords(l, b);
            pose.pushPose();
            pose.translate(b.getX() + 0.5 - cam.x, b.getY() - cam.y, b.getZ() + 0.5 - cam.z);
            pose.mulPose(Axis.YP.rotationDegrees(n * 47 % 90));
            pose.scale(0.36f, 0.26f, 0.32f);
            pose.translate(-0.5, 0, -0.5);
            Matrix4f mat = pose.last().pose();
            List<BakedQuad>[] q = quads(steen);
            for (int i = 0; i < 7; i++) {
                for (BakedQuad quad : q[i]) {
                    Direction d = quad.direction();
                    for (int k = 0; k < 4; k++) {
                        mat.transformPosition(quad.position(k), v);
                        long uv = quad.packedUV(k);
                        vc.addVertex(v.x, v.y, v.z, 0xFFFFFFFF, UVPair.unpackU(uv), UVPair.unpackV(uv), OverlayTexture.NO_OVERLAY, licht, d.getStepX(),
                                d.getStepY(), d.getStepZ());
                    }
                }
            }
            pose.popPose();
        }
        buffers.endBatch(type);
    }

    // ---- the watch lamps ----------------------------------------------------------------------------------------------------------------
    /** How far the beam goes before the first solid block (steps of half a block; the lamp's own block skipped). */
    private static double vrij(ClientLevel l, Vec3 o, Vec3 d) {
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (double t = 0.8; t <= Z10Wachtlampen.LENGTE; t += 0.5) {
            m.set(o.x + d.x * t, o.y + d.y * t, o.z + d.z * t);
            if (!l.isLoaded(m)) {
                return t;
            }
            BlockState st = l.getBlockState(m);
            if (!st.isAir() && st.canOcclude()) {
                return t;
            }
        }
        return Z10Wachtlampen.LENGTE;
    }

    /** A cone of 8 sides from the lamp, pale and fading out (both windings). */
    private static void bundel(PoseStack pose, VertexConsumer vc, Vec3 cam, Vec3 o, Vec3 d, double lengte, float sterk) {
        Vec3 op = Math.abs(d.y) > 0.95 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
        Vec3 u = d.cross(op).normalize(), w = d.cross(u).normalize();
        float r0 = 0.14f, r1 = (float) (lengte * Math.tan(Z10Wachtlampen.HALF_HOEK));
        int a0 = (int) (95 * sterk), a1 = (int) (8 * sterk);
        int kleur = 0xEAF4FF;
        Matrix4f m = pose.last().pose();
        float ox = (float) (o.x - cam.x), oy = (float) (o.y - cam.y), oz = (float) (o.z - cam.z);
        float ex = ox + (float) (d.x * lengte), ey = oy + (float) (d.y * lengte), ez = oz + (float) (d.z * lengte);
        int zijden = 8;
        for (int i = 0; i < zijden; i++) {
            double h0 = 2 * Math.PI * i / zijden, h1 = 2 * Math.PI * (i + 1) / zijden;
            float c0 = Mth.cos((float) h0), s0 = Mth.sin((float) h0), c1 = Mth.cos((float) h1), s1 = Mth.sin((float) h1);
            float[] p0 = rand(u, w, c0, s0), p1 = rand(u, w, c1, s1);
            int bo = a0 << 24 | kleur, eo = a1 << 24 | kleur;
            vc.addVertex(m, ox + p0[0] * r0, oy + p0[1] * r0, oz + p0[2] * r0).setColor(bo);
            vc.addVertex(m, ox + p1[0] * r0, oy + p1[1] * r0, oz + p1[2] * r0).setColor(bo);
            vc.addVertex(m, ex + p1[0] * r1, ey + p1[1] * r1, ez + p1[2] * r1).setColor(eo);
            vc.addVertex(m, ex + p0[0] * r1, ey + p0[1] * r1, ez + p0[2] * r1).setColor(eo);
            vc.addVertex(m, ex + p0[0] * r1, ey + p0[1] * r1, ez + p0[2] * r1).setColor(eo);
            vc.addVertex(m, ex + p1[0] * r1, ey + p1[1] * r1, ez + p1[2] * r1).setColor(eo);
            vc.addVertex(m, ox + p1[0] * r0, oy + p1[1] * r0, oz + p1[2] * r0).setColor(bo);
            vc.addVertex(m, ox + p0[0] * r0, oy + p0[1] * r0, oz + p0[2] * r0).setColor(bo);
        }
    }

    private static float[] rand(Vec3 u, Vec3 w, float c, float s) {
        return new float[] {(float) (u.x * c + w.x * s), (float) (u.y * c + w.y * s), (float) (u.z * c + w.z * s)};
    }
}
