package nl.juiced.guhs.feature.vadsrijk.zone11;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import nl.juiced.guhs.feature.vadsrijk.kern.KernPayloads;
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;
import nl.juiced.guhs.feature.vadsrijk.kern.Vadsrijk;
import nl.juiced.guhs.feature.vadsrijk.npc.Questlog;

/**
 * z11-contract: what Het Keizerrijk looks like for one player. Everything comes from his quest flags ({@link Z11Ids}); the client gets it as
 * three ints ({@link Z11StandPayload}) at login, when he changes dimension and within a second of every change (also after a character switch),
 * everywhere in the Vadsrijk (the Oog in the sky of every zone needs {@link Z11Ids#VLAG_KEIZER}), and only draws it ({@link Client}): the
 * rings freed (kleur: tint, decor, npc sets, the wave on the flip), the gates open, the full Schaal, the sign WELGENOEG, the wings, the
 * 28 Kinderbriefjes and the small per-player decor switches. Nothing in the world changes for others (BOUWPLAN11 4.2: no block ever changes).
 * FROZEN: only the integrator changes this file.
 */
public final class Z11Stand {
    /** The switches in the first int: index = bit. Bits {@link #BIT_BRIEFJES}.. are computed from quests, not flags. */
    public static final List<String> VLAGGEN = List.of(Z11Ids.VLAG_BINNEN,
            Z11Ids.poortVlag(1), Z11Ids.poortVlag(2), Z11Ids.poortVlag(3), Z11Ids.poortVlag(4),
            Z11Ids.ringVrij(1), Z11Ids.ringVrij(2), Z11Ids.ringVrij(3), Z11Ids.ringVrij(4),
            Z11Ids.VLAG_RAID, Z11Ids.VLAG_KEIZER, Z11Ids.VLAG_SCHAAL_VOL, Z11Ids.VLAG_KLAAR, Z11Ids.VLAG_WELGENOEG,
            Z11Ids.VLAG_VLEUGELS_EILANDEN, Z11Ids.VLAG_VLEUGELS_VASTELAND,
            Z11Ids.restgrauwVrij(1), Z11Ids.restgrauwVrij(2), Z11Ids.restgrauwVrij(3), Z11Ids.restgrauwVrij(4));
    /** Computed: hq11 done (the Kinderbriefjes become visible, BESLOTEN V6). */
    public static final int BIT_BRIEFJES = 20;
    /** Computed: hq16 done (De Duimtoren a lookout, the Burcht's page). */
    public static final int BIT_HQ16 = 21;
    /**
     * The small per-player decor switches in the third int (index = bit; each also a Questlog flag of the same name): the lamp in the
     * hidden cellar of each village (hq01, r1_1), the three kitchen gardens of the gordel (r2_4), the ten offering bowls of the trap
     * (hq14, r4_2: an offering lies in it; after hq15 a flower box), the four scarecrows dressed (r1_9), the three bathtubs in the ditches
     * (r1_6), the four Aangevers at the camps (r4_5). Set with {@link #zetSchakelaar}; drawn by the land1..4 / kleur slices.
     */
    public static final List<String> SCHAKELAARS;
    static {
        List<String> l = new ArrayList<>();
        for (String dorp : Z11Ids.DORPEN) {
            l.add("zone11_lampje_" + dorp.substring(7));
        }
        for (int i = 1; i <= 3; i++) {
            l.add("zone11_moestuin_" + i);
        }
        for (int i = 1; i <= 10; i++) {
            l.add("zone11_offerschaal_" + i);
        }
        for (int i = 1; i <= 4; i++) {
            l.add("zone11_vogelverschrikker_" + i);
        }
        for (int i = 1; i <= 3; i++) {
            l.add("zone11_badkuip_" + i);
        }
        for (int i = 1; i <= 4; i++) {
            l.add("zone11_aangever_" + i);
        }
        SCHAKELAARS = List.copyOf(l);
    }
    private static final int ALLE_BRIEFJES = (1 << Z11Ids.BRIEFJES) - 1;
    private static final Map<UUID, Z11StandPayload> GESTUURD = new ConcurrentHashMap<>();

    private Z11Stand() {
    }

