package nl.juiced.guhs.mixin.client;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.KeyEvent;
import nl.juiced.guhs.feature.guhscape.client.instellingen.GsFToetsen;

/**
 * 1.14 Guhscape (golf 3, instellingen): the F-keys of the side panel (F1 inventaris, F2 gebeden, F3 spreuken, F4 uitrusting by
 * default) are taken before Minecraft's own F-key functions see them, only while you play Guhscape. Shift + F-key, or the setting
 * "F-toetsen van Guhscape" off, gives the vanilla functions back (see {@link GsFToetsen}).
 */
@Mixin(KeyboardHandler.class)
public abstract class GsToetsMixin {
    @Inject(method = "keyPress", at = @At("HEAD"), cancellable = true)
    private void guhs$guhscapeFToetsen(long handle, int action, KeyEvent event, CallbackInfo ci) {
        if (handle == Minecraft.getInstance().getWindow().handle() && GsFToetsen.vang(action, event)) {
            ci.cancel();
        }
    }
}
