package nl.juiced.guhs.feature.vadsrijk.piepcape;

import java.util.function.Consumer;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import nl.juiced.guhs.Guhs;

/** The Piepcape's network: who is angry at whom (server -> clients), and a click on an angry animal (client -> server). */
public final class PiepcapePayloads {
    /** Animal {@code dier} is angry at player {@code speler} (entity ids) for {@code ticks} more ticks; 0 = calm again. */
    public record Boos(int dier, int speler, int ticks) implements CustomPacketPayload {
        public static final Type<Boos> TYPE = new Type<>(Guhs.id("vr_piepcape_boos"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Boos> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Boos::dier,
                ByteBufCodecs.VAR_INT, Boos::speler, ByteBufCodecs.VAR_INT, Boos::ticks, Boos::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** The local player right-clicked an animal the client knows is angry at them (instead of the guh tap/hold or a menu). */
    public record Klik(int dier) implements CustomPacketPayload {
        public static final Type<Klik> TYPE = new Type<>(Guhs.id("vr_piepcape_klik"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Klik> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Klik::dier, Klik::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** Set by the client. */
    public static Consumer<Boos> ontvanger = b -> {
    };

    private PiepcapePayloads() {
    }

    static void register(PayloadRegistrar r) {
        r.playToClient(Boos.TYPE, Boos.STREAM_CODEC, (p, c) -> ontvanger.accept(p));
        r.playToServer(Klik.TYPE, Klik.STREAM_CODEC, (p, c) -> {
            if (c.player() instanceof ServerPlayer sp) {
                PiepBoos.klikVanKlient(sp, p.dier());
            }
        });
    }

    /** To everyone who sees the animal (a gametest animal outside the chunk map: nothing). */
    static void stuurRond(Entity e, CustomPacketPayload s) {
        try {
            PacketDistributor.sendToPlayersTrackingEntity(e, s);
        } catch (RuntimeException ex) {
            // (gametests)
        }
    }
}
