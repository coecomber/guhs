package nl.juiced.guhs.feature.vadsrijk.zone11.rijdieren;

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
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import nl.juiced.guhs.feature.vadsrijk.economie.RijdierEntity;
import nl.juiced.guhs.feature.vadsrijk.economie.RijdierSoort;
import nl.juiced.guhs.feature.vadsrijk.economie.Rijdieren;
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;
import nl.juiced.guhs.feature.vadsrijk.kern.VadsrijkCommando;
import nl.juiced.guhs.feature.vadsrijk.rijdier.Aankleden;
import nl.juiced.guhs.feature.vadsrijk.rijdier.Uiterlijk.As;
import nl.juiced.guhs.feature.vadsrijk.rijdier.Vahoegje;
import nl.juiced.guhs.feature.vadsrijk.zone11.Z11Ids;
import nl.juiced.guhs.feature.vadsrijk.zone11.Z11Stand;

/**
 * Zone 11, slice rijden, dev command (op 2), {@code /guhs vadsrijk zone11rijden ...}: {@code rijd <id>} (A, or the B id: yours, worn, you sit
 * on it), {@code quest <arg>} (the action {@code zone11_rijdier:<arg>} exactly as the story calls it), {@code alle}, {@code weg},
 * {@code net open|dicht|lijst|halte <id>|kamp <kamp>} (the draisine net: open it for you, list the tracks, get on at a halte or a camp's free
 * draisine), {@code vleugels <eilanden|vasteland> <true|false>} (set a wing flag by hand; the next book check puts it right again unless
 * {@code vleugels vast}), {@code vleugels reken} and {@code status}.
 */
final class Z11RijdierCommando {
    private Z11RijdierCommando() {
    }

    private static int zeg(CommandContext<CommandSourceStack> c, String s) {
        c.getSource().sendSuccess(() -> Component.literal(s), false);
        return 1;
    }

    private static List<String> ids() {
        List<String> l = new ArrayList<>(Z11Ids.RIJDIEREN);
        l.addAll(Z11Ids.RIJDIEREN_B);
        return l;
    }

