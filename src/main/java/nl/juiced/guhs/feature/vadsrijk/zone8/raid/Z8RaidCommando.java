package nl.juiced.guhs.feature.vadsrijk.zone8.raid;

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

/**
 * Z8-RAID commands, {@code /guhs vadsrijk z8raid ...}: {@code verlaat} (everybody: out of the raid); gamemasters: bouw | tp
 * &lt;start|1..6&gt; | start &lt;n&gt; | halte &lt;1..6&gt; | baas &lt;4..6&gt; | wipe | stop | klaar | fase &lt;n&gt; | mech &lt;wat&gt; | elf |
 * loot [baas|zeldzaam] | items | open [dicht] | scenes | info
 */
public final class Z8RaidCommando {
    private static final List<String> PLEKKEN = List.of("start", "1", "2", "3", "4", "5", "6");
    private static final List<String> MECH = List.of("wiel", "klang", "medaille", "brul", "rij", "kanonnen", "draak", "vloer", "onzichtbaar", "wapen", "overgave", "bluf",
            "eerlijk", "pop");

    private Z8RaidCommando() {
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

    private static Z8RaidBaas dichtste(ServerPlayer p) {
        return p.level().getEntitiesOfClass(Z8RaidBaas.class, p.getBoundingBox().inflate(48), b -> !b.geplofd() && b.echteBaas()).stream()
                .min((a, b) -> Double.compare(a.distanceToSqr(p), b.distanceToSqr(p))).orElse(null);
    }

    private static void bouwAlsNodig(ServerLevel sl) {
        if (!Z8RaidBouw.klaar(sl)) {
            Z8RaidBouw.plaats(sl);
        }
    }

    static void register(RegisterCommandsEvent event) {
        LiteralArgumentBuilder<CommandSourceStack> b = Commands.literal("z8raid");
        b.then(Commands.literal("verlaat").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            if (!Z8Raid.verlaat(p)) {
                p.sendSystemMessage(Component.translatable("vadsrijk.z8raid.verlaat.niet").withStyle(net.minecraft.ChatFormatting.GRAY));
            }
            return 1;
        }));
        b.then(dev("bouw").executes(c -> zeg(c, Z8RaidBouw.plaats(rijk(c)) ? "Rijdende Burcht geplaatst rond " + Z8RaidPlekken.anker().toShortString()
                : "Template ontbreekt (draai tools/vadsrijk/zone8/raid/burcht_rijdend.py en herbouw).")));
        b.then(dev("tp").then(Commands.argument("waar", StringArgumentType.word()).suggests((c, s) -> SharedSuggestionProvider.suggest(PLEKKEN, s)).executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            String w = StringArgumentType.getString(c, "waar");
            if (w.equals("start")) {
                Z8Raid.naar(p, Vec3.atBottomCenterOf(Z8RaidPlekken.buiten()), -90);
                return zeg(c, "Bij De Opstelplaats.");
            }
            bouwAlsNodig(rijk(c));
            Z8Raid.DEV_MEE.add(p.getUUID());
            Z8Raid.naar(p, Vec3.atBottomCenterOf(Z8RaidPlekken.landing(Math.max(1, Math.min(Z8RaidPlekken.HALTES, Integer.parseInt(w))))), 90);
            return zeg(c, "Naar halte " + w + " (deel " + Z8RaidPlekken.deel(Integer.parseInt(w)) + ").");
        })));
        b.then(dev("start").then(Commands.argument("n", IntegerArgumentType.integer(1, 10)).executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            ServerLevel sl = rijk(c);
            bouwAlsNodig(sl);
            Z8Raid.stop(sl);
            Z8Raid.wisAlles();
            Z8Raid.Groep g = Z8Raid.devStart(sl, p, IntegerArgumentType.getInteger(c, "n"));
            return zeg(c, "Raid gestart met " + g.n + " speler(s) (jij + " + (g.n - 1) + " nepguhs): bazen x" + String.format("%.2f", Z8Schaal.factor(g.n)) + " Vads, wielen "
                    + Z8Schaal.wielen(g.n) + ", banden " + Z8Schaal.banden(g.n) + ", kanonnen " + Z8Schaal.kanonnen(g.n) + ", ridders " + Z8Schaal.ridders(g.n) + " (nep "
                    + Z8Schaal.nep(g.n) + "), medailles " + Z8Schaal.medailles(g.n) + ".");
        })));
        b.then(dev("halte").then(Commands.argument("k", IntegerArgumentType.integer(1, 6)).executes(c -> {
            ServerLevel sl = rijk(c);
            Z8Raid.Groep g = Z8Raid.groep();
            if (g == null) {
                return zeg(c, "Geen raid bezig: eerst /guhs vadsrijk z8raid start <n>.");
            }
            int k = IntegerArgumentType.getInteger(c, "k");
            Z8Raid.resetAlles(sl);
            for (int h = 2; h < k; h++) {
                Z8RaidBouw.poort(sl, h, false);
            }
            Z8Raid.naarHalte(sl, g, k);
            for (ServerPlayer p : Z8Raid.leden(sl)) {
                Z8Raid.naar(p, Vec3.atBottomCenterOf(Z8RaidPlekken.landing(k)), 90);
            }
            return zeg(c, "Naar halte " + k + " (deel " + Z8RaidPlekken.deel(k) + ").");
        })));
        b.then(dev("baas").then(Commands.argument("k", IntegerArgumentType.integer(4, 6)).executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            int k = IntegerArgumentType.getInteger(c, "k");
            bouwAlsNodig(rijk(c));
            Z8Raid.DEV_SPAWN[k] = true;
            Z8Raid.DEV_MEE.add(p.getUUID());
            Arenas.reset(c.getSource().getServer(), Z8Raid.arenaId(k));
            Z8Raid.naar(p, Vec3.atBottomCenterOf(Z8RaidPlekken.landing(k)), 90);
            return zeg(c, "Baas " + Z8Raid.BAZEN[k] + " staat zo klaar zonder groep (schaalt voor 1). Loop de zaal in (creatief vecht mee).");
        })));
        b.then(dev("wipe").executes(c -> {
            Z8Raid.Groep g = Z8Raid.groep();
            if (g == null) {
                return zeg(c, "Geen raid bezig.");
            }
            Z8Raid.wipe(rijk(c), g);
            return zeg(c, "Wipe! Halte " + g.halte + " is terug bij af (wipes: " + g.wipes + ").");
        }));
        b.then(dev("stop").executes(c -> {
            Z8Raid.stop(rijk(c));
            Z8Raid.wisAlles();
            return zeg(c, "Raid gestopt; de burcht is vrij (rij leeg).");
        }));
        b.then(dev("klaar").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            ServerLevel sl = rijk(c);
            bouwAlsNodig(sl);
            Z8Raid.Groep g = Z8Raid.groep();
            if (g == null) {
                g = Z8Raid.devStart(sl, p, 1);
            }
            Z8Raid.resetAlles(sl);
            Z8Raid.naar(p, Vec3.atBottomCenterOf(Z8RaidPlekken.midden(Z8RaidPlekken.HALTES).offset(0, 0, 8)), 180);
            Z8Raid.klaar(sl, g);
            return zeg(c, "Clear! Kisten, Keizersring, scenes (haak " + Z8RaidHaken.geroepen + "x).");
        }));
        b.then(dev("fase").then(Commands.argument("n", IntegerArgumentType.integer(2, 3)).executes(c -> {
            Z8RaidBaas z = dichtste(c.getSource().getPlayerOrException());
            if (z == null) {
                return zeg(c, "Geen raidbaas in de buurt.");
            }
            int n = IntegerArgumentType.getInteger(c, "n");
            double[] f = z instanceof Brie ? new double[] {0.66, 0.33} : z instanceof Streng ? new double[] {0.6, 0.25} : new double[] {0.5};
            if (z instanceof Brie br) {
                br.zetMedailles(0);
            }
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
            String w = StringArgumentType.getString(c, "wat");
            if (w.equals("wiel")) {
                for (int i : List.copyOf(Z8Raid.ACHTERVOLGING.geel())) {
                    RaidDoel d = Z8Raid.ACHTERVOLGING.wiel(sl, i);
                    if (d != null) {
                        d.krijgSchade(d.maxVads() * 2, p);
                        break;
                    }
                }
                return zeg(c, "Wielen af: " + Z8Raid.ACHTERVOLGING.af() + "/" + Z8Raid.ACHTERVOLGING.nodig());
            }
            Z8RaidBaas z = dichtste(p);
            if (z == null) {
                return zeg(c, "Geen raidbaas in de buurt.");
            }
            if (z instanceof Stempel s) {
                if (w.equals("medaille")) {
                    s.geefMedaille(sl, p);
                } else {
                    s.klang(sl, List.of(0, 2, 4, 6));
                }
            } else if (z instanceof Streng s) {
                if (w.equals("rij")) {
                    s.rij(sl);
                } else {
                    s.brul(sl, 2);
                }
            } else if (z instanceof Brie s) {
                switch (w) {
                    case "bluf" -> s.kondigAan(sl, Brie.Zet.KANONNEN, true);
                    case "eerlijk" -> s.eerlijk(sl, p.getRandom().nextInt(4));
                    case "pop" -> s.zetMasker(!s.masker());
                    default -> {
                        try {
                            s.kondigAan(sl, Brie.Zet.valueOf(w.toUpperCase(java.util.Locale.ROOT)), false);
                        } catch (IllegalArgumentException e) {
                            return zeg(c, "Kies uit " + MECH);
                        }
                    }
                }
            }
            return zeg(c, w + " bij " + z.baasId() + ". (Kies uit " + MECH + ")");
        })));
        b.then(dev("elf").executes(c -> {
            Z8Raid.MACHINEKAMER.elf = true;
            Z8Raid.MACHINEKAMER.elfHelpt(rijk(c));
            return zeg(c, "Nummer Elf helpt.");
        }));
        b.then(dev("loot").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            BaasKist.plaats((ServerLevel) p.level(), p, BlockPos.containing(p.position().add(p.getLookAngle().multiply(2, 0, 2))),
                    Z8RaidLoot.clearKist(p, Z8Raid.groep(), p.getRandom()));
            return zeg(c, "Een raidkist (clear) voor jou.");
        }).then(Commands.literal("baas").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            BaasKist.plaats((ServerLevel) p.level(), p, BlockPos.containing(p.position().add(p.getLookAngle().multiply(2, 0, 2))),
                    Z8RaidLoot.baasKist("stempel", p, p.getRandom()));
            return zeg(c, "Een kleine baaskist (Stempel, Streng).");
        })).then(Commands.literal("zeldzaam").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            p.getInventory().add(Z8RaidLoot.medaille(p.getRandom()));
            p.getInventory().add(new ItemStack(Z8RaidLoot.KEIZERSRING.get()));
            return zeg(c, "Medaille Nummer 413 en de Keizersring.");
        })));
        b.then(dev("items").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            for (int i = 0; i < Z8RaidLoot.STUKKEN.size(); i++) {
                p.getInventory().add(Z8RaidLoot.setStuk(i, p.getRandom()));
            }
            for (String id : List.of("z8raid_kaasmes", "z8raid_plopkanon", "z8raid_vaandelstaf")) {
                var t = nl.juiced.guhs.feature.vadsrijk.kern.loot.BasisTypes.van(id);
                if (t != null) {
                    p.getInventory().add(nl.juiced.guhs.feature.vadsrijk.kern.loot.Rollen.stack(nl.juiced.guhs.feature.vadsrijk.kern.loot.Rollen.rol(t, Z8RaidLoot.LEVEL,
                            nl.juiced.guhs.feature.vadsrijk.kern.loot.Zeldzaamheid.LEGENDARISCH, p.getRandom())));
                }
            }
            p.getInventory().add(new ItemStack(Z8RaidLoot.REPLICA.get()));
            return zeg(c, "De Pronkblik-set, de 3 raidwapens en de Stempelreplica.");
        }));
        b.then(dev("open").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            Z8Raid.actie(p, "open");
            return zeg(c, "De raid is open voor jou (vlag " + Z8Raid.OPEN_VLAG + ").");
        }).then(Commands.literal("dicht").executes(c -> {
            Z8Raid.actie(c.getSource().getPlayerOrException(), "dicht");
            return zeg(c, "Vlag weg (OP/creatief mag nog steeds; zone8_klaar telt ook).");
        })));
        b.then(dev("scenes").executes(c -> {
            Z8RaidNa.begin(c.getSource().getPlayerOrException());
            return zeg(c, "De vier scenes na de clear komen eraan: " + Z8RaidNa.SCENES);
        }));
        b.then(dev("info").executes(c -> {
            Z8Raid.Groep g = Z8Raid.groep();
            ServerLevel sl = rijk(c);
            ServerPlayer p = c.getSource().getPlayer();
            StringBuilder s = new StringBuilder("Rijdende Burcht: ");
            if (g == null) {
                s.append("vrij");
            } else {
                s.append(g.n).append(" speler(s), halte ").append(Math.min(Z8RaidPlekken.HALTES, g.halte)).append(g.klaar() ? " (klaar)" : "").append(", wipes ").append(g.wipes)
                        .append(", tijd ").append(Z8Raid.tijd(sl.getGameTime() - g.start)).append(", leden ").append(g.namen.values());
            }
            s.append(". Rij: ").append(Z8Raid.RIJ.size()).append(". Bouw v").append(Z8RaidData.get(sl.getServer()).bouwVersie).append(", anker ")
                    .append(Z8RaidPlekken.anker().toShortString()).append(", decor ").append(Decorbaan.aantal()).append(", clears ")
                    .append(Z8RaidData.get(sl.getServer()).clears);
            if (p != null) {
                s.append(". Jij: open ").append(Z8Raid.open(p)).append(", clears ").append(Spelers.data(p).extra("z8raid").getIntOr("clears", 0)).append(", plek op de baan ")
                        .append(Math.round(RaidRit.plek(p)));
            }
            for (int h = 4; h <= Z8RaidPlekken.HALTES; h++) {
                VadsrijkBaas bb = Arenas.baas(sl, Z8Raid.arenaId(h));
                s.append("\n ").append(h).append(" ").append(Z8Raid.BAZEN[h]).append(": ")
                        .append(bb == null ? "-" : String.format("%.0f/%.0f fase %d", bb.vads(), bb.maxVads(), bb.fase()));
            }
            return zeg(c, s.toString());
        }));
        event.getDispatcher().register(VadsrijkCommando.wortel(b));
    }
}