    // ---- server: reading ------------------------------------------------------------------------------------------------------------
    /** The three ints of this player (never creates quest data). */
    public static Z11StandPayload van(ServerPlayer p) {
        CompoundTag d = Spelers.data(p).extra.get(Questlog.SLICE);
        int a = 0, b = 0, c = 0;
        if (d != null) {
            for (int i = 0; i < VLAGGEN.size(); i++) {
                a |= bit(d, VLAGGEN.get(i), i);
            }
            for (int n = 1; n <= Z11Ids.BRIEFJES; n++) {
                b |= bit(d, Z11Ids.briefjeVlag(n), n - 1);
            }
            for (int i = 0; i < SCHAKELAARS.size(); i++) {
                c |= bit(d, SCHAKELAARS.get(i), i);
            }
        }
        if (Questlog.klaarLees(p, Z11Ids.HOOFD.get(10))) {
            a |= 1 << BIT_BRIEFJES;
        }
        if (Questlog.klaarLees(p, Z11Ids.HOOFD.get(15))) {
            a |= 1 << BIT_HQ16;
        }
        return new Z11StandPayload(a, b, c);
    }

    private static int bit(CompoundTag d, String vlag, int i) {
        return d.getBooleanOr(vlag, false) ? 1 << i : 0;
    }

    /** One of {@link #VLAGGEN}. */
    public static boolean vlag(ServerPlayer p, String vlag) {
        return vlag(van(p), vlag);
    }

    public static boolean vlag(Z11StandPayload s, String vlag) {
        int i = VLAGGEN.indexOf(vlag);
        return i >= 0 && (s.vlaggen() >> i & 1) != 0;
    }

    /** @param ring 1..4: freed (its grauw_weg wave played) for this player */
    public static boolean vrij(ServerPlayer p, int ring) {
        return ring >= 1 && ring <= 4 && vlag(p, Z11Ids.ringVrij(ring));
    }

    /** @param n 1..4: the gate of wall n is open for this player */
    public static boolean poortOpen(ServerPlayer p, int n) {
        return n >= 1 && n <= 4 && vlag(p, Z11Ids.poortVlag(n));
    }

    /** The furthest land (1..4) whose gate is open for him, in order (land 1 is always open; land n+1 needs gate n). */
    public static int land(ServerPlayer p) {
        return land(van(p));
    }

    public static int land(Z11StandPayload s) {
        int n = 1;
        while (n <= 3 && vlag(s, Z11Ids.poortVlag(n))) {
            n++;
        }
        return n;
    }

    /**
     * The camp of the furthest land open for him (BOUWPLAN11 6: De Kaarskelder, Kamp Lekke Buis, De Kleurkelder, Kamp Laatste Tree):
     * where he comes back when his own spot is no good (Terugkeer) and where travel to the Keizerrijk may land.
     */
    public static net.minecraft.core.BlockPos kamp(ServerPlayer p) {
        net.minecraft.core.BlockPos b = nl.juiced.guhs.feature.vadsrijk.zone11.wereld.Z11WereldPlekken.plek(Z11Ids.KAMPEN.get(land(p) - 1));
        return b != null ? b : nl.juiced.guhs.feature.vadsrijk.zone11.wereld.Z11WereldPlekken.AANKOMST;
    }

    /** @param n 1..28 */
    public static boolean briefje(ServerPlayer p, int n) {
        return n >= 1 && n <= Z11Ids.BRIEFJES && (van(p).briefjes() >> (n - 1) & 1) != 0;
    }

    public static int briefjes(ServerPlayer p) {
        return Integer.bitCount(van(p).briefjes() & ALLE_BRIEFJES);
    }

    /** One of {@link #SCHAKELAARS}. */
    public static boolean schakelaar(ServerPlayer p, String id) {
        int i = SCHAKELAARS.indexOf(id);
        return i >= 0 && (van(p).schakelaars() >> i & 1) != 0;
    }

    // ---- server: writing (verhaal, wezens, raid, finale, rijden; dev commands) ----------------------------------------------------
    /** Called with (player, flag) right after one of {@link #VLAGGEN}, a briefje or a switch was switched ON (decor: play it; kleur: the wave). */
    public static final List<VlagHaak> BIJ_VLAG = new CopyOnWriteArrayList<>();

    public interface VlagHaak {
        void aan(ServerPlayer p, String vlag);
    }

