package nl.juiced.guhs.feature.vadsrijk.zone11.raid;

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
import net.minecraft.world.entity.Entity;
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
import nl.juiced.guhs.feature.vadsrijk.zone11.Z11Ids;

/**
 * Zone 11: the raid Het Hof van Nooitgenoeg (lv 99 advice, 1-10 players, 4 parts = 4 stops, see {@link Z11RaidPlekken}; SPELEN11 5, VERHAAL11 4.5
 * + 5.3). The rules of zones 7, 8 and 10: ONE group at a time, the others queue in De Poortkamer; every stop is a checkpoint; nobody standing in a
 * started fight for 3 s = wipe (the stop starts again, no limit); every clear a chest. Progress: {@code Spelers.data(p).extra("zone11raid")}
 * {clear, clears, fase, scenes} (Vitrine, FTB read it; NOT Vahoegje: he grows in hq17/hq18, and this raid is not in {@code Vahoegje.RAIDS}).
 * <ul>
 *   <li><b>The way in</b>: the cushion in De Poortkamer behind De Duimpoort (spot {@code zone11_raid_ingang}): stand on it for 3 s (alone or
 *       together). Open once "De laatste duim" is done ({@code zone11_hq16_duimpoort}, or the quest action {@code zone11_raid:open}); no level,
 *       ever. Back on the cushion while your group is still inside = back in. The party queue {@code /guhs vadsrijk party raid zone11}.</li>
 *   <li><b>The Geefmandje</b> ({@link Gaven}): five cookies, socks and flowers each; the court can only take.</li>
 *   <li><b>The Vingers help</b> ({@link Vinger}): Ringeling, Wijsneus, Brie, Piepvel, Drukduim, one per part.</li>
 *   <li><b>The way out</b>: the light at the troondeur after the clear, the button in chat / {@code /guhs vadsrijk zone11raid verlaat}, or
 *       everybody away for two minutes. Logging out inside: back at Kamp Laatste Tree (Terugkeer).</li>
 *   <li><b>Clear</b>: chests, the title Deurenopener (first clear), {@code zone11:raid_klaar}, flag {@code zone11_raid} (hq17 opens), and after
 *       the first clear the three scenes piepvel_vrij, vijf_vingers, troondeur ({@link Z11RaidNa}).</li>
 * </ul>
 */
