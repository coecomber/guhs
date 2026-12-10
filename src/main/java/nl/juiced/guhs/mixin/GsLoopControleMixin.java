package nl.juiced.guhs.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.guhscape.kern.GsKern;

/**
 * 1.14 Guhscape (loop fix): inside Guhscape the guh walks the tile grid at a steady pace (the server decides the tiles, the
 * client glides between them), so its position moves smoothly THROUGH the edge of a stair or slab. The vanilla movement check
 * saw that as "colliding with something new" (the box dips into the next step for a moment) and sent the player back with a
 * teleport, every tick, all the way up a stair: the screen shook. Inside Guhscape the server takes the position as it is (the
 * same as for a player without physics); the game's logic never uses it anyway (it uses the logical tile, {@code GsLoper.tile}).
 * The "moved too quickly" check before this still applies.
 */
@Mixin(ServerGamePacketListenerImpl.class)
public abstract class GsLoopControleMixin {
    @Shadow
    public ServerPlayer player;

    /** The server's own replay of the move: without collisions in Guhscape (so no "moved wrongly"). */
    @Redirect(method = "handleMovePlayer", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/level/ServerPlayer;move(Lnet/minecraft/world/entity/MoverType;Lnet/minecraft/world/phys/Vec3;)V"))
    private void guhs$gsVrijBewegen(ServerPlayer p, MoverType type, Vec3 delta) {
        if (GsKern.isInGuhscape(p)) {
            p.setPos(p.getX() + delta.x, p.getY() + delta.y, p.getZ() + delta.z);
        } else {
            p.move(type, delta);
        }
    }

    /** "No physics" for the acceptance test in Guhscape: no teleport back when the box touches a step. */
    @Redirect(method = "handleMovePlayer", at = @At(value = "FIELD", target = "Lnet/minecraft/server/level/ServerPlayer;noPhysics:Z",
            opcode = org.objectweb.asm.Opcodes.GETFIELD))
    private boolean guhs$gsGeenTerugzetten(ServerPlayer p) {
        return p.noPhysics || GsKern.isInGuhscape(p);
    }
}
