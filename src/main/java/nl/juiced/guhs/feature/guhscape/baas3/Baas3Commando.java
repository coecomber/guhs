package nl.juiced.guhs.feature.guhscape.baas3;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.CommandNode;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import nl.juiced.guhs.feature.guhscape.kern.GsKern;
import nl.juiced.guhs.feature.guhscape.kern.GsTick;

/**
 * {@code /guhs guhscape baas ...} for the bosses of pakket baas3 (creative players and operators). The other boss agents register
 * their own ids under the same {@code baas} node (Brigadier merges them); {@code baas uit} hands over to an earlier registered
 * {@code baas uit} when the guh did not come through one of these arenas.
 * <ul>
 *   <li>{@code <id>}: to the entrance of the practice arena ({@code mijnworm}, {@code roetsnoet}, {@code prutsel}); {@code uit} /
 *   {@code <id> uit}: back where you came from</li>
 *   <li>{@code <id> kamer}: just inside the room; {@code <id> herbouw}; {@code <id> aanval}: next to it and attack</li>
 *   <li>{@code <id> hp <procent>}, {@code pauze}, {@code info}, {@code doe <aanval>} (the next attack), {@code spullen}; and
 *   {@code prutsel actie verban} (the menu action, as a click queues it)</li>
 * </ul>
 */
public final class Baas3Commando {
    private Baas3Commando() {
    }

    private static boolean mag(CommandSourceStack s) {
        return Commands.hasPermission(Commands.LEVEL_GAMEMASTERS).test(s) || (s.getEntity() instanceof ServerPlayer p && p.isCreative());
    }

    private static int zeg(CommandSourceStack s, String t) {
        s.sendSuccess(() -> Component.literal(t), false);
        return 1;
    }

    /** The attacks {@code doe} knows per boss. */
    private static String[] aanvallen(String id) {
        return switch (id) {
            case "mijnworm" -> new String[] {"kop", "spuug", "erts", "duik"};
            case "roetsnoet" -> new String[] {"klauw", "vuur", "straal"};
            default -> new String[] {"klauw"};
        };
    }

    private static String[] spullen(String id) {
        return switch (id) {
            case "mijnworm" -> new String[] {"guhs:gs_gloeisteen", "guhs:gs_mijnhelm", "guhs:gs_wormpje", "guhs:gs_erts_goud"};
            case "roetsnoet" -> new String[] {"guhs:gs_geblakerde_schub", "guhs:gs_drakenbotten"};
            default -> new String[] {"guhs:gs_zilveren_zwaard", "guhs:gs_prutsels_hoorntje"};
        };
    }

    /** The boss of this id: the world one when the guh stands at its place (golf 4 samenvoeg), else the practice one. */
    private static GsBaas3 baas(CommandContext<CommandSourceStack> c, String id) {
        if (c.getSource().getEntity() instanceof ServerPlayer p) {
            Bazen3 w = Bazen3.wereldBij(id, GsTick.loper(p).tile);
            if (w != null && w.arena.inArena(GsTick.loper(p).tile)) {
                return w.baas;
            }
        }
        return Bazen3.ECHT.get(id).baas;
    }

    public static void register(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> d = event.getDispatcher();
        Command<CommandSourceStack> eerder = bestaandUit(d);
        LiteralArgumentBuilder<CommandSourceStack> r = Commands.literal("baas").requires(Baas3Commando::mag);
        r.then(Commands.literal("uit").executes(c -> {
            if (Bazen3.uit(c.getSource().getPlayerOrException())) {
                return 1;
            }
            return eerder != null ? eerder.run(c) : 0;
        }));
        for (String id : Bazen3.SOORTEN.keySet()) {
            r.then(voor(id));
        }
        d.register(Commands.literal("guhs").then(Commands.literal("guhscape").then(r)));
    }

    /** The command of a {@code guhs guhscape baas uit} registered before this one (another boss agent's), or null. */
    private static Command<CommandSourceStack> bestaandUit(CommandDispatcher<CommandSourceStack> d) {
        CommandNode<CommandSourceStack> n = d.getRoot();
        for (String s : new String[] {"guhs", "guhscape", "baas", "uit"}) {
            n = n == null ? null : n.getChild(s);
        }
        return n == null ? null : n.getCommand();
    }

