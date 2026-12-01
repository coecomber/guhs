package nl.juiced.guhs.feature.vadsrijk.zone8.leven;

import java.util.List;
import java.util.Map;
import java.util.Set;

import javax.annotation.Nullable;

import nl.juiced.guhs.feature.vadsrijk.ritme.Steden;

/**
 * Zone 8's towns for the three town tables (slice leven; empty until then, z8-contract): the shared tables read these lists, so nobody
 * else edits them. Town ids: z8_hert, z8_zwaan, z8_beer, z8_das, z8_veld, z8_driesprong. Adding one here needs its lang keys
 * ({@code vadsrijk.stadsleven.stad.<id>}, {@code vadsrijk.uritme.stad|krant.titel.<id>}), ten lines {@code roddel.z8.0..9} and, for
 * {@link #MUZIEK}, the sounds {@code vr.stad.muziek.<id>_1/_2} and {@code vr.stad.sfeer.<id>}.
 */
public final class Z8Steden {
    /** stadsleven.Steden: town id -> its areas. */
    public static final Map<String, Set<String>> STADSLEVEN = Map.of();
    /** stadsmuziek.StadsMuziek: town id -> its areas (two tunes each). */
    public static final Map<String, Set<String>> MUZIEK = Map.of();
    /** Towns of {@link #MUZIEK} by the sea (the wave bed). */
    public static final Set<String> GOLFJES = Set.of();

    private Z8Steden() {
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
