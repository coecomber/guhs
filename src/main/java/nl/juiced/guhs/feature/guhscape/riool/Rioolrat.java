package nl.juiced.guhs.feature.guhscape.riool;

import java.util.List;

import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.object.PlayState;
import com.geckolib.animation.RawAnimation;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.level.Level;
import nl.juiced.guhs.feature.guhscape.gevecht.GsAanvalType;
import nl.juiced.guhs.feature.guhscape.gevecht.GsMonsterStats;
import nl.juiced.guhs.feature.guhscape.mob.GsMonsterSoort;
import nl.juiced.guhs.feature.guhscape.mob.GsRat;

/**
 * A rat of the riool on the monster framework (the user's {@code rattenzwerm_ratje} model): the plain sewer rat of the corridors
 * ({@link #RIOOLRAT}, cork hat hidden) or a rat of the king's swarm ({@link #ZWERMRAT}, with its cork hat, pops up out of the
 * grates). Never saved: the riool puts them back itself ({@link Riool}).
 */
public class Rioolrat extends GsRat {
    private static GsMonsterStats st(String id, int lv, int hp, int aan, int kr, int verd) {
        return new GsMonsterStats("entity.guhs." + id, lv, hp, aan, kr, verd, 0, 0, 0, 0, 0, 0, 0);
    }

    /** Rioolrat (SKILLS 25: cb 15, rattenbotten). */
    public static final GsMonsterSoort RIOOLRAT = new GsMonsterSoort("gs_rioolrat", st("gs_rioolrat", 15, 12, 14, 14, 10),
            List.of(new GsMonsterSoort.Aanval(GsAanvalType.STEEK, 3, 4, 1)), true, false, 4, 2, 0, 30,
            List.of(new GsMonsterSoort.Loot("guhs:gs_rattenbotten", "minecraft:bone", 1, 1, 1),
                    new GsMonsterSoort.Loot("guhs:gs_munten", "minecraft:gold_nugget", 3, 12, 3)),
            "gui.guhs.guhscape.riool.onderzoek.rioolrat");
    /** A swarm rat (SKILLS 26: 3 Levenspunten); bites everybody, never comes back on its own. */
    public static final GsMonsterSoort ZWERMRAT = new GsMonsterSoort("gs_zwermratje", st("gs_zwermratje", 8, 3, 20, 8, 1),
            List.of(new GsMonsterSoort.Aanval(GsAanvalType.STEEK, 2, 4, 1)), true, true, 8, 8, 20, 1_000_000, List.of(),
            "gui.guhs.guhscape.riool.onderzoek.zwermratje");

    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation LOOP = RawAnimation.begin().thenLoop("loop");

    public Rioolrat(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level, type == RioolFeature.ZWERMRATJE.get() ? ZWERMRAT : RIOOLRAT);
    }

    public boolean zwerm() {
        return getType() == RioolFeature.ZWERMRATJE.get();
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide() && zwerm() && tickCount == 3) {
            triggerAnim("actie", "opduiken");   // (out of the grate; the tracking players know it by now)
        }
    }

    @Override
    public void gsAanvalGeluid() {
        super.gsAanvalGeluid();
        triggerAnim("actie", "aanval_melee");
    }

    @Override
    public void gsGeraakt(net.minecraft.server.level.ServerPlayer door, int schade) {
        super.gsGeraakt(door, schade);
        if (schade > 0 && gsBrein().levend()) {
            triggerAnim("actie", "geraakt");
        }
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<Rioolrat>("beweeg", 3, state -> state.setAndContinue(state.isMoving() ? LOOP : IDLE)));
        AnimationController<Rioolrat> actie = new AnimationController<>("actie", 2, state -> PlayState.STOP);
        for (String a : new String[] {"aanval_melee", "geraakt", "opduiken"}) {
            actie.triggerableAnim(a, RawAnimation.begin().thenPlay(a));
        }
        controllers.add(actie);
    }
}
