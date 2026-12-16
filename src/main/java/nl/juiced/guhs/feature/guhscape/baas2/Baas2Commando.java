package nl.juiced.guhs.feature.guhscape.baas2;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.tree.CommandNode;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import nl.juiced.guhs.feature.guhscape.gevecht.GsSpelerAanval;
import nl.juiced.guhs.feature.guhscape.kern.GsKern;
import nl.juiced.guhs.feature.guhscape.kern.GsTick;

/**
 * {@code /guhs guhscape baas <id> ...} for the bosses of bazenB (creative players and operators). Agent bazenA registers its own ids
 * under the same {@code baas} node; Brigadier merges them. Only {@code baas uit} is shared: this one hands over to an earlier
 * registered {@code baas uit} when the guh is not in one of these arenas (and {@code baas <id> uit} always works).
 * <ul>
 *   <li>{@code baas <id>}: to the entrance of its practice arena ({@code reuzenmol}, {@code zeevads}, {@code reuzendutkrab},
 *   {@code hatsjoerak}); {@code baas uit} / {@code baas <id> uit}: back where you came from</li>
 *   <li>{@code baas <id> hp <procent>}, {@code pauze}, {@code taai} (test: never faint), {@code info}, {@code aanval} (next to it and attack), {@code por} (next to it
 *   and poke), {@code doe <aanval>} (the next attack; the dragon also {@code zuur} / {@code nies}), {@code herbouw}</li>
 * </ul>
 */
public final class Baas2Commando {
    private Baas2Commando() {
    }

    private static boolean mag(CommandSourceStack s) {
        return Commands.hasPermission(Commands.LEVEL_GAMEMASTERS).test(s) || (s.getEntity() instanceof ServerPlayer p && p.isCreative());
    }

    private static int zeg(CommandSourceStack s, String t) {
        s.sendSuccess(() -> Component.literal(t), false);
        return 1;
    }

    public static void register(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> d = event.getDispatcher();
        Command<CommandSourceStack> eerder = bestaandUit(d);
        LiteralArgumentBuilder<CommandSourceStack> baas = Commands.literal("baas").requires(Baas2Commando::mag);
        baas.then(Commands.literal("uit").executes(c -> {
            if (Baas2.uit(c.getSource().getPlayerOrException())) {
                return 1;
            }
            return eerder != null ? eerder.run(c) : 0;
        }));
        for (String id : Baas2.IDS) {
            baas.then(voor(id));
        }
        d.register(Commands.literal("guhs").then(Commands.literal("guhscape").then(baas)));
    }

    /** The command of a {@code guhs guhscape baas uit} registered before this one (agent bazenA's), or null. */
    @SuppressWarnings("unchecked")
    private static Command<CommandSourceStack> bestaandUit(CommandDispatcher<CommandSourceStack> d) {
        CommandNode<CommandSourceStack> n = d.getRoot();
        for (String s : new String[] {"guhs", "guhscape", "baas", "uit"}) {
            n = n == null ? null : n.getChild(s);
        }
        return n == null ? null : n.getCommand();
    }

