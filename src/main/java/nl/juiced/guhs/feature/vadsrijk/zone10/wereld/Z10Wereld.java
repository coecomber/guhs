package nl.juiced.guhs.feature.vadsrijk.zone10.wereld;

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
 * Het Vadsrijk zone 10 "De Holle Berg" (z10-contract; the land slice owns it after the contract): the areas {@link Z10WereldPlekken#GEBIEDEN}
 * into kern {@link Gebieden} (their turned ovals and strips into {@link Gebieden#VORMEN}),
 * the biome per area ({@link #biome}) and the dev commands {@code /guhs vadsrijk zone10wereld plek <id>} / {@code gebied}. The map tiles come
 * from tools/vadsrijk/zone10 (land) and the hall slices. The zone gate keeps zone 10 closed until {@code zones open 10}.
 */
public final class Z10Wereld {
    /**
     * The zone's biome ids (without "vadsrijk_"), appended to VadsrijkBiomen.IDS. EMPTY until the wereld slice adds the biome json's
     * (data/guhs/worldgen/biome/vadsrijk_holleberg*.json; the areas name theirs: holleberg, holleberg_voet, holleberg_keizerkant); then
     * {@link #biome} answers and kieszone B/C's placeholder biome is gone here. (A biome is per column: the halls under the mountain share it.)
     */
    public static final List<String> BIOMEN = List.of("holleberg", "holleberg_voet", "holleberg_keizerkant");   // z10-land: json's by tools/vadsrijk/zone10/biomen10.py

    private Z10Wereld() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener((ServerAboutToStartEvent e) -> gebieden());
        NeoForge.EVENT_BUS.addListener(Z10Wereld::commandos);
    }

    static void gebieden() {
        List<Z10WereldPlekken.Gebied> g = Z10WereldPlekken.GEBIEDEN;
        for (int i = g.size() - 1; i >= 0; i--) {
            Gebieden.voegVooraan(g.get(i).kern());
            if (g.get(i).vorm() != null) {
                Gebieden.VORMEN.put(g.get(i).id(), g.get(i).vorm());
            }
        }
    }

    /** The zone-9 biome id at block x/z, or null outside the zone / while its biomes do not exist yet (VadsrijkBiomen asks). */
    @Nullable
    public static String biome(int x, int z) {
        if (BIOMEN.isEmpty()) {
            return null;
        }
        Z10WereldPlekken.Gebied g = Z10WereldPlekken.gebied(x + 0.5, z + 0.5);
        return g != null && BIOMEN.contains(g.biome()) ? g.biome() : null;
    }

    private static LiteralArgumentBuilder<CommandSourceStack> dev(String naam) {
        return Commands.literal(naam).requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS));
    }

    static int naar(CommandSourceStack src, @Nullable BlockPos b) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer p = src.getPlayerOrException();
        ServerLevel sl = Vadsrijk.level(p.level().getServer());
        if (b == null || sl == null) {
            src.sendFailure(Component.translatable("vadsrijk.zone10.plek.onbekend"));
            return 0;
        }
        if (!Vadsrijk.in(p)) {
            VadsrijkCommando.naarBinnen(p, false);
        }
        p.teleport(new TeleportTransition(sl, Vec3.atBottomCenterOf(b), Vec3.ZERO, p.getYRot(), 0f, TeleportTransition.DO_NOTHING));
        return 1;
    }

    private static void commandos(RegisterCommandsEvent event) {
        LiteralArgumentBuilder<CommandSourceStack> w = Commands.literal("zone10wereld");
        w.then(dev("plek").then(Commands.argument("id", StringArgumentType.string()).suggests((c, b) -> {
            Z10WereldPlekken.ALLE.keySet().stream().sorted().forEach(b::suggest);
            return b.buildFuture();
        }).executes(c -> naar(c.getSource(), Z10WereldPlekken.plek(StringArgumentType.getString(c, "id"))))));
        w.then(dev("gebied").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            Z10WereldPlekken.Gebied k = Z10WereldPlekken.gebied(p.getX(), p.getY(), p.getZ());
            Gebieden.Gebied g = Gebieden.op(p.getX(), p.getY(), p.getZ());
            c.getSource().sendSuccess(() -> Component.literal("gebied " + (k == null ? "-" : k.id() + " (biome vadsrijk_" + k.biome() + ", lv "
                    + k.kern().minLevel() + "-" + k.kern().maxLevel() + ", " + k.soort().name().toLowerCase(java.util.Locale.ROOT) + ", hal " + k.hal() + ")")
                    + ", kern-gebied " + (g == null ? "-" : g.id())), false);
            return 1;
        }));
        event.getDispatcher().register(VadsrijkCommando.wortel(w));
    }
}
