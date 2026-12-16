package nl.juiced.guhs.feature.guhscape.mob;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.level.Level;
import nl.juiced.guhs.feature.guhscape.mob.model.GsModelData;
import nl.juiced.guhs.feature.guhscape.mob.model.GsModelMonster;

/**
 * The Guhscape giant spider of the test area (SKILLS 25, cb 5): the framework's rules ({@link GsMonsterSoort#REUZENSPIN}, the stats
 * the game tests lean on). Golf 4: the models session's {@code spin} model as its {@code reuzenspin} variant (it was the vanilla
 * spider). The data's own reuzenspin (cb 27) is {@code guhs:gs_spin} with that variant.
 */
public class GsReuzenspin extends GsModelMonster {
    public GsReuzenspin(EntityType<? extends GsReuzenspin> type, Level level) {
        super(type, level, "spin", GsMonsterSoort.REUZENSPIN);
    }

    public static AttributeSupplier.Builder attributen() {
        return GsModelMonster.attributen();
    }

    @Override
    protected GsModelData.Variant eigenUiterlijk(GsModelData.Model m) {
        GsModelData.Variant v = m.variant("reuzenspin");
        return v != null ? v : m.standaard();
    }

    @Override
    public SoundEvent gsAanvalSound() {
        return SoundEvents.SPIDER_AMBIENT;
    }
}
