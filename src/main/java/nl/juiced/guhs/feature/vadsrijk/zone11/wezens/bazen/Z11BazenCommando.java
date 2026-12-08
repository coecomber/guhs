package nl.juiced.guhs.feature.vadsrijk.zone11.wezens.bazen;

import java.util.Set;

import javax.annotation.Nullable;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import nl.juiced.guhs.feature.vadsrijk.kern.Vadsrijk;
import nl.juiced.guhs.feature.vadsrijk.kern.VadsrijkCommando;
import nl.juiced.guhs.feature.vadsrijk.kern.baas.Arenas;
import nl.juiced.guhs.feature.vadsrijk.zone3.bazen.Z3Doel;

/**
 * Dev command {@code /guhs vadsrijk zone11bazen ...} (op level 2):
 * <pre>
 *   naar kudde|grote_pomp|stempelkolos|vingerwacht   to the arena
 *   reset                                             all four fresh in their arena
 *   fase | vol | info                                 the nearest zone-11 field boss
 *   stoot | bel | storm                               De Uitgeholde Kudde
 *   knik | kraan | zuig | druppel | lek               De Grote Pomp
 *   stempel | kussen | koekje                         De Stempelkolos
 *   beweeg                                            De Vingerwacht (the move of the living statue)
 * </pre>
 */
public final class Z11BazenCommando {
    private Z11BazenCommando() {
    }

    private interface Doe<T extends Z11Baas> {
        void doe(T b, ServerLevel sl, ServerPlayer p);
    }

    static void register(RegisterCommandsEvent event) {
        LiteralArgumentBuilder<CommandSourceStack> k = Commands.literal("zone11bazen").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS));
        Z11BazenRegistry.PLEKKEN.forEach((naam, pl) -> naar(k, naam, pl.centrum().offset(0, 0, pl.straal() - 2)));
        k.then(Commands.literal("reset").executes(c -> {
            for (String a : Z11BazenRegistry.arenaIds()) {
                Arenas.reset(c.getSource().getServer(), a);
            }
            return zeg(c, "De vier veldbazen staan er weer.");
        }));
        doe(k, "fase", Z11Baas.class, (b, sl, p) -> b.krijgSchade(b.maxVads() * 0.25, p));
        doe(k, "vol", Z11Baas.class, (b, sl, p) -> b.verslagen(p));
        doe(k, "info", Z11Baas.class, (b, sl, p) -> {
        });
        doe(k, "stoot", UitgeholdeKudde.class, (b, sl, p) -> b.stoot(sl));
        doe(k, "bel", UitgeholdeKudde.class, (b, sl, p) -> b.luid(sl, p.position(), p));
        doe(k, "storm", UitgeholdeKudde.class, (b, sl, p) -> b.storm(sl, p));
        doe(k, "knik", GrotePomp.class, (b, sl, p) -> b.knik(sl, p));
        doe(k, "kraan", GrotePomp.class, (b, sl, p) -> {
            for (Z3Doel d : b.kranenLijst()) {
                if (d.stand() == 0) {
                    b.dichtKraan(sl, d);
                    break;
                }
            }
        });
        doe(k, "zuig", GrotePomp.class, (b, sl, p) -> b.zuig(sl));
        doe(k, "druppel", GrotePomp.class, (b, sl, p) -> b.druppel(sl));
        doe(k, "lek", GrotePomp.class, (b, sl, p) -> {
            for (Z3Doel d : b.lekLijst()) {
                if (d.stand() == 0) {
                    b.dichtLek(sl, d);
                    break;
                }
            }
        });
        doe(k, "stempel", Stempelkolos.class, (b, sl, p) -> b.stempel(sl, p.position()));
        doe(k, "kussen", Stempelkolos.class, (b, sl, p) -> {
            for (Z3Doel d : b.doelen(Z11BazenRegistry.INKTKUSSEN.get())) {
                b.rolKussen(sl, d, p.position());
                break;
            }
        });
        doe(k, "koekje", Stempelkolos.class, (b, sl, p) -> {
            for (Z3Doel d : b.doelen(Z11BazenRegistry.LESSENAAR.get())) {
                b.koekje(sl, d);
                break;
            }
        });
        doe(k, "beweeg", Vingerwacht.class, (b, sl, p) -> b.beweeg(sl, b.beeld(), p));
        event.getDispatcher().register(VadsrijkCommando.wortel(k));
    }

    private static void naar(LiteralArgumentBuilder<CommandSourceStack> k, String naam, BlockPos b) {
        k.then(Commands.literal("naar").then(Commands.literal(naam).executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            ServerLevel sl = Vadsrijk.level(c.getSource().getServer());
            if (sl == null) {
                return zeg(c, "Geen Vadsrijk.");
            }
            if (!Vadsrijk.in(p)) {
                VadsrijkCommando.naarBinnen(p, false);
            }
            sl.getChunk(b);
            p.teleportTo(sl, b.getX() + 0.5, b.getY() + 1, b.getZ() + 0.5, Set.of(), 180, 0, true);
            return zeg(c, "Naar " + naam + " (" + b.toShortString() + ").");
        })));
    }

    private static <T extends Z11Baas> void doe(LiteralArgumentBuilder<CommandSourceStack> k, String naam, Class<T> soort, Doe<T> d) {
        k.then(Commands.literal(naam).executes(c -> {
            T b = vind(c, soort);
            if (b == null) {
                c.getSource().sendFailure(Component.literal("Geen " + soort.getSimpleName() + " in de buurt."));
                return 0;
            }
            ServerPlayer p = c.getSource().getPlayerOrException();
            d.doe(b, p.level(), p);
            return zeg(c, naam + ": " + b.baasId() + " fase " + b.fase() + ", " + (int) (100 * b.vads() / Math.max(1, b.maxVads())) + " % op "
                    + b.blockPosition().toShortString());
        }));
    }

    @Nullable
    private static <T extends Z11Baas> T vind(CommandContext<CommandSourceStack> c, Class<T> soort) throws CommandSyntaxException {
        ServerPlayer p = c.getSource().getPlayerOrException();
        return p.level().getEntitiesOfClass(soort, p.getBoundingBox().inflate(64), b -> !b.geplofd()).stream()
                .min(java.util.Comparator.comparingDouble(w -> w.distanceToSqr(p))).orElse(null);
    }

    private static int zeg(CommandContext<CommandSourceStack> c, String s) {
        c.getSource().sendSuccess(() -> Component.literal(s), false);
        return 1;
    }
}
