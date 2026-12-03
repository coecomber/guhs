package nl.juiced.guhs.feature.vadsrijk.zone10.bazen;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import javax.annotation.Nullable;

import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.object.PlayState;

import net.minecraft.ChatFormatting;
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
import nl.juiced.guhs.feature.vadsrijk.zone3.bazen.Z3Doel;
import nl.juiced.guhs.feature.vadsrijk.zone6.wezens.Z6Vfx;
import nl.juiced.guhs.feature.vadsrijk.zone7.wezens.Z7Vfx;
import nl.juiced.guhs.feature.vadsrijk.zone10.wezens.Z10Vfx;

/**
 * De Kristalreus (field boss, lv 89, his bed in De Kristalkathedraal; SPELEN10 2.2): a giant of pink crystal shards who slept since King
 * Wiewil. The drills hit his toe, his knee and his shoulder: three grey drill bits are still in him. He lies asleep until somebody taps him.
 * <ul>
 *   <li><b>Fase 1, Wakker:</b> slow stamps (a ring that rolls outward: jump over it), thrown shards (circles). After every third stamp he
 *       kneels for 4 s: pull out a drill bit (right-click it and stay by it, 2 s). Every bit out: he calms down (takes more, a little pinker).</li>
 *   <li><b>Fase 2, Vals</b> (below 65 %): he hums a false note; the crystals in the hall tremble and jump (circles). Three crystals glow with
 *       a pink ring: they sing the right note; stand there and the note does not hurt you.</li>
 *   <li><b>Fase 3, Moe</b> (below 20 %): he sits down. Hum along: six notes, one of the three crystals lights up at a time: stand at it (or
 *       click it) in time. A miss = start again, no harm. Six right = he lies down; hitting him still works too.</li>
 * </ul>
 * Cheered up he lies down with his head on his arm and snores in a minor key.
 */
public class Kristalreus extends Z10Baas {
    private static final EntityDataAccessor<Integer> HOUDING = SynchedEntityData.defineId(Kristalreus.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> BITJES = SynchedEntityData.defineId(Kristalreus.class, EntityDataSerializers.INT);
    public static final int LIG = 0, STAAT = 1, KNIEL = 2, ZIT = 3, BLIJ = 4;
    public static final int KNIEL_TICKS = 80, TREK = 40, VALS_TICKS = 60, TOON_TICKS = 50, TONEN = 6;
    public static final double ZING = 2.6, RING = 14;
    /** Where the three bits sit: toe, knee, shoulder (left, up, front of the model). */
    private static final double[][] BIT = {{0.9, 0.3, 1.3}, {-0.9, 1.6, 0.7}, {1.3, 4.0, 0.1}};

    private final Map<UUID, int[]> trekt = new HashMap<>();
    private final Set<UUID> ringGeraakt = new HashSet<>();
    private int stampCd = 50, gooiCd = 110, valsCd = 80, sprongCd = 140, knielT, stamps, ringT = -1, valsT, toonT, toon, toonKristal = -1, zinT;
    private Vec3 ringMidden = Vec3.ZERO;
    /** Gametests. */
    public int gestampt, geknield, getrokken, vals, tonenGoed, tonenMis;

    public Kristalreus(EntityType<? extends Monster> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(HOUDING, LIG);
        b.define(BITJES, 0);
    }

    public int houding() {
        return entityData.get(HOUDING);
    }

    private void zet(int h) {
        entityData.set(HOUDING, h);
    }

    /** The bits already out (bit 0 toe, 1 knee, 2 shoulder). */
    public int bitjes() {
        return entityData.get(BITJES);
    }

    public int bitjesEruit() {
        return Integer.bitCount(bitjes());
    }

    @Override
    public String baasId() {
        return "kristalreus";
    }

    @Override
    protected boolean beginSlapend() {
        return true;
    }

    @Override
    protected String standInThema() {
        return "zoutkolos";
    }

    @Override
    protected String[] actieAnimaties() {
        return new String[] {"aanval", "op", "stamp", "gooi"};
    }

    @Override
    protected double hp(int level) {
        return 14500 + 440 * level;
    }

    @Override
    protected double klap(int level) {
        return 27 + 2.9 * level;
    }

    @Override
    public Element standaardElement() {
        return Element.ROZE;
    }

    @Override
    protected double[] fases() {
        return new double[] {0.65, 0.2};
    }

    @Override
    protected double vadsVloer() {
        return fase() == 1 ? 0.64 : fase() == 2 ? 0.19 : 0;
    }

    @Override
    protected double jaagSnelheid() {
        return houding() == STAAT ? 0.5 : 0;
    }

    @Override
    protected double bereik() {
        return 4.5;
    }

    @Override
    protected boolean bezig() {
        return houding() != STAAT || ringT >= 0 || valsT > 0;
    }

    @Override
    protected double schadeFactor(@Nullable LivingEntity bron) {
        return (1 + 0.15 * bitjesEruit()) * (houding() == KNIEL ? 1.3 : 1) * (fase() == 3 ? 0.6 : 1);
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    // ---- waking up -------------------------------------------------------------------------------------------------------------

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND || !(player instanceof ServerPlayer p) || geplofd()) {
            return InteractionResult.PASS;
        }
        if (!wakker()) {
            if (zDoetMee(p)) {
                maakWakker(p);
            }
            return InteractionResult.SUCCESS_SERVER;
        }
        return InteractionResult.PASS;
    }

