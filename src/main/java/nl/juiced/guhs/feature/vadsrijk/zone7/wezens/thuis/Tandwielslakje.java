package nl.juiced.guhs.feature.vadsrijk.zone7.wezens.thuis;

import java.util.UUID;

import javax.annotation.Nullable;

import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.util.GeckoLibUtil;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.StemBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/**
 * The Tandwielslakje at home (survival, any dimension but the Vadsrijk): a little wind-up copper snail with a brass gear for a shell.
 * It sits where you put it (the Opwindsleuteltje, {@link SlakjeThuis}), never takes damage, is saved with the world, and every 5 s gives
 * two random crops within {@link #STRAAL} blocks one extra growth tick (vanilla's own random tick: about a third faster growth for a
 * patch of ~80 crops, nothing for a crop that is already ripe). Cheap: two block reads per 5 s, nothing else.
 * <p>One per player: the owner's player data holds a generation number; a snail of an older generation (you placed a new one) goes
 * when it sees its owner online. Sneak + right-click (owner) sends it home; right-click says hello.
 */
public class Tandwielslakje extends PathfinderMob implements GeoEntity {
    public static final int STRAAL = 4, ELKE = 100, PER_KEER = 2;
    private static final RawAnimation STIL = RawAnimation.begin().thenLoop("idle");
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    @Nullable
    private UUID eigenaar;
    private int generatie;
    /** Gametests: extra growth ticks given / that made a crop grow. */
    public int tikken, gegroeid;

    public Tandwielslakje(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        setInvulnerable(true);
        setPersistenceRequired();
    }

    public static AttributeSupplier attributen() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 10).add(Attributes.MOVEMENT_SPEED, 0.0).add(Attributes.KNOCKBACK_RESISTANCE, 1.0).build();
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(5, new LookAtPlayerGoal(this, Player.class, 6f));
    }

    void zet(UUID eigenaar, int generatie) {
        this.eigenaar = eigenaar;
        this.generatie = generatie;
    }

    @Nullable
    public UUID eigenaar() {
        return eigenaar;
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double d) {
        return false;
    }

    /** Is this block a crop the snail may help (vanilla crops, stems and anything tagged as a crop)? */
    public static boolean gewas(BlockState s) {
        return (s.getBlock() instanceof CropBlock || s.getBlock() instanceof StemBlock || s.is(BlockTags.CROPS)) && s.getBlock() instanceof BonemealableBlock;
    }

    /** One round: {@link #PER_KEER} random spots in the radius get one random tick if they hold a crop (gametests call it too). */
    public int help(ServerLevel sl) {
        int n = 0;
        BlockPos c = blockPosition();
        for (int i = 0; i < PER_KEER; i++) {
            BlockPos p = c.offset(getRandom().nextInt(STRAAL * 2 + 1) - STRAAL, getRandom().nextInt(3) - 1, getRandom().nextInt(STRAAL * 2 + 1) - STRAAL);
            if (!sl.isLoaded(p)) {
                continue;
            }
            BlockState s = sl.getBlockState(p);
            if (!gewas(s)) {
                continue;
            }
            tikken++;
            s.randomTick(sl, p, sl.getRandom());
            if (sl.getBlockState(p) != s) {
                gegroeid++;
                n++;
                sl.sendParticles(ParticleTypes.HAPPY_VILLAGER, p.getX() + 0.5, p.getY() + 0.6, p.getZ() + 0.5, 3, 0.25, 0.2, 0.25, 0);
            }
        }
        return n;
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel sl)) {
            return;
        }
        setDeltaMovement(getDeltaMovement().multiply(0, 1, 0));
        if ((tickCount + getId()) % ELKE == 0) {
            if (nl.juiced.guhs.feature.vadsrijk.kern.Vadsrijk.in(sl)) {
                discard();   // (never in the Vadsrijk: there pets walk along with you)
                return;
            }
            if (eigenaar != null && sl.getServer().getPlayerList().getPlayer(eigenaar) instanceof ServerPlayer p && SlakjeThuis.generatie(p) != generatie) {
                discard();   // its owner placed a newer one
                return;
            }
            help(sl);
            if (getRandom().nextInt(3) == 0) {
                sl.sendParticles(ParticleTypes.CLOUD, getX(), getY() + 0.5, getZ(), 2, 0.05, 0.05, 0.05, 0.01);
            }
        }
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) {
            return InteractionResult.PASS;
        }
        if (level().isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        boolean van = player.getUUID().equals(eigenaar);
        if (van && player.isSecondaryUseActive()) {
            naarHuis(true);
            player.sendOverlayMessage(Component.translatable("vadsrijk.z7wezens.slakje.weg").withStyle(ChatFormatting.LIGHT_PURPLE));
            return InteractionResult.SUCCESS_SERVER;
        }
        if (van) {
            player.sendOverlayMessage(Component.translatable("vadsrijk.z7wezens.slakje.hoi." + getRandom().nextInt(3)).withStyle(ChatFormatting.LIGHT_PURPLE));
            if (level() instanceof ServerLevel sl) {
                sl.sendParticles(ParticleTypes.HEART, getX(), getY() + 0.6, getZ(), 2, 0.2, 0.1, 0.2, 0);
            }
        } else {
            player.sendOverlayMessage(Component.translatable("vadsrijk.z7wezens.slakje.van_iemand").withStyle(ChatFormatting.GRAY));
        }
        level().playSound(null, blockPosition(), SoundEvents.COPPER_BULB_TURN_ON, SoundSource.NEUTRAL, 0.5f, 1.8f);
        return InteractionResult.SUCCESS_SERVER;
    }

    /** Gone (with a little poof). */
    void naarHuis(boolean poef) {
        if (poef) {
            poef();
        }
        discard();
    }

    void poef() {
        if (level() instanceof ServerLevel sl) {
            Vec3 v = position().add(0, 0.3, 0);
            sl.sendParticles(ParticleTypes.CLOUD, v.x, v.y, v.z, 8, 0.25, 0.2, 0.25, 0.02);
            sl.sendParticles(ParticleTypes.CHERRY_LEAVES, v.x, v.y, v.z, 8, 0.3, 0.2, 0.3, 0.02);
        }
    }

    @Override
    protected Component getTypeName() {
        return Component.translatable("vadsrijk.huisdier.tandwielslakje.naam");
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput out) {
        super.addAdditionalSaveData(out);
        if (eigenaar != null) {
            out.store("Eigenaar", UUIDUtil.CODEC, eigenaar);
        }
        out.putInt("Generatie", generatie);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput in) {
        super.readAdditionalSaveData(in);
        eigenaar = in.read("Eigenaar", UUIDUtil.CODEC).orElse(null);
        generatie = in.getIntOr("Generatie", 0);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<Tandwielslakje>("main", 3, state -> state.setAndContinue(STIL)));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
