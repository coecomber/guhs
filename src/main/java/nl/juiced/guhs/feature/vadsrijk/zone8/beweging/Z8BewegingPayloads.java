package nl.juiced.guhs.feature.vadsrijk.zone8.beweging;

import java.util.function.Consumer;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.feature.vadsrijk.kern.KernPayloads;

/** Z8-BEWEGING: the per-player look of the zone's moving things (only: does the swan ballet dance in step for this player?). */
public final class Z8BewegingPayloads {
    public static Consumer<Staat> ontvanger = s -> {
    };
    /** Flags in {@link Staat#vlaggen}. */
    public static final int BALLET = 1;

    private Z8BewegingPayloads() {
    }

    public record Staat(int vlaggen) implements CustomPacketPayload {
        public static final Type<Staat> TYPE = new Type<>(Guhs.id("vr_z8beweging_staat"));
        public static final StreamCodec<ByteBuf, Staat> STREAM_CODEC = ByteBufCodecs.VAR_INT.map(Staat::new, Staat::vlaggen);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    static void registreer(PayloadRegistrar r) {
        r.playToClient(Staat.TYPE, Staat.STREAM_CODEC, (s, c) -> ontvanger.accept(s));
    }

    static void sync(ServerPlayer p) {
        try {
            if (p.connection != null) {
                KernPayloads.stuur(p, new Staat(BewegingData.opgelost(p, "zwaan") ? BALLET : 0));
            }
        } catch (RuntimeException ex) {
            // (a test player without a real connection)
        }
    }
}
