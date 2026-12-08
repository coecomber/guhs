package nl.juiced.guhs.feature.vadsrijk.zone11.wezens.bazen;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import javax.annotation.Nullable;

import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.object.PlayState;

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
import nl.juiced.guhs.feature.vadsrijk.zone11.Z11Ids;

/**
 * The base of a zone-11 field boss (De Uitgeholde Kudde, De Grote Pomp, De Stempelkolos, De Vingerwacht; SPELEN11 2): zone 3's fight engine
 * ({@link Z3Baas}) with texts under {@code vadsrijk.zone11bazen.<k>} and a tip on the first fight; zone 11 for the balance; never saved;
 * beaten = filled (the Uitgeholde ones) or stopped (the machines), with the story meld {@code zone11:<x>_vol} exactly once for everyone who
 * took part. The arenas: {@link Z11BazenPlekken} (by place id).
 */
public abstract class Z11Baas extends Z3Baas {
    public static final int ROZE_K = 0xFF7AC8, GRIJS = 0x9A98A2, INKT = 0x2A2A40;
    protected final List<Z3Doel> doelen = new ArrayList<>();

    protected Z11Baas(EntityType<? extends Monster> type, Level level) {
        super(type, level);
    }

    public static String key(String k) {
        return "vadsrijk.zone11bazen." + k;
    }

    /** The story meld ({@code zone11:<value>}). */
    protected abstract String melding();

    @Override
    public String titelKey() {
        return key("baas." + baasId());
    }

    @Override
    public int baasZone() {
        return Z11Ids.ZONE;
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
        return (int) Math.max(1, Math.round(Levels.beloningXp(l) * 0.35));
    }

    @Override
    protected int enrageTicks() {
        return 20 * 60 * 9;
    }

    @Nullable
    @Override
    public Identifier muziek() {
        String t = GeluidPlan.BAAS_THEMAS.contains(baasId()) ? baasId() : "algemeen";
        return Guhs.id(GeluidPlan.baasId(t));
    }

    @Override
    protected LootTabel.Resultaat kistInhoud(ServerPlayer p, boolean eersteKill) {
        return Z11BazenLoot.kist(baasId(), p, mobLevel(), eersteKill, getRandom());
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

    protected void ontwaak() {
        nl.juiced.guhs.feature.vadsrijk.kern.Statussen.wis(this, nl.juiced.guhs.feature.vadsrijk.kern.Status.VERDOOFD);
    }

    // ---- places relative to the boss ---------------------------------------------------------------------------------------------------

    public Vec3 voor() {
        double a = Math.toRadians(yBodyRot);
        return new Vec3(-Math.sin(a), 0, Math.cos(a));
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
                NpcApi.meld(p, Z11Ids.MELD, melding());
            }
            opgevrolijktAlle(sl, wie);
        }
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

    /** The loop for this moment (a held pose of the boss, or null = walk / idle; after the plof: {@code blij}). */
    @Nullable
    protected String houdingLoop() {
        return null;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<Z11Baas>("beweeg", 5, state -> {
            Z11Baas b = state.animatable();
            String h = b.geplofd() ? "blij" : b.houdingLoop();
            return state.setAndContinue(RawAnimation.begin().thenLoop(h != null ? h : state.isMoving() ? "walk" : "idle"));
        }));
        AnimationController<Z11Baas> actie = new AnimationController<>("actie", 2, state -> PlayState.STOP);
        for (String a : actieAnimaties()) {
            actie.triggerableAnim(a, RawAnimation.begin().thenPlay(a));
        }
        controllers.add(actie);
        nl.juiced.guhs.feature.vadsrijk.vfx.BaasAnims.controllers(controllers);
    }
}
