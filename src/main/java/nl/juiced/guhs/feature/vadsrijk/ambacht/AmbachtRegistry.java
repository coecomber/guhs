package nl.juiced.guhs.feature.vadsrijk.ambacht;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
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
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import nl.juiced.guhs.feature.verhaal.Praat;
import nl.juiced.guhs.feature.vadsrijk.ambacht.PlekWereld.Spot;
import nl.juiced.guhs.feature.vadsrijk.economie.EcoUtil;
import nl.juiced.guhs.feature.vadsrijk.economie.Waarde;
import nl.juiced.guhs.feature.vadsrijk.kern.Haken;
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;
import nl.juiced.guhs.feature.vadsrijk.kern.Stat;
import nl.juiced.guhs.feature.vadsrijk.kern.VadsrijkCommando;
import nl.juiced.guhs.feature.vadsrijk.kern.baas.VadsrijkBaas;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.LootBundel;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.LootTabel;
import nl.juiced.guhs.feature.vadsrijk.npc.QuestMotor;

/**
 * Het Vadsrijk "Ambachten" (night round T, slice t-ambacht; VOORSTEL_PROFESSIONS + decisions A1-A3; 1.10.4: 4 instead of 9:
 * Verzamelen, Vissen, Smeden, Koken): professions with their own
 * levels ({@link AmbachtData}, {@link AmbachtXp}), per-player gathering spots in zones 1-3 ({@link Verzamelen}, {@link PlekWereld},
 * {@link AmbachtPlekken}), hives ({@link Imkeren}), food buffs ({@link Eten}), brewing ({@link Brouwsels}), Maatwerk/Meesterwerk
 * ({@link Maatwerk}), the recipes and workshops ({@link Recepten}, {@link Werkplaats}, {@link AmbachtNpcs}), the Bestelbord, the
 * rankings + website export ({@link Ranglijst}) and the Verkenningsboek page + titles ({@link AmbachtBoek}).
 * Commands (op 2): {@code /guhs vadsrijk ambacht ...} (see SPIEK_T_AMBACHT.md).
 */
public final class AmbachtRegistry {
    private AmbachtRegistry() {
    }

