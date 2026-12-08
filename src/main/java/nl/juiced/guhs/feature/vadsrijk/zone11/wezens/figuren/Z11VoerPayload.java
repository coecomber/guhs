package nl.juiced.guhs.feature.vadsrijk.zone11.wezens.figuren;

import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import nl.juiced.guhs.Guhs;

/** The spots of the non-enemies this player fed or filled (Z11Beestjes): the client draws those round / filled, only for him. */
public record Z11VoerPayload(List<String> vol) implements CustomPacketPayload {
    public static final Type<Z11VoerPayload> TYPE = new Type<>(Guhs.id("vr_zone11_voer"));
    public static final StreamCodec<ByteBuf, Z11VoerPayload> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()),
            Z11VoerPayload::vol, Z11VoerPayload::new);

    /** Client: the spots fed by this player. */
    public static final Set<String> VOL = ConcurrentHashMap.newKeySet();

    public static void zet(Z11VoerPayload p) {
        VOL.clear();
        VOL.addAll(p.vol());
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
