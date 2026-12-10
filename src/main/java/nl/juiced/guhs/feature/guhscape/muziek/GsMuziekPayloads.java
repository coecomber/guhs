package nl.juiced.guhs.feature.guhscape.muziek;

import java.util.List;
import java.util.function.Consumer;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import nl.juiced.guhs.Guhs;

/**
 * Guhscape music: server -> client, the ids of the unlocked tracks (all of them, each time; at most a handful). The client handler
 * is set by {@code client.GsMuziekClient} (a static consumer, so this class never touches client classes).
 */
public final class GsMuziekPayloads {
    public record Vrij(List<String> ids) implements CustomPacketPayload {
        public static final Type<Vrij> TYPE = new Type<>(Guhs.id("gs_muziek_vrij"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Vrij> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list(256)), Vrij::ids, Vrij::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public static Consumer<Vrij> vrijOntvanger = p -> {
    };

    private GsMuziekPayloads() {
    }

    static void register(PayloadRegistrar r) {
        r.playToClient(Vrij.TYPE, Vrij.STREAM_CODEC, (p, c) -> vrijOntvanger.accept(p));
    }
}
