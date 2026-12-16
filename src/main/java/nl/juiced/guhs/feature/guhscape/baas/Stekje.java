package nl.juiced.guhs.feature.guhscape.baas;

import java.util.List;

import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.object.PlayState;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import nl.juiced.guhs.feature.guhscape.bericht.GsBericht;
import nl.juiced.guhs.feature.guhscape.gevecht.GsAanvalType;
import nl.juiced.guhs.feature.guhscape.gevecht.GsMonsterStats;
import nl.juiced.guhs.feature.guhscape.gevecht.GsUitrusting;
import nl.juiced.guhs.feature.guhscape.gevecht.GsWapenSoort;
import nl.juiced.guhs.feature.guhscape.inv.GsInventaris;
import nl.juiced.guhs.feature.guhscape.mob.GsMonsterSoort;
import nl.juiced.guhs.feature.guhscape.mob.GsRat;

/**
 * A Stekje (helper of Mosmoeke, the user's model and notes): a little green ball with two leaves that grew too hard. On the monster
 * framework (melee crush max 4, every 4 ticks; arrows and spells never hit it: defence 999). Only a pruning shear or an axe finishes
 * it: hit by anything else it stays on 1 Levenspunt ("it just grows on"). Killed: {@code gesnoeid} (its leaves fall off). Never
 * saved: Mosmoeke calls them and cleans them up.
 */
public class Stekje extends GsRat {
    public static final GsMonsterSoort SOORT = new GsMonsterSoort("gs_stekje",
            new GsMonsterStats("entity.guhs.gs_stekje", 35, 12, 30, 30, 15, 1, 1, 0, 0, 0, 999, 999),
            List.of(new GsMonsterSoort.Aanval(GsAanvalType.PLET, 4, 4, 1)), true, true, 10, 6, 10, 1_000_000, List.of(),
            "gui.guhs.guhscape.onderzoek.gs_stekje");

    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation LOOP = RawAnimation.begin().thenLoop("loop");

    public Stekje(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level, SOORT);
    }

    /** Can this guh prune: a pruning shear in the bag, or an axe in the hand or in the bag? */
    public static boolean kanSnoeien(ServerPlayer p) {
        if (bijl(GsUitrusting.wapenStapel(p))) {
            return true;
        }
        for (ItemStack s : GsInventaris.vakken(p)) {
            if (!s.isEmpty() && (bijl(s) || "gs_snoeischaar".equals(BuiltInRegistries.ITEM.getKey(s.getItem()).getPath()))) {
                return true;
            }
        }
        return false;
    }

    /** An axe (the starter axe, a battleaxe)? */
    public static boolean bijl(ItemStack s) {
        if (s == null || s.isEmpty()) {
            return false;
        }
        var st = GsUitrusting.stats(s);
        return st != null && st.wapen() == GsWapenSoort.STRIJDBIJL;
    }

    /** The server time it was cut off (-1: alive); Mosmoeke clears it away after its {@code gesnoeid} (golf 4 samenvoeg). */
    public long doodOp = -1;

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide() && tickCount == 3) {
            triggerAnim("actie", "opduiken");
        }
    }

    @Override
    public SoundEvent gsAanvalSound() {
        return SoundEvents.AZALEA_LEAVES_HIT;
    }

    @Override
    public void gsAanvalGeluid() {
        super.gsAanvalGeluid();
        triggerAnim("actie", "aanval_melee");
    }

    @Override
    public void gsGeraakt(ServerPlayer door, int schade) {
        if (gsHp() <= 0 && !bijl(GsUitrusting.wapenStapel(door))) {
            gsZetHp(1);   // (a sword does not prune it: it grows on)
            GsBericht.stuur(door, "gui.guhs.guhscape.baas.mosmoeke.groeit_door");
        }
        super.gsGeraakt(door, schade);
        if (schade > 0 && gsBrein().levend() && gsHp() > 0) {
            triggerAnim("actie", "geraakt");
        }
    }

    /** "Snoeien": cut off at once (the action checked the shear / axe). */
    public void snoei(ServerPlayer door) {
        if (!gsBrein().levend() || gsHp() <= 0) {
            return;
        }
        gsZetHp(0);
        super.gsGeraakt(door, 0);
        gsDood(door);
    }

    @Override
    public void gsDood(ServerPlayer doder) {
        if (!gsBrein().levend()) {
            return;
        }
        triggerAnim("actie", "gesnoeid");
        doodOp = level().getGameTime();
        if (level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.COMPOSTER, getX(), getY() + 0.5, getZ(), 12, 0.25, 0.2, 0.25, 0.02);
            sl.playSound(null, getX(), getY(), getZ(), SoundEvents.SHEEP_SHEAR, net.minecraft.sounds.SoundSource.HOSTILE, 1.0f, 1.2f);
        }
        super.gsDood(doder);
    }

    @Override
    protected SoundEvent getHurtSound(net.minecraft.world.damagesource.DamageSource source) {
        return SoundEvents.AZALEA_LEAVES_HIT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.AZALEA_LEAVES_BREAK;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<Stekje>("beweeg", 3, state -> state.animatable().isDeadOrDying() ? PlayState.STOP
                : state.setAndContinue(state.isMoving() ? LOOP : IDLE)));
        AnimationController<Stekje> actie = new AnimationController<>("actie", 2, state -> PlayState.STOP);
        for (String a : new String[] {"aanval_melee", "geraakt", "opduiken"}) {
            actie.triggerableAnim(a, RawAnimation.begin().thenPlay(a));
        }
        actie.triggerableAnim("gesnoeid", RawAnimation.begin().thenPlayAndHold("gesnoeid"));
        controllers.add(actie);
    }
}
