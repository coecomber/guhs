package nl.juiced.guhs.feature.vadsrijk.zone9.wezens;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import nl.juiced.guhs.Guhs;

/** Client -&gt; server: you clicked (empty hand) at your Boekenwurmpje (pets cannot be clicked themselves: {@link Voorlezen}). */
public record AaiPayload() implements CustomPacketPayload {
    public static final Type<AaiPayload> TYPE = new Type<>(Guhs.id("vr_z9_aai"));
    public static final StreamCodec<FriendlyByteBuf, AaiPayload> STREAM_CODEC = StreamCodec.unit(new AaiPayload());

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
