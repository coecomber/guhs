package nl.juiced.guhs.feature.vadsrijk.zone11.wezens.mob;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import javax.annotation.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.indeling.VadsrijkZones;
import nl.juiced.guhs.feature.vadsrijk.kern.Element;
import nl.juiced.guhs.feature.vadsrijk.kern.Getallen;
import nl.juiced.guhs.feature.vadsrijk.kern.Levels;
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;
import nl.juiced.guhs.feature.vadsrijk.kern.Tips;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.LootBundel;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.LootTabel;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.LootTabellen;
import nl.juiced.guhs.feature.vadsrijk.kern.mob.Affix;
import nl.juiced.guhs.feature.vadsrijk.kern.mob.Spawners;
import nl.juiced.guhs.feature.vadsrijk.wezens.mob.RijkWezen;
import nl.juiced.guhs.feature.vadsrijk.zone10.wezens.Z10Vfx;
import nl.juiced.guhs.feature.vadsrijk.zone11.Z11Ids;
import nl.juiced.guhs.feature.vadsrijk.zone11.Z11Stand;
import nl.juiced.guhs.feature.vadsrijk.zone11.wereld.Z11WereldPlekken;
import nl.juiced.guhs.feature.vadsrijk.zone11.wezens.Z11WezensPlekken;

/**
 * The base of every zone-11 creature (Het Keizerrijk, lv 92-99; SPELEN11 1). Two endings ({@link Afloop}):
 * <ul>
 *   <li>{@link Afloop#VULLEN}: an Uitgeholde (graad 5): pale, half see-through, no will of its own. Its bar is a FILL METER (BESLOTEN S1): an
 *       empty bar that fills with colour with every hit (the same numbers as Vads, the picture turned round). Full = cheered up: a plop, the
 *       colour shoots up to its ears, a cuddle cloud, its line; the look {@code <naam>_vol};</li>
 *   <li>{@link Afloop#VLUCHT}: a Mika. Never cheered up: beaten he says his line and is gone in a puff of smoke.</li>
 * </ul>
 * <b>Freed land per player (BESLOTEN B4):</b> every creature knows its land ({@link #ring()}: 1..4, or 11..14 for the restgrauw corner of
 * land n). For a player who freed that land ({@code zone11_ring<n>_vrij}, or {@code zone11_restgrauw_<n>_vrij} for the corner) it never
 * attacks and the client draws it cheered up; that player may still help fill it. A Mika there BOWS to him instead (once per minute per
 * player) and says something kind, clumsily. Nothing spawns or fights in a town or rest area.
 */
public abstract class Z11Wezen extends RijkWezen {
    public enum Afloop {
        VULLEN, VLUCHT
    }

    public static final String KEY = "vadsrijk.zone11wezens.";
    public static final String ZIN_TAG = "guhs_vr_zone11_zin";
    /** How long a Mika is seen after he is beaten; from when he runs. */
    public static final int VLUCHT = 70, VLUCHT_VANAF = 14;
    /** The short leash past the spawner's circle. */
    public static final int KORT = 16;
    /** Pose: a Mika bows to whoever freed this land. */
    public static final int BUIG = 7;
    static final int ZIN = 34;
    private static final Map<String, Integer> REGELS = new ConcurrentHashMap<>();
    private static final EntityDataAccessor<Integer> RING = SynchedEntityData.defineId(Z11Wezen.class, EntityDataSerializers.INT);

    private int zin = -1;
    private Vec3 vluchtweg = Vec3.ZERO;
    @Nullable
    private Display.TextDisplay zinTekst;
    protected int laden = -1, speciaal = 60;
    private int buigT;
    private final Map<UUID, Long> gebogen = new HashMap<>();
    /** Gametests: how often the special ran out. */
    public int gedaan;

    protected Z11Wezen(EntityType<? extends Monster> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(RING, 0);
    }

