package nl.juiced.guhs.feature.vadsrijk.zone11.kleur;

import java.util.List;
import java.util.function.Consumer;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.feature.vadsrijk.kern.VadsrijkCommando;
import nl.juiced.guhs.feature.vadsrijk.zone11.kleur.Z11TintBlok.Soort;

/**
 * Zone 11 Het Keizerrijk, slice kleur: the blocks (tint layer A {@link Z11TintBlok}, decor layer B {@link Z11DecorBlok}), the payloads, the
 * ticking of {@link Z11Kleur} and the dev command {@code /guhs vadsrijk zone11kleur}:
 * <ul>
 * <li>{@code proef}: a small grey village round you (3 houses, trees, a field, a pipe, a poster, a pump, npc sets; {@link Z11Proef});</li>
 * <li>{@code ring <n> vrij|grauw}: free ring n (with the wave) or grey it again; 5 = keizer_verslagen (also the Oog);</li>
 * <li>{@code poort <n> open|dicht}, {@code golf <n>} (play the wave of ring n again), {@code alles grauw}, {@code stand}.</li>
 * </ul>
 * Registered with one line in VadsrijkFeature (register + payloads); client {@code client.Z11KleurClient}.
 */
public final class Z11KleurRegistry {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Guhs.MODID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, Guhs.MODID);

    public static final DeferredBlock<Z11TintBlok.Kubus> GRAS = BLOCKS.registerBlock(Soort.GRAS.id(), p -> new Z11TintBlok.Kubus(Soort.GRAS, p),
            () -> eigen(MapColor.GRASS, SoundType.GRASS, 0.6f));
    public static final DeferredBlock<Z11TintBlok.Kubus> AARDE = BLOCKS.registerBlock(Soort.AARDE.id(), p -> new Z11TintBlok.Kubus(Soort.AARDE, p),
            () -> eigen(MapColor.DIRT, SoundType.GRAVEL, 0.5f));
    public static final DeferredBlock<Z11TintBlok.Kubus> BLAD = BLOCKS.registerBlock(Soort.BLAD.id(), p -> new Z11TintBlok.Kubus(Soort.BLAD, p),
            () -> eigen(MapColor.PLANT, SoundType.GRASS, 0.2f).noOcclusion().isViewBlocking((s, l, b) -> false).isSuffocating((s, l, b) -> false));
    public static final DeferredBlock<Z11TintBlok.Plant> BLOEM = BLOCKS.registerBlock(Soort.BLOEM.id(), p -> new Z11TintBlok.Plant(Soort.BLOEM, p),
            () -> plant());
    public static final DeferredBlock<Z11TintBlok.Plant> GEWAS = BLOCKS.registerBlock(Soort.GEWAS.id(), p -> new Z11TintBlok.Plant(Soort.GEWAS, p),
            () -> plant());
    public static final DeferredBlock<Z11TintBlok.Verf> VERF = BLOCKS.registerBlock(Soort.VERF.id(), Z11TintBlok.Verf::new,
            () -> eigen(MapColor.TERRACOTTA_WHITE, SoundType.WOOD, 1.5f));
    public static final DeferredBlock<Z11TintBlok.Dak> DAK = BLOCKS.registerBlock(Soort.DAK.id(), p -> new Z11TintBlok.Dak(Blocks.STONE.defaultBlockState(), p),
            () -> eigen(MapColor.COLOR_GRAY, SoundType.DEEPSLATE_TILES, 1.5f));
    public static final DeferredBlock<Z11TintBlok.DakPlaat> DAK_PLAAT = BLOCKS.registerBlock(Soort.DAK_PLAAT.id(), Z11TintBlok.DakPlaat::new,
            () -> eigen(MapColor.COLOR_GRAY, SoundType.DEEPSLATE_TILES, 1.5f));
    public static final DeferredBlock<Z11TintBlok.Kubus> LEIDING = BLOCKS.registerBlock(Soort.LEIDING.id(), p -> new Z11TintBlok.Kubus(Soort.LEIDING, p),
            () -> eigen(MapColor.METAL, SoundType.COPPER, 3f));
    public static final DeferredBlock<Z11DecorBlok> DECOR = BLOCKS.registerBlock("vr_zone11_decor", Z11DecorBlok::new,
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.NONE).strength(-1f, 3_600_000f).sound(SoundType.STONE).noOcclusion().noCollision()
                    .noLootTable().pushReaction(PushReaction.BLOCK));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<Z11DecorBlok.Anker>> ANKER = BLOCK_ENTITIES.register("vr_zone11_decor",
            () -> new BlockEntityType<>(Z11DecorBlok.Anker::new, DECOR.get()));

    /** Every tint block. */
    public static final List<DeferredBlock<? extends Block>> TINT = List.of(GRAS, AARDE, BLAD, BLOEM, GEWAS, VERF, DAK, DAK_PLAAT, LEIDING);

    private Z11KleurRegistry() {
    }

    private static BlockBehaviour.Properties eigen(MapColor kaart, SoundType geluid, float sterk) {
        return BlockBehaviour.Properties.of().mapColor(kaart).strength(sterk, 6f).sound(geluid).noLootTable();
    }

    private static BlockBehaviour.Properties plant() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.PLANT).instabreak().noCollision().noOcclusion().sound(SoundType.GRASS)
                .offsetType(BlockBehaviour.OffsetType.XZ).noLootTable().pushReaction(PushReaction.DESTROY);
    }

    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post e) -> Z11Kleur.tick(e.getServer()));
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer p) {
                Z11Kleur.stuur(p, true);
            }
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerChangedDimensionEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer p) {
                Z11Kleur.stuur(p, true);
            }
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> Z11Kleur.vergeet(e.getEntity().getUUID()));
        NeoForge.EVENT_BUS.addListener(Z11KleurRegistry::commandos);
    }

    /** Client hooks (set by the client slice). */
    public static Consumer<Z11KleurPayloads.Stand> standOntvanger = Z11Kleur.Client::zet;
    public static Consumer<Z11KleurPayloads.Golf> golfOntvanger = g -> {
    };

    public static void payloads(PayloadRegistrar registrar) {
        registrar.playToClient(Z11KleurPayloads.Stand.TYPE, Z11KleurPayloads.Stand.STREAM_CODEC, (s, c) -> c.enqueueWork(() -> standOntvanger.accept(s)));
        registrar.playToClient(Z11KleurPayloads.Golf.TYPE, Z11KleurPayloads.Golf.STREAM_CODEC, (s, c) -> c.enqueueWork(() -> golfOntvanger.accept(s)));
    }

    // ---- dev ------------------------------------------------------------------------------------------------------------------------
    private static LiteralArgumentBuilder<CommandSourceStack> dev(String naam) {
        return Commands.literal(naam).requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS));
    }

    private static int zeg(CommandSourceStack src, String t) {
        src.sendSuccess(() -> Component.literal(t), false);
        return 1;
    }

    private static String stand(ServerPlayer p) {
        int b = Z11Kleur.bits(p);
        StringBuilder s = new StringBuilder("zone11kleur: ringen vrij [");
        for (int n = 1; n <= 5; n++) {
            s.append(Z11Kleur.vrij(b, n) ? n : "-");
        }
        s.append("], poorten open [");
        for (int n = 1; n <= 4; n++) {
            s.append(Z11Kleur.poortOpen(b, n) ? n : "-");
        }
        s.append("], littekens ").append((b & Z11Kleur.LITTEKENS) != 0 ? "heel" : "grijs").append(", bits ").append(b);
        return s.toString();
    }

    private static void commandos(RegisterCommandsEvent event) {
        LiteralArgumentBuilder<CommandSourceStack> w = Commands.literal("zone11kleur");
        w.then(dev("proef").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            return zeg(c.getSource(), Z11Proef.bouw(p));
        }));
        w.then(dev("ring").then(Commands.argument("n", IntegerArgumentType.integer(1, 5))
                .then(Commands.literal("vrij").executes(c -> {
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    int n = IntegerArgumentType.getInteger(c, "n");
                    if (Z11Kleur.vrij(Z11Kleur.bits(p), n)) {
                        Z11Kleur.zetRing(p, n, false);   // (already freed: grey first, so the wave plays again)
                    }
                    Z11Kleur.zetRing(p, n, true);
                    return zeg(c.getSource(), "ring " + n + " vrij: de golf rolt (18 s). " + stand(p));
                }))
                .then(Commands.literal("grauw").executes(c -> {
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    Z11Kleur.zetRing(p, IntegerArgumentType.getInteger(c, "n"), false);
                    return zeg(c.getSource(), stand(p));
                }))));
        w.then(dev("poort").then(Commands.argument("n", IntegerArgumentType.integer(1, 4))
                .then(Commands.literal("open").executes(c -> {
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    Z11Kleur.zetPoort(p, IntegerArgumentType.getInteger(c, "n"), true);
                    return zeg(c.getSource(), stand(p));
                }))
                .then(Commands.literal("dicht").executes(c -> {
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    Z11Kleur.zetPoort(p, IntegerArgumentType.getInteger(c, "n"), false);
                    return zeg(c.getSource(), stand(p));
                }))));
        w.then(dev("golf").then(Commands.argument("n", IntegerArgumentType.integer(1, 5)).executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            int n = IntegerArgumentType.getInteger(c, "n");
            if (Z11Kleur.vrij(Z11Kleur.bits(p), n)) {
                Z11Kleur.zetRing(p, n, false);
            }
            Z11Kleur.zetRing(p, n, true);
            return zeg(c.getSource(), "golf " + n + " opnieuw");
        })));
        w.then(dev("alles").then(Commands.literal("grauw").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            for (int n = 1; n <= 5; n++) {
                nl.juiced.guhs.feature.vadsrijk.npc.Questlog.zetVlag(p, Z11Kleur.vlagRing(n), false);
            }
            for (int n = 1; n <= 4; n++) {
                nl.juiced.guhs.feature.vadsrijk.npc.Questlog.zetVlag(p, Z11Kleur.vlagPoort(n), false);
            }
            nl.juiced.guhs.feature.vadsrijk.kern.Spelers.data(p).gezien.remove("vahoegje:keizer");
            Z11Kleur.stuur(p, false);
            return zeg(c.getSource(), stand(p));
        })));
        w.then(dev("stand").executes(c -> zeg(c.getSource(), stand(c.getSource().getPlayerOrException()))));
        event.getDispatcher().register(VadsrijkCommando.wortel(w));
    }
}
