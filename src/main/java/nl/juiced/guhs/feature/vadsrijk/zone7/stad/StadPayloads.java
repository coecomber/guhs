package nl.juiced.guhs.feature.vadsrijk.zone7.stad;

import java.util.function.Consumer;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import nl.juiced.guhs.Guhs;

/**
 * Z7-STAD: the city's network. The server owns the per-player state ({@link StadData}); the client only draws it: {@link Staat}
 * (ward levels + flags, sent on login, on a change and when entering the dimension), {@link Ontwaak} (the Centrale wakes up now:
 * the light wave), {@link Brug} (the drawbridge lowers now, for this many ticks).
 */
public final class StadPayloads {
    /** Client hooks (set by StadClient). */
    public static Consumer<Staat> staatOntvanger = s -> {
    };
    public static Consumer<Ontwaak> ontwaakOntvanger = s -> {
    };
    public static Consumer<Brug> brugOntvanger = s -> {
    };
    public static Consumer<Parade> paradeOntvanger = s -> {
    };

    /** Flags in {@link Staat#vlaggen}. */
    public static final int VOL = 1, BRUG = 2, POORTWACHTER = 4, TRAM = 8, KLOK = 16, TRAMRIT = 32;

    private StadPayloads() {
    }

    /** The whole city state of this player: 2 bits per ward (0 uit, 1 half) in {@code licht}, the flags in {@code vlaggen}. */
    public record Staat(int licht, int vlaggen) implements CustomPacketPayload {
        public static final Type<Staat> TYPE = new Type<>(Guhs.id("vw_z7stad_staat"));
        public static final StreamCodec<ByteBuf, Staat> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Staat::licht,
                ByteBufCodecs.VAR_INT, Staat::vlaggen, Staat::new);

        public int wijk(int w) {
            return (licht >> (w * 2)) & 3;
        }

        public boolean vlag(int v) {
            return (vlaggen & v) != 0;
        }

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** The Centrale wakes up now: the light wave runs out from the Guhrad over {@code ticks}. */
    public record Ontwaak(int ticks) implements CustomPacketPayload {
        public static final Type<Ontwaak> TYPE = new Type<>(Guhs.id("vw_z7stad_ontwaak"));
        public static final StreamCodec<ByteBuf, Ontwaak> STREAM_CODEC = ByteBufCodecs.VAR_INT.map(Ontwaak::new, Ontwaak::ticks);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** The drawbridge scene: the deck is up and comes down over {@code ticks} (after a pause of {@code wacht} ticks). */
    public record Brug(int wacht, int ticks) implements CustomPacketPayload {
        public static final Type<Brug> TYPE = new Type<>(Guhs.id("vw_z7stad_brug"));
        public static final StreamCodec<ByteBuf, Brug> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Brug::wacht,
                ByteBufCodecs.VAR_INT, Brug::ticks, Brug::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** Dev: the Klokspits parade runs now (else it runs on every hour of the Vadsrijk clock). */
    public record Parade(int x) implements CustomPacketPayload {
        public static final Type<Parade> TYPE = new Type<>(Guhs.id("vw_z7stad_parade"));
        public static final StreamCodec<ByteBuf, Parade> STREAM_CODEC = ByteBufCodecs.VAR_INT.map(Parade::new, Parade::x);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    static void registreer(PayloadRegistrar r) {
        r.playToClient(Parade.TYPE, Parade.STREAM_CODEC, (s, c) -> paradeOntvanger.accept(s));
        r.playToClient(Staat.TYPE, Staat.STREAM_CODEC, (s, c) -> staatOntvanger.accept(s));
        r.playToClient(Ontwaak.TYPE, Ontwaak.STREAM_CODEC, (s, c) -> ontwaakOntvanger.accept(s));
        r.playToClient(Brug.TYPE, Brug.STREAM_CODEC, (s, c) -> brugOntvanger.accept(s));
    }

    /** Sends safely (a mock player in a gametest has no connection). */
    static void stuur(ServerPlayer p, CustomPacketPayload pl) {
        try {
            if (p.connection != null) {
                nl.juiced.guhs.feature.vadsrijk.kern.KernPayloads.stuur(p, pl);
            }
        } catch (RuntimeException ex) {
            // (a test player without a real connection)
        }
    }
}
