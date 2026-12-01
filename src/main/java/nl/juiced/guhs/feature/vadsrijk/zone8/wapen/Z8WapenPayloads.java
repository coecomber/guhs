package nl.juiced.guhs.feature.vadsrijk.zone8.wapen;

import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

import io.netty.buffer.ByteBuf;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.feature.guhwinter.tekenen.TekenPixels;

/**
 * The payloads of the coat of arms ({@code guhs:vr_z8_wapen_*}). Every client knows the LIST of who has arms ({@link Rij}: a few dozen bytes
 * per account); the pictures are asked for one by one when they are to be drawn.
 */
public final class Z8WapenPayloads {
    private static final StreamCodec<ByteBuf, byte[]> PIXELS = ByteBufCodecs.byteArray(TekenPixels.MAX_PAK);

    /** Set by the client. */
    public static Consumer<Open> open = p -> {
    };
    public static Consumer<Antwoord> antwoord = p -> {
    };
    public static Consumer<Lijst> lijst = p -> {
    };
    public static Consumer<Data> data = p -> {
    };
    public static Consumer<Staat> staat = p -> {
    };

    private Z8WapenPayloads() {
    }

    /** One account with arms: which version, arm shield on, knighted since (0 = not). */
    public record Rij(UUID maker, String naam, int versie, boolean armschild, long ridder) {
        public static final StreamCodec<ByteBuf, Rij> STREAM_CODEC = StreamCodec.composite(UUIDUtil.STREAM_CODEC, Rij::maker,
                ByteBufCodecs.stringUtf8(64), Rij::naam, ByteBufCodecs.VAR_INT, Rij::versie, ByteBufCodecs.BOOL, Rij::armschild,
                ByteBufCodecs.VAR_LONG, Rij::ridder, Rij::new);
    }

