package nl.juiced.guhs.feature.vadsrijk.zone10.raid;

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
import nl.juiced.guhs.feature.vadsrijk.zone10.Z10Ids;

/**
 * Zone 10: the raid De Grote Pers (lv 90 advice, 1-10 players, 4 parts = 4 stops, see {@link Z10RaidPlekken}; SPELEN10 5, VERHAAL10 4.9 + 5).
 * The rules of zones 7 and 8: ONE group at a time, the others queue on the quay; every stop is a checkpoint; nobody standing in a started fight
 * for 3 s = wipe (the stop starts again, no limit); every clear a chest. Progress: {@code Spelers.data(p).extra("zone10raid")} {clear, clears,
 * fase, scenes} (Vahoegje, Vitrine, FTB read it).
 * <ul>
 *   <li><b>The way in</b>: the big cushion on the quay of De Grote Pers (spot {@code zone10_raid_ingang}): stand on it for 3 s (alone or
 *       together). Open once "Onder de duim" is done ({@code zone10_hq07_pers}, or the quest action {@code zone10_raid:open}); no level, ever.
 *       Back on the cushion while your group is still inside = back in.</li>
 *   <li><b>Knus' cushions</b> ({@link Kussens}): everybody carries one through the whole raid.</li>
 *   <li><b>The way out</b>: the light column in the last hall after the clear, the button in chat / {@code /guhs vadsrijk zone10raid verlaat},
 *       or everybody away for two minutes.</li>
 *   <li><b>Clear</b>: chests, the Keizersring van de Duim (first clear), the title Duimbreed, {@code zone10:raid_klaar}, flag
 *       {@code zone10_duim_om}, and after the first clear the three scenes ({@link Z10RaidNa}).</li>
 * </ul>
 */
