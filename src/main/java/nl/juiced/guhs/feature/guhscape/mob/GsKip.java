package nl.juiced.guhs.feature.guhscape.mob;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.guhscape.mob.model.GsModelMonster;

/**
 * The Guhscape chicken: the monster framework's rules ({@link GsMonsterBrein}, {@link GsMonsterSoort#KIP}): it wanders in its pen,
 * pecks back when attacked, really dies and leaves bones, a raw chicken and sometimes feathers. Golf 4: the models session's
 * {@code kip} model (it was the vanilla chicken; {@link GsModelMonster}).
 */
public class GsKip extends GsModelMonster {
    /** Its stats, for older code (the real numbers are in {@link GsMonsterSoort#KIP}). */
    public static final int MAX_HP = 3, LEVEL = 1;

    public GsKip(EntityType<? extends GsKip> type, Level level) {
        super(type, level, "kip", GsMonsterSoort.KIP);
    }

    public static AttributeSupplier.Builder attributen() {
        return GsModelMonster.attributen();
    }

    // older callers
    public BlockPos tile() {
        return gsBrein().tile();
    }

    public boolean levend() {
        return gsBrein().levend();
    }

    @Nullable
    public BlockPos thuis() {
        return gsBrein().thuis;
    }

    public void kijkNaar(Vec3 p) {
        gsBrein().kijkNaar(p);
    }
}
