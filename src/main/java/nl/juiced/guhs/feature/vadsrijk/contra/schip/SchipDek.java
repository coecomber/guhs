package nl.juiced.guhs.feature.vadsrijk.contra.schip;

import javax.annotation.Nullable;

import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.entity.PartEntity;

/**
 * VW-SCHIP: one box of the Vadsschip (NeoForge multipart, like the airship's {@code SchipDeel}): four over the hull (their top is
 * the deck) and three for the gangway. While the ship lies still they are solid, so you can walk on deck from the pier; they take
 * the clicks (teaser). The gangway boxes only exist at the berth. Never saved, never sent (the client builds its own).
 */
public class SchipDek extends PartEntity<Vadsschip> {
    private final EntityDimensions maat;
    /** Ship frame (+z = bow, y = bottom of the box). */
    final Vec3 plek;
    private final boolean loopplank;

    SchipDek(Vadsschip schip, Vec3 plek, float breed, float hoog, boolean loopplank) {
        super(schip);
        this.maat = EntityDimensions.scalable(breed, hoog);
        this.plek = plek;
        this.loopplank = loopplank;
        refreshDimensions();
        noPhysics = true;
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        return maat;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand, Vec3 location) {
        return getParent().interact(player, hand, location);
    }

    @Override
    public boolean isPickable() {
        return !getParent().isRemoved() && (!loopplank || getParent().aanLig());
    }

    @Override
    public boolean is(Entity other) {
        return this == other || getParent() == other;
    }

    @Override
    public boolean canBeCollidedWith(@Nullable Entity other) {
        return getParent().aanLig() && other != getParent() && !(other instanceof SchipDek);
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        return false;
    }

    @Override
    public boolean canBeHitByProjectile() {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean ignoreExplosion(Explosion explosion) {
        return true;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(ValueInput tag) {
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput tag) {
    }
}
