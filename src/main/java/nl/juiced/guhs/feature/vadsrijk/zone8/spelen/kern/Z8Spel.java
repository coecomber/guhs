package nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;

import javax.annotation.Nullable;

import net.minecraft.server.level.ServerPlayer;
import nl.juiced.guhs.feature.vadsrijk.npc.NpcApi;
import nl.juiced.guhs.feature.vadsrijk.zone8.Z8Ids;

/**
 * Zone 8: the agreed API between the games and their core (slices spelen and rijden, Z8_CONTRACT chapter 9; the same file in both
 * branches). A game registers itself ({@link #registreer}); the quest action {@code z8_spel:<id>}, the game leaders and the dev command
 * start it by id; every finished round is reported once through {@link #uitslag}, which sends the quest melds and calls
 * {@link #UITSLAG} (the core: stars, ribbons, boards, the cup). The core never calls a game's own classes and the other way round.
 */
public interface Z8Spel {
    /** "steek", "taart", "boog", "valk", "zeepkist" ({@link Z8Ids#SPELEN}). */
    String id();

    /** Starts a round for this player; quest = with the story rules (3 tries = Uilke helps). False = it can't (the player was told why). */
    boolean start(ServerPlayer p, boolean quest);

    /** Any stop reason (walked off, log-out, faint, teleport, dimension, scene, character switch, server stop): tidy everything up. Idempotent. */
    void stop(ServerPlayer p, String reden);

    /** Dev command: "win", "ster" (n = 1..3), "snel". False = this game does not know it. */
    default boolean dev(ServerPlayer p, String wat, int n) {
        return false;
    }

    /** True: a lower score is better (the race: ticks). */
    default boolean lagerIsBeter() {
        return false;
    }

    /** A finished round. */
    record Ronde(String spel, int score, int sterren, boolean invoer, boolean lagerIsBeter) {
    }

    interface OpUitslag {
        void klaar(ServerPlayer p, Ronde r);
    }

    Map<String, Z8Spel> ALLE = java.util.Collections.synchronizedMap(new LinkedHashMap<>());
    /** The core listens here (stars, ribbons, boards, cup points). */
    List<OpUitslag> UITSLAG = new CopyOnWriteArrayList<>();

    static void registreer(Z8Spel s) {
        ALLE.put(s.id(), s);
    }

    @Nullable
    static Z8Spel van(String id) {
        return ALLE.get(id);
    }

    /**
     * A finished round of a game: the melds ({@code z8spel <id>:gespeeld}, {@code :ster1}, {@code :ster3}) and then {@link #UITSLAG}.
     *
     * @param sterren 0..3
     * @param invoer  false = the player did nothing at all (no ribbons)
     */
    static void uitslag(ServerPlayer p, Z8Spel s, int score, int sterren, boolean invoer) {
        NpcApi.meld(p, Z8Ids.MELD_SPEL, s.id() + ":gespeeld");
        if (sterren >= 1) {
            NpcApi.meld(p, Z8Ids.MELD_SPEL, s.id() + ":ster1");
        }
        if (sterren >= 3) {
            NpcApi.meld(p, Z8Ids.MELD_SPEL, s.id() + ":ster3");
        }
        Ronde r = new Ronde(s.id(), score, sterren, invoer, s.lagerIsBeter());
        UITSLAG.forEach(u -> u.klaar(p, r));
    }

    /** The quest action {@code z8_spel:<id>} (QuestMotor.ACTIES; both slices put this same method there). */
    static void actie(ServerPlayer p, String arg) {
        Z8Spel s = van(arg == null ? "" : arg.trim());
        if (s != null && !Z8SpelKern.bezig(p)) {
            s.start(p, true);
        }
    }

    /** Stops whatever this player plays (the core calls it on every stop reason; also when the game forgot to). */
    static void stopAlles(ServerPlayer p, String reden) {
        String nu = Z8SpelKern.spel(p);
        Z8Spel s = nu == null ? null : van(nu);
        if (s != null) {
            s.stop(p, reden);
        }
        UUID id = p.getUUID();
        Z8SpelKern.einde(id);
    }
}
