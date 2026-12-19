package nl.juiced.guhs.feature.guhscape.ui;

import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.SuggestionProvider;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import nl.juiced.guhs.feature.guhscape.bericht.GsBericht;
import nl.juiced.guhs.feature.guhscape.inv.GsInventaris;
import nl.juiced.guhs.feature.guhscape.skill.GsSkill;
import nl.juiced.guhs.feature.guhscape.skill.GsSkills;

/**
 * Guhscape ui dev commands (ops), under kern's {@code /guhs guhscape} (Brigadier merges both registrations):
 * <ul>
 *   <li>{@code /guhs guhscape uitest [aan|uit]}: the interface OUTSIDE the dimension (to test the ui alone; the client key F6 does
 *   the same); switching on fills a demo inventory, some XP and a few messages when the inventory is empty;</li>
 *   <li>{@code /guhs guhscape xp <skill> <xp>}: give base XP (x RATE, with drop + level-up message);</li>
 *   <li>{@code /guhs guhscape inv vol|leeg|demo}: a full inventory (test "Je inventaris is vol."), empty, or the demo items;</li>
 *   <li>{@code /guhs guhscape skills reset}.</li>
 * </ul>
 */
final class GsUiCommando {
    private static final SuggestionProvider<CommandSourceStack> SKILLS = (c, b) -> {
        java.util.List<String> l = new java.util.ArrayList<>();
        for (GsSkill s : GsSkill.values()) {
            l.add(s.id());
        }
        return SharedSuggestionProvider.suggest(l, b);
    };

    private GsUiCommando() {
    }

    static void register(RegisterCommandsEvent event) {
        LiteralArgumentBuilder<CommandSourceStack> g = Commands.literal("guhscape");   // (no permission here: Brigadier drops it when it merges the node; every child has its own)
        g.then(Commands.literal("uitest").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS)).executes(c -> test(c, true))
                .then(Commands.literal("aan").executes(c -> test(c, true)))
                .then(Commands.literal("uit").executes(c -> test(c, false))));
        g.then(Commands.literal("xp").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS)).then(Commands.argument("skill", StringArgumentType.word()).suggests(SKILLS)
                .then(Commands.argument("xp", DoubleArgumentType.doubleArg(0.1, 1_000_000)).executes(GsUiCommando::xp))));
        g.then(Commands.literal("inv").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                .then(Commands.literal("vol").executes(c -> {
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    while (GsInventaris.heeftRuimte(p)) {
                        GsInventaris.voegToe(p, new ItemStack(Items.OAK_LOG));
                    }
                    GsInventaris.voegToe(p, new ItemStack(Items.OAK_LOG));   // one more: "Je inventaris is vol."
                    return 1;
                }))
                .then(Commands.literal("leeg").executes(c -> {
                    GsInventaris.leeg(c.getSource().getPlayerOrException());
                    return 1;
                }))
                .then(Commands.literal("demo").executes(c -> {
                    demo(c.getSource().getPlayerOrException());
                    return 1;
                })));
        g.then(Commands.literal("skills").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS)).then(Commands.literal("reset").executes(c -> {
            GsSkills.reset(c.getSource().getPlayerOrException());
            return 1;
        })));
        event.getDispatcher().register(Commands.literal("guhs").then(g));
    }

    private static int test(CommandContext<CommandSourceStack> c, boolean aan) throws CommandSyntaxException {
        ServerPlayer p = c.getSource().getPlayerOrException();
        GsUiPayloads.stuur(p, new GsUiPayloads.UiTest(aan));
        if (aan) {
            if (GsInventaris.vrijeVakken(p) == GsInventaris.VAKKEN) {
                demo(p);
            }
            GsUiFeature.syncAlles(p);
            GsBericht.stuur(p, "guhscape.bericht.welkom");
            GsBericht.stuur(p, "guhscape.bericht.uitest");
        }
        return 1;
    }

    /** The demo: a few POC items and some XP so every tab has something to show. */
    static void demo(ServerPlayer p) {
        GsInventaris.leeg(p);
        GsInventaris.voegToe(p, new ItemStack(Items.IRON_AXE));
        GsInventaris.voegToe(p, new ItemStack(Items.OAK_LOG, 4));
        GsInventaris.voegToe(p, new ItemStack(Items.FEATHER, 137));
        GsInventaris.voegToe(p, new ItemStack(Items.CHICKEN, 2));
        GsInventaris.voegToe(p, new ItemStack(Items.COOKED_CHICKEN));
        GsInventaris.voegToe(p, new ItemStack(Items.BONE, 3));
        GsInventaris.voegToe(p, new ItemStack(nl.juiced.guhs.feature.guhscape.skill.dorp.DorpItems.munten(), 25));
        if (GsSkills.xp(p, GsSkill.HOUTHAKKEN) == 0) {
            GsSkills.zetXp(p, GsSkill.HOUTHAKKEN, 1_300);
            GsSkills.zetXp(p, GsSkill.AANVALLEN, 420);
            GsSkills.zetXp(p, GsSkill.KRACHT, 380);
            GsSkills.zetXp(p, GsSkill.VERDEDIGING, 150);
            GsSkills.zetXp(p, GsSkill.LEVENSPUNTEN, 1_250);
            GsSkills.zetXp(p, GsSkill.VUURMAKEN, 90);
            GsSkills.zetXp(p, GsSkill.KOKEN, 600);
            GsSkills.zetXp(p, GsSkill.VISSEN, 9_995_590);
        }
    }

    private static int xp(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        ServerPlayer p = c.getSource().getPlayerOrException();
        GsSkill s = GsSkill.van(StringArgumentType.getString(c, "skill"));
        if (s == null) {
            c.getSource().sendFailure(Component.literal("Onbekende skill."));
            return 0;
        }
        GsSkills.geefXp(p, s, DoubleArgumentType.getDouble(c, "xp"));
        return 1;
    }
}
