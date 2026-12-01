package nl.juiced.guhs.feature.vadsrijk.zone8.rijdieren.client;

import java.util.function.BiConsumer;

import javax.annotation.Nullable;

import com.geckolib.cache.model.GeoBone;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.base.GeoRenderer;
import com.geckolib.renderer.base.PerBoneRender;
import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.renderer.layer.GeoRenderLayer;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import nl.juiced.guhs.feature.vadsrijk.economie.RijdierEntity;
import nl.juiced.guhs.feature.vadsrijk.zone8.rijdieren.Z8RijdierenRegistry;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.steekspel.SteekpaardEntity;

/**
 * Zone 8, the joust: the cushion lance on the rider's right side (pointing where he aims) and his shield on the left, low, middle or high:
 * drawn on the horse's saddle bone (whose pivot is the same for every coat; the pony's is lower, so all heights are from the saddle).
 */
final class SteekLaag extends GeoRenderLayer<RijdierEntity, Void, LivingEntityRenderState> {
    private record Staat(float yaw, float pitch, float schild, ItemStackRenderState lans, ItemStackRenderState bord) {
    }

    private static final DataTicket<Staat> STAAT = DataTicket.create("guhs_z8_steek_laag", Staat.class);
    @Nullable
    private ItemStack lans, schild;

    SteekLaag(GeoRenderer<RijdierEntity, Void, LivingEntityRenderState> renderer) {
        super(renderer);
    }

    @Override
    public void addRenderData(RijdierEntity r, @Nullable Void related, LivingEntityRenderState state, float partialTick) {
        if (!(r instanceof SteekpaardEntity s)) {
            return;
        }
        if (lans == null) {
            lans = new ItemStack(Z8RijdierenRegistry.LANS.get());
            schild = new ItemStack(Z8RijdierenRegistry.STEEKSCHILD.get());
        }
        ItemStackRenderState a = new ItemStackRenderState(), b = new ItemStackRenderState();
        Minecraft.getInstance().getItemModelResolver().updateForTopItem(a, lans, ItemDisplayContext.FIXED, r.level(), r, r.getId());
        Minecraft.getInstance().getItemModelResolver().updateForTopItem(b, schild, ItemDisplayContext.FIXED, r.level(), r, r.getId());
        state.addGeckolibData(STAAT, new Staat(Mth.lerp(partialTick, s.lansYawO, s.lansYaw), Mth.lerp(partialTick, s.lansPitchO, s.lansPitch),
                Mth.lerp(partialTick, s.schildZichtO, s.schildZicht), a, b));
    }

    @Override
    public void addPerBoneRender(RenderPassInfo<LivingEntityRenderState> info, BiConsumer<GeoBone, PerBoneRender<LivingEntityRenderState>> consumer) {
        Staat st = info.getGeckolibData(STAAT);
        if (st == null || !info.willRender()) {
            return;
        }
        info.model().getBone("zadel").ifPresent(bot -> consumer.accept(bot, (pass, bone, c) -> {
            PoseStack pose = pass.poseStack();
            pose.pushPose();
            pose.translate(0.55f, 0.75f, -0.1f);   // the rider's right hand (model x is mirrored in-game)
            pose.mulPose(Axis.YP.rotationDegrees(-st.yaw()));
            pose.mulPose(Axis.XP.rotationDegrees(st.pitch()));
            pose.translate(0, 0, -1.0f);   // (the item's middle is 16 pixels in front of the grip)
            st.lans().submit(pose, c, pass.packedLight(), OverlayTexture.NO_OVERLAY, pass.renderState().outlineColor);
            pose.popPose();
            pose.pushPose();
            pose.translate(-0.62f, 0.05f + st.schild() * 0.55f, -0.55f);
            pose.mulPose(Axis.YP.rotationDegrees(24));
            pose.scale(1.25f, 1.25f, 1.25f);
            st.bord().submit(pose, c, pass.packedLight(), OverlayTexture.NO_OVERLAY, pass.renderState().outlineColor);
            pose.popPose();
        }));
    }
}
