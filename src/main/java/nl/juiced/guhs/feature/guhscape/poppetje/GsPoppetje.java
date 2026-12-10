package nl.juiced.guhs.feature.guhscape.poppetje;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import nl.juiced.guhs.feature.guhscape.bericht.GsBericht;
import nl.juiced.guhs.feature.guhscape.kern.GsKern;

/**
 * Server side of the poppetje: saving a choice, telling every client how every player looks, opening the creator the first time
 * you come into Guhscape without one (e.g. through {@code /guhs guhscape in}), and the commands:
 * <ul>
 *   <li>{@code /guhs guhscape poppetje}: open the creator again (everyone);</li>
 *   <li>{@code /guhs guhscape poppetje vergeet [speler]} (op): forget that the creator was done (to test the first login again).</li>
 * </ul>
 */
public final class GsPoppetje {
    private GsPoppetje() {
    }

    static void register() {
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer p) {
                // the newcomer learns how everybody looks, everybody learns how the newcomer looks
                for (ServerPlayer ander : p.level().getServer().getPlayerList().getPlayers()) {
                    if (ander != p) {
                        PacketDistributor.sendToPlayer(p, bericht(ander));
                    }
                }
                PacketDistributor.sendToAllPlayers(bericht(p));
            }
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerChangedDimensionEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer p && e.getTo() == GsKern.DIM && !GsPoppetjeData.van(p).gemaakt) {
                PacketDistributor.sendToPlayer(p, new GsPoppetjePayloads.Open(false));   // (came in without the creator)
            }
        });
        NeoForge.EVENT_BUS.addListener((RegisterCommandsEvent e) -> commando(e));
    }

    public static GsPoppetjePayloads.Uiterlijk bericht(ServerPlayer p) {
        GsPoppetjeData d = GsPoppetjeData.van(p);
        return new GsPoppetjePayloads.Uiterlijk(p.getUUID(), d.uiterlijk.geldig(), d.gemaakt);
    }

    /** Save a look (the creator is done) without telling anyone (see {@link #zet}). */
    public static void bewaar(ServerPlayer p, GsUiterlijk u) {
        GsPoppetjeData d = GsPoppetjeData.van(p);
        d.uiterlijk = u.geldig();
        d.gemaakt = true;
    }

    /** Save a look and show it to every client. */
    public static void zet(ServerPlayer p, GsUiterlijk u) {
        bewaar(p, u);
        PacketDistributor.sendToAllPlayers(bericht(p));
    }

    /** The creator's "Klaar!". */
    static void kies(ServerPlayer p, GsUiterlijk u, boolean inloggen) {
        boolean eerste = !GsPoppetjeData.van(p).gemaakt;
        zet(p, u);
        if (inloggen && !GsKern.isInGuhscape(p)) {
            GsKern.inloggen(p);
        } else if (GsKern.isInGuhscape(p) && !eerste) {
            GsBericht.stuur(p, "gui.guhs.guhscape.poppetje.opgeslagen");
        }
    }

    private static void commando(RegisterCommandsEvent event) {
        LiteralArgumentBuilder<CommandSourceStack> pop = Commands.literal("poppetje").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            PacketDistributor.sendToPlayer(p, new GsPoppetjePayloads.Open(false));
            return 1;
        });
        pop.then(Commands.literal("vergeet").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                .executes(c -> vergeet(c.getSource(), c.getSource().getPlayerOrException()))
                .then(Commands.argument("speler", EntityArgument.player())
                        .executes(c -> vergeet(c.getSource(), EntityArgument.getPlayer(c, "speler")))));
        // (Brigadier merges this "guhs guhscape" with kern's and ui's; kern's node has no permission, so this works for everyone)
        event.getDispatcher().register(Commands.literal("guhs").then(Commands.literal("guhscape").then(pop)));
    }

    private static int vergeet(CommandSourceStack bron, ServerPlayer p) {
        GsPoppetjeData.van(p).gemaakt = false;
        PacketDistributor.sendToAllPlayers(bericht(p));
        bron.sendSuccess(() -> Component.translatable("gui.guhs.guhscape.poppetje.vergeten", p.getDisplayName()), true);
        return 1;
    }
}
