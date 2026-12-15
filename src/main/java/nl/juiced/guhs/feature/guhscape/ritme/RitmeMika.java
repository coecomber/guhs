package nl.juiced.guhs.feature.guhscape.ritme;

import java.util.UUID;

import javax.annotation.Nullable;

import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.object.PlayState;
import com.geckolib.util.GeckoLibUtil;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.guhscape.gevecht.GsMonsterStats;
import nl.juiced.guhs.feature.guhscape.gevecht.GsVechter;
import nl.juiced.guhs.feature.guhscape.ritme.RitmeKegel.Kant;

/**
 * The ritme-Mika: a big Mika (the Mika model drawn three times as large, {@code client.RitmeMikaRenderer}) that sits with its back
 * against the arena wall and slams left / middle / right on the beat ({@link RitmeArena}). It never walks or turns; its body tiles are
 * walls (barriers) so nobody stands under it. It has its own Levenspunten ({@link #hp}; the vanilla health is only a big buffer for
 * the red hurt flash) and is a {@link GsVechter}: players hit it with "Aanvallen". Only the player whose fight it is may attack it,
 * and only while the fight runs. Never saved (an arena fight does not survive a restart).
 * <p>
 * A {@link LivingEntity}, not a Mob: it needs no AI, and the kern turns every unknown Mob away in Guhscape, also on the client
 * (where entity tags are not known), so a Mob would never be drawn.
 */