    private static LiteralArgumentBuilder<CommandSourceStack> voor(String id) {
        LiteralArgumentBuilder<CommandSourceStack> b = Commands.literal(id);
        b.executes(c -> Bazen3.in(c.getSource().getPlayerOrException(), id) ? 1 : 0);
        b.then(Commands.literal("uit").executes(c -> Bazen3.uit(c.getSource().getPlayerOrException()) ? 1 : 0));
        b.then(Commands.literal("kamer").executes(c -> Bazen3.naarKamer(c.getSource().getPlayerOrException(), id) ? 1 : 0));
        b.then(Commands.literal("wereld").executes(c -> {   // (golf 4 samenvoeg: to the boss's place in the world, on the edge of its room)
            ServerPlayer p = c.getSource().getPlayerOrException();
            ServerLevel level = GsKern.level(c.getSource().getServer());
            Bazen3 w = level == null ? null : Bazen3.wereldBij(id, GsTick.loper(p).tile);
            if (w == null || !GsKern.isInGuhscape(p) && !GsKern.inloggen(p)) {
                c.getSource().sendFailure(Component.literal(id + ": geen plek in de wereld."));
                return 0;
            }
            w.arena.wereld().meet(level);
            BlockPos t = nl.juiced.guhs.feature.guhscape.baas.WereldVak.rand(w.arena.wereld());
            String m = id + ": " + w.arena.wereld() + ", jij op " + t.toShortString();
            c.getSource().sendSuccess(() -> Component.literal(m), false);
            return GsKern.zetOp(p, t) ? 1 : 0;
        }));
        b.then(Commands.literal("herbouw").executes(c -> {
            ServerLevel level = GsKern.level(c.getSource().getServer());
            if (level == null) {
                return 0;
            }
            Bazen3 z = Bazen3.ECHT.get(id);
            Baas3Bouw.bouw(level, z.arena);
            Baas3Data data = Baas3Data.van(level);
            data.gebouwd.put(id, Baas3Bouw.VERSIE);
            data.setDirty();
            if (z.baas != null) {
                z.baas.reset(level);
            }
            return zeg(c.getSource(), id + ": arena opnieuw gebouwd.");
        }));
        b.then(Commands.literal("hp").then(Commands.argument("procent", IntegerArgumentType.integer(1, 100)).executes(c -> {
            GsBaas3 k = baas(c, id);
            if (k == null) {
                return zeg(c.getSource(), "Geen baas (ga eerst de arena in).");
            }
            k.hp = Math.max(1, k.max * IntegerArgumentType.getInteger(c, "procent") / 100);
            return zeg(c.getSource(), id + ": " + k.hp + "/" + k.max);
        })));
        b.then(Commands.literal("pauze").executes(c -> {
            GsBaas3 k = baas(c, id);
            if (k == null) {
                return 0;
            }
            k.pauze = !k.pauze;
            return zeg(c.getSource(), id + ": " + (k.pauze ? "pauze" : "verder"));
        }));
        b.then(Commands.literal("info").executes(c -> info(c, id)));
        b.then(Commands.literal("aanval").executes(c -> {   // (AutoCheck: next to the boss and "Aanvallen")
            ServerPlayer p = c.getSource().getPlayerOrException();
            GsBaas3 k = baas(c, id);
            if (k == null) {
                return 0;
            }
            BlockPos t = k.tile.offset(0, 0, k.hoog(k.tile.getZ()) - k.tile.getZ() + 1);
            if (!GsKern.zetOp(p, t)) {
                return 0;
            }
            nl.juiced.guhs.feature.guhscape.gevecht.GsSpelerAanval.klik(p, k);
            return 1;
        }));
        LiteralArgumentBuilder<CommandSourceStack> doe = Commands.literal("doe");
        for (String a : aanvallen(id)) {
            doe.then(Commands.literal(a).executes(c -> {
                GsBaas3 k = baas(c, id);
                if (k == null) {
                    return 0;
                }
                k.dwing = a;
                return zeg(c.getSource(), id + ": straks " + a);
            }));
        }
        b.then(doe);
        if ("prutsel".equals(id)) {   // (AutoCheck: the menu action, as a click would queue it)
            b.then(Commands.literal("actie").then(Commands.literal("verban").executes(c -> {
                GsBaas3 k = baas(c, id);
                if (k == null) {
                    return 0;
                }
                Baas3Actie.klik(c.getSource().getPlayerOrException(), "baas3_verban", k);
                return 1;
            })));
        }
        b.then(Commands.literal("spullen").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            for (String s : spullen(id)) {
                Bazen3.geef(p, s, 1);
            }
            return 1;
        }));
        return b;
    }

    private static int info(CommandContext<CommandSourceStack> c, String id) {
        GsBaas3 k = baas(c, id);
        if (k == null) {
            return zeg(c.getSource(), id + ": geen baas");
        }
        GsBaas3.Voorspel v = k.teller(GsTick.nu());
        String extra = k instanceof Mijnworm m ? ", aanvallen " + m.aanvallen + "/" + m.duikNa() + (m.verborgen() ? " (onder)" : "") + ", erts " + m.ertsblokken.size()
                : k instanceof Roetsnoet r ? ", aanvallen " + r.aanvallen + ", brandt " + r.brand.size()
                : k instanceof Prutsel p && p.verzwakt ? ", verzwakt" : "";
        return zeg(c.getSource(), id + ": " + k.hp + "/" + k.max + (k.wakker ? " wakker" : " slaapt") + ", aanloop " + k.aanloop + ", teller "
                + (v == null ? "-" : v.label() + " " + v.ticks()) + ", op " + k.tile.toShortString() + extra);
    }
}
