package nl.juiced.guhs.feature.vadsrijk.zone8.spelen.taart;

import java.util.function.Predicate;

import javax.annotation.Nullable;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import nl.juiced.guhs.feature.vadsrijk.npc.RijkGuh;

/**
 * A cake knight (vr_z8_taartridder): a guh in armour that fills an empty place in the cake fight. No brain of its own: the match moves it
 * along {@link TaartKaart}. Never hurt, never saved; not a VadsrijkMob, so no xp, loot or cheer-ups hang on it.
 */
public class Taartridder extends RijkGuh {
    /** Server: who sees it (null = everyone): the Das's knights look different before and after the reveal. */
    @Nullable
    Predicate<ServerPlayer> ziet;

    public Taartridder(EntityType<? extends TamableAnimal> type, Level level) {
        super(type, level);
        setNoAi(true);
        setNoGravity(true);
        this.noPhysics = true;
    }

    @Override
    protected void registerGoals() {
    }

    @Override
    public boolean broadcastToPlayer(ServerPlayer player) {
        return ziet == null || ziet.test(player);
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        return InteractionResult.PASS;
    }

    @Override
    public void checkDespawn() {
    }
}
