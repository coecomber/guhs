package nl.juiced.guhs.feature.vadsrijk.zone11.wezens.figuren;

import javax.annotation.Nullable;

import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.object.PlayState;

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
import nl.juiced.guhs.feature.vadsrijk.npc.RijkGuh;

/**
 * A member of the cast of Het Keizerrijk: everything an NPC guh does (quests, markers, dialogue, portraits) with its own model
 * ({@code vr_zone11_npc_<rol>}); it talks (animation {@code praat}) when you click it.
 */
public class Z11Figuur extends RijkGuh {
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle"), WALK = RawAnimation.begin().thenLoop("walk"),
            BLIJ = RawAnimation.begin().thenLoop("blij"), EVEN_BLIJ = RawAnimation.begin().thenPlay("blij"), PRAAT = RawAnimation.begin().thenPlay("praat");
    private final String soort;

    public Z11Figuur(EntityType<? extends TamableAnimal> type, Level level, String soort) {
        super(type, level);
        this.soort = soort;
    }

    public String soort() {
        return soort;
    }

    @Override
    protected EntityDimensions getDefaultDimensions(Pose pose) {
        Z11Figuren.Maat m = Z11Figuren.maat(getType());
        return EntityDimensions.scalable(m.breed(), m.hoog()).withEyeHeight(m.hoog() * 0.8f)
                .withAttachments(EntityAttachments.builder().attach(EntityAttachment.NAME_TAG, 0f, Math.max(m.hoog(), m.top()), 0f));
    }

    @Override
    public void stelIn(nl.juiced.guhs.feature.vadsrijk.npc.NpcDef d) {
        super.stelIn(d);
        String tag = Z11Figuren.SET_TAG.get(d.id());
        if (tag != null) {
            addTag(tag);
        }
    }

    /** The person: the second figure {@code <id>_na} answers as {@code <id>} (quests, markers and talk never notice the swap). */
    @Override
    public String npcId() {
        String id = super.npcId();
        return id != null && id.endsWith("_na") ? id.substring(0, id.length() - 3) : id;
    }

    @Override
    public boolean broadcastToPlayer(ServerPlayer player) {
        if (!super.broadcastToPlayer(player)) {
            return false;
        }
        for (var z : Z11Figuren.ZICHT) {
            if (!z.test(player, super.npcId())) {   // (the figure's own id: "_na" is the second set)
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
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>("main", 4, state -> {
            if (emotes.animation() != null) {
                return state.setAndContinue(BLIJ);
            }
            return state.setAndContinue(state.isMoving() ? WALK : IDLE);
        }));
        controllers.add(new AnimationController<>("action", 3, state -> PlayState.STOP).triggerableAnim("happy", EVEN_BLIJ).triggerableAnim("praat", PRAAT));
    }
}
