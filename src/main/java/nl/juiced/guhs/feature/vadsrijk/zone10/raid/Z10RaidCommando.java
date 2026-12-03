package nl.juiced.guhs.feature.vadsrijk.zone10.raid;

import java.util.List;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;
import nl.juiced.guhs.feature.vadsrijk.kern.Vadsrijk;
import nl.juiced.guhs.feature.vadsrijk.kern.VadsrijkCommando;
import nl.juiced.guhs.feature.vadsrijk.kern.baas.Arenas;
import nl.juiced.guhs.feature.vadsrijk.kern.baas.BaasKist;
import nl.juiced.guhs.feature.vadsrijk.kern.baas.VadsrijkBaas;
import nl.juiced.guhs.feature.vadsrijk.zone10.Z10Ids;

/**
 * Zone 10 raid commands, {@code /guhs vadsrijk zone10raid ...}: {@code verlaat} (everybody: out of the raid); gamemasters: bouw | tp
 * &lt;start|1..4&gt; | start &lt;n&gt; | halte &lt;1..4&gt; | baas &lt;2..4&gt; | zin &lt;plet_jou|plet_alles|druk_door|deur_dicht|tel&gt; | zacht | wipe |
 * stop | klaar | kussen | loot [baas] | items | open [dicht] | scenes | info
 */
public final class Z10RaidCommando {
    private static final List<String> PLEKKEN = List.of("start", "1", "2", "3", "4");

    private Z10RaidCommando() {
    }

