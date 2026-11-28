package nl.juiced.guhs.feature.vadsrijk.zone7.kerker;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;
import nl.juiced.guhs.feature.vadsrijk.kern.Vadsrijk;
import nl.juiced.guhs.feature.vadsrijk.kern.VadsrijkCommando;
import nl.juiced.guhs.feature.vadsrijk.kern.baas.Arenas;
import nl.juiced.guhs.feature.vadsrijk.kern.baas.VadsrijkBaas;
import nl.juiced.guhs.feature.vadsrijk.zone7.kerker.baas.Boorkop;
import nl.juiced.guhs.feature.vadsrijk.zone7.kerker.baas.GroteDemper;
import nl.juiced.guhs.feature.vadsrijk.zone7.kerker.baas.Ketelsmoor;
import nl.juiced.guhs.feature.vadsrijk.zone7.kerker.baas.Opperdemper;

import static nl.juiced.guhs.feature.vadsrijk.zone7.kerker.Z7KerkerPlekken.*;

/**
 * Dev: {@code /guhs vadsrijk z7kerker open|dicht|naar <kamer>|baas <id>|kleppen|tandwielen|deken|info} (Het Hart van de
 * Centrale) and {@code /guhs vadsrijk z7grot bouw|naar [stop]|start|lift|golf|baas|geheim|reset|info} (De Kopermijn).
 */
public final class Z7KerkerCommando {
    private Z7KerkerCommando() {
    }

    static final Map<String, BlockPos> KAMERS = new LinkedHashMap<>();

    static {
        KAMERS.put("luik", INGANG);
        KAMERS.put("aankomst", AANKOMST);
        KAMERS.put("ketelzaal", KETELZAAL.offset(14, 0, 0));
        KAMERS.put("drukkamer", DRUKKAMER);
        KAMERS.put("tandwielgang", BlockPos.containing(gangPunt(0.1)[0]));
        KAMERS.put("raderkamer", RADERKAMER.offset(0, 0, 6));
        KAMERS.put("reuzenrad", REUZENRAD.offset(9, 0, 0));
        KAMERS.put("werkhoek", WERKHOEK);
        KAMERS.put("voorkamer", VOORKAMER);
        KAMERS.put("kernhal", KERNHAL);
        KAMERS.put("kernlift", KERNLIFT);
    }

