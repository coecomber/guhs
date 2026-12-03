package nl.juiced.guhs.feature.vadsrijk.zone10.kerker;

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
import nl.juiced.guhs.feature.vadsrijk.dungeon.DungeonRij;
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;
import nl.juiced.guhs.feature.vadsrijk.kern.Vadsrijk;
import nl.juiced.guhs.feature.vadsrijk.kern.VadsrijkCommando;
import nl.juiced.guhs.feature.vadsrijk.npc.Questlog;
import nl.juiced.guhs.feature.vadsrijk.zone10.Z10Ids;
import nl.juiced.guhs.feature.vadsrijk.zone10.Z10Stand;
import nl.juiced.guhs.feature.vadsrijk.zone10.kerker.baas.DiepsteGat;
import nl.juiced.guhs.feature.vadsrijk.zone10.kerker.baas.Knipperlicht;
import nl.juiced.guhs.feature.vadsrijk.zone10.kerker.baas.Stutreus;
import nl.juiced.guhs.feature.vadsrijk.zone10.kerker.baas.Z10KerkerBaas;
import nl.juiced.guhs.feature.vadsrijk.zone8.bazen.Z8BazenCommando;

import static nl.juiced.guhs.feature.vadsrijk.zone10.kerker.Z10KerkerPlekken.*;

/**
 * Dev: {@code /guhs vadsrijk zone10kerker open | dicht | vergeet | naar <plek> | start | deel <deel> | baas | mechaniek | fase | blij | wipe |
 * pomp | bouw | rust | info}.
 */
public final class Z10KerkerCommando {
    static final Map<String, BlockPos> PLEKKEN = new LinkedHashMap<>();

    static {
        PLEKKEN.put("mijnpoort", DEUR_VOOR);
        PLEKKEN.put("binnen", DEUR_BINNEN);
        PLEKKEN.put("aankomst", AANKOMST);
        PLEKKEN.put("lampenkamer", LAMPENKAMER);
        PLEKKEN.put("station", STATION);
        PLEKKEN.put("trechter", TRECHTER_ONDER);
        PLEKKEN.put("donkere_zaal", CHECKPOINTS.get(1));
        PLEKKEN.put("stuttengang", CHECKPOINTS.get(2));
        PLEKKEN.put("steunzaal", STUTTENGANG);
        PLEKKEN.put("natte_gang", CHECKPOINTS.get(3));
        PLEKKEN.put("emmerlift", EMMERLIFT);
        PLEKKEN.put("diepste_gat", CHECKPOINTS.get(4));
        PLEKKEN.put("liftkooi", KOOI.north(2));
    }

    private Z10KerkerCommando() {
    }

