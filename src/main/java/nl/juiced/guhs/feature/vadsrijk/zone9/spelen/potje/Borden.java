package nl.juiced.guhs.feature.vadsrijk.zone9.spelen.potje;

import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.beker.SpelBord;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.SpelSoort;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.Z8SpelData;
import nl.juiced.guhs.feature.vadsrijk.zone9.spelen.kern.Z9Plek;

/**
 * The score boards of zone 9 (this week and always, one line per player): the sneeze track, the Linksom lap, the beds and the climb. They use
 * zone 8's boards ({@link Z8SpelData}, {@link SpelBord}) under their own ids, so no ribbons, no cup and nothing for the 100 %.
 */
public final class Borden {
    /** Game -> its board. */
    public static final Map<String, SpelSoort> ALLE = Map.of("niesbaan", bord("z9_niesbaan", false), "linksom", bord("z9_linksom", true), "bedjes", bord("z9_bedjes", true),
            "klim", bord("z9_klim", true));
    /** Where a board stands -> the game. */
    private static final Map<String, String> PLEK = Map.of("z9_03_bord", "niesbaan", "z9_12_testrondje", "linksom", "z9_07_blubs", "bedjes", "z9_10_klim_start", "klim");

    private Borden() {
    }

    /** (only what a board needs: a name and which way is better; never a match) */
    private static SpelSoort bord(String id, boolean lager) {
        return new SpelSoort(id, (s, l, seed) -> {
            throw new IllegalStateException("only a board: " + id);
        }, 1, () -> Vec3.ZERO, 1, () -> Vec3.ZERO, new int[] {1, 1, 1}, lager, 0, 0, 0);
    }

    /** Hands in a result (a time in ticks, or a distance). */
    public static void zet(ServerPlayer p, String spel, int score) {
        SpelSoort s = ALLE.get(spel);
        Z8SpelData.get(p.level().getServer()).zet(p, s.id(), score, s.lagerIsBeter());
    }

    /** Which game's board stands here ("" = none). */
    public static String hier(BlockPos pos) {
        String id = Z9Plek.dichtst(Vec3.atBottomCenterOf(pos), 12, PLEK.keySet());
        return id == null ? "" : PLEK.get(id);
    }

    public static void open(ServerPlayer p, BlockPos pos) {
        String s = hier(pos);
        if (!s.isEmpty()) {
            SpelBord.open(p, ALLE.get(s));
        }
    }
}
