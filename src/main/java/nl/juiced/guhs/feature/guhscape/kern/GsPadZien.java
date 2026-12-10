package nl.juiced.guhs.feature.guhscape.kern;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;

import javax.annotation.Nullable;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import nl.juiced.guhs.Guhs;

/**
 * Dev help for the walking (1.14 loop fix): {@code /guhs guhscape pad zien} draws the planned path on the ground for this player
 * (so a bad route can be shown), and {@code /guhs guhscape pad meet <label> [fps]} starts/stops the client's per-frame log of
 * the camera and the guh ({@code run/gs_loopmeting.csv}, for the smoothness numbers in RAPPORT_loop.md).
 */
public final class GsPadZien {
    /** Client hooks (set by the client; common code never touches client classes). */
    public static Consumer<Tegels> tegelsOntvanger = t -> {
    };
    public static Consumer<Meet> meetOntvanger = m -> {
    };

    private static final Set<UUID> ZIEN = new HashSet<>();

    private GsPadZien() {
    }

    /** The path still to walk (next tile first) plus the tile it aims at; empty = nothing planned. */
    public record Tegels(List<BlockPos> pad, boolean vast) implements CustomPacketPayload {
        public static final Type<Tegels> TYPE = new Type<>(Guhs.id("gs_pad_tegels"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Tegels> STREAM_CODEC = StreamCodec.ofMember((t, b) -> {
            b.writeVarInt(t.pad.size());
            for (BlockPos q : t.pad) {
                b.writeLong(q.asLong());
            }
            b.writeBoolean(t.vast);
        }, b -> {
            int n = Math.min(b.readVarInt(), 4096);
            List<BlockPos> l = new ArrayList<>(n);
            for (int i = 0; i < n; i++) {
                l.add(BlockPos.of(b.readLong()));
            }
            return new Tegels(l, b.readBoolean());
        });

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** Start (label not empty) or stop (empty) the client's frame log; fps > 0 caps the frame rate meanwhile. */
    public record Meet(String label, int fps) implements CustomPacketPayload {
        public static final Type<Meet> TYPE = new Type<>(Guhs.id("gs_loop_meet"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Meet> STREAM_CODEC = StreamCodec.ofMember((m, b) -> {
            b.writeUtf(m.label);
            b.writeVarInt(m.fps);
        }, b -> new Meet(b.readUtf(), b.readVarInt()));

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public static void register(PayloadRegistrar r) {
        r.playToClient(Tegels.TYPE, Tegels.STREAM_CODEC, (p, c) -> tegelsOntvanger.accept(p));
        r.playToClient(Meet.TYPE, Meet.STREAM_CODEC, (p, c) -> meetOntvanger.accept(p));
    }

    /** {@code pad zien}: on / off for this player; returns the new state. */
    public static boolean wissel(ServerPlayer p) {
        boolean aan = ZIEN.add(p.getUUID());
        if (!aan) {
            ZIEN.remove(p.getUUID());
            GsPayloads.stuur(p, new Tegels(List.of(), false));
        } else {
            stuur(p);
        }
        return aan;
    }

    /** After a game tick: the path as it is now (only for players who asked for it). */
    static void stuur(ServerPlayer p) {
        if (ZIEN.isEmpty() || !ZIEN.contains(p.getUUID())) {
            return;
        }
        GsLoper l = GsTick.loper(p);
        if (l.padZienNieuw || !l.pad.isEmpty() || l.padZienVorig > 0) {
            GsPayloads.stuur(p, new Tegels(List.copyOf(l.pad), l.padVast));
            l.padZienVorig = l.pad.size();
            l.padZienNieuw = false;
        }
    }

    public static void meet(ServerPlayer p, String label, int fps) {
        GsPayloads.stuur(p, new Meet(label, fps));
        if (label.isEmpty()) {
            METEN.remove(p.getUUID());
        } else {
            METEN.put(p.getUUID(), label);
        }
    }

    /** Server side of the frame log: every server tick the player's position as the server has it (what others are sent). */
    private static final Map<UUID, String> METEN = new HashMap<>();
    @Nullable
    private static java.io.Writer serverLog;

    static void elkeTick(MinecraftServer server) {
        if (METEN.isEmpty()) {
            return;
        }
        try {
            if (serverLog == null) {
                java.io.File f = server.getServerDirectory().resolve("gs_loopmeting_server.csv").toFile();
                boolean nieuw = !f.exists();
                serverLog = new java.io.BufferedWriter(new java.io.FileWriter(f, true));
                if (nieuw) {
                    serverLog.write("label,tick,x,y,z\n");
                }
            }
            for (Map.Entry<UUID, String> e : METEN.entrySet()) {
                ServerPlayer p = server.getPlayerList().getPlayer(e.getKey());
                if (p != null) {
                    serverLog.write(String.format(java.util.Locale.ROOT, "%s,%d,%.5f,%.5f,%.5f%n", e.getValue(), server.getTickCount(), p.getX(), p.getY(), p.getZ()));
                }
            }
            serverLog.flush();
        } catch (java.io.IOException ex) {
            METEN.clear();
        }
    }

    /** {@code pad zien} (everyone: it only shows your own path) and {@code pad meet <label> [fps]} / {@code pad meet stop} (op). */
    public static LiteralArgumentBuilder<CommandSourceStack> commando() {
        return Commands.literal("pad")
                .then(Commands.literal("zien").executes(c -> {
                    boolean aan = wissel(c.getSource().getPlayerOrException());
                    c.getSource().sendSuccess(() -> Component.literal(aan ? "Guhscape: je pad wordt getekend." : "Guhscape: pad tekenen uit."), false);
                    return 1;
                }))
                .then(Commands.literal("meet").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                        .then(Commands.literal("stop").executes(c -> {
                            meet(c.getSource().getPlayerOrException(), "", 0);
                            return 1;
                        }))
                        .then(Commands.argument("label", StringArgumentType.word()).executes(c -> {
                            meet(c.getSource().getPlayerOrException(), StringArgumentType.getString(c, "label"), 0);
                            return 1;
                        }).then(Commands.argument("fps", IntegerArgumentType.integer(0, 1000)).executes(c -> {
                            meet(c.getSource().getPlayerOrException(), StringArgumentType.getString(c, "label"), IntegerArgumentType.getInteger(c, "fps"));
                            return 1;
                        }))));
    }

    public static void vergeet(UUID speler) {
        ZIEN.remove(speler);
    }
}
