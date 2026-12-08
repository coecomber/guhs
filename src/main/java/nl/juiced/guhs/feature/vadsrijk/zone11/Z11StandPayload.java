package nl.juiced.guhs.feature.vadsrijk.zone11;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import nl.juiced.guhs.Guhs;

/**
 * z11-contract: the zone-11 state of this player as three ints ({@link Z11Stand}): the switches (rings, gates, the Keizer, the wings), the
 * Kinderbriefjes found, the small decor switches (cellar lamps, kitchen gardens, offering bowls, ...).
 */
public record Z11StandPayload(int vlaggen, int briefjes, int schakelaars) implements CustomPacketPayload {
    public static final Type<Z11StandPayload> TYPE = new Type<>(Guhs.id("vr_zone11_stand"));
    public static final StreamCodec<ByteBuf, Z11StandPayload> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.INT, Z11StandPayload::vlaggen,
            ByteBufCodecs.INT, Z11StandPayload::briefjes, ByteBufCodecs.INT, Z11StandPayload::schakelaars, Z11StandPayload::new);
    public static final Z11StandPayload LEEG = new Z11StandPayload(0, 0, 0);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
