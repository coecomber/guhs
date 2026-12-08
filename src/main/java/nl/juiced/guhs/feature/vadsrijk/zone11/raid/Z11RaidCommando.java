package nl.juiced.guhs.feature.vadsrijk.zone11.raid;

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
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;
import nl.juiced.guhs.feature.vadsrijk.kern.Vadsrijk;
import nl.juiced.guhs.feature.vadsrijk.kern.VadsrijkCommando;
import nl.juiced.guhs.feature.vadsrijk.kern.baas.Arenas;
import nl.juiced.guhs.feature.vadsrijk.kern.baas.BaasKist;
import nl.juiced.guhs.feature.vadsrijk.kern.baas.VadsrijkBaas;
import nl.juiced.guhs.feature.vadsrijk.zone11.Z11Ids;

/**
 * Zone 11 raid commands, {@code /guhs vadsrijk zone11raid ...}: {@code verlaat} (everybody: out of the raid); gamemasters: bouw | tp
 * &lt;start|1..4&gt; | start &lt;n&gt; | halte &lt;1..4&gt; | baas &lt;2..4&gt; | zaal (part 1: this room's Grijpers cheered up) | sleutels (part 3) |
 * wipe | stop | klaar | gaven | loot [baas] | items | open [dicht] | scenes | info
 */
public final class Z11RaidCommando {
    private static final List<String> PLEKKEN = List.of("start", "1", "2", "3", "4");

    private Z11RaidCommando() {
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
        if (!Z11RaidBouw.klaar(sl)) {
            Z11RaidBouw.plaats(sl);
        }
    }

