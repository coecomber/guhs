package nl.juiced.guhs.feature.vadsrijk.zone9.bazen;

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
import net.minecraft.world.entity.EntitySpawnReason;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import nl.juiced.guhs.feature.vadsrijk.kern.Vadsrijk;
import nl.juiced.guhs.feature.vadsrijk.kern.VadsrijkCommando;
import nl.juiced.guhs.feature.vadsrijk.kern.baas.Arenas;
import nl.juiced.guhs.feature.vadsrijk.npc.NpcApi;
import nl.juiced.guhs.feature.vadsrijk.zone9.Z9Ids;

/**
 * Dev command {@code /guhs vadsrijk z9bazen ...} (op level 2): {@code naar | reset | zet (a loose one here) | wakker | nies | dak | brei |
 * kluwen | dutje | zakdoek | fase | blij | meld | info}.
 */
public final class Z9BazenCommando {
    private Z9BazenCommando() {
    }

    private interface Doe {
        void doe(GroteBozeWolf w, ServerLevel sl, ServerPlayer p);
    }

    static void register(RegisterCommandsEvent event) {
        LiteralArgumentBuilder<CommandSourceStack> k = Commands.literal("z9bazen").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS));
        k.then(Commands.literal("naar").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            ServerLevel sl = Vadsrijk.level(c.getSource().getServer());
            if (sl == null) {
                return zeg(c, "Geen Vadsrijk.");
            }
            if (!Vadsrijk.in(p)) {
                VadsrijkCommando.naarBinnen(p, false);
            }
            BlockPos b = Z9BazenPlekken.WOLF.offset(0, 0, 18);
            sl.getChunk(b);
            BlockPos g = Z9BazenPlekken.opDeGrond(sl, b);
            p.teleportTo(sl, g.getX() + 0.5, g.getY() + 1, g.getZ() + 0.5, Set.of(), 180, 0, true);
            return zeg(c, "Bij de drie huizen.");
        }));
        k.then(Commands.literal("reset").executes(c -> {
            Arenas.reset(c.getSource().getServer(), Z9BazenRegistry.ARENA);
            return zeg(c, "De wolf zit er weer.");
        }));
        k.then(Commands.literal("zet").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            GroteBozeWolf w = Z9BazenRegistry.WOLF.get().create(p.level(), EntitySpawnReason.COMMAND);
            w.snapTo(p.getX(), p.getY(), p.getZ() + 6, 180, 0);
            w.stelIn(Z9BazenRegistry.LV_WOLF, null, false, Set.of());
            w.zetThuis(w.position());
            p.level().addFreshEntity(w);
            return zeg(c, "Een losse wolf zit hier.");
        }));
        doe(k, "wakker", (w, sl, p) -> w.maakWakker(p));
        doe(k, "nies", (w, sl, p) -> w.nies(sl, p));
        doe(k, "dak", (w, sl, p) -> {
            for (int i = 0; i < 3; i++) {
                w.legDak(sl, i, p.position().add(i * 1.6 - 1.6, 0, 1.5));
            }
        });
        doe(k, "stamp", (w, sl, p) -> w.stamp(sl));
        doe(k, "brei", (w, sl, p) -> w.brei(sl));
        doe(k, "kluwen", (w, sl, p) -> w.kluwen(sl, p));
        doe(k, "dutje", (w, sl, p) -> w.dutje(sl));
        doe(k, "zakdoek", (w, sl, p) -> w.zakdoek(sl));
        doe(k, "fase", (w, sl, p) -> {
            w.maakWakker(p);
            w.krijgSchade(w.maxVads() * 0.51, p);
        });
        doe(k, "blij", (w, sl, p) -> w.verslagen(p));
        k.then(Commands.literal("meld").executes(c -> {
            NpcApi.meld(c.getSource().getPlayerOrException(), Z9Ids.MELD, "wolf");
            return zeg(c, "Melding z9:wolf.");
        }));
        k.then(Commands.literal("info").executes(c -> {
            ServerLevel sl = Vadsrijk.level(c.getSource().getServer());
            var b = sl == null ? null : Arenas.baas(sl, Z9BazenRegistry.ARENA);
            return zeg(c, b == null ? "weg, terug over " + (sl == null ? 0 : Math.max(0, (Arenas.respawnOp(Z9BazenRegistry.ARENA) - sl.getGameTime()) / 20)) + " s"
                    : "fase " + b.fase() + ", " + (int) b.vads() + "/" + (int) b.maxVads() + " op " + b.blockPosition().toShortString());
        }));
        event.getDispatcher().register(VadsrijkCommando.wortel(k));
    }

    private static void doe(LiteralArgumentBuilder<CommandSourceStack> k, String naam, Doe d) {
        k.then(Commands.literal(naam).executes(c -> {
            GroteBozeWolf w = vind(c);
            if (w == null) {
                c.getSource().sendFailure(Component.literal("Geen wolf in de buurt."));
                return 0;
            }
            ServerPlayer p = c.getSource().getPlayerOrException();
            d.doe(w, p.level(), p);
            return zeg(c, naam + ": fase " + w.fase() + ", " + (int) (100 * w.vads() / w.maxVads()) + " %");
        }));
    }

    @Nullable
    private static GroteBozeWolf vind(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        ServerPlayer p = c.getSource().getPlayerOrException();
        return p.level().getEntitiesOfClass(GroteBozeWolf.class, p.getBoundingBox().inflate(48)).stream().min(java.util.Comparator.comparingDouble(w -> w.distanceToSqr(p))).orElse(null);
    }

    private static int zeg(CommandContext<CommandSourceStack> c, String s) {
        c.getSource().sendSuccess(() -> Component.literal(s), false);
        return 1;
    }
}
