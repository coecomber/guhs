package nl.juiced.guhs.feature.vadsrijk.zone10;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import nl.juiced.guhs.Guhs;

/** z10-contract: the zone-10 state of this player as three ints ({@link Z10Stand}): the switches, the steentjes found, the steentjes laid back. */
public record Z10StandPayload(int vlaggen, int gevonden, int gelegd) implements CustomPacketPayload {
    public static final Type<Z10StandPayload> TYPE = new Type<>(Guhs.id("vr_zone10_stand"));
    public static final StreamCodec<ByteBuf, Z10StandPayload> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.INT, Z10StandPayload::vlaggen,
            ByteBufCodecs.INT, Z10StandPayload::gevonden, ByteBufCodecs.INT, Z10StandPayload::gelegd, Z10StandPayload::new);
    public static final Z10StandPayload LEEG = new Z10StandPayload(0, 0, 0);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
