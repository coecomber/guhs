package nl.juiced.guhs.feature.vadsrijk.zone9.decor;

import java.util.List;

import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.feature.vadsrijk.kern.KernPayloads;
import nl.juiced.guhs.feature.vadsrijk.kern.VadsrijkCommando;
import nl.juiced.guhs.feature.vadsrijk.npc.QuestMotor;
import nl.juiced.guhs.feature.vadsrijk.zone9.Z9Ids;
import nl.juiced.guhs.feature.vadsrijk.zone9.Z9Stand;

/**
 * Zone 9 "Het Opengeslagen Boek", slice decor: the pop-up decors, the closing-line boards, the dog-ear and the Spiegelwater, all per viewer.
 * The server only has four empty blocks ({@link Z9DecorBlok}); nothing in the world ever changes. The client draws everything from
 * {@code Z9Stand.Client} ({@link Z9DecorStand}, {@code client.*}, {@code contra.client.Z9Vox}). The parts are vox files ({@link Z9Vorm}).
 * <p>For the story: quest action {@code z9_decor:<slot_key | alle | ezelsoor>} shows that part again (or the dog-ear just before its flag) to
 * this player, in step with a scene; not needed, everything also plays by itself when the flag comes.
 * <p>Lang prefix {@code vadsrijk.z9decor.*}; dev command {@code /guhs vadsrijk z9decor}.
 */
