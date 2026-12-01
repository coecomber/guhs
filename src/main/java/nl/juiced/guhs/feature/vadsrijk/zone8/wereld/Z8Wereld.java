package nl.juiced.guhs.feature.vadsrijk.zone8.wereld;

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
 * Het Vadsrijk zone 8 "Het Ridderrijk", the world slice: the areas {@link Z8WereldPlekken#GEBIEDEN} into kern {@link Gebieden}, the
 * biome per area ({@link #biome}) and the dev commands {@code /guhs vadsrijk z8wereld plek <id>} / {@code gebied}. The map tiles come
 * from tools/vadsrijk/zone8 ({@code maak_kaart.py --zone 8}). The zone gate keeps zone 8 closed until {@code zones open 8}.
 */
public final class Z8Wereld {
    /** The zone's biome ids (without "vadsrijk_"), appended to VadsrijkBiomen.IDS; tools/vadsrijk/zone8/biomen8.py writes the json's and names. */
    public static final List<String> BIOMEN = List.of("ridderrijk_hert", "ridderrijk_zwaan", "ridderrijk_beer", "ridderrijk_das", "ridderrijk_veld", "ridderrijk_kroonheuvel",
            "ridderrijk_jachtbos", "ridderrijk_hertenbos", "ridderrijk_dassenland", "ridderrijk_kust", "ridderrijk_velden", "ridderrijk");

    private Z8Wereld() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener((ServerAboutToStartEvent e) -> gebieden());
        NeoForge.EVENT_BUS.addListener(Z8Wereld::commandos);
        Z8Wegen.ALLE.forEach((naam, w) -> nl.juiced.guhs.feature.vadsrijk.kern.mob.Spawners.registreerPad("z8:" + naam, w.punten(), w.breedte()));
    }

    static void gebieden() {
        List<Z8WereldPlekken.Gebied> g = Z8WereldPlekken.GEBIEDEN;
        for (int i = g.size() - 1; i >= 0; i--) {
            Z8WereldPlekken.Gebied k = g.get(i);
            Gebieden.voegVooraan(new Gebieden.Gebied(k.id(), k.x1(), k.z1(), k.x2(), k.z2(), k.minLevel(), k.maxLevel(), k.stad()));
        }
    }

    /** The zone-8 biome id at block x/z, or null outside the zone (VadsrijkBiomen asks). */
    @Nullable
    public static String biome(int x, int z) {
        Z8WereldPlekken.Gebied g = Z8WereldPlekken.gebied(x + 0.5, z + 0.5);
        return g != null && BIOMEN.contains(g.biome()) ? g.biome() : null;
    }

    private static LiteralArgumentBuilder<CommandSourceStack> dev(String naam) {
        return Commands.literal(naam).requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS));
    }

    static int naar(CommandSourceStack src, @Nullable BlockPos b) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer p = src.getPlayerOrException();
        ServerLevel sl = Vadsrijk.level(p.level().getServer());
        if (b == null || sl == null) {
            src.sendFailure(Component.literal("Onbekende plek (zie Z8_IDS.md / POI_Z8.md)"));
            return 0;
        }
        if (!Vadsrijk.in(p)) {
            VadsrijkCommando.naarBinnen(p, false);
        }
        p.teleport(new TeleportTransition(sl, Vec3.atBottomCenterOf(b), Vec3.ZERO, p.getYRot(), 0f, TeleportTransition.DO_NOTHING));
        return 1;
    }

    private static void commandos(RegisterCommandsEvent event) {
        LiteralArgumentBuilder<CommandSourceStack> w = Commands.literal("z8wereld");
        w.then(dev("plek").then(Commands.argument("id", StringArgumentType.string()).suggests((c, b) -> {
            Z8WereldPlekken.ALLE.keySet().stream().sorted().forEach(b::suggest);
            return b.buildFuture();
        }).executes(c -> naar(c.getSource(), Z8WereldPlekken.plek(StringArgumentType.getString(c, "id"))))));
        w.then(dev("gebied").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            Z8WereldPlekken.Gebied k = Z8WereldPlekken.gebied(p.getX(), p.getZ());
            Gebieden.Gebied g = Gebieden.op(p.getX(), p.getY(), p.getZ());
            c.getSource().sendSuccess(() -> Component.literal("gebied " + (k == null ? "-" : k.id() + " (biome vadsrijk_" + k.biome() + ", lv "
                    + k.minLevel() + "-" + k.maxLevel() + (k.stad() ? ", stad" : "") + ")") + ", kern-gebied " + (g == null ? "-" : g.id())), false);
            return 1;
        }));
        event.getDispatcher().register(VadsrijkCommando.wortel(w));
    }
}
