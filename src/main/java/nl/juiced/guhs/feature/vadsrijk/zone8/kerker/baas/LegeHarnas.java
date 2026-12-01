package nl.juiced.guhs.feature.vadsrijk.zone8.kerker.baas;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import javax.annotation.Nullable;

import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.object.PlayState;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.kern.Element;
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;
import nl.juiced.guhs.feature.vadsrijk.kern.Status;
import nl.juiced.guhs.feature.vadsrijk.kern.Statussen;
import nl.juiced.guhs.feature.vadsrijk.kern.scene.RijkScenes;
import nl.juiced.guhs.feature.vadsrijk.zone3.bazen.Z3Doel;
import nl.juiced.guhs.feature.vadsrijk.zone6.wezens.Z6Vfx;
import nl.juiced.guhs.feature.vadsrijk.zone7.wezens.Z7Vfx;
import nl.juiced.guhs.feature.vadsrijk.zone8.kerker.Z8KerkerPlekken;
import nl.juiced.guhs.feature.vadsrijk.zone8.kerker.Z8KerkerRegistry;
import nl.juiced.guhs.feature.vadsrijk.zone8.kerker.Z8KerkerToegang;

/**
 * Het Lege Harnas van Koning Guhrthur (end boss of De Kroonruine, lv 80, the Round Table): loose floating pieces that lost each other
 * while waiting; the left glove already sits at the table and drums. "Wie... zit... er... eerst?" It only wakes when somebody taps it
 * politely (right-click), so the hall stays safe for who just comes to sit.
 * <ul>
 *   <li><b>Fase 1</b> - <i>Broodmes</i>: a red cone (24 %). <i>Handschoenen</i>: a red circle under one, then under another ("na u", 24 %).
 *       <i>Laarzen</i>: a row of small circles walks towards somebody (15 % each).</li>
 *   <li><b>Samen zitten</b> (at 66 and 33 %): the armour falls apart (untouchable); its gloves sweep round the table (12 %, jump or step
 *       out). Cushions light up on chairs, one per player: everybody on a chair of his own when the bell goes. Together = the pieces click
 *       together: 6 s stunned, 8 s +50 %. Not together: 24 % for all, and again (after three times it finds itself).</li>
 *   <li><b>Fase 2</b> adds <i>Helmbowling</i> (a rolling helmet along a strip, 22 %), <b>fase 3</b> <i>De laatste knabbel</i> (a yellow
 *       circle: share it) and a faster rotation.</li>
 * </ul>
 */
