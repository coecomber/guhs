package nl.juiced.guhs.feature.vadsrijk.zone7.stad;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;

import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.EntityMountEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.feature.vadsrijk.kern.Vadsrijk;
import nl.juiced.guhs.feature.vadsrijk.kern.VadsrijkCommando;
import nl.juiced.guhs.feature.vadsrijk.npc.QuestMotor;

/**
 * Z7-STAD (zone 7 Vadswatt, slice "stad"): the city comes alive, per player. Contract: guhs_vw_tools/Z7_CONTRACT.md, ids in
 * Z7_IDS.md section "stad". Design: VASTELAND_REVAMP ronde 5, 8, 10, 13, 14-17 ("Oplichten half + vol", "Bron per wijk", "Vadsklok
 * Zuidpoort").
 * <ul>
 *   <li>Quest actions (verhaal calls them): {@code z7_stad:brug | poortwachter | tram | klok | puzzel_<wijk>} and
 *   {@code z7_licht:<ambacht|haven|uitvinder|station|platteland|vol>}.</li>
 *   <li>Per player state {@link StadData} (saved with the player), sent to the client ({@link StadPayloads.Staat}); the client
 *   draws it: deco {@code aan} per ward (half / vol), the machines frozen or running, the Bubbelbatterij towers, the clock, the
 *   Poortwachter, the parade, the tram cabins ({@code zone7.stad.client.StadClient}).</li>
 *   <li>Ward puzzles {@link StadPuzzels} (consoles {@link StadPlekken}), the tram {@link Tram} + {@link TramCabine}, the scenes
 *   {@link StadScenes}.</li>
 * </ul>
 * Dev: {@code /guhs vadsrijk z7stad licht <wijk|vol|uit> | puzzel <wijk> [los] | tram [aan|rit|<halte>] | brug | poortwachter | klok
 * | parade | plekken | status | reset}.
 */
public final class Z7Stad {
    public static final String K = "vadsrijk.z7stad.";

    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES = DeferredRegister.create(Registries.ENTITY_TYPE, Guhs.MODID);
    public static final DeferredHolder<EntityType<?>, EntityType<TramCabine>> CABINE = ENTITY_TYPES.register("vw_tramcabine",
            () -> EntityType.Builder.<TramCabine>of(TramCabine::new, MobCategory.MISC).sized(1.4f, 1.2f).noSummon().fireImmune()
                    .clientTrackingRange(12).updateInterval(20)
                    .build(ResourceKey.create(Registries.ENTITY_TYPE, Guhs.id("vw_tramcabine"))));

    private Z7Stad() {
    }

