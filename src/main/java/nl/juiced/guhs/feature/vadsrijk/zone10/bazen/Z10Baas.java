package nl.juiced.guhs.feature.vadsrijk.zone10.bazen;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import javax.annotation.Nullable;

import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.feature.vadsrijk.geluid.GeluidPlan;
import nl.juiced.guhs.feature.vadsrijk.kern.Levels;
import nl.juiced.guhs.feature.vadsrijk.kern.Tips;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.LootTabel;
import nl.juiced.guhs.feature.vadsrijk.npc.NpcApi;
import nl.juiced.guhs.feature.vadsrijk.zone3.bazen.Z3Baas;
import nl.juiced.guhs.feature.vadsrijk.zone3.bazen.Z3Doel;
import nl.juiced.guhs.feature.vadsrijk.zone7.wezens.Z7Vfx;
import nl.juiced.guhs.feature.vadsrijk.zone10.Z10Ids;

/**
 * The base of a zone-10 boss (De Grote Boorworm, De Kristalreus, Het Bergeshart; the same shape as zone 8/9's bosses): zone 3's fight engine
 * ({@link Z3Baas}) with texts under {@code vadsrijk.zone10bazen.<k>} and a tip on the first fight; zone 10 for the balance; it may SLEEP until a
 * player starts the fight ({@link #wakker}: no bar, no music, no damage, nobody is pulled in by walking past); never saved; beaten =
 * cheered up (or, for a machine, stopped), with the story meld {@link #melding()} exactly once for everyone who took part.
 */
public abstract class Z10Baas extends Z3Baas {
    public static final int ORANJE = 0xFF8A2A, ROZE_K = 0xFF7AC8, BLAUW = 0x6EA0E2;
    private boolean wakker = !beginSlapend();
    protected final List<Z3Doel> doelen = new ArrayList<>();

    protected Z10Baas(EntityType<? extends Monster> type, Level level) {
        super(type, level);
    }

    protected String key(String k) {
        return "vadsrijk.zone10bazen." + k;
    }

    /** The story meld ({@code zone10:<value>}) or null. */
    @Nullable
    protected String melding() {
        return null;
    }

    // ---- asleep / awake ----------------------------------------------------------------------------------------------------------

    protected boolean beginSlapend() {
        return false;
    }

    public boolean wakker() {
        return wakker;
    }

    public void maakWakker(@Nullable ServerPlayer p) {
        if (!wakker && !geplofd()) {
            wakker = true;
            rustT = 60;
            opWakker(p);
        }
    }

    protected void opWakker(@Nullable ServerPlayer p) {
    }

    protected String slaapKey() {
        return key("slaapt." + baasId());
    }

    @Override
    protected boolean slaapt() {
        return !wakker;
    }

    @Override
    public boolean stil() {
        return super.stil() || !wakker;
    }

    @Override
    public boolean magIntro(ServerPlayer p) {
        return wakker && super.magIntro(p);
    }

    @Override
    protected boolean immuun() {
        return !wakker;
    }

    @Override
    protected String immuunKey() {
        return wakker ? key("immuun." + baasId()) : slaapKey();
    }

    // ---- identity ------------------------------------------------------------------------------------------------------------------

    @Override
    public String titelKey() {
        return key("baas." + baasId());
    }

    @Override
    public int baasZone() {
        return Z10Ids.ZONE;
    }

    @Override
    protected boolean hogeZone() {
        return true;
    }

    @Override
    public void intro(ServerPlayer p, boolean eersteKeer) {
        super.intro(p, eersteKeer);
        Tips.toon(p, key("tip.baas_" + baasId()));
    }

    @Override
    public int xp() {
        int l = Math.max(1, Math.min(Levels.MAX - 1, mobLevel()));
        return (int) Math.max(1, Math.round(Levels.beloningXp(l) * xpDeel()));
    }

    protected double xpDeel() {
        return 0.35;
    }

    @Override
    protected int enrageTicks() {
        return 20 * 60 * 9;
    }

    /** Its own theme (the last part of the entity id) when the leven slice rendered it, else this related one. */
    protected String standInThema() {
        return "algemeen";
    }

    @Nullable
    @Override
    public Identifier muziek() {
        String t = GeluidPlan.BAAS_THEMAS.contains(baasId()) ? baasId() : GeluidPlan.BAAS_THEMAS.contains(standInThema()) ? standInThema() : "algemeen";
        return Guhs.id(GeluidPlan.baasId(t));
    }

