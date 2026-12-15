package nl.juiced.guhs.feature.guhscape.skill.bos;

import java.util.List;
import java.util.function.Consumer;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import nl.juiced.guhs.Guhs;

/**
 * skills-bos, server -> client: a question ({@link GsBosKlik#vraag}): the lines of a small choice menu (e.g. the knife on a log:
 * pijlschachten / kortboog / langboog). The client answers with a kern click {@code bos_keuze:<n>}. The handler is set by
 * {@code client.GsBosClient} (a static consumer, so this class never touches client classes).
 */
public final class GsBosPayloads {
    public record Keuze(List<Component> regels) implements CustomPacketPayload {
        public static final Type<Keuze> TYPE = new Type<>(Guhs.id("gs_bos_keuze"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Keuze> STREAM_CODEC = StreamCodec.composite(
                ComponentSerialization.STREAM_CODEC.apply(ByteBufCodecs.list(16)), Keuze::regels, Keuze::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public static Consumer<Keuze> keuzeOntvanger = p -> {
    };

    private GsBosPayloads() {
    }

    public static void register(PayloadRegistrar r) {
        r.playToClient(Keuze.TYPE, Keuze.STREAM_CODEC, (p, c) -> keuzeOntvanger.accept(p));
    }
}
