package nl.juiced.guhs.feature.guhscape.quest;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import javax.annotation.Nullable;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import nl.juiced.guhs.Guhs;

/**
 * The quests' network. Server -> client: {@link Staat} (the quest list, journals, quest points, the followed quest's tracker),
 * {@link Gesprek} (a line or a choice of the conversation box, or "close"), {@link Voltooid} (the "Quest voltooid!" scroll).
 * Client -> server: {@link Antwoord} (continue / a choice / close), {@link Volg} (follow a quest), {@link VraagStaat}.
 * Client handlers are static consumers set by {@code quest.client.GsQuestClient}.
 */
public final class GsQuestPayloads {
    private static final org.slf4j.Logger LOG = com.mojang.logging.LogUtils.getLogger();

    public static Consumer<Staat> staatOntvanger = s -> {
    };
    public static Consumer<Gesprek> gesprekOntvanger = s -> {
    };
    public static Consumer<Voltooid> voltooidOntvanger = s -> {
    };

    private GsQuestPayloads() {
    }

    // ---- bits -----------------------------------------------------------------------------------------------------------------

    static void comp(RegistryFriendlyByteBuf b, Component c) {
        ComponentSerialization.TRUSTED_STREAM_CODEC.encode(b, c);
    }

    static Component comp(RegistryFriendlyByteBuf b) {
        return ComponentSerialization.TRUSTED_STREAM_CODEC.decode(b);
    }

    static void comps(RegistryFriendlyByteBuf b, List<Component> l) {
        b.writeVarInt(l.size());
        for (Component c : l) {
            comp(b, c);
        }
    }

