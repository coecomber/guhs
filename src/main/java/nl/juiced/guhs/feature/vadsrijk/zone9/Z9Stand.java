package nl.juiced.guhs.feature.vadsrijk.zone9;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import nl.juiced.guhs.feature.vadsrijk.kern.KernPayloads;
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;
import nl.juiced.guhs.feature.vadsrijk.kern.Vadsrijk;
import nl.juiced.guhs.feature.vadsrijk.npc.Questlog;

/**
 * z9-contract: what zone 9 looks like for one player. Everything comes from his quest flags ({@link Z9Ids}); the client gets it as two ints
 * ({@link Z9StandPayload}) at login, when he changes dimension and within a second of every change (also after a character switch), and
 * only draws it ({@link Client}): nothing in the world ever changes. FROZEN: only the integrator changes this file.
 */
public final class Z9Stand {
    /** Bits above the thirteen closing lines (bit 0..12) in the first int. */
    public static final int BIT_EZELSOOR = 13, BIT_DOORN = 14, BIT_BOEKENLEGGER = 15, BIT_VIERDE_HUIS = 16;
    private static final int MASKER = (1 << Z9Ids.AANTAL) - 1;
    private static final Map<UUID, long[]> GESTUURD = new ConcurrentHashMap<>();

    private Z9Stand() {
    }

    // ---- server: reading ------------------------------------------------------------------------------------------------------------
    /** The two ints of this player (never creates quest data). */
    public static Z9StandPayload van(ServerPlayer p) {
        CompoundTag d = Spelers.data(p).extra.get(Questlog.SLICE);
        int a = 0, b = 0;
        if (d != null) {
            for (int i = 0; i < Z9Ids.AANTAL; i++) {
                a |= bit(d, Z9Ids.slotVlag(Z9Ids.SPROOKJES.get(i)), i);
            }
            a |= bit(d, Z9Ids.VLAG_EZELSOOR, BIT_EZELSOOR) | bit(d, Z9Ids.VLAG_DOORN, BIT_DOORN) | bit(d, Z9Ids.VLAG_BOEKENLEGGER, BIT_BOEKENLEGGER);
            for (int k = 1; k <= Z9Ids.STROOKJES; k++) {
                b |= bit(d, Z9Ids.strookVlag(k), k - 1);
            }
        }
        if (Questlog.klaarLees(p, "z9_bi3_vierde")) {
            a |= 1 << BIT_VIERDE_HUIS;
        }
        return new Z9StandPayload(a, b);
    }

    private static int bit(CompoundTag d, String vlag, int i) {
        return d.getBooleanOr(vlag, false) ? 1 << i : 0;
    }

    /** @param i 0..12 (= {@link Z9Ids#SPROOKJES}) */
    public static boolean slot(ServerPlayer p, int i) {
        return (van(p).slots() >> i & 1) != 0;
    }

    public static boolean slot(ServerPlayer p, String sleutel) {
        int i = Z9Ids.SPROOKJES.indexOf(sleutel);
        return i >= 0 && slot(p, i);
    }

    /** How many closing lines (0..13). */
    public static int aantal(ServerPlayer p) {
        return Integer.bitCount(van(p).slots() & MASKER);
    }

    public static boolean alle(ServerPlayer p) {
        return aantal(p) == Z9Ids.AANTAL;
    }

    /** @param k 1..32 */
    public static boolean strook(ServerPlayer p, int k) {
        return k >= 1 && k <= Z9Ids.STROOKJES && (van(p).strookjes() >> (k - 1) & 1) != 0;
    }

    public static int strookjes(ServerPlayer p) {
        return Integer.bitCount(van(p).strookjes());
    }

    public static boolean ezelsoor(ServerPlayer p) {
        return (van(p).slots() >> BIT_EZELSOOR & 1) != 0;
    }

    // ---- server: writing (verhaal; dev commands) -----------------------------------------------------------------------------------
    /** Called with (player) right after a closing line came back (decor: play it; verhaal: book, title). */
    public static final List<SlotHaak> BIJ_SLOT = new CopyOnWriteArrayList<>();

