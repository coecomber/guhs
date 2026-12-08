package nl.juiced.guhs.feature.vadsrijk.zone11.kleur;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BiFunction;
import java.util.function.IntConsumer;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import nl.juiced.guhs.feature.vadsrijk.kern.KernPayloads;
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;
import nl.juiced.guhs.feature.vadsrijk.npc.Questlog;
import nl.juiced.guhs.feature.vadsrijk.rijdier.Vahoegje;
import nl.juiced.guhs.feature.vadsrijk.wereld.Littekens;

/**
 * Zone 11 Het Keizerrijk, slice kleur: "het grauw trekt weg", per player (BOUWPLAN11 4, VERHAAL11 5.2). The server never changes a block; it
 * only keeps every player's client told which lands are freed for him, and starts the wave when one is freed while he is online.
 * <p><b>The bitset</b> ({@link #bits}): the Littekens flag made general, one small int for every per-player sky/land thing: bit 0 the zone-1
 * scars healed ({@code zone1_klaar}), bits 1-4 ring I-IV freed ({@code zone11_ring<n>_vrij}), bit 5 {@code keizer_verslagen} (ring 5 =
 * Burcht + Schaal, and the Oog turns pink), bits 6/7 {@code vleugels_eilanden} / {@code vleugels_vasteland} (Vahoegje's wing rule, BOUWPLAN11
 * 6.1: the flags are set by whoever computes them), bits 8-11 gate 1-4 open ({@code zone11_poort<n>_open}, the decor's doors). Sent on join
 * and on every change (checked once a second, at once after {@link #zetRing} / {@link #zetPoort} / {@link #stuur}).
 * <p><b>The wave</b>: when a ring bit turns on while the player is online (not the first send after joining: then everything is drawn freed at
 * once), {@link Z11KleurPayloads.Golf} goes out first: the client rebuilds that ring's chunk sections behind a growing front ({@link Z11Golf},
 * 18 s), the npc sets swap behind the same front here ({@link #vrijOp}). The start per ring: {@link #BRON} (the story slice may set the real
 * spot: the pump of Stilleveen, the main tap of Pompstation Zuid, De Omroeptoren, the barracks doors), else gate n (VERHAAL11 5.2 / brief).
 * <p>Other slices: set the flags with {@link #zetRing} / {@link #zetPoort} (or {@code Questlog.zetVlag} + {@link #stuur}); never call the
 * client. Npc sets: give an entity the tag {@code zone11_set:<ring>:voor} or {@code zone11_set:<ring>:na} ({@link Z11NpcSets}).
 */
public final class Z11Kleur {
    public static final String K = "vadsrijk.zone11kleur.";
    public static final String VLAG_KEIZER = Vahoegje.VLAG_KEIZER;
    public static final String VLAG_VLEUGELS_EILANDEN = "vleugels_eilanden", VLAG_VLEUGELS_VASTELAND = "vleugels_vasteland";
    /** Bits. */
    public static final int LITTEKENS = 1, KEIZER = 1 << 5, VLEUGELS_EILANDEN = 1 << 6, VLEUGELS_VASTELAND = 1 << 7;
    /** Spelerdata {@code extra("zone11kleur")}: the dev proof village ({@code px, py, pz}). */
    public static final String DATA = "zone11kleur";
    /** Where the wave of ring n starts (the story slice may put its spot here); null / missing = gate n (ring 5: the middle of the Schaal). */
    public static final Map<Integer, BiFunction<ServerPlayer, Integer, BlockPos>> BRON = new ConcurrentHashMap<>();

    private static final Map<UUID, Integer> GESTUURD = new ConcurrentHashMap<>();
    private static final Map<UUID, Actief> GOLVEN = new ConcurrentHashMap<>();

    /** A wave running for a player: since game time {@code start}. */
    public record Actief(Z11Golf golf, long start) {
    }

    private Z11Kleur() {
    }

    // ---- flags ----------------------------------------------------------------------------------------------------------------------
    public static String vlagRing(int n) {
        return n >= 5 ? VLAG_KEIZER : "zone11_ring" + n + "_vrij";
    }

    public static String vlagPoort(int n) {
        return "zone11_poort" + n + "_open";
    }

    /** The bit of ring n (1..5; 5 = keizer_verslagen). */
    public static int ringBit(int n) {
        return n >= 5 ? KEIZER : 1 << n;
    }

    public static int poortBit(int n) {
        return 1 << (7 + n);
    }

    /** All ring bits (1..5). */
    public static final int RINGEN = 0b111110;

    public static boolean vrij(int bits, int ring) {
        return ring >= 1 && (bits & ringBit(ring)) != 0;
    }

    public static boolean poortOpen(int bits, int n) {
        return n >= 1 && n <= 4 && (bits & poortBit(n)) != 0;
    }

    private static boolean vlag(ServerPlayer p, String v) {
        try {
            return Questlog.vlag(p, v);
        } catch (RuntimeException e) {
            return false;
        }
    }