    private static LiteralArgumentBuilder<CommandSourceStack> dev(String naam) {
        return Commands.literal(naam).requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS));
    }

    private static int zeg(CommandContext<CommandSourceStack> c, String s) {
        c.getSource().sendSuccess(() -> Component.literal(s), false);
        return 1;
    }

    private static ServerLevel rijk(CommandContext<CommandSourceStack> c) {
        return Vadsrijk.level(c.getSource().getServer());
    }

    private static void bouwAlsNodig(ServerLevel sl) {
        if (!Z10RaidBouw.klaar(sl)) {
            Z10RaidBouw.plaats(sl);
        }
    }

    static void register(RegisterCommandsEvent event) {
        LiteralArgumentBuilder<CommandSourceStack> b = Commands.literal("zone10raid");
        b.then(Commands.literal("verlaat").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            if (!Z10Raid.verlaat(p)) {
                p.sendSystemMessage(Component.translatable("vadsrijk.zone10raid.verlaat.niet").withStyle(net.minecraft.ChatFormatting.GRAY));
            }
            return 1;
        }));
        b.then(dev("bouw").executes(c -> zeg(c, Z10RaidBouw.plaats(rijk(c)) ? "De Grote Pers geplaatst rond " + Z10RaidPlekken.anker().toShortString()
                : "Template ontbreekt (draai tools/vadsrijk/zone10/raid/pers_bouw.py en herbouw).")));
        b.then(dev("tp").then(Commands.argument("waar", StringArgumentType.word()).suggests((c, s) -> SharedSuggestionProvider.suggest(PLEKKEN, s)).executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            String w = StringArgumentType.getString(c, "waar");
            if (w.equals("start")) {
                Z10Raid.naar(p, Vec3.atBottomCenterOf(Z10RaidPlekken.buiten()), 90);
                return zeg(c, "Op de kade van De Grote Pers.");
            }
            bouwAlsNodig(rijk(c));
            Z10Raid.DEV_MEE.add(p.getUUID());
            int h = Math.max(1, Math.min(Z10RaidPlekken.HALTES, Integer.parseInt(w)));
            Z10Raid.naar(p, Vec3.atBottomCenterOf(Z10RaidPlekken.landing(h)), -90);
            return zeg(c, "Naar deel " + h + " (" + Z10Ids.RAID_DELEN.get(h - 1) + ").");
        })));
        b.then(dev("start").then(Commands.argument("n", IntegerArgumentType.integer(1, 10)).executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            ServerLevel sl = rijk(c);
            bouwAlsNodig(sl);
            Z10Raid.stop(sl);
            Z10Raid.wisAlles();
            Z10Raid.Groep g = Z10Raid.devStart(sl, p, IntegerArgumentType.getInteger(c, "n"));
            return zeg(c, "Raid gestart met " + g.n + " speler(s) (jij + " + (g.n - 1) + " nepguhs): bazen x" + String.format("%.2f", Z10Schaal.factor(g.n))
                    + " Vads, pers elke " + Z10Schaal.persTicks(g.n) / 20 + " s, kandij " + Z10Schaal.kandij(g.n) + ", Postkamer " + Z10Schaal.postkamerSeconden(g.n)
                    + " s, Zacht " + Z10Schaal.zacht(g.n) + ", doelen " + Z10Schaal.doelen(g.n) + ".");
        })));
        b.then(dev("halte").then(Commands.argument("k", IntegerArgumentType.integer(1, 4)).executes(c -> {
            ServerLevel sl = rijk(c);
            Z10Raid.Groep g = Z10Raid.groep();
            if (g == null) {
                return zeg(c, "Geen raid bezig: eerst /guhs vadsrijk zone10raid start <n>.");
            }
            int k = IntegerArgumentType.getInteger(c, "k");
            Z10Raid.resetAlles(sl);
            for (int h = 1; h < Math.min(3, k); h++) {
                Z10RaidBouw.poort(sl, h, false);
            }
            Z10Raid.naarHalte(sl, g, k);
            for (ServerPlayer p : Z10Raid.leden(sl)) {
                Z10Raid.naar(p, Vec3.atBottomCenterOf(Z10RaidPlekken.landing(k)), -90);
                Kussens.geef(p);
            }
            return zeg(c, "Naar deel " + k + ".");
        })));
        b.then(dev("baas").then(Commands.argument("k", IntegerArgumentType.integer(2, 4)).executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            int k = IntegerArgumentType.getInteger(c, "k");
            bouwAlsNodig(rijk(c));
            Z10Raid.DEV_SPAWN[k] = true;
            Z10Raid.DEV_MEE.add(p.getUUID());
            Z10Raid.naar(p, Vec3.atBottomCenterOf(Z10RaidPlekken.landing(k)), -90);
            return zeg(c, "Baas " + Z10Raid.BAZEN[k] + " mag spawnen (loop zijn zaal in).");
        })));
        b.then(dev("zin").then(Commands.argument("zin", StringArgumentType.word())
                .suggests((c, s) -> SharedSuggestionProvider.suggest(List.of("plet_jou", "plet_alles", "druk_door", "deur_dicht", "tel"), s)).executes(c -> {
                    ServerLevel sl = rijk(c);
                    if (!(Arenas.baas(sl, Z10Raid.arenaId(4)) instanceof Drukduim d)) {
                        return zeg(c, "Drukduim staat er niet (eerst /guhs vadsrijk zone10raid baas 4).");
                    }
                    Drukduim.Zin z = Drukduim.Zin.valueOf(StringArgumentType.getString(c, "zin").toUpperCase(java.util.Locale.ROOT));
                    d.zeg(sl, z, 0, 0);
                    return zeg(c, "Drukduim zegt: " + z.name().toLowerCase(java.util.Locale.ROOT));
                })));
        b.then(dev("zacht").executes(c -> {
            ServerLevel sl = rijk(c);
            if (!(Arenas.baas(sl, Z10Raid.arenaId(4)) instanceof Drukduim d)) {
                return zeg(c, "Drukduim staat er niet.");
            }
            d.erbij(sl, d.zachtNodig());
            return zeg(c, "Zacht vol: hij gaat zitten.");
        }));
        b.then(dev("wipe").executes(c -> {
            Z10Raid.Groep g = Z10Raid.groep();
            if (g == null) {
                return zeg(c, "Geen raid bezig.");
            }
            Z10Raid.wipe(rijk(c), g);
            return zeg(c, "Wipe: deel " + g.halte + " opnieuw.");
        }));
        b.then(dev("stop").executes(c -> {
            Z10Raid.stop(rijk(c));
            Z10Raid.wisAlles();
            return zeg(c, "Raid gestopt.");
        }));
        b.then(dev("klaar").executes(c -> {
            Z10Raid.Groep g = Z10Raid.groep();
            if (g == null) {
                return zeg(c, "Geen raid bezig.");
            }
            Z10Raid.halteKlaar(rijk(c), g.halte);
            return zeg(c, "Deel klaar: nu " + Math.min(5, g.halte) + ".");
        }));
        b.then(dev("kussen").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            Kussens.klaarNu(p);
            Z10Raid.DEV_MEE.add(p.getUUID());
            return zeg(c, Kussens.geef(p) ? "Een kussen van Knus." : "Je hebt er al een (of je tas is vol).");
        }));
        b.then(dev("loot").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            BaasKist.plaats((ServerLevel) p.level(), p, BlockPos.containing(p.position().add(p.getLookAngle().multiply(2, 0, 2))),
                    Z10RaidLoot.clearKist(p, Z10Raid.groep(), p.getRandom()));
            return zeg(c, "Een clearkist (telt als clear).");
        }).then(Commands.literal("baas").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            BaasKist.plaats((ServerLevel) p.level(), p, BlockPos.containing(p.position().add(p.getLookAngle().multiply(2, 0, 2))),
                    Z10RaidLoot.baasKist("knarsbeen", p, p.getRandom()));
            return zeg(c, "Een kleine baaskist (Knarsbeen, Kwark).");
        })));
        b.then(dev("items").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            for (int i = 0; i < Z10RaidLoot.STUKKEN.size(); i++) {
                p.getInventory().add(Z10RaidLoot.setStuk(i, p.getRandom()));
            }
            p.getInventory().add(new ItemStack(Z10RaidLoot.KEIZERSRING.get()));
            return zeg(c, "De Persvilt-set en de Keizersring van de Duim.");
        }));
        b.then(dev("open").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            Z10Raid.actie(p, "open");
            return zeg(c, "De raid is open voor jou (vlag " + Z10Raid.OPEN_VLAG + ").");
        }).then(Commands.literal("dicht").executes(c -> {
            Z10Raid.actie(c.getSource().getPlayerOrException(), "dicht");
            return zeg(c, "Vlag weg (OP/creatief mag nog steeds; zone10_hq07_pers telt ook).");
        })));
        b.then(dev("scenes").executes(c -> {
            Z10RaidNa.begin(c.getSource().getPlayerOrException());
            return zeg(c, "De drie scenes na de clear komen eraan: " + Z10RaidNa.SCENES);
        }));
        b.then(dev("info").executes(c -> {
            Z10Raid.Groep g = Z10Raid.groep();
            ServerLevel sl = rijk(c);
            ServerPlayer p = c.getSource().getPlayer();
            StringBuilder s = new StringBuilder("De Grote Pers: ");
            if (g == null) {
                s.append("vrij");
            } else {
                s.append(g.n).append(" speler(s), deel ").append(Math.min(Z10RaidPlekken.HALTES, g.halte)).append(g.klaar() ? " (klaar)" : "").append(", wipes ")
                        .append(g.wipes).append(", tijd ").append(Z10Raid.tijd(sl.getGameTime() - g.start)).append(", leden ").append(g.namen.values());
            }
            s.append(". Rij: ").append(Z10Raid.RIJ.size()).append(". Bouw v").append(Z10RaidData.get(sl.getServer()).bouwVersie).append(", anker ")
                    .append(Z10RaidPlekken.anker().toShortString()).append(", clears ").append(Z10RaidData.get(sl.getServer()).clears).append(", buizen ")
                    .append(Buizen.SEGMENTEN.size());
            if (p != null) {
                s.append(". Jij: open ").append(Z10Raid.open(p)).append(", clears ").append(Spelers.data(p).extra(Z10Ids.RAID_DATA).getIntOr("clears", 0));
            }
            s.append("\n 1 gracht: ventielen ").append(Z10Raid.GRACHT.dicht()).append("/3");
            for (int h = 2; h <= Z10RaidPlekken.HALTES; h++) {
                VadsrijkBaas bb = Arenas.baas(sl, Z10Raid.arenaId(h));
                s.append("\n ").append(h).append(" ").append(Z10Raid.BAZEN[h]).append(": ")
                        .append(bb == null ? "-" : String.format("%.0f/%.0f fase %d", bb.vads(), bb.maxVads(), bb.fase()));
            }
            return zeg(c, s.toString());
        }));
        event.getDispatcher().register(VadsrijkCommando.wortel(b));
    }
}
