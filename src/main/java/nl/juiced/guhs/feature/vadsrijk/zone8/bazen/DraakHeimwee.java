package nl.juiced.guhs.feature.vadsrijk.zone8.bazen;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import javax.annotation.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.kern.Element;
import nl.juiced.guhs.feature.vadsrijk.kern.Status;
import nl.juiced.guhs.feature.vadsrijk.kern.Statussen;
import nl.juiced.guhs.feature.vadsrijk.zone3.bazen.Z3Doel;
import nl.juiced.guhs.feature.vadsrijk.zone6.wezens.Z6Vfx;
import nl.juiced.guhs.feature.vadsrijk.zone7.wezens.Z7Vfx;

/**
 * De draak met heimwee (field boss, lv 77): Gloei, the chubby young green dragon who walked away from Tante Schubje's guest house
 * and fetched five sheep to count, because he is lonely. Cheering him up = bringing the five sheep back.
 * <ul>
 *   <li><b>Schaapjes tellen</b> (at 75, 50 and 25 %: 1, 2 and 2 sheep): he lets go of them and counts with his eyes shut
 *       (untouchable). Right-click a sheep: it follows you (one each); bring it to the pink circle at the edge (the gate home). All
 *       back = he sobs with relief: 5 s stunned, 7 s +40 %. A sheep nobody fetches walks home by itself after a minute.</li>
 *   <li><b>Dikke tranen</b>: red circles under everybody (15 %, sticky).</li>
 *   <li><b>Warme zucht</b>: a red cone (22 %); <b>Staartzwiep</b>: a purple ring round him (18 %): hug him or step away.</li>
 *   <li><b>Groepsknuffel</b> (from 50 %): a yellow circle on somebody: be in it together (solo: just stand still in it).</li>
 *   <li><b>Heimweelied</b> (from 25 %): three rings go outwards one after another: step into the one that has just been.</li>
 * </ul>
 * Cheered up: happy face, and from then on a sheep sleeps over in room three every night ({@link NachtSchaap}, per player).
 */
public class DraakHeimwee extends Z8Baas {
    private static final EntityDataAccessor<Boolean> TELT = SynchedEntityData.defineId(DraakHeimwee.class, EntityDataSerializers.BOOLEAN);
    public static final int SCHAPEN = 5, VANZELF = 1200;
    /** How many sheep per counting (together {@link #SCHAPEN}). */
    private static final int[] PER_KEER = {1, 2, 2};
    /** Sheep -> who leads it. */
    private final Map<UUID, UUID> volgt = new HashMap<>();
    private int telT, blij, traanCd = 80, zuchtCd = 120, staartCd = 160, knuffelCd = 120, liedCd = 100;
    /** Gametests. */
    public int terug, getallen, knuffels, liederen;

    public DraakHeimwee(EntityType<? extends Monster> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(TELT, false);
    }

    /** Counting sheep: his arms are empty and his eyes are shut. */
    public boolean telt() {
        return entityData.get(TELT);
    }

    @Override
    public String baasId() {
        return "draak";
    }

    @Override
    protected String melding() {
        return "draak";
    }

    @Override
    protected String standInThema() {
        return "spiegelzucht";
    }

    @Override
    protected String[] actieAnimaties() {
        return new String[] {"aanval", "snik", "zucht", "staart", "knuffel", "lied"};
    }

    @Override
    protected double hp(int level) {
        return 13000 + 410 * level;
    }

    @Override
    protected double klap(int level) {
        return 25 + 2.7 * level;
    }

    @Override
    public Element standaardElement() {
        return Element.VUUR;
    }

    @Override
    protected double[] fases() {
        return new double[] {0.75, 0.5, 0.25};
    }

    @Override
    protected double jaagSnelheid() {
        return 0.6;
    }

    @Override
    protected boolean bezig() {
        return telt();
    }

    @Override
    protected boolean immuun() {
        return telt() || super.immuun();
    }

