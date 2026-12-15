package nl.juiced.guhs.mixin.client;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.Entity;
import nl.juiced.guhs.feature.guhscape.wereldbeeld.client.GsDaken;

/**
 * Guhscape golf 3 (wereldbeeld), daken verbergen: a creature standing on a hidden floor (above your storey) is not drawn either.
 * Your own guh never is hidden.
 */
@Mixin(EntityRenderDispatcher.class)
public abstract class GsDakenEntityMixin {
    @Inject(method = "shouldRender", at = @At("HEAD"), cancellable = true)
    private <E extends Entity> void guhs$bovenEtage(E entity, Frustum culler, double camX, double camY, double camZ,
            CallbackInfoReturnable<Boolean> cir) {
        if (GsDaken.sig() != 0 && GsDaken.entityVerborgen(entity)) {
            cir.setReturnValue(false);
        }
    }
}
