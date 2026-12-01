package nl.juiced.guhs.feature.vadsrijk.zone9.wezens;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import nl.juiced.guhs.Guhs;

/** An ink blot on your screen for this many ticks (Morsige Inktvlek). The client draws nothing when Effecten is not on "Vol". */
public record VlekPayload(int ticks) implements CustomPacketPayload {
    public static final Type<VlekPayload> TYPE = new Type<>(Guhs.id("vr_z9_vlek"));
    public static final StreamCodec<ByteBuf, VlekPayload> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, VlekPayload::ticks, VlekPayload::new);

    /** Client: ticks still to show, and of how many (the client's own tick counts them down). */
    public static int over, vol;

    static void zet(VlekPayload p) {
        vol = Math.max(1, Math.min(120, p.ticks()));
        over = vol;
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
