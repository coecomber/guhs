package nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern;

/** Why a player's part in a game ended. Whatever it is, {@link Z8SpelKern} cleans up the same way. */
public enum Stopreden {
    /** The game was played to its end (the only one with a result). */
    KLAAR,
    WEGGELOPEN, UITGELOGD, FLAUW, TELEPORT, DIMENSIE, SCENE, PERSONAGE, SERVER,
    /** The player (or a dev command) stopped it. */
    ZELF,
    /** Something threw: the game is dropped, never the player. */
    FOUT;

    /** Is the player still here to be put on the safe spot beside the field? */
    public boolean terugzetten() {
        return this == KLAAR || this == ZELF || this == FOUT || this == UITGELOGD || this == SERVER;
    }

    public String sleutel() {
        return Z8SpelKern.K + "stop." + name().toLowerCase(java.util.Locale.ROOT);
    }
}
