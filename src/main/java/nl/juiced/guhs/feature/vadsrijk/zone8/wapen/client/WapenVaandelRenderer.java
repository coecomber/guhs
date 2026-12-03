package nl.juiced.guhs.feature.vadsrijk.zone8.wapen.client;

import java.util.UUID;

import javax.annotation.Nullable;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.feature.vadsrijk.zone8.wapen.WapenVaandelBlok;
import nl.juiced.guhs.feature.vadsrijk.zone8.wapen.WapenVaandelBlok.Soort;
import nl.juiced.guhs.feature.vadsrijk.zone8.wapen.Z8Wapens;

/**
 * Draws a {@link WapenVaandelBlok}, per viewer: a rod (or a pole), a cloth in the two main colours of the arms that sways a little (but
 * never lifts), and the arms on it, on both sides. Whose: see {@link #van}; nobody's = only the rod. Not beyond 64 blocks.
 */
public class WapenVaandelRenderer implements BlockEntityRenderer<WapenVaandelBlok.Leeg, WapenVaandelRenderer.State> {
    /** 64 x 64: white cloth (0,0 40x64), dark wood (40,0 12x64), gold (52,0 12x64). */
    private static final Identifier TEX = Guhs.id("textures/entity/vr_z8_wapenvaandel.png");
    private static final float[] DOEK = {0, 0, 40 / 64f, 1}, HOUT = {40 / 64f, 0, 52 / 64f, 1}, GOUD = {52 / 64f, 0, 1, 12 / 64f};
    private static final int STROKEN = 6;

    public static class State extends BlockEntityRenderState {
        Soort soort = Soort.ZAAL;
        float draai, tijd;
        @Nullable
        WapenCache.Beeld beeld;
    }

    public WapenVaandelRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public AABB getRenderBoundingBox(WapenVaandelBlok.Leeg be) {
        return new AABB(be.getBlockPos()).inflate(0.5, 2.2, 0.5);
    }

