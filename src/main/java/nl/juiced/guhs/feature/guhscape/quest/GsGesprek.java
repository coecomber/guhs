package nl.juiced.guhs.feature.guhscape.quest;

import static nl.juiced.guhs.feature.guhscape.quest.GsQT.T;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

import javax.annotation.Nullable;

import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import nl.juiced.guhs.feature.guhscape.kern.GsKern;
import nl.juiced.guhs.feature.guhscape.stad.GsStadGuh;
import nl.juiced.guhs.feature.guhscape.stad.GsStadNpcs;

/**
 * Conversations in the chathead box (MECHANIEK 13, VERHAAL "Gesprekken"): a guh's portrait, its name, a line, "Klik om verder te
 * gaan", or a choice of 1-5 options. A conversation is a queue of steps per player:
 * <ul>
 *   <li>{@link Bouwer#npc} / {@link Bouwer#jij} / {@link Bouwer#ander} / {@link Bouwer#sys}: a line (waits for "verder");</li>
 *   <li>{@link Bouwer#kies}: a choice (waits); the chosen option's steps go to the FRONT of the queue (so "back to this menu" is
 *   just adding the same choice again);</li>
 *   <li>{@link Bouwer#doe}: code that runs when the conversation gets there (it may add steps itself: decisions at that moment).</li>
 * </ul>
 * The conversation closes at its end, when the player walks away (more than 6 tiles from the guh), or on the client's "close".
 */
public final class GsGesprek {
    /** The face hint of a line (VERHAAL: [blij], [paniek], ...): the portrait shakes, bobs, droops... */
    public enum Gezicht {
        NEUTRAAL, BLIJ, PANIEK, VERDRIETIG, BOOS, DENKT, SLAPERIG
    }

    sealed interface Stap {
    }

    record Zeg(Component naam, Gezicht gezicht, int entity, boolean jij, Component tekst) implements Stap {
    }

    record Kies(List<Keuze> keuzes) implements Stap {
    }

    record Doe(Consumer<Bouwer> wat) implements Stap {
    }

    /** One option of a choice: its text and what follows. */
    public record Keuze(Component tekst, Consumer<Bouwer> gevolg) {
    }

    /** A running conversation. */
    static final class Lopend {
        final String npcId;
        final Component npcNaam;
        @Nullable
        final Entity npc;
        final Deque<Stap> rij = new ArrayDeque<>();
        @Nullable
        Stap nu;

        Lopend(String npcId, Component npcNaam, @Nullable Entity npc) {
            this.npcId = npcId;
            this.npcNaam = npcNaam;
            this.npc = npc;
        }
    }

    private static final Map<UUID, Lopend> LOPEND = new ConcurrentHashMap<>();

    private GsGesprek() {
    }

    /** Fills a conversation's steps. */
    public static final class Bouwer {
        final Lopend l;
        final ServerPlayer p;
        final List<Stap> stappen = new ArrayList<>();

        Bouwer(Lopend l, ServerPlayer p) {
            this.l = l;
            this.p = p;
        }

        public ServerPlayer speler() {
            return p;
        }

        public String npcId() {
            return l.npcId;
        }

        /** The guh you talk to says a line. */
        public Bouwer npc(Gezicht g, Component tekst) {
            stappen.add(new Zeg(l.npcNaam, g, l.npc == null ? -1 : l.npc.getId(), false, tekst));
            return this;
        }

        public Bouwer npc(Component tekst) {
            return npc(Gezicht.NEUTRAAL, tekst);
        }

        /** You say a line (your own guh on the right). */
        public Bouwer jij(Component tekst) {
            stappen.add(new Zeg(p.getName().copy(), Gezicht.NEUTRAAL, p.getId(), true, tekst));
            return this;
        }

        /** Another guh says a line (a townsguh with this id nearby is the portrait; else a plain guh). */
        public Bouwer ander(String npcId, Component naam, Gezicht g, Component tekst) {
            Entity e = zoekGuh(p, npcId);
            stappen.add(new Zeg(naam, g, e == null ? -1 : e.getId(), false, tekst));
            return this;
        }

        /** A line without a speaker (what happens: "Hij opent de kelderdeur..."). */
        public Bouwer sys(Component tekst) {
            stappen.add(new Zeg(Component.empty(), Gezicht.NEUTRAAL, -2, false, tekst));
            return this;
        }

        public Bouwer kies(Keuze... keuzes) {
            stappen.add(new Kies(List.of(keuzes)));
            return this;
        }

        public Bouwer kies(List<Keuze> keuzes) {
            stappen.add(new Kies(List.copyOf(keuzes)));
            return this;
        }

        public Bouwer doe(Consumer<Bouwer> wat) {
            stappen.add(new Doe(wat));
            return this;
        }
    }

    public static Keuze keuze(Component tekst, Consumer<Bouwer> gevolg) {
        return new Keuze(tekst, gevolg);
    }

    /** A townsguh with this id near the player (for portraits), or null. */
    @Nullable
    static Entity zoekGuh(ServerPlayer p, String npcId) {
        return p.level().getEntitiesOfClass(GsStadGuh.class, p.getBoundingBox().inflate(32), g -> npcId.equals(g.npcId()) && !g.isRemoved())
                .stream().min(java.util.Comparator.comparingDouble(g -> g.distanceToSqr(p))).orElse(null);
    }

