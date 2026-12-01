package nl.juiced.guhs.feature.vadsrijk.zone9.spelen.kern;

/** Why a little game or a passing effect of zone 9 ended. Whatever it is, it is cleaned up the same way, exactly once. */
public enum Z9Stop {
    /** Played to its end / the time was up. */
    KLAAR,
    /** The player stopped it himself. */
    ZELF, WEG, UITGELOGD, FLAUW, DIMENSIE, PERSONAGE, SCENE, SERVER,
    /** Something threw: the game is dropped, never the player. */
    FOUT;

    /** May the player be put back on a spot? (not when he is already somewhere else) */
    public boolean terugzetten() {
        return this == KLAAR || this == ZELF || this == FOUT || this == UITGELOGD || this == SERVER;
    }
}