    static void register(RegisterCommandsEvent event) {
        LiteralArgumentBuilder<CommandSourceStack> b = Commands.literal("zone11rijden").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS));
        b.then(Commands.literal("rijd").then(Commands.argument("id", StringArgumentType.word()).suggests((c, sb) -> SharedSuggestionProvider.suggest(ids(), sb)).executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            String id = StringArgumentType.getString(c, "id").toLowerCase(Locale.ROOT);
            RijdierSoort s = Z11Rijdieren.soort(id), bs = Z11Rijdieren.vanB(id);
            if (s == null && bs == null) {
                return zeg(c, "onbekend rijdier; kies uit " + String.join(", ", ids()));
            }
            RijdierSoort soort = s != null ? s : bs;
            Rijdieren.geef(p, soort);
            Rijdieren.kies(p, soort);
            if (bs != null) {
                Z11Rijdieren.geefB(p, bs);
            }
            Aankleden.kies(p, soort, As.VACHT, bs != null ? Z11Rijdieren.B.get(bs) : "naturel");
            if (p.getVehicle() instanceof RijdierEntity oud && oud.eigenaar() != null) {
                Rijdieren.poef(oud);
            }
            RijdierEntity r = Rijdieren.roep(p, soort);
            return zeg(c, id + " is van jou" + (r != null ? " en je zit erop" : " (roepen lukte hier niet: alleen in het Vadsrijk)"));
        })));
        b.then(Commands.literal("quest").then(Commands.argument("arg", StringArgumentType.word()).executes(c -> {
            Z11Rijdieren.actie(c.getSource().getPlayerOrException(), StringArgumentType.getString(c, "arg"));
            return zeg(c, "gedaan");
        })));
        b.then(Commands.literal("alle").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            for (RijdierSoort s : Z11Rijdieren.SOORTEN) {
                Rijdieren.geef(p, s);
                Z11Rijdieren.geefB(p, s);
            }
            return zeg(c, "Ploegos, Pompdraisine en Formulierenvlieger (met B) zijn van jou");
        }));
        b.then(Commands.literal("weg").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            if (p.getVehicle() instanceof RijdierEntity r && Z11Rijdieren.SOORTEN.contains(r.soort())) {
                Rijdieren.poef(r);
            }
            var eco = Spelers.data(p).extra("economie");
            Z11Rijdieren.SOORTEN.forEach(s -> eco.getCompoundOrEmpty("rijdieren").remove(s.id()));
            List<String> g = new ArrayList<>(List.of(eco.getStringOr("garderobe", "").split(",")));
            g.removeIf(k -> Z11Rijdieren.SOORTEN.stream().anyMatch(s -> k.startsWith("vacht:" + s.id() + ":")));
            eco.putString("garderobe", String.join(",", g.stream().filter(k -> !k.isEmpty()).toList()));
            return zeg(c, "Ploegos, Pompdraisine en Formulierenvlieger vergeten (ook de B-vormen)");
        }));
        LiteralArgumentBuilder<CommandSourceStack> net = Commands.literal("net");
        net.then(Commands.literal("open").executes(c -> {
            Spelers.data(c.getSource().getPlayerOrException()).extra(Z11Draisines.DATA).putBoolean("net_dev", true);
            return zeg(c, "het draisinenet is open voor jou (zonder hq08)");
        }));
        net.then(Commands.literal("dicht").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            Spelers.data(p).extra(Z11Draisines.DATA).remove("net_dev");
            return zeg(c, "het draisinenet volgt weer hq08 (" + (Z11Draisines.open(p) ? "open" : "dicht") + ")");
        }));
        net.then(Commands.literal("lijst").executes(c -> {
            Z11Draisines.overzicht().forEach(l -> zeg(c, l));
            return 1;
        }));
        net.then(Commands.literal("halte").then(Commands.argument("id", StringArgumentType.greedyString())
                .suggests((c, sb) -> SharedSuggestionProvider.suggest(Draisinenet.HALTES.stream().map(Draisinenet.Halte::id), sb)).executes(c -> {
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    String id = StringArgumentType.getString(c, "id");
                    for (Draisinenet.Halte h : Draisinenet.HALTES) {
                        if (h.id().equals(id)) {
                            Vec3 o = h.plek();
                            p.teleportTo(o.x, o.y + 0.2, o.z);
                            return zeg(c, "op halte " + id + " (" + (int) o.x + ", " + (int) o.y + ", " + (int) o.z + ")");
                        }
                    }
                    return zeg(c, "onbekende halte");
                })));
        net.then(Commands.literal("kamp").then(Commands.argument("kamp", StringArgumentType.word())
                .suggests((c, sb) -> SharedSuggestionProvider.suggest(Z11Ids.KAMPEN.stream().map(k -> k.replace("zone11_", "")), sb)).executes(c -> {
                    Z11Draisines.actie(c.getSource().getPlayerOrException(), StringArgumentType.getString(c, "kamp"));
                    return zeg(c, "verzetsdraisine");
                })));
        net.then(Commands.literal("gordel").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            StringBuilder t = new StringBuilder("gordel (ring II):");
            for (Draisinenet.Baan bn : Draisinenet.inRing(2)) {
                t.append(String.format(Locale.ROOT, " %s %.0f%%", bn.id, 100 * Z11Draisines.dekking(bn, Spelers.data(p).extra(Z11Draisines.DATA).getLongOr("dek_" + bn.id, 0L))));
            }
            return zeg(c, t + (Z11Draisines.klaar(p) ? " -> klaar" : ""));
        }));
        b.then(net);
        LiteralArgumentBuilder<CommandSourceStack> vl = Commands.literal("vleugels");
        vl.then(Commands.literal("reken").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            Vleugels.bereken(p);
            return zeg(c, "eilanden " + Vleugels.eilanden(p) + ", vasteland " + Vleugels.vasteland(p));
        }));
        vl.then(Commands.argument("waar", StringArgumentType.word()).suggests((c, sb) -> SharedSuggestionProvider.suggest(List.of("eilanden", "vasteland"), sb))
                .then(Commands.argument("aan", StringArgumentType.word()).suggests((c, sb) -> SharedSuggestionProvider.suggest(List.of("true", "false"), sb)).executes(c -> {
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    boolean vast = StringArgumentType.getString(c, "waar").startsWith("vast");
                    Z11Stand.zet(p, vast ? Z11Ids.VLAG_VLEUGELS_VASTELAND : Z11Ids.VLAG_VLEUGELS_EILANDEN, Boolean.parseBoolean(StringArgumentType.getString(c, "aan")));
                    return zeg(c, "gezet (de boekcontrole zet het binnen 5 tellen weer volgens de boeken)");
                })));
        b.then(vl);
        b.then(Commands.literal("status").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            StringBuilder t = new StringBuilder("net " + (Z11Draisines.open(p) ? "open" : "dicht") + " (" + Draisinenet.BRON + ")");
            t.append(", vleugels eilanden ").append(Z11Stand.vlag(p, Z11Ids.VLAG_VLEUGELS_EILANDEN)).append(" vasteland ")
                    .append(Z11Stand.vlag(p, Z11Ids.VLAG_VLEUGELS_VASTELAND)).append(", hier vliegen: ").append(Vahoegje.magVliegen(p, p.getX(), p.getY(), p.getZ()));
            for (RijdierSoort s : Z11Rijdieren.SOORTEN) {
                t.append(", ").append(s.id()).append(Rijdieren.heeft(p, s) ? " lv " + Rijdieren.level(p, s) : " (nog niet)")
                        .append(Z11Rijdieren.heeftB(p, s) ? " +" + Z11Rijdieren.B.get(s) : "");
            }
            if (p.getRootVehicle() instanceof DraisineWagen w && w.baan() != null) {
                t.append(String.format(Locale.ROOT, "; op baan %s bij %.0f van %.0f, %.0f blok/s", w.baan().id, w.s(), w.baan().lengte(), w.snelheid() * 20));
            } else if (p.getVehicle() instanceof RijdierEntity r) {
                t.append(String.format(Locale.ROOT, "; rijdt %s%s %.0f %%, hup %.2f blok", r.soort().id(), r.geleend() ? " (geleend)" : "",
                        r.rijSnelheid() * 1000, RijdierSoort.springHoogte(r.rijSprong())));
            }
            return zeg(c, t.toString());
        }));
        event.getDispatcher().register(VadsrijkCommando.wortel(b));
    }
}
