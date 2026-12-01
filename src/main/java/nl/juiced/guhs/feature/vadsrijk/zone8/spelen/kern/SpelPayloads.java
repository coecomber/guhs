package nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern;

import java.util.function.Consumer;

import io.netty.buffer.ByteBuf;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import nl.juiced.guhs.Guhs;

/** The games' network: the server sends what the HUD shows; the client only sends a click (never a score or a time). */
public final class SpelPayloads {
    /** Client hooks (set by Z8SpelenClient). */
    public static Consumer<CompoundTag> hudOntvanger = t -> {
    };
    public static Consumer<Integer> slagroomOntvanger = t -> {
    };

    private SpelPayloads() {
    }

    /** What the game HUD shows (empty = nothing any more). Keys: see {@link Potje#hud}. */
    public record Hud(CompoundTag tag) implements CustomPacketPayload {
        public static final Type<Hud> TYPE = new Type<>(Guhs.id("vr_z8_spelhud"));
        public static final StreamCodec<ByteBuf, Hud> STREAM_CODEC = ByteBufCodecs.TRUSTED_COMPOUND_TAG.map(Hud::new, Hud::tag);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** Cream on your visor: ticks * 4 + size (1 small, 2 full). */
    public record Slagroom(int waarde) implements CustomPacketPayload {
        public static final Type<Slagroom> TYPE = new Type<>(Guhs.id("vr_z8_slagroom"));
        public static final StreamCodec<ByteBuf, Slagroom> STREAM_CODEC = ByteBufCodecs.VAR_INT.map(Slagroom::new, Slagroom::waarde);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** Client -> server: a left (0) or right (1) click during a game. */
    public record Klik(int knop) implements CustomPacketPayload {
        public static final Type<Klik> TYPE = new Type<>(Guhs.id("vr_z8_spelklik"));
        public static final StreamCodec<ByteBuf, Klik> STREAM_CODEC = ByteBufCodecs.VAR_INT.map(Klik::new, Klik::knop);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public static void register(PayloadRegistrar r) {
        r.playToClient(Hud.TYPE, Hud.STREAM_CODEC, (p, c) -> hudOntvanger.accept(p.tag()));
        r.playToClient(Slagroom.TYPE, Slagroom.STREAM_CODEC, (p, c) -> slagroomOntvanger.accept(p.waarde()));
        r.playToServer(Klik.TYPE, Klik.STREAM_CODEC, (k, c) -> {
            if (c.player() instanceof ServerPlayer p && (k.knop() == 0 || k.knop() == 1)) {
                Z8SpelKern.klik(p, k.knop());
            }
        });
    }

    /** Sends safely (a mock player in a gametest has no connection). */
    public static void stuur(ServerPlayer p, CustomPacketPayload pl) {
        try {
            if (p.connection != null) {
                nl.juiced.guhs.feature.vadsrijk.kern.KernPayloads.stuur(p, pl);
            }
        } catch (RuntimeException ex) {
            // (a test player without a real connection)
        }
    }
}
