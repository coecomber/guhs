package nl.juiced.guhs.feature.vadsrijk.zone11.leven;

import java.util.List;
import java.util.Map;
import java.util.Set;

import javax.annotation.Nullable;

import nl.juiced.guhs.feature.vadsrijk.ritme.Steden;

/**
 * Zone 11's towns for the three town tables (slice leven; empty until then, z11-contract): the shared tables read these lists, so nobody
 * else edits them. Town ids (= area ids): the six villages {@code zone11_zuchtdorp} .. {@code zone11_kruimelkuil} (Z11Ids.DORPEN; a village
 * song each once freed, SPELEN11 9), {@code zone11_wachtrijplein} (Grauwhoven, town music once ring III is free) and the camps. Adding one
 * needs its lang keys ({@code vadsrijk.stadsleven.stad.<id>}, {@code vadsrijk.uritme.stad|krant.titel.<id>}), ten lines
 * {@code roddel.z11.0..9} (Babbels reads "roddel.z" + zone) and, for {@link #MUZIEK}, the sounds {@code vr.stad.muziek.<id>_1/_2} and
 * {@code vr.stad.sfeer.<id>}. Grauw and freed are per player: the music per ring follows Z11Stand on the client (leven + kleur).
 */
public final class Z11Steden {
    /** stadsleven.Steden: town id -> its areas. */
    public static final Map<String, Set<String>> STADSLEVEN = Map.of();
    /** stadsmuziek.StadsMuziek: town id -> its areas (two tunes each). */
    public static final Map<String, Set<String>> MUZIEK = Map.of();

    private Z11Steden() {
    }

    /** ritme.Steden: day/night towns (a method: that class is still loading when it asks). */
    public static List<Steden.Stad> ritme() {
        return List.of();
    }

    @Nullable
    public static String muziekStad(String gebied) {
        for (Map.Entry<String, Set<String>> e : MUZIEK.entrySet()) {
            if (e.getValue().contains(gebied)) {
                return e.getKey();
            }
        }
        return null;
    }
}
