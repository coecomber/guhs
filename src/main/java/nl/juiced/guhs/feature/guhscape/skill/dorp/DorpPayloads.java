package nl.juiced.guhs.feature.guhscape.skill.dorp;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import nl.juiced.guhs.Guhs;

/**
 * skills-dorp network: server -> client {@link Vakken}, the state of YOUR patches and compost bins (all of them, each time; a dozen
 * at most). The client handler is set by {@code client.DorpClient} (a static consumer: common code never touches client classes).
 */
public final class DorpPayloads {
    /** Fases of a patch / bin as the client draws them. */
    public static final int LEEG = 0, GROEIT = 1, ZIEK = 2, DOOD = 3, KLAAR = 4;
    public static final int BAK_OPEN = 0, BAK_ROT = 2, BAK_KLAAR = 3;

    /** One patch or bin: its plek id, fase, crop (Gewas ordinal, -1 none), visual stage 0..7, weeds 0..3, and an extra (bin: count). */
    public record Toestand(String plek, int fase, int gewas, int stadium, int onkruid, int extra) {
    }

    public record Vakken(List<Toestand> lijst) implements CustomPacketPayload {
        public static final Type<Vakken> TYPE = new Type<>(Guhs.id("gs_dorp_vakken"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Vakken> STREAM_CODEC = StreamCodec.ofMember(Vakken::schrijf, Vakken::lees);

        private void schrijf(RegistryFriendlyByteBuf b) {
            b.writeVarInt(lijst.size());
            for (Toestand t : lijst) {
                b.writeUtf(t.plek(), 64);
                b.writeByte(t.fase());
                b.writeByte(t.gewas());
                b.writeByte(t.stadium());
                b.writeByte(t.onkruid());
                b.writeVarInt(t.extra());
            }
        }

        private static Vakken lees(RegistryFriendlyByteBuf b) {
            int n = Math.min(256, b.readVarInt());
            List<Toestand> l = new ArrayList<>(n);
            for (int i = 0; i < n; i++) {
                l.add(new Toestand(b.readUtf(64), b.readByte(), b.readByte(), b.readByte(), b.readByte(), b.readVarInt()));
            }
            return new Vakken(l);
        }

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public static Consumer<Vakken> vakkenOntvanger = v -> {
    };

    private DorpPayloads() {
    }

    static void register(PayloadRegistrar r) {
        r.playToClient(Vakken.TYPE, Vakken.STREAM_CODEC, (p, c) -> vakkenOntvanger.accept(p));
    }

    static void stuur(ServerPlayer p, CustomPacketPayload m) {
        PacketDistributor.sendToPlayer(p, m);
    }
}
