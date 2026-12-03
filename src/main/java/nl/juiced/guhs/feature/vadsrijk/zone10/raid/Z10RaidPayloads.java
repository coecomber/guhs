package nl.juiced.guhs.feature.vadsrijk.zone10.raid;

import java.util.function.Consumer;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import nl.juiced.guhs.Guhs;

/**
 * Zone 10 raid network: one S2C payload {@code guhs:vr_zone10raid} = the raid state for one member (frames, stop, timers, the bars of the
 * stop, the word Drukduim says now), every 10 ticks (the words at once).
 */
public final class Z10RaidPayloads {
    /** Client hook (set by Z10RaidHud). */
    public static Consumer<CompoundTag> ontvanger = t -> {
    };
    /** Gametests: how many went out. */
    public static int verstuurd;

    public record Staat(CompoundTag t) implements CustomPacketPayload {
        public static final Type<Staat> TYPE = new Type<>(Guhs.id("vr_zone10raid"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Staat> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.COMPOUND_TAG, Staat::t, Staat::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    private Z10RaidPayloads() {
    }

    static void register(PayloadRegistrar r) {
        r.playToClient(Staat.TYPE, Staat.STREAM_CODEC, (m, c) -> ontvanger.accept(m.t()));
    }

    static void stuur(ServerPlayer p, CompoundTag t) {
        verstuurd++;
        if (p.connection != null) {
            PacketDistributor.sendToPlayer(p, new Staat(t));
        }
    }
}