    @Override
    protected double schadeFactor(@Nullable LivingEntity bron) {
        return blij > 0 ? 1.4 : 1;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    // ---- the sheep ------------------------------------------------------------------------------------------------------------------

    /** The way home: the pink circle at the edge of the meadow (towards the guest house). */
    public Vec3 hek(ServerLevel sl) {
        Vec3 m = zMidden();
        Vec3 d = Vec3.atBottomCenterOf(Z8BazenPlekken.KAMER3).subtract(m).multiply(1, 0, 1);
        if (arena() == null || d.lengthSqr() < 1 || d.lengthSqr() > 400 * 400) {
            d = new Vec3(1, 0, 0);
        }
        Vec3 v = m.add(d.normalize().scale(Math.max(6, zStraal() - 4)));
        return RoestigeReus.opVloer(sl, v);
    }

    @Override
    protected void opFase(int fase) {
        kaart(key("draak.fase" + fase), PAARS);
        if (level() instanceof ServerLevel sl) {
            tel(sl, fase - 2);
        }
    }

    /** He lets go of some sheep and counts (dev/tests too): keer 0..2. */
    public void tel(ServerLevel sl, int keer) {
        ruim(Z8BazenRegistry.SCHAAP.get());
        volgt.clear();
        getallen++;
        ontwaak();
        telT = 0;
        entityData.set(TELT, true);
        getNavigation().stop();
        int n = PER_KEER[Math.max(0, Math.min(2, keer))];
        Vec3 weg = zMidden().subtract(hek(sl)).multiply(1, 0, 1);
        double start = Math.atan2(weg.z, weg.x);
        for (int i = 0; i < n; i++) {
            double h = start + (n == 1 ? 0 : i == 0 ? -0.7 : 0.7) + (getRandom().nextDouble() - 0.5) * 0.6;
            Vec3 v = RoestigeReus.opVloer(sl, voetVan(ring(zMidden(), Math.max(5, zStraal() - 5), h)));
            zetDoel(sl, Z8BazenRegistry.SCHAAP.get(), i, 0, v);
        }
        praat("draak.tel." + Math.max(1, Math.min(3, keer + 1)));
        zegAlle(key("draak.schapen"), ChatFormatting.LIGHT_PURPLE, n);
        sl.playSound(null, blockPosition(), SoundEvents.SHEEP_AMBIENT, SoundSource.HOSTILE, 2f, 0.9f);
    }

    @Override
    public void doelGebruikt(Z3Doel d, ServerPlayer p) {
        if (d.getType() != Z8BazenRegistry.SCHAAP.get() || volgt.containsKey(d.getUUID())) {
            return;
        }
        if (volgt.containsValue(p.getUUID())) {
            p.sendOverlayMessage(Component.translatable(key("draak.al_een")).withStyle(ChatFormatting.GRAY));
            return;
        }
        volgt.put(d.getUUID(), p.getUUID());
        p.sendOverlayMessage(Component.translatable(key("draak.volgt")).withStyle(ChatFormatting.GOLD));
        level().playSound(null, d.blockPosition(), SoundEvents.SHEEP_AMBIENT, SoundSource.PLAYERS, 1f, 1.4f);
    }

    private void schapenTick(ServerLevel sl) {
        Vec3 hek = hek(sl);
        telT++;
        if (telT % 40 == 1) {
            Z6Vfx.veilig(sl, hek, 3.5, 42);
            Z6Vfx.zuil(sl, hek, 7, ROZE, 42);
        }
        for (Z3Doel d : doelen(Z8BazenRegistry.SCHAAP.get())) {
            UUID wie = volgt.get(d.getUUID());
            ServerPlayer p = wie != null && sl.getEntity(wie) instanceof ServerPlayer s && s.isAlive() && zDoetMee(s) ? s : null;
            if (wie != null && p == null) {
                volgt.remove(d.getUUID());
            }
            Vec3 naar = p != null ? p.position() : telT > VANZELF ? hek : null;
            if (naar == null) {
                if (telT % 50 == d.nummer * 10) {
                    sl.sendParticles(ParticleTypes.NOTE, d.getX(), d.getY() + 1.3, d.getZ(), 1, 0, 0, 0, 1);
                }
                continue;
            }
            Vec3 nu = d.position(), weg = naar.subtract(nu).multiply(1, 0, 1);
            double afstand = weg.length();
            if (afstand > (p != null ? 1.8 : 0.3)) {
                Vec3 stap = weg.normalize().scale(Math.min(p != null ? 0.3 : 0.16, afstand));
                Vec3 v = RoestigeReus.opVloer(sl, new Vec3(nu.x + stap.x, nu.y, nu.z + stap.z));
                Vec3 n = new Vec3(v.x, nu.y + Math.max(-0.5, Math.min(0.5, v.y - nu.y)), v.z);
                d.zetPlek(n);
                d.setPos(n.x, n.y, n.z);
                d.kijk((float) Math.toDegrees(Math.atan2(-stap.x, stap.z)));
            }
            if (d.position().subtract(hek).multiply(1, 0, 1).length() <= 3.5) {
                schaapThuis(sl, d);
            }
        }
        if (doelen(Z8BazenRegistry.SCHAAP.get()).isEmpty()) {
            allesTerug(sl);
        }
    }

    /** One sheep is back (dev/tests too). */
    public void schaapThuis(ServerLevel sl, Z3Doel d) {
        Vec3 v = d.position();
        volgt.remove(d.getUUID());
        doelWeg(d);
        terug++;
        sl.sendParticles(ParticleTypes.HEART, v.x, v.y + 1, v.z, 8, 0.4, 0.4, 0.4, 0);
        sl.playSound(null, BlockPos.containing(v), SoundEvents.SHEEP_AMBIENT, SoundSource.PLAYERS, 1.4f, 1.6f);
        zegAlle(key("draak.thuis"), ChatFormatting.LIGHT_PURPLE, terug, SCHAPEN);
    }

    private void allesTerug(ServerLevel sl) {
        entityData.set(TELT, false);
        blij = 140;
        Statussen.geef(this, Status.VERDOOFD, 100, 1, null);
        speel("snik");
        praat("draak.terug." + (1 + getRandom().nextInt(2)));
        sl.sendParticles(ParticleTypes.HEART, getX(), getY() + getBbHeight(), getZ(), 12, 1, 0.5, 1, 0);
    }

    // ---- the moves --------------------------------------------------------------------------------------------------------------------

    /** Warme zucht: a cone (dev/tests too). */
    public void zucht(ServerLevel sl, @Nullable ServerPlayer op) {
        ServerPlayer d = op != null ? op : zDoel();
        if (d == null) {
            return;
        }
        kijkNaar(d.position());
        Vec3 c = position();
        Vec3 dir = voor();
        Z7Vfx.kegel(sl, c, dir, 11, 70, tg(28), ROOD);
        speel("zucht");
        Z6Vfx.cast(this, "draak_zucht", tg(28));
        later(tg(28), () -> {
            for (int i = 1; i <= 10; i++) {
                Vec3 q = c.add(dir.scale(i)).add(0, 1.2, 0);
                sl.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, q.x, q.y, q.z, 5, 0.12 * i, 0.3, 0.12 * i, 0.01);
                sl.sendParticles(ParticleTypes.SMALL_FLAME, q.x, q.y, q.z, 8, 0.14 * i, 0.3, 0.14 * i, 0.01);
            }
            sl.playSound(null, blockPosition(), SoundEvents.ENDER_DRAGON_FLAP, SoundSource.HOSTILE, 2f, 0.6f);
            for (ServerPlayer p : strijders()) {
                Vec3 v = p.position().subtract(c).multiply(1, 0, 1);
                if (v.lengthSqr() <= 121 && (v.lengthSqr() < 3 || v.normalize().dot(dir) > Math.cos(Math.toRadians(35))) && Math.abs(p.getY() - c.y) < 4) {
                    mech(p, 0.22, "draak_zucht");
                    duw(p, c, 0.8);
                }
            }
        });
    }

