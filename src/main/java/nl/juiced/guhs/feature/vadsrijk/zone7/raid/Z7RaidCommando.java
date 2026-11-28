package nl.juiced.guhs.feature.vadsrijk.zone7.raid;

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
import nl.juiced.guhs.feature.vadsrijk.zone3.bazen.Z3Doel;

/**
 * Z7-RAID dev commands, {@code /guhs vadsrijk z7raid ...} (gamemaster):
 * bouw | tp &lt;wachtzaal|poort|1..3&gt; | start &lt;n&gt; | verdieping &lt;1..3&gt; | baas &lt;1..3&gt; | wipe | stop | klaar | fase &lt;n&gt; |
 * mech &lt;wat&gt; | loot [baas|zeldzaam] | items | open [dicht] | mo | lampen aan|uit | info
 */
public final class Z7RaidCommando {
    private static final List<String> PLEKKEN = List.of("wachtzaal", "poort", "1", "2", "3");
    private static final List<String> MECH = List.of("springen", "rennen", "rij", "afstand", "stilte", "golf", "plak", "uitzending", "vol", "kleppen", "dempers",
            "wijs", "jij", "lawaai", "blaas", "schrik");

    private Z7RaidCommando() {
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

    private static Z7RaidBaas dichtste(ServerPlayer p) {
        return p.level().getEntitiesOfClass(Z7RaidBaas.class, p.getBoundingBox().inflate(48), b -> !b.geplofd() && b.echteBaas()).stream()
                .min((a, b) -> Double.compare(a.distanceToSqr(p), b.distanceToSqr(p))).orElse(null);
    }

    private static void bouwAlsNodig(ServerLevel sl) {
        if (Z7RaidData.get(sl.getServer()).bouwVersie < Z7RaidBouw.VERSIE) {
            Z7RaidBouw.plaats(sl);
        }
    }

    static void register(RegisterCommandsEvent event) {
        LiteralArgumentBuilder<CommandSourceStack> b = Commands.literal("z7raid");
        b.then(dev("bouw").executes(c -> zeg(c, Z7RaidBouw.plaats(rijk(c)) ? "Wijstoren-binnenkant geplaatst rond " + Z7RaidPlekken.anker().toShortString()
                : "Template ontbreekt (draai tools/vadsrijk/zone7/raid/wijstoren_binnen.py en herbouw).")));
        b.then(dev("tp").then(Commands.argument("waar", StringArgumentType.word()).suggests((c, s) -> SharedSuggestionProvider.suggest(PLEKKEN, s)).executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            String w = StringArgumentType.getString(c, "waar");
            bouwAlsNodig(rijk(c));
            Vec3 v = switch (w) {
                case "poort" -> Vec3.atBottomCenterOf(Z7RaidPlekken.poort()).add(0, 0, 2);
                case "wachtzaal" -> Vec3.atBottomCenterOf(Z7RaidPlekken.midden(0).offset(8, 0, 0));
                default -> Vec3.atBottomCenterOf(Z7RaidPlekken.landing(Math.max(1, Math.min(Z7RaidPlekken.VERDIEPINGEN, Integer.parseInt(w)))));
            };
            Z7Raid.naar(p, v, -90);
            return zeg(c, "Naar " + w + ".");
        })));
        b.then(dev("start").then(Commands.argument("n", IntegerArgumentType.integer(1, 10)).executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            ServerLevel sl = rijk(c);
            bouwAlsNodig(sl);
            Z7Raid.wisAlles();
            int n = IntegerArgumentType.getInteger(c, "n");
            Z7Raid.Groep g = Z7Raid.devStart(sl, p, n);
            return zeg(c, "Wijstoren gestart met " + g.n + " speler(s) (jij + " + (g.n - 1) + " nepguhs): bazen x" + String.format("%.2f", Z7Schaal.factor(g.n))
                    + " Vads, mechanieken " + Z7Schaal.mech(g.n) + ", klep " + Z7Schaal.klepTicks(g.n) / 20 + " s.");
        })));
        b.then(dev("verdieping").then(Commands.argument("k", IntegerArgumentType.integer(1, 3)).executes(c -> {
            ServerLevel sl = rijk(c);
            Z7Raid.Groep g = Z7Raid.groep();
            if (g == null) {
                return zeg(c, "Geen raid bezig: eerst /guhs vadsrijk z7raid start <n>.");
            }
            int k = IntegerArgumentType.getInteger(c, "k");
            for (int i = 0; i < Z7RaidPlekken.VERDIEPINGEN; i++) {
                Z7RaidBouw.poort(sl, i, i >= k || i == 0);
            }
            for (int i = 1; i <= Z7RaidPlekken.VERDIEPINGEN; i++) {
                Arenas.reset(sl.getServer(), Z7Raid.arenaId(i));
            }
            g.verdieping = k;
            g.gevechtStart = -1;
            for (ServerPlayer p : Z7Raid.leden(sl)) {
                Z7Raid.naar(p, Vec3.atBottomCenterOf(Z7RaidPlekken.landing(k)), -90);
            }
            return zeg(c, "Naar verdieping " + k + " (" + Z7Raid.BAZEN[k] + ").");
        })));
        b.then(dev("baas").then(Commands.argument("k", IntegerArgumentType.integer(1, 3)).executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            int k = IntegerArgumentType.getInteger(c, "k");
            bouwAlsNodig(rijk(c));
            Z7Raid.DEV_SPAWN[k] = true;
            Z7Raid.DEV_MEE.add(p.getUUID());
            Arenas.reset(c.getSource().getServer(), Z7Raid.arenaId(k));
            Z7Raid.naar(p, Vec3.atBottomCenterOf(Z7RaidPlekken.landing(k)), -90);
            return zeg(c, "Baas " + Z7Raid.BAZEN[k] + " staat zo klaar zonder groep (schaalt voor 1). Loop de zaal in (creatief vecht mee).");
        })));
        b.then(dev("wipe").executes(c -> {
            Z7Raid.Groep g = Z7Raid.groep();
            if (g == null) {
                return zeg(c, "Geen raid bezig.");
            }
            Z7Raid.wipe(rijk(c), g);
            return zeg(c, "Wipe! Verdieping " + g.verdieping + " is terug bij af (wipes: " + g.wipes + ").");
        }));
        b.then(dev("stop").executes(c -> {
            Z7Raid.stop(rijk(c));
            Z7Raid.wisAlles();
            return zeg(c, "Raid gestopt; de toren is vrij (rij leeg).");
        }));
        b.then(dev("klaar").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            ServerLevel sl = rijk(c);
            bouwAlsNodig(sl);
            Z7Raid.Groep g = Z7Raid.groep();
            if (g == null) {
                g = Z7Raid.devStart(sl, p, 1);
            }
            Z7Raid.naar(p, Vec3.atBottomCenterOf(Z7RaidPlekken.midden(Z7RaidPlekken.VERDIEPINGEN).offset(0, 0, 8)), 180);
            Z7Raid.klaar(sl, g);
            return zeg(c, "Clear! Kisten, Keizersring, Mo's liedje uit de toeters (haak " + Z7RaidHaken.geroepen + "x, rijdier-rol " + Z7RaidHaken.rijdierGevraagd + "x).");
        }));
        b.then(dev("fase").then(Commands.argument("n", IntegerArgumentType.integer(2, 3)).executes(c -> {
            Z7RaidBaas z = dichtste(c.getSource().getPlayerOrException());
            if (z == null) {
                return zeg(c, "Geen raidbaas in de buurt.");
            }
            int n = IntegerArgumentType.getInteger(c, "n");
            double[] f = z instanceof Wijsneus ? new double[] {0.6, 0.25} : z instanceof Omroep ? new double[] {0.66, 0.33} : new double[] {0.5};
            while (z.fase() < n && z.fase() - 1 < f.length && !z.geplofd()) {
                double doel = z.maxVads() * f[z.fase() - 1] - 1;
                if (z.vads() > doel) {
                    z.heal((float) (doel - z.vads()));
                }
                int voor = z.fase();
                z.krijgSchade(1, null);
                if (z.fase() == voor) {
                    break;
                }
            }
            return zeg(c, "Fase nu " + z.fase());
        })));
        b.then(dev("mech").then(Commands.argument("wat", StringArgumentType.word()).suggests((c, s) -> SharedSuggestionProvider.suggest(MECH, s)).executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            ServerLevel sl = rijk(c);
            Z7RaidBaas z = dichtste(p);
            String w = StringArgumentType.getString(c, "wat");
            if (z == null) {
                return zeg(c, "Geen raidbaas in de buurt.");
            }
            int regel = List.of(Posterwand.REGELS).indexOf(w);
            if (z instanceof Posterwand pw) {
                if (regel >= 0) {
                    pw.startRegel(sl, regel);
                } else if (w.equals("golf")) {
                    pw.golf(sl);
                } else if (w.equals("plak")) {
                    pw.plak(sl, p);
                }
            } else if (z instanceof Omroep o) {
                switch (w) {
                    case "uitzending" -> o.uitzending(sl, List.of(p));
                    case "vol" -> o.volleUitzending(sl);
                    case "kleppen" -> o.kleppen().forEach(k -> o.sluit(sl, k));
                    case "dempers" -> o.dempers(sl);
                    default -> {
                    }
                }
            } else if (z instanceof Wijsneus ws) {
                switch (w) {
                    case "wijs" -> ws.wijs(sl, p.position());
                    case "jij" -> ws.wijsMens(sl, p);
                    case "lawaai" -> ws.zetLawaai(sl);
                    case "blaas" -> {
                        for (Z3Doel d : ws.lawaaitoeters()) {
                            if (d.stand() == 2) {
                                ws.blaas(sl, d, p);
                            }
                        }
                    }
                    case "schrik" -> ws.schrik(sl);
                    default -> {
                    }
                }
            }
            return zeg(c, w + " bij " + z.baasId() + ". (Kies uit " + MECH + ")");
        })));
        b.then(dev("loot").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            BaasKist.plaats((ServerLevel) p.level(), p, BlockPos.containing(p.position().add(p.getLookAngle().multiply(2, 0, 2))),
                    Z7RaidLoot.clearKist(p, Z7Raid.groep(), p.getRandom()));
            return zeg(c, "Een raidkist (clear) voor jou.");
        }).then(Commands.literal("baas").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            BaasKist.plaats((ServerLevel) p.level(), p, BlockPos.containing(p.position().add(p.getLookAngle().multiply(2, 0, 2))),
                    Z7RaidLoot.baasKist("posterwand", p, p.getRandom()));
            return zeg(c, "Een kleine baaskist (verdieping 1-2).");
        })).then(Commands.literal("zeldzaam").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            p.getInventory().add(Z7RaidLoot.monocle(p.getRandom()));
            p.getInventory().add(new ItemStack(Z7RaidLoot.KEIZERSRING.get()));
            var a = nl.juiced.guhs.feature.vadsrijk.npc.QuestMotor.ACTIES.get(Z7RaidHaken.RIJDIER_ACTIE);
            if (a != null) {
                a.accept(p, "tandwielspin");
            }
            return zeg(c, "Wijsneus' Monocle, de Keizersring" + (a != null ? " en de Tandwielspin." : " (geen z7_rijdier-actie in deze build: geen Tandwielspin)."));
        })));
        b.then(dev("items").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            for (int i = 0; i < Z7RaidLoot.STUKKEN.size(); i++) {
                p.getInventory().add(Z7RaidLoot.setStuk(i, p.getRandom()));
            }
            for (String id : List.of("z7raid_galmzwaard", "z7raid_omroepboog", "z7raid_stemvorkstaf")) {
                var t = nl.juiced.guhs.feature.vadsrijk.kern.loot.BasisTypes.van(id);
                if (t != null) {
                    p.getInventory().add(nl.juiced.guhs.feature.vadsrijk.kern.loot.Rollen.stack(nl.juiced.guhs.feature.vadsrijk.kern.loot.Rollen.rol(t, 70,
                            nl.juiced.guhs.feature.vadsrijk.kern.loot.Zeldzaamheid.LEGENDARISCH, p.getRandom())));
                }
            }
            p.getInventory().add(new ItemStack(Z7RaidLoot.REPLICA.get()));
            return zeg(c, "De Galmkoper-set, de 3 raidwapens en de Toeterreplica.");
        }));
        b.then(dev("open").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            Z7Raid.actie(p, "open");
            return zeg(c, "De Wijstoren is open voor jou (vlag " + Z7Raid.OPEN_VLAG + ").");
        }).then(Commands.literal("dicht").executes(c -> {
            Z7Raid.actie(c.getSource().getPlayerOrException(), "dicht");
            return zeg(c, "Vlag weg (OP/creatief loopt nog steeds door de deur).");
        })));
        b.then(dev("mo").executes(c -> {
            Z7RaidMo.speel(rijk(c));
            return zeg(c, "De toeters spelen Muzikant Mo's liedje.");
        }));
        b.then(dev("lampen").then(Commands.literal("aan").executes(c -> {
            for (int k = 1; k <= Z7RaidPlekken.VERDIEPINGEN; k++) {
                Z7RaidBouw.lampen(rijk(c), k, true);
            }
            return zeg(c, "Alle lampen aan.");
        })).then(Commands.literal("uit").executes(c -> {
            for (int k = 1; k <= Z7RaidPlekken.VERDIEPINGEN; k++) {
                Z7RaidBouw.lampen(rijk(c), k, false);
            }
            return zeg(c, "Alle lampen uit.");
        })));
        b.then(dev("info").executes(c -> {
            Z7Raid.Groep g = Z7Raid.groep();
            ServerLevel sl = rijk(c);
            ServerPlayer p = c.getSource().getPlayer();
            StringBuilder s = new StringBuilder("Wijstoren: ");
            if (g == null) {
                s.append("vrij");
            } else {
                s.append(g.n).append(" speler(s), verdieping ").append(Math.min(Z7RaidPlekken.VERDIEPINGEN, g.verdieping)).append(g.klaar() ? " (klaar)" : "")
                        .append(", wipes ").append(g.wipes).append(", tijd ").append(Z7Raid.tijd(sl.getGameTime() - g.start)).append(", leden ").append(g.namen.values());
            }
            s.append(". Rij: ").append(Z7Raid.RIJ.size()).append(". Template v").append(Z7RaidData.get(sl.getServer()).bouwVersie).append(", anker ")
                    .append(Z7RaidPlekken.anker().toShortString()).append(", clears ").append(Z7RaidData.get(sl.getServer()).clears);
            if (p != null) {
                s.append(". Jij: open ").append(Z7Raid.open(p)).append(", ringen ").append(Keizersringen.aantal(p)).append(", clears ")
                        .append(Spelers.data(p).extra("z7raid").getIntOr("clears", 0));
            }
            for (int k = 1; k <= Z7RaidPlekken.VERDIEPINGEN; k++) {
                VadsrijkBaas bb = Arenas.baas(sl, Z7Raid.arenaId(k));
                s.append("\n ").append(k).append(" ").append(Z7Raid.BAZEN[k]).append(": ")
                        .append(bb == null ? "-" : String.format("%.0f/%.0f fase %d", bb.vads(), bb.maxVads(), bb.fase()))
                        .append(k < Z7RaidPlekken.VERDIEPINGEN ? (Z7RaidBouw.poortOpen(sl, k) ? ", trap open" : ", trap dicht") : "");
            }
            return zeg(c, s.toString());
        }));
        event.getDispatcher().register(VadsrijkCommando.wortel(b));
    }
}
