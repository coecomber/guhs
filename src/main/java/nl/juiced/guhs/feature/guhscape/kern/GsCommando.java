package nl.juiced.guhs.feature.guhscape.kern;

import java.util.Comparator;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import nl.juiced.guhs.feature.guhscape.actie.GsActies;
import nl.juiced.guhs.feature.guhscape.mob.GsKip;
import nl.juiced.guhs.feature.guhscape.wereld.GsBoom;
import nl.juiced.guhs.feature.guhscape.wereld.GsWereldData;

/**
 * {@code /guhs guhscape uit} (everyone; {@code in} is for operators, players use the retro guh-pc) and, for operators: {@code reset [speler]} (the test area anew; with "speler" also your
 * skills, inventory and HP), {@code info}, and test helpers that plan the same actions a click would: {@code loop <x> <z>},
 * {@code hak} (nearest standing tree), {@code aanval} (nearest chicken), {@code pak} (nearest item), {@code rennen aan|uit}.
 */
public final class GsCommando {
    private GsCommando() {
    }

    public static void register(RegisterCommandsEvent event) {
        LiteralArgumentBuilder<CommandSourceStack> gs = Commands.literal("guhscape");
        gs.then(Commands.literal("in").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS)).executes(c -> GsKern.inloggen(c.getSource().getPlayerOrException()) ? 1 : 0));
        gs.then(Commands.literal("uit").executes(c -> GsKern.uitloggen(c.getSource().getPlayerOrException()) ? 1 : 0));
        gs.then(Commands.literal("reset").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                .executes(c -> {
                    GsKern.reset(c.getSource().getPlayerOrException(), false);
                    return zeg(c.getSource(), "Guhscape: testgebied opnieuw gebouwd.");
                })
                .then(Commands.literal("speler").executes(c -> {
                    GsKern.reset(c.getSource().getPlayerOrException(), true);
                    return zeg(c.getSource(), "Guhscape: testgebied opnieuw gebouwd, je skills/inventaris/levenspunten gewist.");
                })));
        gs.then(Commands.literal("tp").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                .then(Commands.literal("testgebied").executes(c -> {
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    ServerLevel level = GsKern.level(c.getSource().getServer());
                    if (level == null) {
                        return 0;
                    }
                    nl.juiced.guhs.feature.guhscape.wereld.GsTestgebied.zorg(level);
                    return GsKern.zetOp(p, nl.juiced.guhs.feature.guhscape.wereld.GsTestgebied.SPAWN) ? 1 : 0;
                }))
                .then(Commands.literal("knabbelstede").executes(c -> {
                    ServerLevel level = GsKern.level(c.getSource().getServer());
                    return level != null && GsKern.zetOp(c.getSource().getPlayerOrException(), nl.juiced.guhs.feature.guhscape.stad.GsStad.respawn(level)) ? 1 : 0;
                })));
        gs.then(Commands.literal("info").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS)).executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            GsLoper l = GsTick.loper(p);
            GsSpelerData d = GsSpelerData.van(p);
            return zeg(c.getSource(), "tick " + GsTick.nu() + ", tile " + l.tile.toShortString() + ", rij " + GsTick.rij(p) + ", rennen " + d.rennen
                    + ", binnen " + d.binnen + ", opgeborgen " + d.opgeborgen.size() + ", gevonden " + d.gevonden.size());
        }));
        gs.then(Commands.literal("loop").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS)).then(Commands.argument("x", IntegerArgumentType.integer())
                .then(Commands.argument("z", IntegerArgumentType.integer()).executes(c -> {
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    BlockPos t = new BlockPos(IntegerArgumentType.getInteger(c, "x"), GsTick.loper(p).tile.getY(), IntegerArgumentType.getInteger(c, "z"));
                    BlockPos g = GsPad.grond(p.level(), t.getX(), t.getY(), t.getZ());
                    GsTick.vervang(p, new GsActies.Loop(g != null ? g : t));
                    return 1;
                }))));
        gs.then(Commands.literal("hak").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS)).executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            if (!(p.level() instanceof ServerLevel sl)) {
                return 0;
            }
            GsBoom b = GsWereldData.van(sl).bomen.stream().filter(GsBoom::staat).filter(x -> x.soort == GsBoom.Soort.BOOM)
                    .min(Comparator.comparingDouble(x -> x.stam.distSqr(p.blockPosition()))).orElse(null);
            if (b == null) {
                return zeg(c.getSource(), "geen staande boom");
            }
            GsTick.vervang(p, new GsActies.Hak(b));
            return 1;
        }));
        gs.then(Commands.literal("aanval").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS)).executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            GsKip k = p.level().getEntitiesOfClass(GsKip.class, new AABB(p.blockPosition()).inflate(40), GsKip::levend).stream()
                    .min(Comparator.comparingDouble(x -> x.distanceToSqr(p))).orElse(null);
            if (k == null) {
                return zeg(c.getSource(), "geen kip");
            }
            GsTick.vervang(p, new GsActies.Vecht(k));
            return 1;
        }));
        gs.then(Commands.literal("pak").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS)).executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            ItemEntity it = p.level().getEntitiesOfClass(ItemEntity.class, new AABB(p.blockPosition()).inflate(40), e -> !e.isRemoved()).stream()
                    .min(Comparator.comparingDouble(x -> x.distanceToSqr(p))).orElse(null);
            if (it == null) {
                return zeg(c.getSource(), "niets om te pakken");
            }
            GsTick.vervang(p, new GsActies.Pak(it));
            return 1;
        }));
        gs.then(Commands.literal("rennen").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                .then(Commands.literal("aan").executes(c -> {
                    GsKern.zetRennen(c.getSource().getPlayerOrException(), true);
                    return 1;
                }))
                .then(Commands.literal("uit").executes(c -> {
                    GsKern.zetRennen(c.getSource().getPlayerOrException(), false);
                    return 1;
                })));
        gs.then(GsPadZien.commando());   // (loop fix: pad zien / pad meet)
        event.getDispatcher().register(Commands.literal("guhs").then(gs));
    }

    private static int zeg(CommandSourceStack s, String t) {
        s.sendSuccess(() -> Component.literal(t), false);
        return 1;
    }
}
