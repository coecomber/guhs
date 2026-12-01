package nl.juiced.guhs.feature.vadsrijk.zone9.wezens;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import javax.annotation.Nullable;

import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import nl.juiced.guhs.feature.vadsrijk.huisdieren.Huisdier;
import nl.juiced.guhs.feature.vadsrijk.huisdieren.Huisdieren;
import nl.juiced.guhs.feature.vadsrijk.kern.Vadsrijk;
import nl.juiced.guhs.feature.vadsrijk.kern.VadsrijkCommando;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.BasisTypes;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.LootBundel;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.LootTabel;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.LootTabellen;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.Rollen;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.Zeldzaamheid;
import nl.juiced.guhs.feature.vadsrijk.kern.mob.Affix;
import nl.juiced.guhs.feature.vadsrijk.kern.mob.VadsrijkMob;
import nl.juiced.guhs.feature.vadsrijk.zone9.wezens.loot.Z9Loot;
import nl.juiced.guhs.feature.vadsrijk.zone9.wezens.mob.Z9Wezen;

/**
 * Dev command {@code /guhs vadsrijk z9wezens ...} (op level 2):
 * <pre>
 *   spawn &lt;soort&gt; [level] [elite]     one creature 4 blocks in front of you
 *   alle [level]                      every kind in a row in front of you (no AI)
 *   blij                              cheers up every zone-9 creature within 16 blocks
 *   tp &lt;plek&gt;                         to a spawn spot or a leader
 *   set &lt;set&gt; [level] | sieraden | wapens | huisdieren | loot &lt;soort&gt; [level] [elite]
 *   vlek                              the ink blot on your screen
 *   plekken | spawners | opruimen
 * </pre>
 */
public final class Z9WezensCommando {
    private Z9WezensCommando() {
    }

    private static final Map<String, List<String>> UITRUSTING = Map.of("kaft", Z9Loot.KAFT, "vouw", Z9Loot.VOUW, "inkt", Z9Loot.INKT);

    private static LiteralArgumentBuilder<CommandSourceStack> dev(String naam) {
        return Commands.literal(naam);
    }

