package nl.juiced.guhs.feature.vadsrijk.zone11.kleur;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import nl.juiced.guhs.Guhs;

/**
 * Zone 11 kleur: the slice's only payload (server -> client). The flags themselves come from the contract's {@code Z11Stand} (one source of
 * truth); this is only the dev proof village's middle ({@code proef} false = none), sent on joining and when it is built.
 */
public final class Z11KleurPayloads {
    private Z11KleurPayloads() {
    }

    public record Proef(boolean proef, int x, int z) implements CustomPacketPayload {
        public static final Type<Proef> TYPE = new Type<>(Guhs.id("vr_zone11_kleur_proef"));
        public static final StreamCodec<ByteBuf, Proef> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.BOOL, Proef::proef, ByteBufCodecs.VAR_INT,
                Proef::x, ByteBufCodecs.VAR_INT, Proef::z, Proef::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }
}
