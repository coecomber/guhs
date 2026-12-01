package nl.juiced.guhs.feature.vadsrijk.zone8.rijdieren.lijn;

/** Zone 8: a ride you cannot sneak off (a game horse, a race soapbox). Teleports, log-outs and the game itself still take you off. */
public interface Vastzittend {
    /** May the rider get off now? */
    boolean magAf();
}
