package nl.juiced.guhs.feature.vadsrijk.piep.leven.client;

import com.mojang.math.Axis;

import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.Items;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import nl.juiced.guhs.client.GuhRenderFrame;
import nl.juiced.guhs.client.GuhRenderer;
import nl.juiced.guhs.entity.GuhEntity;
import nl.juiced.guhs.feature.vadsrijk.piep.leven.PpKijker;
import nl.juiced.guhs.feature.vadsrijk.piep.leven.PpRegistry;

/** Het Piep Paradijs, slice leven, the client: the mouse and Blub NPCs, the spyglass of the guh outside. */
public final class PpLevenClient {
    private PpLevenClient() {
    }

    public static void init(IEventBus modBus) {
        modBus.addListener((EntityRenderersEvent.RegisterRenderers e) -> {
            e.registerEntityRenderer(PpRegistry.MUIS.get(), c -> new PpNpcRenderer(c, false));
            e.registerEntityRenderer(PpRegistry.BLUB.get(), c -> new PpNpcRenderer(c, true));
            e.registerEntityRenderer(PpRegistry.KIJKER.get(), GuhRenderer::new);
        });
        GuhRenderer.hook((guh, pt, frame) -> {   // the spyglass of the guh in front of the hidden entrance
            if (guh instanceof PpKijker && guh.getMainHandItem().is(Items.SPYGLASS) && !guh.isInvisible()) {
                verrekijker(guh, guh.isUsingItem(), pt, frame);
            }
        });
    }

    /** Up: in front of an eye, pointing where he looks; down: held upright against his chest. */
    private static void verrekijker(GuhEntity guh, boolean omhoog, float pt, GuhRenderFrame frame) {
        float s = guh.getScale(), yaw = Mth.rotLerp(pt, guh.yHeadRotO, guh.yHeadRot), pitch = Mth.lerp(pt, guh.xRotO, guh.getXRot());
        float t = guh.tickCount + pt;
        ItemStackRenderState item = GuhRenderer.itemState(guh.getMainHandItem(), ItemDisplayContext.NONE, guh);
        frame.extra((pose, collector, light) -> {
            pose.mulPose(Axis.YP.rotationDegrees(180f - yaw));
            pose.scale(s, s, s);
            if (omhoog) {
                pose.translate(0.2, 0.56 + Math.sin(t * 0.1) * 0.008, -1.08);
                pose.mulPose(Axis.XP.rotationDegrees(90f - pitch));
                pose.scale(1.15f, 1.15f, 1.15f);
            } else {
                pose.translate(0.3, 0.3, -0.86);
                pose.mulPose(Axis.XP.rotationDegrees(18f));
                pose.mulPose(Axis.ZP.rotationDegrees(-12f));
            }
            item.submit(pose, collector, light, OverlayTexture.NO_OVERLAY, 0);
        });
    }
}
