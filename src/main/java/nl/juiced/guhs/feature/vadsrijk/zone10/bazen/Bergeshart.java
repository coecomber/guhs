package nl.juiced.guhs.feature.vadsrijk.zone10.bazen;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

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
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.kern.Element;
import nl.juiced.guhs.feature.vadsrijk.kern.Status;
import nl.juiced.guhs.feature.vadsrijk.kern.Statussen;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.LootTabel;
import nl.juiced.guhs.feature.vadsrijk.npc.QuestMotor;
import nl.juiced.guhs.feature.vadsrijk.zone3.bazen.Z3Doel;
import nl.juiced.guhs.feature.vadsrijk.zone7.wezens.Z7Vfx;
import nl.juiced.guhs.feature.vadsrijk.zone10.Z10Ids;
import nl.juiced.guhs.feature.vadsrijk.zone10.Z10Stand;
import nl.juiced.guhs.feature.vadsrijk.zone10.wezens.Z10Vfx;
import nl.juiced.guhs.feature.vadsrijk.zone10.wezens.Z10WezensRegistry;
import nl.juiced.guhs.feature.vadsrijk.zone10.wezens.mob.BergWezens;

/**
 * Het Bergeshart (the victim fight of hq06, lv 89; SPELEN10 3): after the grey nail splinter is out the heart goes grey to its tips and
 * fights, out of fear. Started by the story with the action {@code zone10_hart:start} (for that player, and for whoever stands with him on
 * the platform: alone or with a party); it does not move: it is the arena. Not repeated for loot.
 * <ul>
 *   <li><b>Fase 1, Verhard:</b> four crusts of grey crystal (glowing spots): break them; at every crust the heart hums once (a pink flash).
 *       Shards rain down (circles).</li>
 *   <li><b>Fase 2, Lek</b> (below 60 %): grey vads leaks out as Grauwe Druppels that crawl to the three grey pipes at the edge; a drop that
 *       gets there makes the heart a bit grey again (it heals). Cheer them up before. Alone two at a time, with more people more.</li>
 *   <li><b>Fase 3, Stil</b> (below 25 %): the heart pulls the colour out of the platform; four warm spots (a lantern, a bowl of soup, a scarf,
 *       a glowfish: the gifts of the mountain): stand in each for 3 s until all four burn; then the heart gets its colour for a moment
 *       (stunned, double damage) and you take the last bit.</li>
 * </ul>
 * The end: cheered up but EMPTY (grey with one pink spot). Everyone who took part gets the meld {@code zone10:hart_klaar}, and the story's scene
 * {@code zone10_scene:hartslag} is started (the whole mountain comes: the hook for verhaal; that scene melds {@code zone10:hartslag}). Without the
 * story slice the flag {@code zone10_hart} is set at once. Nobody left on the platform: "Het hart is te koud. Probeer het nog eens."
 */
public class Bergeshart extends Z10Baas {
    private static final EntityDataAccessor<Integer> HOUDING = SynchedEntityData.defineId(Bergeshart.class, EntityDataSerializers.INT);
    public static final int GRAUW = 0, KLEUR = 1, LEEG = 2;
    public static final int KORSTEN = 4, PLEKKEN = 4, WARM_TICKS = 60, KLEUR_TICKS = 140, LEVEL = 89;
    public static final double LEK = 0.04, KORST_SCHADE = 0.06, WARM_STRAAL = 2.0;

    private final Map<Integer, Integer> warm = new HashMap<>();
    private final List<BergWezens.GrauweDruppel> druppels = new ArrayList<>();
    private int scherfCd = 90, lekCd = 60, kleurT, zinT;
    /** Gametests. */
    public int korstenStuk, gelekt, opgevangen, plekkenAan, gekleurd;

    public Bergeshart(EntityType<? extends Monster> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(HOUDING, GRAUW);
    }

    public int houding() {
        return entityData.get(HOUDING);
    }

    @Override
    public String baasId() {
        return "bergeshart";
    }

    @Override
    protected String melding() {
        return "hart_klaar";
    }

    @Override
    protected String standInThema() {
        return "algemeen";
    }

    @Override
    protected String[] actieAnimaties() {
        return new String[] {"kraak", "zoem"};
    }

    @Override
    public int losseStraal() {
        return Z10BazenPlekken.HART_STRAAL;
    }