    @Override
    protected boolean hogeZone() {
        return true;
    }

    public abstract String naam();

    protected abstract double hpBasis();

    protected abstract double klapBasis();

    public Afloop afloop() {
        return Afloop.VULLEN;
    }

    public final boolean mika() {
        return afloop() == Afloop.VLUCHT;
    }

    protected double xpGewicht() {
        return 1.0;
    }

    /** The model now: {@code <naam>_hol} / {@code _vol} for an Uitgeholde, {@code mika11_<naam>} for a Mika (the client adds the per-viewer look). */
    public String look(boolean vol) {
        return mika() ? naam() : naam() + (vol ? "_vol" : "_hol");
    }

    // ---- the land (freed per player) ----------------------------------------------------------------------------------------------

    /** 1..4 = land n, 11..14 = the restgrauw corner of land n, 0 = unknown (outside zone 11, a test). Synced. */
    public int ring() {
        return entityData.get(RING);
    }

    public void zetRing(int r) {
        entityData.set(RING, r);
    }

    /** The land of a spot: the restgrauw corner first, then the ring by radius. */
    public static int ringOp(double x, double y, double z) {
        Z11WereldPlekken.Gebied g = Z11WereldPlekken.gebied(x, y, z);
        if (g != null && g.id().startsWith("zone11_restgrauw_")) {
            try {
                return 10 + Integer.parseInt(g.id().substring("zone11_restgrauw_".length()));
            } catch (NumberFormatException ignored) {
                return 0;
            }
        }
        int r = Z11WereldPlekken.ring(x, z);
        return r >= 1 && r <= 4 ? r : 0;
    }

    /** Has this player freed the land this creature belongs to? */
    public static boolean vrij(ServerPlayer p, int ring) {
        if (ring >= 11 && ring <= 14) {
            return Z11Stand.vlag(p, Z11Ids.restgrauwVrij(ring - 10));
        }
        return ring >= 1 && ring <= 4 && Z11Stand.vrij(p, ring);
    }

    public boolean vrijVoor(Player p) {
        return p instanceof ServerPlayer sp && vrij(sp, ring());
    }

    /** May it fight this player at all? Never who freed its land. */
    public boolean magDoel(Player p) {
        return !vrijVoor(p);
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
        return "z11wezens:" + naam();
    }

    @Override
    public Element standaardElement() {
        return mika() ? Element.WATER : Element.NATUUR;
    }

    @Override
    public void stelIn(int level, @Nullable Element element, boolean elite, Set<Affix> affixen) {
        super.stelIn(level, element, elite, affixen);
        zetOntvadst(!mika());   // (pale: Roze does x1.25, like every grey creature)
    }

    @Override
    protected SoundEvent piepGeluid() {
        return mika() ? SoundEvents.ARMOR_EQUIP_LEATHER.value() : SoundEvents.WOOL_HIT;
    }

    @Override
    protected int plofDuur() {
        return mika() ? VLUCHT : super.plofDuur();
    }

    @Nullable
    @Override
    protected String houdingAnim(int houding) {
        return houding == BUIG ? "buig" : null;
    }

    /** The fill meter of an Uitgeholde (an empty bar that fills with colour), the normal bar of a Mika. */
    @Override
    public Component plaatje(int speler) {
        if (mika() || geplofd()) {
            return super.plaatje(speler);
        }
        MutableComponent n = Component.empty();
        if (elite()) {
            n.append(Component.translatable("vadsrijk.kern.elite").withStyle(ChatFormatting.GOLD)).append(" ");
        }
        Component naam = hasCustomName() ? getCustomName() : getType().getDescription();
        n.append(naam.copy().withStyle(ChatFormatting.GRAY));
        n.append(Component.literal(" Lv" + mobLevel()).withStyle(speler > 0 && nl.juiced.guhs.feature.vadsrijk.kern.LevelKloof.geldt(this)
                ? nl.juiced.guhs.feature.vadsrijk.kern.LevelKloof.kleur(speler, mobLevel()) : ChatFormatting.YELLOW));
        int balk = 10, vol = Mth.clamp((int) Math.floor(balk * vulling()), 0, balk);
        n.append(Component.literal(" " + "▌".repeat(vol)).withStyle(ChatFormatting.LIGHT_PURPLE));
        n.append(Component.literal("▌".repeat(balk - vol)).withStyle(ChatFormatting.DARK_GRAY));
        return n;
    }

