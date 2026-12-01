package nl.juiced.guhs.feature.vadsrijk.zone9.spelen.kern;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.IntConsumer;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import nl.juiced.guhs.feature.verhaal.Praat;

/** A page with a few answers (the talking screen of the story), for the little games. The answer = the number of the choice. */
public final class Z9Vraag {
    public static final String SLEUTEL = "vr_z9spelen";
    private static final Map<UUID, IntConsumer> OPEN = new ConcurrentHashMap<>();

    private Z9Vraag() {
    }

    public static void init() {
        Praat.luister(SLEUTEL, (p, spreker, optie) -> antwoord(p, optie));
    }

    /** {@code naam}: lang key of who talks ("" = nobody); {@code opties}: lang keys. */
    public static void stel(ServerPlayer p, String naam, String tekst, Object[] args, List<String> opties, IntConsumer antwoord) {
        OPEN.put(p.getUUID(), antwoord);
        Praat.Optie[] o = new Praat.Optie[opties.size()];
        for (int i = 0; i < o.length; i++) {
            o[i] = new Praat.Optie(i, opties.get(i));
        }
        Praat.scene(p, SLEUTEL, List.of(new Praat.Regel(null, naam, tekst, args)), o);
    }

    /** Only pages to read. */
    public static void vertel(ServerPlayer p, String naam, List<String> teksten, Object... args) {
        OPEN.remove(p.getUUID());
        List<Praat.Regel> l = new ArrayList<>();
        for (String t : teksten) {
            l.add(new Praat.Regel(null, naam, t, args));
        }
        Praat.scene(p, SLEUTEL, l);
    }

    public static String npc(String id) {
        return "vadsrijk.npc.naam." + id;
    }

    /** (also for tests) An answer; -1 = closed. */
    public static void antwoord(ServerPlayer p, int optie) {
        if (optie < 0) {
            return;
        }
        IntConsumer c = OPEN.remove(p.getUUID());
        Praat.sluit(p);
        if (c != null) {
            c.accept(optie);
        }
    }

    /** (tests) Is a question open? */
    public static boolean open(ServerPlayer p) {
        return OPEN.containsKey(p.getUUID());
    }

    public static void vergeet(ServerPlayer p) {
        OPEN.remove(p.getUUID());
    }

    /** A name in a text. */
    public static Component tekst(String sleutel) {
        return Component.translatable(sleutel);
    }
}
