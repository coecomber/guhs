package nl.juiced.guhs.feature.vadsrijk.zone7.wezens.mob;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.kern.Element;
import nl.juiced.guhs.feature.vadsrijk.kern.Getallen;
import nl.juiced.guhs.feature.vadsrijk.kern.Levels;
import nl.juiced.guhs.feature.vadsrijk.kern.Schade;
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;
import nl.juiced.guhs.feature.vadsrijk.kern.Tips;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.LootBundel;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.LootTabel;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.LootTabellen;
import nl.juiced.guhs.feature.vadsrijk.kern.mob.Affix;
import nl.juiced.guhs.feature.vadsrijk.wezens.mob.RijkWezen;
import nl.juiced.guhs.feature.vadsrijk.zone7.wezens.Z7Vfx;
import nl.juiced.guhs.feature.vadsrijk.zone7.wezens.Z7WezensApi;
import nl.juiced.guhs.feature.vadsrijk.zone7.wezens.Z7WezensPlekken;

/**
 * The base of every zone-7 creature (Vadswatt, lv 62-70; VASTELAND_REVAMP Ronde 7). Three kinds, three endings ({@link Afloop}):
 * <ul>
 *   <li>{@link Afloop#AFSTELLEN}: the unruly automatons that ran wild in the silence. Beaten they are "afgesteld" (set right): a
 *       poof of pink steam, then the shiny happy texture {@code <naam>_blij} and ten seconds of happy hopping (the zone-1 cheer-up of
 *       {@link RijkWezen}); counts as cheered up ({@code OPVROLIJK} objectives, meld {@code z7:opgevrolijkt});</li>
 *   <li>{@link Afloop#DEMPER}: Wijsneus' Mika's with ear warmers and dampers on sticks flee in a smoke puff with a grumpy whisper;</li>
 *   <li>{@link Afloop#VONK}: loose vadskracht (Vonkwezens) bursts into harmless pink sparks.</li>
 * </ul>
 * Numbers as zone 6 (HP base x (1 + 0.3/lv), hit x (1 + 0.22/lv)); tips {@code vadsrijk.z7wezens.tip.<naam>}; loot
 * {@code z7wezens:<naam>} (+ {@code _elite}); creatures that wander into the town or a safe spot forget the fight; flyers steer
 * themselves ({@link #vliegt()}). Area leaders (spawner {@code z7wezens:leider_<naam>}) get their name.
 */
public abstract class Z7Wezen extends RijkWezen {
    public enum Afloop {
        AFSTELLEN, DEMPER, VONK
    }

    private boolean benoemd;

    protected Z7Wezen(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        if (vliegt()) {
            setNoGravity(true);
        }
    }

    /** 1.11.1 balansronde: zones 3-7 get more max Vads above lv 30. */
    @Override
    protected boolean hogeZone() {
        return true;
    }

    public abstract String naam();

    protected abstract double hpBasis();

    protected abstract double klapBasis();

    public Afloop afloop() {
        return Afloop.AFSTELLEN;
    }

    public final boolean demper() {
        return afloop() == Afloop.DEMPER;
    }

    protected double xpGewicht() {
        return 1.0;
    }

    public boolean vliegt() {
        return false;
    }

    /** A pet this creature can drop, or null. */
    @Nullable
    public String huisdier() {
        return null;
    }

    public double huisdierKans() {
        return 0.01;
    }

    public boolean leider() {
        return spawner.startsWith("z7wezens:leider_");
    }

    // ---- numbers ------------------------------------------------------------------------------------------------------------

    @Override
    protected double basisVads(int level) {
        return hpBasis() * (1 + 0.3 * (level - 1));
    }

    @Override
    protected double basisSchade(int level) {
        return klapBasis() * (1 + 0.22 * (level - 1));
    }

    @Override
    public int xp() {
        int l = Math.max(1, Math.min(Levels.MAX - 1, mobLevel()));
        return (int) Math.max(1, Math.round(Levels.beloningXp(l) / 55.0 * xpGewicht()));
    }

    @Nullable
    @Override
    public String lootTabel() {
        return "z7wezens:" + naam();
    }

