package nl.juiced.guhs.feature.vadsrijk.zone7.wezens;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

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
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import nl.juiced.guhs.feature.vadsrijk.huisdieren.Huisdier;
import nl.juiced.guhs.feature.vadsrijk.huisdieren.Huisdieren;
import nl.juiced.guhs.feature.vadsrijk.kern.Vadsrijk;
import nl.juiced.guhs.feature.vadsrijk.kern.VadsrijkCommando;
import nl.juiced.guhs.feature.vadsrijk.kern.baas.Arena;
import nl.juiced.guhs.feature.vadsrijk.kern.baas.Arenas;
import nl.juiced.guhs.feature.vadsrijk.kern.baas.BaasKist;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.BasisTypes;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.LootBundel;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.LootTabel;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.LootTabellen;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.Rollen;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.Zeldzaamheid;
import nl.juiced.guhs.feature.vadsrijk.kern.mob.Affix;
import nl.juiced.guhs.feature.vadsrijk.kern.mob.VadsrijkMob;
import nl.juiced.guhs.feature.vadsrijk.zone2.systemen.Kristallen;
import nl.juiced.guhs.feature.vadsrijk.zone3.bazen.Z3Toegang;
import nl.juiced.guhs.feature.vadsrijk.zone7.wezens.baas.Stoomwals;
import nl.juiced.guhs.feature.vadsrijk.zone7.wezens.baas.Vonkenkoningin;
import nl.juiced.guhs.feature.vadsrijk.zone7.wezens.baas.Z7Baas;
import nl.juiced.guhs.feature.vadsrijk.zone7.wezens.baas.Z7Bazen;
import nl.juiced.guhs.feature.vadsrijk.zone7.wezens.baas.Z7BazenLoot;
import nl.juiced.guhs.feature.vadsrijk.zone7.wezens.loot.Z7Loot;
import nl.juiced.guhs.feature.vadsrijk.zone7.wezens.loot.Z7Sets;
import nl.juiced.guhs.feature.vadsrijk.zone7.wezens.mob.Z7Wezen;
import nl.juiced.guhs.feature.vadsrijk.zone7.wezens.thuis.SlakjeThuis;

/**
 * Dev command {@code /guhs vadsrijk z7wezens ...} (op level 2):
 * <pre>
 *   spawn &lt;soort&gt; [level] [elite]     one creature 4 blocks in front of you
 *   alle [level]                      every kind in a row on a fresh copper platform (no AI)
 *   tp &lt;plek&gt;                         to an area / a silent street / a leader / a boss
 *   baas &lt;stoomwals|vonkenkoningin&gt;   resets that boss (also at the wrong time of day) and takes you there
 *   fase &lt;n&gt;                          the nearest zone-7 boss to phase n
 *   mechaniek &lt;naam&gt;                  walsrit | stoomfluit | kleppen | bogen | kroon | ketting
 *   set &lt;set&gt; [level] | sieraden | wapens | kristallen | items | huisdieren | veertjes | sleutel
 *   loot &lt;soort&gt; [level] [elite] | kist &lt;baas&gt;
 *   plekken | spawners | opruimen
 * </pre>
 */
public final class Z7WezensCommando {
    private Z7WezensCommando() {
    }

    private static final List<String> MECHANIEKEN = List.of("walsrit", "stoomfluit", "kleppen", "bogen", "kroon", "ketting");

    private static LiteralArgumentBuilder<CommandSourceStack> dev(String naam) {
        return Commands.literal(naam);
    }

