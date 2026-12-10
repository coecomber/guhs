package nl.juiced.guhs.feature.guhscape.poppetje;

import java.util.UUID;
import java.util.function.Consumer;

import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import nl.juiced.guhs.Guhs;

/**
 * The poppetje's network. Server -> client: {@link Uiterlijk} (how one player looks; to everyone), {@link Open} (open the
 * creator). Client -> server: {@link Kies} (the creator's "Klaar!", optionally logging in right after).
 */
public final class GsPoppetjePayloads {
    /** Client hooks (set by the client side; common code never touches client classes). */
    public static Consumer<Uiterlijk> uiterlijkOntvanger = u -> {
    };
    public static Consumer<Open> openOntvanger = o -> {
    };

    private GsPoppetjePayloads() {
    }

    /** How a player's poppetje looks; {@code gemaakt} = went through the creator (only matters for your own). */
    public record Uiterlijk(UUID speler, GsUiterlijk uiterlijk, boolean gemaakt) implements CustomPacketPayload {
        public static final Type<Uiterlijk> TYPE = new Type<>(Guhs.id("gs_poppetje"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Uiterlijk> STREAM_CODEC = StreamCodec.ofMember((u, b) -> {
            UUIDUtil.STREAM_CODEC.encode(b, u.speler);
            GsUiterlijk.STREAM_CODEC.encode(b, u.uiterlijk);
            b.writeBoolean(u.gemaakt);
        }, b -> new Uiterlijk(UUIDUtil.STREAM_CODEC.decode(b), GsUiterlijk.STREAM_CODEC.decode(b), b.readBoolean()));

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** Open the creator; {@code inloggen} = log into Guhscape after "Klaar!" (the first login). */
    public record Open(boolean inloggen) implements CustomPacketPayload {
        public static final Type<Open> TYPE = new Type<>(Guhs.id("gs_poppetje_open"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Open> STREAM_CODEC = StreamCodec.ofMember((o, b) -> b.writeBoolean(o.inloggen),
                b -> new Open(b.readBoolean()));

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** The creator's choice; {@code inloggen} = log into Guhscape right after saving. */
    public record Kies(GsUiterlijk uiterlijk, boolean inloggen) implements CustomPacketPayload {
        public static final Type<Kies> TYPE = new Type<>(Guhs.id("gs_poppetje_kies"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Kies> STREAM_CODEC = StreamCodec.ofMember((k, b) -> {
            GsUiterlijk.STREAM_CODEC.encode(b, k.uiterlijk);
            b.writeBoolean(k.inloggen);
        }, b -> new Kies(GsUiterlijk.STREAM_CODEC.decode(b), b.readBoolean()));

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public static void register(PayloadRegistrar r) {
        r.playToClient(Uiterlijk.TYPE, Uiterlijk.STREAM_CODEC, (p, c) -> uiterlijkOntvanger.accept(p));
        r.playToClient(Open.TYPE, Open.STREAM_CODEC, (p, c) -> openOntvanger.accept(p));
        r.playToServer(Kies.TYPE, Kies.STREAM_CODEC, (p, c) -> {
            if (c.player() instanceof ServerPlayer sp) {
                GsPoppetje.kies(sp, p.uiterlijk(), p.inloggen());
            }
        });
    }
}
