package nl.juiced.guhs.feature.guhscape.riool;

import java.util.function.Consumer;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import nl.juiced.guhs.Guhs;

/** The riool's own network message: the boss counter and boss bar for the guhs in the throne room (server -> client, every tick). */
public final class RioolPayloads {
    public static Consumer<Teller> tellerOntvanger = t -> {
    };

    private RioolPayloads() {
    }

    /**
     * The fight now: the king's entity id (-1 = nothing to show), ticks until the next thing hits and what ({@link #KLAP} melee,
     * {@link #MAGIE}, {@link #BOOG}, {@link #PUIN} stones, {@link #KAAS} he goes for cheese, {@link #ZWERM} the swarm; -1 none), his phase
     * and Levenspunten.
     */
    public record Teller(int entity, int ticks, int soort, int fase, int hp, int max) implements CustomPacketPayload {
        public static final int KLAP = 0, MAGIE = 1, BOOG = 2, PUIN = 3, KAAS = 4, ZWERM = 5;
        public static final Teller UIT = new Teller(-1, -1, -1, 0, 0, 0);
        public static final Type<Teller> TYPE = new Type<>(Guhs.id("gs_riool_teller"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Teller> STREAM_CODEC = StreamCodec.ofMember((s, b) -> {
            b.writeVarInt(s.entity + 1);
            b.writeVarInt(s.ticks + 1);
            b.writeVarInt(s.soort + 1);
            b.writeVarInt(s.fase);
            b.writeVarInt(s.hp);
            b.writeVarInt(s.max);
        }, b -> new Teller(b.readVarInt() - 1, b.readVarInt() - 1, b.readVarInt() - 1, b.readVarInt(), b.readVarInt(), b.readVarInt()));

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
