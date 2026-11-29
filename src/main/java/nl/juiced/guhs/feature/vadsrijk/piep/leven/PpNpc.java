package nl.juiced.guhs.feature.vadsrijk.piep.leven;

import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.object.PlayState;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.level.Level;
import nl.juiced.guhs.feature.blub.BlubGeluid;
import nl.juiced.guhs.feature.piep.PiepFeature;
import nl.juiced.guhs.feature.vadsrijk.npc.RijkGuh;

/**
 * An NPC of Het Piep Paradijs that is not a guh: a pieppiepmuisje ({@code vr_pp_muis}) or a Blub ({@code vr_pp_blub}). Everything a
 * {@link RijkGuh} does (quests, markers, dialogue, portraits), with the muisje / Blub model and animations (client.PpNpcRenderer).
 * The fur colour is the guh variant; the clothes pick the model's own accessories ({@code acc_*} bones).
 */
public class PpNpc extends RijkGuh {
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle"), WALK = RawAnimation.begin().thenLoop("walk"),
            ZIT = RawAnimation.begin().thenLoop("zit"), BLIJ = RawAnimation.begin().thenLoop("blij"), EVEN_BLIJ = RawAnimation.begin().thenPlay("blij");
    private final boolean blub;

    public PpNpc(EntityType<? extends TamableAnimal> type, Level level, boolean blub) {
        super(type, level);
        this.blub = blub;
    }

    public boolean blub() {
        return blub;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return blub ? BlubGeluid.IDLE.get() : PiepFeature.PIEP.get();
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
