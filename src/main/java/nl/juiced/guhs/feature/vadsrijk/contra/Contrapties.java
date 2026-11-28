package nl.juiced.guhs.feature.vadsrijk.contra;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.ConcurrentLinkedQueue;

import javax.annotation.Nullable;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.feature.vadsrijk.kern.VadsrijkCommando;

/**
 * VW-CONTRA (Vadswatt, zone 7): the big moving vadskracht machines (showpieces; no quest logic yet). Design: VASTELAND_REVAMP
 * rounds 16-17, concept images renders-vadswatt/voorstellen/wow_07..17; contract with the world slice: guhs_vw_tools/CONTRA_IDS.md.
 * <ul>
 *   <li>One anchor block {@code guhs:vw_contraptie[soort, facing]} per machine ({@link ContraBlok}, {@link ContraBlokEntity}),
 *   placed in Vadswatt by {@link VadswattAnkers}, by a tile or by the dev command. No item, never obtainable.</li>
 *   <li>The static frame is written ONCE as real blocks ({@link Bouwwerken}) through a small server queue the first time the
 *   anchor loads; the moving parts are drawn by the client ({@code client.ContraRenderer}), animated from the world clock.</li>
 *   <li>Bubbelbatterijen: {@link #zetVulling} (fill level per tower, 0..4; default all full).</li>
 *   <li>In Vadswatt the anchors are set by {@link VadswattAnkers} (the zone's reserved spots, only while zone 7 is open); the
 *   dev command and tiles can place them anywhere.</li>
 * </ul>
 * Dev: {@code /guhs vadsrijk contraptie zet <soort> [richting] | weg | lijst | vulling <1-5|alle> <0-4> | vadswatt}.
 */