    static void register(RegisterCommandsEvent event) {
        LiteralArgumentBuilder<CommandSourceStack> k = Commands.literal("zone10kerker").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS));
        k.then(Commands.literal("open").executes(c -> {
            Z10KerkerToegang.zet(c.getSource().getPlayerOrException(), true);
            return zeg(c, "Schacht Nul is open voor jou (Bikkel neuriede; OP en creatief mogen altijd).");
        }));
        k.then(Commands.literal("dicht").executes(c -> {
            Z10KerkerToegang.zet(c.getSource().getPlayerOrException(), false);
            return zeg(c, "Schacht Nul is weer dicht voor jou.");
        }));
        k.then(Commands.literal("vergeet").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            Z10Stand.zet(p, Z10Ids.VLAG_SCHACHT_NUL, false);
            Z10Stand.zet(p, Z10Ids.VLAG_KERKER_KLAAR, false);
            Questlog.zetVlag(p, Z10Ids.GEHEIMEN.get(2), false);
            Spelers.data(p).gezien.remove("zone10kerker:soep");
            Spelers.data(p).gezien.remove("zone10kerker:binnen");
            Spelers.data(p).extra(DiepeMijn.DATA).putInt("clears", 0);
            return zeg(c, "De Diepe Mijn vergeten (Schacht Nul, gehaald, kaartje, soep, clears).");
        }));
        k.then(Commands.literal("naar").then(Commands.argument("plek", StringArgumentType.word())
                .suggests((c, s) -> SharedSuggestionProvider.suggest(PLEKKEN.keySet(), s)).executes(c -> {
                    BlockPos b = PLEKKEN.get(StringArgumentType.getString(c, "plek"));
                    return b == null ? Z8BazenCommando.fout(c, "Onbekende plek.") : naar(c, b);
                })));
        k.then(Commands.literal("start").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            ServerLevel sl = rijk(c);
            if (!MijnBouw.gebouwd(sl)) {
                MijnBouw.bouw(sl, false);
            }
            DungeonRij.devToegang(p, DiepeMijn.ID);
            naar(c, DEUR_BINNEN);
            return zeg(c, "Jij bent nu de groep van De Diepe Mijn; de run begint zodra je binnen bent.");
        }));
        k.then(Commands.literal("deel").then(Commands.argument("deel", StringArgumentType.word())
                .suggests((c, s) -> SharedSuggestionProvider.suggest(java.util.Arrays.stream(DiepeMijn.Deel.values()).map(d -> d.name().toLowerCase(java.util.Locale.ROOT)), s))
                .executes(c -> {
                    DiepeMijn.Deel d;
                    try {
                        d = DiepeMijn.Deel.valueOf(StringArgumentType.getString(c, "deel").toUpperCase(java.util.Locale.ROOT));
                    } catch (IllegalArgumentException ex) {
                        return Z8BazenCommando.fout(c, "Onbekend deel.");
                    }
                    springNaar(rijk(c), d);
                    return naar(c, CHECKPOINTS.get(DiepeMijn.cp));
                })));
        k.then(Commands.literal("baas").executes(c -> {
            ServerLevel sl = rijk(c);
            Z10KerkerBaas b = switch (DiepeMijn.deel) {
                case STUTTEN, STEUN -> DiepeMijn.spawnBaas(sl, Z10KerkerRegistry.STUTREUS.get(), S, S_R);
                case NAT, EMMER, GAT, KLAAR -> DiepeMijn.spawnBaas(sl, Z10KerkerRegistry.DIEPSTE_GAT.get(), G, G_R);
                default -> DiepeMijn.spawnBaas(sl, Z10KerkerRegistry.KNIPPERLICHT.get(), DZ, DZ_R);
            };
            return zeg(c, b == null ? "Geen baas." : b.baasId() + " staat klaar.");
        }));
        k.then(Commands.literal("mechaniek").executes(c -> {
            Z10KerkerBaas b = DiepeMijn.baas(rijk(c));
            if (b == null) {
                return Z8BazenCommando.fout(c, "Geen baas in deze run.");
            }
            ServerLevel sl = rijk(c);
            if (b instanceof Knipperlicht k2) {
                k2.splits(sl);
            } else if (b instanceof Stutreus s) {
                s.scheur(sl, 3);
            } else if (b instanceof DiepsteGat g) {
                g.aderen(sl);
            }
            return zeg(c, "Mechaniek van " + b.baasId() + " gestart.");
        }));
        k.then(Commands.literal("fase").executes(c -> {
            Z10KerkerBaas b = DiepeMijn.baas(rijk(c));
            if (b == null) {
                return Z8BazenCommando.fout(c, "Geen baas in deze run.");
            }
            ServerLevel sl = rijk(c);
            if (b instanceof Knipperlicht k2) {
                k2.leegFase(sl);
            } else if (b instanceof Stutreus s) {
                s.moeFase(sl);
            } else {
                b.krijgSchade(b.maxVads() * 0.3, c.getSource().getPlayer());
            }
            return zeg(c, b.baasId() + ": fase " + b.fase() + ", " + (int) (100 * b.vads() / b.maxVads()) + " %");
        }));
        k.then(Commands.literal("blij").executes(c -> {
            Z10KerkerBaas b = DiepeMijn.baas(rijk(c));
            if (b == null) {
                return Z8BazenCommando.fout(c, "Geen baas in deze run.");
            }
            b.verslagen(c.getSource().getPlayer());
            return zeg(c, b.baasId() + " is opgevrolijkt.");
        }));
        k.then(Commands.literal("wipe").executes(c -> {
            DiepeMijn.wipe(rijk(c));
            return zeg(c, "Wipe: dit deel begint opnieuw (wipes: " + DiepeMijn.wipes + ").");
        }));
        k.then(Commands.literal("pomp").executes(c -> {
            ServerLevel sl = rijk(c);
            for (int i = 0; i < 3; i++) {
                if (!DiepeMijn.GEPOMPT[i]) {
                    DiepeMijn.gepompt(sl, i);
                }
            }
            return zeg(c, "Alle pompen gedaan, de schacht is leeg.");
        }));
        k.then(Commands.literal("bouw").executes(c -> zeg(c, MijnBouw.bouw(rijk(c), true) && MijnBouw.bouwPoort(rijk(c), true)
                ? "De Diepe Mijn (de kopie) en Schacht Nul opnieuw geplaatst." : "Sjabloon ontbreekt.")));
        k.then(Commands.literal("rust").executes(c -> {
            DiepeMijn.resetRun(rijk(c), null);
            MijnBouw.rust(rijk(c));
            return zeg(c, "De run is weg, de mijn staat zoals in de tegels.");
        }));
        k.then(Commands.literal("info").executes(c -> zeg(c, DiepeMijn.info() + "\ngebouwd " + MijnBouw.gebouwd(rijk(c)) + ", water " + MijnBouw.waterLagen(rijk(c)))));
        event.getDispatcher().register(VadsrijkCommando.wortel(k));
    }

    /** Dev: jumps the run to a part (the gates, water and checkpoint as if the parts before it were done). */
    static void springNaar(ServerLevel sl, DiepeMijn.Deel d) {
        if (DiepeMijn.deel == DiepeMijn.Deel.SLAAPT) {
            DiepeMijn.start(sl, java.util.List.of());
        }
        Z10KerkerBaas b = DiepeMijn.baas(sl);
        if (b != null) {
            b.discard();
        }
        DiepeMijn.deel = d;
        int o = d.ordinal();
        DiepeMijn.cp = o >= DiepeMijn.Deel.GAT.ordinal() ? 4 : o >= DiepeMijn.Deel.NAT.ordinal() ? 3 : o >= DiepeMijn.Deel.STUTTEN.ordinal() ? 2
                : o >= DiepeMijn.Deel.DONKER.ordinal() ? 1 : 0;
        MijnBouw.hek(sl, DZ_HEK_VAN, DZ_HEK_TOT, o >= DiepeMijn.Deel.STUTTEN.ordinal());
        MijnBouw.hek(sl, S_HEK_VAN, S_HEK_TOT, o >= DiepeMijn.Deel.NAT.ordinal());
        boolean leeg = o >= DiepeMijn.Deel.EMMER.ordinal();
        for (int i = 0; i < 3; i++) {
            DiepeMijn.GEPOMPT[i] = leeg;
        }
        MijnBouw.schacht(sl, leeg ? 0 : SCHACHT_Y2 - SCHACHT_Y1 + 1);
        MijnBouw.licht(sl, o >= DiepeMijn.Deel.STUTTEN.ordinal());
    }

    private static ServerLevel rijk(CommandContext<CommandSourceStack> c) {
        return Vadsrijk.level(c.getSource().getServer());
    }

    private static int naar(CommandContext<CommandSourceStack> c, BlockPos b) throws CommandSyntaxException {
        ServerPlayer p = c.getSource().getPlayerOrException();
        ServerLevel sl = rijk(c);
        if (!MijnBouw.gebouwd(sl)) {
            MijnBouw.bouw(sl, false);
        }
        if (!MijnBouw.poortGebouwd(sl)) {
            MijnBouw.bouwPoort(sl, false);
        }
        sl.getChunk(b);
        p.teleportTo(sl, b.getX() + 0.5, b.getY() + 0.05, b.getZ() + 0.5, Set.of(), p.getYRot(), p.getXRot(), true);
        return zeg(c, "Naar " + b.toShortString());
    }

    private static int zeg(CommandContext<CommandSourceStack> c, String s) {
        return Z8BazenCommando.zeg(c, s);
    }
}
