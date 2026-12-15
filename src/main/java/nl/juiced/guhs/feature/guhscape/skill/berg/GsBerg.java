package nl.juiced.guhs.feature.guhscape.skill.berg;

import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import nl.juiced.guhs.feature.guhscape.bericht.GsBericht;
import nl.juiced.guhs.feature.guhscape.inv.GsInventaris;
import nl.juiced.guhs.feature.guhscape.kern.GsBeweging;
import nl.juiced.guhs.feature.guhscape.kern.GsKern;
import nl.juiced.guhs.feature.guhscape.kern.GsTick;
import nl.juiced.guhs.feature.guhscape.skill.berg.GsRecept.Station;

/**
 * Guhs 1.14 Guhscape, skills-berg (guhscape/CONTRACT_GOLF3.md): <b>Mijnbouw, Smeden, Runenmaken and Ambacht</b> (without spinning),
 * the first tiers (level 1 to ~40). See guhscape/rapporten/RAPPORT_g3_berg.md.
 * <ul>
 *   <li>rocks ({@link GsRots}): one ore, then empty for everybody until they come back ({@link #leeg}, {@link #tick});</li>
 *   <li>stations (oven, anvil, potter's wheel, kiln, water barrel) with a make screen; the chisel on a rough gem; rune altars;</li>
 *   <li>the places: in/around Knabbelstede (Kiezelkuil, Pluisaltaar, the smidse) and a copy in a corner by the test area
 *   ({@link GsBergPlekken}, own placing code, not in the town NBT);</li>
 *   <li>commands {@code /guhs guhscape berg ...} (op): bouw, tp, kit, doe (the menu actions, for tests).</li>
 * </ul>
 * Hooks into shared files (one line each): Features (register / payloads), FeaturesClient (client), GsKlikken (default -> {@link #klik}),
 * GsInvoer.regels (client menu lines).
 */
public final class GsBerg {
    private static final org.slf4j.Logger LOG = com.mojang.logging.LogUtils.getLogger();

    /**
     * What the player WEARS (for the pickaxe and the Smeltring): agent gevecht owns the equipment; the lead wires this to it.
     * Default: nothing worn (only the bag counts).
     */
    public static volatile Function<ServerPlayer, List<ItemStack>> gedragen = p -> List.of();

    private GsBerg() {
    }

    public static void register(IEventBus modBus) {
        GsBergBlokken.BLOCKS.register(modBus);
        GsBergItems.ITEMS.register(modBus);
        GsBergGevechtStub.register(modBus);   // STUB golf3: de lead verwijdert dit bij het samenvoegen
        modBus.addListener((FMLCommonSetupEvent e) -> e.enqueueWork(GsBerg::opzet));
        NeoForge.EVENT_BUS.addListener((RegisterCommandsEvent e) -> commando(e));
        nl.juiced.guhs.world.TikWacht.post("GsBerg", e -> tick(e.getServer()));
    }

    public static void payloads(PayloadRegistrar registrar) {
        GsBergPayloads.register(registrar);
    }

    /** After all registration: our stackables into the inventory's list, and the chisel into the item-on-item chain. */
    static void opzet() {
        for (String id : GsBergItems.STAPELBAAR) {
            GsInventaris.STAPELBAAR.add(GsBergItems.eigen(id));
        }
        GsInventaris.GebruikOp vorige = GsInventaris.gebruikOpHaak;
        GsInventaris.gebruikOpHaak = (p, a, b) -> GsBergActies.gebruikOp(p, a, b) || vorige.probeer(p, a, b);
    }

    // =====================================================================================================================
    // the shared rocks
    // =====================================================================================================================

    /** Empties a rock for everybody; it comes back after its kind's time. */
    public static void leeg(ServerLevel level, BlockPos pos, GsRots soort) {
        level.setBlock(pos, GsBergBlokken.rots(soort, false), Block.UPDATE_CLIENTS);
        GsBergData d = GsBergData.van(level);
        d.leeg.put(pos.asLong(), level.getGameTime() + soort.terugTicks());
        d.setDirty();
        level.playSound(null, pos, SoundEvents.STONE_BREAK, SoundSource.BLOCKS, 0.8f, 0.8f);
    }

