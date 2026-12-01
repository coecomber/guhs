package nl.juiced.guhs.feature.vadsrijk.zone8.kerker;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;
import nl.juiced.guhs.feature.vadsrijk.kern.Vadsrijk;
import nl.juiced.guhs.feature.vadsrijk.kern.VadsrijkCommando;
import nl.juiced.guhs.feature.vadsrijk.kern.baas.Arenas;
import nl.juiced.guhs.feature.vadsrijk.zone8.bazen.Z8Baas;
import nl.juiced.guhs.feature.vadsrijk.zone8.bazen.Z8BazenCommando;
import nl.juiced.guhs.feature.vadsrijk.zone8.kerker.baas.Deurwachters;
import nl.juiced.guhs.feature.vadsrijk.zone8.kerker.baas.Kruimelwacht;
import nl.juiced.guhs.feature.vadsrijk.zone8.kerker.baas.LegeHarnas;

import static nl.juiced.guhs.feature.vadsrijk.zone8.kerker.Z8KerkerPlekken.*;

/**
 * Dev: {@code /guhs vadsrijk z8kerker open | dicht | vergeet | naar <kamer> | baas <id> | mechaniek | fase | blij | deur <id> open|dicht |
 * bouw | info}.
 */
public final class Z8KerkerCommando {
    static final Map<String, BlockPos> KAMERS = new LinkedHashMap<>();

    static {
        KAMERS.put("ruine", BOVEN);
        KAMERS.put("wachtkamer", POORT_VOOR);
        KAMERS.put("trap", POORT_ACHTER);
        KAMERS.put("zaal_a", WAKKER_A);
        KAMERS.put("zaal_b", WAKKER_B);
        KAMERS.put("wachtrij", new BlockPos(5301, 40, -257));
        KAMERS.put("hal", WAKKER_HAL);
        KAMERS.put("tafel", new BlockPos(5330, 30, -290));
        KAMERS.put("lift", LIFT.south(3));
    }

    private Z8KerkerCommando() {
    }