    /** Whose arms hang here for this viewer, or null: your own (gate: knighted; hall: hung by you; mole: they came up), or the n-th knight's. */
    @Nullable
    private static UUID van(WapenVaandelBlok.Leeg be, BlockState s) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return null;
        }
        boolean jij = switch (s.getValue(WapenVaandelBlok.SOORT)) {
            case POORT -> (WapenCache.staat().poorten() & bit(be)) != 0;
            case ZAAL -> (WapenCache.staat().zalen() & bit(be)) != 0;
            case MOL -> (WapenCache.staat().poorten() & Z8Wapens.MOL) != 0;
            case EER -> false;
        };
        return s.getValue(WapenVaandelBlok.SOORT) == Soort.EER ? WapenCache.ridder(s.getValue(WapenVaandelBlok.NUMMER)) : jij ? mc.player.getUUID() : null;
    }

    private static int bit(WapenVaandelBlok.Leeg be) {
        return 1 << Z8Wapens.ORDES.indexOf(Z8Wapens.orde(be.getBlockPos()));
    }

    @Override
    public void extractRenderState(WapenVaandelBlok.Leeg be, State state, float partialTick, Vec3 camera,
            @Nullable ModelFeatureRenderer.CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(be, state, partialTick, camera, breakProgress);
        BlockState s = be.getBlockState();
        if (!(s.getBlock() instanceof WapenVaandelBlok)) {
            return;
        }
        state.soort = s.getValue(WapenVaandelBlok.SOORT);
        state.draai = -s.getValue(WapenVaandelBlok.ROTATIE) * 22.5f;
        state.tijd = be.getLevel() == null ? 0 : (be.getLevel().getGameTime() % 24000L) + partialTick + (be.getBlockPos().hashCode() & 63);
        state.beeld = WapenCache.beeld(van(be, s));
    }

    /** Local space: the cloth hangs in the x/y plane, its front looks to +z (south). */
    @Override
    public void submit(State s, PoseStack pose, SubmitNodeCollector c, CameraRenderState camera) {
        pose.pushPose();
        pose.translate(0.5, 0, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(s.draai));
        if (s.soort == Soort.MOL) {
            pose.scale(0.3f, 0.3f, 0.3f);
        }
        boolean paal = s.soort == Soort.EER || s.soort == Soort.MOL;
        float top = paal ? 2.45f : 0.92f, z = paal ? 0.06f : -0.36f, b = 0.46f, h = 1.75f;
        int licht = s.lightCoords;
        c.submitCustomGeometry(pose, RenderTypes.entityCutout(TEX), (p, vc) -> {
            balk(vc, p, -0.56f, top - 0.04f, z - 0.04f, 0.56f, top + 0.04f, z + 0.04f, HOUT, licht);
            balk(vc, p, -0.64f, top - 0.07f, z - 0.07f, -0.55f, top + 0.07f, z + 0.07f, GOUD, licht);
            balk(vc, p, 0.55f, top - 0.07f, z - 0.07f, 0.64f, top + 0.07f, z + 0.07f, GOUD, licht);
            if (paal) {
                balk(vc, p, -0.05f, 0, -0.06f, 0.05f, top + 0.2f, 0.04f, HOUT, licht);
                balk(vc, p, -0.09f, top + 0.2f, -0.1f, 0.09f, top + 0.36f, 0.08f, GOUD, licht);
            }
        });
        WapenCache.Beeld w = s.beeld;
        if (w == null && s.soort == Soort.ZAAL) {   // 1.12.4 (Luc): an empty hall banner is a blank cloth, so you see what to click
            float t = s.tijd;
            c.submitCustomGeometry(pose, RenderTypes.entityCutout(TEX), (p, vc) -> doek(vc, p, b, top, h, z, t, 0f, 1f, 0, 1, 0xFFEDE6D6, licht, 0, DOEK));
        }
        if (w != null) {
            float t = s.tijd;
            c.submitCustomGeometry(pose, RenderTypes.entityCutout(TEX), (p, vc) -> {
                doek(vc, p, b, top, h, z, t, 0f, 1f, 0, 1, 0xFF000000 | w.kleur2(), licht, 0, DOEK);
                doek(vc, p, b - 0.06f, top, h, z, t, 0f, 1f, 0, 0.97f, 0xFF000000 | w.kleur1(), licht, 0.004f, DOEK);
            });
            c.submitCustomGeometry(pose, RenderTypes.entityCutout(w.wapen()),
                    (p, vc) -> doek(vc, p, 0.38f, top, h, z, t, 0f, 1f, 0.2f, 0.2f + 0.76f / h, -1, licht, 0.009f, new float[]{0, 0, 1, 1}));
        }
        pose.popPose();
    }

    /** How far the cloth swings out at f (0 = the rod, 1 = the hem). */
    private static float zwaai(float f, float t) {
        return f * f * 0.05f * Mth.sin(t * 0.05f) + f * 0.02f * Mth.sin(t * 0.11f + f * 4);
    }

    /** A piece of the cloth, from f0 to f1 down it, on both sides ({@code voor} = how far in front of the plain cloth). */
    private static void doek(VertexConsumer vc, PoseStack.Pose p, float b, float top, float h, float z, float t, float u0, float u1, float f0, float f1, int kleur,
            int licht, float voor, float[] uv) {
        for (int kant = -1; kant <= 1; kant += 2) {
            for (int i = 0; i < STROKEN; i++) {
                float a = f0 + (f1 - f0) * i / STROKEN, e = f0 + (f1 - f0) * (i + 1) / STROKEN;
                float va = uv[1] + (uv[3] - uv[1]) * i / STROKEN, ve = uv[1] + (uv[3] - uv[1]) * (i + 1) / STROKEN;
                float za = z + zwaai(a, t) + kant * (voor + 0.002f), ze = z + zwaai(e, t) + kant * (voor + 0.002f);
                // seen from the front (+z): left is -x; from the back: left is +x
                float l = -b * kant;
                v(vc, p, l, top - h * a, za, uv[0], va, 0, 0, kant, kleur, licht);
                v(vc, p, l, top - h * e, ze, uv[0], ve, 0, 0, kant, kleur, licht);
                v(vc, p, -l, top - h * e, ze, uv[2], ve, 0, 0, kant, kleur, licht);
                v(vc, p, -l, top - h * a, za, uv[2], va, 0, 0, kant, kleur, licht);
            }
        }
    }

    static void balk(VertexConsumer vc, PoseStack.Pose p, float x0, float y0, float z0, float x1, float y1, float z1, float[] uv, int licht) {
        vlak(vc, p, new float[][]{{x0, y1, z1}, {x0, y0, z1}, {x1, y0, z1}, {x1, y1, z1}}, uv, 0, 0, 1, licht);
        vlak(vc, p, new float[][]{{x1, y1, z0}, {x1, y0, z0}, {x0, y0, z0}, {x0, y1, z0}}, uv, 0, 0, -1, licht);
        vlak(vc, p, new float[][]{{x1, y1, z1}, {x1, y0, z1}, {x1, y0, z0}, {x1, y1, z0}}, uv, 1, 0, 0, licht);
        vlak(vc, p, new float[][]{{x0, y1, z0}, {x0, y0, z0}, {x0, y0, z1}, {x0, y1, z1}}, uv, -1, 0, 0, licht);
        vlak(vc, p, new float[][]{{x0, y1, z0}, {x0, y1, z1}, {x1, y1, z1}, {x1, y1, z0}}, uv, 0, 1, 0, licht);
        vlak(vc, p, new float[][]{{x0, y0, z1}, {x0, y0, z0}, {x1, y0, z0}, {x1, y0, z1}}, uv, 0, -1, 0, licht);
    }

    private static void vlak(VertexConsumer vc, PoseStack.Pose p, float[][] h, float[] uv, int nx, int ny, int nz, int licht) {
        float[] us = {uv[0], uv[0], uv[2], uv[2]}, vs = {uv[1], uv[3], uv[3], uv[1]};
        for (int i = 0; i < 4; i++) {
            v(vc, p, h[i][0], h[i][1], h[i][2], us[i], vs[i], nx, ny, nz, -1, licht);
        }
    }

    static void v(VertexConsumer vc, PoseStack.Pose p, float x, float y, float z, float u, float v, int nx, int ny, int nz, int kleur, int licht) {
        vc.addVertex(p, x, y, z).setColor(kleur).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(licht).setNormal(p, nx, ny, nz);
    }
}
