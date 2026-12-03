package nl.juiced.guhs.feature.vadsrijk.zone10.rijdieren;

import java.util.ArrayList;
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
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;
import nl.juiced.guhs.feature.vadsrijk.kern.VadsrijkCommando;
import nl.juiced.guhs.feature.vadsrijk.rijdier.Aankleden;
import nl.juiced.guhs.feature.vadsrijk.rijdier.Uiterlijk.As;
import nl.juiced.guhs.feature.vadsrijk.zone10.Z10Ids;

/**
 * Zone 10, slice rijden, dev command (op 2), {@code /guhs vadsrijk zone10rijdieren ...}: {@code rijd <id>} (A, or the B id: yours, worn, and you
 * sit on it), {@code quest <arg>} (the quest action, exactly as the story calls it), {@code leen} (the verzetslorrie), {@code alle} (the three
 * and their B looks), {@code weg} (forget them), {@code uitkijk} (mark the seven lookouts seen), {@code status}.
 */
final class Z10RijdierCommando {
    private Z10RijdierCommando() {
    }

    private static int zeg(CommandContext<CommandSourceStack> c, String s) {
        c.getSource().sendSuccess(() -> Component.literal(s), false);
        return 1;
    }

    private static List<String> ids() {
        List<String> l = new ArrayList<>(Z10Ids.RIJDIEREN);
        l.addAll(Z10Ids.RIJDIEREN_B);
        return l;
    }

    static void register(RegisterCommandsEvent event) {
        LiteralArgumentBuilder<CommandSourceStack> b = Commands.literal("zone10rijdieren").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS));
        b.then(Commands.literal("rijd").then(Commands.argument("id", StringArgumentType.word()).suggests((c, sb) -> SharedSuggestionProvider.suggest(ids(), sb)).executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            String id = StringArgumentType.getString(c, "id").toLowerCase(Locale.ROOT);
            RijdierSoort s = Z10Rijdieren.soort(id), bs = Z10Rijdieren.vanB(id);
            if (s == null && bs == null) {
                return zeg(c, "onbekend rijdier; kies uit " + String.join(", ", ids()));
            }
            RijdierSoort soort = s != null ? s : bs;
            Rijdieren.geef(p, soort);
            Rijdieren.kies(p, soort);
            if (bs != null) {
                Z10Rijdieren.geefB(p, bs);
            }
            Aankleden.kies(p, soort, As.VACHT, bs != null ? Z10Rijdieren.B.get(bs) : "naturel");
            if (p.getVehicle() instanceof RijdierEntity oud && oud.eigenaar() != null) {
                Rijdieren.poef(oud);
            }
            RijdierEntity r = Rijdieren.roep(p, soort);
            return zeg(c, id + " is van jou" + (r != null ? " en je zit erop" : " (roepen lukte hier niet: alleen in het Vadsrijk)"));
        })));
        b.then(Commands.literal("quest").then(Commands.argument("arg", StringArgumentType.word()).executes(c -> {
            Z10Rijdieren.actie(c.getSource().getPlayerOrException(), StringArgumentType.getString(c, "arg"));
            return zeg(c, "gedaan");
        })));
        b.then(Commands.literal("leen").executes(c -> {
            RijdierEntity r = Z10Rijdieren.leen(c.getSource().getPlayerOrException(), Z10Rijdieren.VERZETSLORRIE);
            return zeg(c, r != null ? "verzetslorrie onder je" : "hier geen lorrie (alleen in het Vadsrijk)");
        }));
        b.then(Commands.literal("alle").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            for (RijdierSoort s : Z10Rijdieren.SOORTEN) {
                Rijdieren.geef(p, s);
                Z10Rijdieren.geefB(p, s);
            }
            return zeg(c, "Mijnlorre, Rotsbok en Glimrups (met B) zijn van jou");
        }));
        b.then(Commands.literal("weg").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            if (p.getVehicle() instanceof RijdierEntity r && Z10Rijdieren.SOORTEN.contains(r.soort())) {
                Rijdieren.poef(r);
            }
            var eco = Spelers.data(p).extra("economie");
            Z10Rijdieren.SOORTEN.forEach(s -> eco.getCompoundOrEmpty("rijdieren").remove(s.id()));
            List<String> g = new ArrayList<>(List.of(eco.getStringOr("garderobe", "").split(",")));
            g.removeIf(k -> Z10Rijdieren.SOORTEN.stream().anyMatch(s -> k.startsWith("vacht:" + s.id() + ":")));
            eco.putString("garderobe", String.join(",", g.stream().filter(k -> !k.isEmpty()).toList()));
            return zeg(c, "Mijnlorre, Rotsbok en Glimrups vergeten (ook de B-vormen)");
        }));
        b.then(Commands.literal("uitkijk").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            Z10Ids.UITKIJK.forEach(u -> Spelers.data(p).gezien.add("vr_w_uitkijk_" + u));
            return zeg(c, "alle zeven uitkijkpunten gezien (de kristalbok komt binnen 5 tellen)");
        }));
        b.then(Commands.literal("status").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            StringBuilder t = new StringBuilder("uitkijk " + (Z10Rijdieren.alleUitkijk(p) ? "alle" : "nog niet alle"));
            for (RijdierSoort s : Z10Rijdieren.SOORTEN) {
                t.append(", ").append(s.id()).append(Rijdieren.heeft(p, s) ? " lv " + Rijdieren.level(p, s) : " (nog niet)")
                        .append(Z10Rijdieren.heeftB(p, s) ? " +" + Z10Rijdieren.B.get(s) : "");
            }
            if (p.getVehicle() instanceof RijdierEntity r) {
                t.append(String.format(Locale.ROOT, "; rijdt %s%s %.0f %%, hup %.2f blok, stap %.1f%s%s", r.soort().id(), r.geleend() ? " (geleend)" : "",
                        r.rijSnelheid() * 1000, RijdierSoort.springHoogte(r.rijSprong()), r.maxUpStep(), r.opRail() ? ", op de rails" : "",
                        Z10Rijdieren.klimVerbod(r.getX(), r.getY(), r.getZ()) ? ", klimverbod" : ""));
            }
            Z10Rijdieren.Rit rit = Z10Rijdieren.LIJN.get(p.getUUID());
            if (rit != null) {
                t.append(String.format(Locale.ROOT, "; lorrielijn fase %d, %.0f blokken op de rails", rit.fase, rit.rail));
            }
            return zeg(c, t.toString());
        }));
        event.getDispatcher().register(VadsrijkCommando.wortel(b));
    }
}
