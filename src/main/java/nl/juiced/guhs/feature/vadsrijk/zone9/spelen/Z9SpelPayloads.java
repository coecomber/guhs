package nl.juiced.guhs.feature.vadsrijk.zone9.spelen;

import java.util.function.IntConsumer;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import nl.juiced.guhs.Guhs;

/** Zone 9, slice spelen: server to client only: what your own feet do. */
public final class Z9SpelPayloads {
    /** Bits of {@link Staat}: two left boots. */
    public static final int LINKS = 1;
    /** Set by the client. */
    public static IntConsumer staatOntvanger = s -> {
    };

    private Z9SpelPayloads() {
    }

    public record Staat(int bits) implements CustomPacketPayload {
        public static final Type<Staat> TYPE = new Type<>(Guhs.id("vr_z9_spelstaat"));
        public static final StreamCodec<ByteBuf, Staat> STREAM_CODEC = ByteBufCodecs.VAR_INT.map(Staat::new, Staat::bits);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    static void register(PayloadRegistrar r) {
        r.playToClient(Staat.TYPE, Staat.STREAM_CODEC, (p, c) -> c.enqueueWork(() -> staatOntvanger.accept(p.bits())));
    }

    public static void staat(ServerPlayer p, int bits) {
        stuur(p, new Staat(bits));
    }

    /** Sends safely (a mock player in a gametest has no connection). */
    public static void stuur(ServerPlayer p, CustomPacketPayload pl) {
        try {
            if (p.connection != null) {
                nl.juiced.guhs.feature.vadsrijk.kern.KernPayloads.stuur(p, pl);
            }
        } catch (RuntimeException ex) {
            // (a test player without a real connection)
        }
    }
}