    /** server -> client: these accounts have arms ({@code alles}: and nobody else; versie 0 = this one's are gone). */
    public record Lijst(boolean alles, List<Rij> rijen) implements CustomPacketPayload {
        public static final Type<Lijst> TYPE = new Type<>(Guhs.id("vr_z8_wapen_lijst"));
        public static final StreamCodec<ByteBuf, Lijst> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.BOOL, Lijst::alles,
                Rij.STREAM_CODEC.apply(ByteBufCodecs.list(8192)), Lijst::rijen, Lijst::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** server -> client: open the editor (session token, cut-out, the drawing to start with, arm shield on). */
    public record Open(int token, int vorm, byte[] pixels, boolean armschild) implements CustomPacketPayload {
        public static final Type<Open> TYPE = new Type<>(Guhs.id("vr_z8_wapen_open"));
        public static final StreamCodec<ByteBuf, Open> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Open::token,
                ByteBufCodecs.VAR_INT, Open::vorm, PIXELS, Open::pixels, ByteBufCodecs.BOOL, Open::armschild, Open::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** server -> client: how the save went. */
    public record Antwoord(int token, boolean ok, String sleutel) implements CustomPacketPayload {
        public static final Type<Antwoord> TYPE = new Type<>(Guhs.id("vr_z8_wapen_antwoord"));
        public static final StreamCodec<ByteBuf, Antwoord> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Antwoord::token,
                ByteBufCodecs.BOOL, Antwoord::ok, ByteBufCodecs.stringUtf8(128), Antwoord::sleutel, Antwoord::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** server -> client: one picture (empty pixels: these arms do not exist). */
    public record Data(UUID maker, int versie, int vorm, byte[] pixels) implements CustomPacketPayload {
        public static final Type<Data> TYPE = new Type<>(Guhs.id("vr_z8_wapen_data"));
        public static final StreamCodec<ByteBuf, Data> STREAM_CODEC = StreamCodec.composite(UUIDUtil.STREAM_CODEC, Data::maker,
                ByteBufCodecs.VAR_INT, Data::versie, ByteBufCodecs.VAR_INT, Data::vorm, PIXELS, Data::pixels, Data::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** server -> own client: where your own banners hang ({@link Z8Wapens#staat}: bits of {@link Z8Wapens#ORDES} + the mole). */
    public record Staat(int poorten, int zalen) implements CustomPacketPayload {
        public static final Type<Staat> TYPE = new Type<>(Guhs.id("vr_z8_wapen_staat"));
        public static final StreamCodec<ByteBuf, Staat> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Staat::poorten,
                ByteBufCodecs.VAR_INT, Staat::zalen, Staat::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** client -> server: save this drawing. */
    public record Opslaan(int token, int vorm, byte[] pixels) implements CustomPacketPayload {
        public static final Type<Opslaan> TYPE = new Type<>(Guhs.id("vr_z8_wapen_opslaan"));
        public static final StreamCodec<ByteBuf, Opslaan> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Opslaan::token,
                ByteBufCodecs.VAR_INT, Opslaan::vorm, PIXELS, Opslaan::pixels, Opslaan::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** client -> server: the editor closed without saving. */
    public record Annuleer(int token) implements CustomPacketPayload {
        public static final Type<Annuleer> TYPE = new Type<>(Guhs.id("vr_z8_wapen_annuleer"));
        public static final StreamCodec<ByteBuf, Annuleer> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Annuleer::token, Annuleer::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** client -> server: this picture, please. */
    public record Vraag(UUID maker) implements CustomPacketPayload {
        public static final Type<Vraag> TYPE = new Type<>(Guhs.id("vr_z8_wapen_vraag"));
        public static final StreamCodec<ByteBuf, Vraag> STREAM_CODEC = StreamCodec.composite(UUIDUtil.STREAM_CODEC, Vraag::maker, Vraag::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** client -> server, from the Garderobe: draw your arms again ("teken"), the arm shield on or off ("aan" / "uit"). */
    public record Doe(String wat) implements CustomPacketPayload {
        public static final Type<Doe> TYPE = new Type<>(Guhs.id("vr_z8_wapen_doe"));
        public static final StreamCodec<ByteBuf, Doe> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.stringUtf8(16), Doe::wat, Doe::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    static void stuur(ServerPlayer p, CustomPacketPayload s) {
        if (p.connection == null) {
            return;
        }
        try {
            PacketDistributor.sendToPlayer(p, s);
        } catch (RuntimeException e) {
            // (a gametest mock player without a real channel)
        }
    }

    private interface Doet {
        void doe(ServerPlayer p);
    }

    private static void op(net.neoforged.neoforge.network.handling.IPayloadContext c, Doet d) {
        if (c.player() instanceof ServerPlayer p) {
            p.level().getServer().execute(() -> d.doe(p));
        }
    }

    static void register(PayloadRegistrar r) {
        r.playToClient(Lijst.TYPE, Lijst.STREAM_CODEC, (p, c) -> lijst.accept(p));
        r.playToClient(Open.TYPE, Open.STREAM_CODEC, (p, c) -> open.accept(p));
        r.playToClient(Antwoord.TYPE, Antwoord.STREAM_CODEC, (p, c) -> antwoord.accept(p));
        r.playToClient(Data.TYPE, Data.STREAM_CODEC, (p, c) -> data.accept(p));
        r.playToClient(Staat.TYPE, Staat.STREAM_CODEC, (p, c) -> staat.accept(p));
        r.playToServer(Opslaan.TYPE, Opslaan.STREAM_CODEC, (p, c) -> op(c, sp -> Z8Wapens.opslaan(sp, p.token(), p.vorm(), p.pixels())));
        r.playToServer(Annuleer.TYPE, Annuleer.STREAM_CODEC, (p, c) -> op(c, sp -> Z8Wapens.annuleer(sp, p.token())));
        r.playToServer(Vraag.TYPE, Vraag.STREAM_CODEC, (p, c) -> op(c, sp -> Z8Wapens.vraag(sp, p.maker())));
        r.playToServer(Doe.TYPE, Doe.STREAM_CODEC, (p, c) -> op(c, sp -> Z8Wapens.doe(sp, p.wat())));
    }
}
