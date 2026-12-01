package nl.juiced.guhs.feature.vadsrijk.zone8.rijdieren.lijn;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import nl.juiced.guhs.Guhs;

/** The rider's game tells the server where its {@link LijnEntity} is (every tick while riding); the server checks it. */
public final class LijnPayloads {
    private LijnPayloads() {
    }

    public record Stuur(int id, int gen, float s, float lat, float v, float hup) implements CustomPacketPayload {
        public static final Type<Stuur> TYPE = new Type<>(Guhs.id("vr_z8_lijn"));
        public static final StreamCodec<ByteBuf, Stuur> STREAM_CODEC = new StreamCodec<>() {
            @Override
            public Stuur decode(ByteBuf b) {
                return new Stuur(ByteBufCodecs.VAR_INT.decode(b), ByteBufCodecs.VAR_INT.decode(b), b.readFloat(), b.readFloat(), b.readFloat(), b.readFloat());
            }

            @Override
            public void encode(ByteBuf b, Stuur p) {
                ByteBufCodecs.VAR_INT.encode(b, p.id());
                ByteBufCodecs.VAR_INT.encode(b, p.gen());
                b.writeFloat(p.s());
                b.writeFloat(p.lat());
                b.writeFloat(p.v());
                b.writeFloat(p.hup());
            }
        };

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public static void register(PayloadRegistrar r) {
        r.playToServer(Stuur.TYPE, Stuur.STREAM_CODEC, (m, c) -> {
            if (c.player() instanceof ServerPlayer p && p.getVehicle() instanceof LijnEntity e && e.getId() == m.id() && Float.isFinite(m.s())
                    && Float.isFinite(m.lat()) && Float.isFinite(m.v()) && Float.isFinite(m.hup())) {
                e.meld(p, m.gen(), m.s(), m.lat(), m.v(), m.hup());
            }
        });
    }

    static void stuur(int id, int gen, float s, float lat, float v, float hup) {
        net.neoforged.neoforge.client.network.ClientPacketDistributor.sendToServer(new Stuur(id, gen, s, lat, v, hup));
    }
}
