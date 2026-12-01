package nl.juiced.guhs.feature.vadsrijk.zone9.spullen;

import java.util.UUID;
import java.util.function.Consumer;

import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import nl.juiced.guhs.Guhs;

/** Zone 9, the clothes on feet, legs and chest: what everyone wears, what you have, and a click in the wardrobe. */
public final class Z9KlerenPayloads {
    /** Server to every client: what this player wears ({@link Z9Kleren#uiterlijk}). */
    public record Uiterlijk(UUID speler, CompoundTag data) implements CustomPacketPayload {
        public static final Type<Uiterlijk> TYPE = new Type<>(Guhs.id("vr_z9_kleren"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Uiterlijk> STREAM_CODEC = StreamCodec.composite(UUIDUtil.STREAM_CODEC, Uiterlijk::speler,
                ByteBufCodecs.COMPOUND_TAG, Uiterlijk::data, Uiterlijk::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** Server to own client: what you have ({@link Z9Kleren#kast}). */
    public record Kast(CompoundTag data) implements CustomPacketPayload {
        public static final Type<Kast> TYPE = new Type<>(Guhs.id("vr_z9_klerenkast"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Kast> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.COMPOUND_TAG, Kast::data, Kast::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** Client to server: wear this piece at this place ("" = take it off). */
    public record Kies(String plek, String id) implements CustomPacketPayload {
        public static final Type<Kies> TYPE = new Type<>(Guhs.id("vr_z9_kleren_kies"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Kies> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.stringUtf8(32), Kies::plek,
                ByteBufCodecs.stringUtf8(32), Kies::id, Kies::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** Set by the client. */
    public static Consumer<Uiterlijk> uiterlijk = u -> {
    };
    public static Consumer<Kast> kast = k -> {
    };

    private Z9KlerenPayloads() {
    }

    static void register(PayloadRegistrar r) {
        r.playToClient(Uiterlijk.TYPE, Uiterlijk.STREAM_CODEC, (p, c) -> uiterlijk.accept(p));
        r.playToClient(Kast.TYPE, Kast.STREAM_CODEC, (p, c) -> kast.accept(p));
        r.playToServer(Kies.TYPE, Kies.STREAM_CODEC, (p, c) -> {
            if (c.player() instanceof ServerPlayer sp) {
                sp.level().getServer().execute(() -> Z9Kleren.kies(sp, p.plek(), p.id()));
            }
        });
    }

    static void stuur(ServerPlayer p, CustomPacketPayload s) {
        if (p.connection == null) {
            return;
        }
        try {
            PacketDistributor.sendToPlayer(p, s);
        } catch (RuntimeException e) {
            // (a gametest player without a real channel)
        }
    }
}