    public static void register(IEventBus modBus) {
        // (class init order: every item/component is added to the deferred registers before they are hooked to the bus)
        Materialen.ALLE.size();
        Gemaakt.VADSIGHEID.getId();
        Eten.GERECHTEN.size();
        Brouwsels.DRANKEN.size();
        Maatwerk.SOORTEN.size();
        Materialen.ITEMS.register(modBus);
        Materialen.COMPONENTS.register(modBus);
        Grondstoffen.register(modBus);   // 1.10.4: the real gathering blocks (vr_grondstof_*)
        Maatwerk.basisTypes();
        AmbachtBoek.registreer();
        PlekGids.registreer();   // 1.11.6: the spots you can find (book rows, the tracker's arrow)
        Spelers.EXTRA_STATS.add(Eten::stats);
        Spelers.XP_FACTOR.add(Eten::gevechtXp);
        nl.juiced.guhs.feature.vadsrijk.kern.Schade.VOOR_KLAP.add(Maatwerk::voorKlap);
        Haken.VERSLAGEN.add(AmbachtRegistry::kernDrop);
        QuestMotor.KLIK_VOOR.add(AmbachtNpcs::klik);
        Praat.luister(AmbachtNpcs.SLEUTEL, AmbachtNpcs::antwoord);
        Waarde.EXTRA.add(AmbachtRegistry::waarde);
        NeoForge.EVENT_BUS.addListener((ServerStartedEvent e) -> Ranglijst.koppel(e.getServer()));
        nl.juiced.guhs.world.TikWacht.post("AmbachtRegistry:76", e -> {
            Verzamelen.tick(e.getServer());
            AmbachtNpcs.tick(e.getServer());
            Ranglijst.tick(e.getServer());
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer p) {
                AmbachtData.tag(p);   // 1.10.4: the 9 -> 4 migration (once) before anything reads the slice
                AmbachtData.migreerTitel(p);
                AmbachtData.ingelogd(p);
                Meesterschap.check(p);   // U-AMBACHT2: who reached the cap before the Meesterschort existed
            }
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer p) {
                AmbachtData.uitgelogd(p);
                Ranglijst.bij(p);
                Verzamelen.vergeet(p.getUUID());
                AmbachtSchermen.vergeet(p.getUUID());
                AmbachtNpcs.vergeetSpeler(p.getUUID());
                if (p.level().getServer() != null) {
                    Ranglijst.exporteer(p.level().getServer());
                }
            }
        });
        NeoForge.EVENT_BUS.addListener(AmbachtRegistry::commando);
        nl.juiced.guhs.feature.vadsrijk.web.WebExport.EXTRA_HISCORES.add(Ranglijst::exporteer);
        AmbachtVerhaal.register(modBus);   // 1.10.4: story items/recipes, the craft steps, Meester Knutsel's islet (EilandRegistratie)
        HoogvadsGilde.koppel();   // T-INT: the Hoogvads Ambachtsgilde teachers open the workshops   // T-INT: the ambacht hiscores ride along with s-site's live export
    }

    public static void payloads(PayloadRegistrar registrar) {
        AmbachtPayloads.register(registrar);
    }

    /** 1.10.33 (owner): a boss gives its zone's core 1 in 4 times (was 15 %), an elite a kernsplinter 1 in 10 (was 3 %). */
    public static final double KERN_KANS = 0.25, SPLINTER_KANS = 0.10;
    /** AmbachtData list: the bosses (kill key) whose guaranteed first core this player has had. */
    static final String KERN_BAZEN = "kern_bazen";

    /**
     * Boss cores (Meesterwerk): per helper, by the boss's zone (U-AMBACHT2: zone 4 = Lampionkern, zone 5 = Wolkkern, by where it
     * falls; zones 1-3 by level). 1.10.33: the FIRST time a player defeats a boss the core is certain, after that {@link #KERN_KANS};
     * a boss kill without a core always gives one kernsplinter (5 make a core). Elites: {@link #SPLINTER_KANS} a kernsplinter.
     */
    static void kernDrop(Haken.Verslagen v) {
        boolean baas = v.mob() instanceof VadsrijkBaas;
        if (!baas && !v.mob().elite()) {
            return;
        }
        String kern = kernVoor(v.mob().mobLevel(), v.mob().getX(), v.mob().getY(), v.mob().getZ());
        if (Zone7Haken.zone7Baas(net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(v.mob().getType()).getPath())) {
            kern = Zone7Haken.KERN;   // Z7-ambacht: every zone-7 boss (also the raid's, in its pocket outside the tiles)
        }
        String sleutel = v.mob() instanceof VadsrijkBaas b ? b.killSleutelVoorBuit() : "";
        for (ServerPlayer p : v.helpers()) {
            boolean eerste = baas && !sleutel.isEmpty() && AmbachtData.voegToe(p, KERN_BAZEN, sleutel);
            ItemStack s = buit(baas, eerste, kern, p.getRandom().nextDouble());
            if (!s.isEmpty()) {
                LootBundel.laatVallen(p, v.mob().position().add(0, 0.5, 0), new LootTabel.Resultaat(List.of(s), 0), baas ? 3 : 2);
            }
        }
    }

    /** What one helper gets ({@code worp}: a random number in [0, 1)): pure, for the tests. */
    static ItemStack buit(boolean baas, boolean eersteKeer, String kern, double worp) {
        if (baas) {
            return eersteKeer || worp < KERN_KANS ? new ItemStack(Materialen.KERN.get(kern).get()) : new ItemStack(Materialen.KERNSPLINTER.get());
        }
        return worp < SPLINTER_KANS ? new ItemStack(Materialen.KERNSPLINTER.get()) : ItemStack.EMPTY;
    }

    /** The boss core of a boss at this level and place (zone 5 above zone 4: same x/z, from y 118 up). */
    static String kernVoor(int lv, double x, double y, double z) {
        if (Zone7Haken.inZone7(x, z)) {
            return Zone7Haken.KERN;   // Z7-ambacht: zone 7
        }
        if (nl.juiced.guhs.feature.vadsrijk.indeling.VadsrijkZones.inZone8(x, z)) {
            return Zone7Haken.KERN;   // z8: no core of its own (cap 80): zone 8's bosses give the Raderkern
        }
        if (nl.juiced.guhs.feature.vadsrijk.indeling.VadsrijkZones.inZone9(x, z)) {
            return Zone7Haken.KERN;   // z9: likewise (the Grote Boze Wolf)
        }
        if (nl.juiced.guhs.feature.vadsrijk.indeling.VadsrijkZones.inZone10(x, z) || nl.juiced.guhs.feature.vadsrijk.indeling.VadsrijkZones.inZone11(x, z)) {
            return Zone7Haken.KERN;   // z10: likewise (cap 80, BOUWPLAN10 B1); z11: likewise (BOUWPLAN11 B7)
        }
        if (nl.juiced.guhs.feature.vadsrijk.zone6.wereld.Z6WereldPlekken.inZone6(x, z)) {
            return "sterrenkern";   // 1.10.4: zone 6
        }
        if (nl.juiced.guhs.feature.vadsrijk.zone5.wereld.Z5WereldPlekken.inZone5(x, y, z)) {
            return "wolkkern";
        }
        if (nl.juiced.guhs.feature.vadsrijk.zone4.wezens.Z4WezensPlekken.inZone(x, z)) {
            return "lampionkern";
        }
        return lv <= 20 ? "zwamkern" : lv <= 35 ? "splinterkern" : lv <= 49 ? "wortelkern" : lv <= 55 ? "lampionkern" : "wolkkern";
    }

    /** Shop value of one (economie Waarde.EXTRA): materials by tier and quality, dishes/potions by tier. */
    static long waarde(ItemStack s) {
        Materialen.Materiaal m = Materialen.van(s);
        if (m != null) {
            long[] t = {60, 3, 8, 15, 25, 38, 52};   // (rare, T1..T6)
            return Math.round(t[Math.min(t.length - 1, m.tier())] * (1 + 0.5 * Materialen.kwaliteit(s)));
        }
        if (s.getItem() instanceof Eten.EtenItem e) {
            return 8L * e.gerecht.tier() * e.gerecht.tier();
        }
        if (s.getItem() instanceof Brouwsels.DrankItem d) {
            return 10L * d.drank.tier() * d.drank.tier();
        }
        return 0;
    }

    // ---- commands --------------------------------------------------------------------------------------------------------------

    private static ServerPlayer speler(CommandContext<CommandSourceStack> c) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        return c.getSource().getPlayerOrException();
    }

    private static void zeg(CommandContext<CommandSourceStack> c, String tekst) {
        c.getSource().sendSuccess(() -> Component.literal(tekst), false);
    }

    private static List<String> ambachten() {
        List<String> l = new ArrayList<>();
        for (Ambacht a : Ambacht.values()) {
            l.add(a.id);
        }
        return l;
    }

    private static void commando(RegisterCommandsEvent event) {
        LiteralArgumentBuilder<CommandSourceStack> k = Commands.literal("ambacht").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS));
        k.then(Commands.literal("boek").executes(c -> {
            AmbachtSchermen.boek(speler(c), "overzicht", null);
            return 1;
        }).then(Commands.argument("tab", StringArgumentType.word()).suggests((c, b) -> SharedSuggestionProvider.suggest(AmbachtSchermen.TABS, b)).executes(c -> {
            AmbachtSchermen.boek(speler(c), StringArgumentType.getString(c, "tab"), null);
            return 1;
        })));
        k.then(Commands.literal("werk").then(Commands.argument("ambacht", StringArgumentType.word())
                .suggests((c, b) -> SharedSuggestionProvider.suggest(List.of("smeden", "koken"), b)).executes(c -> {
                    Ambacht a = Ambacht.van(StringArgumentType.getString(c, "ambacht"));
                    if (a != null) {
                        AmbachtSchermen.werkplaats(speler(c), a, null);
                    }
                    return 1;
                }).then(Commands.argument("recept", StringArgumentType.word()).executes(c -> {   // 1.10.24: (dev/autocheck) with a recipe chosen
                    Ambacht a = Ambacht.van(StringArgumentType.getString(c, "ambacht"));
                    if (a != null) {
                        AmbachtSchermen.werkplaats(speler(c), a, null);
                        AmbachtSchermen.stuurWerk(speler(c), a, "", StringArgumentType.getString(c, "recept"));
                    }
                    return 1;
                }))));
        k.then(Commands.literal("level").then(Commands.argument("ambacht", StringArgumentType.word())
                .suggests((c, b) -> SharedSuggestionProvider.suggest(lijstMetAlle(), b))
                .then(Commands.argument("n", IntegerArgumentType.integer(1, 100)).executes(c -> {
                    ServerPlayer p = speler(c);
                    String w = StringArgumentType.getString(c, "ambacht");
                    int n = IntegerArgumentType.getInteger(c, "n");
                    for (Ambacht a : Ambacht.values()) {
                        if (w.equals("alle") || a.id.equals(w)) {
                            AmbachtData.zetLevel(p, a, n);
                        }
                    }
                    Ranglijst.bij(p);
                    zeg(c, "Ambacht " + w + " -> lv " + n);
                    return 1;
                }))));
        k.then(Commands.literal("xp").then(Commands.argument("ambacht", StringArgumentType.word()).suggests((c, b) -> SharedSuggestionProvider.suggest(ambachten(), b))
                .then(Commands.argument("n", IntegerArgumentType.integer(1, 10_000_000)).executes(c -> {
                    Ambacht a = Ambacht.van(StringArgumentType.getString(c, "ambacht"));
                    if (a != null) {
                        AmbachtData.geefXp(speler(c), a, IntegerArgumentType.getInteger(c, "n"), false);
                    }
                    return 1;
                }))));
        k.then(Commands.literal("geef").then(Commands.literal("alles").executes(c -> {
            ServerPlayer p = speler(c);
            for (Materialen.Materiaal m : Materialen.ALLE.values()) {
                MateriaalTas.geef(p, Materialen.stack(m.id(), 1, m.zeldzaam() ? 4 : 16));
            }
            for (String kern : Materialen.KERNEN) {
                EcoUtil.geefOfBewaar(p, new ItemStack(Materialen.KERN.get(kern).get(), 2));
            }
            return 1;
        })).then(Commands.literal("tier").then(Commands.argument("t", IntegerArgumentType.integer(1, AmbachtXp.MAX_TIER)).executes(c -> {
            // U-AMBACHT2: 16 of everything of one tier + the rare ones + its boss core
            ServerPlayer p = speler(c);
            int t = IntegerArgumentType.getInteger(c, "t");
            for (Materialen.Materiaal m : Materialen.ALLE.values()) {
                if (m.tier() == t || m.tier() == 0) {
                    MateriaalTas.geef(p, Materialen.stack(m.id(), 1, m.zeldzaam() ? 4 : 16));
                }
            }
            MateriaalTas.geef(p, Materialen.stack("bijenwas", 1, 8));
            EcoUtil.geefOfBewaar(p, new ItemStack(Materialen.KERN.get(Materialen.KERNEN.get(t - 1)).get(), 2));
            return 1;
        }))).then(Commands.argument("materiaal", StringArgumentType.word()).suggests((c, b) -> SharedSuggestionProvider.suggest(materiaalIds(), b)).executes(c -> {
            MateriaalTas.geef(speler(c), Materialen.stack(StringArgumentType.getString(c, "materiaal"), 0, 16));
            return 1;
        }).then(Commands.argument("kwaliteit", IntegerArgumentType.integer(0, 2)).then(Commands.argument("n", IntegerArgumentType.integer(1, 999)).executes(c -> {
            MateriaalTas.geef(speler(c), Materialen.stack(StringArgumentType.getString(c, "materiaal"), IntegerArgumentType.getInteger(c, "kwaliteit"),
                    IntegerArgumentType.getInteger(c, "n")));
            return 1;
        })))));
        k.then(Commands.literal("korfwissel").executes(c -> {   // (dev/autocheck) the "Korf verplaatsen" window with example hives
            Imkeren.demoWissel(speler(c));
            return 1;
        }));
        k.then(Commands.literal("plekken").executes(c -> {
            ServerPlayer p = speler(c);
            List<Spot> l = Verzamelen.inBuurt(p, 96);
            Grondstoffen gs = Grondstoffen.get(c.getSource().getServer());
            zeg(c, l.size() + " plekken in de buurt (96); echte blokken in de wereld: " + gs.geplaatst() + " " + gs.perSoort()
                    + (gs.wezen() > 0 ? ", " + gs.wezen() + " oude plekken wachten op hun chunk" : ""));
            int n = 0;
            for (Spot s : l) {
                BlockPos pos = Verzamelen.positie(p, s);
                if (n++ < 20) {
                    zeg(c, " " + s.id() + " " + pos.toShortString() + (Verzamelen.beschikbaar(p, s) ? "" : " (leeg)") + (Verzamelen.zeldzaam(p, s) ? " *glinster*" : ""));
                }
            }
            return 1;
        }));
        k.then(Commands.literal("tp").then(Commands.argument("groep", StringArgumentType.word())
                .suggests((c, b) -> SharedSuggestionProvider.suggest(AmbachtPlekken.GROEPEN.stream().map(AmbachtPlekken.Groep::id), b)).executes(c -> {
                    ServerPlayer p = speler(c);
                    AmbachtPlekken.Groep g = AmbachtPlekken.groep(StringArgumentType.getString(c, "groep"));
                    BlockPos a = g == null ? null : g.anker();
                    if (a != null && p.level() instanceof ServerLevel sl) {
                        List<Spot> l = PlekWereld.get(sl.getServer()).bekend(g);
                        BlockPos naar = l != null && !l.isEmpty() ? Verzamelen.positie(p, l.get(0)) : a;
                        p.teleportTo(sl, naar.getX() + 0.5, naar.getY() + 1, naar.getZ() + 0.5, java.util.Set.of(), p.getYRot(), p.getXRot(), false);
                    }
                    return 1;
                })));
        k.then(Commands.literal("zeldzaam").executes(c -> {
            ServerPlayer p = speler(c);
            Spot s = dichtste(p);
            if (s != null) {
                Verzamelen.maakZeldzaam(p, s);
                Verzamelen.sync(p, true);
                zeg(c, s.id() + " glinstert nu");
            }
            return 1;
        }));
        k.then(Commands.literal("vul").executes(c -> {
            ServerPlayer p = speler(c);
            for (Spot s : Verzamelen.inBuurt(p, 128)) {
                Verzamelen.maakVol(p, s);
                if (s.groep().soort() == NodeSoort.KORF && Imkeren.eigen(p, s)) {
                    Imkeren.vul(p, s);
                }
            }
            Verzamelen.sync(p, true);
            return 1;
        }));
        k.then(Commands.literal("oogst").executes(c -> {
            ServerPlayer p = speler(c);
            Spot s = dichtste(p);
            zeg(c, s == null ? "geen plek" : s.id() + ": " + Verzamelen.oogst(p, s.id(), 2, false));
            return 1;
        }));
        // 1.10.12: an admin takes back all hives of a player (a player was stuck at the hive maximum); the rest of the data stays
        k.then(Commands.literal("korven")
                // 1.10.21: list one player's hives, and take back a single hive (the whole set stays the fallback)
                .then(Commands.argument("wie", net.minecraft.commands.arguments.EntityArgument.player()).executes(c -> {
                    ServerPlayer p = net.minecraft.commands.arguments.EntityArgument.getPlayer(c, "wie");
                    List<String> l = Imkeren.lijst(p);
                    zeg(c, p.getGameProfile().name() + " heeft " + l.size() + " korf/korven:");
                    for (String r : l) {
                        zeg(c, " " + r);
                    }
                    return l.size();
                }))
                .then(Commands.literal("weg").then(Commands.argument("speler", net.minecraft.commands.arguments.EntityArgument.player()).executes(c -> {
                    ServerPlayer p = net.minecraft.commands.arguments.EntityArgument.getPlayer(c, "speler");
                    int n = Imkeren.allesWeg(p);
                    zeg(c, n + " korf/korven van " + p.getGameProfile().name() + " weggehaald.");
                    return n;
                }).then(Commands.argument("korf", StringArgumentType.word()).suggests((c, b) -> {
                    try {
                        return SharedSuggestionProvider.suggest(Imkeren.ids(net.minecraft.commands.arguments.EntityArgument.getPlayer(c, "speler")), b);
                    } catch (Exception e) {
                        return b.buildFuture();
                    }
                }).executes(c -> {
                    ServerPlayer p = net.minecraft.commands.arguments.EntityArgument.getPlayer(c, "speler");
                    String id = StringArgumentType.getString(c, "korf");
                    if (!Imkeren.eenWeg(p, id)) {
                        c.getSource().sendFailure(net.minecraft.network.chat.Component.literal(p.getGameProfile().name() + " heeft geen korf " + id
                                + ". Zie: /guhs vadsrijk ambacht korven " + p.getGameProfile().name()));
                        return 0;
                    }
                    zeg(c, "Korf " + id + " van " + p.getGameProfile().name() + " weggehaald (" + Imkeren.ids(p).size() + " over).");
                    return 1;
                })))));
        k.then(Commands.literal("scan").executes(c -> {
            ServerLevel vr = nl.juiced.guhs.feature.vadsrijk.kern.Vadsrijk.level(c.getSource().getServer());
            if (vr != null) {
                Grondstoffen.get(c.getSource().getServer()).allesWeg(vr);   // 1.10.4: the real blocks leave (original blocks back)
            }
            PlekWereld.get(c.getSource().getServer()).vergeet();
            AmbachtNpcs.vergeet();
            zeg(c, "Plekken en werkplaats-guhs worden opnieuw gezocht als je in de buurt komt.");
            return 1;
        }));
        k.then(Commands.literal("eten").then(Commands.argument("id", StringArgumentType.word())
                .suggests((c, b) -> SharedSuggestionProvider.suggest(Eten.GERECHTEN.keySet(), b)).executes(c -> {
                    Eten.Gerecht g = Eten.GERECHTEN.get(StringArgumentType.getString(c, "id"));
                    if (g != null) {
                        Eten.eet(speler(c), g, 100);
                    }
                    return 1;
                })));
        k.then(Commands.literal("uitgerust").then(Commands.argument("seconden", IntegerArgumentType.integer(0, 7200)).executes(c -> {
            AmbachtData.zetUitgerust(speler(c), IntegerArgumentType.getInteger(c, "seconden"));
            return 1;
        })));
        k.then(Commands.literal("bestel").executes(c -> {
            AmbachtSchermen.boek(speler(c), "bestel", null);
            return 1;
        }).then(Commands.literal("nieuw").executes(c -> {
            AmbachtData.tag(speler(c)).remove("bestel");
            AmbachtSchermen.boek(speler(c), "bestel", null);
            return 1;
        })).then(Commands.literal("klaar").then(Commands.argument("slot", IntegerArgumentType.integer(0, 2)).executes(c -> {
            ServerPlayer p = speler(c);
            int s = IntegerArgumentType.getInteger(c, "slot");
            var t = Bestelbord.vandaag(p).copy();
            int[] v = Bestelbord.getallen(t, "voortgang");
            v[s] = 999;
            t.putIntArray("voortgang", v);
            AmbachtData.tag(p).put("bestel", t);
            Bestelbord.Bestelling b = Bestelbord.POOL.get(Bestelbord.ids(p).get(s));
            if (b != null && b.soort().equals("breng")) {
                String w = b.wat();
                ItemStack st = w.startsWith("eten:") ? new ItemStack(Eten.ITEM.get(w.substring(5)).get(), b.aantal())
                        : w.startsWith("drank:") ? new ItemStack(Brouwsels.ITEM.get(w.substring(6)).get(), b.aantal()) : Materialen.stack(w, 0, b.aantal());
                EcoUtil.geefOfBewaar(p, st);
            }
            return 1;
        }))).then(Commands.literal("week").executes(c -> {
            ServerPlayer p = speler(c);
            var t = Bestelbord.vandaag(p).copy();
            t.putInt("weekN", Bestelbord.WEEKDOEL - 1);
            AmbachtData.tag(p).put("bestel", t);
            zeg(c, "Nog 1 bestelling tot de weekkist.");
            return 1;
        })));
        k.then(Commands.literal("verhaal").then(Commands.argument("ambacht", StringArgumentType.word()).suggests((c, b) -> SharedSuggestionProvider.suggest(ambachten(), b))
                .then(Commands.argument("stap", IntegerArgumentType.integer(0, AmbachtNpcs.VERHAAL_LEVELS.length)).executes(c -> {
                    Ambacht a = Ambacht.van(StringArgumentType.getString(c, "ambacht"));
                    if (a != null) {
                        AmbachtData.zetVerhaal(speler(c), a, IntegerArgumentType.getInteger(c, "stap"));
                    }
                    return 1;
                }))));
        k.then(Commands.literal("npc").then(Commands.argument("id", StringArgumentType.word()).suggests((c, b) -> SharedSuggestionProvider.suggest(AmbachtNpcs.ids(), b))
                .executes(c -> {
                    AmbachtPlekken.Werkplaats w = AmbachtPlekken.werkplaats(StringArgumentType.getString(c, "id"));
                    if (w != null) {
                        AmbachtNpcs.praat(speler(c), null, w);
                    }
                    return 1;
                })));
        k.then(Commands.literal("npcs").executes(c -> {
            for (String id : AmbachtNpcs.ids()) {
                BlockPos p = AmbachtNpcs.waar(id);
                zeg(c, " " + id + ": " + (p == null ? "(nog niet geplaatst: kom in de buurt van de hub)" : p.toShortString()));
            }
            return 1;
        }));
        k.then(Commands.literal("tpnpc").then(Commands.argument("id", StringArgumentType.word()).suggests((c, b) -> SharedSuggestionProvider.suggest(AmbachtNpcs.ids(), b))
                .executes(c -> {
                    ServerPlayer p = speler(c);
                    String id = StringArgumentType.getString(c, "id");
                    BlockPos pos = AmbachtNpcs.waar(id);
                    AmbachtPlekken.Werkplaats w = AmbachtPlekken.werkplaats(id);
                    if (pos == null && w != null) {
                        pos = w.anker();
                    }
                    if (pos != null && p.level() instanceof ServerLevel sl) {
                        p.teleportTo(sl, pos.getX() + 0.5, pos.getY(), pos.getZ() + 2.5, java.util.Set.of(), 180, 0, false);
                    }
                    return 1;
                })));
        k.then(Commands.literal("maatwerk").then(Commands.argument("soort", StringArgumentType.word())
                .suggests((c, b) -> SharedSuggestionProvider.suggest(Maatwerk.SOORTEN.keySet(), b))
                .then(Commands.argument("tier", IntegerArgumentType.integer(1, AmbachtXp.MAX_TIER)).executes(c -> {
                    ServerPlayer p = speler(c);
                    Maatwerk.Soort s = Maatwerk.SOORTEN.get(StringArgumentType.getString(c, "soort"));
                    if (s != null) {
                        boolean m = s.slot().sieraad();
                        EcoUtil.geefOfBewaar(p, Maatwerk.maak(s, IntegerArgumentType.getInteger(c, "tier"), List.of(Stat.KRITIEK, Stat.KRACHT, Stat.VADS), 100,
                                p.getGameProfile().name(), m ? Maatwerk.Eigenschap.BAZEN : null, p.getRandom()));
                    }
                    return 1;
                }))));
        k.then(Commands.literal("kist").executes(c -> {
            EcoUtil.geefOfBewaar(speler(c), new ItemStack(Materialen.AMBACHTSKIST.get()));
            return 1;
        }));
        k.then(Commands.literal("export").executes(c -> {
            nl.juiced.guhs.feature.vadsrijk.web.WebExport.nu(c.getSource().getServer());   // T-INT: everything live once, incl. the ambacht lists
            Path map = Ranglijst.map(c.getSource().getServer());
            Path recepten = map.getParent().resolve("ambachten_recepten.json");
            try {
                Files.createDirectories(map.getParent());
                Files.writeString(recepten, receptenJson(), StandardCharsets.UTF_8);
            } catch (java.io.IOException e) {
                zeg(c, "Kon recepten niet schrijven: " + e);
            }
            zeg(c, "Ranglijsten -> " + map.toAbsolutePath() + ", recepten -> " + recepten.toAbsolutePath());
            return 1;
        }));
        // ---- U-AMBACHT2 -----------------------------------------------------------------------------------------------------------
        k.then(Commands.literal("penningen").executes(c -> {
            zeg(c, "Knutselpenningen: " + Knutselwinkel.penningen(speler(c)));
            return 1;
        }).then(Commands.argument("n", IntegerArgumentType.integer(0, 100000)).executes(c -> {
            Knutselwinkel.zet(speler(c), IntegerArgumentType.getInteger(c, "n"));
            AmbachtSchermen.boek(speler(c), "winkel", null);
            return 1;
        })));
        k.then(Commands.literal("winkel").executes(c -> {
            AmbachtSchermen.boek(speler(c), "winkel", null);
            return 1;
        }));
        k.then(Commands.literal("opdracht").executes(c -> {
            AmbachtSchermen.boek(speler(c), "opdracht", null);
            return 1;
        }).then(Commands.literal("nep").then(Commands.argument("recept", StringArgumentType.word())
                .suggests((c, b) -> SharedSuggestionProvider.suggest(Opdrachten.vraagbaar().stream().map(Recepten.Recept::id), b))
                .executes(c -> {
                    // a test order from a made-up asker (to try delivering alone); its escrow is free
                    zeg(c, Opdrachten.nep(c.getSource().getServer(), StringArgumentType.getString(c, "recept")));
                    AmbachtSchermen.boek(speler(c), "opdracht", null);
                    return 1;
                }))));
        k.then(Commands.literal("gilde").then(Commands.argument("ambacht", StringArgumentType.word()).suggests((c, b) -> SharedSuggestionProvider.suggest(ambachten(), b))
                .executes(c -> {
                    Ambacht a = Ambacht.van(StringArgumentType.getString(c, "ambacht"));
                    if (a != null) {
                        ServerPlayer p = speler(c);
                        if (AmbachtData.verhaal(p, a) < AmbachtNpcs.VERHAAL_LEVELS.length) {
                            AmbachtData.zetVerhaal(p, a, AmbachtNpcs.VERHAAL_LEVELS.length);
                        }
                        HoogvadsGilde.verhaal(p, a.verzamel ? "z5_gildemeester" : "z5_leermeester_" + a.id, List.of(a));
                    }
                    return 1;
                })));
        k.then(Commands.literal("meester").then(Commands.argument("ambacht", StringArgumentType.word()).suggests((c, b) -> SharedSuggestionProvider.suggest(ambachten(), b))
                .executes(c -> {
                    Ambacht a = Ambacht.van(StringArgumentType.getString(c, "ambacht"));
                    if (a != null) {
                        ServerPlayer p = speler(c);
                        AmbachtData.zetLevel(p, a, AmbachtXp.CAP - 1);
                        AmbachtData.geefXp(p, a, AmbachtXp.xpVoor(AmbachtXp.CAP - 1), false);   // (a real level-up: the Meester moment)
                    }
                    return 1;
                })));
        // 1.11 dev: the Meesterproeven of an ambacht: show, all but one step done (the next one finishes it), or forgotten
        k.then(Commands.literal("proeven").then(Commands.argument("ambacht", StringArgumentType.word())
                .suggests((c, b) -> SharedSuggestionProvider.suggest(ambachten(), b)).executes(c -> proeven(c, "")).then(Commands.argument("wat", StringArgumentType.word())
                        .suggests((c, b) -> SharedSuggestionProvider.suggest(List.of("bijna", "klaar", "reset"), b))
                        .executes(c -> proeven(c, StringArgumentType.getString(c, "wat"))))));
        // 1.11 dev: every continent group with its own level
        k.then(Commands.literal("niveaus").executes(c -> {
            AmbachtPlekken.GROEPEN.stream().filter(AmbachtPlekken.Groep::eigenLevel).sorted(java.util.Comparator.comparingInt(AmbachtPlekken.Groep::level))
                    .forEach(g -> zeg(c, " " + g.level() + " " + g.ambacht().id + " " + g.id()));
            return 1;
        }));
        k.then(Commands.literal("reset").executes(c -> {
            ServerPlayer p = speler(c);
            AmbachtData.reset(p);
            Verzamelen.vergeet(p.getUUID());
            zeg(c, "Ambachten van " + p.getGameProfile().name() + " gewist.");
            return 1;
        }));
        event.getDispatcher().register(VadsrijkCommando.wortel(k));
    }

    private static int proeven(com.mojang.brigadier.context.CommandContext<CommandSourceStack> c, String wat) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        Ambacht a = Ambacht.van(StringArgumentType.getString(c, "ambacht"));
        if (a == null) {
            return 0;
        }
        ServerPlayer p = speler(c);
        for (Meesterproeven.Proef pr : Meesterproeven.van(a)) {
            if (!wat.isEmpty()) {
                Meesterproeven.zet(p, pr, wat.equals("reset") ? 0 : wat.equals("klaar") ? pr.doel() : pr.doel() - 1);
            }
            zeg(c, " " + pr.id() + " " + Meesterproeven.stand(p, pr) + "/" + pr.doel());
        }
        zeg(c, "Proeven van " + a.id + (Meesterproeven.open(p, a) ? " tellen nu" : " tellen nog niet (niveau " + AmbachtXp.CAP_ZONE7 + " en zone 7 open)"));
        return 1;
    }

    private static List<String> lijstMetAlle() {
        List<String> l = ambachten();
        l.add("alle");
        return l;
    }

    private static List<String> materiaalIds() {
        List<String> l = new ArrayList<>(Materialen.ALLE.keySet());
        l.addAll(Materialen.KERNEN);
        l.add("kernsplinter");
        return l;
    }

    @javax.annotation.Nullable
    static Spot dichtste(ServerPlayer p) {
        Spot beste = null;
        double bd = Double.MAX_VALUE;
        for (Spot s : Verzamelen.inBuurt(p, 96)) {
            double d = Verzamelen.positie(p, s).distSqr(p.blockPosition());
            if (d < bd) {
                bd = d;
                beste = s;
            }
        }
        return beste;
    }

    /** The recipes as JSON (website, VOORSTEL_WEBSITE §5.3: "ambachtsrecepten"). */
    static String receptenJson() {
        JsonArray l = new JsonArray();
        for (Recepten.Recept r : Recepten.ALLE.values()) {
            JsonObject o = new JsonObject();
            o.addProperty("id", r.id());
            o.addProperty("ambacht", r.ambacht().id);
            o.addProperty("level", r.level());
            o.addProperty("tier", r.tier());
            o.addProperty("uit", r.uit());
            o.addProperty("aantal", r.aantal());
            JsonArray in = new JsonArray();
            for (Recepten.Ingredient i : r.in()) {
                JsonObject x = new JsonObject();
                JsonArray opties = new JsonArray();
                i.opties().forEach(opties::add);
                x.add("opties", opties);
                x.addProperty("aantal", i.aantal());
                in.add(x);
            }
            o.add("in", in);
            l.add(o);
        }
        return new GsonBuilder().setPrettyPrinting().create().toJson(l);
    }
}
