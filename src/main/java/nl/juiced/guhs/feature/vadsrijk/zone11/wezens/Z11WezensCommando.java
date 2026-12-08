package nl.juiced.guhs.feature.vadsrijk.zone11.wezens;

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
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import nl.juiced.guhs.feature.vadsrijk.huisdieren.Huisdier;
import nl.juiced.guhs.feature.vadsrijk.huisdieren.Huisdieren;
import nl.juiced.guhs.feature.vadsrijk.kern.VadsrijkCommando;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.BasisTypes;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.LootBundel;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.LootTabel;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.LootTabellen;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.Rollen;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.Zeldzaamheid;
import nl.juiced.guhs.feature.vadsrijk.kern.mob.Affix;
import nl.juiced.guhs.feature.vadsrijk.kern.mob.Spawners;
import nl.juiced.guhs.feature.vadsrijk.kern.mob.VadsrijkMob;
import nl.juiced.guhs.feature.vadsrijk.zone11.wezens.figuren.Z11Beestje;
import nl.juiced.guhs.feature.vadsrijk.zone11.wezens.figuren.Z11Beestjes;
import nl.juiced.guhs.feature.vadsrijk.zone11.wezens.figuren.Z11Figuren;
import nl.juiced.guhs.feature.vadsrijk.zone11.wezens.figuren.Z11Figuur;
import nl.juiced.guhs.feature.vadsrijk.zone11.wezens.loot.Z11Loot;
import nl.juiced.guhs.feature.vadsrijk.zone11.wezens.mob.Z11Wezen;

/**
 * Dev command {@code /guhs vadsrijk zone11wezens ...} (op level 2):
 * <pre>
 *   spawn &lt;soort&gt; [level] [elite]     one creature 4 blocks in front of you
 *   alle [level]                      every kind in a row in front of you (no AI)
 *   vol                               fills / chases off every zone-11 creature within 16 blocks
 *   figuur &lt;soort&gt;                    a holle guh / caged guh / skinny Blub / skinny mouse in front of you
 *   voer vergeet                      forget which figures you fed
 *   mand                              a full Geefmandje
 *   tp &lt;plek&gt;                         to a spawn spot
 *   set &lt;set&gt; [level] | sieraden | wapens | huisdieren | loot &lt;soort&gt; [level] [elite]
 *   cast | castfiguur &lt;rol&gt; | plekken | spawners | opruimen
 * </pre>
 */
public final class Z11WezensCommando {
    private static final Map<String, List<String>> UITRUSTING = new LinkedHashMap<>();

    static {
        UITRUSTING.put("verzet_r", Z11Loot.VERZET_R);
        UITRUSTING.put("verzet_j", Z11Loot.VERZET_J);
        UITRUSTING.put("verzet_m", Z11Loot.VERZET_M);
        UITRUSTING.put("bevrijder_r", Z11Loot.BEVRIJDER_R);
        UITRUSTING.put("bevrijder_j", Z11Loot.BEVRIJDER_J);
        UITRUSTING.put("bevrijder_m", Z11Loot.BEVRIJDER_M);
        UITRUSTING.put("veldbazen", Z11Loot.VELDBAZEN);
    }

    private Z11WezensCommando() {
    }

