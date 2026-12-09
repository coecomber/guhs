package nl.juiced.guhs.feature.vadsrijk.zone11.finale;

import java.util.List;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;

import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import nl.juiced.guhs.feature.vadsrijk.kern.VadsrijkCommando;
import nl.juiced.guhs.feature.vadsrijk.zone11.Z11Ids;
import nl.juiced.guhs.feature.vadsrijk.zone11.Z11Stand;

/**
 * Zone 11 finale commands, {@code /guhs vadsrijk zone11finale ...}: for everyone {@code verlaat} (out of the Schaal), {@code optie <grijs|flits|
 * steuntje>} (accessibility), {@code opnieuw} (a replay once you finished); gamemasters: {@code start} | {@code fase <1..4>} | {@code plat} |
 * {@code geef} (the koek, as if given) | {@code scene <id>} | {@code sla} (skip the running scene) | {@code klaar} (all flags as after the
 * finale) | {@code reset} (the finale undone for you) | {@code bouw <slot>} | {@code info}.
 */
public final class Z11FinaleCommando {
    private Z11FinaleCommando() {
    }

    private static LiteralArgumentBuilder<CommandSourceStack> dev(String naam) {
        return Commands.literal(naam).requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS));
    }

    private static int zeg(CommandContext<CommandSourceStack> c, String s) {
        c.getSource().sendSuccess(() -> Component.literal(s), false);
        return 1;
    }

    static void register(RegisterCommandsEvent event) {
        LiteralArgumentBuilder<CommandSourceStack> b = Commands.literal("zone11finale");
        b.then(Commands.literal("verlaat").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            if (!Z11Finale.verlaat(p)) {
                p.sendSystemMessage(Component.translatable(Z11Finale.T + "verlaat.niet").withStyle(ChatFormatting.GRAY));
            }
            return 1;
        }));
        b.then(Commands.literal("optie").then(Commands.argument("naam", StringArgumentType.word())
                .suggests((c, s) -> SharedSuggestionProvider.suggest(Z11FinaleData.OPTIES, s)).executes(c -> {
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    String o = StringArgumentType.getString(c, "naam");
                    if (!Z11FinaleData.OPTIES.contains(o)) {
                        return 0;
                    }
                    boolean aan = Z11FinaleData.wissel(p, o);
                    p.sendSystemMessage(Component.translatable(Z11Finale.T + "optie." + o + (aan ? ".aan" : ".uit")).withStyle(ChatFormatting.LIGHT_PURPLE));
                    return 1;
                })));
        b.then(Commands.literal("opnieuw").executes(c -> {
            Z11Finale.start(c.getSource().getPlayerOrException(), true);
            return 1;
        }));
        b.then(dev("start").executes(c -> zeg(c, Z11Finale.start(c.getSource().getPlayerOrException(), false) ? "Finale gestart." : "Kan nu niet.")));
        b.then(dev("fase").then(Commands.argument("n", IntegerArgumentType.integer(1, 4)).executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            Z11FinaleKeizer k = Z11Finale.keizer(p);
            int n = IntegerArgumentType.getInteger(c, "n");
            if (k == null) {
                Z11FinaleData.zetFase(p, n);
                return zeg(c, "Geen gevecht: de volgende start begint in fase " + n + ".");
            }
            k.naarFase((ServerLevel) p.level(), n);
            Z11Finale.faseBereikt(p, k, n);
            return zeg(c, "Fase " + n + ".");
        })));
        b.then(dev("plat").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            Z11Finale.flauw(p);
            return zeg(c, "Plat in deze fase: " + (Z11Finale.keizer(p) == null ? "-" : Z11FinaleData.plat(p, Z11Finale.keizer(p).faseNu())));
        }));
        b.then(dev("geef").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            Z11FinaleKeizer k = Z11Finale.keizer(p);
            if (k == null) {
                return zeg(c, "Geen gevecht.");
            }
            Z11Finale.gegeven(p, k);
            return 1;
        }));
        b.then(dev("scene").then(Commands.argument("id", StringArgumentType.word())
                .suggests((c, s) -> SharedSuggestionProvider.suggest(Z11FinaleScenes.HERINNERBAAR, s)).executes(c -> {
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    String id = StringArgumentType.getString(c, "id");
                    if (id.equals("vahoegje_groot") || id.equals("vleugels")) {
                        Z11FinaleScenes.naFinale(p, true);
                    } else if (id.equals("aftiteling")) {
                        Z11FinaleScenes.aftiteling(p, "");
                    } else {
                        Z11FinaleScenes.herinnering(p, id);
                    }
                    return 1;
                })));
        b.then(dev("sla").executes(c -> {
            Z11FinaleScenes.sla(c.getSource().getPlayerOrException());
            return 1;
        }));
        b.then(dev("klaar").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            Z11FinaleScenes.vlaggen(p);
            Z11FinaleData.zetKlaar(p);
            return zeg(c, "Keizer verslagen, Schaal vol, Vahoegje groot (vlaggen gezet).");
        }));
        b.then(dev("reset").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            for (String k : List.copyOf(Z11FinaleData.data(p).keySet())) {
                Z11FinaleData.data(p).remove(k);
            }
            Z11Stand.zet(p, Z11Ids.VLAG_KEIZER, false);
            Z11Stand.zet(p, Z11Ids.VLAG_SCHAAL_VOL, false);
            return zeg(c, "Finale teruggezet (vlaggen uit; Vahoegje blijft groot als hij het al was).");
        }));
        b.then(dev("bouw").then(Commands.argument("slot", IntegerArgumentType.integer(0, Z11FinalePlekken.SLOTS - 1)).executes(c -> {
            ServerLevel sl = c.getSource().getLevel();
            int slot = IntegerArgumentType.getInteger(c, "slot");
            Z11FinaleKom.Bouwer bw = new Z11FinaleKom.Bouwer(slot);
            while (!bw.verder(sl, 400)) {
                // (all at once)
            }
            Z11FinaleOpslag d = Z11FinaleOpslag.get(sl.getServer());
            d.zet(() -> {
                d.versie = Z11FinaleKom.VERSIE;
                d.gebouwd |= 1 << slot;
            });
            return zeg(c, "Slot " + slot + " gebouwd rond " + Z11FinaleKom.midden(slot).toShortString());
        })));
        b.then(dev("info").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            Z11FinaleKeizer k = Z11Finale.keizer(p);
            return zeg(c, "In finale: " + Z11Finale.in(p) + ", fase " + Z11FinaleData.fase(p) + ", klaar " + Z11FinaleData.klaar(p)
                    + (k == null ? "" : ", Keizer " + Math.round(100 * k.vads() / k.maxVads()) + "%, kranen " + Z11FinaleKeizer.aantal(k.dicht) + ", treffers "
                            + k.treffers + ", gaven " + k.gaven)
                    + ", slots bezet " + Z11Finale.SESSIES.size());
        }));
        event.getDispatcher().register(VadsrijkCommando.wortel(b));
    }
}
