package nl.juiced.guhs.feature.vadsrijk.zone9.wereld;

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
 * Het Vadsrijk zone 9 "Het Opengeslagen Boek", the world slice: the areas {@link Z9WereldPlekken#GEBIEDEN} into kern {@link Gebieden},
 * the biome per area ({@link #biome}) and the dev commands {@code /guhs vadsrijk z9wereld plek <id>} / {@code gebied}. The map tiles come
 * from tools/vadsrijk/zone9. The zone gate keeps zone 9 closed until {@code zones open 9}.
 */
public final class Z9Wereld {
    /**
     * The zone's biome ids (without "vadsrijk_"), appended to VadsrijkBiomen.IDS. EMPTY until the wereld slice adds the biome json's
     * (data/guhs/worldgen/biome/vadsrijk_boek*.json: boek, boek_inkt, boek_vouw, boek_kaft, boek_doorn, boek_legger); then {@link #biome}
     * answers and the Kleine Zone's placeholder biome is gone here.
     */
    public static final List<String> BIOMEN = List.of();

    private Z9Wereld() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener((ServerAboutToStartEvent e) -> gebieden());
        NeoForge.EVENT_BUS.addListener(Z9Wereld::commandos);
    }

    static void gebieden() {
        List<Z9WereldPlekken.Gebied> g = Z9WereldPlekken.GEBIEDEN;
        for (int i = g.size() - 1; i >= 0; i--) {
            Gebieden.voegVooraan(g.get(i).kern());
        }
    }

    /** The zone-9 biome id at block x/z, or null outside the zone / while its biomes do not exist yet (VadsrijkBiomen asks). */
    @Nullable
    public static String biome(int x, int z) {
        if (BIOMEN.isEmpty()) {
            return null;
        }
        Z9WereldPlekken.Gebied g = Z9WereldPlekken.gebied(x + 0.5, z + 0.5);
        return g != null && BIOMEN.contains(g.biome()) ? g.biome() : null;
    }

    private static LiteralArgumentBuilder<CommandSourceStack> dev(String naam) {
        return Commands.literal(naam).requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS));
    }

    static int naar(CommandSourceStack src, @Nullable BlockPos b) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer p = src.getPlayerOrException();
        ServerLevel sl = Vadsrijk.level(p.level().getServer());
        if (b == null || sl == null) {
            src.sendFailure(Component.literal("Onbekende plek (zie Z9_IDS.md / POI_Z9.md)"));
            return 0;
        }
        if (!Vadsrijk.in(p)) {
            VadsrijkCommando.naarBinnen(p, false);
        }
        p.teleport(new TeleportTransition(sl, Vec3.atBottomCenterOf(b), Vec3.ZERO, p.getYRot(), 0f, TeleportTransition.DO_NOTHING));
        return 1;
    }

    private static void commandos(RegisterCommandsEvent event) {
        LiteralArgumentBuilder<CommandSourceStack> w = Commands.literal("z9wereld");
        w.then(dev("plek").then(Commands.argument("id", StringArgumentType.string()).suggests((c, b) -> {
            Z9WereldPlekken.ALLE.keySet().stream().sorted().forEach(b::suggest);
            return b.buildFuture();
        }).executes(c -> naar(c.getSource(), Z9WereldPlekken.plek(StringArgumentType.getString(c, "id"))))));
        w.then(dev("gebied").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            Z9WereldPlekken.Gebied k = Z9WereldPlekken.gebied(p.getX(), p.getY(), p.getZ());
            Gebieden.Gebied g = Gebieden.op(p.getX(), p.getY(), p.getZ());
            c.getSource().sendSuccess(() -> Component.literal("gebied " + (k == null ? "-" : k.id() + " (biome vadsrijk_" + k.biome() + ", lv "
                    + k.kern().minLevel() + "-" + k.kern().maxLevel() + (k.stad() ? ", stad" : k.veilig() ? ", veilig" : ", jacht") + ")")
                    + ", kern-gebied " + (g == null ? "-" : g.id())), false);
            return 1;
        }));
        event.getDispatcher().register(VadsrijkCommando.wortel(w));
    }
}
