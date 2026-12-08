package nl.juiced.guhs.feature.vadsrijk.zone11.spelen;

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
import nl.juiced.guhs.feature.vadsrijk.zone11.Z11Ids;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.Stopreden;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.Z8SpelKern;

/**
 * Dev (op 2): {@code /guhs vadsrijk zone11spelen start <spel> [plek] | naar <spel> [plek] | open (every game without its quest) | snel (never
 * wait for others) | dag <n> (shift the day: other pipe puzzles, another weekday for the stamps) | plekken | stop | wis}. Plek: zuid/oost/noord
 * for the pipes, 1/2/3 for the posters.
 */
final class Z11SpelCommando {
    private Z11SpelCommando() {
    }

    static void init() {
        NeoForge.EVENT_BUS.addListener(Z11SpelCommando::register);
    }

    private static int zeg(CommandContext<CommandSourceStack> c, String s) {
        c.getSource().sendSuccess(() -> Component.literal(s), false);
        return 1;
    }

    private static int start(CommandContext<CommandSourceStack> c, String plek) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer p = c.getSource().getPlayerOrException();
        String spel = StringArgumentType.getString(c, "spel");
        if (plek == null) {
            plek = Z11Spelen.plekBij(spel, p.position());
        }
        return zeg(c, Z11Spelen.start(p, spel, plek, false) ? "ok" : "niet nu");
    }

    private static int naar(CommandContext<CommandSourceStack> c, String plek) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer p = c.getSource().getPlayerOrException();
        String spel = StringArgumentType.getString(c, "spel");
        Vec3 v = Z11Spelen.waar(spel, plek == null ? (spel.equals("leidingpuzzel") ? "zuid" : "1") : plek);
        p.teleportTo(p.level(), v.x, v.y + 0.1, v.z, java.util.Set.of(), p.getYRot(), p.getXRot(), true);
        return 1;
    }

    private static void register(RegisterCommandsEvent event) {
        LiteralArgumentBuilder<CommandSourceStack> z = Commands.literal("zone11spelen").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS));
        z.then(Commands.literal("start").then(Commands.argument("spel", StringArgumentType.word())
                .suggests((c, b) -> SharedSuggestionProvider.suggest(Z11Ids.SPELEN, b)).executes(c -> start(c, null))
                .then(Commands.argument("plek", StringArgumentType.word()).executes(c -> start(c, StringArgumentType.getString(c, "plek"))))));
        z.then(Commands.literal("naar").then(Commands.argument("spel", StringArgumentType.word())
                .suggests((c, b) -> SharedSuggestionProvider.suggest(Z11Ids.SPELEN, b)).executes(c -> naar(c, null))
                .then(Commands.argument("plek", StringArgumentType.word()).executes(c -> naar(c, StringArgumentType.getString(c, "plek"))))));
        z.then(Commands.literal("open").executes(c -> {
            Z11Spelen.allesOpen = !Z11Spelen.allesOpen;
            return zeg(c, "alles open: " + Z11Spelen.allesOpen);
        }));
        z.then(Commands.literal("snel").executes(c -> {
            Z11Spelen.snel = !Z11Spelen.snel;
            return zeg(c, "niet wachten op anderen: " + Z11Spelen.snel);
        }));
        z.then(Commands.literal("dag").then(Commands.argument("n", IntegerArgumentType.integer(-400, 400)).executes(c -> {
            Z11SpelData.verschuif = IntegerArgumentType.getInteger(c, "n");
            return zeg(c, "dag " + Z11SpelData.dag() + " (" + Z11SpelData.weekdag() + ")");
        })));
        z.then(Commands.literal("plekken").executes(c -> {
            StringBuilder s = new StringBuilder();
            for (String id : Z11SpelPlek.IDS) {
                Vec3 v = Z11SpelPlek.van(id);
                s.append(id).append(": ").append(v == null ? "-" : (int) Math.floor(v.x) + " " + (int) Math.floor(v.y) + " " + (int) Math.floor(v.z)).append('\n');
            }
            return zeg(c, s.toString().trim());
        }));
        z.then(Commands.literal("stop").executes(c -> {
            Z8SpelKern.stop(c.getSource().getPlayerOrException(), Stopreden.ZELF);
            Z11Spelen.wisInschrijvingen();
            return zeg(c, "gestopt");
        }));
        z.then(Commands.literal("wis").executes(c -> {
            Z11SpelData.wis(c.getSource().getPlayerOrException());
            return zeg(c, "alles van zone11spelen gewist (records, sterren, beloningen, plakpleinen)");
        }));
        event.getDispatcher().register(VadsrijkCommando.wortel(z));
    }
}