    @Override
    protected LootTabel.Resultaat kistInhoud(ServerPlayer p, boolean eersteKill) {
        return Z10BazenLoot.kist(baasId(), p, mobLevel(), eersteKill, getRandom());
    }

    public void praat(String k, Object... args) {
        spreek(key(k), args);
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    // ---- the mechanic objects --------------------------------------------------------------------------------------------------------

    @Nullable
    protected Z3Doel zetDoel(ServerLevel sl, EntityType<? extends Z3Doel> type, int nummer, double hp, Vec3 v) {
        Z3Doel d = type.create(sl, EntitySpawnReason.MOB_SUMMONED);
        if (d == null) {
            return null;
        }
        d.koppel(this, nummer, Math.max(1, hp), v);
        d.zetRaakbaar(hp > 0);
        sl.addFreshEntity(d);
        doelen.add(d);
        return d;
    }

    protected void doelWeg(Z3Doel d) {
        doelen.remove(d);
        d.discard();
    }

    public List<Z3Doel> doelen(EntityType<?> type) {
        doelen.removeIf(Entity::isRemoved);
        List<Z3Doel> l = new ArrayList<>();
        for (Z3Doel d : doelen) {
            if (d.getType() == type) {
                l.add(d);
            }
        }
        return l;
    }

    protected void ruim(EntityType<?> type) {
        for (Z3Doel d : doelen(type)) {
            doelWeg(d);
        }
    }

    protected void ruimAlles() {
        for (Z3Doel d : new ArrayList<>(doelen)) {
            d.discard();
        }
        doelen.clear();
    }

    @Override
    public void remove(RemovalReason reason) {
        ruimAlles();
        super.remove(reason);
    }

    /** A mechanic starts: a stun from the one before does not hold it up. */
    protected void ontwaak() {
        nl.juiced.guhs.feature.vadsrijk.kern.Statussen.wis(this, nl.juiced.guhs.feature.vadsrijk.kern.Status.VERDOOFD);
    }

    // ---- places relative to the boss ---------------------------------------------------------------------------------------------------

    public Vec3 voor() {
        double a = Math.toRadians(yBodyRot);
        return new Vec3(-Math.sin(a), 0, Math.cos(a));
    }

    public Vec3 links() {
        double a = Math.toRadians(yBodyRot);
        return new Vec3(Math.cos(a), 0, Math.sin(a));
    }

    public Vec3 plek(double links, double op, double voor) {
        return position().add(links().scale(links)).add(0, op, 0).add(voor().scale(voor));
    }

    protected void kijkNaar(Vec3 v) {
        float yaw = (float) Math.toDegrees(Math.atan2(-(v.x - getX()), v.z - getZ()));
        setYRot(yaw);
        setYBodyRot(yaw);
        setYHeadRot(yaw);
    }

    public static double vlak(Player p, Vec3 v) {
        double dx = p.getX() - v.x, dz = p.getZ() - v.z;
        return Math.sqrt(dx * dx + dz * dz);
    }

    // ---- defeat -------------------------------------------------------------------------------------------------------------------------

    protected Set<ServerPlayer> deelnemers(ServerLevel sl) {
        Set<ServerPlayer> wie = new LinkedHashSet<>();
        for (ServerPlayer p : sl.players()) {
            if (bijdragen().spelers().contains(p.getUUID()) && p.distanceTo(this) <= 96 || zDoetMee(p) && testFilter.test(p)) {
                wie.add(p);
            }
        }
        return wie;
    }

    @Override
    public void verslagen(@Nullable LivingEntity laatste) {
        boolean was = geplofd();
        super.verslagen(laatste);
        if (!was && geplofd() && level() instanceof ServerLevel sl) {
            Set<ServerPlayer> wie = deelnemers(sl);
            ruimAlles();
            for (ServerPlayer p : wie) {
                if (melding() != null) {
                    NpcApi.meld(p, Z10Ids.MELD, melding());
                }
                opgevrolijkt(p);
            }
            opgevrolijktAlle(sl, wie);
        }
    }

    protected void opgevrolijkt(ServerPlayer p) {
    }

    protected void opgevrolijktAlle(ServerLevel sl, Set<ServerPlayer> wie) {
    }

    @Override
    protected void opPlof() {
        if (level() instanceof ServerLevel sl) {
            Z7Vfx.feest(sl, position().add(0, getBbHeight() / 2, 0), Math.max(1.5, Math.min(4, getBbWidth())));
            sl.playSound(null, blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.NEUTRAL, 1f, 1.4f);
        }
    }
}
