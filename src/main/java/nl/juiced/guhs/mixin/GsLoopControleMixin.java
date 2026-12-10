package nl.juiced.guhs.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.util.Mth;
import nl.juiced.guhs.feature.guhscape.kern.GsKern;

/**
 * 1.14 Guhscape (loop fix): inside Guhscape the SERVER moves the player (smoothly along the tiles of the logical path, every
 * server tick: {@code GsTick.schuif}), as MECHANIEK.md 18.1 says; the position in the client's move packets is ignored there,
 * only its rotation (where the guh faces) is taken.
 * <p>Before, the client's own (smooth) position was checked by the vanilla movement check: on every stair or slab the player's
 * box dips into the next step for a moment, the server saw "colliding with something new" and teleported the player back, up
 * to every client tick all the way up a stair: the whole screen shook (measured: 66 corrections on one walk through
 * Knabbelstede). And because the client's packets arrive 0, 1 or 2 per server tick, other players saw the guh jerk too.
 */
@Mixin(ServerGamePacketListenerImpl.class)
public abstract class GsLoopControleMixin {
    @Shadow
    public ServerPlayer player;

    @Inject(method = "handleMovePlayer", at = @At("HEAD"), cancellable = true)
    private void guhs$gsAlleenDraaien(ServerboundMovePlayerPacket packet, CallbackInfo ci) {
        ServerPlayer p = this.player;
        if (p == null || !GsKern.isInGuhscape(p) || !p.level().getServer().isSameThread() || p.isPassenger()) {
            return;   // (off the server thread vanilla first hands the packet over to it; then this runs again)
        }
        if (packet.hasRotation()) {
            float y = packet.getYRot(p.getYRot()), x = packet.getXRot(p.getXRot());
            if (Float.isFinite(y) && Float.isFinite(x)) {
                p.absSnapRotationTo(Mth.wrapDegrees(y), Mth.wrapDegrees(x));
            }
        }
        // (vanilla moves the player's chunk tickets here; after a teleport only this follows the new spot: keep doing it)
        p.level().getChunkSource().move(p);
        ci.cancel();
    }
}