    static void register(RegisterCommandsEvent event) {
        LiteralArgumentBuilder<CommandSourceStack> b = Commands.literal("zone11wezens").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS));
        b.then(Commands.literal("spawn").then(soort().executes(c -> spawn(c, 95, false))
                .then(Commands.argument("level", IntegerArgumentType.integer(1, 100)).executes(c -> spawn(c, IntegerArgumentType.getInteger(c, "level"), false))
                        .then(Commands.argument("elite", BoolArgumentType.bool())
                                .executes(c -> spawn(c, IntegerArgumentType.getInteger(c, "level"), BoolArgumentType.getBool(c, "elite")))))));
        b.then(Commands.literal("alle").executes(c -> alle(c, 95)).then(Commands.argument("level", IntegerArgumentType.integer(1, 100))
                .executes(c -> alle(c, IntegerArgumentType.getInteger(c, "level")))));
        b.then(Commands.literal("vol").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            List<Z11Wezen> l = p.level().getEntitiesOfClass(Z11Wezen.class, p.getBoundingBox().inflate(16), w -> !w.geplofd());
            l.forEach(w -> w.krijgSchade(w.vads() + 1, p));
            return zeg(c, l.size() + " wezens gevuld of weggejaagd.");
        }));
        b.then(Commands.literal("figuur").then(Commands.argument("soort", StringArgumentType.word())
                .suggests((c, s) -> SharedSuggestionProvider.suggest(Z11WezensRegistry.FIGUUR_TYPES.keySet(), s)).executes(c -> {
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    var t = Z11Beestjes.type(StringArgumentType.getString(c, "soort"));
                    Z11Beestje f = t == null ? null : t.create(p.level(), EntitySpawnReason.COMMAND);
                    if (f == null) {
                        return fout(c, "Kies uit " + Z11WezensRegistry.FIGUUR_TYPES.keySet());
                    }
                    Vec3 v = p.position().add(p.getLookAngle().multiply(1, 0, 1).normalize().scale(3));
                    f.snapTo(v.x, p.getY(), v.z, p.getYRot() + 180, 0);
                    f.zet("test_" + f.getUUID().toString().substring(0, 8), 1, v);
                    p.level().addFreshEntity(f);
                    return zeg(c, "Figuur gezet. Klik erop met je Geefmandje.");
                })));
        b.then(Commands.literal("voer").then(Commands.literal("vergeet").executes(c -> {
            Z11Beestjes.vergeet(c.getSource().getPlayerOrException());
            return zeg(c, "Alle gevoerde figuren zijn weer mager / hol voor jou.");
        })));
        b.then(Commands.literal("mand").executes(c -> {
            Z11Geefmandje.vul(c.getSource().getPlayerOrException(), true);
            return zeg(c, "Je Geefmandje is vol (5 koekjes, 5 sokken, 5 bloemen).");
        }));
        b.then(Commands.literal("tp").then(Commands.argument("plek", StringArgumentType.word())
                .suggests((c, s) -> SharedSuggestionProvider.suggest(Z11WezensPlekken.tpPlekken().keySet(), s)).executes(Z11WezensCommando::tp)));
        b.then(Commands.literal("set").then(Commands.argument("set", StringArgumentType.word()).suggests((c, s) -> SharedSuggestionProvider.suggest(UITRUSTING.keySet(), s))
                .executes(c -> set(c, 96)).then(Commands.argument("level", IntegerArgumentType.integer(1, 100))
                        .executes(c -> set(c, IntegerArgumentType.getInteger(c, "level"))))));
        b.then(Commands.literal("sieraden").executes(c -> lijst(c, Z11Loot.SIERADEN, 96)));
        b.then(Commands.literal("wapens").executes(c -> lijst(c, Z11Loot.WAPENS, 96)).then(Commands.argument("level", IntegerArgumentType.integer(1, 100))
                .executes(c -> lijst(c, Z11Loot.WAPENS, IntegerArgumentType.getInteger(c, "level")))));
        b.then(Commands.literal("huisdieren").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            for (Huisdier h : Z11Huisdieren.HUISDIEREN) {
                Huisdieren.geef(p, h.id());
            }
            return zeg(c, "De vijf huisdieren van Het Keizerrijk (druk P).");
        }));
        b.then(Commands.literal("loot").then(soort().executes(c -> loot(c, 96, false))
                .then(Commands.argument("level", IntegerArgumentType.integer(1, 100)).executes(c -> loot(c, IntegerArgumentType.getInteger(c, "level"), false))
                        .then(Commands.argument("elite", BoolArgumentType.bool())
                                .executes(c -> loot(c, IntegerArgumentType.getInteger(c, "level"), BoolArgumentType.getBool(c, "elite")))))));
        b.then(Commands.literal("cast").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            List<String> alle = new ArrayList<>(Z11Figuren.TYPES.keySet());
            for (int i = 0; i < alle.size(); i++) {
                zetCast(p, alle.get(i), p.blockPosition().offset((i % 6 - 3) * 4, 0, 5 + (i / 6) * 5));
            }
            return zeg(c, alle.size() + " castfiguren. Rollen per npc: " + Z11Figuren.ROL);
        }));
        b.then(Commands.literal("castfiguur").then(Commands.argument("rol", StringArgumentType.word())
                .suggests((c, s) -> SharedSuggestionProvider.suggest(Z11Figuren.TYPES.keySet(), s)).executes(c -> {
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    return zetCast(p, StringArgumentType.getString(c, "rol"), p.blockPosition().offset(0, 0, 3)) ? 1 : 0;
                })));
        b.then(Commands.literal("plekken").executes(c -> {
            StringBuilder sb = new StringBuilder("Zone-11-wezensplekken (" + (Z11WezensPlekken.GELADEN ? "uit de data" : "GEEN data") + "):");
            for (Z11WezensPlekken.Regio r : Z11WezensPlekken.REGIOS) {
                sb.append("\n ").append(r.id()).append(" ").append(r.centrum().toShortString()).append(" ").append(r.gebied()).append(" land ").append(r.ring())
                        .append(r.grot() ? " y " + r.minY() + ".." + r.maxY() : " open").append(" ").append(r.wezens());
            }
            sb.append("\n figuren: ").append(Z11WezensPlekken.FIGUREN.size());
            return zeg(c, sb.toString());
        }));
        b.then(Commands.literal("spawners").executes(c -> {
            ServerLevel sl = c.getSource().getLevel();
            StringBuilder sb = new StringBuilder("Zone-11-spawners: ");
            int n = 0;
            for (Spawners.Spawner s : Z11WezensSpawners.ALLE) {
                n += Spawners.levend(sl, s);
            }
            sb.append(Z11WezensSpawners.ALLE.size()).append(" spawners, ").append(n).append(" levend. Per gebied max ").append(Z11WezensSpawners.MAX_PER_GEBIED);
            return zeg(c, sb.toString());
        }));
        b.then(Commands.literal("opruimen").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            List<Entity> l = new ArrayList<>(p.level().getEntitiesOfClass(Z11Wezen.class, p.getBoundingBox().inflate(48), w -> true));
            l.addAll(p.level().getEntitiesOfClass(Z11Beestje.class, p.getBoundingBox().inflate(48), w -> true));
            l.forEach(Entity::discard);
            return zeg(c, l.size() + " opgeruimd.");
        }));
        event.getDispatcher().register(VadsrijkCommando.wortel(b));
    }

    private static com.mojang.brigadier.builder.RequiredArgumentBuilder<CommandSourceStack, String> soort() {
        return Commands.argument("soort", StringArgumentType.word()).suggests((c, s) -> SharedSuggestionProvider.suggest(Z11WezensRegistry.SOORTEN.keySet(), s));
    }

    private static int zeg(CommandContext<CommandSourceStack> c, String s) {
        c.getSource().sendSuccess(() -> Component.literal(s), false);
        return 1;
    }

    private static int fout(CommandContext<CommandSourceStack> c, String s) {
        c.getSource().sendFailure(Component.literal(s));
        return 0;
    }

    private static boolean zetCast(ServerPlayer p, String rol, BlockPos b) {
        var type = Z11Figuren.type(rol);
        Z11Figuur f = type == null ? null : type.create(p.level(), EntitySpawnReason.COMMAND);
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
        var holder = Z11WezensRegistry.SOORTEN.get(soort);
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
            return fout(c, "Dat ken ik niet: " + soort + ". Kies uit " + Z11WezensRegistry.SOORTEN.keySet());
        }
        return zeg(c, soort + " gemaakt (level " + level + (elite ? ", elite " + af : "") + ").");
    }

    private static int alle(CommandContext<CommandSourceStack> c, int level) throws CommandSyntaxException {
        ServerPlayer p = c.getSource().getPlayerOrException();
        int i = 0;
        for (String soort : Z11WezensRegistry.SOORTEN.keySet()) {
            Vec3 v = p.position().add((i % 6 - 2.5) * 3.5, 0, 5 + (i / 6) * 5);
            if (maak(p.level(), soort, v, 180, level, false, EnumSet.noneOf(Affix.class)) instanceof VadsrijkMob m) {
                m.setNoAi(true);
            }
            i++;
        }
        return zeg(c, i + " wezens neergezet (zonder AI).");
    }

    private static int tp(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        ServerPlayer p = c.getSource().getPlayerOrException();
        String w = StringArgumentType.getString(c, "plek");
        BlockPos b = Z11WezensPlekken.tpPlekken().get(w);
        if (b == null) {
            return fout(c, "Onbekende plek: " + w);
        }
        ServerLevel sl = p.level();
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
        LootTabel t = LootTabellen.van("z11wezens:" + soort + (elite ? "_elite" : ""));
        if (t == null) {
            return fout(c, "Geen buittabel voor " + soort);
        }
        LootTabel.Resultaat r = t.rol(level, p.getRandom());
        LootBundel.laatVallen(p, p.position().add(p.getLookAngle().scale(2)), r, elite ? 1 : 0);
        return zeg(c, "Buit van " + soort + ": " + r.items().size() + " items, " + r.munten() + " munten.");
    }
}