    static void register(RegisterCommandsEvent event) {
        LiteralArgumentBuilder<CommandSourceStack> k = Commands.literal("z8kerker").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS));
        k.then(Commands.literal("open").executes(c -> {
            Z8KerkerToegang.zet(c.getSource().getPlayerOrException(), true);
            return zeg(c, "De poort van De Kroonruine is open voor jou (OP en creatief mogen altijd).");
        }));
        k.then(Commands.literal("dicht").executes(c -> {
            Z8KerkerToegang.zet(c.getSource().getPlayerOrException(), false);
            return zeg(c, "Toegang weg.");
        }));
        k.then(Commands.literal("vergeet").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            Spelers.data(p).gezien.remove(Z8KerkerToegang.KLAAR);
            Spelers.data(p).gezien.remove(Z8KerkerToegang.OPEN);
            Kroonruine.VERSLAGEN.remove(p.getUUID());
            return zeg(c, "Kerker vergeten (toegang, gehaald, deuren).");
        }));
        k.then(Commands.literal("naar").then(Commands.argument("kamer", StringArgumentType.word())
                .suggests((c, s) -> SharedSuggestionProvider.suggest(KAMERS.keySet(), s)).executes(c -> {
                    BlockPos b = KAMERS.get(StringArgumentType.getString(c, "kamer"));
                    return b == null ? Z8BazenCommando.fout(c, "Onbekende kamer.") : naar(c, b);
                })));
        k.then(Commands.literal("baas").then(Commands.argument("baas", StringArgumentType.word())
                .suggests((c, s) -> SharedSuggestionProvider.suggest(Z8KerkerRegistry.BAZEN.keySet(), s)).executes(c -> {
                    String arena = "z8kerker:" + StringArgumentType.getString(c, "baas");
                    if (Arenas.van(arena) == null) {
                        return Z8BazenCommando.fout(c, "Onbekende baas.");
                    }
                    Arenas.reset(c.getSource().getServer(), arena);
                    return naar(c, Arenas.van(arena).deur());
                })));
        k.then(Commands.literal("mechaniek").executes(c -> {
            Z8Baas b = Z8BazenCommando.vind(c, Z8Baas.class);
            if (b == null) {
                return Z8BazenCommando.fout(c, "Geen baas in de buurt.");
            }
            ServerLevel sl = (ServerLevel) b.level();
            b.maakWakker(c.getSource().getPlayer());
            if (b instanceof Deurwachters d) {
                d.samenDoor(sl);
            } else if (b instanceof Kruimelwacht w) {
                w.alleKruimels(sl);
            } else if (b instanceof LegeHarnas h) {
                h.uitElkaar(sl);
            }
            return zeg(c, "Mechaniek van " + b.baasId() + " gestart.");
        }));
        k.then(Commands.literal("fase").executes(c -> {
            Z8Baas b = Z8BazenCommando.vind(c, Z8Baas.class);
            if (b == null) {
                return Z8BazenCommando.fout(c, "Geen baas in de buurt.");
            }
            b.maakWakker(c.getSource().getPlayer());
            b.krijgSchade(b.maxVads() * 0.3, c.getSource().getPlayer());
            return zeg(c, b.baasId() + ": fase " + b.fase() + ", " + (int) (100 * b.vads() / b.maxVads()) + " %");
        }));
        k.then(Commands.literal("blij").executes(c -> {
            Z8Baas b = Z8BazenCommando.vind(c, Z8Baas.class);
            if (b == null) {
                return Z8BazenCommando.fout(c, "Geen baas in de buurt.");
            }
            b.maakWakker(c.getSource().getPlayer());
            b.verslagen(c.getSource().getPlayer());
            return zeg(c, b.baasId() + " is opgevrolijkt.");
        }));
        var deur = Commands.argument("deur", StringArgumentType.word()).suggests((c, s) -> SharedSuggestionProvider.suggest(
                Kroonruine.DEUREN.stream().map(Kroonruine.Deur::id), s));
        deur.then(Commands.literal("open").executes(c -> deur(c, true)));
        deur.then(Commands.literal("dicht").executes(c -> deur(c, false)));
        k.then(Commands.literal("deur").then(deur));
        k.then(Commands.literal("bouw").executes(c -> zeg(c, KroonBouw.bouw(rijk(c), true) ? "De Kroonruine opnieuw geplaatst." : "Sjabloon ontbreekt.")));
        k.then(Commands.literal("info").executes(c -> {
            ServerLevel sl = rijk(c);
            StringBuilder s = new StringBuilder("gebouwd " + KroonBouw.gebouwd(sl) + "\n");
            for (Kroonruine.Deur d : Kroonruine.DEUREN) {
                s.append(d.id()).append(": ").append(Kroonruine.open(d, sl) ? "open" : "dicht").append(" (").append(d.opent()).append(")\n");
            }
            for (String a : Z8KerkerRegistry.BAZEN.keySet()) {
                var b = Arenas.baas(sl, "z8kerker:" + a);
                s.append(a).append(": ").append(b == null ? "weg" : "fase " + b.fase() + ", " + (int) b.vads() + "/" + (int) b.maxVads()).append('\n');
            }
            return zeg(c, s.toString().trim());
        }));
        event.getDispatcher().register(VadsrijkCommando.wortel(k));
    }

    private static int deur(CommandContext<CommandSourceStack> c, boolean open) {
        String id = StringArgumentType.getString(c, "deur");
        for (Kroonruine.Deur d : Kroonruine.DEUREN) {
            if (d.id().equals(id)) {
                return zeg(c, id + (Kroonruine.zet(rijk(c), d, open) ? open ? " open." : " dicht." : ": er staat iemand in."));
            }
        }
        return Z8BazenCommando.fout(c, "Onbekende deur.");
    }

    private static ServerLevel rijk(CommandContext<CommandSourceStack> c) {
        return Vadsrijk.level(c.getSource().getServer());
    }

    private static int naar(CommandContext<CommandSourceStack> c, BlockPos b) throws CommandSyntaxException {
        ServerPlayer p = c.getSource().getPlayerOrException();
        ServerLevel sl = rijk(c);
        if (!KroonBouw.gebouwd(sl)) {
            KroonBouw.bouw(sl, false);
        }
        sl.getChunk(b);
        p.teleportTo(sl, b.getX() + 0.5, b.getY() + 0.05, b.getZ() + 0.5, Set.of(), p.getYRot(), p.getXRot(), true);
        return zeg(c, "Naar " + b.toShortString());
    }

    private static int zeg(CommandContext<CommandSourceStack> c, String s) {
        return Z8BazenCommando.zeg(c, s);
    }
}
