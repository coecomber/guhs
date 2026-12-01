package nl.juiced.guhs.feature.vadsrijk.zone9.figuren;

import java.util.Map;
import java.util.Set;

import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.object.PlayState;

import javax.annotation.Nullable;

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
 * A talking figure of Het Opengeslagen Boek: everything an NPC guh does (quests, markers, dialogue, portraits) with its own model
 * ({@code vr_z9_npc_<soort>}) and its own quirk as idle animation; it talks when you click it. Z's, notes, glitters, hearts and steam are
 * particles. Nothing of the guh's own sounds.
 */
public class Z9Figuur extends RijkGuh {
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle"), WALK = RawAnimation.begin().thenLoop("walk"),
            BLIJ = RawAnimation.begin().thenLoop("blij"), EVEN_BLIJ = RawAnimation.begin().thenPlay("blij"), PRAAT = RawAnimation.begin().thenPlay("praat");
    /** Who never walks on legs: bed, throne, log, slipper, nest (they keep their idle while moved). */
    private static final Set<String> STAAT = Set.of("doornguhsje", "wolfbed", "kikkerblub", "koor", "truffel", "vlasje", "huurder");

    /** A particle of the mod, every so many ticks, at this part of the model's height, this wide. */
    private record Deeltje(String id, int om, float hoogte, float breed) {
    }

    private static final Map<String, Deeltje> DEELTJES = Map.ofEntries(Map.entry("geeuw", new Deeltje("guh_zzz", 34, 0.95f, 0.3f)),
            Map.entry("tukje", new Deeltje("guh_zzz", 34, 0.8f, 0.3f)), Map.entry("doornguhsje", new Deeltje("guh_zzz", 40, 0.7f, 0.3f)),
            Map.entry("koor", new Deeltje("zangnootje", 24, 0.9f, 1.4f)), Map.entry("guheizer", new Deeltje("glinstering", 14, 0.5f, 1.8f)),
            Map.entry("sleep", new Deeltje("glinstering", 30, 0.3f, 1.2f)), Map.entry("hein", new Deeltje("gezellig_hartje", 50, 0.6f, 0.6f)),
            Map.entry("wolf", new Deeltje("theestoom", 26, 0.45f, 0.3f)), Map.entry("stamppot", new Deeltje("theestoom", 26, 0.5f, 0.5f)),
            Map.entry("wolfbed", new Deeltje("theestoom", 30, 0.5f, 0.4f)));
    private final String soort;

    public Z9Figuur(EntityType<? extends TamableAnimal> type, Level level, String soort) {
        super(type, level);
        this.soort = soort;
    }

    public String soort() {
        return soort;
    }

    /** The mod's particles this class uses (for the test). */
    static Set<String> deeltjes() {
        Set<String> s = new java.util.TreeSet<>();
        DEELTJES.values().forEach(d -> s.add(d.id()));
        return s;
    }

    @Override
    protected EntityDimensions getDefaultDimensions(Pose pose) {
        Z9Figuren.Maat m = Z9Figuren.maat(getType());
        return EntityDimensions.scalable(m.breed(), m.hoog()).withEyeHeight(m.hoog() * 0.8f)
                .withAttachments(EntityAttachments.builder().attach(EntityAttachment.NAME_TAG, 0f, Math.max(m.hoog(), m.top()), 0f));
    }

    @Override
    public boolean broadcastToPlayer(ServerPlayer player) {
        if (!super.broadcastToPlayer(player)) {
            return false;
        }
        for (var z : Z9Figuren.ZICHT) {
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
            double h = Z9Figuren.maat(getType()).top() * getScale();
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
