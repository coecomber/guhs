package nl.juiced.guhs.feature.vadsrijk.zone10;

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
 * z10-contract: what De Holle Berg looks like for one player. Everything comes from his quest flags ({@link Z10Ids}); the client gets it as
 * three ints ({@link Z10StandPayload}) at login, when he changes dimension and within a second of every change (also after a character
 * switch), and only draws it ({@link Client}): the rubble at Schacht 13, the heel door, the drills and the Bergeshart, the Pers, the cat
 * flap, the colour per hall, the 21 Gelukssteentjes and the niches of De Gelukswand. Nothing in the world changes for others.
 * FROZEN: only the integrator changes this file.
 */
public final class Z10Stand {
    /** The switches in the first int: index = bit. Hall 1's colour (bit {@link #BIT_HAL1}) is hq01 done, not a flag. */
    public static final List<String> VLAGGEN = List.of(Z10Ids.VLAG_ONDERDAK, Z10Ids.VLAG_SMOKKELROUTE, Z10Ids.VLAG_PUIN, Z10Ids.VLAG_HIEL, Z10Ids.VLAG_RIJK,
            Z10Ids.VLAG_KONINGSVUUR, Z10Ids.VLAG_SCHACHT_NUL, Z10Ids.VLAG_KERKER_KLAAR, Z10Ids.VLAG_HART, Z10Ids.VLAG_DUIM_OM, Z10Ids.VLAG_LUIK, Z10Ids.VLAG_POORT,
            Z10Ids.VLAG_KLAAR);
    public static final int BIT_HAL1 = 13;
    private static final int ALLE_STEENTJES = (1 << Z10Ids.STEENTJES) - 1;
    private static final Map<UUID, Z10StandPayload> GESTUURD = new ConcurrentHashMap<>();

    private Z10Stand() {
    }

    // ---- server: reading ------------------------------------------------------------------------------------------------------------
    /** The three ints of this player (never creates quest data). */
    public static Z10StandPayload van(ServerPlayer p) {
        CompoundTag d = Spelers.data(p).extra.get(Questlog.SLICE);
        int a = 0, b = 0, c = 0;
        if (d != null) {
            for (int i = 0; i < VLAGGEN.size(); i++) {
                a |= bit(d, VLAGGEN.get(i), i);
            }
            for (int n = 1; n <= Z10Ids.STEENTJES; n++) {
                b |= bit(d, Z10Ids.steentjeVlag(n), n - 1);
                c |= bit(d, Z10Ids.wandVlag(n), n - 1);
            }
        }
        if (Questlog.klaarLees(p, Z10Ids.HOOFD.get(0))) {
            a |= 1 << BIT_HAL1;
        }
        return new Z10StandPayload(a, b, c);
    }

    private static int bit(CompoundTag d, String vlag, int i) {
        return d.getBooleanOr(vlag, false) ? 1 << i : 0;
    }

    /** One of {@link #VLAGGEN}. */
    public static boolean vlag(ServerPlayer p, String vlag) {
        int i = VLAGGEN.indexOf(vlag);
        return i >= 0 && (van(p).vlaggen() >> i & 1) != 0;
    }

    /** @param n 1..21 */
    public static boolean steentje(ServerPlayer p, int n) {
        return n >= 1 && n <= Z10Ids.STEENTJES && (van(p).gevonden() >> (n - 1) & 1) != 0;
    }

    public static int steentjes(ServerPlayer p) {
        return Integer.bitCount(van(p).gevonden() & ALLE_STEENTJES);
    }

    /** @param n 1..21: laid back in De Gelukswand */
    public static boolean inWand(ServerPlayer p, int n) {
        return n >= 1 && n <= Z10Ids.STEENTJES && (van(p).gelegd() >> (n - 1) & 1) != 0;
    }

    /** How grauw hall {@code hal} (1..7) looks for him: {@link Z10Ids#GRAUW}, or 0 once its main quest coloured it back (halls 1, 5, 6, 7). */
    public static int grauw(ServerPlayer p, int hal) {
        return grauw(van(p), hal);
    }