    @Override
    public Element standaardElement() {
        return afloop() == Afloop.VONK ? Element.ROZE : afloop() == Afloop.DEMPER ? Element.WATER : Element.VUUR;
    }

    @Override
    public void stelIn(int level, @Nullable Element element, boolean elite, Set<Affix> affixen) {
        super.stelIn(level, element, elite, affixen);
        zetOntvadst(afloop() == Afloop.AFSTELLEN);   // ontvadst: Roze does x1.5 on the runaway automatons
    }

    @Override
    protected String tip() {
        return null;
    }

    @Override
    protected SoundEvent piepGeluid() {
        return demper() ? SoundEvents.WOOL_PLACE : afloop() == Afloop.VONK ? SoundEvents.AMETHYST_BLOCK_CHIME : SoundEvents.COPPER_HIT;
    }

    // ---- flying ---------------------------------------------------------------------------------------------------------------

    @Override
    public boolean isNoGravity() {
        return vliegt() ? !geplofd() : super.isNoGravity();
    }

    @Override
    protected void checkFallDamage(double y, boolean onGround, net.minecraft.world.level.block.state.BlockState state, BlockPos pos) {
        if (!vliegt()) {
            super.checkFallDamage(y, onGround, state, pos);
        }
    }

    @Override
    protected boolean gebruiktNavigatie() {
        return !vliegt();
    }

    /** Flyers: where it wants to be this tick (null = drift). */
    @Nullable
    protected Vec3 stuur(ServerLevel sl, @Nullable LivingEntity doel) {
        if (doel == null) {
            return null;
        }
        Vec3 r = position().subtract(doel.position()).multiply(1, 0, 1);
        double a = Math.atan2(r.z, r.x) + 0.05;
        return doel.position().add(Math.cos(a) * 2.2, vliegHoogte() * 0.6, Math.sin(a) * 2.2);
    }

    protected double vliegHoogte() {
        return 2.0;
    }

    protected double vliegSnelheid() {
        return 0.16;
    }

    @Override
    protected void registerGoals() {
        if (vliegt()) {
            this.goalSelector.addGoal(6, new net.minecraft.world.entity.ai.goal.LookAtPlayerGoal(this, Player.class, 12f));
            this.targetSelector.addGoal(1, new net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal(this).setAlertOthers());
            this.targetSelector.addGoal(2, new Aggro(this));
        } else {
            doelen();
        }
    }

    protected void doelen() {
        standaardDoelen(1.0, true);
    }

    private double hoek;

    private void vliegTick(ServerLevel sl) {
        if (stil()) {
            setDeltaMovement(getDeltaMovement().scale(0.5));
            return;
        }
        LivingEntity doel = geldig(getTarget()) ? getTarget() : null;
        if (doel == null && getTarget() != null) {
            setTarget(null);
        }
        Vec3 wil = stuur(sl, doel);
        double g = grond(position());
        if (wil == null) {
            Vec3 thuis = thuisDoel();
            if (tickCount % 60 == 0) {
                hoek = getRandom().nextDouble() * Math.PI * 2;
            }
            wil = thuis != null ? thuis : position().add(Math.cos(hoek) * 2.5, 0, Math.sin(hoek) * 2.5);
            wil = new Vec3(wil.x, g + vliegHoogte() + Math.sin(tickCount * 0.07) * 0.5, wil.z);
        }
        double gw = grond(wil);
        Vec3 naar = new Vec3(wil.x - getX(), Math.max(wil.y, gw + 0.8) - getY(), wil.z - getZ());
        double snel = vliegSnelheid() * (affixen.contains(Affix.SNEL) ? 1.4 : 1);
        Vec3 v = naar.lengthSqr() > snel * snel ? naar.normalize().scale(snel) : naar;
        setDeltaMovement(getDeltaMovement().scale(0.6).add(v.scale(0.5)));
        if (doel != null) {
            lookAt(doel, 30, 30);
        } else if (naar.horizontalDistanceSqr() > 0.01) {
            setYRot((float) Math.toDegrees(Math.atan2(-naar.x, naar.z)));
        }
        setYBodyRot(getYRot());
    }