    /** Staartzwiep: a ring round him (dev/tests too). */
    public void staart(ServerLevel sl) {
        Vec3 c = position();
        Z7Vfx.donut(sl, c, 2.6, 7.5, tg(26), PAARS);
        speel("staart");
        later(tg(26), () -> {
            Z7Vfx.golf(sl, c, 7.5, 0x70C090);
            for (ServerPlayer p : strijders()) {
                double q = vlak(p, c);
                if (q >= 2.6 && q <= 7.5 && Math.abs(p.getY() - c.y) < 4) {
                    mech(p, 0.18, "draak_staart");
                    duw(p, c, 1.0);
                }
            }
        });
    }

    /** Groepsknuffel: a stack circle (dev/tests too). */
    public void knuffel(ServerLevel sl, @Nullable ServerPlayer op) {
        ServerPlayer d = op != null ? op : zDoel();
        if (d == null) {
            return;
        }
        knuffels++;
        speel("knuffel");
        praat("draak.knuffel");
        stapel(voetVan(d), 3.5, 56, 0.4, 0.3, 2, "draak_knuffel", ok -> {
            if (ok) {
                blij = Math.max(blij, 60);
                sl.sendParticles(ParticleTypes.HEART, getX(), getY() + getBbHeight(), getZ(), 8, 1, 0.5, 1, 0);
            }
        });
    }

