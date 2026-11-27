package nl.juiced.guhs.feature.vadsrijk.zone7.wereld;

import java.util.List;

import javax.annotation.Nullable;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;
import nl.juiced.guhs.feature.vadsrijk.kern.Gebieden;
import nl.juiced.guhs.feature.vadsrijk.kern.Vadsrijk;
import nl.juiced.guhs.feature.vadsrijk.kern.VadsrijkCommando;

/**
 * Het Vadsrijk zone 7 "Vadswatt" (Het Vadswattse Land), the world slice: the map tiles come from tools/vadsrijk/zone7 via
 * {@code maak_kaart.py --zone 7} and are placed by kern's KaartFeature like the other zones. This class adds:
 * <ul>
 *   <li>the areas {@link Z7WereldPlekken#GEBIEDEN} (levels 62-70; the city inside the wall is a town = safe for now) into kern
 *       {@link Gebieden};</li>
 *   <li>the biome "Het Vadsrijk - &lt;gebied&gt;" per area ({@link #biome}, asked by VadsrijkBiomen);</li>
 *   <li>dev commands {@code /guhs vadsrijk z7wereld plek <id>} (every spot + every contraption anchor) and {@code gebied}.</li>
 * </ul>
 * No quests, NPCs or contraption logic here (later slices). The zone gate (VadsrijkZones.Z7, ZonePoort) keeps zone 7 closed until
 * {@code /guhs vadsrijk zones open 7}.
 */
public final class Z7Wereld {
    private Z7Wereld() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener((ServerAboutToStartEvent e) -> gebieden());
        NeoForge.EVENT_BUS.addListener(Z7Wereld::commandos);
    }

    static void gebieden() {
        List<Z7WereldPlekken.Gebied> g = Z7WereldPlekken.GEBIEDEN;
        for (int i = g.size() - 1; i >= 0; i--) {
            Z7WereldPlekken.Gebied k = g.get(i);
            Gebieden.voegVooraan(new Gebieden.Gebied(k.id(), k.x1(), k.z1(), k.x2(), k.z2(), k.minLevel(), k.maxLevel(), k.stad()));
        }
    }

    /** The zone-7 biome id at block x/z ("vadswatt_stad", ...), or null outside zone 7's tiles (VadsrijkBiomen asks). */
    @Nullable
    public static String biome(int x, int z) {
        Z7WereldPlekken.Gebied g = Z7WereldPlekken.gebied(x + 0.5, z + 0.5);
        return g == null ? null : g.biome();
    }

    private static LiteralArgumentBuilder<CommandSourceStack> dev(String naam) {
        return Commands.literal(naam).requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS));
    }

    static int naar(CommandSourceStack src, @Nullable BlockPos b) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer p = src.getPlayerOrException();
        ServerLevel sl = Vadsrijk.level(p.level().getServer());
        if (b == null || sl == null) {
            src.sendFailure(Component.literal("Onbekende plek (zie POI_Z7.md)"));
            return 0;
        }
        if (!Vadsrijk.in(p)) {
            VadsrijkCommando.naarBinnen(p, false);
        }
        p.teleport(new TeleportTransition(sl, Vec3.atBottomCenterOf(b), Vec3.ZERO, p.getYRot(), 0f, TeleportTransition.DO_NOTHING));
        return 1;
    }

    private static void commandos(RegisterCommandsEvent event) {
        LiteralArgumentBuilder<CommandSourceStack> w = Commands.literal("z7wereld");
        w.then(dev("plek").then(Commands.argument("id", StringArgumentType.string()).suggests((c, b) -> {
            Z7WereldPlekken.ALLE.keySet().forEach(b::suggest);
            return b.buildFuture();
        }).executes(c -> naar(c.getSource(), Z7WereldPlekken.plek(StringArgumentType.getString(c, "id"))))));
        w.then(dev("gebied").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            Z7WereldPlekken.Gebied k = Z7WereldPlekken.gebied(p.getX(), p.getZ());
            Gebieden.Gebied g = Gebieden.op(p.getX(), p.getY(), p.getZ());
            c.getSource().sendSuccess(() -> Component.literal("gebied " + (k == null ? "-" : k.id() + " (biome vadsrijk_" + k.biome() + ", lv "
                    + k.minLevel() + "-" + k.maxLevel() + (k.stad() ? ", stad" : "") + ")") + ", kern-gebied " + (g == null ? "-" : g.id())), false);
            return 1;
        }));
        event.getDispatcher().register(VadsrijkCommando.wortel(w));
    }
}
