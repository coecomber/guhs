package nl.juiced.guhs.feature.vadsrijk.zone11.kleur;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.IntConsumer;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import nl.juiced.guhs.feature.vadsrijk.kern.KernPayloads;
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;
import nl.juiced.guhs.feature.vadsrijk.zone11.Z11Ids;
import nl.juiced.guhs.feature.vadsrijk.zone11.Z11Stand;
import nl.juiced.guhs.feature.vadsrijk.zone11.Z11StandPayload;
import nl.juiced.guhs.feature.vadsrijk.zone11.wereld.Z11WereldPlekken;

/**
 * Zone 11 Het Keizerrijk, slice kleur: "het grauw trekt weg", per player (BOUWPLAN11 4, VERHAAL11 5.2). The server never changes a block.
 * <p><b>One source of truth:</b> the contract's {@link Z11Stand} (sent everywhere in the Vadsrijk, at login and on every change). This class
 * only reads it, as a small bit layout of its own ({@link #bits}): bits 1-4 ring I-IV freed ({@link Z11Ids#ringVrij}), bit 5
 * {@code keizer_verslagen} (= ring 5, the Burcht; the Oog turns pink), bits 6/7 the wings, bits 8-11 gate 1-4 open ({@link Z11Ids#poortVlag}),
 * bit 12 {@code zone11_schaal_vol}. There is no flag sync of its own; the only own payload is the dev proof village ({@link Z11KleurPayloads.Proef}).
 * The zone-1 scars keep their own {@code Littekens.Vlag}.
 * <p><b>The wave</b>: when a ring flag turns on while the player is online (verhaal sets it with {@code Z11Stand.zet} at the start of
 * {@code grauw_weg_<n>}), the client starts the wave on the flip it sees in {@code Z11Stand.Client.BIJ} (not in the first seconds after joining:
 * then everything is drawn freed at once) and the server starts the same wave ({@link Z11Stand#BIJ_VLAG}, or the once-a-second check) so the
 * npc sets swap behind the same front ({@link #vrijOp}). Both compute it from the same data: the start {@link #bron} (the place ids of the
 * contract: the pump of Stilleveen, the main tap (zone11_hoofdkraan), De Omroeptoren, the barracks, the Schaal; else gate n) and {@link Z11Golf}.
 * <p>Other slices: set flags with {@code Z11Stand.zet} (or {@link #zetRing} / {@link #zetPoort}); npc sets with the tag
 * {@code zone11_set:<ring>:voor|na} ({@link Z11NpcSets}).
 */
public final class Z11Kleur {
    public static final String K = "vadsrijk.zone11kleur.";
    /** Bits (see the class comment). */
    public static final int KEIZER = 1 << 5, VLEUGELS_EILANDEN = 1 << 6, VLEUGELS_VASTELAND = 1 << 7, SCHAAL_VOL = 1 << 12;
    /** All ring bits (1..5). */
    public static final int RINGEN = 0b111110;
    /** Spelerdata {@code extra("zone11kleur")}: the dev proof village ({@code px, py, pz}). */
    public static final String DATA = "zone11kleur";
    /** Where the wave of ring 1..5 starts (VERHAAL11 5.2; contract place ids); a missing place = gate n (ring 5: the Schaal's middle). */
    public static final List<String> BRON = List.of("zone11_dorpspomp_stilleveen", "zone11_hoofdkraan", "zone11_omroeptoren", "zone11_kazerne",
            Z11Ids.SCHAAL);

    /** Per player: the bits last seen (the flip check), and the wave running. */
    private static final Map<UUID, Integer> GEZIEN = new ConcurrentHashMap<>();
    private static final Map<UUID, Actief> GOLVEN = new ConcurrentHashMap<>();

    /** A wave running for a player: since game time {@code start}. */
    public record Actief(Z11Golf golf, long start) {
    }

    private Z11Kleur() {
    }

    // ---- flags ----------------------------------------------------------------------------------------------------------------------
    /** The Z11Stand flag behind ring n (1..4; 5 = keizer_verslagen). */
    public static String vlagRing(int n) {
        return n >= 5 ? Z11Ids.VLAG_KEIZER : Z11Ids.ringVrij(n);
    }