public class RitmeMika extends LivingEntity implements GeoEntity, GsVechter {
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation SIFON_PAUZE = RawAnimation.begin().thenLoop("sifon_pauze");
    private static final RawAnimation WOEST = RawAnimation.begin().thenLoop("enrage_idle");
    /** What he does between the slams ({@link #MODUS}): beating time, waiting at the siphons, or shaking with rage. */
    public static final int GEWOON = 0, SIFONS = 1, WOEDEND = 2;
    /** The one-off animations of the "toestand" controller (names = the model's own). */
    public static final String OPDUIKEN = "opduiken", DOOD = "dood", ENRAGE = "enrage", SIFON_TREFFER = "sifon_treffer",
            SIFON_SCHOKGOLF = "sifon_schokgolf", BLIKSEM = "bliksem";
    /** Where in those animations things happen (s, at speed 1; notitie.md): the shockwave and the lightning strike. */
    public static final double SCHOKGOLF_RAAK = 1.8, BLIKSEM_RAAK = 1.2;
    private static final EntityDataAccessor<Integer> MODUS = SynchedEntityData.defineId(RitmeMika.class, EntityDataSerializers.INT);
    /** The slam animations last {@link #SLAG_LENGTE} s and land at {@link #SLAG_RAAK} s at speed 1 (the model's own beat: 7 ticks). */
    public static final double SLAG_LENGTE = 4.2, SLAG_RAAK = 2.4;
    /** The beat (game ticks between slams), known on the client too: the slams are played at speed 7 / beat. */
    private static final EntityDataAccessor<Integer> MAAT = SynchedEntityData.defineId(RitmeMika.class, EntityDataSerializers.INT);
    /** The chosen level (ordinal of RitmeNiveau), so the client's menu line and tooltip show the right combat level. */
    private static final EntityDataAccessor<Integer> NIVEAU = SynchedEntityData.defineId(RitmeMika.class, EntityDataSerializers.INT);
    /** Server: ticks until it rises (a moment after joining, so the clients already know it), ticks until a fallen one is gone. */
    private int opduikenOver = -1, wegOver = -1;
    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);

    public RitmeNiveau niveau = RitmeNiveau.MAKKELIJK;
    public int hp = RitmeNiveau.MAKKELIJK.hp;
    /** Whose fight this is. */
    @Nullable
    public UUID speler;
    /** May he be hit now (the fight runs)? */
    public boolean open;
    /** Where it sits (its feet, the middle of the body). */
    @Nullable
    private Vec3 plek;

    public RitmeMika(EntityType<? extends LivingEntity> type, Level level) {
        super(type, level);
        setNoGravity(true);
        noPhysics = true;
    }

    public static AttributeSupplier.Builder attributen() {
        return LivingEntity.createLivingAttributes().add(Attributes.MAX_HEALTH, 1000.0).add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
    }

    /** Sit here (feet), facing +z (south), for this level. */
    public void zet(Vec3 voeten, RitmeNiveau n, UUID wie) {
        plek = voeten;
        niveau = n;
        hp = n.hp;
        speler = wie;
        snapTo(voeten.x, voeten.y, voeten.z, 0f, 0f);
        kijkRecht();
        entityData.set(MAAT, n.interval);
        entityData.set(NIVEAU, n.ordinal());
        opduikenOver = 3;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(MAAT, 7);
        builder.define(MODUS, GEWOON);
        builder.define(NIVEAU, RitmeNiveau.MAKKELIJK.ordinal());
    }

    /** How fast the slams play for a beat of this many game ticks: the model's 7-tick slam fills exactly one beat. */
    public static double snelheid(int interval) {
        return 7.0 / Math.max(1, interval);
    }

    /**
     * How many server ticks (1/20 s) before the beat a slam animation has to start so that its hit ({@link #SLAG_RAAK} s into the
     * animation, at {@link #snelheid}) lands exactly on the beat (rounded to a server tick: at most 0.025 s off).
     */
    public static int voorsprong(int interval) {
        return (int) Math.round(SLAG_RAAK / snelheid(interval) * 20.0);
    }

    private void kijkRecht() {
        setYRot(0f);
        setYBodyRot(0f);
        setYHeadRot(0f);
        yRotO = 0f;
        yBodyRotO = 0f;
        yHeadRotO = 0f;
        setXRot(0f);
    }

    @Override
    public HumanoidArm getMainArm() {
        return HumanoidArm.RIGHT;
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide() && plek != null && isAlive()) {
            setPos(plek.x, plek.y, plek.z);
            setDeltaMovement(Vec3.ZERO);
            kijkRecht();
            if (opduikenOver >= 0 && opduikenOver-- == 0) {
                speel(OPDUIKEN);
            }
            if (wegOver >= 0 && wegOver-- == 0) {
                discard();
            }
        }
    }

    /** Between the slams: {@link #GEWOON}, {@link #SIFONS} or {@link #WOEDEND}. */
    public void modus(int m) {
        entityData.set(MODUS, m);
    }

    public int modus() {
        return entityData.get(MODUS);
    }

    /** One of the one-off animations ({@link #OPDUIKEN}, {@link #ENRAGE}, {@link #SIFON_TREFFER}, ...), at speed 1. */
    public void speel(String animatie) {
        triggerAnim("toestand", animatie);
    }

    /** Rises from the floor again (a new attempt): the model's "opduiken" (3 s). */
    public void duikOp() {
        stopTriggeredAnim("slag", null);
        modus(GEWOON);
        opduikenOver = 1;
    }

    /** The slam animation for this side, started {@link #voorsprong} server ticks before the beat (RitmeArena plans it). */
    public void slag(Kant k) {
        triggerAnim("slag", k.id());
    }

    public boolean levend() {
        return isAlive() && hp > 0 && !isRemoved() && wegOver < 0;
    }

    // =====================================================================================================================
    // GsVechter
    // =====================================================================================================================

    @Override
    public GsMonsterStats gsStats() {
        RitmeNiveau n = level().isClientSide() ? RitmeNiveau.values()[Math.max(0, Math.min(RitmeNiveau.values().length - 1, entityData.get(NIVEAU)))] : niveau;
        return new GsMonsterStats("entity.guhs.gs_ritme_mika", n.level, n.hp, 1, 1, 1, 1, 1, 0, 0, 0, 0, 0);
    }

    @Override
    public int gsHp() {
        return hp;
    }

    @Override
    public void gsZetHp(int nieuw) {
        hp = Math.max(0, nieuw);
    }

    @Override
    public boolean gsAanvalbaar(ServerPlayer p) {
        return open && levend() && p.getUUID().equals(speler);
    }

    /** The frame's (0, 0) of the slot this Mika stands in. */
    private net.minecraft.core.BlockPos anker() {
        int slot = RitmeArena.slotVan(blockPosition());
        return slot < 0 ? blockPosition() : RitmeArena.anker(slot);
    }

    /** Melee only along a side of the body, not at a corner (RitmeKegel). */
    @Override
    public boolean gsMeleePlek(net.minecraft.core.BlockPos t, net.minecraft.core.BlockPos tile) {
        net.minecraft.core.BlockPos a = anker();
        return RitmeKegel.melee(t.getX() - a.getX(), t.getZ() - a.getZ());
    }

    /** Bows and spells measure to the nearest tile of the 3x5 body. */
    @Override
    public int gsAfstand(net.minecraft.core.BlockPos t, net.minecraft.core.BlockPos tile) {
        net.minecraft.core.BlockPos a = anker();
        int x = t.getX() - a.getX(), z = t.getZ() - a.getZ();
        int dx = Math.max(Math.abs(x) - RitmeKegel.LIJF_X, 0);
        int dz = Math.max(Math.max(RitmeKegel.LIJF_Z0 - z, z - RitmeKegel.LIJF_Z1), 0);
        return Math.max(dx, dz);
    }

    /** Clicked during the countdown: walk there and hit as soon as it starts. */
    @Override
    public boolean gsEvenWachten(ServerPlayer p) {
        return levend() && p.getUUID().equals(speler);
    }

    /** Practice: no XP. */
    @Override
    public boolean gsGeeftXp() {
        return false;
    }

    @Override
    public void gsGeraakt(ServerPlayer door, int schade) {
        if (schade > 0 && level() instanceof ServerLevel sl) {
            invulnerableTime = 0;
            hurtServer(sl, sl.damageSources().generic(), 0.01f);   // (only the red flash)
            setHealth(getMaxHealth());
            triggerAnim("geraakt", "geraakt");
        }
    }

    @Override
    public void gsDood(ServerPlayer doder) {
        RitmeArena.mikaVerslagen(this, doder);
    }

    /** Beaten: the model's own fall ("dood": slumps forward, the headdress slides off, the core goes dark), gone 3 s later. */
    public void val() {
        if (!level().isClientSide() && wegOver < 0) {
            open = false;
            hp = 0;
            stopTriggeredAnim("slag", null);
            speel(DOOD);
            wegOver = 60;
        }
    }

    // =====================================================================================================================
    // a statue that only RitmeArena moves
    // =====================================================================================================================

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void pushEntities() {
    }

    @Override
    public void push(Entity entity) {
    }

    @Override
    public boolean isPushedByFluid() {
        return false;
    }

    @Override
    protected int getBaseExperienceReward(ServerLevel level) {
        return 0;
    }

    @Override
    protected boolean shouldDropLoot(ServerLevel level) {
        return false;
    }

    @Override
    protected void tickDeath() {
        deathTime++;
        if (deathTime >= 20 && !level().isClientSide() && !isRemoved()) {
            remove(RemovalReason.KILLED);
        }
    }

    @Override
    public boolean isInvulnerableTo(ServerLevel level, DamageSource source) {
        return false;
    }

    // =====================================================================================================================
    // GeckoLib
    // =====================================================================================================================

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<RitmeMika>("main", 4, state -> state.setAndContinue(switch (state.animatable().modus()) {
            case SIFONS -> SIFON_PAUZE;
            case WOEDEND -> WOEST;
            default -> IDLE;
        })));
        // the slams, at the speed of the beat (7 / interval: the hit at 2.4 s lands on the beat, see voorsprong)
        AnimationController<RitmeMika> slag = new AnimationController<>("slag", 0, state -> {
            state.controller().setAnimationSpeed(snelheid(state.animatable().entityData.get(MAAT)));
            return PlayState.STOP;
        });
        for (Kant k : Kant.values()) {
            slag.triggerableAnim(k.id(), RawAnimation.begin().thenPlay(k.animatie()));
        }
        controllers.add(slag);
        AnimationController<RitmeMika> toestand = new AnimationController<>("toestand", 0, state -> PlayState.STOP);
        for (String a : new String[] {OPDUIKEN, ENRAGE, SIFON_TREFFER, SIFON_SCHOKGOLF, BLIKSEM}) {
            toestand.triggerableAnim(a, RawAnimation.begin().thenPlay(a));
        }
        toestand.triggerableAnim(DOOD, RawAnimation.begin().thenPlayAndHold(DOOD));
        controllers.add(toestand);
        controllers.add(new AnimationController<RitmeMika>("geraakt", 0, state -> PlayState.STOP)
                .triggerableAnim("geraakt", RawAnimation.begin().thenPlay("geraakt")));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return geoCache;
    }
}
