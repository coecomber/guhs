package nl.juiced.guhs.feature.guhscape.mob;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import nl.juiced.guhs.feature.guhscape.gevecht.GsMonsterStats;
import nl.juiced.guhs.feature.guhscape.gevecht.GsVechter;

/**
 * Guhscape: a monster of the framework. The entity class picks the look (a vanilla mob or a GeckoLib model) and holds a
 * {@link GsMonsterBrein}; everything else (the contract's {@link GsVechter}) goes to the brain.
 */
public interface GsMonsterEntity extends GsVechter {
    GsMonsterBrein gsBrein();

    @Override
    default GsMonsterStats gsStats() {
        return gsBrein().soort.stats();
    }

    @Override
    default int gsHp() {
        return gsBrein().hp;
    }

    @Override
    default void gsZetHp(int hp) {
        gsBrein().hp = Math.max(0, hp);
    }

    @Override
    default boolean gsAanvalbaar(ServerPlayer p) {
        return gsBrein().levend();
    }

    @Override
    default void gsGeraakt(ServerPlayer door, int schade) {
        gsBrein().geraakt(door, schade);
    }

    @Override
    default void gsDood(ServerPlayer doder) {
        gsBrein().dood(doder);
    }

    /** The sound of its attack. */
    default SoundEvent gsAanvalSound() {
        return SoundEvents.PLAYER_ATTACK_WEAK;
    }

    /** Golf 4: an attack starts (its sound; a model monster also plays the attack's animation). */
    default void gsAanvalStart(GsMonsterSoort.Aanval a) {
        gsAanvalGeluid();
    }

    /** Golf 4: does it hit back when a player hits it? (a peaceful animal only with an attack in its data) */
    default boolean gsVechtTerug() {
        return true;
    }

    default void gsAanvalGeluid() {
        GsMonsterBrein b = gsBrein();
        b.mob.level().playSound(null, b.mob.getX(), b.mob.getY(), b.mob.getZ(), gsAanvalSound(), net.minecraft.sounds.SoundSource.HOSTILE, 0.6f,
                0.9f + b.mob.getRandom().nextFloat() * 0.2f);
    }
}
