package nl.juiced.guhs.feature.guhscape.gevecht;

import java.util.List;
import java.util.concurrent.CompletableFuture;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import nl.juiced.guhs.feature.guhscape.inv.GsInventaris;
import nl.juiced.guhs.feature.guhscape.kern.GsKern;
import nl.juiced.guhs.feature.guhscape.mob.GsGevecht;
import nl.juiced.guhs.feature.guhscape.mob.GsMonsters;
import nl.juiced.guhs.feature.guhscape.skill.GsSkill;
import nl.juiced.guhs.feature.guhscape.skill.GsSkills;
import nl.juiced.guhs.feature.guhscape.skill.GsXp;

/**
 * {@code /guhs guhscape gevecht ...} (operators, for testing):
 * <ul>
 *   <li>{@code testset [melee|boog|magie]}: an empty inventory filled with that set (weapons, armour, food, drinks / bows, arrows,
 *   Pijlenpikker / staves, runes, robes)</li>
 *   <li>{@code stats <skill> <level>}, {@code alles <level>} (all seven combat skills)</li>
 *   <li>{@code heel} (HP, prayer, special full, boosts gone), {@code gebed <punten>}, {@code boeken} (both prayer books)</li>
 *   <li>{@code monsters} (every missing test monster at once), {@code arena} (to the test monsters)</li>
 * </ul>
 */
public final class GsGevechtCommando {
    private static final List<String> SKILLS = List.of("aanvallen", "kracht", "verdediging", "levenspunten", "boogschieten", "magie", "gebed");

    private GsGevechtCommando() {
    }

