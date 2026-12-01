package nl.juiced.guhs.feature.vadsrijk.zone8.rijdieren;

import java.util.ArrayList;
import java.util.List;

import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import nl.juiced.guhs.feature.vadsrijk.economie.RijdierEntity;
import nl.juiced.guhs.feature.vadsrijk.economie.RijdierSoort;
import nl.juiced.guhs.feature.vadsrijk.economie.Rijdieren;
import nl.juiced.guhs.feature.vadsrijk.kern.VadsrijkCommando;
import nl.juiced.guhs.feature.vadsrijk.rijdier.Aankleden;
import nl.juiced.guhs.feature.vadsrijk.rijdier.Uiterlijk;
import nl.juiced.guhs.feature.vadsrijk.zone8.rijdieren.lijn.Lijnrijder;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.Z8SpelKern;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.steekspel.SteekDev;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.steekspel.SteekVeld;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.zeepkist.Zeepkist;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.zeepkist.ZeepkistDev;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.zeepkist.ZeepkistPotje;

/**
 * Zone 8, slice rijden, dev command (op 2), {@code /guhs vadsrijk z8rijdier ...}:
 * <ul>
 *   <li>{@code geef <id> [b]}: the mount is yours (A or B look), chosen, and you sit on it; {@code alle}: everything;</li>
 *   <li>{@code vacht <id> <vacht>}: wear that coat; {@code status}: what the mount you ride does now;</li>
 *   <li>{@code lijn}: a test ride of 60 blocks straight on ({@code Lijnrijder}); {@code lijn stop};</li>
 *   <li>{@code veld hier | weg}: the lists lie here, the way you look (to try the joust anywhere); {@code steek [ruiter]}: a joust now;</li>
 *   <li>{@code race [bots|geest|week] | bijna}: a race now (from anywhere; {@code bijna} = to the last 12 blocks).</li>
 * </ul>
 */
final class Z8RijdierCommando {
    private Z8RijdierCommando() {
    }

    private static int zeg(CommandContext<CommandSourceStack> c, String s) {
        c.getSource().sendSuccess(() -> Component.literal(s), false);
        return 1;
    }

    private static List<String> ids() {
        return Z8Rijdieren.SOORTEN.stream().map(RijdierSoort::id).toList();
    }

