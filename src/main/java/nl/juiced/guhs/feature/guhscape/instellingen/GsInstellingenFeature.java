package nl.juiced.guhs.feature.guhscape.instellingen;

import java.util.function.Consumer;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.feature.guhscape.kern.GsKern;
import nl.juiced.guhs.feature.guhscape.kern.GsLoper;
import nl.juiced.guhs.feature.guhscape.kern.GsTick;

/**
 * Guhs 1.14 Guhscape, golf 3 slice instellingen (common part): the settings themselves are client-only
 * ({@code client.instellingen}); the server only sends {@link Tik} after every game tick to each player in Guhscape: the tick
 * number and the tile the server has you on. The client's hulpjes use it: the tick metronome (a lamp / tick sound exactly on the
 * game tick) and the true-tile marker (where the server says you are, the client walks a little behind). 16 bytes per 0.6 s.
 * Called from Features / FeaturesClient (one line each).
 */
public final class GsInstellingenFeature {
    /** After a game tick: its number and your server tile. */
    public record Tik(long nu, BlockPos tegel) implements CustomPacketPayload {
        public static final Type<Tik> TYPE = new Type<>(Guhs.id("gs_hulp_tik"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Tik> STREAM_CODEC = StreamCodec.ofMember((t, b) -> {
            b.writeVarLong(t.nu);
            b.writeBlockPos(t.tegel);
        }, b -> new Tik(b.readVarLong(), b.readBlockPos()));

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** Client hook (set by {@code client.instellingen.GsInstellingenClient}). */
    public static Consumer<Tik> tikOntvanger = t -> {
    };

    private static long laatste = -1;

    private GsInstellingenFeature() {
    }

    public static void register(IEventBus modBus) {
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post e) -> {
            long nu = GsTick.nu();
            if (nu == laatste) {
                return;
            }
            laatste = nu;
            ServerLevel level = GsKern.level(e.getServer());
            if (level == null) {
                return;
            }
            for (ServerPlayer p : level.players()) {
                GsLoper l = GsTick.loper(p);
                PacketDistributor.sendToPlayer(p, new Tik(nu, l.tile != null ? l.tile : p.blockPosition()));
            }
        });
    }

    public static void payloads(PayloadRegistrar r) {
        r.playToClient(Tik.TYPE, Tik.STREAM_CODEC, (p, c) -> tikOntvanger.accept(p));
    }

    /** Client only (FeaturesClient). */
    public static void client(IEventBus modBus) {
        nl.juiced.guhs.feature.guhscape.client.instellingen.GsInstellingenClient.init(modBus);
    }
}
