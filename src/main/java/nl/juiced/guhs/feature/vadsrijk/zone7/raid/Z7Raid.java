package nl.juiced.guhs.feature.vadsrijk.zone7.raid;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import javax.annotation.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.kern.Flauwvallen;
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;
import nl.juiced.guhs.feature.vadsrijk.kern.Vadsrijk;
import nl.juiced.guhs.feature.vadsrijk.kern.baas.Arenas;
import nl.juiced.guhs.feature.vadsrijk.kern.baas.BaasKist;
import nl.juiced.guhs.feature.vadsrijk.kern.baas.VadsrijkBaas;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.LootTabel;
import nl.juiced.guhs.feature.vadsrijk.kern.party.Partijen;
import nl.juiced.guhs.feature.vadsrijk.kern.scene.RijkScenes;
import nl.juiced.guhs.feature.vadsrijk.vfx.Deeltje;
import nl.juiced.guhs.feature.vadsrijk.vfx.Vfx;

/**
 * Z7-RAID: "De Wijstoren, raid van de stilte" (lv 70, 1-10 players, 3 floors + De Stille Wachtzaal). The same rules as zone 6's
 * raid (Z6Raid): ONE group at a time, the others queue in the Wachtzaal; a boss spawns only when the group is on its floor; the
 * landing is the checkpoint; nobody alive in a started fight for 3 s = wipe (floor resets, no limit); every clear a chest.
 * <ul>
 *   <li><b>The door</b> (the tower's south door, spot {@code wijstoren}): sealed (pushes you back) until the quest action
 *       {@code z7_raid:open} gave you the raid ({@link #open}); OP / creative / spectator walk through.</li>
 *   <li><b>Solo</b> is allowed (the user: "solo te doen, trager"): the start circle starts with 1 player too.</li>
 *   <li><b>The silence</b>: members on a raid floor get {@code stil} in their HUD state (the client mutes the world); a muted
 *       player ({@link #demp}) hears nothing at all and hits for 25 %.</li>
 *   <li><b>Clear</b>: chests, the Keizersring van de Wijsvinger (first clear), titles, {@code z7:raid_klaar}, the Tandwielspin
 *       roll (Z7RaidHaken) and the horns play Muzikant Mo's song ({@link Z7RaidMo}). The light column in the middle of the
 *       Wijsplatform takes you outside.</li>
 * </ul>
 */
public final class Z7Raid {
    public static final String[] BAZEN = {"", "posterwand", "omroep", "wijsneus"};
    public static final int START_TICKS = 60, LEEG_TICKS = 20 * 120, KLAAR_TICKS = 20 * 180, ROEP_TICKS = 20 * 60;
    public static final String OPEN_VLAG = "z7raid:open";
    public static final double GEDEMPT_SCHADE = 0.25;

    public static final class Groep {
        public final List<UUID> leden = new ArrayList<>();
        public final Map<UUID, String> namen = new HashMap<>();
        public int n;
        public int verdieping = 1;
        public int wipes;
        public long start, gevechtStart = -1, klaarOp = -1, leegSinds = -1;
        public int leegInArena;
        public final Set<UUID> flauw = new HashSet<>();
        public final Set<UUID> nep = new HashSet<>();

        public boolean klaar() {
            return verdieping > Z7RaidPlekken.VERDIEPINGEN;
        }
    }

    @Nullable
    static Groep groep;
    static final List<List<UUID>> RIJ = new ArrayList<>();
    private static final Map<UUID, Long> OP_CIRKEL = new HashMap<>();
    private static long geroepenOp = -1;
    /** Muted players: until which game time. */
    static final Map<UUID, Long> GEDEMPT = new ConcurrentHashMap<>();
    private static final Set<UUID> NET_BUITEN = ConcurrentHashMap.newKeySet();
    /**
     * (1.12.1, Luc) After the clear the middle of the top floor is the way out, but whoever stood there when Wijsneus fell was thrown
     * out at once, before the chests had even landed. Now the middle only takes you out once you stepped away from it after the chests
     * came down ({@link #KIST_WACHT}); and every way out hands over the chests you left behind ({@link #leverKisten}).
     */
    private static final Set<UUID> MIDDEN_UIT = ConcurrentHashMap.newKeySet();
    public static final int KIST_WACHT = 20 * 6;
    private static final Map<UUID, Long> ZEGEL_BERICHT = new HashMap<>();
    public static final Set<UUID> DEV_MEE = new HashSet<>();
    static final boolean[] DEV_SPAWN = new boolean[Z7RaidPlekken.VERDIEPINGEN + 1];
    /** Gametests: no OP/creative bypass at the door. */
    public static boolean TEST_STRENG;
    public static int clearsBeloond;

