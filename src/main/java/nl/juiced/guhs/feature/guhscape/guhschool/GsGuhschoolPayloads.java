package nl.juiced.guhs.feature.guhscape.guhschool;

import java.util.function.Consumer;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import nl.juiced.guhs.Guhs;

/**
 * The Guhschool's own network (so the kern's GsPayloads / GsKlikken stay untouched). Client -> server: {@link Klik} (a menu line of
 * this slice: "praat", "onderzoek", "overslaan", "instappen"), {@link Kies} (the choice screen). Server -> client: {@link Keuze} (open
 * the choice "Rondleiding / Overslaan"), {@link Fade} (the boat ride's fade to black and back).
 */
public final class GsGuhschoolPayloads {
    /** Client hooks (set by the client side; common code never touches client classes). */
    public static Consumer<Keuze> keuzeOntvanger = k -> {
    };
    public static Consumer<Fade> fadeOntvanger = f -> {
    };

    private GsGuhschoolPayloads() {
    }

    public record Klik(String actie, int entity, BlockPos pos) implements CustomPacketPayload {
        public static final Type<Klik> TYPE = new Type<>(Guhs.id("gs_guhschool_klik"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Klik> STREAM_CODEC = StreamCodec.ofMember((s, b) -> {
            b.writeUtf(s.actie, 32);
            b.writeVarInt(s.entity);
            b.writeBlockPos(s.pos);
        }, b -> new Klik(b.readUtf(32), b.readVarInt(), b.readBlockPos()));

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record Kies(boolean overslaan) implements CustomPacketPayload {
        public static final Type<Kies> TYPE = new Type<>(Guhs.id("gs_guhschool_kies"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Kies> STREAM_CODEC = StreamCodec.ofMember((k, b) -> b.writeBoolean(k.overslaan),
                b -> new Kies(b.readBoolean()));

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** Client -> server (golf 3 tutorial): what the client saw ("tab.3", "camera", "zoom", "rechtsklik.juf_wijsvinger"). */
    public record Meld(String wat) implements CustomPacketPayload {
        public static final Type<Meld> TYPE = new Type<>(Guhs.id("gs_guhschool_meld"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Meld> STREAM_CODEC = StreamCodec.ofMember((m, b) -> b.writeUtf(m.wat, 64),
                b -> new Meld(b.readUtf(64)));

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record Keuze() implements CustomPacketPayload {
        public static final Type<Keuze> TYPE = new Type<>(Guhs.id("gs_guhschool_keuze"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Keuze> STREAM_CODEC = StreamCodec.unit(new Keuze());

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** Fade: ticks to black, ticks black, ticks back. */
    public record Fade(int uit, int zwart, int in) implements CustomPacketPayload {
        public static final Type<Fade> TYPE = new Type<>(Guhs.id("gs_guhschool_fade"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Fade> STREAM_CODEC = StreamCodec.ofMember((f, b) -> {
            b.writeVarInt(f.uit);
            b.writeVarInt(f.zwart);
            b.writeVarInt(f.in);
        }, b -> new Fade(b.readVarInt(), b.readVarInt(), b.readVarInt()));

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public static void register(PayloadRegistrar r) {
        r.playToServer(Klik.TYPE, Klik.STREAM_CODEC, (p, c) -> {
            if (c.player() instanceof ServerPlayer sp) {
                GsGuhschool.klik(sp, p);
            }
        });
        r.playToServer(Kies.TYPE, Kies.STREAM_CODEC, (p, c) -> {
            if (c.player() instanceof ServerPlayer sp) {
                GsGuhschool.kies(sp, p.overslaan());
            }
        });
        r.playToServer(Meld.TYPE, Meld.STREAM_CODEC, (p, c) -> {
            if (c.player() instanceof ServerPlayer sp) {
                GsGuhschool.meldVanClient(sp, p.wat());
            }
        });
        r.playToClient(Keuze.TYPE, Keuze.STREAM_CODEC, (p, c) -> keuzeOntvanger.accept(p));
        r.playToClient(Fade.TYPE, Fade.STREAM_CODEC, (p, c) -> fadeOntvanger.accept(p));
    }
}
