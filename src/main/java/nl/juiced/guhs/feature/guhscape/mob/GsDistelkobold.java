package nl.juiced.guhs.feature.guhscape.mob;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.level.Level;
import nl.juiced.guhs.feature.guhscape.mob.model.GsModelMonster;

/**
 * The Distelkobold (SKILLS 25, cb 7, Knabbelstede's wild edge): throws prickly magic from 5 tiles
 * ({@link GsMonsterSoort#DISTELKOBOLD}): the first monster where "Scherm tegen Toverij" helps. Weak to melee. Golf 4: the models
 * session's {@code goblin} model without its little helmet (it was the vanilla bogged at 70 %).
 */
public class GsDistelkobold extends GsModelMonster {
    public GsDistelkobold(EntityType<? extends GsDistelkobold> type, Level level) {
        super(type, level, "goblin", GsMonsterSoort.DISTELKOBOLD);
    }

    public static AttributeSupplier.Builder attributen() {
        return GsModelMonster.attributen();
    }

    /** Without the goblin's little helmet, so you can tell them apart. */
    @Override
    public java.util.Set<String> extraVerborgen() {
        return gsVariantKey().isEmpty() ? java.util.Set.of("helmpje") : java.util.Set.of();
    }

    @Override
    public SoundEvent gsAanvalSound() {
        return SoundEvents.EVOKER_CAST_SPELL;
    }
}