    /** The bit of ring n (1..5; 5 = keizer_verslagen). */
    public static int ringBit(int n) {
        return n >= 5 ? KEIZER : 1 << n;
    }

    public static int poortBit(int n) {
        return 1 << (7 + n);
    }

    public static boolean vrij(int bits, int ring) {
        return ring >= 1 && (bits & ringBit(ring)) != 0;
    }

    public static boolean poortOpen(int bits, int n) {
        return n >= 1 && n <= 4 && (bits & poortBit(n)) != 0;
    }

    /** The bits of a Z11Stand (server or client). */
    public static int bits(Z11StandPayload s) {
        int b = 0;
        for (int n = 1; n <= 4; n++) {
            if (Z11Stand.vlag(s, Z11Ids.ringVrij(n))) {
                b |= ringBit(n);
            }
            if (Z11Stand.vlag(s, Z11Ids.poortVlag(n))) {
                b |= poortBit(n);
            }
        }
        if (Z11Stand.vlag(s, Z11Ids.VLAG_KEIZER)) {
            b |= KEIZER;
        }
        if (Z11Stand.vlag(s, Z11Ids.VLAG_VLEUGELS_EILANDEN)) {
            b |= VLEUGELS_EILANDEN;
        }
        if (Z11Stand.vlag(s, Z11Ids.VLAG_VLEUGELS_VASTELAND)) {
            b |= VLEUGELS_VASTELAND;
        }
        if (Z11Stand.vlag(s, Z11Ids.VLAG_SCHAAL_VOL)) {
            b |= SCHAAL_VOL;
        }
        return b;
    }

    /** This player's bits (from his quest flags, via Z11Stand). */
    public static int bits(ServerPlayer p) {
        try {
            return bits(Z11Stand.van(p));
        } catch (RuntimeException e) {
            return 0;
        }
    }

    /** Frees (or greys again) ring n (1..5) for this player (Z11Stand.zet: sent at once; the wave follows the flip). */
    public static void zetRing(ServerPlayer p, int n, boolean vrij) {
        Z11Stand.zet(p, vlagRing(n), vrij);
        controleer(p, false);
    }

    /** Opens (or shuts) gate n (1..4) for this player. */
    public static void zetPoort(ServerPlayer p, int n, boolean open) {
        Z11Stand.zet(p, Z11Ids.poortVlag(n), open);
        controleer(p, false);
    }

    // ---- the flip check (server) ----------------------------------------------------------------------------------------------------
    /**
     * Looks at this player's bits: a ring that turned on gets its wave (the highest one when several turn on together); any ring change makes
     * the tracker look again at the npc sets. {@code eerst}: just joined, nothing waves.
     */
    public static void controleer(ServerPlayer p, boolean eerst) {
        int b = bits(p);
        Integer oud = GEZIEN.put(p.getUUID(), b);
        if (!eerst && oud != null) {
            int nieuw = b & ~oud & RINGEN;
            for (int n = 5; n >= 1 && nieuw != 0; n--) {
                if ((nieuw & ringBit(n)) != 0) {
                    startGolf(p, n);
                    break;
                }
            }
        }
        if (oud == null || ((oud ^ b) & RINGEN) != 0) {
            Z11NpcSets.kijkOpnieuw(p);
        }
    }

    /** Where the wave of ring n starts for a viewer at (px, pz) with this proof village (null = none): the proof's pump, the place, the gate. */
    public static double[] bron(int n, double px, double pz, @Nullable double[] proef) {
        if (proef != null && Math.hypot(px - proef[0], pz - proef[1]) < 300) {
            return new double[] {proef[0] + Z11Proef.POMP_DX, proef[1] + Z11Proef.POMP_DZ, Z11Proef.BEREIK};
        }
        BlockPos b = Z11WereldPlekken.plek(BRON.get(Math.max(1, Math.min(5, n)) - 1));
        if (b != null) {
            return new double[] {b.getX() + 0.5, b.getZ() + 0.5, 0};
        }
        if (n >= 5) {
            return new double[] {Z11Ring.CX, Z11Ring.CZ, 0};
        }
        double[] g = Z11Ring.poort(n);
        return new double[] {g[0], g[1], 0};
    }