public final class Z10Raid {
    /** Boss per stop ("" = not a boss). */
    public static final String[] BAZEN = {"", "", "knarsbeen", "kwark", "drukduim"};
    public static final int START_TICKS = 60, LEEG_TICKS = 20 * 120, KLAAR_TICKS = 20 * 240, ROEP_TICKS = 20 * 60;
    public static final String OPEN_VLAG = "zone10raid:open";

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
            return halte > Z10RaidPlekken.HALTES;
        }
    }

    @Nullable
    static Groep groep;
    static final List<List<UUID>> RIJ = new ArrayList<>();
    private static final Map<UUID, Long> OP_KUSSEN = new HashMap<>();
    private static final Map<UUID, Long> DICHT_BERICHT = new HashMap<>();
    private static final Set<UUID> KNECHTEN = new LinkedHashSet<>();
    private static long geroepenOp = -1;
    public static final Set<UUID> DEV_MEE = new HashSet<>();
    static final boolean[] DEV_SPAWN = new boolean[Z10RaidPlekken.HALTES + 1];
    /** Gametests: no OP/creative bypass. */
    public static boolean TEST_STRENG;
    public static int clearsBeloond;
    static final Gracht GRACHT = new Gracht();
    static final Buizenpost BUIZENPOST = new Buizenpost();

    private Z10Raid() {
    }

    // ---- queries ------------------------------------------------------------------------------------------------------------

    @Nullable
    public static Groep groep() {
        return groep;
    }

    public static int n() {
        return groep == null ? 1 : groep.n;
    }

    /** In a running raid group (also between two parts)? */
    public static boolean inGroep(ServerPlayer p) {
        return groep != null && groep.leden.contains(p.getUUID());
    }

    public static boolean inPers(ServerPlayer p) {
        return (Vadsrijk.in(p) || Z10RaidPlekken.testAnker != null) && Z10RaidPlekken.inPers(p.getX(), p.getY(), p.getZ());
    }

    /** Does this player count in the fight of this stop? (In a tube capsule you count for stop 3.) */
    public static boolean doetMee(ServerPlayer p, int halte) {
        if (!Z10RaidPlekken.inArena(halte, p.getX(), p.getY(), p.getZ()) && !(halte == 3 && p.getVehicle() instanceof Buiskoker)) {
            return false;
        }
        return inGroep(p) || (p.isCreative() && (groep == null || DEV_MEE.contains(p.getUUID())));
    }

    public static boolean magSpawnen(int halte) {
        return (groep != null && groep.halte == halte) || DEV_SPAWN[halte];
    }

    public static String arenaId(int halte) {
        return "zone10raid:" + BAZEN[halte];
    }

    @Nullable
    static RaidStuk deel(int halte) {
        return switch (halte) {
            case 1 -> GRACHT;
            case 3 -> BUIZENPOST;
            default -> null;
        };
    }

    /** Is the raid open for this player ("Onder de duim" done; no level, ever)? */
    public static boolean open(ServerPlayer p) {
        if (Questlog.klaarLees(p, Z10Ids.HOOFD.get(6)) || Spelers.data(p).gezien.contains(OPEN_VLAG)) {
            return true;
        }
        return !TEST_STRENG && (p.isCreative() || p.isSpectator() || p.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER));
    }

    /** Why it is closed (Fluister: "De Pers is nog dicht. Sluip eerst eens naar binnen."). */
    public static String dichtTekst(ServerPlayer p) {
        return "vadsrijk.zone10raid.toegang.dicht";
    }

    /** The quest action {@code zone10_raid:open} / {@code zone10_raid:dicht}. */
    static void actie(ServerPlayer p, String arg) {
        if ("dicht".equals(arg)) {
            Spelers.data(p).gezien.remove(OPEN_VLAG);
            return;
        }
        if (Spelers.data(p).gezien.add(OPEN_VLAG)) {
            p.sendSystemMessage(Component.translatable("vadsrijk.zone10raid.open").withStyle(ChatFormatting.GOLD));
        }
    }

    // ---- the tick ------------------------------------------------------------------------------------------------------------

    static void tick(MinecraftServer server) {
        ServerLevel sl = Vadsrijk.level(server);
        if (sl == null) {
            return;
        }
        long nu = sl.getGameTime();
        Z10RaidNa.tick(server);
        if (groep != null && !groep.klaar()) {
            RaidStuk d = deel(groep.halte);
            if (d != null) {
                d.tick(sl);
            }
            if (groep.halte == 4) {
                valbuis(sl);
            }
        }
        if (nu % 5 == 0) {
            Z10RaidBouw.tick(sl);
        }
        if (nu % 10 != 0) {
            return;
        }
        Z10RaidHeraut.tick(sl, nu);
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

    /** Stop 4: the drop tube in De Postkamer takes you down to the last hall. */
    static void valbuis(ServerLevel sl) {
        Vec3 v = Buizenpost.valbuis();
        for (ServerPlayer p : leden(sl)) {
            if (!p.isPassenger() && p.isAlive() && Buizenpost.bij(p, v)) {
                BUIZENPOST.rij(sl, p, Buizen.VAL);
            }
        }
    }

    /** One player in the pocket: 1 = put outside (no business here), 2 = fell and put back, 3 = walked into the exit, 0 = fine. */
    static int bewaak(ServerLevel sl, ServerPlayer p) {
        if (p.isSpectator() || !Z10RaidPlekken.inPers(p.getX(), p.getY(), p.getZ()) || RijkScenes.bezig(p)) {
            return 0;
        }
        boolean lid = inGroep(p);
        if (!lid) {
            if ((p.isCreative() || DEV_MEE.contains(p.getUUID())) && !TEST_STRENG) {
                return 0;
            }
            naarBuiten(sl, p);
            p.sendSystemMessage(Component.translatable("vadsrijk.zone10raid.voorbij").withStyle(ChatFormatting.GRAY));
            return 1;
        }
        if (p.isPassenger()) {
            return 0;
        }
        double dy = p.getY() - Z10RaidPlekken.anker().getY();
        boolean gevallen = dy < -8;
        if (!gevallen && !p.isCreative() && Z10RaidPlekken.halteOp(p.getX(), p.getY(), p.getZ()) == 0 && dy > 2) {
            gevallen = true;   // (out of a tube, or on a roof: no way on from there)
        }
        if (gevallen) {
            naar(p, Vec3.atBottomCenterOf(Z10RaidPlekken.landing(Math.min(Z10RaidPlekken.HALTES, groep.halte))), -90);
            return 2;
        }
        if (groep.klaar() && p.blockPosition().closerThan(Z10RaidPlekken.midden(Z10RaidPlekken.HALTES), 1.6)) {
            naarBuiten(sl, p);
            return 3;
        }
        return 0;
    }

    public static void naar(ServerPlayer p, Vec3 v, float yaw) {
        if (!(p.level() instanceof ServerLevel hier)) {
            return;
        }
        ServerLevel sl = Z10RaidPlekken.testAnker != null ? hier : Vadsrijk.level(hier.getServer());
        if (sl == null) {
            return;
        }
        if (p.isPassenger()) {
            p.stopRiding();
        }
        sl.getChunk(BlockPos.containing(v));
        p.teleport(new TeleportTransition(sl, v, Vec3.ZERO, yaw, 0f, Set.<Relative>of(), TeleportTransition.DO_NOTHING));
        p.setDeltaMovement(Vec3.ZERO);
        p.resetFallDistance();
    }

    static void naarBuiten(ServerLevel sl, ServerPlayer p) {
        Kussens.neem(p);
        naar(p, Vec3.atBottomCenterOf(Z10RaidPlekken.buiten()), 90);
        Z10RaidPayloads.stuur(p, new CompoundTag());
    }

    /** Steps out of the raid (button): stays a member, the cushion on the quay takes you back in. */
    static boolean verlaat(ServerPlayer p) {
        if (!inPers(p) || !(p.level() instanceof ServerLevel sl)) {
            return false;
        }
        naarBuiten(sl, p);
        p.sendSystemMessage(Component.translatable("vadsrijk.zone10raid.verlaten").withStyle(ChatFormatting.GRAY));
        return true;
    }

    static boolean opKussen(ServerPlayer p) {
        Vec3 c = Vec3.atBottomCenterOf(Z10RaidPlekken.start());
        double dx = p.getX() - c.x, dz = p.getZ() - c.z;
        return Math.abs(p.getY() - c.y) < 3 && dx * dx + dz * dz <= Z10RaidPlekken.START_R * Z10RaidPlekken.START_R;
    }

    static void cirkel(ServerLevel sl, long nu) {
        List<ServerPlayer> op = new ArrayList<>();
        for (ServerPlayer p : sl.players()) {
            if (p.isSpectator() || !p.isAlive() || RijkScenes.bezig(p) || !opKussen(p)) {
                continue;
            }
            if (inGroep(p) && groep.klaar()) {
                continue;
            }
            if (!open(p)) {
                if (nu - DICHT_BERICHT.getOrDefault(p.getUUID(), -1000L) > 100) {
                    DICHT_BERICHT.put(p.getUUID(), nu);
                    Z10RaidBaas.meld(p, dichtTekst(p), ChatFormatting.GRAY);
                }
                continue;
            }
            op.add(p);
        }
        OP_KUSSEN.keySet().retainAll(op.stream().map(ServerPlayer::getUUID).toList());
        for (ServerPlayer p : op) {
            OP_KUSSEN.putIfAbsent(p.getUUID(), nu);
        }
        for (ServerPlayer p : List.copyOf(op)) {   // a member that stepped out: back in
            if (inGroep(p)) {
                op.remove(p);
                if (nu - OP_KUSSEN.get(p.getUUID()) >= START_TICKS) {
                    OP_KUSSEN.remove(p.getUUID());
                    naar(p, Vec3.atBottomCenterOf(Z10RaidPlekken.landing(groep.halte)), -90);
                    Kussens.geef(p);
                }
            }
        }
        if (op.isEmpty()) {
            return;
        }
        if (op.stream().anyMatch(p -> nu - OP_KUSSEN.get(p.getUUID()) < START_TICKS)) {
            if (nu % 20 == 0) {
                for (ServerPlayer p : op) {
                    Z10RaidBaas.meld(p, "vadsrijk.zone10raid.start.tel", ChatFormatting.GOLD, op.size());
                }
            }
            return;
        }
        List<UUID> wie = metParty(sl, op);
        if (!Z10RaidBouw.klaar(sl)) {
            for (ServerPlayer p : op) {
                Z10RaidBaas.meld(p, "vadsrijk.zone10raid.start.bouwt", ChatFormatting.GRAY);
            }
            return;
        }
        OP_KUSSEN.clear();
        if (groep == null && RIJ.isEmpty()) {
            start(sl, wie);
        } else if (RIJ.stream().noneMatch(r -> r.contains(wie.get(0)))) {
            RIJ.add(wie);
            for (UUID id : wie) {
                if (sl.getEntity(id) instanceof ServerPlayer p) {
                    p.sendSystemMessage(Component.translatable("vadsrijk.zone10raid.rij.erin", RIJ.size()).withStyle(ChatFormatting.GOLD));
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
                return "vadsrijk.zone10raid.party.niet_open";
            }
            if (wie.size() < Z10Schaal.MAX) {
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
            p.sendSystemMessage(Component.translatable("vadsrijk.zone10raid.rij.erin", RIJ.size()).withStyle(ChatFormatting.GOLD));
        }
        return null;
    }

    private static boolean bijKade(ServerPlayer p) {
        return p.blockPosition().closerThan(Z10RaidPlekken.start(), 48);
    }

    private static List<UUID> metParty(ServerLevel sl, List<ServerPlayer> op) {
        LinkedHashSet<UUID> wie = new LinkedHashSet<>();
        for (ServerPlayer p : op) {
            wie.add(p.getUUID());
        }
        for (ServerPlayer p : op) {
            for (ServerPlayer l : Partijen.leden(p)) {
                if (l.level() == sl && bijKade(l) && open(l) && !inGroep(l)) {
                    wie.add(l.getUUID());
                }
            }
        }
        return new ArrayList<>(wie).subList(0, Math.min(Z10Schaal.MAX, wie.size()));
    }

    private static void roep(ServerLevel sl, long nu) {
        List<UUID> eerste = RIJ.get(0);
        List<UUID> hier = new ArrayList<>();
        for (UUID id : eerste) {
            if (sl.getEntity(id) instanceof ServerPlayer p && bijKade(p)) {
                hier.add(id);
            }
        }
        if (geroepenOp < 0) {
            geroepenOp = nu;
            for (UUID id : eerste) {
                if (sl.getServer().getPlayerList().getPlayer(id) instanceof ServerPlayer p) {
                    p.sendSystemMessage(Component.translatable("vadsrijk.zone10raid.rij.beurt").withStyle(ChatFormatting.GOLD));
                }
            }
        }
        if (nu - geroepenOp >= 200 && !hier.isEmpty() && Z10RaidBouw.klaar(sl)) {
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
            if (g.leden.size() < Z10Schaal.MAX && sl.getEntity(id) instanceof ServerPlayer p) {
                g.leden.add(id);
                g.namen.put(id, p.getGameProfile().name());
            }
        }
        begin(sl, g, g.leden.size());
        for (ServerPlayer p : leden(sl)) {
            CompoundTag x = Spelers.data(p).extra(Z10Ids.RAID_DATA);
            x.putInt("fase", Math.max(1, x.getIntOr("fase", 0)));
            naar(p, Vec3.atBottomCenterOf(Z10RaidPlekken.landing(1)), -90);
            Kussens.neem(p);
            Kussens.geef(p);
            RijkScenes.titel(p, Component.translatable("vadsrijk.zone10raid.deel.1").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD),
                    Component.translatable("vadsrijk.zone10raid.deel.1.onder"), 70, 0x9AA0AC);
            p.sendSystemMessage(Component.translatable(g.n == 1 ? "vadsrijk.zone10raid.start.solo" : "vadsrijk.zone10raid.start.groep", g.n)
                    .withStyle(ChatFormatting.GOLD));
            p.sendSystemMessage(Component.translatable("vadsrijk.zone10raid.kussen.uitleg").withStyle(ChatFormatting.LIGHT_PURPLE));
            p.sendSystemMessage(Component.translatable("vadsrijk.zone10raid.verlaat.knop").withStyle(s -> s.withColor(ChatFormatting.GRAY).withUnderlined(true)
                    .withClickEvent(new ClickEvent.RunCommand("/guhs vadsrijk zone10raid verlaat"))));
        }
        return g;
    }

    private static void begin(ServerLevel sl, Groep g, int n) {
        g.n = Z10Schaal.n(n);
        g.start = sl.getGameTime();
        groep = g;
        resetAlles(sl);
        naarHalte(sl, g, 1);
    }

    static void resetAlles(ServerLevel sl) {
        GRACHT.stop(sl);
        BUIZENPOST.stop(sl);
        for (int h = 2; h <= Z10RaidPlekken.HALTES; h++) {
            Arenas.reset(sl.getServer(), arenaId(h));
        }
        Kussens.wis(sl);
        knechtenWeg(sl);
        Z10RaidBouw.reset(sl);
    }

    /** The group's stop is now h: it is set up. */
    static void naarHalte(ServerLevel sl, Groep g, int h) {
        g.halte = h;
        g.gevechtStart = -1;
        g.leegInArena = 0;
        if (g.klaar()) {
            return;
        }
        RaidStuk d = deel(h);
        if (d != null) {
            d.begin(sl, g);
        }
        if (h >= 2) {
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
        RaidStuk d = deel(h);
        if (d != null && h != 3) {
            d.stop(sl);
        }
        knechtenWeg(sl);
        if (h >= Z10RaidPlekken.HALTES) {
            klaar(sl, g);
            return;
        }
        Z10RaidBouw.poort(sl, h, false);
        naarHalte(sl, g, h + 1);
        for (ServerPlayer p : leden(sl)) {
            CompoundTag x = Spelers.data(p).extra(Z10Ids.RAID_DATA);
            x.putInt("fase", Math.max(h + 1, x.getIntOr("fase", 0)));
            RijkScenes.titel(p, Component.translatable("vadsrijk.zone10raid.deel." + (h + 1)).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD),
                    Component.translatable("vadsrijk.zone10raid.deel." + (h + 1) + ".onder"), 70, 0x9AA0AC);
            p.sendSystemMessage(Component.translatable("vadsrijk.zone10raid.halte." + (h + 1)).withStyle(ChatFormatting.GOLD));
            Kussens.geef(p);
        }
    }

    static void baasVerslagen(ServerLevel sl, Z10RaidBaas b) {
        halteKlaar(sl, b.halte());
    }

    static void klaar(ServerLevel sl, Groep g) {
        g.halte = Z10RaidPlekken.HALTES + 1;
        g.klaarOp = sl.getGameTime();
        g.gevechtStart = -1;
        Z10RaidData d = Z10RaidData.get(sl.getServer());
        d.zet(() -> d.clears++);
        BUIZENPOST.stop(sl);
        BlockPos m = Z10RaidPlekken.midden(Z10RaidPlekken.HALTES);
        Vfx.zuil(sl, Vec3.atBottomCenterOf(m), 14, 0xFFD8EC, 400);
        int i = 0;
        for (ServerPlayer p : leden(sl)) {
            if (!inPers(p)) {
                continue;
            }
            beloon(sl, p, g, m, i++);
        }
        clearsBeloond++;
    }

    /** One member's clear: the chest, the ring, the titles, the hooks, the scenes (first time). */
    static void beloon(ServerLevel sl, ServerPlayer p, Groep g, BlockPos m, int i) {
        boolean eerste = !Spelers.data(p).extra(Z10Ids.RAID_DATA).getBooleanOr("clear", false);
        LootTabel.Resultaat r = Z10RaidLoot.clearKist(p, g, p.getRandom());
        double a = i * Math.PI * 2 / Math.max(1, g.leden.size());
        BaasStats.metBaas("zone10raid_drukduim", () -> BaasKist.plaats(sl, p, m.offset((int) Math.round(Math.cos(a) * 6), 0, (int) Math.round(Math.sin(a) * 6)), r));
        Z10RaidLoot.titels(p, g);
        Z10RaidHaken.klaar(p);
        Kussens.neem(p);
        p.sendSystemMessage(Component.translatable("vadsrijk.zone10raid.klaar.chat", tijd(sl.getGameTime() - g.start), g.wipes).withStyle(ChatFormatting.GOLD));
        if (eerste) {
            p.sendSystemMessage(Component.translatable("vadsrijk.zone10raid.vahoegje").withStyle(ChatFormatting.LIGHT_PURPLE));
            Z10RaidNa.begin(p);
        }
    }

    /** The press came down on everybody (Kwark's Duim, the ceiling of De Grote Pers): the stop starts again. */
    static void plat(ServerLevel sl, int halte) {
        if (groep != null && groep.halte == halte && !groep.klaar()) {
            wipe(sl, groep);
        }
    }

    static void wipe(ServerLevel sl, Groep g) {
        g.wipes++;
        int h = g.halte;
        Kussens.wis(sl);
        knechtenWeg(sl);
        naarHalte(sl, g, h);
        for (ServerPlayer p : leden(sl)) {
            RijkScenes.titel(p, Component.translatable("vadsrijk.zone10raid.wipe").withStyle(ChatFormatting.RED, ChatFormatting.BOLD),
                    Component.translatable(g.wipes % 2 == 0 ? "vadsrijk.zone10raid.wipe.verslag" : "vadsrijk.zone10raid.wipe.onder", g.n), 60, 0xFF6A6A);
            if (Z10RaidPlekken.inArena(h, p.getX(), p.getY(), p.getZ()) || p.getVehicle() instanceof Buiskoker) {
                naar(p, Vec3.atBottomCenterOf(Z10RaidPlekken.landing(h)), -90);
            }
            Kussens.geef(p);
        }
    }

    public static void stop(ServerLevel sl) {
        for (ServerPlayer p : leden(sl)) {
            Kussens.neem(p);
            Z10RaidPayloads.stuur(p, new CompoundTag());
        }
        groep = null;
        java.util.Arrays.fill(DEV_SPAWN, false);
        GRACHT.stop(sl);
        BUIZENPOST.stop(sl);
        for (int h = 2; h <= Z10RaidPlekken.HALTES; h++) {
            Arenas.reset(sl.getServer(), arenaId(h));
        }
        Kussens.wis(sl);
        knechtenWeg(sl);
    }

    private static void groepTick(ServerLevel sl, long nu) {
        Groep g = groep;
        List<ServerPlayer> leden = leden(sl);
        boolean iemand = leden.stream().anyMatch(Z10Raid::inPers);
        g.leegSinds = iemand ? -1 : (g.leegSinds < 0 ? nu : g.leegSinds);
        if ((g.leegSinds >= 0 && nu - g.leegSinds >= LEEG_TICKS) || (g.klaar() && nu - g.klaarOp >= KLAAR_TICKS)) {
            for (ServerPlayer p : leden) {
                if (inPers(p)) {
                    naarBuiten(sl, p);
                }
                p.sendSystemMessage(Component.translatable("vadsrijk.zone10raid.vrij").withStyle(ChatFormatting.GRAY));
            }
            stop(sl);
            return;
        }
        if (!g.klaar()) {
            wipeTick(sl, g, leden, nu);
        }
        if (groep == null) {
            return;
        }
        for (ServerPlayer p : leden) {
            Z10RaidPayloads.stuur(p, hud(sl, g, nu, p));
        }
    }

    /** Has the fight of this stop begun? Nobody standing in it for 3 s = wipe. */
    static void wipeTick(ServerLevel sl, Groep g, List<ServerPlayer> leden, long nu) {
        boolean bezig = false;
        RaidStuk d = deel(g.halte);
        if (d != null) {
            bezig = d.begonnen();
        }
        if (g.halte >= 2) {
            VadsrijkBaas b = Arenas.baas(sl, arenaId(g.halte));
            bezig |= b != null && !b.geplofd() && (b.vads() < b.maxVads() - 0.5 || !b.bijdragen().spelers().isEmpty()
                    || b instanceof Z10RaidBaas zb && !zb.strijders().isEmpty());
        }
        if (bezig && g.gevechtStart < 0) {
            g.gevechtStart = nu;
        }
        boolean levend = leden.stream().anyMatch(p -> p.isAlive() && !Flauwvallen.beschermd(p)
                && (Z10RaidPlekken.inArena(g.halte, p.getX(), p.getY(), p.getZ()) || p.getVehicle() instanceof Buiskoker));
        g.leegInArena = bezig && !levend ? g.leegInArena + 10 : 0;
        if (g.leegInArena >= 60) {
            wipe(sl, g);
        }
    }

    static CompoundTag hud(ServerLevel sl, Groep g, long nu, @Nullable ServerPlayer wie) {
        CompoundTag t = new CompoundTag();
        t.putInt("halte", g.halte);
        t.putInt("deel", g.klaar() ? 5 : g.halte);
        t.putInt("n", g.n);
        t.putInt("wipes", g.wipes);
        t.putInt("totaal", (int) ((nu - g.start) / 20));
        t.putInt("gevecht", g.gevechtStart < 0 ? -1 : (int) ((nu - g.gevechtStart) / 20));
        if (wie != null) {
            t.putBoolean("kussen", Kussens.heeft(wie));
        }
        if (!g.klaar()) {
            List<Object[]> balken = new ArrayList<>();
            RaidStuk d = deel(g.halte);
            if (d != null) {
                balken.addAll(d.hud());
            }
            if (g.halte >= 2 && Arenas.baas(sl, arenaId(g.halte)) instanceof Z10RaidBaas b) {
                t.putInt("enrage", b.enrageSeconden());
                balken.addAll(b.hudExtra());
                if (b instanceof Knarsbeen k && wie != null) {
                    t.putInt("kandij", k.draagt.getOrDefault(wie.getUUID(), 0));
                }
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
                l.putBoolean("binnen", inPers(p));
            } else {
                l.putBoolean("weg", true);
            }
            leden.add(l);
        }
        t.put("leden", leden);
        return t;
    }

    /** On the quay: is the Pers free, where are we in the queue? */
    private static void rijMelding(ServerLevel sl) {
        for (ServerPlayer p : sl.players()) {
            if (inGroep(p) || !p.blockPosition().closerThan(Z10RaidPlekken.start(), 14) || !open(p) || OP_KUSSEN.containsKey(p.getUUID())) {
                continue;
            }
            int plek = -1;
            for (int i = 0; i < RIJ.size(); i++) {
                if (RIJ.get(i).contains(p.getUUID())) {
                    plek = i + 1;
                }
            }
            int deel = groep == null ? 0 : Math.min(Z10RaidPlekken.HALTES, groep.halte);
            if (plek > 0) {
                Z10RaidBaas.meld(p, "vadsrijk.zone10raid.wacht.plek", ChatFormatting.GOLD, plek, deel);
            } else if (groep != null) {
                Z10RaidBaas.meld(p, "vadsrijk.zone10raid.wacht.bezet", ChatFormatting.GOLD, groep.n, deel, RIJ.size());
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

    /** A chat line of somebody for every member in the Pers. */
    static void zeg(ServerLevel sl, String wie, String key, Object... args) {
        Component c = Component.translatable("vadsrijk.zone10raid.wie." + wie).withStyle(ChatFormatting.GOLD).append(Component.literal(": ").withStyle(ChatFormatting.GOLD))
                .append(Component.translatable(key, args).withStyle(ChatFormatting.WHITE));
        for (ServerPlayer p : leden(sl)) {
            if (inPers(p)) {
                p.sendSystemMessage(c);
            }
        }
    }

    static void titelAlle(ServerLevel sl, String titel, String onder) {
        for (ServerPlayer p : leden(sl)) {
            RijkScenes.titel(p, Component.translatable(titel).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), Component.translatable(onder), 50, 0xFFD8EC);
        }
    }

    public static String tijd(long ticks) {
        long s = ticks / 20;
        return String.format("%d:%02d", s / 60, s % 60);
    }

    // ---- the things you click ---------------------------------------------------------------------------------------------------

    /** A RaidDing was clicked (held = every 4 ticks). */
    static void gebruik(ServerLevel sl, RaidDing d, ServerPlayer p) {
        if (!inGroep(p) && !(p.isCreative() && !TEST_STRENG) && !DEV_MEE.contains(p.getUUID())) {
            return;
        }
        int h = groep == null ? Z10RaidPlekken.halteOp(d.getX(), d.getY(), d.getZ()) : groep.halte;
        switch (d.soort()) {
            case RaidDing.MAND -> Kussens.pak(sl, p, n(), h);
            case RaidDing.VENTIEL -> GRACHT.draai(sl, d.nr, p);
            case RaidDing.KRAT -> {
                if (Arenas.baas(sl, arenaId(2)) instanceof Knarsbeen k) {
                    k.pakKandij(sl, p);
                } else if (testKnarsbeen != null) {
                    testKnarsbeen.pakKandij(sl, p);
                }
            }
            case RaidDing.KRISTAL -> {
                Knarsbeen k = Arenas.baas(sl, arenaId(2)) instanceof Knarsbeen kb ? kb : testKnarsbeen;
                if (k != null) {
                    k.wissel(sl, d, p);
                }
            }
            case RaidDing.REM -> {
                Kwark k = Arenas.baas(sl, arenaId(3)) instanceof Kwark kw ? kw : testKwark;
                if (k != null) {
                    k.trek(sl, d.nr, p);
                }
            }
            default -> {
            }
        }
    }

    /** Gametests: the boss of a stop without an arena. */
    @Nullable
    static Knarsbeen testKnarsbeen;
    @Nullable
    static Kwark testKwark;
    @Nullable
    static Drukduim testDrukduim;

    /** A cushion was put down: the stop that listens. */
    static void gelegd(Kussen k) {
        if (!(k.level() instanceof ServerLevel sl)) {
            return;
        }
        GRACHT.gelegd(sl, k);
        Drukduim d = Arenas.baas(sl, arenaId(4)) instanceof Drukduim dd ? dd : testDrukduim;
        if (d != null) {
            d.gelegd(sl, k);
        }
    }

    static void knechtErbij(Persknecht k) {
        KNECHTEN.add(k.getUUID());
    }

    static void knechtenWeg(ServerLevel sl) {
        for (UUID u : List.copyOf(KNECHTEN)) {
            if (sl.getEntity(u) instanceof Persknecht k) {
                k.discard();
            }
        }
        KNECHTEN.clear();
    }

    // ---- kern hooks -------------------------------------------------------------------------------------------------------------

    @Nullable
    static BlockPos checkpoint(ServerPlayer p) {
        if (!inGroep(p) || !inPers(p)) {
            return null;
        }
        return Z10RaidPlekken.landing(Math.max(1, Math.min(Z10RaidPlekken.HALTES, groep.halte)));
    }

    static void flauw(ServerPlayer p) {
        if (inGroep(p) && inPers(p)) {
            groep.flauw.add(p.getUUID());
            if (p.isPassenger()) {
                p.stopRiding();
            }
            if (p.level() instanceof ServerLevel sl) {
                Vfx.deeltjes(sl, Deeltje.PLUIS, p.position().add(0, 1, 0), 10, 0xFFE8F4, 0.5, 0.03);
                sl.sendParticles(ParticleTypes.POOF, p.getX(), p.getY() + 1, p.getZ(), 6, 0.3, 0.4, 0.3, 0.02);
                sl.playSound(null, p.blockPosition(), SoundEvents.WOOL_FALL, SoundSource.PLAYERS, 1f, 0.8f);
            }
        }
    }

    static boolean zacht(ServerPlayer p) {
        return inPers(p) && (inGroep(p) || groep == null);
    }

    /** Logging out: out of the capsule; the place in the group stays. */
    static void uit(ServerPlayer p) {
        if (p.getVehicle() instanceof Buiskoker) {
            p.stopRiding();
        }
        OP_KUSSEN.remove(p.getUUID());
    }

    /** Logging in: the scenes that were still to come. */
    static void in(ServerPlayer p) {
        Z10RaidNa.hervat(p);
    }

    public static void wisAlles() {
        groep = null;
        RIJ.clear();
        OP_KUSSEN.clear();
        DICHT_BERICHT.clear();
        KNECHTEN.clear();
        geroepenOp = -1;
        DEV_MEE.clear();
        java.util.Arrays.fill(DEV_SPAWN, false);
        Kussens.vergeet();
        Z10RaidNa.vergeet();
        testKnarsbeen = null;
        testKwark = null;
        testDrukduim = null;
    }

    public static Groep testGroep(int n) {
        Groep g = new Groep();
        for (int i = 0; i < n; i++) {
            UUID id = new UUID(0x10, i);
            g.leden.add(id);
            g.namen.put(id, "test" + i);
            g.nep.add(id);
        }
        g.n = Z10Schaal.n(n);
        groep = g;
        return g;
    }

    public static Groep devStart(ServerLevel sl, ServerPlayer p, int n) {
        Groep g = start(sl, List.of(p.getUUID()));
        for (int i = 1; i < Z10Schaal.n(n); i++) {
            UUID id = new UUID(0x1000, i);
            g.leden.add(id);
            g.nep.add(id);
            g.namen.put(id, "Nepguh " + i);
        }
        g.n = Z10Schaal.n(n);
        naarHalte(sl, g, 1);
        return g;
    }
}
