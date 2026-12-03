package nl.juiced.guhs.feature.vadsrijk.zone10.wezens.figuren;

import java.util.Map;
import java.util.Set;

import javax.annotation.Nullable;

import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.object.PlayState;

import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityAttachment;
import net.minecraft.world.entity.EntityAttachments;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.feature.vadsrijk.npc.RijkGuh;

/**
 * A member of the cast of De Holle Berg: everything an NPC guh does (quests, markers, dialogue, portraits) with its own model
 * ({@code vr_zone10_npc_<rol>}); it talks (animation {@code praat}) when you click it. Z's are particles. Nothing of the guh's own sounds.
 */
public class Z10Figuur extends RijkGuh {
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle"), WALK = RawAnimation.begin().thenLoop("walk"),
            BLIJ = RawAnimation.begin().thenLoop("blij"), EVEN_BLIJ = RawAnimation.begin().thenPlay("blij"), PRAAT = RawAnimation.begin().thenPlay("praat");
    /** Who never walks on legs: they keep their idle while moved. */
    private static final Set<String> STAAT = Set.of("kristalreus", "vlerk", "galmvijf");

    private record Deeltje(String id, int om, float hoogte, float breed) {
    }

    private static final Map<String, Deeltje> DEELTJES = Map.of("kristalreus", new Deeltje("guh_zzz", 40, 0.6f, 0.6f), "vlerk", new Deeltje("guh_zzz", 50, 0.3f, 0.4f));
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
        return EntityDimensions.scalable(m.breed(), m.hoog()).withEyeHeight(m.hoog() * 0.8f)
                .withAttachments(EntityAttachments.builder().attach(EntityAttachment.NAME_TAG, 0f, Math.max(m.hoog(), m.top()), 0f));
    }

    /** Per viewer ({@link Z10Figuren#ZICHT}: the story slice's rules, by npc id). */
    @Override
    public boolean broadcastToPlayer(ServerPlayer player) {
        if (!super.broadcastToPlayer(player)) {
            return false;
        }
        for (var z : Z10Figuren.ZICHT) {
            if (!z.test(player, npcId())) {
                return false;
            }
        }
        return true;
    }

    @Override
    @Nullable
    protected SoundEvent getAmbientSound() {
        return null;
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand == InteractionHand.MAIN_HAND && !level().isClientSide()) {
            triggerAnim("action", "praat");
        }
        return super.mobInteract(player, hand);
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide()) {
            return;
        }
        Deeltje d = DEELTJES.get(soort);
        if (d == null || (tickCount + getId() * 7) % d.om() != 0 || level().getNearestPlayer(this, 20) == null) {
            return;
        }
        if (BuiltInRegistries.PARTICLE_TYPE.getValue(Guhs.id(d.id())) instanceof ParticleOptions p) {
            double h = Z10Figuren.maat(getType()).top() * getScale();
            level().addParticle(p, getX() + (random.nextDouble() - 0.5) * d.breed(), getY() + h * (d.hoogte() + random.nextDouble() * 0.1),
                    getZ() + (random.nextDouble() - 0.5) * d.breed(), 0, 0.02, 0);
        }
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>("main", 4, state -> {
            if (emotes.animation() != null) {
                return state.setAndContinue(BLIJ);
            }
            return state.setAndContinue(state.isMoving() && !STAAT.contains(soort) ? WALK : IDLE);
        }));
        controllers.add(new AnimationController<>("action", 3, state -> PlayState.STOP).triggerableAnim("happy", EVEN_BLIJ).triggerableAnim("praat", PRAAT));
    }
}
