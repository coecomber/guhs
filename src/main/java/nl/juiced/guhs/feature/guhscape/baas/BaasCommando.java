package nl.juiced.guhs.feature.guhscape.baas;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import nl.juiced.guhs.feature.guhscape.kern.GsKern;
import nl.juiced.guhs.feature.guhscape.kern.GsTick;

/**
 * {@code /guhs guhscape baas ...} (creative players and operators):
 * <ul>
 *   <li>{@code <id>}: to the entrance of that boss's practice arena; {@code uit}: back where you came from</li>
 *   <li>{@code <id> kamer}: just inside the room; {@code <id> herbouw}: build it again; {@code <id> aanval}: next to it and attack</li>
 *   <li>{@code <id> hp <procent>}, {@code <id> pauze}, {@code <id> info}, {@code <id> doe <aanval>} (the next attack),
 *   {@code <id> spullen} (the items of its mechanic and its uniques, to look at)</li>
 * </ul>
 */
public final class BaasCommando {
    private BaasCommando() {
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
            case "takkenkroon" -> new String[] {"knots", "kei"};
            case "spierbal" -> new String[] {"kop", "charge", "slam"};
            case "mosmoeke" -> new String[] {"staf", "magie", "roep"};
            default -> new String[] {"beet"};
        };
    }

    private static String[] spullen(String id) {
        return switch (id) {
            case "takkenkroon" -> new String[] {"guhs:gs_reuzenknots", "guhs:gs_takkenkroontje", "guhs:gs_vogeltje", "guhs:gs_kei"};
            case "spierbal" -> new String[] {"guhs:gs_zweetbandje", "guhs:gs_kampioensriem", "guhs:gs_rauwe_biefstuk"};
            case "mosmoeke" -> new String[] {"guhs:gs_snoeischaar", "guhs:gs_schorsstafknop", "guhs:gs_bloemenkransje", "guhs:gs_mosbol"};
            default -> new String[] {"guhs:gs_knoflookteen", "guhs:gs_houten_staak", "guhs:gs_hamer", "guhs:gs_vampiercape", "guhs:gs_bloedworst"};
        };
    }

    /** The boss of this id: the world one when the guh stands at its place (golf 4 samenvoeg), else the practice one. */
    private static GsBaas baas(CommandContext<CommandSourceStack> c, String id) {
        if (c.getSource().getEntity() instanceof ServerPlayer p) {
            Bazen w = Bazen.wereldBij(id, GsTick.loper(p).tile);
            if (w != null && w.arena.inArena(GsTick.loper(p).tile)) {
                return w.baas;
            }
        }
        return Bazen.ECHT.get(id).baas;
    }

    public static void register(RegisterCommandsEvent event) {
        LiteralArgumentBuilder<CommandSourceStack> r = Commands.literal("baas").requires(BaasCommando::mag);
        r.then(Commands.literal("uit").executes(c -> Bazen.uit(c.getSource().getPlayerOrException()) ? 1 : 0));
        for (String id : Bazen.SOORTEN.keySet()) {
            LiteralArgumentBuilder<CommandSourceStack> b = Commands.literal(id);
            b.executes(c -> Bazen.in(c.getSource().getPlayerOrException(), id) ? 1 : 0);
            b.then(Commands.literal("kamer").executes(c -> Bazen.naarKamer(c.getSource().getPlayerOrException(), id) ? 1 : 0));
            b.then(Commands.literal("wereld").executes(c -> {   // (golf 4 samenvoeg: to the boss's place in the world, on the edge of its room)
                ServerPlayer p = c.getSource().getPlayerOrException();
                ServerLevel level = GsKern.level(c.getSource().getServer());
                Bazen w = level == null ? null : Bazen.wereldBij(id, GsTick.loper(p).tile);
                if (w == null || !GsKern.isInGuhscape(p) && !GsKern.inloggen(p)) {
                    return zeg(c.getSource(), id + ": geen plek in de wereld.");
                }
                w.arena.wereld().meet(level);
                net.minecraft.core.BlockPos t = WereldVak.rand(w.arena.wereld());
                return GsKern.zetOp(p, t) ? zeg(c.getSource(), id + ": " + w.arena.wereld() + ", jij op " + t.toShortString()) : 0;
            }));
            b.then(Commands.literal("herbouw").executes(c -> {
                ServerLevel level = GsKern.level(c.getSource().getServer());
                if (level == null) {
                    return 0;
                }
                Bazen z = Bazen.ECHT.get(id);
                BaasBouw.bouw(level, z.arena);
                BaasData d = BaasData.van(level);
                d.gebouwd.put(id, BaasBouw.VERSIE);
                d.setDirty();
                if (z.baas != null) {
                    z.baas.reset(level);
                }
                return zeg(c.getSource(), id + ": arena opnieuw gebouwd.");
            }));
            b.then(Commands.literal("hp").then(Commands.argument("procent", IntegerArgumentType.integer(0, 100)).executes(c -> {
                GsBaas k = baas(c, id);
                if (k == null) {
                    return zeg(c.getSource(), "Geen baas (ga eerst de arena in).");
                }
                k.hp = Math.max(1, k.max * IntegerArgumentType.getInteger(c, "procent") / 100);
                return zeg(c.getSource(), id + ": " + k.hp + "/" + k.max);
            })));
            b.then(Commands.literal("pauze").executes(c -> {
                GsBaas k = baas(c, id);
                if (k == null) {
                    return 0;
                }
                k.pauze = !k.pauze;
                return zeg(c.getSource(), id + ": " + (k.pauze ? "pauze" : "verder"));
            }));
            b.then(Commands.literal("info").executes(c -> {
                GsBaas k = baas(c, id);
                if (k == null) {
                    return zeg(c.getSource(), id + ": geen baas");
                }
                GsBaas.Voorspel v = k.teller(GsTick.nu());
                String extra = k instanceof Mosmoeke m ? ", stekjes " + m.stekjes.size() + (m.beschermd() ? " (beschermd)" : "")
                        : k instanceof BaronBloedworst bb ? (bb.verzwakt ? ", verzwakt" : "") + (bb.herstelt ? ", herstelt" : "") : "";
                return zeg(c.getSource(), id + ": " + k.hp + "/" + k.max + (k.wakker ? " wakker" : " slaapt") + ", aanloop " + k.aanloop + ", teller "
                        + (v == null ? "-" : v.label() + " " + v.ticks()) + ", op " + k.tile.toShortString() + extra);
            }));
            b.then(Commands.literal("aanval").executes(c -> {   // (AutoCheck: next to the boss and "Aanvallen")
                ServerPlayer p = c.getSource().getPlayerOrException();
                GsBaas k = baas(c, id);
                if (k == null) {
                    return 0;
                }
                net.minecraft.core.BlockPos t = k.tile.offset(0, 0, k.hoog(k.tile.getZ()) - k.tile.getZ() + 1);
                if (!GsKern.zetOp(p, t)) {
                    return 0;
                }
                nl.juiced.guhs.feature.guhscape.gevecht.GsSpelerAanval.klik(p, k);
                return 1;
            }));
            for (String a : aanvallen(id)) {
                b.then(Commands.literal("doe").then(Commands.literal(a).executes(c -> {
                    GsBaas k = baas(c, id);
                    if (k == null) {
                        return 0;
                    }
                    k.dwing = a;
                    return zeg(c.getSource(), id + ": straks " + a);
                })));
            }
            if ("mosmoeke".equals(id) || "baron_bloedworst".equals(id)) {   // (AutoCheck: the menu action, as a click would queue it)
                for (String a : "mosmoeke".equals(id) ? new String[] {"snoei"} : new String[] {"knoflook", "staak"}) {
                    b.then(Commands.literal("actie").then(Commands.literal(a).executes(c -> {
                        ServerPlayer p = c.getSource().getPlayerOrException();
                        GsBaas k = baas(c, id);
                        if (k == null) {
                            return 0;
                        }
                        net.minecraft.world.entity.Entity doel = k;
                        if (k instanceof Mosmoeke m) {
                            doel = m.stekjes.stream().filter(s -> s.gsBrein().levend())
                                    .min(java.util.Comparator.comparingDouble(s -> s.distanceToSqr(p))).orElse(null);
                        }
                        if (doel == null) {
                            return zeg(c.getSource(), "Niets om te " + a + ".");
                        }
                        BaasActie.klik(p, "baas_" + a, doel);
                        return 1;
                    })));
                }
            }
            b.then(Commands.literal("spullen").executes(c -> {
                ServerPlayer p = c.getSource().getPlayerOrException();
                for (String s : spullen(id)) {
                    Bazen.geef(p, s, 1);
                }
                return 1;
            }));
            r.then(b);
        }
        event.getDispatcher().register(Commands.literal("guhs").then(Commands.literal("guhscape").then(r)));
    }
}
