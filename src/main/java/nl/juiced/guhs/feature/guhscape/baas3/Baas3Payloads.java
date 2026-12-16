package nl.juiced.guhs.feature.guhscape.baas3;

import java.util.function.Consumer;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import nl.juiced.guhs.Guhs;

/** The bosses' own network message: the boss bar and boss counter for the guhs in a boss room (server -> client, every game tick). */
public final class Baas3Payloads {
    public static Consumer<Teller> tellerOntvanger = t -> {
    };

    private Baas3Payloads() {
    }

    /**
     * The fight now: the boss's entity id (-1 = nothing to show), ticks until the next thing hits and its label (a key under
     * {@code gui.guhs.guhscape.baas3.teller.}, "" none) in colour {@code kleur}, his Levenspunten, combat level, name key and a status
     * line (a key under {@code gui.guhs.guhscape.baas3.status.}, "" none).
     */
    public record Teller(int entity, int ticks, String label, int kleur, int hp, int max, int level, String naam, String status)
            implements CustomPacketPayload {
        public static final Teller UIT = new Teller(-1, -1, "", 0, 0, 0, 0, "", "");
        public static final Type<Teller> TYPE = new Type<>(Guhs.id("gs_baas3_teller"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Teller> STREAM_CODEC = StreamCodec.ofMember((s, b) -> {
            b.writeVarInt(s.entity + 1);
            b.writeVarInt(s.ticks + 1);
            b.writeUtf(s.label);
            b.writeInt(s.kleur);
            b.writeVarInt(s.hp);
            b.writeVarInt(s.max);
            b.writeVarInt(s.level);
            b.writeUtf(s.naam);
            b.writeUtf(s.status);
        }, b -> new Teller(b.readVarInt() - 1, b.readVarInt() - 1, b.readUtf(), b.readInt(), b.readVarInt(), b.readVarInt(), b.readVarInt(),
                b.readUtf(), b.readUtf()));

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