    static List<Component> comps(RegistryFriendlyByteBuf b) {
        int n = Math.min(256, b.readVarInt());
        List<Component> l = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            l.add(comp(b));
        }
        return l;
    }

    static void vinken(RegistryFriendlyByteBuf b, List<GsQuest.Vink> l) {
        b.writeVarInt(l.size());
        for (GsQuest.Vink v : l) {
            comp(b, v.tekst());
            b.writeBoolean(v.klaar());
        }
    }

    static List<GsQuest.Vink> vinken(RegistryFriendlyByteBuf b) {
        int n = Math.min(256, b.readVarInt());
        List<GsQuest.Vink> l = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            l.add(new GsQuest.Vink(comp(b), b.readBoolean()));
        }
        return l;
    }

    static void schrijfTracker(RegistryFriendlyByteBuf b, @Nullable GsQuest.Tracker t) {
        b.writeBoolean(t != null);
        if (t == null) {
            return;
        }
        comp(b, t.stap());
        vinken(b, t.lijst());
        b.writeBoolean(t.doel() != null);
        if (t.doel() != null) {
            b.writeDouble(t.doel().pos().x);
            b.writeDouble(t.doel().pos().y);
            b.writeDouble(t.doel().pos().z);
            b.writeVarInt(t.doel().entity() + 1);
        }
    }

    @Nullable
    static GsQuest.Tracker leesTracker(RegistryFriendlyByteBuf b) {
        if (!b.readBoolean()) {
            return null;
        }
        Component stap = comp(b);
        List<GsQuest.Vink> lijst = vinken(b);
        GsQuest.Doel doel = null;
        if (b.readBoolean()) {
            doel = new GsQuest.Doel(new Vec3(b.readDouble(), b.readDouble(), b.readDouble()), b.readVarInt() - 1);
        }
        return new GsQuest.Tracker(stap, lijst, doel);
    }

    // ---- server -> client ---------------------------------------------------------------------------------------------------

    /** One quest as the list and its journal show it. Status 0/1/2 = red/yellow/green. */
    public record Rij(String id, Component naam, Component groep, int status, int qp, boolean eisenOk, List<GsQuest.Vink> eisen,
            List<GsQuest.Regel> dagboek, List<Component> beloningen) {
        void schrijf(RegistryFriendlyByteBuf b) {
            b.writeUtf(id);
            comp(b, naam);
            comp(b, groep);
            b.writeVarInt(status);
            b.writeVarInt(qp);
            b.writeBoolean(eisenOk);
            vinken(b, eisen);
            b.writeVarInt(dagboek.size());
            for (GsQuest.Regel r : dagboek) {
                comp(b, r.tekst());
                b.writeBoolean(r.klaar());
            }
            comps(b, beloningen);
        }

        static Rij lees(RegistryFriendlyByteBuf b) {
            String id = b.readUtf();
            Component naam = comp(b), groep = comp(b);
            int status = b.readVarInt(), qp = b.readVarInt();
            boolean ok = b.readBoolean();
            List<GsQuest.Vink> eisen = vinken(b);
            int n = Math.min(256, b.readVarInt());
            List<GsQuest.Regel> dagboek = new ArrayList<>(n);
            for (int i = 0; i < n; i++) {
                dagboek.add(new GsQuest.Regel(comp(b), b.readBoolean()));
            }
            return new Rij(id, naam, groep, status, qp, ok, eisen, dagboek, comps(b));
        }
    }

    /** The whole quest state of a player (sent when it changed). */
    public record Staat(int qp, int qpMax, String gevolgd, List<Rij> rijen, @Nullable GsQuest.Tracker tracker) implements CustomPacketPayload {
        public static final Type<Staat> TYPE = new Type<>(Guhs.id("gs_quest_staat"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Staat> STREAM_CODEC = StreamCodec.ofMember(Staat::schrijf, Staat::lees);

        private void schrijf(RegistryFriendlyByteBuf b) {
            b.writeVarInt(qp);
            b.writeVarInt(qpMax);
            b.writeUtf(gevolgd);
            b.writeVarInt(rijen.size());
            for (Rij r : rijen) {
                r.schrijf(b);
            }
            schrijfTracker(b, tracker);
        }

        private static Staat lees(RegistryFriendlyByteBuf b) {
            int qp = b.readVarInt(), max = b.readVarInt();
            String g = b.readUtf();
            int n = Math.min(512, b.readVarInt());
            List<Rij> l = new ArrayList<>(n);
            for (int i = 0; i < n; i++) {
                l.add(Rij.lees(b));
            }
            return new Staat(qp, max, g, l, leesTracker(b));
        }

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /**
     * The conversation box: soort 0 = a line (click to continue), 1 = a choice ({@code keuzes}), 2 = close. {@code entity}: the
     * speaking townsguh for the portrait (-1: a plain guh), {@code jij}: the player speaks (portrait on the right).
     */
    public record Gesprek(int soort, Component naam, int gezicht, int entity, boolean jij, Component tekst, List<Component> keuzes)
            implements CustomPacketPayload {
        public static final Type<Gesprek> TYPE = new Type<>(Guhs.id("gs_quest_gesprek"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Gesprek> STREAM_CODEC = StreamCodec.ofMember(Gesprek::schrijf, Gesprek::lees);
        public static final Gesprek DICHT = new Gesprek(2, Component.empty(), 0, -1, false, Component.empty(), List.of());

        private void schrijf(RegistryFriendlyByteBuf b) {
            b.writeVarInt(soort);
            comp(b, naam);
            b.writeVarInt(gezicht);
            b.writeVarInt(entity + 1);
            b.writeBoolean(jij);
            comp(b, tekst);
            comps(b, keuzes);
        }

        private static Gesprek lees(RegistryFriendlyByteBuf b) {
            return new Gesprek(b.readVarInt(), comp(b), b.readVarInt(), b.readVarInt() - 1, b.readBoolean(), comp(b), comps(b));
        }

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** The "Quest voltooid!" scroll. */
    public record Voltooid(Component naam, int qp, int qpTotaal, List<Component> beloningen) implements CustomPacketPayload {
        public static final Type<Voltooid> TYPE = new Type<>(Guhs.id("gs_quest_voltooid"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Voltooid> STREAM_CODEC = StreamCodec.ofMember(Voltooid::schrijf, Voltooid::lees);

        private void schrijf(RegistryFriendlyByteBuf b) {
            comp(b, naam);
            b.writeVarInt(qp);
            b.writeVarInt(qpTotaal);
            comps(b, beloningen);
        }

        private static Voltooid lees(RegistryFriendlyByteBuf b) {
            return new Voltooid(comp(b), b.readVarInt(), b.readVarInt(), comps(b));
        }

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    // ---- client -> server ---------------------------------------------------------------------------------------------------

    /** -1 = continue, -2 = close, 0.. = the choice. */
    public record Antwoord(int keuze) implements CustomPacketPayload {
        public static final Type<Antwoord> TYPE = new Type<>(Guhs.id("gs_quest_antwoord"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Antwoord> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Antwoord::keuze,
                Antwoord::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record Volg(String id) implements CustomPacketPayload {
        public static final Type<Volg> TYPE = new Type<>(Guhs.id("gs_quest_volg"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Volg> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.STRING_UTF8, Volg::id, Volg::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record VraagStaat() implements CustomPacketPayload {
        public static final Type<VraagStaat> TYPE = new Type<>(Guhs.id("gs_quest_vraag"));
        public static final StreamCodec<RegistryFriendlyByteBuf, VraagStaat> STREAM_CODEC = StreamCodec.unit(new VraagStaat());

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    // ---- sending / registering ------------------------------------------------------------------------------------------------

    /** To one player; a gametest mock player without a connection is skipped quietly. */
    public static void stuur(ServerPlayer p, CustomPacketPayload m) {
        try {
            PacketDistributor.sendToPlayer(p, m);
        } catch (RuntimeException e) {
            LOG.debug("guhscape quests: could not send {} to {}: {}", m.type().id(), p.getName().getString(), e.toString());
        }
    }

    static void register(PayloadRegistrar r) {
        r.playToClient(Staat.TYPE, Staat.STREAM_CODEC, (p, c) -> staatOntvanger.accept(p));
        r.playToClient(Gesprek.TYPE, Gesprek.STREAM_CODEC, (p, c) -> gesprekOntvanger.accept(p));
        r.playToClient(Voltooid.TYPE, Voltooid.STREAM_CODEC, (p, c) -> voltooidOntvanger.accept(p));
        r.playToServer(Antwoord.TYPE, Antwoord.STREAM_CODEC, (p, c) -> {
            if (c.player() instanceof ServerPlayer sp) {
                GsGesprek.antwoord(sp, p.keuze());
            }
        });
        r.playToServer(Volg.TYPE, Volg.STREAM_CODEC, (p, c) -> {
            if (c.player() instanceof ServerPlayer sp) {
                GsQuests.volg(sp, p.id());
            }
        });
        r.playToServer(VraagStaat.TYPE, VraagStaat.STREAM_CODEC, (p, c) -> {
            if (c.player() instanceof ServerPlayer sp) {
                GsQuests.syncNu(sp);
            }
        });
    }
}
