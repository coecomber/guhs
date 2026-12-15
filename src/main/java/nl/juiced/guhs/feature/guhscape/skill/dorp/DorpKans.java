package nl.juiced.guhs.feature.guhscape.skill.dorp;

/** MECHANIEK 4.1: the one success formula of every skilling roll (laag/hoog in 256ths at level 1 / 99, level capped at 120). */
public final class DorpKans {
    /** Tests: when not negative, every roll of this package uses this chance instead (0 = always fail, 1 = always succeed). */
    public static double vast = -1;

    private DorpKans() {
    }

    public static double kans(int laag, int hoog, int level) {
        if (vast >= 0) {
            return vast;
        }
        int l = Math.max(1, Math.min(120, level));
        return Math.min(1.0, (1 + Math.floor((laag * (99.0 - l) + hoog * (l - 1.0)) / 98.0 + 0.5)) / 256.0);
    }
}
