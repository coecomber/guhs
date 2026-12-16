package nl.juiced.guhs.feature.guhscape.baas2;

import java.util.function.Consumer;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import nl.juiced.guhs.Guhs;

/** The golf-4 bosses' own message: the boss bar and the boss counter for the guhs in a fight (server -> client, every game tick). */
public final class Baas2Payloads {
    public static Consumer<Teller> tellerOntvanger = t -> {
    };

    private Baas2Payloads() {
    }

    /**
     * The fight now: the boss's entity id (-1 = nothing to show), its id ({@code reuzenmol}...) and level, ticks until the next thing
     * hits and what (one of the kinds below, -1 none), its phase and Levenspunten.
     */
    public record Teller(int entity, String baas, int level, int ticks, int soort, int fase, int hp, int max) implements CustomPacketPayload {
        public static final int KLAP = 0, MAGIE = 1, BOOG = 2, ONDER = 3, GOLF = 4, SCHUIL = 5, VUUR = 6, VUURBAL = 7, ZUUR = 8, NIES = 9,
                SNOT = 10, WAKKER = 11;
        /** The lang key part of every kind ({@code gui.guhs.guhscape.baas2.teller.<naam>}). */
        public static final String[] NAAM = {"klap", "magie", "boog", "onder", "golf", "schuil", "vuur", "vuurbal", "zuur", "nies", "snot", "wakker"};
        public static final Teller UIT = new Teller(-1, "", 0, -1, -1, 0, 0, 0);
        public static final Type<Teller> TYPE = new Type<>(Guhs.id("gs_baas2_teller"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Teller> STREAM_CODEC = StreamCodec.ofMember((s, b) -> {
            b.writeVarInt(s.entity + 1);
            ByteBufCodecs.STRING_UTF8.encode(b, s.baas);
            b.writeVarInt(s.level);
            b.writeVarInt(s.ticks + 1);
            b.writeVarInt(s.soort + 1);
            b.writeVarInt(s.fase);
            b.writeVarInt(s.hp);
            b.writeVarInt(s.max);
        }, b -> new Teller(b.readVarInt() - 1, ByteBufCodecs.STRING_UTF8.decode(b), b.readVarInt(), b.readVarInt() - 1, b.readVarInt() - 1,
                b.readVarInt(), b.readVarInt(), b.readVarInt()));

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public static void stuur(ServerPlayer p, CustomPacketPayload m) {
        try {
            PacketDistributor.sendToPlayer(p, m);
        } catch (RuntimeException e) {
            // (a game test's mock player has no connection)
        }
    }

    static void register(PayloadRegistrar r) {
        r.playToClient(Teller.TYPE, Teller.STREAM_CODEC, (p, c) -> tellerOntvanger.accept(p));
    }
}