    /** The wave of ring n for a viewer at (px, pz). */
    public static Z11Golf golfVoor(int n, double px, double pz, @Nullable double[] proef) {
        double[] o = bron(n, px, pz, proef);
        return Z11Golf.van(n, o[0], o[1], px, pz, o[2]);
    }

    /** Starts the wave of ring n for this player now (server side: the npc sets; his client starts its own on the same flip). */
    public static Z11Golf startGolf(ServerPlayer p, int n) {
        Actief a = GOLVEN.get(p.getUUID());
        if (a != null && a.golf().ring() == n && p.level().getGameTime() - a.start() < 40) {
            return a.golf();   // (the hook and the check both saw the flip)
        }
        BlockPos pr = proef(p);
        Z11Golf g = golfVoor(n, p.getX(), p.getZ(), pr == null ? null : new double[] {pr.getX() + 0.5, pr.getZ() + 0.5});
        GOLVEN.put(p.getUUID(), new Actief(g, p.level().getGameTime()));
        return g;
    }

    @Nullable
    public static Actief golf(ServerPlayer p) {
        return GOLVEN.get(p.getUUID());
    }

    /** Ends this player's wave now (everything of the ring counts as passed; the tests). */
    public static void klaarGolf(ServerPlayer p) {
        if (GOLVEN.remove(p.getUUID()) != null) {
            Z11NpcSets.kijkOpnieuw(p);
        }
    }

    /** Is ring n freed for this player at x/z right now (the flag, and the wave front already past the spot)? */
    public static boolean vrijOp(ServerPlayer p, int ring, double x, double z) {
        Integer gezien = GEZIEN.get(p.getUUID());   // (asked per tracked entity: no flag reading here)
        if (!vrij(gezien != null ? gezien : bits(p), ring)) {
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
        stuurProef(p);
    }

    /** Tells his client where his proof village is (dev; the fog counts it as land I, the wave starts at its pump). */
    static void stuurProef(ServerPlayer p) {
        BlockPos pr = proef(p);
        if (p.connection == null) {
            return;
        }
        try {
            KernPayloads.stuur(p, new Z11KleurPayloads.Proef(pr != null, pr == null ? 0 : pr.getX(), pr == null ? 0 : pr.getZ()));
        } catch (RuntimeException e) {
            // (a test player without a real connection)
        }
    }

    // ---- ticking --------------------------------------------------------------------------------------------------------------------
    static void register() {
        Z11Stand.BIJ_VLAG.add((p, vlag) -> {
            for (int n = 1; n <= 5; n++) {
                if (vlag.equals(vlagRing(n))) {
                    controleer(p, false);
                    return;
                }
            }
        });
    }

    static void tick(MinecraftServer server) {
        long t = server.overworld().getGameTime();
        if (t % 20 == 7) {
            for (ServerPlayer p : server.getPlayerList().getPlayers()) {
                controleer(p, false);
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
        GEZIEN.remove(id);
        GOLVEN.remove(id);
    }

    // ---- client state (common code, so the gametests can read it) ---------------------------------------------------------------------
    /**
     * What this client knows: its bits (from {@code Z11Stand.Client}, fed by the client slice), the running wave, its proof village. Nothing
     * here touches client classes.
     */
    public static final class Client {
        private static volatile int bits;
        @Nullable
        private static volatile Z11Golf golf;
        /** Ticks since the wave started (fractional, set by the client's frame clock). */
        private static volatile double golfT;
        private static volatile boolean proef;
        private static volatile int proefX, proefZ;
        /** Told the OLD bits after every change (-1 = a fresh start: draw everything). */
        public static final List<IntConsumer> BIJ = new CopyOnWriteArrayList<>();

        private Client() {
        }

        /** New bits (from Z11Stand.Client, or a test); {@code vers} = a fresh start (joining), listeners get -1. */
        public static void zet(int nieuw, boolean vers) {
            int oud = bits;
            bits = nieuw;
            if (vers || oud != nieuw) {
                for (IntConsumer c : BIJ) {
                    c.accept(vers ? -1 : oud);
                }
            }
        }

        public static void zetProef(Z11KleurPayloads.Proef p) {
            proef = p.proef();
            proefX = p.x();
            proefZ = p.z();
        }

        /** Back to nothing (logging out). */
        public static void wis() {
            bits = 0;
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
