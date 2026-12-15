package nl.juiced.guhs.feature.guhscape.skill.berg;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import nl.juiced.guhs.Guhs;

/**
 * The network of skills-berg. Server -> client: {@link Scherm} (open the make screen of a station: every recipe with what it needs,
 * green or red, worked out on the server). Client -> server: {@link Maak} (a recipe and how many; the server checks it again).
 */
public final class GsBergPayloads {
    /** Client hook (set by client.GsBergClient; common code never touches client classes). */
    public static Consumer<Scherm> schermOntvanger = s -> {
    };

    private GsBergPayloads() {
    }

    /** One thing it needs: the item (count 1, EMPTY if it does not exist yet), how many, how many you carry. */
    public record Eis(ItemStack icoon, Component naam, int nodig, int heb) {
        static final StreamCodec<RegistryFriendlyByteBuf, Eis> CODEC = StreamCodec.ofMember((e, b) -> {
            ItemStack.OPTIONAL_STREAM_CODEC.encode(b, e.icoon);
            ComponentSerialization.TRUSTED_STREAM_CODEC.encode(b, e.naam);
            b.writeVarInt(e.nodig);
            b.writeVarInt(e.heb);
        }, b -> new Eis(ItemStack.OPTIONAL_STREAM_CODEC.decode(b), ComponentSerialization.TRUSTED_STREAM_CODEC.decode(b), b.readVarInt(), b.readVarInt()));

        public boolean ok() {
            return heb >= nodig;
        }
    }

    /**
     * One cell of the screen. {@code bestaat} = the result item exists (another agent's weapon may not be there yet); {@code kan} =
     * how many you could make with what you carry now (0 = red).
     */
    public record Optie(String recept, String groep, ItemStack icoon, Component naam, int uitAantal, int level, int jouwLevel,
                        List<Eis> eisen, boolean bestaat, int kan) {
        static final StreamCodec<RegistryFriendlyByteBuf, Optie> CODEC = StreamCodec.ofMember((o, b) -> {
            b.writeUtf(o.recept);
            b.writeUtf(o.groep);
            ItemStack.OPTIONAL_STREAM_CODEC.encode(b, o.icoon);
            ComponentSerialization.TRUSTED_STREAM_CODEC.encode(b, o.naam);
            b.writeVarInt(o.uitAantal);
            b.writeVarInt(o.level);
            b.writeVarInt(o.jouwLevel);
            b.writeVarInt(o.eisen.size());
            for (Eis e : o.eisen) {
                Eis.CODEC.encode(b, e);
            }
            b.writeBoolean(o.bestaat);
            b.writeVarInt(o.kan);
        }, b -> {
            String r = b.readUtf(), g = b.readUtf();
            ItemStack i = ItemStack.OPTIONAL_STREAM_CODEC.decode(b);
            Component n = ComponentSerialization.TRUSTED_STREAM_CODEC.decode(b);
            int ua = b.readVarInt(), lv = b.readVarInt(), jl = b.readVarInt(), ne = b.readVarInt();
            List<Eis> eisen = new ArrayList<>(ne);
            for (int k = 0; k < ne; k++) {
                eisen.add(Eis.CODEC.decode(b));
            }
            return new Optie(r, g, i, n, ua, lv, jl, eisen, b.readBoolean(), b.readVarInt());
        });

        public boolean levelOk() {
            return jouwLevel >= level;
        }
    }

    /** Open the make screen of the station at {@code pos}: its title, the tabs (groups) in order, the tab to show first, the cells. */
    public record Scherm(String station, BlockPos pos, Component titel, List<String> groepen, String eerste, List<Optie> opties)
            implements CustomPacketPayload {
        public static final Type<Scherm> TYPE = new Type<>(Guhs.id("gs_berg_scherm"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Scherm> STREAM_CODEC = StreamCodec.ofMember((s, b) -> {
            b.writeUtf(s.station);
            b.writeBlockPos(s.pos);
            ComponentSerialization.TRUSTED_STREAM_CODEC.encode(b, s.titel);
            b.writeVarInt(s.groepen.size());
            for (String g : s.groepen) {
                b.writeUtf(g);
            }
            b.writeUtf(s.eerste);
            b.writeVarInt(s.opties.size());
            for (Optie o : s.opties) {
                Optie.CODEC.encode(b, o);
            }
        }, b -> {
            String st = b.readUtf();
            BlockPos pos = b.readBlockPos();
            Component titel = ComponentSerialization.TRUSTED_STREAM_CODEC.decode(b);
            int ng = b.readVarInt();
            List<String> groepen = new ArrayList<>(ng);
            for (int i = 0; i < ng; i++) {
                groepen.add(b.readUtf());
            }
            String eerste = b.readUtf();
            int no = b.readVarInt();
            List<Optie> opties = new ArrayList<>(no);
            for (int i = 0; i < no; i++) {
                opties.add(Optie.CODEC.decode(b));
            }
            return new Scherm(st, pos, titel, groepen, eerste, opties);
        });

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** Make {@code aantal} of {@code recept} at the station that was opened ({@code aantal} = {@link Integer#MAX_VALUE}: all). */
    public record Maak(String recept, int aantal) implements CustomPacketPayload {
        public static final Type<Maak> TYPE = new Type<>(Guhs.id("gs_berg_maak"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Maak> STREAM_CODEC = StreamCodec.ofMember((m, b) -> {
            b.writeUtf(m.recept);
            b.writeVarInt(m.aantal);
        }, b -> new Maak(b.readUtf(), b.readVarInt()));

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public static void register(PayloadRegistrar r) {
        r.playToClient(Scherm.TYPE, Scherm.STREAM_CODEC, (p, c) -> schermOntvanger.accept(p));
        r.playToServer(Maak.TYPE, Maak.STREAM_CODEC, (p, c) -> {
            if (c.player() instanceof ServerPlayer sp) {
                GsBergActies.maakGekozen(sp, p.recept(), p.aantal());
            }
        });
    }
}
