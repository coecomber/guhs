package nl.juiced.guhs.feature.vadsrijk.zone9.rijdieren;

import java.util.List;
import java.util.Locale;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import nl.juiced.guhs.feature.vadsrijk.economie.RijdierEntity;
import nl.juiced.guhs.feature.vadsrijk.economie.RijdierSoort;
import nl.juiced.guhs.feature.vadsrijk.economie.Rijdieren;
import nl.juiced.guhs.feature.vadsrijk.kern.VadsrijkCommando;
import nl.juiced.guhs.feature.vadsrijk.zone9.Z9Stand;

/**
 * Zone 9, slice rijden, dev command (op 2), {@code /guhs vadsrijk z9rijdieren ...}: {@code rijd <id>} (yours, also without the closing
 * lines, and you sit on it), {@code quest <id>} (the quest action, with its check), {@code alle}, {@code weg} (forget both), {@code status}.
 */
final class Z9RijdierCommando {
    private Z9RijdierCommando() {
    }

    private static int zeg(CommandContext<CommandSourceStack> c, String s) {
        c.getSource().sendSuccess(() -> Component.literal(s), false);
        return 1;
    }

    private static List<String> ids() {
        return Z9Rijdieren.SOORTEN.stream().map(RijdierSoort::id).toList();
    }

    static void register(RegisterCommandsEvent event) {
        LiteralArgumentBuilder<CommandSourceStack> b = Commands.literal("z9rijdieren").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS));
        b.then(Commands.literal("rijd").then(Commands.argument("id", StringArgumentType.word()).suggests((c, sb) -> SharedSuggestionProvider.suggest(ids(), sb)).executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            RijdierSoort s = Z9Rijdieren.soort(StringArgumentType.getString(c, "id"));
            if (s == null) {
                return zeg(c, "onbekend rijdier; kies uit " + String.join(", ", ids()));
            }
            Rijdieren.geef(p, s);
            Rijdieren.kies(p, s);
            if (p.getVehicle() instanceof RijdierEntity oud && oud.eigenaar() != null) {
                Rijdieren.poef(oud);
            }
            RijdierEntity r = Rijdieren.roep(p, s);
            return zeg(c, s.id() + " is van jou" + (r != null ? " en je zit erop" : " (roepen lukte hier niet: alleen in het Vadsrijk)"));
        })));
        b.then(Commands.literal("quest").then(Commands.argument("id", StringArgumentType.word()).suggests((c, sb) -> SharedSuggestionProvider.suggest(ids(), sb)).executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            Z9Rijdieren.actie(p, StringArgumentType.getString(c, "id"));
            return zeg(c, "gedaan (slotregels: " + Z9Stand.aantal(p) + ")");
        })));
        b.then(Commands.literal("alle").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            Z9Rijdieren.SOORTEN.forEach(s -> Rijdieren.geef(p, s));
            return zeg(c, "Pompoenkoets en Voorleesboek zijn van jou");
        }));
        b.then(Commands.literal("weg").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            if (p.getVehicle() instanceof RijdierEntity r && Z9Rijdieren.SOORTEN.contains(r.soort())) {
                Rijdieren.poef(r);
            }
            Z9Rijdieren.SOORTEN.forEach(s -> nl.juiced.guhs.feature.vadsrijk.kern.Spelers.data(p).extra("economie").getCompoundOrEmpty("rijdieren").remove(s.id()));
            return zeg(c, "Pompoenkoets en Voorleesboek vergeten");
        }));
        b.then(Commands.literal("status").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            StringBuilder t = new StringBuilder("slotregels " + Z9Stand.aantal(p) + "/13");
            for (RijdierSoort s : Z9Rijdieren.SOORTEN) {
                t.append(", ").append(s.id()).append(Rijdieren.heeft(p, s) ? " lv " + Rijdieren.level(p, s) : " (nog niet)");
            }
            if (p.getVehicle() instanceof RijdierEntity r) {
                t.append(String.format(Locale.ROOT, "; rijdt %s %.0f %%, hup %.2f blok", r.soort().id(), r.rijSnelheid() * 1000, RijdierSoort.springHoogte(r.rijSprong())));
            }
            return zeg(c, t.toString());
        }));
        event.getDispatcher().register(VadsrijkCommando.wortel(b));
    }
}