    private static int geef(CommandContext<CommandSourceStack> c, boolean b) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer p = c.getSource().getPlayerOrException();
        RijdierSoort s = Z8Rijdieren.soort(StringArgumentType.getString(c, "id"));
        if (s == null) {
            return zeg(c, "onbekend rijdier; kies uit " + String.join(", ", ids()));
        }
        Rijdieren.geef(p, s);
        Rijdieren.kies(p, s);
        if (b) {
            Z8Rijdieren.geefB(p, s);
        }
        Aankleden.kies(p, s, Uiterlijk.As.VACHT, b ? Z8Rijdieren.B.get(s) : "");
        if (p.getVehicle() instanceof RijdierEntity oud && oud.eigenaar() != null) {
            Rijdieren.poef(oud);
        }
        RijdierEntity r = Rijdieren.roep(p, s);
        return zeg(c, s.id() + (b ? " (B)" : "") + " is van jou" + (r != null ? " en je zit erop" : " (roepen lukte hier niet: alleen in het Vadsrijk)"));
    }

    static void register(RegisterCommandsEvent event) {
        LiteralArgumentBuilder<CommandSourceStack> b = Commands.literal("z8rijdier").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS));
        b.then(Commands.literal("geef").then(Commands.argument("id", StringArgumentType.word())
                .suggests((c, sb) -> SharedSuggestionProvider.suggest(ids(), sb)).executes(c -> geef(c, false))
                .then(Commands.literal("b").executes(c -> geef(c, true)))));
        b.then(Commands.literal("alle").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            int n = 0;
            for (RijdierSoort s : Z8Rijdieren.SOORTEN) {
                Rijdieren.geef(p, s);
                for (Uiterlijk.Variant v : Uiterlijk.van(s, Uiterlijk.As.VACHT)) {
                    n += Aankleden.geef(p, v, false) ? 1 : 0;
                }
            }
            return zeg(c, "alle drie de zone-8-rijdieren + " + n + " nieuwe vachten (kies ze in het rijdierscherm)");
        }));
        b.then(Commands.literal("vacht").then(Commands.argument("id", StringArgumentType.word())
                .suggests((c, sb) -> SharedSuggestionProvider.suggest(ids(), sb))
                .then(Commands.argument("vacht", StringArgumentType.word()).suggests((c, sb) -> {
                    RijdierSoort s = Z8Rijdieren.soort(StringArgumentType.getString(c, "id"));
                    return SharedSuggestionProvider.suggest(s == null ? List.of() : Uiterlijk.van(s, Uiterlijk.As.VACHT).stream().map(Uiterlijk.Variant::id).toList(), sb);
                }).executes(c -> {
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    RijdierSoort s = Z8Rijdieren.soort(StringArgumentType.getString(c, "id"));
                    String vacht = StringArgumentType.getString(c, "vacht");
                    Uiterlijk.Variant v = s == null ? null : Uiterlijk.vanSleutel("vacht:" + s.id() + ":" + vacht);
                    if (v == null) {
                        return zeg(c, "onbekende vacht");
                    }
                    Rijdieren.geef(p, s);
                    Aankleden.geef(p, v, false);
                    Aankleden.kies(p, s, Uiterlijk.As.VACHT, vacht);
                    return zeg(c, s.id() + " draagt nu " + vacht);
                }))));
        b.then(Commands.literal("status").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            if (!(p.getVehicle() instanceof RijdierEntity r)) {
                return zeg(c, "je zit niet op een rijdier");
            }
            return zeg(c, r.soort().id() + ": basis " + Math.round(r.rijSnelheidBasis() * 1000) + " %, look '" + r.uiterlijk() + "', zwemt " + r.zwemt() + ", helling "
                    + String.format(java.util.Locale.ROOT, "%.2f", r.helling()) + ", rol x" + String.format(java.util.Locale.ROOT, "%.2f", r.rol()) + " (rol: zie je alleen aan je eigen kant)");
        }));
        b.then(Commands.literal("lijn").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            Vec3 k = Vec3.directionFromRotation(0, p.getYRot()), zij = new Vec3(-k.z, 0, k.x);
            List<Vec3> l = new ArrayList<>();
            for (int i = 0; i <= 12; i++) {
                l.add(p.position().add(k.scale(i * 5)).add(zij.scale(Math.sin(i * 0.6) * 4)));
            }
            Lijnrijder.start(p, l, 3, 0.55, () -> p.sendSystemMessage(Component.literal("lijn klaar")));
            return zeg(c, "lijnrit van 60 blokken: A/D sturen, S remmen, spatie = hupje");
        }).then(Commands.literal("stop").executes(c -> {
            Lijnrijder.stop(c.getSource().getPlayerOrException());
            return zeg(c, "gestopt");
        })));
        b.then(Commands.literal("veld").then(Commands.literal("hier").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            Vec3 k = Vec3.directionFromRotation(0, p.getYRot());
            SteekVeld.TEST = new SteekVeld(p.position().add(k.scale(10)), k);
            return zeg(c, "de lijstbaan ligt nu hier (88 lang, jouw kijkrichting); terug: z8rijdier veld weg");
        })).then(Commands.literal("weg").executes(c -> {
            SteekVeld.TEST = null;
            return zeg(c, "de lijstbaan ligt weer in de arena van de Beer");
        })));
        b.then(Commands.literal("steek").executes(c -> Z8SpelKern.start(c.getSource().getPlayerOrException(), "steek", false) ? 1 : 0)
                .then(Commands.argument("ruiter", StringArgumentType.word()).suggests((c, sb) -> SharedSuggestionProvider.suggest(SteekDev.ids(), sb))
                        .executes(c -> {
                            ServerPlayer p = c.getSource().getPlayerOrException();
                            if (!SteekDev.vraag(p, StringArgumentType.getString(c, "ruiter"))) {
                                return zeg(c, "onbekende ruiter; kies uit " + String.join(", ", SteekDev.ids()));
                            }
                            return Z8SpelKern.start(p, "steek", false) ? 1 : 0;
                        })));
        b.then(Commands.literal("ladder").then(Commands.argument("wis", BoolArgumentType.bool()).executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            return zeg(c, SteekDev.ladder(p, BoolArgumentType.getBool(c, "wis")));
        })));
        b.then(Commands.literal("race").executes(c -> Zeepkist.start(c.getSource().getPlayerOrException(), ZeepkistPotje.Modus.BOTS) ? 1 : 0)
                .then(Commands.literal("geest").executes(c -> Zeepkist.start(c.getSource().getPlayerOrException(), ZeepkistPotje.Modus.GEEST) ? 1 : 0))
                .then(Commands.literal("week").executes(c -> Zeepkist.start(c.getSource().getPlayerOrException(), ZeepkistPotje.Modus.WEEK) ? 1 : 0))
                .then(Commands.literal("bijna").executes(c -> zeg(c, ZeepkistDev.bijna(c.getSource().getPlayerOrException()) ? "laatste 12 blokken (geen record)" : "je racet niet"))));
        event.getDispatcher().register(VadsrijkCommando.wortel(b));
    }
}
