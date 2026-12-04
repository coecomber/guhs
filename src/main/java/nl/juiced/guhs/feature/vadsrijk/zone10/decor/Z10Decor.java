package nl.juiced.guhs.feature.vadsrijk.zone10.decor;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.IntConsumer;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.BellBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BellAttachType;
import net.minecraft.world.level.block.state.properties.Half;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import nl.juiced.guhs.feature.vadsrijk.kern.KernPayloads;
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;
import nl.juiced.guhs.feature.vadsrijk.kern.Vadsrijk;
import nl.juiced.guhs.feature.vadsrijk.npc.Questlog;
import nl.juiced.guhs.feature.vadsrijk.zone10.Z10Ids;
import nl.juiced.guhs.feature.vadsrijk.zone10.Z10Stand;
import nl.juiced.guhs.feature.vadsrijk.zone10.Z10StandPayload;
import nl.juiced.guhs.feature.vadsrijk.zone10.wereld.Z10WereldPlekken;

/**
 * Zone 10 "De Holle Berg", slice decor: the per-player looks the halls left open, all drawn by the client from {@link Z10Stand} (plus two side-quest
 * bits of its own, {@link Z10DecorPayload}); nothing in the world changes for anyone else (Z10_CONTRACT 5).
 * <ul>
 * <li>hall 5 grauw until {@code zone10_hart} (the pink crystal blocks recoloured grey per viewer), the fog per hall after the grauw grades;</li>
 * <li>the grate (smokkelluik) at {@code zone10_rooster} shut until {@code zone10_smokkelroute};</li>
 * <li>De Grenspoort: the cat flap shut until {@code zone10_luik_open}, the great doors open with {@code zone10_poort_open} ({@link Z10Poort});</li>
 * <li>the four turning watch-lamp beams of De Buitenwerken ({@link Z10Wachtlampen});</li>
 * <li>the grey (cold) campfire of hall 7 until {@code zone10_klaar};</li>
 * <li>Dieptal: a Gelukssteentje in each niche of De Gelukswand that he laid back, the mine bell after di2, the boorkop soup kettle after di5.</li>
 * </ul>
 * This class: the places, the plan (what a viewer with this state sees: pure, the gametests read it), the two bits and the dev command
 * {@code /guhs vadsrijk zone10decor}. Registered with one line in {@code Z10HallenRegistry} (register, payloads); client {@code client.Z10DecorClient}.
 */
public final class Z10Decor {
    /** Bits of {@link Z10DecorPayload}: di2 (the mine bell) and di5 (the boorkop kettle) done; z10-afwerking: hq03 done (the strike signs). */
    public static final int BEL = 1, KETEL = 2, STAKING = 4;
    public static final String QUEST_BEL = "zone10_di2_bel", QUEST_KETEL = "zone10_di5_boorworm", QUEST_STAKING = "zone10_hq03_nepkristal";
    /** Spelerdata {@code extra("zone10decor")}: dev switches {@code bel} / {@code ketel} (show it without the quest). */
    public static final String DATA = "zone10decor";
    private static final Map<UUID, Integer> GESTUURD = new ConcurrentHashMap<>();

    private Z10Decor() {
    }

    // ---- places (anchors of the halls; the fallbacks are the built spots) -------------------------------------------------------------
    private static BlockPos plek(String id, BlockPos anders) {
        BlockPos b = Z10WereldPlekken.plek(id);
        return b == null ? anders : b;
    }

    /** The grate spot at the mouth of the Smokkelgeul (land). */
    public static BlockPos rooster() {
        return plek("zone10_rooster", new BlockPos(5344, 57, -2642));
    }

    /** The middle of the cat flap (the contract's door box is this +-1, y +0..+2). */
    public static BlockPos kattenluik() {
        return plek("zone10_kattenluik", new BlockPos(5645, 90, -2929));
    }

    /** The campfire of hall 7 (the block). */
    public static BlockPos kampvuur7() {
        return plek("zone10_kampvuur_grenspoort", new BlockPos(5592, 90, -2945));
    }

    /** The bell under the chain of the frame over the ploeghuis door (hal3: one in front of the facade, 9 up from {@code zone10_mijnbel}). */
    public static BlockPos bel() {
        return plek("zone10_mijnbel", new BlockPos(5203, 82, -2956)).offset(1, 9, 0);
    }

