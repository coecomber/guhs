package nl.juiced.guhs.feature.guhscape.quest;

/** Where a player is with a quest (the list colours: red, yellow, green). */
public enum GsQuestStatus {
    NIET_BEGONNEN, BEZIG, KLAAR;

    public static GsQuestStatus van(int i) {
        return i == 1 ? BEZIG : i == 2 ? KLAAR : NIET_BEGONNEN;
    }
}
