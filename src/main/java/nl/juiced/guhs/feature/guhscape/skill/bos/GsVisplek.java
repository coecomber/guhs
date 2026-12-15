package nl.juiced.guhs.feature.guhscape.skill.bos;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * A fishing spot (Guhscape): a bubbling, splashing patch of water on one tile. It is an entity only so that every client sees it
 * move: it has no body (no renderer, only particles), is never saved ({@link GsBosWereld} puts it back), and its kind
 * ({@link GsVissen.PlekSoort}) is synced for the menu. The tile ({@link #tile()}) is the air block just above the water.
 */
public class GsVisplek extends Entity {
    private static final EntityDataAccessor<Integer> SOORT = SynchedEntityData.defineId(GsVisplek.class, EntityDataSerializers.INT);

    public GsVisplek(EntityType<? extends GsVisplek> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.setNoGravity(true);
    }

    public GsVissen.PlekSoort soort() {
        return GsVissen.PlekSoort.van(entityData.get(SOORT));
    }

    public void zetSoort(GsVissen.PlekSoort s) {
        entityData.set(SOORT, s.ordinal());
    }

    /** The tile of the spot (the air block above the water). */
    public BlockPos tile() {
        return BlockPos.containing(getX(), getY() + 0.5, getZ());
    }

    /** Puts the spot on this tile (the water surface just under it). */
    public void zetOp(BlockPos tile) {
        setPos(tile.getX() + 0.5, tile.getY() - 0.12, tile.getZ() + 0.5);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            // a bubbling, splashing patch you can see from the game camera (no body: only particles)
            var r = getRandom();
            double x = getX(), y = getY() + 0.12, z = getZ();
            for (int i = 0; i < 2; i++) {
                level().addParticle(ParticleTypes.BUBBLE_POP, x + (r.nextDouble() - 0.5) * 0.9, y, z + (r.nextDouble() - 0.5) * 0.9, 0, 0.03, 0);
            }
            if (tickCount % 2 == 0) {
                level().addParticle(ParticleTypes.SPLASH, x + (r.nextDouble() - 0.5) * 0.7, y + 0.05, z + (r.nextDouble() - 0.5) * 0.7, 0, 0.15, 0);
            }
            if (tickCount % 3 == 0) {
                float a = r.nextFloat() * Mth.TWO_PI;
                level().addParticle(ParticleTypes.FISHING, x + Mth.cos(a) * 0.4, y, z + Mth.sin(a) * 0.4, 0, 0.05, 0);
            }
            if (tickCount % 6 == 0) {
                for (int i = 0; i < 6; i++) {
                    float a = i * Mth.TWO_PI / 6 + tickCount * 0.1f;
                    level().addParticle(ParticleTypes.SPLASH, x + Mth.cos(a) * 0.5, y, z + Mth.sin(a) * 0.5, 0, 0.08, 0);
                }
            }
            if (soort() == GsVissen.PlekSoort.KOOI && tickCount % 4 == 0) {
                level().addParticle(ParticleTypes.BUBBLE_COLUMN_UP, x, y - 0.3, z, 0, 0.05, 0);
            }
        }
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        b.define(SOORT, 0);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
    }

    @Override
    public PushReaction getPistonPushReaction() {
        return PushReaction.IGNORE;
    }

    @Override
    public boolean isIgnoringBlockTriggers() {
        return true;
    }

    @Override
    public final boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        return false;
    }
}
