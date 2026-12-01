package nl.juiced.guhs.feature.vadsrijk.zone9;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import nl.juiced.guhs.Guhs;

/** z9-contract: the zone-9 state of this player as two ints ({@link Z9Stand}): the closing lines and switches, the 32 strips. */
public record Z9StandPayload(int slots, int strookjes) implements CustomPacketPayload {
    public static final Type<Z9StandPayload> TYPE = new Type<>(Guhs.id("vr_z9_stand"));
    public static final StreamCodec<ByteBuf, Z9StandPayload> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.INT, Z9StandPayload::slots,
            ByteBufCodecs.INT, Z9StandPayload::strookjes, Z9StandPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
