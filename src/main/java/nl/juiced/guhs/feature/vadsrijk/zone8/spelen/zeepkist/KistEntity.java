package nl.juiced.guhs.feature.vadsrijk.zone8.spelen.zeepkist;

import java.util.UUID;

import javax.annotation.Nullable;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.level.Level;
import nl.juiced.guhs.feature.baltoslee.BaltoSleeFeature;
import nl.juiced.guhs.feature.vadsrijk.economie.RijdierSoort;
import nl.juiced.guhs.feature.vadsrijk.zone8.rijdieren.lijn.Baan;
import nl.juiced.guhs.feature.vadsrijk.zone8.rijdieren.lijn.LijnEntity;

/**
 * Zone 8, the race: a soapbox on the rail (vr_z8_kist), with the look of its rider's Zeepkist; a bot's or a ghost's is moved by the
 * server. The ride itself is {@link ZeepkistRijden} (the rider's game and the server run the same sums).
 */
public class KistEntity extends LijnEntity {
    /** Slippery spots of this race: int triples s x 16, lat x 16, entity id. */
    private static final EntityDataAccessor<CompoundTag> DATA_GLAD = SynchedEntityData.defineId(KistEntity.class, BaltoSleeFeature.COMPOUND_TAG);
    private static final EntityDataAccessor<Boolean> DATA_GEEST = SynchedEntityData.defineId(KistEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_BEL = SynchedEntityData.defineId(KistEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> DATA_RACE = SynchedEntityData.defineId(KistEntity.class, EntityDataSerializers.INT);

    /** Both sides: chickens up to here have run off for this soapbox. */
    public double vrij = -1;
    /** Server: a ghost is only seen by this player. */
    @Nullable
    public UUID geestVan;
    @Nullable
    private CompoundTag gladTag;
    private double[] glad = new double[0];

    public KistEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
    }

    @Override
    public RijdierSoort soort() {
        return RijdierSoort.ZEEPKIST;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(DATA_GLAD, new CompoundTag());
        b.define(DATA_GEEST, false);
        b.define(DATA_BEL, false);
        b.define(DATA_RACE, 0);
    }

    public void zetGlad(CompoundTag t) {
        entityData.set(DATA_GLAD, t);
    }

    public void zetGeest(UUID van) {
        geestVan = van;
        entityData.set(DATA_GEEST, true);
    }

    public boolean geest() {
        return entityData.get(DATA_GEEST);
    }

    public boolean bel() {
        return entityData.get(DATA_BEL);
    }

    public void zetBel(boolean b) {
        entityData.set(DATA_BEL, b);
    }

    public int race() {
        return entityData.get(DATA_RACE);
    }

    public void zetRace(int r) {
        entityData.set(DATA_RACE, r);
    }

    /** The slippery spots {s, lat, entity id} triples. */
    public double[] glad() {
        CompoundTag t = entityData.get(DATA_GLAD);
        if (t != gladTag) {
            gladTag = t;
            int[] d = t.getIntArray("g").orElse(new int[0]);
            glad = new double[d.length];
            for (int i = 0; i + 2 < d.length; i += 3) {
                glad[i] = d[i] / 16.0;
                glad[i + 1] = d[i + 1] / 16.0;
                glad[i + 2] = d[i + 2];
            }
        }
        return glad;
    }

    /** The horn (both sides): the chickens ahead run off; with one there, a push of applause. */
    public boolean toeter() {
        double tot = st.s + ZeepkistRijden.TOETER;
        boolean kip = false;
        for (Zeepkistbaan.Ding d : Zeepkistbaan.nu().dingen) {
            kip |= d.soort() == Zeepkistbaan.Soort.KIP && d.s() > Math.max(st.s, vrij) && d.s() < tot;
        }
        vrij = Math.max(vrij, tot);
        if (kip) {
            st.v = Math.min(ZeepkistRijden.MAX, st.v + ZeepkistRijden.APPLAUS_V);
        }
        return kip;
    }

    @Override
    protected void stap(Baan b, Stand st, Invoer in) {
        if (!geest()) {
            for (KistEntity k : level().getEntitiesOfClass(KistEntity.class, getBoundingBox().inflate(2.5), k -> k != this && !k.geest() && k.race() == race())) {
                st.lat += ZeepkistRijden.duw(st.s, st.lat, k.st.s, k.st.lat);
            }
        }
        ZeepkistRijden.stap(Zeepkistbaan.nu(), st, in, glad(), getId(), vrij);
    }

    @Override
    public double maxV() {
        return ZeepkistRijden.MAX / 0.75 * 0.8;   // (the inside of a bend is shorter along the middle line)
    }

    @Override
    public double halveBreedte() {
        return Zeepkistbaan.nu().half();
    }

    @Override
    public boolean broadcastToPlayer(ServerPlayer p) {
        return super.broadcastToPlayer(p) && (geestVan == null || geestVan.equals(p.getUUID()));
    }

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        return !geest() && super.canAddPassenger(passenger);
    }
}