    public interface SlotHaak {
        void slot(ServerPlayer p, int i);
    }

    /** The closing line of tale {@code sleutel} is back (or, {@code false}: taken away by a dev command). */
    public static void zetSlot(ServerPlayer p, String sleutel, boolean aan) {
        int i = Z9Ids.SPROOKJES.indexOf(sleutel);
        if (i < 0) {
            throw new IllegalArgumentException("no tale " + sleutel);
        }
        boolean nieuw = aan && !slot(p, i);
        Questlog.zetVlag(p, Z9Ids.slotVlag(sleutel), aan);
        stuur(p, false);
        if (nieuw) {
            BIJ_SLOT.forEach(h -> h.slot(p, i));
        }
    }

    /** @param k 1..32 */
    public static void zetStrook(ServerPlayer p, int k, boolean aan) {
        if (k < 1 || k > Z9Ids.STROOKJES) {
            throw new IllegalArgumentException("no strip " + k);
        }
        Questlog.zetVlag(p, Z9Ids.strookVlag(k), aan);
        stuur(p, false);
    }

    public static void zetEzelsoor(ServerPlayer p, boolean aan) {
        Questlog.zetVlag(p, Z9Ids.VLAG_EZELSOOR, aan);
        stuur(p, false);
    }

    // ---- network --------------------------------------------------------------------------------------------------------------------
    /** Sends this player his state; without {@code altijd} only when it differs from what he has. True = it was sent. */
    public static boolean stuur(ServerPlayer p, boolean altijd) {
        Z9StandPayload s = van(p);
        long[] oud = GESTUURD.get(p.getUUID());
        if (!altijd && oud != null && oud[0] == s.slots() && oud[1] == s.strookjes()) {
            return false;
        }
        GESTUURD.put(p.getUUID(), new long[] {s.slots(), s.strookjes()});
        try {
            if (p.connection != null) {
                KernPayloads.stuur(p, s);
            }
        } catch (RuntimeException ex) {
            // (a test player without a real connection)
        }
        return true;
    }

    /** Called from {@code wereld.Z9WereldRegistry}. */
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
        nl.juiced.guhs.world.TikWacht.post("Z9Stand", e -> {
            if (e.getServer().getTickCount() % 20 != 7) {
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
        r.playToClient(Z9StandPayload.TYPE, Z9StandPayload.STREAM_CODEC, (s, c) -> c.enqueueWork(() -> Client.zet(s)));
    }

    /** The viewing player's state (client side; no client classes in here, so it loads anywhere). */
    public static final class Client {
        private static Z9StandPayload nu = new Z9StandPayload(0, 0);
        /** Told the old and the new state on every change (decor: which wing starts to open). */
        public static final List<Consumer<Z9StandPayload[]>> BIJ = new CopyOnWriteArrayList<>();

        private Client() {
        }

        /** (also for tests and the title screen: zet(new Z9StandPayload(0, 0))) */
        public static void zet(Z9StandPayload s) {
            Z9StandPayload oud = nu;
            nu = s;
            if (!oud.equals(s)) {
                BIJ.forEach(h -> h.accept(new Z9StandPayload[] {oud, s}));
            }
        }

        public static boolean slot(int i) {
            return (nu.slots() >> i & 1) != 0;
        }

        public static int aantal() {
            return Integer.bitCount(nu.slots() & MASKER);
        }

        public static boolean alle() {
            return aantal() == Z9Ids.AANTAL;
        }

        /** @param k 1..32 */
        public static boolean strook(int k) {
            return (nu.strookjes() >> (k - 1) & 1) != 0;
        }

        public static boolean ezelsoor() {
            return (nu.slots() >> BIT_EZELSOOR & 1) != 0;
        }

        public static boolean doornGevonden() {
            return (nu.slots() >> BIT_DOORN & 1) != 0;
        }

        public static boolean vierdeHuis() {
            return (nu.slots() >> BIT_VIERDE_HUIS & 1) != 0;
        }
    }
}
