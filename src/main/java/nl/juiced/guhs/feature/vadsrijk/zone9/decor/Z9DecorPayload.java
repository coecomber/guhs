package nl.juiced.guhs.feature.vadsrijk.zone9.decor;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import nl.juiced.guhs.Guhs;

/** Zone 9, slice decor: play this for this viewer now ({@code slot_<key>}, {@code alle}, {@code ezelsoor}); his client ignores what he does not have. */
public record Z9DecorPayload(String wat) implements CustomPacketPayload {
    public static final Type<Z9DecorPayload> TYPE = new Type<>(Guhs.id("vr_z9_decor_speel"));
    public static final StreamCodec<ByteBuf, Z9DecorPayload> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.STRING_UTF8, Z9DecorPayload::wat, Z9DecorPayload::new);
    /** Set by the client. */
    public static java.util.function.Consumer<String> ontvanger = s -> {
    };

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
