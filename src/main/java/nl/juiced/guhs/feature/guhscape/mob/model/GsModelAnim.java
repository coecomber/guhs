package nl.juiced.guhs.feature.guhscape.mob.model;

import java.util.Set;

import javax.annotation.Nullable;

import com.geckolib.animatable.GeoAnimatable;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.object.PlayState;

import net.minecraft.world.entity.LivingEntity;

/**
 * Guhscape golf 4: the animation controllers of every model monster (the models' conventions: {@code idle} and {@code loop} loop,
 * {@code dood} holds its last frame, every other animation is played once on a trigger from the server).
 * <ul>
 *   <li>{@code beweeg}: dead -> {@code dood}, walking -> {@code loop} (or {@code walk}), else {@code idle} (or the model's own resting
 *   animation, e.g. the cow's {@code graas} now and then is a trigger).</li>
 *   <li>{@link #ACTIE}: one triggerable animation per other name in the model's animation file.</li>
 * </ul>
 */
public final class GsModelAnim {
    public static final String BEWEEG = "beweeg", ACTIE = "actie";
    private static final Set<String> STAND = Set.of("idle", "loop", "walk", "dood");

    private GsModelAnim() {
    }

    public static <T extends LivingEntity & GeoAnimatable> void standaard(T e, AnimatableManager.ControllerRegistrar controllers,
            @Nullable GsModelData.Model m) {
        Set<String> anims = m == null ? Set.of("idle", "loop", "dood") : m.anims;
        RawAnimation idle = RawAnimation.begin().thenLoop("idle");
        RawAnimation loop = RawAnimation.begin().thenLoop(anims.contains("loop") || !anims.contains("walk") ? "loop" : "walk");
        RawAnimation dood = RawAnimation.begin().thenPlayAndHold("dood");
        boolean heeftDood = anims.contains("dood");
        controllers.add(new AnimationController<T>(BEWEEG, 3, state -> {
            if (e.isDeadOrDying()) {
                return heeftDood ? state.setAndContinue(dood) : PlayState.STOP;
            }
            return state.setAndContinue(state.isMoving() ? loop : idle);
        }));
        AnimationController<T> actie = new AnimationController<>(ACTIE, 1, state -> PlayState.STOP);
        for (String a : anims) {
            if (!STAND.contains(a)) {
                actie.triggerableAnim(a, RawAnimation.begin().thenPlay(a));
            }
        }
        controllers.add(actie);
    }
}
