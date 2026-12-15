package nl.juiced.guhs.feature.guhguhgo;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;

import javax.annotation.Nullable;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;

import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import com.mojang.brigadier.exceptions.CommandSyntaxException;

/**
 * 1.13.1 GuhGuh GO: {@code /guhs go koppel | status | ontkoppel}, for every player (no permission needed). The call to the
 * API runs off the server thread; the answer comes back as a chat line when it is there. A short cooldown per player keeps
 * button mashing from queueing calls.
 */
public final class GoCommando {
    private static final long WACHT_MS = 3000;
    private static final Map<UUID, Long> LAATST = new ConcurrentHashMap<>();

    private GoCommando() {
    }

    static void register(CommandDispatcher<CommandSourceStack> d) {
        d.register(Commands.literal("guhs").then(Commands.literal("go")
                .executes(c -> hulp(c.getSource()))
                .then(Commands.literal("koppel").executes(GoCommando::koppel))
                .then(Commands.literal("status").executes(GoCommando::status))
                .then(Commands.literal("ontkoppel").executes(GoCommando::ontkoppel))));
    }

    private static int hulp(CommandSourceStack src) {
        src.sendSystemMessage(Component.translatable("gui.guhs.guhguhgo.hulp").withStyle(ChatFormatting.LIGHT_PURPLE));
        return 1;
    }

    private static int koppel(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        ServerPlayer p = c.getSource().getPlayerOrException();
        JsonObject body = new JsonObject();
        body.addProperty("uuid", p.getUUID().toString());
        body.addProperty("naam", p.getGameProfile().name());
        return vraag(p, "POST", "/api/mc/koppelcode", body.toString(), json -> {
            String code = json.has("weergave") ? json.get("weergave").getAsString() : json.get("code").getAsString();
            int minuten = json.has("geldigS") ? Math.max(1, json.get("geldigS").getAsInt() / 60) : 10;
            MutableComponent codeTekst = Component.literal(code).withStyle(s -> s.withColor(ChatFormatting.AQUA).withBold(true)
                    .withClickEvent(new ClickEvent.CopyToClipboard(code))
                    .withHoverEvent(new HoverEvent.ShowText(Component.translatable("gui.guhs.guhguhgo.koppel.kopieer"))));
            MutableComponent uit = Component.translatable("gui.guhs.guhguhgo.koppel.code", codeTekst, minuten).withStyle(ChatFormatting.LIGHT_PURPLE);
            if (json.has("gekoppeld") && json.get("gekoppeld").getAsBoolean()) {
                uit.append("\n").append(Component.translatable("gui.guhs.guhguhgo.koppel.al", tekst(json, "goNaam")).withStyle(ChatFormatting.GRAY));
            }
            return uit;
        });
    }

    private static int status(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        ServerPlayer p = c.getSource().getPlayerOrException();
        return vraag(p, "GET", "/api/mc/speler?uuid=" + p.getUUID(), null, json -> {
            if (!json.has("gekoppeld") || !json.get("gekoppeld").getAsBoolean()) {
                return Component.translatable("gui.guhs.guhguhgo.status.nee").withStyle(ChatFormatting.LIGHT_PURPLE);
            }
            return Component.translatable("gui.guhs.guhguhgo.status.ja", Component.literal(tekst(json, "goNaam")).withStyle(ChatFormatting.AQUA),
                    getal(json, "geleverd"), getal(json, "open")).withStyle(ChatFormatting.LIGHT_PURPLE);
        });
    }

    private static int ontkoppel(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        ServerPlayer p = c.getSource().getPlayerOrException();
        JsonObject body = new JsonObject();
        body.addProperty("uuid", p.getUUID().toString());
        return vraag(p, "POST", "/api/mc/ontkoppel", body.toString(), json ->
                Component.translatable(json.has("ontkoppeld") && json.get("ontkoppeld").getAsBoolean() ? "gui.guhs.guhguhgo.ontkoppel.ja"
                        : "gui.guhs.guhguhgo.ontkoppel.nee").withStyle(ChatFormatting.LIGHT_PURPLE));
    }

    /** Asks the API off the server thread; the answer (or a friendly "not reachable") goes to the player when it is there. */
    private static int vraag(ServerPlayer p, String methode, String pad, @Nullable String body, Function<JsonObject, Component> antwoord) {
        String sleutel = GoConfig.sleutel();
        if (sleutel == null) {
            p.sendSystemMessage(Component.translatable("gui.guhs.guhguhgo.uit").withStyle(ChatFormatting.GRAY));
            return 0;
        }
        long nu = System.currentTimeMillis();
        Long vorige = LAATST.get(p.getUUID());
        if (vorige != null && nu - vorige < WACHT_MS) {
            p.sendSystemMessage(Component.translatable("gui.guhs.guhguhgo.wacht").withStyle(ChatFormatting.GRAY));
            return 0;
        }
        LAATST.put(p.getUUID(), nu);
        MinecraftServer server = p.level().getServer();
        UUID uuid = p.getUUID();
        CompletableFuture<GoKoppeling.Antwoord> f;
        try {
            f = GoKoppeling.vervoer.vraag(methode, pad, body, sleutel);
        } catch (RuntimeException e) {
            GoKoppeling.meldFout(e.toString());
            p.sendSystemMessage(Component.translatable("gui.guhs.guhguhgo.onbereikbaar").withStyle(ChatFormatting.GRAY));
            return 0;
        }
        f.whenComplete((antw, fout) -> {
            Component bericht;
            if (fout != null || antw == null || !antw.ok()) {
                GoKoppeling.meldFout(fout != null ? GoKoppeling.oorzaak(fout) : antw == null ? "geen antwoord" : "HTTP " + antw.status() + " op " + pad);
                bericht = Component.translatable(antw != null && antw.status() == 429 ? "gui.guhs.guhguhgo.wacht" : "gui.guhs.guhguhgo.onbereikbaar")
                        .withStyle(ChatFormatting.GRAY);
            } else {
                try {
                    bericht = antwoord.apply(JsonParser.parseString(antw.body()).getAsJsonObject());
                } catch (RuntimeException e) {
                    GoKoppeling.meldFout("onverwacht antwoord op " + pad);
                    bericht = Component.translatable("gui.guhs.guhguhgo.onbereikbaar").withStyle(ChatFormatting.GRAY);
                }
            }
            Component b = bericht;
            server.execute(() -> {
                ServerPlayer nog = server.getPlayerList().getPlayer(uuid);
                if (nog != null) {
                    nog.sendSystemMessage(b);
                }
            });
        });
        return 1;
    }

    private static String tekst(JsonObject json, String k) {
        return json.has(k) && json.get(k).isJsonPrimitive() ? json.get(k).getAsString() : "?";
    }

    private static int getal(JsonObject json, String k) {
        return json.has(k) && json.get(k).isJsonPrimitive() ? json.get(k).getAsInt() : 0;
    }

    /** Gametests: forget the cooldowns. */
    static void vergeet() {
        LAATST.clear();
    }
}