    /** The cauldron in the ploeghuis' corner that becomes the boorkop kettle (hal3: {@code zone10_gelukswand} -1, +6). */
    public static BlockPos ketel() {
        return plek("zone10_gelukswand", new BlockPos(5214, 82, -2956)).offset(-1, 0, 6);
    }

    /**
     * Niche n (1..21) of De Gelukswand: {@code zone10_wand_<n>} when a plekken file has it (VERZOEK), else the hal3 build: x 5215 (one behind the
     * wall anchor), rows y 87 / 85 / 83 for 1..7 / 8..14 / 15..21, z -2962, -2960, .., -2950; the niche cell is air and opens to the west.
     */
    public static BlockPos nis(int n) {
        BlockPos w = plek("zone10_gelukswand", new BlockPos(5214, 82, -2956));
        return plek(Z10Ids.wandVlag(n), w.offset(1, 5 - 2 * ((n - 1) / 7), -6 + 2 * ((n - 1) % 7)));
    }

    // ---- the plan: what a viewer with this state sees (pure) ---------------------------------------------------------------------------
    private static boolean vlag(Z10StandPayload s, String vlag) {
        int i = Z10Stand.VLAGGEN.indexOf(vlag);
        return i >= 0 && (s.vlaggen() >> i & 1) != 0;
    }

    /** The grate of the Smokkelgeul is drawn shut (iron bars) until the smuggler's route is his (hq02). */
    public static boolean roosterDicht(Z10StandPayload s) {
        return !vlag(s, Z10Ids.VLAG_SMOKKELROUTE);
    }

    /** The cat flap is drawn shut until hq08's Duim ring opened it. */
    public static boolean luikDicht(Z10StandPayload s) {
        return !vlag(s, Z10Ids.VLAG_LUIK);
    }

    /** The great doors are drawn open (leaves out on the square) once all four rings are in. */
    public static boolean poortOpen(Z10StandPayload s) {
        return vlag(s, Z10Ids.VLAG_POORT);
    }

    /** Hall 7's campfire burns cold (grey, unlit) until hq08 is done. */
    public static boolean vuurGrauw(Z10StandPayload s) {
        return !vlag(s, Z10Ids.VLAG_KLAAR);
    }

    /** Hall 5's pink crystal is drained grey (grauw 2) until the Bergeshart is pink again. */
    public static boolean kathedraalGrauw(Z10StandPayload s) {
        return Z10Stand.grauw(s, 5) > 0;
    }

    /** The niches with a steentje laid back (1..21). */
    public static List<Integer> nissen(Z10StandPayload s) {
        List<Integer> uit = new ArrayList<>();
        for (int n = 1; n <= Z10Ids.STEENTJES; n++) {
            if ((s.gelegd() >> (n - 1) & 1) != 0) {
                uit.add(n);
            }
        }
        return uit;
    }

    /**
     * How much of the fog's colour drains to grey in hall {@code hal} (0..1): only the halls that colour back per player (5, 6, 7; hall 1 is 0
     * either way), by their grauw grade (Z10Ids.GRAUW 2, 3, 4 -> 0.44, 0.66, 0.88); 0 once his main quest coloured the hall back.
     */
    public static float grauwMist(Z10StandPayload s, int hal) {
        return hal >= 5 && hal <= 7 ? Z10Stand.grauw(s, hal) * 0.22f : 0f;
    }

    /** A little warmth in the fog of halls 6 and 7 once they are coloured back (smoke and warmth, the campfire): 0..1. */
    public static float warmMist(Z10StandPayload s, int hal) {
        return (hal == 6 || hal == 7) && Z10Stand.grauw(s, hal) == 0 ? 0.35f : 0f;
    }

    /** The cat flap shut: dark oak trapdoors standing up in the middle layer of the box (x of the anchor), 3 x 3; empty when open. */
    public static Map<BlockPos, BlockState> kattenluik(Z10StandPayload s) {
        Map<BlockPos, BlockState> uit = new LinkedHashMap<>();
        if (!luikDicht(s)) {
            return uit;
        }
        BlockPos l = kattenluik();
        BlockState klep = Blocks.DARK_OAK_TRAPDOOR.defaultBlockState().setValue(TrapDoorBlock.OPEN, true).setValue(TrapDoorBlock.FACING, Direction.WEST)
                .setValue(TrapDoorBlock.HALF, Half.BOTTOM);
        for (int dz = -1; dz <= 1; dz++) {
            for (int dy = 0; dy <= 2; dy++) {
                uit.put(l.offset(0, dy, dz), klep);
            }
        }
        return uit;
    }