    /** Heimweelied: three rings from the inside out (dev/tests too). */
    public void lied(ServerLevel sl) {
        liederen++;
        Vec3 c = position();
        speel("lied");
        praat("draak.lied");
        double[][] r = {{0, 5}, {5, 10}, {10, 15}};
        for (int i = 0; i < 3; i++) {
            int w = tg(30 + 22 * i);
            double b = r[i][0], u = r[i][1];
            if (i == 0) {
                Z7Vfx.cirkel(sl, c, u, w, ROOD);
            } else {
                Z7Vfx.donut(sl, c, b, u, w, ROOD);
            }
            float toon = 0.7f + 0.2f * i;
            later(w, () -> {
                Z7Vfx.golf(sl, c, u, 0x70C090);
                sl.playSound(null, blockPosition(), SoundEvents.NOTE_BLOCK_FLUTE.value(), SoundSource.HOSTILE, 3f, toon);
                for (ServerPlayer p : strijders()) {
                    double q = vlak(p, c);
                    if (q >= b && q < u && Math.abs(p.getY() - c.y) < 4) {
                        mech(p, 0.18, "draak_lied");
                    }
                }
            });
        }
    }

    private void tranen(List<ServerPlayer> l) {
        speel("snik");
        for (ServerPlayer p : l) {
            inslag(voetVan(p), 2.6, 28, 0.15, "draak_traan", Status.PLAKKERIG, ParticleTypes.SPLASH);
        }
    }

    @Override
    protected void kiesAanval(ServerLevel sl, List<ServerPlayer> l) {
        if (l.isEmpty()) {
            return;
        }
        if (fase() >= 4 && liedCd <= 0) {
            lied(sl);
            liedCd = 340;
            rustT = tg(74) + 20;
            laatsteAanval = "lied";
        } else if (fase() >= 3 && knuffelCd <= 0) {
            knuffel(sl, null);
            knuffelCd = 360;
            rustT = tg(56) + 10;
            laatsteAanval = "knuffel";
        } else if (zuchtCd <= 0) {
            zucht(sl, null);
            zuchtCd = 200;
            rustT = tg(28) + 20;
            laatsteAanval = "zucht";
        } else if (staartCd <= 0) {
            staart(sl);
            staartCd = 240;
            rustT = tg(26) + 20;
            laatsteAanval = "staart";
        } else if (traanCd <= 0) {
            tranen(l);
            traanCd = 170;
            rustT = 30;
            laatsteAanval = "tranen";
        } else {
            rustT = 10;
        }
    }

    @Override
    protected void bijt(ServerLevel sl, ServerPlayer d) {
        speel("aanval");
        zRaak(d, 0.9, "draak_poot");
    }

    @Override
    protected void vecht(ServerLevel sl, List<ServerPlayer> l) {
        traanCd--;
        zuchtCd--;
        staartCd--;
        knuffelCd--;
        liedCd--;
        if (telt()) {
            schapenTick(sl);
            if (telt() && telT % 70 == 60 && !l.isEmpty()) {
                for (ServerPlayer p : l) {   // (his tears go on while he counts)
                    inslag(voetVan(p), 2.4, 28, 0.12, "draak_traan", null, ParticleTypes.SPLASH);
                }
            }
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel sl)) {
            return;
        }
        if (tickCount == 2 && arena() != null) {
            BlockPos g = Z8BazenPlekken.opDeGrond(sl, arena().centrum());
            setPos(g.getX() + 0.5, g.getY(), g.getZ() + 0.5);
            zetThuis(Vec3.atBottomCenterOf(g));
        }
        if (blij > 0) {
            blij--;
        }
        if (geplofd()) {
            setDeltaMovement(0, Math.min(0, getDeltaMovement().y), 0);
        }
    }

    @Override
    protected int plofDuur() {
        return 240;
    }

    @Override
    protected void opPlof() {
        entityData.set(TELT, false);
        super.opPlof();
        praat("draak.blij.1");
        if (level() instanceof ServerLevel sl) {
            nl.juiced.guhs.feature.vadsrijk.bazen.BazenRegistry.later(sl.getServer(), 70, () -> {
                if (!isRemoved()) {
                    praat("draak.blij.2");
                }
            });
        }
    }

    @Override
    protected void opgevrolijkt(ServerPlayer p) {
        NachtSchaap.onthoud(p);
    }

    @Override
    protected void opgevrolijktAlle(ServerLevel sl, Set<ServerPlayer> wie) {
        zegAlle(key("draak.klaar"), ChatFormatting.LIGHT_PURPLE);
    }
}