    static void register(RegisterCommandsEvent event) {
        LiteralArgumentBuilder<CommandSourceStack> k = Commands.literal("z7kerker").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS));
        k.then(Commands.literal("open").executes(c -> {
            Z7Toegang.zetKerker(c.getSource().getPlayerOrException(), true);
            return zeg(c, "Het luik in de Asput is open voor jou (z7kerker:open).");
        }));
        k.then(Commands.literal("dicht").executes(c -> {
            Z7Toegang.zetKerker(c.getSource().getPlayerOrException(), false);
            return zeg(c, "Toegang weg (OP/creatief mag altijd).");
        }));
        k.then(Commands.literal("naar").then(Commands.argument("kamer", StringArgumentType.word())
                .suggests((c, s) -> SharedSuggestionProvider.suggest(KAMERS.keySet(), s)).executes(c -> {
                    BlockPos b = KAMERS.get(StringArgumentType.getString(c, "kamer"));
                    return b == null ? fout(c, "Onbekende kamer.") : naar(c, b);
                })));
        k.then(Commands.literal("baas").then(Commands.argument("baas", StringArgumentType.word())
                .suggests((c, s) -> SharedSuggestionProvider.suggest(List.of("ketelsmoor", "opperdemper", "grote_demper"), s)).executes(c -> {
                    String id = StringArgumentType.getString(c, "baas");
                    String arena = "z7kerker:" + id;
                    if (Arenas.van(arena) == null) {
                        return fout(c, "Onbekende baas.");
                    }
                    Arenas.reset(c.getSource().getServer(), arena);
                    return naar(c, Arenas.van(arena).deur());
                })));
        k.then(Commands.literal("kleppen").executes(c -> {
            ServerLevel sl = rijk(c);
            if (Arenas.baas(sl, Z7KerkerRegistry.ARENA_KETEL) instanceof Ketelsmoor b) {
                b.overdruk(sl);
                return zeg(c, "Ketelsmoor: overdruk op " + b.onderDruk() + " ketel(s).");
            }
            Hart.wandOpenTot = sl.getGameTime() + Hart.WAND_OPEN_TICKS;
            return zeg(c, "Geen Ketelsmoor; de stoomwand in de Drukkamer staat 5 min open. Volgorde was " + java.util.Arrays.toString(Hart.volgorde));
        }));
        k.then(Commands.literal("tandwielen").executes(c -> {
            ServerLevel sl = rijk(c);
            StringBuilder s = new StringBuilder("Tandwielgang (ronde " + Hart.RAD_RONDE + " ticks):");
            for (int i = 0; i < 4; i++) {
                var r = Hart.rad(i);
                s.append(String.format("%n - rad %d bij %.0f %.0f %.0f: %s", i + 1, r[0].x, r[0].y, r[0].z, Hart.gevaar(i, sl.getGameTime()) ? "SPAAK OP DE VLOER" : "vrij"));
            }
            return zeg(c, s.toString());
        }));
        k.then(Commands.literal("deken").executes(c -> {
            ServerLevel sl = rijk(c);
            if (Arenas.baas(sl, Z7KerkerRegistry.ARENA_KERN) instanceof GroteDemper b) {
                if (b.dekenBezig()) {
                    b.kwartEraf(sl);
                    return zeg(c, "Een kwart van de deken eraf (" + b.kwartenEraf() + "/4).");
                }
                b.startDeken(sl);
                return zeg(c, "Kootje houdt de deken vast: " + b.hakenAantal() + " haken.");
            }
            return fout(c, "De Grote Demper is er niet (respawn?).");
        }));
        k.then(Commands.literal("sst").executes(c -> {
            ServerLevel sl = rijk(c);
            if (Arenas.baas(sl, Z7KerkerRegistry.ARENA_RADER) instanceof Opperdemper b) {
                b.sst(sl);
                return zeg(c, "Sst-zones gelegd.");
            }
            return fout(c, "Opperdemper Sus is er niet.");
        }));
        k.then(Commands.literal("info").executes(c -> {
            ServerLevel sl = rijk(c);
            ServerPlayer p = c.getSource().getPlayerOrException();
            StringBuilder s = new StringBuilder("Het Hart van de Centrale: toegang " + Z7Toegang.kerker(p) + ", stoomwand " + (Hart.wandOpen(sl) ? "open" : "dicht")
                    + ", luik " + Hart.luik(sl) + " nieuw gelegd");
            for (String a : List.of(Z7KerkerRegistry.ARENA_KETEL, Z7KerkerRegistry.ARENA_RADER, Z7KerkerRegistry.ARENA_KERN)) {
                VadsrijkBaas b = Arenas.baas(sl, a);
                s.append("\n - ").append(a).append(": ").append(b == null ? "weg (respawn " + Arenas.respawnOp(a) + ")" : "lv " + b.mobLevel() + ", fase " + b.fase());
            }
            return zeg(c, s.toString());
        }));
        event.getDispatcher().register(VadsrijkCommando.wortel(k));

        LiteralArgumentBuilder<CommandSourceStack> g = Commands.literal("z7grot").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS));
        g.then(Commands.literal("bouw").executes(c -> zeg(c, "De Kopermijn gebouwd: " + MijnBouw.bouw(rijk(c), true) + " blokken.")));
        g.then(Commands.literal("naar").executes(c -> naar(c, MIJN_BINNEN)).then(Commands.argument("stop", IntegerArgumentType.integer(0, 4)).executes(c -> {
            int s = IntegerArgumentType.getInteger(c, "stop");
            BlockPos gl = galerij(s);
            return naar(c, gl != null ? gl : s == 4 ? boorput().offset(0, 0, 6) : MIJN_BINNEN);
        })));
        g.then(Commands.literal("geheim").executes(c -> naar(c, GUHRAD_KAMER.offset(4, 0, 3))).then(Commands.literal("scheur").executes(c -> naar(c, SCHEUR.offset(2, 0, 0)))));
        g.then(Commands.literal("start").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            nl.juiced.guhs.feature.vadsrijk.dungeon.DungeonRij.devToegang(p, MIJN);
            naar(c, MIJN_BINNEN);
            return zeg(c, "Kopermijn: jij bent de groep (dev-toegang). Stap in de liftkooi.");
        }));
        g.then(Commands.literal("lift").executes(c -> {
            ServerLevel sl = rijk(c);
            if (Kopermijn.staat == Kopermijn.Staat.GOLF) {
                Kopermijn.GEDAAN.addAll(Kopermijn.LEVEND.keySet());
            }
            if (Kopermijn.staat == Kopermijn.Staat.WACHT || Kopermijn.staat == Kopermijn.Staat.GOLF || Kopermijn.staat == Kopermijn.Staat.KLAAR) {
                Liftkooi.deur(sl, Kopermijn.vloer, STOP_KANT[Kopermijn.stop], -2);
                Kopermijn.doelStop = Kopermijn.stop >= 4 ? 0 : Kopermijn.stop + 1;
                Kopermijn.staat = Kopermijn.Staat.RIJDT;
                return zeg(c, "De kooi rijdt naar stop " + Kopermijn.doelStop + ".");
            }
            return fout(c, Kopermijn.info());
        }));
        g.then(Commands.literal("golf").executes(c -> {
            Kopermijn.GEDAAN.addAll(Kopermijn.LEVEND.keySet());
            return zeg(c, "De golf telt als verslagen.");
        }));
        g.then(Commands.literal("baas").executes(c -> {
            ServerLevel sl = rijk(c);
            Boorkop b = Kopermijn.spawnBaas(sl);
            return b == null ? fout(c, "Kon de Boorkop niet maken.") : naar(c, boorput().offset(0, 0, 6));
        }));
        g.then(Commands.literal("reset").executes(c -> {
            Kopermijn.resetRun(rijk(c), "vadsrijk.grotkerker.reset");
            return zeg(c, "Kopermijn gereset.");
        }));
        g.then(Commands.literal("vergeet").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            Spelers.data(p).gezien.remove(Kopermijn.GEHEIM);
            Spelers.data(p).gezien.remove(Z7Toegang.GROT);
            return zeg(c, "Geheim en grot-markering vergeten.");
        }));
        g.then(Commands.literal("info").executes(c -> zeg(c, Kopermijn.info() + ", gebouwd " + MijnBouw.gebouwd(rijk(c)))));
        event.getDispatcher().register(VadsrijkCommando.wortel(g));
    }

    static ServerLevel rijk(CommandContext<CommandSourceStack> c) {
        return Vadsrijk.level(c.getSource().getServer());
    }

    static int naar(CommandContext<CommandSourceStack> c, BlockPos b) throws CommandSyntaxException {
        ServerPlayer p = c.getSource().getPlayerOrException();
        ServerLevel sl = rijk(c);
        if (b.getY() < 60 && b.getZ() < -2400 && !MijnBouw.gebouwd(sl)) {
            MijnBouw.bouw(sl, false);
        }
        sl.getChunk(b);
        p.teleportTo(sl, b.getX() + 0.5, b.getY() + 0.05, b.getZ() + 0.5, Set.of(), p.getYRot(), p.getXRot(), true);
        return zeg(c, "Naar " + b.toShortString());
    }

    static int zeg(CommandContext<CommandSourceStack> c, String s) {
        c.getSource().sendSuccess(() -> Component.literal(s), false);
        return 1;
    }

    static int fout(CommandContext<CommandSourceStack> c, String s) {
        c.getSource().sendFailure(Component.literal(s));
        return 0;
    }
}