    // ---- tick ---------------------------------------------------------------------------------------------------------------------

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide() || !(level() instanceof ServerLevel sl)) {
            return;
        }
        if (geplofd()) {
            if (afloop() != Afloop.AFSTELLEN && plofTicks() >= 4) {
                discard();   // the Demper is gone in its smoke, the spark burst (no happy hops)
            }
            return;
        }
        if (!benoemd && leider()) {
            benoemd = true;
            setCustomName(Component.translatable("vadsrijk.z7wezens.leider." + spawner.substring("z7wezens:leider_".length())));
        }
        if (vliegt() && !isNoAi()) {
            vliegTick(sl);
        }
        if (tickCount % 20 == 7 && !spawner.isEmpty() && Z7WezensPlekken.veilig(getX(), getY(), getZ())) {
            setTarget(null);   // the town / a farm yard: forget the fight, go home
            Vec3 t = thuisDoel();
            if (t != null && gebruiktNavigatie()) {
                getNavigation().moveTo(t.x, t.y, t.z, 1.2);
            }
        }
        if (tickCount % 20 == 0 && getTarget() instanceof ServerPlayer p && distanceTo(p) < 14) {
            Tips.toon(p, "vadsrijk.z7wezens.tip." + naam());
        }
        if (afloop() == Afloop.VONK && tickCount % 8 == 0) {
            sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, getX(), getY() + getBbHeight() * 0.6, getZ(), 1, getBbWidth() * 0.4, 0.2, getBbWidth() * 0.4, 0.02);
        }
    }

    // ---- defeat -----------------------------------------------------------------------------------------------------------------

    @Override
    protected void beloon(ServerLevel sl, Set<ServerPlayer> helpers) {
        String id = lootTabel();
        LootTabel t = id == null || klein() ? null : elite() && LootTabellen.van(id + "_elite") != null ? LootTabellen.van(id + "_elite") : LootTabellen.van(id);
        int xp = (int) Math.round(xp() * (elite() ? 3 : 1) * (klein() ? 0.4 : 1));
        Spelers.geefXpGroep(helpers, xp, "mob", mobLevel());
        for (ServerPlayer p : helpers) {
            if (afloop() == Afloop.AFSTELLEN) {
                Spelers.data(p).opgevrolijkt++;
            }
            Z7WezensApi.verslagen(p, this);
            if (t == null) {
                continue;
            }
            LootTabel.Resultaat r = t.rol(mobLevel(), getRandom());
            List<ItemStack> items = new ArrayList<>(r.items());
            LootBundel.laatVallen(p, position().add(0, 0.5, 0), new LootTabel.Resultaat(items, r.munten()), elite() ? 1 : 0);
        }
    }

    @Override
    protected void opPlof() {
        if (!(level() instanceof ServerLevel sl)) {
            return;
        }
        double w = getBbWidth(), h = getBbHeight();
        switch (afloop()) {
            case DEMPER -> {
                Z7Vfx.roet(sl, position().add(0, 0.8, 0), w / 2 + 0.6);
                sl.sendParticles(ParticleTypes.POOF, getX(), getY() + 0.8, getZ(), 25, w / 2, 0.6, w / 2, 0.06);
                sl.playSound(null, getX(), getY(), getZ(), SoundEvents.FIRECHARGE_USE, SoundSource.HOSTILE, 1f, 1.5f);
                Getallen.tekst(sl, getX(), getY() + h + 0.5, getZ(), Component.translatable("vadsrijk.z7wezens.demper.weg." + getRandom().nextInt(4)), 0.85f);
                setInvisible(true);
            }
            case VONK -> {
                Z7Vfx.vonken(sl, position().add(0, h / 2, 0), Math.max(0.8, w));
                sl.playSound(null, getX(), getY(), getZ(), SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.HOSTILE, 1.0f, 1.6f);
                setInvisible(true);
            }
            default -> {
                super.opPlof();   // kern + RijkWezen: the pink plof, hearts, a happy squeak, the shiny texture
                Z7Vfx.stoom(sl, position().add(0, h * 0.7, 0), Math.max(1, w));   // poef! pink steam: afgesteld
                sl.playSound(null, getX(), getY(), getZ(), SoundEvents.COPPER_BULB_TURN_ON, SoundSource.NEUTRAL, 1f, 1.2f);
                Getallen.tekst(sl, getX(), getY() + h + 0.5, getZ(), Component.translatable("vadsrijk.z7wezens.afgesteld"), 0.8f);
            }
        }
    }

    // ---- helpers ----------------------------------------------------------------------------------------------------------------

    protected void standaardDoelen(double snelheid, boolean alarm) {
        this.goalSelector.addGoal(0, new net.minecraft.world.entity.ai.goal.FloatGoal(this));
        this.goalSelector.addGoal(2, new net.minecraft.world.entity.ai.goal.MeleeAttackGoal(this, snelheid, true));
        this.goalSelector.addGoal(5, new net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal(this, 0.7));
        this.goalSelector.addGoal(6, new net.minecraft.world.entity.ai.goal.LookAtPlayerGoal(this, Player.class, 10f));
        this.goalSelector.addGoal(7, new net.minecraft.world.entity.ai.goal.RandomLookAroundGoal(this));
        var h = new net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal(this);
        this.targetSelector.addGoal(1, alarm ? h.setAlertOthers() : h);
        this.targetSelector.addGoal(2, new Aggro(this));
    }

    protected Vec3 voor() {
        double a = Math.toRadians(getYRot());
        return new Vec3(-Math.sin(a), 0, Math.cos(a));
    }

    protected int klapRond(Vec3 midden, double r, double factor, Schade.Soort soort, String skill) {
        int n = 0;
        for (Player p : spelersRond(midden, r)) {
            klap(p, factor, soort, skill);
            n++;
        }
        return n;
    }

    /** The players in a flat strip a->b of this width (and within 3 high). */
    protected List<Player> inStrook(Vec3 a, Vec3 b, double breed) {
        List<Player> uit = new ArrayList<>();
        Vec3 ab = b.subtract(a).multiply(1, 0, 1);
        double len2 = ab.lengthSqr();
        for (Player p : spelersRond(a.lerp(b, 0.5), Math.sqrt(len2) / 2 + breed + 1)) {
            Vec3 ap = p.position().subtract(a).multiply(1, 0, 1);
            double t = len2 < 0.001 ? 0 : Mth.clamp(ap.dot(ab) / len2, 0, 1);
            Vec3 dichtst = a.add(ab.scale(t));
            double dx = p.getX() - dichtst.x, dz = p.getZ() - dichtst.z;
            if (dx * dx + dz * dz <= breed * breed / 4 + 0.25 && Math.abs(p.getY() - a.y) < 3) {
                uit.add(p);
            }
        }
        return uit;
    }

    protected double grond(Vec3 v) {
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        int x = Mth.floor(v.x), z = Mth.floor(v.z);
        for (int y = Mth.floor(v.y) + 6; y > v.y - 30; y--) {
            m.set(x, y - 1, z);
            if (!level().getBlockState(m).getCollisionShape(level(), m).isEmpty() || !level().getFluidState(m).isEmpty()) {
                return y;
            }
        }
        return v.y - 4;
    }

    protected static boolean geldig(@Nullable LivingEntity l) {
        return l != null && l.isAlive() && !(l instanceof Player p && (p.isCreative() || p.isSpectator()));
    }

    /** The point on the ground under a target (for circles). */
    protected Vec3 voetVan(LivingEntity e) {
        return new Vec3(e.getX(), grond(e.position()), e.getZ());
    }

    /** A grumpy puff of soot (a Demper) / a hiss of steam (an automaton) when it starts a special. */
    protected void mopper(ServerLevel sl) {
        if (demper()) {
            Z7Vfx.roet(sl, position().add(0, getBbHeight() + 0.2, 0), 0.3);
        } else if (afloop() == Afloop.AFSTELLEN) {
            sl.sendParticles(ParticleTypes.CLOUD, getX(), getY() + getBbHeight() + 0.1, getZ(), 4, 0.15, 0.1, 0.15, 0.02);
        }
    }
}
