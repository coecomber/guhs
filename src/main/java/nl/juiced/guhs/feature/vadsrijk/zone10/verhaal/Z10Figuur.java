package nl.juiced.guhs.feature.vadsrijk.zone10.verhaal;

import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.object.PlayState;

import javax.annotation.Nullable;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.level.Level;

/**
 * A talking figure of zone 10 that is not a plain guh: the people of blad5_npcs (Knus, Duister, Bikkel, ...), the Mika's, Drukduim. Everything an
 * NPC guh does (quests, markers, dialogue, portraits), with its own model ({@code vr_zone10_npc_<soort>}, made by
 * tools/features/zone10_verhaal/figuren10.py; one entity type per model) and nothing of the guh's own sounds.
 */
public class Z10Figuur extends Z10Guh {
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle"), WALK = RawAnimation.begin().thenLoop("walk"),
            ZIT = RawAnimation.begin().thenLoop("zit"), BLIJ = RawAnimation.begin().thenLoop("blij"), EVEN_BLIJ = RawAnimation.begin().thenPlay("blij");
    private final String soort;

    public Z10Figuur(EntityType<? extends TamableAnimal> type, Level level, String soort) {
        super(type, level);
        this.soort = soort;
    }

    public String soort() {
        return soort;
    }

    @Override
    protected EntityDimensions getDefaultDimensions(Pose pose) {
        Z10Figuren.Maat m = Z10Figuren.maat(getType());
        return EntityDimensions.scalable(m.breed(), m.hoog()).withEyeHeight(m.hoog() * 0.8f);
    }

    @Override
    @Nullable
    protected SoundEvent getAmbientSound() {
        return null;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>("main", 4, state -> {
            if (emotes.animation() != null) {
                return state.setAndContinue(BLIJ);
            }
            return state.setAndContinue(isInSittingPose() ? ZIT : state.isMoving() ? WALK : IDLE);
        }));
        controllers.add(new AnimationController<>("action", 0, state -> PlayState.STOP).triggerableAnim("happy", EVEN_BLIJ));
    }
}