    /** One of {@link #VLAGGEN} on or (dev) off; sends at once. */
    public static void zet(ServerPlayer p, String vlag, boolean aan) {
        if (!VLAGGEN.contains(vlag)) {
            throw new IllegalArgumentException("no zone-11 state flag " + vlag);
        }
        schrijf(p, vlag, aan);
    }

    /** @param n 1..28 */
    public static void zetBriefje(ServerPlayer p, int n, boolean aan) {
        if (n < 1 || n > Z11Ids.BRIEFJES) {
            throw new IllegalArgumentException("no briefje " + n);
        }
        schrijf(p, Z11Ids.briefjeVlag(n), aan);
    }

    /** One of {@link #SCHAKELAARS}. */
    public static void zetSchakelaar(ServerPlayer p, String id, boolean aan) {
        if (!SCHAKELAARS.contains(id)) {
            throw new IllegalArgumentException("no zone-11 switch " + id);
        }
        schrijf(p, id, aan);
    }

    private static void schrijf(ServerPlayer p, String vlag, boolean aan) {
        boolean nieuw = aan && !Questlog.vlag(p, vlag);
        Questlog.zetVlag(p, vlag, aan);
        stuur(p, false);
        if (nieuw) {
            BIJ_VLAG.forEach(h -> h.aan(p, vlag));
        }
    }

    // ---- network --------------------------------------------------------------------------------------------------------------------
    /** Sends this player his state; without {@code altijd} only when it differs from what he has. True = it was sent. */
    public static boolean stuur(ServerPlayer p, boolean altijd) {
        Z11StandPayload s = van(p);
        if (!altijd && s.equals(GESTUURD.get(p.getUUID()))) {
            return false;
        }
        GESTUURD.put(p.getUUID(), s);
        try {
            if (p.connection != null) {
                KernPayloads.stuur(p, s);
            }
        } catch (RuntimeException ex) {
            // (a test player without a real connection)
        }
        return true;
    }

    /** Called from {@link Z11Contract}. */
    static void register() {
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
        nl.juiced.guhs.world.TikWacht.post("Z11Stand", e -> {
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
    }

    public static void payloads(PayloadRegistrar r) {
        r.playToClient(Z11StandPayload.TYPE, Z11StandPayload.STREAM_CODEC, (s, c) -> c.enqueueWork(() -> Client.zet(s)));
    }

    /** The viewing player's state (client side; no client classes in here, so it loads anywhere). */
    public static final class Client {
        private static Z11StandPayload nu = Z11StandPayload.LEEG;
        /** Told the old and the new state on every change (kleur: a ring flag flipping starts the wave; decor: what starts to change). */
        public static final List<Consumer<Z11StandPayload[]>> BIJ = new CopyOnWriteArrayList<>();

        private Client() {
        }

        /** (also for tests and the title screen: zet(Z11StandPayload.LEEG)) */
        public static void zet(Z11StandPayload s) {
            Z11StandPayload oud = nu;
            nu = s;
            if (!oud.equals(s)) {
                BIJ.forEach(h -> h.accept(new Z11StandPayload[] {oud, s}));
            }
        }

        public static Z11StandPayload nu() {
            return nu;
        }

        public static boolean vlag(String vlag) {
            return Z11Stand.vlag(nu, vlag);
        }

        /** @param ring 1..4 */
        public static boolean vrij(int ring) {
            return ring >= 1 && ring <= 4 && vlag(Z11Ids.ringVrij(ring));
        }

        /** The Oog is pink for this viewer (after his own finale). */
        public static boolean keizerVerslagen() {
            return vlag(Z11Ids.VLAG_KEIZER);
        }

        public static boolean briefjesZichtbaar() {
            return (nu.vlaggen() >> BIT_BRIEFJES & 1) != 0;
        }

        /** @param n 1..28 */
        public static boolean briefje(int n) {
            return n >= 1 && n <= Z11Ids.BRIEFJES && (nu.briefjes() >> (n - 1) & 1) != 0;
        }

        public static boolean schakelaar(String id) {
            int i = SCHAKELAARS.indexOf(id);
            return i >= 0 && (nu.schakelaars() >> i & 1) != 0;
        }

        public static int land() {
            return Z11Stand.land(nu);
        }
    }
}