    public static int grauw(Z10StandPayload s, int hal) {
        int a = s.vlaggen();
        boolean terug = switch (hal) {
            case 1 -> (a >> BIT_HAL1 & 1) != 0;
            case 5 -> (a >> VLAGGEN.indexOf(Z10Ids.VLAG_HART) & 1) != 0;
            case 6 -> (a >> VLAGGEN.indexOf(Z10Ids.VLAG_DUIM_OM) & 1) != 0;
            case 7 -> (a >> VLAGGEN.indexOf(Z10Ids.VLAG_KLAAR) & 1) != 0;
            default -> false;
        };
        return terug || hal < 0 || hal >= Z10Ids.GRAUW.length ? 0 : Z10Ids.GRAUW[hal];
    }

    // ---- server: writing (verhaal, kerker, raid; dev commands) -----------------------------------------------------------------------
    /** Called with (player, flag) right after one of {@link #VLAGGEN} or a steentje / niche flag was switched ON (decor: play it). */
    public static final List<VlagHaak> BIJ_VLAG = new CopyOnWriteArrayList<>();

    public interface VlagHaak {
        void aan(ServerPlayer p, String vlag);
    }

    /** One of {@link #VLAGGEN} on or (dev) off; sends at once. */
    public static void zet(ServerPlayer p, String vlag, boolean aan) {
        if (!VLAGGEN.contains(vlag)) {
            throw new IllegalArgumentException("no zone-10 state flag " + vlag);
        }
        schrijf(p, vlag, aan);
    }

    /** @param n 1..21 */
    public static void zetSteentje(ServerPlayer p, int n, boolean aan) {
        schrijf(p, Z10Ids.steentjeVlag(steen(n)), aan);
    }

    /** @param n 1..21 */
    public static void zetWand(ServerPlayer p, int n, boolean aan) {
        schrijf(p, Z10Ids.wandVlag(steen(n)), aan);
    }

    private static int steen(int n) {
        if (n < 1 || n > Z10Ids.STEENTJES) {
            throw new IllegalArgumentException("no steentje " + n);
        }
        return n;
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
        Z10StandPayload s = van(p);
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

    /** Called from {@code wereld.Z10WereldRegistry}. */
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
        nl.juiced.guhs.world.TikWacht.post("Z10Stand", e -> {
            if (e.getServer().getTickCount() % 20 != 11) {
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
        r.playToClient(Z10StandPayload.TYPE, Z10StandPayload.STREAM_CODEC, (s, c) -> c.enqueueWork(() -> Client.zet(s)));
    }

    /** The viewing player's state (client side; no client classes in here, so it loads anywhere). */
    public static final class Client {
        private static Z10StandPayload nu = Z10StandPayload.LEEG;
        /** Told the old and the new state on every change (decor: what starts to change). */
        public static final List<Consumer<Z10StandPayload[]>> BIJ = new CopyOnWriteArrayList<>();

        private Client() {
        }

        /** (also for tests and the title screen: zet(Z10StandPayload.LEEG)) */
        public static void zet(Z10StandPayload s) {
            Z10StandPayload oud = nu;
            nu = s;
            if (!oud.equals(s)) {
                BIJ.forEach(h -> h.accept(new Z10StandPayload[] {oud, s}));
            }
        }

        public static Z10StandPayload nu() {
            return nu;
        }

        public static boolean vlag(String vlag) {
            int i = VLAGGEN.indexOf(vlag);
            return i >= 0 && (nu.vlaggen() >> i & 1) != 0;
        }

        /** @param n 1..21 */
        public static boolean steentje(int n) {
            return n >= 1 && n <= Z10Ids.STEENTJES && (nu.gevonden() >> (n - 1) & 1) != 0;
        }

        /** @param n 1..21 */
        public static boolean inWand(int n) {
            return n >= 1 && n <= Z10Ids.STEENTJES && (nu.gelegd() >> (n - 1) & 1) != 0;
        }

        /** @param hal 1..7 */
        public static int grauw(int hal) {
            return Z10Stand.grauw(nu, hal);
        }
    }
}