    /** This player's bitset (see the class comment). */
    public static int bits(ServerPlayer p) {
        int b = 0;
        try {
            if (Littekens.klaar(p)) {
                b |= LITTEKENS;
            }
        } catch (RuntimeException e) {
            // (no data yet)
        }
        for (int n = 1; n <= 4; n++) {
            if (vlag(p, vlagRing(n))) {
                b |= ringBit(n);
            }
            if (vlag(p, vlagPoort(n))) {
                b |= poortBit(n);
            }
        }
        try {
            if (Vahoegje.keizer(p)) {
                b |= KEIZER;
            }
        } catch (RuntimeException e) {
            // (no data yet)
        }
        if (vlag(p, VLAG_VLEUGELS_EILANDEN)) {
            b |= VLEUGELS_EILANDEN;
        }
        if (vlag(p, VLAG_VLEUGELS_VASTELAND)) {
            b |= VLEUGELS_VASTELAND;
        }
        return b;
    }

    /** Frees (or greys again) ring n (1..5) for this player and tells his client at once (with the wave when it turns on). */
    public static void zetRing(ServerPlayer p, int n, boolean vrij) {
        Questlog.zetVlag(p, vlagRing(n), vrij);
        if (n >= 5 && !vrij) {
            Spelers.data(p).gezien.remove("vahoegje:keizer");
        }
        stuur(p, false);
    }

    /** Opens (or shuts) gate n (1..4) for this player and tells his client at once. */
    public static void zetPoort(ServerPlayer p, int n, boolean open) {
        Questlog.zetVlag(p, vlagPoort(n), open);
        stuur(p, false);
    }

    // ---- sending --------------------------------------------------------------------------------------------------------------------
    /**
     * Sends the bitset when it changed ({@code eerst}: always, and as a fresh start: no wave, the client draws what is freed at once). A ring
     * that turned on now gets its wave (the highest one, when several turn on together; the others are simply there).
     *
     * @return whether something was sent
     */
    public static boolean stuur(ServerPlayer p, boolean eerst) {
        int b = bits(p);
        Integer oud = GESTUURD.get(p.getUUID());
        if (!eerst && oud != null && oud == b) {
            return false;
        }
        if (!eerst && oud != null) {
            int nieuw = b & ~oud & RINGEN;
            for (int n = 5; n >= 1 && nieuw != 0; n--) {
                if ((nieuw & ringBit(n)) != 0) {
                    startGolf(p, n);
                    break;
                }
            }
        }
        GESTUURD.put(p.getUUID(), b);
        BlockPos pr = proef(p);
        verstuur(p, new Z11KleurPayloads.Stand(b, pr != null, pr == null ? 0 : pr.getX(), pr == null ? 0 : pr.getZ()));
        if (oud == null || ((oud ^ b) & RINGEN) != 0) {
            Z11NpcSets.kijkOpnieuw(p);
        }
        return true;
    }

    private static void verstuur(ServerPlayer p, net.minecraft.network.protocol.common.custom.CustomPacketPayload pl) {
        if (p.connection == null) {
            return;
        }
        try {
            KernPayloads.stuur(p, pl);
        } catch (RuntimeException e) {
            // (a test player without a real connection)
        }
    }

    /** Where the wave of ring n starts for this player: his proof village (dev), {@link #BRON}, else gate n / the Schaal. */
    public static BlockPos bron(ServerPlayer p, int n) {
        BlockPos pr = proef(p);
        if (pr != null && pr.closerThan(p.blockPosition(), 300)) {
            return pr.offset(Z11Proef.POMP_DX, 0, Z11Proef.POMP_DZ);
        }
        BiFunction<ServerPlayer, Integer, BlockPos> f = BRON.get(n);
        BlockPos b = f == null ? null : f.apply(p, n);
        if (b != null) {
            return b;
        }
        if (n >= 5) {
            return BlockPos.containing(Z11Ring.CX, 150, Z11Ring.CZ);
        }
        double[] g = Z11Ring.poort(n);
        return BlockPos.containing(g[0], 100, g[1]);
    }

    /** Starts the wave of ring n for this player now (also the dev command): the client gets it before the ring's bit. */
    public static Z11Golf startGolf(ServerPlayer p, int n) {
        BlockPos o = bron(p, n);
        BlockPos pr = proef(p);
        boolean inProef = pr != null && pr.closerThan(p.blockPosition(), 300);
        Z11Golf g = Z11Golf.van(n, o.getX() + 0.5, o.getZ() + 0.5, p.getX(), p.getZ(), inProef ? Z11Proef.BEREIK : 0);
        GOLVEN.put(p.getUUID(), new Actief(g, p.level().getGameTime()));
        verstuur(p, Z11KleurPayloads.Golf.van(g));
        return g;
    }

    /** Ends this player's wave now (everything of the ring counts as passed; a skipped scene, the tests). */
    public static void klaarGolf(ServerPlayer p) {
        if (GOLVEN.remove(p.getUUID()) != null) {
            Z11NpcSets.kijkOpnieuw(p);
        }
    }