    static void register(RegisterCommandsEvent event) {
        LiteralArgumentBuilder<CommandSourceStack> b = Commands.literal("z9wezens").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS));
        b.then(dev("spawn").then(soort().executes(c -> spawn(c, 82, false))
                .then(Commands.argument("level", IntegerArgumentType.integer(1, 100)).executes(c -> spawn(c, IntegerArgumentType.getInteger(c, "level"), false))
                        .then(Commands.argument("elite", BoolArgumentType.bool())
                                .executes(c -> spawn(c, IntegerArgumentType.getInteger(c, "level"), BoolArgumentType.getBool(c, "elite")))))));
        b.then(dev("alle").executes(c -> alle(c, 82)).then(Commands.argument("level", IntegerArgumentType.integer(1, 100))
                .executes(c -> alle(c, IntegerArgumentType.getInteger(c, "level")))));
        b.then(dev("blij").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            List<Z9Wezen> l = p.level().getEntitiesOfClass(Z9Wezen.class, p.getBoundingBox().inflate(16), w -> !w.geplofd());
            l.forEach(w -> w.krijgSchade(w.vads() + 1, null));
            return zeg(c, l.size() + " wezens opgevrolijkt.");
        }));
        b.then(dev("tp").then(Commands.argument("plek", StringArgumentType.word())
                .suggests((c, s) -> SharedSuggestionProvider.suggest(Z9WezensPlekken.tpPlekken().keySet(), s)).executes(Z9WezensCommando::tp)));
        b.then(dev("set").then(Commands.argument("set", StringArgumentType.word()).suggests((c, s) -> SharedSuggestionProvider.suggest(UITRUSTING.keySet(), s))
                .executes(c -> set(c, 82)).then(Commands.argument("level", IntegerArgumentType.integer(1, 100))
                        .executes(c -> set(c, IntegerArgumentType.getInteger(c, "level"))))));
        b.then(dev("sieraden").executes(c -> lijst(c, Z9Loot.SIERADEN, 82)));
        b.then(dev("wapens").executes(c -> lijst(c, Z9Loot.WAPENS, 82)).then(Commands.argument("level", IntegerArgumentType.integer(1, 100))
                .executes(c -> lijst(c, Z9Loot.WAPENS, IntegerArgumentType.getInteger(c, "level")))));
        b.then(dev("huisdieren").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            for (Huisdier h : Z9WezensRegistry.HUISDIEREN) {
                Huisdieren.geef(p, h.id());
            }
            return zeg(c, "Beide zone-9-huisdieren (druk P).");
        }));
        b.then(dev("loot").then(soort().executes(c -> loot(c, 82, false))
                .then(Commands.argument("level", IntegerArgumentType.integer(1, 100)).executes(c -> loot(c, IntegerArgumentType.getInteger(c, "level"), false))
                        .then(Commands.argument("elite", BoolArgumentType.bool())
                                .executes(c -> loot(c, IntegerArgumentType.getInteger(c, "level"), BoolArgumentType.getBool(c, "elite")))))));
        b.then(dev("vlek").executes(c -> {
            nl.juiced.guhs.feature.vadsrijk.zone9.wezens.mob.BoekWezens.Inktvlek.vlek(c.getSource().getPlayerOrException(), 50);
            return zeg(c, "Een vlek op je scherm.");
        }));
        b.then(dev("plekken").executes(c -> {
            StringBuilder sb = new StringBuilder("Zone-9-wezensplekken:");
            Z9WezensPlekken.POI.forEach((id, p) -> sb.append("\n ").append(id).append(" ").append(p.toShortString()).append(" ").append(Z9WezensSpawners.gebiedOp(p)));
            return zeg(c, sb.toString());
        }));
        b.then(dev("spawners").executes(c -> zeg(c, Z9WezensSpawners.ALLE.size() + " zone-9-spawners, max levend per gebied " + Z9WezensSpawners.MAX_PER_GEBIED
                + " (totaal " + Z9WezensSpawners.maxTotaal() + ").")));
        b.then(dev("opruimen").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            List<Entity> l = new ArrayList<>(p.level().getEntitiesOfClass(Z9Wezen.class, new AABB(p.blockPosition()).inflate(64)));
            l.forEach(Entity::discard);
            return zeg(c, l.size() + " opgeruimd.");
        }));
        event.getDispatcher().register(VadsrijkCommando.wortel(b));
    }

    private static com.mojang.brigadier.builder.RequiredArgumentBuilder<CommandSourceStack, String> soort() {
        return Commands.argument("soort", StringArgumentType.word()).suggests((c, s) -> SharedSuggestionProvider.suggest(Z9WezensRegistry.SOORTEN.keySet(), s));
    }

    private static int zeg(CommandContext<CommandSourceStack> c, String s) {
        c.getSource().sendSuccess(() -> Component.literal(s), false);
        return 1;
    }

    private static int fout(CommandContext<CommandSourceStack> c, String s) {
        c.getSource().sendFailure(Component.literal(s));
        return 0;
    }

    /** Makes one creature at a spot (level, elite with these affixes). */
    @Nullable
    public static Entity maak(ServerLevel sl, String soort, Vec3 pos, float yaw, int level, boolean elite, EnumSet<Affix> af) {
        var holder = Z9WezensRegistry.SOORTEN.get(soort);
        Entity e = holder == null ? null : holder.get().create(sl, EntitySpawnReason.COMMAND);
        if (e == null) {
            return null;
        }
        e.snapTo(pos.x, pos.y, pos.z, yaw, 0);
        if (e instanceof VadsrijkMob m) {
            m.stelIn(level, null, elite, af);
            m.setYBodyRot(yaw);
        }
        sl.addFreshEntity(e);
        return e;
    }

    private static int spawn(CommandContext<CommandSourceStack> c, int level, boolean elite) throws CommandSyntaxException {
        ServerPlayer p = c.getSource().getPlayerOrException();
        String soort = StringArgumentType.getString(c, "soort");
        EnumSet<Affix> af = EnumSet.noneOf(Affix.class);
        if (elite) {
            Affix[] alle = Affix.values();
            af.add(alle[p.getRandom().nextInt(alle.length)]);
        }
        Vec3 voor = p.position().add(p.getLookAngle().multiply(1, 0, 1).normalize().scale(4));
        Entity e = maak(p.level(), soort, new Vec3(voor.x, p.getY(), voor.z), p.getYRot() + 180, level, elite, af);
        if (e == null) {
            return fout(c, "Dat ken ik niet: " + soort + ". Kies uit " + Z9WezensRegistry.SOORTEN.keySet());
        }
        return zeg(c, soort + " gemaakt (level " + level + (elite ? ", elite " + af : "") + ").");
    }

    private static int alle(CommandContext<CommandSourceStack> c, int level) throws CommandSyntaxException {
        ServerPlayer p = c.getSource().getPlayerOrException();
        int i = 0;
        double x0 = p.getX() - Z9WezensRegistry.SOORTEN.size() * 1.5;
        for (String n : Z9WezensRegistry.SOORTEN.keySet()) {
            Entity e = maak(p.level(), n, new Vec3(x0 + i++ * 3 + 1.5, p.getY(), p.getZ() + 6), 180, level, false, EnumSet.noneOf(Affix.class));
            if (e instanceof net.minecraft.world.entity.Mob m) {
                m.setNoAi(true);
            }
        }
        return zeg(c, i + " wezens op een rij (level " + level + "). '/guhs vadsrijk z9wezens blij' vrolijkt ze op.");
    }

    private static int tp(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        ServerPlayer p = c.getSource().getPlayerOrException();
        String w = StringArgumentType.getString(c, "plek");
        BlockPos b = Z9WezensPlekken.tpPlekken().get(w);
        ServerLevel sl = Vadsrijk.level(c.getSource().getServer());
        if (b == null || sl == null) {
            return fout(c, "Onbekende plek: " + w + ". Kies uit " + Z9WezensPlekken.tpPlekken().keySet());
        }
        if (!Vadsrijk.in(p)) {
            VadsrijkCommando.naarBinnen(p, false);
        }
        sl.getChunk(b);
        int y = Math.max(b.getY(), sl.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, b.getX(), b.getZ()));
        p.teleportTo(sl, b.getX() + 0.5, y + 0.1, b.getZ() + 0.5, Set.of(), p.getYRot(), p.getXRot(), true);
        return zeg(c, "Naar " + w + " (" + b.getX() + ", " + y + ", " + b.getZ() + ", " + Z9WezensSpawners.gebiedOp(b) + ").");
    }

    private static int set(CommandContext<CommandSourceStack> c, int level) throws CommandSyntaxException {
        String set = StringArgumentType.getString(c, "set");
        if (!UITRUSTING.containsKey(set)) {
            return fout(c, "Kies uit " + UITRUSTING.keySet());
        }
        return lijst(c, UITRUSTING.get(set), level);
    }

    private static int lijst(CommandContext<CommandSourceStack> c, List<String> ids, int level) throws CommandSyntaxException {
        ServerPlayer p = c.getSource().getPlayerOrException();
        int n = 0;
        for (String id : ids) {
            var t = BasisTypes.van(id);
            if (t != null) {
                p.getInventory().add(Rollen.stack(Rollen.rol(t, level, Zeldzaamheid.EPISCH, p.getRandom())));
                n++;
            }
        }
        return zeg(c, n + " stukken (level " + level + ", Episch).");
    }

    private static int loot(CommandContext<CommandSourceStack> c, int level, boolean elite) throws CommandSyntaxException {
        ServerPlayer p = c.getSource().getPlayerOrException();
        String soort = StringArgumentType.getString(c, "soort");
        LootTabel t = LootTabellen.van("z9wezens:" + soort + (elite ? "_elite" : ""));
        if (t == null) {
            return fout(c, "Geen buittabel voor " + soort);
        }
        LootTabel.Resultaat r = t.rol(level, p.getRandom());
        LootBundel.laatVallen(p, p.position().add(p.getLookAngle().scale(2)), r, elite ? 1 : 0);
        return zeg(c, "Buit van " + soort + ": " + r.items().size() + " items, " + r.munten() + " munten.");
    }
}
