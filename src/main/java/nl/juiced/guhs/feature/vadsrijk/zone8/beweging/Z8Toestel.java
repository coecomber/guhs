package nl.juiced.guhs.feature.vadsrijk.zone8.beweging;

import javax.annotation.Nullable;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/**
 * Z8-BEWEGING: a thing you click: the grab-on post of a track, a pulley, the counterweights, the swans' music stand
 * ({@link Toestellen} keeps them standing). No block is touched: everything it does is per player. Never saved, nothing hurts or
 * pushes it.
 */
public class Z8Toestel extends Entity {
    private static final EntityDataAccessor<String> DATA_ID = SynchedEntityData.defineId(Z8Toestel.class, EntityDataSerializers.STRING);

    public Z8Toestel(EntityType<? extends Z8Toestel> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        b.define(DATA_ID, "");
    }

    void zet(String id) {
        entityData.set(DATA_ID, id);
    }

    /** The {@link Toestellen.Soort} it is (also on the client). */
    public String toestel() {
        return entityData.get(DATA_ID);
    }

    @Override
    public void tick() {
        // (it only stands there; Toestellen discards it when it should not)
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand, Vec3 location) {
        if (hand != InteractionHand.MAIN_HAND) {
            return InteractionResult.PASS;
        }
        if (player instanceof ServerPlayer p) {
            Toestellen.klik(p, toestel());
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public boolean isPickable() {
        return true;
    }

    @Override
    public boolean skipAttackInteraction(Entity attacker) {
        return true;
    }

    @Override
    public boolean canBeCollidedWith(@Nullable Entity other) {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        return false;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(ValueInput in) {
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput out) {
    }
}
