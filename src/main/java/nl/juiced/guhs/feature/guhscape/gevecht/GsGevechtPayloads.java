package nl.juiced.guhs.feature.guhscape.gevecht;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.feature.guhscape.skill.GsSkill;

/**
 * Guhscape combat: its own network messages. Client -> server: {@link Invoer} (one click in the tabs Uitrusting / Gebeden /
 * Spreuken / Gevecht or on an orb; worked off in phase 1 of the next game tick). Server -> client: {@link Staat} (everything the
 * tabs show, when something changed) and {@link Tik} (every game tick: the beat for the flick help and the metronome).
 */
public final class GsGevechtPayloads {
    private static final org.slf4j.Logger LOG = com.mojang.logging.LogUtils.getLogger();

    public static Consumer<Staat> staatOntvanger = s -> {
    };
    public static Consumer<Tik> tikOntvanger = s -> {
    };
    public static Consumer<Tab> tabOntvanger = s -> {
    };

    /** Server -> client (dev command, AutoCheck): open this side panel tab; extra 1 = Uitrusting with the bonus overview. */
    public record Tab(int tab, int extra) implements CustomPacketPayload {
        public static final Type<Tab> TYPE = new Type<>(Guhs.id("gs_gevecht_tab"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Tab> STREAM_CODEC = StreamCodec.ofMember((s, b) -> {
            b.writeVarInt(s.tab);
            b.writeVarInt(s.extra);
        }, b -> new Tab(b.readVarInt(), b.readVarInt()));

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    private GsGevechtPayloads() {
    }

    /** Client -> server: soort = eet | drink | hanteer | draag | uit | begraaf | gebed | snel | snel_kies | stijl | terugslaan | spec | spreuk | autocast | werp. */
    public record Invoer(String soort, int a, int b) implements CustomPacketPayload {
        public static final Type<Invoer> TYPE = new Type<>(Guhs.id("gs_gevecht_invoer"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Invoer> STREAM_CODEC = StreamCodec.ofMember((s, b) -> {
            b.writeUtf(s.soort, 24);
            b.writeVarInt(s.a);
            b.writeVarInt(s.b);
        }, b -> new Invoer(b.readUtf(24), b.readVarInt(), b.readVarInt()));

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** Server -> client: the beat of a game tick, the active prayers and the prayer points. */
    public record Tik(long nu, long actief, int punten) implements CustomPacketPayload {
        public static final Type<Tik> TYPE = new Type<>(Guhs.id("gs_gevecht_tik"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Tik> STREAM_CODEC = StreamCodec.ofMember((s, b) -> {
            b.writeVarLong(s.nu);
            b.writeLong(s.actief);
            b.writeVarInt(s.punten);
        }, b -> new Tik(b.readVarLong(), b.readLong(), b.readVarInt()));

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** Server -> client: everything the combat tabs show. */
    public record Staat(List<ItemStack> uitrusting, int[] bonus, int wapen, int stijl, int snelheid, boolean terugslaan, boolean specAan, int spec,
                        String specId, long actief, long snel, int punten, int[] boost, String autocast, boolean boekS, boolean boekH,
                        int gevechtsLevel, int[] levels) implements CustomPacketPayload {
        public static final Type<Staat> TYPE = new Type<>(Guhs.id("gs_gevecht_staat"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Staat> STREAM_CODEC = StreamCodec.ofMember(Staat::schrijf, Staat::lees);

        static Staat van(ServerPlayer p, GsGevechtData d) {
            GsWapenSoort w = GsUitrusting.wapen(p);
            int snelheid = Math.max(1, w.snelheid - (GsUitrusting.stijl(p).soort() == GsWapenSoort.StijlSoort.SNEL ? 1 : 0));
            String spec = GsSpec.vanWapen(p);
            return new Staat(new ArrayList<>(d.uitrusting), GsUitrusting.bonussen(p), w.ordinal(), Math.min(d.stijl, w.stijlen.size() - 1), snelheid,
                    d.terugslaan, d.specAan, d.spec, spec == null ? "" : spec, d.actief, d.snelGebeden, GsGebeden.punten(p), d.boost.clone(),
                    d.autocast, d.boekSchutter, d.boekHertog, nl.juiced.guhs.feature.guhscape.skill.GsSkills.gevechtsLevel(
                            nl.juiced.guhs.feature.guhscape.skill.GsSkills.alle(p)), levels(p));
        }

        private static int[] levels(ServerPlayer p) {
            int[] l = new int[GsSkill.AANTAL];
            for (GsSkill s : GsSkill.values()) {
                l[s.ordinal()] = nl.juiced.guhs.feature.guhscape.skill.GsSkills.level(p, s);
            }
            return l;
        }

        private void schrijf(RegistryFriendlyByteBuf b) {
            b.writeVarInt(uitrusting.size());
            for (ItemStack st : uitrusting) {
                ItemStack.OPTIONAL_STREAM_CODEC.encode(b, st.isEmpty() ? ItemStack.EMPTY : st.copyWithCount(Math.min(99, st.getCount())));
                b.writeVarInt(st.getCount());
            }
            b.writeVarIntArray(bonus);
            b.writeVarInt(wapen);
            b.writeVarInt(stijl);
            b.writeVarInt(snelheid);
            b.writeBoolean(terugslaan);
            b.writeBoolean(specAan);
            b.writeVarInt(spec);
            b.writeUtf(specId, 32);
            b.writeLong(actief);
            b.writeLong(snel);
            b.writeVarInt(punten);
            b.writeVarIntArray(boost);
            b.writeUtf(autocast, 32);
            b.writeBoolean(boekS);
            b.writeBoolean(boekH);
            b.writeVarInt(gevechtsLevel);
            b.writeVarIntArray(levels);
        }

        private static Staat lees(RegistryFriendlyByteBuf b) {
            int n = Math.min(b.readVarInt(), 16);
            List<ItemStack> l = new ArrayList<>(n);
            for (int i = 0; i < n; i++) {
                ItemStack st = ItemStack.OPTIONAL_STREAM_CODEC.decode(b);
                int c = b.readVarInt();
                if (!st.isEmpty()) {
                    st.setCount(Math.max(1, c));
                }
                l.add(st);
            }
            return new Staat(l, b.readVarIntArray(32), b.readVarInt(), b.readVarInt(), b.readVarInt(), b.readBoolean(), b.readBoolean(), b.readVarInt(),
                    b.readUtf(32), b.readLong(), b.readLong(), b.readVarInt(), b.readVarIntArray(GsSkill.AANTAL + 4), b.readUtf(32), b.readBoolean(),
                    b.readBoolean(), b.readVarInt(), b.readVarIntArray(GsSkill.AANTAL + 4));
        }

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public static void stuur(ServerPlayer p, CustomPacketPayload m) {
        try {
            PacketDistributor.sendToPlayer(p, m);
        } catch (RuntimeException e) {
            LOG.debug("guhscape gevecht: could not send {} to {}: {}", m.type().id(), p.getName().getString(), e.toString());
        }
    }

    static void register(PayloadRegistrar r) {
        r.playToServer(Invoer.TYPE, Invoer.STREAM_CODEC, (p, c) -> {
            if (c.player() instanceof ServerPlayer sp) {
                GsGevechtTick.voegToe(sp, p.soort(), p.a(), p.b());
            }
        });
        r.playToClient(Staat.TYPE, Staat.STREAM_CODEC, (p, c) -> staatOntvanger.accept(p));
        r.playToClient(Tik.TYPE, Tik.STREAM_CODEC, (p, c) -> tikOntvanger.accept(p));
        r.playToClient(Tab.TYPE, Tab.STREAM_CODEC, (p, c) -> tabOntvanger.accept(p));
    }
}
