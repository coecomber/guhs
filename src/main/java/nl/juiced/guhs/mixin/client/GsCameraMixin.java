package nl.juiced.guhs.mixin.client;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.client.Camera;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import nl.juiced.guhs.feature.guhscape.client.camera.GsCamera;

/**
 * 1.14 Guhscape: the point-and-click camera. After the game worked out its own camera ({@code alignWithEntity}), a player in
 * Guhscape gets {@link GsCamera#stand}: from above at an angle, orbiting the guh, never pulled in by blocks. The walk bob is off
 * there (it would shake the whole picture and the clicks). The near clip plane moves out a little ({@link GsCamera#nabij}) so the
 * camera never shows the inside of the leaves when you zoom in under a tree.
 */
@Mixin(Camera.class)
public abstract class GsCameraMixin {
    @Shadow
    private boolean detached;

    @Shadow
    protected abstract void setRotation(float yRot, float xRot, float roll);

    @Shadow
    protected abstract void setPosition(double x, double y, double z);

    @Inject(method = "alignWithEntity", at = @At("TAIL"))
    private void guhs$guhscapeCamera(float partialTicks, CallbackInfo ci) {
        GsCamera.Stand stand = GsCamera.stand(partialTicks);
        if (stand != null) {
            this.setRotation(stand.yaw(), stand.pitch(), 0f);
            this.setPosition(stand.x(), stand.y(), stand.z());
            this.detached = true;
        }
    }

    @Inject(method = "extractRenderState", at = @At("TAIL"))
    private void guhs$guhscapeGeenBob(CameraRenderState cameraState, float partialTicks, CallbackInfo ci) {
        if (GsCamera.actief()) {
            cameraState.entityRenderState.bob = 0f;
        }
    }

    @ModifyArg(method = "update", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Camera;setupPerspective(FFFFF)V"), index = 0)
    private float guhs$guhscapeNabij(float zNear) {
        return GsCamera.nabij(zNear);
    }
}
