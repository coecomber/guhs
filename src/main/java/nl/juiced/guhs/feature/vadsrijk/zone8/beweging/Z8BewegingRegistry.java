package nl.juiced.guhs.feature.vadsrijk.zone8.beweging;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.EntityMountEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.feature.vadsrijk.kern.Vadsrijk;
import nl.juiced.guhs.feature.vadsrijk.kern.VadsrijkCommando;
import nl.juiced.guhs.feature.vadsrijk.npc.Npcs;
import nl.juiced.guhs.feature.vadsrijk.npc.QuestMotor;
import nl.juiced.guhs.feature.vadsrijk.questrobot.QuestRobot;
import nl.juiced.guhs.feature.vadsrijk.zone8.Z8Ids;
import nl.juiced.guhs.feature.verhaal.Cutscenes;
import nl.juiced.guhs.world.TikWacht;

/**
 * Zone 8 "Het Ridderrijk", slice beweging: what moves in the world, and the films (BOUWPLAN 12.6).
 * <ul>
 *   <li>tracks: {@link Banen} (data), {@link Z8Banen} (on and off, action {@code z8_baan}), {@link BaanZitje} (the vehicle);</li>
 *   <li>the things you click: {@link Toestellen}; the puzzles and the pulleys: {@link Z8Puzzels};</li>
 *   <li>scenes and films: {@link Z8Scenes} (action {@code z8_scene}), {@link Z8Films}; the swans, cables and the castle are drawn by
 *   the client (contra.client.Z8Decor, client.FilmSpeler).</li>
 * </ul>
 * Lang prefix {@code vadsrijk.z8beweging.*}, dev command {@code /guhs vadsrijk z8beweging scene|baan|puzzel|plek|reset}.
 */
public final class Z8BewegingRegistry {
    public static final String K = "vadsrijk.z8beweging.";

    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES = DeferredRegister.create(Registries.ENTITY_TYPE, Guhs.MODID);
    public static final DeferredHolder<EntityType<?>, EntityType<BaanZitje>> ZITJE = ENTITY_TYPES.register("vr_z8_baanzitje",
            () -> EntityType.Builder.<BaanZitje>of(BaanZitje::new, MobCategory.MISC).sized(1.2f, 1.0f).noSummon().fireImmune()
                    .clientTrackingRange(12).updateInterval(20).build(ResourceKey.create(Registries.ENTITY_TYPE, Guhs.id("vr_z8_baanzitje"))));
    public static final DeferredHolder<EntityType<?>, EntityType<Z8Toestel>> TOESTEL = ENTITY_TYPES.register("vr_z8_toestel",
            () -> EntityType.Builder.<Z8Toestel>of(Z8Toestel::new, MobCategory.MISC).sized(1.2f, 1.9f).noSummon().noSave().fireImmune()
                    .clientTrackingRange(6).updateInterval(40).build(ResourceKey.create(Registries.ENTITY_TYPE, Guhs.id("vr_z8_toestel"))));
    public static final DeferredHolder<EntityType<?>, EntityType<DecorAnker>> DECOR = ENTITY_TYPES.register("vr_z8_decor",
            () -> EntityType.Builder.<DecorAnker>of(DecorAnker::new, MobCategory.MISC).sized(0.2f, 0.2f).noSummon().noSave().fireImmune()
                    .clientTrackingRange(1).updateInterval(200).build(ResourceKey.create(Registries.ENTITY_TYPE, Guhs.id("vr_z8_decor"))));

    private Z8BewegingRegistry() {
    }