    private Z7Raid() {
    }

    // ---- queries ------------------------------------------------------------------------------------------------------------

    @Nullable
    public static Groep groep() {
        return groep;
    }

    public static int n() {
        return groep == null ? 1 : groep.n;
    }

    public static boolean inGroep(ServerPlayer p) {
        return groep != null && groep.leden.contains(p.getUUID());
    }

    public static boolean inToren(ServerPlayer p) {
        return Vadsrijk.in(p) && Z7RaidPlekken.inToren(p.getX(), p.getY(), p.getZ());
    }

    public static boolean doetMee(ServerPlayer p, int k) {
        if (!Z7RaidPlekken.inArena(k, p.getX(), p.getY(), p.getZ())) {
            return false;
        }
        return inGroep(p) || (p.isCreative() && (groep == null || DEV_MEE.contains(p.getUUID())));
    }

    public static boolean magSpawnen(int k) {
        return (groep != null && groep.verdieping == k) || DEV_SPAWN[k];
    }

    public static String arenaId(int k) {
        return "z7raid:" + BAZEN[k];
    }

    /** May this player enter (the quest opened it, or a tester)? */
    public static boolean open(ServerPlayer p) {
        if (Spelers.data(p).gezien.contains(OPEN_VLAG)) {
            return true;
        }
        return !TEST_STRENG && (p.isCreative() || p.isSpectator() || p.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER));
    }

    /** The quest action {@code z7_raid:open} / {@code z7_raid:dicht}. */
    static void actie(ServerPlayer p, String arg) {
        if ("dicht".equals(arg)) {
            Spelers.data(p).gezien.remove(OPEN_VLAG);
            return;
        }
        if (Spelers.data(p).gezien.add(OPEN_VLAG)) {
            p.sendSystemMessage(Component.translatable("vadsrijk.z7raid.open").withStyle(ChatFormatting.LIGHT_PURPLE));
        }
    }

    // ---- the silence: muted players -----------------------------------------------------------------------------------------

    /** Mutes this player for at least {@code ticks} (hears nothing, hits for 25 %, slowed). */
    public static void demp(ServerPlayer p, int ticks) {
        long tot = p.level().getGameTime() + ticks;
        GEDEMPT.merge(p.getUUID(), tot, Math::max);
        p.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, Math.min(ticks, 40), 0, false, false, true));
    }

    public static void ontdemp(ServerPlayer p) {
        GEDEMPT.remove(p.getUUID());
        p.removeEffect(MobEffects.SLOWNESS);
    }

    public static boolean gedempt(ServerPlayer p) {
        Long t = GEDEMPT.get(p.getUUID());
        return t != null && t > p.level().getGameTime();
    }

    /** How long still muted (ticks; 0 = not). */
    public static int gedemptNog(ServerPlayer p) {
        Long t = GEDEMPT.get(p.getUUID());
        return t == null ? 0 : (int) Math.max(0, t - p.level().getGameTime());
    }

    // ---- the tick ------------------------------------------------------------------------------------------------------------

    static void tick(MinecraftServer server) {
        ServerLevel sl = Vadsrijk.level(server);
        if (sl == null) {
            return;
        }
        Z7RaidMo.tick(sl);
        if (sl.getGameTime() % 10 != 0) {
            return;
        }
        Z7RaidBouw.tick(sl);
        long nu = sl.getGameTime();
        Z7RaidHeraut.tick(sl, nu);
        for (ServerPlayer p : new ArrayList<>(sl.players())) {
            deur(sl, p);
        }
        GEDEMPT.values().removeIf(t -> t < nu - 40);
        cirkel(sl, nu);
        if (groep != null) {
            groepTick(sl, nu);
        } else if (!RIJ.isEmpty()) {
            roep(sl, nu);
        }
        if (nu % 40 == 0) {
            wachtzaalMelding(sl);
        }
    }

    /** One player at the doors: 1 = in, -1 = out, 2 = sealed (pushed back), 0 = nothing. */
    static int deur(ServerLevel sl, ServerPlayer p) {
        if (p.isSpectator() || RijkScenes.bezig(p)) {
            return 0;
        }
        boolean bijPoort = Z7RaidPlekken.bijPoort(p.getX(), p.getY(), p.getZ());
        if (!bijPoort) {
            NET_BUITEN.remove(p.getUUID());
        }
        if (bijPoort && !NET_BUITEN.contains(p.getUUID())) {
            if (!open(p)) {
                naar(sl, p, Vec3.atBottomCenterOf(Z7RaidPlekken.buiten()), 180);
                NET_BUITEN.add(p.getUUID());
                long nu = sl.getGameTime();
                if (nu - ZEGEL_BERICHT.getOrDefault(p.getUUID(), -1000L) > 100) {
                    ZEGEL_BERICHT.put(p.getUUID(), nu);
                    p.sendSystemMessage(Component.translatable("vadsrijk.z7raid.verzegeld").withStyle(ChatFormatting.GRAY));
                }
                sl.sendParticles(ParticleTypes.ASH, p.getX(), p.getY() + 1, p.getZ(), 20, 0.5, 0.8, 0.5, 0.01);
                return 2;
            }
            if (Z7RaidPlekken.testPoort == null && Z7RaidData.get(sl.getServer()).bouwVersie < Z7RaidBouw.VERSIE) {
                Z7RaidBouw.plaats(sl);
            }
            naar(sl, p, Vec3.atBottomCenterOf(Z7RaidPlekken.midden(0).offset(8, 0, 0)), -90);
            leverKisten(sl, p);   // (chests left behind in an earlier run: before 1.12.1 the middle threw you out before you could open them)
            p.sendSystemMessage(Component.translatable("vadsrijk.z7raid.wachtzaal.welkom").withStyle(ChatFormatting.LIGHT_PURPLE));
            return 1;
        }
        boolean inMidden = groep != null && groep.klaar() && p.blockPosition().closerThan(Z7RaidPlekken.midden(Z7RaidPlekken.VERDIEPINGEN), 1.5);
        if (groep != null && groep.klaar() && !inMidden && sl.getGameTime() - groep.klaarOp >= KIST_WACHT
                && Z7RaidPlekken.inToren(p.getX(), p.getY(), p.getZ())) {
            MIDDEN_UIT.add(p.getUUID());
        }
        if (p.blockPosition().closerThan(Z7RaidPlekken.uitgang(), 1.6) || (inMidden && MIDDEN_UIT.contains(p.getUUID()))) {
            naar(sl, p, Vec3.atBottomCenterOf(Z7RaidPlekken.buiten()), 180);
            leverKisten(sl, p);
            NET_BUITEN.add(p.getUUID());
            return -1;
        }
        return 0;
    }

    /**
     * Hands this player's boss/clear chests that still stand in the tower to them (as if opened). How many. Called after the
     * teleport, so what does not fit in the bags lands at their new feet. It looks at the chest blocks, not at memory: a chest is
     * found after a restart too, and opening it removes the block, so it is handed over once. Only the player's own chests.
     */
    static int leverKisten(ServerLevel sl, ServerPlayer p) {
        BlockPos a = Z7RaidPlekken.anker();
        int n = 0;
        for (BlockPos k : BaasKist.vanSpeler(sl, p.getUUID(), a.offset(-26, -15, -26), a.offset(35, 45, 26))) {
            n += BaasKist.lever(sl, k, p) ? 1 : 0;
        }
        return n;
    }

    public static void naar(ServerPlayer p, Vec3 v, float yaw) {
        naar(Vadsrijk.level(p.level().getServer()), p, v, yaw);
    }

    static void naar(@Nullable ServerLevel sl, ServerPlayer p, Vec3 v, float yaw) {
        if (sl == null) {
            return;
        }
        sl.getChunk(BlockPos.containing(v));
        p.teleport(new TeleportTransition(sl, v, Vec3.ZERO, yaw, 0f, Set.<Relative>of(), TeleportTransition.DO_NOTHING));
        p.resetFallDistance();
        sl.playSound(null, BlockPos.containing(v), SoundEvents.COPPER_BULB_TURN_ON, SoundSource.PLAYERS, 1f, 0.8f);
    }

    static void cirkel(ServerLevel sl, long nu) {
        Vec3 c = Z7RaidPlekken.start();
        List<ServerPlayer> op = new ArrayList<>();
        for (ServerPlayer p : sl.players()) {
            if (!p.isSpectator() && p.isAlive() && Math.abs(p.getY() - c.y) < 2 && p.position().multiply(1, 0, 1).distanceTo(c.multiply(1, 0, 1)) <= Z7RaidPlekken.START_R
                    && !inGroep(p)) {
                op.add(p);
            }
        }
        OP_CIRKEL.keySet().retainAll(op.stream().map(ServerPlayer::getUUID).toList());
        for (ServerPlayer p : op) {
            OP_CIRKEL.putIfAbsent(p.getUUID(), nu);
        }
        if (op.isEmpty() || op.stream().anyMatch(p -> nu - OP_CIRKEL.get(p.getUUID()) < START_TICKS)) {
            if (!op.isEmpty() && nu % 20 == 0) {
                for (ServerPlayer p : op) {
                    Z7RaidBaas.meld(p, "vadsrijk.z7raid.start.tel", ChatFormatting.GOLD, op.size());
                }
            }
            return;
        }
        List<UUID> wie = metParty(sl, op);
        OP_CIRKEL.clear();
        if (groep == null && RIJ.isEmpty()) {
            start(sl, wie);
        } else if (RIJ.stream().noneMatch(r -> r.contains(wie.get(0)))) {
            RIJ.add(wie);
            for (UUID id : wie) {
                if (sl.getEntity(id) instanceof ServerPlayer p) {
                    p.sendSystemMessage(Component.translatable("vadsrijk.z7raid.rij.erin", RIJ.size()).withStyle(ChatFormatting.LIGHT_PURPLE));
                }
            }
        }
    }

    /** The party leader queues the party from the Party tab (null = queued, else a lang key why not). */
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
                return "vadsrijk.z7raid.party.niet_open";
            }
            if (wie.size() < Z7Schaal.MAX) {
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
            p.sendSystemMessage(Component.translatable("vadsrijk.z7raid.rij.erin", RIJ.size()).withStyle(ChatFormatting.LIGHT_PURPLE));
        }
        return null;
    }

    private static List<UUID> metParty(ServerLevel sl, List<ServerPlayer> op) {
        LinkedHashSet<UUID> wie = new LinkedHashSet<>();
        for (ServerPlayer p : op) {
            wie.add(p.getUUID());
        }
        for (ServerPlayer p : op) {
            for (ServerPlayer l : Partijen.leden(p)) {
                if (l.level() == sl && Z7RaidPlekken.verdieping(l.getX(), l.getY(), l.getZ()) == 0) {
                    wie.add(l.getUUID());
                }
            }
        }
        return new ArrayList<>(wie).subList(0, Math.min(Z7Schaal.MAX, wie.size()));
    }

    private static void roep(ServerLevel sl, long nu) {
        List<UUID> eerste = RIJ.get(0);
        List<UUID> hier = new ArrayList<>();
        for (UUID id : eerste) {
            if (sl.getEntity(id) instanceof ServerPlayer p && Z7RaidPlekken.verdieping(p.getX(), p.getY(), p.getZ()) == 0) {
                hier.add(id);
            }
        }
        if (geroepenOp < 0) {
            geroepenOp = nu;
            for (UUID id : eerste) {
                if (sl.getEntity(id) instanceof ServerPlayer p) {
                    p.sendSystemMessage(Component.translatable("vadsrijk.z7raid.rij.beurt").withStyle(ChatFormatting.GOLD));
                }
            }
        }
        if (nu - geroepenOp >= 200 && !hier.isEmpty()) {
            RIJ.remove(0);
            geroepenOp = -1;
            start(sl, hier);
        } else if (nu - geroepenOp >= ROEP_TICKS) {
            RIJ.remove(0);
            geroepenOp = -1;
        }
    }

    // ---- start / floors / wipe / clear ---------------------------------------------------------------------------------------

    public static Groep start(ServerLevel sl, List<UUID> wie) {
        Groep g = new Groep();
        for (UUID id : wie) {
            if (g.leden.size() < Z7Schaal.MAX && sl.getEntity(id) instanceof ServerPlayer p) {
                g.leden.add(id);
                g.namen.put(id, p.getGameProfile().name());
            }
        }
        g.n = Z7Schaal.n(g.leden.size());
        g.start = sl.getGameTime();
        groep = g;
        resetVerdiepingen(sl);
        for (UUID id : g.leden) {
            if (sl.getEntity(id) instanceof ServerPlayer p) {
                naar(sl, p, Vec3.atBottomCenterOf(Z7RaidPlekken.landing(1)), -90);
                RijkScenes.titel(p, Component.translatable("vadsrijk.z7raid.titel").withStyle(ChatFormatting.GRAY, ChatFormatting.BOLD),
                        Component.translatable(g.n == 1 ? "vadsrijk.z7raid.start.solo" : "vadsrijk.z7raid.start.onder", g.n), 70, 0xB0B0C8);
            }
        }
        return g;
    }

    static void resetVerdiepingen(ServerLevel sl) {
        for (int k = 1; k <= Z7RaidPlekken.VERDIEPINGEN; k++) {
            Arenas.reset(sl.getServer(), arenaId(k));
        }
        Z7RaidBouw.reset(sl);
        Z7RaidMo.stop();
    }

    static void baasVerslagen(ServerLevel sl, Z7RaidBaas b) {
        int k = b.verdieping();
        DEV_SPAWN[k] = false;
        Groep g = groep;
        if (g == null || g.verdieping != k) {
            return;
        }
        g.gevechtStart = -1;
        for (ServerPlayer p : leden(sl)) {
            ontdemp(p);
        }
        if (k < Z7RaidPlekken.VERDIEPINGEN) {
            Z7RaidBouw.poort(sl, k, false);
            g.verdieping = k + 1;
            for (ServerPlayer p : leden(sl)) {
                RijkScenes.titel(p, Component.translatable("vadsrijk.z7raid.verdieping.op").withStyle(ChatFormatting.GOLD),
                        Component.translatable("vadsrijk.z7raid.verdieping." + (k + 1)), 60, 0xFFD86A);
            }
            Arenas.reset(sl.getServer(), arenaId(k + 1));
        } else {
            klaar(sl, g);
        }
    }

    static void klaar(ServerLevel sl, Groep g) {
        g.verdieping = Z7RaidPlekken.VERDIEPINGEN + 1;
        g.klaarOp = sl.getGameTime();
        MIDDEN_UIT.clear();
        Z7RaidData d = Z7RaidData.get(sl.getServer());
        d.zet(() -> d.clears++);
        BlockPos m = Z7RaidPlekken.midden(Z7RaidPlekken.VERDIEPINGEN);
        Vfx.zuil(sl, Vec3.atBottomCenterOf(m), 14, 0xFFB0E0, 200);
        Z7RaidBouw.lampen(sl, Z7RaidPlekken.VERDIEPINGEN, true);
        Z7RaidBouw.herstelDood(sl);
        Z7RaidMo.speel(sl);
        int i = 0;
        for (ServerPlayer p : leden(sl)) {
            if (!inToren(p)) {
                continue;
            }
            ontdemp(p);
            LootTabel.Resultaat r = Z7RaidLoot.clearKist(p, g, p.getRandom());
            double a = i++ * Math.PI * 2 / Math.max(1, g.leden.size());
            nl.juiced.guhs.feature.vadsrijk.kern.baas.BaasStats.metBaas("z7raid_wijsneus",
                    () -> BaasKist.plaats(sl, p, m.offset((int) Math.round(Math.cos(a) * 5), 0, (int) Math.round(Math.sin(a) * 5)), r));
            Z7RaidLoot.titels(p, g);
            Z7RaidHaken.klaar(p);
            p.sendSystemMessage(Component.translatable("vadsrijk.z7raid.klaar.chat", tijd(sl.getGameTime() - g.start), g.wipes).withStyle(ChatFormatting.GOLD));
        }
        clearsBeloond++;
    }

    static void wipe(ServerLevel sl, Groep g) {
        g.wipes++;
        g.gevechtStart = -1;
        g.leegInArena = 0;
        int k = g.verdieping;
        Arenas.reset(sl.getServer(), arenaId(k));
        Z7RaidBouw.herstelDood(sl);
        Z7RaidBouw.lampen(sl, k, false);
        Z7RaidBouw.rustPosters(sl, k);
        for (ServerPlayer p : leden(sl)) {
            ontdemp(p);
            RijkScenes.titel(p, Component.translatable("vadsrijk.z7raid.wipe").withStyle(ChatFormatting.RED, ChatFormatting.BOLD),
                    Component.translatable("vadsrijk.z7raid.wipe.onder", g.wipes), 60, 0xFF6A6A);
            if (Z7RaidPlekken.inArena(k, p.getX(), p.getY(), p.getZ())) {
                naar(p, Vec3.atBottomCenterOf(Z7RaidPlekken.landing(k)), -90);
            }
        }
    }

    public static void stop(ServerLevel sl) {
        for (ServerPlayer p : leden(sl)) {
            ontdemp(p);
            Z7RaidPayloads.stuur(p, new CompoundTag());
        }
        groep = null;
        for (int k = 0; k <= Z7RaidPlekken.VERDIEPINGEN; k++) {
            DEV_SPAWN[k] = false;
        }
        for (int k = 1; k <= Z7RaidPlekken.VERDIEPINGEN; k++) {
            Arenas.reset(sl.getServer(), arenaId(k));
        }
        Z7RaidBouw.herstelDood(sl);
    }

    private static void groepTick(ServerLevel sl, long nu) {
        Groep g = groep;
        List<ServerPlayer> leden = leden(sl);
        boolean iemand = leden.stream().anyMatch(Z7Raid::inToren);
        g.leegSinds = iemand ? -1 : (g.leegSinds < 0 ? nu : g.leegSinds);
        if ((g.leegSinds >= 0 && nu - g.leegSinds >= LEEG_TICKS) || (g.klaar() && nu - g.klaarOp >= KLAAR_TICKS)) {
            for (ServerPlayer p : leden) {
                p.sendSystemMessage(Component.translatable("vadsrijk.z7raid.vrij").withStyle(ChatFormatting.GRAY));
            }
            stop(sl);
            return;
        }
        if (!g.klaar()) {
            VadsrijkBaas b = Arenas.baas(sl, arenaId(g.verdieping));
            boolean bezig = b != null && !b.geplofd() && (b.vads() < b.maxVads() - 0.5 || !b.bijdragen().spelers().isEmpty());
            if (bezig && g.gevechtStart < 0) {
                g.gevechtStart = nu;
            }
            boolean levend = leden.stream().anyMatch(p -> p.isAlive() && !Flauwvallen.beschermd(p) && Z7RaidPlekken.inArena(g.verdieping, p.getX(), p.getY(), p.getZ()));
            g.leegInArena = bezig && !levend ? g.leegInArena + 10 : 0;
            if (g.leegInArena >= 60) {
                wipe(sl, g);
            }
        }
        CompoundTag t = hud(sl, g, nu);
        for (ServerPlayer p : leden) {
            CompoundTag eigen = t.copy();
            int k = Z7RaidPlekken.verdieping(p.getX(), p.getY(), p.getZ());
            eigen.putBoolean("stil", inToren(p) && k >= 1 && !g.klaar());
            eigen.putInt("gedempt", gedemptNog(p));
            Z7RaidPayloads.stuur(p, eigen);
        }
    }

    static CompoundTag hud(ServerLevel sl, Groep g, long nu) {
        CompoundTag t = new CompoundTag();
        t.putInt("verdieping", g.verdieping);
        t.putInt("n", g.n);
        t.putInt("wipes", g.wipes);
        t.putInt("totaal", (int) ((nu - g.start) / 20));
        t.putInt("gevecht", g.gevechtStart < 0 ? -1 : (int) ((nu - g.gevechtStart) / 20));
        if (!g.klaar()) {
            t.putString("baas", "vadsrijk.z7raid." + BAZEN[g.verdieping]);
            if (Arenas.baas(sl, arenaId(g.verdieping)) instanceof Z7RaidBaas b) {
                t.putInt("enrage", b.enrageSeconden());
                t.putInt("fase", b.fase());
                ListTag extra = new ListTag();
                for (Object[] e : b.hudExtra()) {
                    CompoundTag x = new CompoundTag();
                    x.putString("k", (String) e[0]);
                    x.putFloat("f", ((Number) e[1]).floatValue());
                    x.putBoolean("u", (Boolean) e[2]);
                    extra.add(x);
                }
                t.put("extra", extra);
            }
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
                l.putBoolean("binnen", inToren(p));
                l.putBoolean("stil", gedempt(p));
            } else {
                l.putBoolean("weg", true);
            }
            leden.add(l);
        }
        t.put("leden", leden);
        return t;
    }

    private static void wachtzaalMelding(ServerLevel sl) {
        for (ServerPlayer p : sl.players()) {
            if (Z7RaidPlekken.verdieping(p.getX(), p.getY(), p.getZ()) != 0 || inGroep(p)) {
                continue;
            }
            int plek = -1;
            for (int i = 0; i < RIJ.size(); i++) {
                if (RIJ.get(i).contains(p.getUUID())) {
                    plek = i + 1;
                }
            }
            int v = groep == null ? 0 : Math.min(Z7RaidPlekken.VERDIEPINGEN, groep.verdieping);
            if (groep == null) {
                Z7RaidBaas.meld(p, "vadsrijk.z7raid.wachtzaal.vrij", ChatFormatting.LIGHT_PURPLE);
            } else if (plek > 0) {
                Z7RaidBaas.meld(p, "vadsrijk.z7raid.wachtzaal.plek", ChatFormatting.LIGHT_PURPLE, plek, v);
            } else {
                Z7RaidBaas.meld(p, "vadsrijk.z7raid.wachtzaal.bezet", ChatFormatting.GOLD, groep.n, v, RIJ.size());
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

    public static String tijd(long ticks) {
        long s = ticks / 20;
        return String.format("%d:%02d", s / 60, s % 60);
    }

    // ---- kern hooks -------------------------------------------------------------------------------------------------------------

    @Nullable
    static BlockPos checkpoint(ServerPlayer p) {
        if (!inGroep(p) || !inToren(p)) {
            return null;
        }
        return Z7RaidPlekken.landing(Math.max(1, Math.min(Z7RaidPlekken.VERDIEPINGEN, groep.verdieping)));
    }

    static void flauw(ServerPlayer p) {
        if (inGroep(p) && inToren(p)) {
            groep.flauw.add(p.getUUID());
            ontdemp(p);
            Vfx.deeltjes((ServerLevel) p.level(), Deeltje.ROOK, p.position().add(0, 1, 0), 10, 0x9A9AA6, 0.5, 0.03);
        }
    }

    static boolean zacht(ServerPlayer p) {
        return inToren(p) && (inGroep(p) || groep == null);
    }

    public static void wisAlles() {
        groep = null;
        RIJ.clear();
        OP_CIRKEL.clear();
        GEDEMPT.clear();
        NET_BUITEN.clear();
        MIDDEN_UIT.clear();
        geroepenOp = -1;
        DEV_MEE.clear();
        for (int k = 0; k <= Z7RaidPlekken.VERDIEPINGEN; k++) {
            DEV_SPAWN[k] = false;
        }
        Z7RaidMo.stop();
    }

    public static Groep testGroep(int n) {
        Groep g = new Groep();
        for (int i = 0; i < n; i++) {
            UUID id = new UUID(0x27, i);
            g.leden.add(id);
            g.namen.put(id, "test" + i);
            g.nep.add(id);
        }
        g.n = Z7Schaal.n(n);
        groep = g;
        return g;
    }

    public static Groep devStart(ServerLevel sl, ServerPlayer p, int n) {
        Groep g = start(sl, List.of(p.getUUID()));
        for (int i = 1; i < Z7Schaal.n(n); i++) {
            UUID id = new UUID(0x2700, i);
            g.leden.add(id);
            g.nep.add(id);
            g.namen.put(id, "Nepguh " + i);
        }
        g.n = Z7Schaal.n(n);
        return g;
    }
}