    /** Every server tick: build our places when needed (every 6 s), fill rocks whose time has come (every game tick). */
    static void tick(MinecraftServer server) {
        long t = server.getTickCount();
        if (t % GsTick.SERVER_TICKS != 0) {
            return;
        }
        ServerLevel level = GsKern.level(server);
        if (level == null) {
            return;
        }
        if (t % 120 == 0 && !level.players().isEmpty()) {
            GsBergPlekken.zorg(level);
        }
        vulRotsen(level, level.getGameTime());
    }

    /** Fills every emptied rock whose time ({@code nu}, game time) has come and whose chunk is loaded. */
    public static void vulRotsen(ServerLevel level, long nu) {
        GsBergData d = GsBergData.van(level);
        if (d.leeg.isEmpty()) {
            return;
        }
        boolean vuil = false;
        for (Iterator<Map.Entry<Long, Long>> it = d.leeg.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<Long, Long> e = it.next();
            if (nu < e.getValue()) {
                continue;
            }
            BlockPos pos = BlockPos.of(e.getKey());
            if (!level.isLoaded(pos)) {
                continue;
            }
            BlockState st = level.getBlockState(pos);
            if (st.getBlock() instanceof GsBergBlokken.Rots) {
                level.setBlock(pos, st.setValue(GsBergBlokken.Rots.VOL, true), Block.UPDATE_CLIENTS);
            }
            it.remove();
            vuil = true;
        }
        if (vuil) {
            d.setDirty();
        }
    }

    // =====================================================================================================================
    // clicks (from the kern's menu: GsKlikken default -> here)
    // =====================================================================================================================

    /** A menu click on one of our blocks; false = not ours. Actions: berg_mijn, berg_station, berg_runen, berg_onderzoek. */
    public static boolean klik(ServerPlayer p, String actie, BlockPos pos) {
        if (!actie.startsWith("berg_")) {
            return false;
        }
        BlockState st = p.level().getBlockState(pos);
        GsBergActies.vergeet(p);
        switch (actie) {
            case "berg_mijn" -> {
                if (st.getBlock() instanceof GsBergBlokken.Rots) {
                    if (st.getValue(GsBergBlokken.Rots.VOL)) {
                        GsTick.vervang(p, new GsBergActies.Mijn(pos));
                    } else {
                        GsBericht.stuur(p, GsBergActies.B + "rots_leeg");
                    }
                }
            }
            case "berg_station" -> {
                Station s = GsBergBlokken.station(st);
                if (s != null) {
                    GsTick.vervang(p, new GsBergActies.Open(s, pos.immutable()));
                }
            }
            case "berg_runen" -> {
                if (st.getBlock() instanceof GsBergBlokken.Altaar) {
                    GsTick.vervang(p, new GsBergActies.Runen(pos));
                }
            }
            case "berg_onderzoek" -> GsBericht.stuur(p, onderzoek(st));
            default -> {
                return false;
            }
        }
        return true;
    }

    /** The examine line of one of our blocks. */
    public static Component onderzoek(BlockState st) {
        String b = GsBergActies.B + "onderzoek.";
        if (st.getBlock() instanceof GsBergBlokken.Rots) {
            return Component.translatable(st.getValue(GsBergBlokken.Rots.VOL) ? b + "rots." + st.getValue(GsBergBlokken.Rots.SOORT).id : b + "rots.leeg");
        }
        if (st.getBlock() instanceof GsBergBlokken.Altaar) {
            GsRune r = st.getValue(GsBergBlokken.Altaar.RUNE);
            return Component.translatable(b + "altaar", Component.translatable(r.altaarSleutel()), Component.translatable("item.guhs." + r.item()));
        }
        Station s = GsBergBlokken.station(st);
        return Component.translatable(s != null ? b + s.id : b + "rots.leeg");
    }

    // =====================================================================================================================
    // commands (op; for building, testing and the AutoCheck scripts)
    // =====================================================================================================================

