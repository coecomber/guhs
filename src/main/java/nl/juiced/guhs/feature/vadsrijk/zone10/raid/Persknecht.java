package nl.juiced.guhs.feature.vadsrijk.zone10.raid;

import java.util.List;
import java.util.Set;

import javax.annotation.Nullable;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Zone 10 raid: a Persknecht of De Grote Pers (SPELEN10 1.2: one model, four kinds): 0 the Persknecht (pokes with his small press mitten),
 * 1 the Stoker (a ring of hot air round himself), 2 the Stempelaar (an AFGEKEURD stamp on the floor under you, 1.3 s warning), 3 the
 * Boorknecht (a short drill line). No xp, no loot; flees in smoke when cheered up, or after 90 s by himself.
 */
public class Persknecht extends Z10RaidBaas {
    public static final int SOORTEN = 4;
    private static final EntityDataAccessor<Integer> SOORT = SynchedEntityData.defineId(Persknecht.class, EntityDataSerializers.INT);
    int halte = 1;

    public Persknecht(EntityType<? extends Monster> type, Level level) {
        super(type, level);
    }

    @Nullable
    static Persknecht zet(ServerLevel sl, Vec3 v, int halte, int testN, int soort) {
        if (!(Z10RaidRegistry.KNECHT.get().create(sl, EntitySpawnReason.MOB_SUMMONED) instanceof Persknecht k)) {
            return null;
        }
        k.halte = halte;
        k.testN = testN;
        k.entityData.set(SOORT, Math.floorMod(soort, SOORTEN));
        k.stelIn(LEVEL, k.standaardElement(), false, Set.of());
        k.schaal(0);
        k.snapTo(v.x, v.y, v.z, sl.getRandom().nextFloat() * 360, 0);
        k.zetThuis(testN > 0 ? v : Vec3.atBottomCenterOf(Z10RaidPlekken.midden(halte)));
        sl.addFreshEntity(k);
        sl.sendParticles(ParticleTypes.POOF, v.x, v.y + 1, v.z, 8, 0.3, 0.4, 0.3, 0.02);
        Z10Raid.knechtErbij(k);
        return k;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(SOORT, 0);
    }

    public int soort() {
        return entityData.get(SOORT);
    }

    @Override
    public String baasId() {
        return "persknecht";
    }

    @Override
    public String titelKey() {
        return "vadsrijk.zone10raid.persknecht." + soort();
    }

    @Override
    public int halte() {
        return halte;
    }

    @Override
    public boolean echteBaas() {
        return false;
    }

    @Override
    public int baasZone() {
        return 0;   // (a helper: not the x5 of the zone-4+ bosses)
    }

    @Override
    protected double basisHp() {
        return 4800;
    }

    @Override
    protected double basisKlap() {
        return 105;
    }

    @Override
    protected double hpFactor(int n) {
        return 0.7 + 0.1 * n;
    }

    @Override
    protected double[] fases() {
        return new double[] {};
    }

    @Override
    protected String[] actieAnimaties() {
        return new String[] {"prik", "stempel"};
    }

    @Override
    protected void kiesAanval(ServerLevel sl, List<ServerPlayer> l) {
        if (l.isEmpty()) {
            rustT = 40;
            return;
        }
        ServerPlayer d = l.get(getRandom().nextInt(l.size()));
        switch (soort()) {
            case 1 -> {
                anim("stempel");
                Vec3 m = position();
                inslag(m, 3.2, tg(30), 0.12, "stoker", null, ParticleTypes.FLAME);
                rustT = 120;
            }
            case 2 -> {
                anim("stempel");
                inslag(voetVan(d), 1.8, tg(26), 0.14, "afgekeurd", null, ParticleTypes.CRIT);
                rustT = 100;
            }
            case 3 -> {
                Vec3 r = d.position().subtract(position()).multiply(1, 0, 1);
                r = r.lengthSqr() < 0.01 ? new Vec3(1, 0, 0) : r.normalize();
                rol(position(), position().add(r.scale(9)), 1.6, tg(28), 6, 0.12, "boor", ParticleTypes.SMOKE, null);
                rustT = 110;
            }
            default -> rustT = 60;
        }
    }

    @Override
    protected void bijt(ServerLevel sl, ServerPlayer d) {
        anim("prik");
        zRaak(d, 1.0, "knecht_prik");
    }

    @Override
    protected void vecht(ServerLevel sl, List<ServerPlayer> l) {
        if (tickCount > 20 * 90) {
            rook(sl, position(), getBbWidth());
            discard();
        }
    }

    @Override
    protected boolean vechtZonderStrijders() {
        return true;
    }

    @Override
    public void intro(ServerPlayer p, boolean eersteKeer) {
    }

    @Override
    public void verslagen(@Nullable LivingEntity laatste) {
        boolean was = geplofd();
        super.verslagen(laatste);
        if (!was && geplofd() && getRandom().nextInt(3) == 0) {
            spreek("vadsrijk.zone10raid.persknecht.zeg." + getRandom().nextInt(4));
        }
    }
}