public final class Z9DecorRegistry {
    public static final String ACTIE = "z9_decor", K = "vadsrijk.z9decor.";
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Guhs.MODID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, Guhs.MODID);

    public static final DeferredBlock<Z9DecorBlok.Decor> DECOR = BLOCKS.registerBlock(Z9DecorBlok.Soort.DECOR.id(), Z9DecorBlok.Decor::new, Z9DecorRegistry::leeg);
    public static final DeferredBlock<Z9DecorBlok.Slotbord> SLOTBORD = BLOCKS.registerBlock(Z9DecorBlok.Soort.SLOTBORD.id(), Z9DecorBlok.Slotbord::new, Z9DecorRegistry::leeg);
    public static final DeferredBlock<Z9DecorBlok.Ezelsoor> EZELSOOR = BLOCKS.registerBlock(Z9DecorBlok.Soort.EZELSOOR.id(), Z9DecorBlok.Ezelsoor::new, Z9DecorRegistry::leeg);
    public static final DeferredBlock<Z9DecorBlok.Spiegel> SPIEGEL = BLOCKS.registerBlock(Z9DecorBlok.Soort.SPIEGEL.id(), Z9DecorBlok.Spiegel::new, Z9DecorRegistry::leeg);
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<Z9DecorBlok.Anker>> ANKER = BLOCK_ENTITIES.register("vr_z9_decor",
            () -> new BlockEntityType<>(Z9DecorBlok.Anker::new, DECOR.get(), SLOTBORD.get(), EZELSOOR.get(), SPIEGEL.get()));
    public static final List<DeferredBlock<? extends Z9DecorBlok>> ALLE = List.of(DECOR, SLOTBORD, EZELSOOR, SPIEGEL);

    private Z9DecorRegistry() {
    }

    private static BlockBehaviour.Properties leeg() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.NONE).strength(-1f, 3_600_000f).sound(SoundType.CHERRY_LEAVES).noOcclusion().noCollision().noLootTable();
    }

    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        QuestMotor.ACTIES.put(ACTIE, Z9DecorRegistry::speel);
        NeoForge.EVENT_BUS.addListener(Z9DecorRegistry::commandos);
    }

    public static void payloads(PayloadRegistrar registrar) {
        registrar.playToClient(Z9DecorPayload.TYPE, Z9DecorPayload.STREAM_CODEC, (s, c) -> c.enqueueWork(() -> Z9DecorPayload.ontvanger.accept(s.wat())));
    }

    /** Is this something the client knows how to play? */
    public static boolean bestaat(String wat) {
        return wat.equals("alle") || wat.equals("ezelsoor") || wat.startsWith("slot_") && Z9Ids.SPROOKJES.contains(wat.substring(5));
    }

    /** The story (or a command) shows it to this player; what he does not have his client ignores. */
    public static void speel(ServerPlayer p, String wat) {
        if (!bestaat(wat) || p.connection == null) {
            return;
        }
        try {
            KernPayloads.stuur(p, new Z9DecorPayload(wat));
        } catch (RuntimeException ex) {
            // (a test player without a real connection)
        }
    }

    // ---- dev ------------------------------------------------------------------------------------------------------------------------
    private static LiteralArgumentBuilder<CommandSourceStack> dev(String naam) {
        return Commands.literal(naam).requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS));
    }

    private static int zeg(CommandSourceStack src, String t) {
        src.sendSuccess(() -> Component.literal(t), false);
        return 1;
    }

    private static int zet(CommandSourceStack src, BlockState s) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer p = src.getPlayerOrException();
        ServerLevel sl = p.level();
        BlockPos b = p.blockPosition();
        sl.setBlock(b, s, Block.UPDATE_ALL);
        return zeg(src, "gezet: " + s + " op " + b.toShortString());
    }

    private static void commandos(RegisterCommandsEvent event) {
        LiteralArgumentBuilder<CommandSourceStack> w = Commands.literal("z9decor");
        w.then(dev("slot").then(Commands.argument("sleutel", StringArgumentType.word()).suggests((c, b) -> {
            Z9Ids.SPROOKJES.forEach(b::suggest);
            b.suggest("alle");
            return b.buildFuture();
        }).then(Commands.argument("aan", BoolArgumentType.bool()).executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            String k = StringArgumentType.getString(c, "sleutel");
            boolean aan = BoolArgumentType.getBool(c, "aan");
            if (!k.equals("alle") && !Z9Ids.SPROOKJES.contains(k)) {
                return 0;
            }
            for (String s : k.equals("alle") ? Z9Ids.SPROOKJES : List.of(k)) {
                Z9Stand.zetSlot(p, s, aan);
            }
            return zeg(c.getSource(), "slotregels: " + Z9Stand.aantal(p));
        }))));
        w.then(dev("ezelsoor").then(Commands.argument("aan", BoolArgumentType.bool()).executes(c -> {
            Z9Stand.zetEzelsoor(c.getSource().getPlayerOrException(), BoolArgumentType.getBool(c, "aan"));
            return zeg(c.getSource(), "ezelsoor " + BoolArgumentType.getBool(c, "aan") + " (het woord alleen met alle dertien)");
        })));
        w.then(dev("speel").then(Commands.argument("wat", StringArgumentType.word()).executes(c -> {
            speel(c.getSource().getPlayerOrException(), StringArgumentType.getString(c, "wat"));
            return 1;
        })));
        w.then(dev("zet").then(Commands.literal("ezelsoor").executes(c -> zet(c.getSource(), EZELSOOR.get().defaultBlockState())))
                .then(Commands.literal("spiegel").executes(c -> zet(c.getSource(), SPIEGEL.get().defaultBlockState())))
                .then(Commands.literal("decor").then(Commands.argument("nr", IntegerArgumentType.integer(1, 13))
                        .executes(c -> zet(c.getSource(), DECOR.get().defaultBlockState().setValue(Z9DecorBlok.NR, IntegerArgumentType.getInteger(c, "nr"))))))
                .then(Commands.literal("slotbord").then(Commands.argument("nr", IntegerArgumentType.integer(1, 13))
                        .executes(c -> zet(c.getSource(), SLOTBORD.get().defaultBlockState().setValue(Z9DecorBlok.NR, IntegerArgumentType.getInteger(c, "nr"))
                                .setValue(Z9DecorBlok.FACING, c.getSource().getPlayerOrException().getDirection().getOpposite()))))));
        event.getDispatcher().register(VadsrijkCommando.wortel(w));
    }
}
