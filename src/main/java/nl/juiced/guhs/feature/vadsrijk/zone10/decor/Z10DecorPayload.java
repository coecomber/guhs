package nl.juiced.guhs.feature.vadsrijk.zone10.decor;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import nl.juiced.guhs.Guhs;

/** Zone 10 decor: what the viewer's decor needs beyond {@code Z10Stand} (side quests the stand has no bit for), as bits ({@link Z10Decor#BEL}, ...). */
public record Z10DecorPayload(int bits) implements CustomPacketPayload {
    public static final Type<Z10DecorPayload> TYPE = new Type<>(Guhs.id("vr_zone10_decor"));
    public static final StreamCodec<ByteBuf, Z10DecorPayload> STREAM_CODEC = ByteBufCodecs.INT.map(Z10DecorPayload::new, Z10DecorPayload::bits);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
