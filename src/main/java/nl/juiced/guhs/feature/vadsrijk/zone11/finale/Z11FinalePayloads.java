package nl.juiced.guhs.feature.vadsrijk.zone11.finale;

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
 * Zone 11 finale network: one S2C payload {@code guhs:vr_zone11finale}, a tag with {@code t} = what it is: {@code hud} (the phase and its
 * counters, every 10 ticks while you are in the copy; an empty tag = the HUD off), {@code regels} (a scene starts: its lines for the subtitle
 * panel, and the extras: the wings panel with your feathers, the world map of the Bloeiwegen, the credits).
 */
public final class Z11FinalePayloads {
    /** Client hook (set by client.Z11FinaleHud). */
    public static Consumer<CompoundTag> ontvanger = t -> {
    };
    /** Gametests: how many went out, and the last. */
    public static int verstuurd;
    public static CompoundTag laatste = new CompoundTag();

    public record Staat(CompoundTag t) implements CustomPacketPayload {
        public static final Type<Staat> TYPE = new Type<>(Guhs.id("vr_zone11finale"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Staat> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.COMPOUND_TAG, Staat::t, Staat::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    private Z11FinalePayloads() {
    }

    static void register(PayloadRegistrar r) {
        r.playToClient(Staat.TYPE, Staat.STREAM_CODEC, (m, c) -> ontvanger.accept(m.t()));
    }

    static void stuur(ServerPlayer p, CompoundTag t) {
        verstuurd++;
        laatste = t;
        try {
            if (p.connection != null) {
                PacketDistributor.sendToPlayer(p, new Staat(t));
            }
        } catch (RuntimeException e) {
            // (a gametest player)
        }
    }
}
