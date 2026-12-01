package nl.juiced.guhs.feature.vadsrijk.zone9.wezens.mob;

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
import nl.juiced.guhs.feature.vadsrijk.zone9.wezens.Z9Vfx;
import nl.juiced.guhs.feature.vadsrijk.zone9.wezens.Z9WezensPlekken;

/**
 * The base of every zone-9 creature (Het Opengeslagen Boek, lv 79-86; VERHAAL9 6.2): pale and rubbed out. They are CHEERED UP, never
 * killed: at the plof the colour comes back (the model {@code <look>_blij}), it says its line
 * ({@code vadsrijk.z9wezens.afloop.<naam>.<n>.<part>}) and hops about for a while. HP base x (1 + 0.3/lv) x the continent's
 * {@code MobBalans.hoog}, hit x (1 + 0.22/lv): the same curve as zones 6, 7 and 8.
 */
public abstract class Z9Wezen extends RijkWezen {
    /** One part of its line at a time above its head, this many ticks each. */
    static final int ZIN = 34;
    public static final String KEY = "vadsrijk.z9wezens.";
    /** The lines in the air carry this tag (tests). */
    public static final String ZIN_TAG = "guhs_vr_z9_zin";
    private static final Map<String, Integer> REGELS = new ConcurrentHashMap<>();

    private boolean benoemd;
    private int zin = -1;
    @Nullable
    private Display.TextDisplay zinTekst;
    protected int pauze = 60, laden = -1;

    protected Z9Wezen(EntityType<? extends Monster> type, Level level) {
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

    protected double xpGewicht() {
        return 1.0;
    }

    /** The model and texture now (client); the happy ones after the plof. A kind with several looks picks by {@link #keus}. */
    public String look(boolean blij) {
        return blij ? naam() + "_blij" : naam();
    }

    /** A fixed pick 0..n-1 of this very creature (the same on the server and on every client, nothing to store). */
    public int keus(int n) {
        return Math.floorMod(getUUID().hashCode(), n);
    }

    /** Whose lines it says. */
    protected String spreektAls() {
        return naam();
    }

    public boolean leider() {
        return spawner.startsWith("z9wezens:leider_");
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
        return "z9wezens:" + naam();
    }

    @Override
    public Element standaardElement() {
        return Element.NATUUR;
    }

    @Override
    public void stelIn(int level, @Nullable Element element, boolean elite, Set<Affix> affixen) {
        super.stelIn(level, element, elite, affixen);
        zetOntvadst(true);   // (grey: Roze does x1.5)
    }

    @Override
    protected SoundEvent piepGeluid() {
        return SoundEvents.BOOK_PAGE_TURN;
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
            spreek(sl);
            return;
        }
        if (!benoemd && leider()) {
            benoemd = true;
            setCustomName(Component.translatable(KEY + "leider." + spawner.substring("z9wezens:leider_".length())));
        }
        if (tickCount % 20 == 7 && !spawner.isEmpty() && Z9WezensPlekken.veilig(getX(), getY(), getZ())) {
            setTarget(null);   // a tale or De Boekenlegger: forget the fight, go home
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

    // ---- cheered up ---------------------------------------------------------------------------------------------------------------

    @Override
    protected void beloon(ServerLevel sl, Set<ServerPlayer> helpers) {
        String id = lootTabel();
        LootTabel t = id == null || klein() ? null : elite() && LootTabellen.van(id + "_elite") != null ? LootTabellen.van(id + "_elite") : LootTabellen.van(id);
        int xp = (int) Math.round(xp() * (elite() ? 3 : 1) * (klein() ? 0.4 : 1));
        Spelers.geefXpGroep(helpers, xp, "mob", mobLevel());
        for (ServerPlayer p : helpers) {
            Spelers.data(p).opgevrolijkt++;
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
        super.opPlof();
        Vec3 v = position().add(0, getBbHeight() * 0.6, 0);
        Z9Vfx.kleur(sl, v, 1.2);
        Z9Vfx.stukken(sl, v, Items.PAPER, 8, 0.7);
        sl.playSound(null, blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.NEUTRAL, 1.2f, 1.2f);
        Getallen.tekst(sl, getX(), getY() + getBbHeight() + 0.5, getZ(), Component.translatable(KEY + "kleur"), 0.8f);
        zin = kiesZin(regels());
    }

    /** Which of its n lines. */
    protected int kiesZin(int n) {
        return getRandom().nextInt(n);
    }

    /** How many lines this kind has (counted once from the texts; at least 1). */
    private int regels() {
        return REGELS.computeIfAbsent(spreektAls(), k -> {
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
            String key = KEY + "afloop." + spreektAls() + "." + zin + "." + t / ZIN;
            if (t / ZIN < 4 && Language.getInstance().has(key)) {
                zinTekst = Getallen.hologram(sl, getX(), y, getZ(), Component.translatable(key), ZIN_TAG);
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

    /** Flat direction to it. */
    protected Vec3 naar(LivingEntity d) {
        Vec3 r = d.position().subtract(position()).multiply(1, 0, 1);
        return r.lengthSqr() < 0.01 ? voor() : r.normalize();
    }

    protected void kijk(Vec3 richting) {
        float yaw = (float) Math.toDegrees(Math.atan2(-richting.x, richting.z));
        setYRot(yaw);
        setYBodyRot(yaw);
        setYHeadRot(yaw);
        getNavigation().stop();
    }

    /** Turns to the target at once (a wind-up starts). */
    protected void draaiNaar(LivingEntity d) {
        kijk(naar(d));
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

    /** The players within r in this direction (cos = how far to the side still counts). */
    protected List<Player> inKegel(Vec3 richting, double r, double cos) {
        List<Player> uit = new ArrayList<>();
        for (Player p : spelersRond(position(), r)) {
            Vec3 w = p.position().subtract(position()).multiply(1, 0, 1);
            if (w.lengthSqr() < 0.3 || w.normalize().dot(richting) > cos) {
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

    /** Confetti of paper where it lands (an attack goes off). */
    protected void snippers(ServerLevel sl, Vec3 v, double r) {
        Z9Vfx.stukken(sl, v.add(0, 0.3, 0), Items.PAPER, (int) (6 + 4 * r), r);
        sl.sendParticles(ParticleTypes.POOF, v.x, v.y + 0.2, v.z, 4, r * 0.3, 0.1, r * 0.3, 0.02);
    }
}