    private static void commando(RegisterCommandsEvent event) {
        LiteralArgumentBuilder<CommandSourceStack> berg = Commands.literal("berg").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS));
        berg.then(Commands.literal("bouw").executes(c -> {
            ServerLevel level = GsKern.level(c.getSource().getServer());
            if (level == null) {
                return 0;
            }
            int n = GsBergPlekken.bouwAlles(level);
            c.getSource().sendSuccess(() -> Component.literal("Guhscape berg: " + n + " plekken neergezet (Kiezelkuil, Pluisaltaar, smidse, testhoek)."), true);
            return 1;
        }));
        berg.then(Commands.literal("tp").then(Commands.argument("plek", StringArgumentType.word())
                .suggests((c, b) -> {
                    for (String s : GsBergPlekken.TP.keySet()) {
                        b.suggest(s);
                    }
                    return b.buildFuture();
                })
                .executes(c -> {
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    BlockPos t = GsBergPlekken.TP.containsKey(StringArgumentType.getString(c, "plek"))
                            ? GsBergPlekken.TP.get(StringArgumentType.getString(c, "plek")).get() : null;
                    return t != null && naar(p, t) ? 1 : 0;
                })));
        berg.then(Commands.literal("kit").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            for (String id : new String[] {"gs_brons_houweel", "gs_hamer", "gs_beitel", "gs_mal_ring", "gs_mal_symbool"}) {
                GsInventaris.voegToe(p, GsBergItems.stapel(id, 1));
            }
            return 1;
        }));
        berg.then(Commands.literal("geef").then(Commands.argument("item", StringArgumentType.word())
                .then(Commands.argument("n", com.mojang.brigadier.arguments.IntegerArgumentType.integer(1, 999)).executes(c -> {
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    ItemStack s = GsBergItems.stapel(StringArgumentType.getString(c, "item"), com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(c, "n"));
                    return !s.isEmpty() && GsInventaris.voegToe(p, s) ? 1 : 0;
                }))));
        // "doe <soort>": the menu's default action on the nearest of our blocks of that kind (mijn = nearest full rock)
        berg.then(Commands.literal("doe").then(Commands.argument("soort", StringArgumentType.word()).executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            String soort = StringArgumentType.getString(c, "soort");
            BlockPos b = dichtsbij(p, soort);
            if (b == null) {
                return 0;
            }
            String actie = soort.equals("mijn") || GsRots.van(soort) != null ? "berg_mijn"
                    : soort.equals("altaar") || GsRune.van(soort) != null ? "berg_runen" : "berg_station";
            return klik(p, actie, b) ? 1 : 0;
        })));
        event.getDispatcher().register(Commands.literal("guhs").then(Commands.literal("guhscape").then(berg)));
    }

    /** The nearest (within 24) full rock ("mijn" or a rock kind), altar ("altaar" or a rune) or station (its id) to the player. */
    static BlockPos dichtsbij(ServerPlayer p, String soort) {
        BlockPos best = null;
        double bestD = Double.MAX_VALUE;
        GsRots rots = GsRots.van(soort);
        for (BlockPos q : BlockPos.betweenClosed(p.blockPosition().offset(-24, -4, -24), p.blockPosition().offset(24, 4, 24))) {
            BlockState st = p.level().getBlockState(q);
            boolean ok;
            if (st.getBlock() instanceof GsBergBlokken.Rots) {
                ok = (soort.equals("mijn") || st.getValue(GsBergBlokken.Rots.SOORT) == rots) && st.getValue(GsBergBlokken.Rots.VOL);
            } else if (st.getBlock() instanceof GsBergBlokken.Altaar) {
                ok = soort.equals("altaar") || st.getValue(GsBergBlokken.Altaar.RUNE).id.equals(soort);
            } else {
                Station s = GsBergBlokken.station(st);
                ok = s != null && s.id.equals(soort);
            }
            double d = q.distSqr(p.blockPosition());
            if (ok && d < bestD) {
                bestD = d;
                best = q.immutable();
            }
        }
        return best;
    }

    /** Test helper: put a player who is in Guhscape on this tile. */
    static boolean naar(ServerPlayer p, BlockPos tile) {
        ServerLevel level = GsKern.level(p.level().getServer());
        if (level == null || !GsKern.isInGuhscape(p)) {
            return false;
        }
        GsBergPlekken.zorg(level);
        if (!nl.juiced.guhs.feature.guhscape.kern.GsPad.staanbaar(level, tile)) {
            BlockPos t = GsBergPlekken.vrijNaast(level, tile);
            if (t == null) {
                return false;
            }
            tile = t;
        }
        GsTick.stop(p);
        Vec3 pos = GsBeweging.stand(level, tile);
        p.teleportTo(pos.x, pos.y, pos.z);
        GsBeweging.zet(p, tile);
        LOG.debug("[GsBerg] tp {}", tile);
        return true;
    }
}
