package nl.juiced.guhs.feature.vadsrijk.zone8.spelen.steekspel;

import java.util.function.Consumer;

import io.netty.buffer.ByteBuf;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.SpelPayloads;

/** Zone 8, the joust: what a rider's screen shows (server -> client; empty = nothing any more). The client sends nothing but its keys. */
public final class SteekPayloads {
    /** Client hook (set by Z8RijdierenClient). */
    public static Consumer<CompoundTag> ontvanger = t -> {
    };

    private SteekPayloads() {
    }

    public record Staat(CompoundTag tag) implements CustomPacketPayload {
        public static final Type<Staat> TYPE = new Type<>(Guhs.id("vr_z8_steek"));
        public static final StreamCodec<ByteBuf, Staat> STREAM_CODEC = ByteBufCodecs.TRUSTED_COMPOUND_TAG.map(Staat::new, Staat::tag);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public static void register(PayloadRegistrar r) {
        r.playToClient(Staat.TYPE, Staat.STREAM_CODEC, (m, c) -> ontvanger.accept(m.tag()));
    }

    static void stuur(ServerPlayer p, CompoundTag t) {
        SpelPayloads.stuur(p, new Staat(t));
    }
}