    @Override
    protected double xpDeel() {
        return 0.5;
    }

    @Override
    protected double hp(int level) {
        return 11000 + 360 * level;
    }

    @Override
    protected double klap(int level) {
        return 24 + 2.6 * level;
    }

    @Override
    public Element standaardElement() {
        return Element.ROZE;
    }

    @Override
    protected double[] fases() {
        return new double[] {0.6, 0.25};
    }

    @Override
    protected double vadsVloer() {
        return fase() == 1 ? 0.59 : fase() == 2 ? 0.24 : 0;
    }

    @Override
    protected double jaagSnelheid() {
        return 0;
    }

    @Override
    protected double bereik() {
        return 0;
    }

    @Override
    protected boolean bezig() {
        return true;   // (it never walks or bites: everything comes from vecht)
    }

    @Override
    protected double schadeFactor(@Nullable LivingEntity bron) {
        double korst = fase() == 1 && !doelen(Z10BazenRegistry.KORST.get()).isEmpty() ? 0.35 : 1;
        return korst * (kleurT > 0 ? 2.0 : 1);
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected LootTabel.Resultaat kistInhoud(ServerPlayer p, boolean eersteKill) {
        return new LootTabel.Resultaat(List.of(), 0);   // (a victim: no loot; the quest gives the reward)
    }

    /** Everyone on the platform counts for the quest, also who only kept the warm spots burning. */
    @Override
    protected List<ServerPlayer> ookVoorQuests(ServerLevel sl) {
        return strijders();
    }

    // ---- start -------------------------------------------------------------------------------------------------------------------

    /** The heart on the platform now (alive, fighting), or null. */
    @Nullable
    public static Bergeshart bezig(ServerLevel sl) {
        Vec3 c = Vec3.atBottomCenterOf(Z10BazenPlekken.HARTPLATFORM);
        List<Bergeshart> l = sl.getEntitiesOfClass(Bergeshart.class, new AABB(c, c).inflate(40), h -> !h.geplofd() && !h.isRemoved());
        return l.isEmpty() ? null : l.get(0);
    }

    /** The fight starts for this player (action zone10_hart:start): a new heart, or the one that is already fighting. */
    @Nullable
    public static Bergeshart start(ServerLevel sl, ServerPlayer p) {
        Bergeshart h = bezig(sl);
        if (h != null) {
            h.intro(p, false);
            return h;
        }
        return startOp(sl, Z10BazenPlekken.opVloer(sl, Vec3.atBottomCenterOf(Z10BazenPlekken.HARTPLATFORM)), null);
    }

    /** A heart fighting at this spot (the platform; gametests their own floor, with only their own players). */
    @Nullable
    public static Bergeshart startOp(ServerLevel sl, Vec3 v, @Nullable java.util.function.Predicate<ServerPlayer> alleen) {
        Bergeshart h = Z10BazenRegistry.BERGESHART.get().create(sl, EntitySpawnReason.EVENT);
        if (h == null) {
            return null;
        }
        if (alleen != null) {
            h.testFilter = alleen;
        }
        h.snapTo(v.x, v.y, v.z, 0, 0);
        h.stelIn(LEVEL, null, false, Set.of());
        h.zetThuis(v);
        sl.addFreshEntity(h);
        h.begin(sl);
        for (ServerPlayer q : h.strijders()) {
            h.intro(q, true);
        }
        return h;
    }

    private void begin(ServerLevel sl) {
        praat("hart.op");
        sl.playSound(null, blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.HOSTILE, 3f, 0.4f);
        for (int i = 0; i < KORSTEN; i++) {
            zetDoel(sl, Z10BazenRegistry.KORST.get(), i, maxVads() * 0.05, korstPlek(i));
        }
        for (int i = 0; i < 3; i++) {
            Vec3 v = Z10BazenPlekken.opVloer(sl, Z10BazenPlekken.rond(net.minecraft.core.BlockPos.containing(zMidden()), 120 * i + 30, Math.min(11, zStraal() - 2)));
            zetDoel(sl, Z10BazenRegistry.PERSLEIDING.get(), i, 0, v);
        }
    }

    private Vec3 korstPlek(int i) {
        double a = Math.toRadians(45 + 90 * i);
        return position().add(Math.cos(a) * 1.9, 1.2 + (i % 2) * 1.6, Math.sin(a) * 1.9);
    }

    // ---- phase 1: Verhard -------------------------------------------------------------------------------------------------------

    @Override
    public void doelKapot(Z3Doel d, @Nullable LivingEntity bron) {
        if (d.getType() == Z10BazenRegistry.KORST.get() && level() instanceof ServerLevel sl) {
            korstenStuk++;
            doelWeg(d);
            speel("zoem");
            sl.sendParticles(new DustParticleOptions(0xFF7AC8, 2.0f), d.getX(), d.getY() + 0.5, d.getZ(), 30, 0.6, 0.6, 0.6, 0);
            sl.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 2.5, getZ(), 20, 1, 1, 1, 0.05);
            sl.playSound(null, blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.HOSTILE, 3f, 0.6f);
            zegAlle(key("hart.zoem"), ChatFormatting.LIGHT_PURPLE);
            krijgSchade(maxVads() * KORST_SCHADE, bron);
        }
    }

