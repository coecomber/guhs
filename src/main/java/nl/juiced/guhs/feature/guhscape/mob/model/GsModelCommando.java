package nl.juiced.guhs.feature.guhscape.mob.model;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import nl.juiced.guhs.feature.guhscape.bericht.GsBericht;
import nl.juiced.guhs.feature.guhscape.kern.GsKern;
import nl.juiced.guhs.feature.guhscape.kern.GsTick;

/**
 * {@code /guhs guhscape monster ...} (operators):
 * <ul>
 *   <li>{@code <id> [variant]}: one monster next to you (a spawn id like {@code reuzenspin} / {@code koe_kalf}, or a model plus a
 *   variant key: {@code spin rode_spin}, {@code mika_schurk heks}). It lives there (wanders, hunts if aggressive).</li>
 *   <li>{@code dierentuin [rij]}: to the zoo, far away: one of every model and variant in rows, with name tags ({@link GsDierentuin});
 *   {@code dierentuin opnieuw} rebuilds it, {@code dierentuin weg} sweeps it empty.</li>
 *   <li>{@code lijst}: every spawn id in the chat.</li>
 * </ul>
 */
final class GsModelCommando {
    private GsModelCommando() {
    }

    static void register(RegisterCommandsEvent event) {
        LiteralArgumentBuilder<CommandSourceStack> m = Commands.literal("monster").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS));
        m.then(Commands.literal("lijst").executes(c -> {
            c.getSource().sendSuccess(() -> Component.literal(String.join(" ", GsModelData.spawnIds())), false);
            return GsModelData.spawnIds().size();
        }));
        m.then(Commands.literal("dierentuin").executes(c -> GsDierentuin.naar(c.getSource().getPlayerOrException(), 0, false))
                .then(Commands.literal("opnieuw").executes(c -> GsDierentuin.naar(c.getSource().getPlayerOrException(), 0, true)))
                .then(Commands.literal("weg").executes(c -> GsDierentuin.weg(c.getSource().getPlayerOrException())))
                .then(Commands.argument("rij", IntegerArgumentType.integer(1, 99))
                        .executes(c -> GsDierentuin.naar(c.getSource().getPlayerOrException(), IntegerArgumentType.getInteger(c, "rij"), false))));
        m.then(Commands.argument("id", StringArgumentType.word()).suggests((c, b) -> voorstel(b, ids()))
                .executes(c -> zet(c, null))
                .then(Commands.argument("variant", StringArgumentType.word()).suggests(GsModelCommando::varianten)
                        .executes(c -> zet(c, StringArgumentType.getString(c, "variant")))));
        event.getDispatcher().register(Commands.literal("guhs").then(Commands.literal("guhscape").then(m)));
    }

    private static List<String> ids() {
        List<String> l = new ArrayList<>(GsModelData.spawnIds());
        for (String model : GsModelData.modellen().keySet()) {
            if (!l.contains(model)) {
                l.add(model);
            }
        }
        return l;
    }

    private static CompletableFuture<Suggestions> varianten(CommandContext<CommandSourceStack> c, SuggestionsBuilder b) {
        GsModelData.Variant v = GsModelData.spawn(StringArgumentType.getString(c, "id"));
        GsModelData.Model m = v != null ? v.model : GsModelData.model(StringArgumentType.getString(c, "id"));
        List<String> l = new ArrayList<>();
        if (m != null) {
            l.add("basis");
            l.addAll(m.varianten().keySet());
        }
        return voorstel(b, l);
    }

    /** {@code <id>} alone: a spawn id or a model; with a variant: that model's variant. */
    static GsModelData.Variant kies(String id, String variant) {
        GsModelData.Variant v = GsModelData.spawn(id);
        GsModelData.Model m = v != null ? v.model : GsModelData.model(id);
        if (variant == null) {
            return v != null ? v : m != null ? m.standaard() : null;
        }
        return m == null ? null : m.variant(variant);
    }

    private static int zet(CommandContext<CommandSourceStack> c, String variant) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer p = c.getSource().getPlayerOrException();
        String id = StringArgumentType.getString(c, "id");
        GsModelData.Variant v = kies(id, variant);
        if (v == null) {
            GsModelData.Model m = GsModelData.model(id);
            if (m != null || GsModelData.spawn(id) != null) {
                GsModelData.Model mm = m != null ? m : GsModelData.spawn(id).model;
                GsBericht.stuur(p, Component.translatable("gui.guhs.guhscape.monster.geen_variant", mm.id, String.join(", ", mm.varianten().keySet())));
            } else {
                GsBericht.stuur(p, Component.translatable("gui.guhs.guhscape.monster.onbekend", id));
            }
            return 0;
        }
        if (!GsKern.isInGuhscape(p)) {
            GsBericht.stuur(p, "gui.guhs.guhscape.monster.niet_in");
            return 0;
        }
        BlockPos hier = GsTick.loper(p).tile;
        BlockPos daar = hier.east(1 + Math.max(1, v.model.grootte));
        GsModelMonster mon = GsModelMonsters.maak(v, (ServerLevel) p.level(), daar, false);
        if (mon == null) {
            return 0;
        }
        GsBericht.stuur(p, Component.translatable("gui.guhs.guhscape.monster.gezet", Component.translatable(v.soort.stats().naamSleutel())));
        return 1;
    }

    private static CompletableFuture<Suggestions> voorstel(SuggestionsBuilder b, List<String> l) {
        for (String s : l) {
            if (s.startsWith(b.getRemainingLowerCase())) {
                b.suggest(s);
            }
        }
        return b.buildFuture();
    }
}
