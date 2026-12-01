package nl.juiced.guhs.feature.vadsrijk.zone9.figuren;

import java.util.ArrayList;
import java.util.List;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import nl.juiced.guhs.feature.vadsrijk.kern.VadsrijkCommando;

/**
 * Zone 9 "Het Opengeslagen Boek", slice figuren: the figures of the tales ({@link Z9Figuren}) and the loose models of the buildings
 * ({@link Z9Dingen}). Called from VadsrijkFeature; client: {@code client.Z9FigurenClient}. Dev: {@code /guhs vadsrijk z9figuren rij | dingen |
 * zet <figuur> | weg} (a walk-through contact sheet of all figures, of all loose models, one figure; the figures away).
 */
public final class Z9FigurenRegistry {
    private Z9FigurenRegistry() {
    }

    public static void register(IEventBus modBus) {
        Z9Figuren.register(modBus);
        Z9Dingen.register(modBus);
        NeoForge.EVENT_BUS.addListener((RegisterCommandsEvent e) -> commando(e));
    }

    public static void payloads(PayloadRegistrar registrar) {
    }

    private static void commando(RegisterCommandsEvent event) {
        LiteralArgumentBuilder<CommandSourceStack> z = Commands.literal("z9figuren").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS));
        z.then(Commands.literal("rij").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            List<String> alle = new ArrayList<>(Z9Figuren.SOORTEN.keySet());
            for (int i = 0; i < alle.size(); i++) {
                zet(p, alle.get(i), p.blockPosition().offset((i % 8 - 4) * 5, 0, 4 + (i / 8) * 5));
            }
            c.getSource().sendSuccess(() -> Component.literal(alle.size() + " figuren"), false);
            return alle.size();
        }));
        z.then(Commands.literal("zet").then(Commands.argument("figuur", StringArgumentType.word()).suggests((c, b) -> {
            Z9Figuren.SOORTEN.keySet().forEach(b::suggest);
            return b.buildFuture();
        }).executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            return zet(p, StringArgumentType.getString(c, "figuur"), p.blockPosition()) ? 1 : 0;
        })));
        z.then(Commands.literal("dingen").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            List<String> alle = new ArrayList<>(Z9Dingen.SOORTEN.keySet());
            alle.removeIf(s -> s.equals("vlecht") || s.startsWith("pak_"));
            for (int i = 0; i < alle.size(); i++) {
                BlockPos b = grond(p.level(), p.blockPosition().offset((i % 8 - 4) * 7, 0, 4 + (i / 8) * 7));
                p.level().setBlock(b, Z9Dingen.BLOKKEN.get(alle.get(i)).get().defaultBlockState().setValue(Z9Ding.DRAAI, 8), Block.UPDATE_ALL);
            }
            c.getSource().sendSuccess(() -> Component.literal(alle.size() + " losse modellen"), false);
            return alle.size();
        }));
        z.then(Commands.literal("weg").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            List<Z9Figuur> l = p.level().getEntitiesOfClass(Z9Figuur.class, p.getBoundingBox().inflate(96), f -> f.npcId().isEmpty());
            l.forEach(Z9Figuur::discard);
            c.getSource().sendSuccess(() -> Component.literal(l.size() + " figuren weg"), false);
            return l.size();
        }));
        event.getDispatcher().register(VadsrijkCommando.wortel(z));
    }

    private static BlockPos grond(ServerLevel sl, BlockPos b) {
        return sl.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, b);
    }

    private static boolean zet(ServerPlayer p, String naam, BlockPos b) {
        var type = Z9Figuren.type(naam);
        Z9Figuur f = type == null ? null : type.create(p.level(), EntitySpawnReason.COMMAND);
        if (f == null) {
            return false;
        }
        BlockPos s = grond(p.level(), b);
        f.snapTo(s.getX() + 0.5, s.getY(), s.getZ() + 0.5, 180f, 0f);
        f.setYHeadRot(180f);
        f.setYBodyRot(180f);
        f.setCustomName(Component.literal(naam));
        f.setCustomNameVisible(true);
        return p.level().addFreshEntity(f);
    }
}
