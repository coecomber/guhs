package nl.juiced.guhs.feature.vadsrijk.piep.wezens;

import java.util.Arrays;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import nl.juiced.guhs.feature.vadsrijk.kern.VadsrijkCommando;

/**
 * Dev (op 2): {@code /guhs vadsrijk piepwezens lijst | hier <soort> | alle | weg | plonsje | album lijst|alles|reset|geef <soort> |
 * huisdieren | rijdier}. {@code hier} makes a group of that kind here (works anywhere with its habitat), {@code alle} one of every kind
 * in a row in front of you.
 */
final class PpCommando {
    private PpCommando() {
    }

    private static int zeg(CommandContext<CommandSourceStack> c, String s) {
        c.getSource().sendSuccess(() -> Component.literal(s), false);
        return 1;
    }

    static void register(RegisterCommandsEvent event) {
        LiteralArgumentBuilder<CommandSourceStack> b = Commands.literal("piepwezens").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS));
        b.then(Commands.literal("lijst").executes(c -> {
            StringBuilder sb = new StringBuilder("Paradijsbeestjes: " + PpBewoners.totaal() + " (vaste plekken " + PpBewoners.vast() + "/" + PpBewoners.MAX + ", losse pieps " + PpLosse.aantal() + "/" + PpLosse.MAX + ") in " + PpBewoners.groepen().size()
                    + " groepjes, gemaakt " + PpBewoners.gemaakt + ", weg " + PpBewoners.weg + ".");
            PpBewoners.telling().forEach((s, n) -> sb.append("\n ").append(s.id()).append(": ").append(n));
            ServerPlayer p = c.getSource().getPlayer();
            if (p != null) {
                sb.append("\nJij staat ").append(PpPlaatsen.inBekken(p.getX(), p.getZ()) ? "IN" : "NIET in").append(" het bekken.");
            }
            return zeg(c, sb.toString());
        }));
        b.then(Commands.literal("hier").then(Commands.argument("soort", StringArgumentType.word())
                .suggests((c, s) -> SharedSuggestionProvider.suggest(Arrays.stream(PpSoort.values()).map(PpSoort::id), s))
                .executes(c -> {
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    PpSoort s = PpSoort.van(StringArgumentType.getString(c, "soort"));
                    if (s == null) {
                        c.getSource().sendFailure(Component.literal("Onbekende soort."));
                        return 0;
                    }
                    var g = PpBewoners.maak(p.level(), "dev:" + PpBewoners.gemaakt, s, p.position(), 12, s.zeldzaam() || s == PpSoort.PLONSJE ? 1 : 3, 1f, true);
                    return zeg(c, g == null ? "Geen geschikte plek (water/grond) in de buurt." : "Een groepje " + s.id() + " (" + g.aantal() + ").");
                })));
        b.then(Commands.literal("alle").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            Vec3 voor = Vec3.directionFromRotation(0, p.getYRot()), zij = new Vec3(-voor.z, 0, voor.x);
            int i = 0, n = 0;
            for (PpSoort s : PpSoort.values()) {
                Vec3 v = p.position().add(voor.scale(4 + (i / 9) * 3)).add(zij.scale((i % 9 - 4) * 2));
                PpDier d = PpDier.maak(p.level(), s, v, p.getYRot() + 180, s.variant(p.getRandom()), 1f);
                n += d == null ? 0 : 1;
                i++;
            }
            return zeg(c, n + " beestjes op een rij (blijven staan tot de wereld herlaadt; weg: /kill @e[type=guhs:pp_bewoner] enz.).");
        }));
        b.then(Commands.literal("weg").executes(c -> zeg(c, PpBewoners.alleWeg() + " groepjes weg.")));
        b.then(Commands.literal("plonsje").executes(c -> {
            for (PpBewoners.Groep g : PpBewoners.groepen()) {
                if (g.soort == PpSoort.PLONSJE) {
                    Vec3 v = g.leden.get(0).pos;
                    return zeg(c, String.format("Plonsje: %.0f %.0f %.0f, toestand %d (0 onder, 1 op, 2 boven, 3 nader, 4 duikt), nog %d tikken.", v.x, v.y, v.z,
                            g.leden.get(0).toestand, g.leden.get(0).t));
                }
            }
            return zeg(c, "Er is nu geen Plonsje (kom bij de Plonsjesrots).");
        }));
        LiteralArgumentBuilder<CommandSourceStack> album = Commands.literal("album");
        album.then(Commands.literal("lijst").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            StringBuilder sb = new StringBuilder("Knuffelalbum: " + PpAlbum.aantal(p) + "/" + PpAlbum.TOTAAL + " + " + PpAlbum.aantalZeldzaam(p) + " zeldzaam. Nog niet:");
            PpAlbum.rijen().stream().filter(r -> !PpAlbum.heeft(p, r.id())).forEach(r -> sb.append(' ').append(r.id()));
            return zeg(c, sb.toString());
        }));
        album.then(Commands.literal("alles").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            PpAlbum.rijen().forEach(r -> PpAlbum.geef(p, r.id()));
            return zeg(c, "Album vol.");
        }));
        album.then(Commands.literal("reset").executes(c -> {
            PpAlbum.reset(c.getSource().getPlayerOrException());
            return zeg(c, "Album leeg.");
        }));
        album.then(Commands.literal("geef").then(Commands.argument("soort", StringArgumentType.word())
                .suggests((c, s) -> SharedSuggestionProvider.suggest(PpAlbum.rijen().stream().map(PpAlbum.Rij::id), s))
                .executes(c -> zeg(c, PpAlbum.geef(c.getSource().getPlayerOrException(), StringArgumentType.getString(c, "soort")) ? "Erbij." : "Onbekend, of je had hem al."))));
        b.then(album);
        b.then(Commands.literal("huisdieren").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            PpWezens.HUISDIEREN.keySet().forEach(k -> PpWezens.huisdier(p, k));
            return zeg(c, "De vier paradijs-huisdieren (druk P).");
        }));
        b.then(Commands.literal("rijdier").executes(c -> {
            PpWezens.rijdier(c.getSource().getPlayerOrException(), PpWezens.EENHOORN + "!");
            return zeg(c, "De Pluiseenhoorn (druk N).");
        }));
        event.getDispatcher().register(VadsrijkCommando.wortel(b));
    }
}
