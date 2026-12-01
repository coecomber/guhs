package nl.juiced.guhs.feature.vadsrijk.zone9.spelen;

import java.util.List;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import nl.juiced.guhs.feature.vadsrijk.kern.VadsrijkCommando;
import nl.juiced.guhs.feature.vadsrijk.zone9.spelen.kern.Z9Dag;
import nl.juiced.guhs.feature.vadsrijk.zone9.spelen.kern.Z9Plek;
import nl.juiced.guhs.feature.vadsrijk.zone9.spelen.kern.Z9Stop;
import nl.juiced.guhs.feature.vadsrijk.zone9.spelen.kern.Z9Taak;
import nl.juiced.guhs.feature.vadsrijk.zone9.spelen.schaak.Schaak;

/**
 * Dev (op 2): {@code /guhs vadsrijk z9spelen start <spel> | open (every game, no quest needed) | dag <n> (shift the day) | pak <1-7> | schaak <nr> |
 * naar <anker> | stop | wis}.
 */
final class Z9SpelCommando {
    private Z9SpelCommando() {
    }

    static void init() {
        NeoForge.EVENT_BUS.addListener(Z9SpelCommando::register);
    }

    private static int zeg(CommandContext<CommandSourceStack> c, String s) {
        c.getSource().sendSuccess(() -> Component.literal(s), false);
        return 1;
    }

    private static void register(RegisterCommandsEvent event) {
        LiteralArgumentBuilder<CommandSourceStack> z = Commands.literal("z9spelen").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS));
        z.then(Commands.literal("start").then(Commands.argument("spel", StringArgumentType.word())
                .suggests((c, b) -> SharedSuggestionProvider.suggest(Z9Spelen.starts().keySet(), b))
                .executes(c -> zeg(c, Z9Spelen.start(c.getSource().getPlayerOrException(), StringArgumentType.getString(c, "spel")) ? "ok" : "onbekend spel"))));
        z.then(Commands.literal("open").executes(c -> {
            Z9Dag.allesOpen = !Z9Dag.allesOpen;
            return zeg(c, "alles open: " + Z9Dag.allesOpen);
        }));
        z.then(Commands.literal("dag").then(Commands.argument("n", IntegerArgumentType.integer(-400, 400)).executes(c -> {
            Z9Dag.verschuif = IntegerArgumentType.getInteger(c, "n");
            return zeg(c, "dag " + Z9Dag.dag());
        })));
        z.then(Commands.literal("pak").then(Commands.argument("n", IntegerArgumentType.integer(1, 7)).executes(c -> {
            Z9Kast.draag(c.getSource().getPlayerOrException(), IntegerArgumentType.getInteger(c, "n") - 1);
            return 1;
        })));
        z.then(Commands.literal("schaak").then(Commands.argument("nr", IntegerArgumentType.integer(1, 60)).executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            return zeg(c, Schaak.begin(p, IntegerArgumentType.getInteger(c, "nr")) ? "puzzel staat" : "te ver van het bord");
        })));
        z.then(Commands.literal("naar").then(Commands.argument("plek", StringArgumentType.word())
                .suggests((c, b) -> SharedSuggestionProvider.suggest(Z9Plek.ids(), b)).executes(c -> {
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    String id = StringArgumentType.getString(c, "plek");
                    Vec3 v = Z9Plek.van(id);
                    if (v == null) {
                        return zeg(c, "onbekende plek");
                    }
                    Z9Taak.zetNeer(p, v, Z9Plek.yaw(id));
                    return 1;
                })));
        z.then(Commands.literal("stop").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            Z9Taak.stopAlles(p, Z9Stop.ZELF);
            Schaak.stop(p);
            return zeg(c, "gestopt");
        }));
        z.then(Commands.literal("wis").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            for (String k : List.copyOf(Z9Dag.data(p).keySet())) {
                Z9Dag.data(p).remove(k);
            }
            return zeg(c, "alles van z9spelen gewist");
        }));
        event.getDispatcher().register(VadsrijkCommando.wortel(z));
    }
}
