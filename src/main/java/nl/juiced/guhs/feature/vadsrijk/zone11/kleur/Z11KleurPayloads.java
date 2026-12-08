package nl.juiced.guhs.feature.vadsrijk.zone11.kleur;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import nl.juiced.guhs.Guhs;

/** Zone 11 kleur: the two payloads (server -> client). */
public final class Z11KleurPayloads {
    private Z11KleurPayloads() {
    }

    /**
     * The per-player sky/land bitset ({@link Z11Kleur#bits}: littekens, ring 1-4 vrij, keizer_verslagen, vleugels eilanden / vasteland, gate
     * 1-4 open), sent on join and whenever it changes; plus the middle of this player's proof village (dev, {@code proef} false = none).
     */
    public record Stand(int bits, boolean proef, int proefX, int proefZ) implements CustomPacketPayload {
        public static final Type<Stand> TYPE = new Type<>(Guhs.id("vr_zone11_kleur_stand"));
        public static final StreamCodec<ByteBuf, Stand> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Stand::bits, ByteBufCodecs.BOOL,
                Stand::proef, ByteBufCodecs.VAR_INT, Stand::proefX, ByteBufCodecs.VAR_INT, Stand::proefZ, Stand::new);
        public static final Stand LEEG = new Stand(0, false, 0, 0);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** A wave starts now for this player (sent just before the {@link Stand} that turns the ring on). */
    public record Golf(int ring, int ox, int oz, int afstand, int rMax) implements CustomPacketPayload {
        public static final Type<Golf> TYPE = new Type<>(Guhs.id("vr_zone11_kleur_golf"));
        public static final StreamCodec<ByteBuf, Golf> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Golf::ring, ByteBufCodecs.VAR_INT,
                Golf::ox, ByteBufCodecs.VAR_INT, Golf::oz, ByteBufCodecs.VAR_INT, Golf::afstand, ByteBufCodecs.VAR_INT, Golf::rMax, Golf::new);

        public static Golf van(Z11Golf g) {
            return new Golf(g.ring(), (int) Math.round(g.ox()), (int) Math.round(g.oz()), (int) Math.round(g.afstand()), (int) Math.round(g.rMax()));
        }

        public Z11Golf golf() {
            return new Z11Golf(ring, ox, oz, afstand, rMax);
        }

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }
}
