package nl.juiced.guhs.feature.guhscape.ui;

import java.util.List;
import java.util.function.Consumer;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.feature.guhscape.inv.GsInventaris;

/**
 * Guhscape ui: the network messages of the interface. Client handlers are set by {@code client.ui.GsUiClient} (static
 * consumers, so this class never touches client classes). MECHANIEK 1.2 later batches the server -> client ones into kern's
 * {@code GsTickPakket}; for the POC they are separate messages.
 */
public final class GsUiPayloads {
    private static final org.slf4j.Logger LOG = com.mojang.logging.LogUtils.getLogger();

    /** Server -> client: every skill's XP in tenths (index = {@code GsSkill.ordinal()}). */
    public record Skills(List<Long> tienden) implements CustomPacketPayload {
        public static final Type<Skills> TYPE = new Type<>(Guhs.id("gs_ui_skills"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Skills> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_LONG.apply(ByteBufCodecs.list(64)), Skills::tienden, Skills::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** Server -> client: an XP drop ({@code tienden} gained) and, on a level up, the new level (else 0). */
    public record XpDrop(int skill, long tienden, int nieuwLevel) implements CustomPacketPayload {
        public static final Type<XpDrop> TYPE = new Type<>(Guhs.id("gs_ui_xpdrop"));
        public static final StreamCodec<RegistryFriendlyByteBuf, XpDrop> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, XpDrop::skill,
                ByteBufCodecs.VAR_LONG, XpDrop::tienden, ByteBufCodecs.VAR_INT, XpDrop::nieuwLevel, XpDrop::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** Server -> client: the 28 slots (EMPTY = free; a stackable's count may be above 99). */
    public record Inventaris(List<ItemStack> vakken) implements CustomPacketPayload {
        public static final Type<Inventaris> TYPE = new Type<>(Guhs.id("gs_ui_inventaris"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Inventaris> STREAM_CODEC = StreamCodec.composite(
                ItemStack.OPTIONAL_STREAM_CODEC.apply(ByteBufCodecs.list(GsInventaris.VAKKEN)), Inventaris::vakken, Inventaris::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** Server -> client: a game message for the chat panel ({@code soort}: see {@code GsBericht}). */
    public record Bericht(Component tekst, int soort) implements CustomPacketPayload {
        public static final Type<Bericht> TYPE = new Type<>(Guhs.id("gs_ui_bericht"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Bericht> STREAM_CODEC = StreamCodec.composite(ComponentSerialization.TRUSTED_STREAM_CODEC,
                Bericht::tekst, ByteBufCodecs.VAR_INT, Bericht::soort, Bericht::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** Server -> client: the orbs. hp/gebed -1 = unknown (the client shows the level); energie in hundredths of a % (0..10000). */
    public record Orbs(int hp, int gebed, int energie, boolean rennen) implements CustomPacketPayload {
        public static final Type<Orbs> TYPE = new Type<>(Guhs.id("gs_ui_orbs"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Orbs> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.INT, Orbs::hp,
                ByteBufCodecs.INT, Orbs::gebed, ByteBufCodecs.VAR_INT, Orbs::energie, ByteBufCodecs.BOOL, Orbs::rennen, Orbs::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** Server -> client: the dev test mode (the interface outside the dimension) on or off. */
    public record UiTest(boolean aan) implements CustomPacketPayload {
        public static final Type<UiTest> TYPE = new Type<>(Guhs.id("gs_ui_test"));
        public static final StreamCodec<RegistryFriendlyByteBuf, UiTest> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.BOOL, UiTest::aan, UiTest::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** Client -> server: an item action on a slot ({@code GsItemActie} id). */
    public record InvKlik(int vak, String actie) implements CustomPacketPayload {
        public static final Type<InvKlik> TYPE = new Type<>(Guhs.id("gs_ui_inv_klik"));
        public static final StreamCodec<RegistryFriendlyByteBuf, InvKlik> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, InvKlik::vak,
                ByteBufCodecs.stringUtf8(32), InvKlik::actie, InvKlik::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** Client -> server: drag slot a onto slot b (swap), or {@code gebruik} = use item a on item b. */
    public record InvTwee(int a, int b, boolean gebruik) implements CustomPacketPayload {
        public static final Type<InvTwee> TYPE = new Type<>(Guhs.id("gs_ui_inv_twee"));
        public static final StreamCodec<RegistryFriendlyByteBuf, InvTwee> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, InvTwee::a,
                ByteBufCodecs.VAR_INT, InvTwee::b, ByteBufCodecs.BOOL, InvTwee::gebruik, InvTwee::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** Client -> server: the run orb was clicked (the wanted state). */
    public record Rennen(boolean aan) implements CustomPacketPayload {
        public static final Type<Rennen> TYPE = new Type<>(Guhs.id("gs_ui_rennen"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Rennen> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.BOOL, Rennen::aan, Rennen::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** Client -> server: send me everything again (the interface just became visible). */
    public record VraagSync() implements CustomPacketPayload {
        public static final Type<VraagSync> TYPE = new Type<>(Guhs.id("gs_ui_vraag_sync"));
        public static final StreamCodec<RegistryFriendlyByteBuf, VraagSync> STREAM_CODEC = StreamCodec.unit(new VraagSync());

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public static Consumer<Skills> skillsOntvanger = p -> {
    };
    public static Consumer<XpDrop> dropOntvanger = p -> {
    };
    public static Consumer<Inventaris> invOntvanger = p -> {
    };
    public static Consumer<Bericht> berichtOntvanger = p -> {
    };
    public static Consumer<Orbs> orbsOntvanger = p -> {
    };
    public static Consumer<UiTest> testOntvanger = p -> {
    };

    private GsUiPayloads() {
    }

    /** Sends to one player; a player without a real connection (gametest mock) is skipped quietly. */
    public static void stuur(ServerPlayer p, CustomPacketPayload m) {
        try {
            PacketDistributor.sendToPlayer(p, m);
        } catch (RuntimeException e) {
            LOG.debug("guhscape ui: could not send {} to {}: {}", m.type().id(), p.getName().getString(), e.toString());
        }
    }

    static void register(PayloadRegistrar r) {
        r.playToClient(Skills.TYPE, Skills.STREAM_CODEC, (p, c) -> skillsOntvanger.accept(p));
        r.playToClient(XpDrop.TYPE, XpDrop.STREAM_CODEC, (p, c) -> dropOntvanger.accept(p));
        r.playToClient(Inventaris.TYPE, Inventaris.STREAM_CODEC, (p, c) -> invOntvanger.accept(p));
        r.playToClient(Bericht.TYPE, Bericht.STREAM_CODEC, (p, c) -> berichtOntvanger.accept(p));
        r.playToClient(Orbs.TYPE, Orbs.STREAM_CODEC, (p, c) -> orbsOntvanger.accept(p));
        r.playToClient(UiTest.TYPE, UiTest.STREAM_CODEC, (p, c) -> testOntvanger.accept(p));
        r.playToServer(InvKlik.TYPE, InvKlik.STREAM_CODEC, (p, c) -> {
            if (c.player() instanceof ServerPlayer sp) {
                GsInventaris.klik(sp, p.vak(), p.actie());
            }
        });
        r.playToServer(InvTwee.TYPE, InvTwee.STREAM_CODEC, (p, c) -> {
            if (c.player() instanceof ServerPlayer sp) {
                if (p.gebruik()) {
                    GsInventaris.gebruikOp(sp, p.a(), p.b());
                } else {
                    GsInventaris.wissel(sp, p.a(), p.b());
                }
            }
        });
        r.playToServer(Rennen.TYPE, Rennen.STREAM_CODEC, (p, c) -> {
            if (c.player() instanceof ServerPlayer sp) {
                GsOrbs.zetRennen(sp, p.aan());
            }
        });
        r.playToServer(VraagSync.TYPE, VraagSync.STREAM_CODEC, (p, c) -> {
            if (c.player() instanceof ServerPlayer sp) {
                GsUiFeature.syncAlles(sp);
            }
        });
    }
}
