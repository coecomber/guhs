package nl.juiced.guhs.feature.vadsrijk.zone11;

import java.util.List;

import javax.annotation.Nullable;

import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;
import nl.juiced.guhs.feature.vadsrijk.kern.Gebieden;
import nl.juiced.guhs.feature.vadsrijk.kern.Vadsrijk;
import nl.juiced.guhs.feature.vadsrijk.kern.VadsrijkCommando;
import nl.juiced.guhs.feature.vadsrijk.zone11.wereld.Z11WereldPlekken;

/**
 * z11-contract: what the contract itself switches on (called from {@code wereld.WereldRegistry}, right after zone 10, so zone 11's areas
 * stand in FRONT of zone 10's in kern Gebieden where they overlap: De Kaarskelder, the square outside De Grenspoort): the areas of
 * {@link Z11WereldPlekken#GEBIEDEN} into kern {@link Gebieden} (their shapes into {@link Gebieden#VORMEN}), the per-player state
 * {@link Z11Stand}, the barriers {@link Z11Barrieres}, and the dev commands {@code /guhs vadsrijk zone11 plek <id>}, {@code gebied},
 * {@code vlag <vlag> <aan>}, {@code briefje <n> <aan>}, {@code schakelaar <id> <aan>}. FROZEN: only the integrator changes this file.
 */
public final class Z11Contract {
    private Z11Contract() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener((ServerAboutToStartEvent e) -> gebieden());
        NeoForge.EVENT_BUS.addListener(Z11Contract::commandos);
        Z11Stand.register();
        Z11Barrieres.registreer();
    }

    /** The areas into kern Gebieden (also for gametests that need them before a server start). */
    public static void gebieden() {
        List<Z11WereldPlekken.Gebied> g = Z11WereldPlekken.GEBIEDEN;
        for (int i = g.size() - 1; i >= 0; i--) {
            Gebieden.voegVooraan(g.get(i).kern());
            Gebieden.VORMEN.put(g.get(i).id(), g.get(i).kernVorm());
        }
    }

    private static LiteralArgumentBuilder<CommandSourceStack> dev(String naam) {
        return Commands.literal(naam).requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS));
    }

    static int naar(CommandSourceStack src, @Nullable BlockPos b) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer p = src.getPlayerOrException();
        ServerLevel sl = Vadsrijk.level(p.level().getServer());
        if (b == null || sl == null) {
            src.sendFailure(Component.translatable("vadsrijk.zone11.plek.onbekend"));
            return 0;
        }
        if (!Vadsrijk.in(p)) {
            VadsrijkCommando.naarBinnen(p, false);
        }
        p.teleport(new TeleportTransition(sl, Vec3.atBottomCenterOf(b), Vec3.ZERO, p.getYRot(), 0f, TeleportTransition.DO_NOTHING));
        return 1;
    }

    private static void commandos(RegisterCommandsEvent event) {
        LiteralArgumentBuilder<CommandSourceStack> w = Commands.literal("zone11");
        w.then(dev("plek").then(Commands.argument("id", StringArgumentType.string()).suggests((c, b) -> {
            Z11WereldPlekken.ALLE.keySet().stream().sorted().forEach(b::suggest);
            return b.buildFuture();
        }).executes(c -> naar(c.getSource(), Z11WereldPlekken.plek(StringArgumentType.getString(c, "id"))))));
        w.then(dev("gebied").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            Z11WereldPlekken.Gebied k = Z11WereldPlekken.gebied(p.getX(), p.getY(), p.getZ());
            Gebieden.Gebied g = Gebieden.op(p.getX(), p.getY(), p.getZ());
            Z11Deuren.Deur d = Z11Deuren.dichtVoor(p, p.getX(), p.getY(), p.getZ());
            c.getSource().sendSuccess(() -> Component.literal("gebied " + (k == null ? "-" : k.id() + " (biome vadsrijk_" + k.biome() + ", lv "
                    + k.kern().minLevel() + "-" + k.kern().maxLevel() + ", " + k.soort().name().toLowerCase(java.util.Locale.ROOT) + ", ring " + k.ring() + ")")
                    + ", ring (straal) " + Z11WereldPlekken.ring(p.getX(), p.getZ()) + " (" + Math.round(Z11WereldPlekken.straal(p.getX(), p.getZ())) + ")"
                    + ", kern-gebied " + (g == null ? "-" : g.id()) + ", dicht " + (d == null ? "-" : d.id())), false);
            return 1;
        }));
        w.then(dev("vlag").then(Commands.argument("vlag", StringArgumentType.word()).suggests((c, b) -> {
            Z11Stand.VLAGGEN.forEach(b::suggest);
            return b.buildFuture();
        }).then(Commands.argument("aan", BoolArgumentType.bool()).executes(c -> {
            String v = StringArgumentType.getString(c, "vlag");
            if (!Z11Stand.VLAGGEN.contains(v)) {
                c.getSource().sendFailure(Component.literal("? " + v));
                return 0;
            }
            Z11Stand.zet(c.getSource().getPlayerOrException(), v, BoolArgumentType.getBool(c, "aan"));
            return 1;
        }))));
        w.then(dev("briefje").then(Commands.argument("n", com.mojang.brigadier.arguments.IntegerArgumentType.integer(1, Z11Ids.BRIEFJES))
                .then(Commands.argument("aan", BoolArgumentType.bool()).executes(c -> {
                    Z11Stand.zetBriefje(c.getSource().getPlayerOrException(), com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(c, "n"),
                            BoolArgumentType.getBool(c, "aan"));
                    return 1;
                }))));
        w.then(dev("schakelaar").then(Commands.argument("id", StringArgumentType.word()).suggests((c, b) -> {
            Z11Stand.SCHAKELAARS.forEach(b::suggest);
            return b.buildFuture();
        }).then(Commands.argument("aan", BoolArgumentType.bool()).executes(c -> {
            String v = StringArgumentType.getString(c, "id");
            if (!Z11Stand.SCHAKELAARS.contains(v)) {
                c.getSource().sendFailure(Component.literal("? " + v));
                return 0;
            }
            Z11Stand.zetSchakelaar(c.getSource().getPlayerOrException(), v, BoolArgumentType.getBool(c, "aan"));
            return 1;
        }))));
        event.getDispatcher().register(VadsrijkCommando.wortel(w));
    }
}
