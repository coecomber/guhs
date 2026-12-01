package nl.juiced.guhs.feature.vadsrijk.zone9.spullen;

import java.util.stream.Stream;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import nl.juiced.guhs.feature.vadsrijk.kern.Vadsrijk;
import nl.juiced.guhs.feature.vadsrijk.kern.VadsrijkCommando;
import nl.juiced.guhs.feature.vadsrijk.kern.scene.RijkScenes;
import nl.juiced.guhs.feature.vadsrijk.npc.QuestMotor;

/**
 * Zone 9 "Het Opengeslagen Boek", slice spullen: the clothes ({@link Z9Kleren}, hats in the wardrobe's own catalogue), the deco blocks
 * ({@link Z9Sier}) and what the closing lines give ({@link Z9Beloningen}, also the five titles). Called from VadsrijkFeature and, for the
 * client, {@code client.Z9SpullenClient}. Quest actions for everyone: {@code z9_leen:<id>:<seconds>}, {@code z9_sier:<id>[:<n>]}.
 * Lang prefix {@code vadsrijk.z9spullen.*}, dev command {@code /guhs vadsrijk z9spullen}.
 */
public final class Z9SpullenRegistry {
    private Z9SpullenRegistry() {
    }

    public static void register(IEventBus modBus) {
        Z9Sier.register(modBus);
        Z9Kleren.registreerHoofd();
        Z9Beloningen.registreer();
        QuestMotor.ACTIES.put("z9_leen", Z9Kleren::actie);
        QuestMotor.ACTIES.put("z9_sier", Z9Beloningen::actie);
        nl.juiced.guhs.world.TikWacht.post("Z9Spullen", e -> {
            if (e.getServer().getTickCount() % 20 != 11) {
                return;
            }
            Z9Kleren.seconde(e.getServer());
            ServerLevel sl = Vadsrijk.level(e.getServer());
            if (sl != null && e.getServer().getTickCount() % 200 == 11) {
                for (ServerPlayer p : sl.players()) {
                    if (!RijkScenes.bezig(p)) {
                        Z9Beloningen.check(p);
                    }
                }
            }
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer p) {
                Z9Kleren.login(p);
            }
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> Z9Kleren.uitgelogd(e.getEntity().getUUID()));
        NeoForge.EVENT_BUS.addListener(Z9SpullenRegistry::commando);
    }

    public static void payloads(PayloadRegistrar registrar) {
        Z9KlerenPayloads.register(registrar);
    }

    private static void commando(RegisterCommandsEvent event) {
        LiteralArgumentBuilder<CommandSourceStack> k = Commands.literal("z9spullen").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS));
        k.then(Commands.literal("alles").executes(c -> {
            Z9Beloningen.alles(c.getSource().getPlayerOrException());
            return zeg(c.getSource(), "Alle zone-9-kleren staan in je Kledingkast (O).");
        }));
        k.then(Commands.literal("sier").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            Z9Sier.ids().forEach(id -> p.getInventory().add(Z9Sier.stapel(id, 16)));
            return zeg(c.getSource(), "Alle zone-9-sierblokken (16 van elk).");
        }));
        k.then(Commands.literal("draag").then(Commands.argument("id", StringArgumentType.word())
                .suggests((c, b) -> SharedSuggestionProvider.suggest(Z9Kleren.STUKKEN.keySet(), b)).executes(c -> {
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    Z9Kleren.Stuk s = Z9Kleren.STUKKEN.get(StringArgumentType.getString(c, "id"));
                    if (s == null || s.plek() == Z9Kleren.Plek.RUG) {
                        return zeg(c.getSource(), "dat stuk is er niet (vleugels: leen)");
                    }
                    Z9Kleren.ontgrendel(p, s.id(), false);
                    boolean aan = !Z9Kleren.keuze(p, s.plek()).equals(s.id());
                    Z9Kleren.kies(p, s.plek().id(), aan ? s.id() : "");
                    return zeg(c.getSource(), s.id() + (aan ? " aan" : " uit"));
                })));
        k.then(Commands.literal("leen").then(Commands.argument("id", StringArgumentType.word())
                .suggests((c, b) -> SharedSuggestionProvider.suggest(Stream.concat(Z9Kleren.STUKKEN.keySet().stream(), Z9Kleren.HOOFD.keySet().stream()), b))
                .then(Commands.argument("seconden", IntegerArgumentType.integer(1, 3600)).executes(c -> {
                    boolean ok = Z9Kleren.leen(c.getSource().getPlayerOrException(), StringArgumentType.getString(c, "id"), IntegerArgumentType.getInteger(c, "seconden"));
                    return zeg(c.getSource(), ok ? "geleend" : "dat stuk is er niet");
                }))));
        k.then(Commands.literal("beloon").executes(c -> {
            Z9Beloningen.check(c.getSource().getPlayerOrException());
            return zeg(c.getSource(), "nagekeken");
        }));
        event.getDispatcher().register(VadsrijkCommando.wortel(k));
    }

    private static int zeg(CommandSourceStack s, String t) {
        s.sendSuccess(() -> Component.literal(t), false);
        return 1;
    }
}