public final class Contrapties {
    public static final String ID = "vw_contraptie";
    public static final String K = "vadsrijk.contra.";

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Guhs.MODID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, Guhs.MODID);

    public static final DeferredBlock<ContraBlok> BLOK = BLOCKS.registerBlock(ID, ContraBlok::new,
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_ORANGE).strength(-1f, 3600000f).noLootTable().noOcclusion()
                    .sound(SoundType.COPPER).pushReaction(PushReaction.BLOCK));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ContraBlokEntity>> BE = BLOCK_ENTITIES.register(ID,
            () -> new BlockEntityType<>(ContraBlokEntity::new, BLOK.get()));

    /** Anchors that still have to build their frame (filled by onLoad, emptied a few per tick on the server thread). */
    private static final ConcurrentLinkedQueue<ContraBlokEntity> WACHTRIJ = new ConcurrentLinkedQueue<>();

    private Contrapties() {
    }

    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        nl.juiced.guhs.world.TikWacht.post("Contrapties:bouw", e -> bouwWachtrij());
        NeoForge.EVENT_BUS.addListener(Contrapties::commando);
        VadswattAnkers.register();
        nl.juiced.guhs.feature.vadsrijk.contra.schip.Schepen.register(modBus);   // VW-SCHIP: Het Vadsschip
    }

    static void teBouwen(ContraBlokEntity be) {
        WACHTRIJ.add(be);
    }

    private static void bouwWachtrij() {
        for (int i = 0; i < 2 && !WACHTRIJ.isEmpty(); i++) {
            ContraBlokEntity be = WACHTRIJ.poll();
            if (be != null && !be.isRemoved() && !be.gebouwd() && be.getLevel() instanceof ServerLevel sl
                    && sl.getBlockEntity(be.getBlockPos()) == be) {
                bouw(sl, be);
            }
        }
    }

    /** Writes the anchor's frame now (once; the flag is saved). */
    public static int bouw(ServerLevel sl, ContraBlokEntity be) {
        int n = Bouwwerken.bouw(sl, be.getBlockPos(), be.soort(), be.facing(), be);
        be.zetGebouwd(true);
        return n;
    }

    /** Places an anchor (+ its frame right away). Returns the block entity, or null. */
    @Nullable
    public static ContraBlokEntity plaats(ServerLevel sl, BlockPos pos, ContraSoort soort, Direction facing) {
        sl.setBlock(pos, BLOK.get().defaultBlockState().setValue(ContraBlok.SOORT, soort).setValue(ContraBlok.FACING, facing), Block.UPDATE_ALL);
        if (sl.getBlockEntity(pos) instanceof ContraBlokEntity be) {
            WACHTRIJ.remove(be);
            bouw(sl, be);
            return be;
        }
        return null;
    }

    /** Removes an anchor and its frame. */
    public static void weg(ServerLevel sl, ContraBlokEntity be) {
        BlockPos pos = be.getBlockPos();
        Bouwwerken.sloop(sl, pos, be.soort(), be.facing(), be);
        sl.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
    }

    /**
     * Bubbelbatterijen: the fill level of one tower (toren 0..4, vulling 0..4; 4 = full). Saved + synced; the gauge lamps (real
     * copper bulbs in the frame) follow. Later: one tower fills per completed district. False when there is no battery anchor.
     */
    public static boolean zetVulling(ServerLevel sl, BlockPos anker, int toren, int vulling) {
        if (toren < 0 || toren >= ContraBlokEntity.TORENS || !(sl.getBlockEntity(anker) instanceof ContraBlokEntity be)
                || be.soort() != ContraSoort.BUBBELBATTERIJEN) {
            return false;
        }
        be.zetVulling(toren, vulling);
        Bouwwerken.meter(sl, anker, be.facing(), toren, be.vulling(toren));
        return true;
    }

    // ---- dev command ---------------------------------------------------------------------------------------------------------

    private static final List<String> RICHTINGEN = List.of("noord", "oost", "zuid", "west");

    private static void commando(RegisterCommandsEvent event) {
        event.getDispatcher().register(VadsrijkCommando.wortel(Commands.literal("contraptie").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                .then(Commands.literal("zet").then(Commands.argument("soort", StringArgumentType.word())
                        .suggests((c, b) -> SharedSuggestionProvider.suggest(Arrays.stream(ContraSoort.values()).map(ContraSoort::naam), b))
                        .executes(c -> zet(c, null))
                        .then(Commands.argument("richting", StringArgumentType.word())
                                .suggests((c, b) -> SharedSuggestionProvider.suggest(RICHTINGEN, b))
                                .executes(c -> zet(c, StringArgumentType.getString(c, "richting"))))))
                .then(Commands.literal("weg").executes(Contrapties::wegCmd))
                .then(Commands.literal("vadswatt").executes(Contrapties::vadswatt))
                .then(Commands.literal("vadsschip")
                        .then(Commands.literal("vertrek").executes(c -> {
                            nl.juiced.guhs.feature.vadsrijk.contra.schip.Schepen.vertrekNu(c.getSource().getLevel());
                            c.getSource().sendSuccess(() -> Component.translatable(K + "cmd.schip.vertrek"), true);
                            return 1;
                        }))
                        .then(Commands.literal("interval").then(Commands.argument("seconden", IntegerArgumentType.integer(60, 86400))
                                .executes(c -> {
                                    int s = nl.juiced.guhs.feature.vadsrijk.contra.schip.Schepen.interval(c.getSource().getLevel(),
                                            IntegerArgumentType.getInteger(c, "seconden"));
                                    c.getSource().sendSuccess(() -> Component.translatable(K + "cmd.schip.interval", s), true);
                                    return s;
                                }))))
                .then(Commands.literal("lijst").executes(Contrapties::lijst))
                .then(Commands.literal("vulling")
                        .then(Commands.literal("alle").then(Commands.argument("niveau", IntegerArgumentType.integer(0, 4))
                                .executes(c -> vulling(c, -1))))
                        .then(Commands.argument("toren", IntegerArgumentType.integer(1, 5))
                                .then(Commands.argument("niveau", IntegerArgumentType.integer(0, 4))
                                        .executes(c -> vulling(c, IntegerArgumentType.getInteger(c, "toren") - 1)))))));
    }

    /** How far in front of the player the preview lands, and how high above the ground its anchor sits. */
    private static int[] voorbeeld(ContraSoort s) {
        return switch (s) {
            case RADERKADE -> new int[]{14, 8};
            case ZONNEKROON -> new int[]{50, 0};
            case STORMVANGER -> new int[]{20, 0};
            case WINDVLIEGER -> new int[]{14, 0};
            case POORTWACHTER -> new int[]{16, 5};
            case STOOMGEISERS -> new int[]{18, 0};
            case HEMELORRERY -> new int[]{18, 0};
            case RADERLIFT -> new int[]{16, 2};
            case BUBBELBATTERIJEN -> new int[]{18, 0};
            case VADSSCHROEF -> new int[]{8, 3};
            case STOOMCARROUSEL -> new int[]{16, 0};
            case GUHRAD -> new int[]{40, 24};
            case VADSSCHIP -> new int[]{30, -1};
            case KLOKSPITS -> new int[]{10, 3};
            case TRAMRING -> new int[]{60, 40};
        };
    }

    private static int zet(CommandContext<CommandSourceStack> c, @Nullable String richting) throws CommandSyntaxException {
        ServerPlayer p = c.getSource().getPlayerOrException();
        ContraSoort s = ContraSoort.van(StringArgumentType.getString(c, "soort"));
        if (s == null) {
            c.getSource().sendFailure(Component.translatable(K + "cmd.onbekend", StringArgumentType.getString(c, "soort")));
            return 0;
        }
        ServerLevel sl = p.level();
        Vec3 voor = p.getLookAngle().multiply(1, 0, 1);
        voor = voor.lengthSqr() < 1e-4 ? new Vec3(0, 0, 1) : voor.normalize();
        int[] vb = voorbeeld(s);
        Vec3 plek = p.position().add(voor.scale(vb[0]));
        int x = (int) Math.floor(plek.x), z = (int) Math.floor(plek.z);
        int y = sl.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) + vb[1];
        Direction facing;
        if (richting != null) {
            int i = RICHTINGEN.indexOf(richting);
            facing = i < 0 ? Direction.SOUTH : new Direction[]{Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST}[i];
        } else {
            facing = Direction.getApproximateNearest(-voor.x, 0, -voor.z);   // the front looks at the player
            if (s == ContraSoort.VADSSCHIP) {
                facing = facing.getOpposite();   // (the ship sails away from you)
            }
        }
        ContraBlokEntity be = plaats(sl, new BlockPos(x, y, z), s, facing);
        if (be == null) {
            return 0;
        }
        c.getSource().sendSuccess(() -> Component.translatable(K + "cmd.zet", Component.translatable(K + "soort." + s.naam()),
                x + " " + y + " " + z), true);
        return 1;
    }

    private static int vadswatt(CommandContext<CommandSourceStack> c) {
        ServerLevel sl = nl.juiced.guhs.feature.vadsrijk.kern.Vadsrijk.level(c.getSource().getServer());
        if (sl == null) {
            c.getSource().sendFailure(Component.translatable(K + "cmd.geen_rijk"));
            return 0;
        }
        int n = VadswattAnkers.zetAlle(sl);
        c.getSource().sendSuccess(() -> Component.translatable(K + "cmd.vadswatt", n, VadswattAnkers.ALLE.size()), true);
        return n;
    }

    private static List<ContraBlokEntity> inDeBuurt(ServerPlayer p, int r) {
        List<ContraBlokEntity> l = new ArrayList<>();
        ServerLevel sl = p.level();
        BlockPos o = p.blockPosition();
        int cr = (r >> 4) + 1;
        for (int cx = (o.getX() >> 4) - cr; cx <= (o.getX() >> 4) + cr; cx++) {
            for (int cz = (o.getZ() >> 4) - cr; cz <= (o.getZ() >> 4) + cr; cz++) {
                var chunk = sl.getChunkSource().getChunkNow(cx, cz);
                if (chunk == null) {
                    continue;
                }
                for (var be : chunk.getBlockEntities().values()) {
                    if (be instanceof ContraBlokEntity cb && cb.getBlockPos().closerThan(o, r)) {
                        l.add(cb);
                    }
                }
            }
        }
        l.sort((a, b) -> Double.compare(a.getBlockPos().distSqr(o), b.getBlockPos().distSqr(o)));
        return l;
    }

    private static int wegCmd(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        ServerPlayer p = c.getSource().getPlayerOrException();
        List<ContraBlokEntity> l = inDeBuurt(p, 64);
        if (l.isEmpty()) {
            c.getSource().sendFailure(Component.translatable(K + "cmd.geen"));
            return 0;
        }
        ContraBlokEntity be = l.get(0);
        ContraSoort s = be.soort();
        BlockPos pos = be.getBlockPos();
        VadswattAnkers.weggehaald(p.level(), pos);
        weg(p.level(), be);
        c.getSource().sendSuccess(() -> Component.translatable(K + "cmd.weg", Component.translatable(K + "soort." + s.naam()),
                pos.getX() + " " + pos.getY() + " " + pos.getZ()), true);
        return 1;
    }

    private static int lijst(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        ServerPlayer p = c.getSource().getPlayerOrException();
        List<ContraBlokEntity> l = inDeBuurt(p, 256);
        c.getSource().sendSuccess(() -> Component.translatable(K + "cmd.lijst", l.size()), false);
        for (ContraBlokEntity be : l) {
            BlockPos pos = be.getBlockPos();
            c.getSource().sendSuccess(() -> Component.literal(" - ").append(Component.translatable(K + "soort." + be.soort().naam()))
                    .append(" " + pos.getX() + " " + pos.getY() + " " + pos.getZ() + " (" + be.facing().getSerializedName() + ")"), false);
        }
        return l.size();
    }

    private static int vulling(CommandContext<CommandSourceStack> c, int toren) throws CommandSyntaxException {
        ServerPlayer p = c.getSource().getPlayerOrException();
        int niveau = IntegerArgumentType.getInteger(c, "niveau");
        for (ContraBlokEntity be : inDeBuurt(p, 96)) {
            if (be.soort() == ContraSoort.BUBBELBATTERIJEN) {
                for (int t = 0; t < ContraBlokEntity.TORENS; t++) {
                    if (toren < 0 || toren == t) {
                        zetVulling(p.level(), be.getBlockPos(), t, niveau);
                    }
                }
                c.getSource().sendSuccess(() -> Component.translatable(K + "cmd.vulling", toren < 0 ? "1-5" : String.valueOf(toren + 1), niveau), true);
                return 1;
            }
        }
        c.getSource().sendFailure(Component.translatable(K + "cmd.geen_batterij"));
        return 0;
    }

    /** For the test: the frame size of a kind (number of blocks). */
    public static int frameGrootte(ContraSoort s) {
        return Bouwwerken.frame(s, null).grootte();
    }

    static BlockState anker(ContraSoort s, Direction f) {
        return BLOK.get().defaultBlockState().setValue(ContraBlok.SOORT, s).setValue(ContraBlok.FACING, f);
    }
}