    public static void register(IEventBus modBus) {
        ENTITY_TYPES.register(modBus);
        modBus.addListener((RegisterPayloadHandlersEvent e) -> StadPayloads.registreer(e.registrar("1")));
        acties();
        StadPuzzels.init();
        Tram.init();
        StadPlekken.register();
        NeoForge.EVENT_BUS.addListener(Z7Stad::commandos);
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer p) {
                StadData.sync(p);
            }
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerChangedDimensionEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer p) {
                StadData.sync(p);
            }
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer p) {
                StadScenes.uitgelogd(p);
                Tram.uitgelogd(p);
                StadPuzzels.vergeet(p);
            }
        });
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post e) -> StadScenes.tik(e.getServer()));
        NeoForge.EVENT_BUS.addListener(Z7Stad::klik);
        NeoForge.EVENT_BUS.addListener((EntityMountEvent e) -> {
            if (e.isDismounting() && !e.getLevel().isClientSide() && e.getEntityBeingMounted() instanceof TramCabine
                    && !Tram.magUitstappen(e.getEntityMounting(), e.getEntityBeingMounted())) {
                e.setCanceled(true);
            }
        });
    }

    // ---- quest actions ----------------------------------------------------------------------------------------------------------

    private static void acties() {
        QuestMotor.ACTIES.put("z7_stad", Z7Stad::stad);
        QuestMotor.ACTIES.put("z7_licht", Z7Stad::licht);
    }

    /** {@code z7_stad:<arg>}. */
    static void stad(ServerPlayer p, String arg) {
        switch (arg) {
            case "brug" -> StadScenes.brug(p);
            case "poortwachter" -> {
                StadData.zetVlag(p, "poortwachter", true);
                p.sendSystemMessage(Component.translatable(K + "poortwachter.chat").withStyle(ChatFormatting.GOLD));
            }
            case "tram" -> {
                StadData.zetVlag(p, "tram", true);
                p.sendSystemMessage(Component.translatable(K + "tram.chat.aan").withStyle(ChatFormatting.LIGHT_PURPLE));
                StadScenes.geluid(p, SoundEvents.BELL_BLOCK, 0.8f, 1.6f);
            }
            case "klok" -> {
                StadData.zetVlag(p, "klok", true);
                p.sendSystemMessage(Component.translatable(K + "klok.chat").withStyle(ChatFormatting.GOLD));
                StadScenes.geluid(p, SoundEvents.BELL_BLOCK, 1f, 0.6f);
            }
            default -> {
                if (arg.startsWith("puzzel_")) {
                    String w = arg.substring("puzzel_".length());
                    StadPuzzels.open(p, w, StadPlekken.waar(p.level().getServer(), "puzzel_" + w));
                }
            }
        }
    }

    /** {@code z7_licht:<wijk|vol|uit>}. */
    static void licht(ServerPlayer p, String arg) {
        if (arg.equals("vol")) {
            StadScenes.ontwaak(p);
            return;
        }
        if (arg.equals("uit")) {
            StadData.wis(p);
            return;
        }
        int w = Z7Wijken.index(arg);
        if (w < 0) {
            return;
        }
        boolean nieuw = StadData.licht(p, w) == 0;
        StadData.zetLicht(p, w, Z7Wijken.HALF);
        if (nieuw) {
            StadScenes.wijkLicht(p, w);
        }
    }

    // ---- clicks -----------------------------------------------------------------------------------------------------------------

    private static void klik(PlayerInteractEvent.RightClickBlock e) {
        if (e.getLevel().isClientSide() || !(e.getEntity() instanceof ServerPlayer p) || !(e.getLevel() instanceof ServerLevel sl)
                || e.getHand() != net.minecraft.world.InteractionHand.MAIN_HAND || !Vadsrijk.in(sl)) {
            return;
        }
        String wat = StadPlekken.wat(sl, e.getPos(), sl.getBlockState(e.getPos()));
        if (wat == null) {
            return;
        }
        e.setCanceled(true);
        e.setCancellationResult(InteractionResult.SUCCESS);
        if (wat.startsWith("puzzel_")) {
            StadPuzzels.open(p, wat.substring("puzzel_".length()), e.getPos());
        } else if (wat.startsWith("halte_")) {
            Tram.halte(p, wat.substring("halte_".length()));
        }
    }

    // ---- dev commands -----------------------------------------------------------------------------------------------------------

    private static final java.util.List<String> LICHT = java.util.List.of("ambacht", "haven", "uitvinder", "station", "platteland", "vol", "uit");

    private static void commandos(RegisterCommandsEvent event) {
        LiteralArgumentBuilder<CommandSourceStack> z = Commands.literal("z7stad").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS));
        z.then(Commands.literal("licht").then(Commands.argument("wijk", StringArgumentType.word())
                .suggests((c, b) -> SharedSuggestionProvider.suggest(LICHT, b))
                .executes(c -> {
                    String w = StringArgumentType.getString(c, "wijk");
                    licht(c.getSource().getPlayerOrException(), w);
                    return ok(c, "licht", w);
                })));
        z.then(Commands.literal("puzzel").then(Commands.argument("wijk", StringArgumentType.word())
                .suggests((c, b) -> SharedSuggestionProvider.suggest(Z7Wijken.WIJKEN, b))
                .executes(c -> {
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    stad(p, "puzzel_" + StringArgumentType.getString(c, "wijk"));
                    return 1;
                })
                .then(Commands.literal("los").executes(c -> {
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    String w = StringArgumentType.getString(c, "wijk");
                    StadPuzzels.open(p, w, null);
                    return StadPuzzels.losOp(p) ? ok(c, "puzzel.los", w) : 0;
                }))));
        z.then(Commands.literal("tram").executes(c -> {
                    stad(c.getSource().getPlayerOrException(), "tram");
                    return ok(c, "tram", "");
                })
                .then(Commands.argument("waar", StringArgumentType.word())
                        .suggests((c, b) -> SharedSuggestionProvider.suggest(java.util.stream.Stream.concat(java.util.stream.Stream.of("rit"),
                                StadPlekken.HALTE_PLEK.keySet().stream()), b))
                        .executes(Z7Stad::tramCmd)));
        z.then(Commands.literal("brug").executes(c -> {
            stad(c.getSource().getPlayerOrException(), "brug");
            return ok(c, "brug", "");
        }));
        z.then(Commands.literal("poortwachter").executes(c -> {
            stad(c.getSource().getPlayerOrException(), "poortwachter");
            return ok(c, "poortwachter", "");
        }));
        z.then(Commands.literal("klok").executes(c -> {
            stad(c.getSource().getPlayerOrException(), "klok");
            return ok(c, "klok", "");
        }));
        z.then(Commands.literal("parade").executes(c -> {
            StadPayloads.stuur(c.getSource().getPlayerOrException(), new StadPayloads.Parade(1));
            return ok(c, "parade", "");
        }));
        z.then(Commands.literal("plekken").executes(c -> {
            ServerLevel sl = Vadsrijk.level(c.getSource().getServer());
            int n = sl == null ? 0 : StadPlekken.zetAlle(sl);
            return ok(c, "plekken", String.valueOf(n));
        }));
        z.then(Commands.literal("status").executes(Z7Stad::status));
        z.then(Commands.literal("reset").executes(c -> {
            StadData.wis(c.getSource().getPlayerOrException());
            return ok(c, "reset", "");
        }));
        event.getDispatcher().register(VadsrijkCommando.wortel(z));
    }

    private static int ok(CommandContext<CommandSourceStack> c, String wat, String arg) {
        c.getSource().sendSuccess(() -> Component.translatable(K + "cmd." + wat, arg), true);
        return 1;
    }

    private static int tramCmd(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        ServerPlayer p = c.getSource().getPlayerOrException();
        String waar = StringArgumentType.getString(c, "waar");
        if (!StadData.vlag(p, "tram")) {
            stad(p, "tram");
        }
        double hoek = Math.atan2(p.getZ() - Tram.CZ, p.getX() - Tram.CX);
        String van = Tram.dichtste(hoek);
        if (waar.equals("rit")) {
            return Tram.rit(p, van, van, true) != null ? 1 : 0;
        }
        if (!StadPlekken.HALTE_PLEK.containsKey(waar)) {
            c.getSource().sendFailure(Component.translatable(K + "cmd.onbekend", waar));
            return 0;
        }
        return Tram.rit(p, van, waar, false) != null ? 1 : 0;
    }

    private static int status(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        ServerPlayer p = c.getSource().getPlayerOrException();
        StringBuilder b = new StringBuilder();
        for (int w = 0; w < Z7Wijken.WIJKEN.size(); w++) {
            b.append(Z7Wijken.WIJKEN.get(w)).append('=').append(StadData.licht(p, w)).append(StadData.puzzelOpgelost(p, Z7Wijken.WIJKEN.get(w)) ? "(p) " : " ");
        }
        for (String v : new String[]{"vol", "brug", "poortwachter", "tram", "tramrit", "klok"}) {
            b.append(v).append('=').append(StadData.vlag(p, v) ? 1 : 0).append(' ');
        }
        String s = b.toString();
        c.getSource().sendSuccess(() -> Component.translatable(K + "cmd.status", s), false);
        return 1;
    }
}
