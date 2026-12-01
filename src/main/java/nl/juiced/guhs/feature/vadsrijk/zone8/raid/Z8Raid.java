package nl.juiced.guhs.feature.vadsrijk.zone8.raid;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import javax.annotation.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.kern.Flauwvallen;
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;
import nl.juiced.guhs.feature.vadsrijk.kern.Vadsrijk;
import nl.juiced.guhs.feature.vadsrijk.kern.baas.Arenas;
import nl.juiced.guhs.feature.vadsrijk.kern.baas.BaasKist;
import nl.juiced.guhs.feature.vadsrijk.kern.baas.BaasStats;
import nl.juiced.guhs.feature.vadsrijk.kern.baas.VadsrijkBaas;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.LootTabel;
import nl.juiced.guhs.feature.vadsrijk.kern.party.Partijen;
import nl.juiced.guhs.feature.vadsrijk.kern.scene.RijkScenes;
import nl.juiced.guhs.feature.vadsrijk.npc.Questlog;
import nl.juiced.guhs.feature.vadsrijk.vfx.Deeltje;
import nl.juiced.guhs.feature.vadsrijk.vfx.Vfx;
import nl.juiced.guhs.feature.vadsrijk.zone8.Z8Ids;

/**
 * Zone 8: the raid De Rijdende Burcht (lv 80 advice, 1-10 players, 4 parts in 6 stops, see {@link Z8RaidPlekken}). The rules of
 * zone 7's raid (Z7Raid): ONE group at a time, the others queue at De Opstelplaats; every stop is a checkpoint; nobody standing in a
 * started fight for 3 s = wipe (the stop starts again, no limit); every clear a chest. Progress: {@code Spelers.data(p).extra("z8raid")}
 * {clear, clears, fase, scenes} (Vahoegje, Vitrine, FTB read it).
 * <ul>
 *   <li><b>The way in</b>: the horseshoe circle in the open world: stand on it for 3 s (alone or together). Open once the Round Table is
 *       done (flag {@code zone8_klaar}, or the quest action {@code z8_raid:open}); no level, ever. Back on the horseshoe while your group is
 *       still inside = back in.</li>
 *   <li><b>The way out</b>: the light column on the deck after the clear, the button in chat / {@code /guhs vadsrijk z8raid verlaat}, or
 *       everybody away for two minutes.</li>
 *   <li><b>Clear</b>: chests, the Keizersring van de Lange Vinger (first clear), titles, {@code z8:raid_klaar}, flag {@code z8_brie_om},
 *       and after the first clear four scenes ({@link Z8RaidNa}).</li>
 * </ul>
 */
public final class Z8Raid {
    /** Boss per stop ("" = not a boss). */
    public static final String[] BAZEN = {"", "", "", "", "stempel", "streng", "brie"};
    public static final int START_TICKS = 60, LEEG_TICKS = 20 * 120, KLAAR_TICKS = 20 * 240, ROEP_TICKS = 20 * 60;
    public static final String OPEN_VLAG = "z8raid:open";

    public static final class Groep {
        public final List<UUID> leden = new ArrayList<>();
        public final Map<UUID, String> namen = new HashMap<>();
        public int n;
        public int halte = 1;
        public int wipes;
        public long start, gevechtStart = -1, klaarOp = -1, leegSinds = -1;
        public int leegInArena;
        public final Set<UUID> flauw = new HashSet<>();
        public final Set<UUID> nep = new HashSet<>();

        public boolean klaar() {
            return halte > Z8RaidPlekken.HALTES;
        }
    }

    @Nullable
    static Groep groep;
    static final List<List<UUID>> RIJ = new ArrayList<>();
    private static final Map<UUID, Long> OP_CIRKEL = new HashMap<>();
    private static final Map<UUID, Long> DICHT_BERICHT = new HashMap<>();
    private static long geroepenOp = -1;
    public static final Set<UUID> DEV_MEE = new HashSet<>();
    static final boolean[] DEV_SPAWN = new boolean[Z8RaidPlekken.HALTES + 1];
    /** Gametests: no OP/creative bypass. */
    public static boolean TEST_STRENG;
    public static int clearsBeloond;
    static final Achtervolging ACHTERVOLGING = new Achtervolging();
    static final Machinekamer MACHINEKAMER = new Machinekamer();
    static final Kanonnenzaal KANONNENZAAL = new Kanonnenzaal();

