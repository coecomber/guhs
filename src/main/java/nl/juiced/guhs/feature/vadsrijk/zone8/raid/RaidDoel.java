package nl.juiced.guhs.feature.vadsrijk.zone8.raid;

import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.object.PlayState;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import nl.juiced.guhs.feature.vadsrijk.zone3.bazen.Z3Doel;

/**
 * Z8-RAID: the things of the raid you hit or use: wheels, guns, levers, runners, the knights of the row and the three little bridges
 * ({@link Z3Doel}; its {@code stand} picks the look and the loop animation):
 * <ul>
 *   <li>wheel: 0 tight, 1 yellow paint (loose, can be hit), 2 off (lies on its side; not drawn any more);</li>
 *   <li>lever: 0 rennen, 1 wandelen; runner: 0 runs, 1 sits and eats; gun: 0 aims at you, 1 turned round;</li>
 *   <li>knight: 0 hert, 1 zwaan, 2 beer (closed look), 3 unmasked Mika; +4 = ate a knabbel (a real one);</li>
 *   <li>bridge: 0 swan, 1 cable, 2 Bolle Bram.</li>
 * </ul>
 */
public class RaidDoel extends Z3Doel {
    public RaidDoel(EntityType<? extends Monster> type, Level level) {
        super(type, level);
    }

    /** Ties it to a raid boss at the raid's own level (Z3Doel caps a boss's object at 50: LevelKloof would not see it). */
    RaidDoel bind(Z8RaidBaas b, int nr, double vads, net.minecraft.world.phys.Vec3 v) {
        koppel(b, nr, vads, v);
        koppel((Doelhouder) null, nr, Z8RaidBaas.LEVEL, vads, v);
        return this;
    }

    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle"), ROL_L = RawAnimation.begin().thenLoop("rol_l"),
            ROL_R = RawAnimation.begin().thenLoop("rol_r"), ZIT = RawAnimation.begin().thenLoop("zit"), WIEBEL = RawAnimation.begin().thenLoop("wiebel");

    private RawAnimation lus() {
        EntityType<?> t = getType();
        if (t == Z8RaidRegistry.WIEL.get()) {
            return Math.abs(net.minecraft.util.Mth.wrapDegrees(yBodyRot)) < 90 ? ROL_L : ROL_R;   // (seen from outside the castle drives to the left / right)
        }
        if (t == Z8RaidRegistry.LOPER.get()) {
            return stand() == 0 ? IDLE : ZIT;
        }
        if (t == Z8RaidRegistry.RIDDER.get()) {
            return stand() == 3 ? WIEBEL : IDLE;
        }
        return IDLE;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<RaidDoel>("idle", 3, state -> state.setAndContinue(lus())));
        AnimationController<RaidDoel> actie = new AnimationController<>("actie", 2, state -> PlayState.STOP);
        for (String a : new String[] {"open", "klop", "schiet", "pomp", "grijp"}) {
            actie.triggerableAnim(a, RawAnimation.begin().thenPlay(a));
        }
        controllers.add(actie);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double d) {
        return d < 192 * 192;
    }
}
