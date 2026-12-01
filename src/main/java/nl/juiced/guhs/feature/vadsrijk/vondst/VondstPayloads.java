package nl.juiced.guhs.feature.vadsrijk.vondst;

import java.util.function.Consumer;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.feature.vadsrijk.kern.Vadsrijk;

/** {@link Vondsten}'s network: the objects near you (server -> client), a click on one (client -> server). */
public final class VondstPayloads {
    public record Sync(CompoundTag data) implements CustomPacketPayload {
        public static final Type<Sync> TYPE = new Type<>(Guhs.id("vr_vondst_sync"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Sync> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.COMPOUND_TAG, Sync::data, Sync::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record Pak(String doel, String id) implements CustomPacketPayload {
        public static final Type<Pak> TYPE = new Type<>(Guhs.id("vr_vondst_pak"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Pak> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.STRING_UTF8, Pak::doel,
                ByteBufCodecs.STRING_UTF8, Pak::id, Pak::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** Set by the client class. */
    public static Consumer<Sync> syncOntvanger = s -> {
    };

    private VondstPayloads() {
    }

    public static void register(PayloadRegistrar r) {
        r.playToClient(Sync.TYPE, Sync.STREAM_CODEC, (m, c) -> syncOntvanger.accept(m));
        r.playToServer(Pak.TYPE, Pak.STREAM_CODEC, (m, c) -> {
            if (c.player() instanceof ServerPlayer p && Vadsrijk.in(p)) {
                Vondsten.pak(p, m.doel(), m.id());
            }
        });
    }

    static void stuur(ServerPlayer p, CompoundTag data) {
        if (p.connection != null) {
            PacketDistributor.sendToPlayer(p, new Sync(data));
        }
    }
}