    private Z8Raid() {
    }

    // ---- queries ------------------------------------------------------------------------------------------------------------

    @Nullable
    public static Groep groep() {
        return groep;
    }

    public static int n() {
        return groep == null ? 1 : groep.n;
    }

    /** In a running raid group (also between two phases)? */
    public static boolean inGroep(ServerPlayer p) {
        return groep != null && groep.leden.contains(p.getUUID());
    }

    public static boolean inBurcht(ServerPlayer p) {
        return (Vadsrijk.in(p) || Z8RaidPlekken.testAnker != null) && Z8RaidPlekken.inBurcht(p.getX(), p.getY(), p.getZ());
    }

    /** Does this player count in the fight of this stop? */
    public static boolean doetMee(ServerPlayer p, int halte) {
        if (!Z8RaidPlekken.inArena(halte, p.getX(), p.getY(), p.getZ())) {
            return false;
        }
        return inGroep(p) || (p.isCreative() && (groep == null || DEV_MEE.contains(p.getUUID())));
    }

    public static boolean magSpawnen(int halte) {
        return (groep != null && groep.halte == halte) || DEV_SPAWN[halte];
    }

    public static String arenaId(int halte) {
        return "z8raid:" + BAZEN[halte];
    }

    @Nullable
    static RaidDeel deel(int halte) {
        return switch (halte) {
            case 1 -> ACHTERVOLGING;
            case 2 -> MACHINEKAMER;
            case 3 -> KANONNENZAAL;
            default -> null;
        };
    }