public class LegeHarnas extends Z8KerkerBaas {
    private static final EntityDataAccessor<Boolean> UITEEN = SynchedEntityData.defineId(LegeHarnas.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> WACHT = SynchedEntityData.defineId(LegeHarnas.class, EntityDataSerializers.BOOLEAN);
    public static final int ZIT_TIJD = 150, PROBEER = 3;
    public static final double STOEL_R = 1.7;
    private final List<Integer> stoelen = new ArrayList<>();
    private int zitT, pogingen, heel, mesCd = 60, handCd = 100, laarsCd = 140, helmCd = 120, knabbelCd = 140;
    private double hoek;
    private final Set<UUID> geveegd = new HashSet<>();
    /** Gametests. */
    public int messen, handen, laarzen, helmen, knabbels, samen, mis;

    public LegeHarnas(EntityType<? extends Monster> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(UITEEN, false);
        b.define(WACHT, true);
    }

    /** In pieces (the "sit together" part). */
    public boolean uiteen() {
        return entityData.get(UITEEN);
    }

    /** Waiting at the table, not awake yet. */
    public boolean wacht() {
        return entityData.get(WACHT) && !geplofd();
    }

    @Override
    public String baasId() {
        return "harnas";
    }

    @Override
    protected String arenaNaam() {
        return Z8KerkerRegistry.ARENA_HARNAS;
    }

    @Override
    protected String melding() {
        return "kerker_klaar";
    }

    @Override
    protected String standInThema() {
        return "grote_demper";
    }

    @Override
    public boolean eindbaas() {
        return true;
    }

    @Override
    protected double xpDeel() {
        return 0.35;
    }

    @Override
    protected String[] actieAnimaties() {
        return new String[] {"aanval", "mes", "hand", "laars", "helm", "samen", "roep"};
    }

    @Override
    protected double hp(int level) {
        return 13500 + 430 * level;
    }

    @Override
    protected double klap(int level) {
        return 24 + 2.65 * level;
    }

    @Override
    public Element standaardElement() {
        return Element.GEEN;
    }

    @Override
    protected double[] fases() {
        return new double[] {0.66, 0.33};
    }

    @Override
    protected double jaagSnelheid() {
        return 0.75;
    }

    @Override
    protected boolean beginSlapend() {
        return true;
    }

    @Override
    protected String slaapKey() {
        return key("harnas.tik");
    }

    @Override
    protected boolean bezig() {
        return uiteen();
    }

    @Override
    protected boolean immuun() {
        return uiteen() || super.immuun();
    }

    @Override
    protected double schadeFactor(@Nullable LivingEntity bron) {
        return heel > 0 ? 1.5 : 1;
    }

    // ---- waking ------------------------------------------------------------------------------------------------------------------------------

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand == InteractionHand.MAIN_HAND && player instanceof ServerPlayer p && !wakker() && !geplofd()) {
            maakWakker(p);
            return InteractionResult.SUCCESS_SERVER;
        }
        return InteractionResult.PASS;
    }

    @Override
    protected void opWakker(@Nullable ServerPlayer p) {
        entityData.set(WACHT, false);
        speel("samen");
        praat("harnas.eerst");
        if (level() instanceof ServerLevel sl) {
            sl.playSound(null, blockPosition(), SoundEvents.ARMOR_EQUIP_NETHERITE.value(), SoundSource.HOSTILE, 2f, 0.6f);
            lichtjes(sl, 40);
        }
    }

    private void lichtjes(ServerLevel sl, int n) {
        sl.sendParticles(new DustParticleOptions(LILA, 1.6f), getX(), getY() + getBbHeight() / 2, getZ(), n, 1.2, 1.6, 1.2, 0.02);
    }

    // ---- sit together ------------------------------------------------------------------------------------------------------------------------

    @Override
    protected void opFase(int fase) {
        kaart(key("harnas.fase" + fase), fase == 3 ? ROOD : PAARS);
        praat("harnas.zin" + fase);
        pogingen = 0;
        if (level() instanceof ServerLevel sl) {
            uitElkaar(sl);
        }
    }

    /** Chair i of the table in this fight. */
    public Vec3 stoel(int i) {
        int[] d = Z8KerkerPlekken.STOELEN.get(i);
        return zMidden().add(d[0], 0, d[1]);
    }

    /** How many chairs light up for this many fighters. */
    public static int stoelenVoor(int spelers) {
        return Math.max(1, Math.min(Z8KerkerPlekken.STOELEN.size(), spelers));
    }

    /** The armour falls apart; the cushions light up (dev/tests too). */
    public void uitElkaar(ServerLevel sl) {
        ruim(Z8KerkerRegistry.KUSSEN.get());
        stoelen.clear();
        zitT = 0;
        hoek = getRandom().nextDouble() * Math.PI * 2;
        entityData.set(UITEEN, true);
        getNavigation().stop();
        setNoGravity(true);
        Vec3 m = zMidden();
        setPos(m.x, m.y + 2.4, m.z);
        List<Integer> alle = new ArrayList<>();
        for (int i = 0; i < Z8KerkerPlekken.STOELEN.size(); i++) {
            alle.add(i);
        }
        java.util.Collections.shuffle(alle, new java.util.Random(getRandom().nextLong()));
        int n = stoelenVoor(strijders().size());
        for (int i = 0; i < n; i++) {
            int s = alle.get(i);
            stoelen.add(s);
            zetDoel(sl, Z8KerkerRegistry.KUSSEN.get(), s, 0, stoel(s).add(0, 0.55, 0));
            Z6Vfx.zuil(sl, stoel(s), 5, ROZE, ZIT_TIJD);
            Z6Vfx.veilig(sl, stoel(s), STOEL_R, ZIT_TIJD);
        }
        kaart(key("harnas.zit"), PAARS);
        zegAlle(key("harnas.zit.uitleg"), ChatFormatting.LIGHT_PURPLE, n);
        sl.playSound(null, blockPosition(), SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 1.4f, 0.6f);
        lichtjes(sl, 60);
    }

    public List<Integer> stoelenNu() {
        return List.copyOf(stoelen);
    }

    /** Does everybody sit, each on a chair of his own (a matching, tests too)? */
    public boolean iedereenZit() {
        List<ServerPlayer> l = strijders();
        int nodig = stoelenVoor(l.size());
        Set<Integer> bezet = new HashSet<>();
        int zitters = 0;
        for (ServerPlayer p : l) {
            for (int s : stoelen) {
                if (!bezet.contains(s) && vlak(p, stoel(s)) <= STOEL_R && Math.abs(p.getY() - stoel(s).y) < 3) {
                    bezet.add(s);
                    zitters++;
                    break;
                }
            }
        }
        return !l.isEmpty() && zitters >= Math.min(nodig, stoelen.size());
    }

    private void zitTick(ServerLevel sl) {
        zitT++;
        Vec3 m = zMidden();
        setPos(m.x, m.y + 2.4, m.z);
        setDeltaMovement(Vec3.ZERO);
        // the gloves sweep round the table: two arms
        hoek += 0.035;
        if (zitT % 20 == 0) {
            geveegd.clear();
        }
        for (int a = 0; a < 2; a++) {
            double h = hoek + a * Math.PI;
            if (zitT % 2 == 0) {
                for (double r = 4; r <= 15; r += 1.2) {
                    sl.sendParticles(new DustParticleOptions(0xFF4A4A, 1.5f), m.x + Math.cos(h) * r, m.y + 0.35, m.z + Math.sin(h) * r, 1, 0.1, 0.05, 0.1, 0);
                }
            }
            if (zitT > 30) {
                Vec3 eind = m.add(Math.cos(h) * 15, 0, Math.sin(h) * 15), begin = m.add(Math.cos(h) * 4, 0, Math.sin(h) * 4);
                for (ServerPlayer p : strijders()) {
                    if (p.onGround() && !geveegd.contains(p.getUUID()) && inStrook(p.position(), begin, eind, 0.6)) {
                        geveegd.add(p.getUUID());
                        mech(p, 0.12, "harnas_veeg");
                    }
                }
            }
        }
        int rest = ZIT_TIJD - zitT;
        if (rest == 100 || rest == 60 || rest == 40 || rest == 20) {
            sl.playSound(null, blockPosition(), SoundEvents.NOTE_BLOCK_HAT.value(), SoundSource.HOSTILE, 2f, 1f);
            zegAlle(key("harnas.zit.tel"), ChatFormatting.LIGHT_PURPLE, rest / 20);
        }
        if (zitT >= ZIT_TIJD) {
            bel(sl);
        }
    }

    /** The bell (dev/tests too). */
    public void bel(ServerLevel sl) {
        sl.playSound(null, blockPosition(), SoundEvents.BELL_BLOCK, SoundSource.HOSTILE, 3f, 0.9f);
        if (iedereenZit()) {
            klik(sl, true);
            return;
        }
        mis++;
        for (ServerPlayer p : strijders()) {
            mech(p, 0.24, "harnas_niet_samen");
        }
        zegAlle(key("harnas.zit.mis"), ChatFormatting.RED);
        if (++pogingen >= PROBEER) {
            klik(sl, false);
        } else {
            uitElkaar(sl);
        }
    }

    /** Klik, klak, klok. */
    private void klik(ServerLevel sl, boolean goed) {
        entityData.set(UITEEN, false);
        setNoGravity(false);
        ruim(Z8KerkerRegistry.KUSSEN.get());
        stoelen.clear();
        Vec3 m = zMidden().add(0, 0, -7);
        setPos(m.x, m.y, m.z);
        speel("samen");
        for (int i = 0; i < 3; i++) {
            float toon = 0.8f + 0.2f * i;
            later(4 + 6 * i, () -> sl.playSound(null, blockPosition(), SoundEvents.ARMOR_EQUIP_IRON.value(), SoundSource.HOSTILE, 2f, toon));
        }
        rustT = 30;
        if (goed) {
            samen++;
            heel = 160;
            Statussen.geef(this, Status.VERDOOFD, 120, 1, null);
            kaart(key("harnas.samen"), GOUD);
            lichtjes(sl, 80);
        } else {
            zegAlle(key("harnas.vanzelf"), ChatFormatting.GRAY);
        }
    }

    // ---- the moves ---------------------------------------------------------------------------------------------------------------------------

    public void mes(ServerLevel sl, @Nullable ServerPlayer op) {
        ServerPlayer d = op != null ? op : zDoel();
        if (d == null) {
            return;
        }
        messen++;
        kijkNaar(d.position());
        Vec3 c = position();
        Vec3 dir = voor();
        Z7Vfx.kegel(sl, c, dir, 9, 100, tg(28), ROOD);
        speel("mes");
        Z6Vfx.cast(this, "harnas_mes", tg(28));
        later(tg(28), () -> {
            sl.playSound(null, blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.HOSTILE, 2f, 0.6f);
            for (ServerPlayer p : strijders()) {
                Vec3 v = p.position().subtract(c).multiply(1, 0, 1);
                if (v.lengthSqr() <= 81 && (v.lengthSqr() < 2 || v.normalize().dot(dir) > Math.cos(Math.toRadians(50))) && Math.abs(p.getY() - c.y) < 3) {
                    mech(p, 0.24, "harnas_mes");
                    duw(p, c, 0.9);
                }
            }
        });
    }

    /** One glove, then the other: "na u" (dev/tests too). */
    public void handschoenen(ServerLevel sl, List<ServerPlayer> l) {
        if (l.isEmpty()) {
            return;
        }
        handen++;
        speel("hand");
        ServerPlayer a = l.get(getRandom().nextInt(l.size())), b = l.get(getRandom().nextInt(l.size()));
        inslag(voetVan(a), 3, 30, 0.24, "harnas_hand", null, ParticleTypes.CRIT);
        later(16, () -> {
            if (b.isAlive() && zDoetMee(b) && !uiteen()) {
                inslag(voetVan(b), 3, 30, 0.24, "harnas_hand", null, ParticleTypes.CRIT);
            }
        });
    }

    /** The boots walk towards somebody: a row of circles (dev/tests too). */
    public void laarzen(ServerLevel sl, @Nullable ServerPlayer op) {
        ServerPlayer d = op != null ? op : afstandsDoel();
        if (d == null) {
            return;
        }
        laarzen++;
        speel("laars");
        Vec3 van = position(), weg = d.position().subtract(van).multiply(1, 0, 1);
        Vec3 dir = weg.lengthSqr() < 0.1 ? voor() : weg.normalize();
        Vec3 zij = new Vec3(-dir.z, 0, dir.x);
        for (int i = 0; i < 6; i++) {
            Vec3 v = voetVan(van.add(dir.scale(2.5 + 2.4 * i)).add(zij.scale(i % 2 == 0 ? 0.9 : -0.9)));
            int wacht = i * 7;
            later(wacht, () -> {
                if (!uiteen()) {
                    inslag(v, 2, 24, 0.15, "harnas_laars", null, ParticleTypes.POOF);
                }
            });
        }
    }

    /** The helmet rolls along a strip and back (dev/tests too). */
    public void helm(ServerLevel sl, @Nullable ServerPlayer op) {
        ServerPlayer d = op != null ? op : zDoel();
        if (d == null) {
            return;
        }
        helmen++;
        kijkNaar(d.position());
        speel("helm");
        Vec3 van = position(), naar = voetVan(van.add(voor().scale(16)));
        rol(van, naar, 2.6, 28, 16, 0.22, "harnas_helm", ParticleTypes.CRIT, null);
        later(tg(28) + 20, () -> {
            if (!uiteen()) {
                rol(naar, van, 2.6, 14, 16, 0.22, "harnas_helm", ParticleTypes.CRIT, null);
            }
        });
    }

    public void knabbel(ServerLevel sl, @Nullable ServerPlayer op) {
        ServerPlayer d = op != null ? op : zDoel();
        if (d == null) {
            return;
        }
        knabbels++;
        speel("roep");
        praat("harnas.knabbel");
        stapel(voetVan(d), 3.5, 60, 0.42, 0.3, 2, "harnas_knabbel", ok -> {
            if (ok) {
                sl.sendParticles(ParticleTypes.HEART, getX(), getY() + getBbHeight(), getZ(), 6, 0.8, 0.4, 0.8, 0);
            }
        });
    }

    @Override
    protected void kiesAanval(ServerLevel sl, List<ServerPlayer> l) {
        if (l.isEmpty() || uiteen()) {
            return;
        }
        int sneller = fase() >= 3 ? 40 : 0;
        if (fase() >= 3 && knabbelCd <= 0) {
            knabbel(sl, null);
            knabbelCd = 340;
            rustT = tg(60) + 10;
            laatsteAanval = "knabbel";
        } else if (fase() >= 2 && helmCd <= 0) {
            helm(sl, null);
            helmCd = 220 - sneller;
            rustT = tg(28) + 40;
            laatsteAanval = "helm";
        } else if (laarsCd <= 0) {
            laarzen(sl, null);
            laarsCd = 200 - sneller;
            rustT = 70;
            laatsteAanval = "laarzen";
        } else if (handCd <= 0) {
            handschoenen(sl, l);
            handCd = 150 - sneller;
            rustT = 46;
            laatsteAanval = "handschoenen";
        } else if (mesCd <= 0) {
            mes(sl, null);
            mesCd = 130 - sneller;
            rustT = tg(28) + 16;
            laatsteAanval = "mes";
        } else {
            rustT = 10;
        }
    }

    @Override
    protected void bijt(ServerLevel sl, ServerPlayer d) {
        speel("aanval");
        zRaak(d, 0.9, "harnas_tik");
    }

    @Override
    protected void vecht(ServerLevel sl, List<ServerPlayer> l) {
        mesCd--;
        handCd--;
        laarsCd--;
        helmCd--;
        knabbelCd--;
        if (uiteen()) {
            zitTick(sl);
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel sl)) {
            return;
        }
        if (heel > 0) {
            heel--;
        }
        if (tickCount == 3 && arena() != null && !wakker()) {   // (the arena's middle is the table itself: wait behind it)
            Vec3 m = zMidden().add(0, 0, -8);
            setPos(m.x, m.y, m.z);
            kijkNaar(zMidden());
        }
        if (!wakker() && !geplofd()) {
            setDeltaMovement(0, Math.min(0, getDeltaMovement().y), 0);
            if (tickCount % 30 == 0) {
                lichtjes(sl, 4);
            }
            if (tickCount % 45 == 0) {   // the left glove drums on the table
                BlockPos t = BlockPos.containing(zMidden().add(2, 1, -2));
                for (int i = 0; i < 4; i++) {
                    float toon = 0.9f + 0.1f * i;
                    later(i * 4, () -> sl.playSound(null, t, SoundEvents.NOTE_BLOCK_BASEDRUM.value(), SoundSource.AMBIENT, 0.35f, toon));
                }
            }
        }
        if (uiteen() && wakker() && strijders().isEmpty() && !geplofd()) {
            setDeltaMovement(Vec3.ZERO);   // (nobody left: the empty arena resets it)
        }
    }

    @Override
    public boolean magIntro(ServerPlayer p) {
        return super.magIntro(p);
    }

    // ---- defeat ------------------------------------------------------------------------------------------------------------------------------

    @Override
    protected void opPlof() {
        entityData.set(UITEEN, false);
        setNoGravity(false);
        speel("samen");
        super.opPlof();
        praat("harnas.blij.1");
        if (level() instanceof ServerLevel sl) {
            for (int i = 0; i < 3; i++) {
                float toon = 0.9f + 0.25f * i;
                nl.juiced.guhs.feature.vadsrijk.bazen.BazenRegistry.later(sl.getServer(), 6 + 8 * i, () -> sl.playSound(null, blockPosition(),
                        SoundEvents.ARMOR_EQUIP_IRON.value(), SoundSource.NEUTRAL, 2f, toon));
            }
            nl.juiced.guhs.feature.vadsrijk.bazen.BazenRegistry.later(sl.getServer(), 70, () -> {
                if (!isRemoved()) {
                    praat("harnas.blij.2");
                }
            });
        }
    }

    @Override
    protected int plofDuur() {
        return 200;
    }

    @Override
    protected void opgevrolijkt(ServerPlayer p) {
        Spelers.data(p).gezien.add(Z8KerkerToegang.KLAAR);
        RijkScenes.titel(p, Component.translatable(key("titel.klaar")).withStyle(ChatFormatting.GOLD), Component.translatable(key("titel.klaar.onder")), 80, GOUD);
        p.sendSystemMessage(Component.translatable(key("lift.terug")).withStyle(ChatFormatting.LIGHT_PURPLE));
    }

    // ---- GeckoLib ----------------------------------------------------------------------------------------------------------------------------

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        RawAnimation idle = RawAnimation.begin().thenLoop("idle"), walk = RawAnimation.begin().thenLoop("walk"), wacht = RawAnimation.begin().thenLoop("wacht"),
                uit = RawAnimation.begin().thenLoop("uiteen"), blij = RawAnimation.begin().thenLoop("blij");
        controllers.add(new AnimationController<LegeHarnas>("beweeg", 10, state -> state.setAndContinue(
                geplofd() ? blij : uiteen() ? uit : wacht() ? wacht : state.isMoving() ? walk : idle)));
        AnimationController<LegeHarnas> actie = new AnimationController<>("actie", 3, state -> PlayState.STOP);
        for (String a : actieAnimaties()) {
            actie.triggerableAnim(a, RawAnimation.begin().thenPlay(a));
        }
        controllers.add(actie);
        nl.juiced.guhs.feature.vadsrijk.vfx.BaasAnims.controllers(controllers);
    }
}
