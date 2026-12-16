package nl.juiced.guhs.feature.guhscape.mob.model;

import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.util.GeckoLibUtil;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.cow.Cow;
import net.minecraft.world.entity.animal.sheep.Sheep;
import net.minecraft.world.level.Level;

/**
 * Guhscape golf 4: Knabbelstede's cows and sheep (quests: milking, shearing) in the models session's look: {@code koe} and
 * {@code ram} (the sheared texture when shorn, a pink tint for Wolkje). They ARE a vanilla {@link Cow} / {@link Sheep}, so every
 * farm rule keeps working; only the entity type ({@code guhs:gs_stad_koe} / {@code guhs:gs_stad_schaap}) and the renderer are new.
 * Two hooks put them in the world (GsStad.dieren, GsQuestBouw.spawnDier); {@link #oud} swaps an old vanilla one.
 */
public final class GsStadDieren {
    private GsStadDieren() {
    }

    /** An old vanilla cow / sheep of the town (to be swapped for the new look)? */
    public static boolean oud(Entity e) {
        return e.getType() == EntityType.COW || e.getType() == EntityType.SHEEP;
    }

    /** GsStad.dieren hook: an old one goes (true), the town puts a new one in its place. */
    public static boolean weg(Entity e) {
        if (oud(e)) {
            e.discard();
            return true;
        }
        return false;
    }

    /** The town's animals (GsStad.magErin lets them in on both sides; the client knows no entity tags). */
    public interface Dier {
    }

    public static class Koe extends Cow implements GeoEntity, Dier {
        private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

        public Koe(EntityType<? extends Koe> type, Level level) {
            super(type, level);
        }

        @Override
        public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
            GsModelAnim.standaard(this, controllers, GsModelData.model("koe"));
        }

        @Override
        public AnimatableInstanceCache getAnimatableInstanceCache() {
            return cache;
        }
    }

    public static class Schaap extends Sheep implements GeoEntity, Dier {
        private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

        public Schaap(EntityType<? extends Schaap> type, Level level) {
            super(type, level);
        }

        @Override
        public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
            GsModelAnim.standaard(this, controllers, GsModelData.model("ram"));
        }

        @Override
        public AnimatableInstanceCache getAnimatableInstanceCache() {
            return cache;
        }
    }
}
