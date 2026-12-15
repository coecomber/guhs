package nl.juiced.guhs.feature.guhscape.ritme;

import java.util.function.Consumer;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import nl.juiced.guhs.Guhs;

/** The ritme arena's own network: server -> client {@link Hud} once per game tick while you are in a fight. */
public final class RitmePayloads {
    /** Client hook (set by client.RitmeClient; common code never touches client classes). */
    public static Consumer<Hud> hudOntvanger = h -> {
    };

    /** Phases (also {@link #UIT}: no fight, hide everything). */
    public static final int UIT = -1, AFTELLEN = 0, VECHT = 1, KLAAR = 2, SIFON = 3, WOEDE = 4;

    private RitmePayloads() {
    }

    /**
     * The fight as it stands after this game tick: the Mika's entity id, the phase, game ticks until the next slam, the side shown
     * red now (-1: none yet), the interval, ticks fought / the limit, the level (ordinal), the countdown number (aftellen), the
     * siphons turned / standing (siphon phase; totSlag = ticks left then) and whether he is enraged.
     */
    public record Hud(int mika, int fase, int totSlag, int kant, int interval, int verstreken, int limiet, int niveau, int aftel,
                      int sifonsOm, int sifons, boolean woest) implements CustomPacketPayload {
        public static final Type<Hud> TYPE = new Type<>(Guhs.id("gs_ritme_hud"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Hud> STREAM_CODEC = StreamCodec.ofMember((h, b) -> {
            b.writeVarInt(h.mika);
            b.writeVarInt(h.fase + 1);
            b.writeVarInt(h.totSlag);
            b.writeVarInt(h.kant + 1);
            b.writeVarInt(h.interval);
            b.writeVarInt(h.verstreken);
            b.writeVarInt(h.limiet);
            b.writeVarInt(h.niveau);
            b.writeVarInt(h.aftel);
            b.writeVarInt(h.sifonsOm);
            b.writeVarInt(h.sifons);
            b.writeBoolean(h.woest);
        }, b -> new Hud(b.readVarInt(), b.readVarInt() - 1, b.readVarInt(), b.readVarInt() - 1, b.readVarInt(), b.readVarInt(), b.readVarInt(),
                b.readVarInt(), b.readVarInt(), b.readVarInt(), b.readVarInt(), b.readBoolean()));

        public static Hud uit() {
            return new Hud(-1, UIT, 0, -1, 1, 0, 1, 0, 0, 0, 0, false);
        }

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public static void register(PayloadRegistrar r) {
        r.playToClient(Hud.TYPE, Hud.STREAM_CODEC, (p, c) -> hudOntvanger.accept(p));
    }

    static void stuur(ServerPlayer p, CustomPacketPayload payload) {
        PacketDistributor.sendToPlayer(p, payload);
    }
}