    @Override
    protected void opWakker(@Nullable ServerPlayer p) {
        speel("op");
        praat("kristalreus.op");
        rustT = 60;
        later(40, () -> {
            if (houding() == LIG) {
                zet(STAAT);
            }
        });
        if (level() instanceof ServerLevel sl) {
            sl.playSound(null, blockPosition(), SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.HOSTILE, 3f, 0.5f);
            sl.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 8, getZ(), 40, 4, 1, 4, 0.02);   // (the ceiling tinkles)
        }
    }

    // ---- phase 1 ---------------------------------------------------------------------------------------------------------------

    /** A stamp: a ring rolls outward (dev/tests too). */
    public void stamp(ServerLevel sl) {
        ontwaak();
        gestampt++;
        stamps++;
        getNavigation().stop();
        speel("stamp");
        int w = tg(24);
        Z7Vfx.cirkel(sl, position(), 3, w, ROOD);
        later(w, () -> {
            ringMidden = position();
            ringT = 0;
            ringGeraakt.clear();
            sl.playSound(null, blockPosition(), SoundEvents.GENERIC_BIG_FALL, SoundSource.HOSTILE, 3f, 0.4f);
            Z10Vfx.stof(sl, ringMidden, 4, 30);
            if (stamps % 3 == 0) {
                later(16, () -> kniel(sl));
            }
        });
    }

    private void ringTick(ServerLevel sl) {
        double r = 1 + ringT * 0.5;
        if (ringT % 2 == 0) {
            for (int i = 0; i < 32; i++) {
                double h = i * Math.PI / 16;
                sl.sendParticles(new DustParticleOptions(0xFF7AC8, 1.6f), ringMidden.x + Math.cos(h) * r, ringMidden.y + 0.2, ringMidden.z + Math.sin(h) * r, 1, 0, 0, 0, 0);
            }
        }
        for (ServerPlayer p : strijders()) {
            double d = vlak(p, ringMidden);
            if (Math.abs(d - r) < 0.9 && p.onGround() && Math.abs(p.getY() - ringMidden.y) < 2 && ringGeraakt.add(p.getUUID())) {
                mech(p, 0.16, "kristalreus_stamp");
                p.push(0, 0.4, 0);
                p.hurtMarked = true;
            }
        }
        if (++ringT * 0.5 + 1 > RING) {
            ringT = -1;
        }
    }

    /** He kneels: the bits that are still in him can be pulled (dev/tests too). */
    public void kniel(ServerLevel sl) {
        if (geplofd() || houding() == ZIT) {
            return;
        }
        geknield++;
        knielT = KNIEL_TICKS;
        zet(KNIEL);
        getNavigation().stop();
        praat("kristalreus.kniel");
        kaart(key("kristalreus.kniel.kaart"), GEEL);
        zetBitjes(sl);
    }

    private void zetBitjes(ServerLevel sl) {
        ruim(Z10BazenRegistry.BOORBITJE.get());
        trekt.clear();
        for (int i = 0; i < 3; i++) {
            if ((bitjes() >> i & 1) == 0) {
                zetDoel(sl, Z10BazenRegistry.BOORBITJE.get(), i, 0, plek(BIT[i][0], BIT[i][1], BIT[i][2]));
            }
        }
    }

    @Override
    public void doelGebruikt(Z3Doel d, ServerPlayer p) {
        if (!(level() instanceof ServerLevel sl)) {
            return;
        }
        if (d.getType() == Z10BazenRegistry.BOORBITJE.get() && (houding() == KNIEL || houding() == ZIT)) {
            trekt.put(d.getUUID(), new int[] {d.nummer, tickCount, p.getId()});
            p.sendOverlayMessage(Component.translatable(key("kristalreus.trek")).withStyle(ChatFormatting.GOLD));
            sl.playSound(null, d.blockPosition(), SoundEvents.CHAIN_HIT, SoundSource.HOSTILE, 1f, 0.8f);
        } else if (d.getType() == Z10BazenRegistry.ZINGKRISTAL.get() && houding() == ZIT && toonKristal == d.nummer) {
            toonGoed(sl);
        }
    }

    private void trekTick(ServerLevel sl) {
        for (Z3Doel d : doelen(Z10BazenRegistry.BOORBITJE.get())) {
            int[] t = trekt.get(d.getUUID());
            if (t == null) {
                continue;
            }
            if (!(sl.getEntity(t[2]) instanceof ServerPlayer p) || p.distanceTo(d) > 3.4 || houding() != KNIEL && houding() != ZIT) {
                trekt.remove(d.getUUID());
                continue;
            }
            int n = tickCount - t[1];
            if (n % 10 == 0) {
                p.sendOverlayMessage(Component.translatable(key("kristalreus.trek.bezig"), Math.min(100, n * 100 / TREK)).withStyle(ChatFormatting.GOLD));
            }
            if (n >= TREK) {
                trekt.remove(d.getUUID());
                trekUit(sl, t[0]);
                doelWeg(d);
            }
        }
    }

    /** A bit comes out (tests too). */
    public void trekUit(ServerLevel sl, int i) {
        if ((bitjes() >> i & 1) != 0) {
            return;
        }
        getrokken++;
        entityData.set(BITJES, bitjes() | 1 << i);
        Vec3 v = plek(BIT[i][0], BIT[i][1], BIT[i][2]);
        sl.sendParticles(new DustParticleOptions(0xFF7AC8, 1.8f), v.x, v.y, v.z, 30, 0.6, 0.6, 0.6, 0);
        sl.sendParticles(ParticleTypes.HEART, v.x, v.y + 0.5, v.z, 2, 0.3, 0.2, 0.3, 0);
        sl.playSound(null, blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.HOSTILE, 2f, 1.2f);
        praat("kristalreus.bitje." + i);
    }

    private void scherven(List<ServerPlayer> l) {
        for (ServerPlayer p : l.size() > 3 ? l.subList(0, 3) : l) {
            inslag(voetVan(p), 2.2, 32, 0.13, "kristalreus_scherf", null, ParticleTypes.END_ROD);
        }
    }

    // ---- phase 2: Vals --------------------------------------------------------------------------------------------------------

    @Override
    protected void opFase(int fase) {
        if (!(level() instanceof ServerLevel sl)) {
            return;
        }
        if (fase == 2) {
            kaart(key("kristalreus.fase2"), PAARS);
            praat("kristalreus.vals");
            kristallen(sl);
            valsCd = 40;
        } else if (fase == 3) {
            ringT = -1;
            valsT = 0;
            knielT = 0;
            zet(ZIT);
            getNavigation().stop();
            kristallen(sl);
            zetBitjes(sl);
            kaart(key("kristalreus.fase3"), PAARS);
            praat("kristalreus.moe");
            toon = 0;
            toonT = 60;
        }
    }

    /** The three crystals that sing the right note. */
    private void kristallen(ServerLevel sl) {
        if (doelen(Z10BazenRegistry.ZINGKRISTAL.get()).size() == 3) {
            return;
        }
        ruim(Z10BazenRegistry.ZINGKRISTAL.get());
        for (int i = 0; i < 3; i++) {
            Vec3 v = Z10BazenPlekken.opVloer(sl, Z10BazenPlekken.rond(net.minecraft.core.BlockPos.containing(zMidden()), 60 + 120 * i, Math.min(9, zStraal() - 4)));
            zetDoel(sl, Z10BazenRegistry.ZINGKRISTAL.get(), i, 0, v);
        }
    }

    public List<Z3Doel> zingkristallen() {
        return doelen(Z10BazenRegistry.ZINGKRISTAL.get());
    }

    /** The false note (dev/tests too): pink rings at the three crystals, then everyone outside them is hit. */
    public void vals(ServerLevel sl) {
        ontwaak();
        vals++;
        valsCd = 280;
        kristallen(sl);
        speel("gooi");
        valsT = tg(VALS_TICKS);
        zegAlle(key("kristalreus.neurie"), ChatFormatting.LIGHT_PURPLE);
        for (Z3Doel d : zingkristallen()) {
            Z6Vfx.veilig(sl, d.position(), ZING, valsT);
        }
        sl.playSound(null, blockPosition(), SoundEvents.NOTE_BLOCK_DIDGERIDOO.value(), SoundSource.HOSTILE, 3f, 0.6f);
    }

    private void valsAf(ServerLevel sl) {
        sl.playSound(null, blockPosition(), SoundEvents.NOTE_BLOCK_DIDGERIDOO.value(), SoundSource.HOSTILE, 4f, 0.5f);
        List<Z3Doel> k = zingkristallen();
        for (ServerPlayer p : strijders()) {
            boolean veilig = k.stream().anyMatch(d -> vlak(p, d.position()) <= ZING + 0.3);
            if (!veilig) {
                mech(p, 0.22, "kristalreus_vals");
                sl.sendParticles(ParticleTypes.NOTE, p.getX(), p.getY() + 2, p.getZ(), 3, 0.3, 0.2, 0.3, 0.2);
            }
        }
    }

    private void springen(ServerLevel sl) {
        sprongCd = 170;
        Vec3 c = zMidden();
        for (int i = 0; i < 5; i++) {
            Vec3 v = Z10BazenPlekken.opVloer(sl, ring(c, getRandom().nextDouble() * (zStraal() - 2), getRandom().nextDouble() * Math.PI * 2));
            inslag(v, 2.0, 34, 0.12, "kristalreus_sprong", null, ParticleTypes.END_ROD);
        }
    }

    // ---- phase 3: Moe -----------------------------------------------------------------------------------------------------------

    private void toonTick(ServerLevel sl, List<ServerPlayer> l) {
        if (toonT > 0) {
            toonT--;
            if (toonKristal >= 0 && toonT % 5 == 0) {
                for (Z3Doel d : zingkristallen()) {
                    if (d.nummer == toonKristal) {
                        Z6Vfx.veilig(sl, d.position(), ZING, 6);
                        if (l.stream().anyMatch(p -> vlak(p, d.position()) <= ZING)) {
                            toonGoed(sl);
                            return;
                        }
                    }
                }
            }
            return;
        }
        if (toonKristal >= 0) {   // nobody sang along
            tonenMis++;
            toon = 0;
            toonKristal = -1;
            zegAlle(key("kristalreus.toon.mis"), ChatFormatting.GRAY);
            toonT = 50;
            return;
        }
        toonKristal = getRandom().nextInt(3);
        toonT = tg(TOON_TICKS);
        speel("gooi");
        sl.playSound(null, blockPosition(), SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.HOSTILE, 3f, 0.5f + toonKristal * 0.25f);
        zegAlle(key("kristalreus.toon"), ChatFormatting.LIGHT_PURPLE, toon + 1, TONEN);
    }

    /** Somebody hummed the right note (tests too). */
    public void toonGoed(ServerLevel sl) {
        if (toonKristal < 0 || geplofd()) {
            return;
        }
        tonenGoed++;
        toon++;
        sl.playSound(null, blockPosition(), SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.HOSTILE, 3f, 0.5f + toonKristal * 0.25f);
        for (Z3Doel d : zingkristallen()) {
            if (d.nummer == toonKristal) {
                sl.sendParticles(ParticleTypes.NOTE, d.getX(), d.getY() + 2, d.getZ(), 6, 0.6, 0.4, 0.6, 0.5);
            }
        }
        toonKristal = -1;
        toonT = 20;
        if (toon >= TONEN) {
            zegAlle(key("kristalreus.toon.klaar"), ChatFormatting.LIGHT_PURPLE);
            ServerPlayer wie = strijders().isEmpty() ? null : strijders().get(0);
            krijgSchade(vads() + maxVads(), wie);
        }
    }

    public int toon() {
        return toon;
    }

    public int toonKristal() {
        return toonKristal;
    }

    // ---- the rotation -------------------------------------------------------------------------------------------------------------

    @Override
    protected void kiesAanval(ServerLevel sl, List<ServerPlayer> l) {
        if (l.isEmpty() || bezig()) {
            return;
        }
        rustT = 10;
        double rust = 1 + 0.15 * bitjesEruit();   // (calmer with every bit out)
        if (fase() == 2 && valsCd <= 0) {
            vals(sl);
            na("vals", (int) ((VALS_TICKS + 30) * rust));
        } else if (stampCd <= 0) {
            stamp(sl);
            stampCd = (int) (150 * rust);
            na("stamp", (int) (60 * rust));
        } else if (fase() == 2 && sprongCd <= 0) {
            springen(sl);
            na("springen", 40);
        } else if (gooiCd <= 0) {
            speel("gooi");
            scherven(l);
            gooiCd = (int) (200 * rust);
            na("scherven", 40);
        }
    }

    private void na(String wat, int r) {
        laatsteAanval = wat;
        rustT = r;
    }

    @Override
    protected void bijt(ServerLevel sl, ServerPlayer d) {
        speel("aanval");
        zRaak(d, 0.95, "kristalreus_vuist");
    }

    @Override
    protected void vecht(ServerLevel sl, List<ServerPlayer> l) {
        stampCd--;
        gooiCd--;
        valsCd--;
        sprongCd--;
        if (houding() == ZIT) {
            toonTick(sl, l);
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel sl)) {
            return;
        }
        if (tickCount == 2 && arena() != null) {
            Vec3 g = Z10BazenPlekken.opVloer(sl, Vec3.atBottomCenterOf(arena().centrum()));
            setPos(g.x, g.y, g.z);
            zetThuis(g);
        }
        if (geplofd()) {
            setDeltaMovement(0, Math.min(0, getDeltaMovement().y), 0);
            if (tickCount % 40 == 0) {
                sl.sendParticles(ParticleTypes.NOTE, getX(), getY() + 2, getZ(), 1, 0.4, 0.2, 0.4, 0.1);
            }
            return;
        }
        if (!wakker()) {
            if (tickCount % 60 == 0 && ++zinT % 4 == 0) {
                for (ServerPlayer p : sl.players()) {
                    if (p.distanceToSqr(this) < 144) {
                        p.sendOverlayMessage(Component.translatable(key("kristalreus.tik")).withStyle(ChatFormatting.GOLD));
                    }
                }
            }
            return;
        }
        if (ringT >= 0) {
            ringTick(sl);
        }
        if (valsT > 0 && --valsT == 0) {
            valsAf(sl);
        }
        if (knielT > 0) {
            getNavigation().stop();
            if (--knielT == 0 && houding() == KNIEL) {
                zet(STAAT);
                ruim(Z10BazenRegistry.BOORBITJE.get());
                trekt.clear();
            }
        }
        if (houding() == ZIT) {
            getNavigation().stop();
            setDeltaMovement(0, getDeltaMovement().y, 0);
        }
        if (!trekt.isEmpty()) {
            trekTick(sl);
        }
        if ((houding() == KNIEL || houding() == ZIT) && tickCount % 4 == 0) {
            for (Z3Doel d : doelen(Z10BazenRegistry.BOORBITJE.get())) {
                d.zetPlek(plek(BIT[d.nummer][0], BIT[d.nummer][1] * (houding() == ZIT ? 0.7 : 1), BIT[d.nummer][2]));
            }
        }
    }

    @Override
    protected void zLeeg() {
        if (wakker()) {
            praat("kristalreus.weg");
        }
        super.zLeeg();
    }

    // ---- cheered up -----------------------------------------------------------------------------------------------------------------------

    @Override
    protected int plofDuur() {
        return 360;
    }

    @Override
    protected void opPlof() {
        ringT = -1;
        valsT = 0;
        knielT = 0;
        trekt.clear();
        entityData.set(BITJES, 7);
        zet(BLIJ);
        super.opPlof();
        praat("kristalreus.blij.1");
        if (level() instanceof ServerLevel sl) {
            nl.juiced.guhs.feature.vadsrijk.bazen.BazenRegistry.later(sl.getServer(), 80, () -> {
                if (!isRemoved()) {
                    praat("kristalreus.blij.2");
                }
            });
        }
    }

    @Override
    protected void opgevrolijktAlle(ServerLevel sl, Set<ServerPlayer> wie) {
        zegAlle(key("kristalreus.klaar"), ChatFormatting.LIGHT_PURPLE);
    }

    // ---- GeckoLib -------------------------------------------------------------------------------------------------------------------------

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        RawAnimation idle = RawAnimation.begin().thenLoop("idle"), walk = RawAnimation.begin().thenLoop("walk"), lig = RawAnimation.begin().thenLoop("lig"),
                kniel = RawAnimation.begin().thenLoop("kniel"), zit = RawAnimation.begin().thenLoop("zit"), blij = RawAnimation.begin().thenLoop("blij"),
                neurie = RawAnimation.begin().thenLoop("neurie");
        controllers.add(new AnimationController<Kristalreus>("beweeg", 6, state -> state.setAndContinue(switch (houding()) {
            case LIG -> lig;
            case KNIEL -> kniel;
            case ZIT -> zit;
            case BLIJ -> blij;
            default -> valsT > 0 ? neurie : state.isMoving() ? walk : idle;
        })));
        AnimationController<Kristalreus> actie = new AnimationController<>("actie", 3, state -> PlayState.STOP);
        for (String a : actieAnimaties()) {
            actie.triggerableAnim(a, RawAnimation.begin().thenPlay(a));
        }
        controllers.add(actie);
        nl.juiced.guhs.feature.vadsrijk.vfx.BaasAnims.controllers(controllers);
    }
}
