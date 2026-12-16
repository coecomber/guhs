package nl.juiced.guhs.feature.guhscape.mob;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.level.Level;
import nl.juiced.guhs.feature.guhscape.mob.model.GsModelMonster;

/**
 * The Guhscape wolf (SKILLS 25, cb 18, Knorrewoud): the framework's rules ({@link GsMonsterSoort#WOLF}). Golf 4: the models
 * session's {@code wolf} model (it was the angry vanilla wolf); a data wolf ({@code wolf}, {@code witte_wolf}, {@code grote_wolf})
 * is this entity type with a variant ({@link GsModelMonster#zetVariant}).
 */
public class GsWolf extends GsModelMonster {
    public GsWolf(EntityType<? extends GsWolf> type, Level level) {
        super(type, level, "wolf", GsMonsterSoort.WOLF);
    }

    public static AttributeSupplier.Builder attributen() {
        return GsModelMonster.attributen();
    }

    @Override
    public SoundEvent gsAanvalSound() {
        return SoundEvents.FOX_BITE;
    }
}