    /** Is the raid open for this player (the Round Table done; no level, ever)? */
    public static boolean open(ServerPlayer p) {
        if (Questlog.vlag(p, Z8Ids.VLAG_KLAAR) || Spelers.data(p).gezien.contains(OPEN_VLAG)) {
            return true;
        }
        return !TEST_STRENG && (p.isCreative() || p.isSpectator() || p.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER));
    }

    /** Why it is closed: before the reveal (flag {@code z8_onthuld}) nothing about a castle that drives. */
    public static String dichtTekst(ServerPlayer p) {
        return Questlog.vlag(p, Z8Ids.VLAG_ONTHULD) ? "vadsrijk.z8raid.toegang.dicht" : "vadsrijk.z8raid.toegang.nog";
    }

    /** The quest action {@code z8_raid:open} / {@code z8_raid:dicht}. */
    static void actie(ServerPlayer p, String arg) {
        if ("dicht".equals(arg)) {
            Spelers.data(p).gezien.remove(OPEN_VLAG);
            return;
        }
        if (Spelers.data(p).gezien.add(OPEN_VLAG)) {
            p.sendSystemMessage(Component.translatable("vadsrijk.z8raid.open").withStyle(ChatFormatting.GOLD));
        }
    }

    // ---- the tick ------------------------------------------------------------------------------------------------------------

    static void tick(MinecraftServer server) {
        ServerLevel sl = Vadsrijk.level(server);
        if (sl == null) {
            return;
        }
        long nu = sl.getGameTime();
        Z8RaidNa.tick(server);
        if (groep != null && !groep.klaar()) {
            RaidDeel d = deel(groep.halte);
            if (d != null) {
                d.tick(sl);
            }
        }
        if (nu % 5 == 0) {
            Z8RaidBouw.tick(sl);
        }
        if (nu % 10 != 0) {
            return;
        }
        Z8RaidHeraut.tick(sl, nu);
        cirkel(sl, nu);
        if (groep != null) {
            groepTick(sl, nu);
        } else if (!RIJ.isEmpty()) {
            roep(sl, nu);
        }
        for (ServerPlayer p : new ArrayList<>(sl.players())) {
            bewaak(sl, p);
        }
        if (nu % 40 == 0) {
            rijMelding(sl);
        }
    }

    /** One player in the pocket: 1 = put outside (no business here), 2 = fell off and put back, 3 = walked into the exit, 0 = fine. */
    static int bewaak(ServerLevel sl, ServerPlayer p) {
        if (p.isSpectator() || !Z8RaidPlekken.inBurcht(p.getX(), p.getY(), p.getZ()) || RijkScenes.bezig(p)) {
            return 0;
        }
        boolean lid = inGroep(p);
        if (!lid) {
            if ((p.isCreative() || DEV_MEE.contains(p.getUUID())) && !TEST_STRENG) {
                return 0;
            }
            naarBuiten(sl, p);
            p.sendSystemMessage(Component.translatable("vadsrijk.z8raid.voorbij").withStyle(ChatFormatting.GRAY));
            return 1;
        }
        boolean gevallen = p.getY() < Z8RaidPlekken.anker().getY() - 22;
        if (!gevallen && groep.halte >= 2 && !p.isCreative()) {   // over the parapet, on a terrace, back on the grass: no way in from there
            gevallen = !Z8RaidPlekken.inGebouw(p.getX(), p.getY(), p.getZ());
        }
        if (gevallen) {
            naar(p, Vec3.atBottomCenterOf(Z8RaidPlekken.landing(Math.min(Z8RaidPlekken.HALTES, groep.halte))), 90);
            return 2;
        }
        if (groep.klaar() && p.blockPosition().closerThan(Z8RaidPlekken.midden(Z8RaidPlekken.HALTES), 1.6)) {
            naarBuiten(sl, p);
            return 3;
        }
        return 0;
    }

    public static void naar(ServerPlayer p, Vec3 v, float yaw) {
        if (!(p.level() instanceof ServerLevel hier)) {
            return;
        }
        ServerLevel sl = Z8RaidPlekken.testAnker != null ? hier : Vadsrijk.level(hier.getServer());
        if (sl == null) {
            return;
        }
        RaidRit.stop(p);
        if (p.isPassenger()) {
            p.stopRiding();
        }
        sl.getChunk(BlockPos.containing(v));
        p.teleport(new TeleportTransition(sl, v, Vec3.ZERO, yaw, 0f, Set.<Relative>of(), TeleportTransition.DO_NOTHING));
        p.setDeltaMovement(Vec3.ZERO);
        p.resetFallDistance();
    }

    static void naarBuiten(ServerLevel sl, ServerPlayer p) {
        RaidRit.stop(p);
        naar(p, Vec3.atBottomCenterOf(Z8RaidPlekken.buiten()), 90);
        Z8RaidPayloads.stuur(p, new CompoundTag());
    }

    /** Steps out of the raid (button): stays a member, the horseshoe takes you back in. */
    static boolean verlaat(ServerPlayer p) {
        if (!inBurcht(p) || !(p.level() instanceof ServerLevel sl)) {
            return false;
        }
        naarBuiten(sl, p);
        p.sendSystemMessage(Component.translatable("vadsrijk.z8raid.verlaten").withStyle(ChatFormatting.GRAY));
        return true;
    }

    static boolean opHoefijzer(ServerPlayer p) {
        Vec3 c = Vec3.atBottomCenterOf(Z8RaidPlekken.start());
        double dx = p.getX() - c.x, dz = p.getZ() - c.z;
        return Math.abs(p.getY() - c.y) < 3 && dx * dx + dz * dz <= Z8RaidPlekken.START_R * Z8RaidPlekken.START_R;
    }

    static void cirkel(ServerLevel sl, long nu) {
        List<ServerPlayer> op = new ArrayList<>();
        for (ServerPlayer p : sl.players()) {
            if (p.isSpectator() || !p.isAlive() || RijkScenes.bezig(p) || !opHoefijzer(p)) {
                continue;
            }
            if (inGroep(p) && groep.klaar()) {
                continue;
            }
            if (!open(p)) {
                if (nu - DICHT_BERICHT.getOrDefault(p.getUUID(), -1000L) > 100) {
                    DICHT_BERICHT.put(p.getUUID(), nu);
                    Z8RaidBaas.meld(p, dichtTekst(p), ChatFormatting.GRAY);
                }
                continue;
            }
            op.add(p);
        }
        OP_CIRKEL.keySet().retainAll(op.stream().map(ServerPlayer::getUUID).toList());
        for (ServerPlayer p : op) {
            OP_CIRKEL.putIfAbsent(p.getUUID(), nu);
        }
        for (ServerPlayer p : List.copyOf(op)) {   // a member that stepped out: back in
            if (inGroep(p)) {
                op.remove(p);
                if (nu - OP_CIRKEL.get(p.getUUID()) >= START_TICKS) {
                    OP_CIRKEL.remove(p.getUUID());
                    naar(p, Vec3.atBottomCenterOf(Z8RaidPlekken.landing(groep.halte)), 90);
                }
            }
        }
        if (op.isEmpty()) {
            return;
        }
        if (op.stream().anyMatch(p -> nu - OP_CIRKEL.get(p.getUUID()) < START_TICKS)) {
            if (nu % 20 == 0) {
                for (ServerPlayer p : op) {
                    Z8RaidBaas.meld(p, "vadsrijk.z8raid.start.tel", ChatFormatting.GOLD, op.size());
                }
            }
            return;
        }
        List<UUID> wie = metParty(sl, op);
        if (!Z8RaidBouw.klaar(sl)) {
            for (ServerPlayer p : op) {
                Z8RaidBaas.meld(p, "vadsrijk.z8raid.start.bouwt", ChatFormatting.GRAY);
            }
            return;
        }
        OP_CIRKEL.clear();
        if (groep == null && RIJ.isEmpty()) {
            start(sl, wie);
        } else if (RIJ.stream().noneMatch(r -> r.contains(wie.get(0)))) {
            RIJ.add(wie);
            for (UUID id : wie) {
                if (sl.getEntity(id) instanceof ServerPlayer p) {
                    p.sendSystemMessage(Component.translatable("vadsrijk.z8raid.rij.erin", RIJ.size()).withStyle(ChatFormatting.GOLD));
                }
            }
        }
    }

    /** The party leader queues his group; null = in the queue, else the lang key of why not. */
    @Nullable
    public static String partyInRij(List<ServerPlayer> leden) {
        if (leden.isEmpty()) {
            return "vadsrijk.party.raid.te_klein";
        }
        List<UUID> wie = new ArrayList<>();
        for (ServerPlayer p : leden) {
            if (inGroep(p)) {
                return "vadsrijk.party.raid.al_bezig";
            }
            if (!open(p)) {
                return "vadsrijk.z8raid.party.niet_open";
            }
            if (wie.size() < Z8Schaal.MAX) {
                wie.add(p.getUUID());
            }
        }
        for (List<UUID> r : RIJ) {
            if (r.contains(wie.get(0))) {
                return "vadsrijk.party.raid.al_in_rij";
            }
        }
        RIJ.add(wie);
        for (ServerPlayer p : leden) {
            p.sendSystemMessage(Component.translatable("vadsrijk.z8raid.rij.erin", RIJ.size()).withStyle(ChatFormatting.GOLD));
        }
        return null;
    }

    private static boolean bijOpstelplaats(ServerPlayer p) {
        return p.blockPosition().closerThan(Z8RaidPlekken.start(), 48);
    }

    private static List<UUID> metParty(ServerLevel sl, List<ServerPlayer> op) {
        LinkedHashSet<UUID> wie = new LinkedHashSet<>();
        for (ServerPlayer p : op) {
            wie.add(p.getUUID());
        }
        for (ServerPlayer p : op) {
            for (ServerPlayer l : Partijen.leden(p)) {
                if (l.level() == sl && bijOpstelplaats(l) && open(l) && !inGroep(l)) {
                    wie.add(l.getUUID());
                }
            }
        }
        return new ArrayList<>(wie).subList(0, Math.min(Z8Schaal.MAX, wie.size()));
    }

    private static void roep(ServerLevel sl, long nu) {
        List<UUID> eerste = RIJ.get(0);
        List<UUID> hier = new ArrayList<>();
        for (UUID id : eerste) {
            if (sl.getEntity(id) instanceof ServerPlayer p && bijOpstelplaats(p)) {
                hier.add(id);
            }
        }
        if (geroepenOp < 0) {
            geroepenOp = nu;
            for (UUID id : eerste) {
                if (sl.getServer().getPlayerList().getPlayer(id) instanceof ServerPlayer p) {
                    p.sendSystemMessage(Component.translatable("vadsrijk.z8raid.rij.beurt").withStyle(ChatFormatting.GOLD));
                }
            }
        }
        if (nu - geroepenOp >= 200 && !hier.isEmpty() && Z8RaidBouw.klaar(sl)) {
            RIJ.remove(0);
            geroepenOp = -1;
            start(sl, hier);
        } else if (nu - geroepenOp >= ROEP_TICKS) {
            RIJ.remove(0);
            geroepenOp = -1;
        }
    }

    // ---- start / stops / wipe / clear ----------------------------------------------------------------------------------------

    public static Groep start(ServerLevel sl, List<UUID> wie) {
        Groep g = new Groep();
        for (UUID id : wie) {
            if (g.leden.size() < Z8Schaal.MAX && sl.getEntity(id) instanceof ServerPlayer p) {
                g.leden.add(id);
                g.namen.put(id, p.getGameProfile().name());
            }
        }
        begin(sl, g, g.leden.size());
        for (ServerPlayer p : leden(sl)) {
            Spelers.data(p).extra("z8raid").putInt("fase", Math.max(1, Spelers.data(p).extra("z8raid").getIntOr("fase", 0)));
            naar(p, Vec3.atBottomCenterOf(Z8RaidPlekken.landing(1)), 90);
            RijkScenes.titel(p, Component.translatable("vadsrijk.z8raid.deel.1").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD),
                    Component.translatable("vadsrijk.z8raid.deel.1.onder"), 70, 0xF2C25A);
            p.sendSystemMessage(Component.translatable(g.n == 1 ? "vadsrijk.z8raid.start.solo" : "vadsrijk.z8raid.start.groep", g.n).withStyle(ChatFormatting.GOLD));
            p.sendSystemMessage(Component.translatable("vadsrijk.z8raid.verlaat.knop").withStyle(s -> s.withColor(ChatFormatting.GRAY).withUnderlined(true)
                    .withClickEvent(new ClickEvent.RunCommand("/guhs vadsrijk z8raid verlaat"))));
        }
        return g;
    }

    private static void begin(ServerLevel sl, Groep g, int n) {
        g.n = Z8Schaal.n(n);
        g.start = sl.getGameTime();
        groep = g;
        resetAlles(sl);
        naarHalte(sl, g, 1);
    }

    static void resetAlles(ServerLevel sl) {
        for (int h = 1; h <= 3; h++) {
            deel(h).stop(sl);
        }
        for (int h = 4; h <= Z8RaidPlekken.HALTES; h++) {
            Arenas.reset(sl.getServer(), arenaId(h));
        }
        Z8RaidBouw.reset(sl);
    }

    /** The group's stop is now h: it is set up. */
    static void naarHalte(ServerLevel sl, Groep g, int h) {
        g.halte = h;
        g.gevechtStart = -1;
        g.leegInArena = 0;
        if (g.klaar()) {
            return;
        }
        RaidDeel d = deel(h);
        if (d != null) {
            d.begin(sl, g);
        } else {
            Arenas.reset(sl.getServer(), arenaId(h));
        }
    }

    /** A stop is done: its portcullis opens and the group goes on. */
    static void halteKlaar(ServerLevel sl, int h) {
        Groep g = groep;
        if (h < DEV_SPAWN.length) {
            DEV_SPAWN[h] = false;
        }
        if (g == null || g.halte != h) {
            return;
        }
        RaidDeel d = deel(h);
        if (d != null) {
            d.stop(sl);
        }
        if (h >= Z8RaidPlekken.HALTES) {
            klaar(sl, g);
            return;
        }
        Z8RaidBouw.poort(sl, h, false);
        naarHalte(sl, g, h + 1);
        int oud = Z8RaidPlekken.deel(h), nieuw = Z8RaidPlekken.deel(h + 1);
        for (ServerPlayer p : leden(sl)) {
            CompoundTag x = Spelers.data(p).extra("z8raid");
            x.putInt("fase", Math.max(nieuw, x.getIntOr("fase", 0)));
            if (nieuw != oud) {
                RijkScenes.titel(p, Component.translatable("vadsrijk.z8raid.deel." + nieuw).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD),
                        Component.translatable("vadsrijk.z8raid.deel." + nieuw + ".onder"), 70, 0xF2C25A);
            }
            p.sendSystemMessage(Component.translatable("vadsrijk.z8raid.halte." + (h + 1)).withStyle(ChatFormatting.GOLD));
        }
    }

    static void baasVerslagen(ServerLevel sl, Z8RaidBaas b) {
        halteKlaar(sl, b.halte());
    }

    static void klaar(ServerLevel sl, Groep g) {
        g.halte = Z8RaidPlekken.HALTES + 1;
        g.klaarOp = sl.getGameTime();
        g.gevechtStart = -1;
        Z8RaidData d = Z8RaidData.get(sl.getServer());
        d.zet(() -> d.clears++);
        Decorbaan.snelheid(sl, Decorbaan.STILSTAND);
        BlockPos m = Z8RaidPlekken.midden(Z8RaidPlekken.HALTES);
        Vfx.zuil(sl, Vec3.atBottomCenterOf(m), 14, 0xFFE27A, 400);
        int i = 0;
        for (ServerPlayer p : leden(sl)) {
            if (!inBurcht(p)) {
                continue;
            }
            boolean eerste = !Spelers.data(p).extra("z8raid").getBooleanOr("clear", false);
            LootTabel.Resultaat r = Z8RaidLoot.clearKist(p, g, p.getRandom());
            double a = i++ * Math.PI * 2 / Math.max(1, g.leden.size());
            BaasStats.metBaas("z8raid_brie", () -> BaasKist.plaats(sl, p, m.offset((int) Math.round(Math.cos(a) * 5), 0, (int) Math.round(Math.sin(a) * 5)), r));
            Z8RaidLoot.titels(p, g);
            Z8RaidHaken.klaar(p);
            p.sendSystemMessage(Component.translatable("vadsrijk.z8raid.klaar.chat", tijd(sl.getGameTime() - g.start), g.wipes).withStyle(ChatFormatting.GOLD));
            if (eerste) {
                p.sendSystemMessage(Component.translatable("vadsrijk.z8raid.vahoegje").withStyle(ChatFormatting.LIGHT_PURPLE));
                Z8RaidNa.begin(p);
            }
        }
        clearsBeloond++;
    }

    static void wipe(ServerLevel sl, Groep g) {
        g.wipes++;
        int h = g.halte;
        naarHalte(sl, g, h);
        for (ServerPlayer p : leden(sl)) {
            boolean brie = h == Z8RaidPlekken.HALTES;
            RijkScenes.titel(p, Component.translatable("vadsrijk.z8raid.wipe").withStyle(ChatFormatting.RED, ChatFormatting.BOLD),
                    Component.translatable(brie && g.wipes % 2 == 0 ? "vadsrijk.z8raid.wipe.verslag" : "vadsrijk.z8raid.wipe.onder", g.n), 60, 0xFF6A6A);
            if (Z8RaidPlekken.inHalte(h, p.getX(), p.getY(), p.getZ())) {
                naar(p, Vec3.atBottomCenterOf(Z8RaidPlekken.landing(h)), 90);
            }
        }
    }

    public static void stop(ServerLevel sl) {
        for (ServerPlayer p : leden(sl)) {
            RaidRit.stop(p);
            Z8RaidPayloads.stuur(p, new CompoundTag());
        }
        groep = null;
        java.util.Arrays.fill(DEV_SPAWN, false);
        for (int h = 1; h <= 3; h++) {
            deel(h).stop(sl);
        }
        for (int h = 4; h <= Z8RaidPlekken.HALTES; h++) {
            Arenas.reset(sl.getServer(), arenaId(h));
        }
        Decorbaan.stop(sl);
    }

    private static void groepTick(ServerLevel sl, long nu) {
        Groep g = groep;
        List<ServerPlayer> leden = leden(sl);
        boolean iemand = leden.stream().anyMatch(Z8Raid::inBurcht);
        g.leegSinds = iemand ? -1 : (g.leegSinds < 0 ? nu : g.leegSinds);
        if ((g.leegSinds >= 0 && nu - g.leegSinds >= LEEG_TICKS) || (g.klaar() && nu - g.klaarOp >= KLAAR_TICKS)) {
            for (ServerPlayer p : leden) {
                if (inBurcht(p)) {
                    naarBuiten(sl, p);
                }
                p.sendSystemMessage(Component.translatable("vadsrijk.z8raid.vrij").withStyle(ChatFormatting.GRAY));
            }
            stop(sl);
            return;
        }
        if (!g.klaar()) {
            wipeTick(sl, g, leden, nu);
        }
        CompoundTag t = hud(sl, g, nu);
        for (ServerPlayer p : leden) {
            Z8RaidPayloads.stuur(p, t);
        }
    }

    /** Has the fight of this stop begun? Nobody standing in it for 3 s = wipe. */
    static void wipeTick(ServerLevel sl, Groep g, List<ServerPlayer> leden, long nu) {
        boolean bezig;
        RaidDeel d = deel(g.halte);
        if (d != null) {
            bezig = d.begonnen();
        } else {
            VadsrijkBaas b = Arenas.baas(sl, arenaId(g.halte));
            bezig = b != null && !b.geplofd() && (b.vads() < b.maxVads() - 0.5 || !b.bijdragen().spelers().isEmpty());
        }
        if (bezig && g.gevechtStart < 0) {
            g.gevechtStart = nu;
        }
        boolean levend = leden.stream().anyMatch(p -> p.isAlive() && !Flauwvallen.beschermd(p)
                && (Z8RaidPlekken.inArena(g.halte, p.getX(), p.getY(), p.getZ()) || RaidRit.rijdt(p)))
                || (g.halte == 1 && ACHTERVOLGING.springen());   // (in the air between the lane and the deck)
        g.leegInArena = bezig && !levend ? g.leegInArena + 10 : 0;
        if (g.leegInArena >= 60) {
            wipe(sl, g);
        }
    }

    static CompoundTag hud(ServerLevel sl, Groep g, long nu) {
        CompoundTag t = new CompoundTag();
        t.putInt("halte", g.halte);
        t.putInt("deel", g.klaar() ? 5 : Z8RaidPlekken.deel(g.halte));
        t.putInt("n", g.n);
        t.putInt("wipes", g.wipes);
        t.putInt("totaal", (int) ((nu - g.start) / 20));
        t.putInt("gevecht", g.gevechtStart < 0 ? -1 : (int) ((nu - g.gevechtStart) / 20));
        if (!g.klaar()) {
            List<Object[]> balken = List.of();
            RaidDeel d = deel(g.halte);
            if (d != null) {
                balken = d.hud();
            } else if (Arenas.baas(sl, arenaId(g.halte)) instanceof Z8RaidBaas b) {
                t.putInt("enrage", b.enrageSeconden());
                balken = b.hudExtra();
            }
            ListTag extra = new ListTag();
            for (Object[] e : balken) {
                CompoundTag x = new CompoundTag();
                x.putString("k", (String) e[0]);
                x.putFloat("f", ((Number) e[1]).floatValue());
                x.putBoolean("u", (Boolean) e[2]);
                extra.add(x);
            }
            t.put("extra", extra);
        }
        ListTag leden = new ListTag();
        for (UUID id : g.leden) {
            CompoundTag l = new CompoundTag();
            l.putString("naam", g.namen.getOrDefault(id, "?"));
            if (g.nep.contains(id)) {
                l.putFloat("vads", 1);
                l.putFloat("max", 1);
                l.putString("klasse", "nep");
                l.putBoolean("binnen", true);
            } else if (sl.getServer().getPlayerList().getPlayer(id) instanceof ServerPlayer p) {
                l.putFloat("vads", (float) Spelers.data(p).vads);
                l.putFloat("max", (float) Spelers.maxVads(p));
                l.putString("klasse", Spelers.data(p).klasse);
                l.putBoolean("flauw", Flauwvallen.beschermd(p) || !p.isAlive());
                l.putBoolean("binnen", inBurcht(p));
            } else {
                l.putBoolean("weg", true);
            }
            leden.add(l);
        }
        t.put("leden", leden);
        return t;
    }

    /** At De Opstelplaats: is the castle free, where are we in the queue? */
    private static void rijMelding(ServerLevel sl) {
        for (ServerPlayer p : sl.players()) {
            if (inGroep(p) || !p.blockPosition().closerThan(Z8RaidPlekken.start(), 14) || !open(p) || OP_CIRKEL.containsKey(p.getUUID())) {
                continue;
            }
            int plek = -1;
            for (int i = 0; i < RIJ.size(); i++) {
                if (RIJ.get(i).contains(p.getUUID())) {
                    plek = i + 1;
                }
            }
            int deel = groep == null ? 0 : Z8RaidPlekken.deel(Math.min(Z8RaidPlekken.HALTES, groep.halte));
            if (plek > 0) {
                Z8RaidBaas.meld(p, "vadsrijk.z8raid.wacht.plek", ChatFormatting.GOLD, plek, deel);
            } else if (groep != null) {
                Z8RaidBaas.meld(p, "vadsrijk.z8raid.wacht.bezet", ChatFormatting.GOLD, groep.n, deel, RIJ.size());
            }
        }
    }

    public static List<ServerPlayer> leden(ServerLevel sl) {
        List<ServerPlayer> l = new ArrayList<>();
        if (groep != null) {
            for (UUID id : groep.leden) {
                ServerPlayer p = sl.getServer().getPlayerList().getPlayer(id);
                if (p != null) {
                    l.add(p);
                }
            }
        }
        return l;
    }

    /** A chat line of somebody for every member in the castle. */
    static void zeg(ServerLevel sl, String wie, String key, Object... args) {
        Component c = Component.translatable("vadsrijk.z8raid.wie." + wie).withStyle(ChatFormatting.GOLD).append(Component.literal(": ").withStyle(ChatFormatting.GOLD))
                .append(Component.translatable(key, args).withStyle(ChatFormatting.WHITE));
        for (ServerPlayer p : leden(sl)) {
            if (inBurcht(p)) {
                p.sendSystemMessage(c);
            }
        }
    }

    static void titelAlle(ServerLevel sl, String titel, String onder) {
        for (ServerPlayer p : leden(sl)) {
            RijkScenes.titel(p, Component.translatable(titel).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), Component.translatable(onder), 60, 0xF2C25A);
        }
    }

    public static String tijd(long ticks) {
        long s = ticks / 20;
        return String.format("%d:%02d", s / 60, s % 60);
    }

    // ---- kern hooks -------------------------------------------------------------------------------------------------------------

    @Nullable
    static BlockPos checkpoint(ServerPlayer p) {
        if (!inGroep(p) || !inBurcht(p)) {
            return null;
        }
        return Z8RaidPlekken.landing(Math.max(1, Math.min(Z8RaidPlekken.HALTES, groep.halte)));
    }

    static void flauw(ServerPlayer p) {
        if (inGroep(p) && inBurcht(p)) {
            groep.flauw.add(p.getUUID());
            RaidRit.stop(p);
            if (p.level() instanceof ServerLevel sl) {
                Vfx.deeltjes(sl, Deeltje.PLUIS, p.position().add(0, 1, 0), 10, 0xFFE8F4, 0.5, 0.03);
                sl.sendParticles(ParticleTypes.POOF, p.getX(), p.getY() + 1, p.getZ(), 6, 0.3, 0.4, 0.3, 0.02);
                sl.playSound(null, p.blockPosition(), SoundEvents.WOOL_FALL, SoundSource.PLAYERS, 1f, 0.8f);
            }
        }
    }

    static boolean zacht(ServerPlayer p) {
        return inBurcht(p) && (inGroep(p) || groep == null);
    }

    /** Logging out: the horse is gone (the seat is empty); the place in the group stays. */
    static void uit(ServerPlayer p) {
        RaidRit.stop(p);
        OP_CIRKEL.remove(p.getUUID());
    }

    /** Logging in: the scenes that were still to come; the frames and the horse come with the next tick. */
    static void in(ServerPlayer p) {
        Z8RaidNa.hervat(p);
    }

    public static void wisAlles() {
        groep = null;
        RIJ.clear();
        OP_CIRKEL.clear();
        DICHT_BERICHT.clear();
        geroepenOp = -1;
        DEV_MEE.clear();
        java.util.Arrays.fill(DEV_SPAWN, false);
        RaidRit.vergeet();
        Z8RaidNa.vergeet();
    }

    public static Groep testGroep(int n) {
        Groep g = new Groep();
        for (int i = 0; i < n; i++) {
            UUID id = new UUID(0x28, i);
            g.leden.add(id);
            g.namen.put(id, "test" + i);
            g.nep.add(id);
        }
        g.n = Z8Schaal.n(n);
        groep = g;
        return g;
    }

    public static Groep devStart(ServerLevel sl, ServerPlayer p, int n) {
        Groep g = start(sl, List.of(p.getUUID()));
        for (int i = 1; i < Z8Schaal.n(n); i++) {
            UUID id = new UUID(0x2800, i);
            g.leden.add(id);
            g.nep.add(id);
            g.namen.put(id, "Nepguh " + i);
        }
        g.n = Z8Schaal.n(n);
        naarHalte(sl, g, 1);
        return g;
    }
}
