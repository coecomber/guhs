package nl.juiced.guhs.feature.vadsrijk.zone8.rijdieren;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import io.netty.buffer.ByteBuf;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.entity.GuhEntity;
import nl.juiced.guhs.feature.vadsrijk.economie.RijdierEntity;
import nl.juiced.guhs.feature.vadsrijk.economie.RijdierSoort;

/** The Zeepkist's buttons (client -> server): left click (0) = the horn, right click (1) = the race's soap bubble; nothing else in the packet. */
public final class Toeter {
    public static final int WACHT = 12;
    private static final Map<UUID, Long> LAATST = new ConcurrentHashMap<>();

    private Toeter() {
    }

    public record Druk(int knop) implements CustomPacketPayload {
        public static final Type<Druk> TYPE = new Type<>(Guhs.id("vr_z8_toeter"));
        public static final StreamCodec<ByteBuf, Druk> STREAM_CODEC = net.minecraft.network.codec.ByteBufCodecs.VAR_INT.map(Druk::new, Druk::knop);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    static void register(PayloadRegistrar r) {
        r.playToServer(Druk.TYPE, Druk.STREAM_CODEC, Toeter::opDruk);
    }

    private static void opDruk(Druk d, IPayloadContext c) {
        if (c.player() instanceof ServerPlayer p && (d.knop() == 0 || d.knop() == 1)
                && !nl.juiced.guhs.feature.vadsrijk.zone8.spelen.zeepkist.ZeepkistDev.knop(p, d.knop()) && d.knop() == 0) {
            druk(p);
        }
    }

    /** Riding his own Zeepkist: honk. */
    public static boolean druk(ServerPlayer p) {
        return p.getVehicle() instanceof RijdierEntity r && r.soort() == RijdierSoort.ZEEPKIST && r.eigenRuiter() == p && blaas(p, r);
    }

    /** Honks (false: too soon after the last one); little animals ahead hop aside (never an NPC, a pet or a mount). */
    public static boolean blaas(ServerPlayer p, Entity kist) {
        long nu = p.level().getGameTime();
        Long l = LAATST.get(p.getUUID());
        if (l != null && nu - l < WACHT && nu >= l) {
            return false;
        }
        LAATST.put(p.getUUID(), nu);
        ServerLevel sl = p.level();
        float toon = 1.05f + sl.getRandom().nextFloat() * 0.15f;
        sl.playSound(null, kist.getX(), kist.getY() + 1, kist.getZ(), SoundEvents.NOTE_BLOCK_BIT.value(), SoundSource.NEUTRAL, 1.2f, toon * 0.8f);
        sl.playSound(null, kist.getX(), kist.getY() + 1, kist.getZ(), SoundEvents.NOTE_BLOCK_DIDGERIDOO.value(), SoundSource.NEUTRAL, 1.4f, toon * 1.4f);
        Vec3 kijk = Vec3.directionFromRotation(0, kist.getYRot());
        sl.sendParticles(ParticleTypes.NOTE, kist.getX() + kijk.x * 1.2, kist.getY() + 1.4, kist.getZ() + kijk.z * 1.2, 2, 0.3, 0.2, 0.3, 0.5);
        Vec3 zij = new Vec3(-kijk.z, 0, kijk.x);
        for (Animal a : sl.getEntitiesOfClass(Animal.class, kist.getBoundingBox().inflate(7, 2, 7),
                x -> !(x instanceof GuhEntity) && !x.isVehicle() && !x.isPassenger())) {
            Vec3 naar = a.position().subtract(kist.position());
            if (naar.dot(kijk) < -1) {
                continue;
            }
            double kant = naar.dot(zij) >= 0 ? 1 : -1;
            a.setDeltaMovement(a.getDeltaMovement().add(zij.x * kant * 0.35, 0.28, zij.z * kant * 0.35));
            a.hurtMarked = true;
        }
        return true;
    }

    static void vergeet(UUID id) {
        LAATST.remove(id);
    }
}
