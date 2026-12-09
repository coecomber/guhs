package nl.juiced.guhs.feature.vadsrijk.zone11.leven;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import nl.juiced.guhs.Guhs;

/**
 * Zone 11 leven: what the client needs beyond Z11Stand to pick its town tunes: bit {@link #ZINGT} = Stilleveen has its song back (r1_8
 * done), bit {@link #RADIO} = Radio Guh is on the air (r3_8 done).
 */
public record Z11LevenPayload(int bits) implements CustomPacketPayload {
    public static final int ZINGT = 1, RADIO = 2;
    public static final Type<Z11LevenPayload> TYPE = new Type<>(Guhs.id("vr_zone11_leven"));
    public static final StreamCodec<ByteBuf, Z11LevenPayload> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.INT, Z11LevenPayload::bits, Z11LevenPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