    private void scherven(List<ServerPlayer> l) {
        for (ServerPlayer p : l.size() > 3 ? l.subList(0, 3) : l) {
            inslag(voetVan(p), 2.0, 32, 0.12, "hart_scherf", null, ParticleTypes.END_ROD);
        }
    }

    // ---- phase 2: Lek ---------------------------------------------------------------------------------------------------------------

    /** Grey drops leak out and crawl to the pipes (dev/tests too). */
    public void lek(ServerLevel sl, int n) {
        List<Z3Doel> leidingen = doelen(Z10BazenRegistry.PERSLEIDING.get());
        if (leidingen.isEmpty()) {
            return;
        }
        speel("kraak");
        zegAlle(key("hart.lek"), ChatFormatting.GRAY);
        for (int i = 0; i < n; i++) {
            Z3Doel l = leidingen.get((gelekt + i) % leidingen.size());
            BergWezens.GrauweDruppel d = Z10WezensRegistry.GRAUWE_DRUPPEL.get().create(sl, EntitySpawnReason.MOB_SUMMONED);
            if (d == null) {
                continue;
            }
            Vec3 van = position().add(l.position().subtract(position()).multiply(1, 0, 1).normalize().scale(2.2));
            d.snapTo(van.x, getY() + 0.5, van.z, 0, 0);
            d.stelIn(mobLevel(), null, false, Set.of());
            d.leiding = l.position();
            d.bijLeiding = this::opgevangen;
            sl.addFreshEntity(d);
            druppels.add(d);
        }
        gelekt += n;
    }

    /** A drop reached its pipe: the heart is a bit grey again. */
    private void opgevangen(BergWezens.GrauweDruppel d) {
        if (geplofd()) {
            return;
        }
        opgevangen++;
        heal(maxVads() * LEK);
        zegAlle(key("hart.opgevangen"), ChatFormatting.GRAY);
    }

    private int hoeveel() {
        return 2 + Math.max(0, strijders().size() - 1) / 2;
    }

    // ---- phase 3: Stil -------------------------------------------------------------------------------------------------------------

    @Override
    protected void opFase(int fase) {
        if (!(level() instanceof ServerLevel sl)) {
            return;
        }
        if (fase == 2) {
            ruim(Z10BazenRegistry.KORST.get());
            kaart(key("hart.fase2"), PAARS);
            praat("hart.koud");
            lekCd = 30;
        } else if (fase == 3) {
            kaart(key("hart.fase3"), PAARS);
            praat("hart.stil");
            plekken(sl);
        }
    }

    private void plekken(ServerLevel sl) {
        warm.clear();
        for (var t : List.of(Z10BazenRegistry.WARM_LANTAARN, Z10BazenRegistry.WARM_SOEP, Z10BazenRegistry.WARM_SJAAL, Z10BazenRegistry.WARM_GLIMVIS)) {
            ruim(t.get());
        }
        var soorten = List.of(Z10BazenRegistry.WARM_LANTAARN, Z10BazenRegistry.WARM_SOEP, Z10BazenRegistry.WARM_SJAAL, Z10BazenRegistry.WARM_GLIMVIS);
        for (int i = 0; i < PLEKKEN; i++) {
            Vec3 v = Z10BazenPlekken.opVloer(sl, Z10BazenPlekken.rond(net.minecraft.core.BlockPos.containing(zMidden()), 90 * i, Math.min(7, zStraal() - 4)));
            Z3Doel d = zetDoel(sl, soorten.get(i).get(), i, 0, v);
            if (d != null) {
                d.zetStand(0);
            }
        }
    }

