package nl.juiced.guhs.feature.vadsrijk.zone10.wezens;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.LinkedHashMap;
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
import nl.juiced.guhs.feature.vadsrijk.zone10.wezens.figuren.Z10Figuren;
import nl.juiced.guhs.feature.vadsrijk.zone10.wezens.figuren.Z10Figuur;
import nl.juiced.guhs.feature.vadsrijk.zone10.wezens.loot.Z10Loot;
import nl.juiced.guhs.feature.vadsrijk.zone10.wezens.mob.Z10Wezen;

/**
 * Dev command {@code /guhs vadsrijk zone10wezens ...} (op level 2):
 * <pre>
 *   spawn &lt;soort&gt; [level] [elite]     one creature 4 blocks in front of you
 *   alle [level]                      every kind in a row in front of you (no AI)
 *   blij                              cheers up every zone-10 creature within 16 blocks
 *   tp &lt;plek&gt;                         to a spawn spot
 *   set &lt;set&gt; [level] | sieraden | wapens | huisdieren | loot &lt;soort&gt; [level] [elite]
 *   figuren | figuur &lt;rol&gt; | wiebel | plekken | spawners | opruimen
 * </pre>
 */
public final class Z10WezensCommando {
    private Z10WezensCommando() {
    }

    private static final Map<String, List<String>> UITRUSTING = new LinkedHashMap<>();

    static {
        UITRUSTING.put("stut", Z10Loot.STUT);
        UITRUSTING.put("smokkel", Z10Loot.SMOKKEL);
        UITRUSTING.put("zoem", Z10Loot.ZOEM);
        UITRUSTING.put("bergwerk", Z10Loot.BERGWERK);
        UITRUSTING.put("mijnkoning", Z10Loot.MIJNKONING);
        UITRUSTING.put("persvilt_r", Z10Loot.PERSVILT_R);
        UITRUSTING.put("persvilt_j", Z10Loot.PERSVILT_J);
        UITRUSTING.put("persvilt_m", Z10Loot.PERSVILT_M);
    }