    public static void register(RegisterCommandsEvent event) {
        LiteralArgumentBuilder<CommandSourceStack> g = Commands.literal("gevecht").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS));
        g.then(Commands.literal("testset").executes(c -> testset(c.getSource().getPlayerOrException(), "melee"))
                .then(Commands.argument("set", StringArgumentType.word()).suggests((c, b) -> voorstel(b, List.of("melee", "boog", "magie")))
                        .executes(c -> testset(c.getSource().getPlayerOrException(), StringArgumentType.getString(c, "set")))));
        g.then(Commands.literal("stats").then(Commands.argument("skill", StringArgumentType.word()).suggests((c, b) -> voorstel(b, SKILLS))
                .then(Commands.argument("level", IntegerArgumentType.integer(1, 99)).executes(c -> {
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    GsSkill s = GsSkill.van(StringArgumentType.getString(c, "skill"));
                    if (s == null) {
                        return zeg(c.getSource(), "Onbekende skill.");
                    }
                    zet(p, s, IntegerArgumentType.getInteger(c, "level"));
                    return zeg(c.getSource(), s.id() + " -> " + GsSkills.level(p, s));
                }))));
        g.then(Commands.literal("alles").then(Commands.argument("level", IntegerArgumentType.integer(1, 99)).executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            int lv = IntegerArgumentType.getInteger(c, "level");
            for (String id : SKILLS) {
                zet(p, GsSkill.van(id), id.equals("levenspunten") ? Math.max(10, lv) : lv);
            }
            return zeg(c.getSource(), "Alle gevechtsskills op " + lv + " (gevechtslevel " + GsSkills.gevechtsLevel(GsSkills.alle(p)) + ").");
        })));
        g.then(Commands.literal("heel").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            GsGevecht.heel(p);
            GsGevechtData d = GsGevechtData.van(p);
            d.gebedPunten = -1;
            d.spec = 1000;
            GsBoosts.wis(p);
            d.vuil = true;
            GsGevechtTick.stuurStaat(p, d);
            return zeg(c.getSource(), "Levenspunten, gebed en speciale aanval vol.");
        }));
        g.then(Commands.literal("gebed").then(Commands.argument("punten", IntegerArgumentType.integer(0, 99)).executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            GsGevechtData d = GsGevechtData.van(p);
            d.gebedPunten = Math.min(GsGebeden.max(p), IntegerArgumentType.getInteger(c, "punten"));
            d.gebedTeller = 0;
            d.vuil = true;
            return zeg(c.getSource(), "Gebedspunten: " + GsGebeden.punten(p));
        })));
        g.then(Commands.literal("boeken").executes(c -> {
            GsGevechtData d = GsGevechtData.van(c.getSource().getPlayerOrException());
            d.boekSchutter = true;
            d.boekHertog = true;
            d.vuil = true;
            return zeg(c.getSource(), "Beide gebedsboekjes gelezen.");
        }));
        g.then(Commands.literal("monsters").executes(c -> {
            ServerLevel level = GsKern.level(c.getSource().getServer());
            if (level == null) {
                return 0;
            }
            int n = 0;
            for (GsMonsters.Spawn s : GsMonsters.alle(level)) {
                long levend = GsMonsters.leden(level, s).stream().filter(b -> b.levend()).count();
                for (long i = levend; i < s.aantal(); i++) {
                    if (GsMonsters.spawn(level, s) != null) {
                        n++;
                    }
                }
            }
            return zeg(c.getSource(), n + " monsters erbij gezet.");
        }));
        g.then(Commands.literal("val").then(Commands.argument("soort", StringArgumentType.word())
                .suggests((c, b) -> voorstel(b, List.of("kip", "rat", "reuzenspin", "distelkobold", "wolf")))
                .executes(c -> {
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    String soort = "gs_" + StringArgumentType.getString(c, "soort");
                    String spreuk = null;
                    net.minecraft.world.entity.Entity e = p.level().getEntities((net.minecraft.world.entity.Entity) null,
                            new net.minecraft.world.phys.AABB(p.blockPosition()).inflate(80), x -> x instanceof nl.juiced.guhs.feature.guhscape.mob.GsMonsterEntity m
                                    && m.gsBrein().levend() && m.gsBrein().soort.id().equals(soort)).stream()
                            .min(java.util.Comparator.comparingDouble(x -> x.distanceToSqr(p))).orElse(null);
                    if (e == null) {
                        return zeg(c.getSource(), "Geen " + soort + " in de buurt.");
                    }
                    nl.juiced.guhs.feature.guhscape.kern.GsTick.vervang(p, new GsSpelerAanval.Vecht(e, spreuk));
                    return 1;
                })
                .then(Commands.argument("spreuk", StringArgumentType.word()).executes(c -> {
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    String soort = "gs_" + StringArgumentType.getString(c, "soort");
                    String spreuk = StringArgumentType.getString(c, "spreuk");
                    net.minecraft.world.entity.Entity e = p.level().getEntities((net.minecraft.world.entity.Entity) null,
                            new net.minecraft.world.phys.AABB(p.blockPosition()).inflate(80), x -> x instanceof nl.juiced.guhs.feature.guhscape.mob.GsMonsterEntity m
                                    && m.gsBrein().levend() && m.gsBrein().soort.id().equals(soort)).stream()
                            .min(java.util.Comparator.comparingDouble(x -> x.distanceToSqr(p))).orElse(null);
                    if (e == null || GsMagie.spreuk(spreuk) == null) {
                        return zeg(c.getSource(), "Geen " + soort + " in de buurt, of geen spreuk " + spreuk + ".");
                    }
                    nl.juiced.guhs.feature.guhscape.kern.GsTick.vervang(p, new GsSpelerAanval.Vecht(e, spreuk));
                    return 1;
                }))));
        g.then(Commands.literal("invoer").then(Commands.argument("soort", StringArgumentType.word())
                .then(Commands.argument("a", IntegerArgumentType.integer(-1)).executes(c -> {
                    GsGevechtTick.voegToe(c.getSource().getPlayerOrException(), StringArgumentType.getString(c, "soort"), IntegerArgumentType.getInteger(c, "a"), 0);
                    return 1;
                }))));
        g.then(Commands.literal("tab").then(Commands.argument("tab", IntegerArgumentType.integer(0, 8))
                .executes(c -> {
                    GsGevechtPayloads.stuur(c.getSource().getPlayerOrException(), new GsGevechtPayloads.Tab(IntegerArgumentType.getInteger(c, "tab"), 0));
                    return 1;
                })
                .then(Commands.argument("extra", IntegerArgumentType.integer(0, 9)).executes(c -> {
                    GsGevechtPayloads.stuur(c.getSource().getPlayerOrException(), new GsGevechtPayloads.Tab(IntegerArgumentType.getInteger(c, "tab"),
                            IntegerArgumentType.getInteger(c, "extra")));
                    return 1;
                }))));
        g.then(Commands.literal("arena").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            ServerLevel level = GsKern.level(c.getSource().getServer());
            if (level == null) {
                return 0;
            }
            nl.juiced.guhs.feature.guhscape.wereld.GsTestgebied.zorg(level);
            return GsKern.zetOp(p, new net.minecraft.core.BlockPos(17, 64, 20)) ? 1 : 0;
        }));
        event.getDispatcher().register(Commands.literal("guhs").then(Commands.literal("guhscape").then(g)));
    }

    private static CompletableFuture<Suggestions> voorstel(SuggestionsBuilder b, List<String> l) {
        for (String s : l) {
            if (s.startsWith(b.getRemainingLowerCase())) {
                b.suggest(s);
            }
        }
        return b.buildFuture();
    }

    static void zet(ServerPlayer p, GsSkill s, int lv) {
        GsSkills.zetXp(p, s, GsXp.xpVoor(lv));
        if (s == GsSkill.LEVENSPUNTEN) {
            GsGevecht.heel(p);
        }
        if (s == GsSkill.GEBED) {
            GsGevechtData.van(p).gebedPunten = -1;
        }
        GsGevechtData.van(p).vuil = true;
    }

    static int testset(ServerPlayer p, String set) {
        GsInventaris.leeg(p);
        switch (set) {
            case "boog" -> {
                geef(p, "gs_gewoon_kortboog", 1);
                geef(p, "gs_eiken_kortboog", 1);
                geef(p, "gs_eiken_langboog", 1);
                geef(p, "gs_brons_pijl", 150);
                geef(p, "gs_ijzer_pijl", 150);
                geef(p, "gs_staal_pijl", 100);
                geef(p, "gs_ijzer_werppijltje", 60);
                geef(p, "gs_pijlenpikker", 1);
                for (String s : new String[] {"kap", "lijfje", "broek", "handschoenen", "laarsjes"}) {
                    geef(p, "gs_leren_" + s, 1);
                }
                eten(p, 8);
            }
            case "magie" -> {
                geef(p, "gs_zuchtstaf", 1);
                geef(p, "gs_staf", 1);
                for (String r : new String[] {"zucht", "plens", "kruimel", "vonk", "pruttel", "groei", "reis", "nacht"}) {
                    geef(p, "gs_" + r + "_rune", 300);
                }
                for (String s : new String[] {"muts", "lijf", "rok"}) {
                    geef(p, "gs_leerlingsgewaad_" + s, 1);
                }
                eten(p, 8);
            }
            default -> {
                for (String s : new String[] {"staal_dolk", "staal_langzwaard", "staal_strijdbijl", "staal_speer", "ijzer_knots", "brons_zwaard",
                        "staal_helm", "staal_borstplaat", "staal_beenplaten", "staal_vierkant_schild"}) {
                    geef(p, "gs_" + s, 1);
                }
                eten(p, 6);
                geef(p, "gs_proefkoekje", 3);
                geef(p, "gs_kracht_drankje_4", 1);
                geef(p, "gs_aanval_drankje_4", 1);
                geef(p, "gs_verdediging_drankje_4", 1);
                geef(p, "gs_gebed_drankje_4", 2);
                geef(p, "gs_botten", 2);
            }
        }
        p.sendSystemMessage(Component.literal("Guhscape: testset " + set + " in je inventaris."));
        return 1;
    }

    private static void eten(ServerPlayer p, int n) {
        geef(p, "gs_proefbrood", n);
    }

    private static void geef(ServerPlayer p, String id, int n) {
        Item item = BuiltInRegistries.ITEM.getOptional(Identifier.fromNamespaceAndPath("guhs", id)).orElse(null);
        if (item == null) {
            p.sendSystemMessage(Component.literal("(" + id + " bestaat nog niet)"));
            return;
        }
        GsInventaris.voegToe(p, new ItemStack(item, n));
    }

    private static int zeg(CommandSourceStack s, String t) {
        s.sendSuccess(() -> Component.literal(t), false);
        return 1;
    }
}
