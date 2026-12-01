package nl.juiced.guhs.feature.vadsrijk.zone8.rijdieren;

import java.util.List;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import nl.juiced.guhs.entity.GuhClothes;
import nl.juiced.guhs.entity.GuhVariant;
import nl.juiced.guhs.feature.vadsrijk.npc.RijkGuh;

/**
 * Zone 8: a guh in a game (vr_z8_ruiter): an opponent on his joust horse, a bot in his soapbox, a chicken-guh on the track. Dressed with
 * clothes that already exist; no goals, never hurt, never saved, gone with its game.
 */
public class RuiterEntity extends RijkGuh {
    /** Who sees it (default: everyone). */
    public java.util.function.Predicate<net.minecraft.server.level.ServerPlayer> zichtbaar = p -> true;

    public RuiterEntity(EntityType<? extends TamableAnimal> type, Level level) {
        super(type, level);
    }

    @javax.annotation.Nullable
    public static RuiterEntity maak(ServerLevel sl, GuhVariant variant, List<GuhClothes> kleren, @javax.annotation.Nullable Component naam) {
        RuiterEntity r = Z8RijdierenRegistry.RUITER.get().create(sl, EntitySpawnReason.EVENT);
        if (r == null) {
            return null;
        }
        r.setVariant(variant);
        for (GuhClothes c : kleren) {
            r.wear(c);
        }
        if (naam != null) {
            r.setCustomName(naam);
            r.setCustomNameVisible(true);
        }
        r.setOrderedToSit(true);
        r.setInSittingPose(true);
        return r;
    }

    @Override
    protected void registerGoals() {
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        return InteractionResult.PASS;
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        return false;
    }

    @Override
    public boolean isInvulnerableTo(ServerLevel level, DamageSource source) {
        return true;
    }

    @Override
    public boolean broadcastToPlayer(net.minecraft.server.level.ServerPlayer p) {
        return super.broadcastToPlayer(p) && zichtbaar.test(p);
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public void checkDespawn() {
    }
}
