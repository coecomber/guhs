package nl.juiced.guhs.feature.vadsrijk.zone10.verhaal;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

import javax.annotation.Nullable;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import nl.juiced.guhs.feature.verhaal.Praat;

/** A question with answers on the talking screen (the old knock, the riddles, the gates, the wall, singing along). */
final class Z10Keuze {
    static final String SLEUTEL = "vr_zone10_keuze";

    record Keus(String tekstKey, Consumer<ServerPlayer> doe) {
    }

    private record Open(List<Keus> keuzes, int goed) {
    }

    private static final Map<UUID, Open> OPEN = new ConcurrentHashMap<>();

    private Z10Keuze() {
    }

    static void registreer() {
        Praat.luister(SLEUTEL, Z10Keuze::antwoord);
    }

    /** @param goed the index of the answer that moves on (the quest robot and Questlopen pick it) */
    static void vraag(ServerPlayer p, List<Praat.Regel> regels, int goed, Keus... keuzes) {
        OPEN.put(p.getUUID(), new Open(List.of(keuzes), goed));
        Praat.Optie[] o = new Praat.Optie[keuzes.length];
        for (int i = 0; i < o.length; i++) {
            o[i] = new Praat.Optie(i, keuzes[i].tekstKey());
        }
        Praat.scene(p, SLEUTEL, regels, o);
    }

    private static void antwoord(ServerPlayer p, @Nullable Entity spreker, int optie) {
        Open o = OPEN.remove(p.getUUID());
        if (o == null || optie < 0 || optie >= o.keuzes().size()) {
            return;   // (closed: the spot / NPC asks again)
        }
        Praat.sluit(p);
        o.keuzes().get(optie).doe().accept(p);
    }

    static boolean open(ServerPlayer p) {
        return OPEN.containsKey(p.getUUID());
    }

    /** QuestRobot.LOS_OP: answers the open question(s) right; true when one was open. */
    static boolean losOp(ServerPlayer p) {
        boolean was = false;
        for (int i = 0; i < 8; i++) {
            Open o = OPEN.remove(p.getUUID());
            if (o == null) {
                return was;
            }
            was = true;
            o.keuzes().get(o.goed()).doe().accept(p);
        }
        return was;
    }

    /** (tests) Pick this answer of the open question. */
    static void kies(ServerPlayer p, int i) {
        antwoord(p, null, i);
    }

    static void vergeet(ServerPlayer p) {
        OPEN.remove(p.getUUID());
    }
}
