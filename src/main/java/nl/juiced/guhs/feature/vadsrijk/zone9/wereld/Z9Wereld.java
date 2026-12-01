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
    /** The zone's biome ids (without "vadsrijk_"), appended to VadsrijkBiomen.IDS; tools/vadsrijk/zone9/biomen9.py writes the json's and names. */
    public static final List<String> BIOMEN = List.of("boek", "boek_inkt", "boek_vouw", "boek_kaft", "boek_doorn", "boek_legger");
    /** Half the width of the strip along an ink stream that has the ink's water colour. */
    private static final double INKT_BREED = 6;

    private Z9Wereld() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener((ServerAboutToStartEvent e) -> gebieden());
        NeoForge.EVENT_BUS.addListener(Z9Wereld::commandos);
        Z9Wegen.ALLE.forEach((naam, w) -> nl.juiced.guhs.feature.vadsrijk.kern.mob.Spawners.registreerPad("z9:" + naam, w.punten(), w.breedte()));
    }

    static void gebieden() {
        List<Z9WereldPlekken.Gebied> g = Z9WereldPlekken.GEBIEDEN;
        for (int i = g.size() - 1; i >= 0; i--) {
            Gebieden.voegVooraan(g.get(i).kern());
        }
    }

    /**
     * The zone-9 biome id at block x/z, or null outside the zone (VadsrijkBiomen asks). The inkpot and a strip along both ink streams have the
     * ink's biome (the water there is ink), never the brook in the fold.
     */
    @Nullable
    public static String biome(int x, int z) {
        Z9WereldPlekken.Gebied g = Z9WereldPlekken.gebied(x + 0.5, z + 0.5);
        if (g != null && x >= 5952 && inkt(x + 0.5, z + 0.5)) {
            return "boek_inkt";
        }
        return g != null && BIOMEN.contains(g.biome()) ? g.biome() : null;
    }

    private static boolean inkt(double x, double z) {
        if (x < 5940 || x > 6232 || z < -1200 || z > -1060) {
            return false;
        }
        double dx = x - 6080.5, dz = z + 1107.5;
        if (dx * dx + dz * dz <= 22 * 22) {
            return true;
        }
        for (int[][] s : Z9Wegen.INKTSTROMEN) {
            for (int i = 1; i < s.length; i++) {
                double ax = s[i - 1][0], az = s[i - 1][1], bx = s[i][0] - ax, bz = s[i][1] - az, l = bx * bx + bz * bz;
                double t = l == 0 ? 0 : Math.clamp(((x - ax) * bx + (z - az) * bz) / l, 0, 1);
                double ex = x - ax - bx * t, ez = z - az - bz * t;
                if (ex * ex + ez * ez <= INKT_BREED * INKT_BREED) {
                    return true;
                }
            }
        }
        return false;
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
