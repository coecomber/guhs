package nl.juiced.guhs.feature.vadsrijk.zone10.wezens;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.feature.vadsrijk.kern.KernPayloads;

/**
 * The Grotvleermuis's piepgil: your view wobbles softly for this many ticks. The client does nothing when Instellingen &gt; Effecten is not on
 * "Vol" (the same switch as the other screen effects).
 */
public record WiebelPayload(int ticks) implements CustomPacketPayload {
    public static final Type<WiebelPayload> TYPE = new Type<>(Guhs.id("vr_zone10_wiebel"));
    public static final StreamCodec<ByteBuf, WiebelPayload> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, WiebelPayload::ticks, WiebelPayload::new);

    /** Client: ticks still to wobble, and of how many. */
    public static int over, vol;

    static void zet(WiebelPayload p) {
        vol = Math.max(1, Math.min(80, p.ticks()));
        over = vol;
    }

    public static void stuur(ServerPlayer p, int ticks) {
        KernPayloads.stuur(p, new WiebelPayload(ticks));
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