    public static void register(IEventBus modBus) {
        ENTITY_TYPES.register(modBus);
        QuestMotor.ACTIES.put(Z8Ids.ACTIE_SCENE, Z8Scenes::speel);
        QuestMotor.ACTIES.put(Z8Ids.ACTIE_BAAN, Z8Banen::start);
        Z8Films.registreer();
        Z8Scenes.init();
        Z8Puzzels.init();
        Toestellen.init();
        QuestRobot.SPOEL.add(Z8Scenes::spoel);
        QuestRobot.LOS_OP.add(p -> Z8Puzzels.open(p) != null && Z8Puzzels.losOp(p));
        NeoForge.EVENT_BUS.addListener(Z8BewegingRegistry::commandos);
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer p) {
                Z8BewegingPayloads.sync(p);
                Z8Banen.ingelogd(p);
                Z8Scenes.ingelogd(p);
            }
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerChangedDimensionEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer p) {
                Z8BewegingPayloads.sync(p);
            }
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer p) {
                Z8Banen.uitgelogd(p);
                Z8Scenes.uitgelogd(p);
                Z8Puzzels.vergeet(p);
            }
        });
        NeoForge.EVENT_BUS.addListener((EntityMountEvent e) -> {
            if (e.isDismounting() && !e.getLevel().isClientSide() && e.getEntityBeingMounted() instanceof BaanZitje z
                    && !Z8Banen.magUitstappen(e.getEntityMounting(), z)) {
                e.setCanceled(true);
            }
        });
        TikWacht.post("Z8Beweging", e -> {
            int t = e.getServer().getTickCount();
            if (t % 2 == 0) {
                for (ServerPlayer p : e.getServer().getPlayerList().getPlayers()) {
                    if (Vadsrijk.in(p)) {
                        Z8Banen.tik(p);
                    }
                }
            }
            if (t % 20 == 7) {
                Z8Scenes.tik(e.getServer());
                Toestellen.tik(e.getServer());
            }
        });
    }

    public static void payloads(PayloadRegistrar registrar) {
        Z8BewegingPayloads.registreer(registrar);
    }

    // ---- dev commands --------------------------------------------------------------------------------------------------------------

    private static int tp(CommandSourceStack src, BlockPos b) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer p = src.getPlayerOrException();
        ServerLevel sl = Vadsrijk.level(src.getServer());
        if (b == null || sl == null) {
            src.sendFailure(Component.literal("Onbekende plek"));
            return 0;
        }
        if (!Vadsrijk.in(p)) {
            VadsrijkCommando.naarBinnen(p, false);
        }
        sl.getChunk(b);
        p.teleport(new TeleportTransition(sl, new Vec3(b.getX() + 0.5, Npcs.vloer(sl, b), b.getZ() + 0.5), Vec3.ZERO, p.getYRot(), 0f, TeleportTransition.DO_NOTHING));
        return 1;
    }

    private static void commandos(RegisterCommandsEvent event) {
        LiteralArgumentBuilder<CommandSourceStack> z = Commands.literal("z8beweging").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS));
        z.then(Commands.literal("scene").then(Commands.argument("id", StringArgumentType.greedyString())
                .suggests((c, b) -> SharedSuggestionProvider.suggest(Z8Scenes.DEFS.keySet(), b)).executes(c -> {
                    Z8Scenes.speel(c.getSource().getPlayerOrException(), StringArgumentType.getString(c, "id"));
                    return 1;
                })));
        z.then(Commands.literal("baan").then(Commands.argument("id", StringArgumentType.word())
                .suggests((c, b) -> SharedSuggestionProvider.suggest(Banen.RITTEN.stream().map(Banen.Rit::id), b)).executes(c -> {
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    String id = StringArgumentType.getString(c, "id");
                    if (!Z8Banen.open(p, id)) {
                        BewegingData.zetOpgelost(p, "hert");
                    }
                    return Z8Banen.start(p, id) != null ? 1 : 0;
                })));
        z.then(Commands.literal("puzzel").then(Commands.argument("id", StringArgumentType.word())
                .suggests((c, b) -> SharedSuggestionProvider.suggest(Z8Puzzels.PUZZELS, b)).executes(c -> {
                    Z8Puzzels.open(c.getSource().getPlayerOrException(), StringArgumentType.getString(c, "id"));
                    return 1;
                }).then(Commands.literal("los").executes(c -> {
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    Z8Puzzels.open(p, StringArgumentType.getString(c, "id"));
                    return Z8Puzzels.losOp(p) ? 1 : 0;
                }))));
        z.then(Commands.literal("plek").then(Commands.argument("toestel", StringArgumentType.word())
                .suggests((c, b) -> SharedSuggestionProvider.suggest(Toestellen.ALLE.keySet(), b)).executes(c -> {
                    Toestellen.Toestel t = Toestellen.ALLE.get(StringArgumentType.getString(c, "toestel"));
                    return tp(c.getSource(), t == null ? null : Banen.plek(t.plek()));
                })));
        z.then(Commands.literal("reset").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            BewegingData.wis(p);
            for (Z8Scenes.Def d : Z8Scenes.DEFS.values()) {
                if (d.film() != null) {
                    Cutscenes.vergeet(p, d.film());
                }
            }
            c.getSource().sendSuccess(() -> Component.translatable(K + "cmd.reset"), false);
            return 1;
        }));
        event.getDispatcher().register(VadsrijkCommando.wortel(z));
    }
}
