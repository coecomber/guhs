package nl.juiced.guhs.feature.vadsrijk.zone8.spelen;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Stream;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import nl.juiced.guhs.feature.vadsrijk.kern.Vadsrijk;
import nl.juiced.guhs.feature.vadsrijk.kern.VadsrijkCommando;
import nl.juiced.guhs.feature.vadsrijk.zone8.Z8Ids;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.beker.Kraam;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.beker.Vierkamp;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.Lintjes;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.Potje;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.SpelPlekken;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.SpelSoort;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.Stopreden;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.Z8SpelData;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.Z8SpelKern;

/**
 * {@code /guhs vadsrijk z8spel <spel> start | win | ster <n>} and {@code z8spel stand | stop | reset | snel | lintjes <n> | kraam | tour}
 * (tour: next spot every time).
 */
final class Z8SpelCommando {
    private static final List<String> TOUR = List.of("z8_taart_midden", "z8_schietbaan", "z8_valkplatform", "z8_lijst", "z8_zeepkist_start", "z8_pension",
            "z8_scorebord", "z8_lintjeskraam");
    private static final Map<UUID, Integer> TOURTJE = new ConcurrentHashMap<>();

    private Z8SpelCommando() {
    }

    static void init() {
        NeoForge.EVENT_BUS.addListener(Z8SpelCommando::commandos);
    }

    private static void commandos(RegisterCommandsEvent event) {
        LiteralArgumentBuilder<CommandSourceStack> z = Commands.literal("z8spel").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS));
        z.then(Commands.literal("stand").executes(Z8SpelCommando::stand));
        z.then(Commands.literal("stop").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            Vierkamp.stop(p);
            Z8SpelKern.stop(p, Stopreden.ZELF);
            return zeg(c, "gestopt");
        }));
        z.then(Commands.literal("reset").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            CompoundTag t = Lintjes.tag(p);
            for (String k : List.copyOf(t.keySet())) {
                t.remove(k);
            }
            Z8SpelData.get(c.getSource().getServer()).wis();
            return zeg(c, "lintjes, sterren, borden en beker gewist");
        }));
        z.then(Commands.literal("snel").executes(c -> {
            Z8SpelKern.snel = !Z8SpelKern.snel;
            return zeg(c, "niet wachten op anderen: " + Z8SpelKern.snel);
        }));
        z.then(Commands.literal("lintjes").then(Commands.argument("n", IntegerArgumentType.integer(0, 9999)).executes(c -> {
            Lintjes.geef(c.getSource().getPlayerOrException(), IntegerArgumentType.getInteger(c, "n"));
            return zeg(c, "lintjes: " + Lintjes.aantal(c.getSource().getPlayerOrException()));
        })));
        z.then(Commands.literal("kraam").executes(c -> {
            Kraam.open(c.getSource().getPlayerOrException(), 0);
            return 1;
        }));
        z.then(Commands.literal("tour").executes(Z8SpelCommando::tour));
        z.then(Commands.argument("spel", StringArgumentType.word())
                .suggests((c, b) -> SharedSuggestionProvider.suggest(Stream.concat(Z8SpelKern.soorten().stream().map(SpelSoort::id), Stream.of("vierkamp")), b))
                .then(Commands.literal("start").executes(c -> {
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    String s = StringArgumentType.getString(c, "spel");
                    return (s.equals("vierkamp") ? Vierkamp.begin(p) : Z8SpelKern.start(p, s, true)) ? 1 : 0;
                }))
                .then(Commands.literal("win").executes(c -> win(c, 3)))
                .then(Commands.literal("ster").then(Commands.argument("n", IntegerArgumentType.integer(0, 3))
                        .executes(c -> win(c, IntegerArgumentType.getInteger(c, "n"))))));
        event.getDispatcher().register(VadsrijkCommando.wortel(z));
    }

    private static int zeg(CommandContext<CommandSourceStack> c, String s) {
        c.getSource().sendSuccess(() -> Component.literal("z8spel: " + s), false);
        return 1;
    }

    /** Ends your running match with this many stars (starts one first when there is none). */
    private static int win(CommandContext<CommandSourceStack> c, int sterren) throws CommandSyntaxException {
        ServerPlayer p = c.getSource().getPlayerOrException();
        String id = StringArgumentType.getString(c, "spel");
        SpelSoort s = Z8SpelKern.soort(id);
        if (s == null || !Z8Ids.SPELEN.contains(id)) {
            return 0;
        }
        Potje w = Z8SpelKern.potje(p);
        if (w == null) {
            if (!Z8SpelKern.start(p, id, true)) {
                return 0;
            }
            w = Z8SpelKern.potje(p);
        }
        if (w == null) {
            return 0;
        }
        w.meteen();
        w.winVoorTest(sterren == 0 ? (s.lagerIsBeter() ? s.grenzen()[0] + 1 : Math.max(0, s.grenzen()[0] - 1)) : s.grenzen()[sterren - 1]);
        return 1;
    }

    private static int stand(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        ServerPlayer p = c.getSource().getPlayerOrException();
        Z8SpelData d = Z8SpelData.get(c.getSource().getServer());
        StringBuilder b = new StringBuilder("week " + d.week() + ", beker " + java.util.Arrays.toString(d.stand()) + ", excuus '" + d.excuus() + "', lintjes "
                + Lintjes.aantal(p));
        for (SpelSoort s : Z8SpelKern.soorten()) {
            b.append("\n ").append(s.id()).append(": ster ").append(Lintjes.ster(p, s.id())).append(", beste ").append(d.beste(p.getUUID(), s.id()))
                    .append(", vandaag ").append(Lintjes.potjesVandaag(p, s.id()));
        }
        b.append("\n lopend: ").append(Z8SpelKern.lopend().size());
        return zeg(c, b.toString());
    }

    private static int tour(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        ServerPlayer p = c.getSource().getPlayerOrException();
        int i = TOURTJE.merge(p.getUUID(), 1, Integer::sum) - 1;
        String id = TOUR.get(Math.floorMod(i, TOUR.size()));
        Vec3 v = SpelPlekken.vind(id);
        ServerLevel sl = Vadsrijk.level(c.getSource().getServer());
        if (v == null || sl == null) {
            return 0;
        }
        p.teleportTo(sl, v.x, v.y, v.z, java.util.Set.of(), p.getYRot(), p.getXRot(), true);
        return zeg(c, "tour " + (Math.floorMod(i, TOUR.size()) + 1) + "/" + TOUR.size() + ": " + id);
    }
}