public final class Z11Raid {
    /** Boss per stop ("" = not a boss). */
    public static final String[] BAZEN = {"", "", "camembert", "mascarpone", "pecorino"};
    public static final int START_TICKS = 60, LEEG_TICKS = 20 * 120, KLAAR_TICKS = 20 * 240, ROEP_TICKS = 20 * 60;
    public static final String OPEN_VLAG = "zone11raid:open";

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
            return halte > Z11RaidPlekken.HALTES;
        }
    }

    @Nullable
    static Groep groep;
    static final List<List<UUID>> RIJ = new ArrayList<>();
    private static final Map<UUID, Long> OP_KUSSEN = new HashMap<>();
    private static final Map<UUID, Long> DICHT_BERICHT = new HashMap<>();
    private static final Set<UUID> GRIJPERS = new LinkedHashSet<>();
    /** The things and helpers of every stop (loket booths, hooters, flowers, baskets, Vingers), set up when the group gets there. */
    private static final Map<Integer, List<UUID>> DINGEN = new HashMap<>();
    private static long geroepenOp = -1;
    public static final Set<UUID> DEV_MEE = new HashSet<>();
    static final boolean[] DEV_SPAWN = new boolean[Z11RaidPlekken.HALTES + 1];
    /** Gametests: no OP/creative bypass. */
    public static boolean TEST_STRENG;
    public static int clearsBeloond;
    static final Wachtrij WACHTRIJ = new Wachtrij();
    static final Kerker KERKER = new Kerker();

    private Z11Raid() {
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

    public static boolean inHof(ServerPlayer p) {
        return (Vadsrijk.in(p) || Z11RaidPlekken.testAnker != null) && Z11RaidPlekken.inHof(p.getX(), p.getY(), p.getZ());
    }

    /** Does this player count in the fight of this stop? */
    public static boolean doetMee(ServerPlayer p, int halte) {
        if (!Z11RaidPlekken.inArena(halte, p.getX(), p.getY(), p.getZ())) {
            return false;
        }
        return inGroep(p) || (p.isCreative() && (groep == null || DEV_MEE.contains(p.getUUID())));
    }

    public static boolean magSpawnen(int halte) {
        return (groep != null && groep.halte == halte && (halte != 3 || KERKER.cellenOpen())) || DEV_SPAWN[halte];
    }

    public static String arenaId(int halte) {
        return "zone11raid:" + BAZEN[halte];
    }

    @Nullable
    static RaidStuk deel(int halte) {
        return switch (halte) {
            case 1 -> WACHTRIJ;
            case 3 -> KERKER;
            default -> null;
        };
    }

    /** Is the raid open for this player ("De laatste duim" done; no level, ever)? */
    public static boolean open(ServerPlayer p) {
        if (Questlog.klaarLees(p, Z11Ids.HOOFD.get(15)) || Spelers.data(p).gezien.contains(OPEN_VLAG)) {
            return true;
        }
        return !TEST_STRENG && (p.isCreative() || p.isSpectator() || p.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER));
    }

    /** Why it is closed (Fluister: "De Burcht is nog dicht. Eerst de laatste duim."). */
    public static String dichtTekst(ServerPlayer p) {
        return "vadsrijk.zone11raid.toegang.dicht";
    }

    /** The quest action {@code zone11_raid:open} / {@code zone11_raid:dicht}. */
    static void actie(ServerPlayer p, String arg) {
        if ("dicht".equals(arg)) {
            Spelers.data(p).gezien.remove(OPEN_VLAG);
            return;
        }
        if (Spelers.data(p).gezien.add(OPEN_VLAG)) {
            p.sendSystemMessage(Component.translatable("vadsrijk.zone11raid.open").withStyle(ChatFormatting.GOLD));
        }
    }

    // ---- the tick ------------------------------------------------------------------------------------------------------------

    static void tick(MinecraftServer server) {
        ServerLevel sl = Vadsrijk.level(server);
        if (sl == null) {
            return;
        }
        long nu = sl.getGameTime();
        Z11RaidNa.tick(server);
        if (groep != null && !groep.klaar()) {
            RaidStuk d = deel(groep.halte);
            if (d != null) {
                d.tick(sl);
            }
        }
        if (nu % 5 == 0) {
            Z11RaidBouw.tick(sl);
        }
        if (nu % 10 != 0) {
            return;
        }
        Z11RaidHeraut.tick(sl, nu);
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

    /** One player in the pocket: 1 = put outside (no business here), 2 = fell and put back, 3 = walked into the light, 0 = fine. */
    static int bewaak(ServerLevel sl, ServerPlayer p) {
        if (p.isSpectator() || !Z11RaidPlekken.inHof(p.getX(), p.getY(), p.getZ()) || RijkScenes.bezig(p)) {
            return 0;
        }
        boolean lid = inGroep(p);
        if (!lid) {
            if ((p.isCreative() || DEV_MEE.contains(p.getUUID())) && !TEST_STRENG) {
                return 0;
            }
            naarBuiten(sl, p);
            p.sendSystemMessage(Component.translatable("vadsrijk.zone11raid.voorbij").withStyle(ChatFormatting.GRAY));
            return 1;
        }
        double dy = p.getY() - Z11RaidPlekken.anker().getY();
        if (dy < -8 && !WACHTRIJ.hangt(p)) {
            naar(p, Vec3.atBottomCenterOf(Z11RaidPlekken.landing(Math.min(Z11RaidPlekken.HALTES, groep.halte))), -90);
            return 2;
        }
        if (groep.klaar() && p.blockPosition().closerThan(Z11RaidPlekken.lokaal(Z11RaidPlekken.UITGANG), 1.8)) {
            naarBuiten(sl, p);
            return 3;
        }
        return 0;
    }

    public static void naar(ServerPlayer p, Vec3 v, float yaw) {
        if (!(p.level() instanceof ServerLevel hier)) {
            return;
        }
        ServerLevel sl = Z11RaidPlekken.testAnker != null ? hier : Vadsrijk.level(hier.getServer());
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
        Gaven.neem(p);
        WACHTRIJ.hangt.remove(p.getUUID());
        naar(p, Vec3.atBottomCenterOf(Z11RaidPlekken.buiten()), 90);
        Z11RaidPayloads.stuur(p, new CompoundTag());
    }

    /** Steps out of the raid (button): stays a member, the cushion in De Poortkamer takes you back in. */
    static boolean verlaat(ServerPlayer p) {
        if (!inHof(p) || !(p.level() instanceof ServerLevel sl)) {
            return false;
        }
        naarBuiten(sl, p);
        p.sendSystemMessage(Component.translatable("vadsrijk.zone11raid.verlaten").withStyle(ChatFormatting.GRAY));
        return true;
    }

    static boolean opKussen(ServerPlayer p) {
        Vec3 c = Vec3.atBottomCenterOf(Z11RaidPlekken.start());
        double dx = p.getX() - c.x, dz = p.getZ() - c.z;
        return Math.abs(p.getY() - c.y) < 3 && dx * dx + dz * dz <= Z11RaidPlekken.START_R * Z11RaidPlekken.START_R;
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
                    Z11RaidBaas.meld(p, dichtTekst(p), ChatFormatting.GRAY);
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
                    naar(p, Vec3.atBottomCenterOf(Z11RaidPlekken.landing(groep.halte)), -90);
                    Gaven.vul(p);
                }
            }
        }
        if (op.isEmpty()) {
            return;
        }
        if (op.stream().anyMatch(p -> nu - OP_KUSSEN.get(p.getUUID()) < START_TICKS)) {
            if (nu % 20 == 0) {
                for (ServerPlayer p : op) {
                    Z11RaidBaas.meld(p, "vadsrijk.zone11raid.start.tel", ChatFormatting.GOLD, op.size());
                }
            }
            return;
        }
        List<UUID> wie = metParty(sl, op);
        if (!Z11RaidBouw.klaar(sl)) {
            for (ServerPlayer p : op) {
                Z11RaidBaas.meld(p, "vadsrijk.zone11raid.start.bouwt", ChatFormatting.GRAY);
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
                    p.sendSystemMessage(Component.translatable("vadsrijk.zone11raid.rij.erin", RIJ.size()).withStyle(ChatFormatting.GOLD));
                }
            }
        }
    }

    /** The party leader queues his group (Wachtrijen "zone11"); null = in the queue, else the lang key of why not. */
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
                return "vadsrijk.zone11raid.party.niet_open";
            }
            if (wie.size() < Z11Schaal.MAX) {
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
            p.sendSystemMessage(Component.translatable("vadsrijk.zone11raid.rij.erin", RIJ.size()).withStyle(ChatFormatting.GOLD));
        }
        return null;
    }

    private static boolean bijKussen(ServerPlayer p) {
        return p.blockPosition().closerThan(Z11RaidPlekken.start(), 48);
    }

    private static List<UUID> metParty(ServerLevel sl, List<ServerPlayer> op) {
        LinkedHashSet<UUID> wie = new LinkedHashSet<>();
        for (ServerPlayer p : op) {
            wie.add(p.getUUID());
        }
        for (ServerPlayer p : op) {
            for (ServerPlayer l : Partijen.leden(p)) {
                if (l.level() == sl && bijKussen(l) && open(l) && !inGroep(l)) {
                    wie.add(l.getUUID());
                }
            }
        }
        return new ArrayList<>(wie).subList(0, Math.min(Z11Schaal.MAX, wie.size()));
    }

    private static void roep(ServerLevel sl, long nu) {
        List<UUID> eerste = RIJ.get(0);
        List<UUID> hier = new ArrayList<>();
        for (UUID id : eerste) {
            if (sl.getEntity(id) instanceof ServerPlayer p && bijKussen(p)) {
                hier.add(id);
            }
        }
        if (geroepenOp < 0) {
            geroepenOp = nu;
            for (UUID id : eerste) {
                if (sl.getServer().getPlayerList().getPlayer(id) instanceof ServerPlayer p) {
                    p.sendSystemMessage(Component.translatable("vadsrijk.zone11raid.rij.beurt").withStyle(ChatFormatting.GOLD));
                }
            }
        }
        if (nu - geroepenOp >= 200 && !hier.isEmpty() && Z11RaidBouw.klaar(sl)) {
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
            if (g.leden.size() < Z11Schaal.MAX && sl.getEntity(id) instanceof ServerPlayer p) {
                g.leden.add(id);
                g.namen.put(id, p.getGameProfile().name());
            }
        }
        begin(sl, g, g.leden.size());
        for (ServerPlayer p : leden(sl)) {
            CompoundTag x = Spelers.data(p).extra(Z11Ids.RAID_DATA);
            x.putInt("fase", Math.max(1, x.getIntOr("fase", 0)));
            naar(p, Vec3.atBottomCenterOf(Z11RaidPlekken.landing(1)), -90);
            Gaven.neem(p);
            Gaven.vul(p);
            RijkScenes.titel(p, Component.translatable("vadsrijk.zone11raid.deel.1").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD),
                    Component.translatable("vadsrijk.zone11raid.deel.1.onder"), 70, 0xC8C0D0);
            p.sendSystemMessage(Component.translatable(g.n == 1 ? "vadsrijk.zone11raid.start.solo" : "vadsrijk.zone11raid.start.groep", g.n)
                    .withStyle(ChatFormatting.GOLD));
            p.sendSystemMessage(Component.translatable("vadsrijk.zone11raid.gaven.uitleg").withStyle(ChatFormatting.LIGHT_PURPLE));
            p.sendSystemMessage(Component.translatable("vadsrijk.zone11raid.verlaat.knop").withStyle(s -> s.withColor(ChatFormatting.GRAY).withUnderlined(true)
                    .withClickEvent(new ClickEvent.RunCommand("/guhs vadsrijk zone11raid verlaat"))));
        }
        return g;
    }

    private static void begin(ServerLevel sl, Groep g, int n) {
        g.n = Z11Schaal.n(n);
        g.start = sl.getGameTime();
        groep = g;
        resetAlles(sl);
        naarHalte(sl, g, 1);
    }

    static void resetAlles(ServerLevel sl) {
        WACHTRIJ.stop(sl);
        KERKER.stop(sl);
        for (int h = 2; h <= Z11RaidPlekken.HALTES; h++) {
            Arenas.reset(sl.getServer(), arenaId(h));
        }
        for (int h = 1; h <= Z11RaidPlekken.HALTES; h++) {
            wisDingen(sl, h);
        }
        grijpersWeg(sl);
        Z11RaidBouw.reset(sl);
    }

    /** The group's stop is now h: it is set up. */
    static void naarHalte(ServerLevel sl, Groep g, int h) {
        g.halte = h;
        g.gevechtStart = -1;
        g.leegInArena = 0;
        if (g.klaar()) {
            return;
        }
        zetHalte(sl, h);
        RaidStuk d = deel(h);
        if (d != null) {
            d.begin(sl, g);
        }
        if (h >= 2) {
            Arenas.reset(sl.getServer(), arenaId(h));
        }
    }

    /** The things and helpers of a stop (its own list; a wipe sets them up again). */
    static void zetHalte(ServerLevel sl, int h) {
        wisDingen(sl, h);
        List<UUID> l = DINGEN.computeIfAbsent(h, k -> new ArrayList<>());
        java.util.function.Consumer<Entity> erbij = e -> {
            if (e != null) {
                l.add(e.getUUID());
            }
        };
        switch (h) {
            case 2 -> {
                for (int i = 0; i < 4; i++) {
                    erbij.accept(HofDing.zet(sl, HofDing.LOKET, i, Z11RaidPlekken.punt(Z11RaidPlekken.LOKETTEN[i]), 0));
                    erbij.accept(HofDing.zet(sl, HofDing.PAAL, i, Z11RaidPlekken.punt(Z11RaidPlekken.PALEN[i]), 0));
                }
                for (int i = 0; i < Z11RaidPlekken.TOETERS; i++) {
                    Vec3 v = Z11RaidPlekken.toeter(i);
                    Vec3 r = Vec3.atBottomCenterOf(Z11RaidPlekken.midden(2)).subtract(v);
                    erbij.accept(HofDing.zet(sl, HofDing.TOETER, i, v, (float) (Math.atan2(-r.x, r.z) * 180 / Math.PI)));
                }
                for (int[] m : Z11RaidPlekken.MANDEN[2]) {
                    erbij.accept(HofDing.zet(sl, HofDing.MAND, 0, Z11RaidPlekken.punt(m), 0));
                }
                erbij.accept(Vinger.zet(sl, Vinger.WIJSNEUS, Z11RaidPlekken.punt(new int[] {-6, 0, -19}), 180));
            }
            case 3 -> {
                Vinger p = Vinger.zet(sl, Vinger.PIEPVEL, Z11RaidPlekken.punt(Z11RaidPlekken.PIEPVEL), 180);
                erbij.accept(p);
            }
            case 4 -> {
                for (int[] b : Z11RaidPlekken.BLOEMEN) {
                    HofDing d = HofDing.zet(sl, HofDing.BLOEM, 1, Z11RaidPlekken.punt(b), 0);
                    if (d != null) {
                        d.zetStand(1f);
                    }
                    erbij.accept(d);
                }
                for (int[] m : Z11RaidPlekken.MANDEN[4]) {
                    erbij.accept(HofDing.zet(sl, HofDing.MAND, 0, Z11RaidPlekken.punt(m), 0));
                }
                erbij.accept(Vinger.zet(sl, Vinger.DRUKDUIM, Z11RaidPlekken.punt(Z11RaidPlekken.DRUKDUIM), 90));
                Vinger p = Vinger.zet(sl, Vinger.PIEPVEL, Z11RaidPlekken.punt(new int[] {188, 0, -8}), -90);
                if (p != null) {
                    p.zetVrij(true);
                }
                erbij.accept(p);
            }
            default -> {
            }
        }
    }

    static void wisDingen(ServerLevel sl, int h) {
        List<UUID> l = DINGEN.remove(h);
        if (l != null) {
            for (UUID u : l) {
                Entity e = sl.getEntity(u);
                if (e != null) {
                    e.discard();
                }
            }
        }
    }

    /** A thing that came later (a stove, a flower thrown away or put down): gone with the stop. */
    static void dingErbij(@Nullable Entity e) {
        if (e != null) {
            DINGEN.computeIfAbsent(groep == null ? 0 : groep.halte, k -> new ArrayList<>()).add(e.getUUID());
        }
    }

    /** A thing of the court by kind and number (null = not there). */
    @Nullable
    static HofDing ding(ServerLevel sl, int soort, int nr) {
        for (List<UUID> l : DINGEN.values()) {
            for (UUID u : l) {
                if (sl.getEntity(u) instanceof HofDing d && d.soort() == soort && d.nr() == nr) {
                    return d;
                }
            }
        }
        return null;
    }

    /** A Vinger who helps here (the stop's first, then any). */
    @Nullable
    static Vinger vinger(ServerLevel sl, int soort) {
        List<List<UUID>> lijsten = new ArrayList<>();
        if (groep != null && DINGEN.containsKey(groep.halte)) {
            lijsten.add(DINGEN.get(groep.halte));
        }
        lijsten.addAll(DINGEN.values());
        lijsten.add(WACHTRIJ.dingen);
        lijsten.add(KERKER.dingen);
        for (List<UUID> l : lijsten) {
            for (UUID u : l) {
                if (sl.getEntity(u) instanceof Vinger v && v.soort() == soort) {
                    return v;
                }
            }
        }
        return null;
    }

    /** The safe flowers of stop 4 (those of hq15 and the ones put down). */
    static List<Vec3> bloemen(ServerLevel sl) {
        List<Vec3> l = new ArrayList<>();
        for (List<UUID> d : DINGEN.values()) {
            for (UUID u : d) {
                if (sl.getEntity(u) instanceof HofDing h && h.soort() == HofDing.BLOEM && h.stand() >= 1) {
                    l.add(h.position());
                }
            }
        }
        return l;
    }

    /** A stop is done: its door opens and the group goes on. */
    static void halteKlaar(ServerLevel sl, int h) {
        Groep g = groep;
        if (h < DEV_SPAWN.length) {
            DEV_SPAWN[h] = false;
        }
        if (g == null || g.halte != h) {
            return;
        }
        RaidStuk d = deel(h);
        if (d != null) {
            d.stop(sl);
        }
        grijpersWeg(sl);
        if (h == 3) {   // Piepvel's cell opens: he comes along
            Z11RaidBouw.poort(sl, Z11RaidPlekken.P_PIEPVEL, false);
            Vinger p = vinger(sl, Vinger.PIEPVEL);
            if (p != null) {
                p.zetVrij(true);
                p.doe("buig", 40);
            }
            zeg(sl, "piepvel", "vadsrijk.zone11raid.piepvel.gered");
        }
        if (h >= Z11RaidPlekken.HALTES) {
            klaar(sl, g);
            return;
        }
        Z11RaidBouw.poort(sl, h == 1 ? Z11RaidPlekken.P_LOKETDEUR : h == 2 ? Z11RaidPlekken.P_KERKER : Z11RaidPlekken.P_TROON, false);
        naarHalte(sl, g, h + 1);
        for (ServerPlayer p : leden(sl)) {
            CompoundTag x = Spelers.data(p).extra(Z11Ids.RAID_DATA);
            x.putInt("fase", Math.max(h + 1, x.getIntOr("fase", 0)));
            RijkScenes.titel(p, Component.translatable("vadsrijk.zone11raid.deel." + (h + 1)).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD),
                    Component.translatable("vadsrijk.zone11raid.deel." + (h + 1) + ".onder"), 70, 0xC8C0D0);
            p.sendSystemMessage(Component.translatable("vadsrijk.zone11raid.halte." + (h + 1)).withStyle(ChatFormatting.GOLD));
            Gaven.vul(p);
        }
    }

    static void baasVerslagen(ServerLevel sl, Z11RaidBaas b) {
        halteKlaar(sl, b.halte());
    }

    static void klaar(ServerLevel sl, Groep g) {
        g.halte = Z11RaidPlekken.HALTES + 1;
        g.klaarOp = sl.getGameTime();
        g.gevechtStart = -1;
        Z11RaidData d = Z11RaidData.get(sl.getServer());
        d.zet(() -> d.clears++);
        BlockPos m = Z11RaidPlekken.lokaal(Z11RaidPlekken.UITGANG);
        Vfx.zuil(sl, Vec3.atBottomCenterOf(m), 14, 0xFFC8E0, 400);
        int i = 0;
        for (ServerPlayer p : leden(sl)) {
            if (!inHof(p)) {
                continue;
            }
            beloon(sl, p, g, Z11RaidPlekken.midden(4), i++);
        }
        clearsBeloond++;
    }

    /** One member's clear: the chest, the title, the hooks, the scenes (first time). */
    static void beloon(ServerLevel sl, ServerPlayer p, Groep g, BlockPos m, int i) {
        boolean eerste = !Spelers.data(p).extra(Z11Ids.RAID_DATA).getBooleanOr("clear", false);
        LootTabel.Resultaat r = Z11RaidLoot.clearKist(p, g, p.getRandom());
        double a = i * Math.PI * 2 / Math.max(1, g.leden.size());
        BaasStats.metBaas("zone11raid_pecorino", () -> BaasKist.plaats(sl, p, m.offset((int) Math.round(Math.cos(a) * 6), 0, (int) Math.round(Math.sin(a) * 6)), r));
        Z11RaidLoot.titels(p, g);
        Z11RaidHaken.klaar(p);
        Gaven.neem(p);
        p.sendSystemMessage(Component.translatable("vadsrijk.zone11raid.klaar.chat", tijd(sl.getGameTime() - g.start), g.wipes).withStyle(ChatFormatting.GOLD));
        if (eerste) {
            p.sendSystemMessage(Component.translatable("vadsrijk.zone11raid.vahoegje").withStyle(ChatFormatting.LIGHT_PURPLE));
            Z11RaidNa.begin(p);
        }
    }

    /** The door shut on everybody (Pecorino's enrage): the stop starts again. */
    static void plat(ServerLevel sl, int halte) {
        if (groep != null && groep.halte == halte && !groep.klaar()) {
            wipe(sl, groep);
        }
    }

    static void wipe(ServerLevel sl, Groep g) {
        g.wipes++;
        int h = g.halte;
        grijpersWeg(sl);
        naarHalte(sl, g, h);
        for (ServerPlayer p : leden(sl)) {
            RijkScenes.titel(p, Component.translatable("vadsrijk.zone11raid.wipe").withStyle(ChatFormatting.RED, ChatFormatting.BOLD),
                    Component.translatable(g.wipes % 2 == 0 ? "vadsrijk.zone11raid.wipe.verslag" : "vadsrijk.zone11raid.wipe.onder", g.n), 60, 0xFF6A6A);
            if (Z11RaidPlekken.inArena(h, p.getX(), p.getY(), p.getZ())) {
                naar(p, Vec3.atBottomCenterOf(Z11RaidPlekken.landing(h)), -90);
            }
            Gaven.vul(p);
        }
    }

    public static void stop(ServerLevel sl) {
        for (ServerPlayer p : leden(sl)) {
            Gaven.neem(p);
            Z11RaidPayloads.stuur(p, new CompoundTag());
        }
        groep = null;
        java.util.Arrays.fill(DEV_SPAWN, false);
        WACHTRIJ.stop(sl);
        KERKER.stop(sl);
        for (int h = 2; h <= Z11RaidPlekken.HALTES; h++) {
            Arenas.reset(sl.getServer(), arenaId(h));
        }
        for (int h = 0; h <= Z11RaidPlekken.HALTES; h++) {
            wisDingen(sl, h);
        }
        grijpersWeg(sl);
    }

    private static void groepTick(ServerLevel sl, long nu) {
        Groep g = groep;
        List<ServerPlayer> leden = leden(sl);
        boolean iemand = leden.stream().anyMatch(Z11Raid::inHof);
        g.leegSinds = iemand ? -1 : (g.leegSinds < 0 ? nu : g.leegSinds);
        if ((g.leegSinds >= 0 && nu - g.leegSinds >= LEEG_TICKS) || (g.klaar() && nu - g.klaarOp >= KLAAR_TICKS)) {
            for (ServerPlayer p : leden) {
                if (inHof(p)) {
                    naarBuiten(sl, p);
                }
                p.sendSystemMessage(Component.translatable("vadsrijk.zone11raid.vrij").withStyle(ChatFormatting.GRAY));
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
            Z11RaidPayloads.stuur(p, hud(sl, g, nu, p));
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
                    || b instanceof Z11RaidBaas zb && !zb.strijders().isEmpty());
        }
        if (bezig && g.gevechtStart < 0) {
            g.gevechtStart = nu;
        }
        boolean levend = leden.stream().anyMatch(p -> p.isAlive() && !Flauwvallen.beschermd(p) && Z11RaidPlekken.inArena(g.halte, p.getX(), p.getY(), p.getZ()));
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
            t.putIntArray("gaven", new int[] {Gaven.aantal(wie, Gaven.KOEKJE), Gaven.aantal(wie, Gaven.SOK), Gaven.aantal(wie, Gaven.BLOEM)});
            if (WACHTRIJ.hangt(wie)) {
                t.putBoolean("hangt", true);
            }
        }
        if (!g.klaar()) {
            List<Object[]> balken = new ArrayList<>();
            RaidStuk d = deel(g.halte);
            if (d != null) {
                balken.addAll(d.hud(sl));
            }
            if (g.halte >= 2 && Arenas.baas(sl, arenaId(g.halte)) instanceof Z11RaidBaas b) {
                t.putInt("enrage", b instanceof Pecorino ? 0 : b.enrageSeconden());
                balken.addAll(b.hudExtra());
                if (b instanceof Camembert c) {
                    c.hud(t, wie);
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
                l.putBoolean("binnen", inHof(p));
                l.putBoolean("hangt", WACHTRIJ.hangt(p));
            } else {
                l.putBoolean("weg", true);
            }
            leden.add(l);
        }
        t.put("leden", leden);
        return t;
    }

    /** In De Poortkamer: is the court free, where are we in the queue? */
    private static void rijMelding(ServerLevel sl) {
        for (ServerPlayer p : sl.players()) {
            if (inGroep(p) || !p.blockPosition().closerThan(Z11RaidPlekken.start(), 14) || !open(p) || OP_KUSSEN.containsKey(p.getUUID())) {
                continue;
            }
            int plek = -1;
            for (int i = 0; i < RIJ.size(); i++) {
                if (RIJ.get(i).contains(p.getUUID())) {
                    plek = i + 1;
                }
            }
            int deel = groep == null ? 0 : Math.min(Z11RaidPlekken.HALTES, groep.halte);
            if (plek > 0) {
                Z11RaidBaas.meld(p, "vadsrijk.zone11raid.wacht.plek", ChatFormatting.GOLD, plek, deel);
            } else if (groep != null) {
                Z11RaidBaas.meld(p, "vadsrijk.zone11raid.wacht.bezet", ChatFormatting.GOLD, groep.n, deel, RIJ.size());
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

    /** A chat line of somebody for every member in the court. */
    static void zeg(ServerLevel sl, String wie, String key, Object... args) {
        Component c = Component.translatable("vadsrijk.zone11raid.wie." + wie).withStyle(ChatFormatting.GOLD).append(Component.literal(": ").withStyle(ChatFormatting.GOLD))
                .append(Component.translatable(key, args).withStyle(ChatFormatting.WHITE));
        for (ServerPlayer p : leden(sl)) {
            if (inHof(p)) {
                p.sendSystemMessage(c);
            }
        }
        laatsteZin = key;
    }

    /** Gametests: the last line said. */
    static String laatsteZin = "";

    public static String tijd(long ticks) {
        long s = ticks / 20;
        return String.format("%d:%02d", s / 60, s % 60);
    }

    // ---- giving and clicking ------------------------------------------------------------------------------------------------------

    static boolean magDoen(ServerPlayer p) {
        return inGroep(p) || (p.isCreative() && !TEST_STRENG) || DEV_MEE.contains(p.getUUID());
    }

    /**
     * A gift given to a creature (right mouse button with it in hand; the EntityInteract event). True = it was for the raid (the click is used
     * up). The court can only take: a Grijper's hook, a jailer, Pecorino's hook, a teammate on a hook.
     */
    static boolean geefAan(ServerLevel sl, ServerPlayer p, int soort, Entity doel) {
        if (!magDoen(p)) {
            return false;
        }
        if (doel instanceof ServerPlayer q) {
            if (WACHTRIJ.hangt(q)) {
                if (soort == Gaven.SOK && Gaven.aantal(p, Gaven.SOK) > 0 && WACHTRIJ.los(sl, q, p)) {
                    Gaven.neemEen(p, Gaven.SOK);
                    Z11RaidBaas.meld(p, "vadsrijk.zone11raid.wachtrij.aangegeven", ChatFormatting.GREEN, q.getDisplayName());
                } else if (soort != Gaven.SOK) {
                    Z11RaidBaas.meld(p, "vadsrijk.zone11raid.wachtrij.sok", ChatFormatting.GRAY);
                }
                return true;
            }
            return false;
        }
        if (doel instanceof Grijper g) {
            if (g.modus() == Grijper.HAAK) {
                if (g.verbaas(sl, soort)) {
                    Gaven.neemEen(p, soort);
                } else {
                    Z11RaidBaas.meld(p, "vadsrijk.zone11raid.grijper.al", ChatFormatting.GRAY);
                }
                return true;
            }
            if (g.modus() == Grijper.CIPIER) {
                if (soort != Gaven.KOEKJE) {
                    Z11RaidBaas.meld(p, "vadsrijk.zone11raid.cipier.wil", ChatFormatting.GRAY);
                } else if (!KERKER.sleutel(sl, p, g)) {
                    Z11RaidBaas.meld(p, "vadsrijk.zone11raid.cipier.leeg", ChatFormatting.GRAY);
                }
                return true;
            }
            return false;
        }
        if (doel instanceof Pecorino pc) {
            pc.gave(sl, p, soort);
            return true;
        }
        if (doel instanceof Camembert c) {
            c.geef(sl, p);
            return true;
        }
        return false;
    }

    /** A gift used in the air: free yourself from a hook (solo, a sock), or put a flower down (stop 4: a safe spot of your own, 6 s). */
    static void geefLos(ServerLevel sl, ServerPlayer p, int soort) {
        if (!magDoen(p)) {
            return;
        }
        if (WACHTRIJ.hangt(p)) {
            if (soort == Gaven.SOK && n() == 1 && WACHTRIJ.los(sl, p, p)) {
                Gaven.neemEen(p, Gaven.SOK);
            } else if (n() > 1) {
                Z11RaidBaas.meld(p, "vadsrijk.zone11raid.wachtrij.wacht", ChatFormatting.GRAY);
            }
            return;
        }
        int h = groep == null ? Z11RaidPlekken.halteOp(p.getX(), p.getY(), p.getZ()) : groep.halte;
        if (soort == Gaven.BLOEM && h == 4 && Z11RaidPlekken.inHal(p.getX(), p.getZ())) {
            if (!Gaven.neemEen(p, Gaven.BLOEM)) {
                return;
            }
            HofDing d = HofDing.zet(sl, HofDing.BLOEM, 9, new Vec3(p.getX(), Z11RaidPlekken.anker().getY(), p.getZ()), 0);
            if (d != null) {
                d.zetStand(1f);
                d.totT = sl.getGameTime() + Z11Schaal.BLOEM_TICKS;
                dingErbij(d);
                Vfx.deeltjes(sl, Deeltje.BLAD, d.position().add(0, 0.3, 0), 8, 0xFF9AC8, 0.4, 0.03);
                Z11RaidBaas.meld(p, "vadsrijk.zone11raid.bloem.gelegd", ChatFormatting.LIGHT_PURPLE);
            }
            return;
        }
        Z11RaidBaas.meld(p, "vadsrijk.zone11raid.gaven.hoe", ChatFormatting.GRAY);
    }

    /** A HofDing was clicked (held = every 4 ticks). */
    static void gebruik(ServerLevel sl, HofDing d, ServerPlayer p) {
        if (!magDoen(p)) {
            return;
        }
        int gave = Gaven.inHand(p);
        switch (d.soort()) {
            case HofDing.MAND -> Gaven.mand(sl, p);
            case HofDing.EDAMMER -> WACHTRIJ.loket(sl, p, gave);
            case HofDing.HOLLE_GUH -> WACHTRIJ.holleGuh(sl, d, p, gave);
            case HofDing.BLOEM -> {
                if (d.stand() < 1 && Gaven.aantal(p, Gaven.BLOEM) < Z11Schaal.GAVEN + 3) {   // a flower thrown away: pick it up again
                    p.getInventory().add(new net.minecraft.world.item.ItemStack(Gaven.item(Gaven.BLOEM)));
                    sl.playSound(null, d.blockPosition(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.8f, 1.4f);
                    d.discard();
                }
            }
            case HofDing.LOKET, HofDing.PAAL, HofDing.TOETER, HofDing.KOMFOOR -> {
                Camembert c = camembert(sl);
                if (c == null) {
                    Z11RaidBaas.meld(p, "vadsrijk.zone11raid.camembert.nog_niet", ChatFormatting.GRAY);
                    return;
                }
                switch (d.soort()) {
                    case HofDing.LOKET -> c.loket(sl, d.nr(), p);
                    case HofDing.PAAL -> c.paal(sl, d.nr(), p);
                    case HofDing.TOETER -> c.toeterUit(sl, d.nr(), p);
                    default -> c.komfoor(sl, p);
                }
            }
            default -> {
            }
        }
    }

    @Nullable
    static Camembert camembert(ServerLevel sl) {
        return Arenas.baas(sl, arenaId(2)) instanceof Camembert c ? c : testCamembert;
    }

    /** A Vinger was clicked: one line of theirs. */
    static void vingerKlik(ServerLevel sl, Vinger v, ServerPlayer p) {
        String n = Vinger.NAMEN[Math.max(0, Math.min(4, v.soort()))];
        p.sendSystemMessage(Component.translatable("vadsrijk.zone11raid.wie." + n).withStyle(ChatFormatting.GOLD).append(Component.literal(": "))
                .append(Component.translatable("vadsrijk.zone11raid.vinger." + n + (v.soort() == Vinger.PIEPVEL && v.vrij() ? ".vrij" : "")).withStyle(ChatFormatting.WHITE)));
    }

    /** Gametests: Camembert without an arena. */
    @Nullable
    static Camembert testCamembert;

    static void grijperErbij(Grijper k) {
        GRIJPERS.add(k.getUUID());
    }

    static void grijpersWeg(ServerLevel sl) {
        for (UUID u : List.copyOf(GRIJPERS)) {
            if (sl.getEntity(u) instanceof Grijper k) {
                k.discard();
            }
        }
        GRIJPERS.clear();
    }

    // ---- kern hooks -------------------------------------------------------------------------------------------------------------

    @Nullable
    static BlockPos checkpoint(ServerPlayer p) {
        if (!inGroep(p) || !inHof(p)) {
            return null;
        }
        return Z11RaidPlekken.landing(Math.max(1, Math.min(Z11RaidPlekken.HALTES, groep.halte)));
    }

    static void flauw(ServerPlayer p) {
        if (inGroep(p) && inHof(p)) {
            groep.flauw.add(p.getUUID());
            WACHTRIJ.hangt.remove(p.getUUID());
            if (p.level() instanceof ServerLevel sl) {
                Vfx.deeltjes(sl, Deeltje.PLUIS, p.position().add(0, 1, 0), 10, 0xFFE8F4, 0.5, 0.03);
                sl.sendParticles(ParticleTypes.POOF, p.getX(), p.getY() + 1, p.getZ(), 6, 0.3, 0.4, 0.3, 0.02);
                sl.playSound(null, p.blockPosition(), SoundEvents.WOOL_FALL, SoundSource.PLAYERS, 1f, 0.8f);
            }
        }
    }

    static boolean zacht(ServerPlayer p) {
        return inHof(p) && (inGroep(p) || groep == null);
    }

    /** Logging out: off the hook; the place in the group stays (Terugkeer puts you at Kamp Laatste Tree). */
    static void uit(ServerPlayer p) {
        WACHTRIJ.hangt.remove(p.getUUID());
        OP_KUSSEN.remove(p.getUUID());
    }

    /** Logging in: the scenes that were still to come. */
    static void in(ServerPlayer p) {
        Z11RaidNa.hervat(p);
    }

    public static void wisAlles() {
        groep = null;
        RIJ.clear();
        OP_KUSSEN.clear();
        DICHT_BERICHT.clear();
        GRIJPERS.clear();
        DINGEN.clear();
        geroepenOp = -1;
        DEV_MEE.clear();
        java.util.Arrays.fill(DEV_SPAWN, false);
        Gaven.vergeet();
        Z11RaidNa.vergeet();
        testCamembert = null;
        laatsteZin = "";
    }

    public static Groep testGroep(int n) {
        Groep g = new Groep();
        for (int i = 0; i < n; i++) {
            UUID id = new UUID(0x11, i);
            g.leden.add(id);
            g.namen.put(id, "test" + i);
            g.nep.add(id);
        }
        g.n = Z11Schaal.n(n);
        groep = g;
        return g;
    }

    public static Groep devStart(ServerLevel sl, ServerPlayer p, int n) {
        Groep g = start(sl, List.of(p.getUUID()));
        for (int i = 1; i < Z11Schaal.n(n); i++) {
            UUID id = new UUID(0x1100, i);
            g.leden.add(id);
            g.nep.add(id);
            g.namen.put(id, "Nepguh " + i);
        }
        g.n = Z11Schaal.n(n);
        naarHalte(sl, g, 1);
        return g;
    }
}
