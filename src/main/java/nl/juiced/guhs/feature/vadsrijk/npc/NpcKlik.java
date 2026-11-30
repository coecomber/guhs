package nl.juiced.guhs.feature.vadsrijk.npc;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.VegetationBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import nl.juiced.guhs.feature.vadsrijk.kern.Vadsrijk;

/**
 * 1.11.4 (Luc, "Flesjestijd": Njegje sits in the grass and cannot be clicked): nobody can break a plant in Het Vadsrijk, so an NPC that
 * stands in or just behind grass, a flower or a bush could never be clicked. A right-click on a plant with an NPC guh on the line of sight
 * behind it is a click on that NPC. Runs on both sides (the client only needs the success, so it does not also use the held item); the
 * lowest priority, so a click another rule handles (a harvest spot, a find) stays that.
 */
public final class NpcKlik {
    /** How much wider than its body an NPC may be hit (a baby guh is tiny). */
    public static final double MARGE = 0.2;

    private NpcKlik() {
    }

    static void klik(PlayerInteractEvent.RightClickBlock e) {
        if (!Vadsrijk.in(e.getEntity())) {
            return;
        }
        RijkGuh g = achter(e.getEntity(), e.getPos());
        if (g == null) {
            return;
        }
        e.setCanceled(true);
        e.setCancellationResult(InteractionResult.SUCCESS);
        if (e.getHand() == InteractionHand.MAIN_HAND) {
            e.getEntity().interactOn(g, e.getHand(), g.getBoundingBox().getCenter().subtract(g.position()));
        }
    }

    /** Grass, flowers, bushes, vines, leaves: nothing a click does anything with. */
    static boolean plant(BlockState s) {
        return s.getBlock() instanceof VegetationBlock || s.canBeReplaced() && !s.isAir() || s.is(BlockTags.FLOWERS) || s.is(BlockTags.LEAVES);
    }

    /** The NPC guh the player looks at through the plant at {@code pos}, or null (not a plant, nobody there, or a wall in between). */
    @Nullable
    public static RijkGuh achter(Player p, BlockPos pos) {
        Level level = p.level();
        if (!plant(level.getBlockState(pos))) {
            return null;
        }
        Vec3 oog = p.getEyePosition();
        double reik = p.entityInteractionRange();
        Vec3 eind = oog.add(p.getViewVector(1f).scale(reik));
        RijkGuh best = null;
        double bd = Double.MAX_VALUE;
        for (RijkGuh g : level.getEntitiesOfClass(RijkGuh.class, new AABB(oog, eind).inflate(1), RijkGuh::isAlive)) {
            AABB doos = g.getBoundingBox().inflate(MARGE);
            Vec3 raak = doos.contains(oog) ? oog : doos.clip(oog, eind).orElse(null);
            if (raak == null) {
                continue;
            }
            double d = raak.distanceToSqr(oog);
            if (d >= bd) {
                continue;
            }
            BlockHitResult muur = level.clip(new ClipContext(oog, raak, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
            if (muur.getType() != HitResult.Type.MISS && !(muur.getBlockPos().equals(pos) && doos.intersects(new AABB(pos)))) {
                continue;   // (a real wall; only the bush it sits in itself does not count)
            }
            best = g;
            bd = d;
        }
        return best;
    }
}
