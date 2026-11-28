package nl.juiced.guhs.feature.vksurvival.client;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadskracht.VadsNet;
import nl.juiced.guhs.feature.vksurvival.MeterBlock;

/**
 * The Drukmeter's needle (a standalone model turned over the dial, swinging softly to its {@link MeterBlock#STAND}: 0 at
 * -135 degrees, 10 at +135, a little tremble while the net runs) and the Drukmeter-display's numbers (full bright text on its
 * pink screen: what the sources give, what the machines ask, the batteries, the state).
 */
public class MeterRenderer implements BlockEntityRenderer<MeterBlock.Kern, MeterRenderer.State> {
    private static final float SCHAAL = 1f / 100f;
    private static final int REGEL = 10;
    private static final int GOUD = 0xFFFFD27A, TEKST = 0xFFFFE6EE, GROEN = 0xFF9CFFB0, ROOD = 0xFFFF8A8A, DOF = 0xFFD8A8C0;

    record Regel(FormattedCharSequence tekst, int kleur) {
    }

    public static class State extends BlockEntityRenderState {
        boolean display;
        float yaw;
        float naald;
        final List<Regel> regels = new ArrayList<>();
    }

    private final Font font;

    public MeterRenderer(BlockEntityRendererProvider.Context context) {
        this.font = context.font();
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(MeterBlock.Kern be, State state, float partialTick, Vec3 camera,
                                   @Nullable ModelFeatureRenderer.CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(be, state, partialTick, camera, breakProgress);
        BlockState bs = be.getBlockState();
        Direction f = bs.hasProperty(MeterBlock.FACING) ? bs.getValue(MeterBlock.FACING) : Direction.NORTH;
        state.yaw = -f.toYRot() + 180;
        state.display = bs.getBlock() instanceof MeterBlock m && m.display;
        state.regels.clear();
        if (!state.display) {
            int stand = bs.hasProperty(MeterBlock.STAND) ? bs.getValue(MeterBlock.STAND) : 0;
            float doel = -135f + stand * 27f;
            if (be.naald < -500) {
                be.naald = doel;
            }
            be.naald += (doel - be.naald) * 0.08f;
            double t = be.getLevel() == null ? 0 : be.getLevel().getGameTime() + partialTick;
            state.naald = be.naald + (stand > 0 ? (float) (1.5 * Math.sin(t * 0.9) + 0.8 * Math.sin(t * 2.3)) : 0);
            return;
        }
        VadsNet.Status st = be.status();
        state.regels.add(new Regel(Component.translatable("guhs.vk.display.titel").getVisualOrderText(), GOUD));
        if (st == VadsNet.Status.LEEG) {
            state.regels.add(new Regel(Component.translatable("guhs.vk.display.los").getVisualOrderText(), DOF));
            return;
        }
        state.regels.add(new Regel(Component.translatable("guhs.vk.display.geeft", be.aanbod()).getVisualOrderText(), TEKST));
        state.regels.add(new Regel(Component.translatable("guhs.vk.display.vraagt", be.vraag()).getVisualOrderText(), TEKST));
        state.regels.add(new Regel(be.max() > 0
                ? Component.translatable("guhs.vk.display.batterij", be.buffer() * 100 / be.max()).getVisualOrderText()
                : Component.translatable("guhs.vk.display.geen_batterij").getVisualOrderText(), be.max() > 0 ? TEKST : DOF));
        String s = switch (st) {
            case DRAAIT -> "draait";
            case TE_ZWAAR -> "te_zwaar";
            case TE_GROOT -> "te_groot";
            default -> "geen_bron";
        };
        state.regels.add(new Regel(Component.translatable("guhs.vk.display." + s, Math.max(0, be.vraag() - be.aanbod())).getVisualOrderText(),
                st == VadsNet.Status.DRAAIT ? GROEN : st == VadsNet.Status.TE_ZWAAR ? ROOD : DOF));
    }

    @Override
    public void submit(State s, PoseStack pose, SubmitNodeCollector c, CameraRenderState camera) {
        pose.pushPose();
        pose.translate(0.5, 0.5, 0.5);
        if (!s.display) {
            // the model is authored facing north (dial front at z 12): turn it like the blockstate, then the needle over its middle
            pose.mulPose(Axis.YP.rotationDegrees(s.yaw));
            pose.mulPose(Axis.ZP.rotationDegrees(s.naald));
            pose.translate(-0.5, -0.5, -0.5);
            VkClient.model(pose, c, "naald", LightCoordsUtil.FULL_BRIGHT);
            pose.popPose();
            return;
        }
        // the screen's front lies at z 13 of 16 when it faces north; like the Scorebord: turn half round, step out to the front
        pose.mulPose(Axis.YP.rotationDegrees(s.yaw - 180));
        pose.translate(0, 0, -(13f / 16f - 0.5f) + 0.004f);
        pose.scale(SCHAAL, -SCHAAL, SCHAAL);
        int y = -(s.regels.size() * REGEL) / 2 + 1;
        for (Regel r : s.regels) {
            c.submitText(pose, -font.width(r.tekst()) / 2f, y, r.tekst(), false, Font.DisplayMode.POLYGON_OFFSET, LightCoordsUtil.FULL_BRIGHT,
                    r.kleur(), 0, 0);
            y += REGEL;
        }
        pose.popPose();
    }

    @Override
    public AABB getRenderBoundingBox(MeterBlock.Kern be) {
        return new AABB(be.getBlockPos()).inflate(0.2);
    }
}
