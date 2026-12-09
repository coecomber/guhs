package nl.juiced.guhs.mixin.client;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.client.MouseHandler;
import nl.juiced.guhs.feature.guhscape.client.GsInvoer;

/**
 * 1.14 Guhscape: the mouse stays free there (a cursor to point and click with). The game grabs the mouse whenever no screen is
 * open (closing the chat, clicking in the window); inside Guhscape that grab simply does not happen, so the cursor never jumps.
 */
@Mixin(MouseHandler.class)
public abstract class GsMuisMixin {
    @Inject(method = "grabMouse", at = @At("HEAD"), cancellable = true)
    private void guhs$guhscapeVrijeMuis(CallbackInfo ci) {
        if (GsInvoer.muisVrij()) {
            ci.cancel();
        }
    }
}