    public List<Z3Doel> warmePlekken() {
        List<Z3Doel> l = new ArrayList<>();
        for (var t : List.of(Z10BazenRegistry.WARM_LANTAARN, Z10BazenRegistry.WARM_SOEP, Z10BazenRegistry.WARM_SJAAL, Z10BazenRegistry.WARM_GLIMVIS)) {
            l.addAll(doelen(t.get()));
        }
        return l;
    }

    private void warmTick(ServerLevel sl, List<ServerPlayer> l) {
        int aan = 0;
        for (Z3Doel d : warmePlekken()) {
            if (d.stand() == 1) {
                aan++;
                if (tickCount % 10 == 0) {
                    sl.sendParticles(ParticleTypes.FLAME, d.getX(), d.getY() + 0.6, d.getZ(), 2, 0.3, 0.2, 0.3, 0.01);
                }
                continue;
            }
            boolean iemand = l.stream().anyMatch(p -> vlak(p, d.position()) <= WARM_STRAAL && Math.abs(p.getY() - d.getY()) < 3);
            int t = iemand ? warm.merge(d.nummer, 1, Integer::sum) : 0;
            if (!iemand) {
                warm.remove(d.nummer);
            }
            if (tickCount % 6 == 0) {
                Z7Vfx.cirkel(sl, d.position(), WARM_STRAAL, 6, iemand ? GEEL : ORANJE);
            }
            if (t >= WARM_TICKS) {
                warmAan(sl, d);
                aan++;
            }
        }
        if (aan >= PLEKKEN && kleurT <= 0) {
            kleur(sl);
        }
    }

    /** A warm spot burns (tests too). */
    public void warmAan(ServerLevel sl, Z3Doel d) {
        plekkenAan++;
        d.zetStand(1);
        warm.remove(d.nummer);
        sl.playSound(null, d.blockPosition(), SoundEvents.FIRECHARGE_USE, SoundSource.HOSTILE, 1.4f, 1.4f);
        sl.sendParticles(new DustParticleOptions(ORANJE, 1.8f), d.getX(), d.getY() + 0.8, d.getZ(), 20, 0.4, 0.5, 0.4, 0);
        zegAlle(key("hart.warm." + d.nummer), ChatFormatting.GOLD);
    }

    /** All four burn: the heart gets its colour for a moment. */
    private void kleur(ServerLevel sl) {
        gekleurd++;
        kleurT = KLEUR_TICKS;
        entityData.set(HOUDING, KLEUR);
        Statussen.geef(this, Status.VERDOOFD, KLEUR_TICKS, 1, null);
        speel("zoem");
        kaart(key("hart.kleur.kaart"), GEEL);
        sl.playSound(null, blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.HOSTILE, 3f, 1.2f);
        sl.sendParticles(new DustParticleOptions(0xFF7AC8, 2.4f), getX(), getY() + 2.5, getZ(), 80, 2, 2, 2, 0);
    }

    // ---- the rotation -------------------------------------------------------------------------------------------------------------

    @Override
    protected void kiesAanval(ServerLevel sl, List<ServerPlayer> l) {
    }

    @Override
    protected void bijt(ServerLevel sl, ServerPlayer d) {
    }

    @Override
    protected boolean vechtZonderStrijders() {
        return false;
    }

