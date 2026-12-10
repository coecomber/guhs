package nl.juiced.guhs.feature.guhscape.muziek;

import java.util.ArrayList;
import java.util.List;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import nl.juiced.guhs.feature.guhscape.bericht.GsBericht;
import nl.juiced.guhs.feature.guhscape.kern.GsKern;
import nl.juiced.guhs.feature.guhscape.ui.GsUiPayloads;

/**
 * Guhscape music, server side: unlocking (MECHANIEK 15). Every few ticks a player in {@code guhs:guhscape} is checked against the
 * music areas; walking into the area of a locked track unlocks it (saved in {@link GsMuziekData}, synced to the client) with the
 * chat line "Je hebt een nieuw deuntje vrijgespeeld: ...!". Playing is all client side ({@code client.GsMuziekSpeler}).
 * <p>
 * For quests / bosses later: {@link #ontgrendel(ServerPlayer, GsMuziekNummer)}.
 * Dev commands (ops): {@code /guhs guhscape muziek alles | reset | vrij <nummer>}.
 */
public final class GsMuziekServer {
    /** Check every this many ticks (a tile takes 0.6 s to walk, running 0.3 s: 5 ticks never misses one for long). */
    static final int ELKE = 5;

    private GsMuziekServer() {
    }

    static void register() {
        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Post e) -> {
            if (e.getEntity() instanceof ServerPlayer p && p.tickCount % ELKE == 3 && GsKern.isInGuhscape(p)) {
                controleer(p, p.blockPosition());
            }
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer p) {
                sync(p);
            }
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerChangedDimensionEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer p) {
                sync(p);
            }
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerRespawnEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer p) {
                sync(p);
            }
        });
        NeoForge.EVENT_BUS.addListener((RegisterCommandsEvent e) -> commando(e));
    }

    /** The player stands at {@code pos}: unlock the track of the area there. Returns the area's track (or null). */
    public static GsMuziekNummer controleer(ServerPlayer p, BlockPos pos) {
        GsMuziekGebied g = GsMuziekGebieden.op(pos);
        if (g == null) {
            return null;
        }
        ontgrendel(p, g.nummer());
        return g.nummer();
    }

    public static boolean isVrij(ServerPlayer p, GsMuziekNummer n) {
        return GsMuziekData.van(p).isVrij(n);
    }

    /** Unlocks this track (with the chat line); false = it was already unlocked. */
    public static boolean ontgrendel(ServerPlayer p, GsMuziekNummer n) {
        GsMuziekData d = GsMuziekData.van(p);
        if (d.isVrij(n)) {
            return false;
        }
        d.vrij.add(n.id());
        GsBericht.stuur(p, Component.translatable("guhscape.muziek.vrijgespeeld", n.titel()), GsBericht.LET_OP);
        sync(p);
        return true;
    }

    /** The unlocked track ids (the free-from-the-start ones included) to the client. */
    public static void sync(ServerPlayer p) {
        GsMuziekData d = GsMuziekData.van(p);
        List<String> ids = new ArrayList<>();
        for (GsMuziekNummer n : GsMuziekNummer.values()) {
            if (d.isVrij(n)) {
                ids.add(n.id());
            }
        }
        GsUiPayloads.stuur(p, new GsMuziekPayloads.Vrij(ids));
    }

    // ---- dev commands ---------------------------------------------------------------------------------------------------------

    private static void commando(RegisterCommandsEvent event) {
        LiteralArgumentBuilder<CommandSourceStack> m = Commands.literal("muziek");
        m.then(Commands.literal("alles").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            for (GsMuziekNummer n : GsMuziekNummer.values()) {
                ontgrendel(p, n);
            }
            return 1;
        }));
        m.then(Commands.literal("reset").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            GsMuziekData.van(p).vrij.clear();
            sync(p);
            c.getSource().sendSuccess(() -> Component.literal("Guhscape-muziek: alles weer op slot (behalve de standaardnummers)."), false);
            return 1;
        }));
        m.then(Commands.literal("vrij").then(Commands.argument("nummer", StringArgumentType.word())
                .suggests((c, b) -> SharedSuggestionProvider.suggest(java.util.Arrays.stream(GsMuziekNummer.values()).map(GsMuziekNummer::id), b))
                .executes(GsMuziekServer::vrij)));
        event.getDispatcher().register(Commands.literal("guhs").then(Commands.literal("guhscape")
                .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS)).then(m)));
    }

    private static int vrij(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        GsMuziekNummer n = GsMuziekNummer.van(StringArgumentType.getString(c, "nummer"));
        if (n == null) {
            c.getSource().sendFailure(Component.literal("Onbekend nummer."));
            return 0;
        }
        ontgrendel(c.getSource().getPlayerOrException(), n);
        return 1;
    }
}