    @Nullable
    public static Actief golf(ServerPlayer p) {
        return GOLVEN.get(p.getUUID());
    }

    /** Is ring n freed for this player at x/z right now (the flag, and the wave front already past the spot)? */
    public static boolean vrijOp(ServerPlayer p, int ring, double x, double z) {
        Integer gestuurd = GESTUURD.get(p.getUUID());   // (what his client was told; asked per tracked entity, so no flag reading here)
        if (!vrij(gestuurd != null ? gestuurd : bits(p), ring)) {
            return false;
        }
        Actief a = GOLVEN.get(p.getUUID());
        if (a == null || a.golf().ring() != ring) {
            return true;
        }
        return a.golf().voorbij(x, z, p.level().getGameTime() - a.start());
    }

    // ---- the dev proof village ------------------------------------------------------------------------------------------------------
    @Nullable
    public static BlockPos proef(ServerPlayer p) {
        try {
            CompoundTag t = Spelers.data(p).extra(DATA);
            return t.contains("px") ? new BlockPos(t.getIntOr("px", 0), t.getIntOr("py", 0), t.getIntOr("pz", 0)) : null;
        } catch (RuntimeException e) {
            return null;
        }
    }

    static void zetProef(ServerPlayer p, BlockPos b) {
        CompoundTag t = Spelers.data(p).extra(DATA);
        t.putInt("px", b.getX());
        t.putInt("py", b.getY());
        t.putInt("pz", b.getZ());
        stuur(p, true);
    }

    // ---- ticking --------------------------------------------------------------------------------------------------------------------
    static void tick(MinecraftServer server) {
        long t = server.overworld().getGameTime();
        if (t % 20 == 0) {
            for (ServerPlayer p : server.getPlayerList().getPlayers()) {
                stuur(p, false);
            }
        }
        if (t % 10 == 0 && !GOLVEN.isEmpty()) {
            for (Map.Entry<UUID, Actief> e : GOLVEN.entrySet()) {
                ServerPlayer p = server.getPlayerList().getPlayer(e.getKey());
                if (p == null) {
                    GOLVEN.remove(e.getKey());
                    continue;
                }
                Z11NpcSets.kijkOpnieuw(p);   // (the sets swap behind the front)
                if (p.level().getGameTime() - e.getValue().start() > Z11Golf.DUUR + 10) {
                    GOLVEN.remove(e.getKey());
                }
            }
        }
    }

    static void vergeet(UUID id) {
        GESTUURD.remove(id);
        GOLVEN.remove(id);
    }

    // ---- client state (common code, so the gametests can read it) ---------------------------------------------------------------------
    /** What this client knows: its bits, the running wave, its proof village. The client slice reads it; nothing here touches client classes. */
    public static final class Client {
        private static volatile int bits;
        private static volatile boolean ontvangen;
        @Nullable
        private static volatile Z11Golf golf;
        /** Ticks since the wave started (fractional, set by the client's frame clock). */
        private static volatile double golfT;
        private static volatile boolean proef;
        private static volatile int proefX, proefZ;
        /** Told the OLD bits after every change. */
        public static final List<IntConsumer> BIJ = new CopyOnWriteArrayList<>();

        private Client() {
        }

        public static void zet(Z11KleurPayloads.Stand s) {
            int oud = bits;
            boolean eerste = !ontvangen;
            bits = s.bits();
            proef = s.proef();
            proefX = s.proefX();
            proefZ = s.proefZ();
            ontvangen = true;
            if (eerste || oud != s.bits()) {
                for (IntConsumer c : BIJ) {
                    c.accept(eerste ? -1 : oud);
                }
            }
        }

        /** Back to nothing (logging out). */
        public static void wis() {
            bits = 0;
            ontvangen = false;
            golf = null;
            proef = false;
        }

        public static int bits() {
            return bits;
        }

        public static boolean vrij(int ring) {
            return Z11Kleur.vrij(bits, ring);
        }

        public static boolean poortOpen(int n) {
            return Z11Kleur.poortOpen(bits, n);
        }

        public static boolean keizer() {
            return (bits & KEIZER) != 0;
        }

        public static void golf(@Nullable Z11Golf g, double t) {
            golf = g;
            golfT = t;
        }

        public static void golfT(double t) {
            golfT = t;
        }

        @Nullable
        public static Z11Golf golf() {
            return golf;
        }

        public static double golfT() {
            return golfT;
        }

        /** Freed here and now for this viewer (his flag, and the running wave of that ring already past the spot)? Safe off-thread. */
        public static boolean vrijOp(int ring, double x, double z) {
            Z11Golf g = golf;
            if (g != null && g.ring() == ring) {
                return g.voorbij(x, z, golfT);
            }
            return Z11Kleur.vrij(bits, ring);
        }

        /** The proof village's middle, or null. */
        @Nullable
        public static double[] proef() {
            return proef ? new double[] {proefX + 0.5, proefZ + 0.5} : null;
        }
    }
}
