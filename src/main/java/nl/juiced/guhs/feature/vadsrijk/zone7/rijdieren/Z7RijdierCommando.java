package nl.juiced.guhs.feature.vadsrijk.zone7.rijdieren;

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
import nl.juiced.guhs.feature.vadsrijk.rijdier.Aankleden;
import nl.juiced.guhs.feature.vadsrijk.rijdier.Uiterlijk;

/**
 * Z7-RIJDIEREN dev command (op 2), {@code /guhs vadsrijk z7rijdier ...}:
 * <ul>
 *   <li>{@code geef <id>}: the mount is yours, chosen, summoned here and you sit on it (needs the Vadsrijk; outside it hops home);</li>
 *   <li>{@code alle}: all four + all their coats;</li>
 *   <li>{@code vacht <id> <vacht>}: wear that coat (given if needed);</li>
 *   <li>{@code rol}: one raid roll for the Tandwielspin (the same call the raid makes);</li>
 *   <li>{@code status}: what the mount you ride is doing now (speed, road, wind-up, climbing, step height).</li>
 * </ul>
 */
final class Z7RijdierCommando {
    private Z7RijdierCommando() {
    }

    private static int zeg(CommandContext<CommandSourceStack> c, String s) {
        c.getSource().sendSuccess(() -> Component.literal(s), false);
        return 1;
    }

    private static java.util.List<String> ids() {
        return Z7Rijdieren.SOORTEN.stream().map(RijdierSoort::id).toList();
    }

    static void register(RegisterCommandsEvent event) {
        LiteralArgumentBuilder<CommandSourceStack> b = Commands.literal("z7rijdier").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS));
        b.then(Commands.literal("geef").then(Commands.argument("id", StringArgumentType.word())
                .suggests((c, sb) -> SharedSuggestionProvider.suggest(ids(), sb))
                .executes(c -> {
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    RijdierSoort s = Z7Rijdieren.soort(StringArgumentType.getString(c, "id"));
                    if (s == null) {
                        return zeg(c, "onbekend rijdier; kies uit " + String.join(", ", ids()));
                    }
                    Rijdieren.geef(p, s);
                    Rijdieren.kies(p, s);
                    if (p.getVehicle() instanceof RijdierEntity oud) {
                        Rijdieren.poef(oud);
                    }
                    RijdierEntity r = Rijdieren.roep(p, s);
                    return zeg(c, s.id() + " is van jou" + (r != null ? " en je zit erop (" + Math.round(s.snelheid(1) * 1000) + " %, stap "
                            + s.stap() + ")" : " (roepen lukte hier niet: alleen in het Vadsrijk)"));
                })));
        b.then(Commands.literal("alle").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            int n = 0;
            for (RijdierSoort s : Z7Rijdieren.SOORTEN) {
                Rijdieren.geef(p, s);
                for (Uiterlijk.Variant v : Uiterlijk.van(s, Uiterlijk.As.VACHT)) {
                    if (Aankleden.geef(p, v, false)) {
                        n++;
                    }
                }
            }
            return zeg(c, "alle vier de zone-7-rijdieren + " + n + " nieuwe vachten");
        }));
        b.then(Commands.literal("vacht").then(Commands.argument("id", StringArgumentType.word())
                .suggests((c, sb) -> SharedSuggestionProvider.suggest(ids(), sb))
                .then(Commands.argument("vacht", StringArgumentType.word())
                        .suggests((c, sb) -> {
                            RijdierSoort s = Z7Rijdieren.soort(StringArgumentType.getString(c, "id"));
                            return SharedSuggestionProvider.suggest(s == null ? java.util.List.of()
                                    : Uiterlijk.van(s, Uiterlijk.As.VACHT).stream().map(Uiterlijk.Variant::id).toList(), sb);
                        })
                        .executes(c -> {
                            ServerPlayer p = c.getSource().getPlayerOrException();
                            RijdierSoort s = Z7Rijdieren.soort(StringArgumentType.getString(c, "id"));
                            String vacht = StringArgumentType.getString(c, "vacht");
                            Uiterlijk.Variant v = s == null ? null : Uiterlijk.vanSleutel("vacht:" + s.id() + ":" + vacht);
                            if (v == null) {
                                return zeg(c, "onbekende vacht");
                            }
                            Rijdieren.geef(p, s);
                            Aankleden.geef(p, v, false);
                            Aankleden.kies(p, s, Uiterlijk.As.VACHT, vacht);
                            return zeg(c, s.id() + " draagt nu " + vacht + " (opnieuw roepen om te zien)");
                        }))));
        b.then(Commands.literal("rol").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            boolean raak = Z7Rijdieren.rolRaid(p);
            return zeg(c, raak ? "raak: de Tandwielspin!" : "mis (of al van jou); pech: " + nl.juiced.guhs.feature.vadsrijk.vint.RijdierBuit.pech(p, Z7Rijdieren.RAID_BRON));
        }));
        b.then(Commands.literal("pluimtraining").then(Commands.argument("aan", com.mojang.brigadier.arguments.BoolArgumentType.bool()).executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            boolean aan = com.mojang.brigadier.arguments.BoolArgumentType.getBool(c, "aan");
            nl.juiced.guhs.feature.vadsrijk.rijdier.PluimTraining.zet(p, aan);
            return zeg(c, "Pluimguh getraind: " + aan + " (fluit hem opnieuw voor de nieuwe snelheid)");
        })));   // round 3 (dev): the Pluimguh training on/off
        b.then(Commands.literal("status").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            if (!(p.getVehicle() instanceof RijdierEntity r)) {
                return zeg(c, "je zit niet op een rijdier");
            }
            RijdierSoort s = r.soort();
            return zeg(c, s.id() + ": basis " + Math.round(r.rijSnelheidBasis() * 1000) + " %" + (r.extraSnelheid() > 0 ? " (getraind: +" + Math.round(r.extraSnelheid() * 1000) + ")" : "") + (r.continentBonus() > 0 ? " (+100 continent)" : "") + ", stap " + r.maxUpStep() + (s.heeft(RijdierSoort.Eigenschap.WEGRIJDER)
                    ? ", op de weg: " + (r.opWeg() ? "ja (x" + RijdierSoort.WEG_BONUS + ")" : "nee (x" + RijdierSoort.OFFROAD + ")") : "") + (s.heeft(RijdierSoort.Eigenschap.OPWIND)
                    ? ", opgewonden: " + r.opwindTicks() + "/" + RijdierSoort.OPWIND_TICKS + " (x" + String.format(java.util.Locale.ROOT, "%.2f", RijdierSoort.opwind(r.opwindTicks())) + ")" : "")
                    + (s.heeft(RijdierSoort.Eigenschap.KLIMT) ? ", klimmen mag hier: " + (r.magKlimmen() ? "ja" : "nee") : ""));
        }));
        event.getDispatcher().register(VadsrijkCommando.wortel(b));
    }
}