    static void register(RegisterCommandsEvent event) {
        LiteralArgumentBuilder<CommandSourceStack> b = Commands.literal("zone10wezens").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS));
        b.then(Commands.literal("spawn").then(soort().executes(c -> spawn(c, 87, false))
                .then(Commands.argument("level", IntegerArgumentType.integer(1, 100)).executes(c -> spawn(c, IntegerArgumentType.getInteger(c, "level"), false))
                        .then(Commands.argument("elite", BoolArgumentType.bool())
                                .executes(c -> spawn(c, IntegerArgumentType.getInteger(c, "level"), BoolArgumentType.getBool(c, "elite")))))));
        b.then(Commands.literal("alle").executes(c -> alle(c, 87)).then(Commands.argument("level", IntegerArgumentType.integer(1, 100))
                .executes(c -> alle(c, IntegerArgumentType.getInteger(c, "level")))));
        b.then(Commands.literal("blij").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            List<Z10Wezen> l = p.level().getEntitiesOfClass(Z10Wezen.class, p.getBoundingBox().inflate(16), w -> !w.geplofd());
            l.forEach(w -> w.krijgSchade(w.vads() + 1, p));
            return zeg(c, l.size() + " wezens opgevrolijkt.");
        }));
        b.then(Commands.literal("tp").then(Commands.argument("plek", StringArgumentType.word())
                .suggests((c, s) -> SharedSuggestionProvider.suggest(Z10WezensPlekken.tpPlekken().keySet(), s)).executes(Z10WezensCommando::tp)));
        b.then(Commands.literal("set").then(Commands.argument("set", StringArgumentType.word()).suggests((c, s) -> SharedSuggestionProvider.suggest(UITRUSTING.keySet(), s))
                .executes(c -> set(c, 88)).then(Commands.argument("level", IntegerArgumentType.integer(1, 100))
                        .executes(c -> set(c, IntegerArgumentType.getInteger(c, "level"))))));
        b.then(Commands.literal("sieraden").executes(c -> lijst(c, Z10Loot.SIERADEN, 88)));
        b.then(Commands.literal("wapens").executes(c -> lijst(c, Z10Loot.WAPENS, 88)).then(Commands.argument("level", IntegerArgumentType.integer(1, 100))
                .executes(c -> lijst(c, Z10Loot.WAPENS, IntegerArgumentType.getInteger(c, "level")))));
        b.then(Commands.literal("huisdieren").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            for (Huisdier h : Z10Huisdieren.HUISDIEREN) {
                Huisdieren.geef(p, h.id());
            }
            return zeg(c, "De vijf huisdieren van De Holle Berg (druk P).");
        }));
        b.then(Commands.literal("loot").then(soort().executes(c -> loot(c, 88, false))
                .then(Commands.argument("level", IntegerArgumentType.integer(1, 100)).executes(c -> loot(c, IntegerArgumentType.getInteger(c, "level"), false))
                        .then(Commands.argument("elite", BoolArgumentType.bool())
                                .executes(c -> loot(c, IntegerArgumentType.getInteger(c, "level"), BoolArgumentType.getBool(c, "elite")))))));
        b.then(Commands.literal("wiebel").executes(c -> {
            WiebelPayload.stuur(c.getSource().getPlayerOrException(), 40);
            return zeg(c, "Je beeld wiebelt even (alleen bij Effecten: Vol).");
        }));
        b.then(Commands.literal("figuren").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            List<String> alle = new ArrayList<>(Z10Figuren.TYPES.keySet());
            for (int i = 0; i < alle.size(); i++) {
                zetFiguur(p, alle.get(i), p.blockPosition().offset((i % 6 - 3) * 6, 0, 5 + (i / 6) * 7));
            }
            return zeg(c, alle.size() + " figuren. Rollen per npc: " + Z10Figuren.ROL);
        }));
        b.then(Commands.literal("figuur").then(Commands.argument("rol", StringArgumentType.word())
                .suggests((c, s) -> SharedSuggestionProvider.suggest(Z10Figuren.TYPES.keySet(), s)).executes(c -> {
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    return zetFiguur(p, StringArgumentType.getString(c, "rol"), p.blockPosition().offset(0, 0, 3)) ? 1 : 0;
                })));
        b.then(Commands.literal("plekken").executes(c -> {
            StringBuilder sb = new StringBuilder("Zone-10-wezensplekken:");
            for (Z10WezensPlekken.Regio r : Z10WezensPlekken.REGIOS) {
                sb.append("\n ").append(r.id()).append(" ").append(r.centrum().toShortString()).append(" ").append(r.gebied()).append(" y ").append(r.minY()).append("..")
                        .append(r.maxY()).append(" ").append(r.wezens());
            }
            return zeg(c, sb.toString());
        }));
        b.then(Commands.literal("spawners").executes(c -> zeg(c, Z10WezensSpawners.ALLE.size() + " zone-10-spawners, max levend per gebied "
                + Z10WezensSpawners.MAX_PER_GEBIED + " (totaal " + Z10WezensSpawners.maxTotaal() + ").")));
        b.then(Commands.literal("opruimen").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            List<Entity> l = new ArrayList<>(p.level().getEntitiesOfClass(Z10Wezen.class, new AABB(p.blockPosition()).inflate(64)));
            l.addAll(p.level().getEntitiesOfClass(Z10Figuur.class, new AABB(p.blockPosition()).inflate(64), f -> f.npcId().isEmpty()));
            l.forEach(Entity::discard);
            return zeg(c, l.size() + " opgeruimd.");
        }));
        event.getDispatcher().register(VadsrijkCommando.wortel(b));
    }

    private static com.mojang.brigadier.builder.RequiredArgumentBuilder<CommandSourceStack, String> soort() {
        return Commands.argument("soort", StringArgumentType.word()).suggests((c, s) -> SharedSuggestionProvider.suggest(Z10WezensRegistry.SOORTEN.keySet(), s));
    }

    private static int zeg(CommandContext<CommandSourceStack> c, String s) {
        c.getSource().sendSuccess(() -> Component.literal(s), false);
        return 1;
    }

    private static int fout(CommandContext<CommandSourceStack> c, String s) {
        c.getSource().sendFailure(Component.literal(s));
        return 0;
    }

    private static boolean zetFiguur(ServerPlayer p, String rol, BlockPos b) {
        var type = Z10Figuren.type(rol);
        Z10Figuur f = type == null ? null : type.create(p.level(), EntitySpawnReason.COMMAND);
        if (f == null) {
            return false;
        }
        f.snapTo(b.getX() + 0.5, b.getY(), b.getZ() + 0.5, 180f, 0f);
        f.setYHeadRot(180f);
        f.setYBodyRot(180f);
        f.setCustomName(Component.literal(rol));
        f.setCustomNameVisible(true);
        return p.level().addFreshEntity(f);
    }

    /** Makes one creature at a spot (level, elite with these affixes). */
    @Nullable
    public static Entity maak(ServerLevel sl, String soort, Vec3 pos, float yaw, int level, boolean elite, EnumSet<Affix> af) {
        var holder = Z10WezensRegistry.SOORTEN.get(soort);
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
            return fout(c, "Dat ken ik niet: " + soort + ". Kies uit " + Z10WezensRegistry.SOORTEN.keySet());
        }
        return zeg(c, soort + " gemaakt (level " + level + (elite ? ", elite " + af : "") + ").");
    }

    private static int alle(CommandContext<CommandSourceStack> c, int level) throws CommandSyntaxException {
        ServerPlayer p = c.getSource().getPlayerOrException();
        int i = 0;
        double x0 = p.getX() - Z10WezensRegistry.SOORTEN.size() * 1.5;
        for (String n : Z10WezensRegistry.SOORTEN.keySet()) {
            Entity e = maak(p.level(), n, new Vec3(x0 + i++ * 3 + 1.5, p.getY(), p.getZ() + 6), 180, level, false, EnumSet.noneOf(Affix.class));
            if (e instanceof net.minecraft.world.entity.Mob m) {
                m.setNoAi(true);
            }
        }
        return zeg(c, i + " wezens op een rij (level " + level + "). '/guhs vadsrijk zone10wezens blij' vrolijkt ze op.");
    }

    private static int tp(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        ServerPlayer p = c.getSource().getPlayerOrException();
        String w = StringArgumentType.getString(c, "plek");
        BlockPos b = Z10WezensPlekken.tpPlekken().get(w);
        ServerLevel sl = Vadsrijk.level(c.getSource().getServer());
        if (b == null || sl == null) {
            return fout(c, "Onbekende plek: " + w + ". Kies uit " + Z10WezensPlekken.tpPlekken().keySet());
        }
        if (!Vadsrijk.in(p)) {
            VadsrijkCommando.naarBinnen(p, false);
        }
        sl.getChunk(b);
        p.teleportTo(sl, b.getX() + 0.5, b.getY() + 0.1, b.getZ() + 0.5, Set.of(), p.getYRot(), p.getXRot(), true);
        return zeg(c, "Naar " + w + " (" + b.toShortString() + ").");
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
        LootTabel t = LootTabellen.van("z10wezens:" + soort + (elite ? "_elite" : ""));
        if (t == null) {
            return fout(c, "Geen buittabel voor " + soort);
        }
        LootTabel.Resultaat r = t.rol(level, p.getRandom());
        LootBundel.laatVallen(p, p.position().add(p.getLookAngle().scale(2)), r, elite ? 1 : 0);
        return zeg(c, "Buit van " + soort + ": " + r.items().size() + " items, " + r.munten() + " munten.");
    }
}