    @Override
    protected void vecht(ServerLevel sl, List<ServerPlayer> l) {
        if (--scherfCd <= 0) {
            scherfCd = fase() == 3 ? 240 : 180;
            speel("kraak");
            scherven(l);
        }
        if (fase() == 2 && --lekCd <= 0) {
            lekCd = 200;
            lek(sl, hoeveel());
        } else if (fase() == 3 && --lekCd <= 0) {
            lekCd = 320;
            lek(sl, 1);
        }
        if (fase() == 3) {
            warmTick(sl, l);
        }
        if (tickCount % 20 == 0 && fase() == 3 && kleurT <= 0) {   // the colour drains from the platform
            Vec3 c = zMidden();
            sl.sendParticles(new DustParticleOptions(0x9A9A9E, 2.0f), c.x, c.y + 1, c.z, 30, zStraal() * 0.4, 0.6, zStraal() * 0.4, 0);
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel sl)) {
            return;
        }
        setDeltaMovement(0, Math.min(0, getDeltaMovement().y), 0);
        getNavigation().stop();
        if (geplofd()) {
            return;
        }
        if (kleurT > 0 && --kleurT == 0) {
            entityData.set(HOUDING, GRAUW);
            for (Z3Doel d : warmePlekken()) {
                d.zetStand(0);   // (they can be lit again)
            }
        }
        druppels.removeIf(d -> d.isRemoved() || d.geplofd());
        if (tickCount % 4 == 0) {
            for (Z3Doel d : doelen(Z10BazenRegistry.KORST.get())) {
                d.zetPlek(korstPlek(d.nummer));
            }
        }
        if (tickCount % 80 == 0 && ++zinT % 3 == 0 && fase() == 1) {
            praat("hart.koud." + getRandom().nextInt(3));
        }
    }

    private void ruimDruppels() {
        for (BergWezens.GrauweDruppel d : druppels) {
            if (!d.isRemoved()) {
                d.discard();
            }
        }
        druppels.clear();
    }

    @Override
    public void remove(RemovalReason reason) {
        ruimDruppels();
        super.remove(reason);
    }

    /** Nobody left on the platform: too cold; try again (no penalty, back on the bridge). */
    @Override
    protected void zLeeg() {
        if (level() instanceof ServerLevel sl) {
            for (ServerPlayer p : sl.getEntitiesOfClass(ServerPlayer.class, getBoundingBox().inflate(48))) {
                p.sendSystemMessage(Component.translatable(key("hart.mislukt")).withStyle(ChatFormatting.LIGHT_PURPLE));
            }
        }
        ruimDruppels();
        super.zLeeg();
    }

    // ---- cheered up, but empty ------------------------------------------------------------------------------------------------------------

    @Override
    protected int plofDuur() {
        return 200;
    }

    @Override
    protected void opPlof() {
        ruimDruppels();
        kleurT = 0;
        entityData.set(HOUDING, LEEG);
        if (level() instanceof ServerLevel sl) {
            sl.sendParticles(new DustParticleOptions(0xFF7AC8, 1.6f), getX(), getY() + 3, getZ(), 6, 0.2, 0.2, 0.2, 0);   // (one pink spot)
            sl.sendParticles(new DustParticleOptions(0xA6A6AC, 1.8f), getX(), getY() + 2.5, getZ(), 40, 1.2, 1.4, 1.2, 0);
            sl.playSound(null, blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.HOSTILE, 2f, 0.5f);
        }
        praat("hart.leeg");
    }

    /** The meld zone10:hart_klaar went out (Z10Baas); now the whole mountain comes: the story's scene, or the flag at once without it. */
    @Override
    protected void opgevrolijkt(ServerPlayer p) {
        var scene = QuestMotor.ACTIES.get(Z10Ids.ACTIE_SCENE);
        if (scene != null) {
            scene.accept(p, "hartslag");
        } else {
            Z10Stand.zet(p, Z10Ids.VLAG_HART, true);
        }
    }

    @Override
    protected void opgevrolijktAlle(ServerLevel sl, Set<ServerPlayer> wie) {
        zegAlle(key("hart.klaar"), ChatFormatting.LIGHT_PURPLE);
    }

    // ---- GeckoLib -------------------------------------------------------------------------------------------------------------------------

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        RawAnimation idle = RawAnimation.begin().thenLoop("idle"), blij = RawAnimation.begin().thenLoop("blij");
        controllers.add(new AnimationController<Bergeshart>("beweeg", 6, state -> state.setAndContinue(houding() == KLEUR ? blij : idle)));
        AnimationController<Bergeshart> actie = new AnimationController<>("actie", 3, state -> PlayState.STOP);
        for (String a : actieAnimaties()) {
            actie.triggerableAnim(a, RawAnimation.begin().thenPlay(a));
        }
        controllers.add(actie);
        nl.juiced.guhs.feature.vadsrijk.vfx.BaasAnims.controllers(controllers);
    }

}