    static void register(RegisterCommandsEvent event) {
        LiteralArgumentBuilder<CommandSourceStack> b = Commands.literal("z7wezens").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS));
        b.then(dev("spawn").then(Commands.argument("soort", StringArgumentType.word())
                .suggests((c, s) -> SharedSuggestionProvider.suggest(Z7WezensRegistry.SOORTEN.keySet(), s))
                .executes(c -> spawn(c, 0, false))
                .then(Commands.argument("level", IntegerArgumentType.integer(1, 100)).executes(c -> spawn(c, IntegerArgumentType.getInteger(c, "level"), false))
                        .then(Commands.argument("elite", BoolArgumentType.bool())
                                .executes(c -> spawn(c, IntegerArgumentType.getInteger(c, "level"), BoolArgumentType.getBool(c, "elite")))))));
        b.then(dev("alle").executes(c -> alle(c, 66)).then(Commands.argument("level", IntegerArgumentType.integer(1, 100))
                .executes(c -> alle(c, IntegerArgumentType.getInteger(c, "level")))));
        b.then(dev("tp").then(Commands.argument("plek", StringArgumentType.word())
                .suggests((c, s) -> SharedSuggestionProvider.suggest(Z7WezensPlekken.tpPlekken().keySet(), s)).executes(Z7WezensCommando::tp)));
        b.then(dev("baas").then(Commands.argument("baas", StringArgumentType.word())
                .suggests((c, s) -> SharedSuggestionProvider.suggest(Z7WezensRegistry.BAZEN.keySet(), s)).executes(Z7WezensCommando::baas)));
        b.then(dev("fase").then(Commands.argument("n", IntegerArgumentType.integer(2, 3)).executes(Z7WezensCommando::fase)));
        b.then(dev("mechaniek").then(Commands.argument("naam", StringArgumentType.word())
                .suggests((c, s) -> SharedSuggestionProvider.suggest(MECHANIEKEN, s)).executes(Z7WezensCommando::mechaniek)));
        b.then(dev("set").then(Commands.argument("set", StringArgumentType.word()).suggests((c, s) -> SharedSuggestionProvider.suggest(Z7Sets.SETS, s))
                .executes(c -> set(c, 66)).then(Commands.argument("level", IntegerArgumentType.integer(1, 100))
                        .executes(c -> set(c, IntegerArgumentType.getInteger(c, "level"))))));
        b.then(dev("sieraden").executes(c -> lijst(c, Z7Loot.SIERADEN, 66)));
        b.then(dev("wapens").executes(c -> lijst(c, Z7Loot.WAPENS, 66)).then(Commands.argument("level", IntegerArgumentType.integer(1, 100))
                .executes(c -> lijst(c, Z7Loot.WAPENS, IntegerArgumentType.getInteger(c, "level")))));
        b.then(dev("kristallen").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            for (String k : Z7Loot.KRISTALLEN) {
                for (int q = 0; q < 3; q++) {
                    p.getInventory().add(Kristallen.stack(k, q, 1));
                }
            }
            return zeg(c, "Kopergroen en Vonkkwarts in ruw, geslepen en stralend.");
        }));
        b.then(dev("veertjes").executes(c -> {
            c.getSource().getPlayerOrException().getInventory().add(new ItemStack(Z7WezensRegistry.OPWINDVEERTJE.get(), 16));
            return zeg(c, "16 Opwindveertjes.");
        }));
        b.then(dev("items").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            for (Z7BazenLoot.Benoemd x : Z7BazenLoot.BENOEMD) {
                p.getInventory().add(Z7BazenLoot.maak(x, 68, p.getRandom()));
            }
            for (String t : Z7BazenLoot.BAZEN) {
                p.getInventory().add(Z7BazenLoot.trofee(t));
            }
            return zeg(c, "Alle zone-7-baasitems en de 2 trofeeen.");
        }));
        b.then(dev("huisdieren").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            for (Huisdier h : Z7WezensRegistry.HUISDIEREN) {
                Huisdieren.geef(p, h.id());
            }
            return zeg(c, "Alle 8 zone-7-huisdieren (druk P). Thuis krijg je het Opwindsleuteltje voor het Tandwielslakje.");
        }));
        b.then(dev("sleutel").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            Huisdieren.geef(p, SlakjeThuis.PET);
            if (SlakjeThuis.geefSleutel(p)) {
                return zeg(c, "Het Opwindsleuteltje (rechtsklik op je akker).");
            }
            return zeg(c, "Je hebt nu het Tandwielslakje; het sleuteltje komt zodra je thuis bent (buiten het Vadsrijk).");
        }));
        b.then(dev("loot").then(Commands.argument("soort", StringArgumentType.word())
                .suggests((c, s) -> SharedSuggestionProvider.suggest(Z7WezensRegistry.SOORTEN.keySet(), s))
                .executes(c -> loot(c, 66, false))
                .then(Commands.argument("level", IntegerArgumentType.integer(1, 100)).executes(c -> loot(c, IntegerArgumentType.getInteger(c, "level"), false))
                        .then(Commands.argument("elite", BoolArgumentType.bool())
                                .executes(c -> loot(c, IntegerArgumentType.getInteger(c, "level"), BoolArgumentType.getBool(c, "elite")))))));
        b.then(dev("kist").then(Commands.argument("baas", StringArgumentType.word())
                .suggests((c, s) -> SharedSuggestionProvider.suggest(Z7BazenLoot.BAZEN, s)).executes(c -> {
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    String baas = StringArgumentType.getString(c, "baas");
                    BaasKist.plaats(p.level(), p, BlockPos.containing(p.position().add(p.getLookAngle().multiply(2, 0, 2))),
                            Z7BazenLoot.kist(baas, p, 68, p.getRandom()));
                    return zeg(c, "Een buitkist van " + baas + " voor jou.");
                })));
        b.then(dev("plekken").executes(c -> {
            StringBuilder sb = new StringBuilder("Zone-7-wezensplekken:");
            for (Map.Entry<String, BlockPos> e : Z7WezensPlekken.POI.entrySet()) {
                sb.append("\n ").append(e.getKey()).append(" ").append(e.getValue().toShortString());
            }
            return zeg(c, sb.toString());
        }));
        b.then(dev("spawners").executes(c -> zeg(c, spawnersTekst())));
        b.then(dev("opruimen").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            return zeg(c, opruimen(p.level(), p.blockPosition(), 64) + " zone-7-wezens opgeruimd.");
        }));
        event.getDispatcher().register(VadsrijkCommando.wortel(b));
    }

    private static ServerLevel rijk(CommandContext<CommandSourceStack> c) {
        return Vadsrijk.level(c.getSource().getServer());
    }

    private static int zeg(CommandContext<CommandSourceStack> c, String s) {
        c.getSource().sendSuccess(() -> Component.literal(s), false);
        return 1;
    }

    private static int fout(CommandContext<CommandSourceStack> c, String s) {
        c.getSource().sendFailure(Component.literal(s));
        return 0;
    }

    public static String spawnersTekst() {
        return Z7WezensSpawners.ALLE.size() + " zone-7-spawners, max levend per gebied " + Z7WezensSpawners.MAX_PER_GEBIED + " (totaal "
                + Z7WezensSpawners.maxTotaal() + "). De stad is veilig behalve " + Z7WezensPlekken.STRATEN.size()
                + " stille straten; geen wezens op de hoeves, in de Noordhaven of bij de mijningang; extra Vonkwezens 's nachts op het proefveld.";
    }

    public static int opruimen(ServerLevel sl, BlockPos pos, int r) {
        List<Entity> l = new ArrayList<>(sl.getEntitiesOfClass(Z7Wezen.class, new AABB(pos).inflate(r)));
        l.forEach(Entity::discard);
        return l.size();
    }

    /** Makes one creature at a spot (level, elite with these affixes). */
    public static Entity maak(ServerLevel sl, String soort, Vec3 pos, float yaw, int level, boolean elite, EnumSet<Affix> af) {
        var holder = Z7WezensRegistry.SOORTEN.get(soort);
        if (holder == null) {
            return null;
        }
        EntityType<?> type = holder.get();
        Entity e = type.create(sl, EntitySpawnReason.COMMAND);
        if (e == null) {
            return null;
        }
        e.snapTo(pos.x, pos.y, pos.z, yaw, 0);
        if (e instanceof VadsrijkMob m) {
            m.stelIn(level, null, elite, af);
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
        int lvl = level > 0 ? level : 66;
        Vec3 voor = p.position().add(p.getLookAngle().multiply(1, 0, 1).normalize().scale(4));
        Entity e = maak(p.level(), soort, new Vec3(voor.x, p.getY(), voor.z), p.getYRot() + 180, lvl, elite, af);
        if (e == null) {
            return fout(c, "Dat ken ik niet: " + soort + ". Kies uit " + Z7WezensRegistry.SOORTEN.keySet());
        }
        return zeg(c, soort + " gemaakt (level " + lvl + (elite ? ", elite " + af : "") + ").");
    }

    private static int alle(CommandContext<CommandSourceStack> c, int level) throws CommandSyntaxException {
        ServerPlayer p = c.getSource().getPlayerOrException();
        ServerLevel sl = p.level();
        opruimen(sl, p.blockPosition(), 64);
        List<String> namen = new ArrayList<>(Z7WezensRegistry.SOORTEN.keySet());
        int y = p.getBlockY() - 1;
        int x0 = p.getBlockX() - namen.size() * 3 / 2, z0 = p.getBlockZ() + 5;
        for (int x = x0 - 2; x <= x0 + namen.size() * 3 + 1; x++) {
            for (int z = z0 - 7; z <= z0 + 3; z++) {
                sl.setBlockAndUpdate(new BlockPos(x, y, z), Blocks.CUT_COPPER.defaultBlockState());
                for (int h = 1; h <= 5; h++) {
                    sl.setBlockAndUpdate(new BlockPos(x, y + h, z), Blocks.AIR.defaultBlockState());
                }
            }
        }
        int i = 0;
        for (String n : namen) {
            Entity e = maak(sl, n, new Vec3(x0 + i * 3 + 0.5, y + 1, z0 + 0.5), 180, level, false, EnumSet.noneOf(Affix.class));
            if (e instanceof net.minecraft.world.entity.Mob m) {
                m.setNoAi(true);
                if (e instanceof Z7Wezen w) {
                    w.zetHouding(0);
                }
            }
            i++;
        }
        return zeg(c, namen.size() + " wezens op een rij gezet (level " + level + "). Sla ze: automaten worden afgesteld, Dempers vluchten, vonken spatten.");
    }

    private static int tp(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        ServerPlayer p = c.getSource().getPlayerOrException();
        String w = StringArgumentType.getString(c, "plek");
        BlockPos b = Z7WezensPlekken.tpPlekken().get(w);
        if (b == null) {
            return fout(c, "Onbekende plek: " + w + ". Kies uit " + Z7WezensPlekken.tpPlekken().keySet());
        }
        ServerLevel sl = rijk(c);
        if (sl == null) {
            return fout(c, "Het Vadsrijk is er niet.");
        }
        if (!Vadsrijk.in(p)) {
            VadsrijkCommando.naarBinnen(p, false);
        }
        sl.getChunk(b);
        int y = Math.max(b.getY(), sl.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, b.getX(), b.getZ()));
        p.teleportTo(sl, b.getX() + 0.5, y + 0.1, b.getZ() + 0.5, Set.of(), p.getYRot(), p.getXRot(), true);
        return zeg(c, "Naar " + w + " (" + b.getX() + ", " + y + ", " + b.getZ() + ").");
    }

    private static int baas(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        ServerPlayer p = c.getSource().getPlayerOrException();
        String baas = StringArgumentType.getString(c, "baas");
        String id = "z7wezens:" + baas;
        Arena a = Arenas.van(id);
        if (a == null) {
            return fout(c, "Onbekende baas: " + baas + ". Kies uit " + Z7WezensRegistry.BAZEN.keySet());
        }
        ServerLevel sl = rijk(c);
        if (!Vadsrijk.in(p)) {
            VadsrijkCommando.naarBinnen(p, false);
        }
        Z3Toegang.vergeet(p);
        if (baas.equals("stoomwals")) {
            Z7Bazen.forceerStoomwals = true;
        } else {
            Z7Bazen.forceerVonkenkoningin = true;
        }
        sl.getChunk(a.centrum());
        Arenas.reset(sl.getServer(), id);
        BlockPos d = a.deur();
        int y = Math.max(d.getY(), sl.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, d.getX(), d.getZ()));
        p.teleportTo(sl, d.getX() + 0.5, y + 0.1, d.getZ() + 0.5, Set.of(), p.getYRot(), p.getXRot(), true);
        return zeg(c, baas + " staat zo klaar (volle Vads) in arena " + id + " rond " + a.centrum().toShortString()
                + (baas.equals("stoomwals") ? ". Hij rolt meteen zijn rondje: loop hem achterna en houd hem staande." : "."));
    }

    @SuppressWarnings("unchecked")
    private static <T> T dichtste(ServerPlayer p, Class<T> soort) {
        return (T) p.level().getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class, p.getBoundingBox().inflate(64),
                e -> soort.isInstance(e) && !(e instanceof VadsrijkMob m && m.geplofd())).stream()
                .min((a, b) -> Double.compare(a.distanceToSqr(p), b.distanceToSqr(p))).orElse(null);
    }

    private static int fase(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        ServerPlayer p = c.getSource().getPlayerOrException();
        Z7Baas z = dichtste(p, Z7Baas.class);
        if (z == null) {
            return fout(c, "Geen zone-7-baas in de buurt.");
        }
        int n = IntegerArgumentType.getInteger(c, "n");
        double[] f = z instanceof Stoomwals ? new double[] {0.66, 0.33} : new double[] {0.6, 0.3};
        while (z.fase() < n && !z.geplofd() && z.fase() - 1 < f.length) {
            double doel = z.maxVads() * f[z.fase() - 1] - 1;
            if (z.vads() > doel) {
                z.heal(doel - z.vads());
            }
            int voor = z.fase();
            z.krijgSchade(1, null);
            if (z.fase() == voor) {
                break;
            }
        }
        return zeg(c, "Fase nu " + z.fase());
    }

    private static int mechaniek(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        ServerPlayer p = c.getSource().getPlayerOrException();
        ServerLevel sl = p.level();
        String m = StringArgumentType.getString(c, "naam");
        switch (m) {
            case "walsrit", "stoomfluit", "kleppen" -> {
                Stoomwals w = dichtste(p, Stoomwals.class);
                if (w == null) {
                    return fout(c, "Geen Stoomwals in de buurt (/guhs vadsrijk z7wezens baas stoomwals).");
                }
                switch (m) {
                    case "walsrit" -> w.walsrit(sl, p);
                    case "stoomfluit" -> w.stoomfluit(sl);
                    default -> w.kleppenEruit(sl);
                }
            }
            default -> {
                Vonkenkoningin k = dichtste(p, Vonkenkoningin.class);
                if (k == null) {
                    return fout(c, "Geen Vonkenkoningin in de buurt (/guhs vadsrijk z7wezens baas vonkenkoningin).");
                }
                switch (m) {
                    case "bogen" -> {
                        k.zetSpoelen(sl);
                        k.bogen(sl);
                    }
                    case "kroon" -> k.kroonOp(sl);
                    default -> k.ketting(sl, p);
                }
            }
        }
        return zeg(c, "Mechaniek " + m + " gestart.");
    }

    private static int set(CommandContext<CommandSourceStack> c, int level) throws CommandSyntaxException {
        String set = StringArgumentType.getString(c, "set");
        if (!Z7Sets.SETS.contains(set)) {
            return fout(c, "Kies uit " + Z7Sets.SETS);
        }
        return lijst(c, Z7Sets.stukkenVan(set), level);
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
        LootTabel t = LootTabellen.van("z7wezens:" + soort + (elite ? "_elite" : ""));
        if (t == null) {
            return fout(c, "Geen buittabel voor " + soort);
        }
        LootTabel.Resultaat r = t.rol(level, p.getRandom());
        LootBundel.laatVallen(p, p.position().add(p.getLookAngle().scale(2)), r, elite ? 1 : 0);
        return zeg(c, "Buit van " + soort + ": " + r.items().size() + " items, " + r.munten() + " munten.");
    }
}