    /** The mine bell (hanging from the chain) after di2. */
    public static BlockState belBlok() {
        return Blocks.BELL.defaultBlockState().setValue(BellBlock.ATTACHMENT, BellAttachType.CEILING).setValue(BellBlock.FACING, Direction.WEST);
    }

    /** The boorkop kettle after di5: the corner cauldron full of soup (steam: the client). */
    public static BlockState ketelBlok() {
        return Blocks.WATER_CAULDRON.defaultBlockState().setValue(LayeredCauldronBlock.LEVEL, 3);
    }

    /** Hall 7's cold campfire: the built (lit) campfire unlit. */
    public static BlockState koudVuur(BlockState vuur) {
        return vuur.hasProperty(CampfireBlock.LIT) ? vuur.setValue(CampfireBlock.LIT, false) : vuur;
    }

    // ---- hall 5: the pink crystal and its grey (a bijective swap of opaque/glass for opaque/glass, the same light) --------------------------
    /** Pink block -> its drained grey (the froglight cores stay: "grauw met roze puntjes", BOUWPLAN10 2.6). */
    public static final Map<Block, Block> GRIJS = Map.of(Blocks.PINK_CONCRETE, Blocks.LIGHT_GRAY_CONCRETE, Blocks.PINK_TERRACOTTA, Blocks.LIGHT_GRAY_TERRACOTTA,
            Blocks.MAGENTA_TERRACOTTA, Blocks.GRAY_TERRACOTTA, Blocks.PINK_STAINED_GLASS, Blocks.LIGHT_GRAY_STAINED_GLASS, Blocks.MAGENTA_STAINED_GLASS,
            Blocks.GRAY_STAINED_GLASS);

    // ---- the two bits -------------------------------------------------------------------------------------------------------------------
    public static int bits(ServerPlayer p) {
        CompoundTag dev = Spelers.data(p).extra.get(DATA);
        int b = 0;
        if (Questlog.klaarLees(p, QUEST_BEL) || dev != null && dev.getBooleanOr("bel", false)) {
            b |= BEL;
        }
        if (Questlog.klaarLees(p, QUEST_KETEL) || dev != null && dev.getBooleanOr("ketel", false)) {
            b |= KETEL;
        }
        if (Questlog.klaarLees(p, QUEST_STAKING) || dev != null && dev.getBooleanOr("staking", false)) {   // z10-afwerking
            b |= STAKING;
        }
        return b;
    }

    /** Sends his bits; without {@code altijd} only when they changed. True = sent. */
    public static boolean stuur(ServerPlayer p, boolean altijd) {
        int b = bits(p);
        Integer oud = GESTUURD.get(p.getUUID());
        if (!altijd && oud != null && oud == b) {
            return false;
        }
        GESTUURD.put(p.getUUID(), b);
        try {
            if (p.connection != null) {
                KernPayloads.stuur(p, new Z10DecorPayload(b));
            }
        } catch (RuntimeException ex) {
            // (a test player without a real connection)
        }
        return true;
    }

