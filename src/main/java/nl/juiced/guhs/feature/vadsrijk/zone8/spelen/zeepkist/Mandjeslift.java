package nl.juiced.guhs.feature.vadsrijk.zone8.spelen.zeepkist;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.InterpolationHandler;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.kern.Vadsrijk;
import nl.juiced.guhs.feature.vadsrijk.zone8.rijdieren.Z8RijdierenRegistry;
import nl.juiced.guhs.feature.vadsrijk.zone8.wereld.Z8WereldPlekken;
import nl.juiced.guhs.storage.Nbt;

/**
 * Zone 8: the Deer's basket lift in the soapbox tower (SPELEN 5 "terug omhoog"): stand in the shaft for a moment and a basket takes you up
 * (a pure function of time, like the tram; everyone his own basket, so nobody waits). Falling into the shaft: you float down. Spots:
 * {@code z8_zeepkist_lift_in} (in front of the shaft, 3 south of its middle) and {@code z8_zeepkist_lift_uit}; without them there is no lift.
 */
public final class Mandjeslift {
    public static final double SNEL = 0.28;
    /** Standing in the shaft this long calls the basket (ticks). */
    public static final int WACHT = 14;
    private static final Map<UUID, Integer> STAAT = new HashMap<>();

    private Mandjeslift() {
    }

    /** One basket with its rider (vr_z8_mandje). */
    public static class Mandje extends Display.BlockDisplay {
        private static final EntityDataAccessor<Float> DATA_Y = SynchedEntityData.defineId(Mandje.class, EntityDataSerializers.FLOAT);
        private static final EntityDataAccessor<Float> DATA_HOOG = SynchedEntityData.defineId(Mandje.class, EntityDataSerializers.FLOAT);
        private static final EntityDataAccessor<Long> DATA_START = SynchedEntityData.defineId(Mandje.class, EntityDataSerializers.LONG);
        @Nullable
        Vec3 uit;

        public Mandje(EntityType<?> type, Level level) {
            super(type, level);
        }

        @Override
        protected void defineSynchedData(SynchedEntityData.Builder b) {
            super.defineSynchedData(b);
            b.define(DATA_Y, 0f);
            b.define(DATA_HOOG, 0f);
            b.define(DATA_START, 0L);
        }

        void zet(double y, double hoog, Vec3 uit) {
            entityData.set(DATA_Y, (float) y);
            entityData.set(DATA_HOOG, (float) hoog);
            entityData.set(DATA_START, level().getGameTime());
            this.uit = uit;
        }

        /** Height above the bottom after t ticks (soft start and stop). */
        public static double hoogte(double t, double hoog) {
            double a = 20, duur = hoog / SNEL + a;
            if (t <= 0) {
                return 0;
            }
            if (t >= duur) {
                return hoog;
            }
            double v = SNEL / a;
            return t < a ? 0.5 * v * t * t : t > duur - a ? hoog - 0.5 * v * (duur - t) * (duur - t) : 0.5 * SNEL * a + SNEL * (t - a);
        }

        public double duur() {
            return entityData.get(DATA_HOOG) / SNEL + 20;
        }

        @Override
        public void tick() {
            super.tick();
            if (entityData.get(DATA_HOOG) <= 0) {
                if (!level().isClientSide() && tickCount > 2) {
                    ejectPassengers();
                    discard();   // (came back from disk with a rider: no lift any more)
                }
                return;
            }
            double t = level().getGameTime() - entityData.get(DATA_START);
            setPos(getX(), entityData.get(DATA_Y) + hoogte(t, entityData.get(DATA_HOOG)), getZ());
            if (level() instanceof ServerLevel sl) {
                if (tickCount % 12 == 0) {
                    sl.playSound(null, getX(), getY() + 1, getZ(), SoundEvents.CHAIN_STEP, SoundSource.NEUTRAL, 0.5f, 0.8f);
                }
                if (getPassengers().isEmpty()) {
                    discard();
                } else if (t >= duur() + 4) {
                    for (Entity e : getPassengers()) {
                        if (e instanceof ServerPlayer p) {
                            p.stopRiding();
                            if (uit != null) {
                                p.teleportTo(uit.x, uit.y, uit.z);
                            }
                        }
                    }
                    discard();
                }
            }
        }

