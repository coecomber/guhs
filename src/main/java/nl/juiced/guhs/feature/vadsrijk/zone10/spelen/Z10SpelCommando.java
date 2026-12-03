package nl.juiced.guhs.feature.vadsrijk.zone10.spelen;

import java.util.Arrays;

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
import nl.juiced.guhs.feature.vadsrijk.zone10.Z10Ids;
import nl.juiced.guhs.feature.vadsrijk.zone10.spelen.echo.Echospel;
import nl.juiced.guhs.feature.vadsrijk.zone10.spelen.koek.Koekjespers;
import nl.juiced.guhs.feature.vadsrijk.zone10.spelen.kristal.Kristalstemmen;
import nl.juiced.guhs.feature.vadsrijk.zone10.spelen.lorrie.Lorriebaan;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.Stopreden;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.Z8SpelKern;

/**
 * Dev (op 2): {@code /guhs vadsrijk zone10spelen start <spel> | naar <spel> | open (every game without its quest) | snel (never wait for others) |
 * dag <n> (shift the day: other crystals) | grenzen (the Lorrierace robot's times) | stop | wis}.
 */
final class Z10SpelCommando {
    private Z10SpelCommando() {
    }

    static void init() {
        NeoForge.EVENT_BUS.addListener(Z10SpelCommando::register);
    }

    private static int zeg(CommandContext<CommandSourceStack> c, String s) {
        c.getSource().sendSuccess(() -> Component.literal(s), false);
        return 1;
    }

    /** Where you stand for a game. */
    static Vec3 plek(String spel) {
        return switch (spel) {
            case "lorrierace" -> Lorriebaan.nu().spoor.midden(0).add(0, 0.2, 0);
            case "echospel" -> Echospel.plek();
            case "kristalstemmen" -> Z10SpelPlek.eerste("zone10_kristalstemmen", "zone10_hartplatform", "zone10_kathedraal");
            default -> Koekjespers.pers().add(0, 0, 3.5);
        };
    }

    private static void register(RegisterCommandsEvent event) {
        LiteralArgumentBuilder<CommandSourceStack> z = Commands.literal("zone10spelen").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS));
        z.then(Commands.literal("start").then(Commands.argument("spel", StringArgumentType.word())
                .suggests((c, b) -> SharedSuggestionProvider.suggest(Z10Ids.SPELEN, b))
                .executes(c -> zeg(c, Z10Spelen.start(c.getSource().getPlayerOrException(), StringArgumentType.getString(c, "spel"), false) ? "ok" : "niet nu"))));
        z.then(Commands.literal("naar").then(Commands.argument("spel", StringArgumentType.word())
                .suggests((c, b) -> SharedSuggestionProvider.suggest(Z10Ids.SPELEN, b)).executes(c -> {
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    Vec3 v = plek(StringArgumentType.getString(c, "spel"));
                    p.teleportTo(p.level(), v.x, v.y + 0.1, v.z, java.util.Set.of(), p.getYRot(), p.getXRot(), true);
                    return 1;
                })));
        z.then(Commands.literal("open").executes(c -> {
            Z10Spelen.allesOpen = !Z10Spelen.allesOpen;
            return zeg(c, "alles open: " + Z10Spelen.allesOpen);
        }));
        z.then(Commands.literal("snel").executes(c -> {
            Z10Spelen.snel = !Z10Spelen.snel;
            return zeg(c, "niet wachten op anderen: " + Z10Spelen.snel);
        }));
        z.then(Commands.literal("dag").then(Commands.argument("n", IntegerArgumentType.integer(-400, 400)).executes(c -> {
            Z10SpelData.verschuif = IntegerArgumentType.getInteger(c, "n");
            return zeg(c, "dag " + Z10SpelData.dag() + ", kristallen " + Arrays.toString(Kristalstemmen.vandaag(Z10SpelData.dag())));
        })));
        z.then(Commands.literal("grenzen").executes(c -> zeg(c, "lorrierace 1/2/3 sterren (ticks): " + Arrays.toString(Lorriebaan.nu().grenzen()))));
        z.then(Commands.literal("stop").executes(c -> {
            Z8SpelKern.stop(c.getSource().getPlayerOrException(), Stopreden.ZELF);
            Z10Spelen.wisInschrijvingen();
            return zeg(c, "gestopt");
        }));
        z.then(Commands.literal("wis").executes(c -> {
            Z10SpelData.wis(c.getSource().getPlayerOrException());
            return zeg(c, "alles van zone10spelen gewist (records, sterren, geest, eenmalige beloningen)");
        }));
        event.getDispatcher().register(VadsrijkCommando.wortel(z));
    }
}
