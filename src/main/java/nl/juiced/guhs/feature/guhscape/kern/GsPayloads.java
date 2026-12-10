package nl.juiced.guhs.feature.guhscape.kern;

import java.util.List;
import java.util.function.Consumer;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.feature.guhscape.actie.GsKlikken;

/**
 * The kern network of Guhscape. Server -> client: {@link Stap} (where your guh walks this game tick), {@link Splat} (a hitsplat +
 * HP bar), {@link Status} (your Levenspunten + run), {@link OpenLogin} (the retro guh-pc's login screen). Client -> server:
 * {@link Klik} (a menu choice in the world), {@link Rennen}, {@link Inloggen}, {@link Uitloggen}.
 */
public final class GsPayloads {
    /** Client hooks (set by GsKernClient; common code never touches client classes). */
    public static Consumer<Stap> stapOntvanger = s -> {
    };
    public static Consumer<Splat> splatOntvanger = s -> {
    };
    public static Consumer<Status> statusOntvanger = s -> {
    };
    public static Runnable loginOntvanger = () -> {
    };

    private GsPayloads() {
    }

    /**
     * The tiles your guh walks this game tick (0, 1 or 2; the client walks them smoothly in one game tick), what to look at, whether
     * the path ends here, and reset = jump there at once (a teleport).
     */
    public record Stap(List<Vec3> punten, @Nullable Vec3 kijk, boolean einde, boolean reset, boolean rennen) implements CustomPacketPayload {
        public static final Type<Stap> TYPE = new Type<>(Guhs.id("gs_stap"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Stap> STREAM_CODEC = StreamCodec.ofMember(Stap::schrijf, Stap::lees);

        private void schrijf(RegistryFriendlyByteBuf b) {
            b.writeVarInt(punten.size());
            for (Vec3 v : punten) {
                b.writeDouble(v.x);
                b.writeDouble(v.y);
                b.writeDouble(v.z);
            }
            b.writeBoolean(kijk != null);
            if (kijk != null) {
                b.writeDouble(kijk.x);
                b.writeDouble(kijk.y);
                b.writeDouble(kijk.z);
            }
            b.writeBoolean(einde);
            b.writeBoolean(reset);
            b.writeBoolean(rennen);
        }

        private static Stap lees(RegistryFriendlyByteBuf b) {
            int n = Math.min(b.readVarInt(), 16);
            java.util.ArrayList<Vec3> l = new java.util.ArrayList<>(n);
            for (int i = 0; i < n; i++) {
                l.add(new Vec3(b.readDouble(), b.readDouble(), b.readDouble()));
            }
            Vec3 k = b.readBoolean() ? new Vec3(b.readDouble(), b.readDouble(), b.readDouble()) : null;
            return new Stap(l, k, b.readBoolean(), b.readBoolean(), b.readBoolean());
        }

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** Kinds of hitsplat. */
    public static final int SPLAT_RAAK = 0, SPLAT_MIS = 1, SPLAT_HEEL = 2;

    /** A hitsplat on an entity (damage, kind) and its HP now (for the bar above it). */
    public record Splat(int entity, int schade, int soort, int hp, int max) implements CustomPacketPayload {
        public static final Type<Splat> TYPE = new Type<>(Guhs.id("gs_splat"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Splat> STREAM_CODEC = StreamCodec.ofMember((s, b) -> {
            b.writeVarInt(s.entity);
            b.writeVarInt(s.schade);
            b.writeVarInt(s.soort);
            b.writeVarInt(s.hp);
            b.writeVarInt(s.max);
        }, b -> new Splat(b.readVarInt(), b.readVarInt(), b.readVarInt(), b.readVarInt(), b.readVarInt()));

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** Your Levenspunten (now / max) and whether you run. */
    public record Status(int hp, int max, boolean rennen) implements CustomPacketPayload {
        public static final Type<Status> TYPE = new Type<>(Guhs.id("gs_status"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Status> STREAM_CODEC = StreamCodec.ofMember((s, b) -> {
            b.writeVarInt(s.hp);
            b.writeVarInt(s.max);
            b.writeBoolean(s.rennen);
        }, b -> new Status(b.readVarInt(), b.readVarInt(), b.readBoolean()));

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** Open the retro guh-pc's login screen. */
    public record OpenLogin() implements CustomPacketPayload {
        public static final Type<OpenLogin> TYPE = new Type<>(Guhs.id("gs_open_login"));
        public static final StreamCodec<RegistryFriendlyByteBuf, OpenLogin> STREAM_CODEC = StreamCodec.unit(new OpenLogin());

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /**
     * A choice in the world: {@code actie} = loop | hak | aanval | pak | onderzoek | bank; {@code entity} = the entity id (or -1),
     * {@code pos} = the clicked tile / block.
     */
    public record Klik(String actie, int entity, BlockPos pos) implements CustomPacketPayload {
        public static final Type<Klik> TYPE = new Type<>(Guhs.id("gs_klik"));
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

    /** Run on / off (the run orb of the ui slice, or the R key). */
    public record Rennen(boolean aan) implements CustomPacketPayload {
        public static final Type<Rennen> TYPE = new Type<>(Guhs.id("gs_rennen"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Rennen> STREAM_CODEC = StreamCodec.ofMember((s, b) -> b.writeBoolean(s.aan),
                b -> new Rennen(b.readBoolean()));

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** The "Inloggen" button of the login screen. */
    public record Inloggen() implements CustomPacketPayload {
        public static final Type<Inloggen> TYPE = new Type<>(Guhs.id("gs_inloggen"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Inloggen> STREAM_CODEC = StreamCodec.unit(new Inloggen());

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** Log out of Guhscape (back home). */
    public record Uitloggen() implements CustomPacketPayload {
        public static final Type<Uitloggen> TYPE = new Type<>(Guhs.id("gs_uitloggen"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Uitloggen> STREAM_CODEC = StreamCodec.unit(new Uitloggen());

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public static void register(PayloadRegistrar r) {
        r.playToClient(Stap.TYPE, Stap.STREAM_CODEC, (p, c) -> stapOntvanger.accept(p));
        r.playToClient(Splat.TYPE, Splat.STREAM_CODEC, (p, c) -> splatOntvanger.accept(p));
        r.playToClient(Status.TYPE, Status.STREAM_CODEC, (p, c) -> statusOntvanger.accept(p));
        r.playToClient(OpenLogin.TYPE, OpenLogin.STREAM_CODEC, (p, c) -> loginOntvanger.run());
        r.playToServer(Klik.TYPE, Klik.STREAM_CODEC, (p, c) -> opServer(c, sp -> GsKlikken.klik(sp, p)));
        r.playToServer(Rennen.TYPE, Rennen.STREAM_CODEC, (p, c) -> opServer(c, sp -> GsKern.zetRennen(sp, p.aan)));
        r.playToServer(Inloggen.TYPE, Inloggen.STREAM_CODEC, (p, c) -> opServer(c, GsKern::inloggen));
        r.playToServer(Uitloggen.TYPE, Uitloggen.STREAM_CODEC, (p, c) -> opServer(c, GsKern::uitloggen));
        GsPadZien.register(r);   // (loop fix: dev path overlay + frame log)
    }

    private static void opServer(IPayloadContext c, Consumer<ServerPlayer> doe) {
        if (c.player() instanceof ServerPlayer sp) {
            doe.accept(sp);
        }
    }

    public static void stuur(ServerPlayer p, CustomPacketPayload payload) {
        PacketDistributor.sendToPlayer(p, payload);
    }

    /** To every player who can see this entity (and the entity itself when it is a player). */
    public static void stuurRond(net.minecraft.world.entity.Entity e, CustomPacketPayload payload) {
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(e, payload);
    }
}