        private final InterpolationHandler negeer = new InterpolationHandler(this) {
            @Override
            public void interpolateTo(Vec3 position, float yRot, float xRot) {
            }
        };

        @Override
        public InterpolationHandler getInterpolation() {
            return negeer;
        }

        @Override
        protected Vec3 getPassengerAttachmentPoint(Entity passenger, EntityDimensions dimensions, float scale) {
            return new Vec3(0, 0.75, 0);
        }

        @Override
        protected boolean canAddPassenger(Entity passenger) {
            return getPassengers().isEmpty();
        }

        @Override
        public boolean shouldBeSaved() {
            return false;
        }
    }

    /** The bottom of the shaft (feet), or null: no lift in this world. */
    @Nullable
    private static Vec3 onder() {
        BlockPos b = Z8WereldPlekken.plek("z8_zeepkist_lift_in");
        return b == null || Z8WereldPlekken.plek("z8_zeepkist_lift_uit") == null ? null : Vec3.atBottomCenterOf(b).add(0, 0, -3);
    }

    /** Every tick (a few players at most are ever near). */
    public static void tik(MinecraftServer server) {
        Vec3 o = onder();
        ServerLevel sl = o == null ? null : Vadsrijk.level(server);
        if (sl == null) {
            return;
        }
        Vec3 uit = Vec3.atBottomCenterOf(Z8WereldPlekken.plek("z8_zeepkist_lift_uit"));
        for (ServerPlayer p : sl.players()) {
            if (Math.abs(p.getX() - o.x) > 1.6 || Math.abs(p.getZ() - o.z) > 1.6 || p.getY() < o.y - 1 || p.getY() > uit.y + 1 || p.isPassenger() || p.isSpectator()) {
                STAAT.remove(p.getUUID());
                continue;
            }
            if (p.getY() > o.y + 2) {
                if (!p.onGround() && p.getDeltaMovement().y < -0.3 && p.getY() < uit.y - 2) {
                    p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 40, 0, false, false, false));
                }
                STAAT.remove(p.getUUID());
                continue;
            }
            if (STAAT.merge(p.getUUID(), 1, Integer::sum) >= WACHT) {
                STAAT.remove(p.getUUID());
                stap(p, o, uit);
            }
        }
    }

    /** Puts this player in a basket from {@code o} (feet at the bottom) up to {@code uit}. */
    @Nullable
    public static Mandje stap(ServerPlayer p, Vec3 o, Vec3 uit) {
        ServerLevel sl = p.level();
        Mandje m = Z8RijdierenRegistry.MANDJE.get().create(sl, EntitySpawnReason.EVENT);
        if (m == null) {
            return null;
        }
        CompoundTag tag = new CompoundTag(), st = new CompoundTag(), tf = new CompoundTag();
        st.putString("Name", "minecraft:composter");
        tag.put("block_state", st);
        tf.put("translation", lijst(-0.6f, 0f, -0.6f));
        tf.put("left_rotation", lijst(0, 0, 0, 1));
        tf.put("scale", lijst(1.2f, 0.8f, 1.2f));
        tf.put("right_rotation", lijst(0, 0, 0, 1));
        tag.put("transformation", tf);
        Nbt.load(m, tag);
        m.snapTo(o.x, o.y, o.z, 0, 0);
        m.zet(o.y, Math.max(1, uit.y - o.y), uit);
        if (!sl.addFreshEntity(m) || !p.startRiding(m, true, true)) {
            m.discard();
            return null;
        }
        sl.playSound(null, o.x, o.y + 1, o.z, SoundEvents.BELL_BLOCK, SoundSource.NEUTRAL, 0.5f, 1.6f);
        return m;
    }

    private static ListTag lijst(float... f) {
        ListTag l = new ListTag();
        for (float x : f) {
            l.add(FloatTag.valueOf(x));
        }
        return l;
    }
}