    private static LiteralArgumentBuilder<CommandSourceStack> voor(String id) {
        LiteralArgumentBuilder<CommandSourceStack> r = Commands.literal(id);
        r.executes(c -> Baas2.in(c.getSource().getPlayerOrException(), id) ? 1 : 0);
        r.then(Commands.literal("uit").executes(c -> Baas2.uit(c.getSource().getPlayerOrException()) ? 1 : 0));
        r.then(Commands.literal("wereld").executes(c -> {   // (golf 4 samenvoeg: to the boss's place in the world, on the edge of its fight)
            net.minecraft.server.level.ServerPlayer p = c.getSource().getPlayerOrException();
            ServerLevel level = GsKern.level(c.getSource().getServer());
            Baas2Arena w = level == null ? null : Baas2.wereldBij(id, nl.juiced.guhs.feature.guhscape.kern.GsTick.loper(p).tile);
            if (w == null || !GsKern.isInGuhscape(p) && !GsKern.inloggen(p)) {
                return zeg(c.getSource(), id + ": geen plek in de wereld.");
            }
            w.meet(level);
            net.minecraft.core.BlockPos t = w.ingang();
            zeg(c.getSource(), id + ": " + w.wereld + ", " + w.zeePlekken().size() + " zeeplekken, jij op " + t.toShortString());
            return GsKern.zetOp(p, t) ? 1 : 0;
        }));
        r.then(Commands.literal("herbouw").executes(c -> {
            ServerLevel level = GsKern.level(c.getSource().getServer());
            Baas2Arena a = Baas2.ECHT.get(id);
            if (level == null || a == null) {
                return 0;
            }
            Baas2Bouw.bouw(level, a);
            Baas2Data data = Baas2Data.van(level);
            data.gebouwd.put(id, Baas2Bouw.VERSIE);
            data.setDirty();
            if (a.baas != null) {
                a.baas.reset(level);
            }
            return zeg(c.getSource(), id + ": opnieuw gebouwd.");
        }));
        r.then(Commands.literal("hp").then(Commands.argument("procent", IntegerArgumentType.integer(1, 100)).executes(c -> {
            Baas2Baas b = baas(c, id);
            if (b == null) {
                return zeg(c.getSource(), "Geen " + id + " (ga eerst de arena in).");
            }
            b.hp = Math.max(1, b.max * IntegerArgumentType.getInteger(c, "procent") / 100);
            return zeg(c.getSource(), id + ": " + b.hp + "/" + b.max);
        })));
        r.then(Commands.literal("pauze").executes(c -> {
            Baas2Baas b = baas(c, id);
            if (b == null) {
                return 0;
            }
            b.pauze = !b.pauze;
            return zeg(c.getSource(), id + ": " + (b.pauze ? "pauze" : "verder"));
        }));
        r.then(Commands.literal("taai").executes(c -> {   // (AutoCheck: you never faint here, see Baas2.TAAI)
            ServerPlayer p = c.getSource().getPlayerOrException();
            boolean aan = Baas2.TAAI.add(p.getUUID()) || !Baas2.TAAI.remove(p.getUUID());
            return zeg(c.getSource(), id + ": taai " + (aan ? "aan" : "uit"));
        }));
        r.then(Commands.literal("info").executes(c -> {
            Baas2Baas b = baas(c, id);
            if (b == null) {
                return zeg(c.getSource(), "Geen " + id + ".");
            }
            int[] t = b.teller(GsTick.nu());
            String doen = b instanceof Reuzenmol m ? m.doen.name() : b instanceof Zeevads z ? z.doen + " plek " + z.plek
                    : b instanceof Reuzendutkrab k ? k.doen.name() : b instanceof Hatsjoerak h ? h.doen + " gewoon " + h.gewoon + " snotje "
                            + (h.snotje == null ? "-" : h.snotje.tile.toShortString() + " lp " + h.snotje.hp + (h.snotje.isRemoved() ? " weg" : ""))
                            + " plassen " + h.plassen.size() + " bevroren " + h.bevroren.size() : "?";
            return zeg(c.getSource(), id + ": " + b.hp + "/" + b.max + ", fase " + b.fase + ", " + doen + ", teller " + t[0] + "/"
                    + (t[1] >= 0 ? Baas2Payloads.Teller.NAAM[t[1]] : "-") + ", op " + b.tile.toShortString() + ", tick " + GsTick.nu()
                    + ", spullen " + b.level().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, b.getBoundingBox().inflate(10)).size());
        }));
        r.then(Commands.literal("aanval").executes(c -> {   // (AutoCheck: to a melee tile and "Aanvallen")
            ServerPlayer p = c.getSource().getPlayerOrException();
            Baas2Baas b = baas(c, id);
            if (b == null || b.arena == null) {
                return 0;
            }
            GsKern.zetOp(p, plekBij(b));
            GsSpelerAanval.klik(p, b);
            return 1;
        }));
        r.then(Commands.literal("por").executes(c -> {   // (AutoCheck: "Aanporren")
            ServerPlayer p = c.getSource().getPlayerOrException();
            Baas2Baas b = baas(c, id);
            if (b == null || b.arena == null) {
                return 0;
            }
            GsKern.zetOp(p, plekBij(b));
            Baas2.klik(p, "baas2_por", b);
            return 1;
        }));
        r.then(Commands.literal("doe").then(Commands.argument("aanval", StringArgumentType.word()).executes(c -> {
            Baas2Baas b = baas(c, id);
            if (b == null) {
                return 0;
            }
            String a = StringArgumentType.getString(c, "aanval").toLowerCase(java.util.Locale.ROOT);
            if (b instanceof Hatsjoerak h && (a.equals("zuur") || a.equals("nies"))) {
                h.dwingSpecial = a;
            } else {
                b.dwing = a;
            }
            return zeg(c.getSource(), id + ": straks " + a);
        })));
        return r;
    }

    static Baas2Baas baas(String id) {
        Baas2Arena a = Baas2.ECHT.get(id);
        return a == null ? null : a.baas;
    }

    /** The boss of this id: the world one when the guh stands at its place (golf 4 samenvoeg), else the practice one. */
    static Baas2Baas baas(com.mojang.brigadier.context.CommandContext<CommandSourceStack> c, String id) {
        if (c.getSource().getEntity() instanceof net.minecraft.server.level.ServerPlayer p) {
            Baas2Arena w = Baas2.wereldBij(id, nl.juiced.guhs.feature.guhscape.kern.GsTick.loper(p).tile);
            if (w != null && w.inArena(nl.juiced.guhs.feature.guhscape.kern.GsTick.loper(p).tile)) {
                return w.baas;
            }
        }
        return baas(id);
    }

    /** A floor tile straight next to its body, toward the entrance (south). */
    static net.minecraft.core.BlockPos plekBij(Baas2Baas b) {
        int h = b.gsGrootte() / 2;
        net.minecraft.core.BlockPos t = b.tile.offset(0, 0, h + 1);
        if (b.arena != null && !b.arena.vloer(t)) {
            for (net.minecraft.core.BlockPos q : b.arena.vloerTegels()) {
                if (b.naast(q)) {
                    return q;
                }
            }
        }
        return t;
    }
}