    /** 0 = empty (just spawned), 1 = full (cheered up). */
    public double vulling() {
        return geplofd() ? 1 : Mth.clamp(1 - vads() / Math.max(1, maxVads()), 0, 1);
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
        if (tickCount == 2 || ring() == 0 && tickCount % 40 == 5) {
            int r = spawner.isEmpty() ? 0 : Z11WezensPlekken.ringVanSpawner(spawner);
            zetRing(r != 0 ? r : ringOp(getX(), getY() + 0.5, getZ()));
        }
        if (geplofd()) {
            naPlof(sl);
            return;
        }
        if (getTarget() instanceof Player p && !magDoel(p)) {
            setTarget(null);
        }
        if ((tickCount + getId()) % 10 == 3 && !spawner.isEmpty()) {
            kortLijntje(sl);
        }
        if (tickCount % 20 == 0 && getTarget() instanceof ServerPlayer p && distanceTo(p) < 14) {
            Tips.toon(p, KEY + "tip." + naam());
        }
        if (mika()) {
            buigen(sl);
        }
        if (!isNoAi() && houding() != BUIG) {
            LivingEntity d = getTarget();
            gevecht(sl, geldig(d) && !(d instanceof Player pd && !magDoel(pd)) ? d : null);
        }
    }

    /** A Mika in freed land bows to the player who freed it, says something kind and clumsy (only to him), and walks on. */
    private void buigen(ServerLevel sl) {
        if (buigT > 0) {
            getNavigation().stop();
            if (--buigT == 0) {
                zetHouding(0);
            }
            return;
        }
        if (getTarget() != null || (tickCount + getId()) % 20 != 0) {
            return;
        }
        long nu = sl.getGameTime();
        for (ServerPlayer p : sl.getEntitiesOfClass(ServerPlayer.class, getBoundingBox().inflate(5, 3, 5), q -> !q.isSpectator() && vrijVoor(q))) {
            Long was = gebogen.get(p.getUUID());
            if (was != null && nu - was < 1200) {
                continue;
            }
            gebogen.put(p.getUUID(), nu);
            kijk(naar(p));
            zetHouding(BUIG);
            buigT = 40;
            p.sendSystemMessage(Component.translatable(KEY + "buig." + getRandom().nextInt(4)).withStyle(ChatFormatting.LIGHT_PURPLE));
            return;
        }
    }

    /** The short leash, and a town or rest area ends every chase. */
    private void kortLijntje(ServerLevel sl) {
        Spawners.Spawner sp = Spawners.van(spawner);
        boolean veilig = VadsrijkZones.zoneVan(getX(), getZ()) == VadsrijkZones.Zone.Z11 && Z11WereldPlekken.veilig(getX(), getY() + 0.5, getZ());
        double d = 0;
        if (sp != null) {
            double dx = getX() - (sp.centrum().getX() + 0.5), dz = getZ() - (sp.centrum().getZ() + 0.5);
            d = Math.sqrt(dx * dx + dz * dz);
        }
        if (getTarget() != null && (veilig || sp != null && d > sp.straal() + KORT)) {
            setTarget(null);
            bijdrage.clear();
            heal(maxVads());
            terugTot = tickCount + 160;
            laden = -1;
            sl.sendParticles(ParticleTypes.HAPPY_VILLAGER, getX(), getY() + getBbHeight(), getZ(), 3, 0.3, 0.2, 0.3, 0);
            Vec3 t = thuisDoel();
            if (t != null && gebruiktNavigatie()) {
                getNavigation().moveTo(t.x, t.y, t.z, 1.2);
            }
        }
    }

