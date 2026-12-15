package nl.juiced.guhs.feature.guhscape.riool;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import nl.juiced.guhs.feature.guhscape.inv.GsInventaris;
import nl.juiced.guhs.feature.guhscape.kern.GsKern;
import nl.juiced.guhs.feature.guhscape.kern.GsTick;

/**
 * {@code /guhs guhscape riool ...} (creative players and operators):
 * <ul>
 *   <li>(nothing): to the entrance of Het Riool onder Tikkerdam; {@code uit}: back where you came from</li>
 *   <li>{@code kamer}: to the gate of the throne room; {@code herbouw}: build it again</li>
 *   <li>{@code hp <procent>}: set the king's Levenspunten (to try the phases); {@code pauze}: no attacks (screenshots);
 *   {@code info}; {@code aanval} (next to him and attack); {@code kroontje}: the crown in your inventory (to look at it)</li>
 * </ul>
 */
public final class RioolCommando {
    private RioolCommando() {
    }

    private static boolean mag(CommandSourceStack s) {
        return Commands.hasPermission(Commands.LEVEL_GAMEMASTERS).test(s) || (s.getEntity() instanceof ServerPlayer p && p.isCreative());
    }

    private static int zeg(CommandSourceStack s, String t) {
        s.sendSuccess(() -> Component.literal(t), false);
        return 1;
    }

    public static void register(RegisterCommandsEvent event) {
        LiteralArgumentBuilder<CommandSourceStack> r = Commands.literal("riool").requires(RioolCommando::mag);
        r.executes(c -> Riool.in(c.getSource().getPlayerOrException()) ? 1 : 0);
        r.then(Commands.literal("uit").executes(c -> Riool.uit(c.getSource().getPlayerOrException()) ? 1 : 0));
        r.then(Commands.literal("kamer").executes(c -> Riool.naarKamer(c.getSource().getPlayerOrException()) ? 1 : 0));
        r.then(Commands.literal("herbouw").executes(c -> {
            ServerLevel level = GsKern.level(c.getSource().getServer());
            if (level == null) {
                return 0;
            }
            RioolBouw.bouw(level, Riool.OORSPRONG);
            RioolData d = RioolData.van(level);
            d.gebouwd = RioolBouw.VERSIE;
            d.setDirty();
            if (Riool.ECHT.koning != null) {
                Riool.ECHT.koning.reset(level);
            }
            return zeg(c.getSource(), "Riool opnieuw gebouwd.");
        }));
        r.then(Commands.literal("hp").then(Commands.argument("procent", IntegerArgumentType.integer(1, 100)).executes(c -> {
            Rattenkoning k = Riool.ECHT.koning;
            if (k == null) {
                return zeg(c.getSource(), "Geen Rattenkoning (ga eerst het riool in).");
            }
            k.hp = Math.max(1, k.max * IntegerArgumentType.getInteger(c, "procent") / 100);
            return zeg(c.getSource(), "Rattenkoning: " + k.hp + "/" + k.max);
        })));
        r.then(Commands.literal("pauze").executes(c -> {
            Rattenkoning k = Riool.ECHT.koning;
            if (k == null) {
                return 0;
            }
            k.pauze = !k.pauze;
            return zeg(c.getSource(), "Rattenkoning: " + (k.pauze ? "pauze" : "verder"));
        }));
        r.then(Commands.literal("info").executes(c -> {
            Rattenkoning k = Riool.ECHT.koning;
            if (k == null) {
                ServerLevel level = GsKern.level(c.getSource().getServer());
                int n = level == null ? 0 : level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,
                        new net.minecraft.world.phys.AABB(Riool.ECHT.kamer.midden()).inflate(9, 3, 9)).size();
                return zeg(c.getSource(), "Geen Rattenkoning; spullen in de kamer: " + n);
            }
            return zeg(c.getSource(), "Rattenkoning: " + k.hp + "/" + k.max + ", fase " + k.fase + ", " + k.doen + ", tick " + GsTick.nu() + ", volgende "
                    + k.volgende + " " + k.lied.volgende() + ", zwerm " + k.zwerm.size() + ", stenen " + k.stenen.size() + ", op " + k.tile.toShortString()
                    + ", spullen in de kamer " + k.level().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, k.getBoundingBox().inflate(8)).size());
        }));
        r.then(Commands.literal("aanval").executes(c -> {   // (AutoCheck: next to the king and "Aanvallen")
            ServerPlayer p = c.getSource().getPlayerOrException();
            Rattenkoning k = Riool.ECHT.koning;
            if (k == null || !GsKern.zetOp(p, k.tile.offset(0, 0, 2))) {
                return 0;
            }
            nl.juiced.guhs.feature.guhscape.gevecht.GsSpelerAanval.klik(p, k);
            return 1;
        }));
        for (KoningLied.Soort s : KoningLied.Soort.values()) {   // (the next attack is this one)
            r.then(Commands.literal("doe").then(Commands.literal(s.name().toLowerCase(java.util.Locale.ROOT)).executes(c -> {
                Rattenkoning k = Riool.ECHT.koning;
                if (k == null) {
                    return 0;
                }
                k.dwing = s;
                return zeg(c.getSource(), "Rattenkoning: straks " + s);
            })));
        }
        r.then(Commands.literal("kroontje").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            return GsInventaris.voegToe(p, new ItemStack(RioolFeature.KROONTJE.get())) ? 1 : 0;
        }));
        event.getDispatcher().register(Commands.literal("guhs").then(Commands.literal("guhscape").then(r)));
    }
}
