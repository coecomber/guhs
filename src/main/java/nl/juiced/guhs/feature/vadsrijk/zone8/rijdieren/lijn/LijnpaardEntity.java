package nl.juiced.guhs.feature.vadsrijk.zone8.rijdieren.lijn;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.level.Level;
import nl.juiced.guhs.feature.vadsrijk.economie.RijdierSoort;

/** The Lijnrijder's horse (vr_z8_lijnpaard): gallops along the line at its speed; A/D steer, S slows to 60 %, space hops. */
public class LijnpaardEntity extends LijnEntity {
    /** S: this part of the speed. */
    public static final double REM = 0.6;
    private static final EntityDataAccessor<Float> DATA_SNEL = SynchedEntityData.defineId(LijnpaardEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_BREED = SynchedEntityData.defineId(LijnpaardEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_FACTOR = SynchedEntityData.defineId(LijnpaardEntity.class, EntityDataSerializers.FLOAT);

    public LijnpaardEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
    }

    @Override
    public RijdierSoort soort() {
        return RijdierSoort.RIDDERPAARD;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(DATA_SNEL, 0.5f);
        b.define(DATA_BREED, 3f);
        b.define(DATA_FACTOR, 1f);
    }

    void zet(double snelheid, double breedte) {
        entityData.set(DATA_SNEL, (float) snelheid);
        entityData.set(DATA_BREED, (float) breedte);
    }

    void factor(double f) {
        entityData.set(DATA_FACTOR, (float) f);
    }

    @Override
    public double maxV() {
        return Math.max(0.1, entityData.get(DATA_SNEL) * Math.max(1, entityData.get(DATA_FACTOR)) * 1.05);
    }

    @Override
    public double halveBreedte() {
        return entityData.get(DATA_BREED);
    }

    @Override
    protected void stap(Baan b, Stand st, Invoer in) {
        galop(b, st, in, entityData.get(DATA_SNEL) * entityData.get(DATA_FACTOR), entityData.get(DATA_BREED));
    }

    /** The pure ride (tests). */
    public static void galop(Baan b, Stand st, Invoer in, double snelheid, double breedte) {
        double doel = snelheid * (in.vooruit() < -0.1 ? REM : 1);
        st.v += Mth.clamp(doel - st.v, -0.035, 0.022);
        st.s = Math.min(b.lengte, st.s + st.v);
        st.latV += (Mth.clamp(in.stuur(), -1, 1) * 0.17 - st.latV) * 0.3;
        st.lat = Mth.clamp(st.lat + st.latV, -breedte, breedte);
        hup(st, in.spring(), 0.32);
    }

    /** The hop, shared with the soapbox: space on the ground = up; gravity 0.045. Returns true on the tick it lands. */
    public static boolean hup(Stand st, boolean spring, double kracht) {
        if (st.wacht > 0) {
            st.wacht--;
        }
        boolean lucht = st.hup > 0 || st.hupV > 0;
        if (!lucht && spring && st.wacht <= 0) {
            st.hupV = kracht;
            st.wacht = 18;
            lucht = true;
        }
        if (!lucht) {
            return false;
        }
        st.hup += st.hupV;
        st.hupV -= 0.045;
        if (st.hup <= 0) {
            st.hup = 0;
            st.hupV = 0;
            return true;
        }
        return false;
    }
}
