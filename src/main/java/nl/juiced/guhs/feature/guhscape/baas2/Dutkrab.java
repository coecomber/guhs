package nl.juiced.guhs.feature.guhscape.baas2;

import java.util.List;

import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.object.PlayState;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.level.Level;
import nl.juiced.guhs.feature.guhscape.gevecht.GsAanvalType;
import nl.juiced.guhs.feature.guhscape.gevecht.GsMonsterStats;
import nl.juiced.guhs.feature.guhscape.kern.GsKern;
import nl.juiced.guhs.feature.guhscape.kern.GsTick;
import nl.juiced.guhs.feature.guhscape.mob.GsMonsterSoort;
import nl.juiced.guhs.feature.guhscape.mob.GsRat;

/**
 * The ordinary dutkrab (variant {@code dutkrab} of the model {@code reuzendutkrab}: scale 0.35, no sleeping cap): a pebble on the
 * Dutkrabbenstrand that wakes up when you come next to it (aggressive to everybody, like a real rock crab), pinches for 1 and has 60
 * Levenspunten: patient training. With nobody near for a while it goes home and is a stone again. A monster of the framework
 * ({@link GsMonsterSoort}, {@code GsMonsterBrein}); its look: {@code slaap} while asleep, {@code ontwaken} when it wakes.
 */
public class Dutkrab extends GsRat {
    private static final GsMonsterStats STATS = new GsMonsterStats("entity.guhs.gs_dutkrab", 20, 60, 1, 1, 1, 1, 1, 0, 0, 0, 0, 0);
    /** gevechtsdata.json, variant dutkrab: aggressive (to everybody), melee max 1 every 4 ticks, leash 8, krabbenvlees 1/2. */
    public static final GsMonsterSoort SOORT = new GsMonsterSoort("gs_dutkrab", STATS, List.of(new GsMonsterSoort.Aanval(GsAanvalType.HAK, 1, 4, 1)),
            true, true, 1, 0, 8, 30, List.of(new GsMonsterSoort.Loot("guhs:gs_krabbenvlees", "minecraft:cod", 1, 1, 2)),
            "gui.guhs.guhscape.baas2.onderzoek.dutkrab");
    /** Game ticks without a fight before it is a stone again. */
    public static final int SLAAP_NA = 10;

    private static final EntityDataAccessor<Boolean> WAKKER = SynchedEntityData.defineId(Dutkrab.class, EntityDataSerializers.BOOLEAN);
    private static final RawAnimation SLAAP = RawAnimation.begin().thenLoop("slaap"), IDLE = RawAnimation.begin().thenLoop("idle"),
            LOOP = RawAnimation.begin().thenLoop("loop");
    private long laatsteActie = -1000;

    public Dutkrab(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level, SOORT);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(WAKKER, false);
    }

    public boolean wakker() {
        return entityData.get(WAKKER);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide() || tickCount % 4 != 0 || !gsBrein().levend()) {
            return;
        }
        long nu = GsTick.nu();
        boolean dichtbij = false;
        for (net.minecraft.world.entity.player.Player p : level().players()) {
            if (p instanceof ServerPlayer sp && GsKern.isInGuhscape(sp) && nl.juiced.guhs.feature.guhscape.kern.GsPad.afstand(GsTick.loper(sp).tile, gsBrein().tile()) <= 1) {
                dichtbij = true;
                break;
            }
        }
        boolean wil = dichtbij || nu - laatsteActie < SLAAP_NA;
        if (wil != wakker()) {
            entityData.set(WAKKER, wil);
            if (wil) {
                triggerAnim("actie", "ontwaken");
                level().playSound(null, getX(), getY(), getZ(), SoundEvents.TURTLE_EGG_CRACK, net.minecraft.sounds.SoundSource.HOSTILE, 0.6f, 1.4f);
            }
        }
    }

    @Override
    public void gsAanvalGeluid() {
        super.gsAanvalGeluid();
        laatsteActie = GsTick.nu();
        triggerAnim("actie", "aanval_melee");
    }

    @Override
    public void gsGeraakt(ServerPlayer door, int schade) {
        super.gsGeraakt(door, schade);
        laatsteActie = GsTick.nu();
        if (schade > 0 && gsBrein().levend()) {
            triggerAnim("actie", "geraakt");
        }
    }

    @Override
    public SoundEvent gsAanvalSound() {
        return SoundEvents.ARMADILLO_HURT;
    }

    @Override
    protected SoundEvent getHurtSound(net.minecraft.world.damagesource.DamageSource source) {
        return SoundEvents.ARMADILLO_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.TURTLE_DEATH_BABY;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<Dutkrab>("beweeg", 3, state -> state.setAndContinue(!state.animatable().wakker() ? SLAAP
                : state.isMoving() ? LOOP : IDLE)));
        AnimationController<Dutkrab> actie = new AnimationController<>("actie", 2, state -> PlayState.STOP);
        for (String a : new String[] {"ontwaken", "aanval_melee", "geraakt"}) {
            actie.triggerableAnim(a, RawAnimation.begin().thenPlay(a));
        }
        controllers.add(actie);
    }
}
