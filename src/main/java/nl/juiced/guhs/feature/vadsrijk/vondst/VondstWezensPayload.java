package nl.juiced.guhs.feature.vadsrijk.vondst;

import java.util.Map;
import java.util.TreeMap;
import java.util.function.Consumer;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import nl.juiced.guhs.Guhs;

/** The creatures near you that your quests still need ({@link VondstWezens}): entity id -> mark colour (server -> client). */
public record VondstWezensPayload(Map<Integer, Integer> merken) implements CustomPacketPayload {
    public static final Type<VondstWezensPayload> TYPE = new Type<>(Guhs.id("vr_vondst_wezens"));
    public static final StreamCodec<RegistryFriendlyByteBuf, VondstWezensPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.<RegistryFriendlyByteBuf, Integer, Integer, Map<Integer, Integer>>map(n -> new TreeMap<>(), ByteBufCodecs.VAR_INT, ByteBufCodecs.INT, 256),
            VondstWezensPayload::merken, VondstWezensPayload::new);

    /** Set by the client class. */
    public static Consumer<VondstWezensPayload> ontvanger = s -> {
    };

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void register(PayloadRegistrar r) {
        r.playToClient(TYPE, STREAM_CODEC, (m, c) -> ontvanger.accept(m));
    }

    static void stuur(ServerPlayer p, Map<Integer, Integer> merken) {
        if (p.connection != null) {
            PacketDistributor.sendToPlayer(p, new VondstWezensPayload(merken));
        }
    }
}
