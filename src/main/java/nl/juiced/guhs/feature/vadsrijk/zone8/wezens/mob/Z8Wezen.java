package nl.juiced.guhs.feature.vadsrijk.zone8.wezens.mob;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.kern.Element;
import nl.juiced.guhs.feature.vadsrijk.kern.Getallen;
import nl.juiced.guhs.feature.vadsrijk.kern.Levels;
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;
import nl.juiced.guhs.feature.vadsrijk.kern.Tips;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.LootBundel;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.LootTabel;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.LootTabellen;
import nl.juiced.guhs.feature.vadsrijk.kern.mob.Affix;
import nl.juiced.guhs.feature.vadsrijk.wezens.mob.RijkWezen;
import nl.juiced.guhs.feature.vadsrijk.zone8.wezens.Z8Vfx;
import nl.juiced.guhs.feature.vadsrijk.zone8.wezens.Z8WezensApi;
import nl.juiced.guhs.feature.vadsrijk.zone8.wezens.Z8WezensPlekken;

/**
 * The base of every zone-8 creature (Het Ridderrijk, lv 74-82; VERHAAL 13b). Three endings ({@link Afloop}):
 * <ul>
 *   <li>{@link Afloop#KNECHT}: a servant of the Das in far too big armour. Beaten the plates fall off with a sigh and he runs away
 *       in striped underwear with his arms in the air, the helmet still on ({@code blij} = the flight, {@link #VLUCHT} ticks);</li>
 *   <li>{@link Afloop#ONTVADST}: a thin grumpy animal with a grauwe medaille. Cheered up the medal drops, it turns round and happy
 *       (the model {@code <naam>_blij}) and hops about;</li>
 *   <li>{@link Afloop#HARNAS}: the empty Harnasje: the enchantment lets go, it shines and thanks you.</li>
 * </ul>
 * All three count as cheered up ({@code OPVROLIJK}) and say a line ({@code vadsrijk.z8wezens.afloop.<naam>.<n>.<part>}). HP base x
 * (1 + 0.3/lv) x the continent's {@code MobBalans.hoog} ({@link #hogeZone}), hit x (1 + 0.22/lv): the same curve as zones 6 and 7.
 */
public abstract class Z8Wezen extends RijkWezen {
    public enum Afloop {
        KNECHT, ONTVADST, HARNAS
    }

    /** How long a knecht is seen after he is beaten; from when he runs (the plates are off then). */
    public static final int VLUCHT = 70, VLUCHT_VANAF = 14;
    /** One part of its line at a time above its head, this many ticks each. */
    static final int ZIN = 34;
    private static final String KEY = "vadsrijk.z8wezens.";
    private static final Map<String, Integer> REGELS = new ConcurrentHashMap<>();

    private boolean benoemd;
    private Vec3 vluchtweg = Vec3.ZERO;
    private int zin = -1;
    @Nullable
    private Display.TextDisplay zinTekst;
    protected int pauze = 60, laden = -1;

    protected Z8Wezen(EntityType<? extends Monster> type, Level level) {
        super(type, level);
    }

    /** 1.11.1 balansronde: from zone 3 more max Vads above lv 30. */
    @Override
    protected boolean hogeZone() {
        return true;
    }

    public abstract String naam();

    protected abstract double hpBasis();

    protected abstract double klapBasis();

    public Afloop afloop() {
        return Afloop.ONTVADST;
    }

    public final boolean knecht() {
        return afloop() == Afloop.KNECHT;
    }

    protected double xpGewicht() {
        return 1.0;
    }

    public boolean leider() {
        return spawner.startsWith("z8wezens:leider_");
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
        return "z8wezens:" + naam();
    }

    @Override
    public Element standaardElement() {
        return switch (afloop()) {
            case KNECHT -> Element.WATER;
            case HARNAS -> Element.ROZE;
            default -> Element.NATUUR;
        };
    }

    @Override
    public void stelIn(int level, @Nullable Element element, boolean elite, Set<Affix> affixen) {
        super.stelIn(level, element, elite, affixen);
        zetOntvadst(afloop() == Afloop.ONTVADST);   // ontvadst: Roze does x1.5
    }

    @Override
    protected SoundEvent piepGeluid() {
        return SoundEvents.ARMOR_EQUIP_IRON.value();
    }

    @Override
    protected int plofDuur() {
        return knecht() ? VLUCHT : super.plofDuur();
    }

    @Override
    protected void registerGoals() {
        doelen();
    }

    protected void doelen() {
        standaardDoelen(1.0);
    }

