package nl.juiced.guhs.feature.vksurvival.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.util.LightCoordsUtil;
import nl.juiced.guhs.feature.vksurvival.LiftkooiEntity;

/** The Vadslift cage: the copper cage model (models/block/vk/liftkooi) with its pink lamp drawn full bright. */
public class LiftkooiRenderer extends EntityRenderer<LiftkooiEntity, EntityRenderState> {
    public LiftkooiRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0f;
    }

    @Override
    public EntityRenderState createRenderState() {
        return new EntityRenderState();
    }

    @Override
    public void submit(EntityRenderState state, PoseStack pose, SubmitNodeCollector c, CameraRenderState camera) {
        pose.pushPose();
        pose.translate(-0.5, 0, -0.5);
        VkClient.model(pose, c, "liftkooi", state.lightCoords);
        VkClient.model(pose, c, "liftkooi_lamp", LightCoordsUtil.FULL_BRIGHT);
        pose.popPose();
        super.submit(state, pose, c, camera);
    }
}