    /** The specials, every tick while it fights (doel = null: no valid target; a wind-up still has to run out). */
    protected void gevecht(ServerLevel sl, @Nullable LivingEntity doel) {
        if (laden > 0) {
            if (--laden == 0) {
                gedaan++;
                doe(sl);
            }
            return;
        }
        if (doel != null && --speciaal <= 0 && distanceTo(doel) < bereikSpeciaal()) {
            speciaal = pauzeNa();
            begin(sl, doel);
        }
    }

    /** It starts its special on this target (dev/tests too). */
    public abstract void begin(ServerLevel sl, LivingEntity d);

    /** What it does when its wind-up runs out. */
    protected abstract void doe(ServerLevel sl);

    protected int pauzeNa() {
        return 110 + getRandom().nextInt(50);
    }

    protected double bereikSpeciaal() {
        return 7;
    }

    // ---- cheered up / fled ---------------------------------------------------------------------------------------------------------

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
        laden = -1;
        Vec3 v = position().add(0, getBbHeight() * 0.6, 0);
        double h = getY() + getBbHeight();
        if (mika()) {
            Player bij = sl.getNearestPlayer(this, 16);
            Vec3 weg = bij == null ? voor().scale(-1) : position().subtract(bij.position()).multiply(1, 0, 1);
            vluchtweg = weg.lengthSqr() < 0.01 ? voor().scale(-1) : weg.normalize();
            sl.sendParticles(ParticleTypes.CLOUD, v.x, v.y, v.z, 8, 0.3, 0.3, 0.3, 0.02);
            sl.playSound(null, blockPosition(), SoundEvents.ANVIL_LAND, SoundSource.NEUTRAL, 0.3f, 1.6f);
        } else {
            super.opPlof();
            vullen(sl, getBbHeight(), Math.max(0.6, getBbWidth() * 0.6));
            sl.playSound(null, blockPosition(), SoundEvents.BUBBLE_COLUMN_BUBBLE_POP, SoundSource.NEUTRAL, 1.4f, 1.1f);
            Getallen.tekst(sl, getX(), h + 0.5, getZ(), Component.translatable(KEY + "vol"), 0.8f);
        }
        zin = getRandom().nextInt(regels());
    }

    /** VULLEN: the colour shoots up from the feet to the ears (pink dust rising), then a cuddle cloud with hearts. */
    public static void vullen(ServerLevel sl, Vec3 voet, double hoog, double breed) {
        for (int i = 0; i <= 8; i++) {
            double y = voet.y + hoog * i / 8.0;
            sl.sendParticles(new DustParticleOptions(0xFF7AC8, 1.4f), voet.x, y, voet.z, 4, breed * 0.5, 0.05, breed * 0.5, 0);
        }
        sl.sendParticles(ParticleTypes.CLOUD, voet.x, voet.y + hoog + 0.2, voet.z, 10, breed * 0.6, 0.2, breed * 0.6, 0.02);
        sl.sendParticles(ParticleTypes.HEART, voet.x, voet.y + hoog + 0.4, voet.z, 3, breed * 0.4, 0.2, breed * 0.4, 0);
    }

    private void vullen(ServerLevel sl, double hoog, double breed) {
        vullen(sl, position(), hoog, breed);
    }

    private void naPlof(ServerLevel sl) {
        spreek(sl);
        if (!mika()) {
            return;
        }
        if (plofTicks() < VLUCHT_VANAF) {
            setDeltaMovement(0, Math.min(0, getDeltaMovement().y), 0);
        } else {
            double y = horizontalCollision && onGround() ? 0.42 : Math.min(getDeltaMovement().y, 0.42);
            Vec3 weg = vluchtweg.yRot((float) (Math.sin(plofTicks() * 0.3) * 0.5));
            setDeltaMovement(weg.x * 0.34, y, weg.z * 0.34);
            setYRot((float) Math.toDegrees(Math.atan2(-weg.x, weg.z)));
            setYBodyRot(getYRot());
            setYHeadRot(getYRot());
            if (plofTicks() % 6 == 0) {
                sl.sendParticles(ParticleTypes.CLOUD, getX(), getY() + 0.1, getZ(), 1, 0.1, 0.05, 0.1, 0.01);
            }
        }
        if (plofTicks() == VLUCHT - 1) {
            Z10Vfx.rookpluim(sl, position(), getBbWidth());
            sl.playSound(null, blockPosition(), SoundEvents.FIRE_EXTINGUISH, SoundSource.NEUTRAL, 0.7f, 1.6f);
        }
    }

    private int regels() {
        return REGELS.computeIfAbsent(naam(), k -> {
            int i = 0;
            while (Language.getInstance().has(KEY + "afloop." + k + "." + i + ".0")) {
                i++;
            }
            return Math.max(1, i);
        });
    }

    /** Its line, part by part, above its head (a Mika: two parts, the second ends in *poef*). */
    private void spreek(ServerLevel sl) {
        int t = plofTicks() - 8;
        if (zin < 0 || t < 0) {
            return;
        }
        double y = getY() + getBbHeight() + 0.75;
        if (t % ZIN == 0) {
            wisZin();
            String key = KEY + "afloop." + naam() + "." + zin + "." + t / ZIN;
            if (t / ZIN < 4 && Language.getInstance().has(key) && (!mika() || t / ZIN < 2)) {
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

    // ---- goals: never a player who freed this land ---------------------------------------------------------------------------------

    protected void standaardDoelen(double snelheid) {
        this.goalSelector.addGoal(0, new net.minecraft.world.entity.ai.goal.FloatGoal(this));
        this.goalSelector.addGoal(2, new net.minecraft.world.entity.ai.goal.MeleeAttackGoal(this, snelheid, true));
        rustDoelen();
    }

    protected void rustDoelen() {
        this.goalSelector.addGoal(5, new net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal(this, 0.7));
        this.goalSelector.addGoal(6, new net.minecraft.world.entity.ai.goal.LookAtPlayerGoal(this, Player.class, 10f));
        this.goalSelector.addGoal(7, new net.minecraft.world.entity.ai.goal.RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new TerugSlaan(this));
        this.targetSelector.addGoal(2, new Aggro(this));
    }

    /** Hit by a player it may fight: that one. */
    static class TerugSlaan extends net.minecraft.world.entity.ai.goal.target.TargetGoal {
        private final Z11Wezen w;

        TerugSlaan(Z11Wezen w) {
            super(w, false);
            this.w = w;
            setFlags(EnumSet.of(Goal.Flag.TARGET));
        }

        @Override
        public boolean canUse() {
            LivingEntity l = w.getLastHurtByMob();
            return l instanceof Player p && w.magDoel(p) && geldig(p) && w.getTarget() != p && w.tickCount - w.getLastHurtByMobTimestamp() < 100;
        }

        @Override
        public void start() {
            w.setTarget(w.getLastHurtByMob());
            super.start();
        }
    }

    /** The nearest survival player it may fight, within its aggro range and in sight. */
    static class Aggro extends net.minecraft.world.entity.ai.goal.target.TargetGoal {
        private final Z11Wezen w;
        @Nullable
        private Player kandidaat;

        Aggro(Z11Wezen w) {
            super(w, false);
            this.w = w;
            setFlags(EnumSet.of(Goal.Flag.TARGET));
        }

        @Override
        public boolean canUse() {
            double r = w.aggroBereik();
            if (r <= 0 || w.opWegTerug() || w.geplofd() || w.houding() == BUIG || w.getRandom().nextInt(5) != 0) {
                return false;
            }
            kandidaat = null;
            double best = r * r;
            for (Player p : w.level().getEntitiesOfClass(Player.class, w.getBoundingBox().inflate(r, Math.min(r, 8), r),
                    p -> !p.isCreative() && !p.isSpectator() && p.isAlive() && w.magDoel(p))) {
                double d = p.distanceToSqr(w);
                if (d <= best && w.hasLineOfSight(p)) {
                    best = d;
                    kandidaat = p;
                }
            }
            return kandidaat != null;
        }

        @Override
        public void start() {
            w.setTarget(kandidaat);
            super.start();
        }
    }

    // ---- helpers ----------------------------------------------------------------------------------------------------------------

    protected Vec3 voor() {
        double a = Math.toRadians(getYRot());
        return new Vec3(-Math.sin(a), 0, Math.cos(a));
    }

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

    /** The players it may fight in a flat strip a->b of this width (within 3 high). */
    protected List<Player> inStrook(Vec3 a, Vec3 b, double breed) {
        List<Player> uit = new ArrayList<>();
        Vec3 ab = b.subtract(a).multiply(1, 0, 1);
        double len2 = ab.lengthSqr();
        for (Player p : spelersRond(a.lerp(b, 0.5), Math.sqrt(len2) / 2 + breed + 1)) {
            Vec3 ap = p.position().subtract(a).multiply(1, 0, 1);
            double t = len2 < 0.001 ? 0 : Mth.clamp(ap.dot(ab) / len2, 0, 1);
            Vec3 dichtst = a.add(ab.scale(t));
            double dx = p.getX() - dichtst.x, dz = p.getZ() - dichtst.z;
            if (dx * dx + dz * dz <= breed * breed / 4 + 0.2 && Math.abs(p.getY() - a.y) < 3 && magDoel(p)) {
                uit.add(p);
            }
        }
        return uit;
    }

    /** The players it may fight within r in this direction (cos = how far to the side still counts). */
    protected List<Player> inKegel(Vec3 richting, double r, double cos) {
        List<Player> uit = new ArrayList<>();
        for (Player p : spelersRond(position(), r)) {
            Vec3 w = p.position().subtract(position()).multiply(1, 0, 1);
            if ((w.lengthSqr() < 0.3 || w.normalize().dot(richting) > cos) && magDoel(p)) {
                uit.add(p);
            }
        }
        return uit;
    }

    /** The players within r of v that it may fight (flat, 3 high). */
    protected List<Player> rond(Vec3 v, double r) {
        List<Player> uit = new ArrayList<>();
        for (Player p : spelersRond(v, r + 1)) {
            double dx = p.getX() - v.x, dz = p.getZ() - v.z;
            if (dx * dx + dz * dz <= r * r && Math.abs(p.getY() - v.y) < 3 && geldig(p) && magDoel(p)) {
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

    protected Vec3 voetVan(LivingEntity e) {
        return new Vec3(e.getX(), grond(e.position()), e.getZ());
    }

    protected void duw(Player p, Vec3 van, double kracht, double hoog) {
        Vec3 weg = p.position().subtract(van).multiply(1, 0, 1);
        if (weg.lengthSqr() > 0.01) {
            weg = weg.normalize().scale(kracht);
            p.push(weg.x, hoog, weg.z);
            p.hurtMarked = true;
        }
    }

    protected void zeg(ServerLevel sl, String key) {
        Getallen.tekst(sl, getX(), getY() + getBbHeight() + 0.4, getZ(), Component.translatable(KEY + key), 0.85f);
    }

    protected boolean muurVoor(Vec3 richting) {
        BlockPos b = BlockPos.containing(position().add(richting.scale(getBbWidth() * 0.6 + 0.6)).add(0, 0.6, 0));
        return !level().getBlockState(b).getCollisionShape(level(), b).isEmpty();
    }
}
