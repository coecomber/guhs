package nl.juiced.guhs.feature.vadsrijk.zone8.bazen;

import java.util.List;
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
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;
import nl.juiced.guhs.feature.vadsrijk.kern.Vadsrijk;
import nl.juiced.guhs.feature.vadsrijk.kern.VadsrijkCommando;
import nl.juiced.guhs.feature.vadsrijk.kern.baas.Arenas;
import nl.juiced.guhs.feature.vadsrijk.npc.QuestMotor;

/**
 * Dev: {@code /guhs vadsrijk z8bazen naar <reus|draak> | reset <..> | wakker | fase <n> | smeer | blij <..> | zet <reus|draak> |
 * schaap aan|uit | info}. {@code zet} = a boss right here (without its arena), {@code blij} = cheer it up.
 */
public final class Z8BazenCommando {
    private static final List<String> NAMEN = List.of("reus", "draak");

    private Z8BazenCommando() {
    }

    static void register(RegisterCommandsEvent event) {
        LiteralArgumentBuilder<CommandSourceStack> k = Commands.literal("z8bazen").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS));
        k.then(Commands.literal("naar").then(naam().executes(c -> naar(c, arena(c).equals(Z8BazenRegistry.ARENA_REUS) ? Z8BazenPlekken.REUS.offset(0, 0, 12)
                : Z8BazenPlekken.DRAAK.offset(0, 0, 12)))));
        k.then(Commands.literal("reset").then(naam().executes(c -> {
            Arenas.reset(c.getSource().getServer(), arena(c));
            return zeg(c, "Opnieuw: " + arena(c));
        })));
        k.then(Commands.literal("zet").then(naam().executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            ServerLevel sl = (ServerLevel) p.level();
            Z8Baas b = Z8BazenRegistry.BAZEN.get(StringArgumentType.getString(c, "baas")).get().create(sl, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
            b.snapTo(p.getX(), p.getY(), p.getZ() + 6, 180, 0);
            b.stelIn(78, null, false, Set.of());
            b.zetThuis(b.position());
            sl.addFreshEntity(b);
            return zeg(c, "Een losse " + b.baasId() + " staat hier.");
        })));
        k.then(Commands.literal("wakker").executes(c -> {
            RoestigeReus r = vind(c, RoestigeReus.class);
            if (r == null) {
                return fout(c, "Geen Reus in de buurt.");
            }
            r.maakWakker(c.getSource().getPlayer());
            return zeg(c, "De Reus is wakker.");
        }));
        k.then(Commands.literal("smeer").executes(c -> {
            RoestigeReus r = vind(c, RoestigeReus.class);
            if (r == null) {
                return fout(c, "Geen Reus in de buurt.");
            }
            for (int i : r.punten()) {
                r.smeer((ServerLevel) r.level(), i);
            }
            return zeg(c, "Gewrichten van fase " + r.fase() + " gesmeerd.");
        }));
        k.then(Commands.literal("fase").executes(c -> {   // the next phase: HP to just above its threshold is the player's own hit
            Z8Baas b = vind(c, Z8Baas.class);
            if (b == null) {
                return fout(c, "Geen baas in de buurt.");
            }
            if (b instanceof RoestigeReus r) {
                for (int i : r.punten()) {
                    r.smeer((ServerLevel) r.level(), i);
                }
            }
            b.krijgSchade(b.maxVads() * 0.27, c.getSource().getPlayer());
            return zeg(c, b.baasId() + ": fase " + b.fase() + ", " + (int) (100 * b.vads() / b.maxVads()) + " %");
        }));
        k.then(Commands.literal("blij").executes(c -> {
            Z8Baas b = vind(c, Z8Baas.class);
            if (b == null) {
                return fout(c, "Geen baas in de buurt.");
            }
            b.verslagen(c.getSource().getPlayer());
            return zeg(c, b.baasId() + " is opgevrolijkt.");
        }));
        k.then(Commands.literal("meld").then(Commands.argument("wat", StringArgumentType.word()).suggests((c, s) -> SharedSuggestionProvider.suggest(NAMEN, s)).executes(c -> {
            nl.juiced.guhs.feature.vadsrijk.npc.NpcApi.meld(c.getSource().getPlayerOrException(), "z8", StringArgumentType.getString(c, "wat"));
            return zeg(c, "Melding z8:" + StringArgumentType.getString(c, "wat"));
        })));
        k.then(Commands.literal("schaap").then(Commands.literal("aan").executes(c -> schaap(c, true))).then(Commands.literal("uit").executes(c -> schaap(c, false))));
        k.then(Commands.literal("info").executes(c -> {
            ServerLevel sl = Vadsrijk.level(c.getSource().getServer());
            StringBuilder s = new StringBuilder();
            for (String a : List.of(Z8BazenRegistry.ARENA_REUS, Z8BazenRegistry.ARENA_DRAAK)) {
                var b = Arenas.baas(sl, a);
                s.append(a).append(": ").append(b == null ? "weg, terug over " + Math.max(0, (Arenas.respawnOp(a) - sl.getGameTime()) / 20) + " s"
                        : "fase " + b.fase() + ", " + (int) b.vads() + "/" + (int) b.maxVads() + " op " + b.blockPosition().toShortString()).append('\n');
            }
            return zeg(c, s + "vannacht logeert schaap " + NachtSchaap.vannacht(sl) + "; acties: "
                    + QuestMotor.ACTIES.keySet().stream().filter(x -> x.startsWith("z8_")).sorted().toList());
        }));
        event.getDispatcher().register(VadsrijkCommando.wortel(k));
    }

    private static com.mojang.brigadier.builder.RequiredArgumentBuilder<CommandSourceStack, String> naam() {
        return Commands.argument("baas", StringArgumentType.word()).suggests((c, s) -> SharedSuggestionProvider.suggest(NAMEN, s));
    }

    private static String arena(CommandContext<CommandSourceStack> c) {
        return "draak".equals(StringArgumentType.getString(c, "baas")) ? Z8BazenRegistry.ARENA_DRAAK : Z8BazenRegistry.ARENA_REUS;
    }

    private static int schaap(CommandContext<CommandSourceStack> c, boolean aan) throws CommandSyntaxException {
        ServerPlayer p = c.getSource().getPlayerOrException();
        Spelers.data(p).extra(NachtSchaap.DATA).putBoolean(NachtSchaap.VLAG, aan);
        return zeg(c, aan ? "Gloei kent je: 's nachts logeert er een schaap in kamer drie." : "Geen logeerschaap meer voor jou.");
    }

    /** The nearest boss of this class within 64 blocks. */
    @javax.annotation.Nullable
    public static <T extends Z8Baas> T vind(CommandContext<CommandSourceStack> c, Class<T> soort) throws CommandSyntaxException {
        ServerPlayer p = c.getSource().getPlayerOrException();
        T best = null;
        for (T b : p.level().getEntitiesOfClass(soort, p.getBoundingBox().inflate(64), x -> !x.geplofd())) {
            if (best == null || b.distanceTo(p) < best.distanceTo(p)) {
                best = b;
            }
        }
        return best;
    }

    public static int naar(CommandContext<CommandSourceStack> c, BlockPos b) throws CommandSyntaxException {
        ServerPlayer p = c.getSource().getPlayerOrException();
        ServerLevel sl = Vadsrijk.level(c.getSource().getServer());
        sl.getChunk(b);
        BlockPos g = b.getY() > 62 ? Z8BazenPlekken.opDeGrond(sl, b) : b;
        p.teleportTo(sl, g.getX() + 0.5, g.getY() + 0.05, g.getZ() + 0.5, Set.of(), 180, 0, true);
        return zeg(c, "Naar " + g.toShortString());
    }

    public static int zeg(CommandContext<CommandSourceStack> c, String s) {
        c.getSource().sendSuccess(() -> Component.literal(s), false);
        return 1;
    }

    public static int fout(CommandContext<CommandSourceStack> c, String s) {
        c.getSource().sendFailure(Component.literal(s));
        return 0;
    }

    static Map<String, BlockPos> plekken() {
        return Map.of("reus", Z8BazenPlekken.REUS, "draak", Z8BazenPlekken.DRAAK);
    }
}