    static void register(RegisterCommandsEvent event) {
        LiteralArgumentBuilder<CommandSourceStack> b = Commands.literal("zone11raid");
        b.then(Commands.literal("verlaat").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            if (!Z11Raid.verlaat(p)) {
                p.sendSystemMessage(Component.translatable("vadsrijk.zone11raid.verlaat.niet").withStyle(net.minecraft.ChatFormatting.GRAY));
            }
            return 1;
        }));
        b.then(dev("bouw").executes(c -> zeg(c, Z11RaidBouw.plaats(rijk(c)) ? "Het Hof van Nooitgenoeg geplaatst rond " + Z11RaidPlekken.anker().toShortString()
                : "Template ontbreekt (draai tools/vadsrijk/zone11/raid/hof_bouw.py en herbouw).")));
        b.then(dev("tp").then(Commands.argument("waar", StringArgumentType.word()).suggests((c, s) -> SharedSuggestionProvider.suggest(PLEKKEN, s)).executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            String w = StringArgumentType.getString(c, "waar");
            if (w.equals("start")) {
                Z11Raid.naar(p, Vec3.atBottomCenterOf(Z11RaidPlekken.buiten()), 90);
                return zeg(c, "In De Poortkamer, naast het kussen.");
            }
            bouwAlsNodig(rijk(c));
            Z11Raid.DEV_MEE.add(p.getUUID());
            int h = Math.max(1, Math.min(Z11RaidPlekken.HALTES, Integer.parseInt(w)));
            Z11Raid.naar(p, Vec3.atBottomCenterOf(Z11RaidPlekken.landing(h)), -90);
            return zeg(c, "Naar deel " + h + " (" + Z11Ids.RAID_DELEN.get(h - 1) + ").");
        })));
        b.then(dev("start").then(Commands.argument("n", IntegerArgumentType.integer(1, 10)).executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            ServerLevel sl = rijk(c);
            bouwAlsNodig(sl);
            Z11Raid.stop(sl);
            Z11Raid.wisAlles();
            Z11Raid.Groep g = Z11Raid.devStart(sl, p, IntegerArgumentType.getInteger(c, "n"));
            return zeg(c, "Raid gestart met " + g.n + " speler(s) (jij + " + (g.n - 1) + " nepguhs): bazen x" + String.format("%.2f", Z11Schaal.factor(g.n))
                    + " Vads, " + Z11Schaal.grijpers(g.n) + " Grijpers per zaal, ster " + Z11Schaal.sterTicks(g.n) / 20 + " s, formulieren (fase 2) "
                    + Z11Schaal.formulieren(g.n, 2) + ", patrouilles " + Z11Schaal.patrouilles(g.n) + ", grijp elke " + Z11Schaal.grijpTicks(g.n) / 20 + " s.");
        })));
        b.then(dev("halte").then(Commands.argument("k", IntegerArgumentType.integer(1, 4)).executes(c -> {
            ServerLevel sl = rijk(c);
            Z11Raid.Groep g = Z11Raid.groep();
            if (g == null) {
                return zeg(c, "Geen raid bezig: eerst /guhs vadsrijk zone11raid start <n>.");
            }
            int k = IntegerArgumentType.getInteger(c, "k");
            Z11Raid.resetAlles(sl);
            int[][] open = {{}, {}, {Z11RaidPlekken.P_ZAAL2, Z11RaidPlekken.P_ZAAL3, Z11RaidPlekken.P_LOKET, Z11RaidPlekken.P_LOKETDEUR},
                    {Z11RaidPlekken.P_ZAAL2, Z11RaidPlekken.P_ZAAL3, Z11RaidPlekken.P_LOKET, Z11RaidPlekken.P_LOKETDEUR, Z11RaidPlekken.P_KERKER},
                    {Z11RaidPlekken.P_ZAAL2, Z11RaidPlekken.P_ZAAL3, Z11RaidPlekken.P_LOKET, Z11RaidPlekken.P_LOKETDEUR, Z11RaidPlekken.P_KERKER,
                            Z11RaidPlekken.P_CELLEN, Z11RaidPlekken.P_PIEPVEL, Z11RaidPlekken.P_TROON}};
            for (int i : open[k]) {
                Z11RaidBouw.poort(sl, i, false);
            }
            Z11Raid.naarHalte(sl, g, k);
            for (ServerPlayer p : Z11Raid.leden(sl)) {
                Z11Raid.naar(p, Vec3.atBottomCenterOf(Z11RaidPlekken.landing(k)), -90);
                Gaven.vul(p);
            }
            return zeg(c, "Naar deel " + k + ".");
        })));
        b.then(dev("baas").then(Commands.argument("k", IntegerArgumentType.integer(2, 4)).executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            int k = IntegerArgumentType.getInteger(c, "k");
            ServerLevel sl = rijk(c);
            bouwAlsNodig(sl);
            Z11Raid.DEV_SPAWN[k] = true;
            Z11Raid.DEV_MEE.add(p.getUUID());
            if (k == 3) {
                Z11RaidBouw.poort(sl, Z11RaidPlekken.P_CELLEN, false);
            }
            Z11Raid.zetHalte(sl, k);
            Z11Raid.naar(p, Vec3.atBottomCenterOf(k == 3 ? Z11RaidPlekken.lokaal(new int[] {128, 0, 0}) : Z11RaidPlekken.landing(k)), -90);
            Gaven.klaarNu(p);
            Gaven.vul(p);
            return zeg(c, "Baas " + Z11Raid.BAZEN[k] + " mag spawnen (loop zijn zaal in).");
        })));
        b.then(dev("zaal").executes(c -> {
            ServerLevel sl = rijk(c);
            if (Z11Raid.groep() == null || Z11Raid.groep().halte != 1) {
                return zeg(c, "Alleen in deel 1.");
            }
            for (Grijper g : Z11Raid.WACHTRIJ.grijpers(sl)) {
                g.verslagen(null);
            }
            return zeg(c, "Alle Grijpers van deze zaal opgevrolijkt.");
        }));
        b.then(dev("sleutels").executes(c -> {
            ServerLevel sl = rijk(c);
            Z11Raid.KERKER.sleutels = Z11Schaal.SLEUTELS;
            Z11RaidBouw.poort(sl, Z11RaidPlekken.P_CELLEN, false);
            return zeg(c, "Drie sleutels: de celdeur is open.");
        }));
        b.then(dev("wipe").executes(c -> {
            Z11Raid.Groep g = Z11Raid.groep();
            if (g == null) {
                return zeg(c, "Geen raid bezig.");
            }
            Z11Raid.wipe(rijk(c), g);
            return zeg(c, "Wipe: deel " + g.halte + " opnieuw.");
        }));
        b.then(dev("stop").executes(c -> {
            Z11Raid.stop(rijk(c));
            Z11Raid.wisAlles();
            return zeg(c, "Raid gestopt.");
        }));
        b.then(dev("klaar").executes(c -> {
            Z11Raid.Groep g = Z11Raid.groep();
            if (g == null) {
                return zeg(c, "Geen raid bezig.");
            }
            Z11Raid.halteKlaar(rijk(c), g.halte);
            return zeg(c, "Deel klaar: nu " + Math.min(5, g.halte) + ".");
        }));
        b.then(dev("gaven").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            Z11Raid.DEV_MEE.add(p.getUUID());
            Gaven.klaarNu(p);
            return zeg(c, Gaven.vul(p) ? "Vijf koekjes, vijf sokken, vijf bloemen." : "Je tas is te vol.");
        }));
        b.then(dev("loot").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            BaasKist.plaats((ServerLevel) p.level(), p, BlockPos.containing(p.position().add(p.getLookAngle().multiply(2, 0, 2))),
                    Z11RaidLoot.clearKist(p, Z11Raid.groep(), p.getRandom()));
            return zeg(c, "Een clearkist (telt als clear).");
        }).then(Commands.literal("baas").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            BaasKist.plaats((ServerLevel) p.level(), p, BlockPos.containing(p.position().add(p.getLookAngle().multiply(2, 0, 2))),
                    Z11RaidLoot.baasKist("camembert", p, p.getRandom()));
            return zeg(c, "Een kleine baaskist (Camembert, Mascarpone).");
        })));
        b.then(dev("items").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            for (int i = 0; i < Z11RaidLoot.STUKKEN.size(); i++) {
                p.getInventory().add(Z11RaidLoot.setStuk(i, p.getRandom()));
            }
            return zeg(c, "De Welgenoeg-set.");
        }));
        b.then(dev("open").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            Z11Raid.actie(p, "open");
            return zeg(c, "De raid is open voor jou (vlag " + Z11Raid.OPEN_VLAG + ").");
        }).then(Commands.literal("dicht").executes(c -> {
            Z11Raid.actie(c.getSource().getPlayerOrException(), "dicht");
            return zeg(c, "Vlag weg (OP/creatief mag nog steeds; zone11_hq16_duimpoort telt ook).");
        })));
        b.then(dev("scenes").executes(c -> {
            Z11RaidNa.begin(c.getSource().getPlayerOrException());
            return zeg(c, "De drie scenes na de clear komen eraan: " + Z11RaidNa.SCENES);
        }));
        b.then(dev("info").executes(c -> {
            Z11Raid.Groep g = Z11Raid.groep();
            ServerLevel sl = rijk(c);
            ServerPlayer p = c.getSource().getPlayer();
            StringBuilder s = new StringBuilder("Het Hof van Nooitgenoeg: ");
            if (g == null) {
                s.append("vrij");
            } else {
                s.append(g.n).append(" speler(s), deel ").append(Math.min(Z11RaidPlekken.HALTES, g.halte)).append(g.klaar() ? " (klaar)" : "").append(", wipes ")
                        .append(g.wipes).append(", tijd ").append(Z11Raid.tijd(sl.getGameTime() - g.start)).append(", leden ").append(g.namen.values());
            }
            s.append(". Rij: ").append(Z11Raid.RIJ.size()).append(". Bouw v").append(Z11RaidData.get(sl.getServer()).bouwVersie).append(", anker ")
                    .append(Z11RaidPlekken.anker().toShortString()).append(", clears ").append(Z11RaidData.get(sl.getServer()).clears);
            if (p != null) {
                s.append(". Jij: open ").append(Z11Raid.open(p)).append(", clears ").append(Spelers.data(p).extra(Z11Ids.RAID_DATA).getIntOr("clears", 0));
            }
            s.append("\n 1 wachtrij: zaal ").append(Z11Raid.WACHTRIJ.zaal + 1).append(", gegrepen ").append(Z11Raid.WACHTRIJ.gegrepen);
            s.append("\n 3 kerker: sleutels ").append(Z11Raid.KERKER.sleutels).append("/3, gezien ").append(Z11Raid.KERKER.gezien);
            for (int h = 2; h <= Z11RaidPlekken.HALTES; h++) {
                VadsrijkBaas bb = Arenas.baas(sl, Z11Raid.arenaId(h));
                s.append("\n ").append(h).append(" ").append(Z11Raid.BAZEN[h]).append(": ")
                        .append(bb == null ? "-" : String.format("%.0f/%.0f fase %d", bb.vads(), bb.maxVads(), bb.fase()));
            }
            return zeg(c, s.toString());
        }));
        event.getDispatcher().register(VadsrijkCommando.wortel(b));
    }
}