    // =====================================================================================================================
    // running
    // =====================================================================================================================

    /** Starts a conversation with this guh (any open one is replaced); {@code inhoud} adds the first steps. */
    public static void begin(ServerPlayer p, String npcId, @Nullable Entity npc, Consumer<Bouwer> inhoud) {
        Component naam = npc != null && npc.getCustomName() != null ? npc.getCustomName() : Component.translatable(GsStadNpcs.naamSleutel(npcId));
        Lopend l = new Lopend(npcId, naam, npc);
        LOPEND.put(p.getUUID(), l);
        Bouwer b = new Bouwer(l, p);
        inhoud.accept(b);
        for (int i = b.stappen.size() - 1; i >= 0; i--) {
            l.rij.addFirst(b.stappen.get(i));
        }
        volgende(p, l);
    }

    /** Is this player in a conversation (waiting on a line or a choice)? */
    public static boolean open(ServerPlayer p) {
        return LOPEND.containsKey(p.getUUID());
    }

    /** What the open conversation waits on now: "zeg", "kies" or "" (for tests and the dev command). */
    public static String wacht(ServerPlayer p) {
        Lopend l = LOPEND.get(p.getUUID());
        return l == null || l.nu == null ? "" : l.nu instanceof Kies ? "kies" : "zeg";
    }

    /** The text on screen now (tests): the line, or the options joined with " | ". */
    public static String tekstNu(ServerPlayer p) {
        Lopend l = LOPEND.get(p.getUUID());
        if (l == null || l.nu == null) {
            return "";
        }
        if (l.nu instanceof Zeg z) {
            return z.tekst().getString();
        }
        StringBuilder s = new StringBuilder();
        for (Keuze k : ((Kies) l.nu).keuzes()) {
            s.append(s.isEmpty() ? "" : " | ").append(k.tekst().getString());
        }
        return s.toString();
    }

    public static void sluit(ServerPlayer p) {
        if (LOPEND.remove(p.getUUID()) != null) {
            GsQuestPayloads.stuur(p, GsQuestPayloads.Gesprek.DICHT);
        }
    }

    /** From the client: -1 = continue, -2 = close, 0.. = an option. */
    public static void antwoord(ServerPlayer p, int keuze) {
        Lopend l = LOPEND.get(p.getUUID());
        if (l == null) {
            return;
        }
        if (keuze == -2) {
            sluit(p);
            return;
        }
        Stap nu = l.nu;
        if (nu instanceof Zeg && keuze == -1) {
            volgende(p, l);
        } else if (nu instanceof Kies k && keuze >= 0 && keuze < k.keuzes().size()) {
            Bouwer b = new Bouwer(l, p);
            k.keuzes().get(keuze).gevolg().accept(b);
            for (int i = b.stappen.size() - 1; i >= 0; i--) {
                l.rij.addFirst(b.stappen.get(i));
            }
            volgende(p, l);
        }
    }

    /** Runs the code steps and shows the next line / choice; at the end the box closes. */
    private static void volgende(ServerPlayer p, Lopend l) {
        for (int veilig = 0; veilig < 200; veilig++) {
            if (LOPEND.get(p.getUUID()) != l) {
                return;   // (a code step started another conversation or closed it)
            }
            Stap s = l.rij.pollFirst();
            l.nu = s;
            if (s == null) {
                sluit(p);
                return;
            }
            if (s instanceof Doe d) {
                Bouwer b = new Bouwer(l, p);
                d.wat().accept(b);
                for (int i = b.stappen.size() - 1; i >= 0; i--) {
                    l.rij.addFirst(b.stappen.get(i));
                }
                continue;
            }
            if (s instanceof Zeg z) {
                GsQuestPayloads.stuur(p, new GsQuestPayloads.Gesprek(0, z.naam(), z.gezicht().ordinal(), z.entity(), z.jij(), z.tekst(), List.of()));
                if (l.npc instanceof GsStadGuh g && !z.jij()) {
                    g.getLookControl().setLookAt(p);
                }
                return;
            }
            if (s instanceof Kies k) {
                List<Component> teksten = new ArrayList<>();
                for (Keuze x : k.keuzes()) {
                    teksten.add(x.tekst());
                }
                GsQuestPayloads.stuur(p, new GsQuestPayloads.Gesprek(1, T("gesprek.kies", "Kies een optie"), 0, -1, true, Component.empty(), teksten));
                return;
            }
        }
        sluit(p);
    }

    /** Every 10 MC ticks: a conversation ends when its player left Guhscape or walked away from the guh. */
    static void tick(MinecraftServer server) {
        if (server.getTickCount() % 10 != 3 || LOPEND.isEmpty()) {
            return;
        }
        for (Map.Entry<UUID, Lopend> e : LOPEND.entrySet()) {
            ServerPlayer p = server.getPlayerList().getPlayer(e.getKey());
            if (p == null) {
                LOPEND.remove(e.getKey());
                continue;
            }
            Entity npc = e.getValue().npc;
            if (!GsKern.isInGuhscape(p) && !GsQuestFeature.testBuiten || npc != null && (npc.isRemoved() || npc.level() != p.level() || npc.distanceToSqr(p) > 49)) {
                sluit(p);
            }
        }
    }

    static void vergeet(UUID speler) {
        LOPEND.remove(speler);
    }
}