    // ---- tick ---------------------------------------------------------------------------------------------------------------------

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide() || !(level() instanceof ServerLevel sl) || isRemoved()) {
            return;
        }
        if (geplofd()) {
            naPlof(sl);
            return;
        }
        if (!benoemd && leider()) {
            benoemd = true;
            setCustomName(Component.translatable(KEY + "leider." + spawner.substring("z8wezens:leider_".length())));
        }
        if (tickCount % 20 == 7 && !spawner.isEmpty() && Z8WezensPlekken.veilig(getX(), getY(), getZ())) {
            setTarget(null);   // a castle, the hamlet, a post: forget the fight, go home
            Vec3 t = thuisDoel();
            if (t != null) {
                getNavigation().moveTo(t.x, t.y, t.z, 1.2);
            }
        }
        if (tickCount % 20 == 0 && getTarget() instanceof ServerPlayer p && distanceTo(p) < 14) {
            Tips.toon(p, KEY + "tip." + naam());
        }
        if (!isNoAi()) {
            LivingEntity d = getTarget();
            gevecht(sl, geldig(d) ? d : null);
        }
    }

    /** The specials, every tick while it fights (doel = null: no valid target; a wind-up still has to run out). */
    protected abstract void gevecht(ServerLevel sl, @Nullable LivingEntity doel);

    private void naPlof(ServerLevel sl) {
        spreek(sl);
        if (!knecht()) {
            return;
        }
        if (plofTicks() < VLUCHT_VANAF) {
            setDeltaMovement(0, Math.min(0, getDeltaMovement().y), 0);
        } else {
            double y = horizontalCollision && onGround() ? 0.42 : Math.min(getDeltaMovement().y, 0.42);   // (a low wall: over it)
            Vec3 weg = vluchtweg.yRot((float) (Math.sin(plofTicks() * 0.3) * 0.6));   // (the helmet is over his eyes: he runs blind)
            setDeltaMovement(weg.x * 0.34, y, weg.z * 0.34);
            setYRot((float) Math.toDegrees(Math.atan2(-weg.x, weg.z)));
            setYBodyRot(getYRot());
            setYHeadRot(getYRot());
            if (plofTicks() % 6 == 0) {
                sl.sendParticles(ParticleTypes.CLOUD, getX(), getY() + 0.1, getZ(), 1, 0.1, 0.05, 0.1, 0.01);
            }
        }
        if (plofTicks() == VLUCHT - 1) {
            sl.sendParticles(ParticleTypes.POOF, getX(), getY() + 0.8, getZ(), 18, 0.3, 0.5, 0.3, 0.04);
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
            Spelers.data(p).opgevrolijkt++;
            Z8WezensApi.verslagen(p, this);
            if (t != null) {
                LootTabel.Resultaat r = t.rol(mobLevel(), getRandom());
                List<ItemStack> items = new ArrayList<>(r.items());
                LootBundel.laatVallen(p, position().add(0, 0.5, 0), new LootTabel.Resultaat(items, r.munten()), elite() ? 1 : 0);
            }
        }
    }

    @Override
    protected void opPlof() {
        if (!(level() instanceof ServerLevel sl)) {
            return;
        }
        zetHouding(0);
        Vec3 v = position().add(0, getBbHeight() * 0.6, 0);
        double h = getY() + getBbHeight();
        switch (afloop()) {
            case KNECHT -> {
                Player bij = sl.getNearestPlayer(this, 16);
                Vec3 weg = bij == null ? voor().scale(-1) : position().subtract(bij.position()).multiply(1, 0, 1);
                vluchtweg = weg.lengthSqr() < 0.01 ? voor().scale(-1) : weg.normalize();
                Z8Vfx.stukken(sl, v, Items.IRON_CHESTPLATE, 14, 1);
                sl.sendParticles(ParticleTypes.CLOUD, v.x, v.y, v.z, 8, 0.3, 0.3, 0.3, 0.02);
                sl.sendParticles(ParticleTypes.HEART, getX(), h, getZ(), 2, 0.3, 0.2, 0.3, 0);
                sl.playSound(null, blockPosition(), SoundEvents.ARMOR_EQUIP_IRON.value(), SoundSource.NEUTRAL, 1.2f, 0.7f);
                sl.playSound(null, blockPosition(), SoundEvents.ANVIL_LAND, SoundSource.NEUTRAL, 0.25f, 1.7f);
                Getallen.tekst(sl, getX(), h + 0.3, getZ(), Component.translatable(KEY + "zucht." + getRandom().nextInt(3)), 0.85f);
            }
            case HARNAS -> {
                super.opPlof();
                Z8Vfx.betovering(sl, v, 1.2);
                sl.playSound(null, blockPosition(), SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.NEUTRAL, 1f, 1.3f);
                Getallen.tekst(sl, getX(), h + 0.5, getZ(), Component.translatable(KEY + "betovering"), 0.85f);
            }
            default -> {
                super.opPlof();
                Z8Vfx.stukken(sl, v, Items.IRON_NUGGET, 8, 0.7);   // the grauwe medaille drops
                sl.playSound(null, blockPosition(), SoundEvents.CHAIN_BREAK, SoundSource.NEUTRAL, 0.9f, 1.2f);
                Getallen.tekst(sl, getX(), h + 0.5, getZ(), Component.translatable(KEY + "medaille"), 0.8f);
            }
        }
        zin = getRandom().nextInt(regels());
    }

    /** How many lines this kind has (counted once from the texts; at least 1). */
    private int regels() {
        return REGELS.computeIfAbsent(naam(), k -> {
            int i = 0;
            while (Language.getInstance().has(KEY + "afloop." + k + "." + i + ".0")) {
                i++;
            }
            return Math.max(1, i);
        });
    }

    /** Its line, part by part, above its head. */
    private void spreek(ServerLevel sl) {
        int t = plofTicks() - 8;
        if (zin < 0 || t < 0) {
            return;
        }
        double y = getY() + getBbHeight() + 0.75;
        if (t % ZIN == 0) {
            wisZin();
            String key = KEY + "afloop." + naam() + "." + zin + "." + t / ZIN;
            if (t / ZIN < 4 && Language.getInstance().has(key)) {
                zinTekst = Getallen.hologram(sl, getX(), y, getZ(), Component.translatable(key), "guhs_vr_z8_zin");
            }
        }
        if (zinTekst != null && !zinTekst.isRemoved()) {
            zinTekst.teleportTo(getX(), y, getZ());
        }
    }

    private void wisZin() {
        if (zinTekst != null) {
            zinTekst.discard();
            zinTekst = null;
        }
    }

    @Override
    public void remove(RemovalReason reden) {
        wisZin();
        super.remove(reden);
    }

    // ---- helpers ----------------------------------------------------------------------------------------------------------------

    protected void standaardDoelen(double snelheid) {
        this.goalSelector.addGoal(0, new net.minecraft.world.entity.ai.goal.FloatGoal(this));
        this.goalSelector.addGoal(2, new net.minecraft.world.entity.ai.goal.MeleeAttackGoal(this, snelheid, true));
        rustDoelen();
    }

    protected void rustDoelen() {
        this.goalSelector.addGoal(5, new net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal(this, 0.7));
        this.goalSelector.addGoal(6, new net.minecraft.world.entity.ai.goal.LookAtPlayerGoal(this, Player.class, 10f));
        this.goalSelector.addGoal(7, new net.minecraft.world.entity.ai.goal.RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal(this).setAlertOthers());
        this.targetSelector.addGoal(2, new Aggro(this));
    }

    protected Vec3 voor() {
        double a = Math.toRadians(getYRot());
        return new Vec3(-Math.sin(a), 0, Math.cos(a));
    }

    /** Turns to the target at once (a wind-up starts). */
    protected void draaiNaar(LivingEntity d) {
        lookAt(d, 360, 30);
        setYBodyRot(getYRot());
        getNavigation().stop();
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
            if (dx * dx + dz * dz <= breed * breed / 4 + 0.2 && Math.abs(p.getY() - a.y) < 3) {
                uit.add(p);
            }
        }
        return uit;
    }

    /** The players in front of it (cos = how far to the side still counts). */
    protected List<Player> inKegel(double r, double cos) {
        List<Player> uit = new ArrayList<>();
        Vec3 v = voor();
        for (Player p : spelersRond(position(), r)) {
            Vec3 w = p.position().subtract(position()).multiply(1, 0, 1);
            if (w.lengthSqr() < 0.5 || w.normalize().dot(v) > cos) {
                uit.add(p);
            }
        }
        return uit;
    }

    protected double grond(Vec3 v) {
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        int x = Mth.floor(v.x), z = Mth.floor(v.z);
        for (int y = Mth.floor(v.y) + 3; y > v.y - 12; y--) {
            m.set(x, y - 1, z);
            if (!level().getBlockState(m).getCollisionShape(level(), m).isEmpty() || !level().getFluidState(m).isEmpty()) {
                return y;
            }
        }
        return v.y;
    }

    public static boolean geldig(@Nullable LivingEntity l) {
        return l != null && l.isAlive() && !(l instanceof Player p && (p.isCreative() || p.isSpectator()));
    }

    /** The point on the ground under a target (for circles). */
    protected Vec3 voetVan(LivingEntity e) {
        return new Vec3(e.getX(), grond(e.position()), e.getZ());
    }

    protected void duw(Player p, double kracht, double hoog) {
        Vec3 weg = p.position().subtract(position()).multiply(1, 0, 1);
        if (weg.lengthSqr() > 0.01) {
            weg = weg.normalize().scale(kracht);
            p.push(weg.x, hoog, weg.z);
            p.hurtMarked = true;
        }
    }

    protected void zeg(ServerLevel sl, String key) {
        Getallen.tekst(sl, getX(), getY() + getBbHeight() + 0.4, getZ(), Component.translatable(KEY + key), 0.85f);
    }
}