    /** Called from {@code Z10HallenRegistry.register} (one line, z10-decor). */
    public static void register(IEventBus modBus) {
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer p) {
                stuur(p, true);
            }
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerChangedDimensionEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer p) {
                stuur(p, true);
            }
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> GESTUURD.remove(e.getEntity().getUUID()));
        nl.juiced.guhs.world.TikWacht.post("Z10Decor", e -> {
            if (e.getServer().getTickCount() % 20 != 13) {
                return;
            }
            ServerLevel sl = Vadsrijk.level(e.getServer());
            if (sl != null) {
                for (ServerPlayer p : sl.players()) {
                    stuur(p, false);
                }
            }
        });
        NeoForge.EVENT_BUS.addListener(Z10Decor::commando);
    }

    /** Called from {@code Z10HallenRegistry.payloads} (one line, z10-decor). */
    public static void payloads(PayloadRegistrar r) {
        r.playToClient(Z10DecorPayload.TYPE, Z10DecorPayload.STREAM_CODEC, (s, c) -> c.enqueueWork(() -> Client.zet(s.bits())));
    }

    // ---- dev: /guhs vadsrijk zone10decor ... --------------------------------------------------------------------------------------------
    private static void commando(RegisterCommandsEvent event) {
        LiteralArgumentBuilder<CommandSourceStack> z = Commands.literal("zone10decor").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS));
        z.then(Commands.literal("stand").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            Z10StandPayload s = Z10Stand.van(p);
            StringBuilder t = new StringBuilder("Zone 10 decor: grauw");
            for (int h = 1; h <= 7; h++) {
                t.append(' ').append(h).append('=').append(Z10Stand.grauw(s, h));
            }
            t.append(" | rooster ").append(roosterDicht(s) ? "dicht" : "open").append(", kattenluik ").append(luikDicht(s) ? "dicht" : "open")
                    .append(", poort ").append(poortOpen(s) ? "open" : "dicht").append(", vuur hal 7 ").append(vuurGrauw(s) ? "grauw" : "warm")
                    .append(", hal 5 ").append(kathedraalGrauw(s) ? "grauw" : "roze").append(" | nisjes ").append(nissen(s));
            int b = bits(p);
            t.append(" | bel ").append((b & BEL) != 0 ? "ja" : "nee").append(", ketel ").append((b & KETEL) != 0 ? "ja" : "nee").append(", staking ")
                    .append((b & STAKING) != 0 ? "ja" : "nee");
            t.append(" | afwerking: rook ").append(Z10Wereldstand.rook(s) ? "ja" : "nee").append(", duimen ").append(Z10Wereldstand.duimenBewegen(s) ? "persen" : "stil")
                    .append(", boren ").append(Z10Wereldstand.borenDraaien(s) ? "draaien" : "snoep").append(", vluchtelingen ").append(Z10Wereldstand.vluchtelingen(s))
                    .append(", kraampjes ").append(Z10Wereldstand.kraampjes(s) ? "ja" : "nee").append(", stakingsborden ")
                    .append(Z10Wereldstand.stakingsborden(s, b) ? "ja" : "nee").append(", bootjes ").append(Z10Wereldstand.bootjes(s, true) ? "'s nachts" : "nee");
            c.getSource().sendSuccess(() -> Component.literal(t.toString()), false);
            return 1;
        }));
        for (String wat : new String[] {"bel", "ketel", "staking"}) {
            z.then(Commands.literal(wat).executes(c -> {
                ServerPlayer p = c.getSource().getPlayerOrException();
                CompoundTag d = Spelers.data(p).extra(DATA);
                boolean aan = !d.getBooleanOr(wat, false);
                d.putBoolean(wat, aan);
                stuur(p, false);
                c.getSource().sendSuccess(() -> Component.literal("Zone 10 decor: " + wat + " (zonder de quest) = " + aan), false);
                return 1;
            }));
        }
        z.then(Commands.literal("wand").then(Commands.argument("n", IntegerArgumentType.integer(0, Z10Ids.STEENTJES)).executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            int n = IntegerArgumentType.getInteger(c, "n");
            boolean aan = !Z10Stand.inWand(p, n == 0 ? 1 : n);
            for (int i = n == 0 ? 1 : n; i <= (n == 0 ? Z10Ids.STEENTJES : n); i++) {
                Z10Stand.zetWand(p, i, aan);
            }
            c.getSource().sendSuccess(() -> Component.literal("Zone 10 decor: nisje " + (n == 0 ? "1..21" : n) + " = " + aan), false);
            return 1;
        })));
        event.getDispatcher().register(nl.juiced.guhs.feature.vadsrijk.kern.VadsrijkCommando.wortel(z));
    }

    // ---- client side (no client classes here) -------------------------------------------------------------------------------------------
    /** The viewer's two bits; {@link #BIJ} is told (old, new) on every change. */
    public static final class Client {
        private static int bits;
        public static final List<IntConsumer> BIJ = new CopyOnWriteArrayList<>();

        private Client() {
        }

        public static void zet(int b) {
            int oud = bits;
            bits = b;
            if (oud != b) {
                BIJ.forEach(h -> h.accept(oud));
            }
        }

        public static int bits() {
            return bits;
        }

        public static boolean bel() {
            return (bits & BEL) != 0;
        }

        public static boolean ketel() {
            return (bits & KETEL) != 0;
        }
    }
}
