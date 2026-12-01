package nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern;

import java.util.function.Supplier;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

/**
 * A kind of tournament game (id = one of {@code Z8Ids.SPELEN}); registered once with {@link Z8SpelKern#registreer}.
 *
 * @param maak          makes one match
 * @param max           players in one match
 * @param midden        the middle of the field (world; asked late, spots may come from data)
 * @param straal        walking further than this from the middle stops the game (horizontal)
 * @param veilig        the safe spot beside the field (afterwards)
 * @param grenzen       the scores for 1, 2 and 3 stars
 * @param lagerIsBeter  a time in ticks (zeepkist): grenzen then go down
 * @param minTicks      a shorter match than this is not believed (log line, does not count)
 * @param maxScore      a higher score (lower time) than this is not believed
 * @param vrijeHanden   free inventory slots it needs for loan items
 */
public record SpelSoort(String id, Maak maak, int max, Supplier<Vec3> midden, double straal, Supplier<Vec3> veilig, int[] grenzen, boolean lagerIsBeter,
        int minTicks, int maxScore, int vrijeHanden) {
    @FunctionalInterface
    public interface Maak {
        Potje maak(SpelSoort soort, ServerLevel level, long seed);
    }

    public SpelSoort {
        if (grenzen.length != 3) {
            throw new IllegalArgumentException(id + ": three star bounds");
        }
    }

    /** 0-3 stars for a score. */
    public int sterren(int score) {
        if (lagerIsBeter) {
            return score <= 0 ? 0 : score <= grenzen[2] ? 3 : score <= grenzen[1] ? 2 : score <= grenzen[0] ? 1 : 0;
        }
        return score >= grenzen[2] ? 3 : score >= grenzen[1] ? 2 : score >= grenzen[0] ? 1 : 0;
    }

    /** Could anyone have done this? */
    public boolean geloofwaardig(int score, int ticks) {
        return ticks >= minTicks && (lagerIsBeter ? score < 0 || score >= maxScore : score <= maxScore);
    }

    /** The Grote Vierkamp's points for this score: 0..1000 (three stars is about 830). */
    public int vierkamp(int score) {
        if (score <= 0) {
            return 0;
        }
        double d = lagerIsBeter ? grenzen[2] / (double) score : score / (grenzen[2] * 1.2);
        return (int) Math.max(0, Math.min(1000, Math.round(1000 * d)));
    }

    public String naamKey() {
        return Z8SpelKern.K + "spel." + id;
    }
}
